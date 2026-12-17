package com.subnautica.world.crater;

/**
 * A column of rock with water in it: part of an arch, a ledge or a grotto, as the game has it.
 *
 * <p>
 * The rest of the Crater is one height a column, which keeps its plains smooth and cannot turn back
 * under itself. These few columns carry the game's real shape instead, and fade into the smooth
 * seabed over the ones round them.
 */
final class Overhang
{
    private final double weight;
    /**
     * In metres from the sea and from the top down: where rock begins, where it ends in water, where
     * it begins again. The last rock goes on down, so there is an odd number of them.
     */
    private final int[] ends;

    Overhang(double weight, int[] ends)
    {
        this.weight = weight;
        this.ends = ends;
    }

    /** How much this shape counts against the seabed's height, from 0 to 1. */
    double weight()
    {
        return weight;
    }

    /** How far inside the rock a depth lies, in blocks: negative in the water. */
    double inside(double depth)
    {
        double nearest = Double.POSITIVE_INFINITY;
        boolean rock = false;
        for (int end : ends)
        {
            nearest = Math.min(nearest, Math.abs(depth - end));
            rock ^= depth < end;
        }
        return rock ? nearest : -nearest;
    }
}
