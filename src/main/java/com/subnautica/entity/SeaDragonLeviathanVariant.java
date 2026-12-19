package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' Sea Dragon Leviathans, each brought to the game's 112 metres.
 *
 * <p>
 * Every row is a donor's own model with its own skin and its own animations, named in
 * {@code scripts/import-donor-model.py}. The scale is worked out from the donor's geometry with
 * every bone turned, as {@code docs/porting-creatures.md} sets out, and has not been looked at in
 * a client yet: stand each variant beside a marker of the species' length before believing it.
 */
public enum SeaDragonLeviathanVariant implements FaunaVariant, Striking
{
    /** Subnautica Ember, recovered from Java: 182 bones, a glow map, and animations for swimming, roaring and spitting. It has none for a bite. */
    EMBER("sea_dragon_leviathan_ember", "animation.sea_dragon_leviathan_ember.swim", null, "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x4D5839, 0x787858), new Body(7.175F, 4.0F, 4.0F)),

    /** {@code subnautica_flow}: 43 bones and a glow map. */
    FLOW("sea_dragon_leviathan_flow", "animation.SeaDragon.swim", "animation.SeaDragon.attack", "subnautica_flow", "Academic Free License v3.0", new Egg(0x465539, 0x686848),
        new Body(8.120F, 4.0F, 4.0F)),

    /** zoli2D's newer model: 20 bones on a 1024px skin, drawn sixty-six blocks long as it comes. */
    ZOLI("sea_dragon_leviathan_zoli", "swim", "attack", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x3F5434, 0xF8F8F8), new Body(1.487F, 4.0F, 4.0F)),

    /** The 4546B resource pack's: a body and a head as item models on an invisible host. */
    PACK_4546B("sea_dragon_leviathan_4546b", Pack4546B.NO_ANIMATION, null, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x4A5A3C, 0xE8D8A0), new Body(0.753F, 4.0F, 4.0F));

    private final String model;
    private final RawAnimation swim;
    private final RawAnimation strike;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    SeaDragonLeviathanVariant(String model, String swim, @Nullable String strike, String donor, String licence, Egg egg, Body body)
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
            case EMBER -> 28.4F;
            case FLOW -> 25.4F;
            case ZOLI -> 32.3F;
            default -> 0.0F;
        };
    }
}
