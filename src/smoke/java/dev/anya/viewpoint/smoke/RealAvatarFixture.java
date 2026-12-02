package dev.anya.viewpoint.smoke;

import dev.anya.viewpoint.client.ClientRuntime;
import dev.anya.viewpoint.integration.FiguraSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipFile;

/**
 * Hosted-only loading of the user-authorized, unchanged Jackalope Purple archive.
 * Figura's real Wardrobe button and local loader parse all original models and Lua.
 * This helper is in the separate smoke source set and is never shipped in Studio.
 */
public final class RealAvatarFixture {
    public static final String ARCHIVE_SHA256 = "942033ac82cf7d3a8606f332a5baf2a4a93b00ebcfda618aebbc90440c543271";
    private static final String HEAD_SUFFIX = "/model/whole/body/head";
    private static final Map<String, String> SOURCE_FILES = new LinkedHashMap<>();
    private static Method loadedAvatar;
    private static Class<?> loaderClass;
    private static UUID owner;
    private static Path selectedFolder;
    private static String headPath = "";
    private static String failure = "";
    private static boolean selectedThroughUi;
    private static Object avatarBeforeClick;
    private static boolean startedWithAvatar, startedWithMatchingLoaderPath, replacedAfterClick;
    private static int selectionGeneration;
    private static int readyPolls, clickAttempts;
    private static Field attackStackField;

    private RealAvatarFixture() {}

