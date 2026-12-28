package mod.azure.arachnids.weapon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.network.NukeBlastPayload;
import mod.azure.arachnids.services.ArachnidsServices;

public final class Detonation {

    private static final double BLAST_VISIBLE_RANGE = 512D;

    private static final double NUKE_CORE = 0.4D;

    private static final float NUKE_COVER = 0.45F;

    private static final double GRENADE_CORE = 0.35D;

    private static final ExplosionDamageCalculator BLOCKS_ONLY = new ExplosionDamageCalculator() {

        @Override
        public boolean shouldDamageEntity(@NotNull Explosion explosion, @NotNull Entity entity) {
            return false;
        }

        @Override
        public float getKnockbackMultiplier(@NotNull Entity entity) {
            return 0F;
        }
    };

    private Detonation() {}

    public static void nuke(ServerLevel level, Entity rocket, @Nullable Entity owner, Vec3 at) {
        var config = CommonMod.getConfig().weapons;
        var radius = config.nukeBlastRadius;
        splash(level, rocket, owner, WeaponDamage.NUKE, config.nukeDamage, radius, NUKE_CORE, NUKE_COVER, 2.2D, at);
        breakBlocks(level, rocket, config.nukeExplosionPower, config.nukeBreaksBlocks, at);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 16F, 0.45F);
        level.playSound(
            null,
            at.x,
            at.y,
            at.z,
            SoundEvents.LIGHTNING_BOLT_THUNDER,
            SoundSource.BLOCKS,
            16F,
            0.55F
        );
        var payload = new NukeBlastPayload(at, radius);
        for (var player : level.players()) {
            if (player.distanceToSqr(at) < BLAST_VISIBLE_RANGE * BLAST_VISIBLE_RANGE) {
                ArachnidsServices.NETWORK.sendToPlayer(player, payload);
            }
        }
    }

    public static void grenade(ServerLevel level, Entity grenade, @Nullable Entity owner, Vec3 at) {
        var config = CommonMod.getConfig().weapons;
        splash(
            level,
            grenade,
            owner,
            WeaponDamage.GRENADE,
            config.grenadeDamage,
            config.grenadeBlastRadius,
            GRENADE_CORE,
            0F,
            1.1D,
            at
        );
        breakBlocks(level, grenade, config.grenadeExplosionPower, config.grenadeBreaksBlocks, at);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 40, 0.3D, 0.3D, 0.3D, 1.2D);
    }

    private static void breakBlocks(ServerLevel level, Entity source, float power, boolean breaks, Vec3 at) {
        level.explode(
            source,
            null,
            BLOCKS_ONLY,
            at.x,
            at.y,
            at.z,
            power,
            false,
            breaks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE
        );
    }

    private static void splash(
        ServerLevel level,
        Entity direct,
        @Nullable Entity owner,
        ResourceKey<DamageType> type,
        float damage,
        float radius,
        double core,
        float minimumExposure,
        double push,
        Vec3 at
    ) {
        if (radius <= 0F || damage <= 0F) {
            return;
        }
        var source = WeaponDamage.source(type, direct, owner);
        var area = new AABB(at, at).inflate(radius);
        for (var target : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            var distance = Math.sqrt(target.getBoundingBox().distanceToSqr(at));
            if (distance > radius || target.isSpectator()) {
                continue;
            }
            var inner = radius * core;
            var falloff = 1D - Math.clamp((distance - inner) / Math.max(0.01D, radius - inner), 0D, 1D);
            var exposure = distance < 0.2D
                ? 1F
                : Math.max(minimumExposure, Explosion.getSeenPercent(at, target));
            var strength = falloff * exposure;
            if (strength <= 0D) {
                continue;
            }
            target.hurt(source, (float) (damage * strength));
            shove(target, at, strength * push);
        }
    }

    private static void shove(LivingEntity target, Vec3 at, double strength) {
        var away = target.getBoundingBox().getCenter().subtract(at).normalize().scale(strength);
        target.push(away.x, Math.max(0.25D * strength, away.y * 0.6D), away.z);
        target.hurtMarked = true;
    }
}
