package com.subnautica.config;

import com.subnautica.entity.AmpeelVariant;
import com.subnautica.entity.BiterVariant;
import com.subnautica.entity.BladderfishVariant;
import com.subnautica.entity.BleederVariant;
import com.subnautica.entity.BlighterVariant;
import com.subnautica.entity.BloodCrawlerVariant;
import com.subnautica.entity.BonesharkVariant;
import com.subnautica.entity.BoomerangVariant;
import com.subnautica.entity.CaveCrawlerVariant;
import com.subnautica.entity.CrabsnakeVariant;
import com.subnautica.entity.CrabsquidVariant;
import com.subnautica.entity.CrashfishVariant;
import com.subnautica.entity.CuddlefishVariant;
import com.subnautica.entity.EyeyeVariant;
import com.subnautica.entity.GasopodVariant;
import com.subnautica.entity.GhostLeviathanVariant;
import com.subnautica.entity.HolefishVariant;
import com.subnautica.entity.HoverfishVariant;
import com.subnautica.entity.LavaLarvaVariant;
import com.subnautica.entity.LavaLizardVariant;
import com.subnautica.entity.MesmerVariant;
import com.subnautica.entity.PeeperVariant;
import com.subnautica.entity.ReaperLeviathanVariant;
import com.subnautica.entity.ReefbackLeviathanVariant;
import com.subnautica.entity.ReginaldVariant;
import com.subnautica.entity.RiverProwlerVariant;
import com.subnautica.entity.RockgrubVariant;
import com.subnautica.entity.SandsharkVariant;
import com.subnautica.entity.SeaDragonLeviathanVariant;
import com.subnautica.entity.SeaEmperorBabyVariant;
import com.subnautica.entity.SeaEmperorLeviathanVariant;
import com.subnautica.entity.SeaTreaderLeviathanVariant;
import com.subnautica.entity.StalkerVariant;
import com.subnautica.entity.WarperVariant;
import com.subnautica.survival.SurvivalTuning;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    private static final ModConfigSpec.ConfigValue<List<? extends String>> SPECIES_SPAWNS;
    private static final Map<Feature, ModConfigSpec.BooleanValue> OTHER_DIMENSION_OPT_INS = new EnumMap<>(Feature.class);

    /**
     * Every species' natural-model setting, so a config load reaches all of them.
     *
     * <p>
     * Each {@link NaturalModels} adds itself as it is built. This used to be a list written out by
     * hand, and five species added after it was written were never on it: their settings were
     * accepted, saved and ignored, and every one of them spawned its default model whatever the
     * file said. Filled once during class initialisation and only read after that.
     */
    private static final List<NaturalModels<?>> NATURAL_MODELS = new ArrayList<>();

    private static final NaturalModels<PeeperVariant> NATURAL_PEEPER_MODELS;
    private static final NaturalModels<BleederVariant> NATURAL_BLEEDER_MODELS;
    private static final NaturalModels<CrashfishVariant> NATURAL_CRASHFISH_MODELS;
    private static final NaturalModels<StalkerVariant> NATURAL_STALKER_MODELS;
    private static final NaturalModels<AmpeelVariant> NATURAL_AMPEEL_MODELS;
    private static final NaturalModels<MesmerVariant> NATURAL_MESMER_MODELS;
    private static final NaturalModels<CrabsnakeVariant> NATURAL_CRABSNAKE_MODELS;
    private static final NaturalModels<SandsharkVariant> NATURAL_SANDSHARK_MODELS;
    private static final NaturalModels<BladderfishVariant> NATURAL_BLADDERFISH_MODELS;
    private static final NaturalModels<HoverfishVariant> NATURAL_HOVERFISH_MODELS;
    private static final NaturalModels<RockgrubVariant> NATURAL_ROCKGRUB_MODELS;
    private static final NaturalModels<CuddlefishVariant> NATURAL_CUDDLEFISH_MODELS;
    private static final NaturalModels<BoomerangVariant> NATURAL_BOOMERANG_MODELS;
    private static final NaturalModels<HolefishVariant> NATURAL_HOLEFISH_MODELS;
    private static final NaturalModels<ReginaldVariant> NATURAL_REGINALD_MODELS;
    private static final NaturalModels<EyeyeVariant> NATURAL_EYEYE_MODELS;
    private static final NaturalModels<BiterVariant> NATURAL_BITER_MODELS;
    private static final NaturalModels<BlighterVariant> NATURAL_BLIGHTER_MODELS;
    private static final NaturalModels<CaveCrawlerVariant> NATURAL_CAVE_CRAWLER_MODELS;
    private static final NaturalModels<BloodCrawlerVariant> NATURAL_BLOOD_CRAWLER_MODELS;
    private static final NaturalModels<LavaLarvaVariant> NATURAL_LAVA_LARVA_MODELS;
    private static final NaturalModels<LavaLizardVariant> NATURAL_LAVA_LIZARD_MODELS;
    private static final NaturalModels<BonesharkVariant> NATURAL_BONESHARK_MODELS;
    private static final NaturalModels<ReaperLeviathanVariant> NATURAL_REAPER_LEVIATHAN_MODELS;
    private static final NaturalModels<GhostLeviathanVariant> NATURAL_GHOST_LEVIATHAN_MODELS;
    private static final NaturalModels<SeaDragonLeviathanVariant> NATURAL_SEA_DRAGON_LEVIATHAN_MODELS;
    private static final NaturalModels<ReefbackLeviathanVariant> NATURAL_REEFBACK_LEVIATHAN_MODELS;
    private static final NaturalModels<SeaTreaderLeviathanVariant> NATURAL_SEA_TREADER_LEVIATHAN_MODELS;
    private static final NaturalModels<SeaEmperorLeviathanVariant> NATURAL_SEA_EMPEROR_LEVIATHAN_MODELS;
    private static final NaturalModels<SeaEmperorBabyVariant> NATURAL_SEA_EMPEROR_BABY_MODELS;
    private static final NaturalModels<CrabsquidVariant> NATURAL_CRABSQUID_MODELS;
    private static final NaturalModels<RiverProwlerVariant> NATURAL_RIVER_PROWLER_MODELS;
    private static final NaturalModels<WarperVariant> NATURAL_WARPER_MODELS;
    private static final NaturalModels<GasopodVariant> NATURAL_GASOPOD_MODELS;
    private static final ModConfigSpec.DoubleValue NATURAL_SIZE_VARIATION;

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
    public static final ModConfigSpec.BooleanValue HYPNOSIS_OVERLAY;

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
    /** Cached like the two above, and read on the same spawn attempts. */
    private static volatile SpeciesSpawns speciesSpawns = SpeciesSpawns.NONE;

    /**
     * The survival numbers as one immutable snapshot, rebuilt on config load. The loop reads them
     * every tick for every player, and the rules take them as an argument so they can be tested
     * without a config at all.
     */
    private static volatile SurvivalTuning survivalTuning = SurvivalTuning.DEFAULTS;

    /** Cached like the rest: this is asked on every spawn, and the default stands until a load. */
    private static volatile float naturalSizeVariation = 0.15F;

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
        SPECIES_SPAWNS = server.comment("Single species allowed to spawn in one dimension, written \"<dimension id>/<species>\".",
            "The fine-grained form of natural_spawns above. That switch turns on every species in every", "dimension that is not ours; a line here turns on one species in one dimension and leaves",
            "everything else alone. Either is enough on its own, and a species listed here spawns even", "with natural_spawns off.",
            "The species is a creature's registry name without the namespace, for example \"peeper\".", "An entry naming a species or a dimension that does not exist is kept and does nothing, so",
            "a config can be written before the thing it names arrives.", "Invite deliberately: a peeper is a fish, but a warper teleports a player out of their vehicle,",
            "a mesmer takes over the screen and a crabsquid disables what they are carrying. Inviting one", "of those invites what it does, among players with no reason to expect it.")
            .defineListAllowEmpty("spawns", List.of(), () -> "minecraft:overworld/peeper", SpeciesSpawns::isEntry);
        server.pop();

        server.comment("List one or more variants per species. Each naturally spawned creature independently",
            "picks from the listed variants with equal chances. Each spawn egg still spawns its own variant.").push("creatures");
        NATURAL_PEEPER_MODELS = new NaturalModels<>(server, "peeper", PeeperVariant.EMBER);
        NATURAL_BLEEDER_MODELS = new NaturalModels<>(server, "bleeder", BleederVariant.EMBER);
        NATURAL_CRASHFISH_MODELS = new NaturalModels<>(server, "crashfish", CrashfishVariant.EMBER);
        NATURAL_STALKER_MODELS = new NaturalModels<>(server, "stalker", StalkerVariant.EMBER);
        NATURAL_AMPEEL_MODELS = new NaturalModels<>(server, "ampeel", AmpeelVariant.EMBER);
        NATURAL_MESMER_MODELS = new NaturalModels<>(server, "mesmer", MesmerVariant.EMBER);
        // Flow rather than Ember: se drew a crabsnake, but only as a head and a tail apart.
        NATURAL_CRABSNAKE_MODELS = new NaturalModels<>(server, "crabsnake", CrabsnakeVariant.FLOW);
        NATURAL_SANDSHARK_MODELS = new NaturalModels<>(server, "sandshark", SandsharkVariant.EMBER);
        NATURAL_BLADDERFISH_MODELS = new NaturalModels<>(server, "bladderfish", BladderfishVariant.EMBER);
        NATURAL_HOVERFISH_MODELS = new NaturalModels<>(server, "hoverfish", HoverfishVariant.EMBER);
        NATURAL_ROCKGRUB_MODELS = new NaturalModels<>(server, "rockgrub", RockgrubVariant.EMBER);
        NATURAL_CUDDLEFISH_MODELS = new NaturalModels<>(server, "cuddlefish", CuddlefishVariant.EMBER);
        NATURAL_BOOMERANG_MODELS = new NaturalModels<>(server, "boomerang", BoomerangVariant.EMBER);
        NATURAL_HOLEFISH_MODELS = new NaturalModels<>(server, "holefish", HolefishVariant.EMBER);
        NATURAL_REGINALD_MODELS = new NaturalModels<>(server, "reginald", ReginaldVariant.EMBER);
        // Ember's eyeye holds still - se drew it no animation - but the default stays Ember's, as
        // for every species Ember drew; flow's swims, and is one line of the server config away.
        NATURAL_EYEYE_MODELS = new NaturalModels<>(server, "eyeye", EyeyeVariant.EMBER);
        NATURAL_BITER_MODELS = new NaturalModels<>(server, "biter", BiterVariant.EMBER);
        NATURAL_BLIGHTER_MODELS = new NaturalModels<>(server, "blighter", BlighterVariant.EMBER);
        NATURAL_CAVE_CRAWLER_MODELS = new NaturalModels<>(server, "cave_crawler", CaveCrawlerVariant.EMBER);
        NATURAL_BLOOD_CRAWLER_MODELS = new NaturalModels<>(server, "blood_crawler", BloodCrawlerVariant.EMBER);
        NATURAL_LAVA_LARVA_MODELS = new NaturalModels<>(server, "lava_larva", LavaLarvaVariant.EMBER);
        NATURAL_LAVA_LIZARD_MODELS = new NaturalModels<>(server, "lava_lizard", LavaLizardVariant.EMBER);
        NATURAL_BONESHARK_MODELS = new NaturalModels<>(server, "boneshark", BonesharkVariant.EMBER);
        // Ember throughout. Its Reaper and its Ghost are a head and a row of segments, drawn that way.
        NATURAL_REAPER_LEVIATHAN_MODELS = new NaturalModels<>(server, "reaper_leviathan", ReaperLeviathanVariant.EMBER);
        NATURAL_GHOST_LEVIATHAN_MODELS = new NaturalModels<>(server, "ghost_leviathan", GhostLeviathanVariant.EMBER);
        NATURAL_SEA_DRAGON_LEVIATHAN_MODELS = new NaturalModels<>(server, "sea_dragon_leviathan", SeaDragonLeviathanVariant.EMBER);
        NATURAL_REEFBACK_LEVIATHAN_MODELS = new NaturalModels<>(server, "reefback_leviathan", ReefbackLeviathanVariant.EMBER);
        NATURAL_SEA_TREADER_LEVIATHAN_MODELS = new NaturalModels<>(server, "sea_treader_leviathan", SeaTreaderLeviathanVariant.PACK_4546B);
        NATURAL_SEA_EMPEROR_LEVIATHAN_MODELS = new NaturalModels<>(server, "sea_emperor_leviathan", SeaEmperorLeviathanVariant.EMBER);
        NATURAL_SEA_EMPEROR_BABY_MODELS = new NaturalModels<>(server, "sea_emperor_baby", SeaEmperorBabyVariant.EMBER);
        NATURAL_CRABSQUID_MODELS = new NaturalModels<>(server, "crabsquid", CrabsquidVariant.EMBER);
        NATURAL_RIVER_PROWLER_MODELS = new NaturalModels<>(server, "river_prowler", RiverProwlerVariant.EMBER);
        NATURAL_WARPER_MODELS = new NaturalModels<>(server, "warper", WarperVariant.EMBER);
        NATURAL_GASOPOD_MODELS = new NaturalModels<>(server, "gasopod", GasopodVariant.EMBER);
        NATURAL_SIZE_VARIATION = server
            .comment("How much individuals of one species differ in size, as a fraction either way.", "0.15 means a creature is drawn anywhere from 15 percent under to 15 percent over its ordinary",
                "size, with most near the middle and the extremes rare. Its hitbox follows what is drawn.", "Set to 0 for a fixed size, which is what every creature did before this setting existed.")
            .defineInRange("natural_size_variation", 0.15D, 0.0D, 0.5D);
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
        HYPNOSIS_OVERLAY = client.comment("Cloud the screen while a mesmer has hold of you.", "It is how the lure shows itself, and how a player learns that looking away breaks it.")
            .define("hypnosis_overlay", true);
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

    public static List<PeeperVariant> naturalPeeperModels()
    {
        return NATURAL_PEEPER_MODELS.enabled;
    }

    public static List<BleederVariant> naturalBleederModels()
    {
        return NATURAL_BLEEDER_MODELS.enabled;
    }

    public static List<CrashfishVariant> naturalCrashfishModels()
    {
        return NATURAL_CRASHFISH_MODELS.enabled;
    }

    public static List<StalkerVariant> naturalStalkerModels()
    {
        return NATURAL_STALKER_MODELS.enabled;
    }

    public static List<AmpeelVariant> naturalAmpeelModels()
    {
        return NATURAL_AMPEEL_MODELS.enabled;
    }

    public static List<MesmerVariant> naturalMesmerModels()
    {
        return NATURAL_MESMER_MODELS.enabled;
    }

    public static List<CrabsnakeVariant> naturalCrabsnakeModels()
    {
        return NATURAL_CRABSNAKE_MODELS.enabled;
    }

    public static List<SandsharkVariant> naturalSandsharkModels()
    {
        return NATURAL_SANDSHARK_MODELS.enabled;
    }

    public static List<BladderfishVariant> naturalBladderfishModels()
    {
        return NATURAL_BLADDERFISH_MODELS.enabled;
    }

    public static List<HoverfishVariant> naturalHoverfishModels()
    {
        return NATURAL_HOVERFISH_MODELS.enabled;
    }

    public static List<RockgrubVariant> naturalRockgrubModels()
    {
        return NATURAL_ROCKGRUB_MODELS.enabled;
    }

    public static List<CuddlefishVariant> naturalCuddlefishModels()
    {
        return NATURAL_CUDDLEFISH_MODELS.enabled;
    }

    public static List<BoomerangVariant> naturalBoomerangModels()
    {
        return NATURAL_BOOMERANG_MODELS.enabled;
    }

    public static List<HolefishVariant> naturalHolefishModels()
    {
        return NATURAL_HOLEFISH_MODELS.enabled;
    }

    public static List<ReginaldVariant> naturalReginaldModels()
    {
        return NATURAL_REGINALD_MODELS.enabled;
    }

    public static List<EyeyeVariant> naturalEyeyeModels()
    {
        return NATURAL_EYEYE_MODELS.enabled;
    }

    public static List<BiterVariant> naturalBiterModels()
    {
        return NATURAL_BITER_MODELS.enabled;
    }

    public static List<BlighterVariant> naturalBlighterModels()
    {
        return NATURAL_BLIGHTER_MODELS.enabled;
    }

    public static List<CaveCrawlerVariant> naturalCaveCrawlerModels()
    {
        return NATURAL_CAVE_CRAWLER_MODELS.enabled;
    }

    public static List<BloodCrawlerVariant> naturalBloodCrawlerModels()
    {
        return NATURAL_BLOOD_CRAWLER_MODELS.enabled;
    }

    public static List<LavaLarvaVariant> naturalLavaLarvaModels()
    {
        return NATURAL_LAVA_LARVA_MODELS.enabled;
    }

    public static List<LavaLizardVariant> naturalLavaLizardModels()
    {
        return NATURAL_LAVA_LIZARD_MODELS.enabled;
    }

    public static List<ReaperLeviathanVariant> naturalReaperLeviathanModels()
    {
        return NATURAL_REAPER_LEVIATHAN_MODELS.enabled;
    }

    public static List<GhostLeviathanVariant> naturalGhostLeviathanModels()
    {
        return NATURAL_GHOST_LEVIATHAN_MODELS.enabled;
    }

    public static List<SeaDragonLeviathanVariant> naturalSeaDragonLeviathanModels()
    {
        return NATURAL_SEA_DRAGON_LEVIATHAN_MODELS.enabled;
    }

    public static List<ReefbackLeviathanVariant> naturalReefbackLeviathanModels()
    {
        return NATURAL_REEFBACK_LEVIATHAN_MODELS.enabled;
    }

    public static List<SeaTreaderLeviathanVariant> naturalSeaTreaderLeviathanModels()
    {
        return NATURAL_SEA_TREADER_LEVIATHAN_MODELS.enabled;
    }

    public static List<SeaEmperorLeviathanVariant> naturalSeaEmperorLeviathanModels()
    {
        return NATURAL_SEA_EMPEROR_LEVIATHAN_MODELS.enabled;
    }

    public static List<SeaEmperorBabyVariant> naturalSeaEmperorBabyModels()
    {
        return NATURAL_SEA_EMPEROR_BABY_MODELS.enabled;
    }

    public static List<BonesharkVariant> naturalBonesharkModels()
    {
        return NATURAL_BONESHARK_MODELS.enabled;
    }

    public static List<CrabsquidVariant> naturalCrabsquidModels()
    {
        return NATURAL_CRABSQUID_MODELS.enabled;
    }

    public static List<RiverProwlerVariant> naturalRiverProwlerModels()
    {
        return NATURAL_RIVER_PROWLER_MODELS.enabled;
    }

    public static List<WarperVariant> naturalWarperModels()
    {
        return NATURAL_WARPER_MODELS.enabled;
    }

    public static List<GasopodVariant> naturalGasopodModels()
    {
        return NATURAL_GASOPOD_MODELS.enabled;
    }

    /**
     * How much individuals of one species differ in size, as a fraction either way.
     *
     * <p>
     * Zero means every creature is its variant's ordinary size. A server that changes this sees
     * the difference in the next creature to spawn; those already swimming keep the size they
     * were born with, which is saved with them.
     */
    public static float naturalSizeVariation()
    {
        return naturalSizeVariation;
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

    /** Whether one species is opted in for one dimension by name. */
    static boolean isSpeciesOptedIn(ResourceLocation dimension, String species)
    {
        return speciesSpawns.has(dimension, species);
    }

    /** The species opted in for a dimension, for the spawner that has to propose them. */
    static Set<String> speciesOptedIn(ResourceLocation dimension)
    {
        return speciesSpawns.in(dimension);
    }

    private static void reread(ModConfig config)
    {
        if (config.getSpec() == SERVER_SPEC)
        {
            disabledDimensions = Set.copyOf(DISABLED_DIMENSIONS.get());
            disabledFeatures = Set.copyOf(DISABLED_FEATURES.get());
            speciesSpawns = SpeciesSpawns.of(SPECIES_SPAWNS.get());
            NATURAL_MODELS.forEach(NaturalModels::reload);
            naturalSizeVariation = NATURAL_SIZE_VARIATION.get().floatValue();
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
            speciesSpawns = SpeciesSpawns.NONE;
            NATURAL_MODELS.forEach(NaturalModels::reset);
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

    private static final class NaturalModels<V extends Enum<V>>
    {
        private final List<V> defaults;
        private final Map<String, V> choices;
        private final ModConfigSpec.ConfigValue<Object> setting;
        @SuppressWarnings("java:S3077") // Config reloads atomically replace this immutable list.
        private volatile List<V> enabled;

        private NaturalModels(ModConfigSpec.Builder builder, String species, V defaultModel)
        {
            this.defaults = List.of(defaultModel);
            this.enabled = this.defaults;
            V[] models = defaultModel.getDeclaringClass().getEnumConstants();
            this.choices = Arrays.stream(models).collect(Collectors.toUnmodifiableMap(Enum::name, Function.identity()));
            this.setting = builder.comment("Natural " + species + " variants. Allowed values: " + Arrays.toString(models), "A single quoted value from an existing config still works.")
                .define("natural_" + species + "_model", List.of(defaultModel.name()), this::isValid);
            NATURAL_MODELS.add(this);
        }

        private boolean isValid(Object value)
        {
            // The previous config stored a string at this key. Accept it as a one-entry list.
            if (value instanceof List<?> entries)
            {
                return !entries.isEmpty() && entries.stream().allMatch(entry -> model(entry) != null);
            }
            return model(value) != null;
        }

        private V model(Object value)
        {
            return value instanceof String name ? this.choices.get(name.toUpperCase(Locale.ROOT)) : null;
        }

        private void reload()
        {
            Object value = this.setting.get();
            List<?> entries = value instanceof List<?> list ? list : List.of(value);
            this.enabled = entries.stream().map(this::model).distinct().toList();
        }

        private void reset()
        {
            this.enabled = this.defaults;
        }
    }
}
