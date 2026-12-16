package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.world.OceanChunkGenerator;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.material.Fluids;

import java.util.EnumMap;
import java.util.Map;

/**
 * Where the ocean floor actually lies, measured rather than hoped for.
 *
 * <p>
 * The dimension cannot be built here, but its <em>noise settings</em> can: unlike
 * {@code minecraft:dimension}, {@code worldgen/noise_settings} and {@code dimension_type} are
 * ordinary datapack registries and are loaded. So this assembles a generator from the same settings
 * a real server would use and asks it for the floor height of several hundred columns, which costs
 * no chunk generation at all.
 *
 * <p>
 * This exists because the first version of the terrain put its mean floor four hundred blocks down,
 * which made the shallow biome a band of open water. A biome ladder is only worth having if the
 * seafloor visits its rungs, and that is a claim about a distribution, not about one column.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeafloorTests
{
    /**
     * Where each band starts, in blocks below the sea rather than in heights.
     *
     * <p>
     * Heights were the wrong unit. The whole ocean has moved twice - lifted a thousand blocks over
     * vanilla's lava line at y = -54, then lowered again to the Overworld's sea level once the
     * generator stopped drawing that line - and a ladder written in absolute y would have had to
     * move with it each time. Depth is what the biomes actually mean.
     */
    private enum Band
    {
        LAND(Integer.MIN_VALUE), SHALLOWS(0), KELP(60), REEF(200), LAVA(500);

        private final int from;

        Band(int from)
        {
            this.from = from;
        }

        static Band of(int depth)
        {
            if (depth < SHALLOWS.from)
            {
                return LAND;
            }
            if (depth < KELP.from)
            {
                return SHALLOWS;
            }
            if (depth < REEF.from)
            {
                return KELP;
            }
            return depth < LAVA.from ? REEF : LAVA;
        }
    }

    private static final int SAMPLES = 24;
    private static final int STRIDE = 160;

    private SeafloorTests()
    {}

    @GameTest(template = "empty")
    public static void theSeafloorVisitsEveryBand(GameTestHelper helper)
    {
        RegistryAccess registries = helper.getLevel().registryAccess();
        Holder<NoiseGeneratorSettings> settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS, Subnautica.id("ocean")));
        DimensionType type = registries.registryOrThrow(Registries.DIMENSION_TYPE).getOrThrow(ResourceKey.create(Registries.DIMENSION_TYPE, Subnautica.id("ocean")));
        LevelHeightAccessor height = LevelHeightAccessor.create(type.minY(), type.height());

        Holder<Biome> anyBiome = registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(ResourceKey.create(Registries.BIOME, Subnautica.id("safe_shallows")));
        ChunkGenerator generator = new OceanChunkGenerator(new FixedBiomeSource(anyBiome), settings);
        RandomState random = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 1234L);

        Map<Band, Integer> counts = new EnumMap<>(Band.class);
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        int deepestX = 0;
        int deepestZ = 0;
        long total = 0;
        for (int ix = 0; ix < SAMPLES; ix++)
        {
            for (int iz = 0; iz < SAMPLES; iz++)
            {
                int floor = generator.getBaseHeight(ix * STRIDE, iz * STRIDE, Heightmap.Types.OCEAN_FLOOR_WG, height, random);
                counts.merge(Band.of(settings.value().seaLevel() - floor), 1, Integer::sum);
                if (floor < lowest)
                {
                    lowest = floor;
                    deepestX = ix * STRIDE;
                    deepestZ = iz * STRIDE;
                }
                highest = Math.max(highest, floor);
                total += floor;
            }
        }

        int columns = SAMPLES * SAMPLES;
        int shallows = counts.getOrDefault(Band.SHALLOWS, 0);
        int kelp = counts.getOrDefault(Band.KELP, 0);
        int reef = counts.getOrDefault(Band.REEF, 0);
        int lava = counts.getOrDefault(Band.LAVA, 0);
        int land = counts.getOrDefault(Band.LAND, 0);
        int sea = settings.value().seaLevel();
        Subnautica.LOGGER.info("Seafloor over {} columns ({} blocks apart): mean {} down, from {} down to {} down", columns, STRIDE, sea - total / columns, sea - highest, sea - lowest);
        Subnautica.LOGGER.info("  land {}%, shallows {}%, kelp {}%, reef {}%, lava {}%", percent(land, columns), percent(shallows, columns), percent(kelp, columns), percent(reef, columns),
            percent(lava, columns));

        // The shape this ocean is meant to have, written down as numbers so that a change to the
        // generator has to argue with it. An earlier pass satisfied a looser version of these with
        // 56% of the floor in the lava zone, which is a trench with an ocean in it rather than the
        // other way round: the bounds below exist because "every band is reachable" turned out to
        // be far too weak a thing to ask for.
        helper.assertTrue(percent(shallows, columns) >= 15, "shallow seafloor is " + percent(shallows, columns) + "% of columns, which is too rare to start a game in");
        helper.assertTrue(percent(kelp, columns) >= 20, "kelp-depth seafloor is " + percent(kelp, columns) + "% of columns, which is the band a player should spend most of their time in");
        helper.assertTrue(percent(reef, columns) >= 10, "reef-depth seafloor is " + percent(reef, columns) + "% of columns");
        helper.assertTrue(percent(lava, columns) >= 3, "the lava zone is " + percent(lava, columns) + "% of columns, so the deep is a rumour");
        helper.assertTrue(percent(lava, columns) <= 25, "the lava zone is " + percent(lava, columns) + "% of columns, which makes the deepest band the ordinary one");
        helper.assertTrue(percent(land, columns) <= 15, "land is " + percent(land, columns) + "% of columns, which is a coastline rather than an ocean");
        helper.assertTrue(sea - lowest >= 500, "the deepest column found was " + (sea - lowest) + " down, so nothing reaches the lava zone");

        // The rule that cost an afternoon. Vanilla's generator fills open space below y = -54 with
        // lava rather than with the settings' own default_fluid, whatever that says, so an ocean
        // reaching under that line was lava at the bottom: no plant and no outcrop could generate
        // there, because both need to stand in water, and a diver who swam deep enough burned.
        // OceanChunkGenerator replaces the rule; this is the check that it still does, made on the
        // deepest column the survey found, which lies far below the old line.
        NoiseColumn deepest = generator.getBaseColumn(deepestX, deepestZ, height, random);
        int justAboveFloor = lowest + 1;
        helper.assertTrue(justAboveFloor < -54, "the deepest column found ends at y " + lowest + ", which does not test the water below -54");
        helper.assertTrue(deepest.getBlock(justAboveFloor).getFluidState().is(Fluids.WATER),
            "the open water at y " + justAboveFloor + " is " + deepest.getBlock(justAboveFloor) + ", so the ocean is lava at the bottom again");
        Subnautica.LOGGER.info("Sea level {}, world floor {}, deepest column {} down", sea, type.minY(), sea - lowest);

        helper.succeed();
    }

    private static int percent(int part, int whole)
    {
        return Math.round(100.0F * part / whole);
    }
}
