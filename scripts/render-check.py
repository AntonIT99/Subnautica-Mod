"""Dives in the Crater and reports what P2's water actually did to the frame.

The roadmap's P2 is code without a verdict: the fog model is asserted to agree with itself, and
every box on its done-when list is a visual one taken under a rendering stack the mod does not
control. This is the pass that produces those numbers and those frames. It does not judge the look
- nobody can from a script - it establishes four things a look cannot:

  * that our fog events still reach the renderer under whichever of Sodium, Iris and Distant
    Horizons is installed, and under a shader pack when one is loaded,
  * that the colour and the view distance the renderer was handed are the ones WaterProfile
    predicts, at every depth, falling the whole way down,
  * that each of the four client switches withdraws its own half of the effect and nothing else,
  * what the frame rate is with our rendering on and with all four switches off, which is the
    nearest a development run can get to "the same scene without the mod".

One run covers one rendering stack, because Iris reads its pack from iris.properties at startup:

    ./gradlew runClientBridge                       (Sodium and Iris, no pack)
    ./gradlew runClientBridge -PwithoutIris         (plain vanilla rendering)
    ./gradlew runClientBridge -PwithDistantHorizons (adds the LOD renderer)

    python scripts/render-check.py --name sodium-iris

The label names the run in the frames and in the report it writes beside them, so six stacks can be
compared afterwards. Exit code 0 when every check passed, 1 otherwise.
"""

from __future__ import annotations

import argparse
import json
import math
import pathlib
import statistics
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

try:
    from PIL import Image, ImageChops
except ImportError:  # The frames are still written; only the comparison below needs it.
    Image = None

BASE = "http://127.0.0.1:9876"
OCEAN = "subnautica:crater"
SEA_LEVEL = 63
SCREENSHOTS = pathlib.Path(__file__).resolve().parent.parent / "run/bridge/screenshots"

# One save, kept between runs on purpose: the ladder visits a column 1 400 blocks deep, and a world
# recreated for every stack would spend most of each run generating the same chunks again.
WORLD = "subnautica-p2-render"
SEED = 4546

# WaterProfile.DEFAULT, mirrored so the check predicts the numbers from the model rather than
# reading them back from the same code that produced them. When these two disagree, either the
# profile was retuned and this line was not, or the renderer is not being handed the model.
#
# The surface colour is the Safe Shallows', and it is only the fallback now: the hue comes from
# whichever biome the camera is in, so the prediction below is made from the colour the renderer
# reports receiving rather than from this constant. The deep colour is still read from here,
# as the ratio the profile re-hues by.
SURFACE_COLOUR = 0x2E8FA8
DEEP_COLOUR = 0x05121E
DARKNESS_DEPTH = 600
NEAR_DISTANCE = 0.25
SURFACE_VISIBILITY = 44.0
DEEP_VISIBILITY = 9.0
DEEP_BRIGHTNESS = 0.25

# One column for the whole ladder, so it stays inside chunks the server has already built. The
# Grand Reef point from crater-survey.py, converted the way that script converts the wiki's
# coordinates - the wiki's z runs north, so ours is its negative. Measured: 459 blocks of open
# water over its floor, which is the only kind of place the bottom of the profile can be read in.
# The Crater's deep biomes are mostly caves *under* the seabed, and a teleport to 320 down over a
# shallow floor does not fail - it puts the camera inside rock, where our fog correctly does
# nothing and the run reads like a broken renderer.
COLUMN = (-900, 1430)
# Where the lit frames are taken instead: 31 blocks of water with the surface overhead. A deep
# column is a lightless shaft, and a screenshot in one is black whatever the fog does.
LIT_COLUMN = (65, 85)

# The ladder. 0.5 is "under the surface but only just", and 320 is where the profile bottoms out;
# the rest are the baseline's depths, so docs/test-bridge-baseline.md can be read beside this.
LADDER = [0.5, 4.0, 20.0, 50.0, 116.0, 220.0, 320.0]
# Depths worth a frame as well as a row, kept few because each costs a chunk load.
SHOT_DEPTHS = {4.0, 20.0, 116.0}
# Where the switches are exercised: deep enough that darkening and a closed view are both obvious,
# shallow enough that the frame is not black.
SWITCH_DEPTH = 12.0

