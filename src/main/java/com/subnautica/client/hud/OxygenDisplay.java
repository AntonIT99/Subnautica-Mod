package com.subnautica.client.hud;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModAttachments;
import com.subnautica.survival.AirSource;
import com.subnautica.survival.AirSources;
import com.subnautica.survival.SurvivalTuning;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.Optional;

/**
 * What the client knows about the local player's air, and the only place that decides it.
 *
 * <p>
 * Nothing here computes a value: the server owns breath and syncs it to its own player, and the
 * tank's charge travels with the item stack the client already has. What this class adds is
 * smoothing — the synced number arrives in steps, and a bar that jumps looks broken — plus the
 * single answer to whether the oxygen HUD should be on screen at all.
 */
public final class OxygenDisplay
{
    /** How fast the drawn value chases the synced one. Higher is snappier; this is about 0.1 s. */
    private static final double SMOOTHING = 0.35;

    private static float displayedBreath = -1.0F;

    private OxygenDisplay()
    {}

    /** The air the HUD should draw, or empty when it has nothing to say. */
    public static Optional<Reading> read(LocalPlayer player, DeltaTracker deltaTracker)
    {
        SurvivalTuning tuning = SubnauticaConfig.survivalTuning();
        boolean customOxygen = FeatureSettings.isEnabled(Feature.CUSTOM_OXYGEN, player.level());
        Optional<AirSource> source = AirSources.active(player);

        int capacity = tuning.capacity(respirationLevel(player));
        float breath = customOxygen ? player.getData(ModAttachments.OXYGEN.get()).breath(capacity) : capacity;

        int sourceCharge = source.map(AirSource::charge).orElse(0);
        int sourceCapacity = source.map(AirSource::capacity).orElse(0);

        // On land with full lungs there is nothing to say, and a HUD that says nothing should not
        // be on screen. A worn tank that is still filling stays visible, because that is a wait
        // the player is deciding something about.
        boolean submerged = !player.getEyeInFluidType().isAir();
        boolean breathWorthShowing = customOxygen && (submerged || breath < capacity);
        boolean tankWorthShowing = source.isPresent() && (submerged || sourceCharge < sourceCapacity);
        if (!breathWorthShowing && !tankWorthShowing)
        {
            displayedBreath = breath;
            return Optional.empty();
        }

        return Optional.of(new Reading(customOxygen, smooth(breath, deltaTracker), capacity, sourceCharge, sourceCapacity));
    }

    /** Resets the smoothing, so a respawn or a world change does not animate from a stale value. */
    public static void forget()
    {
        displayedBreath = -1.0F;
    }

    private static float smooth(float target, DeltaTracker deltaTracker)
    {
        if (displayedBreath < 0.0F)
        {
            displayedBreath = target;
            return target;
        }
        double factor = 1.0 - Math.exp(-SMOOTHING * deltaTracker.getRealtimeDeltaTicks());
        displayedBreath += (float) ((target - displayedBreath) * factor);
        return displayedBreath;
    }

    private static int respirationLevel(LocalPlayer player)
    {
        return EnchantmentHelper.getEnchantmentLevel(player.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.RESPIRATION), player);
    }

    /**
     * One frame's worth of truth about the player's air.
     *
     * @param customOxygen
     *            the dimension runs our oxygen rules, so breath is ours to draw
     * @param breath
     *            smoothed personal breath in ticks
     * @param capacity
     *            personal breath capacity in ticks
     * @param sourceCharge
     *            air in the worn tank, zero when none is worn
     * @param sourceCapacity
     *            that tank's capacity, zero when none is worn
     */
    public record Reading(boolean customOxygen, float breath, int capacity, int sourceCharge, int sourceCapacity)
    {
        public float breathFraction()
        {
            return capacity <= 0 ? 0.0F : Math.clamp(breath / capacity, 0.0F, 1.0F);
        }

        public float sourceFraction()
        {
            return sourceCapacity <= 0 ? 0.0F : Math.clamp((float) sourceCharge / sourceCapacity, 0.0F, 1.0F);
        }

        public boolean hasSource()
        {
            return sourceCapacity > 0;
        }

        /**
         * How close the player is to having nothing left, counting the tank. The warning colour and
         * the vignette read this rather than the lung bar: a tank hands its air over a second at a
         * time, so lungs sit near empty for as long as the tank lasts, and a warning driven by the
         * lung bar alone would scream through an entirely safe dive.
         */
        public float totalFraction()
        {
            return capacity <= 0 ? 0.0F : Math.clamp((breath + sourceCharge) / capacity, 0.0F, 1.0F);
        }

        /** Seconds of air left, lungs and tank together, which is what a diver actually wants. */
        public int secondsLeft()
        {
            return (int) ((breath + sourceCharge) / 20.0F);
        }
    }
}
