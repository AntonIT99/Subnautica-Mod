package com.subnautica.registry;

import com.subnautica.Subnautica;

import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Item registry. Empty until P3 adds the real materials: the placeholder titanium that used to
 * live here was removed in P0 so no generated texture can outlive the phase that introduced it.
 */
public final class ModItems
{
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(Subnautica.MOD_ID);

    private ModItems()
    {}
}
