package mod.azure.arachnids.mob.plasmawarrior;

import net.minecraft.world.entity.LivingEntity;

import mod.azure.arachnids.ai.actions.plasma.PlasmaSpitAction;
import mod.azure.arachnids.ai.core.AiKeys;
import mod.azure.arachnids.ai.core.BehaviorNode;
import mod.azure.arachnids.ai.core.BehaviorResult;
import mod.azure.arachnids.mob.warriorbug.WarriorBug;
import mod.azure.arachnids.mob.warriorbug.WarriorBugTree;

public class PlasmaWarriorBugTree {

    private static final int SPIT_PRIORITY = 95;

    public static BehaviorNode<WarriorBug> create() {
        var melee = WarriorBugTree.create();
        var spit = new PlasmaSpitAction<WarriorBug>(SPIT_PRIORITY);

        return (bug, blackboard, cooldowns) -> {
            var result = melee.tick(bug, blackboard, cooldowns);

            if (result.priority() > SPIT_PRIORITY || !cooldowns.ready(PlasmaSpitAction.COOLDOWN)) {
                return result;
            }

            var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

            if (target == null || !target.isAlive()) {
                target = bug.getTarget();
            }

            if (target == null || !target.isAlive() || !PlasmaSpitAction.canSpit(bug, target)) {
                return result;
            }

            blackboard.set(AiKeys.TARGET, target);
            return BehaviorResult.run(spit, SPIT_PRIORITY);
        };
    }

    private PlasmaWarriorBugTree() {}
}
