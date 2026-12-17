package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModItems;
import com.subnautica.world.feature.OutcropPatchFeature;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.material.Fluids;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The gathering model, checked where it actually happens: a rock broken in a world, and what lands
 * on the floor afterwards.
 *
 * <p>
 * Loot tables are data, and data is exactly what a unit test cannot reach — a typo in a table's
 * path or an item id leaves the code compiling, the block breaking, and nothing dropping. So this
 * breaks each outcrop many times rather than once: one break proves the block is wired to a table,
 * and many prove the table is the one meant, since a weighted roll that only ever yields its first
 * entry is a table that lost its others.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ResourceTests
{
    /**
     * Breaks per rock. Large enough that a two-entry table showing one material throughout is a
     * signal and not luck, and small enough to stay inside a game test's tick budget.
     */
    private static final int BREAKS = 24;

    private ResourceTests()
    {}

    @GameTest(template = "empty")
    public static void outcropsYieldTheirMaterials(GameTestHelper helper)
    {
        gather(helper, ModBlocks.LIMESTONE_OUTCROP.get(), "limestone", Set.of(ModItems.TITANIUM.get(), ModItems.COPPER_ORE.get()));
        gather(helper, ModBlocks.SANDSTONE_OUTCROP.get(), "sandstone", Set.of(ModItems.LEAD.get(), ModItems.SILVER_ORE.get(), ModItems.GOLD.get()));
        gather(helper, ModBlocks.SHALE_OUTCROP.get(), "shale", Set.of(ModItems.DIAMOND.get(), ModItems.LITHIUM.get(), ModItems.GOLD.get()));

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCraterDepositsDropTheirOwnMaterials(GameTestHelper helper)
    {
        gather(helper, ModBlocks.QUARTZ_DEPOSIT.get(), "quartz deposit", Set.of(ModItems.QUARTZ.get()));
        gather(helper, ModBlocks.SALT_DEPOSIT.get(), "salt deposit", Set.of(ModItems.SALT.get()));
        gather(helper, ModBlocks.MAGNETITE_DEPOSIT.get(), "magnetite deposit", Set.of(ModItems.MAGNETITE.get()));
        gather(helper, ModBlocks.RUBY_DEPOSIT.get(), "ruby deposit", Set.of(ModItems.RUBY.get()));
        gather(helper, ModBlocks.NICKEL_ORE_DEPOSIT.get(), "nickel deposit", Set.of(ModItems.NICKEL_ORE.get()));
        gather(helper, ModBlocks.CRYSTALLINE_SULFUR_DEPOSIT.get(), "sulfur deposit", Set.of(ModItems.CRYSTALLINE_SULFUR.get()));
        gather(helper, ModBlocks.KYANITE_DEPOSIT.get(), "kyanite deposit", Set.of(ModItems.KYANITE.get()));
        gather(helper, ModBlocks.URANINITE_CRYSTAL_DEPOSIT.get(), "uraninite deposit", Set.of(ModItems.URANINITE_CRYSTAL.get()));
        gather(helper, ModBlocks.METAL_SALVAGE_SCRAP.get(), "metal salvage", Set.of(ModItems.METAL_SALVAGE.get()));
        helper.succeed();
    }

    /**
     * The opt-in, which is the half of P0's invariant 6 that worldgen can break quietly. A world
     * nobody asked anything of must come back from generation exactly as Minecraft left it.
     */
    @GameTest(template = "empty")
    public static void dimensionsThatNeverOptedInKeepTheirFloor(GameTestHelper helper)
    {
        flood(helper);

        boolean placed = new OutcropPatchFeature().place(new FeaturePlaceContext<>(Optional.empty(), helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(7),
            helper.absolutePos(new BlockPos(1, 1, 1)), new SimpleBlockConfiguration(BlockStateProvider.simple(ModBlocks.LIMESTONE_OUTCROP.get()))));

        helper.assertFalse(placed, "an outcrop generated in a dimension that never opted in");
        helper.assertValueEqual(countOutcrops(helper), 0, "outcrops in an unmodified dimension");
        helper.succeed();
    }

    /**
     * Where the rocks land, tested through the half that does the landing. An outcrop belongs in
     * water, standing on something solid; buried in the seabed or sitting on dry land it is both
     * invisible and wrong.
     */
    @GameTest(template = "empty")
    public static void outcropsLandOnTheSeafloor(GameTestHelper helper)
    {
        flood(helper);

        int placed = OutcropPatchFeature.scatter(helper.getLevel(), RandomSource.create(42), helper.absolutePos(new BlockPos(1, 1, 1)), BlockStateProvider.simple(ModBlocks.LIMESTONE_OUTCROP.get()), 1,
            16);

        helper.assertTrue(placed > 0, "sixteen attempts over a flooded floor placed nothing");
        helper.assertTrue(countOutcrops(helper) > 0, "nothing was placed where it could be seen");
        helper.succeed();
    }

    /**
     * An outcrop is a model lying on the seabed: it keeps the water it stands in, offers no top for
     * a second one, and goes when the ground under it does.
     */
    @GameTest(template = "empty")
    public static void outcropsLieInTheWaterOnTheGround(GameTestHelper helper)
    {
        flood(helper);
        BlockPos position = new BlockPos(1, 1, 1);
        helper.setBlock(position, ModBlocks.QUARTZ_DEPOSIT.get());

        helper.assertTrue(helper.getBlockState(position).getFluidState().is(Fluids.WATER), "an outcrop left a dry hole in the sea");
        helper.assertFalse(ModBlocks.QUARTZ_DEPOSIT.get().defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(position.above())), "an outcrop can stand on another");

        helper.setBlock(position.below(), Blocks.WATER);
        helper.assertFalse(helper.getBlockState(position).is(ModBlocks.QUARTZ_DEPOSIT.get()), "an outcrop hangs in the water with its ground gone");
        helper.succeed();
    }

    /**
     * Lays a seabed at y=0 and floods the layer above it.
     *
     * <p>
     * This used to flood y=1 and lay no floor, which looked like a seafloor and was not: the
     * template's stone is at y=-1, y=0 is air, and an outcrop needs something sturdy directly
     * beneath it. The only sturdy block at y=0 was the game test's own structure block in the
     * corner, so sixteen scattered attempts could succeed in exactly one column — the test passed
     * on its own scaffolding. Found while writing the flora tests, which copied the same helper.
     */
    private static void flood(GameTestHelper helper)
    {
        for (int x = 0; x < 3; x++)
        {
            for (int z = 0; z < 3; z++)
            {
                if (x == 0 && z == 0)
                {
                    continue;
                }
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
            }
        }
    }

    private static int countOutcrops(GameTestHelper helper)
    {
        int found = 0;
        for (int x = 0; x < 3; x++)
        {
            for (int y = 0; y < 3; y++)
            {
                for (int z = 0; z < 3; z++)
                {
                    if ((x != 0 || z != 0) && helper.getBlockState(new BlockPos(x, y, z)).is(ModBlocks.LIMESTONE_OUTCROP.get()))
                    {
                        found++;
                    }
                }
            }
        }
        return found;
    }

    private static void gather(GameTestHelper helper, Block outcrop, String rock, Set<Item> expected)
    {
        BlockPos position = new BlockPos(1, 1, 1);
        Set<Item> seen = new HashSet<>();

        int breaks = expected.size() == 1 ? 1 : BREAKS;
        for (int attempt = 0; attempt < breaks; attempt++)
        {
            helper.setBlock(position, outcrop);
            // Not helper.destroyBlock: that one passes dropBlock=false and removes the block
            // without its loot, which is exactly what this test is about. Going through the level
            // with dropping on is the breaking a player does.
            helper.getLevel().destroyBlock(helper.absolutePos(position), true);
        }

        List<ItemEntity> dropped = helper.findEntities(EntityType.ITEM, 1, 1, 1, 8.0);
        helper.assertTrue(!dropped.isEmpty(), rock + " dropped nothing at all");
        for (ItemEntity entity : dropped)
        {
            Item item = entity.getItem().getItem();
            helper.assertTrue(expected.contains(item), rock + " dropped " + item + ", which is not in its loot table");
            seen.add(item);
            // Clear the floor, so the next rock is judged on its own drops.
            entity.discard();
        }

        helper.assertTrue(seen.size() >= Math.min(2, expected.size()), rock + " only ever dropped " + seen + " in " + breaks + " breaks; its table has " + expected.size() + " entries");
    }
}
