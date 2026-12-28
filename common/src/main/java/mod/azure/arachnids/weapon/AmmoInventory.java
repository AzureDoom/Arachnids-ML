package mod.azure.arachnids.weapon;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import mod.azure.arachnids.item.MagazineItem;
import mod.azure.arachnids.registry.ComponentRegistry;

public final class AmmoInventory {

    private AmmoInventory() {}

    public static boolean isInfinite(Player player) {
        return player.hasInfiniteMaterials();
    }

    public static boolean has(Player player, Item ammo) {
        return isInfinite(player) || count(player, ammo) > 0;
    }

    public static int magazineSize(Item ammo) {
        return ammo instanceof MagazineItem magazine ? Math.max(1, magazine.rounds()) : 1;
    }

    public static int rounds(ItemStack stack, int size) {
        return Math.clamp(stack.getOrDefault(ComponentRegistry.ROUNDS_LEFT.get(), size), 1, size);
    }

    public static int count(Player player, Item ammo) {
        var inventory = player.getInventory();
        var size = magazineSize(ammo);
        var total = 0;
        for (var slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (stack.is(ammo)) {
                total += stack.getCount() * rounds(stack, size);
            }
        }
        return total;
    }

    public static int take(Player player, Item ammo, int amount) {
        if (amount <= 0) {
            return 0;
        }
        if (isInfinite(player)) {
            return amount;
        }
        var inventory = player.getInventory();
        var size = magazineSize(ammo);
        var remaining = amount;
        var leftover = ItemStack.EMPTY;
        for (var pass = 0; pass < 2 && remaining > 0; pass++) {
            for (var slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
                var stack = inventory.getItem(slot);
                if (!stack.is(ammo)) {
                    continue;
                }
                var available = rounds(stack, size);
                if ((pass == 0) != (available < size)) {
                    continue;
                }
                while (!stack.isEmpty() && remaining > 0) {
                    var used = Math.min(remaining, available);
                    remaining -= used;
                    stack.shrink(1);
                    if (used < available) {
                        leftover = new ItemStack(ammo);
                        leftover.set(ComponentRegistry.ROUNDS_LEFT.get(), available - used);
                    }
                }
            }
        }
        if (!leftover.isEmpty() && !inventory.add(leftover)) {
            player.drop(leftover, false);
        }
        inventory.setChanged();
        return amount - remaining;
    }
}
