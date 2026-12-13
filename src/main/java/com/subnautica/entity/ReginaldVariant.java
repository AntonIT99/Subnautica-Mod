package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' reginald, the quick fish of the reef.
 */
public enum ReginaldVariant implements FaunaVariant
{
    /** {@code se}: 21 bones, recovered from Java, with a glow map. */
    EMBER("reginald_ember", "reginald_ember", "animation.reginald_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x6B8D84, 0xFBD3FC), new Body(0.338F, 0.6F, 0.48F)),

    /** {@code subnautica_flow}: 5 bones, with a glow map. */
    FLOW("reginald_flow", "reginald_flow", "animation.Reginald.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x748C8A, 0xD9E1DE), new Body(0.387F, 0.6F, 0.4F)),

    /** {@code mcnautica}, recovered from Java. */
    MCNAUTICA("reginald_mcnautica", "reginald_mcnautica", "animation.reginald_mcnautica.move", "mcnautica", "MIT", new Egg(0x7B9A83, 0xE8E8E0), new Body(0.8F, 0.6F, 0.7F)),

    /** Minenautica's, on a sixteen-pixel skin, whose computed swim is sampled into keyframes. */
    MINENAUTICA("reginald_minenautica", "reginald_minenautica", "animation.reginald_minenautica.swim", "Minenautica", "unrecorded", new Egg(0x617B68, 0xF0F0F0), new Body(1.371F, 0.6F, 0.86F)),

    /** zoli2D's, recovered from Java: one bone, which only ever turned its head. */
    ZOLI("reginald_zoli", "reginald_zoli", "animation.reginald_zoli.swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x85668C, 0xF8DD72), new Body(1.067F, 0.6F, 0.87F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    ReginaldVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
