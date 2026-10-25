package mod.azure.arachnids.mob.plasmabug;

import mod.azure.azurelib.common.hitbox.AzHitboxHit;
import mod.azure.azurelib.common.hitbox.AzHitboxSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.core.MobBrainRuntime;
import mod.azure.arachnids.ai.heavy.ArachnidAlerts;
import mod.azure.arachnids.ai.util.NearestHostileTargetSelector;
import mod.azure.arachnids.ai.util.TargetingSystem;
import mod.azure.arachnids.config.ArachnidsConfig;
import mod.azure.arachnids.mob.ArachnidHitboxes;
import mod.azure.arachnids.mob.heavy.HeavyArachnid;
import mod.azure.arachnids.registry.SoundRegistry;

public class PlasmaBug extends HeavyArachnid {

    private static final int PROTECTION_CALL_INTERVAL = 40;

    private static final EntityDataAccessor<Boolean> DATA_ATTACK_GLOW =
        SynchedEntityData.defineId(PlasmaBug.class, EntityDataSerializers.BOOLEAN);

    private int glowStartTick = -1;

    private int glowEndTick = -1;

    private float glowAtEnd;

    private final MobBrainRuntime<PlasmaBug> brainRuntime;

    public final PlasmaBugAnimationDispatcher animationDispatcher;

    private boolean charging;

    private float chargeDamage;

    private boolean chargeInterrupted;

    private long lastProtectionCall = Long.MIN_VALUE;

    public PlasmaBug(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        var config = config();
        this.brainRuntime = new MobBrainRuntime<>(
            this,
            new TargetingSystem<>(new NearestHostileTargetSelector<>(config.detectionRange), config.retargetInterval),
            PlasmaBugTree.create()
        );
        this.animationDispatcher = new PlasmaBugAnimationDispatcher(this);
    }

    public static ArachnidsConfig.PlasmaConfigs config() {
        return CommonMod.getConfig().plasmaBug;
    }

    @Override
    protected Blackboard brainBlackboard() {
        return brainRuntime.getBlackboard();
    }

    @Override
    public ArachnidsConfig.HeavyBugConfigs heavyConfig() {
        return config();
    }

    public static AttributeSupplier.@NotNull Builder createMobAttributes() {
        return createHeavyAttributes(config());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_GLOW, false);
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);

        if (!DATA_ATTACK_GLOW.equals(key) || !level().isClientSide()) {
            return;
        }

        if (entityData.get(DATA_ATTACK_GLOW)) {
            glowStartTick = tickCount;
            glowEndTick = -1;
        } else if (glowStartTick >= 0) {
            glowAtEnd = activeGlow(tickCount - glowStartTick);
            glowEndTick = tickCount;
            glowStartTick = -1;
        }
    }

    public void setAttackGlow(boolean glowing) {
        entityData.set(DATA_ATTACK_GLOW, glowing);
    }

    public boolean isAttackGlowing() {
        return entityData.get(DATA_ATTACK_GLOW);
    }

    private static float activeGlow(float t) {
        if (t < 28F) {
            var charge = Mth.clamp(t / 28F, 0F, 1F);
            var base = 0.15F + 0.85F * charge * charge;
            var flicker = 0.85F + 0.15F * Mth.sin(t * (0.9F + charge * 2.0F));
            return Mth.clamp(base * flicker, 0F, 1F);
        }

        if (t < 28F + 3F) {
            return 1F;
        }

        return Mth.clamp(1F - (t - 28F - 3F) / 9F, 0F, 1F);
    }

    @Override
    protected void tickBrain() {
        brainRuntime.tick();
    }

    public void startCharging() {
        charging = true;
        chargeDamage = 0;
        chargeInterrupted = false;
    }

    public void stopCharging() {
        charging = false;
    }

    public boolean consumeChargeInterrupt() {
        var interrupted = chargeInterrupted;
        chargeInterrupted = false;
        return interrupted;
    }

    @Override
    public float onHitboxHit(AzHitboxHit hit, DamageSource source, float amount) {
        var result = super.onHitboxHit(hit, source, amount);

        if (charging && hit.hasTag(ArachnidHitboxes.PLASMA_SAC)) {
            var config = config();
            result *= config.chargingAbdomenMultiplier;
            chargeDamage += result;

            if (config.chargeInterruptDamage > 0 && chargeDamage >= config.chargeInterruptDamage) {
                chargeInterrupted = true;
            }
        }

        return result;
    }

    @Override
    protected void onHurtBy(DamageSource source, float amount) {
        var config = config();

        if (!config.callForProtection || !(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }

        var now = level().getGameTime();

        if (now - lastProtectionCall < PROTECTION_CALL_INTERVAL) {
            return;
        }

        lastProtectionCall = now;
        ArachnidAlerts.requestProtection(this, attacker, config.protectionCallRadius);
    }

    @Override
    public AzHitboxSet getHitboxSet() {
        return ArachnidHitboxes.PLASMA;
    }

    @Override
    protected void clientIdle() {
        animationDispatcher.clientIdle();
    }

    @Override
    protected void clientWalk() {
        animationDispatcher.clientWalk();
    }

    @Override
    protected void clientDeath() {
        animationDispatcher.clientDeath();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundRegistry.PLASMA_IDLE.get();
    }

    @Override
    protected @NotNull SoundEvent getHurtSound(@NotNull DamageSource damageSourceIn) {
        return SoundRegistry.PLASMA_HURT.get();
    }

    @Override
    protected @NotNull SoundEvent getDeathSound() {
        return SoundRegistry.PLASMA_DEATH.get();
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState blockIn) {
        playSound(SoundRegistry.PLASMA_MOVING.get(), 0.4F, 1.0F);
    }
}
