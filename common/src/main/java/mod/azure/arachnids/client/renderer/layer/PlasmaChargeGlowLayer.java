package mod.azure.arachnids.client.renderer.layer;

import mod.azure.azurelib.common.model.AzBone;
import mod.azure.azurelib.common.render.AzRendererPipelineContext;
import mod.azure.azurelib.common.render.layer.AzRenderLayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.mob.plasmabug.PlasmaBug;

public class PlasmaChargeGlowLayer implements AzRenderLayer<UUID, PlasmaBug> {

    private static final ResourceLocation GLOWMASK = CommonMod.modResource("textures/entity/plasma_glowmask.png");

    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(GLOWMASK);

    @Override
    public void preRender(AzRendererPipelineContext<UUID, PlasmaBug> context) {}

    @Override
    public void render(AzRendererPipelineContext<UUID, PlasmaBug> context) {
        var bug = context.animatable();

        if (bug == null || !bug.isAttackGlowing()) {
            return;
        }

        var prevRenderType = context.renderType();
        var prevVertexConsumer = context.vertexConsumer();
        var prevPackedLight = context.packedLight();

        try {
            context.setRenderType(GLOW);
            context.setVertexConsumer(context.multiBufferSource().getBuffer(GLOW));
            context.setPackedLight(LightTexture.FULL_BRIGHT);
            context.rendererPipeline().reRender(context);
        } finally {
            context.setRenderType(prevRenderType);
            context.setVertexConsumer(prevVertexConsumer);
            context.setPackedLight(prevPackedLight);
        }
    }

    @Override
    public void renderForBone(AzRendererPipelineContext<UUID, PlasmaBug> context, AzBone bone) {}
}
