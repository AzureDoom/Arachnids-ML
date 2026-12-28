package mod.azure.arachnids.ai.actions.aerial;

import net.minecraft.world.entity.LivingEntity;

import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.ai.util.AiDebugUtils;
import mod.azure.arachnids.mob.hopperbug.HopperBug;

public final class FlyToTargetAction<E extends HopperBug> implements Action<E> {

    private static final double ACCELERATION = 0.08D;

    private final double stopDistance;

    private final double flightSpeed;

    private final double cruiseAltitude;

    private final int priority;

    public FlyToTargetAction(double stopDistance, double flightSpeed, double cruiseAltitude, int priority) {
        this.stopDistance = stopDistance;
        this.flightSpeed = flightSpeed;
        this.cruiseAltitude = cruiseAltitude;
        this.priority = priority;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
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
            return ActionStatus.FAILURE;
        }

        if (target.position().subtract(mob.position()).horizontalDistance() <= stopDistance) {
            return ActionStatus.SUCCESS;
        }

        var destination = target.position().add(0.0D, cruiseAltitude, 0.0D);
        mob.getFlight().cruise(mob, destination, flightSpeed, ACCELERATION);
        AiDebugUtils.sendParticlePath(mob, mob.position(), destination);
        return ActionStatus.RUNNING;
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {}

    @Override
    public boolean isInterruptible() {
        return true;
    }

    @Override
    public int priority() {
        return priority;
    }
}
