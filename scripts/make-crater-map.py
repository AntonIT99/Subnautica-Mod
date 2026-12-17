"""Reads the Crater out of an installed copy of Subnautica: its ground, its biomes, its flora, its ores.

    python scripts/make-crater-map.py --game "E:/SteamLibrary/steamapps/common/Subnautica"
    python scripts/make-crater-map.py --check     # hold the shipped map against the wiki, no game needed

The map used to be traced off two pictures on the wiki, one height every 32 metres, with noise
added to hide how coarse that was. The noise is what a player saw: ground that was uneven
everywhere and flat nowhere. The game ships its own terrain as voxels of one metre, so the plateaus,
dunes and slopes are measured now and nothing is added to them.

The game is only read. What it writes is derived data, so nobody needs the game to build the mod:

    src/main/resources/com/subnautica/world/crater/
        biomes.txt            1024 x 1024 cells of 4 m, one letter each (the game's biomeMap.bin)
        floor.txt             512 x 512 cells of 8 m, the seabed in metres from the sea
        island-top.txt        the same grid: the top of what floats over the seabed
        island-thickness.txt  and how thick it is there, 0 where nothing floats
        overhangs.txt         columns of 4 m that one height cannot describe: arches, ledges, grottoes
        leviathans.txt        where the game puts each leviathan: it places them by hand, one by one
    scripts/crater/game-density.json
        plants and ores per 16 x 16 m of ground in each biome, and each creature's share of the
        biome's life, which make-crater-biomes.py plants and spawns by

All grids cover x and z from -2048 to 2048 with north up, the game's own frame: x east, z north.
Minecraft's z runs south, so row 0 is Minecraft's most negative z and CraterMap reads it as it lies.

The game's formats, all under StreamingAssets/SNUnmanagedData:

- ``Build18/CompiledOctreesCache``: batches of 160 m, each 5 x 5 x 5 octrees of 32 m. A node is
  type, density and a 16-bit index of its first child; children run x, y, z from the slowest. A
  node is solid from density 126, or where density is 0 and it has a type.
- ``Build18/biomeMap.bin``: a byte per 4 m, indexed [z][x], into ``biomes.csv``.
- ``Build18/CellsCache``: every placed object as protobuf: a cell's root with its position, then
  objects with a class id and a position relative to it. ``EntitySlotsPlaceholder`` objects hold the
  slots ores and creatures spawn in, each with the kind of place it is. ``prefabs.db`` turns a class id into a prefab's path.
- ``resources.assets``: the text ``EntityDistributions``, the chance of each ore and creature in each
  kind of slot, and scripts/crater/game-places.json what each kind is called in the game's
  code (its enum ``BiomeType``), which of our biomes that is, and whether it is ground, wall or water.
"""

from __future__ import annotations

import argparse
import collections
import json
import math
import os
import pathlib
import re
import statistics
import struct
import sys
from concurrent.futures import ProcessPoolExecutor

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/com/subnautica/world/crater"
DENSITY = ROOT / "scripts/crater/game-density.json"
PLACES = ROOT / "scripts/crater/game-places.json"
WIKI = ROOT.parent / "Resources/Wiki/articles"

HALF = 2048
BIOME_CELL = 4
DEPTH_CELL = 8
CELLS = 2 * HALF // BIOME_CELL

BATCH = 160
TREE = 32
WORLD_BOTTOM = -3040

# biomes.csv, in its order, as the letters CraterBiome knows.
LETTERS = ["S", "K", "G", "U", "F", "Z", "A", ".", ".", ".", "C", ".", "P", "D", "N", "M", "T", "B", "R"]
# Places the wiki describes and the game's slots name, but its biome map does not draw: the letter
# each gets, the one it is cut out of, and how much of the slots round a spot must be its own.
WITHIN = {"crash_zone_mesas": ("E", "C", 0.4), "crash_zone_trench": ("H", "C", 0.5)}

# The Dense Kelp Forest has no slots of its own. It is where the game's thickets of creepvine stand
# closest: this many in 80 x 80 m, which is the densest fifth of the forest.
DENSE_KELP = re.compile(r"Coral_reef_kelp_dense", re.I)
DENSE_KELP_COUNT = 20

PART_OF = {"dense_kelp_forest": "kelp_forest", "blood_kelp_trench": "blood_kelp_zone"}

BIOMES = {"S": "safe_shallows", "K": "kelp_forest", "G": "grassy_plateaus", "U": "underwater_islands", "F": "mushroom_forest", "Z": "bulb_zone",
          "A": "grand_reef", "C": "crash_zone", "P": "sparse_reef", "D": "dunes", "B": "blood_kelp_zone", "M": "mountains", "T": "sea_treaders_path",
          "R": "crag_field", "N": "blood_kelp_trench", "Q": "dense_kelp_forest", "E": "crash_zone_mesas", "H": "crash_zone_trench"}

# Past the Crater's rim the game has no ground at all and cuts its world off at 1 120 m. A level
# floor a little below that keeps the drop a drop.
ABYSS = -1200
ABYSS_DROP_PER_CELL = 37

