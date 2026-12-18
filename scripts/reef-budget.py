"""Counts what a reef fills up with, and what the full reef costs to draw.

    python scripts/reef-budget.py                 # three places, spark running
    python scripts/reef-budget.py --no-spark --seconds 20

P8 asks whether the entity count at a reef stays inside the spark budget. That is two questions
wearing one coat, and this answers both: how many creatures natural spawning actually leaves
standing round a diver, and whether the frame rate holds up with them there.

Each stop is measured twice, full and empty: the reef as spawning leaves it, then the same place
with the creatures killed and spawning off. One frame rate on its own says what the place costs,
which is not the question - the difference is what the creatures cost, and that is the only part
of it this box can act on. The first pass without a control read 62 fps at the shallows and would
have been written down as the price of 65 creatures.

The caps are read out of `ModEntities.registerSpawnPlacements` rather than copied, because a
mirror of a number in another file is a number that goes stale quietly.

A cap is not a population limit and this does not check it as one. `Fauna#spawnRule` refuses a
natural spawn where that many of the species are already within 128 blocks of a player; it says
nothing about an animal that spawned further out and swam in, which is why the grand reef settles
at four bonesharks against a cap of three. The first version of this check called that a failure
and it was the check that was wrong. What a broken rule would look like is a species many times
over its cap, so that is what is asserted, and the drift is printed to be looked at.

**Creative, never spectator.** Vanilla's spawning ignores spectators and so does the crowd rule -
`EntitySelector.NO_SPECTATORS` - so a reef watched by a spectator stays empty and the measurement
reads as a triumph. The diver sinks in creative, so each sample teleports back to the mark.

The frame-rate budget is the one `descent-profile.py` set and `docs/roadmap.md` records with the
machine it was measured on: a frame rate without those is an anecdote.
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
WORLD = "subnautica-reef"
EYE_HEIGHT = 1.62
CROWD_RADIUS = 128

# The same budget as the descent, from the same machine. See docs/roadmap.md.
FLOOR_FPS = 30
MEAN_FPS = 60

# Where to sit, in our coordinates, with the depth the diver holds. The shallows and the kelp
# forest are where the prey fish are and so where the count goes highest; the grand reef is where
# the large hunters are. A budget wants the worst of them, not the prettiest.
STOPS = [("safe_shallows", 65, 85, 12), ("kelp_forest", -320, -255, 20), ("grand_reef", -900, 1430, 220)]

# Spawning is watched until it stops climbing rather than for a fixed time: a reef reaches its
# ceiling in about two minutes, but the first stop of a run can take far longer while the client
# finishes entering the world. One run read the shallows as empty for its whole 150 seconds and
# would have reported a reef that does not fill up.
SETTLE_LIMIT_SECONDS = 300
STEADY_SAMPLES = 6
SAMPLE_SECONDS = 5
# What a cold client does before it is worth measuring, as descent-profile.py found: the shader
# pack is still compiling and the first chunks are still going up.
WARMUP_SECONDS = 45

ROOT = pathlib.Path(__file__).resolve().parent.parent
CAP = re.compile(r"^\s*(?:swimmer|walker)\(event, ([A-Z_0-9]+)\.get\(\), (\d+)\);", re.M)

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


def caps() -> dict[str, int]:
    """Every species' crowd limit, read from the registry that sets it."""
    source = (ROOT / "src/main/java/com/subnautica/registry/ModEntities.java").read_text(encoding="utf-8")
    found = {name.lower().replace("_", ""): int(crowd) for name, crowd in CAP.findall(source)}
    if not found:
        sys.exit("could not read the spawn caps out of ModEntities; its shape must have changed")
    return found


def sample() -> tuple[dict[str, int], int]:
    """Every creature of ours within the crowd radius, and the client's own frame counter."""
    census = call("POST", f"action?name=fauna_census&radius={CROWD_RADIUS}").get("result") or {}
    counts = {key.split(".", 1)[1]: value for key, value in census.items() if key.startswith("fauna.")}
    state = call("GET", "state?sources=subnautica")
    return counts, int(((state.get("client") or {}).get("fps")) or 0)


def hold(x: int, z: int, depth: int) -> None:
    """Back to the mark. A creative diver sinks, and a sinking diver is measuring a different place."""
    command(f"execute in {OCEAN} run tp @s {x} {SEA_LEVEL - depth - EYE_HEIGHT:.2f} {z} 0 0")


def populate(name: str, x: int, z: int, depth: int) -> dict[str, int]:
    print(f"\n{name} at {x}, {z}, {depth} down")
    hold(x, z, depth)
    call("POST", "wait?ticks=100")
    counts: dict[str, int] = {}
    highest, steady = 0, 0
    for second in range(0, SETTLE_LIMIT_SECONDS, SAMPLE_SECONDS):
        hold(x, z, depth)
        call("POST", f"wait?ticks={SAMPLE_SECONDS * 20}")
        counts, _ = sample()
        total = sum(counts.values())
        print(f"    {second + SAMPLE_SECONDS:4d}s  {total:4d} creatures  {', '.join(f'{k} {v}' for k, v in sorted(counts.items())) or '-'}")
        steady = steady + 1 if total and total <= highest else 0
        highest = max(highest, total)
        if steady >= STEADY_SAMPLES:
            print(f"    settled: no new high for {STEADY_SAMPLES * SAMPLE_SECONDS}s")
            return counts
    check(bool(counts), f"{name}: spawning filled the reef within {SETTLE_LIMIT_SECONDS}s", sum(counts.values()))
    return counts


