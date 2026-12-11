package com.subnautica.config;

import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The content categories and automatic gameplay rules that can be switched on and off per
 * dimension. Every phase that adds something which happens without the player asking for it adds
 * it under one of these, so a server operator never has to disable the whole mod to get rid of one
 * behaviour.
 *
 * <p>
 * Mechanics that activate through using or equipping an item are deliberately not listed: a
 * tank extends breath because it is worn, under every setting, which is the P0 preference for
 * item-driven mechanics over ambient rules.
 */
public enum Feature
{
    /** Natural spawning of this mod's creatures. Per-species weights and groups arrive with P8. */
    NATURAL_SPAWNS("natural_spawns", "Natural spawning of this mod's creatures"),
    /** Generated flora. */
    PLANTS("plants", "Generation of this mod's plants"),
    /** Lifepod, wrecks, Aurora and the rest of P11. */
    STRUCTURES("structures", "Generation of this mod's structures"),
    /** Outcrops and ore deposits from P3. */
    RESOURCE_DEPOSITS("resource_deposits", "Generation of this mod's resource deposits"),
    /**
     * Generated terrain of this mod's own: the lava vents from P7 and anything later that rewrites
     * the floor rather than standing on it. Separate from {@code structures} because a server that
     * wants no wrecks may still want the seafloor it already has.
     */
    TERRAIN_FEATURES("terrain_features", "Generation of this mod's terrain features, such as lava vents"),
    /** Radio messages, story triggers and the ending from P12. */
    STORY("story", "The story: radio messages, triggers, cinematics and the ending"),
    /** The custom oxygen and drowning loop from P1. Vanilla air is the baseline when this is off. */
    CUSTOM_OXYGEN("custom_oxygen", "Custom oxygen and drowning instead of vanilla air"),
    /** Depth pressure effects from P1. */
    AMBIENT_PRESSURE("ambient_pressure", "Ambient pressure penalties while submerged"),
    /** Automatic tank swapping from P5. Changing tanks by hand needs no switch. */
    AUTOMATIC_TANK_HANDOFF("automatic_tank_handoff", "Automatic handoff from a spent tank to a charged spare"),
    /** Blueprint and fragment gating from P4 and P6. */
    PROGRESSION_GATES("progression_gates", "Progression gates on blueprints and fragments");

    private final String key;
    private final String description;

    Feature(String key, String description)
    {
        this.key = key;
        this.description = description;
    }

    /** The name this feature carries in configuration files. */
    public String key()
    {
        return key;
    }

    /** One line, written for whoever is reading the generated config file. */
    public String description()
    {
        return description;
    }

    public static Optional<Feature> byKey(String key)
    {
        return Arrays.stream(values()).filter(feature -> feature.key.equals(key)).findFirst();
    }

    /** Every key, for a config comment that has to stay in step with this enum. */
    public static String keyList()
    {
        return Arrays.stream(values()).map(Feature::key).collect(Collectors.joining(", "));
    }
}
