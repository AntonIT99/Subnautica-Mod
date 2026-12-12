package com.subnautica.survival;

import com.subnautica.equipment.DiveGear;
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
 * the server drains can never be different tanks. P9 adds a vehicle cabin as a source that is not
 * an item at all.
 *
 * <p>
 * The gear slot is asked before the chest, and the chest is still asked at all for two reasons:
 * a world saved before the gear screen existed has tanks in chest slots, and an armour stand or a
 * mob has no gear attachment but can wear one. Neither case is worth stranding, and both fall out
 * of asking in order rather than of a migration.
 */
public final class AirSources
{
    /** The armour slots a tank can still supply air from, in the order they are asked. */
    private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.CHEST);

    private AirSources()
    {}

    /** The active source, charged or not, so a HUD can show an empty tank rather than no tank. */
    public static Optional<AirSource> active(LivingEntity entity)
    {
        ItemStack equipped = DiveGear.of(entity).get(DiveGear.TANK);
        if (equipped.getItem() instanceof OxygenTankItem tank)
        {
            return Optional.of(new GearAirSource(entity, new ItemAirSource(equipped, tank)));
        }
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
