package mod.azure.arachnids.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.entity.projectile.ArachnidPlasmaProjectile;

public class PlasmaProjectileRenderer<T extends ArachnidPlasmaProjectile> extends EntityRenderer<T> {

    private static final RenderType RENDER_TYPE = RenderType.lightning();

    private static final int SEGMENTS = 20;

    private static final float[][] LAYERS = {
        { 0.75F, 20, 60, 200, 110, 0.22F, 5, -6F }, // deep blue fringe
        { 0.58F, 40, 120, 255, 160, 0.18F, 7, 9F }, // blue flame
        { 0.42F, 110, 200, 255, 200, 0.12F, 6, -14F }, // light cyan
        { 0.24F, 230, 248, 255, 255, 0.06F, 4, 20F }, // white-hot core
    };

    private final float size;

    public PlasmaProjectileRenderer(EntityRendererProvider.Context context, float size) {
        super(context);
        this.size = size;
    }

    public static <T extends ArachnidPlasmaProjectile> EntityRendererProvider<T> sized(float size) {
        return context -> new PlasmaProjectileRenderer<>(context, size);
    }

    @Override
    public void render(
        @NotNull T entity,
        float entityYaw,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffer,
        int packedLight
    ) {
        var time = entity.tickCount + partialTick;
        var phase = (entity.getId() * 37) % 100 * 0.37F;
        var pulse = 1.0F + 0.1F * Mth.sin(time * 0.6F + phase);
        var consumer = buffer.getBuffer(RENDER_TYPE);

        poseStack.pushPose();
        poseStack.scale(size * pulse, size * pulse, size * pulse);
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());

        for (var layer : LAYERS) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(time * layer[7] + phase * 40F));
            flameDisc(consumer, poseStack.last(), layer, time + phase);
            poseStack.popPose();
        }

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void flameDisc(VertexConsumer consumer, PoseStack.Pose pose, float[] layer, float time) {
        var radius = layer[0];
        int red = (int) layer[1], green = (int) layer[2], blue = (int) layer[3], alpha = (int) layer[4];
        var amplitude = layer[5];
        var tongues = layer[6];

        var previousX = 0F;
        var previousY = 0F;

        for (int i = 0; i <= SEGMENTS; i++) {
            var angle = i / (float) SEGMENTS * Mth.TWO_PI;
            var wobble = 1F
                + amplitude * Mth.sin(angle * tongues + time * 0.9F)
                + amplitude * 0.5F * Mth.sin(angle * (tongues * 2 + 1) - time * 1.7F);
            var r = radius * wobble;
            var x = Mth.cos(angle) * r;
            var y = Mth.sin(angle) * r;

            if (i > 0) {
                consumer.addVertex(pose, 0, 0, 0).setColor(red, green, blue, alpha);
                consumer.addVertex(pose, previousX, previousY, 0).setColor(red, green, blue, 0);
                consumer.addVertex(pose, x, y, 0).setColor(red, green, blue, 0);
                consumer.addVertex(pose, x, y, 0).setColor(red, green, blue, 0);
            }

            previousX = x;
            previousY = y;
        }
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull T entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
