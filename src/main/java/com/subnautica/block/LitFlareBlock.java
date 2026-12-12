package com.subnautica.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A flare burning where it was planted.
 *
 * <p>
 * The mod's answer to a dark seafloor, and the reason it is a block rather than a held light:
 * Minecraft lights the world from blocks, so a light that moves with a player has to be written
 * into the world every tick, and that is the one thing Sodium and Distant Horizons both punish.
 * Planted, it is an ordinary light source, it survives a reload, and a diver can lay a trail of
 * them down a cave and find the way back.
 *
 * <p>
 * It burns out on a scheduled tick rather than a random one, because a flare has a length and a
 * player should be able to rely on it. Random ticks would make two flares planted together go out
 * minutes apart.
 *
 * <p>
 * Waterlogged by default when placed in water, which is nearly always. The water does not put it
 * out - a real flare does not care either - and the state matters because without it the block
 * would drain the cube it sits in and leave a hole in the ocean.
 */
public class LitFlareBlock extends Block implements SimpleWaterloggedBlock
{
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** Five minutes, the length Subnautica's flare burns for. */
    public static final int BURN_TICKS = 6000;

    private static final VoxelShape SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 10.0, 10.0);

    public LitFlareBlock(Properties properties)
    {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        boolean inWater = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return defaultBlockState().setValue(WATERLOGGED, inWater);
    }

    @Override
    protected FluidState getFluidState(BlockState state)
    {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return SHAPE;
    }

    /** It stands on something. A flare dropped over a trench should fall, not hang in the water. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos)
    {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos)
    {
        if (state.getValue(WATERLOGGED))
        {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    /** The burn is started when the block appears, so a flare placed by any means has a life. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving)
    {
        level.scheduleTick(pos, this, BURN_TICKS);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
    {
        // Back to whatever it was standing in, so a burnt-out flare underwater leaves water and
        // not an air pocket a diver could breathe from.
        level.setBlockAndUpdate(pos, state.getValue(WATERLOGGED) ? Fluids.WATER.defaultFluidState().createLegacyBlock() : Blocks.AIR.defaultBlockState());
    }
}
