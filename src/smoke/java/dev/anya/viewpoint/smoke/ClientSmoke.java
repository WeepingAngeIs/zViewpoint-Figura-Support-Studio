package dev.anya.viewpoint.smoke;

import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import dev.anya.viewpoint.client.ClientKeys;
import dev.anya.viewpoint.client.ClientRuntime;
import dev.anya.viewpoint.client.ShoulderAim;
import dev.anya.viewpoint.integration.FiguraSupport;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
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

/** Actual hosted player-input tests and untouched framebuffer screenshots. */
@EventBusSubscriber(modid = "viewpointstudio_smoke", value = Dist.CLIENT)
public final class ClientSmoke {
    private record Step(String name, BooleanSupplier ready, Runnable action) { }
    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<Map<String, Object>> CHECKS = new ArrayList<>();
    private static final List<Map<String, Object>> CAPTURES = new ArrayList<>();
    private static final Map<String, Object> REPORT = new LinkedHashMap<>();
    private static int step, age;
    private static long started, stepStarted, frames, captureAfter;
    private static boolean initialized, finished, disconnectExpected, integrations, realAvatar;
    private static String captureName, captureScope;
    private static BooleanSupplier captureCondition = () -> true;
    private static double nearDistance, beforeZoom, firstShoulderX;
    private static float beforeYaw, beforePitch;
    private static int originalFov;
    private static long filteredBefore;
    private static String baselineTarget, realAvatarKey;
    private static Map<String, Boolean> originalAvatarVisibility;

