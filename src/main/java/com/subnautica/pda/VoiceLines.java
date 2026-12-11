package com.subnautica.pda;

import com.subnautica.Subnautica;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The datapack registry of voice lines.
 *
 * <p>
 * Synced to clients, because the client is what decides a line has been earned: every trigger is
 * visible in state the server already sends, so the voice costs no packets of its own and a mute
 * setting on the client genuinely silences it.
 */
public final class VoiceLines
{
    public static final ResourceKey<Registry<VoiceLine>> REGISTRY = ResourceKey.createRegistryKey(Subnautica.id("voice_line"));

    private VoiceLines()
    {}

    public static void register(DataPackRegistryEvent.NewRegistry event)
    {
        event.dataPackRegistry(REGISTRY, VoiceLine.CODEC, VoiceLine.CODEC);
    }

    public static Registry<VoiceLine> lines(Level level)
    {
        return level.registryAccess().registryOrThrow(REGISTRY);
    }

    /**
     * Every line attached to a trigger, as holders: the cooldown is per line, so the caller needs
     * each line's id and not only its contents.
     */
    public static List<Holder.Reference<VoiceLine>> forTrigger(Level level, VoiceLine.VoiceTrigger trigger)
    {
        return lines(level).holders().filter(holder -> holder.value().trigger() == trigger).toList();
    }
}
