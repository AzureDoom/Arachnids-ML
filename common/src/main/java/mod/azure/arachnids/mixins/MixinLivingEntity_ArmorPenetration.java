package mod.azure.arachnids.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import mod.azure.arachnids.weapon.PenetratingDamageSource;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_ArmorPenetration {

    @ModifyExpressionValue(
        method = "getDamageAfterArmorAbsorb",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getArmorValue()I")
    )
    private int arachnids$pierceArmor(int armor, @Local(argsOnly = true) DamageSource source) {
        return source instanceof PenetratingDamageSource penetrating ? penetrating.reduce(armor) : armor;
    }
}
