package com.subnautica.world.crater;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Biomes by place, as the wiki's map lays them out, instead of by climate.
 *
 * <p>
 * The ocean first chose its biomes by depth alone, a ladder from the shallows to the lava zone
 * that held everywhere. That is not how the game is built: its biomes are regions, each with a
 * range of depths, and the Grand Reef is four hundred metres down in one place and two hundred in
 * the next. This asks {@link CraterTerrain}, which reads the traced map, and ignores the climate
 * sampler entirely.
 */
public final class CraterBiomeSource extends BiomeSource
{
    public static final MapCodec<CraterBiomeSource> CODEC = RecordCodecBuilder
        .mapCodec(instance -> instance.group(RegistryOps.retrieveGetter(Registries.BIOME)).apply(instance, instance.stable(CraterBiomeSource::new)));

    private final Map<CraterBiome, Holder<Biome>> biomes = new EnumMap<>(CraterBiome.class);

    public CraterBiomeSource(HolderGetter<Biome> lookup)
    {
        for (CraterBiome biome : CraterBiome.values())
        {
            biomes.put(biome, lookup.getOrThrow(biome.key()));
        }
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec()
    {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes()
    {
        return Arrays.stream(CraterBiome.values()).map(biomes::get);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler)
    {
        return biomes.get(CraterTerrain.get().biomeAt(QuartPos.toBlock(x) + 2, QuartPos.toBlock(y) + 2, QuartPos.toBlock(z) + 2));
    }
}
