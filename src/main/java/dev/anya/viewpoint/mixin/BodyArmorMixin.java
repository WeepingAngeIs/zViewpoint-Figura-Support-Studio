package dev.anya.viewpoint.mixin;

import dev.anya.viewpoint.client.FirstPersonBody;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class BodyArmorMixin {
    @Inject(method = "setPartVisibility", at = @At("RETURN"))
    private void viewpointstudio$bodyArmor(HumanoidModel<?> model, EquipmentSlot slot, CallbackInfo ci) {
        if (!FirstPersonBody.isRendering()) return;
        model.head.visible = false; model.hat.visible = false;
        model.rightArm.visible = false; model.leftArm.visible = false;
    }
}
