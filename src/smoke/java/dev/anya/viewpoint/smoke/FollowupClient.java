package dev.anya.viewpoint.smoke;

import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import dev.anya.viewpoint.client.ClientKeys;
import dev.anya.viewpoint.client.ClientRuntime;
import dev.anya.viewpoint.integration.FiguraSupport;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/** Targeted hosted follow-up, excluded from the product JAR. No simulated render results. */
public final class FollowupClient {
    private record Step(String name, BooleanSupplier ready, Runnable action) { }
    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<Map<String, Object>> CHECKS = new ArrayList<>();
    private static final List<Map<String, Object>> CAPTURES = new ArrayList<>();
    private static final Map<String, Object> REPORT = new LinkedHashMap<>();
    private static int step, age;
    private static long started, stepStarted, frames, captureAfter, filteredMark;
    private static boolean initialized, finished, disconnectExpected, studio, ssr, zume;
    private static String captureName, captureScope, cameraSet;
    private static BooleanSupplier captureCondition = () -> true;
    private static Map<String, Object> transitionBefore;
    private static Vec3 quietCamera;
    private static double ownerDistance;
    private static double renderedVerticalFov;
    private static boolean ssrFallbackCase, observeFallback, unsafeFrameSaved, temporaryFrameSaved;
    private static String fallbackPhase;
    private static final List<Map<String, Object>> FALLBACK_FRAMES = new ArrayList<>();

    private static Minecraft mc() { return Minecraft.getInstance(); }
    private static Path output() { return mc().gameDirectory.toPath().resolve("evidence"); }
    private static boolean settled(int ticks) { return age >= ticks && captureName == null; }
    private static void add(String name, BooleanSupplier ready, Runnable action) { STEPS.add(new Step(name, ready, action)); }
    private static void waitStep(String name, int ticks, Runnable action) { add(name, () -> settled(ticks), action); }

    @SubscribeEvent public static void projection(RenderLevelStageEvent event) {
        if (!Boolean.getBoolean("viewpointstudio.smoke.followup") || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        renderedVerticalFov = Math.toDegrees(2 * Math.atan(1.0 / Math.abs(event.getProjectionMatrix().m11())));
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("viewpointstudio.smoke.followup") || finished) return;
        try {
            if (!initialized) { initialized = true; initialize(); started = stepStarted = System.nanoTime(); }
            age++;
            if (System.nanoTime() - started > 660_000_000_000L) throw new IllegalStateException("Follow-up client exceeded deadline");
            if (step >= STEPS.size()) return;
            Step current = STEPS.get(step);
            if (!disconnectExpected && mc().screen instanceof DisconnectedScreen)
                throw new IllegalStateException("Unexpected disconnect during " + current.name());
            if (System.nanoTime() - stepStarted > 75_000_000_000L)
                throw new IllegalStateException("Timed out during " + current.name() + "; capture=" + captureName + "; screen=" + mc().screen);
            if (current.ready().getAsBoolean()) {
                System.out.println("VIEWPOINT_STUDIO_FOLLOWUP_STEP " + step + " " + current.name());
                current.action().run(); step++; age = 0; stepStarted = System.nanoTime();
            }
        } catch (Throwable error) { fail(error); }
    }

    @SubscribeEvent public static void rendered(RenderFrameEvent.Post event) {
        frames++;
        if (initialized && !finished && observeFallback) {
            try { observeFallbackFrame(); } catch (Throwable error) { fail(error); }
        }
        if (!initialized || finished || captureName == null || frames < captureAfter) return;
        try {
            if (!captureCondition.getAsBoolean()) return;
            if (!captureName.contains("wardrobe") && !captureName.contains("settings"))
                require(mc().screen == null, "A gameplay capture was blocked by an unexpected screen: " + mc().screen);
            Path file = output().resolve("screenshots").resolve(captureName);
            Files.createDirectories(file.getParent());
            try (NativeImage pixels = Screenshot.takeScreenshot(mc().getMainRenderTarget())) { pixels.writeToFile(file); }
            Map<String, Object> capture = state();
            capture.put("filename", "screenshots/" + captureName); capture.put("scenario", captureScope);
            capture.put("sha256", sha256(file)); capture.put("capturedUtc", Instant.now().toString());
            capture.put("frame", frames); capture.put("width", mc().getWindow().getWidth()); capture.put("height", mc().getWindow().getHeight());
            capture.put("screen", mc().screen == null ? "in-game" : mc().screen.getClass().getName());
            if (transitionBefore != null) {
                Map<String, Object> after = RealAvatarFixture.attackState();
                require(Boolean.TRUE.equals(after.get("active")) && after.get("identity").equals(transitionBefore.get("identity")),
                        "The perspective transition did not retain the same active Better Combat animation object");
                capture.put("attackBeforePhysicalF5", transitionBefore);
                check("same-active-animation-" + captureName, "A real F5 press changed perspective while the same native Better Combat animation instance remained active.");
                transitionBefore = null;
            }
            CAPTURES.add(capture); captureName = captureScope = null; write("RUNNING", null);
        } catch (Throwable error) { fail(error); }
    }

