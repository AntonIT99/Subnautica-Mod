package com.subnautica.world;

import com.subnautica.Subnautica;
import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.registry.ModAttachments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import net.minecraft.server.level.ServerPlayer;

/**
 * The one moment a player first stands in the ocean.
 *
 * <p>
 * P12 hangs the story's opening on this, so the flag is set here and now rather than later: a
 * save made before the story exists should still know that its owner has already arrived, or
 * every old world would replay the opening the day it is added.
 *
 * <p>
 * The flag is set whether or not the story is switched on; only what happens next is gated. A
 * player who dives with the story off has still dived.
 */
public final class FirstDescent
{
    private FirstDescent()
    {}

    public static void register(IEventBus bus)
    {
        bus.addListener(FirstDescent::onChangedDimension);
    }

    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event)
    {
        if (event.getTo() != CraterDimension.CRATER || !(event.getEntity() instanceof ServerPlayer player))
        {
            return;
        }
        if (Boolean.TRUE.equals(player.getData(ModAttachments.VISITED_OCEAN.get())))
        {
            return;
        }
        player.setData(ModAttachments.VISITED_OCEAN.get(), Boolean.TRUE);
        if (FeatureSettings.isEnabled(Feature.STORY, player.level()))
        {
            // P12 puts the opening here. Until then the arrival is only recorded.
            Subnautica.LOGGER.debug("{} reached the ocean for the first time", player.getGameProfile().getName());
        }
    }
}
