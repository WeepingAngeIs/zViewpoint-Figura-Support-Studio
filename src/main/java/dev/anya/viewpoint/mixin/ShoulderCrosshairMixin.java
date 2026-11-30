package dev.anya.viewpoint.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.anya.viewpoint.client.ClientRuntime;
import dev.anya.viewpoint.core.CameraMode;
import dev.anya.viewpoint.integration.FiguraSupport;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
public abstract class ShoulderCrosshairMixin {
    @ModifyExpressionValue(method = "renderCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
    private boolean viewpointstudio$existingCrosshair(boolean original) {
        return original || (ClientRuntime.isActive() && ClientRuntime.mode() == CameraMode.SHOULDER
                && !FiguraSupport.hasScriptedCamera());
    }
}
