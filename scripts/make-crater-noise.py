"""Writes the ocean's noise settings, dimension type and dimension.

The terrain itself is no longer written here. It used to be: a density gradient with noise on
it, calibrated against a seafloor survey, and a ladder of four biomes chosen by depth. The ocean is
now the game's own Crater, traced off the wiki's maps (scripts/make-crater-map.py), and its shape
is the density function subnautica:crater, which reads that map. What stays here is everything
around it that has to agree in three files: how tall the world is, where the sea is, what each
biome's ground is made of, and which generator and biome source the dimension uses.
"""

from __future__ import annotations

import json
import pathlib

DATA = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data/subnautica"
PATH = DATA / "worldgen/noise_settings/crater.json"
DIMENSION_TYPE = DATA / "dimension_type/crater.json"
# The same grounds for CaveGround, which lays them in flooded caves: the surface rules cannot.
CAVE_GROUND = DATA.parent.parent / "com/subnautica/world/crater/ground.txt"
DIMENSION = DATA / "dimension/crater.json"

# The sea sits at 63, where the Overworld's does and where shader packs expect one. It sat at
# 1024 once, to keep vanilla's lava rule below y = -54 out of the water; OceanChunkGenerator
# replaces that rule instead, so the deep stays water at any height. CraterTerrain.SEA_LEVEL says
# the same number and has to.
SEA_LEVEL = 63

# How deep the deepest place is. The Lava Lakes reach 1 470 metres in the game and the cave that
# holds them a little more; the world's floor has to be under that with room to spare. Before the
# Crater the ocean was 1 024 deep, chosen as the cheaper of two measured geometries with the note
# that the depth was worth buying once the Lost River and the lava zones needed it. They do now.
DEPTH = 1520

# Solid ground under the deepest cave, so the bottom of the map is rock rather than a surprise.
BEDROCK_BELOW = 48

# Above the sea: the Mountain Island rises 155 metres and the Floating Island 85.
HEADROOM = 208

WORLD_BOTTOM_LIMIT = -2032
WORLD_CEILING = 2032


def section_floor(y: int) -> int:
    return y // 16 * 16


