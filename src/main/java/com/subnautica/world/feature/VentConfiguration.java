package com.subnautica.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * What a lava vent is made of, entirely from data.
 *
 * <p>
 * Three materials rather than one, because a vent is three things: the rock it is built of, the
 * glow that shows through its cracks, and what is buried under it. The last one is the point of the
 * feature and is named in data so a test can read back that it really is lava.
 *
 * @param shell
 *            the rock the chimney is built of and the chamber is sealed with
 * @param core
 *            what glows in the chimney's cracks and at its mouth
 * @param fill
 *            what the buried chamber holds
 * @param height
 *            how tall a chimney stands above the seafloor
 * @param cover
 *            how much seabed is left between the chamber's shell and the water
 * @param radius
 *            the chamber's radius, measured inside its shell
 */
public record VentConfiguration(BlockStateProvider shell, BlockStateProvider core, BlockStateProvider fill, IntProvider height, IntProvider cover, int radius) implements FeatureConfiguration
{
    public static final Codec<VentConfiguration> CODEC = RecordCodecBuilder
        .create(instance -> instance.group(BlockStateProvider.CODEC.fieldOf("shell").forGetter(VentConfiguration::shell), BlockStateProvider.CODEC.fieldOf("core").forGetter(VentConfiguration::core),
            BlockStateProvider.CODEC.fieldOf("fill").forGetter(VentConfiguration::fill), IntProvider.codec(1, 24).optionalFieldOf("height", UniformInt.of(3, 7)).forGetter(VentConfiguration::height),
            IntProvider.codec(1, 8).optionalFieldOf("cover", UniformInt.of(1, 3)).forGetter(VentConfiguration::cover),
            Codec.intRange(1, 4).optionalFieldOf("radius", 2).forGetter(VentConfiguration::radius)).apply(instance, VentConfiguration::new));
}
