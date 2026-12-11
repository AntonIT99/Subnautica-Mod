package com.subnautica.world.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Finding the bottom, which both the rocks and the plants need.
 *
 * <p>
 * Lifted out of the outcrop feature when the flora arrived, rather than copied into it. The scan
 * below is the part of P3 that was hardest to get right — see its note on why it is a scan and not
 * the worldgen heightmap — and two copies of it would be two things to fix.
 */
public final class Seafloor
{
    /** How far down to look before giving up. */
    private static final int MAX_DROP = 16;

    private Seafloor()
    {}

    /**
     * Walks down from a position to the first spot that stands in water on solid ground, or null
     * if there is none within reach.
     *
     * <p>
     * Deliberately a scan rather than the ocean-floor heightmap this used at first. That heightmap
     * is a worldgen one: it is maintained while a chunk is being generated and not afterwards, so
     * anything built on it can only be exercised by generating a world — the game test over a
     * flooded floor placed nothing at all, and the code was right while the test could not see it.
     * The scan reads the same two blocks the heightmap would have pointed at, works in a finished
     * world as well as a generating one, and finds the floor under an overhang or inside a flooded
     * cave, which the heightmap steps over.
     */
    public static BlockPos under(WorldGenLevel level, BlockPos start)
    {
        BlockPos cursor = start;
        for (int drop = 0; drop < MAX_DROP; drop++)
        {
            if (canHold(level, cursor))
            {
                return cursor;
            }
            BlockState here = level.getBlockState(cursor);
            // Anything that is neither water nor air is seabed or wall: stop, rather than tunnel
            // through it looking for a pocket underneath.
            if (!here.is(Blocks.WATER) && !here.isAir())
            {
                return null;
            }
            cursor = cursor.below();
        }
        return null;
    }

    /** True where something would stand in water on solid ground, which is the only place it belongs. */
    public static boolean canHold(WorldGenLevel level, BlockPos position)
    {
        return level.getBlockState(position).is(Blocks.WATER) && level.getBlockState(position.below()).isFaceSturdy(level, position.below(), Direction.UP);
    }
}
