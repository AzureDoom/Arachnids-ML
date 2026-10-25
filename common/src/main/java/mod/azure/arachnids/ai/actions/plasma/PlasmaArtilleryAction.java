package mod.azure.arachnids.ai.actions.plasma;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.ActionStatus;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.heavy.AnimatedAttackAction;
import mod.azure.arachnids.ai.heavy.Ballistics;
import mod.azure.arachnids.ai.heavy.HeavyCombat;
import mod.azure.arachnids.ai.heavy.TargetMotion;
import mod.azure.arachnids.config.ArachnidsConfig;
import mod.azure.arachnids.entity.projectile.PlasmaArtilleryShell;
import mod.azure.arachnids.mob.plasmabug.PlasmaBug;
import mod.azure.arachnids.registry.EntityRegistry;
import mod.azure.arachnids.registry.SoundRegistry;

public final class PlasmaArtilleryAction extends AnimatedAttackAction<PlasmaBug> {

    public static final String COOLDOWN = "plasma:artillery";

    private final TargetMotion motion = new TargetMotion();

    public PlasmaArtilleryAction(int priority) {
        super(COOLDOWN, () -> config().artilleryCooldown, () -> 0, () -> config().turnSpeed, 40, priority);
    }

    private static ArachnidsConfig.PlasmaConfigs config() {
        return CommonMod.getConfig().plasmaBug;
    }

    public static boolean inRange(PlasmaBug mob, LivingEntity target) {
        var distance = Math.sqrt(mob.distanceToSqr(target.getX(), mob.getY(), target.getZ()));
        return distance >= config().artilleryMinRange && distance <= config().artilleryMaxRange;
    }

    @Override
    protected float aimTolerance() {
        return 25F;
    }

    @Override
    protected int maxAimTicks() {
        return 120;
    }

    @Override
    protected boolean canBegin(PlasmaBug mob, LivingEntity target) {
        motion.reset();
        motion.sample(target);
        return inRange(mob, target) && solveClear(mob, target) != null;
    }

    @Override
    protected void begin(PlasmaBug mob, LivingEntity target) {
        mob.startCharging();
        mob.setAttackGlow(true);
        mob.animationDispatcher.serverRangedAttack();
        mob.level()
            .playSound(null, mob.blockPosition(), SoundRegistry.PLASMA_ATTACK.get(), SoundSource.HOSTILE, 3.0F, 1.0F);
    }

    @Override
    protected ActionStatus onAnimationTick(
        PlasmaBug mob,
        @Nullable LivingEntity target,
        int tick,
        Blackboard blackboard
    ) {
        if (tick > 28) {
            return ActionStatus.RUNNING;
        }

        motion.sample(target);

        if (mob.consumeChargeInterrupt()) {
            mob.stopCharging();
            mob.animationDispatcher.serverCancelAttack();
            mob.level()
                .playSound(null, mob.blockPosition(), SoundRegistry.PLASMA_HURT.get(), SoundSource.HOSTILE, 3.0F, 0.6F);
            return ActionStatus.FAILURE;
        }

        if (tick < 28) {
            return ActionStatus.RUNNING;
        }

        mob.stopCharging();

        if (target == null) {
            return ActionStatus.RUNNING;
        }

        var solution = solveClear(mob, target);

        if (solution == null) {
            return ActionStatus.RUNNING;
        }

        var config = config();
        var shell = new PlasmaArtilleryShell(EntityRegistry.PLASMA_SHELL.get(), mob.level());
        shell.setOwner(mob);
        shell.configure(
            config.artilleryDirectDamage,
            config.artilleryExplosionPower,
            config.artilleryBreaksBlocks,
            config.artillerySetsFire
        );
        shell.launch(muzzle(mob), solution.velocity());
        mob.level().addFreshEntity(shell);
        mob.level()
            .playSound(null, mob.blockPosition(), SoundRegistry.PLASMA_RANGE.get(), SoundSource.HOSTILE, 4.0F, 1.0F);
        return ActionStatus.RUNNING;
    }

    private static Vec3 muzzle(PlasmaBug mob) {
        return HeavyCombat.centreOf(mob, "Butt7", -4.0D, 4.5D).add(0, 0.5D, 0);
    }

    private @Nullable Ballistics.Solution solveClear(PlasmaBug mob, LivingEntity target) {
        var config = config();
        var muzzle = muzzle(mob);
        var level = mob.level();

        var above = muzzle.add(0, 6.0D, 0);
        var headroom = level.clip(
            new ClipContext(muzzle, above, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob)
        );

        if (headroom.getType() != HitResult.Type.MISS) {
            return null;
        }

        var solution = Ballistics.artillery(
            muzzle,
            target.position().add(0, target.getBbHeight() * 0.3D, 0),
            motion.velocity(),
            config.artilleryFlightTicksBase,
            config.artilleryFlightTicksPerBlock,
            PlasmaArtilleryShell.GRAVITY
        );

        var obstruction = Ballistics.firstObstruction(
            level,
            mob,
            muzzle,
            solution.velocity(),
            solution.flightTicks(),
            PlasmaArtilleryShell.GRAVITY,
            0.12D
        );

        return obstruction == null ? solution : null;
    }

    @Override
    protected void onEnd(PlasmaBug mob, boolean started) {
        mob.stopCharging();
        mob.setAttackGlow(false);
        motion.reset();
    }
}
