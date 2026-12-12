package com.subnautica.survival;

import com.subnautica.item.OxygenTankItem;

import net.minecraft.world.item.ItemStack;

/**
 * An {@link AirSource} backed by a tank the player is wearing. The stack is the storage, so a drain
 * is written straight onto the item and no second copy of the charge exists anywhere.
 */
public record ItemAirSource(ItemStack stack, OxygenTankItem tank) implements AirSource
{
    @Override
    public int charge()
    {
        return Math.min(OxygenTankItem.charge(stack), capacity());
    }

    @Override
    public int capacity()
    {
        return tank.capacity();
    }

    @Override
    public int drain(int ticks)
    {
        int taken = Math.clamp(ticks, 0, charge());
        if (taken > 0)
        {
            OxygenTankItem.setCharge(stack, charge() - taken);
        }
        return taken;
    }

    @Override
    public int refill(int ticks)
    {
        int added = Math.clamp(ticks, 0, space());
        if (added > 0)
        {
            OxygenTankItem.setCharge(stack, charge() + added);
        }
        return added;
    }
}
