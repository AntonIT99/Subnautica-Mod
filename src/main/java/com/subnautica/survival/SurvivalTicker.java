package com.subnautica.survival;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModAttachments;
import com.subnautica.world.Depths;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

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
        int capacity = tuning.capacity(respirationLevel(player));
        Optional<AirSource> source = AirSources.active(player);

        OxygenRules.Outcome outcome = OxygenRules.tick(new OxygenRules.Situation(canBreathe(player), depth, state.breath(capacity), capacity, source.map(AirSource::charge).orElse(0), 0), tuning);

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
            int missing = player.getMaxAirSupply() - player.getAirSupply();
            if (missing <= 0)
            {
                return;
            }
            int supplied = source.drain(Math.min(missing, tuning.tankTransferChunk()));
            if (supplied > 0)
            {
                player.setAirSupply(player.getAirSupply() + supplied);
            }
        });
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

    /**
     * Respiration raises capacity instead of granting vanilla's random skipped ticks, because a
     * bar that drains at a steady rate can be read at a glance and a randomly stalling one cannot.
     */
    private static int respirationLevel(Player player)
    {
        return EnchantmentHelper.getEnchantmentLevel(player.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.RESPIRATION), player);
    }
}
