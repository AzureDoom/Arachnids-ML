package mod.azure.arachnids.ai.actions.aerial;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.ai.heavy.TargetMotion;
import mod.azure.arachnids.ai.util.AiDebugUtils;
import mod.azure.arachnids.mob.hopperbug.HopperBug;

public final class AerialSwoopAction<E extends HopperBug> implements Action<E> {

    private enum Phase {
        LINE_UP,
        DIVE,
        PULL_UP
    }

    private static final double LINE_UP_DISTANCE = 15.0D;

    private static final double LINE_UP_ALTITUDE = 10.0D;

    private static final double LINE_UP_SPEED = 0.7D;

    private static final double MIN_DIVE_DISTANCE = 11.0D;

    private static final double MAX_DIVE_DISTANCE = 19.0D;

    private static final double MIN_DIVE_ALTITUDE = 6.0D;

    private static final int MAX_LINE_UP_TICKS = 90;

    private static final int MAX_DIVE_TICKS = 45;

    private static final int PULL_UP_TICKS = 32;

    private static final int CARRY_PULL_UP_TICKS = 20;

    private static final int FAILED_COOLDOWN = 30;

    private static final int STRIKE_LEAD_TICKS = 14;

    private static final double DIVE_ACCELERATION = 0.13D;

    private static final double DIVE_SPEED_GAIN = 0.07D;

    private static final double CONTACT_REACH = 0.7D;

    private static final double PICKUP_CHANCE = 0.35D;

    private final double diveSpeed;

    private final int cooldownTicks;

    private final int priority;

    private final Consumer<E> strikeAnimation;

    private final TargetMotion motion = new TargetMotion();

    private Phase phase = Phase.LINE_UP;

    private int phaseTicks;

    private double speed;

    private boolean struck;

    private boolean hasAnimated;

    private Vec3 approach = Vec3.ZERO;

