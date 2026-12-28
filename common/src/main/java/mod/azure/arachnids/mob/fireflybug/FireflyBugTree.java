package mod.azure.arachnids.mob.fireflybug;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import mod.azure.arachnids.ai.actions.ExplosiveFleeAction;
import mod.azure.arachnids.ai.actions.aerial.AerialRepositionAction;
import mod.azure.arachnids.ai.actions.aerial.AerialStrafeAction;
import mod.azure.arachnids.ai.actions.aerial.AerialWanderAction;
import mod.azure.arachnids.ai.actions.aerial.FlyToTargetAction;
import mod.azure.arachnids.ai.actions.colony.ColonyReturnAction;
import mod.azure.arachnids.ai.core.AiKeys;
import mod.azure.arachnids.ai.core.BehaviorNode;
import mod.azure.arachnids.ai.core.BehaviorResult;
import mod.azure.arachnids.colony.ColonyManager;
import mod.azure.arachnids.mob.hopperbug.HopperBug;

public class FireflyBugTree {

    private static final double STRAFE_RANGE = 34.0D;

    private static final double RETURN_DISTANCE_SQR = 28.0D * 28.0D;

    public static BehaviorNode<HopperBug> create() {
        var fleeExplosive = new ExplosiveFleeAction<HopperBug>(
            0.55D,
            10,
            20,
            120
        );

        var strafe = new AerialStrafeAction<HopperBug>(100);

        var reposition = new AerialRepositionAction<HopperBug>(
            AerialStrafeAction.COOLDOWN,
            0.62D,
            20.0D,
            10.0D,
            70
        );

        var flyToTarget = new FlyToTargetAction<HopperBug>(
            30.0D,
            0.72D,
            9.0D,
            60
        );

        var aerialWander = new AerialWanderAction<HopperBug>(
            0.42D,
            20,
            6,
            16,
            80,
            160,
            10
        );

        var returnToColony = new ColonyReturnAction<HopperBug>(15);

        return (firefly, blackboard, cooldowns) -> {
            if (fleeExplosive.hasNearbyExplosive(firefly)) {
                return BehaviorResult.run(fleeExplosive, 120);
            }

            var colony = ColonyManager.get().colonyOf(firefly);
            var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

            if (target != null && target.isAlive()) {
                if (cooldowns.isOnCooldown(AerialStrafeAction.COOLDOWN)) {
                    return BehaviorResult.run(reposition, 70);
                }

                return target.position().subtract(firefly.position()).horizontalDistance() <= STRAFE_RANGE
                    ? BehaviorResult.run(strafe, 100)
                    : BehaviorResult.run(flyToTarget, 60);
            }

            if (colony == null) {
                aerialWander.setHome(null, 20.0D);
                return BehaviorResult.run(aerialWander, 10);
            }

            var centre = colony.getBounds().centre();
            var home = Vec3.atBottomCenterOf(centre);
            aerialWander.setHome(home, 18.0D);

            if (firefly.position().subtract(home).horizontalDistanceSqr() > RETURN_DISTANCE_SQR) {
                returnToColony.setCentre(centre);
                return BehaviorResult.run(returnToColony, 15);
            }

            return BehaviorResult.run(aerialWander, 10);
        };
    }

    private FireflyBugTree() {}
}
