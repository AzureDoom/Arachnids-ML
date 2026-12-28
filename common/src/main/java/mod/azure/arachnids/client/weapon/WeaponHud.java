package mod.azure.arachnids.client.weapon;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.registry.ItemRegistry;
import mod.azure.arachnids.weapon.AmmoInventory;
import mod.azure.arachnids.weapon.GunStats;
import mod.azure.arachnids.weapon.Guns;
import mod.azure.arachnids.weapon.SpreadModel;
import mod.azure.arachnids.weapon.Targeting;

public final class WeaponHud {

    private static final ResourceLocation SCOPE = CommonMod.modResource("textures/gui/morita_scope.png");

    private static final int PANEL = 0xA0262A1E;

    private static final int EDGE = 0xFF7F8463;

    private static final int TEXT = 0xFFF1EBD2;

    private static final int MUTED = 0xFFB4AE8C;

    private static final int FULL = 0xFFE0B45A;

    private static final int LOW = 0xFFE2553D;

    private static final int EMPTY = 0x60000000;

    private static final int FLARE = 0xFFFF6A4A;

    private static final int RETICLE = 0xD0F1EBD2;

    private static final int RETICLE_HOSTILE = 0xE0FF3B30;

    private static final int MARGIN = 8;

    private static final int WIDTH = 92;

    private static final int HEIGHT = 30;

    private static final int MAX_PIPS = 20;

    private static final double HOSTILE_CONE = 1.2D;

    private WeaponHud() {}

    public static boolean replacesCrosshair() {
        var minecraft = Minecraft.getInstance();
        return minecraft.player != null
            && minecraft.options.getCameraType().isFirstPerson()
            && Guns.isGun(minecraft.player.getMainHandItem());
    }

    public static void renderScope(GuiGraphics graphics) {
        if (!ScopeView.isScoped()) {
            return;
        }
        var width = graphics.guiWidth();
        var height = graphics.guiHeight();
        var size = Math.min(width, height);
        var left = (width - size) / 2;
        var top = (height - size) / 2;
        RenderSystem.enableBlend();
        graphics.blit(SCOPE, left, top, 0F, 0F, size, size, size, size);
        RenderSystem.disableBlend();
        graphics.fill(0, 0, left, height, 0xFF000000);
        graphics.fill(left + size, 0, width, height, 0xFF000000);
        graphics.fill(left, 0, left + size, top, 0xFF000000);
        graphics.fill(left, top + size, left + size, height, 0xFF000000);
    }

    public static void render(GuiGraphics graphics) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        var stack = player.getMainHandItem();
        var stats = Guns.stats(stack);
        if (stats != null) {
            if (CommonMod.getConfig().weapons.weaponHud) {
                renderPanel(graphics, player, stack, stats);
            }
            if (minecraft.options.getCameraType().isFirstPerson()) {
                renderReticle(graphics, player, stats);
            }
        }
        NukeEffects.renderFlash(graphics);
    }

    private static void renderPanel(GuiGraphics graphics, LocalPlayer player, ItemStack stack, GunStats stats) {
        var font = Minecraft.getInstance().font;
        var left = graphics.guiWidth() - WIDTH - MARGIN;
        var top = graphics.guiHeight() - HEIGHT - MARGIN;
        var magazine = Math.max(1, stats.magazineSize().getAsInt());
        var loaded = Guns.loaded(stack, stats);
        var flare = Guns.isFlareMode(stack);
        var reserve = reserve(player, stats);
        var grenades = AmmoInventory.isInfinite(player)
            ? "\u221E"
            : Integer.toString(AmmoInventory.count(player, ItemRegistry.MX90_GRENADE.get()));

        graphics.fill(left, top, left + WIDTH, top + HEIGHT, PANEL);
        graphics.fill(left, top, left + WIDTH, top + 1, EDGE);
        graphics.fill(left, top + HEIGHT - 1, left + WIDTH, top + HEIGHT, EDGE);
        graphics.drawString(font, Integer.toString(loaded), left + 5, top + 5, loaded == 0 ? LOW : TEXT, true);
        graphics.drawString(font, "/ " + reserve, left + 24, top + 5, MUTED, true);
        graphics.renderItem(ItemRegistry.MX90_GRENADE.get().getDefaultInstance(), left + WIDTH - 32, top + 1);
        graphics.drawString(font, grenades, left + WIDTH - 5 - font.width(grenades), top + 5, TEXT, true);
        renderRounds(graphics, loaded, magazine, left + 5, top + 17, WIDTH - 10, flare);
        if (flare) {
            graphics.drawString(font, Component.translatable("item.arachnids.flare"), left, top - 10, FLARE, true);
        }
    }

    private static String reserve(LocalPlayer player, GunStats stats) {
        return AmmoInventory.isInfinite(player)
            ? "\u221E"
            : Integer.toString(AmmoInventory.count(player, stats.ammo().get()));
    }

    private static void renderRounds(
        GuiGraphics graphics,
        int loaded,
        int magazine,
        int left,
        int top,
        int width,
        boolean flare
    ) {
        var color = flare ? FLARE : loaded <= magazine / 4 ? LOW : FULL;
        if (magazine > MAX_PIPS) {
            graphics.fill(left, top, left + width, top + 6, EMPTY);
            graphics.fill(left, top, left + width * loaded / magazine, top + 6, color);
            return;
        }
        var step = width / (float) magazine;
        for (var index = 0; index < magazine; index++) {
            var start = left + Math.round(index * step);
            var end = left + Math.round((index + 1) * step) - (magazine > 1 ? 1 : 0);
            graphics.fill(start, top, end, top + 6, index < loaded ? color : EMPTY);
        }
    }

    private static void renderReticle(GuiGraphics graphics, LocalPlayer player, GunStats stats) {
        var x = graphics.guiWidth() / 2;
        var y = graphics.guiHeight() / 2;
        var progress = ClientWeaponState.reloadProgress();
        if (progress >= 0F) {
            graphics.fill(x - 21, y + 11, x + 21, y + 15, 0x80000000);
            graphics.fill(x - 20, y + 12, x - 20 + Math.round(40F * progress), y + 14, FULL);
        }
        if (ScopeView.isScoped()) {
            return;
        }
        var color = Targeting.inCone(player, stats.range(), HOSTILE_CONE) != null ? RETICLE_HOSTILE : RETICLE;
        var cone = SpreadModel.coneDegrees(player, stats, ClientWeaponState.bloom(), Guns.isAiming(player), false);
        var fov = Math.toRadians(Minecraft.getInstance().options.fov().get());
        var gap = (int) Math.round(y * Math.tan(Math.toRadians(cone)) / Math.tan(fov / 2D));
        gap = Math.clamp(gap, 3, y / 2);
        graphics.fill(x - gap - 4, y, x - gap, y + 1, color);
        graphics.fill(x + gap + 1, y, x + gap + 5, y + 1, color);
        graphics.fill(x, y + gap + 1, x + 1, y + gap + 5, color);
        graphics.fill(x, y, x + 1, y + 1, color);
    }
}
