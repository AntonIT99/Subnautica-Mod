"""Travels into the ocean dimension and reads back where it put us.

A dimension cannot be checked in a game test: minecraft:dimension is read from the datapack when a
world is created, and the game test server builds its world from a fixed set. So this does it in a
running client, which is also the only place the answer means anything.

Exit code 0 when every check passed, 1 otherwise.
"""

from __future__ import annotations

import json
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

BASE = "http://127.0.0.1:9876"
OCEAN = "subnautica:ocean"

# Where the sea surface is. The ocean was lifted here because Minecraft fills open space below
# y = -54 with lava whatever the settings say, which left everything under that line unlivable.
# The script asserts this rather than trusting it.
SEA_LEVEL = 1024

# The ladder as the data lays it out, with a sample depth inside each band. Depths, not heights:
# which height that is depends on where the sea is.
LADDER = [(10, "subnautica:safe_shallows"), (120, "subnautica:kelp_forest"), (350, "subnautica:grand_reef"), (800, "subnautica:lava_zone")]

# The lava zone's floor is laid by a surface rule rather than by a feature, so it is true of the
# terrain itself and can be read off the block under the player.
LAVA_FLOORS = ("subnautica:volcanic_rock", "subnautica:molten_rock")
# Where to start looking for a seabed that reaches the lava band, and how far down that is. The
# probe sits just under the sea surface and reads the first solid block beneath it.
PROBES = [(0, 0), (2600, -1800), (-2600, -2600), (1500, 3400), (-4100, 900), (3700, 3700)]
SURFACE_PROBE = 4
LAVA_BAND = 520
# The deep is in basins a thousand blocks and more across, so a scatter of probes misses them more
# often than not: twelve, spread over eight thousand blocks, once found nothing below 471 in an
# ocean whose floor reaches 812. This walks downhill from the deepest probe instead.
RING = ((900, 0), (-900, 0), (0, 900), (0, -900), (900, 900), (-900, -900), (900, -900), (-900, 900))
ROUNDS = 4

checks: list[tuple[bool, str, str]] = []


def call(method: str, path: str, data: str | None = None, timeout: int = 240) -> dict:
    body = data.encode("utf-8") if data is not None else None
    request = urllib.request.Request(f"{BASE}/{path}", data=body, method=method)
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return json.load(response)


def command(text: str) -> None:
    call("POST", "command", text)


def state() -> dict:
    return snapshot()[0]


def snapshot() -> tuple[dict, list]:
    """Our own source and the player's position, from one read so they cannot disagree.

    Before a world exists the bridge sends "player": null, which is not the same as leaving the
    key out: the default of a get() never arrives and the chain raises instead of answering "not
    in a world yet".
    """
    payload = call("GET", "state?sources=subnautica")
    sources = payload.get("sources") or {}
    player = payload.get("player") or {}
    return sources.get("subnautica") or {}, player.get("position") or [0.0, 0.0, 0.0]


def water(snapshot: dict) -> dict:
    """Sea level and depth live under "water": the state is grouped, not flat."""
    return snapshot.get("water", {})


def arrive(expected_dimension: str, expected_y: int, attempts: int = 120, namespace: str = "subnautica", column: tuple[int, int] | None = None) -> dict:
    """Waits for the client to be where it was sent, and to have the chunk it landed in.

    The biome is how it knows the client has the chunk and not just the coordinates: an unloaded
    column answers with the empty chunk's plains, in our dimension as readily as in the Overworld.
    That is also why this waits as long as it does — a first visit to a column 1 280 blocks tall
    takes the server tens of seconds, and the earlier fifteen made the check report a generator
    fault whenever the machine was busy.

    Waiting on the height is the point, and {@code column} is the same lesson learned twice. An
    early version waited for a biome from our own namespace, which after the first jump is already
    true of the *previous* position, so every reading came back one teleport stale and looked like
    a generator that bands the wrong way. A later one waited on the height alone — and the probes
    that look for a deep seabed all travel sideways at one height, so twelve columns thousands of
    blocks apart reported the first column's floor, to the digit. Wait for the thing you changed.
    """
    for _ in range(attempts):
        here, position = snapshot()
        arrived = here.get("dimension") == expected_dimension and abs(here.get("y", 9999) - expected_y) < 3
        if column is not None:
            arrived = arrived and abs(position[0] - column[0]) < 2 and abs(position[2] - column[1]) < 2
        if arrived and here.get("biome", "").startswith(f"{namespace}:"):
            return here
        call("POST", "wait?ticks=10")
    return state()


def shot(name: str) -> str:
    return call("POST", f"screenshot?name={urllib.parse.quote(name)}")["file"]


def check(ok: bool, what: str, measured: object = "") -> None:
    checks.append((bool(ok), what, str(measured)))
    print(f"  [{'ok' if ok else 'FAIL'}] {what}{f'  ({measured})' if measured != '' else ''}")


