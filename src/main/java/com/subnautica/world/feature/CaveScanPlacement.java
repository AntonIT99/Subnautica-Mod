package com.subnautica.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.subnautica.registry.ModFeatures;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

import java.util.stream.Stream;

/**
 * Moves a feature from somewhere inside a cave to the water just above its floor, or just under
 * its roof: vanilla's {@code environment_scan} for caves taller than its thirty-two steps.
 *
 * <p>
 * The Crater's caverns are a hundred metres high and more - the Inactive Lava Zone is four hundred -
 * so a scan capped at thirty-two blocks found the floor from a random height about one time in
 * ten and planted those caves almost bare. A start in rock gives nothing, as vanilla's does: the
 * height range is the cave's, and where the rock between its chambers is, nothing grows.
 */
public final class CaveScanPlacement extends PlacementModifier
{
    public static final MapCodec<CaveScanPlacement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
        .group(Codec.BOOL.optionalFieldOf("up", false).forGetter(CaveScanPlacement::up), Codec.intRange(1, 512).optionalFieldOf("max_steps", 256).forGetter(CaveScanPlacement::maxSteps))
        .apply(instance, CaveScanPlacement::new));

    /** Whether to look for the roof rather than the floor. */
    private final boolean up;
    /** How far to look before giving up. */
    private final int maxSteps;

    public CaveScanPlacement(boolean up, int maxSteps)
    {
        this.up = up;
        this.maxSteps = maxSteps;
    }

    public boolean up()
    {
        return up;
    }

    public int maxSteps()
    {
        return maxSteps;
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos position)
    {
        Direction step = up ? Direction.UP : Direction.DOWN;
        BlockPos cursor = position;
        for (int i = 0; i < maxSteps; i++)
        {
            if (!context.getBlockState(cursor).is(Blocks.WATER))
            {
                return Stream.empty();
            }
            BlockPos next = cursor.relative(step);
            if (context.getBlockState(next).isSolid())
            {
                return Stream.of(cursor);
            }
            cursor = next;
        }
        return Stream.empty();
    }

    @Override
    public PlacementModifierType<?> type()
    {
        return ModFeatures.CAVE_SCAN.get();
    }
}
