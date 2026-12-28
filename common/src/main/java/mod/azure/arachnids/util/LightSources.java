package mod.azure.arachnids.util;

import mod.azure.azurelib.common.blocks.TickingLightEntity;
import mod.azure.azurelib.common.registry.AzureBlocksRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class LightSources {

    private static final int[] OFFSETS = { 0, 1, -1, 2, -2 };

    private LightSources() {}

    public static void flash(Entity entity) {
        var level = entity.level();
        var origin = BlockPos.containing(entity.getEyePosition());
        if (level.isClientSide || !level.isLoaded(origin)) {
            return;
        }
        for (var x : OFFSETS) {
            for (var y : OFFSETS) {
                for (var z : OFFSETS) {
                    if (light(level, origin.offset(x, y, z))) {
                        return;
                    }
                }
            }
        }
    }

    private static boolean light(Level level, BlockPos position) {
        if (!(level.getBlockEntity(position) instanceof TickingLightEntity)) {
            if (!level.getBlockState(position).isAir()) {
                return false;
            }
            level.setBlockAndUpdate(position, AzureBlocksRegistry.TICKING_LIGHT_BLOCK.get().defaultBlockState());
        }
        if (level.getBlockEntity(position) instanceof TickingLightEntity light) {
            light.refresh(0);
        }
        return true;
    }
}