# Where the Floating Island hangs, in the game's x and z. The Underwater Islands are a biome.
FLOATING_ISLAND = (-1050, -450, -1350, -800)
# What ends over this much open water floats, unless it is as thick as only the ground is, or lies as
# deep as the seabed does round there: then the water under it is a cave.
FLOATING_GAP = 24
GROUND_THICKNESS = 150
LOWEST_ISLAND_TOP = {"U": -430, "floating": -30}
# An arch or a boulder on stilts: thinner than this with open water under it. As one height per
# column it would be a wall, so the ground under it is used.
ARCH_THICKNESS = 10
ARCH_GAP = (5, 25)

# Arches, ledges and grottoes: open water under rock that is thinner than this and no deeper under
# the top of it all than this. Thicker, and it is a cave, which make-crater-caves.py lays out.
ROOF = 25
OVERHANG_DEPTH = 85
# Fewer columns than this is a nook a diver would not fit in.
SMALLEST_FORMATION = 10
# Rock and water thinner than these slip between the generator's samples, which are eight blocks apart:
# rock is thickened to it, a slit is closed.
THINNEST_ROCK = 8
THINNEST_WATER = 6
# How far round a formation its real shape is used outright, and over how many columns more it fades
# into the smoothed seabed.
FORMATION_MARGIN = 2
FORMATION_FADE = 3
# A column beside a formation that is this close to the smoothed seabed is left to it: the real one
# differs by pebbles, which are what the smoothing is there to take out.
NEAR_ENOUGH = 5

# The mod's plant for each prefab, by the name the game gives the prefab's class in its own language
# file. Prefabs the game leaves unnamed are scenery and are not counted.
PLANTS = {
    "acid_mushroom": r"Coral_reef_purple_mushrooms", "blue_palm": r"coral_reef_plant_small_01", "veined_nettle": r"Coral_reef_purple_fan",
    "ribbon_weed": r"Coral_reef_purple_tentacle_plant", "spotted_reeds": r"Coral_reef_green_reeds", "brain_coral": r"Coral_reef_brain_coral",
    "coral_shell_plate": r"Coral_reef_shell_\d", "table_coral": r"Coral_reef_jeweled_disk_(red|purple|blue)", "green_table_coral": r"Coral_reef_jeweled_disk_green",
    "kelp_frond": r"Coral_reef_kelp_(0|dense|young)", "membrain_tree": r"Coral_reef_MembraneTree|MembraneTree", "tiger_plant": r"Coral_reef_Spike_Plant",
    "furled_papyrus": r"coral_reef_plant_middle_10", "redwort": r"coral_reef_plant_middle_05", "violet_beau": r"coral_reef_plant_middle_03",
    "regress_shell": r"coral_reef_plant_middle_07", "rouge_cradle": r"coral_reef_plant_middle_04", "spiked_horn_grass": r"coral_reef_plant_middle_08",
    "spotted_dockleaf": r"coral_reef_plant_middle_09", "cave_bush": r"coral_reef_plant_middle_12", "eye_stalk": r"coral_reef_plant_middle_01",
    "ghost_weed": r"coral_reef_plant_middle_02_Light", "sea_crown": r"Coral_reef_sea_crown", "gabes_feather": r"Coral_reef_Gabe", "gel_sack": r"Coral_reef_jelly_plant",
    "deep_shroom": r"coral_reef_blood_mushrooms", "bloodvine": r"Coral_reef_Kelp_blood", "bloodroot": r"Coral_reef_cave_root", "tree_leech": r"Coral_reef_barnacle_suckers",
    "pygmy_fan": r"Coral_reef_small_blue_fans", "glow_bulb": r"Coral_reef_koosh_bush", "earthen_coral_tubes": r"coral_reef_brown_coral_tubes",
    "jordis_tung": r"Coral_reef_blue_coral_tubes", "giant_coral_tubes": r"Coral_reef_shell_tunnel", "anchor_pods": r"floating_stones",
    "tree_mushroom": r"Coral_reef_tree_mushrooms_0", "jellyshroom": r"Crab_snake_mushrooms", "pyrocoral": r"lost_river_pillar",
    "brine_lily": r"lost_river_plant_02", "crab_claw_kelp": r"lost_river_plant_01", "drooping_stingers": r"coral_reef_Hanging_Stinger",
    "speckled_rattler": r"land_plant_small_02", "voxel_shrub": r"land_plant_small_01", "pink_cap": r"land_plant_small_03", "ming_plant": r"land_plant_middle_04",
    "fern_palm": r"land_plant_middle_03", "jaffa_cup": r"land_plant_middle_05", "bulbo_tree": r"land_plant_middle_01", "lantern_tree": r"farming_plant_03",
    "marblemelon_plant": r"farming_plant_01",
}
CREATURES = {
    "peeper": "Peeper", "bladderfish": "BladderFish", "boomerang": "Boomerang(FishSchool)?", "holefish": "HoleFish", "hoverfish": "HoverFish", "reginald": "Reginald",
    "eyeye": "Eyeye", "rockgrub": "RockGrub", "bleeder": "Bleeder", "stalker": "Stalker", "mesmer": "Mesmer", "ampeel": "Shocker", "crabsnake": "CrabSnake",
    "sandshark": "SandShark", "biter": "Biter", "blighter": "Biter_02", "cave_crawler": "CaveCrawler", "blood_crawler": "CaveCrawler_03", "boneshark": "BoneShark",
    "crabsquid": "CrabSquid", "lava_larva": "LavaLarva", "lava_lizard": "LavaLizard",
}
ORES = {
    "limestone_outcrop": "limestone", "sandstone_outcrop": "sandstone", "shale_outcrop": "shale", "quartz_deposit": "quartz", "salt_deposit": "salt",
    "magnetite_deposit": "magnetite", "ruby_deposit": "ruby|aluminum.*", "nickel_ore_deposit": "nickel", "crystalline_sulfur_deposit": "sulphurcrystal",
    "kyanite_deposit": "kyanite", "uraninite_crystal_deposit": "uraninitecrystal", "metal_salvage_scrap": r"metal\d",
}
# The leviathans, by the name of the prefab the game places. They are put down one at a time, not
# spawned from slots, and one that is killed does not come back.
LEVIATHANS = {"ReaperLeviathan": "reaper_leviathan", "GhostLeviathan": "ghost_leviathan", "GhostLeviathanJuvenile": "ghost_leviathan_juvenile",
              "SeaDragon": "sea_dragon_leviathan", "SeaTreader": "sea_treader_leviathan", "Reefback": "reefback_leviathan",
              "ReefbackBaby": "reefback_leviathan_baby"}

