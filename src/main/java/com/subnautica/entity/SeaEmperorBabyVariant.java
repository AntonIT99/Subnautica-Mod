package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' Sea Emperor Leviathan babies.
 *
 * <p>
 * Every row is a donor's own model with its own skin and its own animations, named in
 * {@code scripts/import-donor-model.py}. The scale is worked out from the donor's geometry with
 * every bone turned, as {@code docs/porting-creatures.md} sets out, and has not been looked at in
 * a client yet: stand each variant beside a marker of the species' length before believing it.
 */
public enum SeaEmperorBabyVariant implements FaunaVariant, Striking
{
    /** Subnautica Ember's: the grown animal's own model, smaller, which is how that mod draws its baby and its juvenile. */
    EMBER("sea_emperor_leviathan_ember", "animation.sea_emperor_leviathan_ember.swim", null, "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x675544, 0x78C8C8),
        new Body(1.275F, 4.0F, 2.38F)),

    /** {@code subnautica_flow}: 38 bones, and animations for swimming and for giving its enzyme. */
    FLOW("sea_emperor_baby_flow", "animation.BabySeaEmperor.swim", null, "subnautica_flow", "Academic Free License v3.0", new Egg(0x3C352F, 0x6898A8), new Body(1.221F, 4.0F, 1.9F));

    private final String model;
    private final RawAnimation swim;
    private final RawAnimation strike;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    SeaEmperorBabyVariant(String model, String swim, @Nullable String strike, String donor, String licence, Egg egg, Body body)
    {
        this.model = model;
        this.swim = RawAnimation.begin().thenLoop(swim);
        this.strike = strike == null ? null : RawAnimation.begin().thenPlay(strike);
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

    /** The skin is named as the model is: no donor here draws one body with another's skin. */
    @Override
    public String texture()
    {
        return this.model;
    }

    @Override
    public RawAnimation swim()
    {
        return this.swim;
    }

    @Override
    @Nullable
    public RawAnimation strike()
    {
        return this.strike;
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
