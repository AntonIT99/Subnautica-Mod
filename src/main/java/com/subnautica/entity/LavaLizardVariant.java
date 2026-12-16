package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' lava lizards, kept side by side until one is chosen.
 *
 * <p>
 * {@code subnautica_flow} and zoli2D shipped model files; {@code se} and {@code mcnautica} keep
 * theirs in Java and were recovered by {@code scripts/convert-java-model.py}. Each is scaled to five
 * metres, the wiki's size table's figure, which puts the box at the four-block cap. Every donor
 * draws it swimming rather than walking, and so it swims here.
 */
public enum LavaLizardVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: thirteen bones with a jaw and paired limbs, and an attack it does not yet play. */
    FLOW("lava_lizard_flow", "lava_lizard_flow", "animation.LavaLizard.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x55734A, 0x986AA7), new Body(0.937F, 4.0F, 1.33F)),

    /** zoli2D's adult: eleven bones and a swim of its own. Its baby waits for life stages. */
    ZOLI("lava_lizard_zoli", "lava_lizard_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x28472B, 0xFFFFFF), new Body(1.039F, 4.0F, 0.98F)),

    /** Subnautica Ember, recovered: eighty-seven bones, the most detailed of the four, with a glow. */
    EMBER("lava_lizard_ember", "lava_lizard_ember", "animation.lava_lizard_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x465835, 0x8A97A0), new Body(0.94F, 4.0F, 1.61F)),

    /** {@code mcnautica}, recovered: eight bones with a swim, a rest and an attack. */
    MCNAUTICA("lava_lizard_mcnautica", "lava_lizard_mcnautica", "animation.lava_lizard_mcnautica.move", "mcnautica", "MIT", new Egg(0x86A447, 0xC8D0C8), new Body(1.667F, 4.0F, 1.65F)),

    /**
     * The 4546B resource pack's: a body held and a head worn by an invisible zombie, as that map
     * dressed it. Last, because the variant travels as its ordinal.
     */
    PACK_4546B("lava_lizard_4546b", "lava_lizard_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x2F4F13, 0x5C8B33), new Body(1.0F, 4.0F, 1.15F));
    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    LavaLizardVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
