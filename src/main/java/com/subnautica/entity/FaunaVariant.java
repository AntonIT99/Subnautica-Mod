package com.subnautica.entity;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * One donor's version of a creature: a body, a skin and the animation that drives them.
 *
 * <p>
 * Several donors modelled the same animals, and which of their models is best is decided by
 * looking at them side by side in the water rather than by reading bone counts. Every species
 * that is still being chosen has an enum of these, one spawn egg per constant, and a server
 * setting naming the one that natural spawning uses. When a species' choice is made, its enum
 * collapses to a single constant and the losing assets go.
 *
 * <p>
 * Model and texture are named separately because they do not always come from the same donor:
 * Below Zero's arctic peeper is its ordinary peeper's model with another skin on it. They are
 * never mixed across donors, though - a texture is drawn against one model's UV layout and is
 * nonsense on any other.
 */
public interface FaunaVariant
{
    /** The geometry and animation files, under {@code geo/entity} and {@code animations/entity}. */
    String model();

    /** The texture, under {@code textures/entity}. GeckoLib finds a glow map from this name too. */
    String texture();

    /** What this variant plays while it swims; donors name their animations as they please. */
    RawAnimation swim();

    /** The mod this came out of, named in the spawn egg's tooltip so a comparison is attributable. */
    String donor();

    /** Carried for the day any of this is published; it decides nothing while the project is private. */
    String licence();

    /** Measured from the texture's own mean, so the eggs sort the way the creatures do. */
    int eggBackground();

    /** The texture's brightest repeated colour. */
    int eggHighlight();

    /** The name this variant answers to in the config file and in its spawn egg's id. */
    String key();

    /** Enum constants supply this; it is what travels in the entity's synced data and its NBT. */
    int ordinal();

    /**
     * How much the donor's model is shrunk or grown when drawn.
     *
     * <p>
     * A donor's scale is part of its model and is nowhere in the model file: it lives in the
     * renderer, as a {@code scale()} override or an old {@code GlStateManager.scale} call, and a
     * model taken without it is the wrong size. Beware the third argument of a renderer's
     * {@code super(...)} call, which is the shadow radius and is usually 0.5 as well.
     *
     * <p>
     * Where donors disagree wildly about a creature's size - the stalker is drawn anywhere from
     * six to ten blocks long - this is also where they are brought to one size, so that putting
     * them side by side compares the models rather than the scales.
     */
    default float renderScale()
    {
        return 1.0F;
    }

    /**
     * How far the donor's model is moved up or down when drawn, in blocks.
     *
     * <p>
     * The same kind of thing as the scale, and found in the same place. Minenautica's stalker is
     * modelled a block above its own origin and its renderer pushes it back down with a
     * {@code translate} beside the {@code scale}; taken without that, it swims a block above
     * where it is. Most donors need none of this, so the default is nothing.
     */
    default float renderOffsetY()
    {
        return 0.0F;
    }
}
