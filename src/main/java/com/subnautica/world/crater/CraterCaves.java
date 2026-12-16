package com.subnautica.world.crater;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Crater's caves: every cave biome the game has, at the depths the wiki gives them and under
 * the places its coordinates put them.
 *
 * <p>
 * They are laid out rather than generated, as the rest of the map is, and the layout is data:
 * {@code caves.txt} beside this class, written by {@code scripts/make-crater-caves.py} in the
 * game's own coordinates so that every number can be held against the wiki's <em>Crater Map</em>.
 * The script also checks that each point the wiki lists inside a cave lands in that cave.
 *
 * <p>
 * A point is carved in three passes. The caves first, as the deepest a point lies inside any of
 * them; then the pillars, solid rock standing in a cave, which the Lava Castle is; then the inner
 * caves, carved again after the pillars so that a pillar can be hollow.
 */
final class CraterCaves
{
    private static final int SEA = 63;

    /** How far a tube's radius may wander either way, as a fraction of the radius. */
    private static final double TUBE_WOBBLE = 0.3;
    /**
     * How far a chamber's wall may stand off its ellipsoid, as a fraction of its height, and at
     * most in blocks. Scaled because a fixed fourteen blocks closed the small Safe Shallows caves
     * outright or broke them open through the seabed above.
     */
    private static final double CHAMBER_WOBBLE = 0.3;
    private static final double CHAMBER_WOBBLE_MAX = 14.0;

    /** The side of a cell of the index, in blocks: a point only asks the shapes that reach its cell. */
    private static final int CELL = 128;

    private final SimplexNoise wobble = new SimplexNoise(RandomSource.create(4546L));
    private final Map<Long, Layers> index = new HashMap<>();

    CraterCaves(CraterMap map)
    {
        for (String line : lines())
        {
            add(parse(map, line));
        }
    }

    /**
     * How far inside a cave a point lies, in blocks: positive inside, negative in the rock. The
     * caller turns it into density, so the walls are exactly where this crosses zero.
     */
    double carve(double x, double y, double z)
    {
        Layers layers = index.get(key(x, z));
        if (layers == null)
        {
            return Double.NEGATIVE_INFINITY;
        }
        double best = deepest(layers.caves(), x, y, z).carve();
        for (Shape pillar : layers.pillars())
        {
            if (pillar.reaches(x, y, z))
            {
                best = Math.min(best, -pillar.carve(x, y, z, wobble));
            }
        }
        return Math.max(best, deepest(layers.inner(), x, y, z).carve());
    }

    /** The cave a point is in or right beside, or null if it is nowhere near one. */
    CraterBiome biomeAt(double x, double y, double z, double margin)
    {
        Layers layers = index.get(key(x, z));
        if (layers == null)
        {
            return null;
        }
        Deepest inner = deepest(layers.inner(), x, y, z);
        if (inner.carve() > -margin)
        {
            return inner.biome();
        }
        // A pillar's rock belongs to the cave it stands in, as the Lava Castle's outside is the
        // Inactive Lava Zone. Answering null there handed the water against its wall, which shares
        // a four-block biome cell with the rock, to the open sea's biome 1 100 blocks up, and
        // spawned Safe Shallows fish beside the castle.
        Deepest cave = deepest(layers.caves(), x, y, z);
        return cave.carve() > -margin ? cave.biome() : null;
    }

    private Deepest deepest(List<Shape> shapes, double x, double y, double z)
    {
        double best = Double.NEGATIVE_INFINITY;
        CraterBiome biome = null;
        for (Shape shape : shapes)
        {
            if (shape.reaches(x, y, z))
            {
                double carve = shape.carve(x, y, z, wobble);
                if (carve > best)
                {
                    best = carve;
                    biome = shape.biome();
                }
            }
        }
        return new Deepest(best, biome);
    }

    private void add(Entry entry)
    {
        Box box = entry.shape().box();
        for (int i = Mth.floor(box.minX() / CELL); i <= Mth.floor(box.maxX() / CELL); i++)
        {
            for (int j = Mth.floor(box.minZ() / CELL); j <= Mth.floor(box.maxZ() / CELL); j++)
            {
                Layers layers = index.computeIfAbsent(cellKey(i, j), k -> new Layers(new ArrayList<>(), new ArrayList<>(), new ArrayList<>()));
                switch (entry.layer())
                {
                    case CAVE -> layers.caves().add(entry.shape());
                    case PILLAR -> layers.pillars().add(entry.shape());
                    case INNER -> layers.inner().add(entry.shape());
                }
            }
        }
    }

    private static long key(double x, double z)
    {
        return cellKey(Mth.floor(x / CELL), Mth.floor(z / CELL));
    }

    private static long cellKey(int i, int j)
    {
        return ((long) i << 32) ^ (j & 0xFFFFFFFFL);
    }

