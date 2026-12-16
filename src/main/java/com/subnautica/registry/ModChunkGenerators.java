package com.subnautica.registry;

import com.mojang.serialization.MapCodec;
import com.subnautica.Subnautica;
import com.subnautica.world.OceanChunkGenerator;
import com.subnautica.world.crater.CraterBiomeSource;
import com.subnautica.world.crater.CraterDensity;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;

import java.util.function.Supplier;

/**
 * The ocean's generator and the two pieces it is built from: a biome source and a density function
 * that both read the Crater's map. Named by type in {@code data/subnautica/dimension} and
 * {@code worldgen/noise_settings}.
 */
public final class ModChunkGenerators
{
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> REGISTER = DeferredRegister.create(Registries.CHUNK_GENERATOR, Subnautica.MOD_ID);
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, Subnautica.MOD_ID);
    public static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTIONS = DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, Subnautica.MOD_ID);

    public static final Supplier<MapCodec<OceanChunkGenerator>> OCEAN = REGISTER.register("ocean", () -> OceanChunkGenerator.CODEC);

    public static final Supplier<MapCodec<CraterBiomeSource>> CRATER_BIOMES = BIOME_SOURCES.register("crater", () -> CraterBiomeSource.CODEC);

    public static final Supplier<MapCodec<CraterDensity>> CRATER_TERRAIN = DENSITY_FUNCTIONS.register("crater", () -> CraterDensity.MAP_CODEC);

    private ModChunkGenerators()
    {}
}
