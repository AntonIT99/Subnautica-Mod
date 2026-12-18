package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' Ghost Leviathans, each brought to the game's 107 metres; a juvenile is the same model at 67.
 *
 * <p>
 * Every row is a donor's own model with its own skin and its own animations, named in
 * {@code scripts/import-donor-model.py}. The scale is worked out from the donor's geometry with
 * every bone turned, as {@code docs/porting-creatures.md} sets out, and has not been looked at in
 * a client yet: stand each variant beside a marker of the species' length before believing it.
 *
 * <p>
 * There is no Ember variant here, for the reason {@link CrabsnakeVariant} has none. {@code se}
 * splits the animal into a head entity and a row of separate segment entities that follow it, each
 * with its own model and skin. A head is not the animal, and joining the pieces into one model
 * would mean deciding where they meet, which the donor never did in one place.
 */
public enum GhostLeviathanVariant implements FaunaVariant, Striking
{
    /** {@code subnautica_flow}: 18 bones and a glow map, drawn small and scaled furthest of any variant here. */
    FLOW("ghost_leviathan_flow", "animation.GhostLeviathan.swim", "animation.GhostLeviathan.attack", "subnautica_flow", "Academic Free License v3.0", new Egg(0x43B7B2, 0x48F8F8),
        new Body(7.862F, 4.0F, 4.0F)),

    /** zoli2D's: 13 bones on a 1024px skin. It ships a juvenile's model too, which is this one smaller. */
    ZOLI("ghost_leviathan_zoli", "swim", "attack", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x314318, 0xF8F828), new Body(2.943F, 4.0F, 4.0F));

    private final String model;
    private final RawAnimation swim;
    private final RawAnimation strike;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    GhostLeviathanVariant(String model, String swim, @Nullable String strike, String donor, String licence, Egg egg, Body body)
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
