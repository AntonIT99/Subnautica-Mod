package com.subnautica.world.feature;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A lava vent: a glowing chimney on the seafloor with a sealed chamber of lava buried under it.
 *
 * <p>
 * <strong>Why the lava is buried.</strong> Minecraft does not allow lava to stand next to water.
 * {@code LiquidBlock#shouldSpreadLiquid} turns a lava source that has water above it or beside it
 * into obsidian on its next block update, and flowing lava into cobblestone — so an open lava lake
 * on the floor of an ocean survives exactly until something updates it. The only lava the game
 * keeps down here is lava with rock around it, which is why this feature places a shell and not a
 * pool. The chimney above is what makes the chamber findable: the glow in its cracks is the sign
 * that says there is lava under this spot.
 *
 * <p>
 * Nothing here is a new gameplay rule, deliberately. The chamber is real lava and what it does to
 * a diver who digs into it is Minecraft's own business, so the lava zone is dangerous without the
 * mod adding a hazard of its own that would need its own off switch.
 */
public class LavaVentFeature extends net.minecraft.world.level.levelgen.feature.Feature<VentConfiguration>
{
    /** How often a block of the bare chimney shows the glow underneath rather than rock. */
    private static final int CRACK_IN = 3;

    public LavaVentFeature()
    {
        super(VentConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<VentConfiguration> context)
    {
        if (!FeatureSettings.isEnabled(Feature.TERRAIN_FEATURES, context.level().getLevel()))
        {
            return false;
        }
        return build(context.level(), context.random(), context.origin(), context.config());
    }

    /**
     * Builds one vent on the floor under {@code origin} and says whether it got one.
     *
     * <p>
     * Separate from {@link #place} for the same reason the outcrops and the flora are: that one
     * answers whether a vent may exist here at all, which is the server's decision, and this one is
     * the vent. It writes nothing until it knows the chamber fits, because a chimney with no lava
     * under it is the thing this feature exists to stop being true.
     */
    public static boolean build(WorldGenLevel level, RandomSource random, BlockPos origin, VentConfiguration config)
    {
        BlockPos floor = Seafloor.under(level, origin);
        if (floor == null)
        {
            return false;
        }

        int radius = config.radius();
        // The chamber hangs below the seabed with `cover` blocks of it left above the shell, so
        // the shell itself is never the surface a diver swims over.
        int centre = floor.getY() - config.cover().sample(random) - radius - 2;
        if (centre - radius - 1 <= level.getMinBuildHeight())
        {
            return false;
        }

        chamber(level, random, new BlockPos(floor.getX(), centre, floor.getZ()), radius, config);
        chimney(level, random, floor, config);
        return true;
    }

    /**
     * Hollows a ball of {@code fill} and wraps it in one block of {@code shell} all round.
     *
     * <p>
     * The wrap is the whole point and is not decoration: it is what keeps the lava lava. Writing
     * the shell over whatever is there — seabed, or the water of a flooded cave the chamber
     * happens to reach into — is deliberate, since a chamber that opened into a cave would fizz
     * away to obsidian the moment the chunk ticked.
     */
    private static void chamber(WorldGenLevel level, RandomSource random, BlockPos centre, int radius, VentConfiguration config)
    {
        int sealed = radius + 1;
        for (int dx = -sealed; dx <= sealed; dx++)
        {
            for (int dy = -sealed; dy <= sealed; dy++)
            {
                for (int dz = -sealed; dz <= sealed; dz++)
                {
                    int distance = dx * dx + dy * dy + dz * dz;
                    if (distance > sealed * sealed)
                    {
                        continue;
                    }
                    BlockPos at = centre.offset(dx, dy, dz);
                    BlockStateProvider material = distance <= radius * radius ? config.fill() : config.shell();
                    level.setBlock(at, material.getState(random, at), 2);
                }
            }
        }
    }

    /**
     * Stacks a chimney up from the floor, stopping where the water stops.
     *
     * <p>
     * Its lower third is three blocks across and ragged at the corners; above that it is a bare
     * column, which is where the cracks and the mouth are worth looking at. A chimney that meets an
     * overhang keeps what it has, the way a kelp frond that reaches the surface does.
     */
    private static void chimney(WorldGenLevel level, RandomSource random, BlockPos floor, VentConfiguration config)
    {
        int height = config.height().sample(random);
        for (int step = 0; step < height; step++)
        {
            BlockPos centre = floor.above(step);
            if (!level.getBlockState(centre).is(Blocks.WATER))
            {
                return;
            }
            if (step * 3 < height)
            {
                skirt(level, random, centre, config);
            }
            boolean mouth = step == height - 1;
            BlockState state = mouth || random.nextInt(CRACK_IN) == 0 ? config.core().getState(random, centre) : config.shell().getState(random, centre);
            level.setBlock(centre, state, 2);
        }
    }

    /** The rough ring of rock around the chimney's foot, with its corners knocked off at random. */
    private static void skirt(WorldGenLevel level, RandomSource random, BlockPos centre, VentConfiguration config)
    {
        for (int dx = -1; dx <= 1; dx++)
        {
            for (int dz = -1; dz <= 1; dz++)
            {
                BlockPos at = centre.offset(dx, 0, dz);
                boolean corner = Math.abs(dx) + Math.abs(dz) == 2;
                if (at.equals(centre) || corner && random.nextBoolean() || !level.getBlockState(at).is(Blocks.WATER))
                {
                    continue;
                }
                level.setBlock(at, config.shell().getState(random, at), 2);
            }
        }
    }
}
