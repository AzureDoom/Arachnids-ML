package mod.azure.arachnids.ai.actions.plasma;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.ai.heavy.HeavyCombat;
import mod.azure.arachnids.ai.heavy.HeavyMovement;
import mod.azure.arachnids.mob.plasmabug.PlasmaBug;
import mod.azure.arachnids.registry.SoundRegistry;

public final class PlasmaDefensePulseAction implements Action<PlasmaBug> {

    public static final String COOLDOWN = "plasma:pulse";

    private final int priority;

    private int age;

    public PlasmaDefensePulseAction(int priority) {
        this.priority = priority;
    }

    public static boolean shouldPulse(PlasmaBug mob, LivingEntity target) {
        var config = CommonMod.getConfig().plasmaBug;
        return config.defensivePulseEnabled && mob.distanceTo(target) <= config.defensivePulseRange;
    }

    @Override
    public void start(PlasmaBug mob, Blackboard blackboard, Cooldowns cooldowns) {
        age = 0;
        cooldowns.set(COOLDOWN, CommonMod.getConfig().plasmaBug.defensivePulseCooldown);
    }

    @Override
    public ActionStatus tick(PlasmaBug mob, Blackboard blackboard, Cooldowns cooldowns) {
        if (mob.getHealth() <= 0) {
            return ActionStatus.INTERRUPTED;
        }

        HeavyMovement.halt(mob);
        age++;

        if (age == 4) {
            pulse(mob);
        }

        return age >= 12 ? ActionStatus.SUCCESS : ActionStatus.RUNNING;
    }

    private static void pulse(PlasmaBug mob) {
        var config = CommonMod.getConfig().plasmaBug;
        var level = (ServerLevel) mob.level();
        var range = config.defensivePulseRange;
        var centre = mob.position().add(0, 1.0D, 0);

        for (
            var entity : level.getEntitiesOfClass(
                LivingEntity.class,
                mob.getBoundingBox().inflate(range, 2.0D, range),
                e -> HeavyCombat.canHarm(mob, e)
            )
        ) {
            if (entity.distanceTo(mob) > range + mob.getBbWidth() * 0.5D) {
                continue;
            }

            entity.hurt(mob.damageSources().mobAttack(mob), config.defensivePulseDamage);
            HeavyCombat.knockAway(entity, mob.position(), 1.1D, 0.35D);
        }

        var dust = new DustParticleOptions(new Vector3f(0.45F, 0.75F, 1.0F), 2.0F);
        level.sendParticles(dust, centre.x, centre.y, centre.z, 50, range * 0.5D, 0.6D, range * 0.5D, 0.0D);
        level.sendParticles(
            ParticleTypes.ELECTRIC_SPARK,
            centre.x,
            centre.y,
            centre.z,
            40,
            range * 0.5D,
            0.5D,
            range * 0.5D,
            0.3D
        );
        level.playSound(null, mob.blockPosition(), SoundRegistry.PLASMA_ATTACK.get(), SoundSource.HOSTILE, 2.0F, 1.6F);
    }

    @Override
    public void stop(PlasmaBug mob, Blackboard blackboard, ActionStatus reason) {}

    @Override
    public boolean isInterruptible() {
        return false;
    }

    @Override
    public int priority() {
        return priority;
    }
}
