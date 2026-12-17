package com.subnautica.registry;

import com.subnautica.Subnautica;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Every sound the mod plays.
 *
 * <p>
 * The files come from the donors and are declared in {@code scripts/import-donor-sounds.py}, which
 * also prints each one's channel count - and that is the fact worth knowing here: most of them are
 * <strong>stereo</strong>, and Minecraft does not attenuate a stereo file with distance. A stereo
 * seaglide played into the world is a seaglide every player on the server hears at full volume.
 *
 * <p>
 * So gear sounds are sent to the diver who caused them, through
 * {@link com.subnautica.sound.GearSounds}, rather than played into the level. That is also the
 * right fiction: a rebreather, a tank running low and a torch being switched on are heard inside
 * the helmet.
 */
public final class ModSounds
{
    public static final DeferredRegister<SoundEvent> REGISTER = DeferredRegister.create(Registries.SOUND_EVENT, Subnautica.MOD_ID);

    /** The seaglide's motor, re-triggered while the trigger is held. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAGLIDE_LOOP = register("equipment.seaglide_loop");

    /** The scanner working, and the chime when an entry completes. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SCANNER_SCAN = register("equipment.scanner_scan");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCANNER_COMPLETE = register("equipment.scanner_complete");

    /** Gear going on: a tank, a suit, a mask. One sound, because they are one gesture. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GEAR_EQUIP = register("equipment.gear_equip");

    /** Charge moving into something, from a battery swap to swim-charge fins topping a tool up. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGE_INSERT = register("equipment.charge_insert");

    /** A switch on a handheld: the flashlight, and whatever else grows a toggle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWITCH = register("equipment.switch");

    /**
     * The PDA calling the air down. Three recordings rather than one played three times, because
     * the donor's are three different warnings and a diver learns which is which.
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> OXYGEN_HALF = register("survival.oxygen_50");
    public static final DeferredHolder<SoundEvent, SoundEvent> OXYGEN_QUARTER = register("survival.oxygen_25");
    public static final DeferredHolder<SoundEvent, SoundEvent> OXYGEN_CRITICAL = register("survival.oxygen_10");

    /** Breathing through a tank: four takes, chosen at random, so a long dive does not loop. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MASK_BREATH = register("survival.mask_breath");

    /**
     * The twelve species the 4546B pack recorded, each heard close to and from far off.
     *
     * <p>
     * Keyed by the species' registry path, so a creature has a voice by being registered under
     * that name and no entity class says anything about sound. The nine small fish are not here
     * because the pack did not record them, which is the right answer anyway: a holefish is
     * silent in the game too.
     */
    private static final List<String> SPECIES_WITH_A_VOICE = List.of("ampeel", "biter", "blighter", "blood_crawler", "boneshark", "cave_crawler", "crabsquid", "crashfish", "lava_larva", "lava_lizard",
        "sandshark", "stalker");

    private static final Map<String, Voice> VOICES = new LinkedHashMap<>();

    static
    {
        for (String species : SPECIES_WITH_A_VOICE)
        {
            VOICES.put(species, new Voice(register("creature." + species + ".near"), register("creature." + species + ".distant")));
        }
    }

    /** The pair of recordings a species is heard through, or nothing where it has none. */
    public static Optional<Voice> voiceOf(String species)
    {
        return Optional.ofNullable(VOICES.get(species));
    }

    /**
     * A species heard twice.
     *
     * @param near
     *            the close recording, for a diver inside {@code CreatureVoices.NEAR_RANGE}
     * @param distant
     *            the far one, quieter and duller, which is what lets it carry without crowding
     */
    public record Voice(Holder<SoundEvent> near, Holder<SoundEvent> distant)
    {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String path)
    {
        return REGISTER.register(path, () -> SoundEvent.createVariableRangeEvent(Subnautica.id(path)));
    }

    private ModSounds()
    {}
}
