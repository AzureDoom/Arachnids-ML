package mod.azure.arachnids.ai.actions.plasma;

import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.ai.heavy.Ballistics;
import mod.azure.arachnids.ai.heavy.HeavyCombat;
import mod.azure.arachnids.ai.heavy.TargetMotion;
import mod.azure.arachnids.config.ArachnidsConfig;
import mod.azure.arachnids.entity.projectile.WarriorPlasmaBall;
import mod.azure.arachnids.mob.warriorbug.WarriorBug;
import mod.azure.arachnids.registry.EntityRegistry;
import mod.azure.arachnids.registry.SoundRegistry;

public final class PlasmaSpitAction<E extends WarriorBug> implements Action<E> {

    public static final String COOLDOWN = "plasma_warrior:spit";

    private static final int WIND_UP_TICKS = 13;

    private static final int BURST_INTERVAL = 4;

    private static final int RECOVERY_TICKS = 8;

    private static final float TURN_SPEED = 15.0F;

    private static final float AIM_TOLERANCE = 6.0F;

    private static final int MAX_AIM_TICKS = 30;

    private static final double MUZZLE_FORWARD = 2.0D;

    private static final double MUZZLE_HEIGHT = 1.5D;

    private final int priority;

    private final TargetMotion motion = new TargetMotion();

    private int age;

    private int aimTicks;

    private boolean aimed;

    private int fired;

    public PlasmaSpitAction(int priority) {
        this.priority = priority;
    }

    private static ArachnidsConfig.PlasmaWarriorConfigs config() {
        return CommonMod.getConfig().plasmaWarrior;
    }

    public static boolean canSpit(WarriorBug bug, LivingEntity target) {
        var distance = bug.distanceTo(target);
        return bug.onGround()
            && distance >= config().plasmaMinRange
            && distance <= config().plasmaMaxRange
            && bug.hasLineOfSight(target);
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        age = 0;
        fired = 0;
        aimTicks = 0;
        aimed = false;
        motion.reset();
        mob.getNavigation().stop();
        mob.setAggressive(true);
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        if (mob.getHealth() <= 0) {
            mob.setAggressive(false);
            return ActionStatus.INTERRUPTED;
        }

        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

        if (target == null || !target.isAlive()) {
            cooldowns.set(COOLDOWN, config().plasmaCooldown);
            return ActionStatus.FAILURE;
        }

        motion.sample(target);
        mob.setDeltaMovement(0.0D, mob.getDeltaMovement().y, 0.0D);
        var offset = face(mob, target);

        if (!aimed) {
            if (offset > AIM_TOLERANCE && ++aimTicks < MAX_AIM_TICKS) {
                return ActionStatus.RUNNING;
            }

            aimed = true;
            mob.animationDispatcher.serverLightAttack();
        }

        age++;

        if (
            fired < config().plasmaBurst && age >= WIND_UP_TICKS + fired * BURST_INTERVAL
        ) {
            fired++;
            spit(mob, target);
        }

        if (age < WIND_UP_TICKS + config().plasmaBurst * BURST_INTERVAL + RECOVERY_TICKS) {
            return ActionStatus.RUNNING;
        }

        cooldowns.set(COOLDOWN, config().plasmaCooldown);
        return ActionStatus.SUCCESS;
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {
        motion.reset();
    }

    @Override
    public boolean isInterruptible() {
        return false;
    }

    @Override
    public int priority() {
        return priority;
    }

    private void spit(E mob, LivingEntity target) {
        var muzzle = HeavyCombat.muzzle(mob, "lowJaw", MUZZLE_FORWARD, MUZZLE_HEIGHT);
        var velocity = Ballistics.leadStraight(
            muzzle,
            target.getBoundingBox().getCenter(),
            motion.velocity(),
            config().plasmaSpeed
        );
        var spread = Math.toRadians(config().plasmaSpread);
        var random = mob.getRandom();
        var scattered = velocity.add(
            new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
                .scale(config().plasmaSpeed * Math.tan(spread) * 0.5D)
        );

        var ball = new WarriorPlasmaBall(EntityRegistry.WARRIOR_PLASMA.get(), mob.level());
        ball.setOwner(mob);
        ball.configure(config().plasmaDirectDamage, 0.0F, false, false);
        ball.launch(muzzle, scattered);
        mob.level().addFreshEntity(ball);
        mob.level()
            .playSound(null, mob.blockPosition(), SoundRegistry.PLASMA_ATTACK.get(), SoundSource.HOSTILE, 1.2F, 1.6F);
    }

    private float face(E mob, LivingEntity target) {
        var x = target.getX() - mob.getX();
        var z = target.getZ() - mob.getZ();
        var wanted = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
        var yaw = Mth.approachDegrees(mob.getYRot(), wanted, TURN_SPEED);
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = yaw;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        return Math.abs(Mth.wrapDegrees(wanted - yaw));
    }
}
