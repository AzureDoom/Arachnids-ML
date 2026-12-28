package mod.azure.arachnids.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.registry.BlockRegistry;
import mod.azure.arachnids.weapon.WeaponDamage;

public class FlareProjectile extends WeaponProjectile {

    private static final EntityDataAccessor<Boolean> LANDED = SynchedEntityData.defineId(
        FlareProjectile.class,
        EntityDataSerializers.BOOLEAN
    );

    private static final EntityDataAccessor<Boolean> CHUTE = SynchedEntityData.defineId(
        FlareProjectile.class,
        EntityDataSerializers.BOOLEAN
    );

    private static final DustParticleOptions SPARK = new DustParticleOptions(new Vector3f(1F, 0.22F, 0.12F), 1.6F);

    private static final DustParticleOptions GLOW = new DustParticleOptions(new Vector3f(1F, 0.55F, 0.35F), 1F);

    private static final double GRAVITY = 0.05D;

    private static final double DRIFT_SPEED = 0.06D;

    private static final int CHUTE_DELAY_TICKS = 15;

    private static final int LIGHT_INTERVAL = 4;

    private static final double FAST_SPEED_SQR = 0.25D;

    private static final double LIGHT_LEASH_SQR = 6D;

    private static final int GROUND_LIGHT_HEIGHT = 3;

    private static final int GROUND_LIGHT_MINIMUM_DROP = 8;

    private static final int GROUND_LIGHT_RANGE = 80;

    private static final int GROUND_LIGHT_STEP = 6;

    private static final int[][] GROUND_LIGHTS = { { 0, 0 }, { 8, 0 }, { -8, 0 }, { 0, 8 }, { 0, -8 } };

    private static final int[] LIGHT_SEARCH = { 0, 1, -1, 2, -2 };

    private final BlockPos[] lights = new BlockPos[GROUND_LIGHTS.length + 1];

    private boolean struck;

    public FlareProjectile(EntityType<? extends FlareProjectile> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LANDED, false);
        builder.define(CHUTE, false);
    }

    public boolean isLanded() {
        return entityData.get(LANDED);
    }

    @Override
    public double launchSpeed() {
        return 2.4D;
    }

    @Override
    protected int lifetime() {
        return CommonMod.getConfig().weapons.flareBurnTicks;
    }

    @Override
    protected void expire(ServerLevel level) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 6, 0.1D, 0.1D, 0.1D, 0.01D);
        level.playSound(
            null,
            getX(),
            getY(),
            getZ(),
            SoundEvents.FIRE_EXTINGUISH,
            SoundSource.PLAYERS,
            0.5F,
            1.4F
        );
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved() || !(level() instanceof ServerLevel server)) {
            return;
        }
        if (isInWater()) {
            expire(server);
            discard();
            return;
        }
        if (tickCount % LIGHT_INTERVAL == 0 || getDeltaMovement().lengthSqr() > FAST_SPEED_SQR) {
            illuminate(server);
        }
        if (isLanded() && tickCount % 10 == 0 && level().noCollision(this, getBoundingBox().inflate(0.1D))) {
            entityData.set(LANDED, false);
        }
    }

    @Override
    protected void travel() {
        if (isLanded()) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        var motion = getDeltaMovement();
        if (entityData.get(CHUTE)) {
            var fall = motion.y + (-DRIFT_SPEED - motion.y) * 0.2D;
            setDeltaMovement(motion.x * 0.9D, fall, motion.z * 0.9D);
        } else {
            setDeltaMovement(motion.x * 0.98D, (motion.y - GRAVITY) * 0.98D, motion.z * 0.98D);
            if (!level().isClientSide && tickCount > CHUTE_DELAY_TICKS && getDeltaMovement().y < 0D) {
                entityData.set(CHUTE, true);
            }
        }
        super.travel();
    }

    public boolean isLighting(BlockPos pos) {
        for (var light : lights) {
            if (pos.equals(light)) {
                return true;
            }
        }
        return false;
    }

    private void illuminate(ServerLevel level) {
        moveLight(level, 0, BlockPos.containing(center()));
        var below = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockPosition());
        var drop = getY() - below.getY();
        var lit = !isLanded() && drop > GROUND_LIGHT_MINIMUM_DROP && drop < GROUND_LIGHT_RANGE;
        for (var index = 0; index < GROUND_LIGHTS.length; index++) {
            var column = blockPosition().offset(GROUND_LIGHTS[index][0], 0, GROUND_LIGHTS[index][1]);
            if (!lit || !level.isLoaded(column)) {
                lights[index + 1] = null;
                continue;
            }
            var ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (Math.abs(ground.getY() - below.getY()) > GROUND_LIGHT_STEP) {
                lights[index + 1] = null;
                continue;
            }
            moveLight(level, index + 1, ground.above(GROUND_LIGHT_HEIGHT));
        }
    }

    private void moveLight(ServerLevel level, int index, BlockPos wanted) {
        var block = BlockRegistry.FLARE_LIGHT.get();
        var current = lights[index];
        if (
            current != null
                && current.distSqr(wanted) <= LIGHT_LEASH_SQR
                && level.getBlockState(current).is(block)
        ) {
            return;
        }
        for (var offset : LIGHT_SEARCH) {
            var position = wanted.above(offset);
            var state = level.getBlockState(position);
            if (state.is(block)) {
                lights[index] = position;
                return;
            }
            if (state.isAir()) {
                lights[index] = position;
                level.setBlockAndUpdate(position, block.defaultBlockState());
                return;
            }
        }
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity target) {
        return !struck && super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);
        struck = true;
        var target = result.getEntity();
        if (
            target.hurt(
                WeaponDamage.source(WeaponDamage.FLARE, this, getOwner()),
                CommonMod.getConfig().weapons.flareDamage
            )
        ) {
            target.igniteForSeconds(6F);
        }
        setDeltaMovement(getDeltaMovement().scale(-0.05D));
        hasImpulse = true;
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);
        entityData.set(LANDED, true);
        setPos(surface(result));
        setDeltaMovement(Vec3.ZERO);
        hasImpulse = true;
    }

    @Override
    protected void trail() {
        var center = center();
        var motion = getDeltaMovement();
        var steps = Math.clamp((int) Math.ceil(motion.length() * 2D), 1, 5);
        for (var step = 0; step < steps; step++) {
            var back = center.subtract(motion.scale(step / (double) steps));
            level().addParticle(SPARK, true, back.x, back.y, back.z, 0D, 0.02D, 0D);
        }
        level().addParticle(
            GLOW,
            true,
            center.x + random.nextGaussian() * 0.08D,
            center.y + random.nextGaussian() * 0.08D,
            center.z + random.nextGaussian() * 0.08D,
            0D,
            -0.03D,
            0D
        );
        if (tickCount % 6 == 0) {
            level().addParticle(ParticleTypes.SMOKE, true, center.x, center.y + 0.2D, center.z, 0D, 0.05D, 0D);
        }
    }
}
