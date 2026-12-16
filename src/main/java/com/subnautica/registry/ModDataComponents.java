package com.subnautica.registry;

import com.mojang.serialization.Codec;
import com.subnautica.Subnautica;
import com.subnautica.item.Disruption;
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

    /**
     * Charge left in a battery or a powered tool, in units. One unit is one tick of a tool running
     * flat out, so the number on a tooltip is also a number of seconds divided by twenty.
     */
    public static final Supplier<DataComponentType<Integer>> CHARGE = REGISTER.register("charge",
        () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /**
     * Set on the tank a player wants reached for first when the worn one runs dry. A flag on the
     * item rather than a slot number in a player's data, so it survives the tank being moved,
     * stored or handed to someone else.
     */
    public static final Supplier<DataComponentType<Boolean>> PREFERRED_SPARE = REGISTER.register("preferred_spare",
        () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    /**
     * Whether a switched tool is switched on. The flashlight is the first, and the reason this is
     * a component and not player state: the client has to know, because the light it casts is a
     * rendering change rather than a block in the world, and components on a held stack reach the
     * client for free.
     */
    public static final Supplier<DataComponentType<Boolean>> LIT = REGISTER.register("lit",
        () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    /**
     * Charge a crabsquid's pulse took out of a powered item, held until it is given back.
     * Synchronized like the charge, because a creative-mode client writes whole stacks back to the
     * server, and a component it was never sent would be dropped from them - and the charge with it.
     */
    public static final Supplier<DataComponentType<Disruption>> DISRUPTION = REGISTER.register("disruption",
        () -> DataComponentType.<Disruption>builder().persistent(Disruption.CODEC).networkSynchronized(Disruption.STREAM_CODEC).build());

    private ModDataComponents()
    {}
}
