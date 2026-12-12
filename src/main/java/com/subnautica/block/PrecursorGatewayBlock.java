package com.subnautica.block;

import com.subnautica.config.FeatureSettings;
import com.subnautica.registry.ModBlocks;
import com.subnautica.world.OceanDimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * The lit opening of a gateway, and the one way in and out of the ocean.
 *
 * <p>
 * It behaves as a nether portal does, because that is the behaviour every player expects from
 * something shaped like one: you walk in, a moment passes, you are somewhere else. The
 * destination is decided by where you already are, so one gateway serves both directions.
 *
 * <p>
 * A traveller who arrives where no gateway stands gets one built around them. Without that the
 * ocean is a one-way trip, which it is not meant to be.
 */
public class PrecursorGatewayBlock extends Block implements Portal
{
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    /** As thin as a nether portal, and in the same place within the block. */
    private static final VoxelShape EAST_WEST = Block.box(0.0D, 0.0D, 6.0D, 16.0D, 16.0D, 10.0D);
    private static final VoxelShape NORTH_SOUTH = Block.box(6.0D, 0.0D, 0.0D, 10.0D, 16.0D, 16.0D);

    /** Long enough that a step through the edge does not take you, short enough not to feel stuck. */
    private static final int DWELL_TICKS = 20;

    public PrecursorGatewayBlock()
    {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).noCollission().noLootTable().strength(-1.0F, 3600000.0F).lightLevel(state -> 11).pushReaction(PushReaction.BLOCK));
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return state.getValue(AXIS) == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity)
    {
        if (entity.canUsePortal(false))
        {
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity)
    {
        return DWELL_TICKS;
    }

    @Override
    @Nullable
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos)
    {
        boolean leaving = level.dimension() == OceanDimension.OCEAN;
        ServerLevel target = leaving ? level.getServer().overworld() : level.getServer().getLevel(OceanDimension.OCEAN);
        if (target == null || !FeatureSettings.isDimensionEnabled(target.dimension()))
        {
            // An operator who switched the ocean off switched off the way there as well.
            return null;
        }

        BlockPos arrival = OceanDimension.arrivalNear(target, pos);
        BlockPos opening = findGateway(target, arrival).orElseGet(() -> GatewayShape.build(target, arrival));
        return new DimensionTransition(target, Vec3.atBottomCenterOf(opening), Vec3.ZERO, entity.getYRot(), entity.getXRot(),
            DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /** An existing opening close to where the traveller would land, so gateways pair up on reuse. */
    private static java.util.Optional<BlockPos> findGateway(ServerLevel level, BlockPos around)
    {
        int reach = 16;
        for (BlockPos candidate : BlockPos.betweenClosed(around.offset(-reach, -reach, -reach), around.offset(reach, reach, reach)))
        {
            if (level.getBlockState(candidate).is(ModBlocks.PRECURSOR_GATEWAY.get()))
            {
                return java.util.Optional.of(candidate.immutable());
            }
        }
        return java.util.Optional.empty();
    }
}
