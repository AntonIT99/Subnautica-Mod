package com.subnautica.survival;

import com.subnautica.item.OxygenTankItem;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

/**
 * Finds the air source a player is currently breathing from.
 *
 * <p>
 * One place, asked by both the survival loop and the HUD, so the bar a player sees and the tank
 * the server drains can never be different tanks. P5 adds slots to {@link #SLOTS} and the
 * preference between a worn tank and a designated spare; P9 adds a vehicle cabin as a source that
 * is not an item at all.
 */
public final class AirSources
{
    /** The slots a tank can supply air from, in the order they are asked. */
    private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.CHEST);

    private AirSources()
    {}

    /** The active source, charged or not, so a HUD can show an empty tank rather than no tank. */
    public static Optional<AirSource> active(LivingEntity entity)
    {
        for (EquipmentSlot slot : SLOTS)
        {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.getItem() instanceof OxygenTankItem tank)
            {
                return Optional.of(new ItemAirSource(stack, tank));
            }
        }
        return Optional.empty();
    }
}
