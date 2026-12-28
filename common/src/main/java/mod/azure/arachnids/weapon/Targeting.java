package mod.azure.arachnids.weapon;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Targeting {

    private Targeting() {}

    public static boolean isEnemy(Entity shooter, Entity target) {
        return target != shooter
            && target instanceof LivingEntity living
            && living.isAlive()
            && living.isPickable()
            && !living.isSpectator()
            && !(living instanceof Player player && player.isCreative())
            && !living.isAlliedTo(shooter)
            && living.getRootVehicle() != shooter.getRootVehicle();
    }

    @Nullable
    public static LivingEntity inCone(Player shooter, double range, double degrees) {
        var eye = shooter.getEyePosition();
        var look = shooter.getViewVector(1F);
        var minimumDot = Math.cos(Math.toRadians(degrees));
        LivingEntity best = null;
        var bestScore = Double.NEGATIVE_INFINITY;
        for (
            var target : shooter.level()
                .getEntitiesOfClass(
                    LivingEntity.class,
                    shooter.getBoundingBox().expandTowards(look.scale(range)).inflate(2D),
                    entity -> isEnemy(shooter, entity)
                )
        ) {
            var box = target.getBoundingBox();
            var nearest = closestPoint(target, eye, look);
            var offset = nearest.subtract(eye);
            var distance = offset.length();
            if (box.distanceToSqr(eye) > range * range) {
                continue;
            }
            var dot = distance < 1.0E-4 ? 1D : offset.scale(1D / distance).dot(look);
            if (dot < minimumDot || !shooter.hasLineOfSight(target)) {
                continue;
            }
            var score = dot - distance / range * 0.02D;
            if (score > bestScore) {
                bestScore = score;
                best = target;
            }
        }
        return best;
    }

    private static Vec3 closestPoint(LivingEntity target, Vec3 eye, Vec3 look) {
        var box = target.getBoundingBox();
        var along = Math.max(0D, box.getCenter().subtract(eye).dot(look));
        var point = eye.add(look.scale(along));
        return new Vec3(
            Math.clamp(point.x, box.minX, box.maxX),
            Math.clamp(point.y, box.minY, box.maxY),
            Math.clamp(point.z, box.minZ, box.maxZ)
        );
    }
}
