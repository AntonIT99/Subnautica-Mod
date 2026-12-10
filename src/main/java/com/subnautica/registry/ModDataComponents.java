package com.subnautica.registry;

import com.subnautica.Subnautica;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;

import java.util.function.Supplier;

/** Item components. State that belongs to one individual item, rather than to its type, lives here. */
public final class ModDataComponents
{
    public static final DeferredRegister<DataComponentType<?>> REGISTER = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Subnautica.MOD_ID);

    /**
     * Air left in a tank, in ticks of surface breathing.
     *
     * <p>
     * A component rather than player state, which is what makes the charge follow the item:
     * equipping, dropping, storing or trading a tank carries its air with it, and two tanks in the
     * same inventory keep their own charges. It is network-synchronized so a client can show the
     * charge of a tank it is holding without asking the server.
     */
    public static final Supplier<DataComponentType<Integer>> OXYGEN_CHARGE = REGISTER.register("oxygen_charge",
        () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    private ModDataComponents()
    {}
}
