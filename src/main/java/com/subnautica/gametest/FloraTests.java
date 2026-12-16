package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.block.TallSeaPlantBlock;
import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.registry.ModBlocks;
import com.subnautica.world.feature.FloraConfiguration;
import com.subnautica.world.feature.SeafloorFloraFeature;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

import java.util.Optional;

/**
 * The flora, checked where it grows rather than where it is declared.
 *
 * <p>
 * Same split as the outcrops: one test for whether anything may grow at all, which is the server's
 * decision, and the rest for where a plant ends up once it may.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FloraTests
{
    /** What the seabed is made of in these tests. */
    private static final net.minecraft.world.level.block.Block BED = Blocks.STONE;

    /** The corner the game test keeps its structure block in; nothing is asserted about it. */
    private static final BlockPos STRUCTURE = new BlockPos(0, 0, 0);

    private FloraTests()
    {}

    /** The opt-in. A dimension that asked for nothing comes back from generation unplanted. */
    @GameTest(template = "empty")
    public static void dimensionsThatNeverOptedInStayBare(GameTestHelper helper)
    {
        flood(helper, 1);

        boolean placed = new SeafloorFloraFeature().place(new FeaturePlaceContext<>(Optional.empty(), helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(3),
            helper.absolutePos(new BlockPos(1, 1, 1)), weed(1)));

        helper.assertFalse(placed, "a plant grew in a dimension that never opted in");
        helper.assertValueEqual(count(helper, ModBlocks.RIBBON_WEED.get()), 0, "plants in an unmodified dimension");
        helper.succeed();
    }

    /**
     * The other half of the opt-in: that a mod dimension says yes.
     *
     * <p>
     * Everything else here either calls {@code grow} directly, which skips the gate on purpose, or
     * asserts the gate's no. Nothing asserted its yes, and that is the half that can fail silently:
     * a world where nothing grows looks like a world where nothing was planted.
     */
    @GameTest(template = "empty")
    public static void aModDimensionSaysYes(GameTestHelper helper)
    {
        ResourceKey<Level> ocean = ResourceKey.create(Registries.DIMENSION, Subnautica.id("crater"));

        helper.assertTrue(FeatureSettings.isModDimension(ocean), "the ocean is not recognised as one of ours");
        helper.assertTrue(FeatureSettings.isEnabled(Feature.PLANTS, ocean), "plants are switched off in the ocean, so nothing would ever grow there");
        helper.assertTrue(FeatureSettings.isEnabled(Feature.RESOURCE_DEPOSITS, ocean), "resource deposits are switched off in the ocean");
        helper.assertTrue(FeatureSettings.isEnabled(Feature.TERRAIN_FEATURES, ocean), "terrain features are switched off in the ocean, so the lava zone would have no vents");
        helper.succeed();
    }

    /** Plants belong in the water on the floor, which is the only place the scan will put them. */
    @GameTest(template = "empty")
    public static void weedGrowsOnTheSeafloor(GameTestHelper helper)
    {
        flood(helper, 1);

        int grown = SeafloorFloraFeature.grow(helper.getLevel(), RandomSource.create(42), helper.absolutePos(new BlockPos(1, 1, 1)), weed(1));

        helper.assertTrue(grown > 0, "a flooded floor grew nothing");
        helper.assertTrue(count(helper, ModBlocks.RIBBON_WEED.get()) > 0, "nothing was planted where it could be seen");
        // The floor itself must survive being planted on, or the feature is digging rather than
        // growing.
        helper.assertBlockPresent(BED, new BlockPos(1, 0, 1));
        helper.assertBlockPresent(ModBlocks.RIBBON_WEED.get(), onlyPlanted(helper));
        helper.succeed();
    }

    /**
     * A tall growth stacks, and stops at the water's edge with what it has.
     *
     * <p>
     * The template is three high, so a frond asked for four segments can only have two: that is
     * the interesting case rather than a limitation, since a kelp that reaches the surface must
     * come out shorter and not missing.
     */
    @GameTest(template = "empty")
    public static void tallGrowthsStopAtTheSurface(GameTestHelper helper)
    {
        flood(helper, 2);

        FloraConfiguration kelp = new FloraConfiguration(BlockStateProvider.simple(ModBlocks.KELP_FROND.get()), ConstantInt.of(4), 24, 1);
        int grown = SeafloorFloraFeature.grow(helper.getLevel(), RandomSource.create(5), helper.absolutePos(new BlockPos(1, 1, 1)), kelp);

        helper.assertTrue(grown > 0, "a flooded floor grew no kelp");
        BlockPos stacked = null;
        for (int x = 0; x < 3; x++)
        {
            for (int z = 0; z < 3; z++)
            {
                boolean onTheBed = x != STRUCTURE.getX() || z != STRUCTURE.getZ();
                if (onTheBed && helper.getBlockState(new BlockPos(x, 1, z)).is(ModBlocks.KELP_FROND.get()) && helper.getBlockState(new BlockPos(x, 2, z)).is(ModBlocks.KELP_FROND.get()))
                {
                    stacked = new BlockPos(x, 1, z);
                }
            }
        }
        if (stacked == null)
        {
            helper.fail("no frond was more than one segment tall");
            return;
        }
        // Cut short by the surface, the growth still ends in a crown: its foot and its top are
        // drawn differently, and a stack of feet is what a creepvine looks like without this.
        helper.assertValueEqual(helper.getBlockState(stacked).getValue(TallSeaPlantBlock.PART), TallSeaPlantBlock.Part.BOTTOM, "the foot of a creepvine");
        helper.assertValueEqual(helper.getBlockState(stacked.above()).getValue(TallSeaPlantBlock.PART), TallSeaPlantBlock.Part.TOP, "the crown of a creepvine cut short");
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(1, 3, 1));
        helper.succeed();
    }

    /**
     * What the deep is lit by.
     *
     * <p>
     * P2 darkens the water with depth deliberately, which leaves the reef and everything below it
     * with no light of its own. This is the one plant that answers that, so its light is a promise
     * rather than a decoration, and worth a test that fails if someone tidies the property away.
     */
    @GameTest(template = "empty")
    public static void theDeepHasSomethingToSeeBy(GameTestHelper helper)
    {
        BlockState bulb = ModBlocks.GLOW_BULB.get().defaultBlockState();
        helper.assertTrue(bulb.getLightEmission() > 0, "the glow bulb gives off no light, so the reef is dark and empty");
        helper.assertValueEqual(ModBlocks.BLOOD_GRASS.get().defaultBlockState().getLightEmission(), 0, "light from blood grass, which the game does not light");
        helper.succeed();
    }

    /** Finds a planted spot, so the test can say where one is rather than that one exists. */
    private static BlockPos onlyPlanted(GameTestHelper helper)
    {
        for (int x = 0; x < 3; x++)
        {
            for (int z = 0; z < 3; z++)
            {
                BlockPos here = new BlockPos(x, 1, z);
                if ((x != STRUCTURE.getX() || z != STRUCTURE.getZ()) && helper.getBlockState(here).is(ModBlocks.RIBBON_WEED.get()))
                {
                    return here;
                }
            }
        }
        return new BlockPos(1, 1, 1);
    }

    /**
     * The data files, read as the game reads them and then actually grown.
     *
     * <p>
     * Worth its own test because none of the rest touches the JSON. A typo in a block id, a height
     * written in the wrong shape, an attempts count of zero — all of it leaves the code correct and
     * the ocean bare, and the first two of those had already happened once each by the time this
     * was written. Chunk generation cannot be driven from a game test, so this stops where the data
     * stops being data: the configured feature is loaded from the registry, its parsed
     * configuration is checked, and then it is grown on a seabed here.
     *
     * <p>
     * What this cannot see is the step after it — whether each biome lists the placed feature. That
     * one fails loudly on its own: an unresolved feature id aborts registry loading before any test
     * runs.
     */
    @GameTest(template = "empty")
    public static void theDataDescribesKelpThatGrows(GameTestHelper helper)
    {
        flood(helper, 2);

        ConfiguredFeature<?, ?> configured = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
            .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, Subnautica.id("flora/kelp_frond")));

        helper.assertTrue(configured.config() instanceof FloraConfiguration, "the creepvine did not parse into a flora configuration");
        FloraConfiguration kelp = (FloraConfiguration) configured.config();
        helper.assertTrue(kelp.plant().getState(RandomSource.create(1), BlockPos.ZERO).is(ModBlocks.KELP_FROND.get()), "the creepvine feature grows something other than creepvine");
        helper.assertTrue(kelp.height().getMaxValue() > 1, "the creepvine feature grows it one segment tall, which is weed with a longer name");
        helper.assertTrue(kelp.attempts() > 0, "the creepvine feature tries to place nothing");

        helper.assertTrue(SeafloorFloraFeature.grow(helper.getLevel(), RandomSource.create(9), helper.absolutePos(new BlockPos(1, 1, 1)), kelp) > 0,
            "the configured kelp bed grew nothing on a seabed");
        helper.succeed();
    }

    private static FloraConfiguration weed(int height)
    {
        return new FloraConfiguration(BlockStateProvider.simple(ModBlocks.RIBBON_WEED.get()), ConstantInt.of(height), 16, 1);
    }

    /**
     * Lays a seabed at y=0 and floods the layers above it.
     *
     * <p>
     * The floor is the point. The template's own stone is at y=-1 and y=0 is air, so flooding
     * alone leaves the water standing on nothing: the only sturdy block at y=0 is the structure
     * block in the corner, and a plant could then grow in exactly one column. This test passed
     * that way before the floor was laid — one plant, on the test's own scaffolding — which is
     * why {@link #BED} exists and why the counts below ignore that corner.
     */
    private static void flood(GameTestHelper helper, int depth)
    {
        for (int x = 0; x < 3; x++)
        {
            for (int z = 0; z < 3; z++)
            {
                if (x == STRUCTURE.getX() && z == STRUCTURE.getZ())
                {
                    continue;
                }
                helper.setBlock(new BlockPos(x, 0, z), BED);
                for (int y = 1; y <= depth; y++)
                {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    /** Counts plants standing on the laid seabed, ignoring the structure block's corner. */
    private static int count(GameTestHelper helper, net.minecraft.world.level.block.Block plant)
    {
        int found = 0;
        for (int x = 0; x < 3; x++)
        {
            for (int y = 1; y < 3; y++)
            {
                for (int z = 0; z < 3; z++)
                {
                    if ((x != STRUCTURE.getX() || z != STRUCTURE.getZ()) && helper.getBlockState(new BlockPos(x, y, z)).is(plant))
                    {
                        found++;
                    }
                }
            }
        }
        return found;
    }
}
