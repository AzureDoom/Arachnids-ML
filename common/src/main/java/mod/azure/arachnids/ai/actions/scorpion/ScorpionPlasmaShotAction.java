package mod.azure.arachnids.ai.actions.scorpion;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.ActionStatus;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.heavy.AnimatedAttackAction;
import mod.azure.arachnids.ai.heavy.Ballistics;
import mod.azure.arachnids.ai.heavy.HeavyCombat;
import mod.azure.arachnids.ai.heavy.TargetMotion;
import mod.azure.arachnids.config.ArachnidsConfig;
import mod.azure.arachnids.entity.projectile.ScorpionPlasmaBolt;
import mod.azure.arachnids.mob.scorpionbug.ScorpionBug;
import mod.azure.arachnids.registry.EntityRegistry;
import mod.azure.arachnids.registry.SoundRegistry;

public final class ScorpionPlasmaShotAction extends AnimatedAttackAction<ScorpionBug> {

    public static final String COOLDOWN = "scorpion:plasma";

    private final TargetMotion motion = new TargetMotion();

    public ScorpionPlasmaShotAction(int priority) {
        super(
            COOLDOWN,
            () -> config().plasmaCooldown,
            () -> config().sharedAttackLockout,
            () -> config().turnSpeed,
            26,
            priority
        );
    }

    private static ArachnidsConfig.ScorpionConfigs config() {
        return CommonMod.getConfig().scorpionBug;
    }

    public static boolean inRange(ScorpionBug mob, LivingEntity target) {
        var distance = mob.distanceTo(target);
        return distance >= config().plasmaMinRange && distance <= config().plasmaMaxRange && mob.hasLineOfSight(target);
    }

    @Override
    protected float aimTolerance() {
        return 10F;
    }

    @Override
    protected boolean canBegin(ScorpionBug mob, LivingEntity target) {
        motion.reset();
        motion.sample(target);
        return inRange(mob, target);
    }

    @Override
    protected void begin(ScorpionBug mob, LivingEntity target) {
        mob.animationDispatcher.serverRangedAttack();
        mob.level()
            .playSound(
                null,
                mob.blockPosition(),
                SoundRegistry.SCORPION_POWERUP.get(),
                SoundSource.HOSTILE,
                2.0F,
                1.0F
            );
    }

    @Override
    protected float trackingTurnSpeed(ScorpionBug mob, int tick) {
        return tick <= 15 ? config().turnSpeed : 0F;
    }

    @Override
    protected ActionStatus onAnimationTick(
        ScorpionBug mob,
        @Nullable LivingEntity target,
        int tick,
        Blackboard blackboard
    ) {
        motion.sample(target);

        if (tick != 15 || target == null) {
            return ActionStatus.RUNNING;
        }

        var config = config();
        var muzzle = HeavyCombat.centreOf(mob, "stinger", 0.5D, 4.5D);
        var aimPoint = target.position().add(0, target.getBbHeight() * 0.5D, 0);
        var velocity = Ballistics.leadStraight(muzzle, aimPoint, motion.velocity(), config.plasmaSpeed);

        var bolt = new ScorpionPlasmaBolt(EntityRegistry.SCORPION_BOLT.get(), mob.level());
        bolt.setOwner(mob);
        bolt.configure(config.plasmaDirectDamage, config.plasmaExplosionPower, config.plasmaBreaksBlocks, false);
        bolt.launch(muzzle, velocity);
        mob.level().addFreshEntity(bolt);
        mob.level()
            .playSound(null, mob.blockPosition(), SoundRegistry.SCORPION_RANGED.get(), SoundSource.HOSTILE, 3.0F, 1.0F);
        return ActionStatus.RUNNING;
    }

    @Override
    protected void onEnd(ScorpionBug mob, boolean started) {
        motion.reset();
    }
}
