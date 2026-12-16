"""Builds the Crater's map from two grids traced off the Subnautica wiki, and checks it.

The ocean dimension is not a generated world any more: it is the game's own Crater at one block to
the metre, centred on the origin. Its layout and its depths are data, read by
com.subnautica.world.crater.CraterMap from three files this script writes:

    src/main/resources/com/subnautica/world/crater/biomes.txt   256 x 256 cells of 16 m, one letter each
    src/main/resources/com/subnautica/world/crater/top.txt      128 x 128 cells of 32 m, metres from the sea
    src/main/resources/com/subnautica/world/crater/floor.txt    the same, but the seabed under anything floating

Where the traced grids came from (2026-12-16), so that the trace can be repeated or checked:

- traced-biomes.txt is "Subnautica Labelled Map Zones and Textures.png" from the wiki's Crater Map
  article, 2100 px square, classified colour by colour in the in-app browser. Prototype colours
  were taken from the middle of each labelled zone and from the 141 coordinates the article lists
  with a biome named; a cell is its pixels' majority vote, then smoothed twice. The pixel scale was
  fitted against those same coordinates: 1.97 m per pixel, the origin at pixel (1050, 1060).
- traced-elevation.txt is "Subnautica Heat Elevation Map.jpg" from the wiki's Crater article,
  3277 px square, read through its own colour bar: -500 m to +150 m, linear, 4.853 px per metre,
  with the blue-to-cyan half decoded by the ratio of green to blue so that the map's hill shading
  does not move a reading. Fitted against 69 coordinates with a known depth: 1.315 m per pixel,
  origin at (1618, 1630), median error 13 m. The map saturates at -500 m, which is why deeper
  ground is rebuilt below from each biome's canon depth range.

Both grids cover x and z from -2048 to 2048, north up, which is the game's own frame: x east, z
north. Minecraft's z runs south, so CraterMap mirrors z when it reads them.

Run without arguments to rebuild the three files; --check compares the result with the coordinates
the local wiki copy lists and prints how many land in the biome the wiki names, and how far the
seabed is from the depth it gives.
"""

from __future__ import annotations

import argparse
import math
import pathlib
import re
import statistics

ROOT = pathlib.Path(__file__).resolve().parent.parent
TRACE = ROOT / "scripts/crater"
OUT = ROOT / "src/main/resources/com/subnautica/world/crater"
WIKI = ROOT.parent / "Resources/Wiki/articles"

# The heat map's colour bar, as traced: index 0 is +150 m and each step is 8 m deeper.
ALPHABET = "!#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[]^_`abcdefghijklmnopqrstuvwxyz{|}~"
VOID = '"'

HALF = 2048
BIOME_CELL = 16
DEPTH_CELL = 32

# The letters of traced-biomes.txt. 'e' is the crater's outer slope, which the zone map draws as
# bare rock rather than as a biome; it is handed to whichever biome it borders. '.' is open ocean.
BIOME_LETTERS = {
    "S": "safe_shallows", "K": "kelp_forest", "G": "grassy_plateaus", "F": "mushroom_forest",
    "P": "sparse_reef", "A": "grand_reef", "B": "blood_kelp_zone", "D": "dunes", "M": "mountains",
    "U": "underwater_islands", "Z": "bulb_zone", "C": "crash_zone", "R": "crag_field",
    "T": "sea_treaders_path", ".": "crater_edge",
}

# How deep each biome's seabed reaches, from its infobox's depth range. Used only where the heat
# map has run out of colour at -500 m: below that, ground is lowered towards this figure the
# further it lies inside the saturated patch.
CANON_DEEPEST = {
    "blood_kelp_zone": 675, "grand_reef": 620, "underwater_islands": 520, "dunes": 530,
    "mountains": 560, "crag_field": 560, "crash_zone": 560, "bulb_zone": 540, "sparse_reef": 310,
    "sea_treaders_path": 425, "mushroom_forest": 250, "grassy_plateaus": 200, "kelp_forest": 160,
    "safe_shallows": 80, "crater_edge": 1200,
}

# The heat map is cut off on its east side by its own colour bar, which the trace read as terrain.
EAST_EDGE = 1740

# Where the open ocean outside the Crater bottoms out. The game cuts its world off at 1 120 m
# along most of the edge; a level floor a little below that keeps the drop a drop.
ABYSS = -1200
ABYSS_DROP_PER_CELL = 150


def read_biomes() -> list[list[str]]:
    rows = (TRACE / "traced-biomes.txt").read_text(encoding="utf-8").split("\n")[:256]
    return [list(row) for row in rows]


# The two traces were each fitted against the wiki's coordinates on their own, and came out at
# slightly different scales: the elevation outline was 2.4 % wider than the zone map's. The zone
# map's fit is the better one - 84 points that each name a biome against 69 that only give a
# depth, which says little about scale - so the elevation is laid onto its outline, where the two
# crater outlines then overlap at 95.5 % (intersection over union).
ELEVATION_SCALE = 0.976
ELEVATION_SHIFT = (-5, 35)


