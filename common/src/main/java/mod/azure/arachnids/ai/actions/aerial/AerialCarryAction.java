package mod.azure.arachnids.ai.actions.aerial;

import net.minecraft.world.phys.Vec3;

import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.mob.hopperbug.HopperBug;

public final class AerialCarryAction<E extends HopperBug> implements Action<E> {

    private static final double SPEED = 0.6D;

    private static final double CLIMB = 0.32D;

    private static final double ACCELERATION = 0.1D;

    private static final float CIRCLE_TURN = 0.05F;

    private final int priority;

    private int turnSign = 1;

    public AerialCarryAction(int priority) {
        this.priority = priority;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        turnSign = mob.getRandom().nextBoolean() ? 1 : -1;
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        if (mob.getHealth() <= 0) {
            return ActionStatus.INTERRUPTED;
        }

        if (!mob.isCarryingTarget()) {
            return ActionStatus.SUCCESS;
        }

        var velocity = mob.getFlight().velocity();
        var forward = new Vec3(velocity.x, 0.0D, velocity.z);

        if (forward.lengthSqr() < 0.0025D) {
            forward = Vec3.directionFromRotation(0.0F, mob.getYRot());
        }

        var heading = forward.normalize().yRot(CIRCLE_TURN * turnSign * 2.0F).scale(SPEED);
        mob.getFlight().steer(mob, heading.add(0.0D, CLIMB, 0.0D), ACCELERATION, true);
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
