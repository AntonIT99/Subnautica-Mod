package com.subnautica.world.feature;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Mushroom Forest's Tree Mushrooms: a pale stem standing up to twenty metres off the seabed
 * under a broad cap, which is what makes the forest a forest. Too big for a block model, so it is
 * grown from blocks, like a vanilla huge mushroom.
 */
public class TreeMushroomFeature extends net.minecraft.world.level.levelgen.feature.Feature<NoneFeatureConfiguration>
{
    public TreeMushroomFeature()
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
        BlockPos floor = Seafloor.under(context.level(), context.origin());
        return floor != null && grow(context.level(), context.random(), floor);
    }

    /** Grows one Tree Mushroom with its foot at {@code floor}, if the water above is deep enough. */
    public static boolean grow(WorldGenLevel level, RandomSource random, BlockPos floor)
    {
        int height = 8 + random.nextInt(13);
        int radius = 3 + random.nextInt(4);
        if (!GiantGrowth.clear(level, floor, height + 2))
        {
            return false;
        }
        BlockState stem = ModBlocks.TREE_MUSHROOM_STEM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        boolean thick = height > 14;
        for (int y = 0; y < height; y++)
        {
            GiantGrowth.grow(level, floor.above(y), stem);
            if (thick && y < height / 2)
            {
                GiantGrowth.grow(level, floor.above(y).east(), stem);
                GiantGrowth.grow(level, floor.above(y).south(), stem);
                GiantGrowth.grow(level, floor.above(y).east().south(), stem);
            }
        }
        BlockState cap = ModBlocks.TREE_MUSHROOM.get().defaultBlockState();
        BlockPos top = floor.above(height);
        for (int dx = -radius; dx <= radius; dx++)
        {
            for (int dz = -radius; dz <= radius; dz++)
            {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance <= radius + 0.3)
                {
                    GiantGrowth.grow(level, top.offset(dx, 0, dz), cap);
                }
                // The rim turns down, so the cap reads as a cap from below and not as a plate.
                if (distance > radius - 1.2 && distance <= radius + 0.3)
                {
                    GiantGrowth.grow(level, top.offset(dx, -1, dz), cap);
                }
            }
        }
        return true;
    }
}
