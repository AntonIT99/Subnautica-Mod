"""Writes the Crater's biomes: what lives in each, what grows there, and what its water looks like.

    python scripts/make-crater-biomes.py

One row per biome below, written out as data/subnautica/worldgen/biome/<id>.json together with
the placed features its flora, growths and outcrops need and its name in the language file. The
lists are the wiki's: each biome article's fauna, flora and coral tabs, cut down to the species and
plants the mod has. A plant or creature that is canon in a biome and missing from its row is
missing from the mod, and docs/roadmap.md says so under P7 and P8.

**How much** of each comes from the game itself: scripts/crater/game-density.json, which
make-crater-map.py counts in an installed copy. A row says which plants belong somewhere; the count
says how many stand on 16 x 16 m of it, and adds what the wiki forgot. The tiers below only speak
for what the game does not place one by one. Before, they spoke for everything, and planted ten
to twenty-five times what the game has: a seabed nobody could see for the plants on it.

Placement comes in four kinds. Open-water biomes plant on the seabed the heightmap finds. The
caves lie under hundreds of metres of rock, where the heightmap never looks, so their features
start at a random height inside the cave and scan down to its floor - the heights are read from
caves.txt, so a cave moved there is planted where it now is. Plants that hang scan up to a roof
instead. The islands plant on dry ground.

Every biome lists its features in one global order. Minecraft builds a single order for all the
features of a dimension and refuses to generate - "Feature order cycle found" - if two biomes list
the same two in opposite orders, which a hand-ordered table drifts into the moment two rows are
edited apart; nothing short of generating a chunk shows it.
"""

from __future__ import annotations

import json
import math
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
DATA = ROOT / "src/main/resources/data/subnautica"
LANG = ROOT / "src/main/resources/assets/subnautica/lang/en_us.json"
CAVES_TXT = ROOT / "src/main/resources/com/subnautica/world/crater/caves.txt"
SEA = 63

# Plants per chunk for what the wiki lists and the game's placed objects do not count: "dense" is a
# carpet, as Blood Grass is, which the game draws as part of the ground.
TIERS = {"dense": 34, "common": 1.5, "uncommon": 0.4, "rare": 0.12}
# The game's plants are a metre or two across and many are clusters of several; one of ours is one
# block. So a count of one is planted as a small clump, whose size import-donor-flora.py sets.
CLUMP = 3
# No plant is counted more often than this per chunk, whatever the game has.
MOST = 7.0
# Counted in the game as one object, but a thicket of several vines each.
THICKETS = {"kelp_frond": 5, "bloodvine": 2}
# A cave feature starts at a random height and place and is dropped where it misses the cave, which
# is most of the time, so it is tried this many times as often.
CAVE_TRIES = 4
# The fewest and the most ore nodes of one kind on a chunk: a kind the game has somewhere should turn
# up on a dive, and a cave wall's worth of them should not pave its floor.
ORES = (0.05, 1.5)

DENSITY = json.loads((ROOT / "scripts/crater/game-density.json").read_text(encoding="utf-8"))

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

LAND_PLANTS = {"speckled_rattler", "voxel_shrub", "ming_plant", "fern_palm", "jaffa_cup", "lantern_tree", "marblemelon_plant", "bulbo_tree", "pink_cap"}
# Plants that hang from a roof rather than stand on a floor.
HANGING = {"drooping_stingers", "cove_tree_tendril"}
# Plants of which a clump is a bed: planted this many at a time.
CARPETS = {"blood_grass": 17}
# The giant growths are features of their own rather than flora patches, and the landmark is one
# of a kind: it decides for itself which chunk is its.
GROWTHS = {"tree_mushroom", "giant_coral_tubes"}
# What is measured as part of a growth or stands only where a row puts it.
ROW_ONLY = {"tree_mushroom", "giant_coral_tubes"}
LANDMARKS = {"giant_cove_tree"}
ISLANDS = {"floating_island", "mountain_island", "crash_zone_spit"}
# Open-water biomes with a roof to hang from: the undersides of the Underwater Islands.
CEILINGS = {"underwater_islands": (150, 450)}

LOST_RIVER_WATER = (0x1A4A3E, 0x0E2C24)

