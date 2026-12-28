package mod.azure.arachnids.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.weapon.Detonation;
import mod.azure.arachnids.weapon.WeaponDamage;

public class FragGrenade extends WeaponProjectile {

    private static final double GRAVITY = 0.05D;

    private static final double WALL_RESTITUTION = 0.45D;

    private static final double FLOOR_RESTITUTION = 0.38D;

    private static final double FLOOR_FRICTION = 0.68D;

    private static final double REST_SPEED = 0.08D;

    private float spin;

    private float spinO;

    public FragGrenade(EntityType<? extends FragGrenade> type, Level level) {
        super(type, level);
    }

    public float spin(float partialTick) {
        return Mth.lerp(partialTick, spinO, spin);
    }

    @Override
    public double launchSpeed() {
        return CommonMod.getConfig().weapons.grenadeThrowSpeed;
    }

    @Override
    protected int lifetime() {
        return CommonMod.getConfig().weapons.grenadeFuseTicks;
    }

    @Override
    protected void expire(ServerLevel level) {
        Detonation.grenade(level, this, getOwner(), center());
    }

    @Override
    public void tick() {
        spinO = spin;
        super.tick();
        spin += (float) (getDeltaMovement().length() * 55D);
    }

    @Override
    protected void travel() {
        setDeltaMovement(getDeltaMovement().add(0D, -GRAVITY, 0D));
        if (!level().isClientSide) {
            glanceOffEntities();
        }
        var motion = getDeltaMovement();
        var before = position();
        move(MoverType.SELF, motion);
        var moved = position().subtract(before);
        var hitX = Math.abs(moved.x - motion.x) > 1.0E-5D;
        var hitY = Math.abs(moved.y - motion.y) > 1.0E-5D;
        var hitZ = Math.abs(moved.z - motion.z) > 1.0E-5D;
        if (!hitX && !hitY && !hitZ) {
            setDeltaMovement(motion.scale(0.99D));
            faceMovement();
            return;
        }
        var x = hitX ? -motion.x * WALL_RESTITUTION : motion.x;
        var y = hitY ? -motion.y * FLOOR_RESTITUTION : motion.y;
        var z = hitZ ? -motion.z * WALL_RESTITUTION : motion.z;
        if (hitY) {
            x *= FLOOR_FRICTION;
            z *= FLOOR_FRICTION;
            if (Math.abs(y) < REST_SPEED) {
                y = 0D;
            }
        }
        setDeltaMovement(x, y, z);
        faceMovement();
        var impact = Math.sqrt(
            (hitX ? motion.x * motion.x : 0D) + (hitY ? motion.y * motion.y : 0D) + (hitZ ? motion.z * motion.z : 0D)
        );
        clatter(impact);
    }

    private void glanceOffEntities() {
        var motion = getDeltaMovement();
        if (motion.lengthSqr() < 0.04D) {
            return;
        }
        var start = position();
        var hit = ProjectileUtil.getEntityHitResult(
            level(),
            this,
            start,
            start.add(motion),
            getBoundingBox().expandTowards(motion).inflate(0.5D),
            this::canHitEntity
        );
        if (hit == null) {
            return;
        }
        hit.getEntity().hurt(WeaponDamage.source(WeaponDamage.GRENADE, this, getOwner()), 1F);
        setDeltaMovement(motion.x * -0.2D, Math.min(motion.y, 0D), motion.z * -0.2D);
        hasImpulse = true;
        clatter(motion.length());
    }

    private void clatter(double impact) {
        if (!level().isClientSide && impact > 0.12D) {
            level().playSound(
                null,
                getX(),
                getY(),
                getZ(),
                SoundEvents.LANTERN_HIT,
                SoundSource.PLAYERS,
                (float) Math.min(1D, 0.35D + impact),
                0.7F + random.nextFloat() * 0.15F
            );
        }
    }

    @Override
    protected void trail() {
        if (tickCount % 2 == 0) {
            var center = center();
            level().addParticle(ParticleTypes.SMOKE, center.x, center.y + 0.15D, center.z, 0D, 0.02D, 0D);
        }
    }
}
