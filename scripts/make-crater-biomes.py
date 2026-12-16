"""Writes the Crater's biomes: what lives in each, what grows there, and what its water looks like.

    python scripts/make-crater-biomes.py

One row per biome below, written out as data/subnautica/worldgen/biome/<id>.json together with
the placed features its flora and outcrops need and its name in the language file. The lists
are the wiki's: each biome article's fauna tab and each plant's infobox, cut down to the species
and plants the mod has. A plant or creature that is canon in a biome and missing from its row is
missing from the mod, and docs/roadmap.md says so under P7 and P8.

Placement comes in three kinds. Open-water biomes plant on the seabed the heightmap finds. The
caves - the Jellyshroom Cave, the Lost River and the two lava zones - lie under hundreds of metres
of rock, where the heightmap never looks, so their features scan down from a random height inside
the cave's depth range to the first floor. The islands plant on dry ground.
"""

from __future__ import annotations

import json
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
DATA = ROOT / "src/main/resources/data/subnautica"
LANG = ROOT / "src/main/resources/assets/subnautica/lang/en_us.json"
SEA = 63

# How many patches a chunk tries per tier. A patch is itself up to sixteen plants around a point.
TIERS = {"dense": 6, "common": 3, "uncommon": 1, "rare": -3}

SPAWN_CATEGORY = {
    "lava_larva": "water_creature",
    **{fish: "water_ambient" for fish in ("peeper", "bladderfish", "hoverfish", "rockgrub", "cuddlefish", "boomerang", "holefish", "reginald", "eyeye")},
}

# Group sizes, from the creature's own phase notes; weight is per biome.
GROUPS = {
    "peeper": (2, 5), "bladderfish": (1, 4), "boomerang": (3, 6), "holefish": (1, 2), "hoverfish": (1, 3), "reginald": (2, 4),
    "eyeye": (1, 3), "rockgrub": (1, 3), "crashfish": (1, 2), "bleeder": (1, 3), "stalker": (1, 2), "mesmer": (1, 2),
    "ampeel": (1, 1), "crabsnake": (1, 1), "sandshark": (1, 2), "biter": (2, 3), "blighter": (1, 1), "blood_crawler": (2, 3),
    "cave_crawler": (1, 2), "boneshark": (1, 1), "crabsquid": (1, 1), "lava_larva": (2, 4), "lava_lizard": (1, 1),
}

# Depth ranges of the caves, for their features' scan: the infobox figures.
CAVES = {"jellyshroom_cave": (135, 305), "lost_river": (525, 1065), "lava_zone": (960, 1390), "lava_lakes": (1280, 1470)}
ISLANDS = {"floating_island", "mountain_island"}

