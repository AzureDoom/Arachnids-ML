package mod.azure.arachnids.mixins.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import mod.azure.arachnids.weapon.Guns;

@Mixin(LocalPlayer.class)
public abstract class MixinLocalPlayer_WeaponAim {

    @ModifyExpressionValue(
        method = "aiStep",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z")
    )
    private boolean arachnids$keepSpeedWhileAiming(boolean usingItem) {
        return usingItem && !Guns.isAiming((LocalPlayer) (Object) this);
    }
}
