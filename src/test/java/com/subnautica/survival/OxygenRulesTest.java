package com.subnautica.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The survival loop's behaviour, tested without a world. This is why {@link OxygenRules} is a
 * function: every case below would otherwise need a server, a player and a dive.
 */
class OxygenRulesTest
{
    private static final SurvivalTuning TUNING = SurvivalTuning.DEFAULTS;
    private static final int CAPACITY = 900;

    private static OxygenRules.Situation diving(int depth, float breath, int tankCharge)
    {
        return new OxygenRules.Situation(false, depth, breath, CAPACITY, tankCharge, 0);
    }

    @Test
    void breathableAirRefillsLungsAndTank()
    {
        OxygenRules.Outcome outcome = OxygenRules.tick(new OxygenRules.Situation(true, 0, 100.0F, CAPACITY, 0, 0), TUNING);

        assertEquals(125.0F, outcome.breath());
        assertEquals(TUNING.tankRefillPerTick(), outcome.sourceRefill());
        assertEquals(0, outcome.sourceDrain());
        assertFalse(outcome.suffocating());
    }

    @Test
    void refillStopsAtCapacity()
    {
        assertEquals(CAPACITY, OxygenRules.tick(new OxygenRules.Situation(true, 0, CAPACITY - 1, CAPACITY, 0, 0), TUNING).breath());
    }

    @Test
    void aFullLungIsClampedToCapacityOnTheFirstTick()
    {
        // A player who has never dived carries the "full lung" placeholder, which is larger than
        // any capacity. The first tick has to turn it into a number rather than drain from it.
        OxygenRules.Outcome outcome = OxygenRules.tick(diving(0, OxygenState.FULL.breath(), 0), TUNING);

        assertEquals(CAPACITY - 1.0F, outcome.breath());
    }

    @Test
    void shallowDivingCostsOneTickOfAirPerTick()
    {
        assertEquals(499.0F, OxygenRules.tick(diving(TUNING.safeDepth(), 500.0F, 0), TUNING).breath());
    }

    @Test
    void airCostsMoreWithDepthInSteps()
    {
        // 4 blocks below the safe depth: one extra unit per second, so 1.05 per tick.
        assertEquals(1.05F, TUNING.drainPerTick(TUNING.safeDepth() + 4, 0), 1.0E-6F);
        // Still 1.05 three blocks later: the penalty grows in bands a diver can feel.
        assertEquals(1.05F, TUNING.drainPerTick(TUNING.safeDepth() + 7, 0), 1.0E-6F);
        // 80 blocks below: twenty extra units per second, which is double the surface rate.
        assertEquals(2.0F, TUNING.drainPerTick(TUNING.safeDepth() + 80, 0), 1.0E-6F);
    }

    @Test
    void gearRaisesTheSafeDepth()
    {
        assertEquals(1.0F, TUNING.drainPerTick(60, 40), 1.0E-6F);
    }

    @Test
    void theTankTakesOverWhenTheLungsRunOut()
    {
        OxygenRules.Outcome outcome = OxygenRules.tick(diving(0, 0.5F, 600), TUNING);

        // A full second of air comes out of the tank, less the half tick the lungs were short.
        assertEquals(TUNING.tankTransferChunk(), outcome.sourceDrain());
        assertEquals(19.5F, outcome.breath(), 1.0E-6F);
        assertFalse(outcome.suffocating());
    }

    @Test
    void aNearlyEmptyTankGivesWhatItHas()
    {
        OxygenRules.Outcome outcome = OxygenRules.tick(diving(0, 0.0F, 3), TUNING);

        assertEquals(3, outcome.sourceDrain());
        assertEquals(2.0F, outcome.breath(), 1.0E-6F);
        assertFalse(outcome.suffocating());
    }

    @Test
    void nothingLeftToBreatheSuffocates()
    {
        OxygenRules.Outcome outcome = OxygenRules.tick(diving(0, 0.0F, 0), TUNING);

        assertEquals(0.0F, outcome.breath());
        assertEquals(0, outcome.sourceDrain());
        assertTrue(outcome.suffocating());
    }

    @Test
    void theTankIsNotRefilledWhileDiving()
    {
        assertEquals(0, OxygenRules.tick(diving(100, 500.0F, 100), TUNING).sourceRefill());
    }

    @Test
    void pressureOnlyBitesBelowItsSafeDepth()
    {
        assertEquals(0.0F, OxygenRules.pressureDamagePerTick(TUNING.pressureSafeDepth(), TUNING));
        assertEquals(TUNING.pressureDamagePerSecond() / 20.0F, OxygenRules.pressureDamagePerTick(TUNING.pressureSafeDepth() + 1, TUNING));
    }

    @Test
    void respirationRaisesCapacity()
    {
        assertEquals(900, TUNING.capacity(0));
        assertEquals(1800, TUNING.capacity(3));
        assertEquals(900, TUNING.capacity(-1));
    }
}
