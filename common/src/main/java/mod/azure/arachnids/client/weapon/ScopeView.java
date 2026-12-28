package mod.azure.arachnids.client.weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

import mod.azure.arachnids.weapon.Guns;

public final class ScopeView {

    private static final float SCOPED_BLEND = 0.92F;

    private ScopeView() {}

    public static boolean isScoped() {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        return player != null
            && minecraft.options.getCameraType().isFirstPerson()
            && Guns.usesScope(player.getMainHandItem())
            && ClientWeaponState.aimBlend() >= SCOPED_BLEND;
    }

    public static float fieldOfView(float original) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || !minecraft.options.getCameraType().isFirstPerson()) {
            return original;
        }
        var stats = Guns.stats(player.getMainHandItem());
        if (stats == null) {
            return original;
        }
        return original * Mth.lerp(
            ClientWeaponState.aimBlend(),
            1F,
            Guns.aimZoom(player.getMainHandItem(), stats)
        );
    }
}
