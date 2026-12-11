package com.subnautica.pda;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;

import java.util.Optional;

/**
 * One thing the PDA can learn about, defined in a datapack rather than in code.
 *
 * <p>
 * This is the whole of "adding an entry needs no Java": a file under
 * {@code data/<pack>/subnautica/scan_entry/}, a title and a body in the language file, and the
 * scanner finds it. Nothing here names a specific block, creature or recipe, so the mod's own
 * entries and a server's additions are the same kind of thing.
 *
 * @param kind
 *            whether {@code target} names a block or an entity type
 * @param target
 *            the registry id of what has to be scanned
 * @param scans
 *            how many scans complete the entry; more than one makes it a fragment, where
 *            partial progress is the point
 * @param unlocks
 *            the blueprint this entry grants when complete, if any
 * @param category
 *            which part of the databank it files under
 */
public record ScanEntry(TargetKind kind, ResourceLocation target, int scans, Optional<ResourceLocation> unlocks, String category)
{
    public static final Codec<ScanEntry> CODEC = RecordCodecBuilder
        .create(instance -> instance.group(TargetKind.CODEC.fieldOf("kind").forGetter(ScanEntry::kind), ResourceLocation.CODEC.fieldOf("target").forGetter(ScanEntry::target),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("scans", 1).forGetter(ScanEntry::scans), ResourceLocation.CODEC.optionalFieldOf("unlocks").forGetter(ScanEntry::unlocks),
            Codec.STRING.optionalFieldOf("category", "general").forGetter(ScanEntry::category)).apply(instance, ScanEntry::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ScanEntry> STREAM_CODEC = StreamCodec.composite(TargetKind.STREAM_CODEC, ScanEntry::kind, ResourceLocation.STREAM_CODEC, ScanEntry::target,
        ByteBufCodecs.VAR_INT, ScanEntry::scans, ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional), ScanEntry::unlocks, ByteBufCodecs.STRING_UTF8, ScanEntry::category, ScanEntry::new);

    /** Whether one scan is the whole story, or this is something assembled from fragments. */
    public boolean isFragment()
    {
        return scans > 1;
    }

    /** What a scanner can be pointed at. */
    public enum TargetKind implements StringRepresentable
    {
        BLOCK("block"), ENTITY("entity");

        public static final Codec<TargetKind> CODEC = StringRepresentable.fromEnum(TargetKind::values);
        // Typed on ByteBuf rather than the registry buffer because that is what idMapper gives
        // back, and composite takes any codec whose buffer the target buffer satisfies.
        public static final StreamCodec<ByteBuf, TargetKind> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[index], TargetKind::ordinal);

        private final String name;

        TargetKind(String name)
        {
            this.name = name;
        }

        @Override
        public String getSerializedName()
        {
            return name;
        }
    }
}
