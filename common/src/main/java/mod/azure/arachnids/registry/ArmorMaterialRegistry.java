package mod.azure.arachnids.registry;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.Map;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.services.ArachnidsServices;

public final class ArmorMaterialRegistry {

    public static final int MOBILE_INFANTRY_DURABILITY = 26;

    public static final Holder<ArmorMaterial> MOBILE_INFANTRY = ArachnidsServices.COMMON_REGISTRY.registerArmorMaterial(
        "mi_armor",
        () -> new ArmorMaterial(
            Map.of(
                ArmorItem.Type.HELMET,
                3,
                ArmorItem.Type.CHESTPLATE,
                7,
                ArmorItem.Type.LEGGINGS,
                6,
                ArmorItem.Type.BOOTS,
                2,
                ArmorItem.Type.BODY,
                7
            ),
            12,
            SoundEvents.ARMOR_EQUIP_IRON,
            () -> Ingredient.of(Items.IRON_INGOT),
            List.of(new ArmorMaterial.Layer(CommonMod.modResource("mi_armor"))),
            1F,
            0F
        )
    );

    private ArmorMaterialRegistry() {}

    public static void initialize() {}
}
