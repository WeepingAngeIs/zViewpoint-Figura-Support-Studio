package dev.anya.viewpoint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.anya.viewpoint.integration.FiguraSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import java.util.IdentityHashMap;
import java.util.Map;

public final class FirstPersonBody {
    private static boolean rendering;
    private FirstPersonBody() { }
    public static boolean isRendering() { return rendering; }
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || rendering) return;
        Minecraft mc = Minecraft.getInstance();
        if (!ClientRuntime.isActive() || !ClientRuntime.config().visibleBody || mc.player == null
                || mc.level == null || mc.screen != null || mc.getCameraEntity() != mc.player
                || !mc.options.getCameraType().isFirstPerson() || mc.player.isSpectator()
                || mc.player.isSleeping() || mc.player.isInvisible() || FiguraSupport.hasScriptedCamera()
                || FiguraSupport.nativeFirstPersonBodyActive()) return;
        var dispatcher = mc.getEntityRenderDispatcher();
        if (!(dispatcher.getRenderer(mc.player) instanceof PlayerRenderer renderer)) return;
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        var player = mc.player;
        Vec3 renderOffset = renderer.getRenderOffset(player, partialTick);
        PoseStack stack = event.getPoseStack();
        PlayerModel<?> model = renderer.getModel();
        Map<ModelPart, Boolean> visibility = new IdentityHashMap<>();
        for (ModelPart part : new ModelPart[]{model.head, model.hat, model.rightArm, model.leftArm,
                model.rightSleeve, model.leftSleeve, model.body, model.jacket, model.rightLeg,
                model.leftLeg, model.rightPants, model.leftPants}) visibility.put(part, part.visible);
        stack.pushPose();
        try {
            rendering = true;
            stack.translate(Mth.lerp(partialTick, player.xOld, player.getX()) - camera.x + renderOffset.x,
                    Mth.lerp(partialTick, player.yOld, player.getY()) - camera.y + renderOffset.y,
                    Mth.lerp(partialTick, player.zOld, player.getZ()) - camera.z + renderOffset.z);
            renderer.render(player, Mth.rotLerp(partialTick, player.yRotO, player.getYRot()), partialTick,
                    stack, mc.renderBuffers().bufferSource(), dispatcher.getPackedLightCoords(player, partialTick));
        } finally {
            rendering = false;
            visibility.forEach((part, visible) -> part.visible = visible);
            stack.popPose();
        }
    }
}
