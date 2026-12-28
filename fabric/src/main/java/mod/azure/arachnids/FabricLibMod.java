package mod.azure.arachnids;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;

import mod.azure.arachnids.colony.ColonyManager;
import mod.azure.arachnids.mob.brainbug.BrainBug;
import mod.azure.arachnids.mob.chariotbug.ChariotBug;
import mod.azure.arachnids.mob.fireflybug.FireflyBug;
import mod.azure.arachnids.mob.hopperbug.HopperBug;
import mod.azure.arachnids.mob.plasmabug.PlasmaBug;
import mod.azure.arachnids.mob.plasmawarrior.PlasmaWarriorBug;
import mod.azure.arachnids.mob.scorpionbug.ScorpionBug;
import mod.azure.arachnids.mob.tankerbug.TankerBug;
import mod.azure.arachnids.mob.tigerwarrior.TigerWarriorBug;
import mod.azure.arachnids.mob.warriorbug.WarriorBug;
import mod.azure.arachnids.mob.worker.WorkerBug;
import mod.azure.arachnids.network.NukeBlastPayload;
import mod.azure.arachnids.network.ReloadStatusPayload;
import mod.azure.arachnids.network.WeaponActionPayload;
import mod.azure.arachnids.registry.EntityRegistry;
import mod.azure.arachnids.registry.ItemRegistry;
import mod.azure.arachnids.util.ModTags;
import mod.azure.arachnids.util.SpawnUtils;
import mod.azure.arachnids.weapon.WeaponActions;

public final class FabricLibMod implements ModInitializer {

