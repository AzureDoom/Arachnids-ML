package mod.azure.arachnids.mob.tankerbug;

import mod.azure.azurelib.common.animation.dispatch.command.AzCommand;
import mod.azure.azurelib.common.animation.play_behavior.AzPlayBehaviors;

import mod.azure.arachnids.util.CommonStrings;

public class TankerBugAnimationDispatcher {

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

    private final TankerBug tankerBug;

    public TankerBugAnimationDispatcher(TankerBug tankerBug) {
        this.tankerBug = tankerBug;
    }

    public void clientIdle() {
        idleCommand.sendForEntity(tankerBug);
    }

    public void clientWalk() {
        walkCommand.sendForEntity(tankerBug);
    }

    public void serverMeleeAttack() {
        meleeAttackCommand.sendForEntity(tankerBug);
    }

    public void serverRangedAttack() {
        if (tankerBug.isDeadOrDying() || tankerBug.getHealth() <= 0)
            return;
        rangedAttackCommand.sendForEntity(tankerBug);
    }

    public void serverCancelAttack() {
        cancelAttackCommand.sendForEntity(tankerBug);
    }

    public void clientDeath() {
        deathCommand.sendForEntity(tankerBug);
    }
}
