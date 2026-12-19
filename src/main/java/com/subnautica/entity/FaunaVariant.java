package com.subnautica.entity;

import java.util.List;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * One donor's version of a creature: a body, a skin and the animation that drives them.
 *
 * <p>
 * Several donors modelled the same animals, and which of their models is best is decided by
 * looking at them side by side in the water rather than by reading bone counts. Every species
 * with multiple models has an enum of these, one spawn egg per constant, and a server setting
 * listing the variants eligible for natural spawning.
 *
 * <p>
 * Model and texture are named separately because they do not always come from the same donor:
 * Below Zero's arctic peeper is its ordinary peeper's model with another skin on it. They are
 * never mixed across donors, though - a texture is drawn against one model's UV layout and is
 * nonsense on any other.
 */
public interface FaunaVariant
{
    /** What {@link #donor()} answers for Subnautica Ember, whose glow maps are blended rather than added. */
    String EMBER_DONOR = "se (Subnautica Ember)";

    /** The geometry and animation files, under {@code geo/entity} and {@code animations/entity}. */
    String model();

    /** The texture, under {@code textures/entity}. The glow map is found from this name too. */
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

    /**
     * How wide a box the creature fills, in blocks, at its ordinary size.
     *
     * <p>
     * Taken from the drawn animal rather than guessed: the length it is scaled to, capped, since
     * past about four blocks a box stops describing a creature and starts covering open water.
     * Nothing in Minecraft can give a twenty-five metre snake a box that follows its body, which
     * is exactly why {@code se} ships its crabsnake as two entities.
     */
    default float hitboxWidth()
    {
        return 1.0F;
    }

    /** How tall a box it fills, in blocks, at its ordinary size: the drawn height or girth. */
    default float hitboxHeight()
    {
        return 1.0F;
    }

    /**
     * How far forward of the animal's middle the model is set, in blocks at its ordinary size. A
     * small creature's model is as good as centred and wants none; a leviathan's donor drew it
     * from the head or the shoulders back, which on a body a hundred blocks long leaves the model
     * half a body behind the boxes a diver hits.
     */
    default float renderOffsetForward()
    {
        return 0.0F;
    }

    /**
     * How the donor's renderer finishes the model: solid, as nearly all are, or as something else.
     */
    default Finish finish()
    {
        return Finish.SOLID;
    }

    /**
     * The textures drawn over the skin at full brightness, under {@code textures/entity}, in order.
     *
     * <p>
     * By default the one glow map the importer names after the skin. Most skins have none, and a
     * name without a file is passed over, so a variant only says something here when its donor lit
     * it in some other way.
     *
     * @param age
     *            the creature's age in ticks, for a glow that changes
     */
    default List<String> glow(int age)
    {
        return List.of(texture() + "_glowmask");
    }

    /**
     * Whether the glow is added to what is beneath it, its alpha ignored, rather than laid over it
     * by its alpha.
     *
     * <p>
     * A glow map is painted against the game its donor ran on. Vanilla's pass for glowing eyes
     * added colour whole until 1.21.2 and has blended by alpha since (MC-235953), so flow's maps,
     * at a tenth alpha, are meant at full strength, and Ember's, for 1.21.8, are not.
     */
    default boolean glowAdds()
    {
        return !EMBER_DONOR.equals(donor());
    }

    /** The ways a donor's renderer draws a model. */
    enum Finish
    {
        /** Lit by the world and opaque, with cut-out holes where the skin is clear. */
        SOLID,

        /**
         * Seen through, and lit from within: the skin drawn translucent, and then again at full
         * brightness added on top. It is how Ember draws its Ghost, head and tail alike, with the
         * one skin serving as its own glow.
         */
        GHOSTLY
    }

    /**
     * What a variant is as a body: how far its model is scaled, the box that follows from it, and
     * how far the model has to be moved to sit in that box.
     *
     * <p>
     * One parameter rather than four, so a constructor that already names a model, a texture, an
     * animation, a donor, a licence and an egg stays inside what a constructor may ask for.
     *
     * <p>
     * The lift is what a donor's own origin costs. Most models are drawn from the floor of the
     * box up and need none; zoli2D's biter is drawn starting most of a block above its own feet,
     * so it swims clear of anything a diver could hit until it is moved down.
     */
    record Body(float scale, float width, float height, float lift)
    {
        Body(float scale, float width, float height)
        {
            this(scale, width, height, 0.0F);
        }
    }
}
