package mod.azure.arachnids.mob.tankerbug;

import mod.azure.azurelib.common.hitbox.AzHitboxSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.actions.tanker.TankerStompAction;
import mod.azure.arachnids.ai.core.AiKeys;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.core.MobBrainRuntime;
import mod.azure.arachnids.ai.util.NearestHostileTargetSelector;
import mod.azure.arachnids.ai.util.TargetingSystem;
import mod.azure.arachnids.ai.util.TargetingUtils;
import mod.azure.arachnids.config.ArachnidsConfig;
import mod.azure.arachnids.mob.ArachnidHitboxes;
import mod.azure.arachnids.mob.heavy.HeavyArachnid;
import mod.azure.arachnids.registry.SoundRegistry;

public class TankerBug extends HeavyArachnid {

    public static final byte SURFACE = 0;

    public static final byte BURROWED = 1;

    public static final byte EMERGING = 2;

    public static final byte SINKING = 3;

    private static final int SINK_TICKS = 36;

    private static final int GROUND_CHECK_TICKS = 100;

    private static final int RETRY_TICKS = 100;

    private static final int MIN_WARNING_TICKS = 50;

    private static final int MAX_WARNING_TICKS = 160;

    private static final float MOUND_GROWTH = 0.05F;

    private static final double DIG_SPEED = 0.12D;

    private static final double DIRECTIVE_RANGE_SQR = 24.0D * 24.0D;

    private static final int EMERGE_RISE_TICKS = 24;

    private static final double EMERGE_DEPTH = 4.0D;

    private static final EntityDataAccessor<Byte> DATA_BURROW_STATE =
        SynchedEntityData.defineId(TankerBug.class, EntityDataSerializers.BYTE);

    private final MobBrainRuntime<TankerBug> brainRuntime;

    public final TankerBugAnimationDispatcher animationDispatcher;

    private int emergeTicks;

    private int sinkTicks;

    private int warningCooldown;

    private float moundGrowth;

    private float oldMoundGrowth;

    @Nullable
    private BlockPos digTarget;

    private double surfaceY;

    private int idleTicks;

    @Nullable
    private LivingEntity ambushTarget;

    public TankerBug(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        var config = config();
        this.brainRuntime = new MobBrainRuntime<>(
            this,
            new TargetingSystem<>(new NearestHostileTargetSelector<>(config.detectionRange), config.retargetInterval),
            TankerBugTree.create()
        );
        this.animationDispatcher = new TankerBugAnimationDispatcher(this);
    }

    public static ArachnidsConfig.TankerConfigs config() {
        return CommonMod.getConfig().tankerBug;
    }

    @Override
    protected Blackboard brainBlackboard() {
        return brainRuntime.getBlackboard();
    }

    @Override
    protected boolean canAcceptDirective() {
        return burrowState() == SURFACE;
    }

    @Override
    public void receiveColonyDirective(@Nullable LivingEntity threat) {
        if (
            isBurrowed() && threat != null && threat.isAlive()
                && distanceToSqr(threat) <= DIRECTIVE_RANGE_SQR
        ) {
            startEmerging(threat);
            return;
        }

        super.receiveColonyDirective(threat);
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
        builder.define(DATA_BURROW_STATE, SURFACE);
    }

    public byte burrowState() {
        return entityData.get(DATA_BURROW_STATE);
    }

    public boolean isBurrowed() {
        return burrowState() == BURROWED;
    }

