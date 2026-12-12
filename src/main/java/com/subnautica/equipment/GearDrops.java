package com.subnautica.equipment;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;

/**
 * What happens to a diver's gear when they die, and when they come back.
 *
 * <p>
 * Gear is items, so it follows Minecraft's rules about items rather than inventing its own: it
 * drops on death unless the world keeps inventories, and it is carried across the respawn in the
 * same breath. The attachment is deliberately <b>not</b> {@code copyOnDeath} - that flag would
 * keep a copy as well as dropping the original, and a tank would double on every death.
 *
 * <p>
 * The clone handler also runs for a respawn that was not a death - returning from the End, mostly
 * - which is why it copies rather than asking what happened. A living player who steps through a
 * portal should not arrive with their tank missing.
 */
public final class GearDrops
{
    private GearDrops()
    {}

    public static void register(IEventBus gameEventBus)
    {
        gameEventBus.addListener(LivingDeathEvent.class, GearDrops::onDeath);
        gameEventBus.addListener(PlayerEvent.Clone.class, GearDrops::onClone);
    }

    private static void onDeath(final LivingDeathEvent event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY))
        {
            return;
        }
        DiveGear gear = DiveGear.of(player);
        if (gear.isEmpty())
        {
            return;
        }
        for (ItemStack stack : gear.items())
        {
            if (!stack.isEmpty())
            {
                // Tossed as the player's own drop, so it lands where they fell and carries their
                // name for anyone's death-chest mod to pick up.
                player.drop(stack.copy(), true, false);
            }
        }
        DiveGear.set(player, DiveGear.EMPTY);
    }

    private static void onClone(final PlayerEvent.Clone event)
    {
        DiveGear carried = DiveGear.of(event.getOriginal());
        if (!carried.isEmpty())
        {
            DiveGear.set(event.getEntity(), carried);
        }
    }
}
