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
 * Each is scaled to a metre and a half, the biter's length in the wiki's size table. It was first an
 * estimated metre, chosen while the wiki could not be read and short by a third.
 */
public enum BiterVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: six bones, a jaw and an antenna, and an attack animation it does not yet play. */
    FLOW("biter_flow", "biter_flow", "animation.Biter.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x6B4448, 0xD6F5F8), new Body(1.437F, 1.5F, 0.62F)),

    /** Subnautica Ember, recovered: six bones, and very nearly flow's proportions. */
    EMBER("biter_ember", "biter_ember", "animation.biter_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x67696A, 0x50FFDD), new Body(1.5F, 1.5F, 0.69F)),

    /** {@code mcnautica}, recovered: five bones with a lure, drawn the largest of the five. */
    MCNAUTICA("biter_mcnautica", "biter_mcnautica", "animation.biter_mcnautica.move", "mcnautica", "MIT", new Egg(0xB69CA2, 0xFFFFFF), new Body(0.923F, 1.5F, 0.8F)),

    /** Below Zero, recovered: thirteen bones, and its procedural swim sampled into keyframes. */
    BELOWZERO("biter_belowzero", "biter_belowzero", "animation.biter_belowzero.swim", "Below Zero", "unrecorded", new Egg(0x923A46, 0xFCFFFC), new Body(1.19F, 1.5F, 0.98F)),

    /** zoli2D's, recovered from inside its renderer: one bone, so it holds still. */
    ZOLI("biter_zoli", "biter_zoli", "animation.biter_zoli.swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x7493AC, 0xFFFFFF), new Body(2.4F, 1.5F, 0.9F), -0.9F),

    /**
     * The 4546B resource pack's: its own item model, worn on an invisible zombie's head as that
     * map wore it. Kept in place, because the variant travels as its ordinal.
     */
    PACK_4546B("biter_4546b", "biter_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x71B8B9, 0xA3DADA), new Body(1.0F, 1.5F, 0.69F)),

    /** The Bedrock add-on {@code subnautica addon v4}: twelve bones, a hinged jaw and an attack. */
    ADDON("biter_addon", "biter_addon", "animation.sa_biter.swim", "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0x89605F, 0xE2C8AC), new Body(0.632F, 1.5F, 0.59F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;
    private final float lift;

    BiterVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
    {
        this(model, texture, animation, donor, licence, egg, body, 0.0F);
    }

    BiterVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body, float lift)
    {
        this.model = model;
        this.texture = texture;
        this.swim = RawAnimation.begin().thenLoop(animation);
        this.donor = donor;
        this.licence = licence;
        this.egg = egg;
        this.body = body;
        this.lift = lift;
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
    public float renderOffsetY()
    {
        return this.lift;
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
