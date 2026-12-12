package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' crashfish, kept side by side until one is chosen.
 *
 * <p>
 * Five of them, from the most material any creature here has had. Three donors shipped a model
 * file and two keep theirs in Java. {@code mcnautica} and {@code CrashfishMod} ship a
 * byte-identical texture over different bodies, so one copied it from the other; each is paired
 * with the model its own donor drew it for, which is the only pairing that is ever right.
 *
 * <p>
 * Below Zero has a crashfish entity and no crashfish texture, so there is nothing for its model
 * to wear and it is left out.
 */
public enum CrashfishVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: six bones, 101 cubes, and the only one with an explosion animation. */
    FLOW("crashfish_flow", "crashfish_flow", "animation.Crashfish.swim", "subnautica_flow", "Academic Free License v3.0", 0x7F4240, 0xFFFFDE),

    /** zoli2D's: four bones, the plainest, and the only donor that also drew a juvenile. */
    ZOLI("crashfish_zoli", "crashfish_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", 0xA9654E, 0xECF8FD),

    /** {@code CrashfishMod}, a whole mod for this one fish: thirty bones, mostly spines. */
    CRASHFISHMOD("crashfish_crashfishmod", "crashfish_crashfishmod", "animation.crashfish_crashfishmod.swim", "CrashfishMod", "unrecorded", 0xE56B57, 0xFAFAFA),

    /** {@code mcnautica}, recovered: fifteen bones, wearing the same skin as CrashfishMod's. */
    MCNAUTICA("crashfish_mcnautica", "crashfish_mcnautica", "animation.crashfish_mcnautica.swim", "mcnautica", "MIT", 0xE56B57, 0xFAFAFA),

    /** Subnautica Ember, recovered: ninety-two bones, by far the most detailed of the five. */
    EMBER("crashfish_ember", "crashfish_ember", "animation.crashfish_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", 0xA66553, 0xFEECB8);

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final int eggBackground;
    private final int eggHighlight;

    CrashfishVariant(String model, String texture, String animation, String donor, String licence, int eggBackground, int eggHighlight)
    {
        this.model = model;
        this.texture = texture;
        this.swim = RawAnimation.begin().thenLoop(animation);
        this.donor = donor;
        this.licence = licence;
        this.eggBackground = eggBackground;
        this.eggHighlight = eggHighlight;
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
        return this.eggBackground;
    }

    @Override
    public int eggHighlight()
    {
        return this.eggHighlight;
    }

    @Override
    public String key()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
