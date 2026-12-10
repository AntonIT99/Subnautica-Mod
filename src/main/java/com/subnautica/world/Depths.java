package com.subnautica.world;

import com.subnautica.registry.ModAttachments;

import net.minecraft.world.level.Level;

/**
 * Depth and pressure, defined once. P1 (oxygen and drowning), P2 (fog and light), P7 (biome depth
 * bands) and P9 (vehicle crush depth) all read this class; none of them keeps its own idea of how
 * deep a block is, because two disagreeing depth scales would be invisible until content built on
 * both met in the same dimension.
 *
 * <p>
 * Depth is the vertical distance below the current dimension's sea level, clamped to zero above
 * it, which is the P0 decision. It is deliberately not measured from Y 0 or from the build floor:
 * the ocean dimension puts its sea level far above both, and the Overworld's is different again.
 */
public final class Depths
{
    /**
     * A block is a metre and Subnautica adds an atmosphere every ten metres, so the two scales
     * line up without a conversion factor.
     */
    public static final int BLOCKS_PER_ATMOSPHERE = 10;

    /**
     * Vanilla's sea level, hardcoded in {@code Level} and the same in every dimension it is asked
     * about. It is here as the default a level carries until the server publishes the real one, and
     * as the answer for the Overworld, where it happens to be correct.
     */
    public static final int VANILLA_SEA_LEVEL = 63;

    /** Ambient pressure at and above sea level, in atmospheres. */
    public static final double SURFACE_PRESSURE = 1.0;

    /**
     * Sea level of the P7 ocean dimension in both benchmark settings below, and the highest
     * buildable layer above it. Holding these two fixed is what makes the two candidates
     * comparable: only the depth below sea level differs, so a measurement attributes generation
     * time and save size to the added depth rather than to extra sky.
     */
    public static final int OCEAN_SEA_LEVEL = 640;
    public static final int OCEAN_MAX_BUILD_Y = 1023;

    /** Shallower candidate, the {@code mcnautica} geometry: 1664 blocks from sea level to floor. */
    public static final int OCEAN_SHALLOW_TEST_MIN_Y = -1024;
    public static final int OCEAN_SHALLOW_TEST_HEIGHT = 2048;

    /** Deep candidate at the Java 1.21.1 floor: 2672 blocks from sea level to floor. */
    public static final int OCEAN_DEEP_TEST_MIN_Y = -2032;
    public static final int OCEAN_DEEP_TEST_HEIGHT = 3056;

    private Depths()
    {}

    /** Blocks below {@code seaLevel}, zero at or above it. */
    public static double below(int seaLevel, double y)
    {
        return Math.max(0.0, seaLevel - y);
    }

    /** Blocks below {@code seaLevel}, zero at or above it. */
    public static int below(int seaLevel, int y)
    {
        return Math.max(0, seaLevel - y);
    }

    /** Ambient pressure in atmospheres at a depth in blocks. */
    public static double pressure(double depth)
    {
        return SURFACE_PRESSURE + Math.max(0.0, depth) / BLOCKS_PER_ATMOSPHERE;
    }

    /**
     * The dimension's own sea level, on either side.
     *
     * <p>
     * The value comes from the chunk generator, which exists only on the server, so
     * {@link SeaLevelTracker} publishes it into a synced attachment and both sides read it from
     * there. That indirection is the whole point: {@code Level#getSeaLevel()} is hardcoded to the
     * vanilla Overworld number in every dimension, and fog computed from it would treat Y 300 in
     * an ocean whose surface is at Y 640 as if the camera were high above the water.
     */
    public static int seaLevel(Level level)
    {
        return level.getData(ModAttachments.SEA_LEVEL.get());
    }

    /** Blocks below the dimension's sea level, zero above it. */
    public static double below(Level level, double y)
    {
        return below(seaLevel(level), y);
    }
}
