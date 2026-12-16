package com.subnautica.block;

import com.subnautica.config.FeatureSettings;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModPoiTypes;
import com.subnautica.world.CraterDimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.Optional;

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
 * ocean is a one-way trip, which it is not meant to be. One who arrives near a gateway is sent to
 * it instead, so a pair built by one crossing stays a pair on every crossing after.
 */
public class PrecursorGatewayBlock extends Block implements Portal, LiquidBlockContainer
{
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    /** As thin as a nether portal, and in the same place within the block. */
    private static final VoxelShape EAST_WEST = Block.box(0.0D, 0.0D, 6.0D, 16.0D, 16.0D, 10.0D);
    private static final VoxelShape NORTH_SOUTH = Block.box(6.0D, 0.0D, 0.0D, 10.0D, 16.0D, 16.0D);

    /** Long enough that a step through the edge does not take you, short enough not to feel stuck. */
    private static final int DWELL_TICKS = 20;

    /**
     * How far, each way and at any height, a gateway may stand from the arrival point and still be
     * the one used. The same as vanilla's search on the Overworld side: the two sides share
     * coordinates one to one, as the Overworld and itself do, not one to eight.
     */
    public static final int SEARCH_RADIUS = 128;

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

    /**
     * Water may not take the opening.
     *
     * <p>
     * Vanilla lets a fluid flow into any block that does not block movement unless it is named in
     * a list, and the nether portal is on that list. This is not, so without the refusal water
     * running past a gateway washes holes in it - the larger the opening, the more of it goes.
     */
    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid)
    {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid)
    {
        return false;
    }

    @Override
    @Nullable
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos)
    {
        boolean leaving = level.dimension() == CraterDimension.CRATER;
        ServerLevel target = leaving ? level.getServer().overworld() : level.getServer().getLevel(CraterDimension.CRATER);
        if (target == null || !FeatureSettings.isDimensionEnabled(target.dimension()))
        {
            // An operator who switched the ocean off switched off the way there as well.
            return null;
        }

        BlockPos arrival = CraterDimension.arrivalNear(target, pos);
        BlockPos opening = findGateway(target, arrival).orElseGet(() -> GatewayShape.build(target, arrival));
        return new DimensionTransition(target, Vec3.atBottomCenterOf(opening), Vec3.ZERO, entity.getYRot(), entity.getXRot(),
            DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /**
     * The bottom of the gateway nearest {@code around}, searched across the whole height of the
     * world.
     *
     * <p>
     * The height matters. A gateway built on the Overworld stands on the ground and its partner in
     * the ocean stands on the surface, and those are rarely within a few blocks of each other; a
     * search confined to a cube around the arrival misses the partner and builds a third.
     */
    public static Optional<BlockPos> findGateway(ServerLevel level, BlockPos around)
    {
        PoiManager index = level.getPoiManager();
        index.ensureLoadedAndValid(level, around, SEARCH_RADIUS);
        return index.getInSquare(type -> type.is(ModPoiTypes.PRECURSOR_GATEWAY.getKey()), around, SEARCH_RADIUS, PoiManager.Occupancy.ANY).map(PoiRecord::getPos)
            .filter(level.getWorldBorder()::isWithinBounds).filter(candidate -> level.getBlockState(candidate).is(ModBlocks.PRECURSOR_GATEWAY.get()))
            .min(Comparator.<BlockPos>comparingDouble(candidate -> candidate.distSqr(around)).thenComparingInt(Vec3i::getY)).map(candidate -> footOf(level, candidate));
    }

    /** Arriving on the bottom row, so the traveller stands in the opening rather than above it. */
    private static BlockPos footOf(ServerLevel level, BlockPos inside)
    {
        BlockPos foot = inside;
        while (level.getBlockState(foot.below()).is(ModBlocks.PRECURSOR_GATEWAY.get()))
        {
            foot = foot.below();
        }
        return foot;
    }
}
