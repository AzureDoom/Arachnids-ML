package mod.azure.arachnids.ai.crawl;

import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public final class SurfaceCrawl {

    public record Keys(
        EntityDataAccessor<Boolean> clinging,
        EntityDataAccessor<Boolean> compact,
        EntityDataAccessor<Direction> attachFace,
        EntityDataAccessor<Vector3f> crawlForward
    ) {}

    private static final float CRAWL_SIZE = 0.8F;

    private static final double SPEED_SMOOTHING = 0.4D;

    private static final double MOVING_SPEED = 0.02D;

    private static final double CLIMB_HEIGHT = 3.0D;

    private static final double CLIMB_RANGE_SQR = 24.0D * 24.0D;

    private static final int RETRY_TICKS = 60;

    private static final int SETTLE_TICKS = 3;

    private final Mob mob;

    private final Keys keys;

    private final SurfaceOrientation orientation = new SurfaceOrientation();

    private @Nullable SurfaceNavigator navigator;

    private double travelSpeed;

    private long retryTime;

    public SurfaceCrawl(Mob mob, Keys keys) {
        this.mob = mob;
        this.keys = keys;
    }

    public static void define(SynchedEntityData.Builder builder, Keys keys) {
        builder.define(keys.clinging(), false);
        builder.define(keys.compact(), false);
        builder.define(keys.attachFace(), Direction.DOWN);
        builder.define(keys.crawlForward(), new Vector3f(0.0F, 0.0F, 1.0F));
    }

    public static @Nullable SurfaceCrawl of(Entity entity) {
        return entity instanceof SurfaceCrawler crawler ? crawler.getSurfaceCrawl() : null;
    }

    public SurfaceNavigator navigator() {
        if (navigator == null) {
            navigator = new SurfaceNavigator(mob, this);
        }

        return navigator;
    }

    public SurfaceOrientation orientation() {
        return orientation;
    }

    public boolean isClinging() {
        return mob.getEntityData().get(keys.clinging());
    }

    public boolean isCompact() {
        return mob.getEntityData().get(keys.compact());
    }

    public Direction getAttachFace() {
        return mob.getEntityData().get(keys.attachFace());
    }

    public Vector3f getCrawlForward() {
        return mob.getEntityData().get(keys.crawlForward());
    }

    public boolean isOffFloor() {
        return isClinging() && getAttachFace() != Direction.DOWN;
    }

    public boolean isInAirBetweenSurfaces() {
        return !mob.onGround() && !isClinging() && !mob.isInWater();
    }

    public boolean isMoving() {
        return travelSpeed > MOVING_SPEED;
    }

    public void setCrawlForward(Vec3 forward) {
        if (getCrawlForward().dot((float) forward.x, (float) forward.y, (float) forward.z) < 0.995F) {
            mob.getEntityData().set(keys.crawlForward(), forward.toVector3f());
        }
    }

    public void setClinging(boolean clinging, Direction attach) {
        mob.getEntityData().set(keys.clinging(), clinging);
        mob.getEntityData().set(keys.attachFace(), attach);

        if (clinging) {
            setCompact(true);
            mob.resetFallDistance();
        }
    }

    public void setCompact(boolean compact) {
        if (isCompact() != compact) {
            mob.getEntityData().set(keys.compact(), compact);
            mob.refreshDimensions();
        }
    }

    public void onDataUpdated(EntityDataAccessor<?> key) {
        if (keys.compact().equals(key) && mob.level().isClientSide()) {
            mob.refreshDimensions();
        }
    }

    public EntityDimensions getUprightDimensions() {
        return mob.getType().getDimensions().scale(mob.getScale());
    }

    public EntityDimensions fit(EntityDimensions upright) {
        if (!isCompact()) {
            return upright;
        }

        var size = Math.min(CRAWL_SIZE, upright.width());
        return EntityDimensions.scalable(size, size).withEyeHeight(size * 0.6F);
    }

    public double getCrawlHalf() {
        return Math.min(CRAWL_SIZE, mob.getType().getDimensions().width()) * mob.getScale() * 0.5D;
    }

    public float stepHeight(float standing) {
        if (!isClinging()) {
            return standing;
        }

        return getAttachFace() == Direction.DOWN ? Math.min(1.0F, standing) : 0.0F;
    }

    public boolean travel() {
        if (!isClinging()) {
            return false;
        }

        if (mob.isControlledByLocalInstance()) {
            mob.move(MoverType.SELF, mob.getDeltaMovement());
            mob.setDeltaMovement(Vec3.ZERO);
            mob.resetFallDistance();
        }

        mob.calculateEntityAnimation(false);
        return true;
    }

    public void tickClient() {
        var moved = mob.position().distanceTo(new Vec3(mob.xOld, mob.yOld, mob.zOld));
        travelSpeed += (moved - travelSpeed) * SPEED_SMOOTHING;
        orientation.tick(isClinging(), getAttachFace(), getCrawlForward(), mob.yBodyRot, moved);
    }

    public void tickServer() {
        if (mob.tickCount <= SETTLE_TICKS && !isCompact() && !mob.level().noCollision(mob)) {
            setCompact(true);
        }

        navigator().afterBrainTick();
    }

    public void delayRetry() {
        retryTime = mob.level().getGameTime() + RETRY_TICKS;
    }

    public boolean canCrawl() {
        return !mob.isInWater() && !mob.isVehicle() && !mob.isPassenger() && mob.level().getGameTime() >= retryTime;
    }

    public static boolean shouldCrawlTo(Mob mob, Vec3 destination) {
        var crawl = of(mob);

        if (crawl == null || !crawl.canCrawl()) {
            return false;
        }

        if (crawl.isOffFloor()) {
            return true;
        }

        var offset = destination.subtract(mob.position());
        return Math.abs(offset.y) >= CLIMB_HEIGHT && offset.horizontalDistanceSqr() <= CLIMB_RANGE_SQR;
    }

    public static boolean shouldCrawlTo(Mob mob, LivingEntity target) {
        if (shouldCrawlTo(mob, target.position())) {
            return true;
        }

        var crawl = of(mob);
        return crawl != null && crawl.canCrawl() && mob.horizontalCollision && !mob.hasLineOfSight(target);
    }
}
