package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' biters, kept side by side until one is chosen.
 *
 * <p>
 * Five drew a body and the 4546B pack dressed one. Only {@code subnautica_flow} shipped a model
 * file; the other four keep theirs in Java and were recovered by
 * {@code scripts/convert-java-model.py}. Every one of these bodies is also its donor's blighter,
 * which is why {@link BlighterVariant} names the same models with other skins.
 *
 * <p>
 * The wiki gives no length for the biter, so each is scaled to an estimated metre: longer than the
 * holefish, shorter than the mesmer, and about where the donors themselves draw it.
 */
public enum BiterVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: six bones, a jaw and an antenna, and an attack animation it does not yet play. */
    FLOW("biter_flow", "biter_flow", "animation.Biter.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x6B4448, 0xD6F5F8), new Body(0.958F, 1.0F, 0.41F)),

    /** Subnautica Ember, recovered: six bones, and very nearly flow's proportions. */
    EMBER("biter_ember", "biter_ember", "animation.biter_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x67696A, 0x50FFDD), new Body(1.0F, 1.0F, 0.46F)),

    /** {@code mcnautica}, recovered: five bones with a lure, drawn the largest of the five. */
    MCNAUTICA("biter_mcnautica", "biter_mcnautica", "animation.biter_mcnautica.move", "mcnautica", "MIT", new Egg(0xB69CA2, 0xFFFFFF), new Body(0.615F, 1.0F, 0.53F)),

    /** Below Zero, recovered: thirteen bones, and its procedural swim sampled into keyframes. */
    BELOWZERO("biter_belowzero", "biter_belowzero", "animation.biter_belowzero.swim", "Below Zero", "unrecorded", new Egg(0x923A46, 0xFCFFFC), new Body(0.794F, 1.0F, 0.65F)),

    /** zoli2D's, recovered from inside its renderer: one bone, so it holds still. */
    ZOLI("biter_zoli", "biter_zoli", "animation.biter_zoli.swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x7493AC, 0xFFFFFF), new Body(1.6F, 1.0F, 0.6F)),

    /**
     * The 4546B resource pack's: its own item model, worn on an invisible zombie's head as that
     * map wore it. Last, because the variant travels as its ordinal.
     */
    PACK_4546B("biter_4546b", "biter_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x71B8B9, 0xA3DADA), new Body(1.0F, 1.0F, 0.46F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    BiterVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
