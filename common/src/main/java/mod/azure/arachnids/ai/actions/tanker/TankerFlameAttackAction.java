package mod.azure.arachnids.ai.actions.tanker;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.ActionStatus;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.heavy.AnimatedAttackAction;
import mod.azure.arachnids.ai.heavy.HeavyCombat;
import mod.azure.arachnids.config.ArachnidsConfig;
import mod.azure.arachnids.mob.tankerbug.TankerBug;
import mod.azure.arachnids.registry.SoundRegistry;

public final class TankerFlameAttackAction extends AnimatedAttackAction<TankerBug> {

    public static final String COOLDOWN = "tanker:flame";

    private static final int ANIMATION_TICKS = 42;

    private static final int STREAM_START = 10;

    private static final int STREAM_END = 36;

    private final Int2IntOpenHashMap lastHit = new Int2IntOpenHashMap();

    @Nullable
    private Vec3 aim;

    public TankerFlameAttackAction(int priority) {
        super(
            COOLDOWN,
            () -> config().flameCooldown,
            () -> 10,
            () -> config().turnSpeed,
            ANIMATION_TICKS,
            priority
        );
    }

    private static ArachnidsConfig.TankerConfigs config() {
        return CommonMod.getConfig().tankerBug;
    }

    public static boolean inRange(TankerBug mob, LivingEntity target) {
        var distance = nozzle(mob).distanceTo(target.getBoundingBox().getCenter());

        if (distance < config().flameMinRange || distance > config().flameRange) {
            return false;
        }

        return !TankerStompAction.inRange(mob, target) && mob.hasLineOfSight(target);
    }

    public static Vec3 nozzle(TankerBug mob) {
        var left = HeavyCombat.liveBox(mob, "lAntenna");
        var right = HeavyCombat.liveBox(mob, "rAntenna");

        if (left == null || right == null) {
            return HeavyCombat.muzzle(mob, "lAntenna", 7.4D, 3.2D);
        }

        return HeavyCombat.muzzle(mob, "lAntenna", 0, 0).add(HeavyCombat.muzzle(mob, "rAntenna", 0, 0)).scale(0.5D);
    }

    @Override
    protected float aimTolerance() {
        return 15F;
    }

    @Override
    protected boolean canBegin(TankerBug mob, LivingEntity target) {
        return inRange(mob, target);
    }

