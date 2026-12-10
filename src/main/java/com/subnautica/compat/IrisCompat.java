package com.subnautica.compat;

import net.irisshaders.iris.api.v0.IrisApi;

/**
 * The only class that touches Iris. Enter it after {@link OptionalMods#isLoaded} has said Iris is
 * there, never before: the class loader resolves {@link IrisApi} when this class is first used,
 * and a missing Iris would turn that into {@link NoClassDefFoundError} on whatever path asked.
 *
 * <p>
 * What this is for: a shader pack takes over the rendering pipeline, underwater fog included, so
 * what our fog events do can be partly or wholly overridden by the pack. Knowing whether a pack is
 * in use is therefore worth logging with every rendering report, and it is the seam where a
 * pack-specific policy would go once P2's visual pass says one is needed. It deliberately holds no
 * policy yet — that decision needs eyes on three structurally different packs, not a guess here.
 */
public final class IrisCompat
{
    private IrisCompat()
    {}

    /** True when Iris has a shader pack loaded and is rendering with it. */
    public static boolean isShaderPackInUse()
    {
        return IrisApi.getInstance().isShaderPackInUse();
    }

    /** The API revision Iris reports, for a log line that makes a bug report unambiguous. */
    public static int apiRevision()
    {
        return IrisApi.getInstance().getMinorApiRevision();
    }
}
