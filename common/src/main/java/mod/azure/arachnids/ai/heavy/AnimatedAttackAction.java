package mod.azure.arachnids.ai.heavy;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.mob.heavy.HeavyArachnid;

/**
 * An attack that first turns to face its target, then plays one attack animation and runs its effects on the
 * animation's own tick timeline.
 * <ol>
 * <li><b>Aiming</b>: turns at the bug's turn rate until within {@link #aimTolerance()} degrees. Interruptible, so a
 * higher priority action can still take over. Gives up after {@link #maxAimTicks()} (short retry cooldown).</li>
 * <li><b>Playing</b>: sends the animation once, then calls {@link #onAnimationTick} with the tick since the animation
 * started (tick 1 = first server tick after the command). Not interruptible; it always runs to the end of the clip,
 * even if the target dies, so the animation and the AI never disagree about what the bug is doing.</li>
 * </ol>
 * Once the clip has started, its cooldown and the shared lockout are applied in stop(), whatever ended the action.
 */
public abstract class AnimatedAttackAction<E extends HeavyArachnid> implements Action<E> {

    public static final String SHARED_LOCKOUT = "heavy:attack_lockout";

    private static final int AIM_FAIL_COOLDOWN = 20;

    protected final String cooldownKey;

    private final IntSupplier cooldownTicks;

    private final IntSupplier sharedLockoutTicks;

    private final DoubleSupplier turnSpeed;

    private final int animationTicks;

    private final int priority;

    private boolean playing;

    private int aimTicks;

    private int age;

    @Nullable
    protected LivingEntity lockedTarget;

    /** The runtime's cooldown map, captured in start() because stop() doesn't receive it. */
    @Nullable
    private Cooldowns cooldowns;

    protected AnimatedAttackAction(
        String cooldownKey,
        IntSupplier cooldownTicks,
        IntSupplier sharedLockoutTicks,
        DoubleSupplier turnSpeed,
        int animationTicks,
        int priority
    ) {
        this.cooldownKey = cooldownKey;
        this.cooldownTicks = cooldownTicks;
        this.sharedLockoutTicks = sharedLockoutTicks;
        this.turnSpeed = turnSpeed;
        this.animationTicks = animationTicks;
        this.priority = priority;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Hooks
    // ------------------------------------------------------------------------------------------------------------

    /** Degrees off-facing at which the attack may begin. */
    protected float aimTolerance() {
        return 12F;
    }

    protected int maxAimTicks() {
        return 60;
    }

    /** Last check before the animation starts (range, line of sight, clear trajectory...). */
    protected boolean canBegin(E mob, LivingEntity target) {
        return true;
    }

    /** Send the animation command and play start sounds. */
    protected abstract void begin(E mob, LivingEntity target);

    /**
     * @param target may be null or dead; the clip still plays out
     * @return RUNNING to continue, anything else ends the attack early
     */
    protected abstract ActionStatus onAnimationTick(
        E mob,
        @Nullable LivingEntity target,
        int tick,
        Blackboard blackboard
    );

    protected void onEnd(E mob, boolean started) {}

    /** Whether the bug keeps turning to track the target while the clip plays. */
    protected float trackingTurnSpeed(E mob, int tick) {
        return 0F;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Action
    // ------------------------------------------------------------------------------------------------------------

    public boolean isPlaying() {
        return playing;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        playing = false;
        aimTicks = 0;
        age = 0;
        this.cooldowns = cooldowns;
        lockedTarget = blackboard.get(AiKeys.TARGET, LivingEntity.class);
        mob.setAggressive(true);
        mob.setAimTarget(lockedTarget);
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        if (mob.getHealth() <= 0) {
            return ActionStatus.INTERRUPTED;
        }

        var current = blackboard.get(AiKeys.TARGET, LivingEntity.class);

        if (current != null && current.isAlive()) {
            lockedTarget = current;
        }

        HeavyMovement.halt(mob);

        if (!playing) {
            if (lockedTarget == null || !lockedTarget.isAlive()) {
                return ActionStatus.FAILURE;
            }

            var remaining = HeavyMovement.turnToward(mob, lockedTarget, (float) turnSpeed.getAsDouble());

            if (remaining > aimTolerance()) {
                if (++aimTicks > maxAimTicks()) {
                    cooldowns.set(cooldownKey, AIM_FAIL_COOLDOWN);
                    return ActionStatus.FAILURE;
                }

                return ActionStatus.RUNNING;
            }

            if (!canBegin(mob, lockedTarget)) {
                cooldowns.set(cooldownKey, AIM_FAIL_COOLDOWN);
                return ActionStatus.FAILURE;
            }

            playing = true;
            age = 0;
            begin(mob, lockedTarget);
            return ActionStatus.RUNNING;
        }

        age++;
        var target = lockedTarget != null && lockedTarget.isAlive() ? lockedTarget : null;
        var tracking = trackingTurnSpeed(mob, age);

        if (target != null && tracking > 0) {
            HeavyMovement.turnToward(mob, target, tracking);
        }

        var status = onAnimationTick(mob, target, age, blackboard);

        if (status != ActionStatus.RUNNING) {
            return status;
        }

        return age >= animationTicks ? ActionStatus.SUCCESS : ActionStatus.RUNNING;
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {
        if (playing && cooldowns != null) {
            cooldowns.set(cooldownKey, cooldownTicks.getAsInt());
            var lockout = sharedLockoutTicks.getAsInt();

            if (lockout > 0) {
                cooldowns.set(SHARED_LOCKOUT, lockout);
            }
        }

        onEnd(mob, playing);
        mob.setAimTarget(null);
        playing = false;
        lockedTarget = null;
    }

    @Override
    public boolean isInterruptible() {
        return !playing;
    }

    @Override
    public int priority() {
        return priority;
    }
}
