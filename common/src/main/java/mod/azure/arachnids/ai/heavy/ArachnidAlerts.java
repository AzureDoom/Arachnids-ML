package mod.azure.arachnids.ai.heavy;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import mod.azure.arachnids.ai.group.SquadRegistry;
import mod.azure.arachnids.ai.util.TargetingUtils;
import mod.azure.arachnids.util.ModTags;

/**
 * Lets a vulnerable bug pull nearby arachnids onto whoever is attacking it.
 */
public final class ArachnidAlerts {

    private ArachnidAlerts() {}

    public static void requestProtection(Mob protectee, LivingEntity threat, double radius) {
        if (!TargetingUtils.baseValid(protectee).test(threat)) {
            return;
        }

        var registry = SquadRegistry.get();
        registry.prioritizeThreat(protectee, threat);

        var area = protectee.getBoundingBox().inflate(radius);

        for (var ally : protectee.level().getEntitiesOfClass(Mob.class, area, m -> isDefender(protectee, m))) {
            // Squad members follow the squad's primary target; solo bugs use getTarget() as a fallback.
            if (!registry.prioritizeThreat(ally, threat)) {
                var current = ally.getTarget();

                if (current == null || !current.isAlive()) {
                    ally.setTarget(threat);
                }
            }
        }
    }

    private static boolean isDefender(Mob protectee, Mob candidate) {
        return candidate != protectee
            && candidate.isAlive()
            && candidate.getType().is(ModTags.ARACHNIDS)
            && candidate.getType() != protectee.getType();
    }
}
