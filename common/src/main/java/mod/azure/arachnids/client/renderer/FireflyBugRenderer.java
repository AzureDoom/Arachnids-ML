package mod.azure.arachnids.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import mod.azure.arachnids.CommonMod;

public class FireflyBugRenderer extends HopperBugRenderer {

    private static final ResourceLocation TEXTURE = CommonMod.modResource("textures/entity/hopper_2.png");

    public FireflyBugRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE);
    }
}
