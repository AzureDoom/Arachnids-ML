package mod.azure.arachnids.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.services.ArachnidsServices;

public class SoundRegistry {

    public static Supplier<SoundEvent> CHARIOT_DEATH = registerSound("arachnids.chariot_death");

    public static Supplier<SoundEvent> CHARIOT_HURT = registerSound("arachnids.chariot_hurt");

    public static Supplier<SoundEvent> CHARIOT_IDLE = registerSound("arachnids.chariot_idle");

    public static Supplier<SoundEvent> CHARIOT_MOVING = registerSound("arachnids.chariot_moving");

    public static Supplier<SoundEvent> BRAINBUG_DEATH = registerSound("arachnids.brainbug_death");

    public static Supplier<SoundEvent> BRAINBUG_HURT = registerSound("arachnids.brainbug_hurt");

    public static Supplier<SoundEvent> BRAINBUG_IDLE = registerSound("arachnids.brainbug_idle");

    public static Supplier<SoundEvent> HOPPER_DEATH = registerSound("arachnids.hopper_death");

    public static Supplier<SoundEvent> HOPPER_HURT = registerSound("arachnids.hopper_hurt");

    public static Supplier<SoundEvent> HOPPER_IDLE = registerSound("arachnids.hopper_idle");

    public static Supplier<SoundEvent> HOPPER_MOVING = registerSound("arachnids.hopper_moving");

    public static Supplier<SoundEvent> WARRIOR_ATTACK = registerSound("arachnids.warrior_attack");

    public static Supplier<SoundEvent> WARRIOR_DEATH = registerSound("arachnids.warrior_death");

    public static Supplier<SoundEvent> WARRIOR_HURT = registerSound("arachnids.warrior_hurt");

    public static Supplier<SoundEvent> WARRIOR_IDLE = registerSound("arachnids.warrior_idle");

    public static Supplier<SoundEvent> WARRIOR_MOVING = registerSound("arachnids.warrior_moving");

    public static Supplier<SoundEvent> WORKER_ATTACK = registerSound("arachnids.worker_attack");

    public static Supplier<SoundEvent> WORKER_DEATH = registerSound("arachnids.worker_death");

    public static Supplier<SoundEvent> WORKER_HURT = registerSound("arachnids.worker_hurt");

    public static Supplier<SoundEvent> WORKER_IDLE = registerSound("arachnids.worker_idle");

    public static Supplier<SoundEvent> PLASMA_DEATH = registerSound("arachnids.plasma_death");

    public static Supplier<SoundEvent> PLASMA_HURT = registerSound("arachnids.plasma_hurt");

    public static Supplier<SoundEvent> PLASMA_IDLE = registerSound("arachnids.plasma_idle");

    public static Supplier<SoundEvent> PLASMA_RANGE = registerSound("arachnids.plasma_range");

    public static Supplier<SoundEvent> SCORPION_HURT = registerSound("arachnids.scorpion_hurt");

    public static Supplier<SoundEvent> SCORPION_DEATH = registerSound("arachnids.scorpion_death");

    public static Supplier<SoundEvent> SCORPION_IDLE = registerSound("arachnids.scorpion_idle");

    public static Supplier<SoundEvent> SCORPION_MELEE = registerSound("arachnids.scorpion_melee");

    public static Supplier<SoundEvent> SCORPION_RANGED = registerSound("arachnids.scorpion_ranged");

    public static Supplier<SoundEvent> TANKER_DEATH = registerSound("arachnids.tanker_death");

    public static Supplier<SoundEvent> TANKER_HURT = registerSound("arachnids.tanker_hurt");

    public static Supplier<SoundEvent> TANKER_IDLE = registerSound("arachnids.tanker_idle");

    public static Supplier<SoundEvent> TANKER_RANGED = registerSound("arachnids.tanker_ranged");

    public static Supplier<SoundEvent> TANKER_STOMP = registerSound("arachnids.tanker_stomp");

    public static Supplier<SoundEvent> TANKER_ATTACK = registerSound("arachnids.tanker_attack");

    public static Supplier<SoundEvent> TANKER_POWERUP = registerSound("arachnids.tanker_powerup");

    public static Supplier<SoundEvent> TANKER_MOVING = registerSound("arachnids.tanker_moving");

    public static Supplier<SoundEvent> PLASMA_ATTACK = registerSound("arachnids.plasma_attack");

    public static Supplier<SoundEvent> PLASMA_MOVING = registerSound("arachnids.plasma_moving");

    public static Supplier<SoundEvent> SCORPION_POWERUP = registerSound("arachnids.scorpion_powerup");

    public static Supplier<SoundEvent> SCORPION_MOVING = registerSound("arachnids.scorpion_moving");

    public static Supplier<SoundEvent> MORITA_MK1_FIRE = registerSound("arachnids.morita_mk1_fire");

    public static Supplier<SoundEvent> MORITA_MK2_FIRE = registerSound("arachnids.morita_mk2_fire");

    public static Supplier<SoundEvent> CLIP_RELOAD = registerSound("arachnids.clip_reload");

    public static Supplier<SoundEvent> FLARE_FIRE = registerSound("arachnids.flare_fire");

    public static Supplier<SoundEvent> M55_FIRE = registerSound("arachnids.m55_fire");

    public static Supplier<SoundEvent> M55_RELOAD = registerSound("arachnids.m55_reload");

    static Supplier<SoundEvent> registerSound(String soundName) {
        return ArachnidsServices.COMMON_REGISTRY.register(
            BuiltInRegistries.SOUND_EVENT,
            soundName,
            () -> SoundEvent.createVariableRangeEvent(CommonMod.modResource(soundName))
        );
    }

    public static void initialize() {}
}
