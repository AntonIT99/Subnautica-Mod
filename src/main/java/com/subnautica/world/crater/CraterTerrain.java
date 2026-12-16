package com.subnautica.world.crater;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The shape of the Crater in blocks: where the seabed is, what floats over it, and what is hollow
 * beneath it.
 *
 * <p>
 * {@link CraterMap} says how deep the wiki's maps are, one height every 32 metres. This adds what
 * those maps are too coarse to show - the ridges of the Dunes, the spires of the Crag Field, the
 * underside of an island - with noise whose kind depends on the biome, and blends it across
 * biome borders so that a change of biome is never a step in the ground. The noise is seeded with
 * a constant, not the world seed: the Crater is the same place in every world, as it is in the
 * game, and a coordinate from the wiki leads to the same spot in all of them.
 */
public final class CraterTerrain
{
    /** Where the sea's surface is. The noise settings say the same; both come from one decision in P7. */
    public static final int SEA_LEVEL = 63;

    /** Below this gap between top and seabed, ground is one solid mass rather than something floating. */
    private static final double FLOATING_GAP = 40.0;
    /** How many blocks of density one unit stands for. Linear in y, so interpolation finds the surface exactly. */
    private static final double SCALE = 8.0;
    /** How close to a cave a quart of rock must lie to be counted as part of it, for its surface. */
    private static final double CAVE_BIOME_MARGIN = 6.0;
    /** Caves are only named as such well under the seabed, so a shaft's mouth keeps its zone's flora. */
    private static final int CAVE_BIOME_COVER = 12;
    /** How far a biome border is shifted by noise, so the traced 16-metre cells do not show. */
    private static final double BORDER_WARP = 12.0;

    private static final CraterTerrain INSTANCE = new CraterTerrain();

    private final CraterMap map = CraterMap.get();
    private final CraterCaves caves = new CraterCaves(map);
    private final SimplexNoise fine = noise(1);
    private final SimplexNoise broad = noise(2);
    private final SimplexNoise ridges = noise(3);
    private final SimplexNoise warp = noise(4);
    private final SimplexNoise underside = noise(5);

    /**
     * One column's answer, kept per thread because the generator asks for one column many times in a
     * row. Never removed, on purpose: this object lives as long as the game, the worker pools that
     * call it are fixed, and each entry is one small record, so there is nothing to leak.
     */
    @SuppressWarnings("java:S5164")
    private final ThreadLocal<Column> last = ThreadLocal.withInitial(() -> new Column(Integer.MIN_VALUE, Integer.MIN_VALUE, 0, 0, 0));

    private CraterTerrain()
    {}

    public static CraterTerrain get()
    {
        return INSTANCE;
    }

    private static SimplexNoise noise(long salt)
    {
        return new SimplexNoise(RandomSource.create(4546L * 31 + salt));
    }

    /**
     * Solid where positive. The seabed, then anything floating over it, then the caves cut out of
     * both; each in blocks over {@link #SCALE}, so the generator's interpolation between its corner
     * samples puts every surface where it belongs.
     */
    public double density(int x, int y, int z)
    {
        Column column = column(x, z);
        double ground = (column.floor() - y) / SCALE;
        if (column.underside() < column.top())
        {
            ground = Math.max(ground, Math.min(column.top() - y, y - column.underside()) / SCALE);
        }
        if (ground > -1.0)
        {
            double carve = caves.carve(CraterMap.wrap(x), y, CraterMap.wrap(z));
            ground = Math.min(ground, -carve / SCALE);
        }
        return Mth.clamp(ground, -1.0, 1.0);
    }

    /** The biome at a block position, which depends on depth only for the caves and the islands. */
    public CraterBiome biomeAt(int x, int y, int z)
    {
        double wx = CraterMap.wrap(x);
        double wz = CraterMap.wrap(z);
        Column column = column(x, z);
        if (y < column.floor() - CAVE_BIOME_COVER)
        {
            CraterBiome cave = caves.biomeAt(wx, y, wz, CAVE_BIOME_MARGIN);
            if (cave != null)
            {
                return cave;
            }
        }
        if (column.top() > SEA_LEVEL && y >= SEA_LEVEL - 3)
        {
            // The game's z runs north, ours south: the Floating Island is in the south of the map.
            return wz > 0 ? CraterBiome.FLOATING_ISLAND : CraterBiome.MOUNTAIN_ISLAND;
        }
        return zoneAt(x, z);
    }