    private static void initialize() {
        PackagedArtifact.hostedOnly();
        studio = ModList.get().isLoaded("viewpointstudio");
        cameraSet = System.getProperty("viewpointstudio.smoke.cameraFixture", "none");
        String scenario = System.getProperty("viewpointstudio.smoke.scenario", "");
        ssrFallbackCase = scenario.equals("beta2-ssr-fallback-off") || scenario.equals("beta2-ssr-fallback-on");
        ssr = ModList.get().isLoaded("shouldersurfing"); zume = ModList.get().isLoaded("zume");
        require(studio != Boolean.getBoolean("viewpointstudio.smoke.withoutStudio"), "Unexpected Studio presence");
        REPORT.put("loadedArtifact", studio ? PackagedArtifact.verify() : Map.of("verified", true, "absenceByDesign", true,
                "scope", "Actual NeoForge client without Studio; main output directories excluded from runtime"));
        REPORT.put("scenario", System.getProperty("viewpointstudio.smoke.scenario"));
        REPORT.put("cameraFixture", cameraSet); REPORT.put("loadedIntegrations", PackagedArtifact.integrations());
        REPORT.put("loadedIntegrationFiles", integrationFiles());
        REPORT.put("minecraft", ModList.get().getModContainerById("minecraft").orElseThrow().getModInfo().getVersion().toString());
        REPORT.put("neoforge", ModList.get().getModContainerById("neoforge").orElseThrow().getModInfo().getVersion().toString());
        REPORT.put("java", System.getProperty("java.runtime.version"));
        REPORT.put("commit", System.getenv("GITHUB_SHA")); REPORT.put("runId", System.getenv("GITHUB_RUN_ID"));
        REPORT.put("captureMethod", "Original Minecraft main framebuffer at RenderFrameEvent.Post; unchanged PNG bytes, no generated or composited pictures");
        REPORT.put("inputMethod", "Real XTEST key/mouse input in a disposable hosted X11 Minecraft window. Scene commands and explicit test settings are disclosed fixture setup.");
        REPORT.put("scope", "Targeted follow-up using the unchanged authorized Jackalope Purple archive, exact installed integrations and original camera-only settings from the supplied 1.0.15 export. Not a complete pack or current physical client.");
        REPORT.put("checks", CHECKS); REPORT.put("screenshots", CAPTURES);
        if (ssrFallbackCase) {
            require(studio && cameraSet.equals("ssr"), "Fallback comparison requires the exact SSR pair and packaged Studio");
            REPORT.put("scope", "One existing wall-adjacent SSR/Camera Fixes view with constrained-space fallback off/on in separate disposable copies. Native F5 selects the owner view; native D then W leaves the space. Completion is distinct from strict clearance acceptance. No other camera or combat matrix is repeated.");
            REPORT.put("fallbackFrames", FALLBACK_FRAMES);
        }
        require("0.1.6+1.21.1".equals(PackagedArtifact.integrations().get("figura"))
                && "2.4.0+1.21.1".equals(PackagedArtifact.integrations().get("bettercombat")), "Exact Figura/Better Combat integrations absent");
        require(ssr == (cameraSet.equals("ssr") || cameraSet.equals("combined")), "Incorrect SSR fixture");
        require(zume == (cameraSet.equals("zume") || cameraSet.equals("combined")), "Incorrect Zume fixture");
        require(ssr == ModList.get().isLoaded("ssrcamerafixes"), "SSR and its required addon must remain a pair");
        add("connect through player connection entry point", () -> mc().screen instanceof TitleScreen && mc().getOverlay() == null, () -> {
            if (studio) {
                bind(ClientKeys.ZOOM_IN, GLFW.GLFW_KEY_J); bind(ClientKeys.ZOOM_OUT, GLFW.GLFW_KEY_K);
                bind(ClientKeys.SWAP_SHOULDER, GLFW.GLFW_KEY_H); bind(ClientKeys.SETTINGS, GLFW.GLFW_KEY_F9);
            }
            if (ssr) bindNamed("key.shouldersurfing.swap_shoulder", GLFW.GLFW_KEY_F6);
            if (zume) {
                bindNamed("zume.zoom", GLFW.GLFW_KEY_U);
                bindNamed("zume.zoom_in", GLFW.GLFW_KEY_F7); bindNamed("zume.zoom_out", GLFW.GLFW_KEY_F8);
            }
            KeyMapping.resetMapping(); requireUniqueFixtureBindings();
            mc().options.pauseOnLostFocus = false; mc().options.joinedFirstServer = true;
            mc().getTutorial().setStep(TutorialSteps.NONE); mc().options.guiScale().set(2); mc().resizeDisplay();
            REPORT.put("fixtureBindings", bindings());
            ServerData data = new ServerData("Disposable Studio follow-up", "127.0.0.1:25565", ServerData.Type.OTHER);
            ConnectScreen.startConnecting(new TitleScreen(), mc(), ServerAddress.parseString(data.ip), data, false, null);
        });
        add("select unchanged avatar through native Wardrobe", () -> mc().player != null && mc().level != null && settled(50), () -> {
            PhysicalInput.focus(); command("scene open");
            if (studio) {
                ClientRuntime.config().visibleBody = true;
                if (!cameraSet.equals("none")) {
                    // Deliberately distinct values expose an accidental double camera transform.
                    ClientRuntime.config().requestedDistance = 12; ClientRuntime.config().shoulderOffset = 1.75;
                    ClientRuntime.config().verticalOffset = .6;
                }
                ClientRuntime.save(); require(ClientRuntime.serverCap().isEmpty(), "Coexistence control must have no Studio server cap");
            }
            RealAvatarFixture.begin();
        });
        add("verify original native avatar load", () -> settled(20) && RealAvatarFixture.ready(), () -> {
            REPORT.put("avatarFixture", RealAvatarFixture.describe());
            if (zume) verifyZumeSettings();
            check("native-original-avatar", "Actual Wardrobe click loaded all nine original Lua scripts and 36 animations; source file hashes recorded.");
            capture("00-native-wardrobe.png", "Actual Figura Wardrobe selection of the unchanged authorized avatar");
        });
        waitStep("leave native Wardrobe", 8, RealAvatarFixture::closeWardrobe);
        if (ssrFallbackCase) fallbackComparison();
        else if (cameraSet.equals("none")) combatTransitions(); else coexistence();
        waitStep("record final original avatar health", 25, () -> {
            REPORT.put("avatarFixtureFinal", RealAvatarFixture.describe());
            check("original-lua-health", "The original avatar retained all scripts and animations without a Figura script error.");
        });
        waitStep("complete disposable server", 8, () -> { disconnectExpected = true; command("finish"); });
        waitStep("complete targeted client", 15, FollowupClient::finish);
    }

