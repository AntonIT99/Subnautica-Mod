package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.registry.ModBlocks;
import com.subnautica.world.feature.LavaVentFeature;
import com.subnautica.world.feature.VentConfiguration;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

import java.util.Optional;

/**
 * The lava zone, which is the one biome whose contents Minecraft actively fights.
 *
 * <p>
 * {@link #bareLavaTurnsToObsidianTheMomentItMeetsWater} is the reason the rest of this file looks
 * the way it does: it is the rule the vent is built around, written as a test so that a later
 * change which "simplifies" the chamber's shell away fails here with the explanation attached
 * rather than in a world nobody is looking at.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LavaZoneTests
{
    /** The basin template, minus the layer the structure block occupies. */
    private static final int WIDTH = 9;
    private static final int TOP = 22;
    /** The seabed's top layer, and the first water above it: where a vent is built from. */
    private static final int BED = 9;
    private static final int SURFACE = 20;
    private static final BlockPos STRUCTURE = new BlockPos(0, 0, 0);
    private static final BlockPos ORIGIN = new BlockPos(4, BED + 1, 4);

    private LavaZoneTests()
    {}

    /**
     * Why a vent buries its lava.
     *
     * <p>
     * A lava source with water above it or beside it is turned into obsidian by
     * {@code LiquidBlock#shouldSpreadLiquid} as soon as anything updates it, and flowing lava into
     * cobblestone. That is not a detail of our placement; it is why an open lava lake cannot exist
     * on the floor of an ocean in this game at all, and why the chamber is sealed in rock.
     */
    @GameTest(template = "basin")
    public static void bareLavaTurnsToObsidianTheMomentItMeetsWater(GameTestHelper helper)
    {
        flood(helper);

        BlockPos exposed = new BlockPos(4, SURFACE - 2, 4);
        helper.setBlock(exposed, Blocks.LAVA);

        helper.assertBlockNotPresent(Blocks.LAVA, exposed);
        helper.assertBlockPresent(Blocks.OBSIDIAN, exposed);
        helper.succeed();
    }

    /** The headline: there is lava in the lava zone, and a chimney over it saying so. */
    @GameTest(template = "basin")
    public static void aVentBuriesLavaAndMarksTheSpot(GameTestHelper helper)
    {
        flood(helper);

        helper.assertTrue(LavaVentFeature.build(helper.getLevel(), RandomSource.create(7), helper.absolutePos(ORIGIN), vent()), "no vent was built on a flooded seabed");

        helper.assertTrue(count(helper, Blocks.LAVA, 0, BED) > 0, "a vent was built with no lava under it");
        helper.assertTrue(count(helper, ModBlocks.MOLTEN_ROCK.get(), BED + 1, TOP) > 0, "nothing of the vent shows above the floor, so the lava under it can never be found");
        helper.assertTrue(count(helper, ModBlocks.VOLCANIC_ROCK.get(), BED + 1, TOP) > 0, "the chimney is made of nothing");
        helper.succeed();
    }

    /**
     * The invariant that keeps the lava lava, checked over the whole basin rather than at the
     * chamber: a shell with one hole in it is a shell that fizzes away on the first block update,
     * and the hole would be wherever the terrain was not what the feature assumed.
     */
    @GameTest(template = "basin")
    public static void noLavaThisPlacesEverTouchesWater(GameTestHelper helper)
    {
        flood(helper);
        LavaVentFeature.build(helper.getLevel(), RandomSource.create(13), helper.absolutePos(ORIGIN), vent());

        int lava = 0;
        for (int x = 0; x < WIDTH; x++)
        {
            for (int y = 0; y <= TOP; y++)
            {
                for (int z = 0; z < WIDTH; z++)
                {
                    BlockPos here = new BlockPos(x, y, z);
                    if (!helper.getBlockState(here).is(Blocks.LAVA))
                    {
                        continue;
                    }
                    lava++;
                    assertSealed(helper, here);
                }
            }
        }
        // Without this the test passes on a basin that holds no lava at all, which is the shape of
        // failure this phase has already shipped once.
        helper.assertTrue(lava > 0, "there was no lava to keep away from the water");
        helper.succeed();
    }

    /** A vent belongs on the seafloor. Dry ground is not a seafloor, and gets nothing. */
    @GameTest(template = "basin")
    public static void aVentNeedsWaterOverIt(GameTestHelper helper)
    {
        for (int x = 0; x < WIDTH; x++)
        {
            for (int z = 0; z < WIDTH; z++)
            {
                lay(helper, x, z);
            }
        }

        helper.assertFalse(LavaVentFeature.build(helper.getLevel(), RandomSource.create(21), helper.absolutePos(ORIGIN), vent()), "a vent was built on dry land");
        helper.assertValueEqual(count(helper, Blocks.LAVA, 0, TOP), 0, "lava placed on dry land");
        helper.succeed();
    }

    /** The deep is dark by design, so the thing that glows in it has to actually glow. */
    @GameTest(template = "basin")
    public static void theVentIsWhatLightsTheLavaZone(GameTestHelper helper)
    {
        BlockState molten = ModBlocks.MOLTEN_ROCK.get().defaultBlockState();
        helper.assertTrue(molten.getLightEmission() > ModBlocks.GLOW_BULB.get().defaultBlockState().getLightEmission(),
            "molten rock is no brighter than a glow bulb, so the lava zone is lit like the reef above it");
        helper.assertValueEqual(ModBlocks.VOLCANIC_ROCK.get().defaultBlockState().getLightEmission(), 0, "light from volcanic rock");
        helper.succeed();
    }

    /** The opt-in, the same way the plants and the outcrops have one. */
    @GameTest(template = "basin")
    public static void dimensionsThatNeverOptedInGetNoVents(GameTestHelper helper)
    {
        flood(helper);

        boolean placed = new LavaVentFeature()
            .place(new FeaturePlaceContext<>(Optional.empty(), helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(4), helper.absolutePos(ORIGIN), vent()));

        helper.assertFalse(placed, "a vent was built in a dimension that never opted in");
        helper.assertValueEqual(count(helper, Blocks.LAVA, 0, TOP), 0, "lava in an unmodified dimension");
        helper.succeed();
    }

    /**
     * The JSON, read as the game reads it and then built.
     *
     * <p>
     * What it is really checking is the one field that cannot be seen from the shape of the
     * result: that {@code fill} is lava. A vent whose chamber holds stone builds, looks right from
     * outside, and leaves the lava zone exactly as empty as it was before this phase.
     */
    @GameTest(template = "basin")
    public static void theDataDescribesAVentWithLavaInIt(GameTestHelper helper)
    {
        flood(helper);

        ConfiguredFeature<?, ?> configured = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
            .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, Subnautica.id("lava_vent")));

        helper.assertTrue(configured.config() instanceof VentConfiguration, "lava_vent did not parse into a vent configuration");
        VentConfiguration data = (VentConfiguration) configured.config();
        RandomSource random = RandomSource.create(2);
        helper.assertTrue(data.fill().getState(random, BlockPos.ZERO).is(Blocks.LAVA), "the vent's chamber holds something other than lava");
        helper.assertTrue(data.core().getState(random, BlockPos.ZERO).is(ModBlocks.MOLTEN_ROCK.get()), "the vent glows with something other than molten rock");
        helper.assertTrue(data.shell().getState(random, BlockPos.ZERO).is(ModBlocks.VOLCANIC_ROCK.get()), "the vent is built of something other than volcanic rock");

        helper.assertTrue(LavaVentFeature.build(helper.getLevel(), RandomSource.create(31), helper.absolutePos(ORIGIN), data), "the configured vent built nothing on a seabed");
        helper.assertTrue(count(helper, Blocks.LAVA, 0, BED) > 0, "the configured vent buried no lava");
        helper.succeed();
    }

    /** Every side of a lava block, so a shell with one hole in it is named along with its hole. */
    private static void assertSealed(GameTestHelper helper, BlockPos here)
    {
        for (Direction side : Direction.values())
        {
            BlockPos neighbour = here.relative(side);
            if (inside(neighbour))
            {
                helper.assertFalse(helper.getBlockState(neighbour).is(Blocks.WATER), "water reaches the lava at " + here + " from " + side);
            }
        }
    }

    /** A vent built by hand, with the randomness taken out of the parts a test asserts on. */
    private static VentConfiguration vent()
    {
        return new VentConfiguration(BlockStateProvider.simple(ModBlocks.VOLCANIC_ROCK.get()), BlockStateProvider.simple(ModBlocks.MOLTEN_ROCK.get()), BlockStateProvider.simple(Blocks.LAVA),
            ConstantInt.of(5), ConstantInt.of(2), 2);
    }

    private static boolean inside(BlockPos position)
    {
        return position.getX() >= 0 && position.getX() < WIDTH && position.getZ() >= 0 && position.getZ() < WIDTH && position.getY() >= 0 && position.getY() <= TOP;
    }

    /** Lays a seabed deep enough to bury a chamber in and floods it to {@link #SURFACE}. */
    private static void flood(GameTestHelper helper)
    {
        for (int x = 0; x < WIDTH; x++)
        {
            for (int z = 0; z < WIDTH; z++)
            {
                lay(helper, x, z);
                for (int y = BED + 1; y <= SURFACE; y++)
                {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    /** The seabed itself, with the structure block's own column left alone. */
    private static void lay(GameTestHelper helper, int x, int z)
    {
        if (x == STRUCTURE.getX() && z == STRUCTURE.getZ())
        {
            return;
        }
        for (int y = 0; y <= BED; y++)
        {
            helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        }
    }

    private static int count(GameTestHelper helper, net.minecraft.world.level.block.Block block, int from, int to)
    {
        int found = 0;
        for (int x = 0; x < WIDTH; x++)
        {
            for (int y = from; y <= to; y++)
            {
                for (int z = 0; z < WIDTH; z++)
                {
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(block))
                    {
                        found++;
                    }
                }
            }
        }
        return found;
    }
}
