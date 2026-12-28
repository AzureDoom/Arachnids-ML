package mod.azure.arachnids.mixins.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.azure.arachnids.weapon.Guns;

@Mixin(ItemInHandRenderer.class)
public abstract class MixinItemInHandRenderer_WeaponHold {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private float mainHandHeight;

    @Shadow
    private ItemStack mainHandItem;

    @Inject(method = "tick", at = @At("TAIL"))
    private void arachnids$holdSteady(CallbackInfo ci) {
        var player = this.minecraft.player;
        if (player == null) {
            return;
        }
        var held = player.getMainHandItem();
        if (Guns.isGun(this.mainHandItem) && ItemStack.isSameItem(this.mainHandItem, held)) {
            this.mainHandHeight = 1F;
            this.mainHandItem = held;
        }
    }

    @Inject(method = "itemUsed", at = @At("HEAD"), cancellable = true)
    private void arachnids$skipUseDip(InteractionHand hand, CallbackInfo ci) {
        if (hand == InteractionHand.MAIN_HAND && Guns.isGun(this.mainHandItem)) {
            ci.cancel();
        }
    }
}
