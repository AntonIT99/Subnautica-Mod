package com.subnautica.survival;

import java.util.Optional;

/**
 * What a diver hears as the air goes: the PDA counting it down, and the breathing underneath.
 *
 * <p>
 * Pure arithmetic over two breath readings, which is what makes it testable without a player, a
 * level or a tick. It deliberately names a {@link Warning} rather than handing back a sound: a
 * registry holder cannot be created outside a running game, so a class that reached for one would
 * only be testable inside one. {@link SurvivalTicker} does the mapping, where a game is running.
 *
 * <p>
 * The warning fires on the <em>crossing</em> rather than on the level, so it is said once per
 * descent and not every tick below a threshold - and a diver who surfaces and dives again is
 * warned again, because the breath goes back up through the line on the way.
 */
public final class BreathSounds
{
    /** Ticks between breaths. Four seconds, which is a calm diver rather than a panicking one. */
    public static final int BREATH_PERIOD_TICKS = 80;

    /** The marks worth saying out loud, as shares of a full lung. Deepest first, and that order matters: a tick that drops past several marks should report the worst of them. */
    public enum Warning
    {
        CRITICAL(0.10F), QUARTER(0.25F), HALF(0.50F);

        private final float share;

        Warning(float share)
        {
            this.share = share;
        }

        public float share()
        {
            return share;
        }
    }

    private BreathSounds()
    {}

    /**
     * The warning to play, if this tick took the breath down through one of the marks.
     *
     * @param previous
     *            breath before this tick, in ticks of air
     * @param current
     *            breath after it
     * @param capacity
     *            what a full lung holds, which is what the marks are shares of
     */
    public static Optional<Warning> crossed(float previous, float current, int capacity)
    {
        if (capacity <= 0 || current >= previous)
        {
            return Optional.empty();
        }
        for (Warning warning : Warning.values())
        {
            float mark = warning.share() * capacity;
            if (previous > mark && current <= mark)
            {
                return Optional.of(warning);
            }
        }
        return Optional.empty();
    }

    /**
     * Whether this tick is one to breathe on.
     *
     * <p>
     * Driven by the player's own tick count rather than by a timer of ours, so two divers are not
     * synchronised into one shared gasp, and nothing has to be stored per player to make it work.
     */
    public static boolean breathesOn(int tickCount)
    {
        return tickCount % BREATH_PERIOD_TICKS == 0;
    }
}
