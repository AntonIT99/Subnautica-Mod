package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' bladderfish, the fish you drink later.
 *
 * <p>
 * Four of them, and two have no movement at all: After Zero's and Minenautica's donors ship a
 * model and no animation, so theirs hold a still pose rather than one invented here.
 */
public enum BladderfishVariant implements FaunaVariant
{
    /** {@code se}: 46 bones, the most jointed of the four. */
    EMBER("bladderfish_ember", "bladderfish_ember", "animation.bladderfish_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x695679, 0xD4D6E7), new Body(0.25F, 0.5F, 0.4F)),

    /** {@code subnautica_flow}: 11 bones, a stem and stacked gill segments. */
    FLOW("bladderfish_flow", "bladderfish_flow", "animation.BladderFish.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x6F628B, 0xC9CBDF), new Body(0.267F, 0.5F, 0.51F)),

    /** Subnautica After Zero, which drew a body and no movement for it. */
    AFTERZERO("bladderfish_afterzero", "bladderfish_afterzero", "animation.bladderfish_afterzero.swim", "Subnautica After Zero", "Not specified", new Egg(0x6E5A6A, 0xE4E4E4),
        new Body(0.381F, 0.5F, 0.26F)),

    /** Minenautica's, 34 bones on a 256x32 skin, also still. */
    MINENAUTICA("bladderfish_minenautica", "bladderfish_minenautica", "animation.bladderfish_minenautica.swim", "Minenautica", "Not specified", new Egg(0x8E6999, 0xFCFCFC),
        new Body(0.286F, 0.5F, 0.48F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Kept in place, because the variant travels as its ordinal.
     */
    PACK_4546B("bladderfish_4546b", "bladderfish_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x8A6EA5, 0xBFA4EA), new Body(1.0F, 0.5F, 0.48F)),

    /** The Bedrock add-on {@code subnautica addon v4}: seven bones. */
    ADDON("bladderfish_addon", "bladderfish_addon", "animation.sa_bladderfish.swim", "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0x745A82, 0xFCF6FB), new Body(0.383F, 0.5F, 0.35F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    BladderfishVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
