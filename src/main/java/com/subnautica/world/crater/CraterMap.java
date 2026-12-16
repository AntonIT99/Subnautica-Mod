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
 * The Crater as the wiki maps it: which biome is where, and how deep the seabed is.
 *
 * <p>
 * Read once from {@code biomes.txt}, {@code top.txt} and {@code floor.txt} beside this class, which
 * {@code scripts/make-crater-map.py} builds from two maps traced off the Subnautica wiki and checks
 * against the coordinates the wiki lists. One block is one metre and the game's origin is ours, so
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
    private static final int BIOME_CELL = 16;
    private static final int DEPTH_CELL = 32;

    private static final CraterMap INSTANCE = new CraterMap();

    private final CraterBiome[][] biomes;
    private final int biomeCells;
    private final float[][] top;
    private final float[][] floor;
    private final int depthCells;

    private CraterMap()
    {
        List<String> rows = lines("biomes.txt");
        biomeCells = rows.size();
        biomes = new CraterBiome[biomeCells][biomeCells];
        for (int j = 0; j < biomeCells; j++)
        {
            for (int i = 0; i < biomeCells; i++)
            {
                biomes[j][i] = CraterBiome.ofLetter(rows.get(j).charAt(i));
            }
        }
        top = numbers("top.txt");
        floor = numbers("floor.txt");
        depthCells = top.length;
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

    /** The zone at a block position, as the wiki draws it. */
    public CraterBiome zoneAt(double x, double z)
    {
        int i = Mth.clamp((int) Math.floor((wrap(x) + HALF) / BIOME_CELL), 0, biomeCells - 1);
        int j = Mth.clamp((int) Math.floor((wrap(z) + HALF) / BIOME_CELL), 0, biomeCells - 1);
        return biomes[j][i];
    }

    /** The highest ground at a position, in metres from the sea: up for islands, down for the seabed. */
    public double topAt(double x, double z)
    {
        return bilinear(top, x, z);
    }

    /** The seabed, which is the top except where something floats over open water. */
    public double floorAt(double x, double z)
    {
        return bilinear(floor, x, z);
    }

    /**
     * Interpolated between the centres of the four nearest cells. Minecraft z already points the
     * way the rows run - row 0 is the game's north, which is Minecraft's negative z - so it needs
     * no mirroring here.
     */
    private double bilinear(float[][] grid, double x, double z)
    {
        double fx = (wrap(x) + HALF) / DEPTH_CELL - 0.5;
        double fz = (wrap(z) + HALF) / DEPTH_CELL - 0.5;
        int i0 = Mth.floor(fx);
        int j0 = Mth.floor(fz);
        double tx = fx - i0;
        double tz = fz - j0;
        double north = Mth.lerp(tx, cell(grid, j0, i0), cell(grid, j0, i0 + 1));
        double south = Mth.lerp(tx, cell(grid, j0 + 1, i0), cell(grid, j0 + 1, i0 + 1));
        return Mth.lerp(tz, north, south);
    }

    /** Past either edge the neighbouring copy begins, so the grid wraps as the world does. */
    private float cell(float[][] grid, int j, int i)
    {
        return grid[Math.floorMod(j, depthCells)][Math.floorMod(i, depthCells)];
    }

    /** Beside this class in the jar: a relative name resolves against its package already. */
    private static List<String> lines(String name)
    {
        try (InputStream stream = CraterMap.class.getResourceAsStream(name))
        {
            if (stream == null)
            {
                throw new IllegalStateException("The Crater's map is missing " + name + "; run scripts/make-crater-map.py");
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
