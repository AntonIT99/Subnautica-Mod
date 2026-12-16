package com.subnautica.world.feature;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.registry.ModBlocks;
import com.subnautica.world.crater.CraterMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Giant Cove Tree, the one of its kind, in the Lost River's Tree Cove at the wiki's (-920,
 * -860, 425). A landmark rather than a plant that grows anywhere: every chunk asks, and only the
 * chunk holding that point in its copy of the map grows it, on the cave floor under it.
 *
 * <p>
 * Kept within twenty blocks of its trunk, because a feature may only write in the chunks next to
 * its own.
 */
public class GiantCoveTreeFeature extends net.minecraft.world.level.levelgen.feature.Feature<NoneFeatureConfiguration>
{
    /** The tree in the game's coordinates: x east, depth down, z north. */
    private static final int GAME_X = -920;
    private static final int GAME_DEPTH = 860;
    private static final int GAME_Z = 425;
    private static final int SEA_LEVEL = 63;
    private static final int TRUNK = 30;

    public GiantCoveTreeFeature()
    {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context)
    {
        if (!FeatureSettings.isEnabled(Feature.PLANTS, context.level().getLevel()))
        {
            return false;
        }
        BlockPos origin = context.origin();
        int x = landmark(origin.getX(), GAME_X);
        int z = landmark(origin.getZ(), -GAME_Z);
        if (x >> 4 != origin.getX() >> 4 || z >> 4 != origin.getZ() >> 4)
        {
            return false;
        }
        BlockPos floor = floor(context.level(), new BlockPos(x, SEA_LEVEL - GAME_DEPTH + 20, z));
        return floor != null && grow(context.level(), context.random(), floor);
    }

    /** The point in the copy of the map that holds {@code near}, along one axis. */
    private static int landmark(int near, int point)
    {
        return near - Math.floorMod(near + CraterMap.SPAN / 2, CraterMap.SPAN) + CraterMap.SPAN / 2 + point;
    }

    private static BlockPos floor(WorldGenLevel level, BlockPos start)
    {
        BlockPos cursor = start;
        for (int i = 0; i < 80; i++)
        {
            if (Seafloor.canHold(level, cursor))
            {
                return cursor;
            }
            cursor = cursor.below();
        }
        return null;
    }

    /** Grows the tree with its foot at {@code floor}. */
    public static boolean grow(WorldGenLevel level, RandomSource random, BlockPos floor)
    {
        BlockState wood = ModBlocks.GIANT_COVE_TREE.get().defaultBlockState();
        BlockState gel = ModBlocks.COVE_TREE_GEL_SACK.get().defaultBlockState();
        BlockState tendril = ModBlocks.COVE_TREE_TENDRIL.get().defaultBlockState();
        for (int y = 0; y < TRUNK; y++)
        {
            double radius = Mth.lerp(y / (double) TRUNK, 3.5, 1.5);
            disc(level, floor.above(y), radius, wood.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        }
        // Roots across the floor, and a crown of branches that rise and then hang their tendrils.
        for (int i = 0; i < 7; i++)
        {
            double angle = i * Math.PI * 2 / 7 + random.nextDouble() * 0.4;
            branch(level, floor, angle, 12, 0.0, wood);
            crown(level, branch(level, floor.above(TRUNK - 4 - random.nextInt(6)), angle + 0.45, 14 + random.nextInt(5), 0.35, wood), gel, tendril);
        }
        for (int y = TRUNK; y < TRUNK + 3; y++)
        {
            disc(level, floor.above(y), 2.5 - (y - TRUNK), gel);
        }
        return true;
    }

    /** Grows a limb outwards from a point and returns where it ends. */
    private static BlockPos branch(WorldGenLevel level, BlockPos from, double angle, int length, double rise, BlockState wood)
    {
        BlockPos at = from;
        for (int step = 2; step <= length; step++)
        {
            at = from.offset(Mth.floor(Math.cos(angle) * step), Mth.floor(rise * step), Mth.floor(Math.sin(angle) * step));
            Direction.Axis axis = Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle)) ? Direction.Axis.X : Direction.Axis.Z;
            GiantGrowth.grow(level, at, wood.setValue(RotatedPillarBlock.AXIS, axis));
        }
        return at;
    }

    /** A gel sack on a branch's end, with tendrils hanging from it. */
    private static void crown(WorldGenLevel level, BlockPos end, BlockState tip, BlockState hanging)
    {
        GiantGrowth.grow(level, end.above(), tip);
        for (int down = 1; down <= 6 && level.getBlockState(end.below(down)).is(Blocks.WATER); down++)
        {
            level.setBlock(end.below(down), hanging, 2);
        }
    }

    private static void disc(WorldGenLevel level, BlockPos centre, double radius, BlockState state)
    {
        int r = Mth.ceil(radius);
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                if (dx * dx + dz * dz <= radius * radius)
                {
                    GiantGrowth.grow(level, centre.offset(dx, 0, dz), state);
                }
            }
        }
    }
}
