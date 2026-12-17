package com.subnautica.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A mineral outcrop: the thing a diver swims up to, hits once, and swims away from with a material.
 *
 * <p>
 * This is Subnautica's gathering model rather than Minecraft's. There is no vein to follow and
 * no ore block to smelt: the outcrop is a small, weak lump on the seafloor, and what it yields is
 * decided by its loot table. Which material comes out is a property of the rock — limestone gives
 * one set, shale another — so a diver learns to read the seafloor instead of digging into it.
 *
 * <p>
 * A block rather than an entity, which {@code subanuticaafterzero} does and P3 weighed. An ocean
 * carries thousands of these; blocks cost nothing per tick, drop through loot tables, and place
 * through worldgen features. Entities would buy free placement and rotation for a per-entity tick,
 * their own persistence and their own renderer, which is the wrong trade for the layer every later
 * phase stands on.
 *
 * <p>
 * It is a model lying on the ground and not a cube in it, so it keeps the water round it and it
 * needs the ground: with the block under it gone it breaks off and drops what it holds. Two never
 * stack, because neither has a top to stand on.
 */
public class OutcropBlock extends Block implements SimpleWaterloggedBlock
{
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /**
     * Soft on purpose: an outcrop is gathered, not mined. It breaks in roughly a second by hand,
     * because a diver's air is the real cost of taking it, and a tool requirement would make the
     * first material unreachable before the first tool.
     */
    private static final float HARDNESS = 0.6F;

    private final VoxelShape shape;

    /**
     * @param width
     *            how wide the model is, in sixteenths of a block; its four turns share one square shape
     * @param height
     *            how tall it is, in the same
     * @param light
     *            what it gives off, for the crystals that glow in the game
     */
    public OutcropBlock(MapColor colour, double width, double height, int light)
    {
        super(BlockBehaviour.Properties.of().mapColor(colour).strength(HARDNESS).sound(SoundType.STONE).noOcclusion().lightLevel(state -> light)
            // It sits on the seafloor and is not structural: pushing it with a piston should
            // break it off rather than carry it, as a lump of rock would behave.
            .pushReaction(PushReaction.DESTROY));
        double edge = (16 - width) / 2;
        this.shape = Block.box(edge, 0, edge, 16 - edge, height, 16 - edge);
        // Wet unless told otherwise: the outcrops of worlds from before this property was here are
        // read back without it, and they all stand in the sea.
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context)
    {
        return shape;
    }

    @Override
    protected FluidState getFluidState(BlockState state)
    {
        return Boolean.TRUE.equals(state.getValue(WATERLOGGED)) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos position)
    {
        return level.getBlockState(position.below()).isFaceSturdy(level, position.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos position, BlockPos neighbourPosition)
    {
        if (Boolean.TRUE.equals(state.getValue(WATERLOGGED)))
        {
            level.scheduleTick(position, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (direction == Direction.DOWN && !canSurvive(state, level, position))
        {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbour, level, position, neighbourPosition);
    }
}
