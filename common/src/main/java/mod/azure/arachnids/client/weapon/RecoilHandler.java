package mod.azure.arachnids.client.weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;

import mod.azure.arachnids.weapon.GunStats;

public final class RecoilHandler {

    private static final float AIM_MULTIPLIER = 0.65F;

    private static float pendingPitch;

    private static float pendingYaw;

    private static long lastFrameNanos = -1L;

    private RecoilHandler() {}

    public static void kick(GunStats.Recoil recoil, boolean aiming, RandomSource random) {
        var multiplier = aiming ? AIM_MULTIPLIER : 1F;
        pendingPitch += recoil.vertical() * multiplier * (0.85F + random.nextFloat() * 0.3F);
        pendingYaw += recoil.horizontal() * multiplier * (random.nextFloat() * 2F - 1F);
    }

    public static void clear() {
        pendingPitch = 0F;
        pendingYaw = 0F;
    }

    public static void onFrame() {
        var now = System.nanoTime();
        var seconds = lastFrameNanos < 0L ? 0D : Math.min(0.1D, (now - lastFrameNanos) / 1.0E9);
        lastFrameNanos = now;
        if (pendingPitch == 0F && pendingYaw == 0F) {
            return;
        }
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || minecraft.isPaused()) {
            clear();
            return;
        }
        var fraction = (float) (1D - Math.exp(-30D * seconds));
        var pitchStep = pendingPitch * fraction;
        var yawStep = pendingYaw * fraction;
        pendingPitch -= pitchStep;
        pendingYaw -= yawStep;
        if (Math.abs(pendingPitch) < 0.001F && Math.abs(pendingYaw) < 0.001F) {
            clear();
        }
        player.turn(yawStep / 0.15D, -pitchStep / 0.15D);
    }
}
