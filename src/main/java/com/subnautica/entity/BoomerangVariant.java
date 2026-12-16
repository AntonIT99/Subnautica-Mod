package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' boomerang, the shoaling fish of the shallows, half a metre long.
 *
 * <p>
 * Drawn tall rather than long - the body is a crescent stood on end - so most of these boxes are
 * as tall as they are wide. Seven bodies, the most of any species here: every donor drew one.
 */
public enum BoomerangVariant implements FaunaVariant
{
    /** {@code se}: 12 bones, recovered from Java, with a glow map. */
    EMBER("boomerang_ember", "boomerang_ember", "animation.boomerang_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x617660, 0xD7FEFE), new Body(0.571F, 0.5F, 0.69F)),

    /** {@code subnautica_flow}: 8 bones, three fins above and three below, with a glow map. */
    FLOW("boomerang_flow", "boomerang_flow", "animation.Boomerang.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x427980, 0xF5FFFF), new Body(0.383F, 0.5F, 0.51F)),

    /** {@code lostriver}: one bone and an empty animation, so a still pose. {@code mcnautica}'s is the same file. */
    LOSTRIVER("boomerang_lostriver", "boomerang_lostriver", "animation.model.misc.idle", "lostriver", "MIT", new Egg(0x1E9055, 0x5AD0E2), new Body(0.825F, 0.5F, 0.36F)),

    /** After Zero's boomerangfish, recovered from Java. */
    AFTERZERO("boomerang_afterzero", "boomerang_afterzero", "animation.boomerang_afterzero.swimming", "Subnautica After Zero", "Not specified", new Egg(0x69ACB6, 0xFFF492),
        new Body(0.4F, 0.5F, 0.4F)),

    /** Minenautica's, whose computed swim is sampled into keyframes. */
    MINENAUTICA("boomerang_minenautica", "boomerang_minenautica", "animation.boomerang_minenautica.swim", "Minenautica", Shared.UNRECORDED, new Egg(0x243D2D, 0xFFFFFF), new Body(0.615F, 0.5F, 0.62F)),

    /** Below Zero's: one bone and no motion at all. */
    BELOWZERO("boomerang_belowzero", "boomerang_belowzero", "animation.boomerang_belowzero.swim", "Below Zero", Shared.UNRECORDED, new Egg(0x588143, 0xFFFFFF), new Body(0.593F, 0.5F, 0.59F)),

    /** zoli2D's, recovered from Java: one bone, which only ever turned its head. */
    ZOLI("boomerang_zoli", "boomerang_zoli", "animation.boomerang_zoli.swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x246B92, 0xFFFFFF), new Body(0.615F, 0.5F, 0.77F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Kept in place, because the variant travels as its ordinal.
     */
    PACK_4546B("boomerang_4546b", "boomerang_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x5D8A62, 0xB5FFFD), new Body(1.0F, 0.5F, 0.48F)),

    /** The Bedrock add-on {@code subnautica addon v4}: two bones, so it swims as one piece with a tail. */
    ADDON("boomerang_addon", "boomerang_addon", "animation.sa_boomerang.swim", "subnautica addon v4 (Bedrock)", Shared.UNRECORDED, new Egg(0x3B8067, 0xFFFFFF), new Body(0.536F, 0.5F, 0.47F));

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

    BoomerangVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
