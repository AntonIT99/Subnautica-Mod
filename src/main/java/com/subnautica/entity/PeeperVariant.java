package com.subnautica.entity;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The peeper's competing models, so they can be judged side by side in a running client instead of
 * from their bone counts. All are donors; an invented one was dropped once the project settled on
 * taking existing models, and none is left out for its licence.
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
    FLOW("peeper_flow", "animation.Peeper.swim", "subnautica_flow", "Academic Free License v3.0", 0x2F4128, 0xE0C000),

    /** {@code lostriver} and {@code mcnautica}, MIT, byte-identical in both: one bone, 64×64. */
    LOSTRIVER("peeper_lostriver", "animation.model.idle", "lostriver", "MIT", 0x283A5E, 0xC0A040),

    /**
     * {@code zoli2D}, where it is called {@code newpeeper}: one bone, and All Rights Reserved.
     * Imported anyway, because the comparison is made by looking and a model left out of it cannot
     * be looked at. The licence is recorded in the inventory, where it matters if this is ever
     * published.
     */
    ZOLI("peeper_zoli", "idle", "zoli2D's Subnautica", "All Rights Reserved", 0x506186, 0xC0C000);

    private static final PeeperVariant[] ALL = values();

    private final String asset;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final int eggBackground;
    private final int eggHighlight;

    PeeperVariant(String asset, String animation, String donor, String licence, int eggBackground, int eggHighlight)
    {
        this.asset = asset;
        this.swim = RawAnimation.begin().thenLoop(animation);
        this.donor = donor;
        this.licence = licence;
        this.eggBackground = eggBackground;
        this.eggHighlight = eggHighlight;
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

    /** The mod this model came out of, named in the spawn egg's tooltip so a comparison is attributable. */
    public String donor()
    {
        return this.donor;
    }

    /** Carried for the day any of this is published; it decides nothing while the project is private. */
    public String licence()
    {
        return this.licence;
    }

    /**
     * The spawn egg's two colours, taken from the texture's own mean and its brightest accent, so
     * the eggs in a creative tab sort themselves the way the fish do in the water.
     */
    public int eggBackground()
    {
        return this.eggBackground;
    }

    public int eggHighlight()
    {
        return this.eggHighlight;
    }

    /** The name this variant answers to in the config file. */
    public String key()
    {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Tolerant of nonsense, because the id arrives from saved data and from command NBT. */
    public static PeeperVariant byId(int id)
    {
        return id >= 0 && id < ALL.length ? ALL[id] : FLOW;
    }
}
