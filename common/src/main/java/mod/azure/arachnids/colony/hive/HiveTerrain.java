package mod.azure.arachnids.colony.hive;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

import mod.azure.arachnids.util.ModTags;

public final class HiveTerrain {

    private static final int FLOOR_MARGIN = 6;

    private HiveTerrain() {}

    public static boolean isDiggable(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(ModTags.HIVE_DIGGABLE)
            && state.getDestroySpeed(level, pos) >= 0.0F
            && level.getBlockEntity(pos) == null;
    }

    public static boolean isOpen(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    public static boolean isBuildable(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos)
            && pos.getY() > level.getMinBuildHeight() + FLOOR_MARGIN
            && level.getFluidState(pos).isEmpty()
            && (isOpen(level, pos) || isDiggable(level, pos));
    }

    public static boolean canTunnelThrough(ServerLevel level, BlockPos node, HiveSection.Kind kind) {
        var reach = kind.radius();

        for (var y = 0; y < kind.height(); y++) {
            for (var x = -1; x <= 1; x++) {
                for (var z = -1; z <= 1; z++) {
                    if (!isBuildable(level, node.offset(x, y, z))) {
                        return false;
                    }
                }
            }
        }

        var checked = 0;
        var refused = 0;

        for (var y = -1; y <= kind.height(); y++) {
            for (var x = -reach; x <= reach; x++) {
                for (var z = -reach; z <= reach; z++) {
                    var pos = node.offset(x, y, z);

                    if (!level.isLoaded(pos) || !level.getFluidState(pos).isEmpty()) {
                        return false;
                    }

                    checked++;

                    if (!isBuildable(level, pos)) {
                        refused++;
                    }
                }
            }
        }

        return refused * 10 <= checked;
    }

    public static boolean canHollowOut(ServerLevel level, BlockPos center, HiveSection.Kind kind) {
        var reach = kind.radius() + 1;
        var checked = 0;
        var refused = 0;

        for (var x = -reach; x <= reach; x += 2) {
            for (var z = -reach; z <= reach; z += 2) {
                if (x * x + z * z > reach * reach) {
                    continue;
                }

                for (var y = -1; y <= kind.height(); y++) {
                    var pos = center.offset(x, y, z);

                    if (!level.isLoaded(pos) || !level.getFluidState(pos).isEmpty()) {
                        return false;
                    }

                    checked++;

                    if (!isBuildable(level, pos)) {
                        refused++;
                    }
                }
            }
        }

        return refused * 20 <= checked;
    }

    public static int depthBelowSurface(ServerLevel level, BlockPos pos) {
        return level.dimensionType().hasCeiling()
            ? Integer.MAX_VALUE
            : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - pos.getY();
    }
}