def read_traced_elevation() -> list[list[float | None]]:
    rows = (TRACE / "traced-elevation.txt").read_text(encoding="utf-8").split("\n")[:128]
    grid: list[list[float | None]] = []
    for row in rows:
        out: list[float | None] = []
        for i, ch in enumerate(row):
            x = -HALF + i * DEPTH_CELL + DEPTH_CELL // 2
            out.append(None if ch == VOID or x + 12 >= EAST_EDGE else 150.0 - 8 * ALPHABET.index(ch))
        grid.append(out)
    return grid


def read_elevation() -> list[list[float | None]]:
    traced = read_traced_elevation()
    n = len(traced)
    grid: list[list[float | None]] = []
    for j in range(n):
        out: list[float | None] = []
        for i in range(n):
            x = -HALF + i * DEPTH_CELL + DEPTH_CELL / 2
            z = HALF - j * DEPTH_CELL - DEPTH_CELL / 2
            sx = (x - ELEVATION_SHIFT[0]) / ELEVATION_SCALE
            sz = (z - ELEVATION_SHIFT[1]) / ELEVATION_SCALE
            fx = (sx + HALF) / DEPTH_CELL - 0.5
            fz = (HALF - sz) / DEPTH_CELL - 0.5
            i0, j0 = math.floor(fx), math.floor(fz)
            tx, tz = fx - i0, fz - j0
            corners = []
            for a, wa in ((0, 1 - tz), (1, tz)):
                for b, wb in ((0, 1 - tx), (1, tx)):
                    jj, ii = j0 + a, i0 + b
                    v = traced[jj][ii] if 0 <= jj < n and 0 <= ii < n else None
                    corners.append((v, wa * wb))
            known = [(v, w) for v, w in corners if v is not None]
            # Half the corners open ocean makes the cell open ocean, so the outline stays where
            # the trace drew it rather than spreading by a cell.
            if sum(w for _, w in known) < 0.5:
                out.append(None)
            else:
                total = sum(w for _, w in known)
                out.append(sum(v * w for v, w in known) / total)
        grid.append(out)
    return grid


def ring(n: int, j: int, i: int, r: int):
    for dj in range(-r, r + 1):
        for di in range(-r, r + 1):
            if max(abs(dj), abs(di)) == r and 0 <= j + dj < n and 0 <= i + di < n:
                yield j + dj, i + di


def resolve_rim(cells: list[list[str]]) -> list[list[str]]:
    """Gives every 'e' cell the biome it borders most, so the slopes belong to somebody."""
    n = len(cells)
    out = [row[:] for row in cells]
    for j in range(n):
        for i in range(n):
            if cells[j][i] != "e":
                continue
            for r in range(1, 24):
                seen = [cells[a][b] for a, b in ring(n, j, i, r) if cells[a][b] not in "e."]
                if seen:
                    out[j][i] = max(set(seen), key=seen.count)
                    break
            else:
                out[j][i] = "."
    return out


def biome_of_depth_cell(biomes: list[list[str]], j: int, i: int) -> str:
    """The biome under a 32 m elevation cell: its four 16 m cells' majority."""
    letters = [biomes[2 * j + a][2 * i + b] for a in (0, 1) for b in (0, 1)]
    land = [c for c in letters if c != "."]
    return BIOME_LETTERS[max(set(land), key=land.count)] if land else "crater_edge"