# id: (name, water colour, water fog colour, fauna {species: weight}, flora {plant: tier}, outcrops {outcrop: count}, vents per chunk)
BIOMES = {
    "safe_shallows": ("Safe Shallows", 0x2E8FA8, 0x2E8FA8,
                      {"peeper": 14, "bladderfish": 8, "boomerang": 10, "holefish": 6, "crashfish": 3},
                      {"acid_mushroom": "common", "blue_palm": "common", "veined_nettle": "common", "ribbon_weed": "common", "brain_coral": "uncommon",
                       "coral_shell_plate": "uncommon", "table_coral": "uncommon", "spotted_reeds": "uncommon"},
                      {"limestone": 3, "sandstone": 1}, 0),
    "kelp_forest": ("Kelp Forest", 0x1F6F86, 0x174E60,
                    {"peeper": 10, "bleeder": 6, "stalker": 5, "hoverfish": 5, "boomerang": 6, "eyeye": 5, "crashfish": 4, "mesmer": 3},
                    {"kelp_frond": "dense", "brain_coral": "uncommon"},
                    {"limestone": 2, "sandstone": 1}, 0),
    "grassy_plateaus": ("Grassy Plateaus", 0x2A7F9A, 0x226A80,
                        {"peeper": 10, "boomerang": 8, "reginald": 8, "sandshark": 4, "biter": 6, "rockgrub": 3},
                        {"blood_grass": "dense", "furled_papyrus": "common", "redwort": "common", "acid_mushroom": "uncommon", "brain_coral": "uncommon",
                         "coral_shell_plate": "uncommon", "table_coral": "uncommon", "veined_nettle": "uncommon", "violet_beau": "uncommon",
                         "ribbon_weed": "uncommon", "tree_leech": "rare"},
                        {"limestone": 2, "sandstone": 2}, 0),
    "mushroom_forest": ("Mushroom Forest", 0x1C5D86, 0x144868,
                        {"peeper": 8, "ampeel": 3, "mesmer": 4, "boneshark": 2},
                        {"acid_mushroom": "common", "pygmy_fan": "common", "blue_palm": "uncommon", "brain_coral": "uncommon", "gel_sack": "uncommon",
                         "purple_pinecone": "uncommon", "table_coral": "uncommon", "tree_leech": "uncommon", "veined_nettle": "uncommon",
                         "ribbon_weed": "uncommon", "spotted_reeds": "uncommon"},
                        {"sandstone": 2}, 0),
    "jellyshroom_cave": ("Jellyshroom Cave", 0x2A1E5C, 0x1A1240,
                         {"crabsnake": 4, "eyeye": 6, "biter": 4},
                         {"jellyshroom": "common", "cave_bush": "common", "redwort": "uncommon", "rouge_cradle": "uncommon", "violet_beau": "uncommon",
                          "furled_papyrus": "uncommon"},
                         {"sandstone": 2}, 0),
    "sparse_reef": ("Sparse Reef", 0x1B5A6E, 0x123F4E,
                    {"peeper": 8, "reginald": 8, "bleeder": 4, "rockgrub": 4},
                    {"eye_stalk": "uncommon", "redwort": "uncommon", "rouge_cradle": "uncommon", "violet_beau": "uncommon", "gabes_feather": "rare",
                     "regress_shell": "rare", "furled_papyrus": "rare"},
                    {"sandstone": 2, "shale": 1}, 0),
    "grand_reef": ("Grand Reef", 0x11465A, 0x0B2E3C,
                   {"peeper": 6, "mesmer": 5, "bladderfish": 6, "eyeye": 6, "boneshark": 3, "crabsquid": 2, "reginald": 6, "boomerang": 6},
                   {"gel_sack": "common", "grub_basket": "rare"},
                   {"sandstone": 1, "shale": 2}, 0),
    "blood_kelp_zone": ("Blood Kelp Zone", 0x1A2438, 0x0E1424,
                        {"ampeel": 3, "blighter": 5, "blood_crawler": 4, "crabsquid": 3},
                        {"bloodvine": "dense", "deep_shroom": "common", "ghost_weed": "common", "gabes_feather": "uncommon", "gel_sack": "uncommon",
                         "regress_shell": "uncommon", "rouge_cradle": "uncommon"},
                        {"shale": 2}, 0),
    "dunes": ("Dunes", 0x2B6E80, 0x1E5262,
              {"peeper": 8, "bladderfish": 6, "rockgrub": 4, "boomerang": 8, "eyeye": 5, "sandshark": 5, "cave_crawler": 3},
              {"sea_crown": "common", "acid_mushroom": "uncommon", "brain_coral": "uncommon", "furled_papyrus": "uncommon", "gel_sack": "uncommon",
               "redwort": "uncommon", "regress_shell": "uncommon", "rouge_cradle": "uncommon", "violet_beau": "uncommon", "ribbon_weed": "uncommon"},
              {"sandstone": 1, "shale": 1}, 0),
    "mountains": ("Mountains", 0x1B4E66, 0x123848,
                  {"peeper": 8, "boomerang": 8, "reginald": 6, "biter": 5},
                  {"brain_coral": "uncommon", "cave_bush": "uncommon", "gel_sack": "uncommon", "ghost_weed": "uncommon", "violet_beau": "uncommon",
                   "spotted_reeds": "uncommon", "glow_bulb": "uncommon"},
                  {"sandstone": 1, "shale": 2}, 0),
    "underwater_islands": ("Underwater Islands", 0x1E5670, 0x143E52,
                           {"peeper": 8, "boomerang": 8, "boneshark": 3},
                           {"redwort": "uncommon", "violet_beau": "uncommon"},
                           {"shale": 2}, 0),
    "bulb_zone": ("Bulb Zone", 0x2A4E7A, 0x1C365A,
                  {"peeper": 8, "ampeel": 3, "mesmer": 4, "boomerang": 8, "eyeye": 5, "boneshark": 3},
                  {"glow_bulb": "common", "pygmy_fan": "common", "spotted_dockleaf": "common", "brain_coral": "uncommon", "cave_bush": "uncommon",
                   "coral_shell_plate": "uncommon", "eye_stalk": "uncommon", "ghost_weed": "uncommon", "redwort": "uncommon", "rouge_cradle": "uncommon",
                   "sea_crown": "uncommon", "violet_beau": "uncommon", "ribbon_weed": "uncommon", "spotted_reeds": "uncommon"},
                  {"sandstone": 2}, 0),
    "crash_zone": ("Crash Zone", 0x3A8C96, 0x2E7680,
                   {"peeper": 10, "stalker": 3, "bladderfish": 6, "hoverfish": 4, "boomerang": 8, "holefish": 4, "reginald": 6, "eyeye": 4, "sandshark": 3,
                    "boneshark": 2},
                   {"acid_mushroom": "uncommon", "brain_coral": "uncommon", "redwort": "uncommon", "table_coral": "uncommon", "spotted_reeds": "uncommon"},
                   {"limestone": 1, "sandstone": 2}, 0),
    "crag_field": ("Crag Field", 0x1E4C5A, 0x143642,
                   {"mesmer": 4, "boomerang": 6, "reginald": 6, "cave_crawler": 3, "boneshark": 3},
                   {"eye_stalk": "uncommon"},
                   {"sandstone": 1, "shale": 2}, 0),
    "sea_treaders_path": ("Sea Treader's Path", 0x1F5C72, 0x164456,
                          {"peeper": 8, "boomerang": 8, "reginald": 6, "eyeye": 5},
                          {"cave_bush": "uncommon", "deep_shroom": "uncommon", "gabes_feather": "uncommon", "violet_beau": "uncommon"},
                          {"sandstone": 2}, 0),
    "crater_edge": ("Crater Edge", 0x0F2E4A, 0x081A2C, {}, {}, {}, 0),
    "lost_river": ("Lost River", 0x1A4A3E, 0x0E2C24,
                   {"bleeder": 6, "mesmer": 4},
                   {"ghost_weed": "common", "deep_shroom": "common", "gel_sack": "uncommon", "spotted_dockleaf": "uncommon", "violet_beau": "uncommon",
                    "rouge_cradle": "uncommon", "cave_bush": "uncommon", "acid_mushroom": "rare", "veined_nettle": "rare", "table_coral": "rare"},
                   {"shale": 3}, 0),
    "lava_zone": ("Inactive Lava Zone", 0x3A1408, 0x1A0804,
                  {"lava_larva": 8, "lava_lizard": 4},
                  {"deep_shroom": "uncommon"},
                  {"shale": 2}, 4),
    "lava_lakes": ("Lava Lakes", 0x4A1A08, 0x260A02,
                   {"lava_larva": 6, "lava_lizard": 5},
                   {},
                   {}, 6),
    "floating_island": ("Floating Island", 0x3A9CB0, 0x2E8FA8,
                        {"cave_crawler": 4},
                        {"speckled_rattler": "common", "voxel_shrub": "uncommon", "ming_plant": "uncommon", "fern_palm": "uncommon", "jaffa_cup": "uncommon",
                         "lantern_tree": "uncommon", "marblemelon_plant": "uncommon", "bulbo_tree": "uncommon", "pink_cap": "uncommon"},
                        {}, 0),
    "mountain_island": ("Mountain Island", 0x3A9CB0, 0x2E8FA8,
                        {"cave_crawler": 4},
                        {"speckled_rattler": "common", "bulbo_tree": "uncommon", "pink_cap": "uncommon"},
                        {}, 0),
}


