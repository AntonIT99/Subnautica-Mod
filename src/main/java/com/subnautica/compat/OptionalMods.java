package com.subnautica.compat;

import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/**
 * Presence checks for the optional mods this project must stay compatible with.
 *
 * <p>
 * Only mod ids are touched here. Classes from those mods must never be referenced from a
 * common code path: load them from a dedicated class that is only entered after the matching
 * {@code isLoaded} check, so a missing mod cannot raise {@link NoClassDefFoundError}.
 *
 * <p>
 * GeckoLib is deliberately absent: it is a required dependency on both sides, so its classes
 * may be referenced directly and a presence check for it would only hide a broken install.
 */
public final class OptionalMods
{
    /** Level-of-detail renderer. Its API jar is a compile-only dependency. */
    public static final String DISTANT_HORIZONS = "distanthorizons";
    /** Rendering engine Iris builds on. */
    public static final String SODIUM = "sodium";
    /** Shader-pack loader. Implies {@link #SODIUM} on NeoForge. */
    public static final String IRIS = "iris";
    /** Recipe viewer. */
    public static final String JEI = "jei";

    private OptionalMods()
    {}

    public static boolean isLoaded(String modId)
    {
        return ModList.get().isLoaded(modId);
    }

    /** One log line naming the rendering mods present, to make bug reports about water unambiguous. */
    public static String describeRenderingStack()
    {
        List<String> present = new ArrayList<>();
        for (String modId : new String[]{SODIUM, IRIS, DISTANT_HORIZONS})
        {
            if (isLoaded(modId))
            {
                present.add(modId);
            }
        }
        return present.isEmpty() ? "vanilla" : String.join("+", present);
    }
}