def build() -> tuple[list[list[str]], list[list[int]], list[list[int]]]:
    biomes = resolve_rim(read_biomes())
    top = read_elevation()
    n = len(top)
    region = [[biome_of_depth_cell(biomes, j, i) for i in range(n)] for j in range(n)]

    # The Aurora shows on the heat map as a yellow island in the Crash Zone. It is a ship, not
    # ground, and belongs to P11: what is under it is the sand around it.
    for j in range(n):
        for i in range(n):
            if top[j][i] is not None and top[j][i] > -8 and region[j][i] == "crash_zone":
                around = [top[a][b] for r in (1, 2, 3) for a, b in ring(n, j, i, r) if top[a][b] is not None and top[a][b] <= -8]
                top[j][i] = statistics.mean(around) if around else -40.0

    # Where the zone map has a biome and the heat map nothing, or the other way about, the two
    # traces disagree about the edge by a cell or two. Extend whichever is missing.
    for j in range(n):
        for i in range(n):
            if top[j][i] is None and region[j][i] != "crater_edge":
                for r in range(1, 4):
                    around = [top[a][b] for a, b in ring(n, j, i, r) if top[a][b] is not None]
                    if around:
                        top[j][i] = statistics.mean(around)
                        break

    floor: list[list[float | None]] = [row[:] for row in top]

    # Floating ground. The heat map draws the highest surface, so where the Underwater Islands
    # hang over a seabed five hundred metres down it gives the islands' tops, and over the Grand
    # Reef it gives the Floating Island above the waves. Both have open water under them.
    for j in range(n):
        for i in range(n):
            t = top[j][i]
            if t is None:
                continue
            z = HALF - j * DEPTH_CELL - DEPTH_CELL // 2
            if region[j][i] == "underwater_islands" and t > -430:
                floor[j][i] = -505.0
            elif t > 0 and z < 0:
                around = [top[a][b] for r in range(1, 6) for a, b in ring(n, j, i, r) if top[a][b] is not None and top[a][b] < -60]
                floor[j][i] = statistics.mean(around) if around else -300.0

    # Below the colour bar's -500 m the trace is flat. Lower it towards the biome's canon deepest
    # point by how far inside the flat patch a cell lies, so a trench has a bottom and not a lid.
    deepened: dict[tuple[int, int], float] = {}
    for j in range(n):
        for i in range(n):
            f = floor[j][i]
            if f is None or f > -490:
                continue
            for r in range(1, 12):
                if any(floor[a][b] is not None and floor[a][b] > -490 for a, b in ring(n, j, i, r)):
                    break
            deepest = CANON_DEEPEST.get(region[j][i], 520)
            deepened[(j, i)] = -min(deepest, 500 + 30 * r)
    for (j, i), value in deepened.items():
        if top[j][i] == floor[j][i]:
            top[j][i] = value
        floor[j][i] = value

    # Outside the Crater the seabed falls away to the abyss.
    for j in range(n):
        for i in range(n):
            if floor[j][i] is not None:
                continue
            for r in range(1, n):
                edge = [floor[a][b] for a, b in ring(n, j, i, r) if region[a][b] != "crater_edge" and floor[a][b] is not None]
                if edge:
                    value = max(ABYSS, min(edge) - ABYSS_DROP_PER_CELL * r)
                    break
            else:
                value = ABYSS
            floor[j][i] = value
            top[j][i] = value

    return biomes, [[round(v) for v in row] for row in top], [[round(v) for v in row] for row in floor]


def write(biomes, top, floor) -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / "biomes.txt").write_text("\n".join("".join(row) for row in biomes) + "\n", encoding="utf-8", newline="\n")
    for name, grid in (("top.txt", top), ("floor.txt", floor)):
        (OUT / name).write_text("\n".join(" ".join(str(v) for v in row) for row in grid) + "\n", encoding="utf-8", newline="\n")


def sample(grid, cell, x, z):
    """Bilinear, as CraterMap reads it."""
    fx = (x + HALF) / cell - 0.5
    fz = (HALF - z) / cell - 0.5
    i0, j0 = math.floor(fx), math.floor(fz)
    tx, tz = fx - i0, fz - j0
    n = len(grid)

    def at(j, i):
        return grid[min(n - 1, max(0, j))][min(n - 1, max(0, i))]

    a = at(j0, i0) * (1 - tx) + at(j0, i0 + 1) * tx
    b = at(j0 + 1, i0) * (1 - tx) + at(j0 + 1, i0 + 1) * tx
    return a * (1 - tz) + b * tz


def check(biomes, floor) -> None:
    names = {"Dunes": "D", "Blood Kelp Zone": "B", "Mountains": "M", "Underwater Islands": "U", "Mushroom Forest": "F", "Bulb Zone": "Z",
             "Grassy Plateaus": "G", "Safe Shallows": "S", "Kelp Forest": "K", "Crash Zone": "C", "Crag Field": "R", "Grand Reef": "A",
             "Sparse Reef": "P", "Sea Treader's Path": "T"}
    text = (WIKI / "Crater Map.wiki").read_text(encoding="utf-8")
    hits = misses = 0
    errors = []
    for x, y, z, site in re.findall(r"<nowiki>(-?\d+) (-?\d+) (-?\d+)</nowiki>\s*\n\|(.*)", text):
        x, y, z = int(x), int(y), int(z)
        wanted = [names[l] for l in re.findall(r"\[\[([^\]|]+)", site) if l in names]
        if not wanted or re.search("cave", site, re.I):
            continue
        j, i = int((HALF - z) // BIOME_CELL), int((x + HALF) // BIOME_CELL)
        if biomes[j][i] == wanted[-1]:
            hits += 1
        else:
            misses += 1
        errors.append(abs(sample(floor, DEPTH_CELL, x, z) - y))
    errors.sort()
    print(f"biome at {hits} of {hits + misses} listed coordinates matches the wiki")
    print(f"seabed against the same coordinates' depth: median {statistics.median(errors):.0f} m, 80th percentile {errors[int(len(errors) * 0.8)]:.0f} m")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--check", action="store_true", help="compare with the wiki's coordinates instead of writing")
    args = parser.parse_args()
    biomes, top, floor = build()
    if args.check:
        check(biomes, floor)
        return
    write(biomes, top, floor)
    land = sum(1 for row in top for v in row if v > 0)
    floating = sum(1 for a, b in zip(top, floor) for t, f in zip(a, b) if t - f > 40)
    print(f"wrote {OUT.relative_to(ROOT)}: {land} land cells, {floating} cells with open water under them")
    check(biomes, floor)


if __name__ == "__main__":
    main()
