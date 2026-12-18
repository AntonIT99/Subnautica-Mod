package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' river prowlers, kept side by side until one is chosen.
 *
 * <p>
 * Each is scaled to seven metres along its length, which is the boneshark's figure rather than one
 * of its own: the wiki's size table does not list the river prowler, and its own page gives no
 * length either. Seven is the boneshark's because the river prowler was built as one - the species
 * was called the Lost River Bone Shark in development, and later the Spine Eel, and shipped using
 * the boneshark's AI and sounds. An eel of that length is the longest thing here that is not a
 * leviathan, so every variant sits at the four-block cap across.
 *
 * <p>
 * {@code subnautica_flow} and {@code se} arrive at the same proportions to a tenth of a unit -
 * 8.4 by 12.3 by 66.7 - on rigs of twenty-one and seventy-three bones. One was almost certainly
 * drawn from the other, which is worth knowing and not worth acting on: both are the donors' own
 * files and each keeps its own skin.
 *
 * <p>
 * The last figure in each row lifts the model so that the lowest point of it is the bottom of its
 * box.
 */
public enum RiverProwlerVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: twenty-one bones, four tendrils and a hinged jaw. */
    FLOW("river_prowler_flow", "animation.RiverProwler.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x777D7E, 0xF8FFF9), new Body(1.678F, 4.0F, 1.54F), 0.262F),

    /** zoli2D's: thirty-eight bones, a spine of nine spiked segments down its back. */
    ZOLI("river_prowler_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0xD6C5A1, 0xFFFFFF), new Body(1.501F, 4.0F, 1.90F), 0.469F),

    /** Subnautica Ember, recovered: seventy-three bones with cubes, the most jointed of the five. */
    EMBER("river_prowler_ember", "animation.river_prowler_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x767C7D, 0xF8FFF9), new Body(1.679F, 4.0F, 1.29F), 0.262F),

    /** {@code mcnautica}: five bones and no animation of its own, so it holds a still pose. */
    MCNAUTICA("river_prowler_mcnautica", "animation.river_prowler_mcnautica.swim", "mcnautica", "MIT", new Egg(0xC2C4B1, 0xF8F8EE), new Body(1.965F, 4.0F, 1.24F), 0.0F),

    /** The Bedrock add-on {@code subnautica addon v4}: twenty-one bones and a swim. */
    ADDON("river_prowler_addon", "animation.sa_river_prowler.swim", "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0x9FA1A0, 0xF1F7F3), new Body(0.884F, 4.0F, 1.38F), 0.470F);

    private final String model;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;
    private final float lift;

    RiverProwlerVariant(String model, String animation, String donor, String licence, Egg egg, Body body, float lift)
    {
        this.model = model;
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
        return this.model;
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
