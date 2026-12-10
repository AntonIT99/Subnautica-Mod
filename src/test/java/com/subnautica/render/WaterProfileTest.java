package com.subnautica.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The fog and light model. Worth testing without a client because every one of these properties is
 * something a player would notice and nobody would be able to name: water that gets brighter as you
 * descend, visibility that outlives the light, a colour channel that wraps past 255.
 */
class WaterProfileTest
{
    private static final WaterProfile PROFILE = WaterProfile.DEFAULT;

    @Test
    void theSurfaceIsExactlyTheSurfaceColour()
    {
        assertEquals(PROFILE.surfaceColour(), PROFILE.colourAt(0.0));
        assertEquals(1.0F, PROFILE.brightnessAt(0.0), 1.0E-6F);
        assertEquals(PROFILE.surfaceVisibility(), PROFILE.visibilityAt(0.0), 1.0E-5F);
    }

    @Test
    void aboveTheSurfaceReadsLikeTheSurface()
    {
        // Depth is already clamped at zero by Depths, but the model must not misbehave if it ever
        // sees a negative value: a camera breaking the surface should not flash a different colour.
        assertEquals(PROFILE.surfaceColour(), PROFILE.colourAt(-25.0));
    }

    @Test
    void lightAndVisibilityOnlyEverDecrease()
    {
        float previousBrightness = Float.MAX_VALUE;
        float previousVisibility = Float.MAX_VALUE;
        for (int depth = 0; depth <= PROFILE.darknessDepth() * 2; depth += 5)
        {
            float brightness = PROFILE.brightnessAt(depth);
            float visibility = PROFILE.visibilityAt(depth);
            assertTrue(brightness <= previousBrightness, "brightness rose at depth " + depth);
            assertTrue(visibility <= previousVisibility, "visibility rose at depth " + depth);
            previousBrightness = brightness;
            previousVisibility = visibility;
        }
    }

    @Test
    void mostOfTheLightGoesInTheFirstQuarter()
    {
        // The curve is absorption-shaped, not linear. Half the light should be gone well before
        // half the darkness depth, because that is how water behaves and how the deep should feel.
        assertTrue(PROFILE.brightnessAt(PROFILE.darknessDepth() / 4.0) < 0.55F, "a quarter of the way down should already be dim");
    }

    @Test
    void nothingGoesFullyBlackOrFullyBlind()
    {
        float deepest = PROFILE.brightnessAt(PROFILE.darknessDepth() * 10.0);
        assertTrue(deepest >= PROFILE.deepBrightness(), "light fell below the floor");
        assertTrue(deepest > 0.0F, "water went perfectly black");
        assertTrue(PROFILE.visibilityAt(PROFILE.darknessDepth() * 10.0) >= PROFILE.deepVisibility(), "visibility fell below the floor");
    }

    @Test
    void channelsStayInRange()
    {
        for (int depth = 0; depth <= PROFILE.darknessDepth(); depth += 7)
        {
            int colour = PROFILE.colourAt(depth);
            assertTrue(colour >= 0 && colour <= 0xFFFFFF, "colour left 24 bits at depth " + depth);
            assertTrue(PROFILE.redAt(depth) >= 0.0F && PROFILE.redAt(depth) <= 1.0F, "red out of range");
            assertTrue(PROFILE.greenAt(depth) >= 0.0F && PROFILE.greenAt(depth) <= 1.0F, "green out of range");
            assertTrue(PROFILE.blueAt(depth) >= 0.0F && PROFILE.blueAt(depth) <= 1.0F, "blue out of range");
        }
    }

    @Test
    void aProfileWithNoDepthRangeStillAnswers()
    {
        // P7 will build profiles from data, and data can say nonsense. A zero range must mean
        // "deep everywhere below the surface" rather than divide by zero.
        WaterProfile flat = new WaterProfile(0xFFFFFF, 0x000000, 0, 0.5F, 20.0F, 5.0F, 0.1F);

        assertEquals(0.0F, flat.depthFraction(0.0));
        assertEquals(1.0F, flat.depthFraction(1.0));
        assertTrue(flat.visibilityAt(1.0) < flat.visibilityAt(0.0));
    }
}
