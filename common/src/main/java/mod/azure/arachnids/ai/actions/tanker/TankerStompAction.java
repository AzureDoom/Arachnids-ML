package mod.azure.arachnids.ai.actions.tanker;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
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

public final class TankerStompAction extends AnimatedAttackAction<TankerBug> {

    public static final String COOLDOWN = "tanker:stomp";

    public static final int ANIMATION_TICKS = 58;

    public static final int IMPACT_TICK = 40;

    public TankerStompAction(int priority) {
        super(COOLDOWN, () -> config().stompCooldown, () -> 10, () -> config().turnSpeed, ANIMATION_TICKS, priority);
    }

    private static ArachnidsConfig.TankerConfigs config() {
        return CommonMod.getConfig().tankerBug;
    }

    public static boolean inRange(TankerBug mob, LivingEntity target) {
        if (Math.abs(target.getY() - mob.getY()) >= 3.0D) {
            return false;
        }

        var halfWidth = target.getBbWidth() * 0.5D;
        var nearFront = horizontalDistance(target.position(), frontImpactPoint(mob))
            - halfWidth <= config().stompTriggerRange;
        var nearBody = horizontalDistance(target.position(), mob.position()) - halfWidth <= bodyRadius(mob);
        return nearFront || nearBody;
    }

    private static double bodyRadius(TankerBug mob) {
        return mob.getBbWidth() * 0.5D + 2.0D;
    }

    @Override
    protected float aimTolerance() {
        return 50F;
    }

    @Override
    protected int maxAimTicks() {
        return 30;
    }

    @Override
    protected boolean canBegin(TankerBug mob, LivingEntity target) {
        return inRange(mob, target);
    }

    @Override
    protected void begin(TankerBug mob, LivingEntity target) {
        mob.animationDispatcher.serverMeleeAttack();
        mob.level()
            .playSound(null, mob.blockPosition(), SoundRegistry.TANKER_ATTACK.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    @Override
    protected float trackingTurnSpeed(TankerBug mob, int tick) {
        return tick < 30 ? config().turnSpeed * 0.5F : 0F;
    }

    @Override
    protected ActionStatus onAnimationTick(
        TankerBug mob,
        @Nullable LivingEntity target,
        int tick,
        Blackboard blackboard
    ) {
        if (tick == IMPACT_TICK) {
            performStomp(mob);
        }

        return ActionStatus.RUNNING;
    }

    public static void performStomp(TankerBug mob) {
        var config = config();
        var level = (ServerLevel) mob.level();
        var front = frontImpactPoint(mob);
        var radius = config.stompRadius;
        var underRadius = bodyRadius(mob);

        var area = new AABB(front, front).inflate(radius, 3.0D, radius)
            .minmax(mob.getBoundingBox().inflate(underRadius, 1.0D, underRadius));

        for (var entity : level.getEntitiesOfClass(LivingEntity.class, area, e -> HeavyCombat.canHarm(mob, e))) {
            var frontDistance = horizontalDistance(entity.position(), front) - entity.getBbWidth() * 0.5D;
            var underDistance = horizontalDistance(entity.position(), mob.position()) - entity.getBbWidth() * 0.5D;
            var falloff = 0.0D;

            if (frontDistance <= radius) {
                falloff = 1.0D - 0.5D * Math.max(0, frontDistance) / radius;
            }

            if (underDistance <= underRadius) {
                falloff = Math.max(falloff, 1.0D);
            }

            if (falloff <= 0 || Math.abs(entity.getY() - mob.getY()) > 3.0D) {
                continue;
            }

            entity.hurt(mob.damageSources().mobAttack(mob), (float) (config.stompDamage * falloff));
            HeavyCombat.knockAway(entity, mob.position(), config.stompKnockback * falloff, 0.45D);
        }

        var below = mob.level().getBlockState(mob.blockPosition().below());

        if (!below.isAir()) {
            var dust = new BlockParticleOption(ParticleTypes.BLOCK, below);
            level.sendParticles(dust, front.x, front.y + 0.2D, front.z, 60, radius * 0.4D, 0.2D, radius * 0.4D, 0.15D);
        }

        level.sendParticles(ParticleTypes.EXPLOSION, front.x, front.y + 0.3D, front.z, 2, 1.0D, 0.1D, 1.0D, 0.0D);
        level.playSound(null, mob.blockPosition(), SoundRegistry.TANKER_STOMP.get(), SoundSource.HOSTILE, 3.0F, 0.8F);
        mob.broadcastShake(false);
    }

    public static Vec3 frontImpactPoint(TankerBug mob) {
        var left = HeavyCombat.liveBox(mob, "lHand1");
        var right = HeavyCombat.liveBox(mob, "rHand1");

        if (left != null && right != null) {
            var mid = left.center().add(right.center()).scale(0.5D);
            return new Vec3(mid.x, mob.getY(), mid.z);
        }

        var facing = Vec3.directionFromRotation(0, mob.getYRot());
        return mob.position().add(facing.scale(5.8D));
    }

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        var dx = a.x - b.x;
        var dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }
}
