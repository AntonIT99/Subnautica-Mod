package com.subnautica.pda;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;

import java.util.Optional;

/**
 * Something the PDA says, and what makes it say it.
 *
 * <p>
 * The sound is named rather than bundled. The lines this mod ships point at vanilla sounds, because
 * the recorded PDA audio in the donor packs is somebody else's work and does not go in this
 * repository until its attribution is recorded in the resource inventory. Swapping the real audio
 * in later is a change to these files, not to any Java.
 *
 * @param trigger
 *            the moment that fires it
 * @param sound
 *            the sound event to play
 * @param volume
 *            how loud, as the sound system means it
 * @param pitch
 *            playback pitch, which is also how one sound becomes several voices
 * @param caption
 *            a line of text shown with it, since a voice nobody can hear should still be read
 * @param cooldown
 *            ticks before this line may fire again, so a hovering diver is not nagged
 * @param once
 *            true for a line that should only ever be heard once per session
 */
public record VoiceLine(VoiceTrigger trigger, ResourceLocation sound, float volume, float pitch, Optional<String> caption, int cooldown, boolean once)
{
    public static final Codec<VoiceLine> CODEC = RecordCodecBuilder
        .create(instance -> instance.group(VoiceTrigger.CODEC.fieldOf("trigger").forGetter(VoiceLine::trigger), ResourceLocation.CODEC.fieldOf("sound").forGetter(VoiceLine::sound),
            Codec.FLOAT.optionalFieldOf("volume", 0.7F).forGetter(VoiceLine::volume), Codec.FLOAT.optionalFieldOf("pitch", 1.0F).forGetter(VoiceLine::pitch),
            Codec.STRING.optionalFieldOf("caption").forGetter(VoiceLine::caption), ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("cooldown", 200).forGetter(VoiceLine::cooldown),
            Codec.BOOL.optionalFieldOf("once", false).forGetter(VoiceLine::once)).apply(instance, VoiceLine::new));

    /**
     * The moments a line can be attached to.
     *
     * <p>
     * All of them are things the client can see for itself in state the server already syncs, which
     * is why the voice needs no packets of its own and why muting it is a client setting that
     * actually silences it rather than asking the server not to send something.
     */
    public enum VoiceTrigger implements StringRepresentable
    {
        /** Breath has fallen past the warning fraction. */
        LOW_OXYGEN("low_oxygen"),
        /** Breath has run out and the diver is drowning. */
        NO_OXYGEN("no_oxygen"),
        /** A spent tank has just been swapped for a charged one. */
        TANK_SWITCHED("tank_switched"),
        /** The diver has passed below the depth their gear protects them to. */
        PRESSURE_WARNING("pressure_warning"),
        /** A databank entry has just been completed. */
        ENTRY_COMPLETE("entry_complete"),
        /** A blueprint has just been granted. */
        BLUEPRINT_UNLOCKED("blueprint_unlocked");

        public static final Codec<VoiceTrigger> CODEC = StringRepresentable.fromEnum(VoiceTrigger::values);

        private final String name;

        VoiceTrigger(String name)
        {
            this.name = name;
        }

        @Override
        public String getSerializedName()
        {
            return name;
        }
    }
}
