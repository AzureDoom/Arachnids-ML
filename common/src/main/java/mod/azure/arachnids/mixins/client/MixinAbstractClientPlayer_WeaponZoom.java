package mod.azure.arachnids.mixins.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.arachnids.client.weapon.ScopeView;

@Mixin(AbstractClientPlayer.class)
public abstract class MixinAbstractClientPlayer_WeaponZoom {

    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void arachnids$zoom(CallbackInfoReturnable<Float> cir) {
        if ((Object) this == Minecraft.getInstance().player) {
            cir.setReturnValue(ScopeView.fieldOfView(cir.getReturnValueF()));
        }
    }
}
