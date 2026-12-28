package mod.azure.arachnids.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

import java.util.function.Supplier;

import mod.azure.arachnids.block.FlareLightBlock;
import mod.azure.arachnids.services.ArachnidsServices;

public final class BlockRegistry {

    public static final Supplier<FlareLightBlock> FLARE_LIGHT = registerBlock("flare_light", FlareLightBlock::new);

    private BlockRegistry() {}

    private static <T extends Block> Supplier<T> registerBlock(String name, Supplier<T> block) {
        return ArachnidsServices.COMMON_REGISTRY.register(BuiltInRegistries.BLOCK, name, block);
    }

    public static void initialize() {}
}
