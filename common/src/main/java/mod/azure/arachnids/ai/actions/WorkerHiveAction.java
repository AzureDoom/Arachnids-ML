package mod.azure.arachnids.ai.actions;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.colony.ColonyManager;
import mod.azure.arachnids.colony.hive.HiveBuilder;
import mod.azure.arachnids.colony.hive.HiveTravel;
import mod.azure.arachnids.mob.worker.WorkerBug;

public class WorkerHiveAction<E extends WorkerBug> implements Action<E> {

    private static final double MOVE_SPEED = 0.46D;

    private static final double REACH = 6.0D;

    private static final double STRETCHED_REACH = 10.5D;

    private static final double STAND_RANGE = 2.5D;

    private static final int SWING_TICKS = 22;

    private static final int STRIKE_TICK = 12;

    private static final float TURN_SPEED = 20.0F;

    private final int priority;

    private final HiveTravel travel = new HiveTravel();

    private @Nullable HiveBuilder builder;

    private @Nullable BlockPos target;

    private boolean settled;

    private int swingTicks;

    public WorkerHiveAction(int priority) {
        this.priority = priority;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        builder = null;
        target = null;
        settled = false;
        swingTicks = 0;
        travel.reset();
        mob.setAggressive(false);
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        var colony = ColonyManager.get().colonyOf(mob);

        if (
            mob.getHealth() <= 0 || colony == null || colony.isDisbanded()
                || !(mob.level() instanceof ServerLevel level)
        ) {
            return ActionStatus.FAILURE;
        }

        var hive = colony.getHive();

        if (swingTicks > STRIKE_TICK) {
            if (++swingTicks > SWING_TICKS) {
                swingTicks = 0;
            }

            return ActionStatus.RUNNING;
        }

        if (target == null || builder == null) {
            if (!hive.hasWork(level, mob.getUUID())) {
                return ActionStatus.SUCCESS;
            }

            builder = hive.claimBuilder(mob.getUUID(), mob.blockPosition());

            if (builder == null) {
                return ActionStatus.SUCCESS;
            }

            target = builder.findTarget(level, hive, mob.getUUID(), mob.blockPosition());
            settled = false;

            if (target == null) {
                hive.finish(builder);
                builder = null;
                return ActionStatus.RUNNING;
            }
        }

        var distance = Math.sqrt(target.distToCenterSqr(mob.getBoundingBox().getCenter()));

        if (swingTicks == 0 && !settled && distance > REACH) {
            switch (travel.moveTo(mob, hive, builder.standFor(target), STAND_RANGE, MOVE_SPEED)) {
                case ARRIVED -> settled = true;
                case STUCK -> {
                    if (distance <= STRETCHED_REACH) {
                        settled = true;
                    } else {
                        abandonTarget(mob);
                    }
                }
                default -> {}
            }

            return ActionStatus.RUNNING;
        }

        if (swingTicks == 0 && settled && distance > STRETCHED_REACH) {
            abandonTarget(mob);
            return ActionStatus.RUNNING;
        }

        mob.getNavigation().stop();
        face(mob, target);

        if (swingTicks++ == 0) {
            mob.animationDispatcher.serverLightAttack();
        }

        if (swingTicks < STRIKE_TICK) {
            return ActionStatus.RUNNING;
        }

        swingTicks = STRIKE_TICK + 1;

        if (
            builder.work(
                level,
                colony.getBlockStore(),
                mob.getUUID(),
                target,
                CommonMod.getConfig().colonyConfigs.hiveBlocksPerSwing
            ) == 0
        ) {
            builder.giveUpOn(target);
        }

        builder.release(mob.getUUID());
        target = null;
        return ActionStatus.RUNNING;
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {
        if (builder != null) {
            builder.release(mob.getUUID());
        }

        builder = null;
        target = null;
        swingTicks = 0;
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

    private void abandonTarget(E mob) {
        if (builder != null && target != null) {
            builder.giveUpOn(target);
            builder.release(mob.getUUID());
        }

        target = null;
        settled = false;
    }

    private void face(E mob, BlockPos pos) {
        mob.getLookControl().setLookAt(Vec3.atCenterOf(pos));

        var x = pos.getX() + 0.5D - mob.getX();
        var z = pos.getZ() + 0.5D - mob.getZ();

        if (x * x + z * z < 1.0D) {
            return;
        }

        var wanted = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
        var yaw = Mth.approachDegrees(mob.getYRot(), wanted, TURN_SPEED);
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
    }
}
