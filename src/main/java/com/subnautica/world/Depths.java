package com.subnautica.world;

import net.minecraft.server.level.ServerLevel;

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
     * The dimension's own sea level, from its chunk generator.
     *
     * <p>
     * This takes a {@link ServerLevel} because only the server can answer it: the generator that
     * knows a dimension's sea level exists on the server alone, and {@code Level#getSeaLevel()} is
     * hardcoded to the vanilla Overworld value in every dimension, which is exactly the wrong
     * answer for an ocean with its surface at Y 640. A client that needs a depth has to be told
     * one; it must not compute it.
     */
    public static int seaLevel(ServerLevel level)
    {
        return level.getChunkSource().getGenerator().getSeaLevel();
    }

    /** Blocks below the dimension's sea level, zero above it. */
    public static double below(ServerLevel level, double y)
    {
        return below(seaLevel(level), y);
    }
}