def write(path: pathlib.Path, value: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8", newline="\n")


def frequency(count: int) -> list[dict]:
    return [{"type": "minecraft:count", "count": count}] if count > 0 else [{"type": "minecraft:rarity_filter", "chance": -count}]


def placement(biome: str, count: int) -> list[dict]:
    """Where in a chunk a feature starts: the seabed, a cave floor, or the ground of an island."""
    if biome in CAVES:
        shallow, deep = CAVES[biome]
        return frequency(count) + [
            {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": SEA - deep},
                                                           "max_inclusive": {"absolute": SEA - shallow}}},
            {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 32,
             "target_condition": {"type": "minecraft:solid"},
             "allowed_search_condition": {"type": "minecraft:matching_blocks", "blocks": "minecraft:water"}},
            {"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": 1},
            {"type": "minecraft:biome"},
        ]
    heightmap = "WORLD_SURFACE_WG" if biome in ISLANDS else "OCEAN_FLOOR_WG"
    return frequency(count) + [{"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": heightmap}, {"type": "minecraft:biome"}]


def placed(name: str, feature: str, biome: str, count: int) -> str:
    """A placed feature per placement and frequency, shared by every biome that needs the same one."""
    kind = "cave" if biome in CAVES else "island" if biome in ISLANDS else "seabed"
    if kind == "cave":
        kind = biome
    key = f"{name}_{kind}_{count if count > 0 else 'one_in_' + str(-count)}"
    write(DATA / f"worldgen/placed_feature/crater/{key}.json", {"feature": feature, "placement": placement(biome, count)})
    return f"subnautica:crater/{key}"


