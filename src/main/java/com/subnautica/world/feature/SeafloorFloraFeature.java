package com.subnautica.world.feature;

import com.subnautica.block.TallSeaPlantBlock;
import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Plants growing up from the seafloor.
 *
 * <p>
 * Split the same way the outcrops are: {@link #place} decides whether anything may grow here at
 * all, and {@link #grow} is where it goes. A test that could only call {@code place} would have to
 * switch a server config on to see one plant appear, and would then be testing the config rather
 * than the planting.
 */
public class SeafloorFloraFeature extends net.minecraft.world.level.levelgen.feature.Feature<FloraConfiguration>
{
    public SeafloorFloraFeature()
    {
        super(FloraConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<FloraConfiguration> context)
    {
        if (!FeatureSettings.isEnabled(Feature.PLANTS, context.level().getLevel()))
        {
            return false;
        }
        FloraConfiguration config = context.config();
        return grow(context.level(), context.random(), context.origin(), config) > 0;
    }

    /** Grows a patch around an origin and returns how many plants took. */
    public static int grow(WorldGenLevel level, RandomSource random, BlockPos origin, FloraConfiguration config)
    {
        int grown = 0;
        for (int attempt = 0; attempt < config.attempts(); attempt++)
        {
            int spread = config.spread();
            BlockPos scattered = origin.offset(random.nextInt(spread * 2 + 1) - spread, 0, random.nextInt(spread * 2 + 1) - spread);
            BlockPos floor = Seafloor.under(level, scattered);
            if (floor == null)
            {
                continue;
            }
            grown += stack(level, random, floor, config) ? 1 : 0;
        }
        return grown;
    }

    /**
     * Puts one growth up from {@code floor}, stopping where the water does.
     *
     * <p>
     * A growth that runs out of water keeps what it has rather than failing: a frond that reaches
     * the surface is a shorter frond, not a missing one.
     */
    private static boolean stack(WorldGenLevel level, RandomSource random, BlockPos floor, FloraConfiguration config)
    {
        int height = config.height().sample(random);
        BlockPos cursor = floor;
        int placed = 0;
        for (int segment = 0; segment < height; segment++)
        {
            if (!level.getBlockState(cursor).is(Blocks.WATER))
            {
                break;
            }
            placed++;
            cursor = cursor.above();
        }
        // Counted first and placed second, because a segmented plant needs to know which of its
        // blocks is the crown, and that depends on where the water ran out.
        for (int segment = 0; segment < placed; segment++)
        {
            BlockPos at = floor.above(segment);
            BlockState plant = config.plant().getState(random, at);
            if (plant.getBlock() instanceof TallSeaPlantBlock tall)
            {
                plant = tall.segment(segment > 0, segment < placed - 1);
            }
            level.setBlock(at, plant, 2);
        }
        return placed > 0;
    }
}
