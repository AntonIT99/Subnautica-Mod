package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import java.util.List;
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
 * Ember's is the one drawn in pieces. {@code se} builds the animal as a head entity with a row of
 * segment entities following it, and its variant here keeps that: the head's model at the front of
 * the body and the segment's model behind it at the donor's own distances, set out by a
 * {@link Trail}. The pieces are not joined into one model, which is what kept Ember's crabsnake out.
 */
public enum GhostLeviathanVariant implements FaunaVariant, Striking, Segmented
{
    /**
     * Subnautica Ember, recovered from Java, as that mod draws it: a head of 60 bones and fourteen tail
     * segments of 13 behind it, in seven skins from the neck to the tip. Ember draws it translucent
     * and glowing; here it is drawn solid, like every other creature.
     */
    EMBER("ghost_leviathan_ember", new Moves("animation.ghost_leviathan_ember.standart", null, "animation.ghost_leviathan_ember.aggrod", null),
        new Origin("se (Subnautica Ember)", "All Rights Reserved", new Egg(0x6E84A2, 0xA8E8E8)), new Body(4.745F, 4.0F, 4.0F),
        new Trail("ghost_leviathan_ember_segment", 6.41F, 12.52F, List.of(1, 1, 1, 2, 2, 2, 3, 4, 4, 5, 5, 6, 6, 7))),

    /** {@code subnautica_flow}: 18 bones and a glow map, drawn small and scaled furthest of any variant here. */
    FLOW("ghost_leviathan_flow", "animation.GhostLeviathan.swim", "animation.GhostLeviathan.attack", "subnautica_flow", "Academic Free License v3.0", new Egg(0x43B7B2, 0x48F8F8),
        new Body(7.862F, 4.0F, 4.0F)),

    /** zoli2D's: 13 bones on a 1024px skin. It ships a juvenile's model too, which is this one smaller. */
    ZOLI("ghost_leviathan_zoli", "swim", "attack", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x314318, 0xF8F828), new Body(3.297F, 4.0F, 4.0F));

    private final String model;
    private final RawAnimation swim;
    private final RawAnimation strike;
    private final RawAnimation roused;
    private final RawAnimation roar;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;
    private final Trail trail;

    GhostLeviathanVariant(String model, String swim, @Nullable String strike, String donor, String licence, Egg egg, Body body)
    {
        this(model, new Moves(swim, strike, null, null), new Origin(donor, licence, egg), body, null);
    }

    GhostLeviathanVariant(String model, Moves moves, Origin origin, Body body, @Nullable Trail trail)
    {
        this.model = model;
        this.swim = RawAnimation.begin().thenLoop(moves.swim());
        this.strike = moves.strike() == null ? null : RawAnimation.begin().thenPlay(moves.strike());
        this.roused = moves.roused() == null ? null : RawAnimation.begin().thenLoop(moves.roused());
        this.roar = moves.roar() == null ? null : RawAnimation.begin().thenPlay(moves.roar());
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
    public RawAnimation roar()
    {
        return this.roar;
    }

    /** Ember draws its Ghost seen through and glowing, and only Ember's. */
    @Override
    public Finish finish()
    {
        return this == EMBER ? Finish.GHOSTLY : Finish.SOLID;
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
            case FLOW -> 49.4F;
            case ZOLI -> 40.7F;
            default -> 0.0F;
        };
    }
}
