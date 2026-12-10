package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.item.OxygenTankItem;

import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Item registry. Materials arrive with P3; what is here is equipment the survival loop needs.
 */
public final class ModItems
{
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(Subnautica.MOD_ID);

    /**
     * 600 ticks, so 30 seconds of reserve air: the capacity the BetterDiving donor gave its
     * standard tank. Bigger tanks and the gear that carries them belong to P5. This one exists
     * because the survival loop needs something to breathe from, and something to be tested with.
     */
    public static final DeferredItem<OxygenTankItem> OXYGEN_TANK = REGISTER.registerItem("oxygen_tank", properties -> new OxygenTankItem(properties, 600));

    private ModItems()
    {}
}
