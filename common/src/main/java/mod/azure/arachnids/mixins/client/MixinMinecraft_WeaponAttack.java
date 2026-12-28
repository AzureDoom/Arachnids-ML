package mod.azure.arachnids.mixins.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.arachnids.weapon.Guns;

@Mixin(Minecraft.class)
public abstract class MixinMinecraft_WeaponAttack {

    @Shadow
    @Nullable
    public LocalPlayer player;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void arachnids$blockWeaponAttack(CallbackInfoReturnable<Boolean> cir) {
        if (this.player != null && Guns.isGun(this.player.getMainHandItem())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void arachnids$blockWeaponMining(boolean leftClick, CallbackInfo ci) {
        if (this.player != null && Guns.isGun(this.player.getMainHandItem())) {
            ci.cancel();
        }
    }
}
