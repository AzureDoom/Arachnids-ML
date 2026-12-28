package mod.azure.arachnids.ai.flight;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class FlightController {

    private static final float MAX_TURN = 11.0F;

    private static final double LOOK_AHEAD_TICKS = 11.0D;

    private static final double CLIMB_OVER = 0.55D;

    private static final double BEAT_LIFT = 0.055D;

    private static final double BEAT_RATE = 0.42D;

    private Vec3 velocity = Vec3.ZERO;

    private int lastTick = Integer.MIN_VALUE;

    public Vec3 velocity() {
        return velocity;
    }

    public void cruise(Mob mob, Vec3 destination, double speed, double acceleration) {
        var offset = destination.subtract(mob.position());
        var heading = offset.lengthSqr() < 1.0E-4D ? Vec3.ZERO : offset.normalize();
        var climb = Mth.clamp(offset.y * 0.12D, -speed * 0.6D, speed * 0.6D);
        var horizontal = new Vec3(heading.x, 0.0D, heading.z);
        var level = horizontal.lengthSqr() < 1.0E-4D ? Vec3.ZERO : horizontal.normalize().scale(speed);
        var beat = Math.sin((mob.tickCount + mob.getId() * 7) * BEAT_RATE) * BEAT_LIFT;
        steer(mob, new Vec3(level.x, climb + beat, level.z), acceleration, true);
    }

    public void steer(Mob mob, Vec3 desired, double acceleration, boolean avoidTerrain) {
        resume(mob);

        var wanted = avoidTerrain ? avoidTerrain(mob, desired) : desired;
        var change = wanted.subtract(velocity);
        var size = change.length();
        velocity = size > acceleration ? velocity.add(change.scale(acceleration / size)) : wanted;
        apply(mob);
    }

    private void resume(Mob mob) {
        if (mob.tickCount - lastTick != 1) {
            velocity = mob.getDeltaMovement();
        }

        lastTick = mob.tickCount;

        if (mob.horizontalCollision) {
            velocity = new Vec3(velocity.x * 0.3D, Math.max(velocity.y, 0.35D), velocity.z * 0.3D);
        } else if (mob.verticalCollision) {
            velocity = new Vec3(velocity.x, velocity.y < 0.0D ? 0.15D : -0.1D, velocity.z);
        }
    }

    private Vec3 avoidTerrain(Mob mob, Vec3 desired) {
        if (velocity.lengthSqr() < 0.01D) {
            return desired;
        }

        var from = mob.getBoundingBox().getCenter();
        var reach = velocity.scale(LOOK_AHEAD_TICKS);
        var hit = mob.level()
            .clip(new ClipContext(from, from.add(reach), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, mob));

        if (hit.getType() == HitResult.Type.MISS) {
            return desired;
        }

        var urgency = 1.0D - hit.getLocation().distanceTo(from) / reach.length();
        return new Vec3(
            desired.x * (1.0D - urgency * 0.6D),
            Math.max(desired.y, 0.0D) + CLIMB_OVER * urgency,
            desired.z * (1.0D - urgency * 0.6D)
        );
    }

    private void apply(Mob mob) {
        mob.setDeltaMovement(velocity);
        mob.hasImpulse = true;
        mob.fallDistance = 0.0F;

        var horizontal = velocity.horizontalDistance();

        if (horizontal > 0.04D) {
            var heading = (float) (Mth.atan2(velocity.z, velocity.x) * Mth.RAD_TO_DEG) - 90.0F;
            var yaw = Mth.approachDegrees(mob.getYRot(), heading, MAX_TURN);
            mob.setYRot(yaw);
            mob.yBodyRot = yaw;
            mob.yHeadRot = yaw;
        }

        mob.setXRot((float) -(Mth.atan2(velocity.y, horizontal) * Mth.RAD_TO_DEG));
    }
}
