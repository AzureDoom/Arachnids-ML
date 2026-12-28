package mod.azure.arachnids.client.render;

import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.impl.AzItemAnimator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.weapon.WeaponAnimations;

public class WeaponAnimator extends AzItemAnimator {

    private final ResourceLocation animations;

    public WeaponAnimator(ResourceLocation animations) {
        this.animations = animations;
    }

    @Override
    public void registerControllers(AzAnimationControllerContainer<ItemStack> container) {
        container.add(AzAnimationController.builder(this, WeaponAnimations.CONTROLLER).build());
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(ItemStack animatable) {
        return animations;
    }
}
