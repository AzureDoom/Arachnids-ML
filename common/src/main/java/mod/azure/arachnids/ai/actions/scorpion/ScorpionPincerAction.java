package mod.azure.arachnids.ai.actions.scorpion;

import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.ActionStatus;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.heavy.AnimatedAttackAction;
import mod.azure.arachnids.ai.heavy.HeavyCombat;
import mod.azure.arachnids.ai.heavy.HeavyMovement;
import mod.azure.arachnids.config.ArachnidsConfig;
import mod.azure.arachnids.mob.scorpionbug.ScorpionBug;
import mod.azure.arachnids.registry.SoundRegistry;

public final class ScorpionPincerAction extends AnimatedAttackAction<ScorpionBug> {

    public static final String COOLDOWN = "scorpion:pincer";

    private static final String[] LEFT = { "lArm2", "lArm3" };

    private static final String[] RIGHT = { "rArm2", "rArm3" };

    private boolean leftHit;

    private boolean rightHit;

    public ScorpionPincerAction(int priority) {
        super(
            COOLDOWN,
            () -> config().pincerCooldown,
            () -> config().sharedAttackLockout,
            () -> config().turnSpeed,
            26,
            priority
        );
    }

    private static ArachnidsConfig.ScorpionConfigs config() {
        return CommonMod.getConfig().scorpionBug;
    }

    public static boolean inRange(ScorpionBug mob, LivingEntity target) {
        var reach = config().pincerEngageRange + target.getBbWidth() * 0.5D;
        return mob.distanceToSqr(target) <= reach * reach && Math.abs(target.getY() - mob.getY()) < 3.0D;
    }

    @Override
    protected float aimTolerance() {
        return 30F;
    }

    @Override
    protected int maxAimTicks() {
        return 25;
    }

    @Override
    protected boolean canBegin(ScorpionBug mob, LivingEntity target) {
        return inRange(mob, target);
    }

    @Override
    protected void begin(ScorpionBug mob, LivingEntity target) {
        leftHit = false;
        rightHit = false;
        mob.animationDispatcher.serverMeleeAttack();
        mob.level()
            .playSound(null, mob.blockPosition(), SoundRegistry.SCORPION_MELEE.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    @Override
    protected float trackingTurnSpeed(ScorpionBug mob, int tick) {
        return tick < 10 ? config().turnSpeed : 0F;
    }

    @Override
    protected ActionStatus onAnimationTick(
        ScorpionBug mob,
        @Nullable LivingEntity target,
        int tick,
        Blackboard blackboard
    ) {
        if (target == null || tick < 10 || tick > 17) {
            return ActionStatus.RUNNING;
        }

        var hitArea = target.getBoundingBox().inflate(0.3D);
        var leftBox = anyLive(mob, LEFT);
        var rightBox = anyLive(mob, RIGHT);

        if (leftBox || rightBox) {
            if (!leftHit && intersects(mob, LEFT, hitArea)) {
                leftHit = true;
                strike(mob, target, rightHit);
            }

            if (!rightHit && intersects(mob, RIGHT, hitArea)) {
                rightHit = true;
                strike(mob, target, leftHit);
            }

            return ActionStatus.RUNNING;
        }

        if (tick == 12 && inRange(mob, target)) {
            fallbackStrike(mob, target);
        }

        return ActionStatus.RUNNING;
    }

    private void fallbackStrike(ScorpionBug mob, LivingEntity target) {
        var relative = Mth.wrapDegrees(HeavyMovement.yawTo(mob, target.getX(), target.getZ()) - mob.getYRot());

        if (Math.abs(relative) <= 15F) {
            leftHit = true;
            strike(mob, target, false);
            rightHit = true;
            strike(mob, target, true);
        } else if (Math.abs(relative) <= 60F) {
            if (relative < 0) {
                leftHit = true;
            } else {
                rightHit = true;
            }

            strike(mob, target, false);
        }
    }

    private void strike(ScorpionBug mob, LivingEntity target, boolean combined) {
        var config = config();
        var damage = config.pincerDamage * (combined ? config.combinedPincerMultiplier : 1F);
        target.hurt(mob.damageSources().mobAttack(mob), damage);
        HeavyCombat.knockAway(target, mob.position(), config.pincerKnockback * (combined ? 1.5D : 1.0D), 0.25D);
    }

    private static boolean anyLive(ScorpionBug mob, String[] bones) {
        for (var bone : bones) {
            if (HeavyCombat.liveBox(mob, bone) != null) {
                return true;
            }
        }

        return false;
    }

    private static boolean intersects(ScorpionBug mob, String[] bones, net.minecraft.world.phys.AABB area) {
        for (var bone : bones) {
            var box = HeavyCombat.liveBox(mob, bone);

            if (box != null && box.intersects(area)) {
                return true;
            }
        }

        return false;
    }
}
