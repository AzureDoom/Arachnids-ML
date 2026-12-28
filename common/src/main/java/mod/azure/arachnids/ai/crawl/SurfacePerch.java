package mod.azure.arachnids.ai.crawl;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

public final class SurfacePerch {

    private static final int ATTEMPTS = 6;

    private static final int MAX_DISTANCE = 12;

    private static final int MIN_HEIGHT = 3;

    private static final int MAX_HEIGHT = 7;

    private SurfacePerch() {}

    public static @Nullable BlockPos find(Mob mob) {
        var grid = new LevelSurfaceGrid(mob);
        var random = mob.getRandom();
        var turn = random.nextInt(4);

        for (var attempt = 0; attempt < ATTEMPTS; attempt++) {
            var side = SurfaceFace.NORTH + (turn + attempt) % 4;
            var x = Mth.floor(mob.getX());
            var y = Mth.floor(mob.getY()) + 1;
            var z = Mth.floor(mob.getZ());
            var shift = random.nextInt(7) - 3;

            if (SurfaceFace.stepX(side) == 0) {
                x += shift;
            } else {
                z += shift;
            }

            var perch = climb(grid, x, y, z, side, MIN_HEIGHT + random.nextInt(MAX_HEIGHT - MIN_HEIGHT + 1));

            if (perch != null) {
                return perch;
            }
        }

        return null;
    }

    private static @Nullable BlockPos climb(SurfaceGrid grid, int x, int y, int z, int side, int height) {
        if (!grid.isPassable(x, y, z)) {
            return null;
        }

        var stepX = SurfaceFace.stepX(side);
        var stepZ = SurfaceFace.stepZ(side);

        for (var distance = 0; grid.isPassable(x + stepX, y, z + stepZ); distance++) {
            if (distance >= MAX_DISTANCE) {
                return null;
            }

            x += stepX;
            z += stepZ;
        }

        var climbed = 0;

        while (climbed < height && grid.canAttach(x, y, z, side)) {
            if (grid.isPassable(x, y + 1, z)) {
                if (!grid.canAttach(x, y + 1, z, side)) {
                    break;
                }
            } else if (grid.canAttach(x - stepX, y + 1, z - stepZ, side)) {
                x -= stepX;
                z -= stepZ;
            } else {
                break;
            }

            y++;
            climbed++;
        }

        return climbed + 1 >= MIN_HEIGHT ? new BlockPos(x, y, z) : null;
    }
}
