package mod.azure.arachnids.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import mod.azure.arachnids.CommonMod;

public class PlasmaWarriorBugRenderer extends WarriorBugRenderer {

    private static final ResourceLocation TEXTURE = CommonMod.modResource("textures/entity/soldier_2.png");

    public PlasmaWarriorBugRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE);
    }
}