def frames(x: int, z: int, depth: int, seconds: int) -> list[int]:
    rates = []
    for _ in range(seconds):
        hold(x, z, depth)
        call("POST", "wait?ticks=20")
        _, fps = sample()
        if fps:
            rates.append(fps)
    return rates


def empty(x: int, z: int, depth: int, seconds: int) -> list[int]:
    """The same place with nothing of ours alive in it, as the control for the full reef."""
    command("gamerule doMobSpawning false")
    for species in caps():
        command(f"kill @e[type=subnautica:{species}]")
    # Past the death animation, and long enough for the client to drop what it was drawing.
    call("POST", "wait?ticks=100")
    left = sum(sample()[0].values())
    if left:
        check(False, "the control is empty", f"{left} still standing")
    rates = frames(x, z, depth, seconds)
    command("gamerule doMobSpawning true")
    return rates


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--seconds", type=int, default=30, help="how long to watch the frame rate at each stop")
    parser.add_argument("--no-spark", action="store_true", help="skip the profiler")
    parser.add_argument("--stop", action="append", help="measure only this stop; repeatable")
    arguments = parser.parse_args()

    limits = caps()
    print(f"caps read from ModEntities: {len(limits)} species")

    try:
        if not json.load(urllib.request.urlopen(f"{BASE}/health", timeout=10)).get("clientReady"):
            return exit_with("the client is not ready")
    except OSError:
        return exit_with("no bridge on 9876; start a client with ./gradlew runClientBridge")

    call("POST", f"world?name={WORLD}&preset=normal&seed={SEED}&gamemode=creative&cheats=true&recreate=false")
    for _ in range(120):
        call("POST", "wait?ticks=5")
        state = call("GET", "state?sources=subnautica")
        if ((state.get("sources") or {}).get("subnautica") or {}).get("inWorld"):
            break
    call("POST", "action?name=confirm_world_warning")
    # Creative and not spectator: spawning ignores a spectator, and so would the whole reef.
    for line in ("gamemode creative", "time set noon", "weather clear", "gamerule doDaylightCycle false",
                 "gamerule sendCommandFeedback false"):
        command(line)

    print(f"warming up for {WARMUP_SECONDS}s before anything is counted")
    call("POST", f"wait?ticks={WARMUP_SECONDS * 20}")

    if not arguments.no_spark:
        # Never with --timeout: a profiler that stops by itself uploads to a web service.
        command("spark profiler start --thread *")

    worst: list[tuple[str, int, int, int, int]] = []
    for name, x, z, depth in [s for s in STOPS if not arguments.stop or s[0] in arguments.stop]:
        counts = populate(name, x, z, depth)
        rates = frames(x, z, depth, arguments.seconds)
        if not rates:
            check(False, f"{name}: the client reported a frame rate")
            continue
        total = sum(counts.values())
        bare = empty(x, z, depth, arguments.seconds)
        full_mean, bare_mean = statistics.mean(rates), statistics.mean(bare or [0])
        print(f"    full   min {min(rates)}  mean {full_mean:.0f}  max {max(rates)}   with {total} creatures")
        print(f"    empty  min {min(bare)}  mean {bare_mean:.0f}  max {max(bare)}   with none")
        cost = bare_mean - full_mean
        each = f"{cost / total:.2f} fps each" if total else "-"
        print(f"    the creatures cost {cost:.0f} fps of {bare_mean:.0f}, {each}")
        worst.append((name, total, min(rates), round(full_mean), round(bare_mean)))
        check(min(rates) >= FLOOR_FPS, f"{name}: never drops under {FLOOR_FPS} fps", min(rates))
        check(statistics.mean(rates) >= MEAN_FPS, f"{name}: averages at least {MEAN_FPS} fps", round(statistics.mean(rates)))
        drift = {species: f"{n}/{limits[species]}" for species, n in counts.items()
                 if species in limits and n > limits[species]}
        runaway = {species: f"{n}/{limits[species]}" for species, n in counts.items()
                   if species in limits and n > limits[species] * 2}
        unknown = sorted(species for species in counts if species not in limits)
        check(not unknown, f"{name}: every species counted has a cap to be judged against", unknown or "none")
        check(not runaway, f"{name}: no species is more than twice its cap", runaway or "none")
        if drift:
            print(f"    over the cap by drift, which spawning does not prevent: {drift}")

    if not arguments.no_spark:
        command("spark profiler stop --save-to-file")
        print("\n  spark profile saved under run/bridge/config/spark/")

    print("\nThe reef at its fullest")
    print(f"  {'place':16s} {'creatures':>9s} {'worst':>6s} {'full':>6s} {'empty':>6s} {'cost':>6s}")
    for name, total, low, full_mean, bare_mean in sorted(worst, key=lambda row: -row[1]):
        print(f"  {name:16s} {total:9d} {low:6d} {full_mean:6d} {bare_mean:6d} {bare_mean - full_mean:6d}")

    failed = [what for ok, what, _ in checks if not ok]
    print(f"\n{len(checks) - len(failed)} of {len(checks)} checks passed.")
    for what in failed:
        print(f"  failed: {what}")
    return 1 if failed else 0


def exit_with(why: str) -> int:
    print(why, file=sys.stderr)
    return 2


if __name__ == "__main__":
    raise SystemExit(main())
