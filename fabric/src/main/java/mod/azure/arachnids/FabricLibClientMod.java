package mod.azure.arachnids;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.client.render.ArmRig;
import mod.azure.arachnids.client.render.FlameTrailRenderer;
import mod.azure.arachnids.client.render.FlareRenderer;
import mod.azure.arachnids.client.render.GlowQueue;
import mod.azure.arachnids.client.render.WeaponProjectileRenderer;
import mod.azure.arachnids.client.renderer.*;
import mod.azure.arachnids.client.weapon.ClientWeaponState;
import mod.azure.arachnids.client.weapon.NukeEffects;
import mod.azure.arachnids.client.weapon.WeaponClient;
import mod.azure.arachnids.client.weapon.WeaponKeyMappings;
import mod.azure.arachnids.network.NukeBlastPayload;
import mod.azure.arachnids.network.ReloadStatusPayload;
import mod.azure.arachnids.registry.EntityRegistry;

public class FabricLibClientMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(EntityRegistry.WARRIORBUG.get(), WarriorBugRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.WORKERBUG.get(), WorkerBugRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.HOPPERBUG.get(), HopperBugRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.CHARIOTBUG.get(), ChariotBugRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.BRAINBUG.get(), BrainBugRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.PLASMABUG.get(), PlasmaBugRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.TANKERBUG.get(), TankerBugRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.SCORPIONBUG.get(), ScorpionBugRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.PLASMA_SHELL.get(), PlasmaProjectileRenderer.sized(2.2F));
        EntityRendererRegistry.register(EntityRegistry.SCORPION_BOLT.get(), PlasmaProjectileRenderer.sized(1.0F));
        EntityRendererRegistry.register(EntityRegistry.WARRIOR_PLASMA.get(), PlasmaProjectileRenderer.purple(0.55F));
        EntityRendererRegistry.register(EntityRegistry.TIGER_WARRIOR.get(), TigerWarriorBugRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.PLASMA_WARRIOR.get(), PlasmaWarriorBugRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.FIREFLY.get(), FireflyBugRenderer::new);
        EntityRendererRegistry.register(
            EntityRegistry.TACTICAL_OXYGEN_NUKE.get(),
            WeaponProjectileRenderer::nuke
        );
        EntityRendererRegistry.register(EntityRegistry.FRAG_GRENADE.get(), WeaponProjectileRenderer::grenade);
        EntityRendererRegistry.register(EntityRegistry.FLARE.get(), FlareRenderer::new);
        EntityRendererRegistry.register(EntityRegistry.FLAME_TRAIL.get(), FlameTrailRenderer::new);
        WorldRenderEvents.LAST.register(context -> GlowQueue.flush());
        WeaponClient.registerItemRenderers();
        WeaponKeyMappings.ALL.forEach(KeyBindingHelper::registerKeyBinding);
        ClientTickEvents.START_CLIENT_TICK.register(WeaponClient::beforeTick);
        ClientTickEvents.END_CLIENT_TICK.register(WeaponClient::afterTick);
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new ArmRigListener());
        ClientPlayNetworking.registerGlobalReceiver(
            ReloadStatusPayload.TYPE,
            (payload, context) -> ClientWeaponState.onReloadStatus(payload.ticks())
        );
        ClientPlayNetworking.registerGlobalReceiver(
            NukeBlastPayload.TYPE,
            (payload, context) -> NukeEffects.detonate(payload)
        );
    }

    private static final class ArmRigListener implements SimpleSynchronousResourceReloadListener {

        @Override
        public ResourceLocation getFabricId() {
            return CommonMod.modResource("arm_rigs");
        }

        @Override
        public void onResourceManagerReload(@NotNull ResourceManager manager) {
            ArmRig.reload(manager);
        }
    }
}
