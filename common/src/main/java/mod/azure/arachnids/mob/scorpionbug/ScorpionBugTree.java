package mod.azure.arachnids.mob.scorpionbug;

import net.minecraft.world.entity.LivingEntity;

import mod.azure.arachnids.ai.actions.scorpion.ScorpionPincerAction;
import mod.azure.arachnids.ai.actions.scorpion.ScorpionPlasmaShotAction;
import mod.azure.arachnids.ai.core.AiKeys;
import mod.azure.arachnids.ai.core.BehaviorNode;
import mod.azure.arachnids.ai.core.BehaviorResult;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.heavy.AnimatedAttackAction;
import mod.azure.arachnids.ai.heavy.HeavyMoveAction;
import mod.azure.arachnids.ai.heavy.HeavyWanderAction;
import mod.azure.arachnids.ai.heavy.HoldFacingAction;
import mod.azure.arachnids.ai.util.TargetingUtils;

public final class ScorpionBugTree {

    private ScorpionBugTree() {}

    public static BehaviorNode<ScorpionBug> create() {
        var pincer = new ScorpionPincerAction(110);
        var plasma = new ScorpionPlasmaShotAction(100);
        var hold = new HoldFacingAction<ScorpionBug>(() -> ScorpionBug.config().turnSpeed, 10, 15);
        var wander = new HeavyWanderAction<ScorpionBug>(
            () -> ScorpionBug.config().moveSpeed,
            () -> ScorpionBug.config().turnSpeed,
            8.0D,
            0.5F,
            5
        );

        Blackboard[] board = new Blackboard[1];

        var advance = new HeavyMoveAction<ScorpionBug>(
            mob -> {
                var target = board[0] == null ? null : board[0].get(AiKeys.TARGET, LivingEntity.class);
                return target == null || !target.isAlive() ? null : target.position();
            },
            () -> ScorpionBug.config().pincerEngageRange * 0.8D,
            () -> ScorpionBug.config().moveSpeed,
            () -> ScorpionBug.config().turnSpeed,
            25,
            20
        );

        return (bug, blackboard, cooldowns) -> {
            board[0] = blackboard;
            var config = ScorpionBug.config();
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
                bug.setAimTarget(null);
                return BehaviorResult.run(wander, 5);
            }

            bug.setTarget(target);
            bug.setAimTarget(target);
            var unlocked = cooldowns.ready(AnimatedAttackAction.SHARED_LOCKOUT);
            var close = ScorpionPincerAction.inRange(bug, target);

            if (close) {
                if (unlocked && cooldowns.ready(ScorpionPincerAction.COOLDOWN)) {
                    return BehaviorResult.run(pincer, 110);
                }

                return BehaviorResult.run(hold, 15);
            }

            if (
                unlocked && cooldowns.ready(ScorpionPlasmaShotAction.COOLDOWN) && ScorpionPlasmaShotAction.inRange(
                    bug,
                    target
                )
            ) {
                return BehaviorResult.run(plasma, 100);
            }

            return BehaviorResult.run(advance, 20);
        };
    }
}
