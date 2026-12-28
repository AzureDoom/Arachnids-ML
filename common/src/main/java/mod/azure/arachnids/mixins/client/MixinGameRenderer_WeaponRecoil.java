package mod.azure.arachnids.mixins.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.azure.arachnids.client.weapon.RecoilHandler;

@Mixin(GameRenderer.class)
public abstract class MixinGameRenderer_WeaponRecoil {

    @Inject(method = "render", at = @At("HEAD"))
    private void arachnids$applyRecoil(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        RecoilHandler.onFrame();
    }
}
