package dev.anya.viewpoint.mixin;

import dev.anya.viewpoint.client.FirstPersonBody;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class PlayerModelMixin {
    @Inject(method = "setModelProperties", at = @At("RETURN"))
    private void viewpointstudio$bodyOnly(AbstractClientPlayer player, CallbackInfo ci) {
        if (!FirstPersonBody.isRendering() || player != Minecraft.getInstance().player) return;
        var model = ((PlayerRenderer) (Object) this).getModel();
        model.head.visible = false; model.hat.visible = false;
        model.rightArm.visible = false; model.leftArm.visible = false;
        model.rightSleeve.visible = false; model.leftSleeve.visible = false;
    }
}
