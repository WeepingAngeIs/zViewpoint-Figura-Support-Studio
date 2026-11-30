package dev.anya.viewpoint.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.anya.viewpoint.client.FirstPersonBody;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class BodyArmorMixin {
    @Unique private boolean viewpointstudio$localBodyArmor;

    // NeoForge 21.1.249 adds these six animation arguments; its legacy overload delegates here.
    @WrapMethod(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            remap = false)
    private void viewpointstudio$scopeArmor(PoseStack stack, MultiBufferSource buffers, LivingEntity entity,
            EquipmentSlot slot, int light, HumanoidModel<?> model, float limbSwing, float limbAmount,
            float partialTick, float age, float headYaw, float headPitch, Operation<Void> original) {
        boolean previous = viewpointstudio$localBodyArmor;
        viewpointstudio$localBodyArmor = FirstPersonBody.isRendering() && entity == Minecraft.getInstance().player;
        try {
            original.call(stack, buffers, entity, slot, light, model, limbSwing, limbAmount,
                    partialTick, age, headYaw, headPitch);
        } finally {
            // A nested Figura entity task or thrown renderer must not leak the local filter.
            viewpointstudio$localBodyArmor = previous;
        }
    }

    @Inject(method = "setPartVisibility", at = @At("RETURN"))
    private void viewpointstudio$bodyArmor(HumanoidModel<?> model, EquipmentSlot slot, CallbackInfo ci) {
        if (!FirstPersonBody.isRendering() || !viewpointstudio$localBodyArmor) return;
        model.head.visible = false; model.hat.visible = false;
        model.rightArm.visible = false; model.leftArm.visible = false;
    }
}
