package com.subnautica.client;

import com.subnautica.Subnautica;
import com.subnautica.client.hud.OxygenDisplay;
import com.subnautica.client.hud.OxygenHudLayer;
import com.subnautica.client.hud.OxygenVignetteLayer;
import com.subnautica.compat.OptionalMods;
import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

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

        NeoForge.EVENT_BUS.addListener(RenderGuiLayerEvent.Pre.class, SubnauticaClient::hideVanillaAirMeter);
        // A fresh player has no history worth animating from.
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> OxygenDisplay.forget());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.Clone.class, event -> OxygenDisplay.forget());
    }

    private void clientSetup(final FMLClientSetupEvent event)
    {
        Subnautica.LOGGER.info("Subnautica client setup complete; detected rendering stack: {}", OptionalMods.describeRenderingStack());
    }

    private static void registerGuiLayers(final RegisterGuiLayersEvent event)
    {
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, Subnautica.id("oxygen"), new OxygenHudLayer());
        // Above everything else: it is a state of the player, not a part of the HUD, and it should
        // dim the hotbar and the chat along with the rest of the screen.
        event.registerAboveAll(Subnautica.id("oxygen_vignette"), new OxygenVignetteLayer());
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
