#!/usr/bin/env python3
"""Drive a bridged development client through a dive and check what the game actually did.

    ./gradlew runClientBridge          (in one terminal, leave it running)
    python scripts/dive-check.py       (in another)

Every step asserts against state the client reports, not against what it was asked to do: the
breath the server synced, the charge left on the worn tank, the fog values the renderer was handed.
Screenshots are written to run/bridge/screenshots for the things only an eye can judge.

Exit code 0 when every check passed, 1 otherwise. The report lists each check with its measured
value, so a failure says what the number was, not merely that it was wrong.
"""

from __future__ import annotations

import json
import sys
import urllib.error
import urllib.parse
import urllib.request

BASE = "http://127.0.0.1:9876"
# The pool is a water column reaching from near the build floor to above sea level, so a teleport
# inside it lands in water at any depth we ask for.
POOL = "fill -4 -59 -4 3 67 3 water"
SURFACE_Y = 66
DEEP_Y = -55
SHALLOW_Y = 40
# Sea level is 63 in a normal world, so the deep sample sits this far down.
DEEP_DEPTH = 63 - DEEP_Y
# Shallow enough that daylight still reaches the camera once the sky above the pool is opened.
SHALLOW_LIT_Y = 59

checks: list[tuple[bool, str, str]] = []


def call(method: str, path: str, data: str | None = None, timeout: int = 120) -> dict:
    body = data.encode("utf-8") if data is not None else None
    request = urllib.request.Request(f"{BASE}/{path}", data=body, method=method)
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return json.load(response)


def command(text: str) -> None:
    call("POST", "command", text)


def wait(ticks: int) -> None:
    call("POST", f"wait?ticks={ticks}")


def state() -> dict:
    return call("GET", "state?sources=subnautica")


def shot(name: str) -> str:
    return call("POST", f"screenshot?name={urllib.parse.quote(name)}")["file"]


def note(what: str, measured: object = "") -> None:
    """Something worth recording that is not a pass or a fail."""
    print(f"  [note] {what}{f'  ({measured})' if measured != '' else ''}")


def check(ok: bool, what: str, measured: object = "") -> None:
    checks.append((bool(ok), what, str(measured)))
    print(f"  [{'ok ' if ok else 'FAIL'}] {what}{f'  ({measured})' if measured != '' else ''}")


def subnautica(snapshot: dict) -> tuple[dict, dict, dict]:
    source = (snapshot.get("sources") or {}).get("subnautica") or {}
    return source.get("oxygen") or {}, source.get("water") or {}, snapshot.get("player") or {}


def tuning(snapshot: dict) -> dict:
    return ((snapshot.get("sources") or {}).get("subnautica") or {}).get("tuning") or {}


def check_preconditions() -> None:
    """Fail loudly when the world is tuned differently from what the checks below assume.

    Without this the run still goes green while measuring something else: the drain curve below
    is read against safe_depth and depth_penalty_interval, and the handover against
    tank_transfer_chunk. A world with other values produces other numbers, and a check that
    cannot tell that apart from a regression is not a check.
    """
    values = tuning(state())
    check(values.get("safeDepth") == 20 and values.get("depthPenaltyInterval") == 4,
          "depth penalty is at the checked-in defaults",
          f"safe_depth {values.get('safeDepth')}, interval {values.get('depthPenaltyInterval')}")
    check(values.get("tankTransferChunk") == 20, "tank hands over in the expected chunk",
          values.get("tankTransferChunk"))

    # Pressure is reported rather than asserted: at the checked-in default of 200 this dive never
    # goes deep enough to trigger it, so the run says so instead of implying coverage it has not.
    threshold = values.get("pressureSafeDepth")
    note("pressure threshold", f"{threshold} - "
         + ("reachable in this dive" if threshold is not None and threshold < DEEP_DEPTH
            else f"deeper than this dive reaches ({DEEP_DEPTH} blocks), so pressure stays unchecked"))


def wait_for_player(attempts: int = 40) -> bool:
    """A world answers before its player exists; commands sent in that gap are refused with 409."""
    for _ in range(attempts):
        source = (state().get("sources") or {}).get("subnautica") or {}
        if source.get("inWorld"):
            return True
        wait(10)
    return False


def dive_to(y: int, settle: int = 30) -> tuple[dict, dict, dict]:
    command(f"tp @s 0 {y} 0")
    wait(settle)
    return subnautica(state())


