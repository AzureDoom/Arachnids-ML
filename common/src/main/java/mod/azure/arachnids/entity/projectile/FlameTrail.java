package mod.azure.arachnids.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.heavy.HeavyCombat;

public class FlameTrail extends Entity {

    private static final int DAMAGE_INTERVAL = 10;

    @Nullable
    private Mob owner;

    private int duration = 100;

    public FlameTrail(EntityType<? extends FlameTrail> type, Level level) {
        super(type, level);
    }

    public void light(Mob owner, Vec3 at, int duration) {
        this.owner = owner;
        this.duration = duration;
        setPos(at);
        setYRot(random.nextInt(4) * 90F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            sputter();
            return;
        }
        if (owner == null || tickCount > duration || isInWaterOrRain()) {
            discard();
            return;
        }
        if (tickCount % DAMAGE_INTERVAL == 0) {
            scorch((ServerLevel) level(), owner);
        }
    }

    private void scorch(ServerLevel level, Mob attacker) {
        var config = CommonMod.getConfig().firefly;
        for (
            var victim : level.getEntitiesOfClass(
                LivingEntity.class,
                getBoundingBox(),
                entity -> HeavyCombat.canHarm(attacker, entity)
            )
        ) {
            victim.hurt(HeavyCombat.source(attacker, DamageTypes.IN_FIRE), config.flameTrailDamage);
            victim.igniteForSeconds(config.flameIgniteSeconds);
        }
    }

    private void sputter() {
        if (random.nextInt(3) == 0) {
            level().addParticle(
                ParticleTypes.FLAME,
                getRandomX(0.45D),
                getY() + random.nextDouble() * 0.6D,
                getRandomZ(0.45D),
                0D,
                0.03D,
                0D
            );
        }
        if (random.nextInt(8) == 0) {
            level().addParticle(
                ParticleTypes.SMOKE,
                getRandomX(0.45D),
                getY() + 0.8D,
                getRandomZ(0.45D),
                0D,
                0.04D,
                0D
            );
        }
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }
}
