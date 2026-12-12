package com.subnautica.entity;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The peeper's competing models, so they can be judged side by side in a running client instead of
 * from their bone counts. Both are donors; an invented one was dropped once the project settled on
 * taking existing models.
 *
 * <p>
 * Each donor names its own animation, and the names do not follow a convention:
 * {@code subnautica_flow} capitalises the species, and the Lost River model has only an idle. Code
 * that guesses a name gets a motionless fish and no error at all, which is why the name is written
 * down beside the asset it belongs to rather than derived.
 *
 * <p>
 * This is a comparison, not a feature. Once a model is chosen the others go, and the chosen one
 * becomes the only peeper.
 */
public enum PeeperVariant
{
    /** {@code subnautica_flow}, Academic Free License v3.0: four bones, 128×128, with a glow map. */
    FLOW("peeper_flow", "animation.Peeper.swim"),

    /** {@code lostriver} and {@code mcnautica}, MIT, byte-identical in both: one bone, 64×64. */
    LOSTRIVER("peeper_lostriver", "animation.model.idle");

    private static final PeeperVariant[] ALL = values();

    private final String asset;
    private final RawAnimation swim;

    PeeperVariant(String asset, String animation)
    {
        this.asset = asset;
        this.swim = RawAnimation.begin().thenLoop(animation);
    }

    /** The base name of this variant's geometry, texture and animation files. */
    public String asset()
    {
        return this.asset;
    }

    public RawAnimation swim()
    {
        return this.swim;
    }

    /** Tolerant of nonsense, because the id arrives from saved data and from command NBT. */
    public static PeeperVariant byId(int id)
    {
        return id >= 0 && id < ALL.length ? ALL[id] : FLOW;
    }
}