# An object this close to the column's ground stands on it; the rest are in caves.
ON_THE_GROUND = 12


# --- Reading the game ----------------------------------------------------------------------------

def batch_columns(path: str):
    """Which of a batch's columns are solid where, one column every 4 m: [x][y][z]."""
    import numpy as np
    data = pathlib.Path(path).read_bytes()
    step, side = BIOME_CELL, BATCH // BIOME_CELL
    solid = np.zeros((side, BATCH, side), bool)
    trees, starts, at, count = [], [], 4, 0
    for _ in range(125):
        size = struct.unpack_from("<H", data, at)[0]
        trees.append(np.frombuffer(data, np.uint8, 4 * size, at + 2).reshape(-1, 4))
        starts.append(count)
        at += 2 + 4 * size
        count += size
    nodes = np.concatenate(trees)
    kind, density, child = nodes[:, 0], nodes[:, 1], nodes[:, 2].astype(int) | nodes[:, 3].astype(int) << 8
    index = np.arange(125)
    x, y, z = index // 25 * TREE, index // 5 % 5 * TREE, index % 5 * TREE
    base = np.array(starts)
    node, size = base.copy(), TREE

    def first(v):
        return -(-(v - step // 2) // step)

    while len(node):
        leaf = child[node] == 0
        filled = leaf & np.where(density[node] == 0, kind[node] > 0, density[node] >= 126)
        for a, b, c in zip(x[filled], y[filled], z[filled]):
            solid[first(a):first(a + size), b:b + size, first(c):first(c + size)] = True
        if size == 1:
            break
        keep, half, octant = ~leaf, size // 2, np.arange(8)
        node = (child[node[keep]] + base[keep])[:, None] + octant
        base = np.repeat(base[keep], 8)
        x = (x[keep][:, None] + (octant // 4) * half).ravel()
        y = (y[keep][:, None] + (octant // 2 % 2) * half).ravel()
        z = (z[keep][:, None] + (octant % 2) * half).ravel()
        node, size = node.ravel(), half
        # Only the nodes a sampled column passes through, or a batch has millions.
        sampled = (first(x) < first(x + size)) & (first(z) < first(z + size))
        node, base, x, y, z = node[sampled], base[sampled], x[sampled], y[sampled], z[sampled]
    return solid


def column_runs(job) -> list[tuple[int, int, int, int]]:
    """Every solid stretch of the columns of one stack of batches: i, k, bottom, top."""
    import numpy as np
    folder, bx, bz, heights = job
    side = BATCH // BIOME_CELL
    stack = np.zeros((side, 20 * BATCH, side), bool)
    for by in heights:
        path = f"{folder}/compiled-batch-{bx}-{by}-{bz}.optoctrees"
        # A handful outside the Crater are shorter than 125 empty trees; there is nothing in them.
        if by < 20 and os.path.getsize(path) > 754:
            stack[:, by * BATCH:(by + 1) * BATCH, :] = batch_columns(path)
    runs = []
    for i in range(side):
        for k in range(side):
            edges = np.diff(np.concatenate(([0], stack[i, :, k].astype(np.int8), [0])))
            for low, high in zip(np.where(edges == 1)[0], np.where(edges == -1)[0]):
                runs.append((bx * side + i, bz * side + k, int(low) + WORLD_BOTTOM, int(high) + WORLD_BOTTOM))
    return runs


def read_runs(build: pathlib.Path) -> dict[tuple[int, int], list[tuple[int, int]]]:
    folder = build / "CompiledOctreesCache"
    stacks = collections.defaultdict(list)
    for name in os.listdir(folder):
        found = re.fullmatch(r"compiled-batch-(\d+)-(\d+)-(\d+)\.optoctrees", name)
        if found and int(found[1]) <= 25 and int(found[3]) <= 25:
            stacks[int(found[1]), int(found[3])].append(int(found[2]))
    columns = collections.defaultdict(list)
    with ProcessPoolExecutor() as pool:
        for runs in pool.map(column_runs, [(str(folder), bx, bz, ys) for (bx, bz), ys in sorted(stacks.items())], chunksize=4):
            for i, k, low, high in runs:
                if i < CELLS and k < CELLS:
                    columns[i, k].append((low, high))
    return columns


ID = rb"([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})"
XYZ = rb"\x0a\x0f\x0d(.{4})\x15(.{4})\x1d(.{4})"
OBJECT = re.compile(rb"2\x24" + ID + rb":\x24" + ID + rb"(?:B\x24" + ID + rb")?H.{0,14}?UnityEngine\.Transform.{0,6}?" + XYZ, re.S)
SLOT = re.compile(rb"\x08\x01\x10(.[\x00-\x7f]?)\x18.\x25(.{4})\x2a\x0f\x0d(.{4})\x15(.{4})\x1d(.{4})", re.S)
CELL_ROOT = b"55d7ab35-de97-4d95-af6c-ac8d03bb54ca"


def floats(parts) -> list[float]:
    return [struct.unpack("<f", p)[0] for p in parts]


def read_objects(build: pathlib.Path):
    """Every placed object and every slot: ("object", class id, 1, x, y, z) or ("slot", kind, weight, x, y, z).

    A slot's weight is one over its density: the game divides every chance by it, so that a spot with
    ten slots close together holds no more than a spot with one."""
    for path in sorted((build / "CellsCache").glob("baked-batch-cells-*.bin")):
        data = path.read_bytes()
        found = sorted([(m.start(), False, m) for m in OBJECT.finditer(data)] + [(m.start(), True, m) for m in SLOT.finditer(data)], key=lambda f: f[0])
        root = root_id = here = None
        for _, slot, m in found:
            if slot:
                if here:
                    raw = m[1]
                    kind = raw[0] if raw[0] < 128 else raw[0] & 127 | raw[1] << 7
                    density, *offset = floats(m.groups()[1:])
                    yield ("slot", kind, 1 / max(density, 1.0), *(a + b for a, b in zip(here, offset)))
                continue
            own, cls, parent, *where = m.groups()
            if cls == CELL_ROOT:
                root, root_id, here = floats(where), own, None
            elif root and parent == root_id:
                here = [a + b for a, b in zip(root, floats(where))]
                yield ("object", cls.decode(), 1, *here)


def read_prefabs(data: bytes) -> dict[str, str]:
    at, names = 4, {}

    def text() -> str:
        nonlocal at
        size = shift = 0
        while True:
            byte = data[at]
            at += 1
            size |= (byte & 127) << shift
            shift += 7
            if byte < 128:
                break
        at += size
        return data[at - size:at].decode()

    for _ in range(struct.unpack_from("<i", data)[0]):
        key = text()
        names[key] = text()
    return names


def read_chances(assets: bytes, wanted: dict[str, str]) -> dict[str, dict[int, float]]:
    """How many of each thing a slot of each kind holds on average."""
    at = assets.index(b"EntityDistributions") + 20
    size = struct.unpack_from("<i", assets, at)[0]
    text = re.sub(r",(\s*[}\]])", r"\1", re.sub(r"//[^\n]*", "", assets[at + 4:at + 4 + size].decode()))
    chances: dict[str, dict[int, float]] = collections.defaultdict(lambda: collections.defaultdict(float))
    for entry in json.loads(text).values():
        # The small nodes only: "drillable" deposits are another thing, taken by a Prawn Suit.
        if "drillable" in entry["prefabPath"]:
            continue
        name = pathlib.PurePosixPath(entry["prefabPath"]).stem
        for thing, pattern in wanted.items():
            if re.fullmatch(pattern, name, re.I):
                for row in entry["distribution"]:
                    chances[thing][row["biome"]] += row["probability"] * row["count"]
    return chances


# --- Turning it into the map ---------------------------------------------------------------------

def split_column(runs: list[tuple[int, int]], lowest_island: float) -> tuple[float, float, float]:
    """A column's ground, and the top and thickness of whatever floats over it."""
    runs = sorted(runs, key=lambda r: -r[1])
    top = runs[0][1]
    if top > lowest_island:
        for (low, high), (_, below) in zip(runs, runs[1:]):
            if high - low >= GROUND_THICKNESS:
                break
            if low - below >= FLOATING_GAP:
                return below, top, top - low
        return top, math.nan, 0
    for n, (low, high) in enumerate(runs[:-1]):
        gap = low - runs[n + 1][1]
        if high - low >= ARCH_THICKNESS or not ARCH_GAP[0] <= gap <= ARCH_GAP[1]:
            return high, math.nan, 0
    return runs[-1][1], math.nan, 0


def neighbours(grid, reach=1):
    import numpy as np
    padded = np.pad(grid, reach, mode="edge")
    n, m = grid.shape
    return np.stack([padded[a:a + n, b:b + m] for a in range(2 * reach + 1) for b in range(2 * reach + 1)])


def smooth(grid):
    """Takes out what is smaller than a hillock and leaves edges standing: a median, then one soft blur.

    The voxels carry every pebble and coral stump, and at a block to the metre those are steps
    under a diver's feet. A median drops a lone bump outright where a mean would spread it, and
    keeps the lip of a plateau where a mean would round it off.
    """
    import numpy as np
    grid = np.median(neighbours(grid, 2), axis=0)
    weights = np.array([1, 2, 1, 2, 4, 2, 1, 2, 1]) / 16
    return np.tensordot(weights, neighbours(grid), axes=1)


def level(grid):
    """Makes plains of what is nearly one: a cell moves towards those around it that are nearly as high.

    Two passes over 24 m either way. Cells more than a few metres apart barely pull on each other, so a
    cliff, a plateau's lip and a dune's long flank stay where the game has them while the bumps
    between them go.
    """
    import numpy as np
    reach = 3
    for _ in range(2):
        around = neighbours(grid, reach)
        offsets = np.array([a * a + b * b for a in range(-reach, reach + 1) for b in range(-reach, reach + 1)])
        near = np.exp(-offsets / (2 * 2.0 ** 2))[:, None, None] * np.exp(-((around - grid) ** 2) / (2 * 4.0 ** 2))
        near = np.where(np.isnan(around), 0, near)
        with np.errstate(invalid="ignore"):
            grid = np.where(np.isnan(grid), grid, (near * np.nan_to_num(around)).sum(axis=0) / near.sum(axis=0))
    return grid


def roof_over(grid):
    """Closes the seabed over the Deep Grand Reef and the Deep Sparse Reef.

    The game has great holes there, and one height a column sees the cave's floor through them.
    CraterCaves carves those caves itself, with a mouth at every entrance the wiki lists, and needs
    rock to carve: so over them the ground is drawn across from round about, and kept clear of the cave.
    """
    import numpy as np
    n = grid.shape[0]
    centre = np.arange(n) * DEPTH_CELL + DEPTH_CELL / 2 - HALF
    x, z = np.meshgrid(centre, -centre)
    hole = np.zeros(grid.shape, bool)
    lowest = np.full(grid.shape, -np.inf)
    for line in (OUT / "caves.txt").read_text(encoding="utf-8").splitlines():
        kind, biome, *rest = line.split()
        if kind == "chamber" and biome in ("deep_grand_reef", "deep_sparse_reef"):
            cx, depth, cz, rx, ry, rz = map(float, rest)
            # A chamber's wall wanders by up to 0.3 of its height, at most 14 m; see CraterCaves.
            ceiling = -(depth - ry - min(14.0, 0.3 * ry) - 10)
            over = ((x - cx) / (rx + 16)) ** 2 + ((z - cz) / (rz + 16)) ** 2 < 1
            lowest = np.where(over, np.maximum(lowest, ceiling), lowest)
            hole |= over & (grid < ceiling)
    closed = spread(np.where(hole, np.nan, grid), 24)
    return np.where(hole, np.maximum(closed, lowest), grid)


def fall_away(grid):
    """Outside the Crater: the highest cone that any cell of the rim throws, down to the abyss."""
    import numpy as np
    reach = math.ceil((-ABYSS + 150) / ABYSS_DROP_PER_CELL)
    rim = np.pad(np.where(np.isnan(grid), -np.inf, grid), reach, constant_values=-np.inf)
    n, m = grid.shape
    outside = np.full(grid.shape, float(ABYSS))
    for a in range(-reach, reach + 1):
        for b in range(-reach, reach + 1):
            away = math.hypot(a, b)
            if away <= reach:
                np.maximum(outside, rim[reach + a:reach + a + n, reach + b:reach + b + m] - ABYSS_DROP_PER_CELL * away, out=outside)
    return np.where(np.isnan(grid), outside, grid)


def halve(grid):
    return (grid[::2, ::2] + grid[1::2, ::2] + grid[::2, 1::2] + grid[1::2, 1::2]) / 4


def spread(grid, steps):
    """Fills unknown cells from known neighbours, a ring a step."""
    import numpy as np
    import warnings
    for _ in range(steps):
        with warnings.catch_warnings():
            warnings.simplefilter("ignore", RuntimeWarning)
            around = np.nanmean(neighbours(grid), axis=0)
        grid = np.where(np.isnan(grid), around, grid)
    return grid


def find_overhangs(runs, usable) -> dict[tuple[int, int], list[tuple[int, int]]]:
    """The stretches of water under arches and ledges, by column, for every formation big enough.

    Stretches in neighbouring columns belong together where they overlap. A formation counts only if
    the sea reaches it from the side: a bubble in the rock is not something to swim through.
    """
    gaps = {}
    top = {cell: max(high for _, high in column) for cell, column in runs.items()}
    for cell, column in runs.items():
        if not usable(cell, top[cell]):
            continue
        column = sorted(column, key=lambda r: -r[1])
        found = []
        for (low, high), (_, below) in zip(column, column[1:]):
            if high - low > ROOF or column[0][1] - low > OVERHANG_DEPTH:
                break
            if low - below >= THINNEST_WATER:
                found.append((below, low))
        if found:
            gaps[cell] = found

    parent = {(cell, n): (cell, n) for cell, found in gaps.items() for n in range(len(found))}

    def root(node):
        while parent[node] != node:
            parent[node] = parent[parent[node]]
            node = parent[node]
        return node

    open_to_sea = set()
    for node in parent:
        (i, k), n = node
        low, high = gaps[i, k][n]
        for near in ((i + 1, k), (i, k + 1), (i - 1, k), (i, k - 1)):
            if top.get(near, high) <= high - 4:
                open_to_sea.add(node)
            for m, (a, b) in enumerate(gaps.get(near, ())):
                if min(high, b) - max(low, a) >= 4:
                    parent[root(node)] = root((near, m))
    formations = collections.defaultdict(list)
    for node in parent:
        formations[root(node)].append(node)
    kept = collections.defaultdict(list)
    for nodes in formations.values():
        if len(nodes) >= SMALLEST_FORMATION and any(node in open_to_sea for node in nodes):
            for cell, n in nodes:
                kept[cell].append(gaps[cell][n])
    return kept


def shape_overhangs(runs, gaps, floor) -> dict[tuple[int, int], tuple[float, list[int]]]:
    """Each column of a formation and round it: how far it counts, and its solid stretches from the top.

    A stretch is its upper and lower end; the last has no lower end and goes on down. The voxels are
    blurred over a column either way first, or an arch is a stack of four-metre posts.
    """
    import numpy as np
    weight = {}
    reach = FORMATION_MARGIN + FORMATION_FADE
    for i, k in gaps:
        for a in range(-reach, reach + 1):
            for b in range(-reach, reach + 1):
                fade = max(0.0, math.hypot(a, b) - FORMATION_MARGIN) / (FORMATION_FADE + 1)
                if fade < 1 and (i + a, k + b) in runs:
                    weight[i + a, k + b] = max(weight.get((i + a, k + b), 0), 1 - fade)

    def solid(cell, low, size):
        """A column as the formation leaves it: filled, but for its top and the water that was kept."""
        column = np.zeros(size, np.float32)
        if cell in runs:
            column[:max(0, max(high for _, high in runs[cell]) - low)] = 1
            for a, b in gaps.get(cell, ()):
                column[max(0, a - low):max(0, b - low)] = 0
        return column

    shapes = {}
    soft = np.array([1, 2, 3, 2, 1]) / 9
    for (i, k), share in weight.items():
        around = [(i + a, k + b) for a in (-1, 0, 1) for b in (-1, 0, 1)]
        near = [high for cell in around if cell in runs for _, high in runs[cell]]
        bottom = min([a for cell in around for a, _ in gaps.get(cell, ())] + [max(near) - 40, max(h for _, h in runs[i, k]) - 8]) - 40
        size = max(near) - bottom + 10
        column = sum(w * solid(cell, bottom, size) for w, cell in zip((1, 2, 1, 2, 4, 2, 1, 2, 1), around)) / 16
        filled = np.convolve(np.pad(column, 2, mode="edge"), soft, mode="valid") > 0.5
        edges = np.flatnonzero(np.diff(filled.astype(np.int8)))
        # From the top down: an upper end, a lower end, the next upper end.
        ends = [int(e) + 1 + bottom for e in edges[::-1]]
        if len(ends) % 2 == 0:
            continue
        ends = tidy(ends)
        if len(ends) > 1 or abs(ends[0] - floor[(CELLS - 1 - k) // 2, i // 2]) > NEAR_ENOUGH:
            shapes[i, k] = (share, ends)
    return shapes


def tidy(ends: list[int]) -> list[int]:
    """Closes slits and thickens slivers, so that what is left survives samples eight blocks apart."""
    while len(ends) > 1:
        for n in range(1, len(ends), 2):
            if ends[n] - ends[n + 1] < THINNEST_WATER:
                del ends[n:n + 2]
                break
            if ends[n - 1] - ends[n] < 3:
                del ends[n - 1:n + 1]
                break
            if ends[n - 1] - ends[n] < THINNEST_ROCK:
                ends[n] = ends[n - 1] - THINNEST_ROCK
                break
        else:
            return ends
    return ends


def build_map(runs, zones):
    """zones is the biome map with north up, as everything returned is."""
    import numpy as np
    ground = np.full((CELLS, CELLS), np.nan)
    island = np.full((CELLS, CELLS), np.nan)
    thick = np.zeros((CELLS, CELLS))
    x0, x1, z0, z1 = FLOATING_ISLAND
    for (i, k), column in runs.items():
        j = CELLS - 1 - k
        x, z = i * BIOME_CELL - HALF, k * BIOME_CELL - HALF
        ground[j, i], island[j, i], thick[j, i] = split_column(
            column, LOWEST_ISLAND_TOP["U"] if zones[j, i] == "U" else LOWEST_ISLAND_TOP["floating"] if x0 < x < x1 and z0 < z < z1 else math.inf)
    outside = (zones == ".") | np.isnan(ground) | (ground < -1000)
    letters = np.where(np.isnan(ground), ".", zones)
    ground[outside] = np.nan

    floor = halve(smooth(spread(ground, 6)))
    floor[halve(outside.astype(float)) > 0.5] = np.nan
    floor = fall_away(level(roof_over(floor)))

    # The island's top runs on past its edge and the thickness falls to nothing there, so an edge
    # tapers instead of ending in a wall down to the seabed.
    top = np.nan_to_num(spread(island, 8), nan=0.0)
    thickness = halve(smooth(thick))

    # Not where something floats, which has layers of its own, nor where the seabed was closed over a cave.
    apart = neighbours(thickness, 2).max(axis=0) > 0
    apart |= np.abs(roof_over(np.nan_to_num(halve(smooth(spread(ground, 6))), nan=ABYSS)) - np.nan_to_num(halve(smooth(spread(ground, 6))), nan=ABYSS)) > 1

    def usable(cell, height) -> bool:
        i, j = cell[0], CELLS - 1 - cell[1]
        return not outside[j, i] and not apart[j // 2, i // 2] and height > -900

    overhangs = shape_overhangs(runs, find_overhangs(runs, usable), floor)
    return letters, floor, halve(smooth(top)), thickness, overhangs


def draw_within(objects, places, prefabs, zones) -> None:
    """Cuts the places the biome map leaves out of the zones they lie in, by the slots found there."""
    import numpy as np
    block = 16
    n = 2 * HALF // block
    total = np.zeros((n, n))
    own = {biome: np.zeros((n, n)) for biome in WITHIN}
    thickets = np.zeros((n, n))
    open_water = set(BIOMES.values())
    for sort, what, _, x, _, z in objects:
        i, j = int((x + HALF) // block), n - 1 - int((z + HALF) // block)
        if sort == "object" and 0 <= i < n and 0 <= j < n and DENSE_KELP.match(pathlib.PurePosixPath(prefabs.get(what, "")).stem):
            thickets[j, i] += 1
        if sort == "slot" and what in places and places[what][1] in open_water and places[what][2] != "water" and 0 <= i < n and 0 <= j < n:
            total[j, i] += 1
            if places[what][1] in own:
                own[places[what][1]][j, i] += 1

    def cut(inside, letter: str, around: str) -> None:
        cells = np.kron(inside, np.ones((block // BIOME_CELL, block // BIOME_CELL), bool))
        zones[cells & (zones == around)] = letter

    # Counted over 80 m, or a place is as ragged as its slots are scattered.
    for biome, (letter, around, share) in WITHIN.items():
        cut(neighbours(own[biome], 2).sum(axis=0) > share * np.maximum(1, neighbours(total, 2).sum(axis=0)), letter, around)
    cut(neighbours(thickets, 2).sum(axis=0) >= DENSE_KELP_COUNT, "Q", "K")


def densities(objects, places, prefabs, ores, creatures, zones, surface) -> dict:
    """What grows, lies and lives in each biome: plants and ores per 16 x 16 m, creatures by number."""
    def zone(x: float, z: float) -> str | None:
        i, k = int((x + HALF) // BIOME_CELL), int((z + HALF) // BIOME_CELL)
        return BIOMES.get(str(zones[CELLS - 1 - k, i])) if 0 <= i < CELLS and 0 <= k < CELLS else None

    patterns = {plant: re.compile(pattern, re.I) for plant, pattern in PLANTS.items()}
    plant_of = {}
    for cls, path in prefabs.items():
        name = pathlib.PurePosixPath(path).stem
        plant_of[cls] = next((plant for plant, p in patterns.items() if p.match(name)), None)

    creature_of = {cls: next((c for c, p in CREATURES.items() if re.fullmatch(p, pathlib.PurePosixPath(path).stem, re.I)), None)
                   for cls, path in prefabs.items() if "/Creatures/" in path}

    plants, slots = [], collections.Counter()
    # Which biome the slots round a point belong to, by 16 m cubes: a cave has no map to look it up on.
    around: dict[tuple, collections.Counter] = collections.defaultdict(collections.Counter)
    for sort, what, weight, x, y, z in objects:
        if sort == "object":
            thing = plant_of.get(what) or creature_of.get(what)
            if thing:
                plants.append((thing, x, y, z))
        elif what in places:
            # A slot's kind names its biome, and better than the map does: along a border the map would
            # put a neighbour's hunters into the Safe Shallows. Only the parts the kinds leave out
            # are told apart by where they are.
            biome = places[what][1]
            if PART_OF.get(zone(x, z)) == biome:
                biome = zone(x, z)
            slots[biome, what] += weight
            around[int(x // 16), int(y // 16), int(z // 16)][biome] += 1

    grown: dict[str, collections.Counter] = collections.defaultdict(collections.Counter)
    for plant, x, y, z in plants:
        i, k = int((x + HALF) // BIOME_CELL), int((z + HALF) // BIOME_CELL)
        if not (0 <= i < CELLS and 0 <= k < CELLS):
            continue
        biome = zone(x, z)
        if y > 0:
            biome = "crash_zone_spit" if biome in ("crash_zone", "crash_zone_trench") else "floating_island" if z < 0 else "mountain_island"
        elif abs(y - surface.get((i, k), 1e9)) > ON_THE_GROUND:
            near = collections.Counter()
            for a in (-1, 0, 1):
                for b in (-1, 0, 1):
                    for c in (-1, 0, 1):
                        near.update(around.get((int(x // 16) + a, int(y // 16) + b, int(z // 16) + c), {}))
            biome = near.most_common(1)[0][0] if near else None
        if biome:
            grown[biome][plant] += 1

    ground = collections.Counter()
    for (biome, kind), count in slots.items():
        if places[kind][2] == "ground":
            ground[biome] += count
    area = {biome: int((zones == letter).sum()) * BIOME_CELL ** 2 / 256 for letter, biome in BIOMES.items()}
    # The game spreads its slots evenly, so a cave's ground can be measured by how many it holds.
    per_chunk = sum(ground[biome] for biome in area) / sum(area.values())
    result = {}
    for biome in sorted({biome for biome, _ in slots}):
        size = area.get(biome) or max(1.0, ground[biome] / per_chunk)
        lying, living = {}, {}
        for ore, chance in ores.items():
            # Ours lie on the ground only. What the game hangs on walls is worth a quarter, so that
            # an ore it puts nowhere else, as it does kyanite, is still found.
            lying[ore] = sum(count * chance.get(kind, 0) * {"ground": 1, "wall": 0.25, "water": 0}[places[kind][2]]
                             for (where, kind), count in slots.items() if where == biome) / size
        for creature, chance in creatures.items():
            living[creature] = sum(count * chance.get(kind, 0) for (where, kind), count in slots.items() if where == biome)
        result[biome] = {"chunks": round(size), "plants": {n: round(c / size, 3) for n, c in sorted(grown[biome].items()) if n in PLANTS and c / size >= 0.005},
                         "ores": {n: round(v, 3) for n, v in sorted(lying.items()) if v >= 0.005},
                         "creatures": {n: round(v + grown[biome][n]) for n, v in sorted(living.items()) if v + grown[biome][n] >= 1}}
    return result


def build(game: pathlib.Path) -> None:
    import numpy as np
    data = game / "Subnautica_Data/StreamingAssets/SNUnmanagedData"
    world = data / "Build18"
    cells = np.frombuffer((world / "biomeMap.bin").read_bytes(), np.uint8)[:CELLS * CELLS].reshape(CELLS, CELLS)
    zones = np.array(LETTERS)[cells][::-1].copy()
    places = {int(kind): place for kind, place in json.loads(PLACES.read_text(encoding="utf-8")).items()}
    objects = list(read_objects(world))
    prefabs = read_prefabs((data / "prefabs.db").read_bytes())
    draw_within(objects, places, prefabs, zones)
    runs = read_runs(world)
    letters, floor, top, thickness, overhangs = build_map(runs, zones)
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / "biomes.txt").write_text("\n".join("".join(row) for row in letters) + "\n", encoding="utf-8", newline="\n")
    for name, grid in (("floor", floor), ("island-top", top), ("island-thickness", thickness)):
        # Half-metres: a gentle slope in whole metres is a staircase eight blocks deep.
        rows = [" ".join(f"{v:g}" for v in np.round(row * 2) / 2 + 0.0) for row in grid]
        (OUT / f"{name}.txt").write_text("\n".join(rows) + "\n", encoding="utf-8", newline="\n")
    lines = [f"{i} {CELLS - 1 - k} {share:.2g} " + " ".join(map(str, ends)) for (i, k), (share, ends) in sorted(overhangs.items())]
    (OUT / "overhangs.txt").write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    placed = sorted((LEVIATHANS[name], round(x), round(-y), round(z)) for sort, cls, _, x, y, z in objects
                    if sort == "object" and (name := pathlib.PurePosixPath(prefabs.get(cls, "")).stem) in LEVIATHANS and abs(x) < HALF and abs(z) < HALF)
    header = "# Where the game places each leviathan, written by scripts/make-crater-map.py.\n# species, then the game's x east, depth down and z north.\n"
    (OUT / "leviathans.txt").write_text(header + "".join(f"{species} {x} {depth} {z}\n" for species, x, depth, z in placed), encoding="utf-8", newline="\n")
    surface = {cell: max(high for _, high in column) for cell, column in runs.items()}
    assets = (game / "Subnautica_Data/resources.assets").read_bytes()
    measured = densities(objects, places, prefabs, read_chances(assets, ORES), read_chances(assets, CREATURES), zones, surface)
    DENSITY.write_text(json.dumps(measured, indent=1) + "\n", encoding="utf-8", newline="\n")
    print(f"{len(runs)} columns read; {int((thickness > 1).sum())} cells float; {sum(len(ends) > 1 for _, ends in overhangs.values())} columns overhang, {len(overhangs)} in all are shaped; {len(placed)} leviathans placed")


# --- The check -----------------------------------------------------------------------------------

def check() -> None:
    biomes = (OUT / "biomes.txt").read_text(encoding="utf-8").splitlines()
    floor = [[float(v) for v in row.split()] for row in (OUT / "floor.txt").read_text(encoding="utf-8").splitlines()]
    names = {"Dunes": "D", "Blood Kelp Zone": "B", "Mountains": "M", "Underwater Islands": "U", "Mushroom Forest": "F", "Bulb Zone": "Z",
             "Grassy Plateaus": "G", "Safe Shallows": "S", "Kelp Forest": "K", "Crash Zone": "C", "Crag Field": "R", "Grand Reef": "A",
             "Sparse Reef": "P", "Sea Treader's Path": "T"}
    text = (WIKI / "Crater Map.wiki").read_text(encoding="utf-8")
    hits = total = 0
    errors = []
    for x, y, z, site in re.findall(r"<nowiki>(-?\d+) (-?\d+) (-?\d+)</nowiki>\s*\n\|(.*)", text):
        x, y, z = int(x), int(y), int(z)
        wanted = [names[name] for name in re.findall(r"\[\[([^\]|]+)", site) if name in names]
        if not wanted or re.search("cave", site, re.I):
            continue
        total += 1
        here = biomes[int((HALF - z) // BIOME_CELL)][int((x + HALF) // BIOME_CELL)]
        # The article files a spot under the main biome; a part of one is in it.
        hits += {"N": "B", "Q": "K", "E": "C", "H": "C"}.get(here, here) == wanted[-1]
        errors.append(abs(floor[int((HALF - z) // DEPTH_CELL)][int((x + HALF) // DEPTH_CELL)] - y))
    errors.sort()
    print(f"biome at {hits} of {total} listed coordinates matches the wiki")
    print(f"seabed against the same coordinates' depth: median {statistics.median(errors):.0f} m, 80th percentile {errors[int(len(errors) * 0.8)]:.0f} m")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--game", type=pathlib.Path, help="the folder Subnautica is installed in")
    parser.add_argument("--check", action="store_true", help="only compare the shipped map with the wiki's coordinates")
    args = parser.parse_args()
    if not args.check:
        if args.game is None:
            sys.exit("--game is needed to read the map; --check works without it")
        build(args.game)
    check()


if __name__ == "__main__":
    main()