    /** One line of {@code caves.txt}, turned from the game's coordinates into ours: y = 63 - depth, z = -z. */
    private static Entry parse(CraterMap map, String line)
    {
        String[] f = line.trim().split("\\s+");
        String kind = f[0].toLowerCase(Locale.ROOT);
        boolean inner = kind.endsWith("!");
        Layer layer = inner ? Layer.INNER : Layer.CAVE;
        CraterBiome biome = "-".equals(f[1]) ? null : CraterBiome.ofId(f[1]);
        return switch (kind.replace("!", ""))
        {
            case "chamber" -> new Entry(layer, new Chamber(n(f, 2), SEA - n(f, 3), -n(f, 4), n(f, 5), n(f, 6), n(f, 7), biome));
            case "tube" -> new Entry(layer, new Tube(n(f, 2), SEA - n(f, 3), -n(f, 4), n(f, 5), SEA - n(f, 6), -n(f, 7), n(f, 8), biome));
            case "shaft" -> {
                // The upper end a little above the seabed at its position, so it opens there.
                double x = n(f, 2);
                double z = -n(f, 3);
                double radius = n(f, 7);
                double opening = SEA + map.floorAt(x, z) + radius * 0.5;
                yield new Entry(layer, new Tube(x, opening, z, n(f, 4), SEA - n(f, 5), -n(f, 6), radius, biome));
            }
            case "pillar" -> new Entry(Layer.PILLAR, new Pillar(n(f, 2), SEA - n(f, 3), -n(f, 4), SEA - n(f, 5), n(f, 6)));
            default -> throw new IllegalArgumentException("caves.txt has a shape the Crater does not know: " + line);
        };
    }

    private static double n(String[] fields, int index)
    {
        return Double.parseDouble(fields[index]);
    }

    /** Beside this class in the jar: a relative name resolves against its package already. */
    private static List<String> lines()
    {
        try (InputStream stream = CraterCaves.class.getResourceAsStream("caves.txt"))
        {
            if (stream == null)
            {
                throw new IllegalStateException("The Crater's caves are missing; run scripts/make-crater-caves.py");
            }
            List<String> rows = new ArrayList<>();
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            for (String line = reader.readLine(); line != null; line = reader.readLine())
            {
                if (!line.isBlank() && !line.startsWith("#"))
                {
                    rows.add(line);
                }
            }
            return rows;
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private enum Layer
    {
        CAVE, PILLAR, INNER
    }

    private record Entry(Layer layer, Shape shape)
    {}

    private record Layers(List<Shape> caves, List<Shape> pillars, List<Shape> inner)
    {}

    private record Deepest(double carve, CraterBiome biome)
    {}

    private interface Shape
    {
        Box box();

        default boolean reaches(double x, double y, double z)
        {
            return box().contains(x, y, z);
        }

        double carve(double x, double y, double z, SimplexNoise wobble);

        CraterBiome biome();
    }

    private record Tube(double ax, double ay, double az, double bx, double by, double bz, double radius, CraterBiome biome, Box box) implements Shape
    {
        Tube(double ax, double ay, double az, double bx, double by, double bz, double radius, CraterBiome biome)
        {
            this(ax, ay, az, bx, by, bz, radius, biome, Box.around(ax, ay, az, bx, by, bz, radius * (1 + TUBE_WOBBLE) + 2));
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

    private record Chamber(double cx, double cy, double cz, double rx, double ry, double rz, CraterBiome biome, double amplitude, Box box) implements Shape
    {
        Chamber(double cx, double cy, double cz, double rx, double ry, double rz, CraterBiome biome)
        {
            this(cx, cy, cz, rx, ry, rz, biome, Math.min(CHAMBER_WOBBLE_MAX, CHAMBER_WOBBLE * ry), Math.min(CHAMBER_WOBBLE_MAX, CHAMBER_WOBBLE * ry));
        }

        private Chamber(double cx, double cy, double cz, double rx, double ry, double rz, CraterBiome biome, double amplitude, double pad)
        {
            this(cx, cy, cz, rx, ry, rz, biome, amplitude, new Box(cx - rx - pad, cy - ry - pad, cz - rz - pad, cx + rx + pad, cy + ry + pad, cz + rz + pad));
        }

        @Override
        public double carve(double x, double y, double z, SimplexNoise wobble)
        {
            double qx = (x - cx) / rx;
            double qy = (y - cy) / ry;
            double qz = (z - cz) / rz;
            double reach = Math.sqrt(qx * qx + qy * qy + qz * qz);
            return (1 - reach) * ry + amplitude * wobble.getValue(x / 64, y / 40, z / 64);
        }
    }

    /** A cone of rock standing from {@code base} up to {@code top}; positive inside, like a cave. */
    private record Pillar(double cx, double top, double cz, double base, double radius, Box box) implements Shape
    {
        Pillar(double cx, double top, double cz, double base, double radius)
        {
            this(cx, top, cz, base, radius, new Box(cx - radius - 8, base, cz - radius - 8, cx + radius + 8, top, cz + radius + 8));
        }

        @Override
        public double carve(double x, double y, double z, SimplexNoise wobble)
        {
            double width = radius * (top - y) / (top - base);
            double ragged = 6 * wobble.getValue(x / 20, y / 16, z / 20);
            return width + ragged - Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
        }

        @Override
        public CraterBiome biome()
        {
            return null;
        }
    }

    /** Where a shape can carve at all, so the rest of the map skips its arithmetic. */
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
