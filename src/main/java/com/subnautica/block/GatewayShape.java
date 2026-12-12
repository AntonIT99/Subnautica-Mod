package com.subnautica.block;

import com.subnautica.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Optional;

/**
 * A rectangle of air walled in by gateway frame, and the rules for filling it.
 *
 * <p>
 * The same grammar as a nether portal, because every player already knows it: a rectangular
 * frame, corners optional, an opening between two and twenty-one blocks each way. Vanilla's own
 * {@code PortalShape} is written against its own block and is not reusable for ours without
 * reaching into it, which rule 2 of AGENTS.md asks us not to do for the sake of convenience, so
 * this is the same idea written out plainly.
 */
public final class GatewayShape
{
    /** The smallest opening, as a nether portal has it. */
    public static final int MIN_WIDTH = 2;
    public static final int MIN_HEIGHT = 3;

    /** The largest, also as vanilla has it. Beyond this a mistake is more likely than an intent. */
    public static final int MAX_SIZE = 21;

    private final Direction.Axis axis;
    private final BlockPos origin;
    private final int width;
    private final int height;

    private GatewayShape(Direction.Axis axis, BlockPos origin, int width, int height)
    {
        this.axis = axis;
        this.origin = origin;
        this.width = width;
        this.height = height;
    }

    public Direction.Axis axis()
    {
        return this.axis;
    }

    public int width()
    {
        return this.width;
    }

    public int height()
    {
        return this.height;
    }

    /** The complete frame around {@code inside}, if there is one on either axis. */
    public static Optional<GatewayShape> at(LevelAccessor level, BlockPos inside)
    {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z})
        {
            Optional<GatewayShape> found = on(level, inside, axis);
            if (found.isPresent())
            {
                return found;
            }
        }
        return Optional.empty();
    }

    private static Optional<GatewayShape> on(LevelAccessor level, BlockPos inside, Direction.Axis axis)
    {
        Direction along = Direction.get(Direction.AxisDirection.NEGATIVE, axis);
        BlockPos left = inside;
        while (isOpening(level, left.relative(along)) && inside.distManhattan(left) < MAX_SIZE)
        {
            left = left.relative(along);
        }
        BlockPos bottom = left;
        while (isOpening(level, bottom.below()) && inside.getY() - bottom.getY() < MAX_SIZE)
        {
            bottom = bottom.below();
        }

        int width = measure(level, bottom, along.getOpposite(), MAX_SIZE);
        int height = measure(level, bottom, Direction.UP, MAX_SIZE);
        if (width < MIN_WIDTH || height < MIN_HEIGHT)
        {
            return Optional.empty();
        }

        GatewayShape shape = new GatewayShape(axis, bottom, width, height);
        return shape.walled(level) ? Optional.of(shape) : Optional.empty();
    }

    /** How far the opening runs from {@code from}, stopping at the frame. */
    private static int measure(LevelAccessor level, BlockPos from, Direction towards, int limit)
    {
        int steps = 0;
        while (steps < limit && isOpening(level, from.relative(towards, steps)))
        {
            steps++;
        }
        return isFrame(level, from.relative(towards, steps)) ? steps : 0;
    }

    /** Every block around the opening is frame, so nothing leaks out of the sides. */
    private boolean walled(LevelAccessor level)
    {
        Direction along = Direction.get(Direction.AxisDirection.POSITIVE, this.axis);
        for (int column = 0; column < this.width; column++)
        {
            BlockPos foot = this.origin.relative(along, column);
            if (!isFrame(level, foot.below()) || !isFrame(level, foot.above(this.height)))
            {
                return false;
            }
            for (int row = 0; row < this.height; row++)
            {
                if (!isOpening(level, foot.above(row)))
                {
                    return false;
                }
            }
        }
        for (int row = 0; row < this.height; row++)
        {
            BlockPos side = this.origin.above(row);
            if (!isFrame(level, side.relative(along, -1)) || !isFrame(level, side.relative(along, this.width)))
            {
                return false;
            }
        }
        return true;
    }

    /** Fills the opening. Water is allowed in it, which is how the gateway is lit in the first place. */
    public void light(LevelAccessor level)
    {
        Direction along = Direction.get(Direction.AxisDirection.POSITIVE, this.axis);
        BlockState portal = ModBlocks.PRECURSOR_GATEWAY.get().defaultBlockState().setValue(PrecursorGatewayBlock.AXIS, this.axis);
        for (int column = 0; column < this.width; column++)
        {
            for (int row = 0; row < this.height; row++)
            {
                // Flag 18: tell the clients, but do not let the neighbours react and chase each
                // other while the opening is half filled.
                level.setBlock(this.origin.relative(along, column).above(row), portal, 18);
            }
        }
    }

    private static boolean isOpening(LevelAccessor level, BlockPos pos)
    {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.is(Blocks.WATER) || state.is(ModBlocks.PRECURSOR_GATEWAY.get());
    }

    private static boolean isFrame(LevelAccessor level, BlockPos pos)
    {
        return level.getBlockState(pos).is(ModBlocks.PRECURSOR_GATEWAY_FRAME.get());
    }

    /**
     * Builds a gateway at {@code around} so a traveller has a way back.
     *
     * <p>
     * It stands clear of the water rather than in it: on the ocean side the surface is open sea,
     * and a frame standing on it is both easier to find again and free of the question of what
     * flowing water does to a portal block.
     */
    public static BlockPos build(LevelAccessor level, BlockPos around)
    {
        BlockPos floor = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, around);
        BlockPos base = floor.getY() <= level.getMinBuildHeight() ? around : floor;
        BlockState frame = ModBlocks.PRECURSOR_GATEWAY_FRAME.get().defaultBlockState();
        Direction along = Direction.EAST;
        for (int column = -1; column <= MIN_WIDTH; column++)
        {
            for (int row = -1; row <= MIN_HEIGHT; row++)
            {
                boolean edge = column == -1 || column == MIN_WIDTH || row == -1 || row == MIN_HEIGHT;
                if (edge)
                {
                    level.setBlock(base.relative(along, column).above(row), frame, 18);
                }
            }
        }
        BlockPos inside = base.above();
        at(level, inside).ifPresent(shape -> shape.light(level));
        return inside;
    }
}
