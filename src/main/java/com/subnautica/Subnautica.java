package com.subnautica;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModCreativeTabs;
import com.subnautica.registry.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.ResourceLocation;

/**
 * Entry point loaded on both sides. Client-only wiring lives in
 * {@link com.subnautica.client.SubnauticaClient}, so this class stays safe on a dedicated server.
 */
@Mod(Subnautica.MOD_ID)
public class Subnautica
{
    public static final String MOD_ID = "subnautica";
    public static final Logger LOGGER = LoggerFactory.getLogger("Subnautica");

    public Subnautica(IEventBus modEventBus, ModContainer modContainer)
    {
        ModItems.REGISTER.register(modEventBus);
        ModCreativeTabs.REGISTER.register(modEventBus);
        SubnauticaConfig.registerServer(modContainer, modEventBus);
        modEventBus.addListener(this::commonSetup);
    }

    /** Namespaced identifier helper, so no call site repeats the mod id. */
    public static ResourceLocation id(String path)
    {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
        LOGGER.info("Subnautica common setup complete");
    }
}
