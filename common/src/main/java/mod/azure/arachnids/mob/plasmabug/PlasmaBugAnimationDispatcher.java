package mod.azure.arachnids.mob.plasmabug;

import mod.azure.azurelib.common.animation.dispatch.command.AzCommand;
import mod.azure.azurelib.common.animation.play_behavior.AzPlayBehaviors;

import mod.azure.arachnids.util.CommonStrings;

public class PlasmaBugAnimationDispatcher {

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

    private final PlasmaBug plasmaBug;

    public PlasmaBugAnimationDispatcher(PlasmaBug plasmaBug) {
        this.plasmaBug = plasmaBug;
    }

    public void clientIdle() {
        idleCommand.sendForEntity(plasmaBug);
    }

    public void clientWalk() {
        walkCommand.sendForEntity(plasmaBug);
    }

    public void serverRangedAttack() {
        if (plasmaBug.isDeadOrDying() || plasmaBug.getHealth() <= 0)
            return;
        rangedAttackCommand.sendForEntity(plasmaBug);
    }

    public void serverCancelAttack() {
        cancelAttackCommand.sendForEntity(plasmaBug);
    }

    public void clientDeath() {
        deathCommand.sendForEntity(plasmaBug);
    }
}