    public AerialSwoopAction(double diveSpeed, int cooldownTicks, int priority, Consumer<E> strikeAnimation) {
        this.diveSpeed = diveSpeed;
        this.cooldownTicks = cooldownTicks;
        this.priority = priority;
        this.strikeAnimation = strikeAnimation;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        phase = Phase.LINE_UP;
        phaseTicks = 0;
        struck = false;
        hasAnimated = false;
        motion.reset();
        mob.getNavigation().stop();
        mob.setAggressive(true);

        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);
        approach = target == null ? Vec3.ZERO : pickApproach(mob, target);
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        if (mob.getHealth() <= 0) {
            mob.setAggressive(false);
            return ActionStatus.INTERRUPTED;
        }

        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);
        var alive = target != null && target.isAlive();
        phaseTicks++;

        if (alive) {
            motion.sample(target);
        } else if (phase != Phase.PULL_UP) {
            enter(Phase.PULL_UP);
        }

        return switch (phase) {
            case LINE_UP -> lineUp(mob, target, cooldowns);
            case DIVE -> dive(mob, target, blackboard);
            case PULL_UP -> pullUp(mob, cooldowns);
        };
    }

    private ActionStatus lineUp(E mob, LivingEntity target, Cooldowns cooldowns) {
        var offset = mob.position().subtract(target.position());

        if (
            offset.horizontalDistance() >= MIN_DIVE_DISTANCE
                && offset.horizontalDistance() <= MAX_DIVE_DISTANCE
                && offset.y >= MIN_DIVE_ALTITUDE
                && hasClearDive(mob, target)
        ) {
            speed = Math.max(0.55D, mob.getFlight().velocity().length());
            enter(Phase.DIVE);
            return dive(mob, target, null);
        }

        if (phaseTicks > MAX_LINE_UP_TICKS) {
            cooldowns.set(AiKeys.SWOOP_COOLDOWN, FAILED_COOLDOWN);
            return ActionStatus.FAILURE;
        }

        if (phaseTicks % 30 == 0) {
            approach = pickApproach(mob, target);
        }

        mob.getFlight()
            .cruise(
                mob,
                target.position().add(approach.scale(LINE_UP_DISTANCE)).add(0.0D, LINE_UP_ALTITUDE, 0.0D),
                LINE_UP_SPEED,
                0.09D
            );
        return ActionStatus.RUNNING;
    }

    private ActionStatus dive(E mob, LivingEntity target, @Nullable Blackboard blackboard) {
        var centre = mob.getBoundingBox().getCenter();
        var aim = target.getBoundingBox().getCenter();
        var flightTicks = aim.distanceTo(centre) / Math.max(speed, 0.1D);
        var intercept = aim.add(motion.velocity().scale(Math.min(flightTicks, 20.0D)));
        var path = intercept.subtract(centre);

        if (!hasAnimated && flightTicks <= STRIKE_LEAD_TICKS) {
            hasAnimated = true;
            strikeAnimation.accept(mob);
        }

        var swept = mob.getBoundingBox().expandTowards(mob.getFlight().velocity()).inflate(CONTACT_REACH);

        if (swept.intersects(target.getBoundingBox())) {
            strike(mob, target, blackboard);
            enter(Phase.PULL_UP);
            carryThrough(mob);
            return ActionStatus.RUNNING;
        }

        var hasOvershot = phaseTicks > 6 && path.dot(mob.getFlight().velocity()) < 0.0D;

        if (hasOvershot || phaseTicks > MAX_DIVE_TICKS || mob.horizontalCollision) {
            enter(Phase.PULL_UP);
            carryThrough(mob);
            return ActionStatus.RUNNING;
        }

        speed = Math.min(diveSpeed, speed + DIVE_SPEED_GAIN);
        mob.getFlight().steer(mob, path.normalize().scale(speed), DIVE_ACCELERATION, false);
        AiDebugUtils.sendParticlePath(mob, mob.position(), intercept);
        return ActionStatus.RUNNING;
    }

    private void strike(E mob, LivingEntity target, @Nullable Blackboard blackboard) {
        struck = true;

        if (mob.getRandom().nextDouble() < PICKUP_CHANCE && mob.tryPickUpTarget(target)) {
            mob.setTarget(null);
            return;
        }

        mob.doHurtTarget(target);

        if (!target.isAlive() && blackboard != null) {
            blackboard.remove(AiKeys.TARGET);
            mob.setTarget(null);
        }
    }

    private ActionStatus pullUp(E mob, Cooldowns cooldowns) {
        carryThrough(mob);

        if (phaseTicks < (mob.isCarryingTarget() ? CARRY_PULL_UP_TICKS : PULL_UP_TICKS)) {
            return ActionStatus.RUNNING;
        }

        cooldowns.set(AiKeys.SWOOP_COOLDOWN, struck ? cooldownTicks : FAILED_COOLDOWN);
        return ActionStatus.SUCCESS;
    }

    private void carryThrough(E mob) {
        var velocity = mob.getFlight().velocity();
        var forward = new Vec3(velocity.x, 0.0D, velocity.z);

        if (forward.lengthSqr() < 0.0025D) {
            forward = Vec3.directionFromRotation(0.0F, mob.getYRot());
        }

        var carrying = mob.isCarryingTarget();
        var wanted = forward.normalize()
            .scale(carrying ? 0.6D : 0.8D)
            .add(0.0D, carrying ? 0.42D : 0.55D, 0.0D);
        mob.getFlight().steer(mob, wanted, carrying ? 0.15D : 0.17D, phaseTicks > 5);
    }

    private void enter(Phase next) {
        phase = next;
        phaseTicks = 0;
    }

    private Vec3 pickApproach(E mob, LivingEntity target) {
        var away = mob.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
        var base = away.lengthSqr() < 4.0D
            ? Vec3.directionFromRotation(0.0F, mob.getYRot())
            : away.normalize();
        return base.yRot((mob.getRandom().nextFloat() - 0.5F) * 1.2F);
    }

    private boolean hasClearDive(E mob, LivingEntity target) {
        return mob.level()
            .clip(
                new ClipContext(
                    mob.getBoundingBox().getCenter(),
                    target.getEyePosition(),
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    mob
                )
            )
            .getType() == HitResult.Type.MISS;
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {
        motion.reset();
    }

    @Override
    public boolean isInterruptible() {
        return phase == Phase.LINE_UP;
    }

    @Override
    public int priority() {
        return priority;
    }
}
