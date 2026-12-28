package mod.azure.arachnids.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.entity.projectile.FlareProjectile;
import mod.azure.arachnids.entity.projectile.FragGrenade;
import mod.azure.arachnids.entity.projectile.TacticalOxygenNuke;
import mod.azure.arachnids.entity.projectile.WeaponProjectile;
import mod.azure.arachnids.registry.EntityRegistry;

public final class ProjectileLauncher {

    private static final double CONVERGENCE_RANGE = 96D;

    private static final double CLOSE_RANGE = 0.5D;

    private ProjectileLauncher() {}

    public static void fire(ServerLevel level, ServerPlayer shooter, GunStats stats, float cone, boolean aiming) {
        WeaponProjectile projectile = switch (stats.shot()) {
            case NUKE -> new TacticalOxygenNuke(EntityRegistry.TACTICAL_OXYGEN_NUKE.get(), level);
            case FLARE -> new FlareProjectile(EntityRegistry.FLARE.get(), level);
            case BULLET -> null;
        };
        if (projectile == null) {
            return;
        }
        var eye = shooter.getEyePosition();
        var look = SpreadModel.randomDirection(shooter.getViewVector(1F), cone, shooter.getRandom());
        var target = aimPoint(shooter, eye, look);
        var muzzle = Muzzle.position(shooter, stats, aiming);
        var start = target.distanceTo(eye) < muzzle.distanceTo(eye) + CLOSE_RANGE ? eye : muzzle;
        var direction = target.subtract(start);
        direction = direction.dot(look) < CLOSE_RANGE ? look : direction.normalize();
        projectile.setOwner(shooter);
        projectile.launch(
            start.add(0D, -projectile.getBbHeight() * 0.5D, 0D),
            direction.scale(projectile.launchSpeed())
        );
        level.addFreshEntity(projectile);
    }

    public static void throwGrenade(ServerLevel level, LivingEntity thrower) {
        var grenade = new FragGrenade(EntityRegistry.FRAG_GRENADE.get(), level);
        var look = thrower.getViewVector(1F);
        var momentum = thrower.getKnownMovement();
        var velocity = look.add(0D, 0.18D, 0D)
            .normalize()
            .scale(CommonMod.getConfig().weapons.grenadeThrowSpeed)
            .add(momentum.x, thrower.onGround() ? 0D : momentum.y, momentum.z);
        grenade.setOwner(thrower);
        grenade.launch(thrower.getEyePosition().add(0D, -0.2D, 0D), velocity);
        level.addFreshEntity(grenade);
        level.playSound(
            null,
            thrower.getX(),
            thrower.getY(),
            thrower.getZ(),
            SoundEvents.SNOWBALL_THROW,
            SoundSource.PLAYERS,
            0.7F,
            0.6F
        );
    }

    private static Vec3 aimPoint(ServerPlayer shooter, Vec3 eye, Vec3 look) {
        var end = eye.add(look.scale(CONVERGENCE_RANGE));
        var target = shooter.level()
            .clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter))
            .getLocation();
        var entity = ProjectileUtil.getEntityHitResult(
            shooter,
            eye,
            target,
            shooter.getBoundingBox().expandTowards(target.subtract(eye)).inflate(1D),
            candidate -> Targeting.isEnemy(shooter, candidate),
            eye.distanceToSqr(target)
        );
        return entity == null ? target : entity.getLocation();
    }
}
