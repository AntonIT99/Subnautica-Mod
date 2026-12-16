package com.subnautica.registry;

import com.mojang.serialization.MapCodec;
import com.subnautica.Subnautica;
import com.subnautica.world.OceanChunkGenerator;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;

import java.util.function.Supplier;

/** Chunk generator types, named by {@code generator.type} in {@code data/subnautica/dimension}. */
public final class ModChunkGenerators
{
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> REGISTER = DeferredRegister.create(Registries.CHUNK_GENERATOR, Subnautica.MOD_ID);

    public static final Supplier<MapCodec<OceanChunkGenerator>> OCEAN = REGISTER.register("ocean", () -> OceanChunkGenerator.CODEC);

    private ModChunkGenerators()
    {}
}
