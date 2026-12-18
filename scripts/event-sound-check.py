"""Watches the event sounds fire, by photographing the subtitles they write.

    python scripts/event-sound-check.py

The voices are made by a timer and can be summoned at will; these are made by behaviour - a bite,
a growl, a discharge, a blast - so the only way to see one is to put a diver in front of the
animal and let it happen. The diver is in survival, because several of these never fire for a
creative or spectating player, and carries resistance, because the point is to watch the
subtitles rather than to die in front of them.

One species at a time, in a flooded box of its own. Eight of them round one diver was the first
attempt and it reads nothing: a subtitle is on screen for about three seconds, so a frame every
fifteen catches almost none of them, and a frame that does catch one cannot say which of the
eight animals in it made the sound.

The frames are then cut down to their subtitle corner and stacked into one sheet,
`events-subtitles.png`, which is the thing to look at: forty crops of the same corner, in order,
with everything that was ever on screen in them.

`VoiceNamesTest` already proves every declared event exists in the assets with a subtitle and a
file. What this adds is the half no test can reach: that the moment in the code is a moment that
arrives in a game.

What it catches, and what it does not. The bites, the strikes, the scuttles, the discharge, the
fire and the blast come up every run. The crabsnake's growl and the mesmer's lure are one-shot on
sighting and come up most runs; an empty sheet for one of those is the harness missing the
moment, not the sound being gone, so run it again before believing it. The crabsquid is not here
at all - see the note on the flashlight below.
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
# A subtitle stays up about three seconds, so the frames are taken that often rather than at some
# interval that looks tidy: fifteen seconds apart, the first version of this caught almost none.
# Ten of them because the slowest event here is the crabsquid's, which has a cooldown of twelve
# to eighteen seconds; six frames covered one pulse only if it fell in the right place, and
# twice it did not.
SHOTS = 10
BETWEEN_SHOTS = 3

# Two of these fire once, when the animal first settles on a diver, and then not again while it
# keeps the same target: the crabsnake's growl and the mesmer's lure. Waiting at them is no good,
# because the moment has already passed by the first frame. The diver swims off and comes back
# instead, which makes the animal lose its target and find it again - the thing that happens in
# play. Killing and re-summoning the animal each frame was tried first and is worse: a creature
# three seconds old has not settled on anything yet, and that run caught neither of them.
SIGHTED_AGAIN = {"crabsnake", "mesmer"}

# Species, how many of it, and what its subtitle should say when its moment comes.
SUBJECTS = [
    ("bleeder", 3, "Bleeder bites"),
    ("blood_crawler", 3, "Blood Crawler strikes, and scuttles"),
    ("cave_crawler", 3, "Cave Crawler scuttles"),
    ("crabsnake", 1, "Crabsnake growls"),
    ("mesmer", 1, "Mesmer lures"),
    ("ampeel", 1, "Ampeel discharges"),
    ("lava_lizard", 1, "Lava Lizard spits fire"),
]
# The crabsquid is not in that list, and this is the one thing here that has to be done by hand.
# It answers light and nothing else, so staging it means a lit flashlight pointed at it, and a
# lamp placed by command does not stay lit: give one with subnautica:lit=true and the stack reads
# back lit:0b with its charge untouched, so inventoryTick never even runs. A player lights one
# with the keybind, which this harness has no way to press.
#
# It was confirmed by hand, and the recipe is: stand in a flooded box, put a lit flashlight in
# the main hand, summon the animal eight blocks ahead with NoAI and NoGravity (left to itself it
# rises until it is overhead, where the beam never touches it), look level at it, and take a
# frame every three seconds for thirty. "Crabsquid pulses" appears within about four seconds of
# the beam reaching it; the cooldown is then twelve to eighteen seconds.
SHOTS_DIR = pathlib.Path(__file__).resolve().parent.parent / "run/bridge/screenshots"


def call(method: str, path: str, body: str | None = None, timeout: int = 900):
    request = urllib.request.Request(f"{BASE}/{path}", data=(body.encode() if body else None), method=method)
    try:
        with urllib.request.urlopen(request, timeout=timeout) as answer:
            return json.load(answer)
    except urllib.error.HTTPError as refused:
        return {"http": refused.code}


def command(line: str):
    return call("POST", "command", line)


def clear(x: int, y: int, z: int) -> None:
    for species, _, _ in SUBJECTS:
        command(f"kill @e[type=subnautica:{species}]")
    for species in ("crashfish", "crabsquid"):
        command(f"kill @e[type=subnautica:{species}]")
    command(f"tp @s {x} {y + 2} {z} 0 0")
    call("POST", "wait?ticks=60")


def sheet(frames: list[tuple[str, pathlib.Path]]) -> pathlib.Path:
    """The subtitle corner of every frame that has one, stacked into a single sheet.

    Only the frames that caught something: seventy crops of an empty corner is a picture nobody
    can read, and most frames are empty because a subtitle is up for three seconds out of every
    event's cooldown. The subtitle box is drawn as a dark panel over whatever is behind it, so a
    frame is kept when enough of that corner has gone dark.
    """
    from PIL import Image, ImageDraw

    crops = []
    for label, path in frames:
        if not path.exists():
            continue
        shot = Image.open(path).convert("RGB")
        width, height = shot.size
        corner = shot.crop((int(width * 0.55), int(height * 0.66), width, int(height * 0.90)))
        small = corner.resize((corner.width // 3, corner.height // 3))
        pixels = list(small.getdata())
        white = sum(1 for red, green, blue in pixels if red > 200 and green > 200 and blue > 200) / len(pixels)
        if white > 0.005:
            crops.append((label, corner))
    if not crops:
        sys.exit("no frames to stack")
    wide = max(crop.width for _, crop in crops)
    tall = sum(crop.height for _, crop in crops)
    out = Image.new("RGB", (wide + 150, tall), (16, 16, 16))
    pen = ImageDraw.Draw(out)
    top = 0
    for label, crop in crops:
        out.paste(crop, (150, top))
        pen.text((6, top + crop.height // 2), label, fill=(255, 255, 255))
        pen.line([(0, top), (out.width, top)], fill=(90, 90, 90))
        top += crop.height
    where = SHOTS_DIR / "events-subtitles.png"
    out.save(where)
    return where


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--only", action="append", help="just this species; repeatable")
    arguments = parser.parse_args()

    try:
        if not json.load(urllib.request.urlopen(f"{BASE}/health", timeout=10)).get("clientReady"):
            sys.exit("the client is not ready")
    except OSError:
        sys.exit("no bridge on 9876; start a client with ./gradlew runClientBridge")

    options = SHOTS_DIR.parent / "options.txt"
    if options.exists() and "showSubtitles:true" not in options.read_text(encoding="utf-8", errors="ignore"):
        print(f"WARNING: {options} does not say showSubtitles:true; every frame will be blank", file=sys.stderr)

    call("POST", f"world?name={WORLD}&preset=flat&seed=1&gamemode=creative&cheats=true&recreate=false")
    for _ in range(90):
        state = call("GET", "state?sources=subnautica")
        if ((state.get("sources") or {}).get("subnautica") or {}).get("inWorld"):
            break
        time.sleep(4)
    else:
        sys.exit("the client never entered the world")
    call("POST", "action?name=confirm_world_warning")

    x, y, z = STAGE
    for line in ("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamerule doImmediateRespawn true",
                 "time set noon", "weather clear", "gamerule doDaylightCycle false"):
        command(line)
    command(f"forceload add {x - 32} {z - 32} {x + 32} {z + 32}")
    # A floor and eight blocks of water on it. The first run built the floor and forgot the
    # water: every swimmer drowned in air inside two minutes and the later frames are of an
    # empty stage.
    command(f"fill {x - 12} {y - 1} {z - 12} {x + 12} {y - 1} {z + 12} minecraft:white_concrete")
    command(f"fill {x - 12} {y} {z - 12} {x + 12} {y + 8} {z + 12} minecraft:water")
    command("gamemode survival")
    command(f"tp @s {x} {y + 2} {z} 0 0")
    for effect in ("resistance 3600 255", "regeneration 3600 10", "water_breathing 3600 0", "saturation 3600 10"):
        command(f"effect give @s minecraft:{effect} true")

    frames: list[tuple[str, pathlib.Path]] = []
    for species, many, expected in [s for s in SUBJECTS if not arguments.only or s[0] in arguments.only]:
        clear(x, y, z)
        for number in range(many):
            command(f"summon subnautica:{species} {x + number - 1} {y + 2} {z + 2} {{PersistenceRequired:1b}}")
        print(f"{species}: {expected}")
        for shot in range(SHOTS):
            if species in SIGHTED_AGAIN and shot:
                command(f"tp @s {x} {y + 2} {z - 70} 0 0")
                call("POST", "wait?ticks=30")
            command(f"tp @s {x} {y + 2} {z} 0 0")
            call("POST", f"wait?ticks={BETWEEN_SHOTS * 20}")
            call("POST", "action?name=close_screen")
            name = f"events-{species}-{shot}.png"
            call("POST", f"screenshot?name={name}")
            frames.append((f"{species} {shot}", SHOTS_DIR / name))

    if arguments.only and "crashfish" not in arguments.only:
        print(f"\nstacked into {sheet(frames)}")
        return

    # The crashfish has to be walked into, so it gets its own ending.
    clear(x, y, z)
    command(f"summon subnautica:crashfish {x} {y + 2} {z + 1} {{PersistenceRequired:1b}}")
    call("POST", "wait?ticks=40")
    command(f"tp @s {x} {y + 2} {z + 1}")
    call("POST", "wait?ticks=10")
    call("POST", "action?name=close_screen")
    call("POST", "screenshot?name=events-crashfish.png")
    frames.append(("crashfish", SHOTS_DIR / "events-crashfish.png"))
    print("crashfish: Crashfish explodes")

    print(f"\nstacked into {sheet(frames)}")


if __name__ == "__main__":
    main()
