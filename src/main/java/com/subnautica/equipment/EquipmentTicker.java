package com.subnautica.equipment;

import com.subnautica.Subnautica;
import com.subnautica.item.OxygenTankItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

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
    /** One id for the tank's weight, so applying it twice replaces rather than stacks. */
    private static final ResourceLocation TANK_WEIGHT = Subnautica.id("gear_tank_weight");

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
        applyTankWeight(player);
    }

    /**
     * Makes a heavy tank heavy when it is worn in the gear screen rather than in a chest slot.
     *
     * <p>
     * Vanilla applies an item's attribute modifiers from its equipment slots, and the gear screen
     * is not one of them, so a tank moved there would have quietly stopped costing anything. The
     * modifier is transient - it is recomputed from the gear every tick and never saved, so a
     * crash, a slot edited by a command or a tank taken off by any route cannot leave a diver
     * permanently slow.
     *
     * <p>
     * Only written when it differs from what is already on the attribute, so the usual case is a
     * comparison and nothing else.
     */
    private static void applyTankWeight(ServerPlayer player)
    {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null)
        {
            return;
        }
        double drag = DiveGear.of(player).get(DiveGear.TANK).getItem() instanceof OxygenTankItem tank ? tank.drag() : 0.0;
        AttributeModifier applied = speed.getModifier(TANK_WEIGHT);
        if (drag <= 0.0)
        {
            if (applied != null)
            {
                speed.removeModifier(TANK_WEIGHT);
            }
            return;
        }
        if (applied == null || applied.amount() != -drag)
        {
            speed.removeModifier(TANK_WEIGHT);
            speed.addTransientModifier(new AttributeModifier(TANK_WEIGHT, -drag, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }
}
