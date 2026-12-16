package com.subnautica.block;

import com.subnautica.crafting.FabricatingRecipe;
import com.subnautica.menu.FabricatorMenu;
import com.subnautica.pda.Knowledge;
import com.subnautica.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;
import java.util.UUID;

/**
 * The machine: a diver picks a blueprint, it takes the materials from what they carry, and after a
 * while it hands them the result.
 *
 * <p>
 * The game's fabricator has no slots to fill, and this one has none either: a recipe is paid for
 * out of the player's inventory, so a blueprint with five ingredients is as easy as one with one.
 * Three input slots came first and were dropped once the canon recipes were in view - 21 of them
 * take four or five materials, every vehicle among them.
 *
 * <p>
 * The result goes straight to the diver who ordered it while they stand at the machine. One slot
 * keeps it otherwise, so a diver who walked off comes back to it rather than to nothing, and a
 * hopper can take it from there.
 *
 * <p>
 * The paid result is saved with the job, so reloading the world or its recipes cannot change what
 * the diver bought. Breaking a running machine drops that result.
 */
public class FabricatorBlockEntity extends BaseContainerBlockEntity
{
    public static final int OUTPUT_SLOT = 0;
    public static final int SLOTS = 1;
    public static final int PROGRESS_SCALE = 1000;
    /** How close the diver has to be for the result to go into their hands, in blocks. */
    private static final double HAND_OVER_REACH = 8.0;

    // Keep the original NBT slot assignments so old inputs and finished items survive upgrades.
    private static final int SAVED_OUTPUT_SLOT = 3;
    private static final String JOB_TAG = "Job";
    private static final String PROGRESS_TAG = "Progress";
    private static final String TOTAL_TAG = "Total";
    private static final String CRAFTER_TAG = "Crafter";

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final NonNullList<ItemStack> legacyInputs = NonNullList.withSize(SAVED_OUTPUT_SLOT, ItemStack.EMPTY);
    private ResourceLocation job;
    private UUID crafter;
    private ItemStack paidResult = ItemStack.EMPTY;
    private int progress;
    private int total = FabricatingRecipe.DEFAULT_TIME;

    private final ContainerData progressData = new ContainerData()
    {
        @Override
        public int get(int index)
        {
            // ContainerData travels as a signed short, even for long datapack recipes.
            return busy() ? (int) ((long) PROGRESS_SCALE * progress / total) : -1;
        }

        @Override
        public void set(int index, int value)
        {
            // This is the server's view. The client receives these values in a SimpleContainerData.
        }

        @Override
        public int getCount()
        {
            return 1;
        }
    };

    /** Why a blueprint did or did not start, so the screen can say so. */
    public enum Start
    {
        STARTED, BUSY, LOCKED, MISSING_MATERIALS, OUTPUT_FULL;

        public Component message()
        {
            return Component.translatable("container.subnautica.fabricator." + name().toLowerCase(Locale.ROOT));
        }
    }

    public FabricatorBlockEntity(BlockPos position, BlockState state)
    {
        super(ModBlockEntities.FABRICATOR.get(), position, state);
    }

    public ContainerData progressData()
    {
        return progressData;
    }

    public boolean busy()
    {
        return job != null;
    }

    /**
     * Starts a blueprint for {@code player}, paying for it out of their inventory. A player in
     * creative pays nothing, as in the game's creative mode.
     */
    public Start start(Player player, RecipeHolder<FabricatingRecipe> holder)
    {
        if (busy())
        {
            return Start.BUSY;
        }
        if (Knowledge.isBlueprintLocked(player, holder.id()))
        {
            return Start.LOCKED;
        }
        FabricatingRecipe recipe = holder.value();
        if (!canHold(recipe.result()))
        {
            return Start.OUTPUT_FULL;
        }
        if (!player.getAbilities().instabuild && !recipe.consume(player.getInventory().items))
        {
            return Start.MISSING_MATERIALS;
        }
        player.getInventory().setChanged();
        job = holder.id();
        crafter = player.getUUID();
        paidResult = recipe.result().copy();
        progress = 0;
        total = recipe.fabricatingTime();
        setChanged();
        return Start.STARTED;
    }

    /**
     * Runs one tick of fabrication. Server-side only; the client is told the progress.
     *
     * <p>
     * {@code state} is unused and stays: this is vanilla's {@code BlockEntityTicker} shape, and a
     * method reference to it only matches with the parameter there.
     */
    @SuppressWarnings("java:S1172")
    public static void serverTick(Level level, BlockPos position, BlockState state, FabricatorBlockEntity machine)
    {
        if (machine.job == null)
        {
            return;
        }
        machine.progress++;
        if (machine.progress >= machine.total)
        {
            machine.deliver(level, position, machine.paidResult);
            machine.finish();
        }
        machine.setChanged();
    }

