package com.subnautica.world.crater;

import com.subnautica.Subnautica;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Every biome the Crater has, with the letter that marks it in {@code biomes.txt} and the shape of
 * ground it stands on.
 *
 * <p>
 * The first fifteen are the zones of the wiki's labelled map and are found by where you are; the
 * caves are found by where you are and how deep, from {@code caves.txt}; the two islands by standing
 * above the sea. The caves are the wiki's list of the game's cave biomes, and the Lost River is
 * split into the seven sub-biomes the game itself keeps apart - {@code lost_river} stays for the
 * passages between them. Ids
 * stay as they are once shipped, because a saved chunk stores its biomes by id: {@code lava_zone}
 * is the Inactive Lava Zone, named before the Lava Lakes under it were built.
 */
public enum CraterBiome
{
    SAFE_SHALLOWS("safe_shallows", 'S', Relief.SAND), KELP_FOREST("kelp_forest", 'K', Relief.SAND), GRASSY_PLATEAUS("grassy_plateaus", 'G', Relief.PLATEAU), MUSHROOM_FOREST("mushroom_forest", 'F',
        Relief.REEF), SPARSE_REEF("sparse_reef", 'P', Relief.CRAGS), GRAND_REEF("grand_reef", 'A', Relief.REEF), BLOOD_KELP_ZONE("blood_kelp_zone", 'B', Relief.REEF), DUNES("dunes", 'D',
            Relief.DUNES), MOUNTAINS("mountains", 'M', Relief.MOUNTAINS), UNDERWATER_ISLANDS("underwater_islands", 'U', Relief.REEF), BULB_ZONE("bulb_zone", 'Z', Relief.REEF), CRASH_ZONE("crash_zone",
                'C', Relief.SAND), CRAG_FIELD("crag_field", 'R', Relief.CRAGS), SEA_TREADERS_PATH("sea_treaders_path", 'T', Relief.PLATEAU), CRATER_EDGE("crater_edge", '.',
                    Relief.ABYSS), JELLYSHROOM_CAVE("jellyshroom_cave"), LOST_RIVER("lost_river"), INACTIVE_LAVA_ZONE("lava_zone"), LAVA_LAKES("lava_lakes"), FLOATING_ISLAND(
                        "floating_island"), MOUNTAIN_ISLAND("mountain_island"), BLOOD_KELP_CAVES("blood_kelp_caves"), BONE_FIELDS_CAVES("bone_fields_caves"), BULB_ZONE_CAVES(
                            "bulb_zone_caves"), DEEP_GRAND_REEF("deep_grand_reef"), DEEP_SPARSE_REEF("deep_sparse_reef"), DUNES_CAVES("dunes_caves"), GRAND_REEF_CAVES(
                                "grand_reef_caves"), GRASSY_PLATEAUS_CAVES("grassy_plateaus_caves"), KELP_FOREST_CAVES("kelp_forest_caves"), MOUNTAINS_CAVES(
                                    "mountains_caves"), MUSHROOM_FOREST_CAVES("mushroom_forest_caves"), SAFE_SHALLOWS_CAVES("safe_shallows_caves"), SEA_TREADERS_TUNNEL_CAVES(
                                        "sea_treaders_tunnel_caves"), UNDERWATER_ISLANDS_CAVES("underwater_islands_caves"), LOST_RIVER_BONE_FIELDS("lost_river_bone_fields"), LOST_RIVER_CORRIDOR(
                                            "lost_river_corridor"), LOST_RIVER_GHOST_CANYON("lost_river_ghost_canyon"), LOST_RIVER_GHOST_FOREST("lost_river_ghost_forest"), LOST_RIVER_JUNCTION(
                                                "lost_river_junction"), LOST_RIVER_TREE_COVE("lost_river_tree_cove"), LOST_RIVER_MOUNTAINS_CORRIDOR(
                                                    "lost_river_mountains_corridor"), INACTIVE_LAVA_ZONE_CORRIDOR("inactive_lava_zone_corridor"), LAVA_CASTLE("lava_castle");

    private final String id;
    private final ResourceKey<Biome> key;
    private final char letter;
    private final Relief relief;

    CraterBiome(String id, char letter, Relief relief)
    {
        this.id = id;
        this.key = ResourceKey.create(Registries.BIOME, Subnautica.id(id));
        this.letter = letter;
        this.relief = relief;
    }

    /** A biome found by depth or by what is overhead rather than on the map: a cave or an island. */
    CraterBiome(String id)
    {
        this(id, '\0', Relief.SAND);
    }

    public ResourceKey<Biome> key()
    {
        return key;
    }

    Relief relief()
    {
        return relief;
    }

    /** The biome {@code caves.txt} names by its id. */
    static CraterBiome ofId(String id)
    {
        for (CraterBiome biome : values())
        {
            if (biome.id.equals(id))
            {
                return biome;
            }
        }
        throw new IllegalArgumentException("caves.txt names a biome the Crater does not have: " + id);
    }

    /** The zone a letter of {@code biomes.txt} stands for, or the open ocean for anything else. */
    static CraterBiome ofLetter(char letter)
    {
        for (CraterBiome biome : values())
        {
            if (biome.letter == letter && letter != '\0')
            {
                return biome;
            }
        }
        return CRATER_EDGE;
    }

    /**
     * How the seabed is roughened below the traced map's resolution. The trace gives one height
     * every 32 metres, which is the shape of a biome and none of its texture: dunes need ridges,
     * a crag field needs spires, and every one of them needs to stop looking like a smoothed grid.
     */
    enum Relief
    {
        SAND, PLATEAU, REEF, DUNES, CRAGS, MOUNTAINS, ABYSS
    }
}
