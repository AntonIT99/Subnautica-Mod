"""Visits the Crater's biomes and caves in a running client and counts what spawned in each.

    ./gradlew runClientBridge
    python scripts/crater-survey.py

The game tests check the Crater's shape from its generator, without a world; this checks the
world. At each stop it teleports into open water at a point the wiki gives, waits for the client
to hold the chunk, reads back the biome, then holds the player there while natural spawning runs
and asks our bridge source how many of this mod's creatures are alive nearby, by species. A
screenshot of every stop lands in run/bridge/screenshots.

Creative rather than spectator, which every other check here uses: Minecraft never spawns a
creature for a spectator, so a survey from spectator mode counts nothing, everywhere, and looks
like a spawning rule that is broken.

Exit code 0 when every stop is in its biome and the survey found creatures somewhere; 1 otherwise.
"""

from __future__ import annotations

import json
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

BASE = "http://127.0.0.1:9876"
CRATER = "subnautica:crater"
SEA_LEVEL = 63
# How long to hold a stop while spawning runs, at most, and how often to count. Mob caps fill in
# seconds once the chunks round the player tick, but a stop in freshly generated chunks can wait
# half a minute for them: a fixed 300 ticks counted nothing at three such stops.
HOLD_TICKS = 1200
CENSUS_EVERY = 100
# The range natural spawning works in round a player, which is what the species' caps count.
CENSUS_RADIUS = 128

# (name, game x, depth, game z, expected biome). Game z runs north, ours south: z here is negated.
STOPS = [
    ("safe-shallows", 65, 8, -85, "safe_shallows"),
    ("kelp-forest", 70, 30, 490, "kelp_forest"),
    ("dense-kelp-forest", -320, 50, 255, "dense_kelp_forest"),
    ("grassy-plateaus", -665, 60, -15, "grassy_plateaus"),
    ("mushroom-forest", -870, 100, 640, "mushroom_forest"),
    ("grand-reef", -900, 300, -1430, "grand_reef"),
    ("blood-kelp", -620, 320, 1200, "blood_kelp_zone"),
    ("blood-kelp-trench", -1215, 450, -380, "blood_kelp_trench"),
    ("dunes", -1500, 385, 500, "dunes"),
    ("crash-zone-mesas", 640, 225, -1130, "crash_zone_mesas"),
    ("crash-zone-spit", 1236, -60, -340, "crash_zone_spit"),
    ("underwater-islands", -75, 130, 1000, "underwater_islands"),
    ("kelp-forest-caves", 25, 104, 245, "kelp_forest_caves"),
    ("jellyshroom-cave", 95, 245, -375, "jellyshroom_cave"),
    ("deep-grand-reef", -680, 515, -941, "deep_grand_reef"),
    ("bone-fields", -776, 690, -256, "lost_river_bone_fields"),
    ("tree-cove", -960, 870, 420, "lost_river_tree_cove"),
    ("inactive-lava-zone", -250, 1250, -80, "lava_zone"),
    ("lava-castle", -65, 1170, 125, "lava_castle"),
    ("lava-lakes", 200, 1400, -222, "lava_lakes"),
]

checks: list[tuple[bool, str, str]] = []


def call(method: str, path: str, data: str | None = None, timeout: int = 300) -> dict:
    body = data.encode("utf-8") if data is not None else None
    request = urllib.request.Request(f"{BASE}/{path}", data=body, method=method)
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return json.load(response)


def command(text: str) -> None:
    call("POST", "command", text)


def snapshot() -> tuple[dict, list]:
    payload = call("GET", "state?sources=subnautica")
    sources = payload.get("sources") or {}
    player = payload.get("player") or {}
    return sources.get("subnautica") or {}, player.get("position") or [0.0, 0.0, 0.0]


def check(ok: bool, what: str, measured: object = "") -> None:
    checks.append((bool(ok), what, str(measured)))
    print(f"  [{'ok' if ok else 'FAIL'}] {what}{f'  ({measured})' if measured != '' else ''}")


def arrive(x: int, y: int, z: int, attempts: int = 180) -> dict:
    """Waits for the client to stand at the teleport target with the chunk loaded (see crater-check.py).

    A creative player who is not flying sinks about a block a second, and a fresh chunk can take
    half a minute to generate, so every poll puts the player back.
    """
    here = {}
    for _ in range(attempts):
        here, position = snapshot()
        if (here.get("dimension") == CRATER and abs(position[0] - x) < 3 and abs(position[2] - z) < 3 and abs(position[1] - y) < 4
                and here.get("biome", "").startswith("subnautica:")):
            return here
        command(f"execute in {CRATER} run tp @s {x} {y} {z}")
        call("POST", "wait?ticks=10")
    return here


def hold(x: int, y: int, z: int) -> dict:
    """Keeps the player at the stop until the census has settled, and returns the last one.

    Settled means two counts in a row agree and are not empty; a creative player sinks in water,
    so every wait puts the player back.
    """
    census, previous = {}, None
    for _ in range(HOLD_TICKS // CENSUS_EVERY):
        command(f"execute in {CRATER} run tp @s {x} {y} {z}")
        call("POST", f"wait?ticks={CENSUS_EVERY}")
        census = call("POST", f"action?name=fauna_census&radius={CENSUS_RADIUS}").get("result") or {}
        total = census.get("faunaTotal", 0)
        if total > 0 and total == previous:
            break
        previous = total
    return census


def main() -> int:
    print("Krater-Erkundung")
    call("GET", "health")
    try:
        call("POST", "leave")
    except urllib.error.HTTPError:
        pass
    call("POST", "world?preset=normal&recreate=true", timeout=600)
    for _ in range(90):
        if snapshot()[0].get("inWorld"):
            break
        time.sleep(2)
    command("gamemode creative")
    command("difficulty normal")
    command("gamerule doDaylightCycle false")
    command("time set noon")

    found: dict[str, int] = {}
    for name, game_x, depth, game_z, biome in STOPS:
        x, y, z = game_x, SEA_LEVEL - depth, -game_z
        print(f"{name}: ({game_x}, -{depth}, {game_z})")
        started = time.time()
        command(f"execute in {CRATER} run tp @s {x} {y} {z}")
        here = arrive(x, y, z)
        check(here.get("biome") == f"subnautica:{biome}", f"{name} is in {biome}", f"{here.get('biome')}, arrived in {time.time() - started:.0f} s")
        census = hold(x, y, z)
        species = {key.split(".", 1)[1]: value for key, value in census.items() if key.startswith("fauna.")}
        print(f"  creatures within {CENSUS_RADIUS}: {census.get('faunaTotal', 0)}  {species}")
        for key, value in species.items():
            found[key] = found.get(key, 0) + value
        print(f"  [shot] {call('POST', f'screenshot?name={urllib.parse.quote(name)}.png')['file']}")

    print()
    print(f"species seen: {dict(sorted(found.items()))}")
    check(sum(found.values()) > 0, "natural spawning put creatures somewhere in the Crater", sum(found.values()))
    failed = [c for c in checks if not c[0]]
    print(f"{len(checks) - len(failed)} von {len(checks)} Prüfungen bestanden")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
