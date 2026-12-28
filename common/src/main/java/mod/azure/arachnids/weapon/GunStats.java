package mod.azure.arachnids.weapon;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import mod.azure.arachnids.registry.ComponentRegistry;

public record GunStats(
    String model,
    String texture,
    FireMode mode,
    ShotType shot,
    Supplier<? extends Item> ammo,
    Supplier<DataComponentType<Integer>> loadedComponent,
    IntSupplier magazineSize,
    DoubleSupplier damage,
    DoubleSupplier penetration,
    float headshot,
    float range,
    double interval,
    Accuracy accuracy,
    Recoil recoil,
    int reloadTicks,
    float zoom,
    float scopeZoom,
    MuzzlePoint hipMuzzle,
    MuzzlePoint aimMuzzle,
    int flashColor,
    Supplier<SoundEvent> fireSound,
    Supplier<SoundEvent> reloadSound,
    @Nullable GunStats flareLauncher
) {

    public static final int DRAW_TICKS = 10;

    public record Accuracy(
        float spread,
        float aimMultiplier,
        float bloomPerShot,
        float maxBloom
    ) {}

    public record Recoil(
        float vertical,
        float horizontal
    ) {}

    public record MuzzlePoint(
        float right,
        float up,
        float forward
    ) {}

    public boolean scopable() {
        return scopeZoom > 0F;
    }

    public int cycleTicks() {
        return (int) Math.ceil(interval);
    }

    public static Builder builder(String model, String texture, ShotType shot) {
        return new Builder(model, texture, shot);
    }

    public static final class Builder {

        private final String model;

        private final String texture;

        private final ShotType shot;

        private FireMode mode = FireMode.SEMI_AUTO;

        private Supplier<? extends Item> ammo;

        private Supplier<DataComponentType<Integer>> loadedComponent = ComponentRegistry.LOADED_AMMO;

        private IntSupplier magazineSize = () -> 1;

        private DoubleSupplier damage = () -> 0D;

        private DoubleSupplier penetration = () -> 0D;

        private float headshot = 1F;

        private float range = 64F;

        private double interval = 5D;

        private Accuracy accuracy = new Accuracy(1F, 0.4F, 0F, 0F);

        private Recoil recoil = new Recoil(1F, 0.3F);

        private int reloadTicks = 30;

        private float zoom = 0.85F;

        private float scopeZoom;

        private MuzzlePoint hipMuzzle = new MuzzlePoint(0.25F, -0.2F, 0.9F);

        private MuzzlePoint aimMuzzle = new MuzzlePoint(0F, -0.1F, 0.9F);

        private int flashColor = 0xFFC060;

        private Supplier<SoundEvent> fireSound;

        private Supplier<SoundEvent> reloadSound;

        @Nullable
        private GunStats flareLauncher;

        private Builder(String model, String texture, ShotType shot) {
            this.model = model;
            this.texture = texture;
            this.shot = shot;
        }

        public Builder mode(FireMode mode, double interval) {
            this.mode = mode;
            this.interval = interval;
            return this;
        }

        public Builder ammo(Supplier<? extends Item> ammo, IntSupplier magazineSize) {
            this.ammo = ammo;
            this.magazineSize = magazineSize;
            return this;
        }

        public Builder storedIn(Supplier<DataComponentType<Integer>> loadedComponent) {
            this.loadedComponent = loadedComponent;
            return this;
        }

        public Builder damage(DoubleSupplier damage, DoubleSupplier penetration, float headshot, float range) {
            this.damage = damage;
            this.penetration = penetration;
            this.headshot = headshot;
            this.range = range;
            return this;
        }

        public Builder accuracy(float spread, float aimMultiplier, float bloomPerShot, float maxBloom) {
            this.accuracy = new Accuracy(spread, aimMultiplier, bloomPerShot, maxBloom);
            return this;
        }

        public Builder recoil(float vertical, float horizontal) {
            this.recoil = new Recoil(vertical, horizontal);
            return this;
        }

        public Builder reload(int ticks) {
            this.reloadTicks = ticks;
            return this;
        }

        public Builder zoom(float zoom) {
            this.zoom = zoom;
            return this;
        }

        public Builder scope(float zoom) {
            this.scopeZoom = zoom;
            return this;
        }

        public Builder muzzle(MuzzlePoint hip, MuzzlePoint aim) {
            this.hipMuzzle = hip;
            this.aimMuzzle = aim;
            return this;
        }

        public Builder flash(int color) {
            this.flashColor = color;
            return this;
        }

        public Builder sounds(Supplier<SoundEvent> fire, Supplier<SoundEvent> reload) {
            this.fireSound = fire;
            this.reloadSound = reload;
            return this;
        }

        public Builder flareLauncher(GunStats flareLauncher) {
            this.flareLauncher = flareLauncher;
            return this;
        }

        public GunStats build() {
            return new GunStats(
                model,
                texture,
                mode,
                shot,
                ammo,
                loadedComponent,
                magazineSize,
                damage,
                penetration,
                headshot,
                range,
                interval,
                accuracy,
                recoil,
                reloadTicks,
                zoom,
                scopeZoom,
                hipMuzzle,
                aimMuzzle,
                flashColor,
                fireSound,
                reloadSound,
                flareLauncher
            );
        }
    }
}
