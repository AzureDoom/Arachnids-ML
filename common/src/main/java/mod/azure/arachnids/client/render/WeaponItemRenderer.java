package mod.azure.arachnids.client.render;

import mod.azure.azurelib.common.render.item.AzItemRenderer;
import mod.azure.azurelib.common.render.item.AzItemRendererConfig;
import net.minecraft.resources.ResourceLocation;

import mod.azure.arachnids.CommonMod;

public class WeaponItemRenderer extends AzItemRenderer {

    public WeaponItemRenderer(String model, String texture) {
        this(AzItemRendererConfig.builder(model(model), texture(texture)).build());
    }

    protected WeaponItemRenderer(AzItemRendererConfig config) {
        super(config);
    }

    protected static ResourceLocation model(String id) {
        return CommonMod.modResource("geo/item/" + id + ".geo.json");
    }

    protected static ResourceLocation texture(String id) {
        return CommonMod.modResource("textures/item/" + id + ".png");
    }

    protected static ResourceLocation animations(String id) {
        return CommonMod.modResource("animations/item/" + id + ".animation.json");
    }
}
