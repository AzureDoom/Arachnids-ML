package mod.azure.arachnids.weapon;

import mod.azure.azurelib.common.hitbox.AzHitboxes;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import mod.azure.arachnids.mob.ArachnidHitboxes;

public final class HitscanResolver {

    private static final double FALLOFF_START = 0.5D;

    private static final double MINIMUM_FALLOFF = 0.5D;

    private HitscanResolver() {}

    public static void fire(ServerLevel level, ServerPlayer shooter, GunStats stats, float cone, boolean aiming) {
        var eye = shooter.getEyePosition();
        var direction = SpreadModel.randomDirection(shooter.getViewVector(1F), cone, shooter.getRandom());
        var maxEnd = eye.add(direction.scale(stats.range()));
        var blockHit = level.clip(
            new ClipContext(eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter)
        );
        var end = blockHit.getType() == HitResult.Type.MISS ? maxEnd : blockHit.getLocation();
        var entityHit = ProjectileUtil.getEntityHitResult(
            shooter,
            eye,
            end,
            shooter.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1D),
            target -> canHit(shooter, target),
            eye.distanceToSqr(end)
        );
        if (entityHit != null) {
            hitEntity(level, shooter, stats, entityHit.getEntity(), eye, direction, entityHit.getLocation());
            end = entityHit.getLocation();
        } else if (blockHit.getType() == HitResult.Type.BLOCK) {
            impact(level, blockHit);
        }
        tracer(level, Muzzle.position(shooter, stats, aiming), end);
    }

    private static void hitEntity(
        ServerLevel level,
        ServerPlayer shooter,
        GunStats stats,
        Entity target,
        Vec3 eye,
        Vec3 direction,
        Vec3 position
    ) {
        var penetration = (float) Math.clamp(stats.penetration().getAsDouble(), 0D, 1D);
        var amount = (float) (stats.damage().getAsDouble() * falloff(eye.distanceTo(position), stats.range()));
        amount *= platePenetration(target, eye, position.add(direction), penetration);
        var headshot = isHeadshot(target, position);
        if (headshot) {
            amount *= stats.headshot();
        }
        if (target.hurt(WeaponDamage.bullet(shooter, penetration), amount)) {
            shooter.setLastHurtMob(target);
        }
        if (headshot) {
            level.sendParticles(ParticleTypes.CRIT, position.x, position.y, position.z, 4, 0.1D, 0.1D, 0.1D, 0.1D);
        }
    }

    private static float platePenetration(Entity target, Vec3 from, Vec3 to, float penetration) {
        var hit = AzHitboxes.raycast(target, from, to);
        if (hit.isEmpty() || !hit.get().hitbox().hasTag(ArachnidHitboxes.ARMOR)) {
            return 1F;
        }
        var multiplier = hit.get().hitbox().damageMultiplier();
        return multiplier <= 0F || multiplier >= 1F ? 1F : Mth.lerp(penetration, multiplier, 1F) / multiplier;
    }

    private static double falloff(double distance, float range) {
        var progress = (distance / range - FALLOFF_START) / (1D - FALLOFF_START);
        return 1D - Math.clamp(progress, 0D, 1D) * (1D - MINIMUM_FALLOFF);
    }

    private static boolean canHit(ServerPlayer shooter, Entity target) {
        return target != shooter
            && target.isPickable()
            && !target.isSpectator()
            && target.getRootVehicle() != shooter.getRootVehicle();
    }

    private static boolean isHeadshot(Entity target, Vec3 position) {
        if (!(target instanceof LivingEntity living) || !AzHitboxes.getActiveHitboxes(target).isEmpty()) {
            return false;
        }
        return position.y >= living.getEyeY() - Math.max(0.15D, living.getBbHeight() * 0.12D);
    }

    private static void impact(ServerLevel level, BlockHitResult hit) {
        var state = level.getBlockState(hit.getBlockPos());
        var end = hit.getLocation();
        if (!state.isAir()) {
            level.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, state),
                end.x,
                end.y,
                end.z,
                5,
                0.05D,
                0.05D,
                0.05D,
                0.1D
            );
        }
        level.sendParticles(ParticleTypes.SMOKE, end.x, end.y, end.z, 1, 0.02D, 0.02D, 0.02D, 0.01D);
    }

    private static void tracer(ServerLevel level, Vec3 start, Vec3 end) {
        var path = end.subtract(start);
        var length = path.length();
        if (length < 3D) {
            return;
        }
        var direction = path.scale(1D / length);
        for (var distance = 2D; distance < Math.min(length, 48D); distance += 6D) {
            var point = start.add(direction.scale(distance));
            level.sendParticles(
                ParticleTypes.SMOKE,
                point.x,
                point.y,
                point.z,
                0,
                direction.x,
                direction.y,
                direction.z,
                0.15D
            );
        }
    }
}
