"""Asks whether an invited species turns up in the Overworld, and whether an uninvited one stays away.

    python scripts/invited-check.py

The config can be read and the unit tests can be run, and neither answers the question that matters:
whether a line in a file puts a fish in the sea. Our creatures are in our biomes' spawn lists and
the Overworld's biomes are Minecraft's, so the invitation has to be carried by GuestSpawner, and
only a running game says whether it is.

The world is entered twice on purpose. A server config belongs to a world and is written when that
world is first loaded, so there is nothing to edit until it exists: the run creates the world, leaves
it, writes one line into its config, and goes back in. That is also the path a server operator takes,
which is worth exercising rather than the file watcher, which may or may not fire in a dev client.

The second half is the half with teeth. Only the peeper is invited, so a peeper appearing proves the
invitation is carried, and a boneshark appearing would prove it is not read at all - it would mean
something is spawning everything, which is the fault the per-species list exists to avoid.
"""

from __future__ import annotations

import json
import pathlib
import sys
import time
import urllib.error
import urllib.request

BASE = "http://127.0.0.1:9876"
WORLD = "subnautica-invited"
CONFIG = pathlib.Path(__file__).resolve().parent.parent / "run/bridge/saves" / WORLD / "serverconfig/subnautica-server.toml"

INVITED = "peeper"
UNINVITED = "boneshark"
Subnautica_ID = "subnautica"
# Cleared between passes. Not every species, only the ones this run can produce or count on.
WATCHED = (INVITED, UNINVITED)

# Where to look for an ocean. The biome comes from the client, which only knows it once the chunks
# have arrived, so a probe that reads straight after a long jump reads the biome it left - the first
# version of this looked at sixty places and reported one biome for all of them.
PROBE_SETTLE_TICKS = 40
# @p rather than @s: both work from the bridge, and @p is the one that does not depend on what the
# command's source turns out to be.
PROBE_RINGS = (1500, 400, 900, 1600, 2500, 4000)
PROBE_PER_RING = 8
SETTLE_LIMIT_SECONDS = 180
# The control runs shorter than the real pass on purpose: it only has to show that nothing arrives
# in the time the invited species needs to arrive several times over.
CONTROL_SECONDS = 40
SAMPLE_SECONDS = 5
CENSUS_RADIUS = 96
SEA_SURFACE = 62
ENOUGH = 3
SHOW_THE_PACE = False

SETTINGS = ("gamemode creative", "time set noon", "weather clear", "gamerule doDaylightCycle false", "gamerule sendCommandFeedback false")

checks: list[tuple[bool, str, str]] = []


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


def state() -> dict:
    return (call("GET", "state?sources=subnautica").get("sources") or {}).get("subnautica") or {}


def census() -> dict[str, int]:
    found = call("POST", f"action?name=fauna_census&radius={CENSUS_RADIUS}").get("result") or {}
    return {key.split(".", 1)[1]: value for key, value in found.items() if key.startswith("fauna.")}


def invite(species: list[str]) -> None:
    """A world's own server config, which is what an operator drops in. Only the one section is
    written: NeoForge fills every key it does not find from the spec's defaults, so a file this
    short is a complete config with one line changed, and it is rewritten in full on load - which is
    itself the proof that it was read rather than ignored."""
    listed = ", ".join(f'"minecraft:overworld/{name}"' for name in species)
    CONFIG.parent.mkdir(parents=True, exist_ok=True)
    CONFIG.write_text(f"[other_dimensions]\n\tspawns = [{listed}]\n", encoding="utf-8")


def clear() -> dict[str, int]:
    """Takes away what earlier passes left. A creature is saved with its chunk, so a census in a
    world that has been used before counts the last run as well as this one: the first control here
    reported twenty-four peepers in an uninvited sea, and every one of them had been spawned by a
    previous run of this same script. The world is also made fresh, and this is the belt to that
    pair of braces - a leftover is the one fault that makes a control agree with its experiment."""
    for species in WATCHED:
        command(f"execute in minecraft:overworld run kill @e[type={Subnautica_ID}:{species}]")
    call("POST", "wait?ticks=100")
    return census()


