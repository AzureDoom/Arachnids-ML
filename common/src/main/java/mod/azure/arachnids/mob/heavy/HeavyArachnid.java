package mod.azure.arachnids.mob.heavy;

import mod.azure.azurelib.common.hitbox.AzHitboxHit;
import mod.azure.azurelib.common.hitbox.AzHitboxHolder;
import mod.azure.azurelib.common.hitbox.AzHitboxes;
import mod.azure.azurelib.common.util.MoveAnalysis;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.ai.core.AiKeys;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.group.SquadRegistry;
import mod.azure.arachnids.client.fx.ScreenShake;
import mod.azure.arachnids.colony.ColonyManager;
import mod.azure.arachnids.config.ArachnidsConfig;
import mod.azure.arachnids.mob.ArachnidHitboxes;
import mod.azure.arachnids.util.MobUtils;
import mod.azure.arachnids.util.ModTags;

/**
 * Shared base for the large, slow arachnids (Tanker, Plasma, Scorpion).
 * <ul>
 * <li>Body yaw is driven only by the AI at a limited turn rate; vanilla body/head controls can't snap it around.</li>
 * <li>Damage modifiers: explosions, side/rear hits, and WEAK_POINT hitboxes that partially ignore armour.</li>
 * <li>Pushes smaller entities that overlap its body hitboxes so they can't block it.</li>
 * <li>Syncs an "aim target" for client-side visuals (tail tracking) and plays screen shake events.</li>
 * </ul>
 */
public abstract class HeavyArachnid extends PathfinderMob implements AzHitboxHolder {

    public static final byte EVENT_SHAKE_SMALL = 70;

    public static final byte EVENT_SHAKE_LARGE = 71;

    private static final EntityDataAccessor<Integer> DATA_AIM_TARGET =
        SynchedEntityData.defineId(HeavyArachnid.class, EntityDataSerializers.INT);

    protected final MoveAnalysis moveAnalysis;

    /** Set by onHitboxHit for the hurt() call in progress, consumed by getDamageAfterArmorAbsorb. */
    private float pendingArmorBypass;

    protected HeavyArachnid(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.moveAnalysis = new MoveAnalysis(this);
        this.xpReward = 30;
    }

    /** Config section for this bug. */
    public abstract ArachnidsConfig.HeavyBugConfigs heavyConfig();

    /** Server side, once per tick while alive. */
    protected abstract void tickBrain();

    /** The brain's blackboard, so the colony can hand out targets. */
    protected abstract Blackboard brainBlackboard();

    /** Colony threat directive: taken up only if the bug isn't already fighting something. */
    public void receiveColonyDirective(@Nullable LivingEntity threat) {
        if (threat == null || !threat.isAlive() || !canAcceptDirective()) {
            return;
        }

        var blackboard = brainBlackboard();
        var current = blackboard.get(AiKeys.TARGET, LivingEntity.class);

        if (current == null || !current.isAlive()) {
            blackboard.set(AiKeys.TARGET, threat);
        }
    }

    protected boolean canAcceptDirective() {
        return true;
    }

    protected abstract void clientIdle();

    protected abstract void clientWalk();

    protected abstract void clientDeath();

    public static AttributeSupplier.@NotNull Builder createHeavyAttributes(ArachnidsConfig.HeavyBugConfigs config) {
        return LivingEntity.createLivingAttributes()
            .add(Attributes.FOLLOW_RANGE, config.detectionRange)
            .add(Attributes.MOVEMENT_SPEED, config.moveSpeed)
            .add(Attributes.ATTACK_DAMAGE, 1.0D)
            .add(Attributes.ARMOR, Math.min(30F, config.armor))
            .add(Attributes.ARMOR_TOUGHNESS, Math.min(20F, config.armorToughness))
            .add(Attributes.KNOCKBACK_RESISTANCE, config.knockbackResistance)
            .add(Attributes.MAX_HEALTH, config.health)
            .add(Attributes.STEP_HEIGHT, 3.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_AIM_TARGET, -1);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Ticking
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide()) {
            if (ColonyManager.get().colonyOf(this) != null) {
                setPersistenceRequired();
            }

            if (isAlive()) {
                tickBrain();
            }

            if (isOnFire() && tickCount % 2 == 0) {
                MobUtils.spawnFireParticles(this, (ServerLevel) level());
            }

            if (isAlive() && heavyConfig().pushSmallEntities && tickCount % 2 == 0) {
                pushSmallEntities();
            }
        } else {
            updateAnimations();
        }

