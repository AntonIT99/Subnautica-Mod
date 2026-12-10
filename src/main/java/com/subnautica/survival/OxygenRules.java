package com.subnautica.survival;

/**
 * The survival loop itself, as a function. No world, no player, no config: a situation goes in and
 * an outcome comes out, which is what makes the behaviour testable without Minecraft and keeps the
 * event handler free of arithmetic.
 *
 * <p>
 * One drain path, as P1 requires: air always leaves the player's lungs, and a tank refills those
 * lungs in chunks. Drowning begins when the lungs are empty and no source has anything left, so
 * there is a single place where suffocation can start.
 */
public final class OxygenRules
{
    private OxygenRules()
    {}

    /**
     * What the world looks like to the loop this tick.
     *
     * @param breathable
     *            air is available to breathe: head out of water, a Water Breathing effect,
     *            conduit power, or creative flight over the ocean
     * @param depth
     *            blocks below the dimension's sea level, zero at or above it
     * @param breath
     *            personal breath left, in ticks
     * @param capacity
     *            personal breath capacity, Respiration included
     * @param sourceCharge
     *            air left in the active air source, zero when there is none
     * @param safeDepthBonus
     *            extra safe depth from gear, which P5 fills in
     */
    public record Situation(boolean breathable, int depth, float breath, int capacity, int sourceCharge, int safeDepthBonus)
    {}

    /**
     * What the loop decided.
     *
     * @param breath
     *            personal breath after this tick
     * @param sourceDrain
     *            air to take out of the active source
     * @param sourceRefill
     *            air to put back into the active source
     * @param suffocating
     *            the player has nothing left to breathe
     */
    public record Outcome(float breath, int sourceDrain, int sourceRefill, boolean suffocating)
    {}

    public static Outcome tick(Situation situation, SurvivalTuning tuning)
    {
        float breath = Math.clamp(situation.breath(), 0.0F, situation.capacity());

        if (situation.breathable())
        {
            // Lungs first and quickly, the tank slowly: a diver who surfaces for a moment gets
            // their breath back, but refilling a tank is something you wait for.
            float refilled = Math.min(situation.capacity(), breath + tuning.breathRefillPerTick());
            return new Outcome(refilled, 0, tuning.tankRefillPerTick(), false);
        }

        breath -= tuning.drainPerTick(situation.depth(), situation.safeDepthBonus());
        if (breath > 0.0F)
        {
            return new Outcome(breath, 0, 0, false);
        }

        // Lungs empty: pull a chunk out of the active source. The overdraft is carried over, so no
        // air is created by the hand-off.
        float deficit = -breath;
        int wanted = Math.min(situation.capacity(), tuning.tankTransferChunk());
        int pulled = Math.min(situation.sourceCharge(), wanted);
        if (pulled <= 0)
        {
            return new Outcome(0.0F, 0, 0, true);
        }

        float afterPull = pulled - deficit;
        return new Outcome(Math.max(0.0F, afterPull), pulled, 0, afterPull <= 0.0F);
    }

    /**
     * Ambient pressure damage per tick, which is its own rule rather than part of the air loop:
     * depth-dependent oxygen drain belongs to the oxygen rules, and a dimension can enable one
     * without the other.
     */
    public static float pressureDamagePerTick(int depth, SurvivalTuning tuning)
    {
        if (depth <= tuning.pressureSafeDepth())
        {
            return 0.0F;
        }
        return tuning.pressureDamagePerSecond() / 20.0F;
    }
}
