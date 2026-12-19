package com.subnautica.entity;

import java.util.List;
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
    EMBER("ampeel_ember", "ampeel_ember", "animation.ampeel_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x647763, 0xF7FFFF), new Body(2.244F, 4.0F, 3.85F)),

    /** {@code subnautica_flow}: 55 bones, a 512px skin, and a bone named `electricity`. */
    FLOW("ampeel_flow", "ampeel_flow", "animation.Ampeel.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x6F8068, 0xF7FFFF), new Body(2.241F, 4.0F, 4.0F)),

    /** zoli2D's: 23 bones, and by far the longest at eleven blocks before scaling. */
    ZOLI("ampeel_zoli", "ampeel_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x828169, 0xF3F3F3), new Body(1.375F, 4.0F, 1.4F)),

    /** {@code mcnautica}, recovered: 7 bones over 51 cubes, the coarsest rig of the four. */
    MCNAUTICA("ampeel_mcnautica", "ampeel_mcnautica", "animation.ampeel_mcnautica.move", "mcnautica", "MIT", new Egg(0x879879, 0xFFFFFF), new Body(3.288F, 4.0F, 2.88F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Kept in place, because the variant travels as its ordinal.
     */
    PACK_4546B("ampeel_4546b", "ampeel_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x716F3E, 0xF7F6F0), new Body(1.0F, 4.0F, 4.0F)),

    /** The Bedrock add-on {@code subnautica addon v4}: 48 bones down a segmented body, with an attack. */
    ADDON("ampeel_addon", "ampeel_addon", "animation.sa_ampeel.swim", "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0x738B71, 0x58FFF6), new Body(2.581F, 4.0F, 4.0F));

    /** How many ticks each picture of Ember's sparks is shown for, as its renderer has it. */
    private static final int SPARK_TICKS = 2;

    /** Ember's glow, one entry per picture: the light that stays, and the sparks running over it. */
    private static final List<List<String>> EMBER_GLOW = List.of(emberGlow(1), emberGlow(2), emberGlow(3), emberGlow(4));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    AmpeelVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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

    private static List<String> emberGlow(int picture)
    {
        return List.of("ampeel_ember_spark_" + picture, "ampeel_ember_glowmask");
    }

    /** Ember's prongs crackle: four pictures of sparks in turn, over a glow that does not move. */
    @Override
    public List<String> glow(int age)
    {
        return this == EMBER ? EMBER_GLOW.get(age / SPARK_TICKS % EMBER_GLOW.size()) : FaunaVariant.super.glow(age);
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
