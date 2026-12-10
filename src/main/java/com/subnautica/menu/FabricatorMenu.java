package com.subnautica.menu;

import com.subnautica.block.FabricatorBlockEntity;
import com.subnautica.registry.ModMenus;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * What the player sees of the machine: three slots to put materials in, one the result waits in,
 * and a number that says how far along it is.
 *
 * <p>
 * The output slot refuses anything placed by hand. A machine whose result slot can be filled
 * with the wrong item is a machine that stops working for a reason nobody can see.
 */
public class FabricatorMenu extends AbstractContainerMenu
{
    private static final int PLAYER_INVENTORY_ROWS = 3;
    private static final int PLAYER_INVENTORY_COLUMNS = 9;
    private static final int HOTBAR_SLOTS = PLAYER_INVENTORY_COLUMNS;
    private static final int MACHINE_SLOTS = FabricatorBlockEntity.SLOTS;

    private final Container machine;
    private final ContainerData progress;

    /** Client side: the server will fill these in, so empty stand-ins are enough to build the screen. */
    public FabricatorMenu(int containerId, Inventory playerInventory)
    {
        this(containerId, playerInventory, new SimpleContainer(MACHINE_SLOTS), new SimpleContainerData(2));
    }

    public FabricatorMenu(int containerId, Inventory playerInventory, Container machine, ContainerData progress)
    {
        super(ModMenus.FABRICATOR.get(), containerId);
        this.machine = machine;
        this.progress = progress;
        checkContainerSize(machine, MACHINE_SLOTS);
        addDataSlots(progress);

        for (int slot = 0; slot < FabricatorBlockEntity.INPUT_SLOTS; slot++)
        {
            addSlot(new Slot(machine, slot, 26 + slot * 22, 35));
        }
        addSlot(new Slot(machine, FabricatorBlockEntity.OUTPUT_SLOT, 134, 35)
        {
            @Override
            public boolean mayPlace(ItemStack stack)
            {
                return false;
            }
        });

        for (int row = 0; row < PLAYER_INVENTORY_ROWS; row++)
        {
            for (int column = 0; column < PLAYER_INVENTORY_COLUMNS; column++)
            {
                addSlot(new Slot(playerInventory, column + row * PLAYER_INVENTORY_COLUMNS + HOTBAR_SLOTS, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < HOTBAR_SLOTS; column++)
        {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, 142));
        }
    }

    /** How far the current job has come, as a fraction, for the screen to draw. */
    public float fabricationFraction()
    {
        int total = progress.get(1);
        return total <= 0 ? 0.0F : Math.clamp((float) progress.get(0) / total, 0.0F, 1.0F);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        Slot slot = slots.get(index);
        if (!slot.hasItem())
        {
            return ItemStack.EMPTY;
        }

        ItemStack moved = slot.getItem();
        ItemStack original = moved.copy();
        if (index < MACHINE_SLOTS)
        {
            // Out of the machine and into the player, wherever it fits.
            if (!moveItemStackTo(moved, MACHINE_SLOTS, slots.size(), true))
            {
                return ItemStack.EMPTY;
            }
        }
        else if (!moveItemStackTo(moved, 0, FabricatorBlockEntity.INPUT_SLOTS, false))
        {
            // Shift-clicking materials feeds the inputs, never the output.
            return ItemStack.EMPTY;
        }

        if (moved.isEmpty())
        {
            slot.set(ItemStack.EMPTY);
        }
        else
        {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player)
    {
        return machine.stillValid(player);
    }
}
