package com.subnautica.crafting;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.List;

/**
 * What the fabricator is holding when it asks whether anything can be made from it.
 *
 * <p>
 * A list rather than a grid: position carries no meaning here, so two titanium in the first slot
 * and two in the second are the same input as four in one.
 */
public record FabricatorInput(List<ItemStack> slots) implements RecipeInput
{
    @Override
    public ItemStack getItem(int slot)
    {
        return slots.get(slot);
    }

    @Override
    public int size()
    {
        return slots.size();
    }
}
