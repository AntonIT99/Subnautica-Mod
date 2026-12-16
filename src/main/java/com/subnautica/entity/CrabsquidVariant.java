package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' crabsquids, kept side by side until one is chosen.
 *
 * <p>
 * {@code subnautica_flow} and zoli2D shipped model files; {@code se} and {@code mcnautica} keep
 * theirs in Java and were recovered by {@code scripts/convert-java-model.py}. Each is scaled to
 * fifteen metres, the wiki's size table's figure, along its longest side whichever way that runs:
 * zoli2D and {@code se} draw it upright, legs hanging, and measured across it zoli2D's would stand
 * twenty-eight blocks tall. The box is at the four-block cap either way.
 *
 * <p>
 * The last figure in each row lifts the model so that the tips of its legs are the bottom of its
 * box. The donors put their origins anywhere from the feet to the mantle: {@code se}'s hangs its
 * legs eight blocks below it, {@code mcnautica}'s starts four above it.
 */
public enum CrabsquidVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: twenty-four bones, eight jointed legs and two arms, with a glow. */
    FLOW("crabsquid_flow", "animation.Crabsquid.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x464039, 0xD4F4DC), new Body(2.7304F, 4.0F, 4.0F), 0.0F),

    /** zoli2D's adult: thirteen bones and a swim of its own. Its baby waits for life stages. */
    ZOLI("crabsquid_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x5C7A5A, 0xECFCFC), new Body(3.614F, 4.0F, 4.0F), 2.191F),

    /** Subnautica Ember, recovered: seventy-nine bones, the most detailed of the four, with a glow. */
    EMBER("crabsquid_ember", "animation.crabsquid_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x746963, 0xD4DCD4), new Body(2.913F, 4.0F, 4.0F), 3.459F),

    /** {@code mcnautica}, recovered: thirty-four bones. It has no swim, so its walk stands in. */
    MCNAUTICA("crabsquid_mcnautica", "animation.crabsquid_mcnautica.walk", "mcnautica", "MIT", new Egg(0x684E57, 0x948CC4), new Body(5.622F, 4.0F, 4.0F), -4.357F),

    /**
     * The 4546B resource pack's, as that map dressed it on an invisible zombie. Kept in place,
     * because the variant travels as its ordinal.
     */
    PACK_4546B("crabsquid_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x654427, 0xF4D49C), new Body(1.0F, 4.0F, 4.0F), 0.0F),

    /** The Bedrock add-on {@code subnautica addon v4}: 53 bones, the legs jointed three times each, drawn standing on its origin. */
    ADDON("crabsquid_addon", "animation.sa_crabsquid.swim", "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0x676957, 0xB1FDFF), new Body(6.586F, 4.0F, 4.0F), 0.183F);
    private final String model;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;
    private final float lift;

    CrabsquidVariant(String model, String animation, String donor, String licence, Egg egg, Body body, float lift)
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
