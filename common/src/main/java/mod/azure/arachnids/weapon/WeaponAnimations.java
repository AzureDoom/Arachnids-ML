package mod.azure.arachnids.weapon;

import mod.azure.azurelib.common.animation.dispatch.command.AzCommand;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public final class WeaponAnimations {

    public static final String CONTROLLER = "weapon";

    private static final AzCommand DRAW = sequence("draw", "idle", 0F);

    private static final AzCommand IDLE = loop("idle", 4F);

    private static final AzCommand AIM = loop("aim", 3F);

    private static final AzCommand WALK = loop("walk", 4F);

    private static final AzCommand SPRINT = loop("sprint", 5F);

    private static final AzCommand FIRE = sequence("fire", "idle", 0F);

    private static final AzCommand AIM_FIRE = sequence("aim_fire", "aim", 0F);

    private static final AzCommand FLARE_FIRE = sequence("flare_fire", "idle", 0F);

    private static final AzCommand AIM_FLARE_FIRE = sequence("aim_flare_fire", "aim", 0F);

    private static final AzCommand DRY_FIRE = sequence("dry_fire", "idle", 1F);

    private static final AzCommand AIM_DRY_FIRE = sequence("dry_fire", "aim", 1F);

    private static final AzCommand RELOAD = sequence("reload", "idle", 1F);

    private static final AzCommand FLARE_RELOAD = sequence("flare_reload", "idle", 1F);

    private static final AzCommand BASH = sequence("bash", "idle", 1F);

    private static final AzCommand TP_IDLE = loop("tp_idle", 2F);

    private static final AzCommand TP_FIRE = sequence("tp_fire", "tp_idle", 0F);

    private static final AzCommand TP_RELOAD = sequence("tp_reload", "tp_idle", 1F);

    public enum Locomotion {
        IDLE,
        WALK,
        SPRINT
    }

    private WeaponAnimations() {}

    public static void draw(Entity holder, ItemStack stack) {
        DRAW.sendForItemFirstPerson(holder, stack);
        TP_IDLE.sendForItemThirdPerson(holder, stack);
    }

    public static void aim(Entity holder, ItemStack stack, boolean aiming) {
        (aiming ? AIM : IDLE).sendForItemFirstPerson(holder, stack);
    }

    public static void locomotion(Entity holder, ItemStack stack, Locomotion locomotion) {
        var command = switch (locomotion) {
            case IDLE -> IDLE;
            case WALK -> WALK;
            case SPRINT -> SPRINT;
        };
        command.sendForItemFirstPerson(holder, stack);
    }

    public static void fire(Entity holder, ItemStack stack, boolean aiming) {
        (aiming ? AIM_FIRE : FIRE).sendForItemFirstPerson(holder, stack);
        TP_FIRE.sendForItemThirdPerson(holder, stack);
    }

    public static void flareFire(Entity holder, ItemStack stack, boolean aiming) {
        (aiming ? AIM_FLARE_FIRE : FLARE_FIRE).sendForItemFirstPerson(holder, stack);
    }

    public static void dryFire(Entity holder, ItemStack stack, boolean aiming) {
        (aiming ? AIM_DRY_FIRE : DRY_FIRE).sendForItemFirstPerson(holder, stack);
    }

    public static void reload(Entity holder, ItemStack stack) {
        RELOAD.sendForItemFirstPerson(holder, stack);
        TP_RELOAD.sendForItemThirdPerson(holder, stack);
    }

    public static void flareReload(Entity holder, ItemStack stack) {
        FLARE_RELOAD.sendForItemFirstPerson(holder, stack);
    }

    public static void bash(Entity holder, ItemStack stack) {
        BASH.sendForItemFirstPerson(holder, stack);
    }

    private static AzCommand loop(String animation, float transition) {
        return command(AzSequence.builder().loop(animation).build(), transition);
    }

    private static AzCommand sequence(String animation, String loopAfter, float transition) {
        return command(AzSequence.builder().play(animation).loop(loopAfter).build(), transition);
    }

    private static AzCommand command(AzSequence sequence, float transition) {
        return AzCommand.controllerBuilder()
            .cancel(CONTROLLER)
            .setTransitionSpeed(CONTROLLER, transition)
            .playSequence(CONTROLLER, sequence)
            .build();
    }
}
