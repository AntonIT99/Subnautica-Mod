package com.subnautica.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A plant of the Crater's two islands, which grows in air on soil and is the one kind of flora in
 * the mod that is not a {@link SeaPlantBlock}: it has no water in it and would drown under the sea.
 */
public class LandPlantBlock extends Block
{
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 14.0, 14.0);

    public LandPlantBlock(Properties properties)
    {
        super(properties.noCollission().instabreak().noOcclusion());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context)
    {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos position)
    {
        BlockState below = level.getBlockState(position.below());
        return below.is(BlockTags.DIRT) || below.is(BlockTags.SAND);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos position, BlockPos neighbourPosition)
    {
        return direction == Direction.DOWN && !canSurvive(state, level, position) ? Blocks.AIR.defaultBlockState() : state;
    }
}