checks: list[tuple[bool, str, str]] = []


def call(method: str, path: str, data: str | None = None, timeout: int = 300) -> dict:
    body = data.encode("utf-8") if data is not None else None
    request = urllib.request.Request(f"{BASE}/{path}", data=body, method=method)
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return json.load(response)


def command(text: str) -> None:
    call("POST", "command", text)


def wait(ticks: int) -> None:
    call("POST", f"wait?ticks={ticks}")


def sample() -> tuple[dict, dict, int]:
    """Our whole state source, the player, and the frame counter, from one read so they agree."""
    payload = call("GET", "state?sources=subnautica")
    source = (payload.get("sources") or {}).get("subnautica") or {}
    player = payload.get("player") or {}
    client = payload.get("client") or {}
    return source, player, int(client.get("fps") or 0)


def water_of(source: dict) -> dict:
    """Sea level, depth and the applied fog live under "water": the state is grouped, not flat."""
    return source.get("water") or {}


def check(passed: bool, description: str, detail: object = "") -> bool:
    checks.append((bool(passed), description, str(detail)))
    print(f"  {'PASS' if passed else 'FAIL'}  {description}" + (f"  [{detail}]" if detail != "" else ""))
    return bool(passed)


def shot(name: str) -> str:
    return str(call("POST", f"screenshot?name={urllib.parse.quote(name)}").get("file", ""))


def frame_difference(first: str, second: str) -> float | None:
    """How far apart two frames are, 0 to 255, as a mean over the pixels.

    This is the only thing in this file that looks at the picture rather than at what the renderer
    was handed, and it is here because reading a frame by eye got it wrong: Complementary's water
    was called "ours, kept" from a screenshot that looked like our teal, when switching our colour
    off moves that frame by 1.5 of 255 - which is nothing. A pack's own water can resemble ours
    closely enough to fool anyone; two frames differenced cannot be fooled.
    """
    if Image is None or not (first and second):
        return None
    with Image.open(first) as a, Image.open(second) as b:
        small_a = a.convert("RGB").resize((320, 200))
        small_b = b.convert("RGB").resize((320, 200))
    pixels = list(ImageChops.difference(small_a, small_b).getdata())
    return sum(sum(pixel) / 3 for pixel in pixels) / len(pixels)


# --- the model, as WaterProfile computes it -------------------------------------------------

def depth_fraction(depth: float) -> float:
    return min(max(depth / DARKNESS_DEPTH, 0.0), 1.0)


def remaining(fraction: float) -> float:
    return math.exp(-3.0 * fraction)


def brightness_at(depth: float) -> float:
    return DEEP_BRIGHTNESS + (1.0 - DEEP_BRIGHTNESS) * remaining(depth_fraction(depth))


def visibility_at(depth: float) -> float:
    return DEEP_VISIBILITY + (SURFACE_VISIBILITY - DEEP_VISIBILITY) * remaining(depth_fraction(depth))


def colour_at(depth: float, surface: int = SURFACE_COLOUR) -> tuple[float, float, float]:
    """The three channels the fog events are given, 0 to 1, truncated exactly as the record is.

    `surface` is the biome's own water fog colour, which is where the hue comes from; the profile
    supplies only the curve. The deep end is the surface colour scaled by the ratio DEFAULT holds
    between its two colours, which is what WaterProfile.withSurfaceColour does, so a biome keeps
    its hue into the dark instead of turning into the Safe Shallows' blue.
    """
    fraction = depth_fraction(depth)
    bright = brightness_at(depth)
    channels = []
    for shift in (16, 8, 0):
        start = surface >> shift & 0xFF
        reference = SURFACE_COLOUR >> shift & 0xFF
        ratio = 0.0 if reference == 0 else (DEEP_COLOUR >> shift & 0xFF) / reference
        end = min(max(round(start * ratio), 0), 255)
        channels.append(min(max(int((start + (end - start) * fraction) * bright), 0), 255) / 255.0)
    return channels[0], channels[1], channels[2]


