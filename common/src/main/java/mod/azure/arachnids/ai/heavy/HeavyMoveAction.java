package mod.azure.arachnids.ai.heavy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.Function;

import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.ai.util.CustomAStar;

/**
 * Moves a heavy bug toward a goal (the blackboard target by default) at a limited turn rate.
 * <p>
 * Pathfinding is the shared CustomAStar, but it only repaths every {@code repathInterval} ticks or when the goal has
 * moved more than a few blocks, which keeps several big bugs affordable. It never breaks blocks or leaps.
 * <p>
 * Returns SUCCESS once within the stop distance, so trees can chain into an attack.
 */
public final class HeavyMoveAction<E extends Mob> implements Action<E> {

    private static final double GOAL_MOVED_REPATH_SQR = 16.0D;

    private static final int STUCK_TICKS = 40;

    private final Function<E, Vec3> goal;

    private final DoubleSupplier stopDistance;

    private final DoubleSupplier speed;

    private final DoubleSupplier turnSpeed;

    private final int repathInterval;

    private final int priority;

    private final int[] steerBias = { 0 };

    private List<BlockPos> path = Collections.emptyList();

    private int pathIndex;

    private int repathCooldown;

    private BlockPos lastGoal;

    private Vec3 lastPos = Vec3.ZERO;

    private int stuckTicks;

    private int sidestepTicks;

    private Vec3 sidestep = Vec3.ZERO;

    public HeavyMoveAction(
        Function<E, Vec3> goal,
        DoubleSupplier stopDistance,
        DoubleSupplier speed,
        DoubleSupplier turnSpeed,
        int repathInterval,
        int priority
    ) {
        this.goal = goal;
        this.stopDistance = stopDistance;
        this.speed = speed;
        this.turnSpeed = turnSpeed;
        this.repathInterval = repathInterval;
        this.priority = priority;
    }

    /** Goal = current blackboard target. Set by the tree before returning this action. */
    public static <E extends Mob> Function<E, Vec3> targetGoal(Blackboard blackboard) {
        return mob -> {
            var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);
            return target == null || !target.isAlive() ? null : target.position();
        };
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        mob.setAggressive(true);
        path = Collections.emptyList();
        pathIndex = 0;
        repathCooldown = 0;
        lastGoal = null;
        lastPos = mob.position();
        stuckTicks = 0;
        sidestepTicks = 0;
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        if (mob.getHealth() <= 0) {
            return ActionStatus.INTERRUPTED;
        }

        var goalPos = goal.apply(mob);

        if (goalPos == null) {
            HeavyMovement.halt(mob);
            return ActionStatus.FAILURE;
        }

        var stop = stopDistance.getAsDouble();

        if (mob.position().distanceToSqr(goalPos.x, mob.getY(), goalPos.z) <= stop * stop) {
            HeavyMovement.halt(mob);
            return ActionStatus.SUCCESS;
        }

        var moveSpeed = speed.getAsDouble();
        var turn = (float) turnSpeed.getAsDouble();

        if (sidestepTicks > 0) {
            sidestepTicks--;
            HeavyMovement.steer(mob, sidestep, moveSpeed, turn, steerBias);
            return ActionStatus.RUNNING;
        }

        updateStuck(mob, goalPos);

        if (repathCooldown > 0) {
            repathCooldown--;
        }

        var goalBlock = BlockPos.containing(goalPos);

        if (
            repathCooldown <= 0
                || lastGoal == null
                || lastGoal.distSqr(goalBlock) > GOAL_MOVED_REPATH_SQR
                || pathIndex >= path.size()
        ) {
            path = CustomAStar.findPath(mob, mob.blockPosition(), goalBlock, 64, 2);
            pathIndex = path.size() > 1 ? 1 : 0;
            repathCooldown = repathInterval;
            lastGoal = goalBlock;
        }

        var waypoint = nextWaypoint(mob);
        var direction = (waypoint != null ? waypoint : goalPos).subtract(mob.position());
        HeavyMovement.steer(mob, direction, moveSpeed, turn, steerBias);
        return ActionStatus.RUNNING;
    }

    private @Nullable Vec3 nextWaypoint(E mob) {
        var reach = Math.max(1.0D, mob.getBbWidth() * 0.6D);
        var reachSqr = reach * reach;

        while (pathIndex < path.size()) {
            var waypoint = Vec3.atBottomCenterOf(path.get(pathIndex));

            if (mob.position().distanceToSqr(waypoint.x, mob.getY(), waypoint.z) > reachSqr) {
                return waypoint;
            }

            pathIndex++;
        }

        return null;
    }

    private void updateStuck(E mob, Vec3 goalPos) {
        if (mob.position().distanceToSqr(lastPos) < 0.0004D) {
            stuckTicks++;
        } else {
            stuckTicks = 0;
        }

        lastPos = mob.position();

        if (stuckTicks < STUCK_TICKS) {
            return;
        }

        // Swing to one side for a bit and force a repath; never dig or jump.
        var toGoal = goalPos.subtract(mob.position()).multiply(1, 0, 1);

        if (toGoal.lengthSqr() > 1.0E-4D) {
            var side = mob.getRandom().nextBoolean() ? 1 : -1;
            sidestep = new Vec3(-toGoal.z * side, 0, toGoal.x * side).normalize();
            sidestepTicks = 25;
        }

        stuckTicks = 0;
        repathCooldown = 0;
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {
        HeavyMovement.halt(mob);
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
