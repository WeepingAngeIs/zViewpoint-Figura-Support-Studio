package dev.anya.viewpoint.mixin.figura;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.anya.viewpoint.integration.FiguraSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Local vertex/task filtering, leaving Figura's animation and Lua visibility untouched. */
@Pseudo
@Mixin(targets = "org.figuramc.figura.model.rendering.ImmediateAvatarRenderer", remap = false)
public abstract class FiguraModelFilterMixin {
    @ModifyExpressionValue(
            method = "renderPart(Lorg/figuramc/figura/model/FiguraModelPart;[IZ)Z",
            at = @At(value = "INVOKE", target = "Lorg/figuramc/figura/model/rendering/PartFilterScheme;test(Lorg/figuramc/figura/model/ParentType;Z)Ljava/lang/Boolean;"),
            require = 1)
    private Boolean viewpointstudio$filter(Boolean original, @Coerce Object part, int[] complexity, boolean previous) {
        return FiguraSupport.filterPredicate(original, part, this);
    }
}
