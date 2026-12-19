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
     * The seventeen species the 4546B pack recorded, each heard close to and from far off.
     *
     * <p>
     * Keyed by the species' registry path, so a creature has a voice by being registered under
     * that name and no entity class says anything about sound. The nine small fish are not here
     * because the pack did not record them, which is the right answer anyway: a holefish is
     * silent in the game too.
     *
     * <p>
     * Five of these are the leviathans, and they are the species the pairing was built for: a
     * Reaper is heard long before it is seen, which is the single most Subnautica thing in the
     * game and was standing in as a ravager's roar until now. The pack files the Ghost Leviathan
     * under the species' older name, ghostray. The Sea Emperor is the one it recorded that is not
     * here: it has nine takes and no far one among them, and a voice here is a near and a far.
     */
    private static final List<String> SPECIES_WITH_A_VOICE = List.of("ampeel", "biter", "blighter", "blood_crawler", "boneshark", "cave_crawler", "crabsquid", "crashfish", "lava_larva", "lava_lizard",
        "sandshark", "stalker", "ghost_leviathan", "reaper_leviathan", "reefback_leviathan", "sea_dragon_leviathan", "sea_treader_leviathan");

    /** Every creature sound is registered under this, so the prefix is written once. */
    private static final String CREATURE = "creature.";

    private static final Map<String, Voice> VOICES = new LinkedHashMap<>();

    static
    {
        for (String species : SPECIES_WITH_A_VOICE)
        {
            VOICES.put(species, new Voice(register(CREATURE + species + ".near"), register(CREATURE + species + ".distant")));
        }
    }

    /**
     * What an animal does, as against what it says.
     *
     * <p>
     * These are constants rather than a lookup by name, unlike the voices: a voice is chosen by
     * the species a creature happens to be registered as, while an event is written into one
     * piece of behaviour, and a misspelt key there should not compile. Each hangs off the moment
     * that fires it - the discharge, the bite, the blast - so there is no timer behind any of
     * them.
     */
    public static final Voice AMPEEL_DISCHARGE = pair("ampeel.discharge");
    public static final Voice BLOOD_CRAWLER_HIT = pair("blood_crawler.hit");
    public static final Voice CRABSNAKE_GROWL = pair("crabsnake.growl");
    public static final Voice LAVA_LIZARD_FIRE = pair("lava_lizard.fire");
    public static final Voice MESMER_ATTACK = pair("mesmer.attack");

    /**
     * The Reaper's grab and the Sea Treader's step.
     *
     * <p>
     * Both are the pack's own, recorded against the moment rather than against a timer. The step
     * is the one footstep here with a far take, and it earns it: a crawler's step is played at
     * vanilla's step volume and carries about two blocks, while the thing taking this one is
     * twenty metres tall and the game's herds are heard coming.
     */
    public static final Voice REAPER_GRAB = pair("reaper_leviathan.grab");
    public static final Voice SEA_TREADER_STEP = pair("sea_treader_leviathan.step");

    /**
     * The three the pack recorded once, with no far take to switch to, and the two footsteps.
     *
     * <p>
     * A step is the odd one out on purpose: the pack has distant takes for it and they are not
     * used, because a footstep is played at vanilla's step volume and carries about two blocks.
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLEEDER_BITE = register(CREATURE + "bleeder.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRABSQUID_EMP = register(CREATURE + "crabsquid.emp");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRASHFISH_BOOM = register(CREATURE + "crashfish.boom");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVE_CRAWLER_STEP = register(CREATURE + "cave_crawler.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_CRAWLER_STEP = register(CREATURE + "blood_crawler.step");

    private static Voice pair(String event)
    {
        return new Voice(register(CREATURE + event), register(CREATURE + event + ".distant"));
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
