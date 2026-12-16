"""Writes the ocean's density functions.

Kept as a script because these numbers are calibrated against a measurement, not chosen: the
seafloor test in SeafloorTests reports where the floor actually lands, and OFFSET is then solved
for from that. Editing the JSON by hand loses the arithmetic that justifies it.

One block of floor is about 0.00244 of density, which is the slope of the gradient below.
"""

from __future__ import annotations

import argparse
import json
import pathlib

DATA = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data/subnautica"
PATH = DATA / "worldgen/noise_settings/ocean.json"
DIMENSION_TYPE = DATA / "dimension_type/ocean.json"

# The sea sits at 63, where the Overworld's does, and the ocean runs 1024 blocks under it.
#
# It sat at 1024 for a while, with the world's floor at -48, because below y = -54 vanilla's
# generator fills open space with lava rather than with the settings' default_fluid: an ocean
# reaching -1024 was water down to -54 and lava under it. Lifting the column over that line fixed
# the water and broke every shader pack, which hard-code the Overworld's heights - a sea near 63,
# clouds at 192, height fog around 62 - and above a sea at 1024 drew clouds under the player and
# no haze. OceanChunkGenerator now replaces the lava rule instead, so the sea can sit where the
# packs, vanilla's Level#getSeaLevel() and every water-mob spawn rule already expect it.
SEA_LEVEL = 63

# How far the deepest water the gradient can cut lies under the sea. The terrain's shape is written
# against this span, so the calibration below holds whatever SEA_LEVEL is.
DEPTH = 1024

# At least this much solid ground under the deepest water, so the bottom of the map is rock rather
# than a surprise. The floor is then rounded down to a whole section, so there may be a little more.
BEDROCK_BELOW = 48

# What is left over the sea for islands and anything built above water, before the height is
# rounded up to a whole section.
HEADROOM = 208

# Minecraft's own limits: nothing may be built below -2032 or above 2032.
WORLD_BOTTOM_LIMIT = -2032
WORLD_CEILING = 2032


def section_floor(y: int) -> int:
    return y // 16 * 16


