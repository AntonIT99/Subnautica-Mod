package com.subnautica.render;

import net.minecraft.util.Mth;

/**
 * How water looks at a given depth: its colour, how far you can see through it, and how much
 * daylight is left. This is the fog and light model P2 owes the rest of the project — P7 biomes
 * configure a profile per biome instead of writing rendering code, and nothing else in the mod
 * decides what deep water looks like.
 *
 * <p>
 * Light attenuation is deliberately expressed <em>through</em> this model rather than through
 * the lightmap. Iris owns lighting outright once a shader pack is loaded and Sodium feeds its own
 * uniforms, so a mixin into the light texture would break two of the three stacks this project
 * exists to support — the exact risk P2 names. Darkening the fog colour and closing the view
 * distance produces the same impression of light dying with depth in every combination, including
 * none of them, and goes through events that are meant to be used.
 *
 * <p>
 * The curves are shaped like Beer–Lambert absorption: most of the light and most of the
 * visibility go in the first stretch below the surface, and the last of it approaches a floor
 * rather than reaching nothing. Linear ramps look wrong underwater because real water does not
 * behave that way.
 *
 * @param surfaceColour
 *            fog colour just below the surface, packed 0xRRGGBB
 * @param deepColour
 *            fog colour at {@link #darknessDepth} and below
 * @param darknessDepth
 *            depth in blocks at which the deep values are reached
 * @param nearDistance
 *            where fog starts, in blocks; small, so water never looks like clear air
 * @param surfaceVisibility
 *            how far you can see just below the surface, in blocks
 * @param deepVisibility
 *            how far you can see at {@link #darknessDepth}, in blocks
 * @param deepBrightness
 *            share of light left at {@link #darknessDepth}, 0 to 1
 */
public record WaterProfile(int surfaceColour, int deepColour, int darknessDepth, float nearDistance, float surfaceVisibility, float deepVisibility, float deepBrightness)
{
    /**
     * The curve every biome's water is drawn with, and the Safe Shallows' colour as the fallback
     * for water that has no biome of ours to ask.
     *
     * <p>
     * Retuned once it had been looked at, and the reason is worth keeping: the first pass darkened
     * towards black at 320 blocks from a floor of 8 per cent, which was right while every biome
     * was drawn in one colour and wrong the moment they were drawn in their own. The Crater's
     * biomes carry hues authored for the depth they sit at - the Mushroom Forest's {@code #144868}
     * at 90 blocks down, the Grand Reef's {@code #0B2E3C} at 220 - so the curve darkened an
     * already-dark colour a second time and every biome below about 90 blocks came out the same
     * black. Photographed, not guessed: the Mushroom Forest at its own depth was a void with a lit
     * seabed in it.
     *
     * <p>
     * So the floor is 25 per cent rather than 8, and the fall is spread over 600 blocks rather
     * than 320. A biome keeps its hue down to where it lives, the deep is still dark, and the
     * bottom of the Crater at 1 400 blocks is still as black as it should be. The cost is in the
     * same curve's other job: the view closes more slowly now, 21 blocks at 220 down where it used
     * to be 13. One shape drives colour, light and visibility, and that is the trade it makes.
     */
    public static final WaterProfile DEFAULT = new WaterProfile(0x2E8FA8, 0x05121E, 600, 0.25F, 44.0F, 9.0F, 0.25F);

    /**
     * The same curve wearing another colour at the surface, with the deep end moved to match.
     *
     * <p>
     * This is how a biome colours its own water without writing any rendering code, which is what
     * P2 promised P7 and did not deliver: until this existed, every one of the Crater's 44 biomes
     * was drawn in the Safe Shallows' teal, the Lost River and the lava zone included.
     *
     * <p>
     * The deep end is this profile's own surface-to-deep ratio applied to the new colour, so a
     * biome keeps its hue the whole way down rather than turning into someone else's blue, and so
     * that {@code DEFAULT.withSurfaceColour(DEFAULT.surfaceColour())} is {@code DEFAULT} again.
     */
    public WaterProfile withSurfaceColour(int colour)
    {
        if (colour == surfaceColour)
        {
            return this;
        }
        int deep = 0;
        for (int shift = 16; shift >= 0; shift -= 8)
        {
            int from = surfaceColour >> shift & 0xFF;
            int to = deepColour >> shift & 0xFF;
            float ratio = from == 0 ? 0.0F : (float) to / from;
            deep |= Mth.clamp(Math.round((colour >> shift & 0xFF) * ratio), 0, 255) << shift;
        }
        return new WaterProfile(colour, deep, darknessDepth, nearDistance, surfaceVisibility, deepVisibility, deepBrightness);
    }

    /** How far into the dark a depth is, 0 at the surface and 1 at {@link #darknessDepth}. */
    public float depthFraction(double depth)
    {
        if (darknessDepth <= 0)
        {
            return depth > 0.0 ? 1.0F : 0.0F;
        }
        return (float) Mth.clamp(depth / darknessDepth, 0.0, 1.0);
    }

    /**
     * Absorption curve. One shape for colour, light and visibility, so they cannot drift apart and
     * leave bright water you cannot see through.
     */
    private static float remaining(float fraction)
    {
        return (float) Math.exp(-3.0F * fraction);
    }

    /** Share of surface light left at this depth, never less than {@link #deepBrightness}. */
    public float brightnessAt(double depth)
    {
        float remaining = remaining(depthFraction(depth));
        return deepBrightness + (1.0F - deepBrightness) * remaining;
    }

    /** How far the eye reaches at this depth, in blocks. */
    public float visibilityAt(double depth)
    {
        float remaining = remaining(depthFraction(depth));
        return deepVisibility + (surfaceVisibility - deepVisibility) * remaining;
    }

    /** Fog colour at this depth, already dimmed by the light that is left. Packed 0xRRGGBB. */
    public int colourAt(double depth)
    {
        float fraction = depthFraction(depth);
        float brightness = brightnessAt(depth);
        int red = channel(surfaceColour, 16, deepColour, fraction, brightness);
        int green = channel(surfaceColour, 8, deepColour, fraction, brightness);
        int blue = channel(surfaceColour, 0, deepColour, fraction, brightness);
        return red << 16 | green << 8 | blue;
    }

    private static int channel(int surface, int shift, int deep, float fraction, float brightness)
    {
        int from = surface >> shift & 0xFF;
        int to = deep >> shift & 0xFF;
        float mixed = Mth.lerp(fraction, from, to) * brightness;
        return Mth.clamp((int) mixed, 0, 255);
    }

    /** Red channel of {@link #colourAt}, 0 to 1, in the form the fog events want. */
    public float redAt(double depth)
    {
        return (colourAt(depth) >> 16 & 0xFF) / 255.0F;
    }

    public float greenAt(double depth)
    {
        return (colourAt(depth) >> 8 & 0xFF) / 255.0F;
    }

    public float blueAt(double depth)
    {
        return (colourAt(depth) & 0xFF) / 255.0F;
    }
}
