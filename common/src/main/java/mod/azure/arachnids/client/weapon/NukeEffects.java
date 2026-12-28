package mod.azure.arachnids.client.weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import mod.azure.arachnids.client.fx.ScreenShake;
import mod.azure.arachnids.network.NukeBlastPayload;

public final class NukeEffects {

    private static final List<Blast> ACTIVE = new ArrayList<>();

    private static final int FLASH_TICKS = 30;

    private static final int FIREBALL_TICKS = 14;

    private static final int CLOUD_TICKS = 60;

    private static final double FLASH_RANGE = 256D;

    private static final double SHAKE_RANGE = 160D;

    @Nullable
    private static ClientLevel activeLevel;

    private static float flash;

    private NukeEffects() {}

    private static final class Blast {

        private final Vec3 center;

        private final float radius;

        private int age;

        private Blast(Vec3 center, float radius) {
            this.center = center;
            this.radius = Math.max(3F, radius);
        }
    }

    public static void detonate(NukeBlastPayload payload) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        syncLevel(level);
        ACTIVE.add(new Blast(payload.position(), payload.radius()));
        ScreenShake.addAt(payload.position(), 1.4F, 50, SHAKE_RANGE);
    }

    public static void tick(Minecraft minecraft) {
        syncLevel(minecraft.level);
        if (minecraft.level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        flash = 0F;
        var eye = minecraft.player.getEyePosition();
        var iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            var blast = iterator.next();
            if (blast.age < FLASH_TICKS) {
                var strength = Math.clamp(1D - eye.distanceTo(blast.center) / FLASH_RANGE, 0D, 1D);
                var fade = 1F - blast.age / (float) FLASH_TICKS;
                flash = Math.max(flash, (float) strength * fade * fade);
            }
            spawn(minecraft.level, blast);
            if (++blast.age > CLOUD_TICKS) {
                iterator.remove();
            }
        }
    }

    private static void syncLevel(@Nullable ClientLevel level) {
        if (activeLevel != level) {
            ACTIVE.clear();
            flash = 0F;
            activeLevel = level;
        }
    }

    private static void spawn(ClientLevel level, Blast blast) {
        if (blast.age == 0) {
            burst(level, blast);
        }
        if (blast.age < FIREBALL_TICKS) {
            fireball(level, blast);
        }
        if (blast.age >= 4 && blast.age < CLOUD_TICKS) {
            stem(level, blast);
        }
        if (blast.age >= 14 && blast.age < 40 && blast.age % 2 == 0) {
            cap(level, blast);
        }
    }

    private static void burst(ClientLevel level, Blast blast) {
        var center = blast.center;
        particle(level, ParticleTypes.FLASH, center, Vec3.ZERO);
        for (var index = 0; index < 160; index++) {
            var angle = Mth.TWO_PI * index / 160F;
            var outward = new Vec3(Mth.cos(angle), 0D, Mth.sin(angle));
            var speed = blast.radius * (0.045D + level.random.nextDouble() * 0.03D);
            particle(
                level,
                ParticleTypes.CLOUD,
                center.add(outward.scale(1.5D)).add(0D, 0.4D + level.random.nextDouble() * 0.6D, 0D),
                outward.scale(speed)
            );
        }
        for (var index = 0; index < 70; index++) {
            particle(
                level,
                ParticleTypes.LAVA,
                center.add(random(level).scale(blast.radius * 0.35D)),
                Vec3.ZERO
            );
        }
    }

    private static void fireball(ClientLevel level, Blast blast) {
        var size = blast.radius * Math.min(0.75D, 0.2D + blast.age * 0.05D);
        var center = blast.center.add(0D, blast.age * 0.35D, 0D);
        for (var index = 0; index < 14; index++) {
            particle(level, ParticleTypes.EXPLOSION, center.add(random(level).scale(size)), Vec3.ZERO);
        }
        for (var index = 0; index < 45; index++) {
            var offset = random(level);
            particle(level, ParticleTypes.FLAME, center.add(offset.scale(size)), offset.scale(0.18D));
        }
    }

    private static void stem(ClientLevel level, Blast blast) {
        var height = Math.min(blast.radius * 1.5D, blast.age * 0.9D);
        for (var index = 0; index < 5; index++) {
            var rise = level.random.nextDouble();
            var width = blast.radius * (0.22D - 0.1D * rise);
            var offset = random(level);
            particle(
                level,
                index == 0 && blast.age < 30 ? ParticleTypes.FLAME : ParticleTypes.CAMPFIRE_COSY_SMOKE,
                blast.center.add(offset.x * width, rise * height, offset.z * width),
                new Vec3(offset.x * 0.01D, 0.09D + level.random.nextDouble() * 0.05D, offset.z * 0.01D)
            );
        }
    }

    private static void cap(ClientLevel level, Blast blast) {
        var height = blast.radius * (0.9D + blast.age * 0.018D);
        var ring = blast.radius * (0.2D + blast.age * 0.014D);
        for (var index = 0; index < 26; index++) {
            var angle = level.random.nextFloat() * Mth.TWO_PI;
            var outward = new Vec3(Mth.cos(angle), 0D, Mth.sin(angle));
            var spread = ring * (0.4D + level.random.nextDouble() * 0.6D);
            particle(
                level,
                ParticleTypes.CAMPFIRE_COSY_SMOKE,
                blast.center.add(outward.scale(spread)).add(0D, height + level.random.nextDouble() * 2.5D, 0D),
                outward.scale(0.05D).add(0D, 0.045D, 0D)
            );
        }
    }

    private static Vec3 random(ClientLevel level) {
        return new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian())
            .normalize()
            .scale(Math.cbrt(level.random.nextDouble()));
    }

    private static void particle(ClientLevel level, ParticleOptions options, Vec3 at, Vec3 velocity) {
        level.addParticle(options, true, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
    }

    public static void renderFlash(GuiGraphics graphics) {
        if (flash <= 0.01F) {
            return;
        }
        var alpha = Math.round(Math.clamp(flash, 0F, 1F) * 225F);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24 | 0xFFF6E0);
    }
}
