package com.subnautica.equipment;

import com.subnautica.item.ChipItem;
import com.subnautica.item.OxygenTankItem;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * A {@link net.minecraft.world.Container} view of a diver's {@link DiveGear}, so the menu can use
 * ordinary slots and the gear can stay an immutable attachment.
 *
 * <p>
 * Minecraft's slots expect something mutable they can write into; an attachment only reaches the
 * client when it is set whole. This bridges the two: the container is the working copy a menu
 * edits, and every edit writes the whole set back, which is also what syncs it. The alternative -
 * a mutable handler attached to the player - never tells the client anything, and the HUD would
 * be drawing a tank the server stopped agreeing with.
 */
public class DiveGearContainer extends SimpleContainer
{
    private final LivingEntity owner;

    public DiveGearContainer(LivingEntity owner)
    {
        super(DiveGear.SIZE);
        this.owner = owner;
        DiveGear gear = DiveGear.of(owner);
        for (int slot = 0; slot < DiveGear.SIZE; slot++)
        {
            setItem(slot, gear.get(slot).copy());
        }
    }

    /** A loose container, for a client-side menu that is filled by the server's slot sync. */
    public DiveGearContainer()
    {
        super(DiveGear.SIZE);
        this.owner = null;
    }

    /** Whether a slot will take this item at all. The screen draws no label; this is the rule. */
    public static boolean fits(int slot, ItemStack stack)
    {
        if (stack.isEmpty())
        {
            return true;
        }
        return slot == DiveGear.TANK ? stack.getItem() instanceof OxygenTankItem : stack.getItem() instanceof ChipItem;
    }

    @Override
    public void setChanged()
    {
        super.setChanged();
        if (owner == null)
        {
            return;
        }
        List<ItemStack> stacks = new ArrayList<>(DiveGear.SIZE);
        for (int slot = 0; slot < DiveGear.SIZE; slot++)
        {
            stacks.add(getItem(slot));
        }
        DiveGear.set(owner, DiveGear.of(stacks));
    }
}
