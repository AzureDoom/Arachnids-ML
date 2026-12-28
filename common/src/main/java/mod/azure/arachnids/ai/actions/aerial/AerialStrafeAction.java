package mod.azure.arachnids.ai.actions.aerial;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.*;
import mod.azure.arachnids.ai.heavy.HeavyCombat;
import mod.azure.arachnids.ai.heavy.TargetMotion;
import mod.azure.arachnids.ai.util.AiDebugUtils;
import mod.azure.arachnids.config.ArachnidsConfig;
import mod.azure.arachnids.entity.projectile.FlameTrail;
import mod.azure.arachnids.mob.hopperbug.HopperBug;
import mod.azure.arachnids.registry.EntityRegistry;
import mod.azure.arachnids.registry.SoundRegistry;

public final class AerialStrafeAction<E extends HopperBug> implements Action<E> {

    private enum Phase {
        LINE_UP,
        RUN,
        BREAK_AWAY
    }

    public static final String COOLDOWN = "firefly:strafe";

    private static final double RUN_UP_DISTANCE = 22.0D;

    private static final double MIN_RUN_UP = 15.0D;

    private static final double OVERSHOOT = 14.0D;

    private static final double ALTITUDE_TOLERANCE = 4.0D;

    private static final int MAX_LINE_UP_TICKS = 110;

    private static final int MAX_RUN_TICKS = 90;

    private static final int BREAK_AWAY_TICKS = 25;

    private static final int FAILED_COOLDOWN = 30;

    private static final double CENTRE_LINE_LEAD = 9.0D;

    private static final double FLAME_DROP = 1.1D;

    private static final double FLAME_SLANT = Math.sqrt(1.0D + 1.0D / (FLAME_DROP * FLAME_DROP));

    private static final double TRAIL_SPACING = 1.1D;

    private static final double MUZZLE_FORWARD = 1.7D;

    private static final double MUZZLE_HEIGHT = 0.7D;

    private static final int IGNITE_INTERVAL = 4;

    private static final int ROAR_INTERVAL = 40;

    private final int priority;

    private final TargetMotion motion = new TargetMotion();

    private final Int2IntOpenHashMap lastHit = new Int2IntOpenHashMap();

    private Phase phase = Phase.LINE_UP;

    private int phaseTicks;

    private int flameTicks;

    private Vec3 runDirection = Vec3.ZERO;

    private Vec3 approach = Vec3.ZERO;

    private Vec3 anchor = Vec3.ZERO;

    private Vec3 lastPatch = Vec3.ZERO;

    public AerialStrafeAction(int priority) {
        this.priority = priority;
    }

    private static ArachnidsConfig.FireflyConfigs config() {
        return CommonMod.getConfig().firefly;
    }

