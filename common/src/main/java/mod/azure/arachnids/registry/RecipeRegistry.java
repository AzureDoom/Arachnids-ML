package mod.azure.arachnids.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

import java.util.function.Supplier;

import mod.azure.arachnids.recipe.ScopeUpgradeRecipe;
import mod.azure.arachnids.services.ArachnidsServices;

public final class RecipeRegistry {

    public static final Supplier<RecipeSerializer<ScopeUpgradeRecipe>> SCOPE_UPGRADE =
        ArachnidsServices.COMMON_REGISTRY.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            "scope_upgrade",
            () -> new SimpleCraftingRecipeSerializer<>(ScopeUpgradeRecipe::new)
        );

    private RecipeRegistry() {}

    public static void initialize() {}
}
