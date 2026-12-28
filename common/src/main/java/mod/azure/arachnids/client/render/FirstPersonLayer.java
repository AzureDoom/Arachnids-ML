package mod.azure.arachnids.client.render;

import com.mojang.math.Axis;
import mod.azure.azurelib.common.model.AzBone;
import mod.azure.azurelib.common.render.AzRendererPipelineContext;
import mod.azure.azurelib.common.render.item.AzItemRendererPipelineContext;
import mod.azure.azurelib.common.render.layer.AzRenderLayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

import mod.azure.arachnids.client.weapon.ClientWeaponState;
import mod.azure.arachnids.client.weapon.ScopeView;
import mod.azure.arachnids.weapon.Guns;

public final class FirstPersonLayer implements AzRenderLayer<UUID, ItemStack> {

    private static final String LEFT_HAND = "left_hand";

    private static final float FLASH_SECONDS = 0.07F;

    private static final float SLIM_WIDENING = 4F / 3F;

    private final PlayerModel<?>[] models = new PlayerModel<?>[2];

    @Override
    public void preRender(AzRendererPipelineContext<UUID, ItemStack> context) {}

    @Override
    public void render(AzRendererPipelineContext<UUID, ItemStack> context) {}

    @Override
    public void renderForBone(AzRendererPipelineContext<UUID, ItemStack> context, AzBone bone) {
        var player = Minecraft.getInstance().player;
        if (
            player == null || bone.getParent() != null || !isMainHandView(context, player) || ScopeView.isScoped()
        ) {
            return;
        }
        var rig = ArmRig.get(context.animatable());
        if (rig == null) {
            return;
        }
        if (!player.isInvisible()) {
            var mirrored = player.getMainArm() == HumanoidArm.LEFT;
            var aim = rig.aimOffset(context.animatable());
            var leftHand = context.bakedModel().getBone(LEFT_HAND);
            for (var side : HumanoidArm.values()) {
                var segment = rig.segment(side);
                if (side == HumanoidArm.LEFT && leftHand.isPresent()) {
                    segment = segment.follow(leftHand.get());
                }
                drawArm(
                    context,
                    player,
                    segment.anchor(bone, aim),
                    mirrored ? side.getOpposite() : side,
                    mirrored
                );
            }
        }
        drawFlash(context, rig);
    }

    private static boolean isMainHandView(
        AzRendererPipelineContext<UUID, ItemStack> context,
        AbstractClientPlayer player
    ) {
        if (!(context instanceof AzItemRendererPipelineContext item)) {
            return false;
        }
        return item.getTransformType() == (player.getMainArm() == HumanoidArm.RIGHT
            ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
            : ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
    }

    private void drawArm(
        AzRendererPipelineContext<UUID, ItemStack> context,
        AbstractClientPlayer player,
        ArmRig.Segment segment,
        HumanoidArm side,
        boolean mirrored
    ) {
        var pose = context.poseStack();
        var buffers = context.multiBufferSource();
        var skin = player.getSkin();
        var slim = skin.model() == PlayerSkin.Model.SLIM;
        var model = model(slim);
        var right = side == HumanoidArm.RIGHT;
        var arm = right ? model.rightArm : model.leftArm;
        var sleeve = right ? model.rightSleeve : model.leftSleeve;
        var offset = (right ? 1F : -1F) * (slim ? 0.5F : 1F);
        pose.pushPose();
        segment.apply(pose, mirrored);
        pose.mulPose(Axis.ZP.rotationDegrees(180F));
        if (slim) {
            pose.scale(SLIM_WIDENING, 1F, 1F);
        }
        prepare(arm, offset);
        arm.render(
            pose,
            buffers.getBuffer(RenderType.entitySolid(skin.texture())),
            context.packedLight(),
            OverlayTexture.NO_OVERLAY
        );
        if (player.isModelPartShown(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE)) {
            prepare(sleeve, offset);
            sleeve.render(
                pose,
                buffers.getBuffer(RenderType.entityTranslucent(skin.texture())),
                context.packedLight(),
                OverlayTexture.NO_OVERLAY
            );
        }
        pose.popPose();
    }

    private static void prepare(ModelPart part, float x) {
        part.resetPose();
        part.setPos(x, -8F, 0F);
        part.setRotation(0F, 0F, 0F);
        part.visible = true;
    }

    private PlayerModel<?> model(boolean slim) {
        var index = slim ? 1 : 0;
        if (models[index] == null) {
            models[index] = new PlayerModel<AbstractClientPlayer>(
                Minecraft.getInstance()
                    .getEntityModels()
                    .bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER),
                slim
            );
        }
        return models[index];
    }

    private static void drawFlash(AzRendererPipelineContext<UUID, ItemStack> context, ArmRig rig) {
        var stats = Guns.stats(context.animatable());
        var age = ClientWeaponState.shotAgeSeconds();
        if (stats == null || age < 0F || age > FLASH_SECONDS) {
            return;
        }
        var strength = 1F - age / FLASH_SECONDS;
        var muzzle = Guns.isFlareMode(context.animatable()) ? rig.flareMuzzle() : rig.muzzle();
        var pose = context.poseStack();
        pose.pushPose();
        pose.translate(muzzle.x() / 16F, muzzle.y() / 16F, muzzle.z() / 16F);
        pose.mulPose(Axis.ZP.rotationDegrees(age * 900F % 360F));
        var buffer = context.multiBufferSource().getBuffer(RenderType.lightning());
        var size = 0.25F + 0.25F * strength;
        var alpha = (int) (200F * strength);
        GlowMesh.star(buffer, pose.last(), size, stats.flashColor(), alpha);
        GlowMesh.disc(buffer, pose.last(), size * 0.45F, 0xFFFFFF, alpha);
        GlowMesh.disc(buffer, pose.last(), size * 0.95F, stats.flashColor(), alpha / 2);
        pose.popPose();
    }
}
