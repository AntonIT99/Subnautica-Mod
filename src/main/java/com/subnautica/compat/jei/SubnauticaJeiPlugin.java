package com.subnautica.compat.jei;

import com.subnautica.Subnautica;
import com.subnautica.crafting.FabricatingRecipe;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModRecipes;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

/**
 * Shows the fabricator's recipes in JEI.
 *
 * <p>
 * This class mentions JEI types freely, and that is safe for the same reason the game test
 * holder is: nothing in this mod ever refers to it. JEI finds it by scanning for
 * {@link JeiPlugin}, so it is loaded by JEI, only when JEI is there. A presence check in front of
 * it would be checking whether the code that is already running is running.
 *
 * <p>
 * The recipes come from the connected world's recipe manager rather than from a list of our
 * own. A datapack that adds a fabricator recipe should appear here without anyone remembering to
 * tell JEI about it.
 */
@JeiPlugin
public class SubnauticaJeiPlugin implements IModPlugin
{
    @Override
    public ResourceLocation getPluginUid()
    {
        return Subnautica.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration)
    {
        registration.addRecipeCategories(new FabricatingCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration)
    {
        if (Minecraft.getInstance().level == null)
        {
            return;
        }
        List<RecipeHolder<FabricatingRecipe>> recipes = Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(ModRecipes.FABRICATING.get());
        registration.addRecipes(FabricatingCategory.TYPE, recipes);
        // Worth a line: a plugin that loads but hands over nothing looks exactly like a plugin
        // that never loaded, and this is the only place that can tell the two apart.
        Subnautica.LOGGER.info("Handed {} fabricator recipes to JEI", recipes.size());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration)
    {
        // The block itself is how a player gets from "what is this machine for" to the recipe list.
        registration.addRecipeCatalysts(FabricatingCategory.TYPE, ModBlocks.FABRICATOR.get());
    }
}
