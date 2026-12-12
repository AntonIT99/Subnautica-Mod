package com.subnautica.equipment;

import net.minecraft.util.Mth;

/**
 * Which way a diver is facing, as a compass would put it.
 *
 * <p>
 * Pure arithmetic, kept out of the HUD layer for the same reason the oxygen rules are kept out of
 * the oxygen bar: this is the part that can be wrong in a way a screenshot does not show, and the
 * part that can be tested without a client. A compass that labels east as west is a bug in two
 * lines, not in the drawing.
 */
public final class Heading
{
    /** Degrees between lettered points, and the letters themselves, clockwise from north. */
    public static final int POINT_DEGREES = 45;

    private static final String[] POINTS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private Heading()
    {}

    /**
     * The bearing a Minecraft yaw points at: 0 at north, rising clockwise through east.
     *
     * <p>
     * Minecraft's yaw is zero facing <em>south</em> and rises towards west, which is a compass
     * turned halfway round. Adding 180 is the whole conversion; wrapping afterwards is so the
     * number under the tape reads 0 to 359 rather than -180 to 180.
     */
    public static float fromYaw(float yaw)
    {
        return (Mth.wrapDegrees(yaw + 180.0F) + 360.0F) % 360.0F;
    }

    /**
     * The letters for a bearing that lands on a point, such as "NE" for 45.
     *
     * <p>
     * Takes any multiple of {@link #POINT_DEGREES}, positive or negative, because the tape walks
     * outwards from wherever the diver is looking and does not stop at zero.
     */
    public static String pointAt(int degrees)
    {
        return POINTS[Math.floorMod(degrees / POINT_DEGREES, POINTS.length)];
    }

    /** Whether a bearing is one of the eight lettered points rather than a plain tick. */
    public static boolean isPoint(int degrees)
    {
        return Math.floorMod(degrees, POINT_DEGREES) == 0;
    }
}
