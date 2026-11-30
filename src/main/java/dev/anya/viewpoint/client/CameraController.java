package dev.anya.viewpoint.client;

import dev.anya.viewpoint.core.CameraMode;
import dev.anya.viewpoint.core.CameraRules;
import dev.anya.viewpoint.core.ClientConfig;
import dev.anya.viewpoint.integration.FiguraSupport;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

/** Owns only the rendered camera. Player rotation, picking, reach, and the HUD are untouched. */
public final class CameraController {
    public record Pose(Vec3 position, Float yaw, Float pitch) { }
    private static long previousFrame;
    private static double smoothDistance = Double.NaN, smoothShoulder, actualDistance;
    private static Vec3 previousEye;
    private static CameraMode previousMode;
    private CameraController() { }
    public static void reset() { previousFrame = 0; smoothDistance = Double.NaN; previousEye = null; previousMode = null; }

    public static Pose apply(Camera camera, BlockGetter blocks, Entity entity, Vec3 eye, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (entity != mc.player || mc.player == null || mc.level == null || mc.player.isSpectator()
                || (entity instanceof LivingEntity living && living.isSleeping())) {
            ClientRuntime.diagnostic(eye.distanceTo(camera.getPosition()), 1, "Vanilla entity camera");
            reset(); return null;
        }
        CameraMode mode = ClientRuntime.mode();
        if (mode == CameraMode.FIRST_PERSON) { ClientRuntime.diagnostic(0, 1, ""); reset(); return null; }
        if (!ClientRuntime.isActive() || FiguraSupport.hasScriptedCamera()) {
            ClientRuntime.diagnostic(eye.distanceTo(camera.getPosition()), 1, ClientRuntime.warning());
            reset();
            // A vanilla reset or another legitimate camera can make the view shorter, never evade
            // a connected server's cooperative maximum. Preserve its exact rotation and direction.
            if (ClientRuntime.serverCap().isPresent()) {
                Vec3 original = camera.getPosition().subtract(eye);
                double length = original.length(), cap = ClientRuntime.effectiveCap();
                if (length > cap) {
                    Vec3 bounded = original.scale(cap / length);
                    double fraction = safeFraction(blocks, entity, eye, bounded);
                    Vec3 position = eye.add(bounded.scale(fraction));
                    ClientRuntime.diagnostic(eye.distanceTo(position), fraction, "Existing view constrained by Studio server maximum");
                    return new Pose(position, null, null);
                }
            }
            return null;
        }
        ClientConfig config = ClientRuntime.config();
        long now = System.nanoTime();
        double dt = previousFrame == 0 ? 1.0 / 60 : (now - previousFrame) / 1_000_000_000.0;
        previousFrame = now;
        double desired = Math.min(config.requestedDistance, ClientRuntime.effectiveCap());
        double lateral = mode == CameraMode.SHOULDER ? config.shoulderOffset * (config.rightShoulder ? 1 : -1) : 0;
        boolean reset = !Double.isFinite(smoothDistance) || previousMode != mode || previousEye == null || eye.distanceToSqr(previousEye) > 64;
        double alpha = CameraRules.smoothingAlpha(dt, config.transitionSeconds);
        if (reset) { smoothDistance = desired; smoothShoulder = lateral; actualDistance = desired; }
        else { smoothDistance += (desired - smoothDistance) * alpha; smoothShoulder += (lateral - smoothShoulder) * alpha; }
        smoothDistance = Math.min(smoothDistance, ClientRuntime.effectiveCap());
        Vec3 look = Vec3.directionFromRotation(camera.getXRot(), camera.getYRot());
        Vec3 right = Vec3.directionFromRotation(0, camera.getYRot() + 90);
        Vec3 delta = look.scale(-smoothDistance).add(right.scale(smoothShoulder));
        if (mode == CameraMode.SHOULDER) delta = delta.add(0, config.verticalOffset, 0);
        double length = delta.length();
        double maximum = ClientRuntime.effectiveCap();
        if (length > maximum) { delta = delta.scale(maximum / length); length = maximum; }
        double fraction = safeFraction(blocks, entity, eye, delta);
        double allowed = length * fraction;
        if (reset || allowed < actualDistance) actualDistance = allowed;
        else actualDistance += (allowed - actualDistance) * alpha;
        actualDistance = Math.min(actualDistance, maximum);
        Vec3 position = length < 1.0e-8 ? eye : eye.add(delta.scale(actualDistance / length));
        previousEye = eye; previousMode = mode;
        ClientRuntime.diagnostic(eye.distanceTo(position), fraction, "");
        if (mode == CameraMode.SHOULDER && config.alignShoulderCrosshair) {
            // Converge on the existing vanilla pick. This never writes player yaw/pitch or selects a target.
            Vec3 aim = mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS
                    ? mc.hitResult.getLocation() : entity.getEyePosition(partialTick).add(entity.getViewVector(partialTick).scale(64));
            Vec3 direction = aim.subtract(position);
            if (direction.lengthSqr() > 0.01) {
                float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
                float pitch = (float) -Math.toDegrees(Math.atan2(direction.y, Math.hypot(direction.x, direction.z)));
                return new Pose(position, yaw, pitch);
            }
        }
        return new Pose(position, null, null);
    }

