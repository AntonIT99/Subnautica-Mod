package com.subnautica.entity;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * A variant that can be drawn buried as well as swimming.
 *
 * <p>
 * Separate from {@link Burrower}, which the entity implements: this is the donor's drawing of the
 * pose, and that is the creature's state. Kept off {@link FaunaVariant} so the six variant enums
 * that have nothing to bury are not made to answer a question about sand.
 */
public interface Burrowing
{
    /** What this variant plays while it sits in the seabed. */
    RawAnimation buried();
}
