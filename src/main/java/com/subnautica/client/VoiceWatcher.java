package com.subnautica.client;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.item.DivingGear;
import com.subnautica.pda.Knowledge;
import com.subnautica.pda.ScanEntries;
import com.subnautica.pda.ScanProgress;
import com.subnautica.pda.VoiceDirector;
import com.subnautica.pda.VoiceLine;
import com.subnautica.pda.VoiceLines;
import com.subnautica.registry.ModAttachments;
import com.subnautica.survival.AirSource;
import com.subnautica.survival.AirSources;
import com.subnautica.survival.Respiration;
import com.subnautica.survival.SurvivalTuning;
import com.subnautica.world.Depths;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The PDA's voice: watches the client's own view of the diver and speaks when something changes.
 *
 * <p>
 * Entirely client-side, and that is the design rather than a shortcut. Every trigger is visible in
 * state the server already syncs — breath, depth, tank charge, scan progress — so the voice needs
 * no packets of its own, and muting it on the client genuinely silences it instead of asking the
 * server to stop sending something.
 *
 * <p>
 * What fires is {@link VoiceDirector}'s decision, which compares two moments and is tested on its
 * own. What is left here is reading the moment, the per-line cooldown, and playing the thing.
 */
public final class VoiceWatcher
{
    private static final Map<ResourceLocation, Integer> lastPlayed = new HashMap<>();
    private static final Set<ResourceLocation> alreadyHeard = new HashSet<>();

    private static VoiceDirector.Moment previous;
    private static String lastLine = "none";
    private static int ticks;
    private static int watchedTicks;

    private VoiceWatcher()
    {}

    public static void register(IEventBus gameEventBus)
    {
        gameEventBus.addListener(ClientTickEvent.Post.class, event -> onTick());
    }

    /** What the bridge reports, so a check can see that a line fired and which one. */
    public static String lastLine()
    {
        return lastLine;
    }

    /** How often the handler ran at all, against how often it got past the guard. */
    public static int ticks()
    {
        return ticks;
    }

    public static int watchedTicks()
    {
        return watchedTicks;
    }

    public static String lastMoment()
    {
        return previous == null ? "none" : previous.toString();
    }

    private static void onTick()
    {
        ticks++;
        LocalPlayer player = Minecraft.getInstance().player;
        // Forgetting the previous moment on the way out matters: without it, unmuting or rejoining
        // compares against a moment from another world and fires a backlog of lines at once.
        if (player == null || !SubnauticaConfig.VOICE_LINES.get())
        {
            previous = null;
            return;
        }

        watchedTicks++;
        VoiceDirector.Moment now = sample(player);
        if (previous != null)
        {
            for (VoiceLine.VoiceTrigger trigger : VoiceDirector.fired(previous, now))
            {
                speak(player, trigger);
            }
        }
        previous = now;
    }

    private static VoiceDirector.Moment sample(LocalPlayer player)
    {
        SurvivalTuning tuning = SubnauticaConfig.survivalTuning();
        int capacity = tuning.capacity(Respiration.level(player));
        boolean customOxygen = FeatureSettings.isEnabled(Feature.CUSTOM_OXYGEN, player.level());
        float breath = customOxygen ? player.getData(ModAttachments.OXYGEN.get()).breath(capacity) / capacity : 1.0F;
        Optional<AirSource> tank = AirSources.active(player);
        ScanProgress progress = Knowledge.of(player);

        return new VoiceDirector.Moment(breath, (int) Depths.below(player.level(), player.getEyeY()), tuning.safeDepth() + DivingGear.bonusFor(player), tank.map(AirSource::charge).orElse(0),
            completed(player, progress), progress.blueprints().size());
    }

    /**
     * Completed entries, counted rather than listed: the voice only needs to know the number went
     * up, and asking which one went up would mean a second source of truth about what is known.
     */
    private static int completed(LocalPlayer player, ScanProgress progress)
    {
        return (int) ScanEntries.entries(player.level()).holders().filter(entry -> Knowledge.knows(player, entry)).count();
    }

    private static void speak(LocalPlayer player, VoiceLine.VoiceTrigger trigger)
    {
        for (Holder.Reference<VoiceLine> holder : VoiceLines.forTrigger(player.level(), trigger))
        {
            ResourceLocation id = holder.key().location();
            VoiceLine line = holder.value();
            if (alreadyHeard.contains(id) || !VoiceDirector.offCooldown(lastPlayed.get(id), player.tickCount, line.cooldown()))
            {
                continue;
            }
            play(player, id, line);
        }
    }

    private static void play(LocalPlayer player, ResourceLocation id, VoiceLine line)
    {
        BuiltInRegistries.SOUND_EVENT.getOptional(line.sound()).ifPresent(sound -> Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, line.pitch(), line.volume())));
        line.caption().ifPresent(caption -> player.displayClientMessage(Component.translatable(caption), true));

        lastPlayed.put(id, player.tickCount);
        lastLine = id.toString();
        if (line.once())
        {
            alreadyHeard.add(id);
        }
    }

    /** A new session hears the once-only lines again; a reconnect to the same world does not. */
    public static void forget()
    {
        previous = null;
        lastPlayed.clear();
        lastLine = "none";
    }
}
