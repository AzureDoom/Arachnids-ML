package mod.azure.arachnids.ai.heavy;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Projectile aiming maths. Projectiles using these solutions must integrate exactly like
 * {@code ArachnidPlasmaProjectile}: position += velocity, then velocity.y -= gravity (no drag).
 */
public final class Ballistics {

    private Ballistics() {}

    /** Launch velocity that reaches {@code to} after exactly {@code ticks} ticks. */
    public static Vec3 velocityForFlightTime(Vec3 from, Vec3 to, double ticks, double gravity) {
        var d = to.subtract(from);
        // y(t) = vy*t - g*t(t-1)/2 for the discrete integrator (move, then apply gravity)
        var vy = (d.y + gravity * ticks * (ticks - 1) * 0.5D) / ticks;
        return new Vec3(d.x / ticks, vy, d.z / ticks);
    }

    /**
     * Artillery solution with target leading. Flight time scales with horizontal distance, so long shots arc high and
     * are visible in the air.
     *
     * @param targetVelocity estimated target velocity, blocks per tick
     */
    public static Solution artillery(
        Vec3 muzzle,
        Vec3 targetPos,
        Vec3 targetVelocity,
        double baseTicks,
        double ticksPerBlock,
        double gravity
    ) {
        var aim = targetPos;
        var ticks = baseTicks;

        for (int i = 0; i < 3; i++) {
            ticks = baseTicks + aim.subtract(muzzle).horizontalDistance() * ticksPerBlock;
            aim = targetPos.add(targetVelocity.multiply(ticks, 0, ticks));
        }

        return new Solution(velocityForFlightTime(muzzle, aim, ticks, gravity), aim, (int) Math.ceil(ticks));
    }

    /** Straight-line lead for a fast projectile without gravity. */
    public static Vec3 leadStraight(Vec3 muzzle, Vec3 targetPos, Vec3 targetVelocity, double speed) {
        var aim = targetPos;

        for (int i = 0; i < 3; i++) {
            var ticks = aim.distanceTo(muzzle) / speed;
            aim = targetPos.add(targetVelocity.multiply(ticks, 0, ticks));
        }

        return aim.subtract(muzzle).normalize().scale(speed);
    }

    /**
     * Walks the arc and checks each step against blocks. The last {@code ignoreTailFraction} of the flight is not
     * checked, so a shell landing on the ground next to the target still counts as clear.
     *
     * @return null if clear, otherwise where it would hit
     */
    public static @Nullable Vec3 firstObstruction(
        Level level,
        Entity shooter,
        Vec3 muzzle,
        Vec3 velocity,
        int ticks,
        double gravity,
        double ignoreTailFraction
    ) {
        var pos = muzzle;
        var v = velocity;
        var checkUntil = (int) Math.floor(ticks * (1.0D - ignoreTailFraction));

        for (int t = 0; t < checkUntil; t++) {
            var next = pos.add(v);
            var hit = level.clip(
                new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter)
            );

            if (hit.getType() != HitResult.Type.MISS) {
                return hit.getLocation();
            }

            pos = next;
            v = v.subtract(0, gravity, 0);
        }

        return null;
    }

    public record Solution(
        Vec3 velocity,
        Vec3 aimPoint,
        int flightTicks
    ) {}
}
