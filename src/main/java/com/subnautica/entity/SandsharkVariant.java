package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' sand sharks.
 *
 * <p>
 * Two of the three ship a pose for being buried - {@code subnautica_flow} calls it {@code hide}
 * and {@code se} calls it {@code idlesand} - which is the clearest sign that burying is the thing
 * this animal is for. {@code mcnautica} has no such pose and holds its idle instead; a shark that
 * sits still in the sand still reads as hidden once the renderer has sunk it.
 *
 * <p>
 * zoli2D's and Below Zero have a sand shark entity and a texture but no model of their own, so
 * there is nothing of theirs to show. A texture belongs to one UV layout and is nonsense on
 * another body.
 */
public enum SandsharkVariant implements FaunaVariant, Burrowing
{
    /** {@code se}: 60 bones and the widest build, with pectoral fins nearly as broad as it is long. */
    EMBER("sandshark_ember", "sandshark_ember", new Poses("animation.sandshark_ember.swim", "animation.sandshark_ember.idlesand"), "se (Subnautica Ember)", "All Rights Reserved",
        new Egg(0x4C3239, 0xD3D8EA), new Body(2.2F, 4.0F, 1.48F)),

    /** {@code subnautica_flow}: nine bones, a four-segment body, and its own hide pose. */
    FLOW("sandshark_flow", "sandshark_flow", new Poses("animation.Sandshark.swim", "animation.Sandshark.hide"), "subnautica_flow", "Academic Free License v3.0", new Egg(0x654B49, 0xD2D6D9),
        new Body(1.281F, 4.0F, 1.35F)),

    /** {@code mcnautica}, recovered from Java, with no buried pose of its own. */
    MCNAUTICA("sandshark_mcnautica", "sandshark_mcnautica", new Poses("animation.sandshark_mcnautica.move", "animation.sandshark_mcnautica.idle"), "mcnautica", "MIT", new Egg(0x6B5B5F, 0xF8F6EE),
        new Body(1.594F, 4.0F, 2.03F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Kept in place, because the variant travels as its ordinal.
     */
    PACK_4546B("sandshark_4546b", "sandshark_4546b", new Poses(Pack4546B.NO_ANIMATION, Pack4546B.NO_ANIMATION), Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x4F4245, 0xDCC097),
        new Body(1.0F, 4.0F, 2.83F)),

    /**
     * The Bedrock add-on {@code subnautica addon v4}: sixteen bones and an attack, but no buried
     * pose, so it keeps swimming in the sand; its other loop, {@code flop}, is a fish thrashing on
     * land and would read worse.
     */
    ADDON("sandshark_addon", "sandshark_addon", new Poses("animation.sa_sand_shark.swim", "animation.sa_sand_shark.swim"), "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0x453441, 0xC5B8B9),
        new Body(2.394F, 4.0F, 2.38F));

    /** The two animations a burrower needs, kept together so the constructor stays readable. */
    private record Poses(String swim, String buried)
    {}

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final RawAnimation buried;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    SandsharkVariant(String model, String texture, Poses poses, String donor, String licence, Egg egg, Body body)
    {
        this.model = model;
        this.texture = texture;
        this.swim = RawAnimation.begin().thenLoop(poses.swim());
        this.buried = RawAnimation.begin().thenLoop(poses.buried());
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
    public RawAnimation buried()
    {
        return this.buried;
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
