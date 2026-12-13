package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' mesmers.
 *
 * <p>
 * Ember's model has exactly the dimensions of {@code subnautica_flow}'s again, re-rigged from 21
 * bones to 79. That is the third species where this donor has taken another's body and segmented
 * it further, after the stalker and the ampeel.
 *
 * <p>
 * Mcnautica's is the odd one: nine bones, four of which are wings carrying no cubes at all,
 * turned to -45, -135, -225 and -315 degrees so the wings they parent fan out around the body.
 * Measured flat it looks seventeen by two; turned, it spans twenty-two across. A scale read off
 * the flat figure made it a third of the size of the other donors' in the water.
 */
public enum MesmerVariant implements FaunaVariant
{
    /** Subnautica Ember, recovered: 79 bones, and the only donor with a lure animation. */
    EMBER("mesmer_ember", "mesmer_ember", "animation.mesmer_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x6E83BA, 0xAAEFE1), new Body(0.715F, 1.5F, 0.7F)),

    /** {@code subnautica_flow}: 21 bones, a 256px skin, and its own aggro animation. */
    FLOW("mesmer_flow", "mesmer_flow", "animation.Mesmer.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x6D8AA4, 0xC6E1B6), new Body(0.7F, 1.5F, 0.58F)),

    /** zoli2D's: 13 bones, the smallest as drawn, with idle, swim and a call. */
    ZOLI("mesmer_zoli", "mesmer_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x7697D7, 0xC7FFF8), new Body(1.714F, 1.5F, 1.18F)),

    /** {@code mcnautica}, recovered: a body and four radial wings. */
    MCNAUTICA("mesmer_mcnautica", "mesmer_mcnautica", "animation.mesmer_mcnautica.move", "mcnautica", "MIT", new Egg(0xA1C3C7, 0xE4F4EA), new Body(1.095F, 1.5F, 0.2F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Last, because the variant travels as its ordinal.
     */
    PACK_4546B("mesmer_4546b", "mesmer_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x51566E, 0xFBF0F9), new Body(1.0F, 1.5F, 1.61F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    MesmerVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
