package mod.azure.arachnids.ai.heavy;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import mod.azure.arachnids.ai.util.MovementUtils;

/**
 * Movement primitives for big, slow bugs: they turn at a limited rate and only walk the way they face (no strafing).
 */
public final class HeavyMovement {

    private HeavyMovement() {}

    public static float yawTo(Mob mob, double x, double z) {
        return (float) (Mth.atan2(z - mob.getZ(), x - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
    }

    /** Unsigned angle between the body facing and the direction to (x, z), degrees. */
    public static float angleTo(Mob mob, double x, double z) {
        return Math.abs(Mth.wrapDegrees(yawTo(mob, x, z) - mob.getYRot()));
    }

    public static float angleTo(Mob mob, Entity target) {
        return angleTo(mob, target.getX(), target.getZ());
    }

    /**
     * Rotates the body toward (x, z) by at most maxDegrees.
     *
     * @return the remaining unsigned angle after turning, degrees
     */
    public static float turnToward(Mob mob, double x, double z, float maxDegrees) {
        var desired = yawTo(mob, x, z);
        var yaw = Mth.approachDegrees(mob.getYRot(), desired, maxDegrees);
        setYaw(mob, yaw);
        return Math.abs(Mth.wrapDegrees(desired - yaw));
    }

    public static float turnToward(Mob mob, Entity target, float maxDegrees) {
        var remaining = turnToward(mob, target.getX(), target.getZ(), maxDegrees);
        mob.yHeadRot = Mth.approachDegrees(mob.yHeadRot, yawTo(mob, target.getX(), target.getZ()), maxDegrees * 2);
        mob.setXRot(0);
        return remaining;
    }

    public static void setYaw(Mob mob, float yaw) {
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = yaw;
    }

    public static void halt(Mob mob) {
        var motion = mob.getDeltaMovement();
        mob.setDeltaMovement(motion.x * 0.3D, motion.y, motion.z * 0.3D);
    }

    /**
     * Turns toward the wanted direction and walks forward along the body facing, scaled by how aligned the body is, so
     * a big bug swings around before it gets going instead of sliding sideways.
     *
     * @param wanted    horizontal direction to travel (any length)
     * @param speed     blocks per tick at full alignment
     * @param turnSpeed degrees per tick
     * @return true if it moved this tick
     */
    public static boolean steer(Mob mob, Vec3 wanted, double speed, float turnSpeed, int[] steerBias) {
        var flat = new Vec3(wanted.x, 0, wanted.z);

        if (flat.lengthSqr() < 1.0E-4D) {
            halt(mob);
            return false;
        }

        var desired = MovementUtils.steerAwayFromDangerEntities(mob, flat.normalize().scale(speed));
        var safe = MovementUtils.findSafeMovement(mob, desired, steerBias);

        if (safe.equals(Vec3.ZERO)) {
            halt(mob);
            return false;
        }

        var remaining = turnToward(mob, mob.getX() + safe.x, mob.getZ() + safe.z, turnSpeed);
        var alignment = Mth.cos((float) Math.toRadians(Math.min(remaining, 90F)));

        if (alignment < 0.35F) {
            halt(mob);
            return false;
        }

        var forward = Vec3.directionFromRotation(0, mob.getYRot()).scale(speed * alignment);
        mob.setDeltaMovement(forward.x, mob.getDeltaMovement().y, forward.z);
        mob.hasImpulse = true;
        return true;
    }

    /** Backs straight away from a point while keeping the current facing. */
    public static boolean backAway(Mob mob, Vec3 from, double speed, int[] steerBias) {
        var away = mob.position().subtract(from).multiply(1, 0, 1);

        if (away.lengthSqr() < 1.0E-4D) {
            return false;
        }

        var safe = MovementUtils.findSafeMovement(mob, away.normalize().scale(speed), steerBias);

        if (safe.equals(Vec3.ZERO)) {
            halt(mob);
            return false;
        }

        mob.setDeltaMovement(safe.x, mob.getDeltaMovement().y, safe.z);
        mob.hasImpulse = true;
        return true;
    }
}