def biome_colour(water: dict) -> int:
    """The hue the renderer says it was handed, as an integer."""
    text = str(water.get("biomeColour") or "#000000").lstrip("#")
    return int(text, 16)


# --- getting there ---------------------------------------------------------------------------

# How far the eye sits above the feet, so a teleport can be aimed at a depth rather than at a y.
EYE_HEIGHT = 1.62


def place(depth: float, column: tuple[int, int], look: tuple[int, int]) -> None:
    x, z = column
    yaw, pitch = look
    command(f"execute in {OCEAN} run tp @s {x} {SEA_LEVEL - depth - EYE_HEIGHT:.2f} {z} {yaw} {pitch}")


def dive(depth: float, column: tuple[int, int] = COLUMN, look: tuple[int, int] = (0, 0), settle: int = 4, tolerance: float = 1.5) -> dict:
    """Puts the camera at a depth in the ocean and reads the frame before it has drifted.

    A first visit to a column in a dimension 1 296 blocks tall takes the server tens of seconds,
    and a reading taken before the chunk is there is a reading of the empty chunk, so the arrival
    is waited for rather than slept through. Everything here is measured in spectator mode: a
    player in creative still sinks, and the first version of this waited out a sixty-second chunk
    load while the body fell seventy blocks past the depth it meant to measure. Our fog applies to
    a spectator exactly as it does to a diver - the camera's fluid is what both read - which is
    what makes a still camera an option at all.
    """
    water = {}
    for _ in range(8):
        place(depth, column, look)
        wait(settle)
        source, player, _ = sample()
        water = water_of(source)
        water["biome"] = source.get("biome", "")
        water["dimension"] = source.get("dimension", "")
        # The camera's height above or below the sea, which eyeDepth cannot give: it is clamped at
        # zero above the surface, so every reading out of the water reads as exactly 0.00.
        position = player.get("position") or [0.0, 0.0, 0.0]
        water["eyeY"] = position[1] + EYE_HEIGHT
        arrived = (abs(SEA_LEVEL - water["eyeY"] - depth) <= tolerance
                   and abs(position[0] - column[0]) < 2 and abs(position[2] - column[1]) < 2)
        if arrived:
            return water
    return water


def enter_column(column: tuple[int, int], probe_depth: float = 20.0) -> bool:
    """Waits for the server to build a column before anything in it is measured.

    A first visit to a column in a dimension 1 296 blocks tall takes tens of seconds. What is
    waited on is whether the camera's own block is water, because that is the one signal an
    unloaded chunk cannot fake: it answers air, while its biome answers the empty chunk's plains
    and its *previous* biome is still one of ours. Waiting on the biome is how the first version of
    this read the Grand Reef's numbers out of an empty chunk.
    """
    for _ in range(180):
        place(probe_depth, column, (0, 0))
        wait(10)
        source, player, _ = sample()
        position = player.get("position") or [0.0, 0.0, 0.0]
        # The position as well as the water: at the previous column the camera is in water too, and
        # a sample read before the teleport lands would otherwise pass for an arrival.
        if (water_of(source).get("fogApplied") and source.get("dimension") == OCEAN
                and abs(position[0] - column[0]) < 2 and abs(position[2] - column[1]) < 2):
            return True
    return False


def feature(name: str, enabled: bool) -> dict:
    return call("POST", f"action?name=set_render_feature&feature={name}&enabled={'true' if enabled else 'false'}")


def all_features(enabled: bool) -> None:
    for name in ("water", "fog", "lighting", "camera"):
        feature(name, enabled)


# --- the checks ------------------------------------------------------------------------------

def report_stack(label: str, expect_pack: bool) -> dict:
    stack = water_of(sample()[0]).get("stack") or {}
    print(f"\nRendering stack: {stack.get('rendering')}"
          f"  shader pack in use: {stack.get('shaderPackInUse')}"
          f"  Iris API revision: {stack.get('irisApiRevision')}")
    if expect_pack:
        # A pack that failed to load leaves a run that looks like a pass and proves nothing, so the
        # one thing worth failing on here is being asked for a pack and not having one.
        check(bool(stack.get("shaderPackInUse")), "the shader pack this run was named for is loaded", label)
    return stack


