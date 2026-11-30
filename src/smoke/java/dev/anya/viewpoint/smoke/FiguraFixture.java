package dev.anya.viewpoint.smoke;

import dev.anya.viewpoint.client.ClientRuntime;
import dev.anya.viewpoint.integration.FiguraSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Original plain-block avatar used only by the hosted smoke driver, never shipped in the mod. */
public final class FiguraFixture {
    private static Method loadedAvatar;
    private static UUID owner;
    private static String failure = "";
    private static String blockerPath = "";

    private FiguraFixture() {}

    public static void begin() {
        try {
            var mc = Minecraft.getInstance();
            if (mc.player == null) throw new IllegalStateException("No client player for Figura fixture");
            owner = mc.player.getUUID();
            Class<?> manager = Class.forName("org.figuramc.figura.avatar.AvatarManager");
            loadedAvatar = manager.getMethod("getLoadedAvatar", UUID.class);
            manager.getMethod("setAvatar", UUID.class, CompoundTag.class).invoke(null, owner, avatar());
            failure = "";
        } catch (ReflectiveOperationException | java.io.IOException | RuntimeException e) {
            failure = e.toString();
            throw new IllegalStateException("Could not load the original Figura smoke avatar", e);
        }
    }

    public static boolean ready() {
        Object avatar = get();
        if (avatar == null) return false;
        try {
            return avatar.getClass().getField("loaded").getBoolean(avatar)
                    && avatar.getClass().getField("renderer").get(avatar) != null
                    && !FiguraSupport.currentAvatarKey().isEmpty()
                    && FiguraSupport.listCurrentParts().size() >= 9;
        } catch (ReflectiveOperationException e) { failure = e.toString(); return false; }
    }

    /** Keep the blocker in the avatar; only its local first-person filter changes. */
    public static void setFiltering(boolean value) {
        List<FiguraSupport.PartChoice> parts = FiguraSupport.listCurrentParts();
        blockerPath = parts.stream().map(FiguraSupport.PartChoice::path)
                .filter(path -> path.endsWith("/ViewBlocker")).findFirst()
                .orElseThrow(() -> new IllegalStateException("Original fixture blocker was not loaded"));
        FiguraSupport.setHideHead(value);
        FiguraSupport.setHidden(blockerPath, value);
        ClientRuntime.config().figuraFiltering = value;
    }

    public static long filteredCount() { return FiguraSupport.filteredPartCount(); }
    public static long hookCount() { return FiguraSupport.hookInvocationCount(); }
    public static boolean attackActive() { return FiguraSupport.nativeFirstPersonBodyActive(); }

