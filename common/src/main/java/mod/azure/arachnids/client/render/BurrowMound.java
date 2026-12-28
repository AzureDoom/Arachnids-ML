package mod.azure.arachnids.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class BurrowMound {

    private static final float[][] CLODS = {
        { 0.0F, 0.0F, 1.5F, 0.42F },
        { 0.95F, 10.0F, 0.95F, 0.32F },
        { 0.95F, 82.0F, 0.85F, 0.3F },
        { 0.95F, 151.0F, 1.0F, 0.34F },
        { 0.95F, 224.0F, 0.85F, 0.28F },
        { 0.95F, 295.0F, 0.95F, 0.32F },
        { 1.6F, 40.0F, 0.5F, 0.2F },
        { 1.7F, 118.0F, 0.45F, 0.18F },
        { 1.55F, 190.0F, 0.55F, 0.2F },
        { 1.7F, 262.0F, 0.4F, 0.16F },
        { 1.6F, 330.0F, 0.5F, 0.2F } };

    private static final int GROUND_SCAN = 4;

    private BurrowMound() {}

    public static void render(
        Entity entity,
        float growth,
        float partialTick,
        PoseStack pose,
        MultiBufferSource buffers,
        BlockRenderDispatcher blocks,
        int packedLight
    ) {
        if (growth <= 0.0F) {
            return;
        }

        var x = Mth.lerp(partialTick, entity.xo, entity.getX());
        var y = Mth.lerp(partialTick, entity.yo, entity.getY());
        var z = Mth.lerp(partialTick, entity.zo, entity.getZ());
        var turn = entity.getId() * 47 % 360;

        for (var i = 0; i < CLODS.length; i++) {
            var clod = CLODS[i];
            var angle = (clod[1] + turn) * Mth.DEG_TO_RAD;
            var offsetX = Mth.cos(angle) * clod[0];
            var offsetZ = Mth.sin(angle) * clod[0];
            var ground = findGround(entity, x + offsetX, y, z + offsetZ);

            if (ground == null) {
                continue;
            }

            var top = ground.getY() + entity.level()
                .getBlockState(ground)
                .getCollisionShape(entity.level(), ground)
                .max(Direction.Axis.Y);
            var state = soil(entity, ground);

            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }

            var size = clod[2];
            pose.pushPose();
            pose.translate(offsetX, top - y + clod[3] * growth - size * 0.5F, offsetZ);
            pose.mulPose(Axis.YP.rotationDegrees(turn + i * 67.0F));
            pose.mulPose(Axis.XP.rotationDegrees((i % 3 - 1) * 9.0F));
            pose.mulPose(Axis.ZP.rotationDegrees((i % 2 * 2 - 1) * 7.0F));
            pose.scale(size, size, size);
            pose.translate(-0.5F, -0.5F, -0.5F);
            blocks.renderSingleBlock(state, pose, buffers, packedLight, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    private static @Nullable BlockPos findGround(Entity entity, double x, double y, double z) {
        var level = entity.level();
        var pos = BlockPos.containing(x, y + 0.5D, z);

        for (var drop = 0; drop <= GROUND_SCAN; drop++) {
            var below = pos.below(drop);

            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                return below;
            }
        }

        return null;
    }

    private static BlockState soil(Entity entity, BlockPos ground) {
        var state = entity.level().getBlockState(ground);
        return state.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : state;
    }
}
