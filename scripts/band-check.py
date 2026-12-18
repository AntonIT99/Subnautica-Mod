"""Asks whether every depth a diver can reach has something living in it.

    python scripts/band-check.py
    python scripts/band-check.py --column -900 1430      # another place on the map

P8's first done-when box asks that custom mobs spawn within their configured biomes and depth
bands, and says the box stays open until there are species in every band. The biome files can be
read to answer that, and reading them says yes - but a spawn list in a JSON is a claim, and the
thing worth knowing is whether the water actually fills up there. Spawning has its own opinions:
a species with nowhere to stand, a floor out of the heightmap's reach, a rule that refuses every
position, all read as a healthy list and an empty sea.

The first version of this sank down one column and sampled by depth, which was the wrong shape
for this world and said so plainly: every stop from 10 m to 1250 m reported the same biome. The
Crater's biome grid is one letter per column, so a diver going straight down never leaves the
biome they started in, and below the seabed they are inside rock, where nothing spawns and the
census reads zero for a reason that has nothing to do with the spawn lists. Depth here is not a
layer, it is a place.

So the stops are places, one per biome, read out of the same two grids the generator writes and
`CraterMap` loads: the biome letters and the floor. Each biome's stop is the cell whose floor is
nearest that biome's median, so it is typical of the place rather than its deepest corner, and
the diver hovers a few blocks over the seabed rather than at a depth chosen in advance. Reading
the grids rather than keeping a table of coordinates means the stops follow the map when the map
changes.
"""

from __future__ import annotations

import argparse
import json
import pathlib
import re
import statistics
import sys
import time
import urllib.error
import urllib.request

BASE = "http://127.0.0.1:9876"
OCEAN = "subnautica:crater"
SEED = 4546
SEA_LEVEL = 63
WORLD = "subnautica-bands"
EYE_HEIGHT = 1.62
CENSUS_RADIUS = 96

# How far over the seabed to hover: clear of the floor, well inside the water.
OVER_THE_FLOOR = 5
# The Crater Edge is the one biome that is empty on purpose - in the game it holds three adult
# Ghost Leviathans and nothing else, so it is visited and reported but not required to fill.
EMPTY_BY_DESIGN = {"crater_edge"}

SETTLE_LIMIT_SECONDS = 90
STEADY_SAMPLES = 3
SAMPLE_SECONDS = 5

ROOT = pathlib.Path(__file__).resolve().parent.parent
CRATER = ROOT / "src/main/resources/com/subnautica/world/crater"
SPAN = 4096

checks: list[tuple[bool, str, str]] = []


def stops() -> list[tuple[str, int, int, int]]:
    """One place per biome, with the depth of its floor, out of the grids the mod itself reads."""
    legend = dict((letter, name) for name, letter in
                  re.findall(r'"([a-z_]+)",\s*\'(.)\'', (ROOT / "src/main/java/com/subnautica/world/crater/CraterBiome.java").read_text(encoding="utf-8")))
    rows = (CRATER / "biomes.txt").read_text().split()
    floor = [list(map(float, line.split())) for line in (CRATER / "floor.txt").read_text().strip().splitlines()]
    if not legend or not rows or not floor:
        sys.exit("could not read the crater grids; their shape must have changed")
    cell, fcell, half = SPAN / len(rows), SPAN / len(floor), SPAN // 2

    found: dict[str, list[tuple[int, int, float]]] = {}
    for j, row in enumerate(rows):
        for i, letter in enumerate(row):
            name = legend.get(letter)
            if name:
                x, z = (i + 0.5) * cell - half, (j + 0.5) * cell - half
                deep = floor[min(len(floor) - 1, int((z + half) / fcell))][min(len(floor) - 1, int((x + half) / fcell))]
                found.setdefault(name, []).append((round(x), round(z), deep))
    chosen = []
    for name in sorted(found):
        median = statistics.median(deep for _, _, deep in found[name])
        x, z, deep = min(found[name], key=lambda c: abs(c[2] - median))
        chosen.append((name, x, z, round(-deep)))
    return chosen


def call(method: str, path: str, data: str | None = None, timeout: int = 900) -> dict:
    request = urllib.request.Request(f"{BASE}/{path}", data=(data.encode() if data else None), method=method)
    try:
        with urllib.request.urlopen(request, timeout=timeout) as answer:
            return json.load(answer)
    except urllib.error.HTTPError as refused:
        return {"http": refused.code}


def command(text: str) -> dict:
    return call("POST", "command", text)


