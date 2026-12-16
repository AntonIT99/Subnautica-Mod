package com.subnautica.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * A sea plant that grows in segments with a foot, a stem and a crown: the Creepvine and the
 * Bloodvine, whose donor models draw the three differently.
 *
 * <p>
 * Each segment works out which it is from its neighbours, so a stack stays right when a diver
 * cuts it in the middle: the piece left standing grows a new crown. Worldgen sets the parts itself,
 * because blocks placed during generation are not told about each other.
 */
public class TallSeaPlantBlock extends SeaPlantBlock
{
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    public TallSeaPlantBlock(Properties properties)
    {
        super(properties, 16.0);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.TOP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(PART);
    }

    /** The segment for a position in a stack, given whether the same plant is below and above it. */
    public BlockState segment(boolean plantBelow, boolean plantAbove)
    {
        if (!plantBelow)
        {
            return defaultBlockState().setValue(PART, Part.BOTTOM);
        }
        return defaultBlockState().setValue(PART, plantAbove ? Part.MIDDLE : Part.TOP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        return shapeFor(context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos position, BlockPos neighbourPosition)
    {
        return direction.getAxis() == Direction.Axis.Y ? shapeFor(level, position) : state;
    }

    private BlockState shapeFor(BlockGetter level, BlockPos position)
    {
        return segment(level.getBlockState(position.below()).is(this), level.getBlockState(position.above()).is(this));
    }

    public enum Part implements StringRepresentable
    {
        BOTTOM("bottom"), MIDDLE("middle"), TOP("top");

        private final String name;

        Part(String name)
        {
            this.name = name;
        }

        @Override
        public String getSerializedName()
        {
            return name;
        }
    }
}
