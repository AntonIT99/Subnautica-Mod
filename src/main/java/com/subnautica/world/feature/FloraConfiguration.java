package com.subnautica.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * What a patch of flora is made of, entirely from data.
 *
 * <p>
 * Height is an {@link IntProvider} rather than a number so a kelp bed can be ragged: every growth
 * rolls its own, which is the difference between a forest and a row of posts.
 *
 * @param plant
 *            what to place, which may vary per block
 * @param height
 *            how many segments tall each growth is
 * @param attempts
 *            how many growths to try per patch
 * @param spread
 *            how far from the patch's origin they may land
 */
public record FloraConfiguration(BlockStateProvider plant, IntProvider height, int attempts, int spread) implements FeatureConfiguration
{
    public static final Codec<FloraConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(BlockStateProvider.CODEC.fieldOf("plant").forGetter(FloraConfiguration::plant),
        // A creepvine stands thirty metres in the Kelp Forest; the old cap of twelve was written for
        // a frond in a forest a few blocks deep.
        IntProvider.codec(1, 48).optionalFieldOf("height", ConstantInt.of(1)).forGetter(FloraConfiguration::height),
        ExtraCodecs.POSITIVE_INT.optionalFieldOf("attempts", 24).forGetter(FloraConfiguration::attempts), ExtraCodecs.POSITIVE_INT.optionalFieldOf("spread", 7).forGetter(FloraConfiguration::spread))
        .apply(instance, FloraConfiguration::new));
}
