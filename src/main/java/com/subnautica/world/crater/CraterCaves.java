package com.subnautica.world.crater;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.ArrayList;
import java.util.List;

/**
 * The Crater's caves: the Jellyshroom Cave, the Lost River, the Inactive Lava Zone and the Lava
 * Lakes, at the depths the wiki gives them and under the places its coordinates put them.
 *
 * <p>
 * They are laid out rather than generated, as the rest of the map is. Each is a tube between two
 * points or a chamber around one, written in the game's own coordinates - x east, depth down,
 * z north - so that every number here can be checked against an infobox: the Lost River's two
 * listed points at 970 and 909 metres, its laboratory cache at 685, the Inactive Lava Zone's two at
 * 1 340 and 1 260, the Lava Lakes' at 1 440, the Jellyshroom Cave's abandoned base at 264. Where the
 * wiki gives no coordinates the route between them is ours, kept inside each cave's canon depth
 * range: what is drawn is the game's set of places and how deep they are, not its exact tunnels.
 *
 * <p>
 * Entrances reach up to the seabed where the game has them: the Blood Kelp's trenches north and
 * south, the Deep Grand Reef, the Mountains and the Jellyshroom Cave's two shafts.
 */
final class CraterCaves
{
    private static final int SEA = 63;

    /** How far a tube's radius may wander either way, as a fraction of the radius. */
    private static final double TUBE_WOBBLE = 0.3;
    /** How far a chamber's wall may stand off its ellipsoid, in blocks. */
    private static final double CHAMBER_WOBBLE = 14.0;

    private final List<Cave> caves = new ArrayList<>();
    private final SimplexNoise wobble = new SimplexNoise(RandomSource.create(4546L));

    CraterCaves(CraterMap map)
    {
        // The Jellyshroom Cave, 135 to 305 metres down under the seam between the Safe Shallows and
        // the Grassy Plateaus. Its abandoned base stands at (85, -260, -356).
        chamber(110, 225, -370, 150, 70, 120, CraterBiome.JELLYSHROOM_CAVE);
        shaft(map, -30, -260, at(40, 200, -320), 9, CraterBiome.JELLYSHROOM_CAVE);
        shaft(map, 230, -470, at(180, 215, -430), 8, CraterBiome.JELLYSHROOM_CAVE);

        // The Lost River, 525 to 1 065 metres. South: the Blood Kelp trench and the Deep Grand Reef
        // both lead down to the laboratory cache.
        shaft(map, -1080, -540, at(-1111, 685, -655), 26, CraterBiome.LOST_RIVER);
        shaft(map, -560, -1000, at(-640, 520, -940), 24, CraterBiome.LOST_RIVER);
        tube(at(-640, 520, -940), at(-880, 640, -760), 30, CraterBiome.LOST_RIVER);
        tube(at(-880, 640, -760), at(-1111, 685, -655), 30, CraterBiome.LOST_RIVER);
        // West, under the Dunes: the Tree Cove and the Ghost Forest, the deepest of it.
        tube(at(-1111, 685, -655), at(-1200, 760, -380), 34, CraterBiome.LOST_RIVER);
        tube(at(-1200, 760, -380), at(-1240, 850, -150), 36, CraterBiome.LOST_RIVER);
        chamber(-1240, 870, -150, 110, 60, 100, CraterBiome.LOST_RIVER);
        tube(at(-1240, 850, -150), at(-1280, 970, 400), 38, CraterBiome.LOST_RIVER);
        chamber(-1280, 960, 400, 140, 70, 130, CraterBiome.LOST_RIVER);
        // North-west: the Bone Fields, and the way up into the northern Blood Kelp.
        tube(at(-1280, 970, 400), at(-850, 800, 560), 36, CraterBiome.LOST_RIVER);
        chamber(-850, 800, 560, 120, 55, 110, CraterBiome.LOST_RIVER);
        tube(at(-850, 800, 560), at(-700, 700, 1000), 30, CraterBiome.LOST_RIVER);
        tube(at(-700, 700, 1000), at(-620, 560, 1350), 28, CraterBiome.LOST_RIVER);
        shaft(map, -620, 1390, at(-620, 560, 1350), 24, CraterBiome.LOST_RIVER);
        // North and east: the corridor under the Underwater Islands to the Mountains.
        tube(at(-850, 800, 560), at(-300, 830, 760), 32, CraterBiome.LOST_RIVER);
        tube(at(-300, 830, 760), at(270, 909, 688), 32, CraterBiome.LOST_RIVER);
        tube(at(270, 909, 688), at(720, 650, 1150), 28, CraterBiome.LOST_RIVER);
        shaft(map, 800, 1250, at(720, 650, 1150), 22, CraterBiome.LOST_RIVER);

        // The Inactive Lava Zone, 960 to 1 390 metres, entered from the Lost River's north. Its tube
        // starts a little down the slope rather than on the corridor's listed point: a wider tube
        // there would claim the point, and the wiki has it in the Lost River.
        tube(at(250, 925, 650), at(120, 1010, 420), 34, CraterBiome.INACTIVE_LAVA_ZONE);
        chamber(-80, 1175, 120, 330, 200, 300, CraterBiome.INACTIVE_LAVA_ZONE);
        // The Lava Lakes beneath it, 1 280 to 1 470 metres, where the Primary Containment is.
        tube(at(-40, 1260, 0), at(180, 1360, -200), 45, CraterBiome.LAVA_LAKES);
        chamber(180, 1395, -220, 230, 85, 210, CraterBiome.LAVA_LAKES);
    }