    @Override
    public void onInitialize() {
        CommonMod.initRegistries();
        ItemRegistry.registerAnimationIdentities();
        registerNetworking();
        Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            CommonMod.modResource("mobile_infantry"),
            FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.arachnids.mobile_infantry"))
                .icon(() -> new ItemStack(ItemRegistry.MORITA_MK1.get()))
                .displayItems((parameters, output) -> ItemRegistry.addWeapons(output::accept))
                .build()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.WARRIORBUG.get(),
            WarriorBug.createMobAttributes()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.WORKERBUG.get(),
            WorkerBug.createMobAttributes()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.HOPPERBUG.get(),
            HopperBug.createMobAttributes()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.CHARIOTBUG.get(),
            ChariotBug.createMobAttributes()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.BRAINBUG.get(),
            BrainBug.createMobAttributes()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.TANKERBUG.get(),
            TankerBug.createMobAttributes()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.SCORPIONBUG.get(),
            ScorpionBug.createMobAttributes()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.PLASMABUG.get(),
            PlasmaBug.createMobAttributes()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.TIGER_WARRIOR.get(),
            TigerWarriorBug.createMobAttributes()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.PLASMA_WARRIOR.get(),
            PlasmaWarriorBug.createMobAttributes()
        );
        FabricDefaultAttributeRegistry.register(
            EntityRegistry.FIREFLY.get(),
            FireflyBug.createMobAttributes()
        );
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> {
            entries.accept(ItemRegistry.WARRIOR_SPAWN_EGG.get());
            entries.accept(ItemRegistry.TIGER_WARRIOR_SPAWN_EGG.get());
            entries.accept(ItemRegistry.PLASMA_WARRIOR_SPAWN_EGG.get());
            entries.accept(ItemRegistry.WORKER_SPAWN_EGG.get());
            entries.accept(ItemRegistry.HOPPER_SPAWN_EGG.get());
            entries.accept(ItemRegistry.FIREFLY_SPAWN_EGG.get());
            entries.accept(ItemRegistry.PLASMA_SPAWN_EGG.get());
            entries.accept(ItemRegistry.SCORPION_SPAWN_EGG.get());
            entries.accept(ItemRegistry.TANKER_SPAWN_EGG.get());
            entries.accept(ItemRegistry.CHARIOT_SPAWN_EGG.get());
            entries.accept(ItemRegistry.BRAIN_SPAWN_EGG.get());
        });
        ServerTickEvents.END_WORLD_TICK.register(serverLevel -> {
            ColonyManager.get().tick(serverLevel);
            serverLevel.players().forEach(WeaponActions::tick);
        });
        SpawnPlacements.register(
            EntityRegistry.WORKERBUG.get(),
            SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (entityType, world, reason, pos, random) -> SpawnUtils.isDesertSpawn(world, pos)
        );
        BiomeModifications.addSpawn(
            BiomeSelectors.tag(ModTags.SPAWN_ARACHNIDS),
            MobCategory.MONSTER,
            EntityRegistry.WORKERBUG.get(),
            20,
            1,
            4
        );
        SpawnPlacements.register(
            EntityRegistry.WARRIORBUG.get(),
            SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (entityType, world, reason, pos, random) -> SpawnUtils.isDesertSpawn(world, pos)
        );
        BiomeModifications.addSpawn(
            BiomeSelectors.tag(ModTags.SPAWN_ARACHNIDS),
            MobCategory.MONSTER,
            EntityRegistry.WARRIORBUG.get(),
            20,
            1,
            4
        );
        SpawnPlacements.register(
            EntityRegistry.HOPPERBUG.get(),
            SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (entityType, world, reason, pos, random) -> SpawnUtils.isDesertSpawn(world, pos)
        );
        SpawnPlacements.register(
            EntityRegistry.PLASMABUG.get(),
            SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (entityType, world, reason, pos, random) -> SpawnUtils.isDesertSpawn(world, pos)
        );
        SpawnPlacements.register(
            EntityRegistry.SCORPIONBUG.get(),
            SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (entityType, world, reason, pos, random) -> SpawnUtils.isDesertSpawn(world, pos)
        );
        SpawnPlacements.register(
            EntityRegistry.TANKERBUG.get(),
            SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (entityType, world, reason, pos, random) -> SpawnUtils.isDesertSpawn(world, pos)
        );
        BiomeModifications.addSpawn(
            BiomeSelectors.tag(ModTags.SPAWN_ARACHNIDS),
            MobCategory.MONSTER,
            EntityRegistry.HOPPERBUG.get(),
            20,
            1,
            4
        );
        SpawnPlacements.register(
            EntityRegistry.BRAINBUG.get(),
            SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (entityType, world, reason, pos, random) -> SpawnUtils.isDesertSpawn(world, pos)
        );
        BiomeModifications.addSpawn(
            BiomeSelectors.tag(ModTags.SPAWN_ARACHNIDS),
            MobCategory.MONSTER,
            EntityRegistry.BRAINBUG.get(),
            15,
            1,
            1
        );
        SpawnPlacements.register(
            EntityRegistry.TIGER_WARRIOR.get(),
            SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (entityType, world, reason, pos, random) -> SpawnUtils.isDesertSpawn(world, pos)
        );
        BiomeModifications.addSpawn(
            BiomeSelectors.tag(ModTags.SPAWN_ARACHNIDS),
            MobCategory.MONSTER,
            EntityRegistry.TIGER_WARRIOR.get(),
            5,
            1,
            1
        );
        SpawnPlacements.register(
            EntityRegistry.PLASMA_WARRIOR.get(),
            SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (entityType, world, reason, pos, random) -> SpawnUtils.isDesertSpawn(world, pos)
        );
        BiomeModifications.addSpawn(
            BiomeSelectors.tag(ModTags.SPAWN_ARACHNIDS),
            MobCategory.MONSTER,
            EntityRegistry.PLASMA_WARRIOR.get(),
            5,
            1,
            2
        );
        SpawnPlacements.register(
            EntityRegistry.FIREFLY.get(),
            SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (entityType, world, reason, pos, random) -> SpawnUtils.isDesertSpawn(world, pos)
        );
        BiomeModifications.addSpawn(
            BiomeSelectors.tag(ModTags.SPAWN_ARACHNIDS),
            MobCategory.MONSTER,
            EntityRegistry.FIREFLY.get(),
            7,
            1,
            2
        );
    }

    private static void registerNetworking() {
        PayloadTypeRegistry.playC2S().register(WeaponActionPayload.TYPE, WeaponActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ReloadStatusPayload.TYPE, ReloadStatusPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(NukeBlastPayload.TYPE, NukeBlastPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(
            WeaponActionPayload.TYPE,
            (payload, context) -> payload.handle(context.player())
        );
    }
}
