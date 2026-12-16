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
import java.util.Optional;

/**
 * A fabricator recipe: a short list of materials with amounts, what they become, and which of the
 * fabricator's tabs it is filed under.
 *
 * <p>
 * Paid from whatever the diver carries, as in the game: the materials are counted across every
 * stack offered, so ten titanium is six in one slot and four in another as readily as ten in one.
 * {@link #allocate} decides which stack pays for which line, and both matching and spending ask
 * it, so the two can never disagree about what a recipe takes.
 *
 * <p>
 * The whole tree lives in {@code data/subnautica/recipe}, which is what P4 means by data-driven:
 * a datapack can add, remove or rebalance a recipe, and this class never learns about it.
 */
public record FabricatingRecipe(List<MaterialCost> costs, ItemStack result, int fabricatingTime, FabricatorTab tab) implements Recipe<FabricatorInput>
{
    /** Ticks the machine spends on a recipe that does not say otherwise. */
    public static final int DEFAULT_TIME = 40;

    @Override
    public boolean matches(FabricatorInput input, Level level)
    {
        return canAfford(input.slots());
    }

    public boolean canAfford(List<ItemStack> stacks)
    {
        return allocate(stacks).isPresent();
    }

    /**
     * How many of each stack this recipe takes, if the stacks can pay for it.
     * Ingredient tags can overlap, so a later line can reassign an earlier payment when it has
     * fewer choices. Matching and consuming use the same allocation.
     */
    private Optional<int[]> allocate(List<ItemStack> stacks)
    {
        int[] remaining = stacks.stream().mapToInt(ItemStack::getCount).toArray();
        int[][] assigned = new int[costs.size()][stacks.size()];
        for (int line = 0; line < costs.size(); line++)
        {
            int needed = costs.get(line).count();
            while (needed > 0)
            {
                int paid = assign(line, needed, stacks, remaining, assigned, new boolean[stacks.size()]);
                if (paid == 0)
                {
                    return Optional.empty();
                }
                needed -= paid;
            }
        }
        for (int slot = 0; slot < remaining.length; slot++)
        {
            remaining[slot] = stacks.get(slot).getCount() - remaining[slot];
        }
        return Optional.of(remaining);
    }

    private int assign(int line, int needed, List<ItemStack> stacks, int[] remaining, int[][] assigned, boolean[] visited)
    {
        MaterialCost cost = costs.get(line);
        for (int slot = 0; slot < stacks.size(); slot++)
        {
            ItemStack stack = stacks.get(slot);
            if (visited[slot] || stack.isEmpty() || !cost.ingredient().test(stack))
            {
                continue;
            }
            visited[slot] = true;
            if (remaining[slot] > 0)
            {
                int paid = Math.min(needed, remaining[slot]);
                remaining[slot] -= paid;
                assigned[line][slot] += paid;
                return paid;
            }
            int moved = reassign(line, slot, needed, stacks, remaining, assigned, visited);
            if (moved > 0)
            {
                assigned[line][slot] += moved;
                return moved;
            }
        }
        return 0;
    }

    /** Free part of this stack by moving another line's payment to a different stack. */
    private int reassign(int line, int slot, int needed, List<ItemStack> stacks, int[] remaining, int[][] assigned, boolean[] visited)
    {
        for (int other = 0; other < costs.size(); other++)
        {
            int previous = assigned[other][slot];
            if (other != line && previous > 0)
            {
                int moved = assign(other, Math.min(needed, previous), stacks, remaining, assigned, visited);
                if (moved > 0)
                {
                    assigned[other][slot] -= moved;
                    return moved;
                }
            }
        }
        return 0;
    }

    /**
     * Spends the materials out of the stacks that pay for them, and says whether they could.
     * Nothing is taken from stacks that cannot pay for the whole recipe.
     */
    public boolean consume(List<ItemStack> stacks)
    {
        Optional<int[]> payment = allocate(stacks);
        if (payment.isEmpty())
        {
            return false;
        }
        int[] taken = payment.get();
        for (int slot = 0; slot < stacks.size(); slot++)
        {
            if (taken[slot] > 0)
            {
                stacks.get(slot).shrink(taken[slot]);
            }
        }
        return true;
    }

    /** How much of one line the stacks hold, for a screen to show against what the line needs. */
    public static int held(MaterialCost cost, List<ItemStack> stacks)
    {
        int held = 0;
        for (ItemStack stack : stacks)
        {
            if (!stack.isEmpty() && cost.ingredient().test(stack))
            {
                held += stack.getCount();
            }
        }
        return held;
    }

    @Override
    public ItemStack assemble(FabricatorInput input, HolderLookup.Provider registries)
    {
        return result.copy();
    }

    /** The fabricator draws on a whole inventory rather than a grid, so no area is too small. */
    @Override
    public boolean canCraftInDimensions(int width, int height)
    {
        return true;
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
                net.minecraft.util.ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(FabricatingRecipe::fabricatingTime),
                FabricatorTab.CODEC.optionalFieldOf("category", FabricatorTab.RESOURCES).forGetter(FabricatingRecipe::tab))
            .apply(instance, FabricatingRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, FabricatingRecipe> STREAM_CODEC = StreamCodec.composite(MaterialCost.STREAM_CODEC.apply(ByteBufCodecs.list()),
            FabricatingRecipe::costs, ItemStack.STREAM_CODEC, FabricatingRecipe::result, ByteBufCodecs.VAR_INT, FabricatingRecipe::fabricatingTime,
            ByteBufCodecs.idMapper(index -> FabricatorTab.values()[index], FabricatorTab::ordinal), FabricatingRecipe::tab, FabricatingRecipe::new);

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