    /**
     * How far inside a cave a point lies, in blocks: positive inside, negative in the rock. The
     * caller turns it into density, so the walls are exactly where this crosses zero.
     */
    double carve(double x, double y, double z)
    {
        double best = Double.NEGATIVE_INFINITY;
        for (Cave cave : caves)
        {
            if (cave.reaches(x, y, z))
            {
                best = Math.max(best, cave.carve(x, y, z, wobble));
            }
        }
        return best;
    }

    /** The cave a point is in or right beside, or null if it is nowhere near one. */
    CraterBiome biomeAt(double x, double y, double z, double margin)
    {
        double best = -margin;
        CraterBiome biome = null;
        for (Cave cave : caves)
        {
            if (cave.reaches(x, y, z))
            {
                double carve = cave.carve(x, y, z, wobble);
                if (carve > best)
                {
                    best = carve;
                    biome = cave.biome();
                }
            }
        }
        return biome;
    }

    /** A point in the game's coordinates, as the wiki writes them. */
    private record Spot(double x, double depth, double z)
    {}

    private static Spot at(double x, double depth, double z)
    {
        return new Spot(x, depth, z);
    }

    private void tube(Spot from, Spot to, double radius, CraterBiome biome)
    {
        caves.add(new Tube(from.x(), SEA - from.depth(), -from.z(), to.x(), SEA - to.depth(), -to.z(), radius, biome));
    }

    /** A tube whose upper end is a little above the seabed at its position, so it opens there. */
    private void shaft(CraterMap map, double x, double z, Spot to, double radius, CraterBiome biome)
    {
        double opening = SEA + map.floorAt(x, -z) + radius * 0.5;
        caves.add(new Tube(x, opening, -z, to.x(), SEA - to.depth(), -to.z(), radius, biome));
    }

    private void chamber(double x, double depth, double z, double rx, double ry, double rz, CraterBiome biome)
    {
        caves.add(new Chamber(x, SEA - depth, -z, rx, ry, rz, biome));
    }

    private interface Cave
    {
        boolean reaches(double x, double y, double z);

        double carve(double x, double y, double z, SimplexNoise wobble);

        CraterBiome biome();
    }

    private record Tube(double ax, double ay, double az, double bx, double by, double bz, double radius, CraterBiome biome, Box box) implements Cave
    {
        Tube(double ax, double ay, double az, double bx, double by, double bz, double radius, CraterBiome biome)
        {
            this(ax, ay, az, bx, by, bz, radius, biome, Box.around(ax, ay, az, bx, by, bz, radius * (1 + TUBE_WOBBLE) + 2));
        }

        @Override
        public boolean reaches(double x, double y, double z)
        {
            return box.contains(x, y, z);
        }

        @Override
        public double carve(double x, double y, double z, SimplexNoise wobble)
        {
            double dx = bx - ax;
            double dy = by - ay;
            double dz = bz - az;
            double length = dx * dx + dy * dy + dz * dz;
            double t = length == 0 ? 0 : Mth.clamp(((x - ax) * dx + (y - ay) * dy + (z - az) * dz) / length, 0, 1);
            double px = ax + dx * t - x;
            double py = ay + dy * t - y;
            double pz = az + dz * t - z;
            // Flattened vertically: a river cave is wider than it is tall, and a round tube reads as
            // a pipe.
            double distance = Math.sqrt(px * px + py * py * 2.0 + pz * pz);
            double wander = 1 + TUBE_WOBBLE * wobble.getValue(x / 48, y / 32, z / 48);
            return radius * wander - distance;
        }
    }

    private record Chamber(double cx, double cy, double cz, double rx, double ry, double rz, CraterBiome biome, Box box) implements Cave
    {
        Chamber(double cx, double cy, double cz, double rx, double ry, double rz, CraterBiome biome)
        {
            this(cx, cy, cz, rx, ry, rz, biome,
                new Box(cx - rx - CHAMBER_WOBBLE, cy - ry - CHAMBER_WOBBLE, cz - rz - CHAMBER_WOBBLE, cx + rx + CHAMBER_WOBBLE, cy + ry + CHAMBER_WOBBLE, cz + rz + CHAMBER_WOBBLE));
        }

        @Override
        public boolean reaches(double x, double y, double z)
        {
            return box.contains(x, y, z);
        }

        @Override
        public double carve(double x, double y, double z, SimplexNoise wobble)
        {
            double qx = (x - cx) / rx;
            double qy = (y - cy) / ry;
            double qz = (z - cz) / rz;
            double reach = Math.sqrt(qx * qx + qy * qy + qz * qz);
            return (1 - reach) * ry + CHAMBER_WOBBLE * wobble.getValue(x / 64, y / 40, z / 64);
        }
    }

    /** Where a cave can carve at all, so the rest of the map skips its arithmetic. */
    private record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)
    {
        static Box around(double ax, double ay, double az, double bx, double by, double bz, double pad)
        {
            return new Box(Math.min(ax, bx) - pad, Math.min(ay, by) - pad, Math.min(az, bz) - pad, Math.max(ax, bx) + pad, Math.max(ay, by) + pad, Math.max(az, bz) + pad);
        }

        boolean contains(double x, double y, double z)
        {
            return x >= minX && y >= minY && z >= minZ && x <= maxX && y <= maxY && z <= maxZ;
        }
    }
}