def check(ok: bool, what: str, measured: object = "") -> None:
    checks.append((ok, what, str(measured)))
    print(f"  [{'ok' if ok else 'FAIL'}] {what}{f'  ({measured})' if measured != '' else ''}")


def look() -> tuple[dict[str, int], str]:
    census = call("POST", f"action?name=fauna_census&radius={CENSUS_RADIUS}").get("result") or {}
    counts = {key.split(".", 1)[1]: value for key, value in census.items() if key.startswith("fauna.")}
    state = call("GET", "state?sources=subnautica")
    biome = ((state.get("sources") or {}).get("subnautica") or {}).get("biome") or "?"
    return counts, biome.split(":")[-1]


def hold(x: int, z: int, depth: int) -> None:
    """A creative diver sinks, and a sinking diver is sampling a different place each time."""
    command(f"execute in {OCEAN} run tp @s {x} {SEA_LEVEL - depth + OVER_THE_FLOOR - EYE_HEIGHT:.2f} {z} 0 0")


def settle(x: int, z: int, depth: int) -> tuple[dict[str, int], str]:
    hold(x, z, depth)
    call("POST", "wait?ticks=100")
    counts, biome, highest, steady = {}, "?", 0, 0
    for _ in range(0, SETTLE_LIMIT_SECONDS, SAMPLE_SECONDS):
        hold(x, z, depth)
        call("POST", f"wait?ticks={SAMPLE_SECONDS * 20}")
        counts, biome = look()
        total = sum(counts.values())
        steady = steady + 1 if total and total <= highest else 0
        highest = max(highest, total)
        if steady >= STEADY_SAMPLES:
            break
    return counts, biome


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--only", action="append", help="just this biome; repeatable")
    arguments = parser.parse_args()
    visiting = [stop for stop in stops() if not arguments.only or stop[0] in arguments.only]
    if not visiting:
        sys.exit("no such biome in the grid")

    try:
        if not json.load(urllib.request.urlopen(f"{BASE}/health", timeout=10)).get("clientReady"):
            print("the client is not ready", file=sys.stderr)
            return 2
    except OSError:
        print("no bridge on 9876; start a client with ./gradlew runClientBridge", file=sys.stderr)
        return 2

    call("POST", f"world?name={WORLD}&preset=normal&seed={SEED}&gamemode=creative&cheats=true&recreate=false")
    for _ in range(120):
        call("POST", "wait?ticks=5")
        state = call("GET", "state?sources=subnautica")
        if ((state.get("sources") or {}).get("subnautica") or {}).get("inWorld"):
            break
    call("POST", "action?name=confirm_world_warning")
    # Creative and never spectator: vanilla's spawning ignores a spectator, and so does the crowd
    # rule, so a sea watched by one stays empty and the run reads as a catastrophe.
    for line in ("gamemode creative", "time set noon", "weather clear", "gamerule doDaylightCycle false",
                 "gamerule sendCommandFeedback false"):
        command(line)
    call("POST", "wait?ticks=600")

    print(f"{len(visiting)} biomes, each at its own median depth\n")
    print(f"  {'depth':>6s}  {'biome':22s} {'seen as':22s} {'kinds':>5s} {'total':>5s}  species")
    found = []
    for name, x, z, depth in visiting:
        counts, biome = settle(x, z, depth)
        listing = ", ".join(f"{k} {v}" for k, v in sorted(counts.items())) or "-"
        print(f"  {depth:5d}m  {name:22s} {biome:22s} {len(counts):5d} {sum(counts.values()):5d}  {listing}")
        found.append((name, depth, biome, counts))

    print()
    astray = [f"{name} read as {biome}" for name, _, biome, _ in found if biome != name]
    check(not astray, "each stop is in the biome its grid cell claims", astray or "none")
    empty = [f"{name} at {depth}m" for name, depth, _, counts in found
             if not counts and name not in EMPTY_BY_DESIGN]
    check(not empty, "every biome that should hold life does", empty or "none")
    depths = sorted(depth for _, depth, _, _ in found)
    if arguments.only:
        print(f"  [--] the stops span the shallows to the deep: not asked of one biome ({depths[0]}m)")
    else:
        check(depths[0] < 60 and depths[-1] > 300, "the stops span the shallows to the deep",
              f"{depths[0]}m to {depths[-1]}m")

    failed = [what for ok, what, _ in checks if not ok]
    print(f"\n{len(checks) - len(failed)} of {len(checks)} checks passed.")
    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
