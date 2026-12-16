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
OCEAN = "subnautica:crater"

# Where the sea surface is: the Overworld's height, which is where shader packs expect a sea.
# OceanChunkGenerator keeps it water below y = -54, where vanilla would put lava. The script asserts
# the level rather than trusting it.
SEA_LEVEL = 63

# Places in the Crater, as the wiki gives them: the game's x and z (z north, so ours is its
# negative), a depth in open water there, and the biome. The ocean used to be a ladder of depth
# bands under one column; its biomes are places now, so each check goes to its own.
PLACES = [
    (65, -85, 5, "subnautica:safe_shallows"),
    (-110, 450, 30, "subnautica:kelp_forest"),
    (-650, -1100, 200, "subnautica:grand_reef"),
    (85, -356, 250, "subnautica:jellyshroom_cave"),
    (200, -222, 1400, "subnautica:lava_lakes"),
]
# Shots where there is something to see: the shallows' light and the reef's gloom.
SHOTS = {5, 200}

# The Inactive Lava Zone's floor is laid by a surface rule rather than by a feature, so it is true
# of the terrain itself and can be read off the block under the player. The point is one the wiki
# lists inside the chamber, in game coordinates; the floor under it is found from there.
LAVA_FLOORS = ("subnautica:volcanic_rock", "subnautica:molten_rock")
LAVA_ZONE = (-250, -80, 1250)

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
    That is also why this waits as long as it does — a first visit to a column 1 296 blocks tall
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


def lava_zone() -> None:
    """Stands on the Inactive Lava Zone's floor and reads what it is made of.

    The places above prove which biome a point is in; this proves what the ground there is made
    of, which is the part a player sees. It stands the player on the floor rather than reading from
    wherever the teleport left them: a reading taken from inside the rock reports the stone under
    the surface and looks like a surface rule that never ran.
    """
    game_x, game_z, depth = LAVA_ZONE
    x, z = game_x, -game_z
    command(f"execute in {OCEAN} run tp @s {x} {SEA_LEVEL - depth} {z}")
    inside = arrive(OCEAN, SEA_LEVEL - depth, column=(x, z))
    floor_y = inside.get("floorY")
    if floor_y is None:
        check(False, "the Inactive Lava Zone has a floor under it", f"nothing under {x},{SEA_LEVEL - depth},{z}")
        return
    command(f"execute in {OCEAN} run tp @s {x} {floor_y + 3} {z}")
    standing = arrive(OCEAN, floor_y + 3, column=(x, z))
    check(standing.get("biome") == "subnautica:lava_zone", f"the floor at {x},{z} is in the Inactive Lava Zone", f"{SEA_LEVEL - floor_y} down")
    check(standing.get("floor") in LAVA_FLOORS, "and it is burnt rock rather than sand", standing.get("floor"))
    print(f"  [shot] {shot('lava-zone.png')}")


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

    for game_x, game_z, depth, expected in PLACES:
        x, z, height = game_x, -game_z, SEA_LEVEL - depth
        name = expected.split(":")[1]
        command(f"execute in {OCEAN} run tp @s {x} {height} {z}")
        here = arrive(OCEAN, height, column=(x, z))
        check(here.get("dimension") == OCEAN, f"{name}: in the ocean", here.get("dimension"))
        check(here.get("biome") == expected, f"{depth} down at {game_x},{game_z}: {name}", here.get("biome"))
        check(water(here).get("seaLevel") == SEA_LEVEL, f"{name}: sea level is the generator's", water(here).get("seaLevel"))
        measured = water(here).get("eyeDepth", -999)
        check(abs(measured - depth) < 3, f"{name}: depth reads as {depth}", round(measured, 1))
        if depth in SHOTS:
            print(f"  [shot] {shot(f'ocean-{name}.png')}")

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
