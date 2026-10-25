package mod.azure.arachnids.client.animator;

import mod.azure.azurelib.common.animation.AzAnimatorConfig;
import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.impl.AzEntityAnimator;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.client.ik.ArachnidLegRigs;
import mod.azure.arachnids.client.ik.BoneAimer;
import mod.azure.arachnids.mob.scorpionbug.ScorpionBug;
import mod.azure.arachnids.util.CommonStrings;

public class ScorpionAnimator extends AzEntityAnimator<ScorpionBug> {

    private static final ResourceLocation ANIMATIONS = CommonMod.modResource(
        "animations/entity/scorpion.animation.json"
    );

    /**
     * Tail cannon tracking: the stinger's barrel (its cubes run along local +Z) turns up to 45 degrees off the animated
     * pose toward whatever the server says the scorpion is aiming at.
     */
    private static final BoneAimer<ScorpionBug> STINGER_AIM = new BoneAimer<>(
        "stinger",
        new Vector3f(0, 0, 1),
        45F,
        0.35F,
        1F
    );

    public ScorpionAnimator() {
        super(AzAnimatorConfig.defaultConfig());
    }

    @Override
    public void registerControllers(AzAnimationControllerContainer<ScorpionBug> animationControllerContainer) {
        animationControllerContainer.add(
            AzAnimationController.builder(this, CommonStrings.BASE_CONTROLLER).build()
        );
        animationControllerContainer.add(
            AzAnimationController.builder(this, CommonStrings.ATTACK_CONTROLLER).build()
        );
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(ScorpionBug scorpionBug) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(ScorpionBug entity, float partialTicks) {
        super.setCustomAnimations(entity, partialTicks);
        ArachnidLegRigs.SCORPION.apply(this, entity, partialTicks);

        var aimTarget = entity.getAimTarget();
        var aimPoint = aimTarget == null ? null : aimTarget.getBoundingBox().getCenter();
        STINGER_AIM.apply(this, entity, aimPoint, partialTicks);
    }
}
