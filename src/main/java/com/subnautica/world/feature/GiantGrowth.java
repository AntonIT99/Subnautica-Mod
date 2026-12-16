package com.subnautica.world.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** What the giant growths share: they grow only into open water, never into rock or each other. */
final class GiantGrowth
{
    private GiantGrowth()
    {}

    /** Places a block if the spot is still water, and says whether it did. */
    static boolean grow(WorldGenLevel level, BlockPos at, BlockState state)
    {
        if (!level.getBlockState(at).is(Blocks.WATER))
        {
            return false;
        }
        level.setBlock(at, state, 2);
        return true;
    }

    /** True if every block of a column from {@code base} up for {@code height} is water. */
    static boolean clear(WorldGenLevel level, BlockPos base, int height)
    {
        for (int i = 0; i < height; i++)
        {
            if (!level.getBlockState(base.above(i)).is(Blocks.WATER))
            {
                return false;
            }
        }
        return true;
    }
}