def row(name, water, fog, fauna, flora, vents=0, growths=None, landmarks=()):
    return {"name": name, "water": water, "fog": fog, "fauna": fauna, "flora": flora, "vents": vents,
            "growths": growths or {}, "landmarks": landmarks}


BIOMES = {
    # --- Open water ---------------------------------------------------------------------------
    "safe_shallows": row("Safe Shallows", 0x2E8FA8, 0x2E8FA8,
                         {"peeper": 14, "bladderfish": 8, "boomerang": 10, "holefish": 6, "crashfish": 3},
                         {"acid_mushroom": "common", "blue_palm": "common", "veined_nettle": "common", "ribbon_weed": "common", "sulfur_plant": "uncommon",
                          "spotted_reeds": "uncommon", "brain_coral": "uncommon", "coral_shell_plate": "uncommon", "table_coral": "uncommon"}, growths={"giant_coral_tubes": 0.09}),
    "kelp_forest": row("Kelp Forest", 0x1F6F86, 0x174E60,
                       {"peeper": 10, "bleeder": 6, "stalker": 5, "hoverfish": 5, "boomerang": 6, "eyeye": 5},
                       {"kelp_frond": "common", "membrain_tree": "rare"}),
    # The wiki's "deeper areas" of the Kelp Forest, with "a darker shade of green".
    "dense_kelp_forest": row("Dense Kelp Forest", 0x17584F, 0x103E3A,
                             {"peeper": 8, "bleeder": 6, "stalker": 8, "mesmer": 2, "hoverfish": 5, "boomerang": 6, "eyeye": 5},
                             {"kelp_frond": "common", "membrain_tree": "rare"}),
    "grassy_plateaus": row("Grassy Plateaus", 0x2A7F9A, 0x226A80,
                           {"peeper": 10, "boomerang": 8, "reginald": 8, "sandshark": 4, "biter": 6},
                           {"blood_grass": "dense", "furled_papyrus": "common", "redwort": "common", "acid_mushroom": "uncommon", "tiger_plant": "uncommon",
                            "veined_nettle": "uncommon", "violet_beau": "uncommon", "ribbon_weed": "uncommon", "brain_coral": "uncommon",
                            "coral_shell_plate": "uncommon", "table_coral": "uncommon", "earthen_coral_tubes": "uncommon", "tree_leech": "rare", "jordis_tung": "rare"}, growths={"giant_coral_tubes": 0.03}),
    "mushroom_forest": row("Mushroom Forest", 0x1C5D86, 0x144868,
                           {"peeper": 8, "ampeel": 3, "mesmer": 4, "boneshark": 2},
                           {"acid_mushroom": "common", "pygmy_fan": "common", "blue_palm": "uncommon", "gel_sack": "uncommon", "purple_pinecone": "uncommon",
                            "spotted_reeds": "uncommon", "tree_leech": "uncommon", "veined_nettle": "uncommon", "ribbon_weed": "uncommon", "brain_coral": "uncommon",
                            "table_coral": "uncommon", "jordis_tung": "uncommon"}, growths={"tree_mushroom": 1}),
    "sparse_reef": row("Sparse Reef", 0x1B5A6E, 0x123F4E,
                       {"peeper": 8, "reginald": 8},
                       {"eye_stalk": "uncommon", "redwort": "uncommon", "rouge_cradle": "uncommon", "spiked_horn_grass": "uncommon", "tiger_plant": "uncommon",
                        "violet_beau": "uncommon"}),
    "grand_reef": row("Grand Reef", 0x11465A, 0x0B2E3C,
                      {"peeper": 6, "mesmer": 5, "bladderfish": 6, "eyeye": 6, "boneshark": 3, "crabsquid": 2},
                      {"anchor_pods": "common", "gel_sack": "common", "membrain_tree": "common", "purple_pinecone": "uncommon"}),
    "blood_kelp_zone": row("Blood Kelp Zone", 0x1A2438, 0x0E1424,
                           {"ampeel": 3, "blighter": 5, "blood_crawler": 4, "crabsquid": 3},
                           {"bloodvine": "common", "bloodroot": "common", "deep_shroom": "common", "ghost_weed": "common", "gabes_feather": "uncommon",
                            "gel_sack": "uncommon", "regress_shell": "uncommon", "rouge_cradle": "uncommon"}),
    "blood_kelp_trench": row("Blood Kelp Trench", 0x141C30, 0x0A0F1E,
                             {"ampeel": 3, "blighter": 5, "blood_crawler": 4},
                             {"bloodvine": "common", "bloodroot": "uncommon", "deep_shroom": "common", "gabes_feather": "uncommon", "gel_sack": "uncommon",
                              "ghost_weed": "uncommon"}),
    "dunes": row("Dunes", 0x2B6E80, 0x1E5262,
                 {"peeper": 8, "bladderfish": 6, "rockgrub": 4, "boomerang": 8, "eyeye": 5, "sandshark": 5, "cave_crawler": 3},
                 {"sea_crown": "common", "acid_mushroom": "uncommon", "brain_coral": "uncommon", "furled_papyrus": "uncommon", "gel_sack": "uncommon",
                  "redwort": "uncommon", "regress_shell": "uncommon", "rouge_cradle": "uncommon", "violet_beau": "uncommon", "ribbon_weed": "uncommon"}),
    "mountains": row("Mountains", 0x1B4E66, 0x123848,
                     {"peeper": 8, "boomerang": 8, "reginald": 6, "biter": 5},
                     {"cave_bush": "uncommon", "gel_sack": "uncommon", "ghost_weed": "uncommon", "violet_beau": "uncommon", "spotted_reeds": "uncommon"}),
    "underwater_islands": row("Underwater Islands", 0x1E5670, 0x143E52,
                              {"peeper": 8, "boomerang": 8, "boneshark": 3},
                              {"redwort": "uncommon", "violet_beau": "uncommon", "coral_shell_plate": "uncommon", "earthen_coral_tubes": "uncommon",
                               "purple_pinecone": "uncommon", "drooping_stingers": "uncommon"}),
    # The Bulb Zone's three lava geysers are the vent feature, rarely.
    "bulb_zone": row("Bulb Zone", 0x2A4E7A, 0x1C365A,
                     {"peeper": 8, "ampeel": 3, "mesmer": 4, "boomerang": 8, "eyeye": 5, "boneshark": 3},
                     {"glow_bulb": "common", "pygmy_fan": "common", "spotted_dockleaf": "common", "brain_coral": "uncommon", "cave_bush": "uncommon",
                      "coral_shell_plate": "uncommon", "ghost_weed": "uncommon", "redwort": "uncommon", "rouge_cradle": "uncommon", "sea_crown": "uncommon",
                      "table_coral": "uncommon", "violet_beau": "uncommon", "ribbon_weed": "uncommon", "spotted_reeds": "uncommon"}, vents=-6),
    "crash_zone": row("Crash Zone", 0x3A8C96, 0x2E7680,
                      {"peeper": 10, "stalker": 3, "bladderfish": 6, "hoverfish": 4, "boomerang": 8, "holefish": 4, "reginald": 6, "eyeye": 4, "sandshark": 3,
                       "boneshark": 2, "biter": 3},
                      {"acid_mushroom": "uncommon", "brain_coral": "uncommon", "coral_shell_plate": "uncommon", "green_table_coral": "uncommon", "redwort": "uncommon",
                       "ribbon_weed": "uncommon", "spiked_horn_grass": "uncommon", "spotted_reeds": "uncommon", "table_coral": "uncommon", "tree_leech": "uncommon",
                       "veined_nettle": "uncommon", "violet_beau": "uncommon"}, growths={"giant_coral_tubes": 0.03}),
    "crash_zone_mesas": row("Crash Zone Mesas", 0x3A8C96, 0x2E7680,
                            {"peeper": 8, "bladderfish": 6, "hoverfish": 6, "boneshark": 2, "biter": 3, "reginald": 4},
                            {"redwort": "uncommon", "spiked_horn_grass": "uncommon", "tree_leech": "uncommon", "violet_beau": "uncommon",
                             "brain_coral": "uncommon", "coral_shell_plate": "uncommon", "green_table_coral": "uncommon"}),
    # "Extremely barren, only hosting one Fauna species", and that one is the Reaper Leviathan.
    "crash_zone_trench": row("Crash Zone Trench", 0x30737A, 0x24595F, {}, {}),
    "crag_field": row("Crag Field", 0x1E4C5A, 0x143642,
                      {"mesmer": 4, "boomerang": 6, "reginald": 6, "cave_crawler": 3, "boneshark": 3},
                      {"eye_stalk": "uncommon", "tiger_plant": "uncommon"}),
    "sea_treaders_path": row("Sea Treader's Path", 0x1F5C72, 0x164456,
                             {"peeper": 8, "boomerang": 8, "reginald": 6, "eyeye": 5},
                             {"cave_bush": "uncommon", "deep_shroom": "uncommon", "furled_papyrus": "uncommon", "gabes_feather": "uncommon",
                              "regress_shell": "uncommon", "spiked_horn_grass": "uncommon", "violet_beau": "uncommon", "membrain_tree": "rare"}),
    "crater_edge": row("Crater Edge", 0x0F2E4A, 0x081A2C, {}, {}),

    # --- Islands ------------------------------------------------------------------------------
    "floating_island": row("Floating Island", 0x3A9CB0, 0x2E8FA8,
                           {"cave_crawler": 4},
                           {"speckled_rattler": "common", "voxel_shrub": "uncommon", "ming_plant": "uncommon", "fern_palm": "uncommon", "jaffa_cup": "uncommon",
                            "lantern_tree": "uncommon", "marblemelon_plant": "uncommon", "bulbo_tree": "uncommon", "pink_cap": "uncommon"}),
    "mountain_island": row("Mountain Island", 0x3A9CB0, 0x2E8FA8,
                           {"cave_crawler": 4},
                           {"speckled_rattler": "common", "bulbo_tree": "uncommon", "pink_cap": "uncommon"}),

    # The land along the Aurora's eastern side. Its one animal is the Skyray, which the mod lacks.
    "crash_zone_spit": row("Crash Zone Spit", 0x3A8C96, 0x2E7680, {}, {}),

    # --- Caves under the open biomes ----------------------------------------------------------
    "jellyshroom_cave": row("Jellyshroom Cave", 0x2A1E5C, 0x1A1240,
                            {"crabsnake": 4, "eyeye": 6, "biter": 4},
                            {"jellyshroom": "common", "cave_bush": "common", "furled_papyrus": "uncommon", "redwort": "uncommon", "regress_shell": "uncommon",
                             "rouge_cradle": "uncommon", "violet_beau": "uncommon"}),
    "safe_shallows_caves": row("Safe Shallows Caves", 0x24788E, 0x1A5A6C,
                               {"boomerang": 6, "crashfish": 5, "holefish": 4},
                               {"acid_mushroom": "uncommon", "sulfur_plant": "uncommon", "veined_nettle": "uncommon", "ribbon_weed": "uncommon",
                                "brain_coral": "uncommon"}, growths={"giant_coral_tubes": 0.03}),
    "kelp_forest_caves": row("Kelp Forest Caves", 0x195C70, 0x113F4E,
                             {"bleeder": 4, "crashfish": 4, "eyeye": 5, "mesmer": 2},
                             {"eye_stalk": "uncommon", "sulfur_plant": "uncommon", "tree_leech": "uncommon", "brain_coral": "uncommon",
                              "drooping_stingers": "common"}),
    "grassy_plateaus_caves": row("Grassy Plateaus Caves", 0x226A80, 0x184E60,
                                 {"biter": 4, "rockgrub": 4},
                                 {"acid_mushroom": "uncommon", "redwort": "uncommon", "regress_shell": "uncommon", "rouge_cradle": "uncommon",
                                  "sea_crown": "uncommon", "tiger_plant": "uncommon", "violet_beau": "uncommon", "ribbon_weed": "uncommon",
                                  "coral_shell_plate": "uncommon", "drooping_stingers": "common"}),
    "mushroom_forest_caves": row("Mushroom Forest Caves", 0x174C6E, 0x103852,
                                 {"holefish": 5},
                                 {"tree_leech": "uncommon", "ribbon_weed": "uncommon", "brain_coral": "uncommon", "coral_shell_plate": "uncommon"}),
    "bulb_zone_caves": row("Bulb Zone Caves", 0x223F66, 0x162A48,
                           {"eyeye": 6, "holefish": 5, "rockgrub": 4},
                           {"spotted_dockleaf": "common", "eye_stalk": "uncommon", "spiked_horn_grass": "uncommon", "tree_leech": "uncommon",
                            "brain_coral": "uncommon", "earthen_coral_tubes": "uncommon"}),
    "mountains_caves": row("Mountains Caves", 0x163F52, 0x0E2C3A,
                           {"biter": 4, "boomerang": 6, "reginald": 5, "rockgrub": 4},
                           {"blue_palm": "uncommon", "brain_coral": "uncommon", "cave_bush": "uncommon", "eye_stalk": "uncommon", "furled_papyrus": "uncommon",
                            "regress_shell": "uncommon", "spiked_horn_grass": "uncommon", "spotted_dockleaf": "uncommon", "spotted_reeds": "uncommon",
                            "tree_leech": "uncommon", "violet_beau": "uncommon", "drooping_stingers": "common"}),
    "underwater_islands_caves": row("Underwater Islands Caves", 0x18485E, 0x103444,
                                    {"cave_crawler": 4},
                                    {"spotted_dockleaf": "uncommon", "coral_shell_plate": "uncommon", "earthen_coral_tubes": "uncommon",
                                     "drooping_stingers": "common"}),
    "dunes_caves": row("Dunes Caves", 0x235E6E, 0x184452,
                       {"cave_crawler": 4, "rockgrub": 4},
                       {"acid_mushroom": "uncommon", "furled_papyrus": "uncommon", "redwort": "uncommon", "regress_shell": "uncommon", "rouge_cradle": "uncommon",
                        "sea_crown": "uncommon", "violet_beau": "uncommon", "ribbon_weed": "uncommon", "drooping_stingers": "common"}),
    "sea_treaders_tunnel_caves": row("Sea Treader's Tunnel Caves", 0x1A4E62, 0x123848,
                                     {"boomerang": 8},
                                     {"cave_bush": "uncommon", "deep_shroom": "uncommon", "furled_papyrus": "uncommon", "gabes_feather": "uncommon",
                                      "gel_sack": "uncommon", "regress_shell": "uncommon", "violet_beau": "uncommon"}),
    "deep_sparse_reef": row("Deep Sparse Reef", 0x144656, 0x0C303C,
                            {"bleeder": 4, "peeper": 6, "reginald": 6, "rockgrub": 4},
                            {"eye_stalk": "uncommon", "furled_papyrus": "uncommon", "gabes_feather": "uncommon", "gel_sack": "uncommon", "regress_shell": "uncommon",
                             "tiger_plant": "uncommon", "violet_beau": "uncommon", "table_coral": "uncommon"}),
    "grand_reef_caves": row("Grand Reef Caves", 0x0E3A4C, 0x082632,
                            {"reginald": 8},
                            {"membrain_tree": "rare"}),
    "deep_grand_reef": row("Deep Grand Reef", 0x0B2E3E, 0x061C28,
                           {"boomerang": 6, "crabsquid": 3, "reginald": 6},
                           {"anchor_pods": "common", "gel_sack": "common", "purple_pinecone": "uncommon"}, vents=-4),
    "blood_kelp_caves": row("Blood Kelp Caves", 0x141C2E, 0x0A101C,
                            {"ampeel": 3, "blighter": 5, "blood_crawler": 4, "crabsquid": 2},
                            {"bloodroot": "common", "bloodvine": "common", "deep_shroom": "common", "gabes_feather": "uncommon", "ghost_weed": "uncommon",
                             "regress_shell": "uncommon", "rouge_cradle": "uncommon"}),

    # --- The Lost River -----------------------------------------------------------------------
    "lost_river": row("Lost River", *LOST_RIVER_WATER,
                      {"bleeder": 4, "mesmer": 2, "reginald": 4},
                      {"ghost_weed": "common", "deep_shroom": "common", "gel_sack": "uncommon"}),
    "lost_river_corridor": row("Lost River Corridor", *LOST_RIVER_WATER,
                               {"crabsquid": 3},
                               {"brine_lily": "common", "gel_sack": "common", "pyrocoral": "common"}),
    "lost_river_ghost_canyon": row("Lost River Ghost Canyon", *LOST_RIVER_WATER,
                                   {"crabsquid": 3, "reginald": 6},
                                   {"crab_claw_kelp": "common", "gel_sack": "uncommon"}),
    "lost_river_bone_fields": row("Lost River Bone Fields", *LOST_RIVER_WATER,
                                  {"bleeder": 5, "mesmer": 3},
                                  {"crab_claw_kelp": "common", "gel_sack": "uncommon", "ghost_weed": "uncommon", "green_table_coral": "uncommon"}, vents=-4),
    "bone_fields_caves": row("Bone Fields Caves", 0x123A30, 0x0A241C,
                             {},
                             {"gel_sack": "uncommon"}),
    "lost_river_junction": row("Lost River Junction", *LOST_RIVER_WATER,
                               {"reginald": 6},
                               {"green_table_coral": "uncommon"}, vents=-4),
    "lost_river_tree_cove": row("Lost River Tree Cove", 0x1A3E5A, 0x0E2640,
                                {"bladderfish": 6},
                                {"deep_shroom": "common", "gel_sack": "uncommon"}, landmarks=("giant_cove_tree",)),
    "lost_river_ghost_forest": row("Lost River Ghost Forest", *LOST_RIVER_WATER,
                                   {"blood_crawler": 3, "reginald": 6},
                                   {"ghost_weed": "common", "gel_sack": "uncommon"}),
    "lost_river_mountains_corridor": row("Lost River Mountains Corridor", *LOST_RIVER_WATER,
                                         {"reginald": 6},
                                         {"acid_mushroom": "uncommon", "cave_bush": "uncommon", "ghost_weed": "uncommon", "rouge_cradle": "uncommon",
                                          "spotted_dockleaf": "uncommon", "veined_nettle": "uncommon", "violet_beau": "uncommon", "jordis_tung": "uncommon",
                                          "pyrocoral": "uncommon", "table_coral": "uncommon"}, vents=-4),

    # --- The lava zones -----------------------------------------------------------------------
    "inactive_lava_zone_corridor": row("Inactive Lava Zone Corridor", 0x2E1408, 0x160804,
                                       {"lava_larva": 4, "lava_lizard": 2},
                                       {"deep_shroom": "uncommon"}, vents=2),
    "lava_zone": row("Inactive Lava Zone", 0x3A1408, 0x1A0804,
                     {"lava_larva": 8, "lava_lizard": 4},
                     {"deep_shroom": "uncommon"}, vents=4),
    "lava_castle": row("Lava Castle", 0x46160A, 0x220804,
                       {"lava_larva": 6, "lava_lizard": 3},
                       {}, vents=2),
    "lava_lakes": row("Lava Lakes", 0x4A1A08, 0x260A02,
                      {"lava_larva": 6, "lava_lizard": 5},
                      {}, vents=6),
}


