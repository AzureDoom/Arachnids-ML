package mod.azure.arachnids.client.renderer;

import mod.azure.azurelib.common.render.entity.AzEntityRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRendererConfig;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.client.animator.TankerAnimator;
import mod.azure.arachnids.mob.tankerbug.TankerBug;

public class TankerBugRenderer extends AzEntityRenderer<TankerBug> {

    private static final ResourceLocation MODEL = CommonMod.modResource("geo/entity/tanker.geo.json");

    private static final ResourceLocation TEXTURE = CommonMod.modResource("textures/entity/tanker.png");

    public TankerBugRenderer(EntityRendererProvider.Context context) {
        super(
            AzEntityRendererConfig.<TankerBug>builder(MODEL, TEXTURE)
                .setAnimatorProvider(TankerAnimator::new)
                .setDeathMaxRotation(0F)
                .setShadowRadius(5.7F)
                .setRenderType(RenderType.entityTranslucent(TEXTURE))
                .build(),
            context
        );
    }
}
