package com.subnautica.survival;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.item.DivingGear;
import com.subnautica.registry.ModAttachments;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.GearSounds;
import com.subnautica.world.Depths;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * Runs the survival loop on the server, once per player per tick.
 *
 * <p>
 * Server-only by design: the client is told the result through the synced oxygen attachment and
 * never computes a value of its own, so there is nothing for the two sides to disagree about.
 *
 * <p>
 * The arithmetic is in {@link OxygenRules}. What is left here is reading the world — is there
 * air to breathe, how deep is the head, which tank is worn — applying the outcome and dealing
 * damage. Both halves of the loop are behind their own per-dimension feature switch, so a world
 * can take the pressure rules without the air rules or neither.
 */
public final class SurvivalTicker
{
    private SurvivalTicker()
    {}

    public static void register(IEventBus gameEventBus)
    {
        gameEventBus.addListener(PlayerTickEvent.Post.class, SurvivalTicker::onPlayerTick);
    }

    private static void onPlayerTick(final PlayerTickEvent.Post event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player))
        {
            return;
        }

        ServerLevel level = player.serverLevel();
        SurvivalTuning tuning = SubnauticaConfig.survivalTuning();
        int depth = (int) Depths.below(level, player.getEyeY());

        // Before either air system runs, because a spent tank should be swapped whichever one is
        // in force, and one call site is the only way that stays true.
        TankHandoff.consider(player);

        if (FeatureSettings.isEnabled(Feature.CUSTOM_OXYGEN, level))
        {
            tickCustomOxygen(player, level, tuning, depth);
        }
        else
        {
            tickTankUnderVanillaAir(player, tuning);
        }

        if (FeatureSettings.isEnabled(Feature.AMBIENT_PRESSURE, level))
        {
            tickPressure(player, level, tuning, depth);
        }
    }

    private static void tickCustomOxygen(ServerPlayer player, ServerLevel level, SurvivalTuning tuning, int depth)
    {
        // Our loop owns drowning while it is on, so vanilla's air is kept full and its drowning
        // damage never fires. That is what "a single drowning path" means in practice.
        player.setAirSupply(player.getMaxAirSupply());

        OxygenState state = player.getData(ModAttachments.OXYGEN.get());
        int capacity = tuning.capacity(Respiration.level(player));
        Optional<AirSource> source = AirSources.active(player);

        OxygenRules.Outcome outcome = OxygenRules
            .tick(new OxygenRules.Situation(canBreathe(player), depth, state.breath(capacity), capacity, source.map(AirSource::charge).orElse(0), DivingGear.bonusFor(player)), tuning);

        if (source.isPresent())
        {
            if (outcome.sourceDrain() > 0)
            {
                source.get().drain(outcome.sourceDrain());
            }
            else if (outcome.sourceRefill() > 0)
            {
                source.get().refill(outcome.sourceRefill());
            }
        }

        // Setting the attachment is also what syncs it, so this only runs on a real change. It
        // normalizes the "full lung" placeholder of a fresh player into a number on the first tick.
        if (outcome.breath() != state.breath())
        {
            player.setData(ModAttachments.OXYGEN.get(), new OxygenState(outcome.breath()));
        }

        announceAir(player, state.breath(capacity), outcome.breath(), capacity);

        if (outcome.suffocating() && player.tickCount % 20 == 0)
        {
            player.hurt(SurvivalDamageTypes.source(level, SurvivalDamageTypes.SUFFOCATION), tuning.drowningDamagePerSecond());
        }
    }

    /**
     * Custom oxygen is off: vanilla air and vanilla drowning stand, and a worn tank only buys time.
     * This is the path a world gets when it wants diving gear to matter without changing how
     * Minecraft breathes.
     */
    private static void tickTankUnderVanillaAir(ServerPlayer player, SurvivalTuning tuning)
    {
        AirSources.active(player).ifPresent(source ->
        {
            if (canBreathe(player))
            {
                source.refill(tuning.tankRefillPerTick());
                return;
            }
            int air = player.getAirSupply();
            if (air > 0)
            {
                return;
            }
            // Spend the reserve at the same point as the custom loop, while vanilla still owns
            // the air meter and damage. A charged tank should not start draining on submersion.
            int supplied = source.drain(Math.min(player.getMaxAirSupply() - air, tuning.tankTransferChunk()));
            if (supplied > 0)
            {
                player.setAirSupply(air + supplied);
            }
        });
    }

    /**
     * The sound of the air going: the PDA's warnings on the way down, and a breath every few
     * seconds while there is a tank to take it from.
     *
     * <p>
     * Both are sent to the diver alone rather than played into the level, because the recordings
     * are stereo and Minecraft would not attenuate them - {@link GearSounds} has the whole of that
     * reasoning. It is also where these sounds belong: a diver hears their own breathing.
     */
    private static void announceAir(ServerPlayer player, float previousBreath, float breath, int capacity)
    {
        BreathSounds.crossed(previousBreath, breath, capacity).ifPresent(warning -> GearSounds.toDiver(player, voiceOf(warning), 0.8F, 1.0F));

        if (breath < previousBreath && BreathSounds.breathesOn(player.tickCount))
        {
            GearSounds.toDiver(player, ModSounds.MASK_BREATH, 0.35F, 1.0F);
        }
    }

    /** The recording for a mark. Three takes rather than one played thrice: they are three different warnings, and a diver learns which is which. */
    private static Holder<SoundEvent> voiceOf(BreathSounds.Warning warning)
    {
        return switch (warning)
        {
            case CRITICAL -> ModSounds.OXYGEN_CRITICAL;
            case QUARTER -> ModSounds.OXYGEN_QUARTER;
            case HALF -> ModSounds.OXYGEN_HALF;
        };
    }

    /** Pressure only reaches a submerged player, so a dry air pocket at any depth is safe. */
    private static void tickPressure(ServerPlayer player, ServerLevel level, SurvivalTuning tuning, int depth)
    {
        if (player.isSpectator() || player.getAbilities().invulnerable || player.getEyeInFluidType().isAir())
        {
            return;
        }
        float perTick = OxygenRules.pressureDamagePerTick(depth, tuning);
        if (perTick > 0.0F && player.tickCount % 20 == 0)
        {
            player.hurt(SurvivalDamageTypes.source(level, SurvivalDamageTypes.PRESSURE), perTick * 20.0F);
        }
    }

    /**
     * Peaceful regeneration and saturated food can together heal faster than suffocation harms.
     * Suppress passive healing while the custom loop has no air. Direct healing still works.
     */
    public static boolean blocksNaturalHealing(Player player)
    {
        if (!(player instanceof ServerPlayer diver) || !FeatureSettings.isEnabled(Feature.CUSTOM_OXYGEN, diver.level()) || canBreathe(diver))
        {
            return false;
        }
        SurvivalTuning tuning = SubnauticaConfig.survivalTuning();
        int capacity = tuning.capacity(Respiration.level(diver));
        return tuning.drowningDamagePerSecond() > 0.0F && diver.getData(ModAttachments.OXYGEN.get()).breath(capacity) <= 0.0F && AirSources.active(diver).map(AirSource::charge).orElse(0) <= 0;
    }

    /**
     * Whether there is air to breathe. Existing ways of breathing underwater are honoured rather
     * than replaced: a potion, a conduit or a mob that breathes water keeps working, and creative
     * flight is not a survival puzzle.
     */
    private static boolean canBreathe(Player player)
    {
        // Asking the fluid type rather than the water tag covers a modded fluid that behaves like
        // water, and it already folds in whether this entity drowns in what its eyes are in: air
        // cannot drown anyone, so a head above the surface answers this on its own.
        return player.isSpectator() || player.getAbilities().invulnerable || !player.canDrownInFluidType(player.getEyeInFluidType()) || player.hasEffect(MobEffects.WATER_BREATHING)
            || player.hasEffect(MobEffects.CONDUIT_POWER);
    }

}
