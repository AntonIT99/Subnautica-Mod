package com.subnautica.menu;

import com.subnautica.block.FabricatorBlockEntity;
import com.subnautica.crafting.FabricatingRecipe;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModMenus;
import com.subnautica.registry.ModRecipes;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;

/**
 * What the player sees of the machine: its blueprints, the slot a result waits in, how far along
 * the current job is, and the player's own inventory, which is what pays.
 *
 * <p>
 * Choosing a blueprint travels as a menu button click, the channel vanilla's stonecutter and
 * enchanting table use: the button's number is the blueprint's place in {@link #recipes}, which
 * client and server build the same way from the same synced recipes, so no packet of our own is
 * needed. The server checks everything again; the client's view of what is craftable is only a
 * hint.
 */
public class FabricatorMenu extends AbstractContainerMenu
{
    public static final int OUTPUT_X = 80;
    public static final int OUTPUT_Y = 96;
    public static final int INVENTORY_Y = 140;
    public static final int HOTBAR_Y = 198;

    private static final int PLAYER_INVENTORY_ROWS = 3;
    private static final int PLAYER_INVENTORY_COLUMNS = 9;
    private static final int HOTBAR_SLOTS = PLAYER_INVENTORY_COLUMNS;
    private static final int MACHINE_SLOTS = FabricatorBlockEntity.SLOTS;
    private static final int INVENTORY_END = MACHINE_SLOTS + PLAYER_INVENTORY_ROWS * PLAYER_INVENTORY_COLUMNS;

    private final Container machine;
    private final FabricatorBlockEntity entity;
    private final ContainerData progress;
    private final ContainerLevelAccess access;
    private final List<RecipeHolder<FabricatingRecipe>> recipes;

    /** Client side: the server fills these in, so empty stand-ins are enough to build the screen. */
    public FabricatorMenu(int containerId, Inventory playerInventory)
    {
        this(containerId, playerInventory, new SimpleContainer(MACHINE_SLOTS), null, new SimpleContainerData(1), ContainerLevelAccess.NULL);
        progress.set(0, -1);
    }

    public FabricatorMenu(int containerId, Inventory playerInventory, FabricatorBlockEntity entity, ContainerData progress, ContainerLevelAccess access)
    {
        this(containerId, playerInventory, entity, entity, progress, access);
    }

    private FabricatorMenu(int containerId, Inventory playerInventory, Container machine, FabricatorBlockEntity entity, ContainerData progress, ContainerLevelAccess access)
    {
        super(ModMenus.FABRICATOR.get(), containerId);
        this.machine = machine;
        this.entity = entity;
        this.progress = progress;
        this.access = access;
        this.recipes = recipes(playerInventory.player.level());
        checkContainerSize(machine, MACHINE_SLOTS);
        addDataSlots(progress);

        addSlot(new Slot(machine, FabricatorBlockEntity.OUTPUT_SLOT, OUTPUT_X, OUTPUT_Y)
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
                addSlot(new Slot(playerInventory, column + row * PLAYER_INVENTORY_COLUMNS + HOTBAR_SLOTS, 8 + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < HOTBAR_SLOTS; column++)
        {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, HOTBAR_Y));
        }
    }

    /**
     * The fabricator's blueprints in the order both sides number them: by tab, then by id. A
     * stable order is the whole contract of the button channel, so it is built in one place.
     */
    public static List<RecipeHolder<FabricatingRecipe>> recipes(Level level)
    {
        return level.getRecipeManager().getAllRecipesFor(ModRecipes.FABRICATING.get()).stream()
            .sorted(Comparator.comparing((RecipeHolder<FabricatingRecipe> holder) -> holder.value().tab()).thenComparing(holder -> holder.id().toString())).toList();
    }

    public List<RecipeHolder<FabricatingRecipe>> recipes()
    {
        return recipes;
    }

    /** Starts the blueprint numbered {@code id} for the player who pressed it. Server side only. */
    @Override
    public boolean clickMenuButton(Player player, int id)
    {
        if (entity == null || id < 0 || id >= recipes.size())
        {
            return false;
        }
        RecipeHolder<FabricatingRecipe> selected = recipes.get(id);
        if (player.level().getRecipeManager().byKey(selected.id()).orElse(null) != selected)
        {
            player.displayClientMessage(Component.translatable("container.subnautica.fabricator.recipes_changed"), true);
            return false;
        }
        FabricatorBlockEntity.Start outcome = entity.start(player, selected);
        if (outcome != FabricatorBlockEntity.Start.STARTED)
        {
            player.displayClientMessage(outcome.message(), true);
            return false;
        }
        return true;
    }

    /** How far the current job has come, as a fraction, for the screen to draw. */
    public float fabricationFraction()
    {
        return Math.max(0, progress.get(0)) / (float) FabricatorBlockEntity.PROGRESS_SCALE;
    }

    /** Whether the machine is in the middle of a job, which is when it takes no new one. */
    public boolean busy()
    {
        return progress.get(0) >= 0;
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
        boolean placed;
        if (index < MACHINE_SLOTS)
        {
            placed = moveItemStackTo(moved, MACHINE_SLOTS, slots.size(), true);
        }
        else if (index < INVENTORY_END)
        {
            placed = moveItemStackTo(moved, INVENTORY_END, slots.size(), false);
        }
        else
        {
            placed = moveItemStackTo(moved, MACHINE_SLOTS, INVENTORY_END, false);
        }
        if (!placed)
        {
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
        return access == ContainerLevelAccess.NULL ? machine.stillValid(player) : stillValid(access, player, ModBlocks.FABRICATOR.get());
    }
}
