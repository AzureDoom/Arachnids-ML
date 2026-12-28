package mod.azure.arachnids.mob.tankerbug;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.colony.ColonyManager;

public final class TankerGround {

    private static final double HIVE_MARGIN = 3.0D;

    private static final double FOOTPRINT = 1.7D;

    private static final int GROUND_DEPTH = 4;

    private static final int MIN_DISTANCE = 10;

    private static final int EXTRA_DISTANCE = 12;

    private static final int SPOT_ATTEMPTS = 32;

    private static final int MAX_SLOPE = 2;

    private TankerGround() {}

    public static boolean canBurrowAt(TankerBug tanker, BlockPos pos) {
        var colony = ColonyManager.get().colonyOf(tanker);

        if (colony != null && !colony.isDisbanded() && !colony.getHive().isSolidGround(pos, HIVE_MARGIN)) {
            return false;
        }

        return isDiggable(tanker, pos);
    }

    public static @Nullable BlockPos findSpot(TankerBug tanker) {
        var colony = ColonyManager.get().colonyOf(tanker);

        if (colony == null || colony.isDisbanded()) {
            return null;
        }

        var level = tanker.level();
        var random = tanker.getRandom();
        var mouths = colony.getHive().openMouths();
        BlockPos nearest = null;

        for (var attempt = 0; attempt < SPOT_ATTEMPTS; attempt++) {
            var origin = mouths.isEmpty() ? colony.patrolCentre() : mouths.get(random.nextInt(mouths.size()));
            var angle = random.nextDouble() * Math.PI * 2.0D;
            var distance = MIN_DISTANCE + random.nextDouble() * EXTRA_DISTANCE;
            var x = origin.getX() + (int) Math.round(Math.cos(angle) * distance);
            var z = origin.getZ() + (int) Math.round(Math.sin(angle) * distance);

            if (!level.isLoaded(new BlockPos(x, origin.getY(), z))) {
                continue;
            }

            var spot = new BlockPos(x, surfaceAt(level, x + 0.5D, z + 0.5D), z);

            if (
                (nearest == null || spot.distSqr(tanker.blockPosition()) < nearest.distSqr(tanker.blockPosition()))
                    && canBurrowAt(tanker, spot)
                    && level.noCollision(
                        tanker,
                        tanker.getType().getSpawnAABB(x + 0.5D, spot.getY(), z + 0.5D)
                    )
            ) {
                nearest = spot;
            }
        }

        return nearest;
    }

    public static int surfaceAt(Level level, double x, double z) {
        var highest = level.getMinBuildHeight();

        for (var offsetX = -1; offsetX <= 1; offsetX++) {
            for (var offsetZ = -1; offsetZ <= 1; offsetZ++) {
                highest = Math.max(
                    highest,
                    level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Mth.floor(x + offsetX * FOOTPRINT),
                        Mth.floor(z + offsetZ * FOOTPRINT)
                    )
                );
            }
        }

        return highest;
    }

    private static boolean isDiggable(TankerBug tanker, BlockPos pos) {
        var level = tanker.level();

        for (var x = -1; x <= 1; x++) {
            for (var z = -1; z <= 1; z++) {
                if (!level.getFluidState(pos.offset(x, 0, z)).isEmpty()) {
                    return false;
                }

                for (var depth = MAX_SLOPE; depth <= GROUND_DEPTH; depth++) {
                    var below = pos.offset(x, -depth, z);

                    if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }
}
