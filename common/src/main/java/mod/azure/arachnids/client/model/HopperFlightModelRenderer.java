package mod.azure.arachnids.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mod.azure.azurelib.common.render.AzLayerRenderer;
import mod.azure.azurelib.common.render.AzRendererPipeline;
import mod.azure.azurelib.common.render.entity.AzEntityModelRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRendererPipeline;

import java.util.UUID;

import mod.azure.arachnids.mob.hopperbug.HopperBug;

public class HopperFlightModelRenderer<T extends HopperBug> extends AzEntityModelRenderer<T> {

    public HopperFlightModelRenderer(
        AzRendererPipeline<UUID, T> entityRendererPipeline,
        AzLayerRenderer<UUID, T> layerRenderer
    ) {
        super((AzEntityRendererPipeline<T>) entityRendererPipeline, layerRenderer);
    }

    public HopperFlightModelRenderer(
        AzEntityRendererPipeline<T> entityRendererPipeline,
        AzLayerRenderer<UUID, T> layerRenderer
    ) {
        super(entityRendererPipeline, layerRenderer);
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
        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);

        var pivot = animatable.getBbHeight() * 0.6F;
        poseStack.rotateAround(
            Axis.XP.rotationDegrees(animatable.getFlightPitch(partialTick)),
            0.0F,
            pivot,
            0.0F
        );
        poseStack.rotateAround(
            Axis.ZP.rotationDegrees(-animatable.getFlightRoll(partialTick)),
            0.0F,
            pivot,
            0.0F
        );
    }
}