def section_ceil(y: int) -> int:
    return -(-y // 16) * 16


WORLD_FLOOR = section_floor(SEA_LEVEL - DEPTH - BEDROCK_BELOW)
WORLD_HEIGHT = section_ceil(SEA_LEVEL + HEADROOM - WORLD_FLOOR)

# What each biome's ground is made of: the block on top and the few under it. Vanilla blocks that
# read as the game's ground under water; where the game's ground is its own material - the Blood
# Kelp's dark silt, the Lost River's bone-white rock - the nearest vanilla block stands in until
# there is a block of ours. The Safe Shallows, Kelp Forest and Grassy Plateaus have theirs, from se.
GROUND = {
    "safe_shallows": ("subnautica:safe_shallows_sand", "minecraft:sandstone"),
    "kelp_forest": ("subnautica:kelp_moss", "minecraft:sand"),
    "dense_kelp_forest": ("subnautica:kelp_moss", "minecraft:sand"),
    "grassy_plateaus": ("subnautica:grassy_plateaus_sand", "subnautica:grassy_plateaus_rock"),
    "mushroom_forest": ("minecraft:clay", "minecraft:clay"),
    "jellyshroom_cave": ("minecraft:mycelium", "minecraft:dirt"),
    "sparse_reef": ("minecraft:gravel", "minecraft:andesite"),
    "grand_reef": ("minecraft:sand", "minecraft:sandstone"),
    "blood_kelp_zone": ("minecraft:mud", "minecraft:packed_mud"),
    "blood_kelp_trench": ("minecraft:mud", "minecraft:packed_mud"),
    "dunes": ("minecraft:sand", "minecraft:sandstone"),
    "mountains": ("minecraft:gravel", "minecraft:andesite"),
    "underwater_islands": ("minecraft:gravel", "minecraft:tuff"),
    "bulb_zone": ("minecraft:clay", "minecraft:clay"),
    "crash_zone": ("subnautica:safe_shallows_sand", "minecraft:sandstone"),
    "crash_zone_mesas": ("subnautica:safe_shallows_sand", "minecraft:sandstone"),
    "crash_zone_trench": ("minecraft:sand", "minecraft:sandstone"),
    "crash_zone_spit": ("subnautica:safe_shallows_sand", "minecraft:sandstone"),
    "crag_field": ("minecraft:red_sand", "minecraft:red_sandstone"),
    "sea_treaders_path": ("subnautica:grassy_plateaus_sand", "minecraft:sandstone"),
    "crater_edge": ("minecraft:gravel", "minecraft:stone"),
    "lava_zone": ("subnautica:volcanic_rock", "subnautica:volcanic_rock"),
    "lava_lakes": ("subnautica:volcanic_rock", "subnautica:volcanic_rock"),
    "inactive_lava_zone_corridor": ("subnautica:volcanic_rock", "subnautica:volcanic_rock"),
    "lava_castle": ("subnautica:volcanic_rock", "subnautica:volcanic_rock"),
    "blood_kelp_caves": ("minecraft:mud", "minecraft:packed_mud"),
    "bulb_zone_caves": ("minecraft:clay", "minecraft:clay"),
    "deep_grand_reef": ("minecraft:gravel", "minecraft:tuff"),
    "deep_sparse_reef": ("minecraft:gravel", "minecraft:andesite"),
    "dunes_caves": ("minecraft:sand", "minecraft:sandstone"),
    "grand_reef_caves": ("minecraft:sand", "minecraft:sandstone"),
    "grassy_plateaus_caves": ("subnautica:grassy_plateaus_rock", "subnautica:grassy_plateaus_rock"),
    "kelp_forest_caves": ("minecraft:sand", "minecraft:sandstone"),
    "mountains_caves": ("minecraft:gravel", "minecraft:andesite"),
    "mushroom_forest_caves": ("minecraft:clay", "minecraft:clay"),
    "safe_shallows_caves": ("subnautica:safe_shallows_sand", "minecraft:sandstone"),
    "sea_treaders_tunnel_caves": ("minecraft:sand", "minecraft:sandstone"),
    "underwater_islands_caves": ("minecraft:gravel", "minecraft:tuff"),
    # The Lost River's bone-white rock, every sub-biome of it.
    **{biome: ("minecraft:calcite", "minecraft:tuff") for biome in (
        "lost_river", "bone_fields_caves", "lost_river_bone_fields", "lost_river_corridor", "lost_river_ghost_canyon",
        "lost_river_ghost_forest", "lost_river_junction", "lost_river_tree_cove", "lost_river_mountains_corridor")},
}

# The islands are grass where they are dry and sand where the sea reaches.
ISLANDS = ("floating_island", "mountain_island")


def block(name: str) -> dict:
    return {"type": "minecraft:block", "result_state": {"Name": name}}


def depth_below_surface(offset: int) -> dict:
    return {"type": "minecraft:stone_depth", "offset": offset, "surface_type": "floor", "add_surface_depth": False, "secondary_depth_range": 0}


def biome_is(*ids: str) -> dict:
    return {"type": "minecraft:biome", "biome_is": [f"subnautica:{i}" for i in ids]}


def surface_rule() -> dict:
    rules = [
        # Bedrock fades in over the bottom five layers, as in the Overworld.
        {"type": "minecraft:condition",
         "if_true": {"type": "minecraft:vertical_gradient", "random_name": "subnautica:bedrock_floor",
                     "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}},
         "then_run": block("minecraft:bedrock")},
        {"type": "minecraft:condition", "if_true": biome_is(*ISLANDS),
         "then_run": {"type": "minecraft:sequence", "sequence": [
             {"type": "minecraft:condition", "if_true": depth_below_surface(0),
              "then_run": {"type": "minecraft:sequence", "sequence": [
                  {"type": "minecraft:condition", "if_true": {"type": "minecraft:water", "offset": -1, "surface_depth_multiplier": 0, "add_stone_depth": False},
                   "then_run": block("minecraft:grass_block")},
                  block("minecraft:sand")]}},
             {"type": "minecraft:condition", "if_true": depth_below_surface(3), "then_run": block("minecraft:dirt")}]}},
    ]
    for biome, (top, under) in GROUND.items():
        rules.append({"type": "minecraft:condition", "if_true": biome_is(biome),
                      "then_run": {"type": "minecraft:sequence", "sequence": [
                          {"type": "minecraft:condition", "if_true": depth_below_surface(0), "then_run": block(top)},
                          {"type": "minecraft:condition", "if_true": depth_below_surface(3), "then_run": block(under)}]}})
    return {"type": "minecraft:sequence", "sequence": rules}


def main() -> None:
    if WORLD_FLOOR < WORLD_BOTTOM_LIMIT or WORLD_FLOOR + WORLD_HEIGHT > WORLD_CEILING:
        raise SystemExit(f"a {DEPTH}-block ocean does not fit between {WORLD_BOTTOM_LIMIT} and {WORLD_CEILING}")

    bare = {path.stem for path in (DATA / "worldgen/biome").glob("*.json")} - set(GROUND) - set(ISLANDS)
    if bare:
        raise SystemExit(f"biomes with no ground of their own, which would be bare stone: {sorted(bare)}")

    settings = json.loads(PATH.read_text(encoding="utf-8"))
    # Inline, by type: a bare "subnautica:crater" would name a density_function data file, and
    # there is none - the function is code, registered as a type.
    terrain = {"type": "minecraft:interpolated", "argument": {"type": "subnautica:crater"}}
    settings["sea_level"] = SEA_LEVEL
    settings["noise"]["min_y"] = WORLD_FLOOR
    settings["noise"]["height"] = WORLD_HEIGHT
    router = settings["noise_router"]
    router["final_density"] = terrain
    router["initial_density_without_jaggedness"] = terrain
    # Nothing reads the climate any more: the biome source asks the map.
    router["depth"] = 0
    settings["surface_rule"] = surface_rule()
    PATH.write_text(json.dumps(settings, indent=2) + "\n", encoding="utf-8")

    CAVE_GROUND.write_text("".join(f"subnautica:{biome} {top} {under}\n" for biome, (top, under) in sorted(GROUND.items())), encoding="utf-8", newline="\n")

    dimension_type = json.loads(DIMENSION_TYPE.read_text(encoding="utf-8"))
    dimension_type["min_y"] = WORLD_FLOOR
    dimension_type["height"] = WORLD_HEIGHT
    dimension_type["logical_height"] = WORLD_HEIGHT
    DIMENSION_TYPE.write_text(json.dumps(dimension_type, indent=2) + "\n", encoding="utf-8")

    # The generator keeps its type id, subnautica:ocean: it is the noise generator that keeps deep
    # water water, which Sector Zero will want too, and a registry id is never renamed.
    dimension = {"type": "subnautica:crater",
                 "generator": {"type": "subnautica:ocean", "settings": "subnautica:crater", "biome_source": {"type": "subnautica:crater"}}}
    DIMENSION.write_text(json.dumps(dimension, indent=2) + "\n", encoding="utf-8")

    print(f"sea level {SEA_LEVEL}, floor {WORLD_FLOOR}, height {WORLD_HEIGHT}, top {WORLD_FLOOR + WORLD_HEIGHT - 1}, {SEA_LEVEL - WORLD_FLOOR} blocks under the sea")


if __name__ == "__main__":
    main()
