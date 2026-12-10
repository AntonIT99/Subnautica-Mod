package com.subnautica.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DepthsTest
{
    @Test
    void depthIsZeroAboveSeaLevel()
    {
        assertEquals(0.0, Depths.below(640, 700.0));
        assertEquals(0, Depths.below(640, 640));
    }

    @Test
    void depthCountsBlocksBelowSeaLevel()
    {
        assertEquals(40.0, Depths.below(640, 600.0));
        assertEquals(2672, Depths.below(Depths.OCEAN_SEA_LEVEL, Depths.OCEAN_DEEP_TEST_MIN_Y));
        assertEquals(1664, Depths.below(Depths.OCEAN_SEA_LEVEL, Depths.OCEAN_SHALLOW_TEST_MIN_Y));
    }

    @Test
    void pressureRisesOneAtmospherePerTenBlocks()
    {
        assertEquals(Depths.SURFACE_PRESSURE, Depths.pressure(0.0));
        assertEquals(2.0, Depths.pressure(10.0));
        assertEquals(11.0, Depths.pressure(100.0));
        // Above the surface the model stops at surface pressure rather than going below it.
        assertEquals(Depths.SURFACE_PRESSURE, Depths.pressure(-30.0));
    }

    @Test
    void benchmarkDimensionsShareTheirSkyRoom()
    {
        assertEquals(Depths.OCEAN_MAX_BUILD_Y + 1, Depths.OCEAN_SHALLOW_TEST_MIN_Y + Depths.OCEAN_SHALLOW_TEST_HEIGHT);
        assertEquals(Depths.OCEAN_MAX_BUILD_Y + 1, Depths.OCEAN_DEEP_TEST_MIN_Y + Depths.OCEAN_DEEP_TEST_HEIGHT);
    }
}
