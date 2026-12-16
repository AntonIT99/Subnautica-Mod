package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' eyeye, forty centimetres of fish built around one eye.
 *
 * <p>
 * Only two of the six move. {@code se} drew no animation for its eyeye, unlike every other fish
 * it has, and three of the older donors' are single still bodies.
 */
public enum EyeyeVariant implements FaunaVariant
{
    /** {@code se}: 11 bones, recovered from Java; it has no animation, so it holds still. */
    EMBER("eyeye_ember", "eyeye_ember", "animation.eyeye_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x39543D, 0x66825E), new Body(0.527F, 0.4F, 0.51F)),

    /** {@code subnautica_flow}: 2 bones. */
    FLOW("eyeye_flow", "eyeye_flow", "animation.Eyeye.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x4B6554, 0x92AFB6), new Body(0.604F, 0.4F, 0.37F)),

    /** {@code mcnautica}, recovered from Java. */
    MCNAUTICA("eyeye_mcnautica", "eyeye_mcnautica", "animation.eyeye_mcnautica.move", "mcnautica", "MIT", new Egg(0x4D6252, 0x4A7AD0), new Body(0.376F, 0.4F, 0.25F)),

    /** Minenautica's: three boxes, still. */
    MINENAUTICA("eyeye_minenautica", "eyeye_minenautica", "animation.eyeye_minenautica.swim", "Minenautica", Shared.UNRECORDED, new Egg(0x849365, 0xC8CBB9), new Body(0.914F, 0.4F, 0.4F)),

    /** Below Zero's: nearly Minenautica's three boxes, laid out on another skin; still. */
    BELOWZERO("eyeye_belowzero", "eyeye_belowzero", "animation.eyeye_belowzero.swim", "Below Zero", Shared.UNRECORDED, new Egg(0x238558, 0xC1EBCE), new Body(0.914F, 0.4F, 0.4F)),

    /** zoli2D's, recovered from Java: one bone, which only ever turned its head. */
    ZOLI("eyeye_zoli", "eyeye_zoli", "animation.eyeye_zoli.swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x416C71, 0xFFF899), new Body(0.64F, 0.4F, 0.28F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Kept in place, because the variant travels as its ordinal.
     */
    PACK_4546B("eyeye_4546b", "eyeye_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x6D8757, 0xEDEB92), new Body(1.0F, 0.4F, 0.38F)),

    /** The Bedrock add-on {@code subnautica addon v4}: five bones. */
    ADDON("eyeye_addon", "eyeye_addon", "animation.sa_eyeye.swim", "subnautica addon v4 (Bedrock)", Shared.UNRECORDED, new Egg(0x8DA990, 0xCAF0E3), new Body(0.356F, 0.4F, 0.36F));

    /**
     * Three donors state no licence. Enum constants cannot name a static field of their own enum
     * in their arguments, so the shared value lives in a holder, as {@link PeeperVariant} does.
     */
    private static final class Shared
    {
        private static final String UNRECORDED = "unrecorded";

        private Shared()
        {}
    }

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    EyeyeVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