def cave_ranges() -> dict[str, tuple[int, int]]:
    """The depths each cave biome spans, read from caves.txt: its features start somewhere inside."""
    ranges: dict[str, list[float]] = {}
    for line in CAVES_TXT.read_text(encoding="utf-8").splitlines():
        if not line or line.startswith("#"):
            continue
        f = line.split()
        kind, biome, n = f[0].rstrip("!"), f[1], [float(v) for v in f[2:]]
        if kind == "chamber":
            low, high = n[1] - n[4], n[1] + n[4]
        elif kind == "tube":
            low, high = min(n[1], n[4]) - n[6], max(n[1], n[4]) + n[6]
        elif kind == "shaft":
            low, high = n[3] - n[5], n[3] + n[5]
        else:
            continue
        span = ranges.setdefault(biome, [low, high])
        span[0], span[1] = min(span[0], low), max(span[1], high)
    return {biome: (round(low), round(high)) for biome, (low, high) in ranges.items()}


CAVES = cave_ranges()


def write(path: pathlib.Path, value: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8", newline="\n")


def frequency(rate: float) -> list[dict]:
    """So many tries a chunk on average: whole numbers as they are, a fraction as a chance of one more."""
    whole = int(rate)
    part = round((rate - whole) * 100)
    if part == 0 or part == 100:
        return [{"type": "minecraft:count", "count": max(1, whole + part // 100)}]
    if whole == 0 and part <= 50:
        return [{"type": "minecraft:rarity_filter", "chance": round(1 / rate)}]
    return [{"type": "minecraft:count", "count": {"type": "minecraft:weighted_list", "distribution": [
        {"data": whole, "weight": 100 - part}, {"data": whole + 1, "weight": part}]}}]


def scan(up: bool) -> dict:
    """Ours rather than vanilla's environment_scan, which gives up after 32 blocks: see CaveScanPlacement."""
    return {"type": "subnautica:cave_scan", "up": up, "max_steps": 256}


def within(shallow: int, deep: int) -> dict:
    return {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": SEA - deep},
                                                        "max_inclusive": {"absolute": SEA - shallow}}}


def placement(biome: str, count: float, hanging: bool) -> list[dict]:
    """Where in a chunk a feature starts: a seabed, a cave floor, a roof, or the ground of an island."""
    span = CAVES.get(biome) or (CEILINGS.get(biome) if hanging else None)
    if span:
        shallow, deep = span
        if hanging:
            # Up to the roof; the feature starts in the water just under it.
            return frequency(count) + [{"type": "minecraft:in_square"}, within(shallow, deep), scan(True), {"type": "minecraft:biome"}]
        return frequency(count) + [{"type": "minecraft:in_square"}, within(shallow, deep), scan(False), {"type": "minecraft:biome"}]
    heightmap = "WORLD_SURFACE_WG" if biome in ISLANDS else "OCEAN_FLOOR_WG"
    return frequency(count) + [{"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": heightmap}, {"type": "minecraft:biome"}]


def placed(name: str, feature: str, biome: str, rate: float, hanging: bool = False) -> str:
    """A placed feature per placement and frequency, shared by every biome that needs the same one."""
    kind = biome if biome in CAVES or (hanging and biome in CEILINGS) else "island" if biome in ISLANDS else "seabed"
    # To a twentieth above one and to two digits below it, so that neighbouring biomes share.
    rate = max(0.01, round(rate * 20) / 20 if rate >= 1 else float(f"{rate:.1g}"))
    key = f"{name}_{kind}_{str(f'{rate:g}').replace('.', '_')}"
    write(DATA / f"worldgen/placed_feature/crater/{key}.json", {"feature": feature, "placement": placement(biome, rate, hanging)})
    return f"subnautica:crater/{key}"


def flora(biome: str, spec: dict) -> dict[str, float]:
    """Clumps of each plant a chunk: the game's count where it has one, the row's tier where not."""
    counted = DENSITY.get(biome, {}).get("plants", {})
    if DENSITY.get(biome, {}).get("chunks", 0) < 8:
        # Too small a sample to be a rate: the Floating Island and the Grand Reef Caves.
        counted = {}
    rates = {}
    for plant in {**spec["flora"], **counted}:
        if plant in ROW_ONLY or plant in HANGING and biome not in CAVES and biome not in CEILINGS:
            continue
        if biome not in ISLANDS and plant in LAND_PLANTS:
            continue
        if plant in counted and spec["flora"].get(plant) != "dense":
            # Never under half a tier's "rare": a plant the wiki shows there has to be findable.
            floor = TIERS["rare"] / 2 if plant in spec["flora"] else 0
            amount = min(MOST, max(floor, counted[plant])) * THICKETS.get(plant, 1)
        elif plant in spec["flora"]:
            tier = spec["flora"][plant]
            # Over a wide biome the game would have shown more of an "uncommon" plant than none.
            amount = TIERS["rare" if tier == "uncommon" and DENSITY.get(biome, {}).get("chunks", 0) >= 200 else tier]
        else:
            continue
        if amount >= 0.02:
            rates[plant] = amount / CARPETS.get(plant, CLUMP)
    return rates


def ores(biome: str) -> dict[str, float]:
    """Nodes a chunk, as the game scatters them, for every kind it has in the biome."""
    few, many = ORES
    return {ore: min(many, max(few, rate)) for ore, rate in DENSITY.get(biome, {}).get("ores", {}).items() if rate >= 0.01}


def fauna(biome: str, spec: dict) -> dict[str, int]:
    """Spawn weights: each creature's share of its category as the game counts them.

    Square roots, because the game counts fish in their thousands against a handful of hunters
    and a weight taken straight from that would never spawn the second kind of anything. What the
    row has and the game does not count - most hunters are put there by hand - keeps a low weight.
    """
    counted = DENSITY.get(biome, {}).get("creatures", {})
    if not spec["fauna"]:
        # An empty row means empty: what the slots hold there strays in from next door.
        return {}
    most: dict[str, int] = {}
    for species, number in counted.items():
        category = SPAWN_CATEGORY.get(species, "monster")
        most[category] = max(most.get(category, 0), number)
    weights = {}
    for species in {**spec["fauna"], **counted}:
        share = counted.get(species, 0) / most.get(SPAWN_CATEGORY.get(species, "monster"), 1)
        if share >= 0.005:
            weights[species] = max(2, round(20 * math.sqrt(share)))
        elif species in spec["fauna"]:
            weights[species] = 2 if counted and SPAWN_CATEGORY.get(species, "monster") in most else spec["fauna"][species]
    return weights


def landmark(name: str) -> str:
    """Asked once per chunk with no placement at all: the feature knows where it belongs."""
    write(DATA / f"worldgen/placed_feature/crater/{name}.json", {"feature": f"subnautica:crater/{name}", "placement": []})
    return f"subnautica:crater/{name}"


def spawners(fauna: dict[str, int]) -> dict:
    out = {c: [] for c in ("monster", "creature", "ambient", "axolotls", "underground_water_creature", "water_creature", "water_ambient", "misc")}
    for species, weight in fauna.items():
        low, high = GROUPS[species]
        out[SPAWN_CATEGORY.get(species, "monster")].append({"type": f"subnautica:{species}", "weight": weight, "minCount": low, "maxCount": high})
    return out


def main() -> None:
    unplaced = sorted(set(CAVES) - set(BIOMES))
    if unplaced:
        raise SystemExit(f"caves.txt names biomes with no row here: {unplaced}")
    for old in (DATA / "worldgen/placed_feature/crater").glob("*.json"):
        old.unlink()
    for growth in sorted(GROWTHS | LANDMARKS):
        write(DATA / f"worldgen/configured_feature/crater/{growth}.json", {"type": f"subnautica:{growth}", "config": {}})
    lang = json.loads(LANG.read_text(encoding="utf-8"))
    for biome, spec in BIOMES.items():
        decoration = []
        tries = CAVE_TRIES if biome in CAVES else 1
        for ore, rate in ores(biome).items():
            decoration.append(placed(ore, f"subnautica:{ore}_patch", biome, rate * tries))
        for plant, rate in flora(biome, spec).items():
            decoration.append(placed(plant, f"subnautica:flora/{plant}", biome, rate * tries, plant in HANGING))
        for growth, count in spec["growths"].items():
            decoration.append(placed(growth, f"subnautica:crater/{growth}", biome, count))
        decoration += [landmark(name) for name in spec["landmarks"]]
        underground = [placed("lava_vent", "subnautica:lava_vent", biome, spec["vents"] if spec["vents"] > 0 else -1 / spec["vents"])] if spec["vents"] else []
        surface = biome in ISLANDS
        effects = {
            "water_color": spec["water"],
            "water_fog_color": spec["fog"],
            "fog_color": 0x8FD4E8 if surface else spec["fog"],
            "sky_color": 0x88CCF0 if surface or biome in ("safe_shallows", "crash_zone", "crash_zone_mesas") else 0x5A8CB0,
            "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "offset": 2.0, "block_search_extent": 8},
        }
        write(DATA / f"worldgen/biome/{biome}.json", {
            "has_precipitation": surface,
            "temperature": 0.8 if surface else 0.5,
            "downfall": 0.5,
            "effects": effects,
            "spawners": spawners(fauna(biome, spec)),
            "spawn_costs": {},
            "carvers": {},
            # Eleven decoration steps; underground structures go in the eighth, vegetation in the
            # tenth. Sorted, so every biome agrees on the order - see the module's note.
            "features": [[], [], [], [], [], [], [], [], sorted(underground), sorted(decoration), []],
        })
        lang[f"biome.subnautica.{biome}"] = spec["name"]
    LANG.write_text(json.dumps(dict(sorted(lang.items())), indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    print(f"{len(BIOMES)} biomes, {len(list((DATA / 'worldgen/placed_feature/crater').glob('*.json')))} placed features")


if __name__ == "__main__":
    main()
