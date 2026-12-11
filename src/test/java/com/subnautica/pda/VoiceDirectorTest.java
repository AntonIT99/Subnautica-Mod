package com.subnautica.pda;

import com.subnautica.pda.VoiceDirector.Moment;
import com.subnautica.pda.VoiceLine.VoiceTrigger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VoiceDirectorTest
{
    /** A diver at the surface with a full lung, a full tank and an empty databank. */
    private static Moment calm()
    {
        return new Moment(1.0F, 0, 20, 600, 0, 0);
    }

    @Test
    @DisplayName("breath crossing the warning line fires once, not every tick after it")
    void lowOxygenIsAnEdge()
    {
        Moment above = new Moment(0.35F, 10, 20, 600, 0, 0);
        Moment below = new Moment(0.25F, 10, 20, 600, 0, 0);
        Moment lower = new Moment(0.15F, 10, 20, 600, 0, 0);

        assertTrue(VoiceDirector.fired(above, below).contains(VoiceTrigger.LOW_OXYGEN));
        assertFalse(VoiceDirector.fired(below, lower).contains(VoiceTrigger.LOW_OXYGEN), "the warning repeated while already low");
    }

    @Test
    @DisplayName("running out is its own line, and low oxygen does not fire with it")
    void runningOutIsSeparate()
    {
        Set<VoiceTrigger> fired = VoiceDirector.fired(new Moment(0.05F, 30, 20, 0, 0, 0), new Moment(0.0F, 30, 20, 0, 0, 0));

        assertTrue(fired.contains(VoiceTrigger.NO_OXYGEN));
        assertFalse(fired.contains(VoiceTrigger.LOW_OXYGEN), "the low warning fired at zero, where it is no longer news");
    }

    @Test
    @DisplayName("a tank gaining air underwater is a swap; at the surface it is a refill")
    void tankSwapIsToldFromRefill()
    {
        Moment spent = new Moment(0.5F, 30, 20, 0, 0, 0);
        Moment fresh = new Moment(0.5F, 30, 20, 600, 0, 0);
        assertTrue(VoiceDirector.fired(spent, fresh).contains(VoiceTrigger.TANK_SWITCHED));

        Moment surfaceSpent = new Moment(1.0F, 0, 20, 0, 0, 0);
        Moment surfaceFilling = new Moment(1.0F, 0, 20, 40, 0, 0);
        assertFalse(VoiceDirector.fired(surfaceSpent, surfaceFilling).contains(VoiceTrigger.TANK_SWITCHED), "topping up at the surface was announced as a tank swap");
    }

    @Test
    @DisplayName("the pressure warning follows the gear, not a fixed depth")
    void pressureWarningUsesTheSafeDepth()
    {
        Moment shallow = new Moment(1.0F, 20, 20, 600, 0, 0);
        Moment deeper = new Moment(1.0F, 25, 20, 600, 0, 0);
        assertTrue(VoiceDirector.fired(shallow, deeper).contains(VoiceTrigger.PRESSURE_WARNING));

        // The same descent in a mask that reaches 40 blocks is an uneventful dive.
        Moment equipped = new Moment(1.0F, 20, 40, 600, 0, 0);
        Moment equippedDeeper = new Moment(1.0F, 25, 40, 600, 0, 0);
        assertFalse(VoiceDirector.fired(equipped, equippedDeeper).contains(VoiceTrigger.PRESSURE_WARNING), "gear that covers the depth still triggered a warning");
    }

    @Test
    @DisplayName("learning something and unlocking something are told apart")
    void knowledgeTriggers()
    {
        Moment learned = new Moment(1.0F, 0, 20, 600, 1, 0);
        assertEquals(Set.of(VoiceTrigger.ENTRY_COMPLETE), VoiceDirector.fired(calm(), learned));

        Moment unlocked = new Moment(1.0F, 0, 20, 600, 1, 1);
        assertEquals(Set.of(VoiceTrigger.BLUEPRINT_UNLOCKED), VoiceDirector.fired(learned, unlocked));
    }

    @Test
    @DisplayName("a line never played is ready, whatever the tick count")
    void neverPlayedIsReady()
    {
        assertTrue(VoiceDirector.offCooldown(null, 0, 200));
        // The bug this replaced subtracted Integer.MIN_VALUE as the "never played" marker, which
        // overflowed and reported every line as still cooling down, for the whole session.
        assertTrue(VoiceDirector.offCooldown(null, 600, 200));
        assertTrue(VoiceDirector.offCooldown(null, Integer.MAX_VALUE, 200));
    }

    @Test
    @DisplayName("a line just played waits out its cooldown, to the tick")
    void cooldownIsRespected()
    {
        assertFalse(VoiceDirector.offCooldown(100, 100, 200), "a line repeated on the same tick");
        assertFalse(VoiceDirector.offCooldown(100, 299, 200), "a line repeated one tick early");
        assertTrue(VoiceDirector.offCooldown(100, 300, 200), "a line stayed silent past its cooldown");
    }

    @Test
    @DisplayName("a moment that changes nothing says nothing")
    void silenceIsTheDefault()
    {
        assertTrue(VoiceDirector.fired(calm(), calm()).isEmpty());
    }
}
