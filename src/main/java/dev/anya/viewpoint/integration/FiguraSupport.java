package dev.anya.viewpoint.integration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Optional, local render filtering for the audited Figura 0.1.6 API.
 * No Figura classes appear in descriptors: the camera remains usable without Figura.
 * Avatar model fields, animations, scripts and uploaded avatar data are never written.
 */
public final class FiguraSupport {
    private static final Logger LOGGER = LoggerFactory.getLogger("viewpointstudio/Figura");
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAX_PARTS = 8192;
    private static final int MAX_DEPTH = 128;
    private static final int MAX_PROFILES = 256;
    private static final int MAX_SELECTIONS = 256;
    private static final Set<String> LOCAL_RENDER_MODES = Set.of("RENDER", "OTHER", "FIRST_PERSON");
    private static final Set<String> BODY_FILTERS = Set.of("MODEL", "LEFT_ARM", "RIGHT_ARM");
    private static final Set<String> BODY_PASS_HIDDEN_TYPES = Set.of("Head", "LeftArm", "RightArm");
    private static final Set<String> HEAD_TYPE = Set.of("Head");
    private static final Map<String, Profile> PROFILES = new LinkedHashMap<>();
    private static BooleanSupplier enabled = () -> false;
    private static BooleanSupplier extraBodyPass = () -> false;
    private static Access api;
    private static PalAccess pal;
    private static boolean initialized;
    private static boolean figuraPresent;
    private static boolean configWritable = true;
    private static String state = "Figura support not initialized";
    private static String saveError = "";
    private static Object cachedAvatar;
    private static Object cachedNbt;
    private static String cachedKey = "";
    private static long hookCalls;
    private static long filteredParts;

    private FiguraSupport() {}

    public record PartChoice(String path, String parentType, boolean hidden) {}

    public static void initialize(BooleanSupplier active) {
        enabled = active;
        if (initialized) return;
        initialized = true;
        loadProfiles();
        String version = ModList.get().getModContainerById("figura")
                .map(container -> container.getModInfo().getVersion().toString()).orElse("");
        figuraPresent = !version.isEmpty();
        if (version.isEmpty()) {
            state = "Figura not installed; ordinary camera available";
        } else if (!(version.equals("0.1.6") || version.startsWith("0.1.6+"))) {
            state = "Figura " + version + " is not verified; avatar filtering unavailable";
        } else {
            try {
                api = new Access();
                state = "Figura " + version + "; local first-person filtering ready";
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                disable(e);
            }
        }
        if (ModList.get().isLoaded("playeranimator")) {
            try {
                pal = new PalAccess();
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                LOGGER.warn("PlayerAnimator first-person query unavailable; extra body uses safe fallback", e);
            }
        }
    }

    public static boolean isAvailable() { return api != null && FiguraMixinPlugin.wasApplied(); }

    /** Root client supplies its own scoped pass flag; native Better Combat animation is untouched. */
    public static void setExtraBodyPass(BooleanSupplier pass) { extraBodyPass = pass; }

    public static String status() {
        if (!saveError.isEmpty()) return state + "; " + saveError;
        if (api != null && !FiguraMixinPlugin.wasApplied()) return "Figura render hook unavailable; avatar unchanged";
        return state;
    }

    /** Content-based key, never a username, UUID, path to a private avatar or server address. */
    public static String currentAvatarKey() {
        Object avatar = currentAvatar();
        if (avatar == null || api == null) return "";
        try {
            Object nbt = api.nbt.get(avatar);
            if (!(nbt instanceof CompoundTag tag)) return "";
            if (avatar != cachedAvatar || nbt != cachedNbt) {
                MessageDigest hash = MessageDigest.getInstance("SHA-256");
                hashTag(hash, tag);
                cachedAvatar = avatar;
                cachedNbt = nbt;
                cachedKey = HexFormat.of().formatHex(hash.digest());
            }
            return cachedKey;
        } catch (ReflectiveOperationException | NoSuchAlgorithmException | RuntimeException e) {
            disable(e);
            return "";
        }
    }

