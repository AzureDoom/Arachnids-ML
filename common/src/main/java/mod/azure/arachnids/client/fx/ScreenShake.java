package mod.azure.arachnids.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class ScreenShake {

    private static float trauma;

    private static long endTime;

    private static long startTime;

    private static float startTrauma;

    private ScreenShake() {}

    public static void addAt(Vec3 origin, float intensity, int duration, double radius) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;

        if (player == null || minecraft.level == null || radius <= 0) {
            return;
        }

        var distance = player.position().distanceTo(origin);

        if (distance >= radius) {
            return;
        }

        var strength = intensity * (float) (1.0D - distance / radius);
        var now = minecraft.level.getGameTime();
        var current = current(now, 0);

        startTrauma = Math.min(2.5F, Math.max(current, 0) + strength);
        startTime = now;
        endTime = now + Math.max(1, duration);
        trauma = startTrauma;
    }

    private static float current(long now, float partialTick) {
        if (now >= endTime || endTime == startTime) {
            return 0;
        }

        var t = ((now - startTime) + partialTick) / (float) (endTime - startTime);
        return startTrauma * (1F - Mth.clamp(t, 0F, 1F));
    }

    public static float[] offsets(float partialTick) {
        var level = Minecraft.getInstance().level;

        if (level == null) {
            return null;
        }

        trauma = current(level.getGameTime(), partialTick);

        if (trauma <= 0.001F) {
            return null;
        }

        var time = (level.getGameTime() + partialTick) * 1.7F;
        var amount = trauma * trauma * 2.5F;
        var yaw = (Mth.sin(time * 1.9F) + Mth.sin(time * 3.7F) * 0.5F) * amount;
        var pitch = (Mth.cos(time * 2.3F) + Mth.sin(time * 4.1F) * 0.5F) * amount;
        return new float[] { yaw, pitch };
    }
}
