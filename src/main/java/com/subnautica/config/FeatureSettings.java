package com.subnautica.config;

import com.subnautica.Subnautica;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.Set;

/**
 * The single answer to "is this allowed to happen here". Every automatic rule and every piece of
 * generated content asks this instead of reading the config itself, so the P0 defaults are
 * implemented once:
 *
 * <ul>
 * <li>A mod dimension that is not switched off does everything, unless that one feature is listed
 * as disabled for it. Entering the dimension is the player's consent.
 * <li>Every other dimension, the Overworld included, does nothing until that feature is opted in.
 * </ul>
 *
 * <p>
 * Equipment is outside this: a tank extends breath because it is worn, whatever the dimension
 * says about automatic oxygen.
 */
public final class FeatureSettings
{
    private FeatureSettings()
    {}

    /** True for the dimensions this mod adds, which are the ones in our own namespace. */
    public static boolean isModDimension(ResourceKey<Level> dimension)
    {
        return Subnautica.MOD_ID.equals(dimension.location().getNamespace());
    }

    /** False only for a mod dimension an operator has switched off entirely. */
    public static boolean isDimensionEnabled(ResourceKey<Level> dimension)
    {
        return !isModDimension(dimension) || !SubnauticaConfig.isDimensionDisabled(dimension.location());
    }

    public static boolean isEnabled(Feature feature, ResourceKey<Level> dimension)
    {
        ResourceLocation id = dimension.location();
        if (isModDimension(dimension))
        {
            return !SubnauticaConfig.isDimensionDisabled(id) && !SubnauticaConfig.isFeatureDisabled(id, feature);
        }
        return SubnauticaConfig.isOptedIn(feature);
    }

    public static boolean isEnabled(Feature feature, Level level)
    {
        return isEnabled(feature, level.dimension());
    }

    /**
     * Whether one species may spawn naturally here. Inside our dimensions this is
     * {@link Feature#NATURAL_SPAWNS} and nothing else: entering is the consent, and the biome lists
     * decide which creature belongs where. Outside them a species needs an opt-in, and there are two
     * that mean the same thing to a creature - {@code natural_spawns}, which turns on every species
     * at once, or its own line in {@code spawns}, which turns on that one species in that one
     * dimension. The fine switch is there because the blanket one is a poor answer to "I want
     * peepers in my ocean": it also brings the warpers.
     */
    public static boolean spawnsNaturally(EntityType<?> species, ResourceKey<Level> dimension)
    {
        if (isModDimension(dimension))
        {
            return isEnabled(Feature.NATURAL_SPAWNS, dimension);
        }
        return SubnauticaConfig.isOptedIn(Feature.NATURAL_SPAWNS) || SubnauticaConfig.isSpeciesOptedIn(dimension.location(), BuiltInRegistries.ENTITY_TYPE.getKey(species).getPath());
    }

    /** The species opted in for a dimension, for the spawner that has to propose them. */
    public static Set<String> speciesOptedIn(ResourceKey<Level> dimension)
    {
        return isModDimension(dimension) ? Set.of() : SubnauticaConfig.speciesOptedIn(dimension.location());
    }
}
