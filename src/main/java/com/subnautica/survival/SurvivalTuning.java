package com.subnautica.survival;

/**
 * The numbers the survival loop runs on, taken as a snapshot so the rules stay testable without a
 * loaded config and without a world.
 *
 * <p>
 * Air is measured in ticks of surface breathing: a breath value of 900 is 45 seconds at the
 * surface, and the same number drains faster the deeper the player is. Keeping one unit for
 * personal breath and tank charge means the HUD, the tank and the drain all speak the same
 * language.
 *
 * <p>
 * {@link #DEFAULTS} starts from the values the BetterDiving donor shipped, which the roadmap
 * asks us to start from rather than invent: 900 ticks of breath, 300 more per Respiration level, a
 * 20-block safe depth, and one extra unit of air per second for every 4 blocks below it. They are
 * a starting point, to be tuned after test dives in shallow and deep water.
 */
public record SurvivalTuning(int breathTicks, int respirationBonusTicks, float breathRefillPerTick, int safeDepth, int depthPenaltyInterval, int tankRefillPerTick, int tankTransferChunk,
    float drowningDamagePerSecond, int pressureSafeDepth, float pressureDamagePerSecond)
{
    public static final SurvivalTuning DEFAULTS = new SurvivalTuning(900, 300, 25.0F, 20, 4, 2, 20, 2.0F, 200, 1.0F);

    /** Personal breath capacity for a given Respiration level, enchantment included. */
    public int capacity(int respirationLevel)
    {
        return breathTicks + Math.max(0, respirationLevel) * respirationBonusTicks;
    }

    /**
     * Air consumed per tick at a depth. One unit per tick at or above the safe depth, and one extra
     * unit per second for every {@link #depthPenaltyInterval} blocks below it, so the drain grows
     * in steps rather than smoothly: a diver notices crossing a band.
     */
    public float drainPerTick(int depth, int safeDepthBonus)
    {
        int safe = safeDepth + Math.max(0, safeDepthBonus);
        int extraPerSecond = Math.max(0, depth - safe) / depthPenaltyInterval;
        return 1.0F + extraPerSecond / 20.0F;
    }
}
