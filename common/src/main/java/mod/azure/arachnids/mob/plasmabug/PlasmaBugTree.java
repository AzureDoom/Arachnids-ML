package mod.azure.arachnids.mob.plasmabug;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import mod.azure.arachnids.ai.actions.plasma.PlasmaArtilleryAction;
import mod.azure.arachnids.ai.actions.plasma.PlasmaDefensePulseAction;
import mod.azure.arachnids.ai.core.AiKeys;
import mod.azure.arachnids.ai.core.BehaviorNode;
import mod.azure.arachnids.ai.core.BehaviorResult;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.heavy.HeavyMoveAction;
import mod.azure.arachnids.ai.heavy.HeavyWanderAction;
import mod.azure.arachnids.ai.heavy.HoldFacingAction;
import mod.azure.arachnids.ai.util.TargetingUtils;

public final class PlasmaBugTree {

    private static final String ANCHOR = "plasma:anchor";

    private PlasmaBugTree() {}

    public static BehaviorNode<PlasmaBug> create() {
        var pulse = new PlasmaDefensePulseAction(120);
        var artillery = new PlasmaArtilleryAction(100);
        var hold = new HoldFacingAction<PlasmaBug>(() -> PlasmaBug.config().turnSpeed, 20, 15);
        var idle = new HeavyWanderAction<PlasmaBug>(
            () -> PlasmaBug.config().moveSpeed,
            () -> PlasmaBug.config().turnSpeed,
            3.0D,
            0.15F,
            5
        );

        Blackboard[] board = new Blackboard[1];

        var approach = new HeavyMoveAction<PlasmaBug>(
            mob -> leashedGoal(mob, board[0], true),
            () -> 1.0D,
            () -> PlasmaBug.config().moveSpeed,
            () -> PlasmaBug.config().turnSpeed,
            40,
            20
        );

        var retreat = new HeavyMoveAction<PlasmaBug>(
            mob -> leashedGoal(mob, board[0], false),
            () -> 1.0D,
            () -> PlasmaBug.config().moveSpeed,
            () -> PlasmaBug.config().turnSpeed,
            40,
            20
        );

        return (bug, blackboard, cooldowns) -> {
            board[0] = blackboard;
            var config = PlasmaBug.config();
            var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

            if (
                target == null
                    || !target.isAlive()
                    || bug.distanceTo(target) > config.pursuitRange
                    || !TargetingUtils.baseValid(bug).test(target)
            ) {
                blackboard.remove(AiKeys.TARGET);
                blackboard.remove(ANCHOR);
                bug.setTarget(null);
                bug.setAggressive(false);
                return BehaviorResult.run(idle, 5);
            }

            bug.setTarget(target);

            if (!blackboard.has(ANCHOR)) {
                blackboard.set(ANCHOR, bug.position());
            }

            if (
                cooldowns.ready(PlasmaDefensePulseAction.COOLDOWN) && PlasmaDefensePulseAction.shouldPulse(bug, target)
            ) {
                return BehaviorResult.run(pulse, 120);
            }

            if (cooldowns.ready(PlasmaArtilleryAction.COOLDOWN) && PlasmaArtilleryAction.inRange(bug, target)) {
                return BehaviorResult.run(artillery, 100);
            }

            var distance = Math.sqrt(bug.distanceToSqr(target.getX(), bug.getY(), target.getZ()));

            if (distance > config.artilleryMaxRange && leashedGoal(bug, blackboard, true) != null) {
                return BehaviorResult.run(approach, 20);
            }

            if (distance < config.artilleryMinRange && leashedGoal(bug, blackboard, false) != null) {
                return BehaviorResult.run(retreat, 20);
            }

            return BehaviorResult.run(hold, 15);
        };
    }

    private static Vec3 leashedGoal(PlasmaBug bug, Blackboard blackboard, boolean toward) {
        if (blackboard == null) {
            return null;
        }

        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);
        var anchor = blackboard.get(ANCHOR, Vec3.class);

        if (target == null || anchor == null) {
            return null;
        }

        var direction = target.position().subtract(bug.position()).multiply(1, 0, 1);

        if (direction.lengthSqr() < 1.0E-4D) {
            return null;
        }

        direction = direction.normalize().scale(toward ? 4.0D : -4.0D);
        var goal = bug.position().add(direction);
        var fromAnchor = goal.subtract(anchor).multiply(1, 0, 1);
        var leash = PlasmaBug.config().leashRadius;

        if (fromAnchor.length() > leash) {
            goal = anchor.add(fromAnchor.normalize().scale(leash)).add(0, bug.getY() - anchor.y, 0);
        }

        return goal.distanceToSqr(bug.position()) < 2.25D ? null : goal;
    }
}
