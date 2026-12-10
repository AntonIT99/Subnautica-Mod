package com.subnautica.config;

import com.subnautica.Subnautica;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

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
}
