package mod.azure.arachnids.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.entity.projectile.FlareProjectile;

public class FlareRenderer extends EntityRenderer<FlareProjectile> {

    private static final int HALO = 0xFF3A24;

    private static final int RAYS = 0xFF8A5A;

    private static final int CORE = 0xFFF3E0;

    private static final double GROWTH_DISTANCE = 24D;

    private static final double MAXIMUM_GROWTH = 5D;

    public FlareRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
        @NotNull FlareProjectile entity,
        float yaw,
        float partialTick,
        @NotNull PoseStack pose,
        @NotNull MultiBufferSource buffers,
        int packedLight
    ) {
        var time = entity.tickCount + partialTick;
        var distance = Math.sqrt(entityRenderDispatcher.distanceToSqr(entity));
        var flicker = 1F + 0.12F * Mth.sin(time * 1.9F) + 0.08F * Mth.sin(time * 4.7F);
        var size = (float) Math.clamp(distance / GROWTH_DISTANCE, 1D, MAXIMUM_GROWTH) * flicker;
        var shift = MuzzleAlignment.offset(entity, partialTick);
        pose.pushPose();
        pose.translate(shift.x, shift.y + entity.getBbHeight() * 0.5D, shift.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        GlowQueue.add(pose, (buffer, glow) -> drawGlow(buffer, glow, size, time));
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, packedLight);
    }

    private static void drawGlow(VertexConsumer buffer, PoseStack pose, float size, float time) {
        GlowMesh.disc(buffer, pose.last(), size * 0.9F, HALO, 110);
        GlowMesh.disc(buffer, pose.last(), size * 0.45F, HALO, 200);
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(time * 11F % 360F));
        GlowMesh.star(buffer, pose.last(), size * 0.5F, RAYS, 190);
        pose.popPose();
        GlowMesh.disc(buffer, pose.last(), size * 0.2F, CORE, 255);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull FlareProjectile entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
