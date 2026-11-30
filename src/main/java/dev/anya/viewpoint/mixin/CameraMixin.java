package dev.anya.viewpoint.mixin;

import dev.anya.viewpoint.client.CameraController;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Camera.class, priority = 900)
public abstract class CameraMixin {
    @Shadow private float eyeHeight;
    @Shadow private float eyeHeightOld;
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Inject(method = "setup", at = @At("RETURN"))
    private void viewpointstudio$position(BlockGetter level, Entity entity, boolean detached, boolean reverse,
                                        float partialTick, CallbackInfo ci) {
        Vec3 eye = new Vec3(Mth.lerp(partialTick, entity.xo, entity.getX()),
                Mth.lerp(partialTick, entity.yo, entity.getY()) + Mth.lerp(partialTick, eyeHeightOld, eyeHeight),
                Mth.lerp(partialTick, entity.zo, entity.getZ()));
        CameraController.Pose pose = CameraController.apply((Camera) (Object) this, level, entity, eye, partialTick);
        if (pose != null) {
            setPosition(pose.position());
            if (pose.yaw() != null && pose.pitch() != null) setRotation(pose.yaw(), pose.pitch());
        }
    }
}
