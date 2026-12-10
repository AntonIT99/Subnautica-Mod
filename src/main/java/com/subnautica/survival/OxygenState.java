package com.subnautica.survival;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Remaining personal breath, in ticks of surface breathing. Held as a data attachment on the
 * player: the server owns it, it is saved with the player and it is synced to its own player only.
 *
 * <p>
 * The record is immutable because a data attachment only syncs when it is <em>set</em>. Writing
 * a new state is therefore the same action as telling the client about it, and there is no way to
 * change the value without the client hearing about it.
 *
 * <p>
 * {@link #FULL} is the state of a player who has never dived, and the one a respawn produces.
 * It says "as much as this player can hold" rather than a number, because capacity depends on
 * configuration and on Respiration, neither of which is known when the attachment is created.
 * Every reader clamps through {@link #breath(int)}.
 */
public record OxygenState(float breath)
{
    /** A full lung, whatever the capacity turns out to be. */
    public static final OxygenState FULL = new OxygenState(Float.MAX_VALUE);

    public static final Codec<OxygenState> CODEC = RecordCodecBuilder
        .create(instance -> instance.group(Codec.FLOAT.fieldOf("breath").forGetter(OxygenState::breath)).apply(instance, OxygenState::new));

    public static final StreamCodec<ByteBuf, OxygenState> STREAM_CODEC = ByteBufCodecs.FLOAT.map(OxygenState::new, OxygenState::breath);

    /** Remaining breath, never more than the capacity it is read against and never below zero. */
    public float breath(int capacity)
    {
        return Math.clamp(breath, 0.0F, capacity);
    }

    /** Whole seconds of air left, for a HUD or a tooltip. */
    public int seconds(int capacity)
    {
        return (int) (breath(capacity) / 20.0F);
    }
}
