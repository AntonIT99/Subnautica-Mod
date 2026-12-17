package com.subnautica.world;

import com.google.common.base.Suppliers;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.subnautica.world.crater.CaveGround;

import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Vanilla's noise generator, except that open space under the sea is the sea all the way down.
 *
 * <p>
 * {@code NoiseBasedChunkGenerator} fills every open block below y = -54 with lava, whatever the
 * settings' {@code default_fluid} says. The ocean first worked around that by lifting itself over
 * the line, with its surface at y 1024, and shader packs could not cope with that: they hard-code
 * the Overworld's heights (a sea near 63, clouds at 192, height fog anchored around 62), so above a
 * sea at 1024 they drew the clouds under the player and no haze at all. Replacing the one rule lets
 * the surface sit at 63 like the Overworld's, with the full depth below it.
 *
 * <p>
 * The other difference is the ground of flooded caves. Everything else is the vanilla generator, so Distant Horizons, which builds its LODs from real
 * chunks, and anything that asks for a {@code NoiseBasedChunkGenerator} still see one.
 */
public class OceanChunkGenerator extends NoiseBasedChunkGenerator
{
    public static final MapCodec<OceanChunkGenerator> CODEC = RecordCodecBuilder
        .mapCodec(instance -> instance.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(NoiseBasedChunkGenerator::generatorSettings)).apply(instance, instance.stable(OceanChunkGenerator::new)));

    public OceanChunkGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings)
    {
        super(biomeSource, settings);
        // The field is widened in the access transformer for exactly this line.
        this.globalFluidPicker = Suppliers.memoize(() -> seaAllTheWayDown(settings.value()));
    }

    /** The settings' own fluid up to sea level at every height, which is what vanilla does above -54. */
    static Aquifer.FluidPicker seaAllTheWayDown(NoiseGeneratorSettings settings)
    {
        Aquifer.FluidStatus sea = new Aquifer.FluidStatus(settings.seaLevel(), settings.defaultFluid());
        return (x, y, z) -> sea;
    }

    /** The surface rules, and then the floors they cannot see: see {@link CaveGround}. */
    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk)
    {
        super.buildSurface(level, structures, random, chunk);
        CaveGround.lay(chunk);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec()
    {
        return CODEC;
    }
}
