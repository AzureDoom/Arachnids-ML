package mod.azure.arachnids.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import mod.azure.azurelib.common.render.entity.AzEntityRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRendererConfig;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.client.animator.TankerAnimator;
import mod.azure.arachnids.client.render.BurrowMound;
import mod.azure.arachnids.mob.tankerbug.TankerBug;

public class TankerBugRenderer extends AzEntityRenderer<TankerBug> {

    private static final ResourceLocation MODEL = CommonMod.modResource("geo/entity/tanker.geo.json");

    private static final ResourceLocation TEXTURE = CommonMod.modResource("textures/entity/tanker.png");

    private final BlockRenderDispatcher blocks;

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
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(
        @NotNull TankerBug entity,
        float entityYaw,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource bufferSource,
        int packedLight
    ) {
        if (entity.isBurrowed()) {
            BurrowMound.render(
                entity,
                entity.moundGrowth(partialTick),
                partialTick,
                poseStack,
                bufferSource,
                blocks,
                packedLight
            );
            return;
        }

        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    protected float getShadowRadius(@NotNull TankerBug entity) {
        return entity.isBurrowed() ? 0F : super.getShadowRadius(entity);
    }
}
