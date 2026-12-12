package com.subnautica.registry;

import com.subnautica.Subnautica;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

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

    private static DeferredHolder<SoundEvent, SoundEvent> register(String path)
    {
        return REGISTER.register(path, () -> SoundEvent.createVariableRangeEvent(Subnautica.id(path)));
    }

    private ModSounds()
    {}
}