    @Override
    public void start(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        enter(Phase.LINE_UP);
        flameTicks = 0;
        lastHit.clear();
        motion.reset();
        mob.getNavigation().stop();
        mob.setAggressive(true);

        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);
        approach = target == null ? Vec3.ZERO : pickApproach(mob, target);
    }

    @Override
    public ActionStatus tick(E mob, Blackboard blackboard, Cooldowns cooldowns) {
        if (mob.getHealth() <= 0) {
            mob.setAggressive(false);
            return ActionStatus.INTERRUPTED;
        }

        var target = blackboard.get(AiKeys.TARGET, LivingEntity.class);
        phaseTicks++;

        if (target == null || !target.isAlive()) {
            if (phase != Phase.BREAK_AWAY) {
                enter(Phase.BREAK_AWAY);
            }
        } else {
            motion.sample(target);
        }

        return switch (phase) {
            case LINE_UP -> lineUp(mob, target, cooldowns);
            case RUN -> run(mob);
            case BREAK_AWAY -> breakAway(mob, cooldowns);
        };
    }

    private ActionStatus lineUp(E mob, LivingEntity target, Cooldowns cooldowns) {
        var offset = mob.position().subtract(target.position());

        if (
            offset.horizontalDistance() >= MIN_RUN_UP
                && Math.abs(offset.y - config().strafeAltitude) <= ALTITUDE_TOLERANCE
                && mob.hasLineOfSight(target)
        ) {
            runDirection = offset.multiply(-1.0D, 0.0D, -1.0D).normalize();
            anchor = target.position();
            lastPatch = Vec3.ZERO;
            enter(Phase.RUN);
            return run(mob);
        }

        if (phaseTicks > MAX_LINE_UP_TICKS) {
            cooldowns.set(COOLDOWN, FAILED_COOLDOWN);
            return ActionStatus.FAILURE;
        }

        if (phaseTicks % 40 == 0) {
            approach = pickApproach(mob, target);
        }

        var staging = target.position()
            .add(approach.scale(RUN_UP_DISTANCE))
            .add(0.0D, config().strafeAltitude + 1.0D, 0.0D);
        mob.getFlight().cruise(mob, staging, config().strafeSpeed, 0.09D);
        AiDebugUtils.sendParticlePath(mob, mob.position(), staging);
        return ActionStatus.RUNNING;
    }

    private ActionStatus run(E mob) {
        var offset = mob.position().subtract(anchor);
        var along = offset.x * runDirection.x + offset.z * runDirection.z;

        if (along > OVERSHOOT || phaseTicks > MAX_RUN_TICKS) {
            enter(Phase.BREAK_AWAY);
            return ActionStatus.RUNNING;
        }

        var line = anchor.add(runDirection.scale(along + CENTRE_LINE_LEAD))
            .add(0.0D, config().strafeAltitude, 0.0D);
        mob.getFlight().cruise(mob, line, config().strafeSpeed, 0.1D);
        breatheFire(mob, along);
        return ActionStatus.RUNNING;
    }

    private ActionStatus breakAway(E mob, Cooldowns cooldowns) {
        var velocity = mob.getFlight().velocity();
        var forward = new Vec3(velocity.x, 0.0D, velocity.z);

        if (forward.lengthSqr() < 0.0025D) {
            forward = Vec3.directionFromRotation(0.0F, mob.getYRot());
        }

        var wanted = forward.normalize().yRot(0.35F).scale(config().strafeSpeed).add(0.0D, 0.3D, 0.0D);
        mob.getFlight().steer(mob, wanted, 0.1D, true);

        if (phaseTicks < BREAK_AWAY_TICKS) {
            return ActionStatus.RUNNING;
        }

        cooldowns.set(COOLDOWN, config().strafeCooldown);
        return ActionStatus.SUCCESS;
    }

    private void breatheFire(E mob, double along) {
        var level = (ServerLevel) mob.level();
        var facing = Vec3.directionFromRotation(0.0F, mob.getYRot());
        var muzzle = mob.position().add(facing.scale(MUZZLE_FORWARD)).add(0.0D, MUZZLE_HEIGHT, 0.0D);
        var range = Math.max(config().flameRange, (config().strafeAltitude + 3.0D) * FLAME_SLANT);
        var ahead = along + MUZZLE_FORWARD + config().strafeAltitude / FLAME_DROP;

        if (Math.abs(ahead) > config().flameTrailLength * 0.5D) {
            return;
        }

        var direction = runDirection.add(0.0D, -FLAME_DROP, 0.0D).normalize();

        if (flameTicks++ == 0) {
            mob.animationDispatcher.serverRangedAttack();
        }

        if (flameTicks % ROAR_INTERVAL == 1) {
            level.playSound(
                null,
                mob.blockPosition(),
                SoundRegistry.TANKER_RANGED.get(),
                SoundSource.HOSTILE,
                1.6F,
                1.5F
            );
        }

        var reach = muzzle.add(direction.scale(range));
        var hit = level.clip(
            new ClipContext(muzzle, reach, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, mob)
        );
        var end = hit.getType() == HitResult.Type.MISS ? reach : hit.getLocation();

        spawnFlames(level, mob, muzzle, direction, end);

        if (hit.getType() == HitResult.Type.BLOCK) {
            leaveTrail(level, mob, hit);

            if (flameTicks % IGNITE_INTERVAL == 0) {
                igniteBlock(level, hit);
            }
        }

        burn(level, mob, muzzle, end);
    }

    private void leaveTrail(ServerLevel level, E mob, BlockHitResult hit) {
        var at = hit.getLocation();

        if (
            hit.getDirection() != Direction.UP
                || !level.getFluidState(hit.getBlockPos()).isEmpty()
                || at.distanceToSqr(lastPatch) < TRAIL_SPACING * TRAIL_SPACING
        ) {
            return;
        }

        lastPatch = at;
        var patch = new FlameTrail(EntityRegistry.FLAME_TRAIL.get(), level);
        patch.light(mob, at, config().flameTrailTicks);
        level.addFreshEntity(patch);
    }

    private void burn(ServerLevel level, E mob, Vec3 muzzle, Vec3 end) {
        var area = new AABB(muzzle, end).inflate(2.0D);

        for (var entity : level.getEntitiesOfClass(LivingEntity.class, area, e -> HeavyCombat.canHarm(mob, e))) {
            var centre = entity.getBoundingBox().getCenter();
            var spread = 0.5D + 1.1D * HeavyCombat.segmentParam(centre, muzzle, end) + entity.getBbWidth() * 0.5D;

            if (HeavyCombat.distanceToSegment(centre, muzzle, end) > spread) {
                continue;
            }

            if (
                lastHit.containsKey(entity.getId())
                    && flameTicks - lastHit.get(entity.getId()) < config().flameDamageInterval
            ) {
                continue;
            }

            lastHit.put(entity.getId(), flameTicks);
            entity.hurt(HeavyCombat.source(mob, DamageTypes.IN_FIRE), config().flameDamage);
            entity.igniteForSeconds(config().flameIgniteSeconds);
        }
    }

    private void spawnFlames(ServerLevel level, E mob, Vec3 muzzle, Vec3 direction, Vec3 end) {
        var random = mob.getRandom();
        var length = end.distanceTo(muzzle);
        var drift = mob.getFlight().velocity().scale(0.5D);

        for (var i = 0; i < 7; i++) {
            var at = muzzle.add(direction.scale(random.nextDouble() * length * 0.7D));
            var push = direction.scale(0.7D)
                .add(drift)
                .add(
                    (random.nextDouble() - 0.5D) * 0.16D,
                    (random.nextDouble() - 0.5D) * 0.16D,
                    (random.nextDouble() - 0.5D) * 0.16D
                );
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 0, push.x, push.y, push.z, 0.8D);
        }

        level.sendParticles(ParticleTypes.FLAME, end.x, end.y, end.z, 5, 0.6D, 0.2D, 0.6D, 0.03D);

        if (random.nextFloat() < 0.4F) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, end.x, end.y + 0.4D, end.z, 1, 0.5D, 0.2D, 0.5D, 0.01D);
        }
    }

    private static void igniteBlock(ServerLevel level, BlockHitResult hit) {
        if (!config().flameIgnitesBlocks || !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }

        var pos = hit.getBlockPos().relative(hit.getDirection());

        if (level.isEmptyBlock(pos) && BaseFireBlock.canBePlacedAt(level, pos, hit.getDirection())) {
            level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
        }
    }

    private void enter(Phase next) {
        phase = next;
        phaseTicks = 0;
    }

    private Vec3 pickApproach(E mob, LivingEntity target) {
        var away = mob.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
        var base = away.lengthSqr() < 4.0D
            ? Vec3.directionFromRotation(0.0F, mob.getYRot())
            : away.normalize();
        return base.yRot((mob.getRandom().nextFloat() - 0.5F) * 1.4F);
    }

    @Override
    public void stop(E mob, Blackboard blackboard, ActionStatus reason) {
        lastHit.clear();
        motion.reset();
    }

    @Override
    public boolean isInterruptible() {
        return phase == Phase.LINE_UP;
    }

    @Override
    public int priority() {
        return priority;
    }
}
