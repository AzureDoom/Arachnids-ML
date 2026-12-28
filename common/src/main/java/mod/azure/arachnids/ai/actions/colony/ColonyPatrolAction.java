package mod.azure.arachnids.ai.actions.colony;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.ai.core.Action;
import mod.azure.arachnids.ai.core.ActionStatus;
import mod.azure.arachnids.ai.core.AiKeys;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.core.Cooldowns;
import mod.azure.arachnids.ai.crawl.SurfaceCrawl;
import mod.azure.arachnids.ai.crawl.SurfaceNavigator;
import mod.azure.arachnids.ai.crawl.SurfacePerch;
import mod.azure.arachnids.ai.crawl.SurfaceRouteStyle;
import mod.azure.arachnids.colony.BugColony;
import mod.azure.arachnids.colony.ColonyManager;
import mod.azure.arachnids.colony.ColonyState;
import mod.azure.arachnids.colony.hive.HiveTravel;

public class ColonyPatrolAction<E extends Mob> implements Action<E> {

    private static final double ARRIVAL_RANGE = 2.5D;

    private static final int MIN_REST_TICKS = 40;

    private static final int EXTRA_REST_TICKS = 100;

    private static final int MIN_SURFACE_DISTANCE = 7;

    private static final int EXTRA_SURFACE_DISTANCE = 8;

    private static final float PERCH_CHANCE = 0.4F;

    private static final int MIN_PERCH_TICKS = 100;

    private static final int EXTRA_PERCH_TICKS = 200;

    private final int priority;

    private final double speed;

    private final float surfaceChance;

    private final HiveTravel travel = new HiveTravel();

    private @Nullable BlockPos destination;

    private @Nullable BlockPos perch;

    private int restTicks;

    public ColonyPatrolAction(double speed, float surfaceChance, int priority) {
        this.speed = speed;
        this.surfaceChance = surfaceChance;
        this.priority = priority;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        travel.reset();
        destination = null;
        perch = null;
        restTicks = 0;
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        var colony = ColonyManager.get().colonyOf(mob);

        if (colony == null || colony.isDisbanded()) {
            return ActionStatus.FAILURE;
        }

        if (colony.getWarriorDirective() != null || colony.getState() == ColonyState.PANIC) {
            return ActionStatus.SUCCESS;
        }

        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

        if (target != null && target.isAlive() && target == mob.getTarget()) {
            return ActionStatus.INTERRUPTED;
        }

        if (perch != null) {
            climbToPerch(mob);
            return ActionStatus.RUNNING;
        }

        if (restTicks > 0) {
            restTicks--;
            return ActionStatus.RUNNING;
        }

        if (destination == null) {
            destination = pickDestination(mob, colony);

            if (destination == null) {
                restTicks = MIN_REST_TICKS;
                return ActionStatus.RUNNING;
            }
        }

        switch (travel.moveTo(mob, colony.getHive(), destination, ARRIVAL_RANGE, speed)) {
            case ARRIVED -> {
                destination = null;
                perch = findPerch(mob);
                restTicks = colony.getHive().isPassageway(mob.blockPosition())
                    ? 0
                    : MIN_REST_TICKS + mob.getRandom().nextInt(EXTRA_REST_TICKS);
            }
            case STUCK -> destination = null;
            default -> {}
        }

        return ActionStatus.RUNNING;
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus status) {
        travel.reset();
        destination = null;
        perch = null;
        mob.getNavigation().stop();
    }

    private @Nullable BlockPos findPerch(E mob) {
        var crawl = SurfaceCrawl.of(mob);

        return crawl != null && crawl.canCrawl() && mob.getRandom().nextFloat() < PERCH_CHANCE
            ? SurfacePerch.find(mob)
            : null;
    }

    private void climbToPerch(E mob) {
        var crawl = SurfaceCrawl.of(mob);

        if (crawl == null) {
            perch = null;
            return;
        }

        var result = crawl.navigator().moveTo(perch, 1.0D, speed, SurfaceRouteStyle.WALL);

        if (result == SurfaceNavigator.Result.MOVING) {
            return;
        }

        perch = null;
        restTicks = crawl.isOffFloor() ? MIN_PERCH_TICKS + mob.getRandom().nextInt(EXTRA_PERCH_TICKS) : MIN_REST_TICKS;
    }

    @Override
    public boolean isInterruptible() {
        return true;
    }

    @Override
    public int priority() {
        return priority;
    }

    protected @Nullable BlockPos pickDestination(E mob, BugColony colony) {
        var random = mob.getRandom();

        if (random.nextFloat() >= surfaceChance) {
            var den = colony.getHive().findRestSpot(random);

            if (den != null) {
                return den;
            }
        }

        var mouths = colony.getHive().openMouths();
        var origin = mouths.isEmpty() ? colony.patrolCentre() : mouths.get(random.nextInt(mouths.size()));
        var distance = MIN_SURFACE_DISTANCE + random.nextInt(EXTRA_SURFACE_DISTANCE);
        var angle = random.nextDouble() * Math.PI * 2.0D;
        var x = origin.getX() + (int) (Math.cos(angle) * distance);
        var z = origin.getZ() + (int) (Math.sin(angle) * distance);

        if (!mob.level().isLoaded(new BlockPos(x, origin.getY(), z))) {
            return null;
        }

        return new BlockPos(x, mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }
}
