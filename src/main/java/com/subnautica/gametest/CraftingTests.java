package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.block.FabricatorBlockEntity;
import com.subnautica.crafting.FabricatingRecipe;
import com.subnautica.crafting.FabricatorInput;
import com.subnautica.crafting.FabricatorTab;
import com.subnautica.crafting.MaterialCost;
import com.subnautica.menu.FabricatorMenu;
import com.subnautica.pda.ScanEntries;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModItems;
import com.subnautica.registry.ModRecipes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;

import java.util.List;
import java.util.stream.Stream;

/**
 * The fabricator's recipe tree, read the way the game reads it: out of the data files, through the
 * recipe manager of a running server - and the machine, paid from a diver's inventory.
 *
 * <p>
 * A unit test could check that the matching arithmetic is right, and would still pass with a
 * recipe file that never loaded - a wrong folder, a renamed field, a serializer that was never
 * registered. This asks the server what it actually knows.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CraftingTests
{
    private static final BlockPos MACHINE = new BlockPos(1, 1, 1);

    private CraftingTests()
    {}

    @GameTest(template = "empty")
    public static void theRecipeTreeComesFromData(GameTestHelper helper)
    {
        ServerLevel level = helper.getLevel();

        assertMakes(helper, List.of(new ItemStack(ModItems.TITANIUM.get(), 10)), ModItems.TITANIUM_INGOT.get());
        assertMakes(helper, List.of(new ItemStack(ModItems.COPPER_ORE.get(), 2)), ModItems.COPPER_WIRE.get());
        // Counted across stacks, as an inventory holds them: six and four are ten.
        assertMakes(helper, List.of(new ItemStack(ModItems.TITANIUM.get(), 6), new ItemStack(ModItems.LEAD.get()), new ItemStack(ModItems.TITANIUM.get(), 4)), ModItems.TITANIUM_INGOT.get());

        // The amount is the point of MaterialCost: an ingredient alone would have matched nine.
        helper.assertTrue(find(level, List.of(new ItemStack(ModItems.TITANIUM.get(), 9))).noneMatch(holder -> holder.value().result().is(ModItems.TITANIUM_INGOT.get())),
            "a recipe asking for ten titanium was satisfied by nine");
        helper.assertTrue(find(level, List.of(new ItemStack(ModItems.COPPER_ORE.get()))).findAny().isEmpty(), "a recipe asking for two copper was satisfied by one");

        // And the materials are not interchangeable, however alike their amounts.
        helper.assertTrue(find(level, List.of(new ItemStack(ModItems.LEAD.get(), 10))).findAny().isEmpty(), "ten lead produced something it has no recipe for");

        helper.succeed();
    }

    /**
     * The machine end to end, through the menu a player would use: a diver with six titanium in one
     * slot and four in another picks the ingot, the titanium leaves their inventory at once, and the
     * ingot is waiting once the machine has run. The mock player is not in the world, so the ingot
     * cannot be handed over and must wait in the machine's slot.
     */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theFabricatorPaysFromTheDiversInventory(GameTestHelper helper)
    {
        FabricatorBlockEntity machine = place(helper);
        Player diver = helper.makeMockPlayer(GameType.SURVIVAL);
        diver.getInventory().setItem(0, new ItemStack(ModItems.TITANIUM.get(), 6));
        diver.getInventory().setItem(5, new ItemStack(ModItems.TITANIUM.get(), 4));

        FabricatorMenu menu = new FabricatorMenu(0, diver.getInventory(), machine, machine.progressData(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(MACHINE)));
        int ingot = indexOf(menu, ModItems.TITANIUM_INGOT.get());
        helper.assertTrue(ingot >= 0, "the menu does not list the titanium ingot");
        helper.assertTrue(menu.clickMenuButton(diver, ingot), "the fabricator refused an ingot the diver could pay for");
        helper.assertTrue(diver.getInventory().countItem(ModItems.TITANIUM.get()) == 0, "the job started but the titanium is still in the diver's inventory");
        helper.assertTrue(machine.busy(), "the fabricator took the titanium and is not working");
        helper.assertTrue(menu.busy(), "the menu did not reflect the running job");

        helper.succeedWhen(() ->
        {
            helper.assertTrue(machine.getItem(FabricatorBlockEntity.OUTPUT_SLOT).is(ModItems.TITANIUM_INGOT.get()), "the fabricator has not produced an ingot yet");
            helper.assertFalse(machine.busy(), "the ingot is out but the machine still counts itself busy");
            helper.assertFalse(menu.busy(), "the menu still reflects the finished job");
        });
    }

    /** Short of a material, nothing starts and nothing is taken: half a payment is not a payment. */
    @GameTest(template = "empty")
    public static void theFabricatorTakesNothingItCannotUse(GameTestHelper helper)
    {
        FabricatorBlockEntity machine = place(helper);
        Player diver = helper.makeMockPlayer(GameType.SURVIVAL);
        diver.getInventory().setItem(0, new ItemStack(ModItems.TITANIUM.get(), 9));

        RecipeHolder<FabricatingRecipe> ingot = holderOf(helper.getLevel(), ModItems.TITANIUM_INGOT.get());
        helper.assertTrue(machine.start(diver, ingot) == FabricatorBlockEntity.Start.MISSING_MATERIALS, "nine titanium started a ten-titanium ingot");
        helper.assertTrue(diver.getInventory().countItem(ModItems.TITANIUM.get()) == 9, "a refused job still took titanium");
        helper.assertFalse(machine.busy(), "a refused job left the machine busy");
        helper.succeed();
    }

    /**
     * A running job is written with the machine and read back, because its materials are already
     * spent: a world saved mid-job has to finish the job after it loads, and the output slot keeps
     * what is waiting in it.
     */
    @GameTest(template = "empty")
    public static void aJobSurvivesASave(GameTestHelper helper)
    {
        FabricatorBlockEntity machine = place(helper);
        Player diver = helper.makeMockPlayer(GameType.SURVIVAL);
        diver.getInventory().setItem(0, new ItemStack(ModItems.COPPER_ORE.get(), 2));
        machine.setItem(FabricatorBlockEntity.OUTPUT_SLOT, new ItemStack(ModItems.COPPER_WIRE.get()));
        RecipeHolder<FabricatingRecipe> wire = holderOf(helper.getLevel(), ModItems.COPPER_WIRE.get());
        helper.assertTrue(machine.start(diver, wire) == FabricatorBlockEntity.Start.STARTED, "the copper wire did not start");

        CompoundTag saved = machine.saveWithoutMetadata(helper.getLevel().registryAccess());
        FabricatorBlockEntity loaded = new FabricatorBlockEntity(machine.getBlockPos(), machine.getBlockState());
        loaded.loadWithComponents(saved, helper.getLevel().registryAccess());

        helper.assertTrue(wire.id().equals(loaded.job()), "the job was lost in the save: " + loaded.job());
        helper.assertTrue(loaded.getItem(FabricatorBlockEntity.OUTPUT_SLOT).is(ModItems.COPPER_WIRE.get()), "the waiting result was lost in the save");
        for (int tick = 0; tick < wire.value().fabricatingTime(); tick++)
        {
            FabricatorBlockEntity.serverTick(helper.getLevel(), loaded.getBlockPos(), loaded.getBlockState(), loaded);
        }
        helper.assertValueEqual(loaded.getItem(FabricatorBlockEntity.OUTPUT_SLOT).getCount(), 2, "copper wire after resuming the job");
        helper.assertFalse(loaded.busy(), "the loaded job never finished");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void legacyInventoriesSurviveTheUpgrade(GameTestHelper helper)
    {
        FabricatorBlockEntity machine = place(helper);
        Player diver = helper.makeMockPlayer(GameType.SURVIVAL);
        NonNullList<ItemStack> oldSlots = NonNullList.withSize(4, ItemStack.EMPTY);
        oldSlots.set(0, new ItemStack(ModItems.TITANIUM.get(), 5));
        oldSlots.set(2, new ItemStack(ModItems.SILVER_ORE.get(), 2));
        oldSlots.set(3, new ItemStack(ModItems.COPPER_WIRE.get(), 3));
        CompoundTag tag = ContainerHelper.saveAllItems(new CompoundTag(), oldSlots, helper.getLevel().registryAccess());
        machine.loadWithComponents(tag, helper.getLevel().registryAccess());

        machine.createMenu(0, diver.getInventory(), diver);
        machine.createMenu(1, diver.getInventory(), diver);
        helper.assertValueEqual(diver.getInventory().countItem(ModItems.TITANIUM.get()), 5, "returned titanium");
        helper.assertValueEqual(diver.getInventory().countItem(ModItems.SILVER_ORE.get()), 2, "returned silver ore");
        helper.assertValueEqual(machine.getItem(FabricatorBlockEntity.OUTPUT_SLOT).getCount(), 3, "saved output");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void overlappingIngredientsCanShareARecipe(GameTestHelper helper)
    {
        Item titanium = ModItems.TITANIUM.get();
        FabricatingRecipe recipe = new FabricatingRecipe(List.of(new MaterialCost(Ingredient.of(titanium, ModItems.LEAD.get()), 2), new MaterialCost(Ingredient.of(titanium), 2)),
            new ItemStack(ModItems.TITANIUM_INGOT.get()), 40, FabricatorTab.RESOURCES);
        List<ItemStack> stacks = List.of(new ItemStack(titanium, 2), new ItemStack(ModItems.LEAD.get(), 3));
        helper.assertTrue(recipe.consume(stacks), "the first line reserved titanium even though lead could pay for it");
        helper.assertTrue(stacks.getFirst().isEmpty(), "the second line was not paid");
        helper.assertValueEqual(stacks.getLast().getCount(), 1, "lead remaining after payment");
        helper.succeed();
    }

    /**
     * P4's last promise: with the progression gates off - as in this test world, which never opted
     * in - a blueprint that a databank entry normally unlocks can be made by a diver who has scanned
     * nothing at all.
     */
    @GameTest(template = "empty")
    public static void withTheGatesOffEveryBlueprintIsOpen(GameTestHelper helper)
    {
        ServerLevel level = helper.getLevel();
        FabricatorBlockEntity machine = place(helper);
        Player diver = helper.makeMockPlayer(GameType.SURVIVAL);

        ResourceLocation gated = ScanEntries.entries(level).stream().flatMap(entry -> entry.unlocks().stream())
            .filter(id -> level.getRecipeManager().byKey(id).filter(holder -> holder.value() instanceof FabricatingRecipe).isPresent()).findFirst()
            .orElseThrow(() -> new IllegalStateException("No databank entry unlocks a fabricator blueprint"));
        @SuppressWarnings("unchecked")
        RecipeHolder<FabricatingRecipe> holder = (RecipeHolder<FabricatingRecipe>) level.getRecipeManager().byKey(gated).orElseThrow();
        int slot = 0;
        for (MaterialCost cost : holder.value().costs())
        {
            ItemStack material = cost.ingredient().getItems()[0].copy();
            material.setCount(cost.count());
            diver.getInventory().setItem(slot++, material);
        }

        helper.assertTrue(machine.start(diver, holder) == FabricatorBlockEntity.Start.STARTED, gated + " stayed locked with the progression gates off");
        helper.succeed();
    }

    private static FabricatorBlockEntity place(GameTestHelper helper)
    {
        helper.setBlock(MACHINE, ModBlocks.FABRICATOR.get());
        FabricatorBlockEntity machine = (FabricatorBlockEntity) helper.getBlockEntity(MACHINE);
        helper.assertTrue(machine != null, "the fabricator placed without a block entity");
        return machine;
    }

    private static int indexOf(FabricatorMenu menu, Item result)
    {
        List<RecipeHolder<FabricatingRecipe>> recipes = menu.recipes();
        for (int index = 0; index < recipes.size(); index++)
        {
            if (recipes.get(index).value().result().is(result))
            {
                return index;
            }
        }
        return -1;
    }

    private static RecipeHolder<FabricatingRecipe> holderOf(ServerLevel level, Item result)
    {
        return FabricatorMenu.recipes(level).stream().filter(holder -> holder.value().result().is(result)).findFirst().orElseThrow();
    }

    private static void assertMakes(GameTestHelper helper, List<ItemStack> stacks, Item expected)
    {
        helper.assertTrue(find(helper.getLevel(), stacks).anyMatch(holder -> holder.value().result().is(expected)), stacks + " matched no fabricator recipe for " + expected);
    }

    /** Every recipe the stacks pay for; several can match one inventory, so callers filter by result. */
    private static Stream<RecipeHolder<FabricatingRecipe>> find(ServerLevel level, List<ItemStack> stacks)
    {
        FabricatorInput input = new FabricatorInput(stacks);
        return level.getRecipeManager().getRecipesFor(ModRecipes.FABRICATING.get(), input, level).stream();
    }
}
