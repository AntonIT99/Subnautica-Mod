package com.subnautica.world.feature;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Plants on the islands: the same patch as {@link SeafloorFloraFeature}, but on dry ground. Gated
 * on the same {@code plants} setting, since to a server operator a plant is a plant.
 */
public class LandFloraFeature extends net.minecraft.world.level.levelgen.feature.Feature<FloraConfiguration>
{
    /** How far down to look for the ground from where the patch was placed. */
    private static final int MAX_DROP = 8;

    public LandFloraFeature()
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

    /** Grows a patch around an origin and returns how many plants took. */
    public static int grow(WorldGenLevel level, RandomSource random, BlockPos origin, FloraConfiguration config)
    {
        int grown = 0;
        for (int attempt = 0; attempt < config.attempts(); attempt++)
        {
            int spread = config.spread();
            BlockPos cursor = origin.offset(random.nextInt(spread * 2 + 1) - spread, 0, random.nextInt(spread * 2 + 1) - spread);
            for (int drop = 0; drop < MAX_DROP; drop++)
            {
                if (level.getBlockState(cursor).isAir())
                {
                    var plant = config.plant().getState(random, cursor);
                    if (plant.canSurvive(level, cursor))
                    {
                        level.setBlock(cursor, plant, 2);
                        grown++;
                        break;
                    }
                }
                else
                {
                    break;
                }
                cursor = cursor.below();
            }
        }
        return grown;
    }
}
