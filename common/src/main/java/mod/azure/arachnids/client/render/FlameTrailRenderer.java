package mod.azure.arachnids.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.entity.projectile.FlameTrail;

public class FlameTrailRenderer extends EntityRenderer<FlameTrail> {

    private static final float GROWTH_TICKS = 6F;

    private static final float WIDTH = 1.4F;

    private final BlockRenderDispatcher blocks;

    public FlameTrailRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(
        @NotNull FlameTrail entity,
        float yaw,
        float partialTick,
        @NotNull PoseStack pose,
        @NotNull MultiBufferSource buffers,
        int packedLight
    ) {
        var growth = Math.min(1F, (entity.tickCount + partialTick) / GROWTH_TICKS);
        pose.pushPose();
        pose.scale(WIDTH, growth, WIDTH);
        pose.translate(-0.5D, 0D, -0.5D);
        blocks.renderSingleBlock(
            Blocks.FIRE.defaultBlockState(),
            pose,
            buffers,
            LightTexture.FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY
        );
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull FlameTrail entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
