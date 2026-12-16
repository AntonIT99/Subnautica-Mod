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
 * The first fourteen are the zones of the wiki's labelled map and are found by where you are; the
 * caves are found by where you are and how deep; the two islands by standing above the sea. Ids
 * stay as they are once shipped, because a saved chunk stores its biomes by id: {@code lava_zone}
 * is the Inactive Lava Zone, named before the Lava Lakes under it were built.
 */
public enum CraterBiome
{
    SAFE_SHALLOWS("safe_shallows", 'S', Relief.SAND), KELP_FOREST("kelp_forest", 'K', Relief.SAND), GRASSY_PLATEAUS("grassy_plateaus", 'G', Relief.PLATEAU), MUSHROOM_FOREST("mushroom_forest", 'F',
        Relief.REEF), SPARSE_REEF("sparse_reef", 'P', Relief.CRAGS), GRAND_REEF("grand_reef", 'A', Relief.REEF), BLOOD_KELP_ZONE("blood_kelp_zone", 'B', Relief.REEF), DUNES("dunes", 'D',
            Relief.DUNES), MOUNTAINS("mountains", 'M', Relief.MOUNTAINS), UNDERWATER_ISLANDS("underwater_islands", 'U', Relief.REEF), BULB_ZONE("bulb_zone", 'Z', Relief.REEF), CRASH_ZONE("crash_zone",
                'C', Relief.SAND), CRAG_FIELD("crag_field", 'R', Relief.CRAGS), SEA_TREADERS_PATH("sea_treaders_path", 'T', Relief.PLATEAU), CRATER_EDGE("crater_edge", '.',
                    Relief.ABYSS), JELLYSHROOM_CAVE("jellyshroom_cave", '\0', Relief.SAND), LOST_RIVER("lost_river", '\0', Relief.SAND), INACTIVE_LAVA_ZONE("lava_zone", '\0',
                        Relief.SAND), LAVA_LAKES("lava_lakes", '\0', Relief.SAND), FLOATING_ISLAND("floating_island", '\0', Relief.SAND), MOUNTAIN_ISLAND("mountain_island", '\0', Relief.SAND);

    private final ResourceKey<Biome> key;
    private final char letter;
    private final Relief relief;

    CraterBiome(String id, char letter, Relief relief)
    {
        this.key = ResourceKey.create(Registries.BIOME, Subnautica.id(id));
        this.letter = letter;
        this.relief = relief;
    }

    public ResourceKey<Biome> key()
    {
        return key;
    }

    Relief relief()
    {
        return relief;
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
