package mod.azure.arachnids.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class GlowQueue {

    private static final List<Glow> PENDING = new ArrayList<>();

    private static final int MAXIMUM_PENDING = 1024;

    private GlowQueue() {}

    @FunctionalInterface
    public interface Shape {

        void draw(VertexConsumer buffer, PoseStack pose);
    }

    private record Glow(
        Matrix4f view,
        Matrix4f pose,
        Shape shape
    ) {}

    public static void add(PoseStack pose, Shape shape) {
        if (PENDING.size() < MAXIMUM_PENDING) {
            PENDING.add(
                new Glow(new Matrix4f(RenderSystem.getModelViewMatrix()), new Matrix4f(pose.last().pose()), shape)
            );
        }
    }

    public static void flush() {
        if (PENDING.isEmpty()) {
            return;
        }
        var glows = List.copyOf(PENDING);
        PENDING.clear();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        glows.forEach(GlowQueue::draw);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private static void draw(Glow glow) {
        var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        var pose = new PoseStack();
        pose.mulPose(glow.pose());
        glow.shape().draw(buffer, pose);
        var mesh = buffer.build();
        if (mesh == null) {
            return;
        }
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(glow.view());
        RenderSystem.applyModelViewMatrix();
        BufferUploader.drawWithShader(mesh);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }
}
