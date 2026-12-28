package mod.azure.arachnids.ai.actions.colony;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.colony.BugColony;
import mod.azure.arachnids.colony.ColonyManager;
import mod.azure.arachnids.colony.hive.HiveTravel;
import mod.azure.arachnids.mob.warriorbug.WarriorBug;

public class HiveSallyAction<E extends WarriorBug> implements Action<E> {

    private static final double ARRIVAL_RANGE = 3.5D;

    private static final double MIN_TARGET_DISTANCE_SQR = 64.0D;

    private static final double MIN_GAIN = 6.0D;

    private static final int RETARGET_TICKS = 40;

    private final double speed;

    private final int priority;

    private final HiveTravel travel = new HiveTravel();

    private @Nullable BlockPos exit;

    private int age;

    public HiveSallyAction(double speed, int priority) {
        this.speed = speed;
        this.priority = priority;
    }

    public static boolean shouldUseTunnels(WarriorBug bug, BugColony colony, LivingEntity target) {
        if (bug.distanceToSqr(target) < MIN_TARGET_DISTANCE_SQR || !colony.getHive().isInside(bug.blockPosition())) {
            return false;
        }

        var exit = colony.getHive().nearestNode(target.blockPosition());

        if (exit == null) {
            return false;
        }

        var current = Math.sqrt(bug.blockPosition().distSqr(target.blockPosition()));
        var gained = current - Math.sqrt(exit.distSqr(target.blockPosition()));
        return gained > MIN_GAIN && !bug.hasLineOfSight(target);
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        age = 0;
        exit = null;
        travel.reset();
        mob.setAggressive(true);
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        var colony = ColonyManager.get().colonyOf(mob);
        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

        if (mob.getHealth() <= 0 || colony == null || target == null || !target.isAlive()) {
            return ActionStatus.FAILURE;
        }

        if (age++ % RETARGET_TICKS == 0) {
            if (age > 1 && !shouldUseTunnels(mob, colony, target)) {
                return ActionStatus.SUCCESS;
            }

            exit = colony.getHive().nearestNode(target.blockPosition());
        }

        if (exit == null) {
            return ActionStatus.FAILURE;
        }

        return switch (travel.moveTo(mob, colony.getHive(), exit, ARRIVAL_RANGE, speed)) {
            case MOVING -> ActionStatus.RUNNING;
            case ARRIVED -> ActionStatus.SUCCESS;
            case STUCK -> ActionStatus.FAILURE;
        };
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
