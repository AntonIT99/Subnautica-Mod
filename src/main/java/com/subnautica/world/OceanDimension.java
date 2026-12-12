package com.subnautica.world;

import com.subnautica.Subnautica;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Where the ocean is, and where a traveller should come out of it.
 *
 * <p>
 * The sea level is asked of the destination rather than stated here. The dimension's own noise
 * settings carry it, and the one constant in {@link Depths} that names a figure for this ocean
 * belongs to a pair of benchmark candidates that were compared and dropped; taking it would put
 * an arrival four hundred blocks under water.
 */
public final class OceanDimension
{
    public static final ResourceKey<Level> OCEAN = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, Subnautica.id("ocean"));

    /** Clear of the water by a block, so a gateway built here stands on the surface, not in it. */
    private static final int ABOVE_SURFACE = 1;

    private OceanDimension()
    {}

    /**
     * Where to put someone arriving in {@code target} from {@code from}.
     *
     * <p>
     * The horizontal position carries across unchanged: the two worlds are not at the same scale
     * in any meaningful sense, and a gateway that comes out above the place you left is easier to
     * reason about than one that has been divided by eight.
     */
    public static BlockPos arrivalNear(ServerLevel target, BlockPos from)
    {
        int y = target.dimension() == OCEAN ? target.getSeaLevel() + ABOVE_SURFACE : from.getY();
        return new BlockPos(from.getX(), y, from.getZ());
    }
}
