package com.subnautica.pda;

import com.subnautica.Subnautica;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * The datapack registry of scan entries, and the lookups that answer "is there an entry for this".
 *
 * <p>
 * A datapack registry rather than a list in code, which is what makes the PDA data-driven: entries
 * are loaded from {@code data/<pack>/subnautica/scan_entry/}, and because they are also sent to the
 * client, a databank screen can read titles without asking the server for them.
 */
public final class ScanEntries
{
    public static final ResourceKey<Registry<ScanEntry>> REGISTRY = ResourceKey.createRegistryKey(Subnautica.id("scan_entry"));

    private ScanEntries()
    {}

    /** The same codec for disk and for the network, so a client knows every entry the server does. */
    public static void register(DataPackRegistryEvent.NewRegistry event)
    {
        event.dataPackRegistry(REGISTRY, ScanEntry.CODEC, ScanEntry.CODEC);
    }

    public static Registry<ScanEntry> entries(Level level)
    {
        return level.registryAccess().registryOrThrow(REGISTRY);
    }

    /**
     * The entry for a block, if any.
     *
     * <p>
     * A linear walk over the registry. Scanning is something a player does a few times a minute
     * at most, and an index would be another thing to invalidate when a datapack reloads.
     */
    public static Optional<Holder.Reference<ScanEntry>> forBlock(Level level, BlockState state)
    {
        ResourceLocation id = level.registryAccess().registryOrThrow(Registries.BLOCK).getKey(state.getBlock());
        return find(level, ScanEntry.TargetKind.BLOCK, id);
    }

    /** The entry for an entity, if any. */
    public static Optional<Holder.Reference<ScanEntry>> forEntity(Level level, Entity entity)
    {
        ResourceLocation id = level.registryAccess().registryOrThrow(Registries.ENTITY_TYPE).getKey(entity.getType());
        return find(level, ScanEntry.TargetKind.ENTITY, id);
    }

    private static Optional<Holder.Reference<ScanEntry>> find(Level level, ScanEntry.TargetKind kind, ResourceLocation target)
    {
        if (target == null)
        {
            return Optional.empty();
        }
        return entries(level).holders().filter(holder -> holder.value().kind() == kind && holder.value().target().equals(target)).findFirst();
    }
}