    public static Map<String, Object> describe() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("scope", "Original synthetic avatar, locally loaded into the real Figura renderer");
        data.put("ready", ready());
        data.put("error", failure);
        data.put("support", FiguraSupport.status());
        data.put("avatarContentHash", FiguraSupport.currentAvatarKey());
        data.put("partCount", FiguraSupport.listCurrentParts().size());
        data.put("blockerPath", blockerPath);
        data.put("filterHookCalls", hookCount());
        data.put("filteredParts", filteredCount());
        data.put("nativeFirstPersonAnimationActive", attackActive());
        data.put("modelVisibility", visibility());
        return data;
    }

    /** Snapshot unchanged native visibility to prove Studio does not mutate avatar model state. */
    public static Map<String, Boolean> visibility() {
        Map<String, Boolean> result = new LinkedHashMap<>();
        Object avatar = get();
        if (avatar == null) return result;
        try {
            Object renderer = avatar.getClass().getField("renderer").get(avatar);
            if (renderer == null) return result;
            Object root = renderer.getClass().getField("root").get(renderer);
            if (root != null) readVisibility(root, "", result, 0);
        } catch (ReflectiveOperationException e) { failure = e.toString(); }
        return result;
    }

    private static void readVisibility(Object part, String parent, Map<String, Boolean> values, int depth)
            throws ReflectiveOperationException {
        if (depth > 20) return;
        Class<?> type = part.getClass();
        String path = parent + "/" + type.getField("name").get(part);
        Object customization = type.getField("customization").get(part);
        values.put(path, customization.getClass().getField("visible").getBoolean(customization));
        for (Object child : (List<?>) type.getField("children").get(part))
            readVisibility(child, path, values, depth + 1);
    }

    private static Object get() {
        if (loadedAvatar == null || owner == null) return null;
        try { return loadedAvatar.invoke(null, owner); }
        catch (ReflectiveOperationException e) { failure = e.toString(); return null; }
    }

    private static CompoundTag avatar() throws java.io.IOException {
        CompoundTag avatar = new CompoundTag();
        CompoundTag metadata = new CompoundTag();
        metadata.putString("name", "Studio original geometry fixture");
        metadata.putString("authors", "Viewpoint Studio test fixture");
        metadata.putString("ver", "0.1.6");
        metadata.putString("id", "viewpointstudio-original-fixture-v1");
        avatar.put("metadata", metadata);

        CompoundTag models = group("models", "None", 0, 0, 0);
        CompoundTag studio = group("StudioFixture", "None", 0, 0, 0);
        child(models, studio);
        CompoundTag head = group("Head", "Head", 0, 24, 0);
        child(head, cube("HeadCube", -4.5f, 24, -4.5f, 4.5f, 33, 4.5f, 0));
        child(studio, head);
        CompoundTag body = group("Body", "Body", 0, 24, 0);
        child(body, cube("Torso", -4.3f, 12, -2.3f, 4.3f, 24, 2.3f, 1));
        child(studio, body);
        CompoundTag left = group("LeftArm", "LeftArm", 5, 22, 0);
        child(left, cube("LeftSleeve", 4, 12, -2, 8, 24, 2, 2));
        child(studio, left);
        CompoundTag right = group("RightArm", "RightArm", -5, 22, 0);
        child(right, cube("RightSleeve", -8, 12, -2, -4, 24, 2, 2));
        child(studio, right);
        CompoundTag legs = group("Legs", "None", 0, 12, 0);
        child(legs, cube("LeftLeg", 0.1f, 0, -2, 3.9f, 12, 2, 3));
        child(legs, cube("RightLeg", -3.9f, 0, -2, -0.1f, 12, 2, 3));
        child(studio, legs);
        // A deliberately conspicuous broad visor, independent of vanilla head visibility.
        // It stays visible in third person and is a real mesh, not a screenshot overlay.
        child(studio, cube("ViewBlocker", -12, 22, -16, 12, 33, -14, 4));
        avatar.put("models", models);

        CompoundTag textures = new CompoundTag();
        CompoundTag source = new CompoundTag();
        ListTag data = new ListTag();
        int[] colors = {0xffffa4c9, 0xff8acbe8, 0xfff4e3ef, 0xff51588c, 0xffff384f};
        for (int index = 0; index < colors.length; index++) {
            String name = "fixture_" + index;
            BufferedImage texture = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 2; y++) for (int x = 0; x < 2; x++) texture.setRGB(x, y, colors[index]);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(texture, "png", bytes);
            source.putByteArray(name, bytes.toByteArray());
            CompoundTag entry = new CompoundTag(); entry.putString("d", name); data.add(entry);
        }
        textures.put("src", source); textures.put("data", data); avatar.put("textures", textures);
        return avatar;
    }

    private static CompoundTag group(String name, String parentType, float x, float y, float z) {
        CompoundTag part = new CompoundTag();
        part.putString("name", name); part.putString("pt", parentType); part.put("piv", floats(x, y, z));
        part.put("chld", new ListTag());
        return part;
    }

    private static void child(CompoundTag parent, CompoundTag child) {
        ((ListTag) parent.get("chld")).add(child);
    }

    private static CompoundTag cube(String name, float x0, float y0, float z0, float x1, float y1, float z1, int texture) {
        CompoundTag part = group(name, "None", 0, 0, 0);
        part.put("f", floats(x0, y0, z0)); part.put("t", floats(x1, y1, z1));
        CompoundTag faces = new CompoundTag();
        for (String direction : List.of("n", "s", "e", "w", "u", "d")) {
            CompoundTag face = new CompoundTag();
            face.putShort("tex", (short) texture); face.put("uv", floats(0, 0, 1, 1)); faces.put(direction, face);
        }
        part.put("cube_data", faces);
        return part;
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) list.add(FloatTag.valueOf(value));
        return list;
    }
}