    @Override
    protected void begin(TankerBug mob, LivingEntity target) {
        lastHit.clear();
        aim = null;
        mob.animationDispatcher.serverRangedAttack();
        mob.level()
            .playSound(null, mob.blockPosition(), SoundRegistry.TANKER_POWERUP.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    @Override
    protected float trackingTurnSpeed(TankerBug mob, int tick) {
        return tick >= STREAM_START && tick <= STREAM_END ? config().flameAimSpeed : 0F;
    }

    @Override
    protected ActionStatus onAnimationTick(
        TankerBug mob,
        @Nullable LivingEntity target,
        int tick,
        Blackboard blackboard
    ) {
        if (tick < STREAM_START || tick > STREAM_END) {
            return ActionStatus.RUNNING;
        }

        var config = config();
        var muzzle = nozzle(mob);

        if (tick == STREAM_START) {
            mob.level()
                .playSound(
                    null,
                    mob.blockPosition(),
                    SoundRegistry.TANKER_RANGED.get(),
                    SoundSource.HOSTILE,
                    3.0F,
                    1.0F
                );
        }

        var wanted = target != null ? target.getEyePosition().subtract(muzzle).normalize() : null;

        if (aim == null) {
            aim = wanted != null ? wanted : Vec3.directionFromRotation(15, mob.getYRot());
        } else if (wanted != null) {
            aim = rotateToward(aim, wanted, Math.toRadians(config.flameAimSpeed));
        }

        var phase = (tick - STREAM_START) / (float) (STREAM_END - STREAM_START);
        var sweep = (float) Math.toRadians(config.flameSweepAngle) * Mth.sin((phase - 0.5F) * Mth.PI);
        var direction = aim.yRot(sweep);

        stream(mob, muzzle, direction, tick, config);
        return ActionStatus.RUNNING;
    }

    private void stream(
        TankerBug mob,
        Vec3 muzzle,
        Vec3 direction,
        int tick,
        ArachnidsConfig.TankerConfigs config
    ) {
        var level = (ServerLevel) mob.level();
        var reach = muzzle.add(direction.scale(config.flameRange));
        var blockHit = level.clip(
            new ClipContext(muzzle, reach, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, mob)
        );
        var end = blockHit.getType() == HitResult.Type.MISS ? reach : blockHit.getLocation();
        var length = end.distanceTo(muzzle);

        spawnParticles(level, muzzle, direction, length, mob);

        if (blockHit.getType() == HitResult.Type.BLOCK && tick % 10 == 0) {
            igniteBlock(level, blockHit, config);
        }

        var interval = Math.max(1, config.flameDamageInterval);
        var area = new AABB(muzzle, end).inflate(2.5D);

        for (var entity : level.getEntitiesOfClass(LivingEntity.class, area, e -> HeavyCombat.canHarm(mob, e))) {
            var centre = entity.getBoundingBox().getCenter();
            var t = HeavyCombat.segmentParam(centre, muzzle, end);
            var radius = 0.6D + 1.6D * t + entity.getBbWidth() * 0.5D;

            if (HeavyCombat.distanceToSegment(centre, muzzle, end) > radius) {
                continue;
            }

            var previous = lastHit.getOrDefault(entity.getId(), Integer.MIN_VALUE);

            if (tick - previous < interval) {
                continue;
            }

            lastHit.put(entity.getId(), tick);
            entity.hurt(HeavyCombat.source(mob, DamageTypes.IN_FIRE), config.flameDamage);
            entity.igniteForSeconds(config.flameIgniteSeconds);
        }
    }

    private static void spawnParticles(ServerLevel level, Vec3 muzzle, Vec3 direction, double length, TankerBug mob) {
        var random = mob.getRandom();

        for (int i = 0; i < 6; i++) {
            var at = muzzle.add(direction.scale(random.nextDouble() * length * 0.6D));
            var spread = direction.add(
                (random.nextDouble() - 0.5D) * 0.15D,
                (random.nextDouble() - 0.5D) * 0.15D,
                (random.nextDouble() - 0.5D) * 0.15D
            );
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 0, spread.x, spread.y, spread.z, 0.9D);
        }

        var tip = muzzle.add(direction.scale(length));
        level.sendParticles(ParticleTypes.FLAME, tip.x, tip.y, tip.z, 4, 0.6D, 0.4D, 0.6D, 0.02D);

        if (random.nextFloat() < 0.3F) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, tip.x, tip.y + 0.5D, tip.z, 2, 0.5D, 0.3D, 0.5D, 0.01D);
        }
    }

    private static void igniteBlock(
        ServerLevel level,
        BlockHitResult hit,
        ArachnidsConfig.TankerConfigs config
    ) {
        if (!config.flameIgnitesBlocks || !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }

        var pos = hit.getBlockPos().relative(hit.getDirection());

        if (level.isEmptyBlock(pos) && BaseFireBlock.canBePlacedAt(level, pos, hit.getDirection())) {
            level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
        }
    }

    private static Vec3 rotateToward(Vec3 from, Vec3 to, double maxRadians) {
        var dot = Mth.clamp(from.dot(to), -1.0D, 1.0D);
        var angle = Math.acos(dot);

        if (angle <= maxRadians || angle < 1.0E-4D) {
            return to;
        }

        var t = maxRadians / angle;
        var sinAngle = Math.sin(angle);
        var a = Math.sin((1 - t) * angle) / sinAngle;
        var b = Math.sin(t * angle) / sinAngle;
        return from.scale(a).add(to.scale(b)).normalize();
    }

    @Override
    protected void onEnd(TankerBug mob, boolean started) {
        lastHit.clear();
        aim = null;
    }
}
