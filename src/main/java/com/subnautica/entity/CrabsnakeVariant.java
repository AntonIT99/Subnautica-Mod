package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' crabsnakes. All three are long: the shortest is seven blocks of model before it is
 * scaled down, and zoli2D's is fourteen.
 *
 * <p>
 * There is no Ember variant here, which is why the natural default falls to {@code
 * subnautica_flow}. {@code se} splits the animal into a head entity and a tail entity, and the
 * head alone comes back as eight bones, six cubes and no animation at all. A head is not a
 * crabsnake, and joining it to the tail would mean deciding where the two meet - which the donor
 * does with entity logic we are not taking.
 */
public enum CrabsnakeVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: eight tail segments with paired flaps, a head and two fangs. */
    FLOW("crabsnake_flow", "crabsnake_flow", "animation.Crabsnake.walk", "subnautica_flow", "Academic Free License v3.0", new Egg(0xDE9CCB, 0xFCF4F9), new Body(2.894F, 4.0F, 1.95F)),

    /** zoli2D's, the longest as drawn and the plainest rig. */
    ZOLI("crabsnake_zoli", "crabsnake_zoli", "swim", "zoli2D's Subnautica", "All Rights Reserved", new Egg(0xE169DB, 0xFFF899), new Body(1.786F, 4.0F, 1.79F)),

    /** {@code mcnautica}, recovered, with its move, idle and attack sampled into keyframes. */
    MCNAUTICA("crabsnake_mcnautica", "crabsnake_mcnautica", "animation.crabsnake_mcnautica.move", "mcnautica", "MIT", new Egg(0xCA96BC, 0xE4EEFA), new Body(4.477F, 4.0F, 4.0F)),

    /**
     * The 4546B resource pack's: its own item models, worn and held by an invisible humanoid as
     * that map drew it. The model names a dress, so GeckoLib never draws it and the animation
     * name is never looked up. Kept in place, because the variant travels as its ordinal.
     */
    PACK_4546B("crabsnake_4546b", "crabsnake_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0xAB8C91, 0xC8EDED), new Body(1.0F, 4.0F, 2.63F)),

    /** The Bedrock add-on {@code subnautica addon v4}: thirteen bones, seven of them tail. */
    ADDON("crabsnake_addon", "crabsnake_addon", "animation.sa_crabsnake.swim", "subnautica addon v4 (Bedrock)", "unrecorded", new Egg(0xC595AF, 0xFEFCFF), new Body(3.066F, 4.0F, 2.5F));

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    CrabsnakeVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
    public String key()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
