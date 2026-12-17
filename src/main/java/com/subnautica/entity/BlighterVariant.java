package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' blighters, which are their biters in another skin.
 *
 * <p>
 * Every donor that drew both drew one body for the two - {@code subnautica_flow}'s blighter loads
 * {@code geo/biter.geo.json}, {@code se}'s blighter renderer bakes {@code ModelBiter}, Below Zero
 * calls its class {@code ModelBiterBlighter} - so each variant here wears its own donor's biter
 * geometry and animation with that donor's blighter texture. That is a skin on the body it was
 * drawn for, which is allowed; a skin on another donor's body never is.
 */
public enum BlighterVariant implements FaunaVariant
{
    /** {@code subnautica_flow}'s blighter skin on its biter body. */
    FLOW("biter_flow", "blighter_flow", "animation.Biter.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x918356, 0xDFE4D5), new Body(1.437F, 1.5F, 0.62F)),

    /** Subnautica Ember's: the {@code blighter2} texture its renderer draws, not the unused one beside it. */
    EMBER("biter_ember", "blighter_ember", "animation.biter_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0xC4C19B, 0xF1F1F1), new Body(1.5F, 1.5F, 0.69F)),

    /** {@code mcnautica}'s, whose blighter model class is its biter's to the box. */
    MCNAUTICA("biter_mcnautica", "blighter_mcnautica", "animation.biter_mcnautica.move", "mcnautica", "MIT", new Egg(0xBFBE91, 0xFFFFFF), new Body(0.923F, 1.5F, 0.8F)),

    /** Below Zero's, on the body it names for both. */
    BELOWZERO("biter_belowzero", "blighter_belowzero", "animation.biter_belowzero.swim", "Below Zero", "unrecorded", new Egg(0xB8A644, 0xFFFFFF), new Body(1.19F, 1.5F, 0.98F)),

    /** zoli2D's, whose blighter renderer holds the same one-bone model as its biter's. */
    ZOLI("biter_zoli", "blighter_zoli", "animation.biter_zoli.swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0xB6C4A3, 0xFFFFFF), new Body(2.4F, 1.5F, 0.9F)),

    /**
     * The 4546B resource pack's, worn on a zombie's head like its biter. Its own item model, so
     * this one is not a reskin. Kept in place, because the variant travels as its ordinal.
     */
    PACK_4546B("blighter_4546b", "blighter_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x805525, 0xC79447), new Body(1.0F, 1.5F, 0.69F)),

    /** The Bedrock add-on {@code subnautica addon v4}: its biter, bone for bone, under the second skin. */
    ADDON("biter_addon", "blighter_addon", "animation.sa_biter.swim", "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0xC5A759, 0xFFFFFF), new Body(0.632F, 1.5F, 0.59F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;
    private final float lift;

    BlighterVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
    {
        this(model, texture, animation, donor, licence, egg, body, 0.0F);
    }

    BlighterVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body, float lift)
    {
        this.model = model;
        this.texture = texture;
        this.swim = RawAnimation.begin().thenLoop(animation);
        this.donor = donor;
        this.licence = licence;
        this.egg = egg;
        this.body = body;
        this.lift = lift;
    }

    @Override
    public String model()
    {
        return this.model;
    }

    @Override
    public String texture()
    {
        return this.texture;
    }

    @Override
    public RawAnimation swim()
    {
        return this.swim;
    }

    @Override
    public String donor()
    {
        return this.donor;
    }

    @Override
    public String licence()
    {
        return this.licence;
    }

    @Override
    public int eggBackground()
    {
        return this.egg.background();
    }

    @Override
    public int eggHighlight()
    {
        return this.egg.highlight();
    }

    @Override
    public String key()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public float renderScale()
    {
        return this.body.scale();
    }

    @Override
    public float renderOffsetY()
    {
        return this.lift;
    }

    @Override
    public float hitboxWidth()
    {
        return this.body.width();
    }

    @Override
    public float hitboxHeight()
    {
        return this.body.height();
    }

}
