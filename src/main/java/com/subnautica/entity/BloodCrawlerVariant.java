package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' blood crawlers, kept side by side until one is chosen.
 *
 * <p>
 * {@code subnautica_flow} shipped a model file; {@code se}, {@code mcnautica} and Below Zero keep
 * theirs in Java and were recovered by {@code scripts/convert-java-model.py}. Each is scaled to two
 * metres across its widest span, the wiki's size table's figure, which takes in the legs the game
 * says reach more than a metre from the body. Most stand taller than they are wide - the game has
 * it taller than the player - so the box is unusually tall for its footprint.
 *
 * <p>
 * The last figure in each row lifts the model to stand on the floor, as for
 * {@link CaveCrawlerVariant}.
 */
public enum BloodCrawlerVariant implements FaunaVariant, Walking
{
    /** {@code subnautica_flow}: sixteen bones, the cave crawler's rig on longer legs. */
    FLOW("blood_crawler_flow", new Poses("animation.BloodCrawler.walk", "animation.BloodCrawler.idle"), "subnautica_flow", "Academic Free License v3.0", new Egg(0x7D919A, 0xECF8FD),
        new Body(0.419F, 2.0F, 1.07F), -0.068F),

    /** Subnautica Ember, recovered: seventy-two bones, standing tallest on its legs. */
    EMBER("blood_crawler_ember", new Poses("animation.blood_crawler_ember.walk", "animation.blood_crawler_ember.idle"), "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x80949B, 0xC0DEDE),
        new Body(0.6923F, 2.0F, 2.47F), -0.056F),

    /** {@code mcnautica}, recovered: thirteen bones with a walk, a rest and an attack. */
    MCNAUTICA("blood_crawler_mcnautica", new Poses("animation.blood_crawler_mcnautica.move", "animation.blood_crawler_mcnautica.idle"), "mcnautica", "MIT", new Egg(0xADA890, 0xD0E4C4),
        new Body(1.449F, 2.0F, 3.149F), 0.886F),

    /** Below Zero, recovered: its procedural walk sampled into keyframes. */
    BELOWZERO("blood_crawler_belowzero", new Poses("animation.blood_crawler_belowzero.swim", null), "Below Zero", "unrecorded", new Egg(0x82A4C8, 0xFFA9AC), new Body(1.211F, 2.0F, 2.08F), 0.289F),

    /**
     * The 4546B resource pack's: a body worn as a helmet and a pair of legs in either hand of an
     * invisible humanoid, as that map disguised a spider. Last, because the variant travels as its
     * ordinal.
     */
    PACK_4546B("blood_crawler_4546b", new Poses(Pack4546B.NO_ANIMATION, null), Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x7B7092, 0xD4E1F6), new Body(1.0F, 2.0F, 2.53F), 0.0F);

    /** A walk, and what it plays standing, where its donor drew that. */
    private record Poses(String walk, @Nullable String idle)
    {}

    private final String model;
    private final RawAnimation walk;
    private final RawAnimation idle;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;
    private final float lift;

    BloodCrawlerVariant(String model, Poses poses, String donor, String licence, Egg egg, Body body, float lift)
    {
        this.model = model;
        this.walk = RawAnimation.begin().thenLoop(poses.walk());
        this.idle = poses.idle() != null ? RawAnimation.begin().thenLoop(poses.idle()) : null;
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

    /** Every crawler wears its donor's own texture, named as its model is. */
    @Override
    public String texture()
    {
        return this.model;
    }

    @Override
    public RawAnimation swim()
    {
        return this.walk;
    }

    @Override
    @Nullable
    public RawAnimation idle()
    {
        return this.idle;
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

    @Override
    public float renderOffsetY()
    {
        return this.lift;
    }
}
