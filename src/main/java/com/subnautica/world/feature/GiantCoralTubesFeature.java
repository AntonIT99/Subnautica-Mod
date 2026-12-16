package com.subnautica.world.feature;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A cluster of Giant Coral Tubes: a handful of columns standing off the seabed, tallest in the
 * middle, as they stand in the Safe Shallows and the reefs. The game's tubes are a single model a
 * few metres high; here they are columns of blocks, which is the closest a block world gets.
 */
public class GiantCoralTubesFeature extends net.minecraft.world.level.levelgen.feature.Feature<NoneFeatureConfiguration>
{
    public GiantCoralTubesFeature()
    {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context)
    {
        if (!FeatureSettings.isEnabled(Feature.PLANTS, context.level().getLevel()))
        {
            return false;
        }
        return grow(context.level(), context.random(), context.origin()) > 0;
    }

    /** Grows a cluster around an origin and returns how many columns stood. */
    public static int grow(WorldGenLevel level, RandomSource random, BlockPos origin)
    {
        BlockState tube = ModBlocks.GIANT_CORAL_TUBES.get().defaultBlockState();
        int columns = 3 + random.nextInt(5);
        int stood = 0;
        for (int i = 0; i < columns; i++)
        {
            int dx = random.nextInt(7) - 3;
            int dz = random.nextInt(7) - 3;
            BlockPos floor = Seafloor.under(level, origin.offset(dx, 0, dz));
            if (floor == null)
            {
                continue;
            }
            int height = Math.max(2, 7 - Math.abs(dx) - Math.abs(dz) + random.nextInt(3));
            int placed = 0;
            while (placed < height && GiantGrowth.grow(level, floor.above(placed), tube))
            {
                placed++;
            }
            stood += placed > 0 ? 1 : 0;
        }
        return stood;
    }
}
