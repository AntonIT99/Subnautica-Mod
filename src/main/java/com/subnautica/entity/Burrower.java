package com.subnautica.entity;

/**
 * A creature that hides in the seabed.
 *
 * <p>
 * Its own interface rather than a method on {@link Fauna}, because the renderer has to ask the
 * question without knowing which creature it is holding, and because the sand shark will not be
 * the last: the roadmap's lava lizard and sand-dwelling leviathans do the same thing.
 */
public interface Burrower
{
    /** Whether it is in the seabed at this moment, which decides how it is drawn. */
    boolean isBuried();
}
