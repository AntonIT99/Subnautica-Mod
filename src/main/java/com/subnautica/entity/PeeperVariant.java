package com.subnautica.entity;

import java.util.Locale;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * Every peeper the donor material holds, so the choice between them is made by looking at them
 * swimming rather than by reading bone counts.
 *
 * <p>
 * Model and texture are separate because they do not always come from the same place: Below Zero's
 * arctic peeper is its ordinary peeper's model to the cube, with another skin on it. What they are
 * never separate for is convenience - a texture is drawn against one model's UV layout and looks
 * like nonsense on any other, which is why the donors that keep their models in Java had those
 * models recovered by {@code scripts/convert-java-model.py} rather than borrowing a body.
 *
 * <p>
 * The two egg colours are the texture's own mean and its brightest repeated colour, measured from
 * the file. Licences are carried here because the winner's has to be findable without working out
 * again which donor it came from; none of them kept a model out.
 */
public enum PeeperVariant implements FaunaVariant
{
    /** {@code subnautica_flow}: four bones, 128×128, its own glow map. */
    FLOW(Shared.FLOW_BODY, Shared.FLOW_BODY, Shared.SWIM, Shared.FLOW_DONOR, Shared.AFL, new Egg(0x2F4128, 0xFFDB00), new Body(0.645F, 0.5F, 0.4F)),

    /** The same donor's Below Zero arctic peeper, a separate model rather than a recolour. */
    FLOW_ARCTIC(Shared.ARCTIC_BODY, Shared.ARCTIC_BODY, Shared.SWIM_ARCTIC, Shared.FLOW_DONOR, Shared.AFL, new Egg(0xAAC8C7, 0xC8FF55), new Body(0.735F, 0.5F, 0.56F)),

    /** {@code lostriver}, byte-identical to {@code mcnautica}'s copy: one bone, 64×64. */
    LOSTRIVER("peeper_lostriver", "peeper_lostriver", "animation.model.idle", "lostriver", "MIT", new Egg(0x28395D, 0xC5AE45), new Body(1.333F, 0.5F, 0.42F)),

    /** {@code zoli2D}, where it is called {@code newpeeper}: one bone, 32×32. */
    ZOLI("peeper_zoli", "peeper_zoli", "idle", "zoli2D's Subnautica", Shared.RESERVED, new Egg(0x506186, 0xF8DD72), new Body(0.471F, 0.5F, 0.47F)),

    /** Subnautica Ember, recovered from its Java model: 14 bones, the best-jointed of the field. */
    EMBER("peeper_ember", "peeper_ember", "animation.peeper_ember.swim", Shared.EMBER_DONOR, Shared.RESERVED, new Egg(0x263925, 0xF9E989), new Body(0.598F, 0.5F, 0.51F)),

    /** Ember's arctic peeper, 15 bones, with a glow map it brought along. */
    EMBER_ARCTIC("peeper_ember_arctic", "peeper_ember_arctic", "animation.peeper_ember_arctic.swim", Shared.EMBER_DONOR, Shared.RESERVED, new Egg(0xAEBAC5, 0xEAEF66), new Body(0.645F, 0.5F, 0.56F)),

    /** {@code subanuticaafterzero}, whose licence field says "Not specified" in as many words. */
    AFTERZERO("peeper_afterzero", "peeper_afterzero", "animation.peeper_afterzero.animation", "subanuticaafterzero", "Not specified", new Egg(0xCDE3F7, 0xD0E6FB), new Body(0.235F, 0.5F, 0.24F)),

    /** The Below Zero asset dump. */
    BELOWZERO(Shared.BELOW_ZERO_BODY, Shared.BELOW_ZERO_BODY, Shared.SWIM_BELOW_ZERO, Shared.BELOW_ZERO_DONOR, Shared.UNRECORDED, new Egg(0x4C6848, 0xECF8FD), new Body(0.615F, 0.5F, 0.42F)),

    /** Its arctic peeper, which is the same model to the cube, so it wears the same body. */
    BELOWZERO_ARCTIC(Shared.BELOW_ZERO_BODY, "peeper_belowzero_arctic", Shared.SWIM_BELOW_ZERO, Shared.BELOW_ZERO_DONOR, Shared.UNRECORDED, new Egg(0xB2B0A7, 0xECF8FD), new Body(0.615F, 0.5F, 0.42F)),

    /** Minenautica, 31 bones. Its 1.7.10 build is the same fish with the pivots moved. */
    MINENAUTICA("peeper_minenautica", "peeper_minenautica", "animation.peeper_minenautica.swim", "Minenautica", Shared.UNRECORDED, new Egg(0x2B4F61, 0xFFF248), new Body(0.235F, 0.5F, 0.44F)),

    /**
     * The 4546B resource pack's: one flat picture, cut by {@code scripts/cut-sprite-model.py} into
     * a body, a tail and two fins so it can swim, with an animation of ours since it never had one.
     * Kept in place, because the variant travels as its ordinal and saved peepers must keep theirs.
     */
    PACK_4546B("peeper_4546b", "peeper_4546b", "animation.peeper_4546b.swim", Pack4546B.DONOR, Pack4546B.LICENCE, new Egg(0x32573E, 0xF5F3A7), new Body(0.5F, 0.5F, 0.42F)),

    /** The Bedrock add-on {@code subnautica addon v4}: seven bones, the tail in four. */
    ADDON("peeper_addon", "peeper_addon", "animation.sa_peeper.swim", "subnautica addon v4 (Bedrock)", Shared.UNRECORDED, new Egg(0x616B66, 0xFFFF6F), new Body(0.421F, 0.5F, 0.47F));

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
        private static final String SWIM = "animation.Peeper.swim";
        private static final String SWIM_ARCTIC = "animation.ArcticPeeper.swim";
        private static final String FLOW_DONOR = "subnautica_flow";
        private static final String EMBER_DONOR = "se (Subnautica Ember)";
        private static final String BELOW_ZERO_BODY = "peeper_belowzero";
        private static final String BELOW_ZERO_DONOR = "Below Zero";
        private static final String SWIM_BELOW_ZERO = "animation.peeper_belowzero.swim";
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
    private final Egg egg;
    private final Body body;

    PeeperVariant(String model, String texture, String animation, String donor, String licence, Egg egg, Body body)
    {
        this.model = model;
        this.texture = texture;
        this.swim = RawAnimation.begin().thenLoop(animation);
        this.donor = donor;
        this.licence = licence;
        this.egg = egg;
        this.body = body;
    }

    /** The geometry and animation files this variant wears. */
    @Override
    public String model()
    {
        return this.model;
    }

    /**
     * The texture, which is not always the model's own: a donor that shipped no geometry lends its
     * texture to one that did. GeckoLib finds the matching glow map from this name too.
     */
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

    /** The mod this came out of, named in the spawn egg's tooltip so a comparison is attributable. */
    @Override
    public String donor()
    {
        return this.donor;
    }

    /** Carried for the day any of this is published; it decides nothing while the project is private. */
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

    /** The name this variant answers to in the config file and in its spawn egg's id. */
    @Override
    public String key()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Tolerant of nonsense, because the id arrives from saved data and from command NBT. */
    public static PeeperVariant byId(int id)
    {
        return id >= 0 && id < ALL.length ? ALL[id] : FLOW;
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
