package com.subnautica.entity;

import java.util.List;
import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' rockgrubs, twenty centimetres of glowing grub.
 *
 * <p>
 * The smallest creature in the mod, which is why {@code subnautica_flow}'s is drawn at a scale of
 * under a tenth: its model is 34 units long for an animal a fifth of a block.
 */
public enum RockgrubVariant implements FaunaVariant
{
    /** {@code se}: four bones and one idle, which is all a grub needs. */
    EMBER("rockgrub_ember", "rockgrub_ember", "animation.rockgrub_ember.idle", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x36F77A, 0x41FF83), new Body(0.444F, 0.2F, 0.2F)),

    /** {@code subnautica_flow}: 16 bones with five pairs of legs. */
    FLOW("rockgrub_flow", "rockgrub_flow", "animation.Rockgrub.idle", "subnautica_flow", "Academic Free License v3.0", new Egg(0x35F886, 0x3FFB9F), new Body(0.093F, 0.2F, 0.2F)),

    /** {@code mcnautica}, recovered, with a crawl and an idle. */
    MCNAUTICA("rockgrub_mcnautica", "rockgrub_mcnautica", "animation.rockgrub_mcnautica.move", "mcnautica", "MIT", new Egg(0x73E582, 0xD8FFE0), new Body(0.22F, 0.2F, 0.2F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Last, because the variant travels as its ordinal.
     */
    PACK_4546B("rockgrub_4546b", "rockgrub_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x55C455, 0x6FCF6F), new Body(1.0F, 0.2F, 0.2F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    RockgrubVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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

    /** Ember's grub has no glow map: the whole animal is lit, its skin drawn again as its own glow. */
    @Override
    public List<String> glow(int age)
    {
        return this == EMBER ? List.of(this.texture) : FaunaVariant.super.glow(age);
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
