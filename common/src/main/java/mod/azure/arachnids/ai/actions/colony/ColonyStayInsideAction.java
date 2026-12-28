package mod.azure.arachnids.ai.actions.colony;

import net.minecraft.world.entity.PathfinderMob;

import mod.azure.arachnids.ai.core.Action;
import mod.azure.arachnids.ai.core.ActionStatus;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.core.Cooldowns;
import mod.azure.arachnids.colony.ColonyManager;
import mod.azure.arachnids.colony.hive.HiveTravel;

public class ColonyStayInsideAction<E extends PathfinderMob> implements Action<E> {

    private final int priority;

    private static final double RETURN_SPEED = 0.2D;

    private static final double ARRIVAL_RANGE = 3.0D;

    private final HiveTravel travel = new HiveTravel();

    public ColonyStayInsideAction(int priority) {
        this.priority = priority;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {}

    @Override
    public ActionStatus tick(E mob, Blackboard bb, Cooldowns cd) {
        var colony = ColonyManager.get().colonyOf(mob);
        if (colony == null || colony.isDisbanded())
            return ActionStatus.FAILURE;

        if (colony.getBounds().isInsideTerritory(mob.blockPosition())) {
            return ActionStatus.FAILURE;
        }

        var centre = colony.getBounds().centre();
        var status = travel.moveTo(mob, colony.getHive(), centre, ARRIVAL_RANGE, RETURN_SPEED);
        return status == HiveTravel.Status.STUCK ? ActionStatus.FAILURE : ActionStatus.RUNNING;
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {
        travel.reset();
        mob.getNavigation().stop();
    }

    @Override
    public boolean isInterruptible() {
        return true;
    }

    @Override
    public int priority() {
        return priority;
    }
}