    public boolean isEmerging() {
        return burrowState() == EMERGING;
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide()) {
            oldMoundGrowth = moundGrowth;
            moundGrowth = isBurrowed() ? Math.min(1.0F, moundGrowth + MOUND_GROWTH) : 0.0F;
        }
    }

    public float moundGrowth(float partialTick) {
        return Mth.lerp(partialTick, oldMoundGrowth, moundGrowth);
    }

    @Override
    protected void tickBrain() {
        switch (burrowState()) {
            case BURROWED -> tickBurrowed();
            case EMERGING -> tickEmerging();
            case SINKING -> tickSinking();
            default -> {
                trackIdleTime();
                brainRuntime.tick();
            }
        }
    }

    private void tickBurrowed() {
        setDeltaMovement(0, 0, 0);
        tickDigging();
        tickWarning();

        if (tickCount % 10 != 0) {
            return;
        }

        var range = config().burrowTriggerRange;
        var target = level().getEntitiesOfClass(
            LivingEntity.class,
            getBoundingBox().inflate(range, 6.0D, range),
            e -> TargetingUtils.validTarget(this).test(e)
        ).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);

        if (target != null) {
            startEmerging(target);
        }
    }

    private void tickWarning() {
        if (--warningCooldown > 0) {
            return;
        }

        var range = config().burrowWarningRange;
        var player = range > 0.0D ? level().getNearestPlayer(this, range) : null;

        if (player == null) {
            warningCooldown = MIN_WARNING_TICKS;
            return;
        }

        var closeness = 1.0F - (float) Mth.clamp(distanceTo(player) / range, 0.0D, 1.0D);
        warningCooldown = Mth.lerpInt(closeness, MAX_WARNING_TICKS, MIN_WARNING_TICKS) + getRandom().nextInt(40);
        spawnGroundDust(10 + Math.round(closeness * 15.0F));
        broadcastShake(false);
        level().playSound(
            null,
            blockPosition(),
            SoundRegistry.TANKER_MOVING.get(),
            SoundSource.HOSTILE,
            1.0F + closeness,
            0.5F
        );
    }

    private void trackIdleTime() {
        var target = brainRuntime.getBlackboard().get(AiKeys.TARGET, LivingEntity.class);
        idleTicks = target != null && target.isAlive() ? 0 : idleTicks + 1;
    }

    public boolean wantsToBurrow() {
        var config = config();
        return config.burrowEnabled && config.reburrowWhenIdle && idleTicks >= config.burrowIdleTicks;
    }

    public boolean startSinking() {
        if (!TankerGround.canBurrowAt(this, blockPosition()) && TankerGround.findSpot(this) == null) {
            idleTicks = Math.max(0, config().burrowIdleTicks - RETRY_TICKS);
            return false;
        }

        idleTicks = 0;
        sinkTicks = 0;
        surfaceY = getY();
        entityData.set(DATA_BURROW_STATE, SINKING);
        setNoGravity(true);
        noPhysics = true;
        setDeltaMovement(0, 0, 0);
        setAimTarget(null);
        broadcastShake(false);
        level().playSound(null, blockPosition(), SoundRegistry.TANKER_MOVING.get(), SoundSource.HOSTILE, 2.0F, 0.6F);
        return true;
    }

    private void tickSinking() {
        sinkTicks++;
        setDeltaMovement(0, 0, 0);
        var progress = sinkTicks / (double) SINK_TICKS;
        setPos(getX(), surfaceY - EMERGE_DEPTH * progress * progress, getZ());

        if (sinkTicks % 2 == 0) {
            spawnGroundDust(20);
        }

        if (sinkTicks >= SINK_TICKS) {
            setPos(getX(), surfaceY, getZ());
            burrow();
        }
    }

    private void tickDigging() {
        if (digTarget == null) {
            if (tickCount % GROUND_CHECK_TICKS == 0 && !TankerGround.canBurrowAt(this, blockPosition())) {
                digTarget = TankerGround.findSpot(this);
            }

            return;
        }

        var x = digTarget.getX() + 0.5D - getX();
        var z = digTarget.getZ() + 0.5D - getZ();
        var distance = Math.sqrt(x * x + z * z);

        if (distance <= DIG_SPEED) {
            surfaceY = digTarget.getY();
            setPos(digTarget.getX() + 0.5D, surfaceY, digTarget.getZ() + 0.5D);
            digTarget = null;
            return;
        }

        var nextX = getX() + x / distance * DIG_SPEED;
        var nextZ = getZ() + z / distance * DIG_SPEED;
        surfaceY = TankerGround.surfaceAt(level(), nextX, nextZ);
        setPos(nextX, surfaceY, nextZ);

        if (tickCount % 6 == 0) {
            spawnGroundDust(8);
        }
    }

    public void burrow() {
        if (!config().burrowEnabled || level().isClientSide()) {
            return;
        }

        surfaceY = getY();
        entityData.set(DATA_BURROW_STATE, BURROWED);
        setNoGravity(true);
        noPhysics = true;
        setDeltaMovement(0, 0, 0);
        setAimTarget(null);
        brainRuntime.getBlackboard().remove(AiKeys.TARGET);
    }

    public void startEmerging(@Nullable LivingEntity target) {
        if (burrowState() != BURROWED) {
            return;
        }

        ambushTarget = target;
        emergeTicks = 0;
        idleTicks = 0;
        digTarget = null;
        entityData.set(DATA_BURROW_STATE, EMERGING);
        setPos(getX(), surfaceY - EMERGE_DEPTH, getZ());

        if (target != null) {
            setYRot(mod.azure.arachnids.ai.heavy.HeavyMovement.yawTo(this, target.getX(), target.getZ()));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }

        animationDispatcher.serverMeleeAttack();
        broadcastShake(true);
        level().playSound(null, blockPosition(), SoundRegistry.TANKER_POWERUP.get(), SoundSource.HOSTILE, 4.0F, 0.7F);
    }

    private void tickEmerging() {
        emergeTicks++;
        setDeltaMovement(0, 0, 0);

        if (emergeTicks <= EMERGE_RISE_TICKS) {
            var progress = emergeTicks / (double) EMERGE_RISE_TICKS;
            var eased = 1.0D - (1.0D - progress) * (1.0D - progress);
            setPos(getX(), surfaceY - EMERGE_DEPTH * (1.0D - eased), getZ());

            if (emergeTicks % 2 == 0) {
                spawnGroundDust(25);
            }
        }

        if (emergeTicks == EMERGE_RISE_TICKS) {
            setPos(getX(), surfaceY, getZ());
            noPhysics = false;
            setNoGravity(false);
        }

        if (emergeTicks == TankerStompAction.IMPACT_TICK) {
            TankerStompAction.performStomp(this);
        }

        if (emergeTicks >= TankerStompAction.ANIMATION_TICKS) {
            entityData.set(DATA_BURROW_STATE, SURFACE);

            if (ambushTarget != null && ambushTarget.isAlive()) {
                brainRuntime.getBlackboard().set(AiKeys.TARGET, ambushTarget);
            }

            ambushTarget = null;
        }
    }

    private void spawnGroundDust(int count) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }

        var ground = BlockPos.containing(getX(), surfaceY - 0.5D, getZ());
        var state = level().getBlockState(ground);

        if (state.isAir()) {
            return;
        }

        var spread = getBbWidth() * 0.8D;
        server.sendParticles(
            new BlockParticleOption(ParticleTypes.BLOCK, state),
            getX(),
            surfaceY + 0.3D,
            getZ(),
            count,
            spread,
            0.4D,
            spread,
            0.2D
        );
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(
        @NotNull ServerLevelAccessor level,
        @NotNull DifficultyInstance difficulty,
        @NotNull MobSpawnType spawnType,
        @Nullable SpawnGroupData spawnGroupData
    ) {
        var data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        var config = config();
        var natural = spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION;

        if (natural && config.burrowEnabled && getRandom().nextFloat() < config.burrowAmbushSpawnChance) {
            burrow();
        }

        return data;
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Burrowed", burrowState() != SURFACE);
        tag.putDouble("SurfaceY", surfaceY);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);

        if (tag.getBoolean("Burrowed")) {
            surfaceY = tag.getDouble("SurfaceY");
            setPos(getX(), surfaceY, getZ());
            entityData.set(DATA_BURROW_STATE, BURROWED);
            setNoGravity(true);
            noPhysics = true;
        }
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        if (isBurrowed() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }

        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPickable() {
        return !isBurrowed() && super.isPickable();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !isBurrowed() && super.canBeSeenAsEnemy();
    }

    @Override
    protected void pushSmallEntities() {
        if (burrowState() == SURFACE) {
            super.pushSmallEntities();
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !isBurrowed() && super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    protected float weakPointMultiplier() {
        return config().weakPointMultiplier;
    }

    @Override
    protected float weakPointArmorBypass() {
        return config().weakPointArmorBypass;
    }

    @Override
    protected float shakeIntensity(boolean large) {
        return large ? config().emergeShakeIntensity : 0.4F;
    }

    @Override
    protected double shakeRadius(boolean large) {
        return large ? config().emergeShakeRadius : 20D;
    }

    @Override
    public AzHitboxSet getHitboxSet() {
        return ArachnidHitboxes.TANKER;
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
        return isBurrowed() ? null : SoundRegistry.TANKER_IDLE.get();
    }

    @Override
    protected @NotNull SoundEvent getHurtSound(@NotNull DamageSource damageSourceIn) {
        return SoundRegistry.TANKER_HURT.get();
    }

    @Override
    protected @NotNull SoundEvent getDeathSound() {
        return SoundRegistry.TANKER_DEATH.get();
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState blockIn) {
        playSound(SoundRegistry.TANKER_MOVING.get(), 0.6F, 1.0F);
    }
}
