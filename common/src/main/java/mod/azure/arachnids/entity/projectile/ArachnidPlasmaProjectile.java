package mod.azure.arachnids.entity.projectile;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import mod.azure.arachnids.ai.heavy.HeavyCombat;
import mod.azure.arachnids.client.fx.ScreenShake;
import mod.azure.arachnids.util.ModTags;

public abstract class ArachnidPlasmaProjectile extends Projectile {

    public static final byte EVENT_IMPACT_SHAKE = 72;

    protected float directDamage;

    protected float explosionPower;

    protected boolean breaksBlocks;

    protected boolean setsFire;

    private int age;

    protected ArachnidPlasmaProjectile(EntityType<? extends ArachnidPlasmaProjectile> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    protected abstract double gravity();

    protected abstract int lifetime();

    protected abstract double impactShakeRadius();

    protected abstract Vector3f trailColour();

    public void configure(float directDamage, float explosionPower, boolean breaksBlocks, boolean setsFire) {
        this.directDamage = directDamage;
        this.explosionPower = explosionPower;
        this.breaksBlocks = breaksBlocks;
        this.setsFire = setsFire;
    }

    public void launch(Vec3 from, Vec3 velocity) {
        setPos(from);
        setDeltaMovement(velocity);
        xo = from.x;
        yo = from.y;
        zo = from.z;
        updateRotationFromVelocity();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {}

    @Override
    public void tick() {
        super.tick();

        if (++age > lifetime()) {
            if (!level().isClientSide()) {
                impact(position());
            }

            return;
        }

        var hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);

        if (hit.getType() != HitResult.Type.MISS) {
            if (!level().isClientSide()) {
                onHit(hit);
            }

            if (isRemoved()) {
                return;
            }
        }

        var velocity = getDeltaMovement();
        setPos(position().add(velocity));
        setDeltaMovement(velocity.x, velocity.y - gravity(), velocity.z);
        updateRotationFromVelocity();

        if (level().isClientSide()) {
            spawnTrail();
        }
    }

    private void updateRotationFromVelocity() {
        var v = getDeltaMovement();
        var horizontal = v.horizontalDistance();
        setYRot((float) (Math.atan2(v.x, v.z) * (180F / Math.PI)));
        setXRot((float) (Math.atan2(v.y, horizontal) * (180F / Math.PI)));
    }

    protected void spawnTrail() {
        var colour = trailColour();
        var dust = new DustParticleOptions(colour, 1.6F);

        for (int i = 0; i < 2; i++) {
            level().addParticle(
                dust,
                getX() + (random.nextDouble() - 0.5D) * 0.4D,
                getY() + (random.nextDouble() - 0.5D) * 0.4D,
                getZ() + (random.nextDouble() - 0.5D) * 0.4D,
                0,
                0,
                0
            );
        }

        if (random.nextFloat() < 0.4F) {
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 0, 0, 0);
        }
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity target) {
        var owner = getOwner();

        if (owner != null && (target == owner || target.isPassengerOfSameVehicle(owner))) {
            return false;
        }

        return super.canHitEntity(target) && !target.getType().is(ModTags.ARACHNIDS);
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        var target = result.getEntity();
        var owner = getOwner();

        if (directDamage > 0) {
            target.hurt(HeavyCombat.source(this, owner, DamageTypes.MOB_PROJECTILE), directDamage);
        }

        impact(result.getLocation());
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        impact(result.getLocation());
    }

    protected void impact(Vec3 at) {
        if (isRemoved()) {
            return;
        }

        var level = level();

        if (explosionPower > 0) {
            var griefing = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
            var interaction = breaksBlocks && griefing
                ? Level.ExplosionInteraction.MOB
                : Level.ExplosionInteraction.NONE;
            DamageSource source = damageSources().explosion(this, getOwner());
            level.explode(
                this,
                source,
                new ArachnidSafeExplosion(getOwner()),
                at.x,
                at.y,
                at.z,
                explosionPower,
                setsFire && griefing,
                interaction
            );
        }

        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 30, 0.6, 0.6, 0.6, 0.4);
        }

        if (impactShakeRadius() > 0) {
            level.broadcastEntityEvent(this, EVENT_IMPACT_SHAKE);
        }

        discard();
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_IMPACT_SHAKE) {
            ScreenShake.addAt(position(), 0.6F, 15, impactShakeRadius());
            return;
        }

        super.handleEntityEvent(id);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("DirectDamage", directDamage);
        tag.putFloat("ExplosionPower", explosionPower);
        tag.putBoolean("BreaksBlocks", breaksBlocks);
        tag.putBoolean("SetsFire", setsFire);
        tag.putInt("Age", age);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        directDamage = tag.getFloat("DirectDamage");
        explosionPower = tag.getFloat("ExplosionPower");
        breaksBlocks = tag.getBoolean("BreaksBlocks");
        setsFire = tag.getBoolean("SetsFire");
        age = tag.getInt("Age");
    }

    private static final class ArachnidSafeExplosion extends ExplosionDamageCalculator {

        @Nullable
        private final Entity owner;

        private ArachnidSafeExplosion(@Nullable Entity owner) {
            this.owner = owner;
        }

        @Override
        public boolean shouldDamageEntity(@NotNull Explosion explosion, @NotNull Entity entity) {
            return entity != owner
                && !entity.getType().is(ModTags.ARACHNIDS)
                && super.shouldDamageEntity(explosion, entity);
        }
    }
}
