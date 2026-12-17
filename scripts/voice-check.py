"""Sees a creature's call, by photographing the subtitle it writes.

    python scripts/voice-check.py                 # the biter, at 10 blocks and at 60
    python scripts/voice-check.py --species stalker --near 8 --far 70

A sound cannot be listened to through the test bridge, so this reads the one thing Minecraft
writes down about a sound it is playing: the subtitle. **It therefore needs `showSubtitles:true`
in `run/bridge/options.txt`**, which the bridged client ships with off - without it every frame
comes back empty and the check looks like a creature that never called. The near and far recordings carry different
subtitles on purpose - "Biter calls" against "Biter calls, far off" - which is worth having for a
player reading them and is also what makes the switch visible here.

The rule itself is arithmetic and is tested in `CreatureVoicesTest` without a client. What this
adds is everything that test cannot reach: that the ogg files are found, that the events resolve,
that a packet goes out at all, and that the recording a diver gets is the one for their distance.

Two faults it caught, both in the check rather than in the mod: creatures summoned at the stage's
edge walked off it and went on calling from a hundred blocks below, which put "far off" in the
near frame; and a kill needs longer than its death animation before the next stage, or a stale
call is still on the overlay.
"""

from __future__ import annotations

import argparse
import json
import pathlib
import sys
import time
import urllib.error
import urllib.request

BASE = "http://127.0.0.1:9876"
WORLD = "subnautica-voice"
STAGE = (3000, 200, 3000)
CALLERS = 8
# Mean interval is 240 ticks per animal, so eight of them put a call inside this with room to spare.
LISTEN_TICKS = 400


def call(method: str, path: str, body: str | None = None, timeout: int = 900):
    request = urllib.request.Request(f"{BASE}/{path}", data=(body.encode() if body else None), method=method)
    try:
        with urllib.request.urlopen(request, timeout=timeout) as answer:
            return json.load(answer)
    except urllib.error.HTTPError as refused:
        return {"http": refused.code}


def command(line: str):
    return call("POST", "command", line)


def in_world() -> bool:
    state = call("GET", "state?sources=subnautica")
    return bool(((state.get("sources") or {}).get("subnautica") or {}).get("inWorld"))


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--species", default="biter", help="one with a voice; ModSounds lists the twelve")
    parser.add_argument("--near", type=float, default=10.0, help="blocks away for the close frame")
    parser.add_argument("--far", type=float, default=60.0, help="blocks away for the far one")
    arguments = parser.parse_args()

    for _ in range(150):
        try:
            if json.load(urllib.request.urlopen(f"{BASE}/health", timeout=5)).get("clientReady"):
                break
        except OSError:
            pass
        time.sleep(4)
    else:
        sys.exit("no ready client on 9876; start one with ./gradlew runClientBridge, and check nothing else holds the port")

    call("POST", f"world?name={WORLD}&preset=flat&seed=1&gamemode=creative&cheats=true&recreate=false")
    for _ in range(90):
        if in_world():
            break
        time.sleep(4)
    else:
        sys.exit("the client never entered the world")
    call("POST", "action?name=confirm_world_warning")
    for line in ("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator",
                 "time set noon", "weather clear", "gamerule doDaylightCycle false"):
        command(line)

    x, y, z = STAGE
    command(f"forceload add {x - 16} {z - 16} {x + 16} {z + 160}")
    command(f"tp @s {x} {y} {z} 0 0")
    call("POST", "wait?ticks=60")

    for label, distance in (("near", arguments.near), ("far", arguments.far)):
        command(f"kill @e[type=subnautica:{arguments.species}]")
        # Past the twenty-tick death animation and past the three seconds a subtitle stays up,
        # so nothing from the last stage is still on screen when this one is photographed.
        call("POST", "wait?ticks=120")
        for n in range(CALLERS):
            # NoGravity as well as NoAI: the floor ends a few blocks out and a falling creature
            # goes on calling, from a distance that is no longer the one being tested.
            command(f"summon subnautica:{arguments.species} {x + n - CALLERS // 2} {y + 1} {z + distance} "
                    "{NoAI:1b,NoGravity:1b,Invulnerable:1b,PersistenceRequired:1b}")
        call("POST", "action?name=close_screen")
        call("POST", f"wait?ticks={LISTEN_TICKS}")
        call("POST", f"screenshot?name=voice-{arguments.species}-{label}.png")
        print(f"{label:4s} {distance:5.1f} blocks: voice-{arguments.species}-{label}.png")

    options = pathlib.Path(__file__).resolve().parent.parent / "run/bridge/options.txt"
    if options.exists() and "showSubtitles:true" not in options.read_text(encoding="utf-8", errors="ignore"):
        print(f"\nWARNING: {options} does not say showSubtitles:true, so the frames will carry no", file=sys.stderr)
        print("subtitle whatever the creatures do, and this check cannot tell you anything.", file=sys.stderr)

    print("\nRead the subtitle in the bottom right of each frame. The near one should name the")
    print("species alone and the far one should say it is far off; the same line in both means")
    print("the switch is not switching, and no line means nothing called while the frame waited.")


if __name__ == "__main__":
    main()
