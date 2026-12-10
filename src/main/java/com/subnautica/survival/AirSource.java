package com.subnautica.survival;

/**
 * Something a player can breathe from once their own lungs are empty: a worn tank in P1, a spare
 * tank the player designates in P5, a vehicle cabin in P9.
 *
 * <p>
 * This is the whole interface between the survival loop and the equipment that feeds it. The
 * loop never asks what kind of thing is supplying air, only how much is left and for a share of
 * it, which is what lets P5 and P9 add sources without touching the loop.
 *
 * <p>
 * Charge is in the same unit as personal breath: ticks of surface breathing.
 */
public interface AirSource
{
    /** Air left in this source, in ticks. */
    int charge();

    /** Most air this source can hold, in ticks. */
    int capacity();

    /**
     * Takes up to {@code ticks} of air out and returns what was actually available. The loop moves
     * air into the player's lungs in chunks rather than a trickle, so a tank behaves like a tank:
     * you breathe from it, and what you took is gone even if you surface a moment later.
     */
    int drain(int ticks);

    /** Puts up to {@code ticks} of air back in and returns what was actually taken. */
    int refill(int ticks);

    default int space()
    {
        return Math.max(0, capacity() - charge());
    }
}
