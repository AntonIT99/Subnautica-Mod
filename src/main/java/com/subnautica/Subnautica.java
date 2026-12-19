package com.subnautica;

import com.subnautica.block.GatewayIgnition;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.entity.ReaperLeviathan;
import com.subnautica.equipment.EquipmentTicker;
import com.subnautica.equipment.GearDrops;
import com.subnautica.equipment.ThermalCooking;
import com.subnautica.network.ModNetwork;
import com.subnautica.pda.ScanEntries;
import com.subnautica.pda.VoiceLines;
import com.subnautica.registry.ModArmorMaterials;
import com.subnautica.registry.ModAttachments;
import com.subnautica.registry.ModBlockEntities;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModChunkGenerators;
import com.subnautica.registry.ModCreativeTabs;
import com.subnautica.registry.ModDataComponents;
import com.subnautica.registry.ModEffects;
import com.subnautica.registry.ModEntities;
import com.subnautica.registry.ModFeatures;
import com.subnautica.registry.ModItems;
import com.subnautica.registry.ModMenus;
import com.subnautica.registry.ModPoiTypes;
import com.subnautica.registry.ModRecipes;
import com.subnautica.registry.ModSounds;
import com.subnautica.survival.SurvivalTicker;
import com.subnautica.world.FirstDescent;
import com.subnautica.world.GuestSpawner;
import com.subnautica.world.LeviathanSpawner;
import com.subnautica.world.SeaLevelTracker;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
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
        ModDataComponents.REGISTER.register(modEventBus);
        ModBlocks.REGISTER.register(modEventBus);
        ModPoiTypes.REGISTER.register(modEventBus);
        ModFeatures.REGISTER.register(modEventBus);
        ModFeatures.PLACEMENTS.register(modEventBus);
        ModChunkGenerators.REGISTER.register(modEventBus);
        ModChunkGenerators.BIOME_SOURCES.register(modEventBus);
        ModChunkGenerators.DENSITY_FUNCTIONS.register(modEventBus);
        ModBlockEntities.REGISTER.register(modEventBus);
        ModMenus.REGISTER.register(modEventBus);
        ModRecipes.TYPES.register(modEventBus);
        ModRecipes.SERIALIZERS.register(modEventBus);
        ModEffects.REGISTER.register(modEventBus);
        ModSounds.REGISTER.register(modEventBus);
        ModArmorMaterials.REGISTER.register(modEventBus);
        ModEntities.REGISTER.register(modEventBus);
        ModItems.REGISTER.register(modEventBus);
        ModCreativeTabs.REGISTER.register(modEventBus);
        modEventBus.addListener(ModCreativeTabs::addSpawnEggs);
        ModAttachments.REGISTER.register(modEventBus);
        SubnauticaConfig.registerServer(modContainer, modEventBus);
        modEventBus.addListener(ModEntities::registerAttributes);
        modEventBus.addListener(ModEntities::registerSpawnPlacements);
        modEventBus.addListener(ModNetwork::register);
        modEventBus.addListener(ScanEntries::register);
        modEventBus.addListener(VoiceLines::register);
        modEventBus.addListener(this::commonSetup);
        // The survival loop listens on the game bus, not the mod bus, and acts only on the server.
        SurvivalTicker.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(ReaperLeviathan::holdFast);
        // Publishes each dimension's sea level, which a client cannot work out for itself.
        SeaLevelTracker.register(NeoForge.EVENT_BUS);
        GatewayIgnition.register(NeoForge.EVENT_BUS);
        // Gear a player chose to put on is never gated, so this listens beside the survival loop
        // rather than inside it.
        EquipmentTicker.register(NeoForge.EVENT_BUS);
        ThermalCooking.register(NeoForge.EVENT_BUS);
        // Gear is items, so it obeys Minecraft's rules about dying rather than an attachment flag.
        GearDrops.register(NeoForge.EVENT_BUS);
        FirstDescent.register(NeoForge.EVENT_BUS);
        LeviathanSpawner.register(NeoForge.EVENT_BUS);
        GuestSpawner.register(NeoForge.EVENT_BUS);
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
