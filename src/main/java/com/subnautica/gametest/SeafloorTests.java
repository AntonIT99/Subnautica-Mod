package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.world.OceanChunkGenerator;
import com.subnautica.world.crater.CraterBiome;
import com.subnautica.world.crater.CraterBiomeSource;
import com.subnautica.world.crater.CraterTerrain;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;

/**
 * The Crater, checked against the wiki it was traced from.
 *
 * <p>
 * The dimension cannot be built here, but its noise settings and biomes can: they are ordinary
 * datapack registries. So this assembles the generator a server would use and asks it about places
 * the wiki gives coordinates for - the seabed's depth and the biome at each - which costs no chunk
 * generation. The coordinates are the game's (x east, depth down, z north), turned into ours here,
 * so each line can be read against the article it came from.
 *
 * <p>
 * The ocean used to be checked as a distribution of depths over a grid, because its biomes were a
 * ladder of depth bands and the claim worth testing was that the seabed visited every rung. The
 * Crater's biomes are places, so the claim now is that each place is where and as deep as the game
 * has it.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeafloorTests
{
    private SeafloorTests()
    {}

    @GameTest(template = "empty")
    public static void theSeabedIsWhereTheWikiPutsIt(GameTestHelper helper)
    {
        Generator generator = Generator.of(helper);
        // Safe Shallows, 0-80 m: a wreck at (65, -10, -85).
        generator.seabed(helper, 65, -85, 0, 80, CraterBiome.SAFE_SHALLOWS);
        // Kelp Forest, 0-160 m, where it is dense: Wreck 18's entrance at (-320, -75, 255). Not (-110, -55, 450), which
        // is an entrance to the Kelp Forest Caves, so the first ground under it is the cave floor.
        generator.seabed(helper, -320, 255, 20, 160, CraterBiome.DENSE_KELP_FOREST);
        // Grassy Plateaus, 40-200 m: a wreck at (-665, -80, -15).
        generator.seabed(helper, -665, -15, 40, 200, CraterBiome.GRASSY_PLATEAUS);
        // Grand Reef, 90-620 m: (-900, -420, -1430). Not the wiki's (-650, -390, -1100), which is
        // under the Floating Island, so the first ground from above there is the island's.
        generator.seabed(helper, -900, -1430, 250, 620, CraterBiome.GRAND_REEF);
        // Dunes, 65-530 m: (-1500, -400, 500).
        generator.seabed(helper, -1500, 500, 250, 530, CraterBiome.DUNES);
        // Bulb Zone, 140-540 m: (1145, -275, 555).
        generator.seabed(helper, 1145, 555, 140, 540, CraterBiome.BULB_ZONE);
        // Mountains, 0-560 m: (840, -330, 1260).
        generator.seabed(helper, 840, 1260, 150, 560, CraterBiome.MOUNTAINS);
        // Blood Kelp Trench, to 675 m: Wreck 8's entrance at (-1215, -350, -380).
        generator.seabed(helper, -1215, -380, 250, 675, CraterBiome.BLOOD_KELP_TRENCH);
        // The Northern Blood Kelp Zone, over the Ghost Forest's entrance.
        generator.seabed(helper, -620, 1200, 100, 675, CraterBiome.BLOOD_KELP_ZONE);
        // Mesa 3 of the Crash Zone Mesas, (640, -240, -1130).
        generator.seabed(helper, 640, -1130, 180, 320, CraterBiome.CRASH_ZONE_MESAS);
        // Past the Crater's rim the seabed falls away to the abyss the game cuts its world off at.
        generator.seabed(helper, 2040, 0, 1000, 1300, CraterBiome.CRATER_EDGE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theIslandsStandOutOfTheSea(GameTestHelper helper)
    {
        Generator generator = Generator.of(helper);
        // Mountain Island, up to 155 m above the sea: its Alien Arch at (340, 61, 903). The summit
        // cache at (335, 10, 1025) is the top of the Mountains Caves' shaft, open water to the sea.
        int mountain = generator.surface(340, 903);
        helper.assertTrue(mountain > CraterTerrain.SEA_LEVEL, "the Mountain Island's ground is at y " + mountain + ", under the sea");
        // Floating Island, up to 85 m above the sea, over open water: (-662, 2, -1050).
        int floating = generator.surface(-662, -1050);
        helper.assertTrue(floating > CraterTerrain.SEA_LEVEL, "the Floating Island's ground is at y " + floating + ", under the sea");
        NoiseColumn under = generator.column(-662, -1050);
        int below = CraterTerrain.SEA_LEVEL - 60;
        helper.assertTrue(under.getBlock(below).getFluidState().is(Fluids.WATER), "the Floating Island does not float: y " + below + " under it is " + under.getBlock(below));
        // The Crash Zone Spit, the land the Aurora pushed up along its eastern side.
        int spit = generator.surface(1236, -340);
        helper.assertTrue(spit > CraterTerrain.SEA_LEVEL, "the Crash Zone Spit's ground is at y " + spit + ", under the sea");
        helper.assertValueEqual(generator.biome(1236, spit + 1, -340), CraterBiome.CRASH_ZONE_SPIT, "the biome on the Crash Zone Spit");
        helper.assertValueEqual(generator.biome(-662, CraterTerrain.SEA_LEVEL + 5, -1050), CraterBiome.FLOATING_ISLAND, "the biome on the Floating Island");
        helper.succeed();
    }

    /**
     * The caves are open water at the points the wiki lists inside them, and roofed: the seabed
     * over each is still there.
     *
     * <p>
     * This is also the check on the rule that cost P7 an afternoon. Vanilla's generator fills open
     * space below y = -54 with lava whatever the settings' default fluid says, so a cave this deep
     * would be lava; OceanChunkGenerator replaces the rule, and every point below is far under the
     * old line.
     */
    @GameTest(template = "empty")
    public static void theCavesAreOpenWaterAtTheirDepths(GameTestHelper helper)
    {
        Generator generator = Generator.of(helper);
        // The Jellyshroom Cave's abandoned base, 264 m: (95, -250, -375).
        generator.cave(helper, 95, 250, -375, CraterBiome.JELLYSHROOM_CAVE);
        // The Lost River's sub-biomes, each at a point the wiki lists in it.
        generator.cave(helper, -776, 684, -256, CraterBiome.LOST_RIVER_BONE_FIELDS);
        generator.cave(helper, -1111, 685, -655, CraterBiome.LOST_RIVER_GHOST_CANYON);
        generator.cave(helper, -625, 830, 285, CraterBiome.LOST_RIVER_JUNCTION);
        generator.cave(helper, -1030, 910, 370, CraterBiome.LOST_RIVER_TREE_COVE);
        generator.cave(helper, -884, 590, 866, CraterBiome.LOST_RIVER_GHOST_FOREST);
        generator.cave(helper, 270, 905, 688, CraterBiome.LOST_RIVER_MOUNTAINS_CORRIDOR);
        // The Deep Grand Reef's Degasi Seabase at (-680, -515, -941).
        generator.cave(helper, -680, 515, -941, CraterBiome.DEEP_GRAND_REEF);
        // The Inactive Lava Zone, 960-1 390 m: (-250, -1340, -80) is on its floor; one higher.
        generator.cave(helper, -250, 1250, -80, CraterBiome.INACTIVE_LAVA_ZONE);
        // The Lava Lakes, 1 280-1 470 m: (200, -1440, -222) is on their floor; one higher.
        generator.cave(helper, 200, 1400, -222, CraterBiome.LAVA_LAKES);
        helper.succeed();
    }

    /**
     * An arch is rock with water under it and rock under that, which one height a column cannot
     * say. This one stands on the eastern edge of the Dunes, its crown 221 m down and its foot 260.
     */
    @GameTest(template = "empty")
    public static void theDunesHaveAnArchToSwimUnder(GameTestHelper helper)
    {
        NoiseColumn arch = Generator.of(helper).column(-1226, 186);
        helper.assertFalse(arch.getBlock(CraterTerrain.SEA_LEVEL - 229).getFluidState().is(Fluids.WATER), "the arch has no crown");
        helper.assertTrue(arch.getBlock(CraterTerrain.SEA_LEVEL - 249).getFluidState().is(Fluids.WATER), "the arch is filled in");
        helper.assertFalse(arch.getBlock(CraterTerrain.SEA_LEVEL - 272).getFluidState().is(Fluids.WATER), "the arch has no seabed under it");
        helper.succeed();
    }

    /**
     * The Lava Castle is solid where it stands in the Inactive Lava Zone and hollow inside: its
     * walls are a pillar of rock the cave is carved around, and its chamber is carved again after.
     */
    @GameTest(template = "empty")
    public static void theLavaCastleIsHollowRock(GameTestHelper helper)
    {
        Generator generator = Generator.of(helper);
        generator.cave(helper, -65, 1170, 125, CraterBiome.LAVA_CASTLE);
        // Its wall, between the chamber inside and the zone around it.
        NoiseColumn wall = generator.column(-25, 125);
        int y = CraterTerrain.SEA_LEVEL - 1250;
        helper.assertFalse(wall.getBlock(y).getFluidState().is(Fluids.WATER), "the Lava Castle's wall at y " + y + " is water");
        helper.succeed();
    }

    /**
     * Every Crater biome lists its features in an order the others agree with. Minecraft sorts all
     * of a dimension's features into one order and refuses to generate a chunk if two biomes
     * disagree; this asks its sorter directly, so a disagreement fails here rather than in a
     * player's first world.
     */
    @GameTest(template = "empty")
    public static void theBiomesAgreeOnTheirFeatureOrder(GameTestHelper helper)
    {
        Registry<Biome> registry = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        List<Holder<Biome>> crater = new ArrayList<>();
        for (CraterBiome biome : CraterBiome.values())
        {
            crater.add(registry.getHolderOrThrow(biome.key()));
        }
        List<FeatureSorter.StepFeatureData> steps = FeatureSorter.buildFeaturesPerStep(crater, holder -> holder.value().getGenerationSettings().features(), true);
        helper.assertTrue(!steps.isEmpty(), "the Crater's biomes have no features to sort");
        helper.succeed();
    }

    /** The ocean's generator, assembled as a server would, with a few questions in the game's coordinates. */
    private record Generator(ChunkGenerator generator, CraterBiomeSource biomes, RandomState random, LevelHeightAccessor height)
    {
        static Generator of(GameTestHelper helper)
        {
            RegistryAccess registries = helper.getLevel().registryAccess();
            Holder<NoiseGeneratorSettings> settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS, Subnautica.id("crater")));
            DimensionType type = registries.registryOrThrow(Registries.DIMENSION_TYPE).getOrThrow(ResourceKey.create(Registries.DIMENSION_TYPE, Subnautica.id("crater")));
            CraterBiomeSource biomes = new CraterBiomeSource(registries.lookupOrThrow(Registries.BIOME));
            RandomState random = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 1234L);
            return new Generator(new OceanChunkGenerator(biomes, settings), biomes, random, LevelHeightAccessor.create(type.minY(), type.height()));
        }

        int surface(int gameX, int gameZ)
        {
            return generator.getBaseHeight(gameX, -gameZ, Heightmap.Types.WORLD_SURFACE_WG, height, random) - 1;
        }

        NoiseColumn column(int gameX, int gameZ)
        {
            return generator.getBaseColumn(gameX, -gameZ, height, random);
        }

        CraterBiome biome(int gameX, int y, int gameZ)
        {
            return CraterTerrain.get().biomeAt(gameX, y, -gameZ);
        }

        void seabed(GameTestHelper helper, int gameX, int gameZ, int shallowest, int deepest, CraterBiome expected)
        {
            int floor = generator.getBaseHeight(gameX, -gameZ, Heightmap.Types.OCEAN_FLOOR_WG, height, random) - 1;
            int depth = CraterTerrain.SEA_LEVEL - floor;
            Subnautica.LOGGER.info("Seabed at ({}, {}) is {} m down in {}", gameX, gameZ, depth, biome(gameX, floor + 1, gameZ));
            helper.assertTrue(depth >= shallowest && depth <= deepest,
                "the seabed at (" + gameX + ", " + gameZ + ") is " + depth + " m down, outside the " + expected + "'s " + shallowest + "-" + deepest + " m");
            helper.assertValueEqual(biome(gameX, floor + 1, gameZ), expected, "the biome at (" + gameX + ", " + gameZ + ")");
        }

        void cave(GameTestHelper helper, int gameX, int depth, int gameZ, CraterBiome expected)
        {
            NoiseColumn column = column(gameX, gameZ);
            int y = CraterTerrain.SEA_LEVEL - depth;
            helper.assertTrue(column.getBlock(y).getFluidState().is(Fluids.WATER), "(" + gameX + ", -" + depth + ", " + gameZ + ") in the " + expected + " is " + column.getBlock(y));
            int floor = generator.getBaseHeight(gameX, -gameZ, Heightmap.Types.OCEAN_FLOOR_WG, height, random) - 1;
            helper.assertTrue(floor > y + 40, "nothing roofs the " + expected + " at (" + gameX + ", " + gameZ + "): the first ground from above is at y " + floor);
            helper.assertValueEqual(biome(gameX, y, gameZ), expected, "the biome " + depth + " m under (" + gameX + ", " + gameZ + ")");
        }
    }
}
