package mod.azure.arachnids.client.weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.network.WeaponActionPayload;
import mod.azure.arachnids.registry.ItemRegistry;
import mod.azure.arachnids.services.ArachnidsServices;
import mod.azure.arachnids.weapon.AmmoInventory;
import mod.azure.arachnids.weapon.FireMode;
import mod.azure.arachnids.weapon.GunStats;
import mod.azure.arachnids.weapon.Guns;
import mod.azure.arachnids.weapon.WeaponActions;

public final class WeaponInputHandler {

    private static int lastSelectedSlot = -1;

    @Nullable
    private static Item lastHeldItem;

    private WeaponInputHandler() {}

    public static void tick(Minecraft minecraft) {
        var player = minecraft.player;
        if (player == null || minecraft.level == null) {
            ClientWeaponState.reset();
            lastSelectedSlot = -1;
            lastHeldItem = null;
            return;
        }
        var now = ClientWeaponState.now();
        trackDraw(player, now);
        ClientWeaponState.tickAim(Guns.isAiming(player) && !ClientWeaponState.isReloading());
        ClientWeaponState.tickBloom(now);

        var stats = Guns.stats(player.getMainHandItem());
        var inGame = minecraft.screen == null && minecraft.mouseHandler.isMouseGrabbed() && !player.isSpectator();
        while (WeaponKeyMappings.THROW_GRENADE.consumeClick()) {
            if (inGame && AmmoInventory.has(player, ItemRegistry.MX90_GRENADE.get())) {
                send(WeaponActionPayload.Action.THROW_GRENADE);
            }
        }
        while (WeaponKeyMappings.RELOAD.consumeClick()) {
            if (inGame && stats != null && !ClientWeaponState.isReloading()) {
                send(WeaponActionPayload.Action.RELOAD);
            }
        }
        while (WeaponKeyMappings.CYCLE_MODE.consumeClick()) {
            if (inGame && stats != null) {
                send(WeaponActionPayload.Action.CYCLE_MODE);
            }
        }
        while (WeaponKeyMappings.MELEE.consumeClick()) {
            if (inGame && stats != null && ClientWeaponState.canBash(now)) {
                ClientWeaponState.onBash(now, WeaponActions.BASH_COOLDOWN, WeaponActions.BASH_RECOVERY);
                send(WeaponActionPayload.Action.MELEE);
            }
        }
        if (stats == null) {
            return;
        }
        var attack = minecraft.options.keyAttack;
        var clicked = false;
        while (attack.consumeClick()) {
            clicked = true;
        }
        if (inGame) {
            fire(player, stats, now, clicked, attack.isDown());
        }
    }

    private static void fire(LocalPlayer player, GunStats stats, double now, boolean clicked, boolean held) {
        if (clicked) {
            ClientWeaponState.bufferShot(now);
        }
        if (!ClientWeaponState.canShoot(now)) {
            return;
        }
        var wanted = ClientWeaponState.consumeBufferedShot(now);
        if (stats.mode() == FireMode.AUTOMATIC) {
            wanted |= held;
        }
        if (!wanted) {
            return;
        }
        var loaded = Guns.loaded(player.getMainHandItem(), stats) > 0;
        ClientWeaponState.onShot(now, stats, loaded);
        if (loaded) {
            RecoilHandler.kick(stats.recoil(), Guns.isAiming(player), player.getRandom());
        }
        send(WeaponActionPayload.Action.FIRE);
    }

    private static void trackDraw(LocalPlayer player, double now) {
        var slot = player.getInventory().selected;
        var item = player.getMainHandItem().getItem();
        if (slot == lastSelectedSlot && item == lastHeldItem) {
            return;
        }
        lastSelectedSlot = slot;
        lastHeldItem = item;
        RecoilHandler.clear();
        if (Guns.isGun(player.getMainHandItem())) {
            ClientWeaponState.onDraw(now);
        } else {
            ClientWeaponState.reset();
        }
    }

    private static void send(WeaponActionPayload.Action action) {
        ArachnidsServices.NETWORK.sendToServer(new WeaponActionPayload(action));
    }
}
