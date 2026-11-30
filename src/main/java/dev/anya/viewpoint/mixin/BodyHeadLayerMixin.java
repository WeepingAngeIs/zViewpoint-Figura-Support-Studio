package dev.anya.viewpoint.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.anya.viewpoint.client.FirstPersonBody;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CustomHeadLayer.class)
public abstract class BodyHeadLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void viewpointstudio$headAttachments(PoseStack stack, MultiBufferSource buffer, int light, LivingEntity entity,
            float limbSwing, float limbAmount, float partialTick, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (FirstPersonBody.isRendering() && entity == Minecraft.getInstance().player) ci.cancel();
    }
}
