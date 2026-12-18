package com.subnautica.client;

import com.subnautica.Subnautica;
import com.subnautica.client.hud.CompassHudLayer;
import com.subnautica.client.hud.HypnosisOverlayLayer;
import com.subnautica.client.hud.OxygenDisplay;
import com.subnautica.client.hud.OxygenHudLayer;
import com.subnautica.client.hud.OxygenVignetteLayer;
import com.subnautica.client.render.UnderwaterRendering;
import com.subnautica.client.render.WornGearRendering;
import com.subnautica.client.render.entity.DressBook;
import com.subnautica.client.render.entity.FaunaRenderer;
import com.subnautica.client.screen.DatabankScreen;
import com.subnautica.client.screen.DiveGearScreen;
import com.subnautica.client.screen.FabricatorScreen;
import com.subnautica.compat.DistantHorizonsCompat;
import com.subnautica.compat.IrisCompat;
import com.subnautica.compat.OptionalMods;
import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.network.ModNetwork;
import com.subnautica.registry.ModEntities;
import com.subnautica.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Client-only entry point. Keeping renderers, screens and the shader/LOD integrations behind
 * {@link Dist#CLIENT} is what lets the same jar load on a dedicated server.
 */
@Mod(value = Subnautica.MOD_ID, dist = Dist.CLIENT)
public class SubnauticaClient
{
    public SubnauticaClient(IEventBus modEventBus, ModContainer modContainer)
    {
        // Presentation preferences are the player's, so the client config is registered here and
        // a dedicated server never sees it.
        SubnauticaConfig.registerClient(modContainer);
        modEventBus.addListener(this::clientSetup);
        modEventBus.addListener(RegisterGuiLayersEvent.class, SubnauticaClient::registerGuiLayers);
        modEventBus.addListener(EntityRenderersEvent.RegisterRenderers.class, SubnauticaClient::registerEntityRenderers);
        // The 4546B pack's creatures: its item models, and the dresses that say who wears them.
        modEventBus.addListener(ModelEvent.RegisterAdditional.class, DressBook::registerModels);
        modEventBus.addListener(RegisterClientReloadListenersEvent.class, DressBook::registerReloadListener);
        modEventBus.addListener(RegisterMenuScreensEvent.class, event ->
        {
            event.register(ModMenus.FABRICATOR.get(), FabricatorScreen::new);
            event.register(ModMenus.DIVE_GEAR.get(), DiveGearScreen::new);
        });

        modEventBus.addListener(RegisterKeyMappingsEvent.class, event ->
        {
            event.register(ModKeyMappings.DATABANK);
            event.register(ModKeyMappings.DIVE_GEAR);
        });

        NeoForge.EVENT_BUS.addListener(RenderGuiLayerEvent.Pre.class, SubnauticaClient::hideVanillaAirMeter);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, SubnauticaClient::openDatabankIfAsked);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, SubnauticaClient::openDiveGearIfAsked);
        UnderwaterRendering.register(NeoForge.EVENT_BUS);
        // Behind the presence check because DistantHorizonsCompat resolves Distant Horizons classes.
        if (OptionalMods.isLoaded(OptionalMods.DISTANT_HORIZONS))
        {
            DistantHorizonsCompat.register(NeoForge.EVENT_BUS);
        }
        WornGearRendering.register();
        VoiceWatcher.register(NeoForge.EVENT_BUS);
        // Our own development bridge, when a run asked for it. The literal mod id is deliberate:
        // naming a constant from the bridge would load a bridge class before the check that exists
        // to prevent exactly that.
        if (ModList.get().isLoaded("testbridge"))
        {
            SubnauticaBridgeHooks.register();
        }
        // A fresh player has no history worth animating from.
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> onJoin());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.Clone.class, event -> OxygenDisplay.forget());
    }

    private static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event)
    {
        event.registerEntityRenderer(ModEntities.PEEPER.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.BLEEDER.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.CRASHFISH.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.STALKER.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.AMPEEL.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.MESMER.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.CRABSNAKE.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.SANDSHARK.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.BLADDERFISH.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.HOVERFISH.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.ROCKGRUB.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.CUDDLEFISH.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.BOOMERANG.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.HOLEFISH.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.REGINALD.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.EYEYE.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.BITER.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.BLIGHTER.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.CAVE_CRAWLER.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.BLOOD_CRAWLER.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.LAVA_LARVA.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.LAVA_LIZARD.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.BONESHARK.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.CRABSQUID.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.RIVER_PROWLER.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.WARPER.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.GASOPOD.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.REAPER_LEVIATHAN.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.GHOST_LEVIATHAN.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.SEA_DRAGON_LEVIATHAN.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.REEFBACK_LEVIATHAN.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.SEA_TREADER_LEVIATHAN.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.SEA_EMPEROR_LEVIATHAN.get(), FaunaRenderer::new);
        event.registerEntityRenderer(ModEntities.SEA_EMPEROR_BABY.get(), FaunaRenderer::new);
    }

    private void clientSetup(final FMLClientSetupEvent event)
    {
        if (Subnautica.LOGGER.isInfoEnabled())
        {
            // Asked inside the guard because describing the stack walks the loaded mod list.
            Subnautica.LOGGER.info("Subnautica client setup complete; detected rendering stack: {}", OptionalMods.describeRenderingStack());
        }
        // The presence check comes first: IrisCompat resolves Iris classes, so it must never be
        // entered when Iris is absent. Whether a pack is actually in use is not asked here — at
        // setup time Iris has not built a pipeline yet and would answer "no" however the game is
        // configured, which is worse than not asking. That line is logged on joining a world.
        if (OptionalMods.isLoaded(OptionalMods.IRIS))
        {
            Subnautica.LOGGER.info("Iris present, API revision {}", IrisCompat.apiRevision());
        }
    }

    /**
     * Joining a world is the first moment Iris can answer whether it is rendering with a pack, and
     * the moment that answer belongs in the log: a report about how water looked is unreadable
     * without it.
     */
    private static void onJoin()
    {
        OxygenDisplay.forget();
        // The voice starts over with the world: a moment from the last one would fire a backlog.
        VoiceWatcher.forget();
        if (OptionalMods.isLoaded(OptionalMods.IRIS))
        {
            Subnautica.LOGGER.info("Iris shader pack in use: {}", IrisCompat.isShaderPackInUse());
        }
    }

    /**
     * Opens the databank on its key. A loop over {@code consumeClick} rather than a single call,
     * because the queue can hold more than one press from a laggy tick and leaving them in it makes
     * the screen reopen the next time the player closes it.
     */
    private static void openDatabankIfAsked(final ClientTickEvent.Post event)
    {
        Minecraft minecraft = Minecraft.getInstance();
        boolean pressed = false;
        while (ModKeyMappings.DATABANK.consumeClick())
        {
            pressed = true;
        }
        if (pressed && minecraft.player != null && minecraft.screen == null)
        {
            minecraft.setScreen(new DatabankScreen());
        }
    }

    /**
     * Asks the server for the gear screen. The client cannot open it itself: the container is the
     * server's, and a screen opened locally would be a menu with nothing behind it.
     */
    private static void openDiveGearIfAsked(final ClientTickEvent.Post event)
    {
        Minecraft minecraft = Minecraft.getInstance();
        boolean pressed = false;
        while (ModKeyMappings.DIVE_GEAR.consumeClick())
        {
            pressed = true;
        }
        if (pressed && minecraft.player != null && minecraft.screen == null)
        {
            PacketDistributor.sendToServer(new ModNetwork.OpenDiveGear());
        }
    }

    private static void registerGuiLayers(final RegisterGuiLayersEvent event)
    {
        var oxygenLayer = OptionalMods.isLoaded("testbridge") ? SubnauticaBridgeHooks.observedOxygenLayer() : new OxygenHudLayer(reading ->
        {
            // Frame observations belong to bridged development clients.
        });
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, Subnautica.id("oxygen"), oxygenLayer);
        // Above the hotbar rather than over everything: it is a readout, and it should be hidden
        // by a screen like the rest of the HUD is.
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, Subnautica.id("compass"), new CompassHudLayer());
        // Above everything else: it is a state of the player, not a part of the HUD, and it should
        // dim the hotbar and the chat along with the rest of the screen.
        event.registerAboveAll(Subnautica.id("oxygen_vignette"), new OxygenVignetteLayer());
        event.registerAboveAll(Subnautica.id("hypnosis"), new HypnosisOverlayLayer());
    }

    /**
     * Hides Minecraft's bubble row while our oxygen rules are the ones in force. The server keeps
     * vanilla air full so that vanilla drowning can never fire alongside ours, which would
     * otherwise leave a row of ten full bubbles on screen through an entire dive.
     */
    private static void hideVanillaAirMeter(final RenderGuiLayerEvent.Pre event)
    {
        if (!VanillaGuiLayers.AIR_LEVEL.equals(event.getName()))
        {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && FeatureSettings.isEnabled(Feature.CUSTOM_OXYGEN, player.level()))
        {
            event.setCanceled(true);
        }
    }
}
