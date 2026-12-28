package mod.azure.arachnids.ai.actions.tanker;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.ai.core.Action;
import mod.azure.arachnids.ai.core.ActionStatus;
import mod.azure.arachnids.ai.core.AiKeys;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.core.Cooldowns;
import mod.azure.arachnids.ai.heavy.HeavyMovement;
import mod.azure.arachnids.mob.tankerbug.TankerBug;
import mod.azure.arachnids.mob.tankerbug.TankerGround;

public final class TankerBurrowAction implements Action<TankerBug> {

    private static final int MAX_WALK_TICKS = 300;

    private static final int STUCK_TICKS = 40;

    private static final double ARRIVAL_RANGE_SQR = 2.25D;

    private final int priority;

    private final int[] steerBias = { 0 };

    private @Nullable BlockPos spot;

    private Vec3 anchor = Vec3.ZERO;

    private int walkTicks;

    private int stillTicks;

    public TankerBurrowAction(int priority) {
        this.priority = priority;
    }

    @Override
    public void start(TankerBug mob, Blackboard blackboard, Cooldowns cooldowns) {
        walkTicks = 0;
        stillTicks = 0;
        anchor = mob.position();
        spot = TankerGround.canBurrowAt(mob, mob.blockPosition()) ? null : TankerGround.findSpot(mob);
        mob.setAggressive(false);
    }

    @Override
    public ActionStatus tick(TankerBug mob, Blackboard blackboard, Cooldowns cooldowns) {
        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

        if (mob.getHealth() <= 0 || target != null && target.isAlive()) {
            return ActionStatus.INTERRUPTED;
        }

        if (spot == null || hasArrived(mob) || ++walkTicks > MAX_WALK_TICKS || isStuck(mob)) {
            HeavyMovement.halt(mob);

            if (!mob.onGround()) {
                return ActionStatus.RUNNING;
            }

            return mob.startSinking() ? ActionStatus.SUCCESS : ActionStatus.FAILURE;
        }

        HeavyMovement.steer(
            mob,
            Vec3.atBottomCenterOf(spot).subtract(mob.position()),
            TankerBug.config().moveSpeed,
            TankerBug.config().turnSpeed,
            steerBias
        );
        return ActionStatus.RUNNING;
    }

    private boolean hasArrived(TankerBug mob) {
        var x = spot.getX() + 0.5D - mob.getX();
        var z = spot.getZ() + 0.5D - mob.getZ();
        return x * x + z * z <= ARRIVAL_RANGE_SQR;
    }

    private boolean isStuck(TankerBug mob) {
        if (mob.position().distanceToSqr(anchor) > 1.0D) {
            anchor = mob.position();
            stillTicks = 0;
            return false;
        }

        return ++stillTicks > STUCK_TICKS;
    }

    @Override
    public void stop(TankerBug mob, Blackboard blackboard, ActionStatus reason) {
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
