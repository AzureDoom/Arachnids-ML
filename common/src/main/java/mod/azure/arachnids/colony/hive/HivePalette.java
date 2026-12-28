package mod.azure.arachnids.colony.hive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;

import mod.azure.arachnids.colony.ColonyBlockStore;
import mod.azure.arachnids.util.ModTags;

public final class HivePalette {

    private HivePalette() {}

    public static BlockState wall(BlockPos pos) {
        return pick(ModTags.HIVE_WALLS, pos);
    }

    public static BlockState floor(BlockPos pos) {
        return pick(ModTags.HIVE_FLOORS, pos);
    }

    public static BlockState spoil(ServerLevel level, BlockPos pos, ColonyBlockStore store) {
        var block = store.withdraw();

        if (block != null) {
            var state = block.defaultBlockState();

            if (state.isCollisionShapeFullBlock(level, pos)) {
                return state;
            }
        }

        return wall(pos);
    }

    public static BlockState glow() {
        return Blocks.GLOW_LICHEN.defaultBlockState()
            .setValue(MultifaceBlock.getFaceProperty(Direction.UP), true);
    }

    public static boolean isDecoration(BlockState state) {
        return state.is(Blocks.GLOW_LICHEN) || state.is(Blocks.BONE_BLOCK) || state.is(Blocks.SKELETON_SKULL);
    }

    public static float chance(BlockPos pos, int salt) {
        return (mix(pos.asLong() + salt * 0x9E3779B97F4A7C15L) >>> 40 & 0xFFFF) / 65536.0F;
    }

    private static BlockState pick(TagKey<Block> tag, BlockPos pos) {
        var blocks = BuiltInRegistries.BLOCK.getTag(tag);

        if (blocks.isEmpty() || blocks.get().size() == 0) {
            return Blocks.PACKED_MUD.defaultBlockState();
        }

        var set = blocks.get();
        var source = chance(pos, 1) < 0.3F ? pos : new BlockPos(pos.getX() >> 1, pos.getY() >> 1, pos.getZ() >> 1);
        return set.get((int) (chance(source, 2) * set.size())).value().defaultBlockState();
    }

    private static long mix(long value) {
        var hash = value;
        hash ^= hash >>> 33;
        hash *= 0xFF51AFD7ED558CCDL;
        hash ^= hash >>> 33;
        hash *= 0xC4CEB9FE1A85EC53L;
        hash ^= hash >>> 33;
        return hash;
    }
}
