package mod.azure.arachnids.mixins.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.azure.arachnids.client.weapon.WeaponHud;

@Mixin(Gui.class)
public abstract class MixinGui_WeaponHud {

    @Inject(method = "render", at = @At("HEAD"))
    private void arachnids$renderScope(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        WeaponHud.renderScope(graphics);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void arachnids$renderWeaponHud(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        WeaponHud.render(graphics);
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void arachnids$replaceCrosshair(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (WeaponHud.replacesCrosshair()) {
            ci.cancel();
        }
    }
}
