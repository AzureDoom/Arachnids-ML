package mod.azure.arachnids.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import mod.azure.azurelib.common.render.AzLayerRenderer;
import mod.azure.azurelib.common.render.AzRendererPipeline;
import mod.azure.azurelib.common.render.entity.AzEntityModelRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRendererPipeline;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;

import java.util.UUID;

import mod.azure.arachnids.ai.crawl.SurfaceCrawl;

public class SurfaceCrawlModelRenderer<T extends LivingEntity> extends AzEntityModelRenderer<T> {

    public static final float MODEL_SCALE = 1.25F;

    public SurfaceCrawlModelRenderer(
        AzRendererPipeline<UUID, T> entityRendererPipeline,
        AzLayerRenderer<UUID, T> layerRenderer
    ) {
        super((AzEntityRendererPipeline<T>) entityRendererPipeline, layerRenderer);
    }

    @Override
    protected void applyRotations(
        T animatable,
        PoseStack poseStack,
        float ageInTicks,
        float rotationYaw,
        float partialTick,
        float nativeScale
    ) {
        var crawl = SurfaceCrawl.of(animatable);

        if (crawl == null || animatable.isPassenger() || !crawl.orientation().isActive(crawl.isClinging())) {
            super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
            return;
        }

        var pivot = (float) crawl.getCrawlHalf() / (MODEL_SCALE * animatable.getScale());
        poseStack.translate(0.0F, pivot, 0.0F);
        poseStack.mulPose(crawl.orientation().interpolate(partialTick, new Quaternionf()));
        poseStack.translate(0.0F, -pivot, 0.0F);
        super.applyRotations(animatable, poseStack, ageInTicks, 0.0F, partialTick, nativeScale);
    }
}
