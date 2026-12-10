package com.subnautica.config;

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

    /**
     * The two lists above are read on spawn attempts and on every tick of a survival rule, so they
     * are parsed once per config load rather than per query. A config can reload on any thread, so
     * the fields are volatile and always hold an immutable set: readers either see the old set or
     * the new one, never a set being filled.
     */
    private static volatile Set<String> disabledDimensions = Set.of();
    private static volatile Set<String> disabledFeatures = Set.of();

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

        SERVER_SPEC = server.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        client.comment("What this mod draws. None of these change gameplay, so they are the player's to set.", "P2 is where they start taking effect.").push("presentation");
        WATER = client.comment("Use the mod's water appearance.").define("water", true);
        FOG = client.comment("Use the mod's underwater fog.").define("fog", true);
        LIGHTING = client.comment("Dim light with depth.").define("lighting", true);
        CAMERA = client.comment("Use the mod's camera behaviour, cinematic scenes included.").define("camera", true);
        HUD = client.comment("Draw the mod's HUD elements, such as oxygen and depth.").define("hud", true);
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
        }
    }

    private static void forget(ModConfig config)
    {
        if (config.getSpec() == SERVER_SPEC)
        {
            disabledDimensions = Set.of();
            disabledFeatures = Set.of();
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
