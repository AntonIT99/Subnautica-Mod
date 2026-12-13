package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' bleeders, kept side by side until one is chosen, the way the peeper's were.
 *
 * <p>
 * Four donors drew it and only {@code subnautica_flow} shipped a model file; the other three keep
 * theirs in Java and were recovered by {@code scripts/convert-java-model.py}. Their animations
 * came with them where they were keyframes, which is why these play different things: a donor
 * names its own movements, and Below Zero's are trigonometry rather than keyframes, so it holds
 * still.
 */
public enum BleederVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: ten bones, three tentacles with grabs, its own glow map. */
    FLOW("bleeder_flow", "bleeder_flow", "animation.Bleeder.idle", "subnautica_flow", "Academic Free License v3.0", new Egg(0x436371, 0xC26A65), new Body(0.383F, 0.25F, 0.2F)),

    /** Subnautica Ember, recovered: ten bones, and the only one with a `sucking` animation. */
    EMBER("bleeder_ember", "bleeder_ember", "animation.bleeder_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x748F8B, 0x60A7D1), new Body(0.383F, 0.25F, 0.2F)),

    /** {@code mcnautica}, recovered: three bones, the coarsest of the four. */
    MCNAUTICA("bleeder_mcnautica", "bleeder_mcnautica", "animation.bleeder_mcnautica.move", "mcnautica", "MIT", new Egg(0xA78C81, 0xD0F0E0), new Body(0.19F, 0.25F, 0.2F)),

    /** Below Zero, recovered: six bones, and still, because its donor animates procedurally. */
    BELOWZERO("bleeder_belowzero", "bleeder_belowzero", "animation.bleeder_belowzero.swim", "Below Zero", "unrecorded", new Egg(0x7C9ABE, 0xFFFFFF), new Body(0.17F, 0.25F, 0.2F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Last, because the variant travels as its ordinal.
     */
    PACK_4546B("bleeder_4546b", "bleeder_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x8B6960, 0x91A5A1), new Body(1.0F, 0.25F, 0.2F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    BleederVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
