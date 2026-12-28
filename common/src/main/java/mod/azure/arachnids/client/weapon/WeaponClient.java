package mod.azure.arachnids.client.weapon;

import mod.azure.azurelib.common.render.item.AzItemRendererRegistry;
import net.minecraft.client.Minecraft;

import mod.azure.arachnids.client.render.GunRenderer;
import mod.azure.arachnids.client.render.WeaponItemRenderer;
import mod.azure.arachnids.registry.ItemRegistry;

public final class WeaponClient {

    private WeaponClient() {}

    public static void registerItemRenderers() {
        for (var gun : ItemRegistry.GUNS) {
            var item = gun.get();
            AzItemRendererRegistry.register(item, () -> new GunRenderer(item.stats()));
        }
        AzItemRendererRegistry.register(
            ItemRegistry.TACTICAL_OXYGEN_NUKE.get(),
            () -> new WeaponItemRenderer("ton", "tactical_oxygen_nuke")
        );
        AzItemRendererRegistry.register(
            ItemRegistry.MX90_GRENADE.get(),
            () -> new WeaponItemRenderer("mz90", "mz-90_fragmentation_grenade")
        );
    }

    public static void beforeTick(Minecraft minecraft) {
        WeaponInputHandler.tick(minecraft);
    }

    public static void afterTick(Minecraft minecraft) {
        WeaponLocomotionDriver.tick(minecraft);
        NukeEffects.tick(minecraft);
    }
}
