package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' stalkers, kept side by side until one is chosen.
 *
 * <p>
 * Four of them. {@code mcnautica}'s is byte-identical to {@code lostriver}'s, model and texture
 * both, so only one of the pair is here - the same duplication those two donors had for the
 * peeper. The snow stalker and the juveniles that several donors also drew are a different
 * creature and a different life stage, not versions of this one.
 *
 * <p>
 * The donors disagree about size more than about anything else: drawn as they come, these range
 * from six to ten blocks long, where Subnautica's stalker is about four metres.
 * {@code mcnautica} is the only one that scales its own, to 0.6, which lands at about four
 * blocks. Every variant here is scaled to that same length, so a comparison is between models
 * rather than between sizes.
 */
public enum StalkerVariant implements FaunaVariant
{
    /** Subnautica Ember, recovered: 116 bones, the most detailed, with an attack animation. */
    EMBER("stalker_ember", "stalker_ember", "animation.stalker_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x728C9C, 0xCBE1E1), new Body(0.426F, 4.0F, 1.88F)),

    /** {@code subnautica_flow}: 18 bones over the same body Ember re-rigged, and a 512px skin. */
    FLOW("stalker_flow", "stalker_flow", "animation.Stalker.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x688186, 0xBBCA9C), new Body(0.418F, 4.0F, 1.53F)),

    /** {@code lostriver}: five bones, the plainest, and shared with {@code mcnautica}. */
    LOSTRIVER("stalker_lostriver", "stalker_lostriver", "misc.idle", "lostriver (also in mcnautica)", "MIT", new Egg(0x54B494, 0x85DCBC), new Body(0.619F, 4.0F, 0.97F)),

    /** zoli2D's: nine bones, with its own attack animation. */
    ZOLI("stalker_zoli", "stalker_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x497A96, 0xFFFFFF), new Body(0.533F, 4.0F, 0.95F)),

    /**
     * Minenautica, recovered: 51 bones, and the only one modelled a block above its own origin.
     * Its donor pushes it back down with a translate beside the scale, so this does too.
     */
    MINENAUTICA("stalker_minenautica", "stalker_minenautica", "animation.stalker_minenautica.swim", "Minenautica", "unrecorded", new Egg(0x7E737E, 0xBCB8AE), new Body(0.769F, 4.0F, 1.59F)) {
        @Override
        public float renderOffsetY()
        {
            return -0.95F;
        }
    };

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    StalkerVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
    {
        this.model = model;
        this.texture = texture;
        this.swim = RawAnimation.begin().thenLoop(animation);
        this.donor = donor;
        this.licence = licence;
        this.egg = egg;
        this.body = body;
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
    public float renderScale()
    {
        return this.body.scale();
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

    @Override
    public String key()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
