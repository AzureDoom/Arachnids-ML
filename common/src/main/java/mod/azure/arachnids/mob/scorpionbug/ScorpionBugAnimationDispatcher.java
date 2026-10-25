package mod.azure.arachnids.mob.scorpionbug;

import mod.azure.azurelib.common.animation.dispatch.command.AzCommand;
import mod.azure.azurelib.common.animation.play_behavior.AzPlayBehaviors;

import mod.azure.arachnids.util.CommonStrings;

public class ScorpionBugAnimationDispatcher {

    private final AzCommand idleCommand = AzCommand.create(
        CommonStrings.BASE_CONTROLLER,
        CommonStrings.IDLE_ANIMATION_NAME,
        AzPlayBehaviors.LOOP
    );

    private final AzCommand walkCommand = AzCommand.create(
        CommonStrings.BASE_CONTROLLER,
        CommonStrings.WALK_ANIMATION_NAME,
        AzPlayBehaviors.LOOP
    );

    private final AzCommand meleeAttackCommand = AzCommand.create(
        CommonStrings.ATTACK_CONTROLLER,
        CommonStrings.NORMAL_ATTACK_ANIMATION_NAME,
        AzPlayBehaviors.PLAY_ONCE
    );

    private final AzCommand rangedAttackCommand = AzCommand.create(
        CommonStrings.ATTACK_CONTROLLER,
        CommonStrings.RANGED_ATTACK_ANIMATION_NAME,
        AzPlayBehaviors.PLAY_ONCE
    );

    private final AzCommand cancelAttackCommand = AzCommand.controllerBuilder()
        .cancel(CommonStrings.ATTACK_CONTROLLER)
        .build();

    private final AzCommand deathCommand = AzCommand.create(
        CommonStrings.BASE_CONTROLLER,
        CommonStrings.DEATH_ANIMATION_NAME,
        AzPlayBehaviors.HOLD_ON_LAST_FRAME
    );

    private final ScorpionBug scorpionBug;

    public ScorpionBugAnimationDispatcher(ScorpionBug scorpionBug) {
        this.scorpionBug = scorpionBug;
    }

    public void clientIdle() {
        idleCommand.sendForEntity(scorpionBug);
    }

    public void clientWalk() {
        walkCommand.sendForEntity(scorpionBug);
    }

    public void serverMeleeAttack() {
        meleeAttackCommand.sendForEntity(scorpionBug);
    }

    public void serverRangedAttack() {
        if (scorpionBug.isDeadOrDying() || scorpionBug.getHealth() <= 0)
            return;
        rangedAttackCommand.sendForEntity(scorpionBug);
    }

    public void serverCancelAttack() {
        cancelAttackCommand.sendForEntity(scorpionBug);
    }

    public void clientDeath() {
        deathCommand.sendForEntity(scorpionBug);
    }
}
