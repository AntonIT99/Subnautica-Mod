package com.subnautica.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * The charge an electromagnetic pulse took out of a powered item, and the game time it comes back.
 *
 * <p>
 * The game's crabsquid zeroes a battery and restores it to its original level a short while
 * later, so the charge is not spent but held. It is held on the stack itself, beside the charge,
 * for the reason the charge is: a battery that is dropped, stored or handed over while it is out
 * keeps what it is owed.
 *
 * @param charge
 *            what the pulse took, in the units of {@code PoweredItem}'s charge
 * @param until
 *            the level's game time from which it is given back
 */
public record Disruption(int charge, long until)
{
    public static final Codec<Disruption> CODEC = RecordCodecBuilder.create(instance -> instance
        .group(ExtraCodecs.NON_NEGATIVE_INT.fieldOf("charge").forGetter(Disruption::charge), Codec.LONG.fieldOf("until").forGetter(Disruption::until)).apply(instance, Disruption::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Disruption> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Disruption::charge, ByteBufCodecs.VAR_LONG, Disruption::until,
        Disruption::new);
}
