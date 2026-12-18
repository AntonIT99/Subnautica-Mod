package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' warpers, kept side by side until one is chosen.
 *
 * <p>
 * The warper is the first creature here measured upright: it is drawn hanging, a cloaked body over
 * six tentacles, so the size table's five metres are its height and not its reach. Five metres
 * upright is past the four-block cap, so every variant's box is the cap itself - which is honest
 * enough, since what a diver can be hit by is the middle of it rather than the tentacles.
 *
 * <p>
 * It is also the only creature here that is not alive in the ordinary sense. The Precursors built
 * it, and the game calls it a Self-Warping Quarantine Enforcer Unit; the mod draws it as the
 * donors drew it and leaves the story to P12.
 *
 * <p>
 * The last figure in each row lifts the model so that the lowest point of it is the bottom of its
 * box.
 */
public enum WarperVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: twenty bones, paired claws and a 512-pixel skin, the largest here. */
    FLOW("warper_flow", "animation.Warper.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x665473, 0xD8CDAF), new Body(1.064F, 4.0F, 4.0F), 1.796F),

    /** Subnautica Ember, recovered: eighty-eight bones, and a glow map of its own. */
    EMBER("warper_ember", "animation.warper_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x825D8D, 0xF3E8C9), new Body(1.001F, 4.0F, 4.0F), 1.690F),

    /** {@code mcnautica}, recovered: eleven bones, and the one drawn narrow enough not to fill its box. */
    MCNAUTICA("warper_mcnautica", "animation.warper_mcnautica.move", "mcnautica", "MIT", new Egg(0x846C9E, 0x9AE8F0), new Body(1.757F, 2.4F, 4.0F), 0.0F);

    private final String model;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;
    private final float lift;

    WarperVariant(String model, String animation, String donor, String licence, Egg egg, Body body, float lift)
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
