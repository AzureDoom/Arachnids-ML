package mod.azure.arachnids.client.weapon;

import net.minecraft.client.Minecraft;

import mod.azure.arachnids.weapon.GunStats;

public final class ClientWeaponState {

    private static final double SHOT_ANIMATION_TICKS = 10D;

    private static final double BASH_ANIMATION_TICKS = 13D;

    private static final double SHOT_BUFFER_TICKS = 4D;

    private static final float AIM_BLEND_STEP = 0.25F;

    private static double nextShotTime = Double.NEGATIVE_INFINITY;

    private static double lastShotTime = Double.NEGATIVE_INFINITY;

    private static double bufferedShotUntil = Double.NEGATIVE_INFINITY;

    private static double drawReadyTime = Double.NEGATIVE_INFINITY;

    private static double nextBashTime = Double.NEGATIVE_INFINITY;

    private static double animationBusyUntil = Double.NEGATIVE_INFINITY;

    private static double reloadStartTime;

    private static int reloadTicks;

    private static float bloom;

    private static float aimBlend;

    private static float aimBlendO;

    private ClientWeaponState() {}

    public static float partialTick() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    public static double now() {
        var level = Minecraft.getInstance().level;
        return level == null ? 0D : level.getGameTime() + partialTick();
    }

    public static void tickAim(boolean aiming) {
        aimBlendO = aimBlend;
        aimBlend = Math.clamp(aimBlend + (aiming ? AIM_BLEND_STEP : -AIM_BLEND_STEP), 0F, 1F);
    }

    public static float aimBlend() {
        var progress = aimBlendO + (aimBlend - aimBlendO) * partialTick();
        return progress * progress * (3F - 2F * progress);
    }

    public static boolean isAnimationBusy(double now) {
        return now < animationBusyUntil;
    }

    private static void holdAnimation(double now, double ticks) {
        animationBusyUntil = Math.max(animationBusyUntil, now + ticks);
    }

    public static float shotAgeSeconds() {
        return (float) ((now() - lastShotTime) / 20D);
    }

    public static boolean canShoot(double now) {
        return !isReloading() && now >= nextShotTime && now >= drawReadyTime;
    }

    public static void onShot(double now, GunStats stats, boolean fired) {
        nextShotTime = Math.max(nextShotTime, now) + stats.interval();
        holdAnimation(now, Math.max(SHOT_ANIMATION_TICKS, stats.cycleTicks()));
        if (fired) {
            lastShotTime = now;
            bloom = Math.min(stats.accuracy().maxBloom(), bloom + stats.accuracy().bloomPerShot());
        }
    }

    public static void bufferShot(double now) {
        bufferedShotUntil = now + SHOT_BUFFER_TICKS;
    }

    public static boolean consumeBufferedShot(double now) {
        if (now > bufferedShotUntil) {
            return false;
        }
        bufferedShotUntil = Double.NEGATIVE_INFINITY;
        return true;
    }

    public static boolean canBash(double now) {
        return now >= nextBashTime && now >= drawReadyTime;
    }

    public static void onBash(double now, int cooldown, int recovery) {
        nextBashTime = now + cooldown;
        nextShotTime = Math.max(nextShotTime, now + recovery);
        bufferedShotUntil = Double.NEGATIVE_INFINITY;
        reloadTicks = 0;
        holdAnimation(now, BASH_ANIMATION_TICKS);
    }

    public static void onDraw(double now) {
        reset();
        drawReadyTime = now + GunStats.DRAW_TICKS;
        animationBusyUntil = drawReadyTime + 1D;
    }

    public static void tickBloom(double now) {
        if (bloom > 0F && now - lastShotTime > 2D) {
            bloom = Math.max(0F, bloom - 0.3F);
        }
    }

    public static float bloom() {
        return bloom;
    }

    public static boolean isReloading() {
        return reloadTicks > 0;
    }

    public static float reloadProgress() {
        return isReloading() ? (float) Math.clamp((now() - reloadStartTime) / reloadTicks, 0D, 1D) : -1F;
    }

    public static void onReloadStatus(int ticks) {
        reloadTicks = ticks;
        reloadStartTime = now();
        bufferedShotUntil = Double.NEGATIVE_INFINITY;
    }

    public static void reset() {
        nextShotTime = Double.NEGATIVE_INFINITY;
        lastShotTime = Double.NEGATIVE_INFINITY;
        bufferedShotUntil = Double.NEGATIVE_INFINITY;
        drawReadyTime = Double.NEGATIVE_INFINITY;
        nextBashTime = Double.NEGATIVE_INFINITY;
        animationBusyUntil = Double.NEGATIVE_INFINITY;
        reloadTicks = 0;
        bloom = 0F;
        aimBlend = 0F;
        aimBlendO = 0F;
    }
}
