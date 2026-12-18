package com.subnautica.sound;

import com.subnautica.registry.ModSounds;

import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;

import java.util.Optional;

/**
 * Lets a creature be heard across a reef without being as present as one at arm's length.
 *
 * <p>
 * The 4546B pack records each animal twice, close to and from far off, and the far takes are
 * quieter and duller recordings rather than the same take turned down. That pair is the whole
 * mechanism: which of the two a diver hears is decided per diver, by how far off the animal is,
 * and a sound packet is sent to each of them separately. Minecraft has no way to say "this sound,
 * but a different recording for a listener further away" - a sound played into the level is one
 * event for everybody in range.
 *
 * <p>
 * The near take carries {@link #NEAR_RANGE} blocks and the far one {@link #FAR_RANGE}, because
 * Minecraft derives a sound's reach from its volume: sixteen blocks per unit. So the volumes here
 * are not loudness settings to taste, they are the ranges divided by sixteen, and changing one
 * changes how far the animal can be heard.
 *
 * <p>
 * Mono matters, as it does for gear: a stereo file is not attenuated at all and would arrive at
 * full volume at ninety blocks. Every one of the sixty-four creature takes is mono, and
 * {@code scripts/import-donor-sounds.py} prints the channel count of each so it stays that way.
 */
public final class CreatureVoices
{
    /** How Minecraft turns a volume into a reach. Every range here is divided by it. */
    public static final double BLOCKS_PER_VOLUME = 16.0;
    /** Within this, the close recording. Its volume is this over sixteen. */
    public static final double NEAR_RANGE = 24.0;
    /** Past this, nothing is sent at all; between the two, the far recording. */
    public static final double FAR_RANGE = 96.0;

    private CreatureVoices()
    {}

    /**
     * Which of the two recordings a listener that far off hears.
     *
     * <p>
     * Separated from the sound events on purpose, so the rule can be tested as the arithmetic it
     * is: a game test has no players in it, and a unit test should not need Minecraft's registries
     * to ask what a diver thirty blocks away hears.
     *
     * @param distanceSquared
     *            from the listener to the animal, squared as Minecraft keeps it
     * @return nothing when the animal is too far off to be worth a packet
     */
    public static Optional<Carry> carryAt(double distanceSquared)
    {
        if (distanceSquared > FAR_RANGE * FAR_RANGE)
        {
            return Optional.empty();
        }
        return Optional.of(distanceSquared <= NEAR_RANGE * NEAR_RANGE ? Carry.NEAR : Carry.FAR);
    }

    /** The same answer with the species' own recordings put to it. */
    public static Optional<Call> heardAt(ModSounds.Voice voice, double distanceSquared)
    {
        return carryAt(distanceSquared).map(carry -> new Call(carry == Carry.NEAR ? voice.near() : voice.distant(), carry.volume()));
    }

    /**
     * Calls out from a creature, each listener getting the recording that suits their distance.
     *
     * <p>
     * One seed and one pitch for the whole call, so that two divers at different distances hear
     * the same take of the animal rather than two animals calling at once.
     */
    public static void callOut(Entity creature, ModSounds.Voice voice)
    {
        if (!(creature.level() instanceof ServerLevel level))
        {
            return;
        }
        long seed = creature.getRandom().nextLong();
        float pitch = 0.9F + creature.getRandom().nextFloat() * 0.2F;
        for (ServerPlayer listener : level.players())
        {
            heardAt(voice, listener.distanceToSqr(creature)).ifPresent(
                call -> listener.connection.send(new ClientboundSoundPacket(call.event(), creature.getSoundSource(), creature.getX(), creature.getY(), creature.getZ(), call.volume(), pitch, seed)));
        }
    }

    /**
     * A sound the pack recorded only once, played the ordinary way.
     *
     * <p>
     * Three of the event sounds have no far take - the bleeder's bite, the crabsquid's pulse and
     * the crashfish's blast - so there is nothing to choose between per listener and no reason to
     * send a packet each. What is kept is the arithmetic: the reach is given as a distance and
     * turned into a volume here, rather than a volume picked by ear and a reach nobody knows.
     *
     * @param range
     *            how far it should be heard, in blocks
     */
    public static void oneOff(Entity creature, Holder<SoundEvent> event, double range)
    {
        creature.level().playSound(null, creature.getX(), creature.getY(), creature.getZ(), event.value(), creature.getSoundSource(), volumeFor(range), 0.9F + creature.getRandom().nextFloat() * 0.2F);
    }

    /** The volume that carries that far. */
    public static float volumeFor(double range)
    {
        return (float) (range / BLOCKS_PER_VOLUME);
    }

    /**
     * Which recording, and how far it has to carry.
     *
     * <p>
     * The volume is the range over sixteen because that is how Minecraft turns one into the
     * other. Stated that way round so the two cannot drift apart: a near recording whose volume
     * did not reach {@link #NEAR_RANGE} would leave a ring of divers hearing nothing at all,
     * which is the obvious way to get this wrong.
     */
    public enum Carry
    {
        NEAR(NEAR_RANGE), FAR(FAR_RANGE);

        private final float volume;

        Carry(double range)
        {
            this.volume = (float) (range / BLOCKS_PER_VOLUME);
        }

        public float volume()
        {
            return this.volume;
        }

        public double range()
        {
            return this.volume * BLOCKS_PER_VOLUME;
        }
    }

    /**
     * One listener's share of a call.
     *
     * @param event
     *            the close recording or the far one
     * @param volume
     *            which is also its reach, at sixteen blocks to the unit
     */
    public record Call(Holder<SoundEvent> event, float volume)
    {}
}
