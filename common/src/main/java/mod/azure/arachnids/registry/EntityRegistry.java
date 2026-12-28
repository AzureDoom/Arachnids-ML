package mod.azure.arachnids.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.function.Supplier;

import mod.azure.arachnids.entity.projectile.FlameTrail;
import mod.azure.arachnids.entity.projectile.FlareProjectile;
import mod.azure.arachnids.entity.projectile.FragGrenade;
import mod.azure.arachnids.entity.projectile.PlasmaArtilleryShell;
import mod.azure.arachnids.entity.projectile.ScorpionPlasmaBolt;
import mod.azure.arachnids.entity.projectile.TacticalOxygenNuke;
import mod.azure.arachnids.entity.projectile.WarriorPlasmaBall;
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
import mod.azure.arachnids.services.ArachnidsServices;
import mod.azure.arachnids.util.SilencedEntityTypeBuilder;

public class EntityRegistry {

    private EntityRegistry() {}

    public static final Supplier<EntityType<WarriorBug>> WARRIORBUG = registerEntity(
        "warrior",
        WarriorBug::new,
        MobCategory.MONSTER,
        2.3f,
        2.15F
    );

    public static final Supplier<EntityType<TigerWarriorBug>> TIGER_WARRIOR = registerEntity(
        "tiger_warrior",
        TigerWarriorBug::new,
        MobCategory.MONSTER,
        2.3f,
        2.15F
    );

    public static final Supplier<EntityType<PlasmaWarriorBug>> PLASMA_WARRIOR = registerEntity(
        "plasma_warrior",
        PlasmaWarriorBug::new,
        MobCategory.MONSTER,
        2.3f,
        2.15F
    );

    public static final Supplier<EntityType<WorkerBug>> WORKERBUG = registerEntity(
        "worker",
        WorkerBug::new,
        MobCategory.MONSTER,
        2.3f,
        2.15F
    );

    public static final Supplier<EntityType<HopperBug>> HOPPERBUG = registerEntity(
        "hopper",
        HopperBug::new,
        MobCategory.MONSTER,
        1.6f,
        1.15F
    );

    public static final Supplier<EntityType<FireflyBug>> FIREFLY = registerEntity(
        "firefly",
        FireflyBug::new,
        MobCategory.MONSTER,
        1.6f,
        1.15F
    );

    public static final Supplier<EntityType<ChariotBug>> CHARIOTBUG = registerEntity(
        "chariot",
        ChariotBug::new,
        MobCategory.MONSTER,
        1.1f,
        0.85F
    );

    public static final Supplier<EntityType<BrainBug>> BRAINBUG = registerEntity(
        "brainbug",
        BrainBug::new,
        MobCategory.MONSTER,
        3.6f,
        4.05F
    );

    public static final Supplier<EntityType<PlasmaBug>> PLASMABUG = registerEntity(
        "plasma",
        PlasmaBug::new,
        MobCategory.MONSTER,
        3.0f,
        2.6F
    );

    public static final Supplier<EntityType<ScorpionBug>> SCORPIONBUG = registerEntity(
        "scorpion",
        ScorpionBug::new,
        MobCategory.MONSTER,
        3.0f,
        2.4F
    );

    public static final Supplier<EntityType<TankerBug>> TANKERBUG = registerEntity(
        "tanker",
        TankerBug::new,
        MobCategory.MONSTER,
        3.5f,
        3.2F
    );

    public static final Supplier<EntityType<PlasmaArtilleryShell>> PLASMA_SHELL = registerProjectile(
        "plasma_shell",
        PlasmaArtilleryShell::new,
        0.9F,
        0.9F,
        10
    );

    public static final Supplier<EntityType<ScorpionPlasmaBolt>> SCORPION_BOLT = registerProjectile(
        "scorpion_bolt",
        ScorpionPlasmaBolt::new,
        0.5F,
        0.5F,
        8
    );

    public static final Supplier<EntityType<WarriorPlasmaBall>> WARRIOR_PLASMA = registerProjectile(
        "warrior_plasma",
        WarriorPlasmaBall::new,
        0.3F,
        0.3F,
        8
    );

    public static final Supplier<EntityType<TacticalOxygenNuke>> TACTICAL_OXYGEN_NUKE = registerProjectile(
        "tactical_oxygen_nuke",
        TacticalOxygenNuke::new,
        0.4F,
        0.4F,
        24
    );

    public static final Supplier<EntityType<FragGrenade>> FRAG_GRENADE = registerProjectile(
        "frag_grenade",
        FragGrenade::new,
        0.3F,
        0.3F,
        8
    );

    public static final Supplier<EntityType<FlameTrail>> FLAME_TRAIL = registerProjectile(
        "flame_trail",
        FlameTrail::new,
        1.2F,
        0.9F,
        8
    );

    public static final Supplier<EntityType<FlareProjectile>> FLARE = registerProjectile(
        "flare",
        FlareProjectile::new,
        0.25F,
        0.25F,
        24
    );

    /** Projectiles: MISC category, long tracking range and per-tick updates so arcs look smooth far away. */
    static <T extends Entity> Supplier<EntityType<T>> registerProjectile(
        String entityName,
        EntityType.EntityFactory<T> entity,
        float width,
        float height,
        int trackingRangeChunks
    ) {
        return ArachnidsServices.COMMON_REGISTRY.register(
            BuiltInRegistries.ENTITY_TYPE,
            entityName,
            () -> ((SilencedEntityTypeBuilder) EntityType.Builder.of(entity, MobCategory.MISC)
                .sized(width, height)
                .clientTrackingRange(trackingRangeChunks)
                .updateInterval(1)).buildWithoutDataFixerCheck()
        );
    }

    static <T extends Entity> Supplier<EntityType<T>> registerEntity(
        String entityName,
        EntityType.EntityFactory<T> entity,
        MobCategory mobCategory,
        float width,
        float height
    ) {
        return ArachnidsServices.COMMON_REGISTRY.register(
            BuiltInRegistries.ENTITY_TYPE,
            entityName,
            () -> create(entity, mobCategory, width, height).buildWithoutDataFixerCheck()
        );
    }

    static <T extends Entity> SilencedEntityTypeBuilder create(
        EntityType.EntityFactory<T> entity,
        MobCategory mobCategory,
        float width,
        float height
    ) {
        return (SilencedEntityTypeBuilder) EntityType.Builder.of(entity, mobCategory).sized(width, height);
    }

    public static void initialize() {}
}
