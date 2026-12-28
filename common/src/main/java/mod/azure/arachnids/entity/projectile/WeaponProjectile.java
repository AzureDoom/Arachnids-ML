package mod.azure.arachnids.entity.projectile;

import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public abstract class WeaponProjectile extends Projectile {

    protected WeaponProjectile(EntityType<? extends WeaponProjectile> type, Level level) {
        super(type, level);
    }

    public abstract double launchSpeed();

    protected abstract int lifetime();

    protected abstract void expire(ServerLevel level);

    protected void trail() {}

    public void launch(Vec3 position, Vec3 velocity) {
        setPos(position);
        setDeltaMovement(velocity);
        faceMovement();
        yRotO = getYRot();
        xRotO = getXRot();
    }

    public Vec3 center() {
        return position().add(0D, getBbHeight() * 0.5D, 0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        if (level() instanceof ServerLevel server && tickCount > lifetime()) {
            expire(server);
            discard();
            return;
        }
        travel();
        if (!isRemoved() && level().isClientSide) {
            trail();
        }
    }

    protected void travel() {
        var hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            if (level().isClientSide) {
                setPos(hit.getLocation());
                return;
            }
            hitTargetOrDeflectSelf(hit);
            if (isRemoved()) {
                return;
            }
        }
        setPos(position().add(getDeltaMovement()));
        faceMovement();
    }

    protected void faceMovement() {
        var motion = getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-7D) {
            return;
        }
        setYRot((float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG));
        setXRot((float) (Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    protected static Vec3 surface(HitResult result) {
        return result instanceof BlockHitResult block
            ? block.getLocation().add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(0.1D))
            : result.getLocation();
    }

    @Override
    public void recreateFromPacket(@NotNull ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
        faceMovement();
        yRotO = getYRot();
        xRotO = getXRot();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        setPos(x, y, z);
    }

    @Override
    public void lerpMotion(double x, double y, double z) {
        setDeltaMovement(x, y, z);
    }

    @Override
    protected @NotNull Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256D * 256D;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }
}
