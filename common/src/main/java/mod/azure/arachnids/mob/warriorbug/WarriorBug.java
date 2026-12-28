package mod.azure.arachnids.mob.warriorbug;

import mod.azure.azurelib.common.hitbox.AzHitboxHolder;
import mod.azure.azurelib.common.hitbox.AzHitboxSet;
import mod.azure.azurelib.common.hitbox.AzHitboxes;
import mod.azure.azurelib.common.util.MoveAnalysis;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.BehaviorNode;
import mod.azure.arachnids.ai.core.MobBrainRuntime;
import mod.azure.arachnids.ai.crawl.SurfaceCrawl;
import mod.azure.arachnids.ai.crawl.SurfaceCrawler;
import mod.azure.arachnids.ai.group.SquadRegistry;
import mod.azure.arachnids.ai.util.NearestHostileTargetSelector;
import mod.azure.arachnids.ai.util.TargetingSystem;
import mod.azure.arachnids.colony.BugColony;
import mod.azure.arachnids.colony.ColonyManager;
import mod.azure.arachnids.colony.hive.PassageSense;
import mod.azure.arachnids.mob.ArachnidHitboxes;
import mod.azure.arachnids.mob.brainbug.BrainBug;
import mod.azure.arachnids.registry.SoundRegistry;
import mod.azure.arachnids.util.MobUtils;

public class WarriorBug extends Monster implements SurfaceCrawler, AzHitboxHolder {

    private static final float BODY_TURN_SPEED = 20F;

    private final MobBrainRuntime<WarriorBug> brainRuntime;

    public final WarriorBugAnimationDispatcher animationDispatcher;

    private final MoveAnalysis moveAnalysis;

    private static final SurfaceCrawl.Keys CRAWL_KEYS = new SurfaceCrawl.Keys(
        SynchedEntityData.defineId(WarriorBug.class, EntityDataSerializers.BOOLEAN),
        SynchedEntityData.defineId(WarriorBug.class, EntityDataSerializers.BOOLEAN),
        SynchedEntityData.defineId(WarriorBug.class, EntityDataSerializers.DIRECTION),
        SynchedEntityData.defineId(WarriorBug.class, EntityDataSerializers.VECTOR3)
    );

    private final SurfaceCrawl surfaceCrawl = new SurfaceCrawl(this, CRAWL_KEYS);

    private final PassageSense passageSense = new PassageSense(this);

    public WarriorBug(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.brainRuntime = new MobBrainRuntime<>(
            this,
            new TargetingSystem<>(
                new NearestHostileTargetSelector<>(32.0D),
                10
            ),
            createBehavior()
        );
        this.animationDispatcher = new WarriorBugAnimationDispatcher(this);
        this.moveAnalysis = new MoveAnalysis(this);
    }

    protected BehaviorNode<WarriorBug> createBehavior() {
        return WarriorBugTree.create();
    }

    @Override
    protected @NotNull BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {

            @Override
            public void clientTick() {
                yBodyRot = Mth.approachDegrees(yBodyRot, getYRot(), BODY_TURN_SPEED);
                yHeadRot = yBodyRot;
            }
        };
    }

    @Override
    public float maxUpStep() {
        return surfaceCrawl.stepHeight(3F);
    }

    public static AttributeSupplier.@NotNull Builder createMobAttributes() {
        return LivingEntity.createLivingAttributes()
            .add(Attributes.FOLLOW_RANGE, 16.0F)
            .add(Attributes.ATTACK_DAMAGE, CommonMod.getConfig().entityConfigs.warriorBugAttackDamage)
            .add(Attributes.ARMOR, CommonMod.getConfig().entityConfigs.warriorBugArmor)
            .add(Attributes.ARMOR_TOUGHNESS, CommonMod.getConfig().entityConfigs.warriorBugArmorToughness)
            .add(Attributes.KNOCKBACK_RESISTANCE, CommonMod.getConfig().entityConfigs.warriorBugKnockbackRes)
            .add(Attributes.MAX_HEALTH, CommonMod.getConfig().entityConfigs.warriorBugHealth);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, @NotNull DamageSource source) {
        if (fallDistance <= 12.0F) {
            return false;
        }
        return super.causeFallDamage(fallDistance, multiplier, source);
    }

    @Override
    protected void doPush(@NotNull Entity entity) {
        if (entity instanceof BrainBug || passageSense.squeezesPast(entity)) {
            return;
        }

        super.doPush(entity);
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    protected void tickDeath() {
        ++this.deathTime;
        if (this.deathTime >= 40 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide()) {
            var colony = ColonyManager.get().colonyOf(this);
            if (colony != null)
                this.setPersistenceRequired();
            brainRuntime.tick();

            surfaceCrawl.tickServer();

            if (this.isOnFire() && this.tickCount % 2 == 0) {
                MobUtils.spawnFireParticles(this, (ServerLevel) this.level());
            }
        } else {
            surfaceCrawl.tickClient();
            updateAnimations();
        }

        moveAnalysis.update();
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide()) {
            BugColony colony = ColonyManager.get().colonyOf(this);
            if (colony != null)
                colony.onMemberHurt(source, amount);
        }
        return hurt;
    }

    @Override
    public void remove(@NotNull RemovalReason reason) {
        if (!this.level().isClientSide()) {
            BugColony colony = ColonyManager.get().colonyOf(this);
            if (colony != null)
                colony.onMemberDeath(this);
        }
        SquadRegistry.get().remove(this);
        super.remove(reason);
    }

    public void updateAnimations() {
        var isMovingOnGround = surfaceCrawl.isClinging()
            ? surfaceCrawl.isMoving()
            : moveAnalysis.isMovingHorizontally() && onGround();

        if (this.isDeadOrDying() || this.getHealth() <= 0) {
            animationDispatcher.clientDeath();
            return;
        }

        if (isMovingOnGround) {
            if (this.isAggressive() && !this.swinging) {
                animationDispatcher.clientRun();
            } else {
                animationDispatcher.clientWalk();
            }
            return;
        }

        if (!this.isAggressive()) {
            animationDispatcher.clientIdle();
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundRegistry.WARRIOR_IDLE.get();
    }

    @Override
    protected @NotNull SoundEvent getHurtSound(@NotNull DamageSource damageSourceIn) {
        return SoundRegistry.WARRIOR_HURT.get();
    }

    @Override
    protected @NotNull SoundEvent getDeathSound() {
        return SoundRegistry.WARRIOR_DEATH.get();
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState blockIn) {
        this.playSound(SoundRegistry.WARRIOR_MOVING.get(), 0.15F, 1.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        SurfaceCrawl.define(builder, CRAWL_KEYS);
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);

        if (surfaceCrawl != null) {
            surfaceCrawl.onDataUpdated(key);
        }
    }

    @Override
    public SurfaceCrawl getSurfaceCrawl() {
        return surfaceCrawl;
    }

    @Override
    protected @NotNull EntityDimensions getDefaultDimensions(@NotNull Pose pose) {
        var upright = super.getDefaultDimensions(pose);
        return surfaceCrawl == null ? upright : surfaceCrawl.fit(upright);
    }

    @Override
    public void travel(@NotNull Vec3 movement) {
        if (!surfaceCrawl.travel()) {
            super.travel(movement);
        }
    }

    @Override
    public void push(double x, double y, double z) {
        if (!surfaceCrawl.isOffFloor()) {
            super.push(x, y, z);
        }
    }

    @Override
    public AzHitboxSet getHitboxSet() {
        return ArachnidHitboxes.WARRIOR_WORKER;
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return AzHitboxes.getCullingBox(this, super.getBoundingBoxForCulling());
    }
}
