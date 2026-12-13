package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' hoverfish, the many-legged one that hangs in the water.
 *
 * <p>
 * The flattest creature in the mod: every donor draws it under a tenth of a block thick, so all
 * four boxes sit on the floor the size rule puts under a flat animal.
 */
public enum HoverfishVariant implements FaunaVariant
{
    /** {@code se}: 12 bones and a glow map. */
    EMBER("hoverfish_ember", "hoverfish_ember", "animation.hoverfish_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x505844, 0x9EEBF7), new Body(1.091F, 0.6F, 0.2F)),

    /** {@code subnautica_flow}: 12 bones, six legs a side, with a glow map. */
    FLOW("hoverfish_flow", "hoverfish_flow", "animation.Hoverfish.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x4F563D, 0xEBCF61), new Body(1.091F, 0.6F, 0.2F)),

    /** zoli2D's, drawn larger and plainer. */
    ZOLI("hoverfish_zoli", "hoverfish_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0xC4D464, 0xF7F7E0), new Body(0.533F, 0.6F, 0.2F)),

    /** {@code mcnautica}, recovered from Java. */
    MCNAUTICA("hoverfish_mcnautica", "hoverfish_mcnautica", "animation.hoverfish_mcnautica.move", "mcnautica", "MIT", new Egg(0xA69141, 0xF8D860), new Body(0.666F, 0.6F, 0.2F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Last, because the variant travels as its ordinal.
     */
    PACK_4546B("hoverfish_4546b", "hoverfish_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x637347, 0xDAD02F), new Body(1.0F, 0.6F, 0.2F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    HoverfishVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
