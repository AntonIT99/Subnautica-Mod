package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' holefish, the largest of the small fish at eighty centimetres.
 */
public enum HolefishVariant implements FaunaVariant
{
    /** {@code se}: 9 bones, recovered from Java. */
    EMBER("holefish_ember", "holefish_ember", "animation.holefish_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x494251, 0xA4DEDC), new Body(0.652F, 0.8F, 0.49F)),

    /** {@code subnautica_flow}: 3 bones, a body and two tail joints. */
    FLOW("holefish_flow", "holefish_flow", "animation.Holefish.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x544B5D, 0xFFF899), new Body(0.769F, 0.8F, 0.72F)),

    /** {@code mcnautica}, recovered from Java. */
    MCNAUTICA("holefish_mcnautica", "holefish_mcnautica", "animation.holefish_mcnautica.move", "mcnautica", "MIT", new Egg(0x957984, 0xE8E8F0), new Body(0.853F, 0.8F, 0.43F)),

    /** Minenautica's, whose computed swim is sampled into keyframes. */
    MINENAUTICA("holefish_minenautica", "holefish_minenautica", "animation.holefish_minenautica.swim", "Minenautica", "unrecorded", new Egg(0x8D727F, 0xF2FF28), new Body(1.28F, 0.8F, 0.8F)),

    /** Below Zero's: 13 bones and a computed swim, sampled into keyframes. */
    BELOWZERO("holefish_belowzero", "holefish_belowzero", "animation.holefish_belowzero.swim", "Below Zero", "unrecorded", new Egg(0x493631, 0x91B11E), new Body(0.658F, 0.8F, 0.78F)),

    /** zoli2D's, recovered from Java: one bone, which only ever turned its head. */
    ZOLI("holefish_zoli", "holefish_zoli", "animation.holefish_zoli.swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x7F6762, 0xF8DD72), new Body(1.067F, 0.8F, 0.53F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Last, because the variant travels as its ordinal.
     */
    PACK_4546B("holefish_4546b", "holefish_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x5C3F51, 0x7D37AB), new Body(1.0F, 0.8F, 0.77F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    HolefishVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
