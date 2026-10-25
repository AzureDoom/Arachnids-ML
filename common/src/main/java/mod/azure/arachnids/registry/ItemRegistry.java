package mod.azure.arachnids.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

import java.util.function.Supplier;

import mod.azure.arachnids.services.ArachnidsServices;

public class ItemRegistry {

    public static final Supplier<SpawnEggItem> WARRIOR_SPAWN_EGG = registerItem(
        "warrior_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.WARRIORBUG,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    public static final Supplier<SpawnEggItem> WORKER_SPAWN_EGG = registerItem(
        "worker_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.WORKERBUG,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    public static final Supplier<SpawnEggItem> HOPPER_SPAWN_EGG = registerItem(
        "hopper_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.HOPPERBUG,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    public static final Supplier<SpawnEggItem> CHARIOT_SPAWN_EGG = registerItem(
        "chariot_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.CHARIOTBUG,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    public static final Supplier<SpawnEggItem> BRAIN_SPAWN_EGG = registerItem(
        "brainbug_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.BRAINBUG,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    public static final Supplier<SpawnEggItem> PLASMA_SPAWN_EGG = registerItem(
        "plasma_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.PLASMABUG,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    public static final Supplier<SpawnEggItem> SCORPION_SPAWN_EGG = registerItem(
        "scorpion_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.SCORPIONBUG,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    public static final Supplier<SpawnEggItem> TANKER_SPAWN_EGG = registerItem(
        "tanker_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.TANKERBUG,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    static <T extends Item> Supplier<T> registerItem(String itemName, Supplier<T> item) {
        return ArachnidsServices.COMMON_REGISTRY.register(BuiltInRegistries.ITEM, itemName, item);
    }

    public static void initialize() {}
}