    private static void fallbackComparison() {
        waitStep("prepare existing wall while still first person", 35, () -> {
            verifyDeferred();
            require(mc().options.getCameraType().isFirstPerson(), "Wall setup must precede the native F5 input");
            Map<String, Object> settings = ssrFallbackSettings();
            boolean expected = System.getProperty("viewpointstudio.smoke.scenario").endsWith("-on");
            require(Boolean.valueOf(expected).equals(settings.get("enabled")), "Native SSR did not load the requested fallback setting");
            require(((Number) settings.get("thresholdX")).doubleValue() == .1, "Approved native threshold changed");
            REPORT.put("nativeFallbackSettings", settings);
            command("scene wall");
        });
        waitStep("capture stationary wall setup", 50, () -> {
            require(mc().screen == null && mc().options.getCameraType().isFirstPerson(), "Expected ordinary first-person wall setup");
            capture("01-wall-first-reference.png", "Existing wall fixture before native F5, matching player pose in the off/on copies");
        });
        waitStep("select native shoulder view beside wall", 8, () -> {
            fallbackPhase = "select-view-at-wall"; observeFallback = true;
            PhysicalInput.key("F5");
        });
        waitStep("capture settled native fallback behavior", 140, () -> {
            verifyDeferred();
            REPORT.put("settledWallObservation", fallbackState());
            capture("02-wall-settled.png", "Settled native owner view at the same wall; strict clearance is reported separately from driver completion");
        });
        waitStep("sidestep target block through native input", 8, () -> {
            fallbackPhase = "leave-wall-native-input";
            // The existing scene contains a gold target at x=0,z=3. Sidestep it
            // without changing the scene, teleporting, or rotating the camera.
            PhysicalInput.down("d");
        });
        add("release sidestep after walking clear of target lane", () -> settled(3)
                && Math.abs(mc().player.getX() - .5) >= 1.6, () -> PhysicalInput.up("d"));
        waitStep("walk forward out of constrained space", 8, () -> PhysicalInput.down("w"));
        add("release forward input in open space", () -> settled(3) && mc().player.getZ() >= 6.5,
                () -> PhysicalInput.up("w"));
        waitStep("capture selected view after native exit", 140, () -> {
            verifyDeferred();
            REPORT.put("afterExitObservation", fallbackState());
            capture("03-after-native-exit.png", "Original selected view after native sidestep and forward movement; no F5 or direct camera setter used to return");
        });
        waitStep("complete fallback observations", 8, () -> {
            observeFallback = false;
            require(!mc().options.keyUp.isDown() && !mc().options.keyRight.isDown(), "Native movement input was not released");
            require(!FALLBACK_FRAMES.isEmpty(), "No actual rendered clearance samples recorded");
            check("fallback-observations-complete", "Both steady observations and every observed transition frame are retained; this check does not mark an unsafe wall view safe.");
        });
    }