    private static Minecraft mc() { return Minecraft.getInstance(); }
    private static Path output() { return mc().gameDirectory.toPath().resolve("evidence"); }
    private static boolean settled(int ticks) { return age >= ticks && captureName == null; }
    private static void add(String name, BooleanSupplier ready, Runnable action) { STEPS.add(new Step(name, ready, action)); }
    private static void waitStep(String name, int ticks, Runnable action) { add(name, () -> settled(ticks), action); }
    private static String mode() { return ClientRuntime.mode().name(); }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("viewpointstudio.smoke") || Boolean.getBoolean("viewpointstudio.smoke.followup") || finished) return;
        try {
            if (!initialized) { initialized = true; initialize(); started = stepStarted = System.nanoTime(); }
            age++;
            if (System.nanoTime() - started > 780_000_000_000L) throw new IllegalStateException("Client fixture exceeded its deadline");
            if (step >= STEPS.size()) return;
            Step current = STEPS.get(step);
            if (!disconnectExpected && mc().screen instanceof DisconnectedScreen) throw new IllegalStateException("Unexpected disconnect during " + current.name());
            if (System.nanoTime() - stepStarted > 90_000_000_000L) throw new IllegalStateException("Timed out during " + current.name() + "; screen=" + mc().screen);
            if (current.ready().getAsBoolean()) {
                System.out.println("VIEWPOINT_STUDIO_INPUT_STEP " + step + " " + current.name());
                current.action().run(); step++; age = 0; stepStarted = System.nanoTime();
            }
        } catch (Throwable error) { fail(error); }
    }

    @SubscribeEvent public static void rendered(RenderFrameEvent.Post event) {
        frames++;
        if (!initialized || finished || captureName == null || frames < captureAfter) return;
        try {
            if (!captureCondition.getAsBoolean()) return;
            // Hold the physical attack until a real active render frame exists.
            // A request made on an active tick must never be mislabeled if the
            // delayed screenshot frame happened to fall between attacks.
            if (!realAvatar && captureName.equals("13-first-person-active-swing.png")
                    && !(integrations ? FiguraFixture.attackActive() : mc().player != null && mc().player.swinging)) return;
            Path images = output().resolve("screenshots"); Files.createDirectories(images);
            Path file = images.resolve(captureName);
            try (NativeImage pixels = Screenshot.takeScreenshot(mc().getMainRenderTarget())) { pixels.writeToFile(file); }
            Map<String, Object> capture = state();
            capture.put("filename", "screenshots/" + captureName); capture.put("scenario", captureScope);
            capture.put("sha256", HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))));
            capture.put("capturedUtc", Instant.now().toString()); capture.put("frame", frames);
            capture.put("width", mc().getWindow().getWidth()); capture.put("height", mc().getWindow().getHeight());
            capture.put("screen", mc().screen == null ? "in-game" : mc().screen.getClass().getName());
            CAPTURES.add(capture); captureName = captureScope = null; write("RUNNING", null);
        } catch (Throwable error) { fail(error); }
    }

    private static void initialize() {
        PackagedArtifact.hostedOnly(); integrations = Boolean.getBoolean("viewpointstudio.smoke.integrations");
        realAvatar = "jackalope-purple".equals(System.getProperty("viewpointstudio.smoke.avatar"));
        REPORT.put("loadedArtifact", PackagedArtifact.verify());
        REPORT.put("scenario", System.getProperty("viewpointstudio.smoke.scenario"));
        REPORT.put("loadedIntegrations", PackagedArtifact.integrations());
        REPORT.put("commit", System.getenv("GITHUB_SHA")); REPORT.put("runId", System.getenv("GITHUB_RUN_ID"));
        REPORT.put("runAttempt", System.getenv("GITHUB_RUN_ATTEMPT"));
        REPORT.put("captureMethod", "Original Minecraft main framebuffer at RenderFrameEvent.Post; no generated image, editing, compositing, HTML or reproduction");
        REPORT.put("inputMethod", "Native key mappings rebound only in the disposable client; actual XTEST keyboard/mouse events through xdotool. Synthetic scene setup and fixed viewing poses are separate fixture operations.");
        REPORT.put("scope", realAvatar
                ? "Original disposable world with the authorized, unchanged Jackalope Purple avatar selected through Figura's real Wardrobe. Exact installed integration versions; no full Unyielding pack or live/TEST profile."
                : "Synthetic generated world and original synthetic avatar where enabled. Exact named installed integrations. No full Unyielding pack, actual user avatar, or live/TEST profile in this scenario.");
        REPORT.put("checks", CHECKS); REPORT.put("screenshots", CAPTURES);
        add("connect through the player connection entry point", () -> mc().screen instanceof TitleScreen && mc().getOverlay() == null, () -> {
            bind(ClientKeys.ZOOM_IN, GLFW.GLFW_KEY_J); bind(ClientKeys.ZOOM_OUT, GLFW.GLFW_KEY_K);
            bind(ClientKeys.SWAP_SHOULDER, GLFW.GLFW_KEY_H); bind(ClientKeys.SETTINGS, GLFW.GLFW_KEY_O);
            KeyMapping.resetMapping(); mc().options.pauseOnLostFocus = false; mc().options.joinedFirstServer = true;
            mc().getTutorial().setStep(TutorialSteps.NONE); mc().options.guiScale().set(2); mc().resizeDisplay();
            originalFov = mc().options.fov().get(); connect();
        });
        if (realAvatar) { realAvatarSteps(); return; }
        add("prepare original open-space scene", () -> mc().player != null && mc().level != null && settled(50), () -> {
            PhysicalInput.focus(); command("scene open");
            if (integrations) {
                ClientRuntime.config().visibleBody = true; ClientRuntime.save();
                FiguraFixture.begin();
            }
        });
        add("verify actual exact dependency versions", () -> settled(45) && (!integrations || FiguraFixture.ready()), () -> {
            check("packaged-artifact", "The real loader selected the exact output JAR; path, file size and SHA-256 are in loadedArtifact.");
            if (integrations) {
                var mods = PackagedArtifact.integrations();
                require("0.1.6+1.21.1".equals(mods.get("figura")), "Exact Figura version absent");
                require("2.4.0+1.21.1".equals(mods.get("bettercombat")), "Exact Better Combat version absent");
                require("2.0.4+1.21.1".equals(mods.get("playeranimator")), "Exact Player Animator version absent");
                require("1.0.0".equals(mods.get("figura_bettercombatpal_compat")), "Exact Figura compatibility version absent");
                check("exact-integrations", mods.toString()); REPORT.put("avatarFixture", FiguraFixture.describe());
                originalAvatarVisibility = FiguraFixture.visibility();
            } else {
                require(PackagedArtifact.integrations().isEmpty(), "Baseline unexpectedly contains integrations");
                check("missing-integrations-fallback", "Client launched and entered the world without Figura, Better Combat or their integrations.");
            }
            expectPolicy(); pose(0, 0); baselineTarget = target();
            require(baselineTarget.equals("block:0,66,3"), "The native crosshair did not select the original target block: " + baselineTarget);
            if (integrations) FiguraFixture.setFiltering(false);
        });
        if (integrations) {
            waitStep("capture deliberately unfiltered original avatar reference", 25, () -> capture("00-figura-unfiltered-reference.png", "Original synthetic oversize head with Studio filter deliberately disabled; reference only"));
            waitStep("enable avatar-local first-person filtering", 8, () -> { FiguraFixture.setFiltering(true); filteredBefore = FiguraFixture.filteredCount(); });
        }
        waitStep("verify first person", 30, () -> {
            require(mode().equals("FIRST_PERSON"), "Initial mode must be first person");
            if (integrations) require(FiguraFixture.filteredCount() > filteredBefore, "Actual Figura render hook did not filter the chosen avatar geometry");
            if (integrations) require(originalAvatarVisibility.equals(FiguraFixture.visibility()), "Studio changed native avatar part visibility state");
            unchangedTarget(); capture("01-first-person.png", "First-person player view; exact Figura blocker filter enabled where present");
        });
        waitStep("F5 to rear third person", 8, () -> PhysicalInput.key("F5"));
        waitStep("verify rear third person", 35, () -> {
            require(mode().equals("REAR"), "Native F5 did not select rear mode"); unchangedTarget(); collisionSafe();
            capture("02-rear.png", "Rear third-person view reached through the native F5 binding");
        });
        waitStep("F5 to front-facing third person", 8, () -> PhysicalInput.key("F5"));
        waitStep("verify front-facing third person", 35, () -> {
            require(mode().equals("FRONT"), "Native F5 did not select front mode"); unchangedTarget(); collisionSafe();
            if (integrations) filteredBefore = FiguraFixture.filteredCount();
            capture("03-front.png", "Front-facing third-person avatar; head and body retain their normal appearance");
        });
        waitStep("verify third-person filtering remains inactive", 15, () -> {
            if (integrations) require(FiguraFixture.filteredCount() == filteredBefore, "First-person hide rules leaked into third-person rendering");
            check("third-person-visibility", integrations ? "Actual Figura filtered-part counter stayed unchanged during front view; original head/body remain in the original capture." : "Vanilla avatar appears in actual third-person captures.");
            PhysicalInput.key("F5");
        });
        waitStep("verify shoulder view", 35, () -> {
            require(mode().equals("SHOULDER"), "Native F5 did not select shoulder mode"); unchangedTarget(); collisionSafe();
            shoulderFrame(true);
            firstShoulderX = mc().gameRenderer.getMainCamera().getPosition().x - mc().player.getEyePosition().x;
            beforeYaw = mc().player.getYRot(); beforePitch = mc().player.getXRot();
            require(Math.abs(firstShoulderX) > .05, "Shoulder camera has no horizontal offset");
            capture("04-shoulder-one.png", "First shoulder with original target selection retained");
        });
        waitStep("swap shoulder through the rebound native key", 8, () -> PhysicalInput.key("h"));
        waitStep("verify opposite shoulder without rotation", 35, () -> {
            double x = mc().gameRenderer.getMainCamera().getPosition().x - mc().player.getEyePosition().x;
            require(x * firstShoulderX < 0, "Native shoulder swap did not change sides");
            require(angleDifference(beforeYaw, mc().player.getYRot()) < .01 && Math.abs(beforePitch - mc().player.getXRot()) < .01, "Shoulder swap rotated the player");
            unchangedTarget(); collisionSafe(); shoulderFrame(true); beforeZoom = ClientRuntime.config().requestedDistance;
            check("four-view-cycle-and-shoulder-swap", "Actual F5 inputs reached first, rear, front and shoulder modes; H moved the shoulder across the player without changing camera/player yaw/pitch or native target. The original reticle projects that existing target with default alignment enabled.");
            capture("05-shoulder-other.png", "Opposite shoulder after real key input; fixed camera/player direction and projected native reticle");
        });
        waitStep("hold the native near-zoom key", 8, () -> PhysicalInput.down("j"));
        waitStep("release the native near-zoom key", 50, () -> PhysicalInput.up("j"));
        waitStep("verify close zoom", 35, () -> {
            nearDistance = distance();
            require(ClientRuntime.config().requestedDistance < beforeZoom, "Zoom-in key did not reduce requested distance");
            require(nearDistance < 2, "Near zoom did not approach the player: " + nearDistance);
            require(mc().options.fov().get() == originalFov, "Camera distance zoom changed the user's FOV setting");
            unchangedTarget(); collisionSafe(); capture("06-close-zoom.png", "Close third-person zoom through repeated native zoom-in input");
        });
        waitStep("hold the native wide-zoom key", 8, () -> PhysicalInput.down("k"));
        waitStep("release the native wide-zoom key", 80, () -> PhysicalInput.up("k"));
        waitStep("verify wide zoom and policy cap", 45, () -> {
            require(distance() > nearDistance + .5, "Zoom-out did not widen the camera distance");
            require(distance() <= ClientRuntime.effectiveCap() + .15, "Actual camera escaped the effective maximum distance");
            require(mc().options.fov().get() == originalFov, "Distance zoom changed FOV"); unchangedTarget(); expectPolicy();
            check("near-wide-zoom", "Actual zoom inputs changed distance while preserving FOV and native target selection; close zoom works under the configured maximum.");
            capture("07-wide-zoom.png", integrations ? "Wide request safely limited by the actual dedicated server's 3-block cap" : "Wide local zoom on a server without the Studio companion");
        });
        waitStep("prepare rear obstruction", 8, () -> {
            require(ClientRuntime.config().alignShoulderCrosshair, "Default native-target projection was unexpectedly disabled");
            command("scene wall");
        });
        waitStep("verify wall collision", 45, () -> {
            pose(0, 0); collisionSafe();
            require(mc().gameRenderer.getMainCamera().getPosition().z > -1.1, "Camera crossed the wall's near face");
            require(distance() < 2, "Wall did not tuck the camera inward"); unchangedTarget(); shoulderFrame(true);
            capture("08-wall-tuck.png", "Actual collision with a solid wall behind the player; no camera rotation or block crossing");
        });
        waitStep("test opposite shoulder against the same wall", 8, () -> PhysicalInput.key("h"));
        waitStep("verify opposite-shoulder wall collision", 30, () -> {
            collisionSafe(); require(mc().gameRenderer.getMainCamera().getPosition().z > -1.1, "Opposite shoulder crossed wall");
            shoulderFrame(true);
            capture("09-other-shoulder-wall.png", "Same tight wall checked from the opposite shoulder");
        });
        waitStep("prepare low ceiling", 8, () -> command("scene ceiling"));
        waitStep("look down under low ceiling", 30, () -> pose(0, 55));
        waitStep("verify ceiling collision", 35, () -> {
            collisionSafe(); require(mc().gameRenderer.getMainCamera().getPosition().y < 68.1, "Camera crossed the low ceiling");
            shoulderFrame(false);
            check("wall-ceiling-and-both-shoulders", "Client collision checks found no solid near-camera overlap or blocked eye-to-camera segment in wall/ceiling scenes; camera pitch/yaw stayed tied to the player.");
            capture("10-ceiling-tuck.png", "Low ceiling while looking down; camera tucks in along the requested direction");
        });
        waitStep("clear obstacles", 8, () -> command("scene open"));
        waitStep("return to first person through F5", 45, () -> PhysicalInput.key("F5"));
        waitStep("verify F5 wraps to first person", 30, () -> {
            require(mode().equals("FIRST_PERSON"), "Native F5 did not wrap the four-view cycle"); pose(0, 40);
            ClientRuntime.config().visibleBody = true; ClientRuntime.save();
        });
        waitStep("capture optional visible-body view", 35, () -> {
            capture("11-optional-first-person-body.png", "Optional first-person body enabled through the persisted Studio setting; original model and animations are retained");
        });
        waitStep("open the real settings entry point", 8, () -> PhysicalInput.key("o"));
        add("capture actual settings screen", () -> mc().screen != null && settled(15), () -> {
            require(mc().screen.getClass().getName().startsWith("dev.anya.viewpoint"), "Settings key opened the wrong screen");
            widgetBounds();
            capture("12-settings.png", "Actual native Studio settings screen reached through a user-bindable key");
        });
        if (integrations) {
            waitStep("open native per-avatar parts editor", 8, () -> clickContaining("Figura: choose hidden parts"));
            waitStep("search the current avatar through the native search box", 15, () -> {
                require(mc().screen.getClass().getSimpleName().equals("FiguraScreen"), "Native avatar editor did not open");
                for (var child : mc().screen.children()) if (child instanceof EditBox edit) {
                    PhysicalInput.click(edit); PhysicalInput.text("ViewBlocker"); return;
                }
                throw new IllegalStateException("Avatar editor has no native search field");
            });
            waitStep("unhide the original blocker through the player editor", 15, () -> clickContaining("[Hidden]"));
            waitStep("restore its local first-person hide rule through the editor", 15, () -> {
                clickContaining("[Avatar]");
                check("native-per-avatar-selector", "Actual native search input found the original ViewBlocker branch; XTEST button clicks toggled its local rule off and on without mutating model visibility.");
            });
            waitStep("capture compact per-avatar editor", 15, () -> { mc().options.guiScale().set(3); mc().resizeDisplay(); });
            waitStep("verify compact avatar controls", 15, () -> {
                widgetBounds(); require(originalAvatarVisibility.equals(FiguraFixture.visibility()), "Native selector changed model visibility state");
                capture("12a-avatar-filter-compact.png", "Actual per-avatar selector at GUI scale 3 after native search and hide-rule editing");
            });
            waitStep("return from avatar editor", 8, () -> PhysicalInput.key("Escape"));
            waitStep("restore settings scale", 15, () -> { mc().options.guiScale().set(2); mc().resizeDisplay(); });
        }
        waitStep("open native configurable cycle", 15, () -> clickContaining("Configure perspective cycle"));
        waitStep("remove rear view through its actual cycle control", 15, () -> clickContaining("Rear third person"));
        waitStep("capture edited F5 cycle", 15, () -> {
            require(ClientRuntime.config().cycle.stream().noneMatch(value -> value.name().equals("REAR")), "Native cycle edit did not persist");
            widgetBounds(); capture("12b-configured-cycle.png", "Actual cycle editor with rear third person disabled for the next player-input test");
        });
        waitStep("close cycle editor", 8, () -> PhysicalInput.key("Escape"));
        waitStep("close native settings", 8, () -> PhysicalInput.key("Escape"));
        waitStep("F5 through the edited cycle", 15, () -> PhysicalInput.key("F5"));
        waitStep("verify F5 skips the disabled view", 25, () -> {
            require(mode().equals("FRONT"), "Native F5 did not obey the edited cycle");
            capture("12c-custom-cycle-front.png", "Real F5 skips the disabled rear mode and enters front-facing view");
            check("custom-f5-cycle", "The native cycle editor disabled rear view; the next real F5 input skipped it and entered front-facing view.");
        });
        waitStep("advance configured cycle to shoulder", 8, () -> PhysicalInput.key("F5"));
        waitStep("verify configured shoulder transition", 20, () -> { require(mode().equals("SHOULDER"), "Edited cycle lost shoulder mode"); PhysicalInput.key("F5"); });
        waitStep("verify edited cycle retains first person", 20, () -> require(mode().equals("FIRST_PERSON"), "Edited cycle lost first person"));
        add("prepare actual held-item and swing scenario", () -> mc().screen == null && settled(20), () -> { pose(0, 0); command("scene combat"); });
        waitStep("attack through physical mouse input", 40, () -> { PhysicalInput.focus(); PhysicalInput.mouseDown(); filteredBefore = integrations ? FiguraFixture.filteredCount() : 0; });
        add("capture actual active swing", () -> settled(2) && (integrations ? FiguraFixture.attackActive() : mc().player.swinging), () -> {
            check("actual-attack-entry-point", integrations ? "Physical left mouse input activated the exact installed Better Combat attack/animation state." : "Physical left mouse input activated the vanilla player's swing.");
            capture("13-first-person-active-swing.png", integrations ? "Actual Better Combat sword swing with the original Figura test avatar; animation remains active" : "Actual vanilla held-sword swing in first person");
        });
        waitStep("release held attack", 6, PhysicalInput::mouseUp);
        waitStep("verify render-only swing filtering", 20, () -> {
            if (integrations) {
                require(FiguraFixture.hookCount() > 0, "No Figura renderer hook was actually exercised");
                require(FiguraFixture.filteredCount() >= filteredBefore, "Figura counter regressed");
                require(originalAvatarVisibility.equals(FiguraFixture.visibility()), "Swing filtering changed the avatar's native visibility state");
                REPORT.put("avatarFixtureFinal", FiguraFixture.describe());
            }
            command("scene bow");
        });
        waitStep("select bow through actual hotbar input", 40, () -> PhysicalInput.key("2"));
        waitStep("hold use item normally", 20, () -> {
            require(mc().player.getMainHandItem().is(net.minecraft.world.item.Items.BOW), "Native hotbar input did not select the fixture bow");
            pose(0, 0); PhysicalInput.rightDown();
        });
        add("verify held bow use and aiming", () -> settled(10) && mc().player.isUsingItem(), () -> {
            require(mc().player.getUseItem().is(net.minecraft.world.item.Items.BOW), "Native use input did not draw the bow");
            check("normal-hand-use", "Physical right mouse input drew the bow normally; Studio did not replace item-use or selection handlers.");
            capture("14-normal-bow-use.png", "Normal held-bow use and aiming through actual right mouse input");
        });
        waitStep("release bow normally", 8, PhysicalInput::rightUp);
        waitStep("open settings for native vanilla reset", 15, () -> PhysicalInput.key("o"));
        waitStep("use compact settings layout", 15, () -> { mc().options.guiScale().set(3); mc().resizeDisplay(); });
        waitStep("verify compact controls and page to reset", 15, () -> {
            widgetBounds(); capture("14a-settings-compact.png", "Native settings at GUI scale 3; controls remain inside the actual viewport");
        });
        waitStep("page through the real settings footer", 8, () -> clickContaining("Next"));
        waitStep("capture reset page", 15, () -> {
            widgetBounds(); capture("14b-reset-page.png", "Native settings pagination exposes the Vanilla reset action at a compact GUI scale");
        });
        waitStep("activate actual Vanilla reset button", 8, () -> clickContaining("Vanilla reset"));
        waitStep("verify native reset result", 15, () -> {
            require(!ClientRuntime.config().enabled && !ClientRuntime.config().visibleBody && !ClientRuntime.config().figuraFiltering,
                    "Vanilla reset did not turn off Studio camera/body/filter controls");
            require(mode().equals("FIRST_PERSON"), "Vanilla reset did not return to first person");
            expectPolicy(); capture("14c-vanilla-reset.png", "Actual Vanilla reset disables local camera/body/filter controls; existing connection policy remains correctly scoped");
        });
        waitStep("close reset settings", 8, () -> PhysicalInput.key("Escape"));
        waitStep("vanilla F5 to rear", 15, () -> PhysicalInput.key("F5"));
        waitStep("verify vanilla rear and retained cap", 25, () -> {
            require(mode().equals("REAR"), "Reset did not restore ordinary rear perspective");
            require(distance() <= ClientRuntime.effectiveCap() + .15, "Reset escaped the active cooperative server maximum");
            PhysicalInput.key("F5");
        });
        waitStep("verify vanilla front", 25, () -> { require(mode().equals("FRONT"), "Reset did not restore ordinary front perspective"); PhysicalInput.key("F5"); });
        waitStep("verify vanilla three-view wrap", 25, () -> {
            require(mode().equals("FIRST_PERSON"), "Reset kept an extra shoulder slot in the ordinary F5 cycle");
            check("native-vanilla-reset-and-compact-ui", "Actual paginated settings button disabled Studio controls; native F5 then cycled first/rear/front/first. All visible compact controls stayed inside the viewport; server maximum remained independent.");
            capture("14d-vanilla-cycle-restored.png", "Real first-person view after the restored vanilla three-view F5 cycle");
        });
        waitStep("leave through the actual pause menu", 20, () -> { disconnectExpected = true; PhysicalInput.key("Escape"); });
        add("click the native disconnect control", () -> mc().screen != null && settled(10), () -> clickContaining("Disconnect"));
        add("verify connection policy clears on leaving", () -> disconnectedMenu() && settled(25), () -> {
            require(ClientRuntime.serverCap().isEmpty(), "Server cap leaked after leaving the connection");
            check("policy-cleared-on-disconnect", "The real disconnect cleared serverCap before the next connection.");
            capture("15-disconnected-policy-cleared.png", "Actual native post-disconnect menu; connection-specific cap is empty in the capture manifest");
        });
        waitStep("reconnect through the player connection entry point", 8, ClientSmoke::connect);
        add("verify reconnect receives the right policy", () -> mc().player != null && mc().level != null && settled(60), () -> {
            disconnectExpected = false; expectPolicy(); command("scene open");
            check("actual-reconnect", integrations ? "Rejoining the real capped server accepted its 3-block policy again after clearing the old connection." : "Rejoining a real server without Studio retained ordinary client operation and no connection-specific cap.");
        });
        waitStep("capture reconnect", 45, () -> capture("16-reconnected.png", "Actual reconnected player session and safely applied connection policy"));
        waitStep("request fixture server completion", 10, () -> { disconnectExpected = true; command("finish"); });
        waitStep("finish hosted checks", 15, ClientSmoke::finish);
    }

    /** The supplied scripted avatar is a distinct scenario, never substituted for the synthetic occluder. */
    private static void realAvatarSteps() {
        require(integrations, "The real-avatar scenario requires the exact supplied integrations");
        add("prepare native Figura Wardrobe selection", () -> mc().player != null && mc().level != null && settled(50), () -> {
            PhysicalInput.focus(); command("scene open");
            ClientRuntime.config().visibleBody = true; ClientRuntime.save(); RealAvatarFixture.begin();
        });
        add("verify unchanged avatar through the native Figura loader", () -> settled(20) && RealAvatarFixture.ready(), () -> {
            var mods = PackagedArtifact.integrations();
            require("0.1.6+1.21.1".equals(mods.get("figura")) && "2.4.0+1.21.1".equals(mods.get("bettercombat"))
                    && "2.0.4+1.21.1".equals(mods.get("playeranimator"))
                    && "1.0.0".equals(mods.get("figura_bettercombatpal_compat")), "Real avatar did not load with the exact supplied integrations");
            REPORT.put("avatarFixture", RealAvatarFixture.describe()); expectPolicy();
            realAvatarKey = FiguraSupport.currentAvatarKey();
            check("native-unchanged-avatar-selection", "Physical Wardrobe avatar-row clicks loaded the authorized archive through Figura itself, including all nine original Lua files and 36 model animations.");
            capture("00-native-figura-selection.png", "Actual Figura Wardrobe after selecting the unchanged, user-authorized Jackalope Purple avatar");
        });
        waitStep("leave the native Wardrobe", 8, RealAvatarFixture::closeWardrobe);
        add("prepare unchanged first-person comparison", () -> mc().screen == null && settled(30), () -> {
            pose(0, 0); RealAvatarFixture.setFiltering(false); baselineTarget = target();
            require(baselineTarget.equals("block:0,66,3"), "Native aim did not retain the fixture target");
        });
        waitStep("capture actual avatar with Studio filtering off", 40, () -> {
            require(mode().equals("FIRST_PERSON"), "Avatar reference is not first person");
            capture("01-jackalope-unfiltered-first-person.png", "Unchanged Jackalope first person with Studio filtering disabled; its original Lua retains control of native visibility");
        });
        waitStep("prepare unfiltered actual-avatar attack reference", 8, () -> command("scene combat"));
        waitStep("hold native attack with the local filter off", 40, PhysicalInput::mouseDown);
        attackCapture("01a-jackalope-unfiltered-active-swing.png", "Reference only: unchanged Jackalope active Better Combat swing with Studio filtering off", .35, .65);
        waitStep("release the unfiltered attack reference", 8, PhysicalInput::mouseUp);
        waitStep("restore the ordinary target scene", 35, () -> command("scene open"));
        waitStep("open Studio settings through its native key", 8, () -> PhysicalInput.key("o"));
        waitStep("open the actual per-avatar editor", 15, () -> clickContaining("Figura: choose hidden parts"));
        waitStep("search the authored Jackalope head branch", 15, () -> {
            require(mc().screen.getClass().getSimpleName().equals("FiguraScreen"), "Jackalope parts editor did not open");
            for (var child : mc().screen.children()) if (child instanceof EditBox edit) {
                PhysicalInput.click(edit); PhysicalInput.text(RealAvatarFixture.searchTerm()); return;
            }
            throw new IllegalStateException("Jackalope parts editor has no native search field");
        });
        waitStep("enable the per-avatar local filter through its real button", 15, () -> clickContaining("Local filter: Off"));
        waitStep("select only the authored head branch", 15, () -> clickContaining("[Avatar]"));
        waitStep("verify the native Jackalope selection", 15, () -> {
            require(ClientRuntime.config().figuraFiltering && FiguraSupport.isExplicitlyHidden(RealAvatarFixture.selectedHeadPath()),
                    "Actual editor did not persist the authored head rule");
            widgetBounds(); filteredBefore = RealAvatarFixture.filteredCount();
            check("native-authored-head-selection", "Native search text and real editor buttons selected " + RealAvatarFixture.selectedHeadPath() + ". Original model files, scripts, animations and native part state were not edited.");
            capture("02-jackalope-native-head-rule.png", "Actual per-avatar editor selecting the authored Jackalope head branch for local first person");
        });
        waitStep("close Jackalope parts editor", 8, () -> PhysicalInput.key("Escape"));
        waitStep("return from Studio settings to the player", 8, () -> PhysicalInput.key("Escape"));
        waitStep("capture selected first-person rule", 35, () -> {
            require(mc().screen == null && mode().equals("FIRST_PERSON"), "Player did not return to first person");
            unchangedTarget();
            check("script-owned-visibility", "The authored Lua may already hide head/body in first person. Filtered counter delta after selecting the rule: "
                    + (RealAvatarFixture.filteredCount() - filteredBefore) + "; zero is recorded as a redundant rule, not proof that scripts were overridden.");
            capture("03-jackalope-filtered-first-person.png", "Unchanged scripted Jackalope first person with its selected local head rule; original Lua visibility remains authoritative");
        });
        waitStep("F5 to real avatar rear view", 8, () -> PhysicalInput.key("F5"));
        waitStep("capture unchanged rear avatar", 35, () -> {
            require(mode().equals("REAR"), "F5 did not reach rear view"); unchangedTarget(); collisionSafe();
            filteredBefore = RealAvatarFixture.filteredCount();
            capture("04-jackalope-rear.png", "Normal Jackalope rear third person while the local first-person rule is enabled");
        });
        waitStep("verify rear view does not apply first-person rules", 15, () -> {
            require(RealAvatarFixture.filteredCount() == filteredBefore, "First-person Jackalope rule leaked into rear view"); PhysicalInput.key("F5");
        });
        waitStep("capture front avatar with filter off", 35, () -> {
            require(mode().equals("FRONT"), "F5 did not reach front view"); RealAvatarFixture.setFiltering(false);
        });
        waitStep("record native third-person reference", 25, () -> {
            unchangedTarget(); capture("05-jackalope-front-filter-off.png", "Normal front-facing Jackalope with Studio filter off; same scene and authored scripts as the next comparison");
        });
        waitStep("enable head rule without mutating third-person state", 8, () -> {
            Map<String, Boolean> before = RealAvatarFixture.visibility(); RealAvatarFixture.setFiltering(true);
            require(before.equals(RealAvatarFixture.visibility()), "Selecting a local rule mutated native Jackalope part state");
            filteredBefore = RealAvatarFixture.filteredCount();
        });
        waitStep("verify normal front appearance and capture", 30, () -> {
            require(RealAvatarFixture.filteredCount() == filteredBefore, "Jackalope filter affected front-facing rendering");
            check("normal-third-person-scripted-avatar", "Head-rule changes left every native part visibility value unchanged in the same front-view context, and the real Figura filter counter stayed unchanged across subsequent third-person frames. Original captures show both settings.");
            capture("06-jackalope-front-filter-on.png", "Same normal front-facing Jackalope with Studio head rule on; first-person filtering remains inactive in this view");
        });
        waitStep("F5 to actual avatar shoulder", 8, () -> PhysicalInput.key("F5"));
        waitStep("capture real avatar shoulder and native aim", 35, () -> {
            require(mode().equals("SHOULDER"), "F5 did not reach shoulder view"); unchangedTarget(); collisionSafe(); shoulderFrame(true);
            firstShoulderX = mc().gameRenderer.getMainCamera().getPosition().x - mc().player.getEyePosition().x;
            capture("07-jackalope-shoulder.png", "Unchanged Jackalope shoulder view with projected original native target and fixed camera direction");
        });
        waitStep("swap the real avatar shoulder", 8, () -> PhysicalInput.key("h"));
        waitStep("verify opposite real avatar shoulder", 30, () -> {
            require(firstShoulderX * (mc().gameRenderer.getMainCamera().getPosition().x - mc().player.getEyePosition().x) < 0,
                    "Shoulder key did not swap the real avatar view");
            unchangedTarget(); collisionSafe(); shoulderFrame(true);
            capture("08-jackalope-other-shoulder.png", "Opposite shoulder through real input; original Lua, aim and camera direction remain intact");
        });
        waitStep("hold close zoom for actual avatar", 8, () -> PhysicalInput.down("j"));
        waitStep("release actual-avatar close zoom", 50, () -> PhysicalInput.up("j"));
        waitStep("capture real avatar at close zoom", 35, () -> {
            nearDistance = distance(); require(nearDistance < 2, "Jackalope close zoom did not approach the player");
            collisionSafe(); capture("09-jackalope-close.png", "Close Jackalope shoulder zoom remains available below the dedicated server maximum");
        });
        waitStep("hold wide zoom for actual avatar", 8, () -> PhysicalInput.down("k"));
        waitStep("release actual-avatar wide zoom", 80, () -> PhysicalInput.up("k"));
        waitStep("verify actual-avatar server cap", 40, () -> {
            expectPolicy(); require(distance() > nearDistance + .5 && distance() <= 3.15, "Jackalope camera did not respect near/far cap behavior");
            require(mc().options.fov().get() == originalFov, "Jackalope distance zoom changed FOV");
            capture("10-jackalope-capped-wide.png", "Wide Jackalope zoom request constrained by the real server's three-block maximum"); command("scene wall");
        });
        waitStep("verify actual-avatar wall collision", 40, () -> {
            collisionSafe(); shoulderFrame(true); require(distance() < 2 && mc().gameRenderer.getMainCamera().getPosition().z > -1.1, "Jackalope camera crossed the wall");
            capture("11-jackalope-wall.png", "Actual Jackalope camera tucked against the same tight wall with native-target projection enabled");
        });
        waitStep("restore open scene and first-person perspective", 8, () -> { command("scene combat"); PhysicalInput.key("F5"); });
        waitStep("start actual first-person Better Combat attack", 45, () -> {
            require(mode().equals("FIRST_PERSON"), "Jackalope cycle did not wrap to first person"); pose(0, 0); PhysicalInput.mouseDown();
        });
        attackCapture("12a-jackalope-first-swing-early.png", "First-person Jackalope Better Combat swing, early native keyframe phase", .05, .30);
        attackCapture("12b-jackalope-first-swing-middle.png", "First-person Jackalope Better Combat swing, middle native keyframe phase", .35, .65);
        attackCapture("12c-jackalope-first-swing-late.png", "First-person Jackalope Better Combat swing, late native keyframe phase", .70, .96);
        waitStep("release actual first-person attack", 8, PhysicalInput::mouseUp);
        waitStep("enter rear view for third-person animation regression", 35, () -> PhysicalInput.key("F5"));
        waitStep("start actual third-person Better Combat attack", 35, () -> {
            require(mode().equals("REAR"), "Third-person animation fixture is not rear view"); filteredBefore = RealAvatarFixture.filteredCount(); PhysicalInput.mouseDown();
        });
        attackCapture("13a-jackalope-third-swing-early.png", "Normal third-person Jackalope Better Combat swing, early native keyframe phase", .05, .30);
        attackCapture("13b-jackalope-third-swing-middle.png", "Normal third-person Jackalope Better Combat swing, middle native keyframe phase", .35, .65);
        attackCapture("13c-jackalope-third-swing-late.png", "Normal third-person Jackalope Better Combat swing, late native keyframe phase", .70, .96);
        waitStep("release actual third-person attack", 8, PhysicalInput::mouseUp);
        waitStep("verify attack scope and Lua health", 35, () -> {
            require(RealAvatarFixture.filteredCount() == filteredBefore, "First-person rules changed third-person Better Combat rendering");
            require(RealAvatarFixture.hookCount() > 0, "The actual Figura renderer hook was not exercised");
            REPORT.put("avatarFixtureFinal", RealAvatarFixture.describe());
            check("actual-scripted-avatar-better-combat", "Real held mouse input drove exact Better Combat attacks. Early/middle/late first- and third-person captures were gated on actual active keyframe state at capture time; third-person filtered count stayed unchanged and original Lua remained healthy.");
            PhysicalInput.key("F5");
        });
        waitStep("capture front after actual animation", 30, () -> {
            require(mode().equals("FRONT"), "Post-animation view is not front-facing");
            capture("14-jackalope-front-after-swing.png", "Normal front-facing Jackalope after the active first- and third-person Better Combat sequences");
        });
        waitStep("return through shoulder toward first person", 8, () -> PhysicalInput.key("F5"));
        waitStep("complete real F5 wrap", 20, () -> PhysicalInput.key("F5"));
        waitStep("prepare normal held-item use", 25, () -> { require(mode().equals("FIRST_PERSON"), "Real avatar did not wrap back to first person"); command("scene bow"); });
        waitStep("select the actual bow hotbar slot", 35, () -> PhysicalInput.key("2"));
        waitStep("draw the bow through physical use input", 20, PhysicalInput::rightDown);
        add("capture actual-avatar normal hand use", () -> settled(12) && mc().player.isUsingItem(), () -> {
            require(mc().player.getUseItem().is(net.minecraft.world.item.Items.BOW), "Native Jackalope use input did not draw the bow");
            capture("15-jackalope-normal-bow-use.png", "Unchanged Jackalope first-person bow use through native mouse input");
        });
        waitStep("release the real avatar bow", 8, PhysicalInput::rightUp);
        waitStep("leave the actual-avatar server through pause", 20, () -> { disconnectExpected = true; PhysicalInput.key("Escape"); });
        add("click actual-avatar disconnect", () -> mc().screen != null && settled(10), () -> clickContaining("Disconnect"));
        add("verify actual-avatar connection policy is cleared", () -> disconnectedMenu() && settled(25), () -> {
            require(ClientRuntime.serverCap().isEmpty(), "Jackalope session cap survived disconnection");
            capture("16-jackalope-disconnected.png", "Native post-disconnect menu; actual avatar session's connection policy has been cleared");
        });
        waitStep("reconnect actual-avatar player", 8, ClientSmoke::connect);
        add("verify actual-avatar reconnect policy", () -> mc().player != null && mc().level != null && settled(60), () -> {
            disconnectExpected = false; expectPolicy(); command("scene open");
            REPORT.put("avatarAfterReconnect", RealAvatarFixture.describe());
            check("actual-avatar-reconnect", "The player left through the native pause menu, the prior cap cleared, and the next real connection received the server maximum again. Native Figura avatar state is recorded before any explicit re-selection; the camera/cap test does not silently reload it.");
        });
        waitStep("capture the real avatar reconnect", 45, () -> capture("17-jackalope-reconnected.png", "Reconnected camera/cap session with native Figura load state recorded before the explicit Wardrobe re-selection test"));
        waitStep("explicitly reopen native Wardrobe after reconnect", 8, RealAvatarFixture::begin);
        add("verify manual avatar re-selection retains its local rule", () -> settled(20) && RealAvatarFixture.ready(), () -> {
            require(realAvatarKey.equals(FiguraSupport.currentAvatarKey()), "Unchanged reselected avatar did not retain its content fingerprint");
            require(FiguraSupport.isExplicitlyHidden(RealAvatarFixture.selectedHeadPath()), "Per-avatar head rule did not survive native unload and manual re-selection");
            REPORT.put("avatarAfterExplicitReselection", RealAvatarFixture.describe());
            check("explicit-avatar-reselection-persistence", "After separately recording native post-reconnect avatar state, the fixture explicitly reopened Wardrobe and clicked the same original avatar. Its fingerprint and selected head rule persisted. This is a disclosed player action, not automatic reload behavior added by Studio.");
            RealAvatarFixture.closeWardrobe();
        });
        add("capture the explicitly reselected avatar", () -> mc().screen == null && settled(35), () -> {
            expectPolicy(); require(mode().equals("FIRST_PERSON"), "Reselected avatar is not in the expected first-person view");
            capture("18-jackalope-explicitly-reselected.png", "First person after explicit native Wardrobe re-selection; the same avatar fingerprint and local head rule persisted across reconnect");
        });
        waitStep("complete the actual-avatar server fixture", 10, () -> { disconnectExpected = true; command("finish"); });
        waitStep("finish actual-avatar hosted checks", 15, ClientSmoke::finish);
    }

    private static void attackCapture(String filename, String description, double minimum, double maximum) {
        add("request " + description, () -> settled(2) && RealAvatarFixture.attackActive(), () -> {
            capture(filename, description);
            captureCondition = () -> RealAvatarFixture.attackActive()
                    && RealAvatarFixture.attackProgress() >= minimum && RealAvatarFixture.attackProgress() <= maximum;
        });
    }

    private static void bind(KeyMapping mapping, int glfwKey) { mapping.setKey(InputConstants.Type.KEYSYM.getOrCreate(glfwKey)); }
    private static void connect() {
        ConnectScreen.startConnecting(new TitleScreen(), mc(), ServerAddress.parseString("127.0.0.1:25565"),
                new ServerData("Disposable hosted Viewpoint fixture", "127.0.0.1:25565", ServerData.Type.OTHER), false, null);
    }
    private static void command(String suffix) { mc().player.connection.sendCommand("viewpointprobe " + suffix); }
    private static void pose(float yaw, float pitch) {
        mc().player.setYRot(yaw); mc().player.setXRot(pitch); mc().player.yRotO = yaw; mc().player.xRotO = pitch;
    }
    private static String target() {
        if (mc().hitResult instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK) {
            BlockPos p = block.getBlockPos(); return "block:" + p.getX() + "," + p.getY() + "," + p.getZ();
        }
        return mc().hitResult == null ? "none" : mc().hitResult.getType().name();
    }
    private static void unchangedTarget() { require(target().equals(baselineTarget), "Camera changed native crosshair target: " + target()); }
    private static double distance() { return mc().gameRenderer.getMainCamera().getPosition().distanceTo(mc().player.getEyePosition()); }
    private static double angleDifference(float a, float b) { return Math.abs(net.minecraft.util.Mth.wrapDegrees(a - b)); }
    private static boolean disconnectedMenu() {
        return mc().player == null && mc().getConnection() == null
                && (mc().screen instanceof TitleScreen || mc().screen instanceof JoinMultiplayerScreen);
    }
    private static void shoulderFrame(boolean requireProjection) {
        require(angleDifference(mc().gameRenderer.getMainCamera().getYRot(), mc().player.getYRot()) < .01,
                "Shoulder collision or offset changed camera yaw");
        require(Math.abs(mc().gameRenderer.getMainCamera().getXRot() - mc().player.getXRot()) < .01,
                "Shoulder collision or offset changed camera pitch");
        var aim = ShoulderAim.diagnostics();
        if (requireProjection) require(aim.projected(), "Native picked target did not project: " + aim.fallback());
        if (aim.projected()) require(aim.projectedX() >= 0 && aim.projectedX() <= aim.guiWidth()
                && aim.projectedY() >= 0 && aim.projectedY() <= aim.guiHeight(), "Projected native reticle escaped the viewport");
    }
    private static void collisionSafe() {
        Vec3 eye = mc().player.getEyePosition(), camera = mc().gameRenderer.getMainCamera().getPosition();
        var hit = mc().level.clip(new ClipContext(eye, camera, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc().player));
        require(hit.getType() == HitResult.Type.MISS, "Solid block intersects the actual eye-to-camera path: " + hit.getBlockPos());
        AABB box = new AABB(camera.x - .075, camera.y - .075, camera.z - .075, camera.x + .075, camera.y + .075, camera.z + .075);
        require(!mc().level.getBlockCollisions(mc().player, box).iterator().hasNext(), "Actual near-camera volume overlaps a solid block");
    }
    private static void expectPolicy() {
        if (integrations) require(ClientRuntime.serverCap().isPresent() && Math.abs(ClientRuntime.serverCap().getAsDouble() - 3) < .001, "Actual dedicated server did not publish the expected 3-block cap");
        else require(ClientRuntime.serverCap().isEmpty(), "No-companion server unexpectedly imposed Studio policy");
    }
    private static void clickContaining(String text) {
        for (var child : mc().screen.children()) if (child instanceof AbstractWidget widget && widget.getMessage().getString().contains(text)) {
            PhysicalInput.click(widget); return;
        }
        throw new IllegalStateException("Native screen has no clickable control containing " + text);
    }
    private static void widgetBounds() {
        require(mc().screen != null, "No native screen to inspect");
        for (var child : mc().screen.children()) if (child instanceof AbstractWidget widget && widget.visible) {
            require(widget.getX() >= 0 && widget.getY() >= 0 && widget.getX() + widget.getWidth() <= mc().screen.width
                    && widget.getY() + widget.getHeight() <= mc().screen.height,
                    "Native control is outside the viewport: " + widget.getMessage().getString());
        }
    }
    private static void capture(String name, String scope) {
        if (captureName != null) throw new IllegalStateException("Previous capture is still pending");
        captureName = name; captureScope = scope; captureAfter = frames + 3; captureCondition = () -> true;
    }
    private static Map<String, Object> state() {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("mode", mode()); state.put("requestedDistance", ClientRuntime.config().requestedDistance);
        state.put("configuredCycle", ClientRuntime.config().cycle.stream().map(Enum::name).toList());
        state.put("effectiveCap", ClientRuntime.effectiveCap());
        state.put("serverCap", ClientRuntime.serverCap().isPresent() ? ClientRuntime.serverCap().getAsDouble() : null);
        state.put("diagnostics", String.valueOf(ClientRuntime.diagnostics()));
        state.put("alignShoulderCrosshair", ClientRuntime.config().alignShoulderCrosshair);
        state.put("nativeCrosshairProjection", ShoulderAim.diagnostics());
        if (mc().player != null) {
            Vec3 c = mc().gameRenderer.getMainCamera().getPosition();
            Vec3 eye = mc().player.getEyePosition();
            state.put("camera", List.of(c.x, c.y, c.z)); state.put("eye", List.of(eye.x, eye.y, eye.z));
            state.put("cameraYaw", mc().gameRenderer.getMainCamera().getYRot()); state.put("cameraPitch", mc().gameRenderer.getMainCamera().getXRot());
            state.put("playerYaw", mc().player.getYRot()); state.put("playerPitch", mc().player.getXRot()); state.put("distance", distance()); state.put("nativeTarget", target());
            state.put("usingItem", mc().player.isUsingItem()); state.put("vanillaSwinging", mc().player.swinging);
            if (realAvatar) {
                state.put("figuraFilteredParts", RealAvatarFixture.filteredCount()); state.put("figuraHookInvocations", RealAvatarFixture.hookCount());
                state.put("betterCombatAttackActive", RealAvatarFixture.attackActive()); state.put("betterCombatAttackState", RealAvatarFixture.attackState());
                state.put("authoredHeadPath", RealAvatarFixture.selectedHeadPath()); state.put("avatarNativeVisibility", RealAvatarFixture.visibility());
            } else if (integrations) { state.put("figuraFilteredParts", FiguraFixture.filteredCount()); state.put("figuraHookInvocations", FiguraFixture.hookCount()); state.put("betterCombatAttackActive", FiguraFixture.attackActive()); }
        }
        return state;
    }
    private static void require(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
    private static void check(String name, String detail) { CHECKS.add(Map.of("name", name, "status", "PASS", "detail", detail)); }
    private static void write(String status, String error) throws Exception {
        Files.createDirectories(output()); REPORT.put("status", status); REPORT.put("lastStep", step < STEPS.size() ? STEPS.get(step).name() : "finished");
        if (error != null) REPORT.put("error", error);
        Files.writeString(output().resolve("client.json"), new GsonBuilder().serializeNulls().setPrettyPrinting().create().toJson(REPORT));
    }
    private static void finish() {
        try { write("PASS", null); finished = true; mc().stop(); } catch (Throwable error) { fail(error); }
    }
    private static void fail(Throwable error) {
        if (finished) return; finished = true; captureName = null;
        try { PhysicalInput.mouseUp(); PhysicalInput.rightUp(); } catch (Throwable ignored) { }
        error.printStackTrace();
        try { write("FAIL", error.toString()); } catch (Exception ignored) { }
        mc().stop();
    }
}
