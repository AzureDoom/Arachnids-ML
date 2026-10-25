package mod.azure.arachnids.ai.heavy;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.DoubleSupplier;

import mod.azure.arachnids.ai.core.*;

/**
 * Idles in place, occasionally turning slowly to a new heading, and sometimes ambles a few blocks. Ends immediately
 * when a target appears. Unlike IdleAction it never snaps the body yaw.
 */
public final class HeavyWanderAction<E extends Mob> implements Action<E> {

    private final DoubleSupplier speed;

    private final DoubleSupplier turnSpeed;

    private final double radius;

    private final float wanderChance;

    private final int priority;

    private final int[] steerBias = { 0 };

    private int age;

    private int duration;

    private float wantedYaw;

    @Nullable
    private Vec3 destination;

    /** Optional anchor the bug stays near (e.g. a plasma bug's firing position). */
    @Nullable
    private Vec3 anchor;

    public HeavyWanderAction(
        DoubleSupplier speed,
        DoubleSupplier turnSpeed,
        double radius,
        float wanderChance,
        int priority
    ) {
        this.speed = speed;
        this.turnSpeed = turnSpeed;
        this.radius = radius;
        this.wanderChance = wanderChance;
        this.priority = priority;
    }

    public void setAnchor(@Nullable Vec3 anchor) {
        this.anchor = anchor;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        mob.setAggressive(false);
        age = 0;
        duration = 60 + mob.getRandom().nextInt(120);
        wantedYaw = mob.getYRot();
        destination = null;

        if (radius > 0 && mob.getRandom().nextFloat() < wanderChance) {
            var centre = anchor != null ? anchor : mob.position();
            var angle = mob.getRandom().nextDouble() * Math.PI * 2;
            var distance = radius * (0.4D + mob.getRandom().nextDouble() * 0.6D);
            destination = centre.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        }
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        if (mob.getHealth() <= 0) {
            return ActionStatus.INTERRUPTED;
        }

        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);

        if (target != null && target.isAlive()) {
            return ActionStatus.INTERRUPTED;
        }

        age++;
        var turn = (float) turnSpeed.getAsDouble();

        if (destination != null) {
            var toDestination = destination.subtract(mob.position());

            if (toDestination.horizontalDistanceSqr() < 1.5D || age > duration * 2) {
                destination = null;
                HeavyMovement.halt(mob);
            } else {
                HeavyMovement.steer(mob, toDestination, speed.getAsDouble() * 0.6D, turn, steerBias);
            }

            return ActionStatus.RUNNING;
        }

        HeavyMovement.halt(mob);

        if (age % 50 == 0 && mob.getRandom().nextFloat() < 0.4F) {
            wantedYaw = mob.getYRot() + (mob.getRandom().nextFloat() - 0.5F) * 120F;
        }

        var yaw = net.minecraft.util.Mth.approachDegrees(mob.getYRot(), wantedYaw, turn * 0.5F);
        HeavyMovement.setYaw(mob, yaw);

        return age >= duration ? ActionStatus.SUCCESS : ActionStatus.RUNNING;
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {
        HeavyMovement.halt(mob);
    }

    @Override
    public boolean isInterruptible() {
        return true;
    }

    @Override
    public int priority() {
        return priority;
    }
}
