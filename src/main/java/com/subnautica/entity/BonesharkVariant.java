package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' bonesharks, kept side by side until one is chosen.
 *
 * <p>
 * {@code subnautica_flow} and zoli2D shipped model files; {@code se} and {@code mcnautica} keep
 * theirs in Java and were recovered by {@code scripts/convert-java-model.py}. Each is scaled to seven
 * metres, the wiki's size table's figure, along its longer horizontal side, which puts the box at
 * the four-block cap.
 *
 * <p>
 * The last figure in each row lifts the model so that the lowest point of it is the bottom of its
 * box: the donors put their origins anywhere from the belly to the spine.
 */
public enum BonesharkVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: ten bones with a jaw and paired fins, and an attack it does not yet play. */
    FLOW("boneshark_flow", "animation.Boneshark.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x7F6A64, 0xCCB48C), new Body(1.718F, 4.0F, 3.34F), 1.224F),

    /** zoli2D's newer boneshark: six bones and a swim of its own. */
    ZOLI("boneshark_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x63545F, 0xFCFCFC), new Body(1.622F, 4.0F, 4.0F), 2.97F),

    /** Subnautica Ember, recovered: forty-nine bones, the most detailed of the four. */
    EMBER("boneshark_ember", "animation.boneshark_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x937973, 0x9CF4D4), new Body(1.718F, 4.0F, 2.68F), 1.224F),

    /** {@code mcnautica}, recovered: ten bones with a swim, a rest and a bite. */
    MCNAUTICA("boneshark_mcnautica", "animation.boneshark_mcnautica.move", "mcnautica", "MIT", new Egg(0xAA92A6, 0xF4F4E4), new Body(1.867F, 4.0F, 3.0F), 1.19F),

    /**
     * The 4546B resource pack's, as that map dressed it on an invisible zombie. Kept in place,
     * because the variant travels as its ordinal.
     */
    PACK_4546B("boneshark_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x625156, 0x7CD4D4), new Body(1.0F, 4.0F, 2.17F), 0.0F),

    /** The Bedrock add-on {@code subnautica addon v4}: seventeen bones, a hinged jaw and an attack. */
    ADDON("boneshark_addon", "animation.sa_boneshark.swim", "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0x856A62, 0xF2D6B5), new Body(1.681F, 4.0F, 2.2F), 1.466F);
    private final String model;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;
    private final float lift;

    BonesharkVariant(String model, String animation, String donor, String licence, Egg egg, Body body, float lift)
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
