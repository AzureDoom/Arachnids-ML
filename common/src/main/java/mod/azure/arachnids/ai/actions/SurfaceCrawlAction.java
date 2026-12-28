package mod.azure.arachnids.ai.actions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

import mod.azure.arachnids.ai.core.Action;
import mod.azure.arachnids.ai.core.ActionStatus;
import mod.azure.arachnids.ai.core.AiKeys;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.core.Cooldowns;
import mod.azure.arachnids.ai.crawl.SurfaceCrawl;

public final class SurfaceCrawlAction<E extends Mob> implements Action<E> {

    private static final double GOAL_RADIUS = 1.0D;

    private static final double LEVEL_HEIGHT = 1.5D;

    private static final int MIN_TICKS = 20;

    private static final int MAX_TICKS = 600;

    private final Function<Blackboard, @Nullable BlockPos> goal;

    private final double stopDistanceSqr;

    private final double speed;

    private final int priority;

    private int ticks;

    private SurfaceCrawlAction(
        Function<Blackboard, @Nullable BlockPos> goal,
        double stopDistance,
        double speed,
        int priority
    ) {
        this.goal = goal;
        this.stopDistanceSqr = stopDistance * stopDistance;
        this.speed = speed;
        this.priority = priority;
    }

    public static <E extends Mob> SurfaceCrawlAction<E> toTarget(double stopDistance, double speed, int priority) {
        return new SurfaceCrawlAction<>(blackboard -> {
            var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);
            return target == null || !target.isAlive() ? null : target.blockPosition();
        }, stopDistance, speed, priority);
    }

    public static <E extends Mob> SurfaceCrawlAction<E> toDestination(
        double stopDistance,
        double speed,
        int priority
    ) {
        return new SurfaceCrawlAction<>(
            blackboard -> blackboard.get(AiKeys.DESTINATION, BlockPos.class),
            stopDistance,
            speed,
            priority
        );
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        ticks = 0;
        mob.setAggressive(true);
        mob.getNavigation().stop();
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        var crawl = SurfaceCrawl.of(mob);
        var destination = goal.apply(blackboard);

        if (mob.getHealth() <= 0 || crawl == null || destination == null) {
            return ActionStatus.FAILURE;
        }

        var offset = Vec3.atBottomCenterOf(destination).subtract(mob.position());

        if (offset.lengthSqr() <= stopDistanceSqr) {
            crawl.navigator().stop();
            return ActionStatus.SUCCESS;
        }

        if (
            ++ticks > MIN_TICKS && !crawl.isOffFloor() && mob.onGround() && !mob.horizontalCollision
                && Math.abs(offset.y) < LEVEL_HEIGHT
        ) {
            return ActionStatus.SUCCESS;
        }

        if (ticks > MAX_TICKS) {
            crawl.delayRetry();
            return ActionStatus.FAILURE;
        }

        return switch (crawl.navigator().moveTo(destination, GOAL_RADIUS, speed)) {
            case MOVING -> ActionStatus.RUNNING;
            case ARRIVED -> ActionStatus.SUCCESS;
            case UNREACHABLE, STUCK -> {
                crawl.delayRetry();
                yield ActionStatus.FAILURE;
            }
        };
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {
        var crawl = SurfaceCrawl.of(mob);

        if (crawl != null) {
            crawl.navigator().stop();
        }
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
