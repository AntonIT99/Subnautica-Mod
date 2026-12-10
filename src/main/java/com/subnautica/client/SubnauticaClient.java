package com.subnautica.client;

import com.subnautica.Subnautica;
import com.subnautica.compat.OptionalMods;
import com.subnautica.config.SubnauticaConfig;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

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
    }

    private void clientSetup(final FMLClientSetupEvent event)
    {
        Subnautica.LOGGER.info("Subnautica client setup complete; detected rendering stack: {}", OptionalMods.describeRenderingStack());
    }
}
