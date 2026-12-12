package com.subnautica.block;

import com.subnautica.crafting.FabricatingRecipe;
import com.subnautica.crafting.FabricatorInput;
import com.subnautica.pda.Knowledge;
import com.subnautica.registry.ModBlockEntities;
import com.subnautica.registry.ModRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Optional;

/**
 * The machine: it holds materials, finds a recipe that fits them, and spends a while turning one
 * into the other.
 *
 * <p>
 * Three input slots and one output. The inputs are a list rather than a grid because the recipe
 * is shapeless, and three is enough for every recipe the tree has — a fabricator is fed, not
 * arranged. The output is a slot rather than a direct hand-over so a finished item waits for the
 * player instead of vanishing when nobody is standing there.
 *
 * <p>
 * Progress is deliberately not stored across a break: a machine ripped out of a wall has not
 * finished anything. It is synced to the open screen through {@link ContainerData}, which is the
 * narrow channel vanilla uses for exactly this and costs no packet of our own.
 */
public class FabricatorBlockEntity extends BaseContainerBlockEntity
{
    public static final int INPUT_SLOTS = 3;
    public static final int OUTPUT_SLOT = INPUT_SLOTS;
    public static final int SLOTS = INPUT_SLOTS + 1;

    private static final int DATA_PROGRESS = 0;
    private static final int DATA_TOTAL = 1;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int progress;
    private int total = FabricatingRecipe.DEFAULT_TIME;

    private final ContainerData progressData = new ContainerData()
    {
        @Override
        public int get(int index)
        {
            return switch (index)
            {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> total;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value)
        {
            if (index == DATA_PROGRESS)
            {
                progress = value;
            }
            else if (index == DATA_TOTAL)
            {
                total = value;
            }
        }

        @Override
        public int getCount()
        {
            return 2;
        }
    };

    public FabricatorBlockEntity(BlockPos position, BlockState state)
    {
        super(ModBlockEntities.FABRICATOR.get(), position, state);
    }

    public ContainerData progressData()
    {
        return progressData;
    }

    /**
     * Runs one tick of fabrication. Server-side only; the client is told the result.
     *
     * <p>
     * {@code state} is unused and stays: this is vanilla's {@code BlockEntityTicker} shape, and a
     * method reference to it only matches with the parameter there.
     */
    @SuppressWarnings("java:S1172")
    public static void serverTick(Level level, BlockPos position, BlockState state, FabricatorBlockEntity machine)
    {
        Optional<RecipeHolder<FabricatingRecipe>> found = machine.matchingRecipe(level);
        if (found.isEmpty())
        {
            machine.reset();
            return;
        }

        FabricatingRecipe recipe = found.get().value();
        ItemStack result = recipe.getResultItem(level.registryAccess());
        // A locked blueprint stops the machine before it spends anything. The check is by position
        // rather than by owner: see Knowledge#isBlueprintLockedAt for why a fabricator honours the
        // diver standing at it.
        if (Knowledge.isBlueprintLockedAt(level, position, found.get().id()))
        {
            machine.reset();
            return;
        }

        if (!machine.canHold(result))
        {
            machine.reset();
            return;
        }

        machine.total = recipe.fabricatingTime();
        machine.progress++;
        if (machine.progress >= machine.total)
        {
            machine.fabricate(recipe, result);
            machine.progress = 0;
        }
        machine.setChanged();
    }

    private Optional<RecipeHolder<FabricatingRecipe>> matchingRecipe(Level level)
    {
        if (level.isClientSide())
        {
            return Optional.empty();
        }
        return level.getRecipeManager().getRecipeFor(ModRecipes.FABRICATING.get(), inputs(), level);
    }

    private FabricatorInput inputs()
    {
        return new FabricatorInput(items.subList(0, INPUT_SLOTS));
    }

    private boolean canHold(ItemStack result)
    {
        ItemStack output = items.get(OUTPUT_SLOT);
        if (output.isEmpty())
        {
            return true;
        }
        return ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private void fabricate(FabricatingRecipe recipe, ItemStack result)
    {
        recipe.consume(items.subList(0, INPUT_SLOTS));
        ItemStack output = items.get(OUTPUT_SLOT);
        if (output.isEmpty())
        {
            items.set(OUTPUT_SLOT, result.copy());
        }
        else
        {
            output.grow(result.getCount());
        }
    }

    private void reset()
    {
        if (progress != 0)
        {
            progress = 0;
            setChanged();
        }
    }

    @Override
    protected Component getDefaultName()
    {
        return Component.translatable("container.subnautica.fabricator");
    }

    @Override
    protected NonNullList<ItemStack> getItems()
    {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> replacement)
    {
        items = replacement;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory playerInventory)
    {
        return new com.subnautica.menu.FabricatorMenu(containerId, playerInventory, this, progressData);
    }

    @Override
    public int getContainerSize()
    {
        return SLOTS;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    /** The slots a hopper or a player may put materials into, which is everything but the output. */
    public static boolean isInputSlot(int slot)
    {
        return slot >= 0 && slot < INPUT_SLOTS;
    }

    public List<ItemStack> contents()
    {
        return items;
    }
}
