package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.crafting.FabricatingRecipe;
import com.subnautica.crafting.FabricatorInput;
import com.subnautica.registry.ModItems;
import com.subnautica.registry.ModRecipes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;
import java.util.Optional;

/**
 * The fabricator's recipe tree, read the way the game reads it: out of the data files, through the
 * recipe manager of a running server.
 *
 * <p>
 * A unit test could check that the matching arithmetic is right, and would still pass with a
 * recipe file that never loaded — a wrong folder, a renamed field, a serializer that was never
 * registered. This asks the server what it actually knows.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CraftingTests
{
    private CraftingTests()
    {}

    @GameTest(template = "empty")
    public static void theRecipeTreeComesFromData(GameTestHelper helper)
    {
        ServerLevel level = helper.getLevel();

        assertMakes(helper, ModItems.TITANIUM.get(), 10, ModItems.TITANIUM_INGOT.get());
        assertMakes(helper, ModItems.COPPER_ORE.get(), 2, ModItems.COPPER_WIRE.get());

        // The amount is the point of MaterialCost: an ingredient alone would have matched nine.
        helper.assertTrue(find(level, ModItems.TITANIUM.get(), 9).isEmpty(), "a recipe asking for ten titanium was satisfied by nine");
        helper.assertTrue(find(level, ModItems.COPPER_ORE.get(), 1).isEmpty(), "a recipe asking for two copper was satisfied by one");

        // And the materials are not interchangeable, however alike their amounts.
        helper.assertTrue(find(level, ModItems.LEAD.get(), 10).isEmpty(), "ten lead produced something it has no recipe for");

        helper.succeed();
    }

    private static void assertMakes(GameTestHelper helper, net.minecraft.world.item.Item material, int count, net.minecraft.world.item.Item expected)
    {
        Optional<RecipeHolder<FabricatingRecipe>> found = find(helper.getLevel(), material, count);
        helper.assertTrue(found.isPresent(), count + " " + material + " matched no fabricator recipe");
        ItemStack result = found.get().value().getResultItem(helper.getLevel().registryAccess());
        helper.assertTrue(result.is(expected), count + " " + material + " produced " + result.getItem() + " instead of " + expected);
    }

    private static Optional<RecipeHolder<FabricatingRecipe>> find(ServerLevel level, net.minecraft.world.item.Item material, int count)
    {
        FabricatorInput input = new FabricatorInput(List.of(new ItemStack(material, count)));
        return level.getRecipeManager().getRecipeFor(ModRecipes.FABRICATING.get(), input, level);
    }
}
