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

checks: list[tuple[bool, str, str]] = []


def call(method: str, path: str, data: str | None = None, timeout: int = 240) -> dict:
    body = data.encode("utf-8") if data is not None else None
    request = urllib.request.Request(f"{BASE}/{path}", data=body, method=method)
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return json.load(response)


def command(text: str) -> None:
    call("POST", "command", text)


def state() -> dict:
    return call("GET", "state?sources=subnautica").get("sources", {}).get("subnautica", {})


def water(snapshot: dict) -> dict:
    """Sea level and depth live under "water": the state is grouped, not flat."""
    return snapshot.get("water", {})


def arrive(expected_dimension: str, expected_y: int, attempts: int = 30) -> dict:
    """Waits for the client to be where it was sent, and to have the chunk it landed in.

    Waiting on the height is the point. An earlier version waited for a biome from our own
    namespace, which after the first jump is already true of the *previous* position, so every
    reading came back one teleport stale and looked like a generator that bands the wrong way.
    Wait for the thing you changed.
    """
    for _ in range(attempts):
        snapshot = state()
        arrived = snapshot.get("dimension") == expected_dimension and abs(snapshot.get("y", 9999) - expected_y) < 3
        if arrived and snapshot.get("biome", "").startswith("subnautica:"):
            return snapshot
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

    # And back, because a dimension you cannot leave is a trap rather than a place.
    command("execute in minecraft:overworld run tp @s 0 80 0")
    call("POST", "wait?ticks=30")
    back = state()
    check(back.get("dimension") == "minecraft:overworld", "and back to the Overworld", back.get("dimension"))
    check(water(back).get("seaLevel") == 63, "sea level follows the dimension", water(back).get("seaLevel"))

    print()
    failed = [c for c in checks if not c[0]]
    print(f"{len(checks) - len(failed)} von {len(checks)} Prüfungen bestanden")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
