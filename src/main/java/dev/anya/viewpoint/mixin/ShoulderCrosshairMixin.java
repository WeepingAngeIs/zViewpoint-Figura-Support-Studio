package dev.anya.viewpoint.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.anya.viewpoint.client.ClientRuntime;
import dev.anya.viewpoint.client.ShoulderAim;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
public abstract class ShoulderCrosshairMixin {
    @ModifyExpressionValue(method = "renderCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
    private boolean viewpointstudio$existingCrosshair(boolean original) {
        return original || ShoulderAim.ownsView();
    }

    @WrapMethod(method = "renderCrosshair")
    private void viewpointstudio$projectExistingCrosshair(GuiGraphics graphics, DeltaTracker partialTick,
                                                         Operation<Void> original) {
        var aim = ShoulderAim.diagnostics();
        if (!ShoulderAim.ownsView() || !ClientRuntime.config().alignShoulderCrosshair || !aim.projected()) {
            original.call(graphics, partialTick); return;
        }
        // Retain vanilla's texture, attack indicator, blend rules, and other mods' hooks.
        // Wrapping the method keeps its early returns/cancellations inside a balanced pose scope.
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(aim.offsetX(), aim.offsetY(), 0);
            original.call(graphics, partialTick);
        } finally {
            graphics.pose().popPose();
        }
    }
}
