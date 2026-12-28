package mod.azure.arachnids.mixins.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.arachnids.weapon.Guns;

@Mixin(PlayerRenderer.class)
public abstract class MixinPlayerRenderer_WeaponPose {

    @Inject(method = "getArmPose", at = @At("HEAD"), cancellable = true)
    private static void arachnids$weaponPose(
        AbstractClientPlayer player,
        InteractionHand hand,
        CallbackInfoReturnable<HumanoidModel.ArmPose> cir
    ) {
        if (hand == InteractionHand.MAIN_HAND && Guns.isGun(player.getItemInHand(hand))) {
            cir.setReturnValue(
                Guns.isAiming(player) ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.CROSSBOW_HOLD
            );
        }
    }
}