def vignette_series() -> None:
    """Photograph the low-air darkening in water bright enough to see it in.

    Three things have to line up at once, which is why earlier attempts missed it: no tank, because
    the effect reads total air and a charged tank correctly suppresses it; daylight reaching the
    water, because edge darkening is invisible on an already black screen; and a sample taken while
    the player is still alive, which is a window of about ten seconds.
    """
    command("time set noon")
    command("weather clear")
    command("gamerule doDaylightCycle false")
    # Open the sky above the pool. Without this the column is roofed by terrain and lit by nothing.
    command("fill -4 68 -4 3 120 3 air")
    command("item replace entity @s armor.chest with air")
    command("tp @s 0 75 0")
    wait(140)  # Out of the water, lungs refill.
    command(f"tp @s 0 {SHALLOW_LIT_Y} 0")
    wait(20)

    taken = []
    for target in (0.26, 0.12):
        for _ in range(80):
            oxygen = subnautica(state())[0]
            capacity = max(oxygen.get("capacity", 900), 1)
            fraction = (oxygen.get("breath", 0) + oxygen.get("tankCharge", 0)) / capacity
            if fraction <= target:
                taken.append(shot(f"05-vignette-{int(target * 100):02d}.png"))
                note(f"vignette sample at {int(target * 100)} % of a lungful",
                     f"{oxygen.get('secondsLeft', 0):.1f} s left")
                break
            if fraction <= 0.02:
                break
            wait(10)
    check(len(taken) == 2, "two vignette samples captured while still alive", len(taken))


def main() -> int:
    health = call("GET", "health", timeout=10)
    check(health.get("clientReady") is True, "client is ready", f"tick {health.get('tick')}")

    try:
        call("POST", "leave", timeout=120)
    except urllib.error.HTTPError:
        pass  # No world loaded, which is where we wanted to be anyway.
    world = call("POST", "world?preset=normal&recreate=true", timeout=240)
    check(world.get("ok") is True, "test world created", world.get("preset"))
    check(wait_for_player(), "player entered the world")

    command("gamemode survival")
    command(POOL)
    wait(20)
    check_preconditions()

    # Sea level is the one number a client cannot work out for itself, and every depth hangs off it.
    oxygen, water, _ = dive_to(SURFACE_Y)
    check(water.get("seaLevel") == 63, "sea level synced from the server", water.get("seaLevel"))
    check(water.get("eyeDepth") == 0, "depth clamps to zero above sea level", water.get("eyeDepth"))
    check(water.get("fogApplied") is True, "our fog reached the renderer", water.get("fogApplied"))
    surface_colour = water.get("fogColour") or {}
    surface_far = water.get("fogFar")
    check(oxygen.get("customOxygen") is True, "custom oxygen is on in this world")
    # The client predicts air locally between syncs, so it can read a tick or two below the maximum
    # while the server holds it full. What matters is that it never runs *down*: if our suppression
    # stopped, this would fall steadily towards zero and vanilla drowning would fire beside ours.
    before = oxygen.get("vanillaAir", 0)
    wait(100)
    after = subnautica(state())[0].get("vanillaAir", 0)
    check(after >= before - 2 and after > oxygen.get("vanillaMaxAir", 300) - 10,
          "vanilla air stays full while submerged, so vanilla drowning cannot fire beside ours",
          f"{before} -> {after}")
    shot("01-surface.png")

    # Deeper water must be darker and shorter-sighted. The exact curve is unit tested; what this
    # proves is that the renderer was handed the deep values rather than the surface ones.
    oxygen, water, _ = dive_to(DEEP_Y)
    deep_colour = water.get("fogColour") or {}
    check(water.get("eyeDepth", 0) > 100, "deep dive reached depth", round(water.get("eyeDepth", 0), 1))
    check(sum(deep_colour.values()) < sum(surface_colour.values()), "water darkens with depth",
          f"{sum(surface_colour.values()):.2f} -> {sum(deep_colour.values()):.2f}")
    check(water.get("fogFar", 0) < surface_far, "view distance closes with depth",
          f"{surface_far} -> {round(water.get('fogFar', 0), 1)}")
    shot("02-deep.png")

    # A worn tank must take over once the lungs are empty, and must lose exactly what it gave.
    command("tp @s 0 80 0")
    wait(20)
    command("item replace entity @s armor.chest with subnautica:oxygen_tank[subnautica:oxygen_charge=600]")
    wait(20)
    oxygen, _, _ = dive_to(SHALLOW_Y)
    check(oxygen.get("tankCapacity") == 600, "worn tank is seen by the loop", oxygen.get("tankCapacity"))

    handover = None
    for _ in range(60):
        wait(40)
        oxygen, _, player = subnautica(state())
        if oxygen.get("secondsLeft", 99) < 12 and handover is None:
            handover = shot("03-low-air.png")
        if oxygen.get("tankCharge", 600) < 600:
            check(True, "tank started supplying air", f"charge {oxygen.get('tankCharge')}")
            break
        if (player or {}).get("health", 20) <= 0:
            break
    else:
        check(False, "tank started supplying air", "never drained")

    if handover:
        check(True, "low-air screenshot captured", handover)

    vignette_series()

    print()
    failed = [c for c in checks if not c[0]]
    print(f"{len(checks) - len(failed)} von {len(checks)} Prüfungen bestanden")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
