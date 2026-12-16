package com.subnautica.compat.jei;

import com.subnautica.Subnautica;
import com.subnautica.crafting.FabricatingRecipe;
import com.subnautica.crafting.MaterialCost;
import com.subnautica.registry.ModBlocks;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

/**
 * How a fabricator recipe looks in JEI: the materials on the left, the result on the right.
 *
 * <p>
 * The amounts are drawn onto the stacks rather than left to the ingredient, because a recipe
 * that reads "titanium" when it means ten titanium is worse than no recipe listing at all.
 */
public class FabricatingCategory implements IRecipeCategory<RecipeHolder<FabricatingRecipe>>
{
    public static final RecipeType<RecipeHolder<FabricatingRecipe>> TYPE = RecipeType.createRecipeHolderType(Subnautica.id("fabricating"));

    private static final int VISIBLE_INPUTS = 5;
    private static final int ROW_Y = 10;
    private static final int FIRST_INPUT_X = 2;
    private static final int INPUT_SPACING = 20;
    private static final int OUTPUT_X = FIRST_INPUT_X + VISIBLE_INPUTS * INPUT_SPACING + 10;
    private static final int WIDTH = OUTPUT_X + 20;
    private static final int HEIGHT = 36;

    private final IDrawable icon;

    public FabricatingCategory(IGuiHelper helper)
    {
        this.icon = helper.createDrawableItemLike(ModBlocks.FABRICATOR.get());
    }

    @Override
    public RecipeType<RecipeHolder<FabricatingRecipe>> getRecipeType()
    {
        return TYPE;
    }

    @Override
    public Component getTitle()
    {
        return Component.translatable("container.subnautica.fabricator");
    }

    @Override
    public IDrawable getIcon()
    {
        return icon;
    }

    @Override
    public int getWidth()
    {
        return WIDTH;
    }

    @Override
    public int getHeight()
    {
        return HEIGHT;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<FabricatingRecipe> holder, IFocusGroup focuses)
    {
        FabricatingRecipe recipe = holder.value();
        List<MaterialCost> costs = recipe.costs();
        for (int index = 0; index < costs.size(); index++)
        {
            builder.addInputSlot(FIRST_INPUT_X + (index % VISIBLE_INPUTS) * INPUT_SPACING, ROW_Y).addItemStacks(withCount(costs.get(index)));
        }
        builder.addOutputSlot(OUTPUT_X, ROW_Y).addItemStack(recipe.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<FabricatingRecipe> holder, IFocusGroup focuses)
    {
        if (holder.value().costs().size() > VISIBLE_INPUTS)
        {
            builder.addScrollGridWidget(builder.getRecipeSlots().getSlots(RecipeIngredientRole.INPUT), VISIBLE_INPUTS, 1).setPosition(FIRST_INPUT_X, ROW_Y - 1);
        }
    }

    /** The ingredient's possible items, each carrying the amount the recipe actually wants. */
    private static List<ItemStack> withCount(MaterialCost cost)
    {
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack candidate : cost.ingredient().getItems())
        {
            ItemStack stack = candidate.copy();
            stack.setCount(cost.count());
            stacks.add(stack);
        }
        return stacks;
    }
}
