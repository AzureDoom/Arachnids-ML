package mod.azure.arachnids.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.item.GunItem;
import mod.azure.arachnids.registry.ComponentRegistry;

public final class Guns {

    private Guns() {}

    public static boolean isGun(ItemStack stack) {
        return stack.getItem() instanceof GunItem;
    }

    @Nullable
    public static GunStats primary(ItemStack stack) {
        return stack.getItem() instanceof GunItem gun ? gun.stats() : null;
    }

    @Nullable
    public static GunStats stats(ItemStack stack) {
        var primary = primary(stack);
        return primary != null && isFlareMode(stack) ? primary.flareLauncher() : primary;
    }

    public static boolean isFlareMode(ItemStack stack) {
        var primary = primary(stack);
        return primary != null
            && primary.flareLauncher() != null
            && stack.getOrDefault(ComponentRegistry.FLARE_MODE.get(), false);
    }

    public static void setFlareMode(ItemStack stack, boolean flares) {
        if (flares) {
            stack.set(ComponentRegistry.FLARE_MODE.get(), true);
        } else {
            stack.remove(ComponentRegistry.FLARE_MODE.get());
        }
    }

    public static boolean canFitScope(ItemStack stack) {
        var primary = primary(stack);
        return primary != null && primary.scopable();
    }

    public static boolean hasScope(ItemStack stack) {
        return canFitScope(stack) && stack.getOrDefault(ComponentRegistry.SCOPED.get(), false);
    }

    public static void setScope(ItemStack stack, boolean scoped) {
        if (scoped) {
            stack.set(ComponentRegistry.SCOPED.get(), true);
        } else {
            stack.remove(ComponentRegistry.SCOPED.get());
        }
    }

    public static boolean usesScope(ItemStack stack) {
        return hasScope(stack) && !isFlareMode(stack);
    }

    public static float aimZoom(ItemStack stack, GunStats stats) {
        return usesScope(stack) ? stats.scopeZoom() : stats.zoom();
    }

    public static int loaded(ItemStack stack, GunStats stats) {
        return Math.clamp(
            stack.getOrDefault(stats.loadedComponent().get(), 0),
            0,
            Math.max(1, stats.magazineSize().getAsInt())
        );
    }

    public static void setLoaded(ItemStack stack, GunStats stats, int rounds) {
        stack.set(stats.loadedComponent().get(), Math.max(0, rounds));
    }

    public static boolean isAiming(Player player) {
        return player.isUsingItem()
            && player.getUsedItemHand() == InteractionHand.MAIN_HAND
            && isGun(player.getMainHandItem())
            && player.getUseItem().is(player.getMainHandItem().getItem());
    }
}
