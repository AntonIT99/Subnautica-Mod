package com.subnautica.pda;

import com.subnautica.pda.VoiceLine.VoiceTrigger;

import java.util.EnumSet;
import java.util.Set;

/**
 * Decides which lines a moment has earned, by comparing one tick's state with the last.
 *
 * <p>
 * Pure, and deliberately kept apart from everything that plays a sound: this is the part with the
 * bugs in it. A voice that fires every tick while a diver sits at nineteen per cent is worse than
 * no voice at all, and the difference between that and a line that fires once is an edge comparison
 * that can be tested on two records.
 */
public final class VoiceDirector
{
    private VoiceDirector()
    {}

    /**
     * What the client can see about a diver, as the voice cares about it.
     *
     * @param breath
     *            remaining breath as a fraction of capacity, 0 to 1
     * @param depth
     *            blocks below the surface
     * @param safeDepth
     *            the depth their gear keeps them safe to
     * @param tankCharge
     *            air left in the worn tank
     * @param entriesKnown
     *            completed databank entries
     * @param blueprints
     *            blueprints held
     */
    public record Moment(float breath, int depth, int safeDepth, int tankCharge, int entriesKnown, int blueprints)
    {}

    /** Breath fraction below which the PDA starts saying so. */
    public static final float LOW_BREATH = 0.3F;

    /**
     * Whether a line may be heard again yet.
     *
     * <p>
     * {@code lastPlayed} is null for a line never played, and that case is the reason this is a
     * method rather than a subtraction at the call site: the obvious sentinel, subtracting
     * {@link Integer#MIN_VALUE}, overflows into a negative gap and silences every line forever.
     * That bug shipped into a running client and was invisible to the tests, which covered the
     * decision above and not the gate in front of it.
     */
    public static boolean offCooldown(Integer lastPlayed, int now, int cooldown)
    {
        return lastPlayed == null || now - lastPlayed >= cooldown;
    }

    /**
     * The triggers that fired between two moments.
     *
     * <p>
     * Every one is an edge: the state crossed a line between these two ticks. Nothing here asks
     * whether a condition holds, because a condition that holds for six hundred ticks would be six
     * hundred lines.
     */
    public static Set<VoiceTrigger> fired(Moment before, Moment now)
    {
        Set<VoiceTrigger> triggers = EnumSet.noneOf(VoiceTrigger.class);

        if (before.breath() >= LOW_BREATH && now.breath() < LOW_BREATH && now.breath() > 0.0F)
        {
            triggers.add(VoiceTrigger.LOW_OXYGEN);
        }
        if (before.breath() > 0.0F && now.breath() <= 0.0F)
        {
            triggers.add(VoiceTrigger.NO_OXYGEN);
        }
        // A tank that gained air without the diver surfacing is a tank that was swapped: refilling
        // happens at the surface, and the only other way charge goes up is a fresh tank.
        if (now.tankCharge() > before.tankCharge() && now.depth() > 0)
        {
            triggers.add(VoiceTrigger.TANK_SWITCHED);
        }
        if (before.depth() <= before.safeDepth() && now.depth() > now.safeDepth())
        {
            triggers.add(VoiceTrigger.PRESSURE_WARNING);
        }
        if (now.entriesKnown() > before.entriesKnown())
        {
            triggers.add(VoiceTrigger.ENTRY_COMPLETE);
        }
        if (now.blueprints() > before.blueprints())
        {
            triggers.add(VoiceTrigger.BLUEPRINT_UNLOCKED);
        }
        return triggers;
    }
}
