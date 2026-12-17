package com.subnautica.world.crater;

import net.minecraft.util.Mth;

/**
 * The shape of the Crater in blocks: where the seabed is, what floats over it, and what is hollow
 * beneath it.
 *
 * <p>
 * The heights are the game's own, from {@link CraterMap}, and nothing is added to them. They used to
 * be a coarse trace with noise over it, and the noise was what a diver noticed: every biome was
 * bumpy at the scale of a few blocks, and none had the plains, plateaus and long slopes the game is
 * made of. The Crater is the same place in every world, as it is in the game, and a coordinate from
 * the wiki leads to the same spot in all of them.
 */
public final class CraterTerrain
{
    /** Where the sea's surface is. The noise settings say the same; both come from one decision in P7. */
    public static final int SEA_LEVEL = 63;

    /** Ground floating thinner than this is an island's edge running out, and is left away. */
    private static final double THINNEST_ISLAND = 2.0;
    /** How many blocks of density one unit stands for. Linear in y, so interpolation finds the surface exactly. */
    private static final double SCALE = 8.0;
    /** How close to a cave a quart of rock must lie to be counted as part of it, for its surface. */
    private static final double CAVE_BIOME_MARGIN = 6.0;
    /** Caves are only named as such well under the seabed, so a shaft's mouth keeps its zone's flora. */
    private static final int CAVE_BIOME_COVER = 12;

    private static final CraterTerrain INSTANCE = new CraterTerrain();

    private final CraterMap map = CraterMap.get();
    private final CraterCaves caves = new CraterCaves(map);

    /**
     * One column's answer, kept per thread because the generator asks for one column many times in a
     * row. Never removed, on purpose: this object lives as long as the game, the worker pools that
     * call it are fixed, and each entry is one small record, so there is nothing to leak.
     */
    @SuppressWarnings("java:S5164")
    private final ThreadLocal<Column> last = ThreadLocal.withInitial(() -> new Column(Integer.MIN_VALUE, Integer.MIN_VALUE, 0, 0, 0, null));

    private CraterTerrain()
    {}

    public static CraterTerrain get()
    {
        return INSTANCE;
    }

    /**
     * Solid where positive. The seabed, then anything floating over it, then the arches and ledges,
     * then the caves cut out of all of them; each in blocks over {@link #SCALE}, so the generator's interpolation between its corner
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
        Overhang overhang = column.overhang();
        if (overhang != null)
        {
            double shape = Mth.clamp(overhang.inside(y - SEA_LEVEL) / SCALE, -1.0, 1.0);
            ground = Mth.lerp(overhang.weight(), Mth.clamp(ground, -1.0, 1.0), shape);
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
            return dryLand(map.zoneAt(x, z), wz);
        }
        return map.zoneAt(x, z);
    }

    /** Which piece of land a column above the sea belongs to. */
    private static CraterBiome dryLand(CraterBiome zone, double z)
    {
        return switch (zone)
        {
            // Seabed the Aurora pushed out of the water when it came down, along its eastern side.
            case CRASH_ZONE, CRASH_ZONE_TRENCH -> CraterBiome.CRASH_ZONE_SPIT;
            // The game's z runs north, ours south: the Floating Island is in the south of the map.
            default -> z > 0 ? CraterBiome.FLOATING_ISLAND : CraterBiome.MOUNTAIN_ISLAND;
        };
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
        double floor = SEA_LEVEL + map.floorAt(x, z);
        double top = floor;
        double underside = floor;
        double thickness = map.islandThicknessAt(x, z);
        if (thickness > THINNEST_ISLAND)
        {
            top = SEA_LEVEL + map.islandTopAt(x, z);
            underside = top - thickness;
        }
        Column column = new Column(x, z, floor, top, underside, map.overhangAt(x, z));
        last.set(column);
        return column;
    }

    private record Column(int x, int z, double floor, double top, double underside, Overhang overhang)
    {}
}