def spawners(fauna: dict[str, int]) -> dict:
    out = {c: [] for c in ("monster", "creature", "ambient", "axolotls", "underground_water_creature", "water_creature", "water_ambient", "misc")}
    for species, weight in fauna.items():
        low, high = GROUPS[species]
        out[SPAWN_CATEGORY.get(species, "monster")].append({"type": f"subnautica:{species}", "weight": weight, "minCount": low, "maxCount": high})
    return out


def main() -> None:
    for old in (DATA / "worldgen/placed_feature/crater").glob("*.json"):
        old.unlink()
    lang = json.loads(LANG.read_text(encoding="utf-8"))
    for biome, (name, water, fog, fauna, flora, outcrops, vents) in BIOMES.items():
        decoration = []
        for outcrop, count in outcrops.items():
            decoration.append(placed(f"{outcrop}_outcrop", f"subnautica:{outcrop}_outcrop_patch", biome, count))
        for plant, tier in flora.items():
            decoration.append(placed(plant, f"subnautica:flora/{plant}", biome, TIERS[tier]))
        underground = [placed("lava_vent", "subnautica:lava_vent", biome, vents)] if vents else []
        surface = biome in ISLANDS
        effects = {
            "water_color": water,
            "water_fog_color": fog,
            "fog_color": 0x8FD4E8 if surface else fog,
            "sky_color": 0x88CCF0 if surface or biome in ("safe_shallows", "crash_zone") else 0x5A8CB0,
            "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "offset": 2.0, "block_search_extent": 8},
        }
        write(DATA / f"worldgen/biome/{biome}.json", {
            "has_precipitation": surface,
            "temperature": 0.8 if surface else 0.5,
            "downfall": 0.5,
            "effects": effects,
            "spawners": spawners(fauna),
            "spawn_costs": {},
            "carvers": {},
            # Eleven decoration steps; underground structures go in the eighth, vegetation in the tenth.
            "features": [[], [], [], [], [], [], [], [], underground, decoration, []],
        })
        lang[f"biome.subnautica.{biome}"] = name
    LANG.write_text(json.dumps(dict(sorted(lang.items())), indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    print(f"{len(BIOMES)} biomes, {len(list((DATA / 'worldgen/placed_feature/crater').glob('*.json')))} placed features")


if __name__ == "__main__":
    main()