def check_ladder(label: str) -> list[dict]:
    print("\nApplied fog by depth")
    if not enter_column(COLUMN):
        check(False, "the deep column was built and is under water", f"{COLUMN} never answered with water")
        return []
    rows: list[dict] = []
    for depth in LADDER:
        water = dive(depth, look=(0, 10))
        red, green, blue = water.get("fogColour", {}).get("red", 0), water.get("fogColour", {}).get("green", 0), water.get("fogColour", {}).get("blue", 0)
        far = water.get("fogFar", 0.0)
        near = water.get("fogNear", 0.0)
        actual_depth = water.get("fogDepth", 0.0)
        rows.append({"depth": actual_depth, "red": red, "green": green, "blue": blue, "near": near, "far": far})
        print(f"  {actual_depth:7.2f} down   {round(red * 255):3d},{round(green * 255):3d},{round(blue * 255):3d}"
              f"   near {near:.2f}  far {far:6.2f}   biome {water.get('biomeColour')} {(water.get('biome') or '').split(':')[-1]}")

        # Our water also applies in the Overworld in this profile, so a cross-dimension teleport
        # that silently failed would hand back a plausible table measured in the wrong place.
        if not check(water.get("dimension") == OCEAN, f"the reading at {depth:.0f} down was taken in the Crater", water.get("dimension")):
            continue
        if not check(water.get("fogApplied") is True, f"our fog is applied at {depth:.0f} blocks down",
                     f"eyeDepth {water.get('eyeDepth')}, biome {water.get('biome')}"):
            continue
        wanted = colour_at(actual_depth, biome_colour(water))
        # One channel step of tolerance: the state is sampled a frame after the depth was read, and
        # both sides truncate a float to a byte.
        close = all(abs(a - b) <= 2.5 / 255.0 for a, b in zip((red, green, blue), wanted))
        check(close, f"colour matches the profile at {depth:.0f} down",
              f"wanted {round(wanted[0] * 255)},{round(wanted[1] * 255)},{round(wanted[2] * 255)}")
        check(abs(far - visibility_at(actual_depth)) <= 0.6, f"view distance matches the profile at {depth:.0f} down",
              f"wanted {visibility_at(actual_depth):.2f}")
        check(abs(near - NEAR_DISTANCE) < 0.001, f"near plane is still {NEAR_DISTANCE} at {depth:.0f} down", near)
        if depth in SHOT_DEPTHS:
            shot(f"{label}-depth-{depth:.0f}.png")

    # The shape of the table, not just its rows: water that stops darkening, or a view that stops
    # closing, is the regression this whole phase would show first.
    falling_colour = all(rows[i]["red"] >= rows[i + 1]["red"] and rows[i]["green"] >= rows[i + 1]["green"]
                         and rows[i]["blue"] >= rows[i + 1]["blue"] for i in range(len(rows) - 1))
    falling_view = all(rows[i]["far"] >= rows[i + 1]["far"] for i in range(len(rows) - 1))
    check(falling_colour, "every channel falls the whole way down")
    check(falling_view, "the view distance closes the whole way down",
          f"{rows[0]['far']:.1f} to {rows[-1]['far']:.1f} blocks")
    return rows


def check_surface(label: str) -> None:
    """Crosses the waterline a step at a time: above it our rendering must let go, below it hold.

    The failure this is looking for is the one the phase's own notes warn about - a camera on one
    side of the surface while the fog is on the other, which reads as a flicker rather than as a
    wrong number. It is swept rather than waited at, because a body left at the waterline sinks
    through it and then the test is measuring a dive.
    """
    print("\nThe surface, crossed a step at a time")
    enter_column(LIT_COLUMN, 8.0)
    disagreements = []
    stale = []
    for asked in (-3.0, -1.5, -0.6, 0.6, 1.5, 3.0):
        water = dive(asked, column=LIT_COLUMN, look=(0, 0), tolerance=0.4)
        # Measured from the camera, not from eyeDepth: Depths.below clamps at zero, so every
        # reading above the surface reports 0.00 and the two sides cannot be told apart by it.
        below = SEA_LEVEL - water.get("eyeY", SEA_LEVEL)
        applied = bool(water.get("fogApplied"))
        print(f"  camera {below:+6.2f} below the sea   fog applied {str(applied):5s}"
              f"   blue {round(water.get('fogColour', {}).get('blue', 0) * 255):3d}   far {water.get('fogFar', 0):6.2f}")
        if abs(below) < 0.15:
            continue
        if (below > 0) != applied:
            disagreements.append(f"{below:+.2f}")
        if below < 0 and (water.get("fogFar") or water.get("fogNear") or water.get("fogDepth")):
            stale.append(f"{below:+.2f}")
    check(not disagreements, "the fog is applied on exactly the frames the camera is under water",
          f"disagreed at {', '.join(disagreements)}" if disagreements else "6 crossings")
    check(not stale, "out of the water it leaves no numbers from the dive behind",
          f"stale at {', '.join(stale)}" if stale else "3 frames above the surface")
    shot(f"{label}-waterline.png")


