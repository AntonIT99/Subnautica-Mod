package com.subnautica.equipment;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

/**
 * What worn gear does on its own, once per player per tick, on the server.
 *
 * <p>
 * Kept apart from {@link com.subnautica.survival.SurvivalTicker} because the survival loop is
 * about staying alive and this is about equipment working - and because the survival loop is
 * gated by its feature switches, while gear a player chose to put on is never gated. Acting on
 * equipment the player equipped is the player acting, which is the rule the whole mod follows:
 * automatic rules get a switch, deliberate ones do not.
 */
public final class EquipmentTicker
{
    private EquipmentTicker()
    {}

    public static void register(IEventBus gameEventBus)
    {
        gameEventBus.addListener(PlayerTickEvent.Post.class, EquipmentTicker::onPlayerTick);
    }

    private static void onPlayerTick(final PlayerTickEvent.Post event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player))
        {
            return;
        }
        // Both hands, main first: a diver towing a seaglide with a scanner in the off hand should
        // fill the thing they are using, and only one hand is fed per tick.
        if (SwimCharge.isGenerating(player) && SwimCharge.charge(player.getItemInHand(InteractionHand.MAIN_HAND)) == 0)
        {
            SwimCharge.charge(player.getItemInHand(InteractionHand.OFF_HAND));
        }
    }
}
