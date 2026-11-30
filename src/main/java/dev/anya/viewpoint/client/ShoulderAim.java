package dev.anya.viewpoint.client;

import dev.anya.viewpoint.core.CameraMode;
import dev.anya.viewpoint.integration.FiguraSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector4f;

/** Projects the existing native pick for the HUD; never performs picking or changes the camera. */
public final class ShoulderAim {
    public record Diagnostics(boolean projected, double offsetX, double offsetY,
                              double projectedX, double projectedY, int guiWidth, int guiHeight,
                              String fallback) { }
    private static Diagnostics diagnostics = new Diagnostics(false, 0, 0, 0, 0, 0, 0, "No rendered world");

    private ShoulderAim() { }

    /** The HUD uses exactly the same ordinary local shoulder-view scope as the camera controller. */
    public static boolean ownsView() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && !mc.player.isSpectator() && !mc.player.isSleeping()
                && mc.gameRenderer.getMainCamera().getEntity() == mc.player
                && ClientRuntime.isActive() && ClientRuntime.mode() == CameraMode.SHOULDER
                && !FiguraSupport.hasScriptedCamera();
    }

    public static Diagnostics diagnostics() { return diagnostics; }

    public static void beginFrame(RenderFrameEvent.Pre event) {
        // A frame without a world render must not reuse a prior server's or prior view's projection.
        fallback("No rendered world");
    }

    public static void capture(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc = Minecraft.getInstance();
        if (!ownsView() || event.getCamera() != mc.gameRenderer.getMainCamera()) {
            fallback("Native or delegated camera"); return;
        }
        if (!ClientRuntime.config().alignShoulderCrosshair) {
            fallback("Centered crosshair selected"); return;
        }
        if (mc.hitResult == null) { fallback("No native pick"); return; }

        // 1.21.1 renders camera-relative positions. These are the exact matrices supplied to
        // LevelRenderer for this frame, including its FOV, view bob and other projection effects.
        // A MISS still supplies the native pick's endpoint; no additional ray or reach is invented.
        Vec3 relative = mc.hitResult.getLocation().subtract(event.getCamera().getPosition());
        if (!Double.isFinite(relative.x) || !Double.isFinite(relative.y) || !Double.isFinite(relative.z)) {
            fallback("Invalid native pick"); return;
        }
        Vector4f clip = new Vector4f((float) relative.x, (float) relative.y, (float) relative.z, 1);
        event.getModelViewMatrix().transform(clip);
        event.getProjectionMatrix().transform(clip);
        if (!Float.isFinite(clip.x) || !Float.isFinite(clip.y) || !Float.isFinite(clip.z)
                || !Float.isFinite(clip.w) || clip.w <= 0.0001F) {
            fallback("Pick behind camera or invalid projection"); return;
        }
        double x = clip.x / (double) clip.w, y = clip.y / (double) clip.w, z = clip.z / (double) clip.w;
        if (x < -1 || x > 1 || y < -1 || y > 1 || z < -1 || z > 1) {
            // Keep the original centered HUD rather than drawing an off-screen or edge-clamped target.
            fallback("Pick outside rendered view"); return;
        }
        int width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();
        double screenX = (x + 1) * width * 0.5, screenY = (1 - y) * height * 0.5;
        diagnostics = new Diagnostics(true, screenX - width * 0.5, screenY - height * 0.5,
                screenX, screenY, width, height, "");
    }

    private static void fallback(String reason) {
        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();
        diagnostics = new Diagnostics(false, 0, 0, width * 0.5, height * 0.5, width, height, reason);
    }
}