def check_switches(label: str, pack_in_use: bool) -> dict:
    """Each switch withdraws its own half of the effect, and leaves the others alone.

    Twice over: in the numbers the renderer was handed, and in the frame it drew. The second is
    what says whether any of this reaches the player, and under a shader pack the answer is often
    no - which is the pack's right and not a failure, so it is only asserted when no pack is in
    use. Without a pack, a frame our switches cannot move is a renderer that is not running.
    """
    print("\nThe four client switches")
    all_features(True)
    enter_column(LIT_COLUMN, SWITCH_DEPTH)
    on = dive(SWITCH_DEPTH, column=LIT_COLUMN, look=(0, 0))
    reference = shot(f"{label}-switches-all-on.png")
    frames: dict[str, float] = {}
    check(on.get("fogApplied") is True and on.get("fogFar", 0) > 0, "with everything on, our colour and our distance are both applied", on.get("fogFar"))

    feature("water", False)
    wait(10)
    off = water_of(sample()[0])
    check(off.get("fogColour", {}).get("red", 1) == 0 and off.get("fogColour", {}).get("blue", 1) == 0,
          "water off withdraws our colour", off.get("fogColour"))
    check(off.get("fogFar", 0) > 0, "and leaves the view distance alone", off.get("fogFar"))
    frames["water"] = frame_difference(reference, shot(f"{label}-switch-water-off.png"))
    feature("water", True)

    feature("fog", False)
    wait(10)
    off = water_of(sample()[0])
    check(off.get("fogFar") == 0 and off.get("fogNear") == 0, "fog off withdraws our view distance", off.get("fogFar"))
    check(off.get("fogColour", {}).get("blue", 0) > 0, "and leaves the colour alone", off.get("fogColour"))
    frames["fog"] = frame_difference(reference, shot(f"{label}-switch-fog-off.png"))
    feature("fog", True)

    feature("lighting", False)
    wait(10)
    off = water_of(sample()[0])
    surface = colour_at(0.0, biome_colour(off))
    unlit = off.get("fogColour", {})
    check(all(abs(unlit.get(name, 0) - wanted) <= 2.5 / 255.0 for name, wanted in zip(("red", "green", "blue"), surface)),
          "lighting off holds the surface colour at depth",
          f"{round(unlit.get('red', 0) * 255)},{round(unlit.get('green', 0) * 255)},{round(unlit.get('blue', 0) * 255)}"
          f" against {round(surface[0] * 255)},{round(surface[1] * 255)},{round(surface[2] * 255)}")
    check(off.get("fogFar", 0) > 0, "and still closes the view with depth", off.get("fogFar"))
    frames["lighting"] = frame_difference(reference, shot(f"{label}-switch-lighting-off.png"))
    feature("lighting", True)

    # The sway is half a degree and invisible in a still frame, so the roll the event applied is
    # read instead. Several samples: a sine through zero is not evidence of a switch being off.
    rolls = []
    for _ in range(12):
        wait(4)
        rolls.append(abs(water_of(sample()[0]).get("cameraRoll", 0.0)))
    check(max(rolls) > 0.02, "with camera on, the view rolls underwater", f"largest roll {max(rolls):.3f} degrees")
    feature("camera", False)
    wait(10)
    rolls = []
    for _ in range(12):
        wait(4)
        rolls.append(abs(water_of(sample()[0]).get("cameraRoll", 0.0)))
    check(max(rolls) == 0.0, "camera off stops it dead", f"largest roll {max(rolls):.3f} degrees")
    feature("camera", True)

    switches = water_of(sample()[0]).get("switches") or {}
    check(all(switches.get(name) for name in ("water", "fog", "lighting", "camera")), "every switch is back on afterwards", switches)

    if any(value is None for value in frames.values()):
        print("\n  Pillow is not installed, so the frames were written but not compared.")
        return frames
    print("\nWhat reaches the picture, as a mean pixel difference out of 255")
    for name, value in frames.items():
        print(f"  {name + ' off':16s} moves the frame by {value:5.1f}")
    if pack_in_use:
        # No assertion: a pack owns its own water, and three of the four tried make ours invisible.
        # The number is the finding, and the finding belongs in the report rather than in a verdict.
        print("  a pack is in use, so these are reported and not judged")
    else:
        check(frames["water"] > 10.0, "without a pack, our colour visibly changes the frame", f"{frames['water']:.1f} of 255")
        check(frames["fog"] > 5.0, "without a pack, our view distance visibly changes the frame", f"{frames['fog']:.1f} of 255")
    return frames


