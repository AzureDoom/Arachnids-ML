package mod.azure.arachnids.weapon;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.network.ReloadStatusPayload;
import mod.azure.arachnids.registry.ItemRegistry;
import mod.azure.arachnids.services.ArachnidsServices;
import mod.azure.arachnids.util.LightSources;

public final class WeaponActions {

    public static final int BASH_COOLDOWN = 16;

    public static final int BASH_RECOVERY = 8;

    public static final int GRENADE_COOLDOWN = 22;

    public static final int MODE_COOLDOWN = 6;

    private static final double FIRE_TIMING_TOLERANCE = 1D;

    private static final double BASH_REACH = 3D;

    private WeaponActions() {}

    public static void tryFire(ServerPlayer player) {
        var stats = usable(player);
        if (stats == null) {
            return;
        }
        var stack = player.getMainHandItem();
        var level = player.serverLevel();
        var shooter = ShooterState.of(player);
        var now = level.getGameTime();
        if (
            shooter.isReloading() || now < shooter.drawReadyTick || now + FIRE_TIMING_TOLERANCE < shooter.nextShotTick
        ) {
            return;
        }
        var aiming = Guns.isAiming(player);
        var loaded = Guns.loaded(stack, stats);
        if (loaded <= 0) {
            dryFire(player, stack, shooter, now, aiming);
            return;
        }
        Guns.setLoaded(stack, stats, loaded - 1);
        shooter.nextShotTick = Math.max(shooter.nextShotTick, now) + stats.interval();
        shooter.lastShotTick = now;
        var cone = SpreadModel.coneDegrees(player, stats, shooter.bloom, aiming, Guns.usesScope(stack));
        if (stats.shot() == ShotType.BULLET) {
            HitscanResolver.fire(level, player, stats, cone, aiming);
        } else {
            ProjectileLauncher.fire(level, player, stats, cone, aiming);
        }
        shooter.bloom = Math.min(stats.accuracy().maxBloom(), shooter.bloom + stats.accuracy().bloomPerShot());
        LightSources.flash(player);
        playSound(
            player,
            stats.fireSound().get(),
            stats.shot() == ShotType.NUKE ? 1.4F : 0.8F,
            1F + (player.getRandom().nextFloat() - 0.5F) * 0.08F
        );
        if (stats.shot() == ShotType.FLARE) {
            WeaponAnimations.flareFire(player, stack, aiming);
            if (!hasFlareAvailable(player, stack, stats)) {
                Guns.setFlareMode(stack, false);
            }
        } else {
            WeaponAnimations.fire(player, stack, aiming);
        }
    }

    private static void dryFire(
        ServerPlayer player,
        ItemStack stack,
        ShooterState shooter,
        long now,
        boolean aiming
    ) {
        if (now >= shooter.nextDryFireTick) {
            shooter.nextDryFireTick = now + 6;
            playSound(player, SoundEvents.COMPARATOR_CLICK, 0.4F, 1.3F);
            WeaponAnimations.dryFire(player, stack, aiming);
        }
        if (CommonMod.getConfig().weapons.autoReloadOnEmpty) {
            tryReload(player);
        }
    }

    public static void tryReload(ServerPlayer player) {
        var stats = usable(player);
        if (stats == null) {
            return;
        }
        var stack = player.getMainHandItem();
        var shooter = ShooterState.of(player);
        var now = player.serverLevel().getGameTime();
        if (shooter.isReloading() || now < shooter.drawReadyTick || now < shooter.nextShotTick) {
            return;
        }
        var missing = stats.magazineSize().getAsInt() - Guns.loaded(stack, stats);
        if (missing <= 0 || !AmmoInventory.has(player, stats.ammo().get())) {
            return;
        }
        var flare = stats.shot() == ShotType.FLARE;
        shooter.startReload(now + stats.reloadTicks(), player.getInventory().selected, stack.getItem(), flare);
        if (flare) {
            WeaponAnimations.flareReload(player, stack);
        } else {
            WeaponAnimations.reload(player, stack);
        }
        playSound(player, stats.reloadSound().get(), 1F, 1F);
        sendReload(player, stats.reloadTicks());
    }

    private static void tickReload(ServerPlayer player, ShooterState shooter, long now) {
        var stack = player.getMainHandItem();
        var stats = Guns.stats(stack);
        if (
            stats == null
                || !player.isAlive()
                || player.getInventory().selected != shooter.reloadSlot
                || stack.getItem() != shooter.reloadItem
                || (stats.shot() == ShotType.FLARE) != shooter.reloadingFlare
        ) {
            cancelReload(player, shooter);
            return;
        }
        if (now < shooter.reloadDoneTick) {
            return;
        }
        var loaded = Guns.loaded(stack, stats);
        var taken = AmmoInventory.take(player, stats.ammo().get(), stats.magazineSize().getAsInt() - loaded);
        Guns.setLoaded(stack, stats, loaded + taken);
        playSound(player, SoundEvents.COMPARATOR_CLICK, 0.5F, 0.8F);
        cancelReload(player, shooter);
        if (shooter.aiming) {
            WeaponAnimations.aim(player, stack, true);
        }
    }

    private static void cancelReload(ServerPlayer player, ShooterState shooter) {
        shooter.clearReload();
        sendReload(player, 0);
    }

