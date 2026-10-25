package mod.azure.arachnids.client.animator;

import mod.azure.azurelib.common.animation.AzAnimatorConfig;
import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.impl.AzEntityAnimator;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.client.ik.ArachnidLegRigs;
import mod.azure.arachnids.mob.tankerbug.TankerBug;
import mod.azure.arachnids.util.CommonStrings;

public class TankerAnimator extends AzEntityAnimator<TankerBug> {

    private static final ResourceLocation ANIMATIONS = CommonMod.modResource(
        "animations/entity/tanker.animation.json"
    );

    public TankerAnimator() {
        super(AzAnimatorConfig.defaultConfig());
    }

    @Override
    public void registerControllers(AzAnimationControllerContainer<TankerBug> animationControllerContainer) {
        animationControllerContainer.add(
            AzAnimationController.builder(this, CommonStrings.BASE_CONTROLLER).build()
        );
        animationControllerContainer.add(
            AzAnimationController.builder(this, CommonStrings.ATTACK_CONTROLLER).build()
        );
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(TankerBug tankerBug) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(TankerBug entity, float partialTicks) {
        super.setCustomAnimations(entity, partialTicks);
        ArachnidLegRigs.TANKER.apply(this, entity, partialTicks);
    }
}
