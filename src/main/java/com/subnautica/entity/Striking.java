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

    /**
     * What it plays in place of its swim for as long as it is hunting something, or null. Ember's
     * Ghost has one: its head runs a second loop from the moment it has a target until it has none.
     */
    @Nullable
    default RawAnimation roused()
    {
        return null;
    }

    /** What it plays, over and over, for as long as it holds prey in its jaws, or null. */
    @Nullable
    default RawAnimation hold()
    {
        return null;
    }

    /** What it plays, once, when it roars, or null. Ember's Reaper has one, four seconds long. */
    @Nullable
    default RawAnimation roar()
    {
        return null;
    }
}
