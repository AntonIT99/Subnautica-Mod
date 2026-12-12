package com.subnautica.menu;

import com.subnautica.equipment.DiveGear;
import com.subnautica.equipment.DiveGearContainer;
import com.subnautica.registry.ModMenus;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The dive gear screen: a tank slot and two chip slots, with the diver's own inventory under them.
 *
 * <p>
 * A menu of its own rather than slots pushed into the vanilla inventory screen. Adding to that
 * screen means a mixin on it, and this project treats a mixin on anything shared - the HUD
 * included - as a last resort, because Sodium, Iris and any other mod with an opinion about the
 * inventory are all in that same seam. A separate screen behind a key costs the player one
 * keystroke and costs us nothing.
 *
 * <p>
 * The gear slots are the first three, which is what lets {@link #quickMoveStack} read as it does:
 * shift-clicking in the inventory offers a stack to the gear, and shift-clicking in the gear sends
 * it back.
 */
public class DiveGearMenu extends AbstractContainerMenu
{
    private static final int GEAR_SLOT_Y = 36;
    private static final int FIRST_GEAR_SLOT_X = 62;
    private static final int SLOT_PITCH = 18;
    private static final int INVENTORY_X = 8;
    private static final int INVENTORY_Y = 84;
    private static final int HOTBAR_Y = 142;

    private final Container gear;

    /** The client's half: a loose container the server's slot sync fills in. */
    public DiveGearMenu(int containerId, Inventory inventory)
    {
        this(containerId, inventory, new DiveGearContainer());
    }

    public DiveGearMenu(int containerId, Inventory inventory, Container gear)
    {
        super(ModMenus.DIVE_GEAR.get(), containerId);
        this.gear = gear;
        checkContainerSize(gear, DiveGear.SIZE);

        for (int slot = 0; slot < DiveGear.SIZE; slot++)
        {
            addSlot(new GearSlot(gear, slot, FIRST_GEAR_SLOT_X + slot * SLOT_PITCH, GEAR_SLOT_Y));
        }
        for (int row = 0; row < 3; row++)
        {
            for (int column = 0; column < 9; column++)
            {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * SLOT_PITCH, INVENTORY_Y + row * SLOT_PITCH));
            }
        }
        for (int column = 0; column < 9; column++)
        {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * SLOT_PITCH, HOTBAR_Y));
        }
    }

    /** Always: it is the diver's own body, so there is no block to stand near and none to walk away from. */
    @Override
    public boolean stillValid(Player player)
    {
        return player.isAlive();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        Slot slot = slots.get(index);
        if (!slot.hasItem())
        {
            return ItemStack.EMPTY;
        }
        ItemStack inSlot = slot.getItem();
        ItemStack original = inSlot.copy();

        if (index < DiveGear.SIZE)
        {
            if (!moveItemStackTo(inSlot, DiveGear.SIZE, slots.size(), true))
            {
                return ItemStack.EMPTY;
            }
        }
        else if (!moveIntoGear(inSlot))
        {
            return ItemStack.EMPTY;
        }

        if (inSlot.isEmpty())
        {
            slot.setByPlayer(ItemStack.EMPTY);
        }
        else
        {
            slot.setChanged();
        }
        return original;
    }

    /**
     * Offers a stack to each gear slot that will take it, one at a time.
     *
     * <p>
     * Not {@code moveItemStackTo} over the range: that helper merges into whatever is there and
     * ignores a slot's own opinion of what belongs in it, so a chip would happily end up stacked
     * on the tank. Each slot is asked.
     */
    private boolean moveIntoGear(ItemStack stack)
    {
        for (int slot = 0; slot < DiveGear.SIZE; slot++)
        {
            if (gear.getItem(slot).isEmpty() && DiveGearContainer.fits(slot, stack) && moveItemStackTo(stack, slot, slot + 1, false))
            {
                return true;
            }
        }
        return false;
    }

    /** A slot that only takes what belongs in it, and holds one of it. */
    private static final class GearSlot extends Slot
    {
        private GearSlot(Container container, int slot, int x, int y)
        {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack)
        {
            return DiveGearContainer.fits(getSlotIndex(), stack);
        }

        @Override
        public int getMaxStackSize()
        {
            return 1;
        }
    }
}
