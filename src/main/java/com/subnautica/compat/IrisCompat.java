package com.subnautica.compat;

import net.irisshaders.iris.api.v0.IrisApi;

/**
 * The only class that touches Iris. Enter it after {@link OptionalMods#isLoaded} has said Iris is
 * there, never before: the class loader resolves {@link IrisApi} when this class is first used,
 * and a missing Iris would turn that into {@link NoClassDefFoundError} on whatever path asked.
 *
 * <p>
 * What this is for: a shader pack takes over the rendering pipeline, underwater fog included, so
 * what our fog events do can be partly or wholly overridden by the pack. Knowing whether a pack is
 * in use is worth logging with every rendering report, which is all this class does.
 *
 * <p>
 * <b>It holds no pack-specific policy, and it is not going to.</b> P2's visual pass asked whether
 * one was needed and answered a different question than expected. Switching our water off and
 * differencing the two frames — the measurement {@code scripts/render-check.py} now makes on every
 * run — says how much of our water reaches the picture, as a mean pixel difference out of 255:
 *
 * <pre>
 * no pack at all          58      our colour is the water
 * Sildur's Vibrant High   47      carries it, desaturated
 * Complementary Unbound    2      its own water, which merely resembles ours
 * SEUS PTGI HRR            1      its own water
 * SEUS PTGI GFME           2      its own water
 * </pre>
 *
 * So it is not one old pack ignoring us: three of the four tried do, and the one that looked most
 * like ours by eye — Complementary — turned out to be the clearest case of a pack's own water that
 * happens to be a similar teal. Reading a frame by eye got this backwards once already, and
 * reading the pack's source got it backwards a second time: Complementary does take our colour in,
 * through {@code pow(fogColor, vec3(0.33, 0.21, 0.26))}, and those exponents flatten any input so
 * far towards white that ours stops mattering. Only the differenced frames settled it.
 *
 * <p>
 * There is nothing to be done about that from here, which is the other half of the decision. The
 * only channel from a mod to a pack is the vanilla fog uniforms, and
 * {@link com.subnautica.client.render.UnderwaterRendering} already writes them; a pack reads them
 * or does not. The Iris jar ships one API, v0, and all of it is {@link IrisApi} and
 * {@link net.irisshaders.iris.api.v0.IrisApiConfig} below: whether a pack is in use, which
 * revision, the sun path, a text vertex sink, and switching shaders off. Nothing sets a uniform,
 * names the loaded pack, or reaches into its water. The one policy the API makes possible is
 * turning the player's shader pack off when they swim under, which is a worse thing than the thing
 * it would fix.
 *
 * <p>
 * A pack owning its own water is therefore the expected outcome rather than a defect, and our
 * numbers still reach the renderer unchanged underneath it — the depth ladder is identical on every
 * stack. If this is ever revisited, revisit it with the frame difference, not with a screenshot.
 */
public final class IrisCompat
{
    private IrisCompat()
    {}

    /** True when Iris has a shader pack loaded and is rendering with it. */
    public static boolean isShaderPackInUse()
    {
        return IrisApi.getInstance().isShaderPackInUse();
    }

    /** The API revision Iris reports, for a log line that makes a bug report unambiguous. */
    public static int apiRevision()
    {
        return IrisApi.getInstance().getMinorApiRevision();
    }
}
