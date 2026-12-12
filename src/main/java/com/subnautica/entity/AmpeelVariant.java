package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' ampeels, kept side by side until one is chosen.
 *
 * <p>
 * Four of them, and the same pattern as the stalker: {@code se}'s model has exactly the
 * dimensions of {@code subnautica_flow}'s, re-rigged from 55 bones to 125. That donor appears to
 * take other people's bodies and segment them further, which is worth knowing before concluding
 * that two models are independent work.
 *
 * <p>
 * The scales bring four models drawn at four to eleven blocks long to about five, which is an
 * ampeel's size next to a diver.
 */
public enum AmpeelVariant implements FaunaVariant
{
    /** Subnautica Ember, recovered: 125 bones, 236 cubes, and its own glow map. */
    EMBER("ampeel_ember", "ampeel_ember", "animation.ampeel_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x647763, 0xF7FFFF), 0.76F),

    /** {@code subnautica_flow}: 55 bones, a 512px skin, and a bone named `electricity`. */
    FLOW("ampeel_flow", "ampeel_flow", "animation.Ampeel.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x6F8068, 0xF7FFFF), 0.76F),

    /** zoli2D's: 23 bones, and by far the longest at eleven blocks before scaling. */
    ZOLI("ampeel_zoli", "ampeel_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x828169, 0xF3F3F3), 0.46F),

    /** {@code mcnautica}, recovered: 7 bones over 51 cubes, the coarsest rig of the four. */
    MCNAUTICA("ampeel_mcnautica", "ampeel_mcnautica", "animation.ampeel_mcnautica.move", "mcnautica", "MIT", new Egg(0x879879, 0xFFFFFF), 1.10F);

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final float renderScale;

    AmpeelVariant(String model, String texture, String animation, String donor, String licence, Egg egg, float renderScale)
    {
        this.model = model;
        this.texture = texture;
        this.swim = RawAnimation.begin().thenLoop(animation);
        this.donor = donor;
        this.licence = licence;
        this.egg = egg;
        this.renderScale = renderScale;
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
    public float renderScale()
    {
        return this.renderScale;
    }

    @Override
    public String key()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
