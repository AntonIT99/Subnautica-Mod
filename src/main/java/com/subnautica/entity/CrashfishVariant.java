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
    FLOW("crashfish_flow", "crashfish_flow", "animation.Crashfish.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x7F4240, 0xFFFFDE), new Body(0.446F, 0.7F, 0.31F)),

    /** zoli2D's: four bones, the plainest, and the only donor that also drew a juvenile. */
    ZOLI("crashfish_zoli", "crashfish_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0xA9654E, 0xECF8FD), new Body(0.589F, 0.7F, 0.48F)),

    /** {@code CrashfishMod}, a whole mod for this one fish: thirty bones, mostly spines. */
    CRASHFISHMOD("crashfish_crashfishmod", "crashfish_crashfishmod", "animation.crashfish_crashfishmod.swim", "CrashfishMod", "unrecorded", new Egg(0xE56B57, 0xFAFAFA), new Body(0.933F, 0.7F, 0.63F)),

    /** {@code mcnautica}, recovered: fifteen bones, wearing the same skin as CrashfishMod's. */
    MCNAUTICA("crashfish_mcnautica", "crashfish_mcnautica", "animation.crashfish_mcnautica.swim", "mcnautica", "MIT", new Egg(0xE56B57, 0xFAFAFA), new Body(0.933F, 0.7F, 0.63F)),

    /** Subnautica Ember, recovered: ninety-two bones, by far the most detailed of the five. */
    EMBER("crashfish_ember", "crashfish_ember", "animation.crashfish_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0xA66553, 0xFEECB8), new Body(0.389F, 0.7F, 0.54F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Last, because the variant travels as its ordinal.
     */
    PACK_4546B("crashfish_4546b", "crashfish_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x9E4B3A, 0xFFFFFF), new Body(1.0F, 0.7F, 0.74F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    CrashfishVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