    public static String currentAvatarName() {
        Object avatar = currentAvatar();
        if (avatar == null || api == null) return "No loaded local avatar";
        try { return String.valueOf(api.name.get(avatar)); }
        catch (ReflectiveOperationException e) { disable(e); return "Avatar unavailable"; }
    }

    public static List<PartChoice> listCurrentParts() {
        Object avatar = currentAvatar();
        if (avatar == null || api == null) return List.of();
        try {
            Object renderer = api.renderer.get(avatar);
            if (renderer == null) return List.of();
            Object root = api.root.get(renderer);
            if (root == null) return List.of();
            ArrayList<PartChoice> choices = new ArrayList<>();
            Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());
            walk(root, choices, visited, 0, profile());
            return List.copyOf(choices);
        } catch (ReflectiveOperationException | RuntimeException e) {
            disable(e);
            return List.of();
        }
    }

    public static boolean isHideHead() { return profile().hideHead; }

    /** Distinguish an explicit checkbox from visibility inherited from a selected ancestor/head rule. */
    public static boolean isExplicitlyHidden(String path) { return profile().hiddenPaths.contains(path); }

    public static void setHideHead(boolean hide) {
        Profile profile = writableProfile();
        if (profile == null) return;
        profile.hideHead = hide;
        saveProfiles();
    }

    /** Select the exact escaped path returned by listCurrentParts; selection includes descendants. */
    public static void setHidden(String path, boolean hide) {
        if (path == null || path.isBlank() || path.length() > 2048) return;
        Profile profile = writableProfile();
        if (profile == null) return;
        if (hide && profile.hiddenPaths.size() < MAX_SELECTIONS) profile.hiddenPaths.add(path);
        else if (!hide) profile.hiddenPaths.remove(path);
        saveProfiles();
    }

    /** Restore this avatar's default head filtering only; the avatar itself is not changed. */
    public static void clearCurrentAvatar() {
        String key = currentAvatarKey();
        if (key.isEmpty()) return;
        PROFILES.remove(key);
        saveProfiles();
    }

    /** Drop only transient references; preferences are intentionally persistent between connections. */
    public static void clearConnection() {
        cachedAvatar = null;
        cachedNbt = null;
        cachedKey = "";
    }

    public static long hookInvocationCount() { return hookCalls; }
    public static long filteredPartCount() { return filteredParts; }

    /** Called inside the renderer's existing filter expression, after Lua visibility has been read. */
    public static Boolean filterPredicate(Boolean original, Object part, Object renderer) {
        hookCalls++;
        if (!Boolean.TRUE.equals(original) || !shouldHide(part, renderer)) return original;
        filteredParts++;
        // FALSE keeps matrix traversal and pre/mid/post-render callbacks alive, unlike null/cancellation.
        return Boolean.FALSE;
    }

    public static boolean shouldHide(Object part, Object renderer) {
        boolean bodyPass = extraBodyPass.getAsBoolean();
        boolean filterEnabled = enabled.getAsBoolean();
        if (api == null || (!filterEnabled && !bodyPass)) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null
                || mc.getCameraEntity() != mc.player || !mc.options.getCameraType().isFirstPerson()) return false;
        try {
            if (api.paperdoll.getBoolean(null)) return false;
            if (api.rendererEntity.get(renderer) != mc.player) return false;
            Object avatar = api.rendererAvatar.get(renderer);
            if (!mc.player.getUUID().equals(api.owner.get(avatar))) return false;
            String mode = String.valueOf(api.renderMode.get(avatar));
            if (!LOCAL_RENDER_MODES.contains(mode)) return false;
            String filter = String.valueOf(api.filterScheme.get(renderer));
            if (!BODY_FILTERS.contains(filter)) return false;
            if (bodyPass && hasAncestorType(part, BODY_PASS_HIDDEN_TYPES))
                return true;
            return filterEnabled && matches(part, profile());
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            disable(e);
            return false;
        }
    }

    /** Respect a loaded avatar's own camera, rather than overriding it with a second transform. */
    public static boolean hasScriptedCamera() {
        if (figuraPresent && !isAvailable()) return true;
        Object avatar = currentAvatar();
        if (avatar == null || api == null) return false;
        try {
            Object runtime = api.luaRuntime.get(avatar);
            if (runtime == null) return false;
            Object rendererApi = api.luaRenderer.get(runtime);
            if (rendererApi == null) return false;
            for (Field field : api.cameraFields) {
                if (field.get(rendererApi) != null) return true;
            }
            return false;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            disable(e);
            return true; // A failed camera query must not overwrite an unknown script transform.
        }
    }

    /** Native Better Combat/PlayerAnimator render remains in charge of its active swing. */
    public static boolean nativeFirstPersonBodyActive() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) return false;
        if (!ModList.get().isLoaded("playeranimator")) return false;
        if (pal == null) return true; // Avoid rendering a duplicate body with an unsupported API.
        try {
            if (!pal.animatedPlayer.isInstance(mc.player)) return false;
            Object animation = pal.animation.invoke(mc.player);
            return animation != null && "THIRD_PERSON_MODEL".equals(String.valueOf(pal.mode.invoke(animation)));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOGGER.warn("PlayerAnimator camera query failed; extra body pass disabled", e);
            pal = null;
            return true;
        }
    }

    private static Object currentAvatar() {
        if (api == null || Minecraft.getInstance().player == null) return null;
        try {
            // getLoadedAvatar only reads loaded state; it does not fetch data from Figura's backend.
            return api.loadedAvatar.invoke(null, Minecraft.getInstance().player.getUUID());
        } catch (ReflectiveOperationException | RuntimeException e) {
            disable(e);
            return null;
        }
    }

    private static boolean matches(Object part, Profile profile) throws IllegalAccessException {
        if (profile.hideHead && hasAncestorType(part, HEAD_TYPE)) return true;
        // Default head-only filtering never constructs paths or scans siblings.
        if (profile.hiddenPaths.isEmpty()) return false;
        // Recalculate once per draw so Lua hierarchy edits take effect immediately.
        String current = path(part);
        for (String selected : profile.hiddenPaths) {
            if (current.equals(selected) || current.startsWith(selected + "/")) return true;
        }
        return false;
    }

    private static boolean hasAncestorType(Object part, Set<String> types) throws IllegalAccessException {
        Object cursor = part;
        int depth = 0;
        while (cursor != null && depth++ < MAX_DEPTH) {
            if (types.contains(String.valueOf(api.parentType.get(cursor)))) return true;
            cursor = api.parent.get(cursor);
        }
        return false;
    }

    private static String path(Object part) throws IllegalAccessException {
        ArrayList<String> names = new ArrayList<>();
        Object cursor = part;
        for (int depth = 0; cursor != null && depth < MAX_DEPTH; depth++) {
            // JSON Pointer escaping makes literal slashes and tildes unambiguous.
            String rawName = String.valueOf(api.partName.get(cursor));
            String segment = rawName.replace("~", "~0").replace("/", "~1");
            Object parent = api.parent.get(cursor);
            if (parent != null && api.children.get(parent) instanceof List<?> siblings) {
                int matches = 0, occurrence = 0;
                for (Object sibling : siblings) {
                    if (rawName.equals(String.valueOf(api.partName.get(sibling)))) {
                        if (sibling == cursor) occurrence = matches;
                        matches++;
                    }
                }
                // ~2 is reserved: a literal '~2' in a name is escaped to '~02'.
                if (matches > 1) segment += "~2" + occurrence;
            }
            names.add(segment);
            cursor = parent;
        }
        Collections.reverse(names);
        return "/" + String.join("/", names);
    }

    private static void walk(Object part, List<PartChoice> out, Set<Object> seen, int depth, Profile profile)
            throws IllegalAccessException {
        if (depth > MAX_DEPTH || out.size() >= MAX_PARTS || !seen.add(part)) return;
        out.add(new PartChoice(path(part), String.valueOf(api.parentType.get(part)), matches(part, profile)));
        Object children = api.children.get(part);
        if (children instanceof List<?> list) {
            for (Object child : List.copyOf(list)) walk(child, out, seen, depth + 1, profile);
        }
    }

    private static Profile profile() {
        return PROFILES.getOrDefault(currentAvatarKey(), Profile.DEFAULT);
    }

    private static Profile writableProfile() {
        String key = currentAvatarKey();
        if (key.isEmpty() || !configWritable) return null;
        if (!PROFILES.containsKey(key) && PROFILES.size() >= MAX_PROFILES) {
            saveError = "Avatar preference limit reached (256)";
            return null;
        }
        return PROFILES.computeIfAbsent(key, ignored -> new Profile());
    }

    private static Path configPath() { return FMLPaths.CONFIGDIR.get().resolve("viewpoint-figura-avatars.json"); }

    private static void loadProfiles() {
        Path path = configPath();
        if (!Files.exists(path)) return;
        try {
            if (Files.size(path) > 1_048_576) throw new IOException("Avatar preferences exceed 1 MiB");
            JsonObject root = JSON.fromJson(Files.readString(path), JsonObject.class);
            if (root == null || !root.has("schema") || root.get("schema").getAsInt() != 1
                    || !root.has("avatars")) throw new IOException("Unrecognized avatar preference schema");
            JsonObject avatars = root.getAsJsonObject("avatars");
            if (avatars.size() > MAX_PROFILES) throw new IOException("Too many avatar preferences");
            Map<String, Profile> parsed = new HashMap<>();
            for (Map.Entry<String, JsonElement> entry : avatars.entrySet()) {
                if (!entry.getKey().matches("[0-9a-f]{64}")) continue;
                JsonObject value = entry.getValue().getAsJsonObject();
                Profile profile = new Profile();
                if (value.has("hideHead")) profile.hideHead = value.get("hideHead").getAsBoolean();
                if (value.has("hiddenPaths")) {
                    for (JsonElement selected : value.getAsJsonArray("hiddenPaths")) {
                        String s = selected.getAsString();
                        if (s.startsWith("/") && s.length() <= 2048 && profile.hiddenPaths.size() < MAX_SELECTIONS)
                            profile.hiddenPaths.add(s);
                    }
                }
                parsed.put(entry.getKey(), profile);
            }
            PROFILES.putAll(parsed);
        } catch (IOException | RuntimeException e) {
            configWritable = false;
            saveError = "Invalid avatar settings preserved; default filtering used";
            LOGGER.warn("Could not read avatar preferences; original file will be preserved", e);
        }
    }

    private static void saveProfiles() {
        if (!configWritable) return;
        Path target = configPath();
        Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.createDirectories(target.getParent());
            JsonObject root = new JsonObject();
            root.addProperty("schema", 1);
            root.add("avatars", JSON.toJsonTree(PROFILES));
            String text = JSON.toJson(root) + "\n";
            if (text.getBytes(StandardCharsets.UTF_8).length > 1_048_576)
                throw new IOException("Avatar preferences exceed 1 MiB");
            Files.writeString(temporary, text, StandardCharsets.UTF_8);
            try { Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING); }
            saveError = "";
        } catch (IOException e) {
            saveError = "Avatar settings are active for this session; saving failed";
            LOGGER.warn("Could not save avatar preferences", e);
        }
    }

    private static void hashTag(MessageDigest hash, Tag tag) {
        hash.update(tag.getId());
        if (tag instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys().stream().sorted().toList()) {
                byte[] bytes = key.getBytes(StandardCharsets.UTF_8);
                hash.update(Integer.toString(bytes.length).getBytes(StandardCharsets.US_ASCII));
                hash.update((byte) ':');
                hash.update(bytes);
                hashTag(hash, compound.get(key));
            }
        } else if (tag instanceof ListTag list) {
            for (Tag element : list) hashTag(hash, element);
        } else {
            hash.update(tag.toString().getBytes(StandardCharsets.UTF_8));
        }
        hash.update((byte) 0xff);
    }

    private static void disable(Throwable error) {
        api = null;
        state = "Figura API unavailable; avatar left unchanged";
        LOGGER.warn("Optional Figura support disabled safely", error);
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        if (!field.trySetAccessible()) throw new IllegalAccessException(owner.getName() + "." + name);
        return field;
    }

    private static final class Profile {
        static final Profile DEFAULT = new Profile();
        boolean hideHead = true;
        Set<String> hiddenPaths = new HashSet<>();
    }

    private static final class Access {
        final Method loadedAvatar;
        final Field renderer, nbt, owner, name, renderMode, luaRuntime;
        final Field rendererAvatar, root, rendererEntity, filterScheme;
        final Field partName, parent, children, parentType, paperdoll, luaRenderer;
        final List<Field> cameraFields;

        Access() throws ReflectiveOperationException {
            Class<?> manager = Class.forName("org.figuramc.figura.avatar.AvatarManager");
            Class<?> avatar = Class.forName("org.figuramc.figura.avatar.Avatar");
            Class<?> avatarRenderer = Class.forName("org.figuramc.figura.model.rendering.AvatarRenderer");
            Class<?> part = Class.forName("org.figuramc.figura.model.FiguraModelPart");
            Class<?> runtime = Class.forName("org.figuramc.figura.lua.FiguraLuaRuntime");
            Class<?> rendererApi = Class.forName("org.figuramc.figura.lua.api.RendererAPI");
            Class.forName("org.figuramc.figura.model.rendering.ImmediateAvatarRenderer");
            loadedAvatar = manager.getMethod("getLoadedAvatar", UUID.class);
            renderer = field(avatar, "renderer"); nbt = field(avatar, "nbt");
            owner = field(avatar, "owner"); name = field(avatar, "name");
            renderMode = field(avatar, "renderMode"); luaRuntime = field(avatar, "luaRuntime");
            rendererAvatar = field(avatarRenderer, "avatar"); root = field(avatarRenderer, "root");
            rendererEntity = field(avatarRenderer, "entity"); filterScheme = field(avatarRenderer, "currentFilterScheme");
            partName = field(part, "name"); parent = field(part, "parent");
            children = field(part, "children"); parentType = field(part, "parentType");
            paperdoll = field(Class.forName("org.figuramc.figura.utils.ui.UIHelper"), "paperdoll");
            luaRenderer = field(runtime, "renderer");
            cameraFields = List.of(field(rendererApi, "cameraPos"), field(rendererApi, "cameraPivot"),
                    field(rendererApi, "cameraOffsetPivot"), field(rendererApi, "cameraRot"),
                    field(rendererApi, "cameraOffsetRot"), field(rendererApi, "cameraMat"),
                    field(rendererApi, "cameraNormal"));
        }
    }

    private static final class PalAccess {
        final Class<?> animatedPlayer;
        final Method animation, mode;
        PalAccess() throws ReflectiveOperationException {
            animatedPlayer = Class.forName("dev.kosmx.playerAnim.impl.IAnimatedPlayer");
            animation = animatedPlayer.getMethod("playerAnimator_getAnimation");
            mode = Class.forName("dev.kosmx.playerAnim.impl.animation.AnimationApplier").getMethod("getFirstPersonMode");
        }
    }
}
