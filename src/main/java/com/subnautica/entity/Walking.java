package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * A variant of a creature that walks, and so is sometimes still.
 *
 * <p>
 * A fish is never still, which is why {@link FaunaVariant} names one animation. A crawler stands,
 * and its walk played on the spot looks like a creature stuck against a wall; so a walking variant
 * names what it plays at rest as well, and {@link FaunaVariant#swim()} is its walk.
 */
public interface Walking
{
    /**
     * What this variant plays while it stands, or null where the donor drew no rest pose, in
     * which case it stands in its model's own pose rather than in a walk it is not doing.
     */
    @Nullable
    RawAnimation idle();
}
