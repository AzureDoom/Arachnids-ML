package mod.azure.arachnids.client.renderer;

import mod.azure.azurelib.common.render.entity.AzEntityRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRendererConfig;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.client.animator.PlasmaAnimator;
import mod.azure.arachnids.client.renderer.layer.PlasmaChargeGlowLayer;
import mod.azure.arachnids.mob.plasmabug.PlasmaBug;

public class PlasmaBugRenderer extends AzEntityRenderer<PlasmaBug> {

    private static final ResourceLocation MODEL = CommonMod.modResource("geo/entity/plasma.geo.json");

    private static final ResourceLocation TEXTURE = CommonMod.modResource("textures/entity/plasma.png");

    public PlasmaBugRenderer(EntityRendererProvider.Context context) {
        super(
            AzEntityRendererConfig.<PlasmaBug>builder(MODEL, TEXTURE)
                .setAnimatorProvider(PlasmaAnimator::new)
                .setDeathMaxRotation(0F)
                .setShadowRadius(5.7F)
                .setRenderType(RenderType.entityTranslucent(TEXTURE))
                .addRenderLayer(new PlasmaChargeGlowLayer())
                .build(),
            context
        );
    }
}
