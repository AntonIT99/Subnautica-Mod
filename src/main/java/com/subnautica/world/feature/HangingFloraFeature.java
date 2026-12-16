package com.subnautica.world.feature;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Plants hanging from a cave's roof: {@link SeafloorFloraFeature} turned upside down. Each growth
 * looks up for the roof from where it was scattered, then grows down from it for its height, or
 * until the water ends.
 */
public class HangingFloraFeature extends net.minecraft.world.level.levelgen.feature.Feature<FloraConfiguration>
{
    /** How far up to look for the roof from where the patch was placed. */
    private static final int MAX_RISE = 24;

    public HangingFloraFeature()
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
        return grow(context.level(), context.random(), context.origin(), context.config()) > 0;
    }

    /** Grows a patch around an origin and returns how many growths took. */
    public static int grow(WorldGenLevel level, RandomSource random, BlockPos origin, FloraConfiguration config)
    {
        int grown = 0;
        for (int attempt = 0; attempt < config.attempts(); attempt++)
        {
            int spread = config.spread();
            BlockPos cursor = origin.offset(random.nextInt(spread * 2 + 1) - spread, 0, random.nextInt(spread * 2 + 1) - spread);
            BlockPos root = roof(level, cursor);
            if (root == null)
            {
                continue;
            }
            int height = config.height().sample(random);
            int placed = 0;
            for (BlockPos at = root; placed < height && level.getBlockState(at).is(Blocks.WATER); at = at.below(), placed++)
            {
                level.setBlock(at, config.plant().getState(random, at), 2);
            }
            grown += placed > 0 ? 1 : 0;
        }
        return grown;
    }

    /** The water block under the first roof above a position, or null if there is none in reach. */
    private static BlockPos roof(WorldGenLevel level, BlockPos start)
    {
        BlockPos cursor = start;
        for (int rise = 0; rise < MAX_RISE; rise++)
        {
            if (!level.getBlockState(cursor).is(Blocks.WATER))
            {
                return null;
            }
            BlockPos above = cursor.above();
            if (level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN))
            {
                return cursor;
            }
            cursor = above;
        }
        return null;
    }
}
