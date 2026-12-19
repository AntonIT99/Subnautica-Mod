package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' grown Sea Emperor Leviathans, each brought to 180 metres.
 *
 * <p>
 * Every row is a donor's own model with its own skin and its own animations, named in
 * {@code scripts/import-donor-model.py}. The scale is worked out from the donor's geometry with
 * every bone turned, as {@code docs/porting-creatures.md} sets out, and has not been looked at in
 * a client yet: stand each variant beside a marker of the species' length before believing it.
 */
public enum SeaEmperorLeviathanVariant implements FaunaVariant, Striking
{
    /** Subnautica Ember, recovered from Java: 131 bones and a glow map, drawn four blocks long and scaled further than anything else in the mod. */
    EMBER("sea_emperor_leviathan_ember", "animation.sea_emperor_leviathan_ember.swim", null, "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x675544, 0x78C8C8), new Body(35.8F, 4.0F, 4.0F)),

    /** The 4546B resource pack's: a body and a head as item models on an invisible host. */
    PACK_4546B("sea_emperor_leviathan_4546b", Pack4546B.NO_ANIMATION, null, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x4E5A46, 0xE8F0C8), new Body(0.70F, 4.0F, 4.0F));

    private final String model;
    private final RawAnimation swim;
    private final RawAnimation strike;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    SeaEmperorLeviathanVariant(String model, String swim, @Nullable String strike, String donor, String licence, Egg egg, Body body)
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

    /**
     * How far forward each model is set, in blocks: its donor drew it from the shoulders back, and
     * the body it is drawn on is centred. Measured from above in a client, nose and tail.
     */
    @Override
    public float renderOffsetForward()
    {
        return switch (this)
        {
            case EMBER -> 21.3F;
            case PACK_4546B -> -14.4F;
            default -> 0.0F;
        };
    }
}
