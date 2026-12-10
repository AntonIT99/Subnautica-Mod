package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.block.FabricatorBlockEntity;
import com.subnautica.crafting.FabricatingRecipe;
import com.subnautica.crafting.FabricatorInput;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModItems;
import com.subnautica.registry.ModRecipes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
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

    /**
     * The machine itself, end to end: a fabricator placed in a world, fed ten titanium, left to
     * run. Everything the recipe test cannot reach lives here — the ticker, the block entity's
     * slots, and whether spending the materials agrees with having matched them.
     */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theFabricatorTurnsMaterialsIntoResults(GameTestHelper helper)
    {
        BlockPos position = new BlockPos(1, 1, 1);
        helper.setBlock(position, ModBlocks.FABRICATOR.get());

        FabricatorBlockEntity machine = (FabricatorBlockEntity) helper.getBlockEntity(position);
        helper.assertTrue(machine != null, "the fabricator placed without a block entity");
        machine.setItem(0, new ItemStack(ModItems.TITANIUM.get(), 10));

        helper.succeedWhen(() ->
        {
            ItemStack output = machine.getItem(FabricatorBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(output.is(ModItems.TITANIUM_INGOT.get()), "the fabricator has not produced an ingot yet");
            helper.assertTrue(machine.getItem(0).isEmpty(), "the ingot appeared but the titanium that paid for it is still there");
        });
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
