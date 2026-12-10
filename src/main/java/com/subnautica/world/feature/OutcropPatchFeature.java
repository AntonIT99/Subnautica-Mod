package com.subnautica.world.feature;

import com.subnautica.config.FeatureSettings;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * Scatters a handful of outcrops across the seafloor around one origin.
 *
 * <p>
 * Two things make this a class rather than a vanilla {@code random_patch} in data. The first is
 * the opt-in: generated content outside our own dimensions is off until a server operator asks for
 * it, and this is the place that asks. Checking it here rather than in a biome modifier means a
 * world that is switched on starts producing outcrops in its next new chunks, with no reload, and
 * a world that is switched off keeps the terrain it already has.
 *
 * <p>
 * The second is where they land. An outcrop belongs on the floor of a water body, standing in
 * water on something solid — not buried in the seabed, not floating, and not on dry land. The
 * ocean-floor heightmap answers that directly, and checking the two blocks keeps it honest when a
 * biome's floor turns out to be sand over a cave.
 */
public class OutcropPatchFeature extends Feature<SimpleBlockConfiguration>
{
    /**
     * Attempts per origin, and how far they scatter. Deliberately a loose scatter rather than a
     * tight cluster: a seafloor dotted with single rocks reads as something to swim out and find,
     * and a pile of them reads as a quarry.
     */
    private static final int ATTEMPTS = 14;
    private static final int SPREAD = 6;
    /** How far below the origin a floor is still worth looking for. */
    private static final int MAX_DROP = 16;

    public OutcropPatchFeature()
    {
        super(SimpleBlockConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<SimpleBlockConfiguration> context)
    {
        WorldGenLevel level = context.level();
        if (!FeatureSettings.isEnabled(com.subnautica.config.Feature.RESOURCE_DEPOSITS, level.getLevel()))
        {
            return false;
        }

        return scatter(level, context.random(), context.origin(), context.config().toPlace(), SPREAD, ATTEMPTS) > 0;
    }

    /**
     * Places outcrops on the seafloor around an origin and returns how many landed.
     *
     * <p>
     * Separate from {@link #place} so the two halves can be tested apart: this one is where the
     * rocks go, {@link #place} is whether they are allowed to go anywhere at all. A test that could
     * only call {@code place} would have to switch a server config on to see a single rock placed,
     * and would then no longer be testing the switch.
     */
    public static int scatter(WorldGenLevel level, RandomSource random, BlockPos origin, BlockStateProvider toPlace, int spread, int attempts)
    {
        int placed = 0;
        for (int attempt = 0; attempt < attempts; attempt++)
        {
            BlockPos scattered = origin.offset(random.nextInt(spread * 2 + 1) - spread, 0, random.nextInt(spread * 2 + 1) - spread);
            BlockPos floor = seafloorUnder(level, scattered);
            if (floor == null)
            {
                continue;
            }
            BlockState outcrop = toPlace.getState(random, floor);
            level.setBlock(floor, outcrop, 2);
            placed++;
        }
        return placed;
    }

    /**
     * Walks down from a position to the first spot that can hold an outcrop, or null if there is
     * none within reach.
     *
     * <p>
     * Deliberately a scan rather than the ocean-floor heightmap this used at first. That heightmap
     * is a worldgen one: it is maintained while a chunk is being generated and not afterwards, so
     * anything built on it can only be exercised by generating a world — the game test over a
     * flooded floor placed nothing at all, and the code was right while the test could not see it.
     * The scan reads the same two blocks the heightmap would have pointed at, works in a finished
     * world as well as a generating one, and finds the floor under an overhang or inside a flooded
     * cave, which the heightmap steps over.
     */
    private static BlockPos seafloorUnder(WorldGenLevel level, BlockPos start)
    {
        BlockPos cursor = start;
        for (int drop = 0; drop < MAX_DROP; drop++)
        {
            if (canHold(level, cursor))
            {
                return cursor;
            }
            BlockState here = level.getBlockState(cursor);
            // Anything that is neither water nor air is seabed or wall: stop, rather than tunnel
            // through it looking for a pocket underneath.
            if (!here.is(Blocks.WATER) && !here.isAir())
            {
                return null;
            }
            cursor = cursor.below();
        }
        return null;
    }

    /** True where an outcrop would stand in water on solid ground, which is the only place it belongs. */
    private static boolean canHold(WorldGenLevel level, BlockPos position)
    {
        return level.getBlockState(position).is(Blocks.WATER) && level.getBlockState(position.below()).isFaceSturdy(level, position.below(), net.minecraft.core.Direction.UP);
    }
}
