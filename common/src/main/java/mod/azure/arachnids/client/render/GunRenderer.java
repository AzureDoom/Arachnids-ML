package mod.azure.arachnids.client.render;

import mod.azure.azurelib.common.render.AzRendererPipelineContext;
import mod.azure.azurelib.common.render.item.AzItemRendererConfig;
import mod.azure.azurelib.common.render.item.AzItemRendererPipelineContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

import mod.azure.arachnids.client.weapon.ClientWeaponState;
import mod.azure.arachnids.client.weapon.ScopeView;
import mod.azure.arachnids.weapon.GunStats;
import mod.azure.arachnids.weapon.Guns;
import mod.azure.arachnids.weapon.ShotType;

public class GunRenderer extends WeaponItemRenderer {

    private static final String GUN = "model";

    private static final String SCOPE = "scope";

    private static final String FLASH = "flash";

    private static final String ROCKET = "bone";

    public GunRenderer(GunStats stats) {
        super(
            AzItemRendererConfig.builder(model(stats.model()), texture(stats.texture()))
                .setAnimatorProvider(() -> new WeaponAnimator(animations(stats.model())))
                .useSeparateFirstPersonAnimator()
                .disableAnimationInContexts(
                    ItemDisplayContext.GUI,
                    ItemDisplayContext.FIXED,
                    ItemDisplayContext.GROUND
                )
                .addRenderLayer(new FirstPersonLayer())
                .setPrerenderEntry(GunRenderer::prepare)
                .build()
        );
    }

    public static boolean isFirstPerson(ItemDisplayContext transform) {
        return transform == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
            || transform == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
    }

    private static AzRendererPipelineContext<UUID, ItemStack> prepare(
        AzRendererPipelineContext<UUID, ItemStack> context
    ) {
        var stack = context.animatable();
        var transform = ((AzItemRendererPipelineContext) context).getTransformType();
        var firstPerson = isFirstPerson(transform);
        if (firstPerson) {
            applyAim(context);
        }
        var still = transform == ItemDisplayContext.GUI
            || transform == ItemDisplayContext.FIXED
            || transform == ItemDisplayContext.GROUND;
        hide(context, GUN, firstPerson && ScopeView.isScoped());
        hide(context, SCOPE, !Guns.hasScope(stack));
        hide(context, FLASH, still);
        hide(context, ROCKET, !showsRocket(stack, firstPerson));
        return context;
    }

    private static void applyAim(AzRendererPipelineContext<UUID, ItemStack> context) {
        var player = Minecraft.getInstance().player;
        var rig = ArmRig.get(context.animatable());
        var blend = ClientWeaponState.aimBlend();
        if (player == null || rig == null || blend <= 0F) {
            return;
        }
        var offset = rig.aimOffset(context.animatable());
        var side = player.getMainArm() == HumanoidArm.LEFT ? -1F : 1F;
        context.poseStack()
            .translate(offset.x() * side * blend / 16F, offset.y() * blend / 16F, offset.z() * blend / 16F);
    }

    private static boolean showsRocket(ItemStack stack, boolean firstPerson) {
        var stats = Guns.primary(stack);
        return stats != null
            && stats.shot() == ShotType.NUKE
            && (Guns.loaded(stack, stats) > 0 || firstPerson && ClientWeaponState.isReloading());
    }

    private static void hide(AzRendererPipelineContext<UUID, ItemStack> context, String name, boolean hidden) {
        context.bakedModel().getBone(name).ifPresent(bone -> {
            if (bone.isHidden() != hidden) {
                bone.setHidden(hidden);
            }
        });
    }
}
