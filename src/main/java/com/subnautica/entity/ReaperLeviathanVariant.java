package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import java.util.List;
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
 * Ember's is the one drawn in pieces. {@code se} builds the animal as a head entity with a row of
 * segment entities following it, and its variant here keeps that: the head's model at the front of
 * the body and the segment's model behind it at the donor's own distances, set out by a
 * {@link Trail}. The pieces are not joined into one model, which is what kept Ember's crabsnake out.
 */
public enum ReaperLeviathanVariant implements FaunaVariant, Striking, Segmented
{
    /**
     * Subnautica Ember, recovered from Java, as that mod draws it: a head of 25 bones and six segments
     * of 26 behind it, 5.1 blocks apart at its own scale, each with its own skin.
     */
    EMBER("reaper_leviathan_ember", new Moves("animation.reaper_leviathan_ember.idle", "animation.reaper_leviathan_ember.grapattack", null, "animation.reaper_leviathan_ember.roar"),
        new Origin("se (Subnautica Ember)", "All Rights Reserved", new Egg(0x715048, 0x88B8A8)), new Body(2.943F, 4.0F, 4.0F),
        new Trail("reaper_leviathan_ember_segment", 5.00F, 12.32F, List.of(1, 2, 3, 4, 5, 6))),

    /** {@code subnautica_flow}: 31 bones on a 1024px skin, with an attack and a grab. Its length is read along the body, because the file also holds parts far out to either side. */
    FLOW("reaper_leviathan_flow", "animation.Reaper.swim", "animation.Reaper.attack", "subnautica_flow", "Academic Free License v3.0", new Egg(0x787676, 0xB8D8D8), new Body(0.973F, 4.0F, 4.0F)),

    /** zoli2D's: 13 bones, the plainest rig, with its own attack. */
    ZOLI("reaper_leviathan_zoli", "swim", "attack", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0xCADAD5, 0xC8F8F8), new Body(1.887F, 4.0F, 4.0F)),

    /** The 4546B resource pack's: a body and a head as item models on an invisible host, as that map drew it. */
    PACK_4546B("reaper_leviathan_4546b", Pack4546B.NO_ANIMATION, null, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x6E7A78, 0xE8E8E0), new Body(0.84F, 4.0F, 4.0F));

    private final String model;
    private final RawAnimation swim;
    private final RawAnimation strike;
    private final RawAnimation roused;
    private final RawAnimation roar;
    private final RawAnimation hold;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;
    private final Trail trail;

    ReaperLeviathanVariant(String model, String swim, @Nullable String strike, String donor, String licence, Egg egg, Body body)
    {
        this(model, new Moves(swim, strike, null, null), new Origin(donor, licence, egg), body, null);
    }

    ReaperLeviathanVariant(String model, Moves moves, Origin origin, Body body, @Nullable Trail trail)
    {
        this.model = model;
        this.swim = RawAnimation.begin().thenLoop(moves.swim());
        this.strike = moves.strike() == null ? null : RawAnimation.begin().thenPlay(moves.strike());
        this.roused = moves.roused() == null ? null : RawAnimation.begin().thenLoop(moves.roused());
        this.roar = moves.roar() == null ? null : RawAnimation.begin().thenPlay(moves.roar());
        // Ember loops its attack for as long as its Reaper holds prey; the others' attacks serve the same way.
        this.hold = moves.strike() == null ? null : RawAnimation.begin().thenLoop(moves.strike());
        this.donor = origin.donor();
        this.licence = origin.licence();
        this.egg = origin.egg();
        this.body = body;
        this.trail = trail;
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
    @Nullable
    public RawAnimation roused()
    {
        return this.roused;
    }

    @Override
    @Nullable
    public RawAnimation hold()
    {
        return this.hold;
    }

    @Override
    @Nullable
    public RawAnimation roar()
    {
        return this.roar;
    }

    @Override
    @Nullable
    public Trail trail()
    {
        return this.trail;
    }

    /**
     * The donor's animations by the occasion each is for, any of which but the swim it may lack:
     * the strike played once at a bite, the loop that replaces the swim while it hunts, the roar.
     */
    private record Moves(String swim, @Nullable String strike, @Nullable String roused, @Nullable String roar)
    {}

    /** Where a variant came from: one value, so that a row with a trail still names no more than a constructor may. */
    private record Origin(String donor, String licence, Egg egg)
    {}

    @Override
    public String key()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * How far forward each model is set, in blocks: its donor drew it from the shoulders back, and
     * the body it is drawn on is centred. Measured from above in a client, nose and tail.
     */
    @Override
    public float renderOffsetForward()
    {
        return switch (this)
        {
            case FLOW -> 19.2F;
            case ZOLI -> 18.4F;
            default -> 0.0F;
        };
    }
}
