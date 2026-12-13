package com.subnautica.registry;

import com.google.common.collect.ImmutableSet;
import com.subnautica.Subnautica;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;

/**
 * Points of interest: blocks the server indexes so it can find them again without scanning.
 *
 * <p>
 * The gateway is one for the reason the nether portal is one. Finding the gateway a traveller
 * came through means searching a column the full height of the world, and the index makes that a
 * lookup instead of millions of block reads.
 */
public final class ModPoiTypes
{
    public static final DeferredRegister<PoiType> REGISTER = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Subnautica.MOD_ID);

    /** No tickets and no range: nothing claims a gateway, it is only looked up. */
    public static final DeferredHolder<PoiType, PoiType> PRECURSOR_GATEWAY = REGISTER.register("precursor_gateway",
        () -> new PoiType(ImmutableSet.copyOf(ModBlocks.PRECURSOR_GATEWAY.get().getStateDefinition().getPossibleStates()), 0, 1));

    private ModPoiTypes()
    {}
}
