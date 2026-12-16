package com.subnautica.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A plant that grows down from a cave's roof, the way Drooping Stingers do: rooted on the block
 * above it, which may be rock or another of the same plant, so a growth can hang several deep.
 */
public class HangingSeaPlantBlock extends SeaPlantBlock
{
    private final VoxelShape shape;

    public HangingSeaPlantBlock(Properties properties, double length)
    {
        super(properties, length);
        this.shape = Block.box(2.0, 16.0 - length, 2.0, 14.0, 16.0, 14.0);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context)
    {
        return shape;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos position)
    {
        BlockState above = level.getBlockState(position.above());
        boolean hung = above.isFaceSturdy(level, position.above(), Direction.DOWN) || above.getBlock() == this;
        return hung && (level.getFluidState(position).is(Fluids.WATER) || level.getBlockState(position).is(Blocks.WATER));
    }

    /** Falls with what it hangs from, as vanilla's hanging plants do. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos position, BlockPos neighbourPosition)
    {
        if (direction == Direction.UP && !canSurvive(state, level, position))
        {
            return Blocks.WATER.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbour, level, position, neighbourPosition);
    }
}
