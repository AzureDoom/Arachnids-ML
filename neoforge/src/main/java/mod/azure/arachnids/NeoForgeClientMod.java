package mod.azure.arachnids;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

import mod.azure.arachnids.client.render.ArmRig;
import mod.azure.arachnids.client.render.FlameTrailRenderer;
import mod.azure.arachnids.client.render.FlareRenderer;
import mod.azure.arachnids.client.render.GlowQueue;
import mod.azure.arachnids.client.render.WeaponProjectileRenderer;
import mod.azure.arachnids.client.renderer.*;
import mod.azure.arachnids.client.weapon.WeaponClient;
import mod.azure.arachnids.client.weapon.WeaponKeyMappings;
import mod.azure.arachnids.registry.EntityRegistry;

@EventBusSubscriber(modid = CommonMod.MOD_ID, value = Dist.CLIENT)
public class NeoForgeClientMod {

    @SubscribeEvent
    public static void registerRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityRegistry.WARRIORBUG.get(), WarriorBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.WORKERBUG.get(), WorkerBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.HOPPERBUG.get(), HopperBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.CHARIOTBUG.get(), ChariotBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.BRAINBUG.get(), BrainBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.PLASMABUG.get(), PlasmaBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.TANKERBUG.get(), TankerBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.SCORPIONBUG.get(), ScorpionBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.PLASMA_SHELL.get(), PlasmaProjectileRenderer.sized(2.2F));
        event.registerEntityRenderer(EntityRegistry.SCORPION_BOLT.get(), PlasmaProjectileRenderer.sized(1.0F));
        event.registerEntityRenderer(EntityRegistry.WARRIOR_PLASMA.get(), PlasmaProjectileRenderer.purple(0.55F));
        event.registerEntityRenderer(EntityRegistry.TIGER_WARRIOR.get(), TigerWarriorBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.PLASMA_WARRIOR.get(), PlasmaWarriorBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.FIREFLY.get(), FireflyBugRenderer::new);
        event.registerEntityRenderer(EntityRegistry.TACTICAL_OXYGEN_NUKE.get(), WeaponProjectileRenderer::nuke);
        event.registerEntityRenderer(EntityRegistry.FRAG_GRENADE.get(), WeaponProjectileRenderer::grenade);
        event.registerEntityRenderer(EntityRegistry.FLARE.get(), FlareRenderer::new);
        event.registerEntityRenderer(EntityRegistry.FLAME_TRAIL.get(), FlameTrailRenderer::new);
    }

    @SubscribeEvent
    public static void registerKeys(final RegisterKeyMappingsEvent event) {
        WeaponKeyMappings.ALL.forEach(event::register);
    }

    @SubscribeEvent
    public static void registerReloadListeners(final RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) ArmRig::reload);
    }

    @SubscribeEvent
    public static void onClientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(WeaponClient::registerItemRenderers);
        NeoForge.EVENT_BUS.addListener(
            (ClientTickEvent.Pre tick) -> WeaponClient.beforeTick(Minecraft.getInstance())
        );
        NeoForge.EVENT_BUS.addListener(
            (ClientTickEvent.Post tick) -> WeaponClient.afterTick(Minecraft.getInstance())
        );
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent stage) -> {
            if (stage.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                GlowQueue.flush();
            }
        });
    }
}
