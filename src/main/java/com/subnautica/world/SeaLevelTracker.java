package com.subnautica.world;

import com.subnautica.registry.ModAttachments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentSync;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Publishes each dimension's sea level from the server, where the chunk generator knows it, into
 * the synced attachment both sides read through {@link Depths#seaLevel}.
 *
 * <p>
 * Runs on the server only. It is a handful of lines because the value never changes while a
 * level is loaded: read it once when the level loads, and make sure a player who arrives later or
 * travels in gets told.
 */
public final class SeaLevelTracker
{
    private SeaLevelTracker()
    {}

    public static void register(IEventBus gameEventBus)
    {
        gameEventBus.addListener(LevelEvent.Load.class, SeaLevelTracker::onLevelLoad);
        // Joining is handled by NeoForge, which syncs a level's attachments as it hands the level
        // to a player. Travelling between dimensions is not, so these two close that gap: without
        // them a diver arriving in the ocean would render fog against the Overworld's sea level.
        gameEventBus.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, event -> resend(event.getEntity()));
        gameEventBus.addListener(PlayerEvent.PlayerRespawnEvent.class, event -> resend(event.getEntity()));
    }

    private static void onLevelLoad(final LevelEvent.Load event)
    {
        if (event.getLevel() instanceof ServerLevel level)
        {
            level.setData(ModAttachments.SEA_LEVEL.get(), level.getChunkSource().getGenerator().getSeaLevel());
        }
    }

    private static void resend(net.minecraft.world.entity.player.Player player)
    {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.level() instanceof ServerLevel level)
        {
            AttachmentSync.syncInitialLevelAttachments(level, serverPlayer);
        }
    }
}
