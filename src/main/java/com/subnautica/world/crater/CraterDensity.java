package com.subnautica.world.crater;

import com.mojang.serialization.MapCodec;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The Crater's terrain as a density function, so the ocean keeps vanilla's noise generator - and
 * with it everything Distant Horizons and other mods expect of one - while the shape comes from
 * the traced map.
 *
 * <p>
 * Referenced from {@code worldgen/noise_settings/crater.json} as {@code subnautica:crater} inside a
 * {@code minecraft:interpolated}, so it is asked once per noise cell corner rather than per block.
 * It has no parameters: the map is the same in every world.
 */
public final class CraterDensity implements DensityFunction.SimpleFunction
{
    public static final CraterDensity INSTANCE = new CraterDensity();
    public static final MapCodec<CraterDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    private static final KeyDispatchDataCodec<CraterDensity> DISPATCH = KeyDispatchDataCodec.of(MAP_CODEC);

    private CraterDensity()
    {}

    @Override
    public double compute(FunctionContext context)
    {
        return CraterTerrain.get().density(context.blockX(), context.blockY(), context.blockZ());
    }

    @Override
    public double minValue()
    {
        return -1.0;
    }

    @Override
    public double maxValue()
    {
        return 1.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec()
    {
        return DISPATCH;
    }
}
