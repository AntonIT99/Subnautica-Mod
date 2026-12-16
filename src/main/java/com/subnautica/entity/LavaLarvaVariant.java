package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The donors' lava larvae, kept side by side until one is chosen.
 *
 * <p>
 * {@code subnautica_flow} shipped a model file; {@code se} and {@code mcnautica} keep theirs in
 * Java and were recovered by {@code scripts/convert-java-model.py}. The wiki gives no length for
 * the larva, so each is scaled to an estimated metre: a mid-sized animal, as the wiki calls it,
 * well short of the lava lizard that eats it off a hull. Flow's and Ember's glow along the mouth
 * and the flank, as the game's does.
 */
public enum LavaLarvaVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: five bones in a row, the only body here that bends as it swims. */
    FLOW("lava_larva_flow", "lava_larva_flow", "animation.LavaLarva.swim", "subnautica_flow", "Academic Free License v3.0", new Egg(0x332A44, 0xD24448), new Body(0.513F, 1.0F, 0.25F)),

    /** Subnautica Ember, recovered: thirty-two bones, and only an idle, which it plays as it swims. */
    EMBER("lava_larva_ember", "lava_larva_ember", "animation.lava_larva_ember.idle", "se (Subnautica Ember)", "All Rights Reserved", new Egg(0x262B4F, 0xFC7754), new Body(0.502F, 1.0F, 0.35F)),

    /** {@code mcnautica}, recovered: four bones, with a swim and a rest. */
    MCNAUTICA("lava_larva_mcnautica", "lava_larva_mcnautica", "animation.lava_larva_mcnautica.move", "mcnautica", "MIT", new Egg(0x363263, 0xFFC080), new Body(0.727F, 1.0F, 0.27F)),

    /**
     * The 4546B resource pack's: its own item model, held by an invisible zombie as that map held
     * it. Last, because the variant travels as its ordinal.
     */
    PACK_4546B("lava_larva_4546b", "lava_larva_4546b", Pack4546B.NO_ANIMATION, Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x2E2643, 0x453A64), new Body(1.0F, 1.0F, 0.53F));
    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final Egg egg;
    private final Body body;

    LavaLarvaVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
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