    /** Into the hands of whoever ordered it if they are still here, else the slot, else the floor. */
    private void deliver(Level level, BlockPos position, ItemStack result)
    {
        Player player = crafter == null ? null : level.getPlayerByUUID(crafter);
        if (player != null && player.isAlive() && player.distanceToSqr(position.getCenter()) <= HAND_OVER_REACH * HAND_OVER_REACH)
        {
            giveWhatFits(player.getInventory(), result);
        }
        if (!result.isEmpty() && canHold(result))
        {
            ItemStack output = items.get(OUTPUT_SLOT);
            if (output.isEmpty())
            {
                items.set(OUTPUT_SLOT, result.copy());
            }
            else
            {
                output.grow(result.getCount());
            }
            result.setCount(0);
        }
        if (!result.isEmpty())
        {
            Containers.dropItemStack(level, position.getX() + 0.5, position.getY() + 1.0, position.getZ() + 0.5, result);
        }
    }

    private static void giveWhatFits(Inventory inventory, ItemStack result)
    {
        // Inventory.add can discard leftovers in Creative. Offer only what a slot can hold so
        // any remainder can still go to the Fabricator's output.
        while (!result.isEmpty())
        {
            int slot = inventory.getSlotWithRemainingSpace(result);
            if (slot < 0)
            {
                slot = inventory.getFreeSlot();
            }
            if (slot < 0)
            {
                return;
            }
            int room = inventory.getMaxStackSize(result) - inventory.getItem(slot).getCount();
            inventory.add(slot, result.split(room));
        }
    }

    private void finish()
    {
        job = null;
        crafter = null;
        paidResult = ItemStack.EMPTY;
        progress = 0;
        setChanged();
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

    /** Breaking the machine drops stored inputs and any finished or paid-for result. */
    public void dropContents(Level level, BlockPos position)
    {
        Containers.dropContents(level, position, this);
        Containers.dropContents(level, position, legacyInputs);
        if (busy())
        {
            Containers.dropItemStack(level, position.getX() + 0.5, position.getY() + 0.5, position.getZ() + 0.5, paidResult);
            finish();
        }
    }

    /** Nothing is fed in; the only slot is where a result waits. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack)
    {
        return false;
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
        returnLegacyInputs(playerInventory);
        return new FabricatorMenu(containerId, playerInventory, this, progressData, ContainerLevelAccess.create(level, worldPosition));
    }

    private void returnLegacyInputs(Inventory inventory)
    {
        for (int slot = 0; slot < legacyInputs.size(); slot++)
        {
            ItemStack input = legacyInputs.set(slot, ItemStack.EMPTY);
            if (!input.isEmpty())
            {
                inventory.placeItemBackInInventory(input);
                setChanged();
            }
        }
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
        NonNullList<ItemStack> saved = NonNullList.withSize(SAVED_OUTPUT_SLOT + 1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, saved, registries);
        for (int slot = 0; slot < SAVED_OUTPUT_SLOT; slot++)
        {
            legacyInputs.set(slot, saved.get(slot));
        }
        items.set(OUTPUT_SLOT, saved.get(SAVED_OUTPUT_SLOT));
        paidResult = ItemStack.parseOptional(registries, tag.getCompound("PaidResult"));
        job = paidResult.isEmpty() ? null : ResourceLocation.tryParse(tag.getString(JOB_TAG));
        crafter = tag.hasUUID(CRAFTER_TAG) ? tag.getUUID(CRAFTER_TAG) : null;
        total = Math.max(1, tag.getInt(TOTAL_TAG));
        progress = Math.clamp(tag.getInt(PROGRESS_TAG), 0, total - 1);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        NonNullList<ItemStack> saved = NonNullList.withSize(SAVED_OUTPUT_SLOT + 1, ItemStack.EMPTY);
        for (int slot = 0; slot < SAVED_OUTPUT_SLOT; slot++)
        {
            saved.set(slot, legacyInputs.get(slot));
        }
        saved.set(SAVED_OUTPUT_SLOT, items.get(OUTPUT_SLOT));
        ContainerHelper.saveAllItems(tag, saved, registries);
        if (busy())
        {
            tag.putString(JOB_TAG, job.toString());
            tag.putInt(PROGRESS_TAG, progress);
            tag.putInt(TOTAL_TAG, total);
            tag.put("PaidResult", paidResult.save(registries));
            if (crafter != null)
            {
                tag.putUUID(CRAFTER_TAG, crafter);
            }
        }
    }

    /** The blueprint being made, or null when the machine is idle. */
    public ResourceLocation job()
    {
        return job;
    }

}
