package mod.azure.arachnids.ai.heavy;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.function.DoubleSupplier;

import mod.azure.arachnids.ai.core.*;

/** Stands still and slowly turns to keep facing the target. Short-lived so the tree re-evaluates often. */
public final class HoldFacingAction<E extends Mob> implements Action<E> {

    private final DoubleSupplier turnSpeed;

    private final int duration;

    private final int priority;

    private int age;

    public HoldFacingAction(DoubleSupplier turnSpeed, int duration, int priority) {
        this.turnSpeed = turnSpeed;
        this.duration = duration;
        this.priority = priority;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        age = 0;
        mob.setAggressive(true);
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

        if (mob.getHealth() <= 0 || target == null || !target.isAlive()) {
            return ActionStatus.FAILURE;
        }

        HeavyMovement.halt(mob);
        HeavyMovement.turnToward(mob, target, (float) turnSpeed.getAsDouble());
        return ++age >= duration ? ActionStatus.SUCCESS : ActionStatus.RUNNING;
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
