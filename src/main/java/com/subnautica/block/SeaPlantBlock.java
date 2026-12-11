package com.subnautica.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A plant that only exists underwater.
 *
 * <p>
 * It reports water as its own fluid state, the way vanilla's seagrass does, so the sea does not
 * acquire a bubble wherever something grows. That also means these blocks never need a waterlogged
 * property: there is no dry version of them to track.
 *
 * <p>
 * Tall growths are several of these stacked, and a segment accepts the same plant below it as
 * ground. One block with a flag rather than a class per plant, because the difference between a
 * blade of weed and a frond of kelp is a texture, a height and how much light it gives off.
 */
public class SeaPlantBlock extends Block
{
    private final VoxelShape shape;

    public SeaPlantBlock(Properties properties, double height)
    {
        super(properties.noCollission().instabreak().noOcclusion().replaceable());
        this.shape = Block.box(2.0, 0.0, 2.0, 14.0, height, 14.0);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context)
    {
        return shape;
    }

    /**
     * Water, always. A plant block that answered "no fluid" would punch a dry hole in the ocean
     * around every frond.
     */
    @Override
    public FluidState getFluidState(BlockState state)
    {
        return Fluids.WATER.getSource(false);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos position)
    {
        BlockState below = level.getBlockState(position.below());
        boolean rooted = below.isFaceSturdy(level, position.below(), Direction.UP) || below.getBlock() == this;
        // The block above the floor has to be water, or this is not the sea and the plant is a
        // decoration standing in air.
        return rooted && level.getFluidState(position).is(Fluids.WATER) || rooted && level.getBlockState(position).is(Blocks.WATER);
    }
}