    public static void tryCycleMode(ServerPlayer player) {
        var stack = player.getMainHandItem();
        var primary = usable(player) == null ? null : Guns.primary(stack);
        if (primary == null || primary.flareLauncher() == null) {
            return;
        }
        var shooter = ShooterState.of(player);
        var now = player.serverLevel().getGameTime();
        if (now < shooter.nextModeTick || now < shooter.drawReadyTick) {
            return;
        }
        shooter.nextModeTick = now + MODE_COOLDOWN;
        var flares = !Guns.isFlareMode(stack);
        if (flares && !hasFlareAvailable(player, stack, primary.flareLauncher())) {
            player.displayClientMessage(Component.translatable("message.arachnids.no_flares"), true);
            playSound(player, SoundEvents.COMPARATOR_CLICK, 0.4F, 0.6F);
            return;
        }
        if (shooter.isReloading()) {
            cancelReload(player, shooter);
            WeaponAnimations.aim(player, stack, shooter.aiming);
        }
        Guns.setFlareMode(stack, flares);
        player.displayClientMessage(
            Component.translatable(flares ? "message.arachnids.mode.flare" : "message.arachnids.mode.rifle"),
            true
        );
        playSound(player, SoundEvents.COMPARATOR_CLICK, 0.5F, flares ? 1.6F : 1.2F);
        if (flares && Guns.loaded(stack, primary.flareLauncher()) <= 0) {
            tryReload(player);
        }
    }

    private static boolean hasFlareAvailable(ServerPlayer player, ItemStack stack, GunStats launcher) {
        return Guns.loaded(stack, launcher) > 0 || AmmoInventory.has(player, launcher.ammo().get());
    }

    public static void tryMelee(ServerPlayer player) {
        if (usable(player) == null) {
            return;
        }
        var shooter = ShooterState.of(player);
        var now = player.serverLevel().getGameTime();
        if (now < shooter.drawReadyTick || now < shooter.nextBashTick) {
            return;
        }
        if (shooter.isReloading()) {
            cancelReload(player, shooter);
        }
        shooter.nextBashTick = now + BASH_COOLDOWN;
        shooter.nextShotTick = Math.max(shooter.nextShotTick, now + BASH_RECOVERY);
        WeaponAnimations.bash(player, player.getMainHandItem());
        player.swing(InteractionHand.MAIN_HAND, false);
        playSound(player, SoundEvents.PLAYER_ATTACK_WEAK, 0.9F, 0.9F);
        var target = Targeting.inCone(player, BASH_REACH, 30D);
        if (target == null) {
            return;
        }
        if (target.hurt(player.damageSources().playerAttack(player), CommonMod.getConfig().weapons.bashDamage)) {
            var look = player.getLookAngle();
            target.knockback(0.5D, -look.x, -look.z);
            player.setLastHurtMob(target);
            playSound(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 0.85F);
        }
    }

    public static void tryThrowGrenade(ServerPlayer player) {
        var shooter = ShooterState.of(player);
        var now = player.serverLevel().getGameTime();
        if (!player.isAlive() || player.isSpectator() || now < shooter.nextGrenadeTick) {
            return;
        }
        if (AmmoInventory.take(player, ItemRegistry.MX90_GRENADE.get(), 1) <= 0) {
            return;
        }
        shooter.nextGrenadeTick = now + GRENADE_COOLDOWN;
        shooter.nextShotTick = Math.max(shooter.nextShotTick, now + BASH_RECOVERY);
        player.swing(InteractionHand.OFF_HAND, true);
        ProjectileLauncher.throwGrenade(player.serverLevel(), player);
    }

    public static void tick(ServerPlayer player) {
        var shooter = ShooterState.of(player);
        var now = player.serverLevel().getGameTime();
        trackDraw(player, shooter, now);
        if (shooter.isReloading()) {
            tickReload(player, shooter, now);
        }
        if (shooter.bloom > 0F && now - shooter.lastShotTick > 2) {
            shooter.bloom = Math.max(0F, shooter.bloom - 0.3F);
        }
        trackAim(player, shooter);
    }

    private static void trackAim(ServerPlayer player, ShooterState shooter) {
        var aiming = Guns.isAiming(player);
        if (aiming == shooter.aiming) {
            return;
        }
        shooter.aiming = aiming;
        if (!shooter.isReloading() && Guns.isGun(player.getMainHandItem())) {
            WeaponAnimations.aim(player, player.getMainHandItem(), aiming);
        }
    }

    private static void trackDraw(ServerPlayer player, ShooterState shooter, long now) {
        var selected = player.getInventory().selected;
        var stack = player.getMainHandItem();
        if (selected == shooter.lastSelectedSlot && stack.getItem() == shooter.lastHeldItem) {
            return;
        }
        shooter.lastSelectedSlot = selected;
        shooter.lastHeldItem = stack.getItem();
        shooter.aiming = false;
        shooter.bloom = 0F;
        if (!Guns.isGun(stack)) {
            return;
        }
        shooter.drawReadyTick = now + GunStats.DRAW_TICKS;
        shooter.nextShotTick = shooter.drawReadyTick;
        WeaponAnimations.draw(player, stack);
    }

    @Nullable
    private static GunStats usable(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() ? Guns.stats(player.getMainHandItem()) : null;
    }

    private static void sendReload(ServerPlayer player, int ticks) {
        ArachnidsServices.NETWORK.sendToPlayer(player, new ReloadStatusPayload(ticks));
    }

    private static void playSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.serverLevel()
            .playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                sound,
                SoundSource.PLAYERS,
                volume,
                pitch
            );
    }
}