def wait_for_player(attempts: int = 60) -> bool:
    for _ in range(attempts):
        if state().get("inWorld"):
            return True
        time.sleep(2)
    return False


def seabed(x: int, z: int) -> int | None:
    """How deep the first solid block under a column is, read from just under the surface."""
    command(f"execute in {OCEAN} run tp @s {x} {SEA_LEVEL - SURFACE_PROBE} {z}")
    here = arrive(OCEAN, SEA_LEVEL - SURFACE_PROBE, column=(x, z))
    floor_y = here.get("floorY")
    return None if floor_y is None else SEA_LEVEL - floor_y


def stand_on(x: int, z: int, depth: int) -> None:
    """Puts the player on a seabed and reads back what the generator laid there."""
    command(f"execute in {OCEAN} run tp @s {x} {SEA_LEVEL - depth + 3} {z}")
    standing = arrive(OCEAN, SEA_LEVEL - depth + 3, column=(x, z))
    check(standing.get("biome") == "subnautica:lava_zone", f"the seabed at {x},{z} is in the lava zone", f"{depth} down")
    check(standing.get("floor") in LAVA_FLOORS, "and it is burnt rock rather than sand", standing.get("floor"))
    print(f"  [shot] {shot('lava-zone.png')}")


def lava_zone() -> None:
    """Finds a seabed deep enough to be the lava zone's own and reads what it is made of.

    The ladder check above proves which biome a depth is in; this one proves what the ground there
    is actually made of, which is the part a player sees. It stands the player on the floor rather
    than reading from wherever the teleport left them: a reading taken from inside the rock reports
    the stone under the surface and looks like a surface rule that never ran.

    About a quarter of the ocean's floor lies in this band, but it lies there in basins rather than
    evenly, so the search walks downhill from the deepest of a few scattered probes instead of
    hoping one of them lands in a deep spot.
    """
    deepest, where = -1, PROBES[0]
    for x, z in PROBES:
        depth = seabed(x, z)
        if depth is None:
            continue
        if depth >= LAVA_BAND:
            stand_on(x, z, depth)
            return
        if depth > deepest:
            deepest, where = depth, (x, z)

    for _ in range(ROUNDS):
        moved = False
        for dx, dz in RING:
            x, z = where[0] + dx, where[1] + dz
            depth = seabed(x, z)
            if depth is None:
                continue
            if depth >= LAVA_BAND:
                stand_on(x, z, depth)
                return
            if depth > deepest:
                deepest, where, moved = depth, (x, z), True
        if not moved:
            break
    check(False, "a seabed that reaches the lava zone", f"deepest found {deepest} at {where}")


def main() -> int:
    print("Ozean-Prüfung")
    call("GET", "health")
    try:
        call("POST", "leave")
    except urllib.error.HTTPError:
        pass
    call("POST", "world?preset=normal&recreate=true", timeout=300)
    check(wait_for_player(), "player is in a world")
    call("POST", "wait?ticks=40")

    surface = state()
    check(surface.get("dimension") == "minecraft:overworld", "we start in the Overworld", surface.get("dimension"))
    check(water(surface).get("seaLevel") == 63, "the Overworld's sea level is still 63", water(surface).get("seaLevel"))

    # Spectator, because this is a survey and not a dive: creative still sinks in water, and an
    # earlier run measured 155 blocks down at a sample meant for 10 while the player drifted
    # between the teleport and the reading.
    command("gamemode spectator")

    for depth, expected in LADDER:
        height = SEA_LEVEL - depth
        command(f"execute in {OCEAN} run tp @s 0 {height} 0")
        here = arrive(OCEAN, height)
        check(here.get("dimension") == OCEAN, f"{depth} down: in the ocean", here.get("dimension"))
        check(here.get("biome") == expected, f"{depth} down: {expected.split(':')[1]}", here.get("biome"))
        check(water(here).get("seaLevel") == SEA_LEVEL, f"{depth} down: sea level is the generator's, not 63", water(here).get("seaLevel"))
        measured = water(here).get("eyeDepth", -999)
        check(abs(measured - depth) < 3, f"{depth} down: depth reads as {depth}", round(measured, 1))
        if depth in (10, 350):
            print(f"  [shot] {shot(f'ocean-{depth}.png')}")

    lava_zone()

    # And back, because a dimension you cannot leave is a trap rather than a place.
    command("execute in minecraft:overworld run tp @s 0 80 0")
    back = arrive("minecraft:overworld", 80, namespace="minecraft")
    check(back.get("dimension") == "minecraft:overworld", "and back to the Overworld", back.get("dimension"))
    check(water(back).get("seaLevel") == 63, "sea level follows the dimension", water(back).get("seaLevel"))

    print()
    failed = [c for c in checks if not c[0]]
    print(f"{len(checks) - len(failed)} von {len(checks)} Prüfungen bestanden")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