        moveAnalysis.update();
    }

    /** Base controller only; attacks run on the attack controller and are started by the server. */
    public void updateAnimations() {
        if (isDeadOrDying() || getHealth() <= 0) {
            clientDeath();
            return;
        }

        if (moveAnalysis.isMovingHorizontally() && onGround()) {
            clientWalk();
        } else {
            clientIdle();
        }
    }

    /**
     * Shoves smaller non-arachnid entities out of the body. Uses the live hitbox pose when one exists, so the whole
     * model pushes rather than the much smaller collision box, and falls back to the collision box otherwise.
     */
    protected void pushSmallEntities() {
        var config = heavyConfig();
        var area = AzHitboxes.getCullingBox(this, getBoundingBox()).inflate(0.25D);
        var live = AzHitboxes.hasLivePose(this);

        for (var entity : level().getEntitiesOfClass(LivingEntity.class, area, e -> canPush(e, config))) {
            var overlapping = live
                ? !AzHitboxes.getIntersecting(this, entity.getBoundingBox(), h -> !h.hasTag(ArachnidHitboxes.LEG))
                    .isEmpty()
                : getBoundingBox().inflate(0.2D).intersects(entity.getBoundingBox());

            if (!overlapping) {
                continue;
            }

            var away = new Vec3(entity.getX() - getX(), 0, entity.getZ() - getZ());

            if (away.lengthSqr() < 1.0E-4D) {
                away = getLookAngle().multiply(1, 0, 1);
            }

            var moving = getDeltaMovement().multiply(1, 0, 1);
            var push = away.normalize().scale(config.pushStrength).add(moving.scale(1.2D));
            entity.push(push.x, 0.05D, push.z);
            entity.hurtMarked = true;
        }
    }

    private boolean canPush(LivingEntity entity, ArachnidsConfig.HeavyBugConfigs config) {
        return entity != this
            && entity.isAlive()
            && !entity.isSpectator()
            && !(entity instanceof Player p && p.isCreative())
            && !entity.getType().is(ModTags.ARACHNIDS)
            && entity.getBbWidth() <= config.pushMaxEntityWidth
            && !entity.isPassengerOfSameVehicle(this);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Rotation: the AI owns the body yaw (see HeavyMovement.turnToward)
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected @NotNull BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {

            @Override
            public void clientTick() {
                var mob = HeavyArachnid.this;
                mob.yBodyRot = mob.getYRot();
                var headOffset = Mth.clamp(
                    Mth.wrapDegrees(mob.yHeadRot - mob.yBodyRot),
                    -mob.getMaxHeadYRot(),
                    mob.getMaxHeadYRot()
                );
                mob.yHeadRot = mob.yBodyRot + headOffset;
            }
        };
    }

    @Override
    public int getMaxHeadYRot() {
        return 20;
    }

    @Override
    public int getHeadRotSpeed() {
        return 4;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Damage
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (!level().isClientSide()) {
            amount *= directionalMultiplier(source);

            if (source.is(DamageTypeTags.IS_EXPLOSION)) {
                amount *= heavyConfig().explosionDamageMultiplier;
            }
        }

        try {
            var hurt = super.hurt(source, amount);

            if (hurt && !level().isClientSide()) {
                var colony = ColonyManager.get().colonyOf(this);

                if (colony != null) {
                    colony.onMemberHurt(source, amount);
                }

                onHurtBy(source, amount);
            }

            return hurt;
        } finally {
            pendingArmorBypass = 0;
        }
    }

    /** Called server side after damage was applied. */
    protected void onHurtBy(DamageSource source, float amount) {}

    private float directionalMultiplier(DamageSource source) {
        var config = heavyConfig();

        if (config.rearDamageMultiplier == 1F && config.sideDamageMultiplier == 1F) {
            return 1F;
        }

        var from = source.getSourcePosition();

        if (from == null) {
            return 1F;
        }

        var toSource = new Vec3(from.x - getX(), 0, from.z - getZ());

        if (toSource.lengthSqr() < 1.0E-4D) {
            return 1F;
        }

        var facing = Vec3.directionFromRotation(0, getYRot());
        var cos = facing.dot(toSource.normalize());

        if (cos < -0.5D) {
            return config.rearDamageMultiplier;
        }

        if (cos < 0.5D) {
            return config.sideDamageMultiplier;
        }

        return 1F;
    }

    /**
     * Runs from AzureLib's hurt() hook before vanilla armour. Hitboxes tagged WEAK_POINT multiply the damage and let
     * part of it through the armour (see getDamageAfterArmorAbsorb).
     */
    @Override
    public float onHitboxHit(AzHitboxHit hit, DamageSource source, float amount) {
        var multiplied = amount * hit.hitbox().damageMultiplier();

        if (hit.hasTag(ArachnidHitboxes.WEAK_POINT)) {
            multiplied *= weakPointMultiplier();
            pendingArmorBypass = weakPointArmorBypass();
        }

        return multiplied;
    }

    protected float weakPointMultiplier() {
        return 1F;
    }

    protected float weakPointArmorBypass() {
        return 0F;
    }

    @Override
    protected float getDamageAfterArmorAbsorb(@NotNull DamageSource source, float amount) {
        if (pendingArmorBypass <= 0F || source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return super.getDamageAfterArmorAbsorb(source, amount);
        }

        hurtArmor(source, amount);
        var keep = 1F - Mth.clamp(pendingArmorBypass, 0F, 1F);
        return CombatRules.getDamageAfterAbsorb(
            this,
            amount,
            source,
            getArmorValue() * keep,
            (float) getAttributeValue(Attributes.ARMOR_TOUGHNESS) * keep
        );
    }

    // ------------------------------------------------------------------------------------------------------------
    // Aim target (client visuals such as the scorpion tail)
    // ------------------------------------------------------------------------------------------------------------

    public void setAimTarget(@Nullable Entity entity) {
        var id = entity == null ? -1 : entity.getId();

        if (entityData.get(DATA_AIM_TARGET) != id) {
            entityData.set(DATA_AIM_TARGET, id);
        }
    }

    public @Nullable Entity getAimTarget() {
        var id = entityData.get(DATA_AIM_TARGET);
        return id < 0 ? null : level().getEntity(id);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Screen shake (entity events, so no custom packets are needed)
    // ------------------------------------------------------------------------------------------------------------

    public void broadcastShake(boolean large) {
        level().broadcastEntityEvent(this, large ? EVENT_SHAKE_LARGE : EVENT_SHAKE_SMALL);
    }

    protected float shakeIntensity(boolean large) {
        return large ? 1.0F : 0.35F;
    }

    protected double shakeRadius(boolean large) {
        return large ? 32D : 16D;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_SHAKE_SMALL || id == EVENT_SHAKE_LARGE) {
            var large = id == EVENT_SHAKE_LARGE;
            ScreenShake.addAt(position(), shakeIntensity(large), large ? 40 : 12, shakeRadius(large));
            return;
        }

        super.handleEntityEvent(id);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Misc shared behaviour
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, @NotNull DamageSource source) {
        return fallDistance > 12.0F && super.causeFallDamage(fallDistance, multiplier, source);
    }

    @Override
    protected void doPush(@NotNull Entity entity) {
        if (entity.getType().is(ModTags.ARACHNIDS)) {
            return;
        }

        super.doPush(entity);
    }

    /** Small things can't shove a tank around; it shoves them instead (pushSmallEntities). */
    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    protected void tickDeath() {
        ++deathTime;

        if (deathTime >= 80 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void remove(@NotNull RemovalReason reason) {
        // Only real removals (killed/discarded) leave the colony; chunk unloads don't.
        if (!level().isClientSide() && reason.shouldDestroy()) {
            var colony = ColonyManager.get().colonyOf(this);

            if (colony != null) {
                colony.onMemberDeath(this);
            }
        }

        SquadRegistry.get().remove(this);
        super.remove(reason);
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return AzHitboxes.getCullingBox(this, super.getBoundingBoxForCulling());
    }
}