    public static void begin() {
        PackagedArtifact.hostedOnly();
        // An explicit second call is a new, disclosed player selection after reconnect.
        // Ordinary queries never restore an avatar that Figura has unloaded.
        selectedThroughUi = false;
        avatarBeforeClick = null;
        replacedAfterClick = false;
        readyPolls = 0;
        clickAttempts = 0;
        selectionGeneration++;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) throw new IllegalStateException("No player for native Figura selection");
            owner = mc.player.getUUID();
            Class<?> manager = Class.forName("org.figuramc.figura.avatar.AvatarManager");
            loadedAvatar = manager.getMethod("getLoadedAvatar", UUID.class);
            loaderClass = Class.forName("org.figuramc.figura.avatar.local.LocalAvatarLoader");
            Class<?> fetcher = Class.forName("org.figuramc.figura.avatar.local.LocalAvatarFetcher");
            Path directory = (Path) fetcher.getMethod("getLocalAvatarDirectory").invoke(null);
            String archiveProperty = System.getProperty("viewpointstudio.smoke.avatarZip", "");
            if (archiveProperty.isBlank()) throw new IllegalStateException("Missing hosted avatarZip property");
            extractVerified(Path.of(archiveProperty), directory);
            selectedFolder = directory.resolve("Jackalope").toAbsolutePath().normalize();
            startedWithAvatar = get() != null;
            Path priorPath = (Path) loaderClass.getMethod("getLastLoadedPath").invoke(null);
            startedWithMatchingLoaderPath = priorPath != null
                    && priorPath.toAbsolutePath().normalize().equals(selectedFolder);
            fetcher.getMethod("loadAvatars").invoke(null);
            Screen wardrobe = (Screen) Class.forName("org.figuramc.figura.gui.screens.WardrobeScreen")
                    .getConstructor(Screen.class).newInstance((Object) null);
            mc.setScreen(wardrobe);
            failure = "";
        } catch (ReflectiveOperationException | IOException | RuntimeException e) {
            failure = e.toString();
            throw new IllegalStateException("Could not prepare native Jackalope avatar selection", e);
        }
    }

    /** Advances the physical Wardrobe selection, then leaves the real screen open for a capture. */
    public static boolean ready() {
        try {
            readyPolls++;
            if (!selectedThroughUi) {
                Path loadedPath = (Path) loaderClass.getMethod("getLastLoadedPath").invoke(null);
                Object current = get();
                // The actual runtime may retain a local-loader path across this
                // disconnect route. A pre-existing path is not proof of a click.
                // Figura's native callback creates a new Avatar, so require both
                // physical input and that observed replacement before accepting it.
                if (clickAttempts > 0 && current != null && current != avatarBeforeClick
                        && loadedPath != null && loadedPath.toAbsolutePath().normalize().equals(selectedFolder)) {
                    selectedThroughUi = true;
                    replacedAfterClick = true;
                } else {
                    Screen screen = Minecraft.getInstance().screen;
                    if (screen == null || !screen.getClass().getName().endsWith(".WardrobeScreen"))
                        throw new IllegalStateException("Native Figura Wardrobe was unexpectedly closed");
                    // Figura's button requires a rendered hover before a click. A retry after
                    // several frames handles the first mouse move without bypassing its input.
                    if (readyPolls % 8 == 0 && clickAttempts < 4) {
                        AbstractWidget button = findAvatarButton(screen, 0);
                        if (button != null) {
                            PhysicalInput.focus();
                            // Sample at the actual input boundary: opening Wardrobe
                            // may have caused unrelated native loading beforehand.
                            avatarBeforeClick = get();
                            PhysicalInput.click(button);
                            clickAttempts++;
                        }
                    }
                    return false;
                }
            }
            Object error = loaderClass.getMethod("getLoadError").invoke(null);
            if (error != null) throw new IllegalStateException("Figura local loader: " + error);
            Object avatar = get();
            if (avatar == null || !avatar.getClass().getField("loaded").getBoolean(avatar)) return false;
            requireHealthy(avatar);
            if (avatar.getClass().getField("renderer").get(avatar) == null
                    || avatar.getClass().getField("luaRuntime").get(avatar) == null) return false;
            CompoundTag nbt = (CompoundTag) avatar.getClass().getField("nbt").get(avatar);
            if (nbt == null || nbt.getCompound("scripts").size() != 9)
                throw new IllegalStateException("Native loader did not retain all nine original Lua files");
            if (nbt.getList("animations", Tag.TAG_COMPOUND).size() != 36)
                throw new IllegalStateException("Native loader did not retain all 36 original model animations");
            // Repeated sibling names collapse in a path-keyed visibility map.
            // Count actual native nodes, as the prior green part list did.
            Object renderer = avatar.getClass().getField("renderer").get(avatar);
            Object root = renderer.getClass().getField("root").get(renderer);
            if (root == null || countNativeParts(root, 0) < 400) return false;
            resolveHead();
            return !hasStudio() || !FiguraSupport.currentAvatarKey().isBlank();
        } catch (ReflectiveOperationException e) {
            failure = e.toString();
            throw new IllegalStateException("Native Jackalope avatar readiness query failed", e);
        }
    }

    public static void closeWardrobe() {
        if (!selectedThroughUi) throw new IllegalStateException("Jackalope not selected through Figura Wardrobe");
        PhysicalInput.key("Escape");
    }

    /** Select only the authored head branch; scripts and native visibility remain untouched. */
    public static void setFiltering(boolean value) {
        resolveHead();
        FiguraSupport.setHideHead(value);
        FiguraSupport.setHidden(headPath, value);
        ClientRuntime.config().figuraFiltering = value;
        ClientRuntime.save();
    }

    /** The last explicitly selected rule remains meaningful evidence after Figura unloads on disconnect. */
    public static String selectedPath() { if (headPath.isEmpty()) resolveHead(); return headPath; }
    public static String selectedHeadPath() { return selectedPath(); }
    public static String searchTerm() { return "model/whole/body/head"; }
    private static boolean hasStudio() { return ModList.get().isLoaded("viewpointstudio"); }
    public static long filteredCount() { return hasStudio() ? FiguraSupport.filteredPartCount() : 0; }
    public static long hookCount() { return hasStudio() ? FiguraSupport.hookInvocationCount() : 0; }

    /** Direct read of Better Combat's active attack layer, independent of camera perspective. */
    public static boolean attackActive() { return Boolean.TRUE.equals(attackState().get("active")); }

    public static double attackProgress() {
        Object progress = attackState().get("progress");
        return progress instanceof Number number ? number.doubleValue() : -1;
    }

    public static Map<String, Object> attackState() {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("active", false);
        state.put("progress", -1.0);
        Object player = Minecraft.getInstance().player;
        if (player == null) return state;
        try {
            if (attackStackField == null || !attackStackField.getDeclaringClass().isInstance(player)) {
                attackStackField = findAttackStack(player.getClass());
                if (attackStackField == null) throw new NoSuchFieldException("Better Combat AttackAnimationSubStack");
                attackStackField.setAccessible(true);
            }
            Object stack = attackStackField.get(player);
            Object base = stack.getClass().getField("base").get(stack);
            Object animation = base.getClass().getMethod("getAnimation").invoke(base);
            if (animation == null) return state;
            Class<?> animationApi = Class.forName("dev.kosmx.playerAnim.api.layered.IAnimation");
            boolean active = (boolean) animationApi.getMethod("isActive").invoke(animation);
            state.put("active", active);
            state.put("identity", System.identityHashCode(animation));
            state.put("class", animation.getClass().getName());
            Class<?> keyframe = Class.forName("dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer");
            if (keyframe.isInstance(animation)) {
                int tick = (int) keyframe.getMethod("getCurrentTick").invoke(animation);
                int stopTick = (int) keyframe.getMethod("getStopTick").invoke(animation);
                Object data = keyframe.getMethod("getData").invoke(animation);
                int beginTick = data.getClass().getField("beginTick").getInt(data);
                int endTick = data.getClass().getField("endTick").getInt(data);
                state.put("tick", tick);
                state.put("beginTick", beginTick);
                state.put("endTick", endTick);
                state.put("stopTick", stopTick);
                state.put("animationName", String.valueOf(data.getClass().getMethod("getName").invoke(data)));
                state.put("progress", Math.max(0, Math.min(1, (tick - beginTick) / (double) Math.max(1, endTick - beginTick))));
                state.put("firstPersonMode", String.valueOf(keyframe.getMethod("getFirstPersonMode", float.class).invoke(animation, 0f)));
            }
            return state;
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Could not observe the exact Better Combat attack layer", e);
        }
    }

    public static Map<String, Object> describe() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("scope", "User-authorized Jackalope Purple.zip; unchanged original models, textures and Lua loaded through native Figura Wardrobe input");
        data.put("archiveSha256", ARCHIVE_SHA256);
        data.put("sourceFilesSha256", new LinkedHashMap<>(SOURCE_FILES));
        data.put("selectedThroughNativeWardrobe", selectedThroughUi);
        data.put("explicitSelectionGeneration", selectionGeneration);
        data.put("selectionStartedWithAvatar", startedWithAvatar);
        data.put("selectionStartedWithMatchingLoaderPath", startedWithMatchingLoaderPath);
        data.put("nativeAvatarReplacedAfterClick", replacedAfterClick);
        data.put("wardrobeClickAttempts", clickAttempts);
        data.put("error", failure);
        data.put("avatarContentHash", hasStudio() ? FiguraSupport.currentAvatarKey() : "Studio absent: original source-file hashes identify this control avatar");
        data.put("support", hasStudio() ? FiguraSupport.status() : "Studio absent by design");
        data.put("scriptedCamera", hasStudio() ? FiguraSupport.hasScriptedCamera() : null);
        data.put("headSelectionPath", headPath);
        data.put("parts", hasStudio() ? FiguraSupport.listCurrentParts() : new ArrayList<>(visibility().keySet()));
        data.put("filterHookCalls", hookCount());
        data.put("filteredParts", filteredCount());
        data.put("attack", attackState());
        data.put("scriptVisibilityNote", "Original SquAPI and lib_applies scripts intentionally change body/head/arm visibility by render context; cross-context equality is not a valid assertion.");
        Object avatar = get();
        data.put("loadedAvatarPresent", avatar != null);
        data.put("disconnectBehavior", "Native Figura presence is recorded after leaving and reconnecting; this fixture only reselects when the driver explicitly opens Wardrobe and clicks again.");
        if (avatar != null) {
            try {
                requireHealthy(avatar);
                Class<?> type = avatar.getClass();
                data.put("name", type.getField("name").get(avatar));
                data.put("authors", type.getField("authors").get(avatar));
                data.put("loaded", type.getField("loaded").getBoolean(avatar));
                data.put("luaRuntimePresent", type.getField("luaRuntime").get(avatar) != null);
                data.put("scriptError", type.getField("scriptError").getBoolean(avatar));
                data.put("lastRenderContext", String.valueOf(type.getField("renderMode").get(avatar)));
                data.put("noPermissions", String.valueOf(type.getField("noPermissions").get(avatar)));
                CompoundTag nbt = (CompoundTag) type.getField("nbt").get(avatar);
                data.put("loadedScriptNames", new ArrayList<>(nbt.getCompound("scripts").getAllKeys()));
                data.put("loadedAnimationCount", nbt.getList("animations", Tag.TAG_COMPOUND).size());
            } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        data.put("modelVisibility", visibility());
        data.put("allPartsNativeVisibility", nativeVisibility());
        data.put("nativePartCount", nativeVisibility().size());
        return data;
    }

    /** Read-only snapshot; compare only frames with equivalent native script render contexts. */
    public static Map<String, Boolean> visibility() {
        Map<String, Boolean> values = new LinkedHashMap<>();
        Object avatar = get();
        if (avatar == null) return values;
        try {
            requireHealthy(avatar);
            Object renderer = avatar.getClass().getField("renderer").get(avatar);
            if (renderer == null) return values;
            Object root = renderer.getClass().getField("root").get(renderer);
            if (root != null) readVisibility(root, "", values, 0);
            return values;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    /** Every native node, including repeated sibling names, gets an indexed identity within the unchanged tree. */
    public static Map<String, Boolean> nativeVisibility() {
        Map<String, Boolean> values = new LinkedHashMap<>();
        Object avatar = get();
        if (avatar == null) return values;
        try {
            requireHealthy(avatar);
            Object renderer = avatar.getClass().getField("renderer").get(avatar);
            if (renderer == null) return values;
            Object root = renderer.getClass().getField("root").get(renderer);
            if (root != null) readIndexedVisibility(root, "0", values, 0);
            return values;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    private static void readIndexedVisibility(Object part, String index, Map<String, Boolean> values, int depth)
            throws ReflectiveOperationException {
        if (depth > 128 || values.size() >= 8192) throw new IllegalStateException("Unexpected native avatar hierarchy size");
        Class<?> type = part.getClass();
        Object customization = type.getField("customization").get(part);
        values.put(index + ":" + type.getField("name").get(part), customization.getClass().getField("visible").getBoolean(customization));
        List<?> children = (List<?>) type.getField("children").get(part);
        for (int i = 0; i < children.size(); i++) readIndexedVisibility(children.get(i), index + "/" + i, values, depth + 1);
    }

    private static void resolveHead() {
        List<String> paths = visibility().keySet().stream()
                .filter(path -> path.endsWith(HEAD_SUFFIX)).toList();
        if (paths.size() != 1) throw new IllegalStateException("Expected exactly one authored Jackalope head branch, got " + paths);
        headPath = paths.getFirst();
    }

    private static void requireHealthy(Object avatar) throws ReflectiveOperationException {
        if (avatar.getClass().getField("scriptError").getBoolean(avatar)) {
            Object error = avatar.getClass().getField("errorText").get(avatar);
            failure = error instanceof Component component ? component.getString() : String.valueOf(error);
            throw new IllegalStateException("Original Jackalope Lua failed: " + failure);
        }
    }

    private static Object get() {
        if (loadedAvatar == null || owner == null) return null;
        try { return loadedAvatar.invoke(null, owner); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    private static Field findAttackStack(Class<?> type) {
        for (Class<?> cursor = type; cursor != null; cursor = cursor.getSuperclass()) {
            for (Field field : cursor.getDeclaredFields())
                if (field.getType().getName().equals("net.bettercombat.client.animation.AttackAnimationSubStack")) return field;
        }
        return null;
    }

    private static AbstractWidget findAvatarButton(GuiEventListener listener, int depth) throws ReflectiveOperationException {
        if (depth > 12) return null;
        if (listener.getClass().getName().equals("org.figuramc.figura.gui.widgets.avatar.AvatarWidget")) {
            Field avatarField = listener.getClass().getSuperclass().getDeclaredField("avatar");
            avatarField.setAccessible(true);
            Object avatarPath = avatarField.get(listener);
            Path actualPath = (Path) avatarPath.getClass().getMethod("getPath").invoke(avatarPath);
            boolean expected = actualPath.toAbsolutePath().normalize().equals(selectedFolder);
            if (expected) {
                Field button = listener.getClass().getSuperclass().getDeclaredField("button");
                button.setAccessible(true);
                return (AbstractWidget) button.get(listener);
            }
        }
        if (listener instanceof ContainerEventHandler container) {
            for (GuiEventListener child : container.children()) {
                AbstractWidget found = findAvatarButton(child, depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void readVisibility(Object part, String parent, Map<String, Boolean> values, int depth)
            throws ReflectiveOperationException {
        if (depth > 128 || values.size() >= 8192) throw new IllegalStateException("Unexpected Jackalope model hierarchy size");
        Class<?> type = part.getClass();
        String path = parent + "/" + type.getField("name").get(part);
        Object customization = type.getField("customization").get(part);
        values.put(path, customization.getClass().getField("visible").getBoolean(customization));
        for (Object child : (List<?>) type.getField("children").get(part)) readVisibility(child, path, values, depth + 1);
    }

    private static int countNativeParts(Object part, int depth) throws ReflectiveOperationException {
        if (depth > 128) throw new IllegalStateException("Unexpected native avatar hierarchy depth");
        int count = 1;
        for (Object child : (List<?>) part.getClass().getField("children").get(part)) {
            count += countNativeParts(child, depth + 1);
            if (count > 8192) throw new IllegalStateException("Unexpected native avatar hierarchy size");
        }
        return count;
    }

    private static void extractVerified(Path archive, Path directory) throws IOException {
        String actual = sha256(Files.readAllBytes(archive));
        if (!ARCHIVE_SHA256.equals(actual)) throw new IllegalStateException("Authorized Jackalope archive SHA-256 mismatch");
        Path root = directory.toAbsolutePath().normalize();
        Files.createDirectories(root);
        long total = 0;
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (!entry.getName().startsWith("Jackalope/") || entry.getName().contains("\\"))
                    throw new IOException("Unexpected avatar archive path");
                Path target = root.resolve(entry.getName()).normalize();
                if (!target.startsWith(root)) throw new IOException("Avatar entry leaves its hosted folder");
                if (entry.isDirectory()) { Files.createDirectories(target); continue; }
                byte[] bytes;
                try (var stream = zip.getInputStream(entry)) { bytes = stream.readNBytes(4_000_001); }
                total += bytes.length;
                if (bytes.length > 4_000_000 || total > 8_000_000) throw new IOException("Unexpected avatar archive size");
                String hash = sha256(bytes);
                SOURCE_FILES.put(entry.getName(), hash);
                Files.createDirectories(target.getParent());
                if (Files.exists(target)) {
                    if (!hash.equals(sha256(Files.readAllBytes(target)))) throw new IOException("Refusing to overwrite an existing avatar file");
                } else Files.write(target, bytes);
            }
        }
    }

    private static String sha256(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
