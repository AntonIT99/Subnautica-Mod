package com.subnautica.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.subnautica.registry.ModRecipes;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A fabricator recipe: a short list of materials with amounts, and what they become.
 *
 * <p>
 * Shapeless and position-blind, because the fabricator is a machine you feed rather than a grid
 * you arrange. Matching is greedy over the slots and each slot is spent once, so a recipe asking
 * for titanium twice is satisfied by two stacks of it and not by one stack counted twice.
 *
 * <p>
 * The whole tree lives in {@code data/subnautica/recipe}, which is what P4 means by data-driven:
 * a datapack can add, remove or rebalance a recipe, and this class never learns about it.
 */
public record FabricatingRecipe(List<MaterialCost> costs, ItemStack result, int fabricatingTime) implements Recipe<FabricatorInput>
{
    /** Ticks the machine spends on a recipe that does not say otherwise. */
    public static final int DEFAULT_TIME = 40;

    @Override
    public boolean matches(FabricatorInput input, Level level)
    {
        boolean[] spent = new boolean[input.size()];
        for (MaterialCost cost : costs)
        {
            if (!take(input, spent, cost))
            {
                return false;
            }
        }
        return true;
    }

    /** Finds one unspent slot that satisfies a cost, and marks it spent, or -1 if none does. */
    private static int findSlot(FabricatorInput input, boolean[] spent, MaterialCost cost)
    {
        for (int slot = 0; slot < input.size(); slot++)
        {
            ItemStack stack = input.getItem(slot);
            if (!spent[slot] && cost.ingredient().test(stack) && stack.getCount() >= cost.count())
            {
                spent[slot] = true;
                return slot;
            }
        }
        return -1;
    }

    private static boolean take(FabricatorInput input, boolean[] spent, MaterialCost cost)
    {
        return findSlot(input, spent, cost) >= 0;
    }

    /**
     * Spends the materials this recipe costs, out of the same slots that satisfied it.
     *
     * <p>
     * Here rather than in the machine on purpose. Matching and spending have to agree about
     * which slot pays for which line, and two copies of that decision in two classes is how a
     * machine ends up eating the wrong stack — or the right one twice.
     */
    public void consume(List<ItemStack> slots)
    {
        FabricatorInput input = new FabricatorInput(slots);
        boolean[] spent = new boolean[slots.size()];
        for (MaterialCost cost : costs)
        {
            int slot = findSlot(input, spent, cost);
            if (slot >= 0)
            {
                slots.get(slot).shrink(cost.count());
            }
        }
    }

    @Override
    public ItemStack assemble(FabricatorInput input, HolderLookup.Provider registries)
    {
        return result.copy();
    }

    /** The fabricator's slots are a list, not an area, so its size is the only limit that matters. */
    @Override
    public boolean canCraftInDimensions(int width, int height)
    {
        return width * height >= costs.size();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries)
    {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients()
    {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (MaterialCost cost : costs)
        {
            ingredients.add(cost.ingredient());
        }
        return ingredients;
    }

    /**
     * Keeps these out of the vanilla recipe book, which has no category for them and logs a
     * warning per recipe on every world join when it tries to file them anyway. The fabricator's
     * recipes are discovered through JEI and the machine itself, not through the crafting book.
     */
    @Override
    public boolean isSpecial()
    {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer()
    {
        return ModRecipes.FABRICATING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType()
    {
        return ModRecipes.FABRICATING.get();
    }

    public static class Serializer implements RecipeSerializer<FabricatingRecipe>
    {
        private static final MapCodec<FabricatingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(MaterialCost.CODEC.listOf().fieldOf("materials").forGetter(FabricatingRecipe::costs), ItemStack.STRICT_CODEC.fieldOf("result").forGetter(FabricatingRecipe::result),
                net.minecraft.util.ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(FabricatingRecipe::fabricatingTime))
            .apply(instance, FabricatingRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, FabricatingRecipe> STREAM_CODEC = StreamCodec.composite(MaterialCost.STREAM_CODEC.apply(ByteBufCodecs.list()),
            FabricatingRecipe::costs, ItemStack.STREAM_CODEC, FabricatingRecipe::result, ByteBufCodecs.VAR_INT, FabricatingRecipe::fabricatingTime, FabricatingRecipe::new);

        @Override
        public MapCodec<FabricatingRecipe> codec()
        {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FabricatingRecipe> streamCodec()
        {
            return STREAM_CODEC;
        }
    }
}
