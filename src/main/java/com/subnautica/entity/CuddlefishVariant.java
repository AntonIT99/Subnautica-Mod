package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' cuddlefish, the one creature here that comes to you.
 *
 * <p>
 * The only species in the mod measured down its vertical axis: it is drawn hanging, tentacles
 * down, so its eighty centimetres are its height and not its width. {@code docs/porting-creatures.md}
 * says why that is stated per species rather than guessed from the model.
 */
public enum CuddlefishVariant implements FaunaVariant
{
    /** {@code se}: 61 bones, and the only donor that animates it holding a cookie. */
    EMBER("cuddlefish_ember", "cuddlefish_ember", "animation.cuddlefish_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x50545D, 0xEBECF3), new Body(0.384F, 0.47F, 0.8F)),

    /** {@code subnautica_flow}: 18 bones, four tentacles, and a cuddle animation. */
    FLOW("cuddlefish_flow", "cuddlefish_flow", "animation.Cuddlefish.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x42464C, 0xC5C7D2), new Body(0.399F, 0.43F, 0.8F)),

    /** zoli2D's, 18 bones and three play animations. */
    ZOLI("cuddlefish_zoli", "cuddlefish_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x74777D, 0xFEFEFF), new Body(0.445F, 0.33F, 0.8F)),

    /** {@code mcnautica}, recovered from Java. */
    MCNAUTICA("cuddlefish_mcnautica", "cuddlefish_mcnautica", "animation.cuddlefish_mcnautica.move", "mcnautica", "MIT", new Egg(0x848488, 0xFFFFFF), new Body(0.621F, 0.6F, 0.8F)),

    /**
     * The Bedrock add-on {@code subnautica addon v4}: nineteen bones, and the one cuddlefish drawn
     * lying along its length with the tentacles trailing rather than hanging, so its eighty
     * centimetres are measured along the body and its box is long and low.
     */
    ADDON("cuddlefish_addon", "cuddlefish_addon", "animation.sa_cuddlefish.swim", "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0x404349, 0xD4D3D8), new Body(0.371F, 0.8F, 0.21F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    CuddlefishVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
