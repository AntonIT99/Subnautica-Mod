package com.subnautica.pda;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What one player has scanned and what that has unlocked.
 *
 * <p>
 * Immutable, like the oxygen state, because an attachment is only synced when it is set: handing
 * back a new value is what tells the client anything happened. Half-finished scans are kept
 * separately from finished blueprints so that a datapack raising a fragment count does not wipe
 * progress — a player who had two of three scans still has two.
 *
 * @param scans
 *            entry id to the number of scans recorded for it
 * @param blueprints
 *            the blueprints unlocked, which is the part other phases gate their content on
 */
public record ScanProgress(Map<ResourceLocation, Integer> scans, Set<ResourceLocation> blueprints)
{
    public static final ScanProgress EMPTY = new ScanProgress(Map.of(), Set.of());

    public static final Codec<ScanProgress> CODEC = RecordCodecBuilder
        .create(instance -> instance.group(Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).optionalFieldOf("scans", Map.of()).forGetter(ScanProgress::scans),
            ResourceLocation.CODEC.listOf().xmap(Set::copyOf, List::copyOf).optionalFieldOf("blueprints", Set.of()).forGetter(ScanProgress::blueprints)).apply(instance, ScanProgress::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ScanProgress> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT),
        ScanProgress::scans, ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new)), ScanProgress::blueprints, ScanProgress::new);

    public int scansOf(ResourceLocation entry)
    {
        return scans.getOrDefault(entry, 0);
    }

    public boolean hasBlueprint(ResourceLocation blueprint)
    {
        return blueprints.contains(blueprint);
    }

    /** This progress with one more scan recorded against {@code entry}. */
    public ScanProgress withScan(ResourceLocation entry)
    {
        Map<ResourceLocation, Integer> updated = new HashMap<>(scans);
        updated.merge(entry, 1, Integer::sum);
        return new ScanProgress(Map.copyOf(updated), blueprints);
    }

    /** This progress with {@code blueprint} unlocked. */
    public ScanProgress withBlueprint(ResourceLocation blueprint)
    {
        Set<ResourceLocation> updated = new HashSet<>(blueprints);
        updated.add(blueprint);
        return new ScanProgress(scans, Set.copyOf(updated));
    }
}