    /** The zone at a column, with its border nudged by noise. */
    public CraterBiome zoneAt(double x, double z)
    {
        double nx = x + BORDER_WARP * warp.getValue(x / 40, z / 40);
        double nz = z + BORDER_WARP * warp.getValue(z / 40 + 100, x / 40 + 100);
        return map.zoneAt(nx, nz);
    }

    /** The seabed's height at a column, in blocks, which is what the noise settings' tests measure. */
    public int floorHeight(int x, int z)
    {
        return Mth.floor(column(x, z).floor());
    }

    private Column column(int x, int z)
    {
        Column cached = last.get();
        if (cached.x() == x && cached.z() == z)
        {
            return cached;
        }
        double relief = relief(x, z);
        double floor = SEA_LEVEL + map.floorAt(x, z) + relief;
        double top = SEA_LEVEL + map.topAt(x, z) + relief;
        double bottom = top;
        if (top - floor > FLOATING_GAP)
        {
            // An island's underside: a little rougher than its top and never lower than the seabed
            // under it, so the two never merge into a wall.
            double thickness = 70 + 40 * underside.getValue(x / 90.0, z / 90.0);
            bottom = Math.max(floor + 24, top - thickness);
        }
        else
        {
            floor = Math.max(floor, top);
        }
        Column column = new Column(x, z, floor, top, bottom);
        last.set(column);
        return column;
    }

    /**
     * Roughness under the trace's resolution, blended between the biomes of the four nearest 16 m
     * cells so a border is a slope.
     */
    private double relief(int x, int z)
    {
        double total = 0;
        double weight = 0;
        double fx = (x - 8) / 16.0;
        double fz = (z - 8) / 16.0;
        int i0 = Mth.floor(fx);
        int j0 = Mth.floor(fz);
        double tx = fx - i0;
        double tz = fz - j0;
        for (int a = 0; a <= 1; a++)
        {
            for (int b = 0; b <= 1; b++)
            {
                double w = (a == 0 ? 1 - tx : tx) * (b == 0 ? 1 - tz : tz);
                if (w <= 0)
                {
                    continue;
                }
                CraterBiome biome = map.zoneAt((i0 + a) * 16 + 8.0, (j0 + b) * 16 + 8.0);
                total += w * relief(biome.relief(), x, z);
                weight += w;
            }
        }
        double base = 1.5 * fine.getValue(x / 12.0, z / 12.0);
        return base + (weight > 0 ? total / weight : 0);
    }

    private double relief(CraterBiome.Relief kind, double x, double z)
    {
        return switch (kind)
        {
            case SAND -> 3 * broad.getValue(x / 48, z / 48);
            case PLATEAU -> 4 * broad.getValue(x / 64, z / 64);
            case REEF -> 6 * broad.getValue(x / 40, z / 40) + 3 * fine.getValue(x / 20, z / 20);
            // Long crests across the prevailing current, bent by noise so they do not run ruler-straight.
            case DUNES -> 7 * Math.sin((x * 0.8 + z * 0.6) / 28 + 2.5 * broad.getValue(x / 160, z / 160)) + 3 * broad.getValue(x / 50, z / 50);
            case CRAGS -> spires(x, z, 36);
            case MOUNTAINS -> 12 * broad.getValue(x / 90, z / 90) + spires(x, z, 20);
            case ABYSS -> 6 * broad.getValue(x / 80, z / 80);
        };
    }

    /** Ridged noise kept only near its crests: rock needles out of a floor that is otherwise level. */
    private double spires(double x, double z, double height)
    {
        double crest = 1 - Math.abs(ridges.getValue(x / 26, z / 26));
        return height * Math.pow(Math.max(0, crest - 0.6) / 0.4, 2);
    }

    private record Column(int x, int z, double floor, double top, double underside)
    {}
}
