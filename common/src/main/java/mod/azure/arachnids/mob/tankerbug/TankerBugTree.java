package mod.azure.arachnids.mob.tankerbug;

import net.minecraft.world.entity.LivingEntity;

import mod.azure.arachnids.ai.actions.tanker.TankerBurrowAction;
import mod.azure.arachnids.ai.actions.tanker.TankerFlameAttackAction;
import mod.azure.arachnids.ai.actions.tanker.TankerStompAction;
import mod.azure.arachnids.ai.core.AiKeys;
import mod.azure.arachnids.ai.core.BehaviorNode;
import mod.azure.arachnids.ai.core.BehaviorResult;
import mod.azure.arachnids.ai.heavy.AnimatedAttackAction;
import mod.azure.arachnids.ai.heavy.HeavyMoveAction;
import mod.azure.arachnids.ai.heavy.HeavyWanderAction;
import mod.azure.arachnids.ai.heavy.HoldFacingAction;
import mod.azure.arachnids.ai.util.TargetingUtils;

public final class TankerBugTree {

    private TankerBugTree() {}

    public static BehaviorNode<TankerBug> create() {
        var stomp = new TankerStompAction(110);
        var flame = new TankerFlameAttackAction(100);
        var wander = new HeavyWanderAction<TankerBug>(
            () -> TankerBug.config().moveSpeed,
            () -> TankerBug.config().turnSpeed,
            6.0D,
            0.35F,
            5
        );

        var burrow = new TankerBurrowAction(6);

        var hold = new HoldFacingAction<TankerBug>(() -> TankerBug.config().turnSpeed, 10, 15);

        @SuppressWarnings("unchecked")
        HeavyMoveAction<TankerBug>[] advance = new HeavyMoveAction[1];

        return (bug, blackboard, cooldowns) -> {
            if (advance[0] == null) {
                advance[0] = new HeavyMoveAction<>(
                    HeavyMoveAction.targetGoal(blackboard),
                    () -> 6.0D,
                    () -> TankerBug.config().moveSpeed,
                    () -> TankerBug.config().turnSpeed,
                    30,
                    20
                );
            }

            var config = TankerBug.config();
            var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

            if (
                target == null
                    || !target.isAlive()
                    || bug.distanceTo(target) > config.pursuitRange
                    || !TargetingUtils.baseValid(bug).test(target)
            ) {
                blackboard.remove(AiKeys.TARGET);
                bug.setTarget(null);
                bug.setAggressive(false);
                return bug.wantsToBurrow() ? BehaviorResult.run(burrow, 6) : BehaviorResult.run(wander, 5);
            }

            bug.setTarget(target);
            var unlocked = cooldowns.ready(AnimatedAttackAction.SHARED_LOCKOUT);

            if (unlocked && cooldowns.ready(TankerStompAction.COOLDOWN) && TankerStompAction.inRange(bug, target)) {
                return BehaviorResult.run(stomp, 110);
            }

            if (
                unlocked && cooldowns.ready(TankerFlameAttackAction.COOLDOWN) && TankerFlameAttackAction.inRange(
                    bug,
                    target
                )
            ) {
                return BehaviorResult.run(flame, 100);
            }

            if (TankerStompAction.inRange(bug, target)) {
                return BehaviorResult.run(hold, 15);
            }

            return BehaviorResult.run(advance[0], 20);
        };
    }
}
