"""Dives from the sea surface to the Inactive Lava Zone and records what it costs.

The roadmap asks for a spark profile of a descent that stays inside budget. A descent is the
worst case this dimension has: it drops more than a kilometre, through the seabed and into the
caves under it, and asks for new chunks the whole way, with Distant Horizons rebuilding its level of detail behind it.

Frame rate comes from the bridge, which publishes the client's own counter, so the numbers here
are read rather than photographed. spark runs alongside and is stopped into a local file - never
the upload its timeout would do, because that would publish this project's data to a web service.

    ./gradlew runClientBridge -PwithDistantHorizons
    python scripts/descent-profile.py
"""

from __future__ import annotations

import argparse
import json
import statistics
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

BASE = "http://127.0.0.1:9876"
OCEAN = "subnautica:crater"
SEED = 4546
SEA_LEVEL = 63

# The dive itself: where it starts and ends, how far each step falls and how long a step lasts.
# Fourteen blocks a second is far faster than a diver swims, which is the point - it asks for
# chunks faster than play ever will, so a descent that holds up here holds up in a game.
# The column is one the wiki puts inside the Inactive Lava Zone, in game coordinates (z north, so
# ours is its negative); the dive ends in the chamber, short of its floor.
GAME_X, GAME_Z = -250, -80
START_DEPTH = 4
END_DEPTH = 1250
STEP = 14
STEP_SECONDS = 1.0
# Long enough that a cold client has finished what a cold client does. At twenty seconds the
# first dive after a fresh start dipped to 15 fps once while the same dive on a warmed client held
# 84 - the shader pack was still compiling and the first chunks were still being uploaded, neither
# of which is anything a descent tells you about.
WARMUP_SECONDS = 45

# What the frame rate has to clear. Set from the first measured descent rather than invented, and
# recorded in docs/roadmap.md together with the machine and the configuration it was measured on.
FLOOR_FPS = 30
MEAN_FPS = 60

checks: list[tuple[bool, str, str]] = []


def call(method: str, path: str, data: str | None = None, timeout: int = 300) -> dict:
    body = data.encode("utf-8") if data is not None else None
    request = urllib.request.Request(f"{BASE}/{path}", data=body, method=method)
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return json.load(response)


def command(text: str) -> None:
    call("POST", "command", text)


def sample() -> tuple[dict, int]:
    """Our own state and the client's frame counter, from one read."""
    payload = call("GET", "state?sources=subnautica")
    source = payload.get("sources", {}).get("subnautica") or {}
    client = payload.get("client") or {}
    return source, int(client.get("fps") or 0)


def shot(name: str) -> str:
    return call("POST", f"screenshot?name={urllib.parse.quote(name)}")["file"]


def check(ok: bool, what: str, measured: object = "") -> None:
    checks.append((bool(ok), what, str(measured)))
    print(f"  [{'ok' if ok else 'FAIL'}] {what}{f'  ({measured})' if measured != '' else ''}")


def dive() -> list[tuple[int, int, str]]:
    """Falls from the surface to the Inactive Lava Zone, reading the frame rate on the way down."""
    readings = []
    for depth in range(START_DEPTH, END_DEPTH + 1, STEP):
        command(f"execute in {OCEAN} run tp @s {GAME_X} {SEA_LEVEL - depth} {-GAME_Z}")
        time.sleep(STEP_SECONDS)
        state, fps = sample()
        readings.append((depth, fps, state.get("biome", "unknown")))
    return readings


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--name", default="spark-descent", help="the world to create for the dive")
    parser.add_argument("--no-profiler", action="store_true", help="measure the frame rate without running spark")
    arguments = parser.parse_args()

    print("Abstiegs-Profil")
    call("GET", "health")
    try:
        call("POST", "leave")
    except urllib.error.HTTPError:
        pass
    call("POST", f"world?name={arguments.name}&preset=normal&seed={SEED}&recreate=true", timeout=600)
    for _ in range(90):
        if call("GET", "state?sources=subnautica").get("player"):
            break
        time.sleep(2)

    command("gamemode spectator")
    command(f"execute in {OCEAN} run tp @s {GAME_X} {SEA_LEVEL - START_DEPTH} {-GAME_Z}")
    # Warm up before measuring anything: the first seconds in a fresh dimension are chunk upload
    # and shader compilation, which is a different thing from a descent.
    time.sleep(WARMUP_SECONDS)
    start_state, warm_fps = sample()
    check(start_state.get("dimension") == OCEAN, "the dive starts in the ocean", start_state.get("dimension"))
    print(f"  warmed up at {warm_fps} fps")

    if not arguments.no_profiler:
        # No --timeout: a profiler that stops on its own uploads its result to spark's web service.
        command("spark profiler start --thread *")
        time.sleep(2)

    readings = dive()

    if not arguments.no_profiler:
        command("spark profiler stop --save-to-file")
        time.sleep(5)
        call("POST", "action?name=close_screen")
        print(f"  [shot] {shot('descent-profiler.png')}")

    rates = [fps for _, fps, _ in readings]
    biomes = {biome for _, _, biome in readings}
    deepest = readings[-1]
    print()
    print(f"  {len(readings)} readings from {START_DEPTH} to {deepest[0]} down, {STEP} blocks a second")
    print(f"  fps  min {min(rates)}  mean {statistics.mean(rates):.0f}  median {statistics.median(rates)}  max {max(rates)}")
    print(f"  biomes crossed: {', '.join(sorted(biomes))}")
    # Where the slow frames are is the whole diagnosis: one dip on entry is a chunk upload, a dip
    # that deepens with depth is the dimension getting more expensive the further down you go.
    print("  slowest steps:")
    for depth, fps, biome in sorted(readings, key=lambda reading: reading[1])[:5]:
        print(f"    {depth:4d} down  {fps:3d} fps  {biome.split(':')[-1]}")
    print()
    check(min(rates) >= FLOOR_FPS, f"never drops under {FLOOR_FPS} fps", min(rates))
    check(statistics.mean(rates) >= MEAN_FPS, f"averages at least {MEAN_FPS} fps", round(statistics.mean(rates)))
    check(deepest[2] == "subnautica:lava_zone", "the dive ends in the Inactive Lava Zone", deepest[2])
    # The seabed's biome above and the cave's below, at the least: a dive that only ever reads one
    # has not left the open water.
    check(len(biomes) >= 2, "it passes from the seabed into the caves", len(biomes))

    failed = [c for c in checks if not c[0]]
    print(f"{len(checks) - len(failed)} von {len(checks)} Prüfungen bestanden")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