    private static Map<String, Object> ssrFallbackSettings() {
        try {
            Object config = Class.forName("com.github.exopandora.shouldersurfing.config.Config").getField("CLIENT").get(null);
            Object perspective = config.getClass().getMethod("getPerspectiveConfig").invoke(config);
            Map<String, Object> result = new LinkedHashMap<>();
            String[][] methods = {{"enabled", "isTemporaryFirstPersonInConstrainedSpacesEnabled"},
                    {"thresholdX", "getTemporaryFirstPersonOffsetXThreshold"}, {"thresholdY", "getTemporaryFirstPersonOffsetYThreshold"},
                    {"thresholdZ", "getTemporaryFirstPersonOffsetZThreshold"}, {"minimumTime", "getTemporaryFirstPersonInConstrainedSpacesMinimumTime"},
                    {"additionalTime", "getTemporaryFirstPersonInConstrainedSpacesAdditionalTime"}, {"cooldownTime", "getTemporaryFirstPersonInConstrainedSpacesCooldownTime"}};
            for (String[] method : methods) result.put(method[0], perspective.getClass().getMethod(method[1]).invoke(perspective));
            return result;
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot read the exact SSR fallback settings", error); }
    }

    private static boolean temporaryFirstPerson() {
        try {
            Class<?> api = Class.forName("com.github.exopandora.shouldersurfing.api.client.IShoulderSurfing");
            return (boolean) api.getMethod("isTemporaryFirstPerson").invoke(api.getMethod("getInstance").invoke(null));
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot read native temporary-first-person state", error); }
    }

    private static Map<String, Object> fallbackState() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("frame", frames); result.put("gameTime", mc().level.getGameTime()); result.put("phase", fallbackPhase);
        result.put("screen", mc().screen == null ? "in-game" : mc().screen.getClass().getName());
        result.put("camera", vector(camera())); result.put("eye", vector(mc().player.getEyePosition()));
        result.put("cameraYaw", mc().gameRenderer.getMainCamera().getYRot()); result.put("cameraPitch", mc().gameRenderer.getMainCamera().getXRot());
        result.put("playerPosition", vector(mc().player.position())); result.put("distance", distance());
        result.put("nativePerspective", nativePerspective()); result.put("cameraType", mc().options.getCameraType().name());
        result.put("temporaryFirstPerson", temporaryFirstPerson()); result.put("nativeSsrCamera", ssrCameraState());
        result.put("cameraCollision", collisionState()); result.put("studioActive", ClientRuntime.isActive());
        result.put("forwardBindingDown", mc().options.keyUp.isDown()); result.put("rightBindingDown", mc().options.keyRight.isDown());
        return result;
    }

    private static void observeFallbackFrame() throws Exception {
        require(mc().screen == null && mc().player != null && mc().level != null, "Fallback observations require an unobscured in-game frame");
        Map<String, Object> sample = fallbackState(); FALLBACK_FRAMES.add(sample);
        @SuppressWarnings("unchecked") Map<String, Object> collision = (Map<String, Object>) sample.get("cameraCollision");
        if (!unsafeFrameSaved && (!Boolean.TRUE.equals(collision.get("lineClear")) || !Boolean.TRUE.equals(collision.get("volumeClear")))) {
            saveFallbackFrame("transition-first-unsafe.png", "First observed frame failing the unchanged strict line/0.075-block-volume clearance; diagnostic, not a pass");
            unsafeFrameSaved = true;
        }
        if (!temporaryFrameSaved && Boolean.TRUE.equals(sample.get("temporaryFirstPerson"))) {
            saveFallbackFrame("transition-first-temporary.png", "First observed native temporary-first-person fallback frame");
            temporaryFrameSaved = true;
        }
    }

    private static void saveFallbackFrame(String name, String scope) throws Exception {
        Path file = output().resolve("screenshots").resolve(name); Files.createDirectories(file.getParent());
        try (NativeImage pixels = Screenshot.takeScreenshot(mc().getMainRenderTarget())) { pixels.writeToFile(file); }
        Map<String, Object> capture = state();
        capture.put("filename", "screenshots/" + name); capture.put("scenario", scope); capture.put("sha256", sha256(file));
        capture.put("capturedUtc", Instant.now().toString()); capture.put("frame", frames);
        capture.put("width", mc().getWindow().getWidth()); capture.put("height", mc().getWindow().getHeight());
        CAPTURES.add(capture);
    }

    private static void combatTransitions() {
        require(studio, "Standalone follow-up requires the packaged Studio candidate");
        waitStep("configure previously verified local head rule", 35, () -> {
            require(ClientRuntime.isActive(), "Standalone Studio was unexpectedly paused");
            RealAvatarFixture.setFiltering(true);
            require(FiguraSupport.isExplicitlyHidden(RealAvatarFixture.selectedHeadPath()), "Original local head rule unavailable");
            command("scene combat");
        });
        waitStep("hold actual Better Combat attack", 45, PhysicalInput::mouseDown);
        attackCapture("01-first-active.png", "First-person reference during the actual held sword attack", .35, .65);
        transition("02-f5-first-to-rear.png", "REAR");
        waitStep("mark third-person filter count", 3, () -> filteredMark = RealAvatarFixture.filteredCount());
        transition("03-f5-rear-to-front.png", "FRONT");
        attackPhases("04-front", "Front-facing original avatar with active Better Combat");
        transition("05-f5-front-to-shoulder.png", "SHOULDER");
        attackPhases("06-right-shoulder", "Right shoulder original avatar with active Better Combat");
        waitStep("swap shoulder through actual key while attacking", 3, () -> PhysicalInput.keyPreservingHeldButtons("h"));
        attackPhases("07-left-shoulder", "Left shoulder original avatar with active Better Combat");
        waitStep("verify filtering stayed local to first person", 3, () -> {
            require(RealAvatarFixture.filteredCount() == filteredMark, "Local head filtering leaked into third-person combat");
            check("third-person-active-combat-filter-scope", "No additional Figura part was filtered throughout rear, front and both shoulder attack frames.");
        });
        transition("08-f5-shoulder-to-first.png", "FIRST_PERSON");
        attackCapture("09-returned-first-active.png", "First-person attack after the complete F5 cycle, same selected head rule", .35, .65);
        waitStep("release actual held attack", 5, PhysicalInput::mouseUp);
        waitStep("verify first-person rule survives ongoing combat cycle", 35, () -> {
            require(ClientRuntime.mode().name().equals("FIRST_PERSON"), "F5 cycle did not return to first person");
            require(FiguraSupport.isExplicitlyHidden(RealAvatarFixture.selectedHeadPath()), "F5 cycle lost the per-avatar rule");
            check("f5-during-better-combat", "All four perspective transitions used physical F5 during a native active animation; captures preserve animation identity before/after each input.");
            capture("10-first-after-combat.png", "Original idle avatar after active F5 cycling with the selected local first-person head rule");
        });
    }

    private static void coexistence() {
        waitStep("verify competing owner keeps camera ownership", 40, () -> {
            verifyDeferred(); filteredMark = RealAvatarFixture.filteredCount();
            capture("01-owner-first.png", "Exact native camera owner first person; Studio absent or paused as identified in manifest");
        });
        waitStep("native F5 to owner rear view", 5, () -> PhysicalInput.key("F5"));
        waitStep("capture native owner rear", 45, () -> {
            require(!mc().options.getCameraType().isFirstPerson(), "Native F5 did not change perspective");
            verifyDeferred(); quietCamera = camera();
            capture("02-owner-rear.png", "Actual native F5 result before Studio-only key inputs");
        });
        waitStep("press Studio-only zoom and shoulder keys", 5, () -> { PhysicalInput.down("k"); PhysicalInput.key("h"); });
        waitStep("release Studio-only wide zoom", 25, () -> PhysicalInput.up("k"));
        waitStep("hold Studio-only close zoom", 5, () -> PhysicalInput.down("j"));
        waitStep("release Studio-only close zoom", 25, () -> PhysicalInput.up("j"));
        waitStep("prove paused controls did not change owner view", 35, () -> {
            verifyDeferred(); require(camera().distanceTo(quietCamera) < .025, "Studio-only input changed the settled owner camera");
            if (studio) require(Math.abs(ClientRuntime.config().requestedDistance - 12) < .001 && ClientRuntime.config().rightShoulder,
                    "Paused Studio input mutated its configured distance or shoulder side");
            capture("03-owner-after-studio-input.png", "Same owner camera after physical Studio-only zoom and shoulder inputs");
            check("paused-studio-input", "Studio-only key presses left the native owner camera stable and, when present, Studio settings unchanged.");
        });
        if (ssr) {
            waitStep("use exact SSR native shoulder swap", 5, () -> PhysicalInput.key("F6"));
            waitStep("capture native SSR swapped shoulder", 45, () -> {
                verifyDeferred(); require((camera().x - mc().player.getEyePosition().x) * (quietCamera.x - mc().player.getEyePosition().x) < 0,
                        "The exact SSR shoulder key did not change sides");
                capture("04-owner-opposite-shoulder.png", "Exact SSR native shoulder key, with its required Camera Fixes addon retained");
            });
            waitStep("restore exact SSR shoulder with its key", 5, () -> PhysicalInput.key("F6"));
            waitStep("settle restored native owner", 45, FollowupClient::verifyDeferred);
        }
        if (zume) {
            // Zume samples isDown during rendering. A press and release within
            // one blocked client tick can never be observed by that poller.
            waitStep("press native Zume third-person toggle", 5, () -> { ownerDistance = distance(); PhysicalInput.down("u"); });
            waitStep("release native Zume toggle after rendered frames", 4, () -> PhysicalInput.up("u"));
            waitStep("hold native Zume zoom out", 20, () -> { require(zumeActive(), "Native Zume toggle did not activate"); PhysicalInput.down("F8"); });
            waitStep("release native Zume zoom out", 55, () -> PhysicalInput.up("F8"));
            waitStep("capture native Zume wide distance", 35, () -> {
                verifyDeferred(); require(zumeActive(), "Zume toggle did not remain active after key release");
                if (!ssr) require(distance() > ownerDistance + .5, "Exact Zume zoom-out did not increase native camera distance");
                capture("05-owner-zume-wide.png", "Exact Zume distance zoom through its native toggle and zoom-out keys");
            });
            waitStep("hold native Zume zoom in", 5, () -> PhysicalInput.down("F7"));
            waitStep("release native Zume zoom in", 55, () -> PhysicalInput.up("F7"));
            waitStep("capture native Zume close distance", 35, () -> {
                verifyDeferred(); if (!ssr) require(distance() < 2, "Exact Zume close zoom did not approach the player");
                capture("06-owner-zume-close.png", "Exact Zume native close zoom; Studio remains absent or paused");
            });
            waitStep("press native Zume toggle to turn it off", 5, () -> PhysicalInput.down("u"));
            waitStep("release native Zume off-toggle after rendered frames", 4, () -> PhysicalInput.up("u"));
            waitStep("verify Zume toggle released", 35, () -> require(!zumeActive(), "Native Zume toggle did not deactivate"));
        }
        waitStep("restore owner combat scene", 5, () -> command("scene combat"));
        waitStep("hold actual owner-view Better Combat attack", 45, PhysicalInput::mouseDown);
        attackCapture("08-owner-rear-active.png", "Exact owner rear view with the original avatar and native Better Combat active", .35, .65);
        waitStep("release native attack before next perspective", 5, PhysicalInput::mouseUp);
        waitStep("native F5 to owner front", 30, () -> PhysicalInput.key("F5"));
        waitStep("capture native owner front", 45, () -> {
            require(mc().options.getCameraType() == net.minecraft.client.CameraType.THIRD_PERSON_FRONT, "Native owner F5 did not reach front view");
            verifyDeferred(); capture("09-owner-front.png", "Original native front-facing avatar with the exact conflicting camera owner retained");
        });
        waitStep("hold native front-view Better Combat attack", 5, PhysicalInput::mouseDown);
        attackCapture("10-owner-front-active.png", "Native front-facing Better Combat animation with exact camera owner", .35, .65);
        waitStep("release native front-view attack", 5, PhysicalInput::mouseUp);
        waitStep("native F5 back to first person", 30, () -> PhysicalInput.key("F5"));
        waitStep("capture native first-person wrap", 45, () -> {
            require(mc().options.getCameraType().isFirstPerson(), "Native owner F5 did not wrap to first person");
            verifyDeferred(); capture("11-owner-first-returned.png", "Actual native F5 wrap with no extra Studio shoulder slot inserted");
        });
        waitStep("hold native first-person Better Combat attack", 5, PhysicalInput::mouseDown);
        attackCapture("12-owner-first-active.png", "Native first-person Better Combat with Studio absent or paused", .35, .65);
        waitStep("release native first-person attack", 5, PhysicalInput::mouseUp);
        if (zume) {
            waitStep("hold native Zume first-person FOV zoom", 35, () -> PhysicalInput.down("u"));
            waitStep("capture exact native Zume FOV zoom", 30, () -> {
                require(zumeActive(), "Zume first-person hold did not activate");
                require(renderedVerticalFov < 60, "Native Zume FOV hook did not narrow the actual rendered projection");
                capture("13-owner-zume-fov.png", "Exact Zume native first-person FOV zoom remains available with Studio paused");
            });
            waitStep("release exact Zume FOV zoom", 5, () -> PhysicalInput.up("u"));
            waitStep("verify Zume first-person release", 30, () -> require(!zumeActive(), "Zume first-person hold remained active after release"));
        }
        if (studio) {
            waitStep("open Studio settings while owner remains active", 10, () -> PhysicalInput.key("F9"));
            waitStep("capture actionable paused-owner settings", 20, () -> {
                require(mc().screen != null && mc().screen.getClass().getSimpleName().equals("StudioScreen"), "Paused Studio settings key failed");
                require(ClientRuntime.warning().contains("Studio camera controls are paused"), "Paused owner warning missing");
                capture("14-owner-studio-paused-settings.png", "Actual Studio settings show that another installed camera owns the view");
            });
            waitStep("close paused Studio settings", 5, () -> PhysicalInput.key("Escape"));
        }
        waitStep("verify coexistence filter scope", 30, () -> {
            verifyDeferred(); require(RealAvatarFixture.filteredCount() == filteredMark, "Studio filtered original avatar geometry despite the camera-owner pause");
            check("camera-owner-coexistence", "Exact owner JARs and required addon retained; native F5, native owner controls and Better Combat exercised. Studio camera/body/filter stayed paused; paired absent control is compared separately.");
        });
        waitStep("prepare exact owner wall scene", 5, () -> { command("scene wall"); PhysicalInput.key("F5"); });
        waitStep("capture native owner tight wall before asserting safety", 50, () -> {
            require(!mc().options.getCameraType().isFirstPerson(), "Wall check requires the actual native third-person camera");
            verifyDeferred();
            capture("07-owner-wall.png", "Exact owner tight-wall diagnostic; original frame and independent collision measurements retained even if the safety assertion fails");
        });
        waitStep("assert captured native owner wall safety", 8, () -> {
            Map<String, Object> frame = CAPTURES.getLast();
            require(frame.get("filename").equals("screenshots/07-owner-wall.png"), "Actual wall framebuffer was not captured");
            @SuppressWarnings("unchecked") Map<String, Object> collision = (Map<String, Object>) frame.get("cameraCollision");
            require(Boolean.TRUE.equals(collision.get("lineClear")), "Exact owner eye-to-camera path intersects a solid wall; original frame and collision coordinates retained");
            require(Boolean.TRUE.equals(collision.get("volumeClear")), "Exact owner camera volume overlaps a solid wall; original frame and collision coordinates retained");
            check("native-owner-wall-safety", "The original captured native camera passes an independent solid-wall line sweep and 0.075-block radius volume check.");
        });
    }

    private static void transition(String name, String mode) {
        add("physical F5 during active animation to " + mode,
                () -> settled(3) && RealAvatarFixture.attackActive() && RealAvatarFixture.attackProgress() >= .05 && RealAvatarFixture.attackProgress() <= .25,
                () -> {
                    transitionBefore = RealAvatarFixture.attackState(); PhysicalInput.keyPreservingHeldButtons("F5");
                    capture(name, "Physical F5 to " + mode + " while the same Better Combat animation remains active");
                    captureAfter = frames + 1;
                    captureCondition = () -> ClientRuntime.mode().name().equals(mode) && RealAvatarFixture.attackActive()
                            && transitionBefore.get("identity").equals(RealAvatarFixture.attackState().get("identity"));
                });
    }
    private static void attackPhases(String prefix, String description) {
        attackCapture(prefix + "-early.png", description + ", early native keyframe phase", .05, .30);
        attackCapture(prefix + "-middle.png", description + ", middle native keyframe phase", .35, .65);
        attackCapture(prefix + "-late.png", description + ", late native keyframe phase", .70, .96);
    }
    private static void attackCapture(String name, String description, double min, double max) {
        add("request " + name, () -> settled(2) && RealAvatarFixture.attackActive(), () -> {
            capture(name, description);
            captureCondition = () -> RealAvatarFixture.attackActive() && RealAvatarFixture.attackProgress() >= min && RealAvatarFixture.attackProgress() <= max;
        });
    }
    private static void verifyDeferred() {
        if (!studio) return;
        require(!ClientRuntime.isActive(), "Studio did not defer to the exact installed camera owner");
        require(ClientRuntime.serverCap().isEmpty(), "Unexpected cap changed coexistence baseline");
        if (ssr) require(ClientRuntime.warning().contains("shouldersurfing"), "SSR owner absent from Studio warning");
        if (zume) require(ClientRuntime.warning().contains("zume"), "Zume owner absent from Studio warning");
    }
    private static void verifyZumeSettings() {
        try {
            Class<?> config = Class.forName("dev.nolij.zume.api.config.v1.ZumeConfigAPI");
            Map<String, Object> settings = new LinkedHashMap<>();
            for (String method : List.of("isThirdPersonToggleModeEnabled", "isFirstPersonToggleModeEnabled", "getMaximumThirdPersonZoomBlocks",
                    "getMinimumThirdPersonZoomBlocks", "getZoomSmoothnessMilliseconds", "isCinematicZoomEnabled", "isDisabled"))
                settings.put(method, config.getMethod(method).invoke(null));
            require(Boolean.TRUE.equals(settings.get("isThirdPersonToggleModeEnabled")) && Boolean.FALSE.equals(settings.get("isDisabled")), "Exact Zume toggle settings not applied");
            require(((Number) settings.get("getMaximumThirdPersonZoomBlocks")).doubleValue() == 15
                    && ((Number) settings.get("getMinimumThirdPersonZoomBlocks")).doubleValue() == .5
                    && ((Number) settings.get("getZoomSmoothnessMilliseconds")).intValue() == 150, "Exact Zume distance/smoothing settings not applied");
            REPORT.put("nativeZumeSettings", settings);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot inspect exact Zume settings", e); }
    }
    private static boolean zumeActive() {
        try { return (boolean) Class.forName("dev.nolij.zume.api.platform.v1.ZumeAPI").getMethod("isActive").invoke(null); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
    private static String nativePerspective() {
        if (!ssr) return mc().options.getCameraType().name();
        try { return String.valueOf(Class.forName("com.github.exopandora.shouldersurfing.api.client.Perspective").getMethod("current").invoke(null)); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
    private static Map<String, Object> state() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("studioPresent", studio); s.put("studioActive", studio && ClientRuntime.isActive());
        s.put("screen", mc().screen == null ? "in-game" : mc().screen.getClass().getName());
        s.put("studioWarning", studio ? ClientRuntime.warning() : "Studio absent");
        s.put("cameraFixture", cameraSet); s.put("nativePerspective", nativePerspective());
        s.put("studioMode", studio ? ClientRuntime.mode().name() : null);
        s.put("cameraType", mc().options.getCameraType().name());
        s.put("zumeActive", zume && zumeActive());
        if (ssrFallbackCase) s.put("temporaryFirstPerson", temporaryFirstPerson());
        if (ssr) s.put("nativeSsrCamera", ssrCameraState());
        if (mc().player != null) {
            s.put("camera", vector(camera())); s.put("eye", vector(mc().player.getEyePosition()));
            s.put("cameraYaw", mc().gameRenderer.getMainCamera().getYRot()); s.put("cameraPitch", mc().gameRenderer.getMainCamera().getXRot());
            s.put("playerYaw", mc().player.getYRot()); s.put("playerPitch", mc().player.getXRot());
            s.put("distance", distance()); s.put("nativeTarget", target()); s.put("fovOption", mc().options.fov().get());
            s.put("renderedVerticalFov", renderedVerticalFov);
            s.put("blockInteractionRange", mc().player.blockInteractionRange()); s.put("entityInteractionRange", mc().player.entityInteractionRange());
            s.put("betterCombatAttackState", RealAvatarFixture.attackState());
            s.put("avatarNativeVisibility", RealAvatarFixture.nativeVisibility());
            s.put("figuraFilteredParts", RealAvatarFixture.filteredCount()); s.put("figuraHookInvocations", RealAvatarFixture.hookCount());
            s.put("headSelectionPath", RealAvatarFixture.selectedHeadPath());
            s.put("attackBindingDown", mc().options.keyAttack.isDown());
            s.put("cameraCollision", collisionState());
        }
        return s;
    }
    private static Map<String, Object> integrationFiles() {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String id : PackagedArtifact.integrations().keySet()) {
            try {
                Path file = ModList.get().getModFileById(id).getFile().getFilePath();
                require(Files.isRegularFile(file), "Integration did not load from an original JAR: " + id);
                result.put(id, Map.of("filename", file.getFileName().toString(), "bytes", Files.size(file), "sha256", sha256(file)));
            } catch (Exception e) { throw new IllegalStateException("Cannot verify loaded dependency " + id, e); }
        }
        return result;
    }
    private static Map<String, String> bindings() {
        Map<String, String> result = new LinkedHashMap<>();
        for (KeyMapping key : mc().options.keyMappings)
            if (key.getName().contains("viewpoint") || key.getName().startsWith("zume.") || key.getName().contains("shouldersurfing") || key.getName().contains("ssrcamerafixes"))
                result.put(key.getName(), key.getTranslatedKeyMessage().getString());
        return result;
    }
    private static void bind(KeyMapping key, int code) { key.setKey(InputConstants.Type.KEYSYM.getOrCreate(code)); }
    private static void bindNamed(String name, int code) {
        List<KeyMapping> found = java.util.Arrays.stream(mc().options.keyMappings).filter(key -> key.getName().equals(name)).toList();
        require(found.size() == 1, "Exact native key mapping not found: " + name); bind(found.getFirst(), code);
    }
    private static void requireUniqueFixtureBindings() {
        for (KeyMapping key : mc().options.keyMappings) {
            String name = key.getName();
            if (!(name.contains("viewpoint") || name.startsWith("zume.") || name.equals("key.shouldersurfing.swap_shoulder")) || key.isUnbound()) continue;
            List<String> matches = java.util.Arrays.stream(mc().options.keyMappings)
                    .filter(other -> other.saveString().equals(key.saveString())).map(KeyMapping::getName).toList();
            require(matches.size() == 1, "Disposable fixture key conflict for " + name + ": " + matches);
        }
    }
    private static void command(String command) { mc().player.connection.sendCommand("viewpointprobe " + command); }
    private static Vec3 camera() { return mc().gameRenderer.getMainCamera().getPosition(); }
    private static double distance() { return camera().distanceTo(mc().player.getEyePosition()); }
    private static List<Double> vector(Vec3 value) { return List.of(value.x, value.y, value.z); }
    private static String target() {
        if (mc().hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos p = hit.getBlockPos(); return "block:" + p.getX() + "," + p.getY() + "," + p.getZ();
        }
        if (mc().hitResult instanceof EntityHitResult hit) return "entity:" + net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(hit.getEntity().getType());
        return mc().hitResult == null ? "none" : mc().hitResult.getType().name();
    }
    private static Map<String, Object> collisionState() {
        Vec3 eye = mc().player.getEyePosition(), c = camera();
        var hit = mc().level.clip(new ClipContext(eye, c, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc().player));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("lineClear", hit.getType() == HitResult.Type.MISS);
        result.put("hitType", hit.getType().name()); result.put("hitPosition", vector(hit.getLocation()));
        result.put("hitBlock", hit.getBlockPos().toShortString()); result.put("hitInside", hit.isInside());
        result.put("hitBlockState", mc().level.getBlockState(hit.getBlockPos()).toString());
        result.put("volumeClear", !mc().level.getBlockCollisions(mc().player,
                new AABB(c.x-.075,c.y-.075,c.z-.075,c.x+.075,c.y+.075,c.z+.075)).iterator().hasNext());
        result.put("volumeRadius", .075); result.put("spectator", mc().player.isSpectator());
        return result;
    }
    private static String sha256(Path file) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))); }
    private static Map<String, Object> ssrCameraState() {
        try {
            Class<?> type = Class.forName("com.github.exopandora.shouldersurfing.client.ShoulderSurfing");
            Object instance = type.getMethod("getInstance").invoke(null);
            Object camera = type.getMethod("getCamera").invoke(instance);
            return Map.of("distance", camera.getClass().getMethod("getCameraDistance").invoke(camera),
                    "renderOffset", vector((Vec3) camera.getClass().getMethod("getRenderOffset").invoke(camera)));
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not read the exact SSR native camera state", error);
        }
    }
    private static void capture(String name, String scope) {
        require(captureName == null, "Previous capture is pending");
        captureName = name; captureScope = scope; captureAfter = frames + 3; captureCondition = () -> true;
    }
    private static void require(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
    private static void check(String name, String detail) { CHECKS.add(Map.of("name", name, "status", "PASS", "detail", detail)); }
    private static void write(String status, String error) throws Exception {
        Files.createDirectories(output()); REPORT.put("status", status);
        REPORT.put("lastStep", step < STEPS.size() ? STEPS.get(step).name() : "finished");
        if (error != null) REPORT.put("error", error);
        Files.writeString(output().resolve("client.json"), new GsonBuilder().serializeNulls().setPrettyPrinting().create().toJson(REPORT));
    }
    private static void finish() { try { write("PASS", null); finished = true; mc().stop(); } catch (Throwable error) { fail(error); } }
    private static void fail(Throwable error) {
        if (finished) return; finished = true; captureName = null;
        try { REPORT.put("failureState", state()); } catch (Throwable ignored) { }
        try { PhysicalInput.mouseUp(); PhysicalInput.up("j"); PhysicalInput.up("k"); PhysicalInput.up("u"); PhysicalInput.up("F8"); PhysicalInput.up("F7");
            if (ssrFallbackCase) { PhysicalInput.up("w"); PhysicalInput.up("d"); } } catch (Throwable ignored) { }
        error.printStackTrace(); try { write("FAIL", error.toString()); } catch (Exception ignored) { }
        mc().stop();
    }
}
