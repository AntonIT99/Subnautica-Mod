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
     * The first-pass look: a bright green-blue at the surface going to near-black at 320 blocks,
     * with visibility closing from 44 blocks to 9. Tighter than vanilla water on purpose — the
     * murk is the point — and still to be tuned once it has been looked at under real shader packs.
     */
    public static final WaterProfile DEFAULT = new WaterProfile(0x2E8FA8, 0x05121E, 320, 0.25F, 44.0F, 9.0F, 0.08F);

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