def watch(x: int, z: int, seconds: int, until: str | None) -> dict[str, int]:
    """Sits in one place and keeps the most of each species seen, which is what a census can say."""
    left = clear()
    if left:
        # With an invitation in force this is not a failure to clear: it is what came back during
        # the five seconds the kill was given to settle.
        print(f"  back within five seconds of clearing: {left}")
    print(f"  {'elapsed':>8s}  what is there")
    most: dict[str, int] = {}
    for elapsed in range(0, seconds, SAMPLE_SECONDS):
        command(f"execute in minecraft:overworld run tp @p {x} {SEA_SURFACE} {z} 0 0")
        call("POST", f"wait?ticks={SAMPLE_SECONDS * 20}")
        counts = census()
        for species, count in counts.items():
            most[species] = max(most.get(species, 0), count)
        print(f"  {elapsed + SAMPLE_SECONDS:7d}s  {', '.join(f'{k} {v}' for k, v in sorted(counts.items())) or 'nothing'}")
        if until and most.get(until, 0) >= ENOUGH and not SHOW_THE_PACE:
            break
    return most


def enter(recreate: bool = False) -> None:
    call("POST", f"world?name={WORLD}&preset=normal&seed=4546&gamemode=creative&cheats=true&recreate={str(recreate).lower()}")
    for _ in range(180):
        call("POST", "wait?ticks=5")
        if state().get("inWorld"):
            break
    else:
        sys.exit("the world never loaded")
    call("POST", "action?name=confirm_world_warning")


def find_ocean() -> tuple[int, int] | None:
    """A place whose biome is an ocean, probed outwards from spawn."""
    import math

    for radius in PROBE_RINGS:
        for step in range(PROBE_PER_RING):
            # Offset so the first place tried is the diagonal, where this seed has its deep ocean.
            angle = (step + 0.125) * 2 * math.pi / PROBE_PER_RING
            x = round(math.cos(angle) * radius)
            z = round(math.sin(angle) * radius)
            command(f"execute in minecraft:overworld run tp @p {x} 120 {z} 0 0")
            call("POST", f"wait?ticks={PROBE_SETTLE_TICKS}")
            biome = (state().get("biome") or "").split(":")[-1]
            if "ocean" in biome:
                print(f"  ocean at ({x}, {z}): {biome}")
                return x, z
    return None


def main() -> int:
    try:
        if not json.load(urllib.request.urlopen(f"{BASE}/health", timeout=10)).get("clientReady"):
            print("the client is not ready", file=sys.stderr)
            return 2
    except OSError:
        print("no bridge on 9876; start a client with ./gradlew runClientBridge", file=sys.stderr)
        return 2

    # The control has to be made, not assumed. A world keeps its config between runs, so the first
    # version of this read the invitation the previous run had written and found twenty-four peepers
    # in a sea that was supposed to be empty - a control that agrees with the experiment is not a
    # control. Nothing is invited here explicitly.
    # Leave before writing anything. A world rewrites its own config when it unloads, so a file
    # edited while that world is open is overwritten by what the world is already holding - which is
    # how the control came to read the invitation the previous run had left, in a world that had
    # just been recreated. Edit a config only when nobody has it open.
    print("leaving any open world, so the config on disk is the one that gets read")
    call("POST", "leave")
    time.sleep(5)

    print("entering with nothing invited, which is the control")
    invite([])
    enter(recreate=True)
    for line in SETTINGS:
        command(line)
    where = find_ocean()
    if where is None:
        print("found no ocean to wait in", file=sys.stderr)
        return 2
    x, z = where
    before = watch(x, z, CONTROL_SECONDS, None)
    check(not before, "an uninvited sea stays empty", before or "empty")

    call("POST", "leave")
    time.sleep(5)

    # A world's own server config, which is what an operator drops in. Only the one section is
    # written: NeoForge fills every key it does not find from the spec's defaults, so a file this
    # short is a complete config with one line changed, and it is rewritten in full on load - which
    # is itself the proof that it was read rather than ignored.
    invite([INVITED])
    print(f"  invited the {INVITED} and nobody else")

    print("\nentering the same place again, with the invitation in place")
    enter()
    for line in SETTINGS:
        command(line)
    best = watch(x, z, SETTLE_LIMIT_SECONDS, INVITED)

    print()
    check(best.get(INVITED, 0) > 0, f"the invited {INVITED} turned up in the Overworld", best.get(INVITED, 0))
    check(best.get(UNINVITED, 0) == 0, f"the uninvited {UNINVITED} did not", best.get(UNINVITED, 0))
    strangers = {k: v for k, v in best.items() if k != INVITED}
    check(not strangers, "nothing but the invited species spawned", strangers or "nothing else")

    written = CONFIG.read_text(encoding="utf-8")
    check(INVITED in written and "natural_spawns" in written, "the config was read and written back in full",
          f"{len(written.splitlines())} lines")

    # Leave on the way out as well, so the next run of this script does not inherit an open world.
    call("POST", "leave")

    failed = [what for ok, what, _ in checks if not ok]
    print(f"\n{len(checks) - len(failed)} of {len(checks)} checks passed.")
    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
