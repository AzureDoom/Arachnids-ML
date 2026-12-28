package mod.azure.arachnids.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import mod.azure.arachnids.entity.projectile.WeaponProjectile;
import mod.azure.arachnids.weapon.Guns;
import mod.azure.arachnids.weapon.Muzzle;

public final class MuzzleAlignment {

    private static final double HAND_FIELD_OF_VIEW = 70D;

    private static final double FADE_DISTANCE = 8D;

    private MuzzleAlignment() {}

    public static Vec3 offset(WeaponProjectile projectile, float partialTick) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (
            player == null
                || projectile.getOwner() != player
                || !minecraft.options.getCameraType().isFirstPerson()
        ) {
            return Vec3.ZERO;
        }
        var stats = Guns.primary(player.getMainHandItem());
        var distance = projectile.getPosition(partialTick).distanceTo(player.getEyePosition(partialTick));
        if (stats == null || distance >= FADE_DISTANCE) {
            return Vec3.ZERO;
        }
        var fov = minecraft.options.fov().get() * player.getFieldOfViewModifier();
        var stretch = Math.tan(Math.toRadians(fov * 0.5D)) / Math.tan(Math.toRadians(HAND_FIELD_OF_VIEW * 0.5D)) - 1D;
        var point = Guns.isAiming(player) ? stats.aimMuzzle() : stats.hipMuzzle();
        var fade = 1D - distance / FADE_DISTANCE;
        return Muzzle.offset(player, point.right(), point.up(), 0D).scale(stretch * fade);
    }
}
