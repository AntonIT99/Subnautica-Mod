package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * Every peeper the donor material holds, so the choice between them is made by looking at them
 * swimming rather than by reading bone counts.
 *
 * <p>
 * Model and texture are separate on purpose. Four donors shipped geometry; nine more drew a peeper
 * and shipped only the texture, because their models are compiled Java rather than data. Those
 * textures wear the best-jointed body we have. A texture drawn against another model's UV layout
 * will not line up, and seeing which ones do is the point.
 *
 * <p>
 * The two egg colours are the texture's own mean and its brightest repeated colour, measured from
 * the file, so the eggs in a creative tab sort themselves the way the fish do in the water.
 * Licences are carried here because the winner's has to be findable without working out again
 * which donor it came from; none of them kept a model out.
 *
 * <p>
 * All of this is a comparison, not a feature. One variant survives it, and the rest of this file
 * goes with the losers.
 */
public enum PeeperVariant
{
    /** {@code subnautica_flow}: four bones, 128×128, its own glow map. The reference body. */
    FLOW(Shared.FLOW_BODY, Shared.FLOW_BODY, Shared.SWIM, Shared.FLOW_DONOR, Shared.AFL, 0x2F4128, 0xFFDB00),

    /** The same donor's Below Zero arctic peeper, a separate model rather than a recolour. */
    FLOW_ARCTIC(Shared.ARCTIC_BODY, Shared.ARCTIC_BODY, Shared.SWIM_ARCTIC, Shared.FLOW_DONOR, Shared.AFL, 0xAAC8C7, 0xC8FF55),

    /** {@code lostriver}, byte-identical to {@code mcnautica}'s copy: one bone, 64×64. */
    LOSTRIVER("peeper_lostriver", "peeper_lostriver", "animation.model.idle", "lostriver", "MIT", 0x28395D, 0xC5AE45),

    /** {@code zoli2D}, where it is called {@code newpeeper}: one bone, 32×32. */
    ZOLI(Shared.ZOLI_BODY, Shared.ZOLI_BODY, "idle", Shared.ZOLI_DONOR, Shared.RESERVED, 0x506186, 0xF8DD72),

    /** The older texture the same donor still ships beside it, on the same body. */
    ZOLI_OLD(Shared.ZOLI_BODY, "peeper_zoli_old", "idle", Shared.ZOLI_DONOR, Shared.RESERVED, 0x516257, 0xF8DD72),

    /** Subnautica Ember's texture. It has 143 mobs and not one geometry; all of it is compiled. */
    EMBER(Shared.FLOW_BODY, "peeper_ember", Shared.SWIM, Shared.EMBER_DONOR, Shared.RESERVED, 0x263925, 0xF9E989),

    /** Ember's arctic peeper, which brought a glow map with it. */
    EMBER_ARCTIC(Shared.ARCTIC_BODY, "peeper_ember_arctic", Shared.SWIM_ARCTIC, Shared.EMBER_DONOR, Shared.RESERVED, 0xAEBAC5, 0xEAEF66),

    /** {@code subanuticaafterzero}, whose licence field says "Not specified" in as many words. */
    AFTERZERO(Shared.ARCTIC_BODY, "peeper_afterzero", Shared.SWIM_ARCTIC, "subanuticaafterzero", "Not specified", 0xCDE3F7, 0xD0E6FB),

    /** Minenautica 1.12-era. */
    MINENAUTICA12(Shared.FLOW_BODY, "peeper_minenautica12", Shared.SWIM, "Minenautica v1.2.0", Shared.UNRECORDED, 0x2C5263, 0xFFF248),

    /** Minenautica 1.13-era, close enough to the other that the difference is the interesting part. */
    MINENAUTICA13(Shared.FLOW_BODY, "peeper_minenautica13", Shared.SWIM, "1.13.2 minenautica", Shared.UNRECORDED, 0x2B4F61, 0xFFF248),

    /** The Below Zero asset dump, at 256×256 the largest texture of the set. */
    BELOWZERO(Shared.FLOW_BODY, "peeper_belowzero", Shared.SWIM, Shared.BELOW_ZERO_DONOR, Shared.UNRECORDED, 0x4C6848, 0xECF8FD),

    /** Its arctic peeper, with a glow map. */
    BELOWZERO_ARCTIC(Shared.ARCTIC_BODY, "peeper_belowzero_arctic", Shared.SWIM_ARCTIC, Shared.BELOW_ZERO_DONOR, Shared.UNRECORDED, 0xB2B0A7, 0xECF8FD),

    /**
     * The 4546B resource pack. Its ordinary texture is a 1×1 transparent stub and the fish is drawn
     * entirely in the Optifine emissive layer, so what is imported here is that emissive file.
     */
    PACK4546B(Shared.FLOW_BODY, "peeper_pack4546b", Shared.SWIM, "4546B Resource Pack", Shared.UNRECORDED, 0x33583E, 0x528C64);

    private static final PeeperVariant[] ALL = values();

    /**
     * The literals the variants share. They sit in a holder because an enum constant's arguments
     * may not name a static field of the enum itself, and nine of the thirteen wear one of two
     * bodies: the repetition is the point, not an accident worth spelling out thirteen times.
     */
    private static final class Shared
    {
        private static final String FLOW_BODY = "peeper_flow";
        private static final String ARCTIC_BODY = "peeper_flow_arctic";
        private static final String ZOLI_BODY = "peeper_zoli";
        private static final String SWIM = "animation.Peeper.swim";
        private static final String SWIM_ARCTIC = "animation.ArcticPeeper.swim";
        private static final String FLOW_DONOR = "subnautica_flow";
        private static final String ZOLI_DONOR = "zoli2D's Subnautica";
        private static final String EMBER_DONOR = "se (Subnautica Ember)";
        private static final String BELOW_ZERO_DONOR = "Below Zero.zip";
        private static final String AFL = "Academic Free License v3.0";
        private static final String RESERVED = "All Rights Reserved";
        private static final String UNRECORDED = "unrecorded";

        private Shared()
        {}
    }

    private final String model;
    private final String texture;
    private final RawAnimation swim;
    private final String donor;
    private final String licence;
    private final int eggBackground;
    private final int eggHighlight;

    PeeperVariant(String model, String texture, String animation, String donor, String licence, int eggBackground, int eggHighlight)
    {
        this.model = model;
        this.texture = texture;
        this.swim = RawAnimation.begin().thenLoop(animation);
        this.donor = donor;
        this.licence = licence;
        this.eggBackground = eggBackground;
        this.eggHighlight = eggHighlight;
    }

    /** The geometry and animation files this variant wears. */
    public String model()
    {
        return this.model;
    }

    /**
     * The texture, which is not always the model's own: a donor that shipped no geometry lends its
     * texture to one that did. GeckoLib finds the matching glow map from this name too.
     */
    public String texture()
    {
        return this.texture;
    }

    public RawAnimation swim()
    {
        return this.swim;
    }

    /** The mod this came out of, named in the spawn egg's tooltip so a comparison is attributable. */
    public String donor()
    {
        return this.donor;
    }

    /** Carried for the day any of this is published; it decides nothing while the project is private. */
    public String licence()
    {
        return this.licence;
    }

    public int eggBackground()
    {
        return this.eggBackground;
    }

    public int eggHighlight()
    {
        return this.eggHighlight;
    }

    /** The name this variant answers to in the config file and in its spawn egg's id. */
    public String key()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Tolerant of nonsense, because the id arrives from saved data and from command NBT. */
    public static PeeperVariant byId(int id)
    {
        return id >= 0 && id < ALL.length ? ALL[id] : FLOW;
    }
}
