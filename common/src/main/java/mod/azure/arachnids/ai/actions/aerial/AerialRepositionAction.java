package mod.azure.arachnids.ai.actions.aerial;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.ai.util.AiDebugUtils;
import mod.azure.arachnids.mob.hopperbug.HopperBug;

public final class AerialRepositionAction<E extends HopperBug> implements Action<E> {

    private static final float LEAD_ANGLE = 0.7F;

    private static final double ACCELERATION = 0.075D;

    private final String cooldownKey;

    private final double flightSpeed;

    private final double orbitRadius;

    private final double cruiseAltitude;

    private final int priority;

    private int orbitSign = 1;

    public AerialRepositionAction(
        String cooldownKey,
        double flightSpeed,
        double orbitRadius,
        double cruiseAltitude,
        int priority
    ) {
        this.cooldownKey = cooldownKey;
        this.flightSpeed = flightSpeed;
        this.orbitRadius = orbitRadius;
        this.cruiseAltitude = cruiseAltitude;
        this.priority = priority;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        mob.getNavigation().stop();
        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

        if (target == null) {
            return;
        }

        var offset = mob.position().subtract(target.position());
        var heading = Vec3.directionFromRotation(0.0F, mob.getYRot());
        orbitSign = offset.x * heading.z - offset.z * heading.x > 0.0D ? -1 : 1;
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        if (mob.getHealth() <= 0) {
            mob.setAggressive(false);
            return ActionStatus.INTERRUPTED;
        }

        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

        if (target == null || !target.isAlive()) {
            return ActionStatus.FAILURE;
        }

        if (cooldowns.ready(cooldownKey)) {
            return ActionStatus.SUCCESS;
        }

        var offset = mob.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
        var outward = offset.lengthSqr() < 0.25D
            ? Vec3.directionFromRotation(0.0F, mob.getYRot())
            : offset.normalize();
        var waypoint = target.position()
            .add(outward.yRot(LEAD_ANGLE * orbitSign).scale(orbitRadius))
            .add(0.0D, cruiseAltitude, 0.0D);

        mob.getFlight().cruise(mob, waypoint, flightSpeed, ACCELERATION);
        AiDebugUtils.sendParticlePath(mob, mob.position(), waypoint);
        return ActionStatus.RUNNING;
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {}

    @Override
    public boolean isInterruptible() {
        return true;
    }

    @Override
    public int priority() {
        return priority;
    }
}
