package mod.azure.arachnids.client.weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.weapon.Guns;
import mod.azure.arachnids.weapon.WeaponAnimations;
import mod.azure.arachnids.weapon.WeaponAnimations.Locomotion;

public final class WeaponLocomotionDriver {

    private static final double MOVE_THRESHOLD_SQR = 0.0016D;

    private static final int SETTLE_TICKS = 2;

    private static Locomotion current = Locomotion.IDLE;

    private static Locomotion pending = Locomotion.IDLE;

    private static int pendingTicks;

    private static int trackedSlot = -1;

    @Nullable
    private static Item trackedItem;

    private WeaponLocomotionDriver() {}

    public static void tick(Minecraft minecraft) {
        var player = minecraft.player;
        if (player == null || minecraft.level == null) {
            reset();
            trackedItem = null;
            trackedSlot = -1;
            return;
        }
        var stack = player.getMainHandItem();
        var slot = player.getInventory().selected;
        if (slot != trackedSlot || stack.getItem() != trackedItem) {
            trackedSlot = slot;
            trackedItem = stack.getItem();
            reset();
        }
        if (!Guns.isGun(stack)) {
            reset();
            return;
        }
        var desired = settle(desired(player));
        if (
            Guns.isAiming(player)
                || ClientWeaponState.isReloading()
                || ClientWeaponState.isAnimationBusy(ClientWeaponState.now())
        ) {
            current = Locomotion.IDLE;
            return;
        }
        if (desired != current) {
            WeaponAnimations.locomotion(player, stack, desired);
            current = desired;
        }
    }

    private static Locomotion desired(LocalPlayer player) {
        var mover = player.getVehicle() != null ? player.getVehicle() : player;
        var motion = mover.getDeltaMovement();
        if (motion.x * motion.x + motion.z * motion.z < MOVE_THRESHOLD_SQR) {
            return Locomotion.IDLE;
        }
        if (mover.isSprinting()) {
            return Locomotion.SPRINT;
        }
        if (!mover.onGround() && !mover.isInWater() && current != Locomotion.IDLE) {
            return current;
        }
        return Locomotion.WALK;
    }

    private static Locomotion settle(Locomotion target) {
        if (target != pending) {
            pending = target;
            pendingTicks = 0;
        } else if (pendingTicks < SETTLE_TICKS) {
            pendingTicks++;
        }
        return pendingTicks >= SETTLE_TICKS ? pending : current;
    }

    private static void reset() {
        current = Locomotion.IDLE;
        pending = Locomotion.IDLE;
        pendingTicks = 0;
    }
}
