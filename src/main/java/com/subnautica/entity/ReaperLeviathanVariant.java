package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' Reaper Leviathans, each brought to the game's 55 metres.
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
public enum ReaperLeviathanVariant implements FaunaVariant, Striking
{
    /** {@code subnautica_flow}: 31 bones on a 1024px skin, with an attack and a grab. Its length is read along the body, because the file also holds parts far out to either side. */
    FLOW("reaper_leviathan_flow", "animation.Reaper.swim", "animation.Reaper.attack", "subnautica_flow", "Academic Free License v3.0", new Egg(0x787676, 0xB8D8D8), new Body(1.279F, 4.0F, 4.0F)),

    /** zoli2D's: 13 bones, the plainest rig, with its own attack. */
    ZOLI("reaper_leviathan_zoli", "swim", "attack", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0xCADAD5, 0xC8F8F8), new Body(1.887F, 4.0F, 4.0F)),

    /** The 4546B resource pack's: a body and a head as item models on an invisible host, as that map drew it. */
    PACK_4546B("reaper_leviathan_4546b", Pack4546B.NO_ANIMATION, null, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x6E7A78, 0xE8E8E0), new Body(1.0F, 4.0F, 4.0F));

    private final String model;
    private final RawAnimation swim;
    private final RawAnimation strike;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    ReaperLeviathanVariant(String model, String swim, @Nullable String strike, String donor, String licence, Egg egg, Body body)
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
