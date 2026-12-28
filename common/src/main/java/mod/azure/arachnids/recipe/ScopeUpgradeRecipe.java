package mod.azure.arachnids.recipe;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.registry.ItemRegistry;
import mod.azure.arachnids.registry.RecipeRegistry;
import mod.azure.arachnids.weapon.Guns;

public class ScopeUpgradeRecipe extends CustomRecipe {

    public ScopeUpgradeRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        var rifle = ItemStack.EMPTY;
        var scopes = 0;
        for (var slot = 0; slot < input.size(); slot++) {
            var stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ItemRegistry.MORITA_SCOPE.get())) {
                scopes++;
            } else if (rifle.isEmpty() && Guns.canFitScope(stack)) {
                rifle = stack;
            } else {
                return false;
            }
        }
        return !rifle.isEmpty() && scopes == (Guns.hasScope(rifle) ? 0 : 1);
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, @NotNull HolderLookup.Provider registries) {
        for (var slot = 0; slot < input.size(); slot++) {
            var stack = input.getItem(slot);
            if (Guns.canFitScope(stack)) {
                var result = stack.copyWithCount(1);
                Guns.setScope(result, !Guns.hasScope(stack));
                return result;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingInput input) {
        var remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (var slot = 0; slot < input.size(); slot++) {
            if (Guns.hasScope(input.getItem(slot))) {
                remaining.set(slot, new ItemStack(ItemRegistry.MORITA_SCOPE.get()));
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return RecipeRegistry.SCOPE_UPGRADE.get();
    }
}