def section_ceil(y: int) -> int:
    return -(-y // 16) * 16


# Where the world itself begins and how tall it is. These have to match the dimension type, which
# is why this script writes both files: they were allowed to drift apart once and the terrain came
# out capped at the old range's top edge, which the survey reported as a seafloor 244 to 256
# blocks up.
WORLD_FLOOR = section_floor(SEA_LEVEL - DEPTH - BEDROCK_BELOW)
WORLD_HEIGHT = section_ceil(SEA_LEVEL + HEADROOM - WORLD_FLOOR)

# The gradient's own slope is 2.5 / 1024, but what the floor actually does per unit of offset is
# less, because the basin term is one-sided and bends the curve near the crossing. This is the
# measured figure: offset 0.527 moved the mean floor from -326 to -48, which is 278 blocks.
DENSITY_PER_BLOCK = 0.527 / 278

# Measurements, in order: offset 0 gave a mean of -326 with 0% land; 0.527 gave -48 with 41% land,
# which is a coastline rather than an ocean; 0.372 gave -119, and the shallow band still held only
# 6% of columns.
#
# That last result is the one that mattered. The shallow band is 60 blocks tall while the spread
# was over 200, so a narrow window could never hold much of a wide distribution, and "land" - open
# upwards - collected everything the rise produced. The fix is not another offset but a flatter
# shelf: SHELF and RELIEF are halved, which is also the right shape, since a shallows is a plateau
# with drop-offs rather than rolling hills.
OFFSET = 0.50
SHELF = 0.45
RELIEF = 0.20
# The basin term only touches columns the noise already pushes down, so it digs trenches without
# raising the shelf.
#
# It was written against minecraft:ridge first and did nothing at all: raising its factor from 9
# to 16 to 100 left the survey identical to the digit, which is how a term that is exactly zero
# announces itself. Swapping the noise to minecraft:continentalness made the same expression bite
# immediately - at 100 it dragged every column to the world floor. Whatever minecraft:ridge is in
# this registry, it is not a noise that varies here.
BASIN = 1.8

# Only where the noise is clearly negative. Without a threshold the term bit everywhere its noise
# dipped at all, which at a very low frequency was the whole survey: mean -1003, every column in
# the lava band. A trench should be somewhere you find, not the sea itself.
BASIN_THRESHOLD = 0.30


def noise(name: str, xz: float, y: float, scale: float) -> dict:
    return {"type": "minecraft:mul", "argument1": scale, "argument2": {"type": "minecraft:noise", "noise": name, "xz_scale": xz, "y_scale": y}}


def add(*parts: object) -> object:
    out = parts[0]
    for part in parts[1:]:
        out = {"type": "minecraft:add", "argument1": out, "argument2": part}
    return out


def gradient_floor() -> int:
    return SEA_LEVEL - DEPTH


def final_density() -> object:
    return add(
        {"type": "minecraft:y_clamped_gradient", "from_y": gradient_floor(), "to_y": SEA_LEVEL, "from_value": 1.5, "to_value": -1.0},
        OFFSET,
        noise("minecraft:continentalness", 0.08, 0.0, SHELF),
        noise("minecraft:erosion", 0.25, 0.0, RELIEF),
        # Only the negative half, so this digs basins where it is strong and leaves the shelf alone.
        {"type": "minecraft:mul", "argument1": BASIN,
         "argument2": {"type": "minecraft:min", "argument1": 0,
                       "argument2": {"type": "minecraft:add", "argument1": BASIN_THRESHOLD,
                                     "argument2": {"type": "minecraft:noise", "noise": "minecraft:continentalness", "xz_scale": 0.05, "y_scale": 0.0}}}},
        noise("minecraft:cave_entrance", 0.6, 0.6, 0.25),
    )


def geometry(depth: int) -> None:
    """Sets the whole vertical geometry from one number: how deep the ocean is under its sea.

    Everything else follows. The sea stays at SEA_LEVEL and the floor moves down, and the world's
    height grows with it. The terrain's shape is written against the span rather than against
    fixed heights, so a deeper ocean is the same ocean stretched - which is what "the same settings
    apart from the vertical bounds" has to mean for the benchmark to compare anything.
    """
    global DEPTH, WORLD_FLOOR, WORLD_HEIGHT
    DEPTH = depth
    WORLD_FLOOR = section_floor(SEA_LEVEL - DEPTH - BEDROCK_BELOW)
    WORLD_HEIGHT = section_ceil(SEA_LEVEL + HEADROOM - WORLD_FLOOR)
    if WORLD_FLOOR < WORLD_BOTTOM_LIMIT:
        deepest = SEA_LEVEL - BEDROCK_BELOW - WORLD_BOTTOM_LIMIT
        raise SystemExit(f"a {depth}-block ocean would reach below {WORLD_BOTTOM_LIMIT}; the deepest that fits is {deepest}")
    if WORLD_FLOOR + WORLD_HEIGHT > WORLD_CEILING:
        raise SystemExit(f"a {depth}-block ocean would build above {WORLD_CEILING}")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--depth", type=int, help="how far the sea floor's deepest point lies under sea level; default keeps what is shipped")
    depth = parser.parse_args().depth
    if depth is not None:
        geometry(depth)

    settings = json.loads(PATH.read_text(encoding="utf-8"))
    density = final_density()
    settings["sea_level"] = SEA_LEVEL
    settings["noise"]["min_y"] = WORLD_FLOOR
    settings["noise"]["height"] = WORLD_HEIGHT
    settings["noise_router"]["final_density"] = density
    settings["noise_router"]["initial_density_without_jaggedness"] = density
    # What picks the biome: 1 at the bottom of the water, -1 at the surface. It has to move with
    # the sea, or the ladder bands a range the ocean no longer occupies.
    settings["noise_router"]["depth"] = {"type": "minecraft:y_clamped_gradient", "from_y": gradient_floor(), "to_y": SEA_LEVEL, "from_value": 1.0, "to_value": -1.0}
    PATH.write_text(json.dumps(settings, indent=2) + "\n", encoding="utf-8")

    dimension = json.loads(DIMENSION_TYPE.read_text(encoding="utf-8"))
    dimension["min_y"] = WORLD_FLOOR
    dimension["height"] = WORLD_HEIGHT
    dimension["logical_height"] = WORLD_HEIGHT
    DIMENSION_TYPE.write_text(json.dumps(dimension, indent=2) + "\n", encoding="utf-8")

    print(f"sea level {SEA_LEVEL}, floor {WORLD_FLOOR}, height {WORLD_HEIGHT}, top {WORLD_FLOOR + WORLD_HEIGHT - 1}, {SEA_LEVEL - gradient_floor()} blocks of water")
    print(f"offset {OFFSET}, shelf {SHELF}, relief {RELIEF}, basin {BASIN}")


if __name__ == "__main__":
    main()
