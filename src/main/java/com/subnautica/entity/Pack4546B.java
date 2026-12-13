package com.subnautica.entity;

/**
 * What every variant taken from the 4546B resource pack says about where it came from.
 *
 * <p>
 * One holder for thirteen enums, because an enum constant's arguments may not name a static
 * field of its own enum, and the same three strings in every one of them is what SonarLint is right
 * to complain about.
 */
public final class Pack4546B
{
    /** Named in the spawn egg's tooltip. */
    public static final String DONOR = "4546B Resource Pack";

    /** The pack states none; it decides nothing while the project is private. */
    public static final String LICENCE = "unrecorded";

    /**
     * Stands where a GeckoLib animation is named. A dressed variant is drawn from item models on a
     * humanoid's pose, so nothing ever looks this up.
     */
    public static final String NO_ANIMATION = "animation.dressed";

    private Pack4546B()
    {}
}
