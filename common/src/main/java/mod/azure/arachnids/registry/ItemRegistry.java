package mod.azure.arachnids.registry;

import mod.azure.azurelib.common.animation.cache.AzIdentityRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.item.DescribedItem;
import mod.azure.arachnids.item.FragGrenadeItem;
import mod.azure.arachnids.item.GunItem;
import mod.azure.arachnids.item.MagazineItem;
import mod.azure.arachnids.services.ArachnidsServices;
import mod.azure.arachnids.weapon.FireMode;
import mod.azure.arachnids.weapon.GunStats;
import mod.azure.arachnids.weapon.GunStats.MuzzlePoint;
import mod.azure.arachnids.weapon.ShotType;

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

    public static final Supplier<SpawnEggItem> TIGER_WARRIOR_SPAWN_EGG = registerItem(
        "tiger_warrior_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.TIGER_WARRIOR,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    public static final Supplier<SpawnEggItem> PLASMA_WARRIOR_SPAWN_EGG = registerItem(
        "plasma_warrior_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.PLASMA_WARRIOR,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    public static final Supplier<SpawnEggItem> FIREFLY_SPAWN_EGG = registerItem(
        "firefly_spawn_egg",
        ArachnidsServices.COMMON_REGISTRY.makeSpawnEggFor(
            EntityRegistry.FIREFLY,
            0xFFFFFF,
            0xFFFFFF,
            new Item.Properties()
        )
    );

    public static final Supplier<Item> BULLET = registerItem("bullet", () -> new Item(new Item.Properties()));

    public static final Supplier<MagazineItem> CLIP = registerItem(
        "clip",
        () -> new MagazineItem(() -> CommonMod.getConfig().weapons.clipRounds)
    );

    public static final Supplier<Item> FLARE = registerItem(
        "flare",
        () -> new DescribedItem(new Item.Properties().stacksTo(16), "tooltip.arachnids.flare")
    );

    public static final Supplier<Item> TACTICAL_OXYGEN_NUKE = registerItem(
        "tactical_oxygen_nuke",
        () -> new DescribedItem(
            new Item.Properties().stacksTo(4).rarity(Rarity.RARE),
            "tooltip.arachnids.tactical_oxygen_nuke"
        )
    );

    public static final Supplier<FragGrenadeItem> MX90_GRENADE = registerItem("mx90_grenade", FragGrenadeItem::new);

    public static final Supplier<Item> MORITA_SCOPE = registerItem(
        "morita_scope",
        () -> new DescribedItem(new Item.Properties().stacksTo(16), "tooltip.arachnids.morita_scope")
    );

    public static final Supplier<GunItem> MORITA_MK1 = registerItem("morita_mk1", () -> new GunItem(moritaMk1()));

    public static final Supplier<GunItem> MORITA_MK2 = registerItem("morita_mk2", () -> new GunItem(moritaMk2()));

    public static final Supplier<GunItem> M55_ROCKET_LAUNCHER = registerItem(
        "m55_rocket_launcher",
        () -> new GunItem(m55())
    );

    public static final Supplier<ArmorItem> MI_HELMET = registerArmor("mi_helmet", ArmorItem.Type.HELMET);

    public static final Supplier<ArmorItem> MI_CHESTPLATE = registerArmor("mi_chestplate", ArmorItem.Type.CHESTPLATE);

    public static final Supplier<ArmorItem> MI_LEGGINGS = registerArmor("mi_leggings", ArmorItem.Type.LEGGINGS);

    public static final Supplier<ArmorItem> MI_BOOTS = registerArmor("mi_boots", ArmorItem.Type.BOOTS);

    public static final List<Supplier<GunItem>> GUNS = List.of(MORITA_MK1, MORITA_MK2, M55_ROCKET_LAUNCHER);

    private static GunStats moritaMk1() {
        return GunStats.builder("mar1", "morita_assault_rifle", ShotType.BULLET)
            .mode(FireMode.AUTOMATIC, 2D)
            .ammo(CLIP, () -> CommonMod.getConfig().weapons.clipRounds)
            .damage(
                () -> CommonMod.getConfig().weapons.moritaMk1Damage,
                () -> CommonMod.getConfig().weapons.moritaMk1ArmorPenetration,
                1.5F,
                128F
            )
            .accuracy(1.6F, 0.4F, 0.25F, 3F)
            .recoil(0.75F, 0.35F)
            .reload(44)
            .zoom(0.8F)
            .scope(0.35F)
            .muzzle(new MuzzlePoint(0.34F, -0.198F, 1.745F), new MuzzlePoint(0.0F, -0.155F, 1.5F))
            .sounds(SoundRegistry.MORITA_MK1_FIRE, SoundRegistry.CLIP_RELOAD)
            .flareLauncher(
                flareLauncher(
                    new MuzzlePoint(0.34F, -0.353F, 1.594F),
                    new MuzzlePoint(0.0F, -0.31F, 1.349F)
                )
            )
            .build();
    }

    private static GunStats moritaMk2() {
        return GunStats.builder("mar2", "morita_assault_rifle_2", ShotType.BULLET)
            .mode(FireMode.AUTOMATIC, 2.5D)
            .ammo(CLIP, () -> CommonMod.getConfig().weapons.clipRounds)
            .damage(
                () -> CommonMod.getConfig().weapons.moritaMk2Damage,
                () -> CommonMod.getConfig().weapons.moritaMk2ArmorPenetration,
                1.75F,
                160F
            )
            .accuracy(1.2F, 0.35F, 0.2F, 2.4F)
            .recoil(0.95F, 0.3F)
            .reload(44)
            .zoom(0.8F)
            .scope(0.22F)
            .muzzle(new MuzzlePoint(0.34F, -0.217F, 1.745F), new MuzzlePoint(0.0F, -0.14F, 1.5F))
            .sounds(SoundRegistry.MORITA_MK2_FIRE, SoundRegistry.CLIP_RELOAD)
            .flareLauncher(
                flareLauncher(
                    new MuzzlePoint(0.34F, -0.279F, 1.633F),
                    new MuzzlePoint(0.0F, -0.202F, 1.387F)
                )
            )
            .build();
    }

    private static GunStats flareLauncher(MuzzlePoint hip, MuzzlePoint aim) {
        return GunStats.builder("flare", "flare", ShotType.FLARE)
            .mode(FireMode.SEMI_AUTO, 14D)
            .ammo(FLARE, () -> 1)
            .storedIn(ComponentRegistry.LOADED_FLARES)
            .accuracy(0.6F, 0.4F, 0F, 0F)
            .recoil(2.4F, 0.4F)
            .reload(26)
            .zoom(0.85F)
            .muzzle(hip, aim)
            .flash(0xFF5038)
            .sounds(SoundRegistry.FLARE_FIRE, SoundRegistry.CLIP_RELOAD)
            .build();
    }

    private static GunStats m55() {
        return GunStats.builder("m55", "m55_rocket_launcher_loaded", ShotType.NUKE)
            .mode(FireMode.SEMI_AUTO, 20D)
            .ammo(TACTICAL_OXYGEN_NUKE, () -> 1)
            .accuracy(0.8F, 0.25F, 0F, 0F)
            .recoil(9F, 1.6F)
            .reload(70)
            .zoom(0.65F)
            .muzzle(new MuzzlePoint(0.42F, -0.135F, 1.625F), new MuzzlePoint(0.149F, -0.112F, 1.54F))
            .sounds(SoundRegistry.M55_FIRE, SoundRegistry.M55_RELOAD)
            .build();
    }

    public static void addWeapons(Consumer<ItemStack> tab) {
        GUNS.forEach(gun -> tab.accept(gun.get().loadedStack()));
        for (
            var item : List.<Supplier<? extends Item>>of(
                MX90_GRENADE,
                TACTICAL_OXYGEN_NUKE,
                CLIP,
                BULLET,
                FLARE,
                MORITA_SCOPE,
                MI_HELMET,
                MI_CHESTPLATE,
                MI_LEGGINGS,
                MI_BOOTS
            )
        ) {
            tab.accept(new ItemStack(item.get()));
        }
    }

    public static void registerAnimationIdentities() {
        GUNS.forEach(gun -> AzIdentityRegistry.register(gun.get()));
    }

    private static Supplier<ArmorItem> registerArmor(String name, ArmorItem.Type type) {
        return registerItem(
            name,
            () -> new ArmorItem(
                ArmorMaterialRegistry.MOBILE_INFANTRY,
                type,
                new Item.Properties().durability(
                    type.getDurability(ArmorMaterialRegistry.MOBILE_INFANTRY_DURABILITY)
                )
            )
        );
    }

    static <T extends Item> Supplier<T> registerItem(String itemName, Supplier<T> item) {
        return ArachnidsServices.COMMON_REGISTRY.register(BuiltInRegistries.ITEM, itemName, item);
    }

    public static void initialize() {}
}
