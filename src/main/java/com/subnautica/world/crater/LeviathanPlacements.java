package com.subnautica.world.crater;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the game puts each leviathan.
 *
 * <p>
 * The game does not spawn its leviathans: it places them, one by one, and one that is killed stays
 * dead. {@code scripts/make-crater-map.py} reads those placements out of an installed copy into
 * {@code leviathans.txt} beside this class, in the game's coordinates, and this turns them into
 * ours: the same x, the height {@code 63 - depth}, and z negated.
 *
 * <p>
 * The map repeats every {@value CraterMap#SPAN} blocks, and so do the leviathans: each copy of the
 * Crater has its own Reapers, as it has its own Dunes.
 */
public final class LeviathanPlacements
{
    private static final int SEA_LEVEL = 63;
    private static final List<Placement> ALL = read();

    private LeviathanPlacements()
    {}

    /** Every placement, in one copy of the map: positions from -2048 to 2047. */
    public static List<Placement> all()
    {
        return ALL;
    }

    /** Which copy of the map a block coordinate is in, counted from the one round the origin. */
    public static int copyOf(int coordinate)
    {
        return Math.floorDiv(coordinate + CraterMap.SPAN / 2, CraterMap.SPAN);
    }

    private static List<Placement> read()
    {
        List<Placement> placements = new ArrayList<>();
        for (String line : CraterMap.lines("leviathans.txt"))
        {
            if (line.startsWith("#"))
            {
                continue;
            }
            String[] fields = line.split(" ");
            placements.add(new Placement(placements.size(), fields[0], Integer.parseInt(fields[1]), SEA_LEVEL - Integer.parseInt(fields[2]), -Integer.parseInt(fields[3])));
        }
        return List.copyOf(placements);
    }

    /**
     * One leviathan's place.
     *
     * @param index
     *            its line in the file, which with the copy of the map names this one animal
     * @param species
     *            the game's kind: a registry id of ours, or one with {@code _juvenile} or
     *            {@code _baby} after it for the young of a species
     */
    public record Placement(int index, String species, int x, int y, int z)
    {
        /** Where this placement falls in a copy of the map. */
        public BlockPos in(int copyX, int copyZ)
        {
            return new BlockPos(this.x + copyX * CraterMap.SPAN, this.y, this.z + copyZ * CraterMap.SPAN);
        }

        /** A number for this placement in this copy, the same every time. */
        public long key(int copyX, int copyZ)
        {
            return ((long) this.index << 40) | ((copyX & 0xFFFFFL) << 20) | (copyZ & 0xFFFFFL);
        }
    }
}
