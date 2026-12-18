package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' gasopods, kept side by side until one is chosen.
 *
 * <p>
 * Six metres from its trunk to the end of its tail, measured down that axis and not across: the
 * gasopod's side flippers are wider than the animal is long - {@code subnautica_flow} draws them
 * spanning a hundred and seven units against a body of seventy-one - so the longer horizontal side
 * is the wrong one to scale by. Taking the flippers for the length would have drawn every gasopod
 * at two thirds of its size. The head sits at the near end of the z axis in every donor's rig, the
 * tail at the far end, which is what settled it.
 *
 * <p>
 * The last figure in each row lifts the model so that the lowest point of it is the bottom of its
 * box.
 */
public enum GasopodVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: thirteen bones, paddle flippers and a glow along the pods. */
    FLOW("gasopod_flow", "animation.gasopod.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x3C4B3B, 0xDEE610), new Body(1.361F, 4.0F, 2.70F), 0.113F),

    /** zoli2D's: six bones, the plainest of the five, and the darkest skin. */
    ZOLI("gasopod_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0x04331B, 0x609910), new Body(1.282F, 4.0F, 2.40F), 0.0F),

    /** Subnautica Ember, recovered: fifty-five bones, and pods that glow pure yellow. */
    EMBER("gasopod_ember", "animation.gasopod_ember.swim", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x495C44, 0xFFFF74), new Body(1.330F, 4.0F, 2.74F), 0.006F),

    /** {@code mcnautica}, recovered: eleven bones over fifty-eight cubes, the tallest drawn. */
    MCNAUTICA("gasopod_mcnautica", "animation.gasopod_mcnautica.move", "mcnautica", "MIT", new Egg(0x57624B, 0xF4FF90), new Body(1.489F, 4.0F, 3.71F), 1.396F),

    /** The Bedrock add-on {@code subnautica addon v4}: fifteen bones, and drawn smallest, so it is scaled furthest. */
    ADDON("gasopod_addon", "animation.sa_gasopod.swim", "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0x48594B, 0xA0BE23), new Body(3.060F, 4.0F, 3.25F), 0.131F);

    private final String model;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;
    private final float lift;

    GasopodVariant(String model, String animation, String donor, String licence, Egg egg, Body body, float lift)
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
