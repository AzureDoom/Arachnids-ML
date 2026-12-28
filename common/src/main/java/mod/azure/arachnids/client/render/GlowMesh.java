package mod.azure.arachnids.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;

public final class GlowMesh {

    private static final int DISC_SEGMENTS = 16;

    private static final int STAR_POINTS = 5;

    private static final float STAR_SPREAD = 0.24F;

    private GlowMesh() {}

    public static void disc(VertexConsumer buffer, PoseStack.Pose pose, float radius, int color, int alpha) {
        for (var segment = 0; segment < DISC_SEGMENTS; segment++) {
            var from = Mth.TWO_PI * segment / DISC_SEGMENTS;
            var to = Mth.TWO_PI * (segment + 1) / DISC_SEGMENTS;
            triangle(
                buffer,
                pose,
                color,
                alpha,
                Mth.cos(from) * radius,
                Mth.sin(from) * radius,
                Mth.cos(to) * radius,
                Mth.sin(to) * radius
            );
        }
    }

    public static void star(VertexConsumer buffer, PoseStack.Pose pose, float radius, int color, int alpha) {
        for (var point = 0; point < STAR_POINTS; point++) {
            var angle = Mth.TWO_PI * point / STAR_POINTS;
            var reach = point % 2 == 0 ? radius * 1.5F : radius * 1.1F;
            var tipX = Mth.cos(angle) * reach;
            var tipY = Mth.sin(angle) * reach;
            var side = radius * 0.35F;
            triangle(
                buffer,
                pose,
                color,
                alpha,
                Mth.cos(angle - STAR_SPREAD) * side,
                Mth.sin(angle - STAR_SPREAD) * side,
                tipX,
                tipY
            );
            triangle(
                buffer,
                pose,
                color,
                alpha,
                tipX,
                tipY,
                Mth.cos(angle + STAR_SPREAD) * side,
                Mth.sin(angle + STAR_SPREAD) * side
            );
        }
    }

    private static void triangle(
        VertexConsumer buffer,
        PoseStack.Pose pose,
        int color,
        int alpha,
        float ax,
        float ay,
        float bx,
        float by
    ) {
        vertex(buffer, pose, 0F, 0F, color, alpha);
        vertex(buffer, pose, ax, ay, color, 0);
        vertex(buffer, pose, bx, by, color, 0);
        vertex(buffer, pose, 0F, 0F, color, alpha);
        vertex(buffer, pose, 0F, 0F, color, alpha);
        vertex(buffer, pose, bx, by, color, 0);
        vertex(buffer, pose, ax, ay, color, 0);
        vertex(buffer, pose, 0F, 0F, color, alpha);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, int color, int alpha) {
        buffer.addVertex(pose, x, y, 0F).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, alpha);
    }
}
