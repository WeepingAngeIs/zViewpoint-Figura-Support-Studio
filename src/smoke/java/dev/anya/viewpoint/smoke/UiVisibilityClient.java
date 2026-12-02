package dev.anya.viewpoint.smoke;

import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import dev.anya.viewpoint.client.ClientKeys;
import dev.anya.viewpoint.client.ClientRuntime;
import dev.anya.viewpoint.client.CycleScreen;
import dev.anya.viewpoint.client.FiguraScreen;
import dev.anya.viewpoint.client.StudioScreen;
import dev.anya.viewpoint.core.CameraMode;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/** Hosted UI-only player path; no native-owner collision or combat-matrix rerun. */
public final class UiVisibilityClient {
    private record Step(String name, BooleanSupplier ready, Runnable action) { }
    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<Map<String, Object>> CHECKS = new ArrayList<>(), CAPTURES = new ArrayList<>();
    private static final Map<String, Object> REPORT = new LinkedHashMap<>();
    private static int step, age;
    private static long started, stepStarted, frames, captureAfter, preFrame;
    private static boolean initialized, finished, disconnectExpected, captureUi;
    private static String captureName, captureScope, preTime;
    private static NativeImage preWorld;
    private static Map<String, Object> originalConfig;
    private static Vec3 originalCamera;
    private static float originalYaw, originalPitch;
    private static long worldAtOpen;

