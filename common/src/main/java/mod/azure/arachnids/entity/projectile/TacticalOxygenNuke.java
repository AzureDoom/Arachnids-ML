package mod.azure.arachnids.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.util.LightSources;
import mod.azure.arachnids.weapon.Detonation;

public class TacticalOxygenNuke extends WeaponProjectile {

    private static final TicketType<ChunkPos> CHUNK_TICKET = TicketType.create(
        "arachnids_rocket",
        Comparator.comparingLong(ChunkPos::toLong),
        60
    );

    private static final EntityDataAccessor<Boolean> FALLING = SynchedEntityData.defineId(
        TacticalOxygenNuke.class,
        EntityDataSerializers.BOOLEAN
    );

    private static final EntityDataAccessor<Boolean> HOLDING = SynchedEntityData.defineId(
        TacticalOxygenNuke.class,
        EntityDataSerializers.BOOLEAN
    );

    private static final double GRAVITY = 0.045D;

    private static final int GRAVITY_RAMP_TICKS = 15;

    private static final int TICKET_RADIUS = 3;

    private static final int LEAD_CHUNKS = 4;

    private static final int MAXIMUM_HOLD_TICKS = 60;

    private double travelled;

    private int fallingTicks;

    private int holdTicks;

    public TacticalOxygenNuke(EntityType<? extends TacticalOxygenNuke> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FALLING, false);
        builder.define(HOLDING, false);
    }

    @Override
    public double launchSpeed() {
        return CommonMod.getConfig().weapons.rocketSpeed;
    }

    @Override
    protected int lifetime() {
        return 400;
    }

    @Override
    protected void expire(ServerLevel level) {
        Detonation.nuke(level, this, getOwner(), center());
    }

    @Override
    protected void travel() {
        if (level() instanceof ServerLevel server) {
            entityData.set(HOLDING, !isPathReady(server));
            if (entityData.get(HOLDING)) {
                if (++holdTicks > MAXIMUM_HOLD_TICKS) {
                    expire(server);
                    discard();
                }
                return;
            }
            holdTicks = 0;
        } else if (entityData.get(HOLDING)) {
            return;
        }
        if (entityData.get(FALLING)) {
            var ramp = Math.min(1D, ++fallingTicks / (double) GRAVITY_RAMP_TICKS);
            setDeltaMovement(getDeltaMovement().add(0D, -GRAVITY * ramp, 0D));
        }
        var before = position();
        super.travel();
        if (level().isClientSide || isRemoved()) {
            return;
        }
        LightSources.flash(this);
        travelled += position().distanceTo(before);
        if (travelled >= CommonMod.getConfig().weapons.rocketFlatRange) {
            entityData.set(FALLING, true);
        }
    }

    private boolean isPathReady(ServerLevel level) {
        var motion = getDeltaMovement();
        var heading = new Vec3(motion.x, 0D, motion.z).normalize();
        for (var step = 0; step <= LEAD_CHUNKS; step++) {
            var ahead = new ChunkPos(BlockPos.containing(position().add(heading.scale(step * 16D))));
            level.getChunkSource().addRegionTicket(CHUNK_TICKET, ahead, TICKET_RADIUS, ahead);
        }
        return level.isPositionEntityTicking(BlockPos.containing(position().add(motion)));
    }

    @Override
    protected void onHit(@NotNull HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server) {
            Detonation.nuke(server, this, getOwner(), surface(result));
            discard();
        }
    }

    @Override
    protected void trail() {
        var motion = getDeltaMovement();
        for (var step = 0; step < 4; step++) {
            var back = center().add(motion.scale(-(step / 4D) - 0.3D));
            level().addParticle(
                ParticleTypes.FLAME,
                true,
                back.x,
                back.y,
                back.z,
                -motion.x * 0.05D,
                -motion.y * 0.05D,
                -motion.z * 0.05D
            );
            level().addParticle(
                ParticleTypes.LARGE_SMOKE,
                true,
                back.x,
                back.y,
                back.z,
                random.nextGaussian() * 0.01D,
                0.01D,
                random.nextGaussian() * 0.01D
            );
        }
    }
}