    /** Corner rays plus a swept near-plane volume, including thin voxel shapes and ceilings. */
    static double safeFraction(BlockGetter level, Entity entity, Vec3 eye, Vec3 delta) {
        double length = delta.length();
        if (length < 1.0e-8) return 1;
        double fraction = 1;
        Minecraft mc = Minecraft.getInstance();
        double aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        double generousFov = Math.min(150, mc.options.fov().get() * 1.2);
        double radius = Math.max(0.18, 0.05 * Math.tan(Math.toRadians(generousFov / 2)) * Math.max(1, aspect) + 0.035);
        // Unusual extreme display geometry gets a conservative close fallback, not an unbounded scan.
        if (radius > 1) return 0;
        for (int sample = 0; sample < 9; sample++) {
            Vec3 offset = sample == 8 ? Vec3.ZERO : new Vec3(
                    ((sample & 1) == 0 ? -1 : 1) * radius,
                    ((sample & 2) == 0 ? -1 : 1) * radius,
                    ((sample & 4) == 0 ? -1 : 1) * radius);
            Vec3 start = eye.add(offset), end = start.add(delta);
            var hit = level.clip(new ClipContext(start, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
            if (hit.getType() != HitResult.Type.MISS) {
                double distance = hit.isInside() ? 0 : Math.max(0, start.distanceTo(hit.getLocation()) - 0.035);
                fraction = Math.min(fraction, distance / length);
            }
        }
        // Enumerate only a narrow tube along the segment, avoiding an O(distance^3) bounding-volume scan.
        LongOpenHashSet visited = new LongOpenHashSet();
        CollisionContext context = CollisionContext.of(entity);
        Vec3 end = eye.add(delta);
        int steps = Math.max(1, (int) Math.ceil(length * fraction * 2));
        for (int sample = 0; sample <= steps; sample++) {
            double along = Math.min(length * fraction, sample * 0.5);
            BlockPos center = BlockPos.containing(eye.add(delta.scale(along / length)));
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                BlockPos pos = center.offset(x, y, z);
                if (!visited.add(pos.asLong())) continue;
                if (mc.level != null && !mc.level.hasChunkAt(pos)) {
                    fraction = Math.min(fraction, Math.max(0, along - 0.5) / length);
                    continue;
                }
                var state = level.getBlockState(pos);
                if (state.isAir()) continue;
                for (AABB box : state.getVisualShape(level, pos, context).toAabbs()) {
                    AABB expanded = box.move(pos).inflate(radius + 0.015);
                    if (expanded.contains(eye)) { fraction = 0; continue; }
                    var crossing = expanded.clip(eye, end);
                    if (crossing.isPresent()) fraction = Math.min(fraction,
                            Math.max(0, eye.distanceTo(crossing.get()) - 0.005) / length);
                }
            }
        }
        return Mth.clamp(fraction, 0, 1);
    }
}
