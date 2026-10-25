package mod.azure.arachnids.client.renderer;

import mod.azure.azurelib.common.render.entity.AzEntityRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRendererConfig;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.client.animator.ScorpionAnimator;
import mod.azure.arachnids.mob.scorpionbug.ScorpionBug;

public class ScorpionBugRenderer extends AzEntityRenderer<ScorpionBug> {

    private static final ResourceLocation MODEL = CommonMod.modResource("geo/entity/scorpion.geo.json");

    private static final ResourceLocation TEXTURE = CommonMod.modResource("textures/entity/scorpion.png");

    public ScorpionBugRenderer(EntityRendererProvider.Context context) {
        super(
            AzEntityRendererConfig.<ScorpionBug>builder(MODEL, TEXTURE)
                .setAnimatorProvider(ScorpionAnimator::new)
                .setDeathMaxRotation(0F)
                .setShadowRadius(5.7F)
                .setRenderType(RenderType.entityTranslucent(TEXTURE))
                .build(),
            context
        );
    }
}
