package com.subnautica.entity;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' cave crawlers, kept side by side until one is chosen.
 *
 * <p>
 * {@code subnautica_flow} and zoli2D shipped model files; {@code se}, {@code mcnautica} and Below
 * Zero keep theirs in Java and were recovered by {@code scripts/convert-java-model.py}. Each is
 * scaled to a metre, the cave crawler's length in the wiki's size table, measured across its widest
 * span: a crawler's legs splay, so that is often across the body rather than along it.
 *
 * <p>
 * The last figure in each row is how far the model is lifted to stand on the floor. A fish's
 * renderer can draw it anywhere near its middle and nobody sees; a walker sunk into the seabed or
 * hovering over it is the first thing anyone notices. Each is the lowest point of the model in its
 * resting pose, bone rotations applied, brought up to the entity's feet.
 */
public enum CaveCrawlerVariant implements FaunaVariant, Walking
{
    /** {@code subnautica_flow}: sixteen bones, eight leg segments, and an attack it does not yet play. */
    FLOW("cave_crawler_flow", new Poses("animation.CaveCrawler.walk", "animation.CaveCrawler.idle"), "subnautica_flow", "Academic Free License v3.0", new Egg(0xC19688, 0x72F3FF),
        new Body(0.531F, 1.0F, 0.29F), -0.039F),

    /** zoli2D's: nine bones and a walk of its own, the only file it shipped for this creature. */
    ZOLI("cave_crawler_zoli", new Poses("walk", "idle"), "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x969B84, 0xF5F2C0), new Body(0.666F, 1.0F, 0.7F), 0.017F),

    /** Subnautica Ember, recovered: sixty bones, and a walk but no rest pose. */
    EMBER("cave_crawler_ember", new Poses("animation.cave_crawler_ember.walk", null), "se (Subnautica Ember)", "All Rights Reserved", new Egg(0xB18576, 0x92F6FF), new Body(0.552F, 1.0F, 0.49F),
        0.079F),

    /** {@code mcnautica}, recovered: fifteen bones with a walk, a rest and an attack. */
    MCNAUTICA("cave_crawler_mcnautica", new Poses("animation.cave_crawler_mcnautica.move", "animation.cave_crawler_mcnautica.idle"), "mcnautica", "MIT", new Egg(0xAF8866, 0xA8F0FF),
        new Body(0.916F, 1.0F, 0.98F), 0.412F),

    /** Below Zero, recovered: its procedural walk sampled into keyframes. */
    BELOWZERO("cave_crawler_belowzero", new Poses("animation.cave_crawler_belowzero.swim", null), "Below Zero", "unrecorded", new Egg(0xCBB79E, 0xFFFFEF), new Body(0.829F, 1.0F, 0.71F), 0.251F),

    /**
     * The 4546B resource pack's: a body worn as a helmet and a pair of legs in either hand of an
     * invisible humanoid, as that map disguised a spider. Last, because the variant travels as its
     * ordinal.
     */
    PACK_4546B("cave_crawler_4546b", new Poses(Pack4546B.NO_ANIMATION, null), Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x7C7558, 0x4AE2E2), new Body(1.0F, 1.0F, 0.7F), 0.0F);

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

    CaveCrawlerVariant(String model, Poses poses, String donor, String licence, Egg egg, Body body, float lift)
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
