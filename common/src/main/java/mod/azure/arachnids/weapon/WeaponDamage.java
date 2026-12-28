package mod.azure.arachnids.weapon;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.CommonMod;

public final class WeaponDamage {

    public static final ResourceKey<DamageType> BULLET = key("bullet");

    public static final ResourceKey<DamageType> GRENADE = key("frag_grenade");

    public static final ResourceKey<DamageType> NUKE = key("tactical_oxygen_nuke");

    public static final ResourceKey<DamageType> FLARE = key("flare");

    private WeaponDamage() {}

    public static DamageSource source(ResourceKey<DamageType> type, Entity direct, @Nullable Entity owner) {
        return new DamageSource(holder(type, direct.level()), direct, owner);
    }

    public static DamageSource bullet(Entity shooter, float penetration) {
        return new PenetratingDamageSource(holder(BULLET, shooter.level()), shooter, shooter, penetration);
    }

    private static Holder<DamageType> holder(ResourceKey<DamageType> type, Level level) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type);
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, CommonMod.modResource(name));
    }
}
