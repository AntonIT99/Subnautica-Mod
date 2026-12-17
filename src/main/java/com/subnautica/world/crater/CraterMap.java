package com.subnautica.world.crater;

import net.minecraft.util.Mth;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The Crater as the game has it: which biome is where, how deep the seabed is and what floats over it.
 *
 * <p>
 * Read once from the grids beside this class, which {@code scripts/make-crater-map.py} takes out of
 * an installed copy of Subnautica and checks against the coordinates the wiki lists. One block is one metre and the game's origin is ours, so
 * a coordinate read off the wiki is a coordinate to teleport to - with z negated, because the game
 * counts z northwards and Minecraft southwards.
 *
 * <p>
 * The map repeats every {@value #SPAN} blocks in both directions. The game has one Crater in an
 * endless ocean; a gateway can be lit anywhere in the Overworld and carries its position across,
 * so one Crater would leave most gateways opening onto empty ocean a day's swim from anything.
 * The copies are separated by the open ocean that rings each of them, which is what the game puts
 * past the edge.
 */
public final class CraterMap
{
    /** Width of one copy of the map, in blocks. */
    public static final int SPAN = 4096;
    private static final int HALF = SPAN / 2;

    private static final CraterMap INSTANCE = new CraterMap();

    /** A zone per cell of 4 m, the size Minecraft stores biomes in, so a border here is a border there. */
    private final CraterBiome[][] biomes;
    private final float[][] floor;
    private final float[][] islandTop;
    private final float[][] islandThickness;
    /** On the biomes' grid, null in the nineteen columns of twenty that one height describes. */
    private final Overhang[][] overhangs;

    private CraterMap()
    {
        biomes = zones();
        floor = numbers("floor.txt");
        islandTop = numbers("island-top.txt");
        islandThickness = numbers("island-thickness.txt");
        overhangs = overhangs(biomes.length);
    }

    public static CraterMap get()
    {
        return INSTANCE;
    }

    /** A Minecraft coordinate brought into the copy of the map that holds it, from -2048 to 2047. */
    static int wrap(int coordinate)
    {
        return Math.floorMod(coordinate + HALF, SPAN) - HALF;
    }

    static double wrap(double coordinate)
    {
        return coordinate - SPAN * Math.floor((coordinate + HALF) / SPAN);
    }

    /** The zone at a block position. */
    public CraterBiome zoneAt(double x, double z)
    {
        double cell = (double) SPAN / biomes.length;
        return biomes[Mth.floor((wrap(z) + HALF) / cell)][Mth.floor((wrap(x) + HALF) / cell)];
    }

    /** The seabed, in metres from the sea: up for the Mountain Island, down for everything else. */
    public double floorAt(double x, double z)
    {
        return bilinear(floor, x, z);
    }

    /** The top of what floats over the seabed. Means something only where {@link #islandThicknessAt} is positive. */
    public double islandTopAt(double x, double z)
    {
        return bilinear(islandTop, x, z);
    }

    /** How thick the ground floating at a position is, thinning to 0 at its edge and past it. */
    public double islandThicknessAt(double x, double z)
    {
        return bilinear(islandThickness, x, z);
    }

    /** The arch, ledge or grotto a position is in or beside, or null. */
    Overhang overhangAt(double x, double z)
    {
        double cell = (double) SPAN / overhangs.length;
        return overhangs[Mth.floor((wrap(z) + HALF) / cell)][Mth.floor((wrap(x) + HALF) / cell)];
    }

    /**
     * Interpolated between the centres of the four nearest cells. Minecraft z already points the
     * way the rows run - row 0 is the game's north, which is Minecraft's negative z - so it needs
     * no mirroring here.
     */
    private static double bilinear(float[][] grid, double x, double z)
    {
        double cell = (double) SPAN / grid.length;
        double fx = (wrap(x) + HALF) / cell - 0.5;
        double fz = (wrap(z) + HALF) / cell - 0.5;
        int i0 = Mth.floor(fx);
        int j0 = Mth.floor(fz);
        double tx = fx - i0;
        double tz = fz - j0;
        double north = Mth.lerp(tx, cell(grid, j0, i0), cell(grid, j0, i0 + 1));
        double south = Mth.lerp(tx, cell(grid, j0 + 1, i0), cell(grid, j0 + 1, i0 + 1));
        return Mth.lerp(tz, north, south);
    }

    /** Past either edge the neighbouring copy begins, so the grid wraps as the world does. */
    private static float cell(float[][] grid, int j, int i)
    {
        return grid[Math.floorMod(j, grid.length)][Math.floorMod(i, grid.length)];
    }

    /** Beside this class in the jar: a relative name resolves against its package already. */
    static List<String> lines(String name)
    {
        try (InputStream stream = CraterMap.class.getResourceAsStream(name))
        {
            if (stream == null)
            {
                throw new IllegalStateException("The Crater's map is missing " + name + "; run the scripts/make-crater-*.py that writes it");
            }
            List<String> rows = new ArrayList<>();
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            for (String line = reader.readLine(); line != null; line = reader.readLine())
            {
                if (!line.isEmpty())
                {
                    rows.add(line);
                }
            }
            return rows;
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    private static CraterBiome[][] zones()
    {
        List<String> rows = lines("biomes.txt");
        // Looked up once a letter: the map has a million cells.
        CraterBiome[] letters = new CraterBiome[128];
        for (char letter = 0; letter < letters.length; letter++)
        {
            letters[letter] = CraterBiome.ofLetter(letter);
        }
        CraterBiome[][] grid = new CraterBiome[rows.size()][rows.size()];
        for (int j = 0; j < grid.length; j++)
        {
            String row = rows.get(j);
            for (int i = 0; i < grid.length; i++)
            {
                grid[j][i] = letters[row.charAt(i)];
            }
        }
        return grid;
    }

    /** One column a line: its cell east and south, how far it counts, then the ends of its rock from the top. */
    private static Overhang[][] overhangs(int cells)
    {
        Overhang[][] grid = new Overhang[cells][cells];
        for (String line : lines("overhangs.txt"))
        {
            String[] f = line.split(" ");
            int[] ends = new int[f.length - 3];
            for (int n = 0; n < ends.length; n++)
            {
                ends[n] = Integer.parseInt(f[n + 3]);
            }
            grid[Integer.parseInt(f[1])][Integer.parseInt(f[0])] = new Overhang(Double.parseDouble(f[2]), ends);
        }
        return grid;
    }

    private static float[][] numbers(String name)
    {
        List<String> rows = lines(name);
        float[][] grid = new float[rows.size()][];
        for (int j = 0; j < rows.size(); j++)
        {
            String[] values = rows.get(j).trim().split(" ");
            grid[j] = new float[values.length];
            for (int i = 0; i < values.length; i++)
            {
                grid[j][i] = Float.parseFloat(values[i]);
            }
        }
        return grid;
    }
}
