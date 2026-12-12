package com.subnautica.survival;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BreathSoundsTest
{
    private static final int CAPACITY = 600;

    @Test
    @DisplayName("a warning fires on the tick the breath crosses the mark, and not before")
    void firesOnTheCrossing()
    {
        assertTrue(BreathSounds.crossed(301.0F, 299.0F, CAPACITY).isPresent(), "half a lung passed without a warning");
        assertFalse(BreathSounds.crossed(360.0F, 340.0F, CAPACITY).isPresent(), "a warning fired above the mark");
    }

    @Test
    @DisplayName("a warning is said once per descent rather than every tick below the mark")
    void doesNotRepeatBelowTheMark()
    {
        assertTrue(BreathSounds.crossed(151.0F, 149.0F, CAPACITY).isPresent(), "the quarter mark passed without a warning");
        assertFalse(BreathSounds.crossed(149.0F, 147.0F, CAPACITY).isPresent(), "the quarter mark was announced twice");
    }

    @Test
    @DisplayName("refilling says nothing, however far the breath climbs")
    void silentWhileRefilling()
    {
        assertFalse(BreathSounds.crossed(50.0F, 600.0F, CAPACITY).isPresent(), "surfacing triggered a warning");
    }

    @Test
    @DisplayName("a tick that crosses two marks at once reports the deeper one")
    void reportsTheDeeperMark()
    {
        // A big drain - a deep plunge, or a tank taken off - should say "critical", not "half".
        assertEquals(BreathSounds.Warning.CRITICAL, BreathSounds.crossed(400.0F, 50.0F, CAPACITY).orElseThrow(), "the warning for a drop past every mark");
    }

    @Test
    @DisplayName("a capacity of nothing cannot be a share of anything")
    void toleratesNoCapacity()
    {
        assertFalse(BreathSounds.crossed(10.0F, 0.0F, 0).isPresent(), "a zero capacity produced a warning");
    }

    @Test
    @DisplayName("breaths are spaced by the player's own clock, so two divers do not gasp together")
    void breathesOnItsOwnPeriod()
    {
        assertTrue(BreathSounds.breathesOn(0), "the first breath never came");
        assertFalse(BreathSounds.breathesOn(1), "a breath on every tick");
        assertTrue(BreathSounds.breathesOn(BreathSounds.BREATH_PERIOD_TICKS), "the second breath never came");
    }
}