def measure_frames(label: str, seconds: int, profiler: bool = False) -> dict:
    """The frame rate with our rendering on, and with all four switches off.

    A development run always contains this mod, so "the same scene without the mod" cannot be had
    literally. All four switches off is the closest thing there is: the events still fire and
    return immediately, so what the difference measures is the work the rendering does.
    """
    print("\nFrame time")
    results = {}
    enter_column(LIT_COLUMN, 20.0)
    if profiler:
        # No --timeout: a profiler that stops on its own uploads its result to spark's web
        # service, which would publish this project's data. It is stopped into a local file below.
        command("spark profiler start --thread *")
    for state_name, enabled in (("on", True), ("off", False)):
        all_features(enabled)
        dive(20.0, column=LIT_COLUMN, look=(45, 0), settle=60)
        rates = []
        for _ in range(seconds * 2):
            wait(10)
            rates.append(sample()[2])
        results[state_name] = {"min": min(rates), "mean": statistics.mean(rates), "median": statistics.median(rates), "max": max(rates)}
        print(f"  switches {state_name:3s}   min {min(rates):3d}  mean {statistics.mean(rates):5.1f}  median {statistics.median(rates):5.1f}  max {max(rates):3d}")
    if profiler:
        command("spark profiler stop --save-to-file")
        wait(60)
        print("  spark profile saved under run/bridge/config/spark/")
    all_features(True)
    # A flat reading is a capped client, not a free renderer. run/bridge/options.txt ships with
    # vsync on and maxFps 120, which held every sample at 118 whatever the rendering was doing.
    capped = all(results[state]["max"] - results[state]["min"] <= 2 for state in ("on", "off"))
    if capped:
        print("  the frame rate never moved: this client is capped, so these numbers are not a budget")
    results["capped"] = capped
    cost = results["off"]["mean"] - results["on"]["mean"]
    share = cost / results["off"]["mean"] * 100 if results["off"]["mean"] else 0.0
    # Milliseconds as well as frames, because a percentage of a frame rate is not comparable
    # across stacks: eight per cent of 425 fps and five per cent of 175 are the same fifth of a
    # millisecond, and it is the millisecond that has to fit in a budget.
    frame_on = 1000.0 / results["on"]["mean"] if results["on"]["mean"] else 0.0
    frame_off = 1000.0 / results["off"]["mean"] if results["off"]["mean"] else 0.0
    print(f"  our rendering costs {cost:.1f} fps of {results['off']['mean']:.1f}, {share:.1f} per cent"
          f" - {frame_on - frame_off:+.3f} ms on a {frame_off:.3f} ms frame")
    results["cost_fps"] = cost
    results["cost_percent"] = share
    results["cost_milliseconds"] = frame_on - frame_off
    results["frame_milliseconds_without"] = frame_off
    return results


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--name", required=True, help="label for this rendering stack, used in the frames and the report")
    parser.add_argument("--expect-pack", action="store_true", help="fail unless Iris reports a shader pack in use")
    parser.add_argument("--seconds", type=int, default=15, help="how long to sample the frame rate in each state")
    parser.add_argument("--skip-frames", action="store_true", help="skip the frame-rate measurement")
    parser.add_argument("--spark", action="store_true", help="run the spark profiler across the frame measurement and save it locally")
    parser.add_argument("--frames-only", action="store_true", help="measure only the frame rate, for a stack whose checks already passed")
    parser.add_argument("--recreate", action="store_true", help="throw the saved world away and generate it again")
    arguments = parser.parse_args()
    label = arguments.name

    try:
        call("GET", "health")
    except urllib.error.URLError as error:
        print(f"No bridge on {BASE}: {error}. Start ./gradlew runClientBridge first.")
        return 1

    print(f"Opening {WORLD}" + (" from scratch" if arguments.recreate else ""))
    query = (f"world?name={WORLD}&preset=normal&seed={SEED}&gamemode=creative&cheats=true"
             f"&recreate={'true' if arguments.recreate else 'false'}")
    try:
        call("POST", query, timeout=600)
    except urllib.error.HTTPError as error:
        # 409 is the bridge refusing to load a world while one is open, which is what a second run
        # against the same client meets. Leaving saves it, so this costs nothing.
        if error.code != 409:
            raise
        call("POST", "leave", timeout=300)
        call("POST", query, timeout=600)
    for _ in range(120):
        wait(5)
        if sample()[1]:
            break
    else:
        print("The client never reached a world. If it is sitting on the backup dialog, this run "
              "needs --recreate once; after that the warning is confirmed and reopening is silent.")
        return 1
    # Our dimension makes this a world "using experimental settings", so without this the next run
    # stops at a dialog a bridged client cannot answer, and the expensive world has to be built
    # again every time.
    call("POST", "action?name=confirm_world_warning")

    # Spectator, because this is a survey rather than a dive: see dive() for what sinking cost the
    # first version of it. One frame is taken in creative at the end, for a player's-eye record.
    command("gamemode spectator")
    command("time set noon")
    command("weather clear")
    command("gamerule doDaylightCycle false")
    # Every frame here follows a teleport, and the chat feedback from them covers a third of the
    # picture. The frames are the evidence this run exists to produce, so quiet the commands.
    command("gamerule sendCommandFeedback false")
    wait(20)

    stack = report_stack(label, arguments.expect_pack)
    if arguments.frames_only:
        frames = measure_frames(label, arguments.seconds, arguments.spark)
        path = SCREENSHOTS / f"{label}-frame-report.json"
        path.write_text(json.dumps({"label": label, "stack": stack, "frames": frames}, indent=2), encoding="utf-8")
        print(f"\nFrames only. Report: {path}")
        return 0

    rows = check_ladder(label)
    check_surface(label)
    frames = check_switches(label, bool(stack.get("shaderPackInUse")))
    frame_rates = {} if arguments.skip_frames else measure_frames(label, arguments.seconds, arguments.spark)

    # One frame as a player sees it, hand and HUD included, since everything above is a spectator's
    # view. Taken last because creative sinks and nothing after it needs the camera to stay put.
    command("gamemode creative")
    dive(8.0, column=LIT_COLUMN, look=(0, -10))
    print(f"\nPlayer's-eye frame: {shot(f'{label}-players-eye.png')}")

    SCREENSHOTS.mkdir(parents=True, exist_ok=True)
    report = {"label": label, "stack": stack, "ladder": rows, "switchFrameDifference": frames, "frames": frame_rates,
              "checks": [{"passed": passed, "description": description, "detail": detail} for passed, description, detail in checks]}
    path = SCREENSHOTS / f"{label}-render-report.json"
    path.write_text(json.dumps(report, indent=2), encoding="utf-8")

    failed = [description for passed, description, _ in checks if not passed]
    print(f"\n{len(checks) - len(failed)} of {len(checks)} checks passed. Report: {path}")
    for description in failed:
        print(f"  failed: {description}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
