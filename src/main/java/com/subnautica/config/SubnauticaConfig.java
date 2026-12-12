package com.subnautica.config;

import com.subnautica.entity.AmpeelVariant;
import com.subnautica.entity.BleederVariant;
import com.subnautica.entity.CrashfishVariant;
import com.subnautica.entity.PeeperVariant;
import com.subnautica.entity.StalkerVariant;
import com.subnautica.survival.SurvivalTuning;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Configuration ownership for the whole mod, settled in P0 so later phases add keys instead of
 * inventing config systems.
 *
 * <p>
 * Two files, and the split is the point:
 *
 * <ul>
 * <li><b>Server</b> ({@link ModConfig.Type#SERVER}) owns what the world does. It is written to
 * {@code config/subnautica-server.toml}, a world overrides it from its own {@code serverconfig}
 * folder, and it is synced to joining clients. So single-player and a dedicated server are
 * configured the same way, and no client can disagree with the server about a gameplay rule.
 * <li><b>Client</b> owns presentation only: water, fog, lighting, camera and HUD. A player may
 * always turn those off without affecting anyone else.
 * </ul>
 *
 * <p>
 * The defaults encode the P0 rule. An enabled mod dimension does everything it can, because
 * entering one is already the player's choice; every other dimension, the Overworld included, does
 * nothing until it is opted in, one category at a time. {@link FeatureSettings} is the only place
 * that resolves those two halves into a yes or no.
 */
public final class SubnauticaConfig
{
    /** Server settings: what each dimension does, and what dimensions outside the mod opt into. */
    public static final ModConfigSpec SERVER_SPEC;

    /** Client-side presentation preferences. P2 reads these; nothing in them changes gameplay. */
    public static final ModConfigSpec CLIENT_SPEC;

    private static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_DIMENSIONS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_FEATURES;
    private static final Map<Feature, ModConfigSpec.BooleanValue> OTHER_DIMENSION_OPT_INS = new EnumMap<>(Feature.class);

    private static final ModConfigSpec.EnumValue<PeeperVariant> NATURAL_PEEPER_MODEL;
    private static final ModConfigSpec.EnumValue<BleederVariant> NATURAL_BLEEDER_MODEL;
    private static final ModConfigSpec.EnumValue<CrashfishVariant> NATURAL_CRASHFISH_MODEL;
    private static final ModConfigSpec.EnumValue<StalkerVariant> NATURAL_STALKER_MODEL;
    private static final ModConfigSpec.EnumValue<AmpeelVariant> NATURAL_AMPEEL_MODEL;

    private static final ModConfigSpec.IntValue BREATH_TICKS;
    private static final ModConfigSpec.IntValue RESPIRATION_BONUS_TICKS;
    private static final ModConfigSpec.DoubleValue BREATH_REFILL_PER_TICK;
    private static final ModConfigSpec.IntValue SAFE_DEPTH;
    private static final ModConfigSpec.IntValue DEPTH_PENALTY_INTERVAL;
    private static final ModConfigSpec.IntValue TANK_REFILL_PER_TICK;
    private static final ModConfigSpec.IntValue TANK_TRANSFER_CHUNK;
    private static final ModConfigSpec.DoubleValue DROWNING_DAMAGE_PER_SECOND;
    private static final ModConfigSpec.IntValue PRESSURE_SAFE_DEPTH;
    private static final ModConfigSpec.DoubleValue PRESSURE_DAMAGE_PER_SECOND;

    /** Mod water rendering. */
    public static final ModConfigSpec.BooleanValue WATER;
    /** Mod underwater fog. */
    public static final ModConfigSpec.BooleanValue FOG;
    /** Mod light attenuation with depth. */
    public static final ModConfigSpec.BooleanValue LIGHTING;
    /** Mod camera behaviour, including cinematic camera moves. */
    public static final ModConfigSpec.BooleanValue CAMERA;
    /** Mod HUD elements, such as the oxygen and depth readouts. */
    public static final ModConfigSpec.BooleanValue HUD;
    /** The screen darkening that closes in as the air runs out. */
    public static final ModConfigSpec.BooleanValue OXYGEN_VIGNETTE;

    /** The PDA's voice. Muting it silences the sound and the caption both. */
    public static final ModConfigSpec.BooleanValue VOICE_LINES;
    /** Whether the above apply in dimensions that are not ours, the Overworld included. */
    public static final ModConfigSpec.BooleanValue APPLY_OUTSIDE_MOD_DIMENSIONS;

    /**
     * The two lists above are read on spawn attempts and on every tick of a survival rule, so they
     * are parsed once per config load rather than per query. A config can reload on any thread, so
     * the fields are volatile and always hold an immutable set: readers either see the old set or
     * the new one, never a set being filled.
     */
    private static volatile Set<String> disabledDimensions = Set.of();
    private static volatile Set<String> disabledFeatures = Set.of();

    /**
     * The survival numbers as one immutable snapshot, rebuilt on config load. The loop reads them
     * every tick for every player, and the rules take them as an argument so they can be tested
     * without a config at all.
     */
    private static volatile SurvivalTuning survivalTuning = SurvivalTuning.DEFAULTS;
    private static volatile PeeperVariant naturalPeeperModel = PeeperVariant.EMBER;
    private static volatile BleederVariant naturalBleederModel = BleederVariant.EMBER;
    private static volatile CrashfishVariant naturalCrashfishModel = CrashfishVariant.EMBER;
    private static volatile StalkerVariant naturalStalkerModel = StalkerVariant.EMBER;
    private static volatile AmpeelVariant naturalAmpeelModel = AmpeelVariant.EMBER;

    static
    {
        ModConfigSpec.Builder server = new ModConfigSpec.Builder();

        server.comment("Mod dimensions. An enabled one has all of its features on; these are the off switches.").push("dimensions");
        DISABLED_DIMENSIONS = server
            .comment("Mod dimensions switched off entirely: no generation, no spawns, no story, no travel to them.", "Dimension ids as the registry spells them, for example \"subnautica:crater\".")
            .defineListAllowEmpty("disabled", List.of(), () -> "subnautica:crater", SubnauticaConfig::isDimensionId);
        DISABLED_FEATURES = server.comment("Single rules switched off in one dimension, written \"<dimension id>/<feature>\".",
            "This is the per-dimension off switch for anything that happens automatically.", "Features: " + Feature.keyList())
            .defineListAllowEmpty("disabled_features", List.of(), () -> "subnautica:crater/story", SubnauticaConfig::isFeatureEntry);
        server.pop();

        server.comment("Opt-ins for every dimension that is not ours, the Overworld first among them.", "All off, so an unmodified world stays unmodified. Each line is independent: creatures can be",
            "turned on in the Overworld while its generation, story and survival rules stay vanilla.").push("other_dimensions");
        for (Feature feature : Feature.values())
        {
            OTHER_DIMENSION_OPT_INS.put(feature, server.comment(feature.description()).define(feature.key(), false));
        }
        server.pop();

        server.comment("Creatures. While a species still has competing models from several donor mods, these pick",
            "the one natural spawning uses. Spawn eggs are unaffected: there is one egg per model and each", "spawns its own, whatever is set here. A setting goes once that species' model is chosen.",
            "The defaults follow one rule: Subnautica Ember where it drew the creature, subnautica_flow", "where it did not, because Ember's models are consistently the most detailed.")
            .push("creatures");
        NATURAL_PEEPER_MODEL = server
            .comment("Which model a naturally spawned peeper wears, while there is more than one to choose from.",
                "Ten are in the mod, one from every donor that drew a peeper: FLOW, FLOW_ARCTIC, LOSTRIVER, ZOLI,",
                "EMBER, EMBER_ARCTIC, AFTERZERO, BELOWZERO, BELOWZERO_ARCTIC, MINENAUTICA. Each has its own spawn", "egg, which names its donor and is unaffected by this setting.")
            .defineEnum("natural_peeper_model", PeeperVariant.EMBER);
        NATURAL_BLEEDER_MODEL = server
            .comment("Which model a naturally spawned bleeder wears, while there is more than one to choose from.",
                "Four are in the mod: FLOW, EMBER, MCNAUTICA, BELOWZERO. Only subnautica_flow shipped a model",
                "file; the other three were recovered from their donors' Java. Each has its own spawn egg,", "which names its donor and is unaffected by this setting.")
            .defineEnum("natural_bleeder_model", BleederVariant.EMBER);
        NATURAL_CRASHFISH_MODEL = server
            .comment("Which model a naturally spawned crashfish wears, while there is more than one to choose from.",
                "Five are in the mod: FLOW, ZOLI, CRASHFISHMOD, MCNAUTICA, EMBER. Each has its own spawn egg,", "which names its donor and is unaffected by this setting.")
            .defineEnum("natural_crashfish_model", CrashfishVariant.EMBER);
        NATURAL_STALKER_MODEL = server
            .comment("Which model a naturally spawned stalker wears, while there is more than one to choose from.",
                "Four are in the mod: EMBER, FLOW, LOSTRIVER, ZOLI. Each has its own spawn egg, which names", "its donor and is unaffected by this setting.")
            .defineEnum("natural_stalker_model", StalkerVariant.EMBER);
        NATURAL_AMPEEL_MODEL = server
            .comment("Which model a naturally spawned ampeel wears, while there is more than one to choose from.",
                "Four are in the mod: EMBER, FLOW, ZOLI, MCNAUTICA. Each has its own spawn egg, which names", "its donor and is unaffected by this setting.")
            .defineEnum("natural_ampeel_model", AmpeelVariant.EMBER);
        server.pop();

        server.comment("The survival loop: how long a breath lasts, how depth costs air, and what", "running out of it does. These only apply where the matching feature is on.",
            "Air is measured in ticks of surface breathing, 20 ticks to the second, which is the", "same unit a tank holds, so one number means the same thing everywhere.",
            "The defaults come from the BetterDiving donor and are a starting point for tuning", "after test dives, not balanced values.").push("survival");
        BREATH_TICKS = server.comment("Personal breath capacity in ticks. 900 is 45 seconds at the surface.").defineInRange("breath_ticks", 900, 1, 1_000_000);
        RESPIRATION_BONUS_TICKS = server.comment("Extra capacity per level of Respiration. Raising capacity rather than skipping", "random ticks keeps the bar readable.")
            .defineInRange("respiration_bonus_ticks", 300, 0, 1_000_000);
        BREATH_REFILL_PER_TICK = server.comment("Breath regained per tick in breathable air.").defineInRange("breath_refill_per_tick", 25.0D, 0.0D, 10_000.0D);
        SAFE_DEPTH = server.comment("Blocks below sea level that cost no extra air. Diving gear raises this from P5 on.").defineInRange("safe_depth", 20, 0, 4096);
        DEPTH_PENALTY_INTERVAL = server.comment("Every this many blocks below the safe depth costs one more unit of air per second.").defineInRange("depth_penalty_interval", 4, 1, 4096);
        TANK_REFILL_PER_TICK = server.comment("Tank charge regained per tick in breathable air. Deliberately slow.").defineInRange("tank_refill_per_tick", 2, 0, 10_000);
        TANK_TRANSFER_CHUNK = server
            .comment("Air moved from the tank into the lungs at once, in ticks. 20 is one second's worth:", "a tank is breathed from in gulps, so surfacing does not hand back what was taken.")
            .defineInRange("tank_transfer_chunk", 20, 1, 10_000);
        DROWNING_DAMAGE_PER_SECOND = server.comment("Damage per second once lungs and tank are both empty.").defineInRange("drowning_damage_per_second", 2.0D, 0.0D, 1024.0D);
        PRESSURE_SAFE_DEPTH = server.comment("Blocks below sea level a submerged player survives without pressure damage.").defineInRange("pressure_safe_depth", 200, 0, 4096);
        PRESSURE_DAMAGE_PER_SECOND = server.comment("Damage per second below that depth, while submerged.").defineInRange("pressure_damage_per_second", 1.0D, 0.0D, 1024.0D);
        server.pop();

        SERVER_SPEC = server.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        client.comment("What this mod draws. None of these change gameplay, so they are the player's to set.", "P2 is where they start taking effect.").push("presentation");
        WATER = client.comment("Use the mod's water appearance.").define("water", true);
        FOG = client.comment("Use the mod's underwater fog.").define("fog", true);
        LIGHTING = client.comment("Dim light with depth.").define("lighting", true);
        CAMERA = client.comment("Use the mod's camera behaviour, cinematic scenes included.").define("camera", true);
        HUD = client.comment("Draw the mod's HUD elements, such as oxygen and depth.").define("hud", true);
        OXYGEN_VIGNETTE = client.comment("Darken the edges of the screen as the air runs out.").define("oxygen_vignette", true);
        VOICE_LINES = client.comment("Let the PDA speak: a sound and a line of text when something happens.", "Muting it silences both, and nothing is queued up while it is off.")
            .define("voice_lines", true);
        APPLY_OUTSIDE_MOD_DIMENSIONS = client
            .comment("Use the settings above in dimensions that are not ours, the Overworld included.", "Off, so an unmodified world looks unmodified: our water is a different colour and",
                "far murkier than Minecraft's, which is wanted in our ocean and a surprise in yours.", "This is a client setting because it changes nothing but what you see.")
            .define("apply_outside_mod_dimensions", false);
        client.pop();

        CLIENT_SPEC = client.build();
    }

    private SubnauticaConfig()
    {}

    /** Registers the server config and keeps the parsed lists current. Called from the mod constructor. */
    public static void registerServer(ModContainer container, IEventBus modEventBus)
    {
        container.registerConfig(ModConfig.Type.SERVER, SERVER_SPEC);
        modEventBus.addListener(ModConfigEvent.Loading.class, event -> reread(event.getConfig()));
        modEventBus.addListener(ModConfigEvent.Reloading.class, event -> reread(event.getConfig()));
        // Leaving a world must not carry its settings into the next one.
        modEventBus.addListener(ModConfigEvent.Unloading.class, event -> forget(event.getConfig()));
    }

    /** Registers the client config. Called from the client entry point only. */
    public static void registerClient(ModContainer container)
    {
        container.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
    }

    /** Which model a naturally spawned peeper wears, while there is more than one to choose from. */
    public static PeeperVariant naturalPeeperModel()
    {
        return naturalPeeperModel;
    }

    /** Which model a naturally spawned bleeder wears. Spawn eggs ignore this; each carries its own. */
    public static BleederVariant naturalBleederModel()
    {
        return naturalBleederModel;
    }

    /** Which model a naturally spawned crashfish wears. Spawn eggs ignore this; each carries its own. */
    public static CrashfishVariant naturalCrashfishModel()
    {
        return naturalCrashfishModel;
    }

    /** Which model a naturally spawned stalker wears. Spawn eggs ignore this; each carries its own. */
    public static StalkerVariant naturalStalkerModel()
    {
        return naturalStalkerModel;
    }

    /** Which model a naturally spawned ampeel wears. Spawn eggs ignore this; each carries its own. */
    public static AmpeelVariant naturalAmpeelModel()
    {
        return naturalAmpeelModel;
    }

    /** The survival numbers in force, or the defaults while no world config is loaded. */
    public static SurvivalTuning survivalTuning()
    {
        return survivalTuning;
    }

    static boolean isDimensionDisabled(ResourceLocation dimension)
    {
        return disabledDimensions.contains(dimension.toString());
    }

    static boolean isFeatureDisabled(ResourceLocation dimension, Feature feature)
    {
        return disabledFeatures.contains(dimension + "/" + feature.key());
    }

    static boolean isOptedIn(Feature feature)
    {
        // Reading a config value before its file is loaded throws, and this gets asked early: during
        // registry setup, and on a client that has not joined a server yet. The default is the honest
        // answer there, and it is also the safe one, since nothing is opted in by default.
        return SERVER_SPEC.isLoaded() && OTHER_DIMENSION_OPT_INS.get(feature).getAsBoolean();
    }

    private static void reread(ModConfig config)
    {
        if (config.getSpec() == SERVER_SPEC)
        {
            disabledDimensions = Set.copyOf(DISABLED_DIMENSIONS.get());
            disabledFeatures = Set.copyOf(DISABLED_FEATURES.get());
            naturalPeeperModel = NATURAL_PEEPER_MODEL.get();
            naturalBleederModel = NATURAL_BLEEDER_MODEL.get();
            naturalCrashfishModel = NATURAL_CRASHFISH_MODEL.get();
            naturalStalkerModel = NATURAL_STALKER_MODEL.get();
            naturalAmpeelModel = NATURAL_AMPEEL_MODEL.get();
            survivalTuning = new SurvivalTuning(BREATH_TICKS.getAsInt(), RESPIRATION_BONUS_TICKS.getAsInt(), BREATH_REFILL_PER_TICK.get().floatValue(), SAFE_DEPTH.getAsInt(),
                DEPTH_PENALTY_INTERVAL.getAsInt(), TANK_REFILL_PER_TICK.getAsInt(), TANK_TRANSFER_CHUNK.getAsInt(), DROWNING_DAMAGE_PER_SECOND.get().floatValue(), PRESSURE_SAFE_DEPTH.getAsInt(),
                PRESSURE_DAMAGE_PER_SECOND.get().floatValue());
        }
    }

    private static void forget(ModConfig config)
    {
        if (config.getSpec() == SERVER_SPEC)
        {
            disabledDimensions = Set.of();
            disabledFeatures = Set.of();
            survivalTuning = SurvivalTuning.DEFAULTS;
        }
    }

    private static boolean isDimensionId(Object value)
    {
        return value instanceof String id && ResourceLocation.tryParse(id) != null;
    }

    private static boolean isFeatureEntry(Object value)
    {
        if (!(value instanceof String entry))
        {
            return false;
        }
        int separator = entry.lastIndexOf('/');
        return separator > 0 && isDimensionId(entry.substring(0, separator)) && Feature.byKey(entry.substring(separator + 1)).isPresent();
    }
}
