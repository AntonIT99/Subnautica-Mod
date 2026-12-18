package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

/**
 * A variant whose donor may have drawn it as a head with segments behind.
 *
 * <p>
 * Most variants are one model and answer with nothing. One that answers with a {@link Trail} has
 * its own model for a head, drawn at the front of the body, and the trail's segment model drawn
 * behind it as many times as the trail says.
 */
public interface Segmented
{
    /** The segments this variant trails, or null where its model is the whole animal. */
    @Nullable
    Trail trail();
}
