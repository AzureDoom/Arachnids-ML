package mod.azure.arachnids.client.animator;

import mod.azure.azurelib.common.animation.AzAnimatorConfig;
import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.impl.AzEntityAnimator;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.client.ik.ArachnidLegRigs;
import mod.azure.arachnids.mob.plasmabug.PlasmaBug;
import mod.azure.arachnids.util.CommonStrings;

public class PlasmaAnimator extends AzEntityAnimator<PlasmaBug> {

    private static final ResourceLocation ANIMATIONS = CommonMod.modResource(
        "animations/entity/plasma.animation.json"
    );

    public PlasmaAnimator() {
        super(AzAnimatorConfig.defaultConfig());
    }

    @Override
    public void registerControllers(AzAnimationControllerContainer<PlasmaBug> animationControllerContainer) {
        animationControllerContainer.add(
            AzAnimationController.builder(this, CommonStrings.BASE_CONTROLLER).build()
        );
        animationControllerContainer.add(
            AzAnimationController.builder(this, CommonStrings.ATTACK_CONTROLLER).build()
        );
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(PlasmaBug plasmaBug) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(PlasmaBug entity, float partialTicks) {
        super.setCustomAnimations(entity, partialTicks);
        ArachnidLegRigs.PLASMA.apply(this, entity, partialTicks);
    }
}