    private static Minecraft mc() { return Minecraft.getInstance(); }
    private static Path output() { return mc().gameDirectory.toPath().resolve("evidence"); }
    private static boolean settled(int ticks) { return age >= ticks && captureName == null; }
    private static void add(String name, BooleanSupplier ready, Runnable action) { STEPS.add(new Step(name, ready, action)); }
    private static void waitStep(String name, int ticks, Runnable action) { add(name, () -> settled(ticks), action); }
    private static boolean ownedScreen() { return mc().screen instanceof StudioScreen || mc().screen instanceof CycleScreen || mc().screen instanceof FiguraScreen; }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("viewpointstudio.smoke.uiVisibility") || finished) return;
        try {
            if (!initialized) { initialized = true; initialize(); started = stepStarted = System.nanoTime(); }
            age++;
            if (System.nanoTime() - started > 600_000_000_000L) throw new IllegalStateException("UI client exceeded ten-minute deadline");
            if (step >= STEPS.size()) return;
            Step current = STEPS.get(step);
            if (!disconnectExpected && mc().screen instanceof DisconnectedScreen) throw new IllegalStateException("Unexpected disconnect: " + current.name());
            if (System.nanoTime() - stepStarted > 75_000_000_000L) throw new IllegalStateException("UI step timed out: " + current.name() + "; screen=" + mc().screen);
            if (current.ready().getAsBoolean()) {
                System.out.println("VIEWPOINT_STUDIO_UI_STEP " + step + " " + current.name());
                current.action().run(); step++; age = 0; stepStarted = System.nanoTime();
            }
        } catch (Throwable error) { fail(error); }
    }

    @SubscribeEvent public static void beforeScreen(ScreenEvent.Render.Pre event) {
        if (!initialized || finished || captureName == null || !captureUi || !ownedScreen()) return;
        try {
            if (preWorld != null) preWorld.close();
            event.getGuiGraphics().flush();
            preWorld = Screenshot.takeScreenshot(mc().getMainRenderTarget());
            preFrame = frames + 1; preTime = Instant.now().toString();
        } catch (Throwable error) { fail(error); }
    }

    @SubscribeEvent public static void rendered(RenderFrameEvent.Post event) {
        frames++;
        if (!initialized || finished || captureName == null || frames < captureAfter) return;
        try (NativeImage pixels = Screenshot.takeScreenshot(mc().getMainRenderTarget())) {
            // Keep the original failed frame too; assertions must not erase visual evidence.
            Map<String, Object> row = save(pixels, captureName, captureScope, captureUi ? "after-screen-overlay" : "gameplay", Map.of(), Instant.now().toString());
            if (captureUi) {
                require(ownedScreen() && preWorld != null && preFrame == frames, "Missing same-frame original world reference");
                String worldName = captureName.replace(".png", "-world-before-overlay.png");
                save(preWorld, worldName, "Original framebuffer immediately before this Viewpoint screen draws", "before-screen-overlay", Map.of("pairedUiImage", "screenshots/" + captureName), preTime);
                row.put("worldReference", "screenshots/" + worldName);
                row.put("outsidePanel", compareWorldMargins(preWorld, pixels));
                row.put("widgets", widgetBounds());
            } else require(mc().screen == null, "Gameplay reference has an unexpected screen");
            captureName = captureScope = null;
            if (preWorld != null) { preWorld.close(); preWorld = null; }
            write("RUNNING", null);
        } catch (Throwable error) { fail(error); }
    }

    private static void initialize() {
        PackagedArtifact.hostedOnly();
        REPORT.put("loadedArtifact", PackagedArtifact.verify());
        REPORT.put("scenario", System.getProperty("viewpointstudio.smoke.scenario"));
        REPORT.put("loadedIntegrations", PackagedArtifact.integrations()); REPORT.put("loadedIntegrationFiles", integrationFiles());
        REPORT.put("minecraft", ModList.get().getModContainerById("minecraft").orElseThrow().getModInfo().getVersion().toString());
        REPORT.put("neoforge", ModList.get().getModContainerById("neoforge").orElseThrow().getModInfo().getVersion().toString());
        REPORT.put("java", System.getProperty("java.runtime.version"));
        REPORT.put("commit", System.getenv("GITHUB_SHA")); REPORT.put("runId", System.getenv("GITHUB_RUN_ID"));
        REPORT.put("captureMethod", "Original framebuffer before ScreenEvent.Render and after the same rendered frame; no screenshot edits or generated imagery");
        REPORT.put("inputMethod", "Native F9 entry, XTEST clicks, typing, wheel, Escape/Done and window resize; GUI scale and original generated scene are fixture setup");
        REPORT.put("scope", "Viewpoint-owned UI only, with unchanged exact Figura/Better Combat and all three retained camera JARs. No collision, combat-matrix, cap or reconnect rerun.");
        REPORT.put("checks", CHECKS); REPORT.put("screenshots", CAPTURES);
        for (String id : List.of("figura", "bettercombat", "playeranimator", "figura_bettercombatpal_compat", "shouldersurfing", "ssrcamerafixes", "zume"))
            require(ModList.get().isLoaded(id), "Required exact retained integration absent: " + id);
        add("join through the player connection entry point", () -> mc().screen instanceof TitleScreen && mc().getOverlay() == null, () -> {
            ClientKeys.SETTINGS.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F9)); KeyMapping.resetMapping();
            long matches = java.util.Arrays.stream(mc().options.keyMappings).filter(k -> k.saveString().equals(ClientKeys.SETTINGS.saveString())).count();
            require(matches == 1, "Disposable settings key conflicts with another mapping");
            REPORT.put("settingsFixtureBinding", ClientKeys.SETTINGS.getTranslatedKeyMessage().getString());
            mc().options.pauseOnLostFocus = false; mc().options.joinedFirstServer = true;
            mc().getTutorial().setStep(TutorialSteps.NONE); mc().options.guiScale().set(2); mc().resizeDisplay();
            ServerData data = new ServerData("Disposable Viewpoint UI", "127.0.0.1:25565", ServerData.Type.OTHER);
            ConnectScreen.startConnecting(new TitleScreen(), mc(), ServerAddress.parseString(data.ip), data, false, null);
        });
        add("select the authorized original avatar", () -> mc().level != null && mc().player != null && settled(45), () -> {
            PhysicalInput.focus(); command("scene open"); RealAvatarFixture.begin();
        });
        add("verify native Wardrobe selection", () -> settled(15) && RealAvatarFixture.ready(), () -> {
            REPORT.put("avatarFixture", RealAvatarFixture.describe()); RealAvatarFixture.closeWardrobe();
        });
        waitStep("record actual player reference", 30, () -> {
            require(mc().screen == null, "Wardrobe did not close through native input");
            originalConfig = configState(); originalCamera = camera(); originalYaw = mc().player.getYRot(); originalPitch = mc().player.getXRot();
            require(!ClientRuntime.isActive() && ClientRuntime.warning().contains("shouldersurfing") && ClientRuntime.warning().contains("zume"), "Original camera owners were not retained");
            capture("00-gameplay-before.png", "Original connected player before opening Viewpoint settings");
        });
        exercise("normal", 2, 1280, 800, false);
        waitStep("native compact window resize", 8, () -> { PhysicalInput.resize(1280, 720); mc().options.guiScale().set(3); mc().resizeDisplay(); });
        waitStep("settle native compact viewport", 20, () -> requireSize(3, 1280, 720));
        exercise("compact", 3, 1280, 720, true);
        waitStep("verify preserved configuration and healthy original model", 20, () -> {
            require(originalConfig.equals(configState()), "UI round trip changed retained camera or filter preferences");
            require(camera().distanceTo(originalCamera) < .001 && mc().player.getYRot() == originalYaw && mc().player.getXRot() == originalPitch, "UI input changed the native player/camera pose");
            require(ClientRuntime.serverCap().isEmpty() && !ClientRuntime.isActive(), "UI round trip changed camera ownership or connection policy");
            REPORT.put("avatarFixtureFinal", RealAvatarFixture.describe());
            check("preserved-camera-and-preferences", "Native clicks were observed and restored; retained native camera position/orientation and configuration are unchanged after both UI paths.");
        });
        waitStep("finish only the UI fixture server", 8, () -> { disconnectExpected = true; command("finish"); });
        waitStep("complete UI verification", 15, UiVisibilityClient::finish);
    }

    private static void exercise(String label, int scale, int width, int height, boolean closeWithButton) {
        waitStep(label + " native settings entry", 8, () -> { PhysicalInput.key("F9"); worldAtOpen = mc().level.getGameTime(); });
        waitStep(label + " settings world visibility", 16, () -> {
            requireSize(scale, width, height); require(mc().screen instanceof StudioScreen, "F9 did not reach Viewpoint settings");
            require(!button("Previous").active, "Settings did not start at the first page");
            capture(label + "-01-settings.png", label + " settings, readable local backing and untouched world margins");
        });
        waitStep(label + " native body preference click", 8, () -> click("Visible first-person body:"));
        waitStep(label + " verify body click and restore", 8, () -> {
            require(ClientRuntime.config().visibleBody != (boolean) originalConfig.get("visibleBody"), "Body preference did not respond to native click");
            click("Visible first-person body:");
        });
        waitStep(label + " native settings wheel", 8, () -> { PhysicalInput.moveAway(); PhysicalInput.scroll(true); });
        waitStep(label + " capture scrolled settings", 12, () -> {
            require(button("Previous").active, "Native wheel did not scroll the settings list");
            capture(label + "-02-settings-scrolled.png", label + " settings after a native mouse-wheel event");
        });
        waitStep(label + " restore first settings page", 8, () -> PhysicalInput.scroll(false));
        navigateSettings(label + " open cycle by native button", "Configure perspective cycle");
        waitStep(label + " native cycle choice click", 10, () -> { require(mc().screen instanceof CycleScreen, "Cycle button did not open its screen"); click(CameraMode.SHOULDER.label()); });
        waitStep(label + " capture cycle and restore choice", 10, () -> {
            require(!ClientRuntime.config().cycle.contains(CameraMode.SHOULDER), "Cycle choice did not respond to native input");
            capture(label + "-03-cycle.png", label + " perspective editor after a native choice click");
        });
        waitStep(label + " restore cycle membership", 8, () -> click(CameraMode.SHOULDER.label()));
        waitStep(label + " native cycle Done", 8, () -> click("Done"));
        navigateSettings(label + " open Figura editor by native button", "Figura: choose hidden parts");
        waitStep(label + " native avatar part search", 10, () -> {
            require(mc().screen instanceof FiguraScreen, "Figura button did not open Viewpoint's editor");
            PhysicalInput.click(search()); PhysicalInput.text("horns");
        });
        waitStep(label + " verify search and click filter", 15, () -> {
            require(search().getValue().equals("horns"), "Native part search lost typed input");
            require(!button("↑").active && button("↓").active, "Search results are not a pageable first page");
            click("Local filter:");
        });
        waitStep(label + " capture avatar editor", 10, () -> {
            require(!ClientRuntime.config().figuraFiltering, "Filter button did not respond to native click");
            capture(label + "-04-figura-search.png", label + " own Figura editor after native search and local-filter click");
        });
        waitStep(label + " restore local filter", 8, () -> click("Local filter:"));
        waitStep(label + " native avatar list wheel", 8, () -> { PhysicalInput.moveAway(); PhysicalInput.scroll(true); });
        waitStep(label + " capture scrolled avatar list", 12, () -> {
            require(button("↑").active && search().getValue().equals("horns"), "Native avatar-list scroll or search state failed");
            capture(label + "-05-figura-scrolled.png", label + " own Figura editor after native list scrolling");
        });
        waitStep(label + " native avatar Done", 8, () -> click("Done"));
        waitStep(label + " close settings through native input", 10, () -> {
            require(mc().screen instanceof StudioScreen, "Figura Done lost the parent settings screen");
            if (closeWithButton) click("Done"); else PhysicalInput.key("Escape");
        });
        waitStep(label + " verify returned player", 15, () -> {
            require(mc().screen == null, "Settings did not close to the connected player");
            require(mc().level.getGameTime() > worldAtOpen + 20, "Connected world did not advance while the menus were open");
            require(originalConfig.equals(configState()), "Native UI round trip did not restore preferences");
            capture(label + "-06-gameplay-after.png", label + " original player view after closing settings");
            check(label + "-native-ui", "Settings, cycle and own Figura screen exercised with native clicks, typed search, wheel and close; connected world kept advancing.");
        });
    }

    private static void navigateSettings(String name, String prefix) {
        add(name, () -> {
            if (!settled(8)) return false;
            require(mc().screen instanceof StudioScreen, "Expected the parent Studio settings screen");
            if (findButton(prefix) != null) return true;
            if (age % 10 == 0) { require(button("Next").active, "Requested setting is unavailable: " + prefix); click("Next"); }
            return false;
        }, () -> click(prefix));
    }
    private static Button findButton(String prefix) {
        if (mc().screen == null) return null;
        for (var child : mc().screen.children()) if (child instanceof Button b && b.visible && b.getMessage().getString().startsWith(prefix)) return b;
        return null;
    }
    private static Button button(String prefix) { Button b = findButton(prefix); require(b != null, "Missing native button: " + prefix); return b; }
    private static void click(String prefix) { PhysicalInput.click(button(prefix)); }
    private static EditBox search() {
        for (var child : mc().screen.children()) if (child instanceof EditBox edit) return edit;
        throw new IllegalStateException("No native search field");
    }
    private static List<Map<String, Object>> widgetBounds() {
        require(ownedScreen(), "Not a Viewpoint-owned screen");
        List<AbstractWidget> widgets = new ArrayList<>(); List<Map<String, Object>> result = new ArrayList<>();
        for (var child : mc().screen.children()) if (child instanceof AbstractWidget w && w.visible) {
            require(w.getX() >= mc().screen.width * .09 && w.getX() + w.getWidth() <= mc().screen.width * .91,
                    "Control leaves insufficient visible world margin: " + w.getMessage().getString());
            require(w.getY() >= 0 && w.getY() + w.getHeight() <= mc().screen.height, "Control lies outside viewport");
            require(mc().font.width(w.getMessage()) <= w.getWidth() - 8, "Control label exceeds its readable bounds: " + w.getMessage().getString());
            for (AbstractWidget other : widgets)
                require(!(w.getX() < other.getX() + other.getWidth() && w.getX() + w.getWidth() > other.getX()
                        && w.getY() < other.getY() + other.getHeight() && w.getY() + w.getHeight() > other.getY()), "Overlapping native controls");
            widgets.add(w);
            result.add(Map.of("label", w.getMessage().getString(), "x", w.getX(), "y", w.getY(), "width", w.getWidth(), "height", w.getHeight(), "active", w.active));
        }
        return result;
    }
    private static List<Map<String, Object>> compareWorldMargins(NativeImage before, NativeImage after) {
        require(before.getWidth() == after.getWidth() && before.getHeight() == after.getHeight(), "Framebuffer changed size during UI capture");
        List<Map<String, Object>> sides = new ArrayList<>();
        int width = after.getWidth(), height = after.getHeight(), band = width * 6 / 100;
        for (int side = 0; side < 2; side++) {
            int x0 = side == 0 ? 8 : width - band, x1 = side == 0 ? band : width - 8;
            int samples = 0, different = 0, low = 255, high = 0; HashSet<Integer> colors = new HashSet<>();
            for (int y = height * 44 / 100; y < height * 86 / 100; y += 2) for (int x = x0; x < x1; x += 2) {
                int a = before.getPixelRGBA(x, y) & 0xFFFFFF, b = after.getPixelRGBA(x, y) & 0xFFFFFF;
                samples++; if (a != b) different++; colors.add(a);
                int light = ((a & 255) + ((a >> 8) & 255) + ((a >> 16) & 255)) / 3;
                low = Math.min(low, light); high = Math.max(high, light);
            }
            require(colors.size() >= 8 && high - low >= 20, "Reference margin does not contain recognizable world contrast");
            require(different <= samples / 1000, "Viewpoint UI changed world pixels outside its panel: side=" + side + ", changed=" + different + "/" + samples);
            sides.add(Map.of("side", side == 0 ? "left" : "right", "samples", samples, "differentPixels", different,
                    "referenceColors", colors.size(), "referenceLuminanceRange", high - low, "x0", x0, "x1", x1));
        }
        check("world-margins-" + captureName, "Same rendered frame retains unchanged, contrasting world pixels in both outside margins.");
        return sides;
    }
    private static Map<String, Object> configState() {
        var c = ClientRuntime.config(); Map<String, Object> state = new LinkedHashMap<>();
        state.put("enabled", c.enabled); state.put("visibleBody", c.visibleBody); state.put("figuraFiltering", c.figuraFiltering);
        state.put("requestedDistance", c.requestedDistance); state.put("shoulderOffset", c.shoulderOffset); state.put("verticalOffset", c.verticalOffset);
        state.put("rightShoulder", c.rightShoulder); state.put("transitionSeconds", c.transitionSeconds); state.put("zoomSpeed", c.zoomSpeed);
        state.put("alignShoulderCrosshair", c.alignShoulderCrosshair); state.put("cycle", c.cycle.stream().map(Enum::name).toList()); return state;
    }
    private static Map<String, Object> integrationFiles() {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String id : PackagedArtifact.integrations().keySet()) try {
            Path file = ModList.get().getModFileById(id).getFile().getFilePath();
            require(Files.isRegularFile(file), "Integration is not its original packaged JAR");
            result.put(id, Map.of("filename", file.getFileName().toString(), "bytes", Files.size(file), "sha256", sha(file)));
        } catch (Exception e) { throw new IllegalStateException(e); }
        return result;
    }
    private static void requireSize(int scale, int width, int height) {
        require(mc().getWindow().getWidth() == width && mc().getWindow().getHeight() == height && mc().getWindow().getGuiScale() == scale,
                "Unexpected native viewport: " + mc().getWindow().getWidth() + "x" + mc().getWindow().getHeight() + ", scale " + mc().getWindow().getGuiScale());
    }
    private static void capture(String name, String scope) {
        require(captureName == null, "Previous capture remains pending"); PhysicalInput.moveAway();
        captureName = name; captureScope = scope; captureAfter = frames + 3; captureUi = ownedScreen();
    }
    private static Map<String, Object> save(NativeImage pixels, String name, String scope, String stage, Map<String, Object> extra, String capturedUtc) throws Exception {
        Path file = output().resolve("screenshots").resolve(name); Files.createDirectories(file.getParent()); pixels.writeToFile(file);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("filename", "screenshots/" + name); row.put("scenario", scope); row.put("captureStage", stage);
        row.put("sha256", sha(file)); row.put("capturedUtc", capturedUtc); row.put("frame", frames);
        row.put("width", pixels.getWidth()); row.put("height", pixels.getHeight()); row.put("guiScale", mc().getWindow().getGuiScale());
        row.put("screen", mc().screen == null ? "in-game" : mc().screen.getClass().getName()); row.put("config", configState());
        row.put("studioActive", ClientRuntime.isActive()); row.put("studioWarning", ClientRuntime.warning());
        row.put("camera", List.of(camera().x, camera().y, camera().z)); row.put("worldGameTime", mc().level.getGameTime()); row.putAll(extra); CAPTURES.add(row);
        return row;
    }
    private static void command(String text) { mc().player.connection.sendCommand("viewpointprobe " + text); }
    private static Vec3 camera() { return mc().gameRenderer.getMainCamera().getPosition(); }
    private static String sha(Path file) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))); }
    private static void require(boolean value, String message) { if (!value) throw new IllegalStateException(message); }
    private static void check(String name, String detail) { CHECKS.add(Map.of("name", name, "status", "PASS", "detail", detail)); }
    private static void write(String status, String error) throws Exception {
        Files.createDirectories(output()); REPORT.put("status", status); REPORT.put("lastStep", step < STEPS.size() ? STEPS.get(step).name() : "finished");
        if (error != null) REPORT.put("error", error);
        Files.writeString(output().resolve("client.json"), new GsonBuilder().setPrettyPrinting().create().toJson(REPORT));
    }
    private static void finish() { try { write("PASS", null); finished = true; mc().stop(); } catch (Throwable error) { fail(error); } }
    private static void fail(Throwable error) {
        if (finished) return; finished = true;
        if (preWorld != null) { preWorld.close(); preWorld = null; }
        error.printStackTrace(); try { write("FAIL", error.toString()); } catch (Exception ignored) { }
        mc().stop();
    }
}
