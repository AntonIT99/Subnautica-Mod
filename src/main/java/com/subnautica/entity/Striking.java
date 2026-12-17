package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * A variant of a creature whose donor drew it striking as well as swimming.
 *
 * <p>
 * {@link FaunaVariant} names one animation because a fish only swims. A leviathan's bite is most of
 * what a diver remembers of it, and the donors drew one, so a variant that has it says so here and
 * {@link Leviathan} plays it for the moment of a strike.
 */
public interface Striking
{
    /** What this variant plays as it strikes, or null where the donor drew no attack. */
    @Nullable
    RawAnimation strike();
}
