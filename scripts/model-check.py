"""Stands every donor's model of a species side by side in a client and photographs them.

    python scripts/model-check.py                       # the species never looked at
    python scripts/model-check.py --species biter       # one species
    python scripts/model-check.py --species all         # all 24

`docs/porting-creatures.md` says looking at a model beside one known to be right is not optional,
and it is the step that keeps getting skipped: the biter, the blighter and the four small fish
were all built while the test bridge was down, so 43 models went in unseen. The faults this
catches do not fail a test - a texture on the wrong body, rotations negated twice, a donor's
render scale left behind - they just draw the wrong animal.

What it builds: a white platform in the Overworld at noon, a marker post as tall as the species is
long, and the whole species in a row beside it. White concrete because it is neutral - that is the
floor that settled the peepers-are-black question, where a vanilla cod in the same frame was lit
correctly. The models hold still (`NoAI`) and cannot drown (`Invulnerable`), since a `WaterAnimal`
suffocates in air and would die mid-shoot.

What it checks, as opposed to what it photographs: that every variant the enum declares actually
spawns, counted through the bridge's `fauna_census` rather than assumed from the summon command
returning quietly. Everything else here is for the eye, and the numbers are printed beside each
frame so the eye has something to hold them against.

The frames land in `run/bridge/screenshots/models-<species>-*.png`.
"""

from __future__ import annotations

import argparse
import json
import math
import pathlib
import re
import sys
import urllib.error
import urllib.request

BASE = "http://127.0.0.1:9876"
ROOT = pathlib.Path(__file__).resolve().parent.parent
ENTITIES = ROOT / "src/main/java/com/subnautica/entity"

# Nothing of the Crater here: a model is judged on its own, in air, on a neutral floor. High
# above a flat world, so no terrain, no shadow of a hill and full sky light on every model alike.
STAGE = (3000, 200, 3000)
WORLD = "subnautica-models"
# Minecraft fades a chat line after ten seconds, but only while the chat screen is shut, and the
# bridge leaves it open after running a command. So every frame closes it first and then waits the
# fade out; without the close the first run's errors sat in the picture through the whole session.
CHAT_FADE = 220
# A teleport puts the camera's FEET where it is told; the eye is this much higher. Aiming without
# it shoots every subject from 1.62 blocks too high with the view level, which drops a small fish
# to the bottom of the frame and points the middle of the picture at the wall behind it.
EYE_HEIGHT = 1.62

# The ones the roadmap records as built while the bridge was down, in the order they were built.
UNSEEN = ["biter", "blighter", "boomerang", "holefish", "reginald", "eyeye"]

# A constant per model. Chunked rather than matched line by line, because the enums do not share
# one shape: some name a texture beside the model and some reuse the model's name for it, some
# and Spotless wraps a long one onto a second line. What every one of them does have is a name, a
# donor and a licence either side of its egg, and usually a body.
CONSTANT = re.compile(r"^ {4}([A-Z][A-Z_0-9]*)\(", re.M)
# Three floats or four: the fourth is the lift, which a model needs when its donor drew it off
# its own floor. Matching only three read a lifted body as no body at all and reported the
# interface's defaults - zoli's blighter came back as 1.0 scale in a 1x1 box, minutes after it
# had been given 2.4 in a 1.5 x 0.9 one.
BODY = re.compile(r"new Body\((-?[0-9.]+)F,\s*(-?[0-9.]+)F,\s*(-?[0-9.]+)F(?:,\s*(-?[0-9.]+)F)?\)")
STRING = re.compile(r'"([^"]*)"')
# Donor and licence are sometimes a shared constant rather than a literal - Pack4546B.DONOR, or a
# species' own Shared.FLOW_DONOR - so the literals of the whole entity package are read once and
# the identifier looked up. Missing that, a comparison table credits a model to "?".
NAMED = re.compile(r'\b([A-Z][A-Z_0-9]{2,})\s*=\s*"([^"]*)"')


def call(method: str, path: str, body: str | None = None, timeout: int = 600):
    request = urllib.request.Request(f"{BASE}/{path}", data=(body.encode() if body else None), method=method)
    with urllib.request.urlopen(request, timeout=timeout) as answer:
        return json.load(answer)


def command(line: str):
    return call("POST", "command", line)


def aim(at_x: float, at_y: float, at_z: float, distance: float):
    """Put the camera `distance` south of a point and tilt it onto that point."""
    eye = STAGE[1] + 1.0
    pitch = math.degrees(math.atan2(eye - at_y, distance))
    command(f"tp @s {at_x} {eye - EYE_HEIGHT} {at_z + distance} 180 {pitch:.1f}")


def shoot(name: str, settle: int):
    """Shut the chat screen, let what is on it fade, then take the frame."""
    call("POST", "action?name=close_screen")
    call("POST", f"wait?ticks={settle}")
    call("POST", f"screenshot?name={name}.png")


def arguments(chunk: str, constants: dict[str, str]) -> list[str]:
    """The constant's arguments up to its egg, as text, with named constants resolved."""
    if "new Egg" not in chunk:
        return []
    head = chunk[chunk.index("(") + 1:chunk.index("new Egg")]
    values = []
    for token in head.split(","):
        token = token.strip()
        if not token:
            continue
        literal = STRING.fullmatch(token)
        values.append(literal.group(1) if literal else constants.get(token.split(".")[-1], token))
    return values


def variants(species: str) -> list[dict]:
    """The species' enum, read from its source: the enum is the record of what exists."""
    wanted = species.replace("_", "").lower()
    path = next((p for p in ENTITIES.glob("*Variant.java") if p.stem[:-7].lower() == wanted), None)
    if path is None:
        sys.exit(f"no variant enum for {species}")
    text = path.read_text(encoding="utf-8")
    constants = dict(NAMED.findall(text))
    shared = ENTITIES / "Pack4546B.java"
    if shared.exists():
        constants.update(NAMED.findall(shared.read_text(encoding="utf-8")))

    starts = [(m.start(), m.group(1)) for m in CONSTANT.finditer(text)]
    found = []
    for index, (at, name) in enumerate(starts):
        end = starts[index + 1][0] if index + 1 < len(starts) else len(text)
        chunk = text[at:end]
        close = chunk.find(");")
        if close != -1:
            chunk = chunk[:close + 2]
        body = BODY.search(chunk)
        before_egg = arguments(chunk, constants)
        found.append({
            "name": name, "ordinal": index,
            # The interface's own defaults, for a variant that declares no body.
            "scale": float(body.group(1)) if body else 1.0,
            "width": float(body.group(2)) if body else 1.0,
            "height": float(body.group(3)) if body else 1.0,
            "lift": float(body.group(4)) if body and body.group(4) else 0.0,
            "donor": before_egg[-2] if len(before_egg) >= 2 else "?",
            "licence": before_egg[-1] if len(before_egg) >= 2 else "?",
        })
    if not found:
        sys.exit(f"{path.name} parsed to nothing; the enum's shape must have changed")
    return found


def clear():
    """Empty the stage of every species, not just the one about to be photographed.

    Killing only the species being shot left the previous one standing in the same row: a frame
    labelled "biter" held seven biters and nine boomerangs, and the extra bodies were read as
    biters until two frames were compared. By type rather than by volume, because a volume
    selector run from the console matches nothing here while a type selector works."""
    standing = call("POST", "action?name=fauna_census&radius=512").get("result") or {}
    # The enums say what could be here; the census says what is. Anything the enums do not cover
    # - a creature summoned by another check, a species whose enum was renamed - is still in the
    # frame, and a frame with a stranger in it is how a wrong model got reported as a right one.
    present = [key.split(".", 1)[1] for key in standing if key.startswith("fauna.")]
    for name in sorted(set(species_names()) | set(present)):
        command(f"kill @e[type=subnautica:{name}]")
    # Waited for rather than assumed: a killed creature plays a twenty-tick death animation and
    # is still counted while it does, so a fixed ten-tick pause read the stage as occupied and
    # stopped the run on a stage that was in fact clearing normally.
    for _ in range(20):
        call("POST", "wait?ticks=10")
        if not total_standing():
            return
    sys.exit("the stage will not clear; something is still standing in it")


def species_names() -> list[str]:
    """Every species with a variant enum, under the id it is registered as.

    CamelCase to snake_case rather than a plain lowercase: the registry calls them cave_crawler
    and lava_larva, and a lowercased CaveCrawlerVariant is cavecrawler, which is not an entity
    type. `kill @e[type=subnautica:cavecrawler]` fails quietly, so the stage kept eight crawlers
    nobody had asked for and the run stopped on a stage it had just tried to clear."""
    return sorted(re.sub(r"(?<!^)(?=[A-Z])", "_", p.stem[:-7]).lower()
                  for p in ENTITIES.glob("*Variant.java") if p.stem != "FaunaVariant")


def spacing_for(length: float) -> float:
    """Far enough apart not to overlap, close enough that the row still fills a frame."""
    return max(1.5, length * 1.8)


def stage(length: float, count: int, spacing: float):
    """A white floor and back wall, and a post as tall as the animal is long, banded every metre.

    White concrete because it is neutral and bright: this is the floor that settled the
    peepers-are-black question, where every model read as a silhouette until the glowing layer
    came off. A back wall as well as a floor, or a small fish is photographed against the sky and
    its outline is the only thing the frame shows."""
    x, y, z = STAGE
    run = spacing * count + 6
    command(f"fill {x - 4} {y - 1} {z - 6} {round(x + run)} {y - 1} {z + 10} white_concrete")
    # Every other floor block shaded, so each frame carries a one-metre ruler at the models' own
    # depth. Without it a frame says which model is longer and never how long any of them is, and
    # a species scaled to half a metre looked about a metre with nothing to check it against.
    for stripe in range(-4, round(run) + 1, 2):
        command(f"fill {x + stripe} {y - 1} {z - 6} {x + stripe} {y - 1} {z + 10} light_gray_concrete")
    command(f"fill {x - 4} {y} {z - 6} {round(x + run)} {y + 14} {z - 6} white_concrete")
    command(f"fill {x - 4} {y} {z - 5} {round(x + run)} {y + 14} {z + 10} air")
    # A ruler the eye can count: one block per metre of the species' length, banded light and dark.
    post = max(1, round(length))
    for metre in range(post):
        block = "black_concrete" if metre % 2 == 0 else "light_gray_concrete"
        command(f"setblock {x - 3} {y + metre} {z} {block}")
    return post


def total_standing() -> int:
    """Every creature of ours the server can see, of any species."""
    answer = call("POST", "action?name=fauna_census&radius=128")
    return int((answer.get("result") or {}).get("faunaTotal", 0))


def census(species: str) -> int:
    """How many of the species the server can see, counted by the bridge rather than assumed.

    A summon command that fails says nothing back through the bridge, so counting is the only way
    to know a model is actually standing there to be photographed."""
    answer = call("POST", "action?name=fauna_census&radius=128")
    counts = answer.get("result") or {}
    return int(counts.get(f"fauna.{species}", 0))


def look(species: str) -> dict:
    found = variants(species)
    length = found[0]["width"]
    print(f"\n{species}  -  {len(found)} models, scaled to {length:g} m")
    print(f"  {'model':<12} {'donor':<34} {'scale':>6} {'box w x h':>12}  licence")
    for v in found:
        print(f"  {v['name']:<12} {v['donor']:<34} {v['scale']:>6.3f} {v['width']:>5.2f} x {v['height']:<4.2f}  {v['licence']}")

    clear()
    gap = spacing_for(length)
    post = stage(length, len(found), gap)
    x, y, z = STAGE
    for v in found:
        at = x + gap * v["ordinal"]
        # Yaw 90 turns every model's flank to a camera looking north. Left to spawn whatever
        # facing it liked, half a row stands edge-on and reads as a sliver a third the length of
        # its neighbour - the first boomerang row looked like nine wildly different sizes and was
        # nine fish pointing different ways.
        command(f"summon subnautica:{species} {at} {y + 1} {z} "
                f"{{Variant:{v['ordinal']},Rotation:[90f,0f],NoAI:1b,Invulnerable:1b,"
                f"Silent:1b,PersistenceRequired:1b}}")
    call("POST", "wait?ticks=40")

    standing = census(species)
    ok = standing >= len(found)
    print(f"  {'PASS' if ok else 'FAIL'}  every model the enum declares is standing  "
          f"[{standing} of {len(found)}]")

    # The row, from far enough back that the whole species is in one frame and scales compare.
    # The field of view is 70 degrees, so a run of w blocks needs about w / 1.4 to fit.
    run = gap * (len(found) - 1)
    aim(x + run / 2, y + post / 2.0, z, max(5.0, run / 1.4 + 2))
    shoot(f"models-{species}-row", CHAT_FADE)

    for v in found:
        at = x + gap * v["ordinal"]
        aim(at, y + v["height"] / 2.0, z, max(2.0, max(v["width"], v["height"]) * 2.0))
        shoot(f"models-{species}-{v['ordinal']}-{v['name'].lower()}", 20)

    return {"species": species, "models": found, "standing": standing, "passed": ok}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--species", default=",".join(UNSEEN),
                        help="comma-separated, or 'all' for every species with an enum")
    args = parser.parse_args()

    if args.species == "all":
        wanted = species_names()
    else:
        wanted = [s.strip() for s in args.species.split(",") if s.strip()]

    try:
        call("GET", "health", timeout=10)
    except Exception:
        sys.exit("no bridge on 127.0.0.1:9876 - start a client with ./gradlew runClientBridge")

    try:
        call("POST", f"world?name={WORLD}&preset=flat&seed=1&gamemode=creative&cheats=true&recreate=false")
    except urllib.error.HTTPError:
        pass
    for _ in range(120):
        call("POST", "wait?ticks=5")
        state = call("GET", "state?sources=subnautica")
        if ((state.get("sources") or {}).get("subnautica") or {}).get("inWorld"):
            break
    call("POST", "action?name=confirm_world_warning")
    for line in ("gamerule sendCommandFeedback false", "gamemode spectator", "time set noon",
                 "weather clear", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                 "gamerule doWeatherCycle false"):
        command(line)

    # Stand in the stage and wait for its chunks before building: a fill into unloaded chunks
    # fills nothing, says "That position is not loaded", and leaves the models floating in the sky.
    x, y, z = STAGE
    command(f"forceload add {x - 16} {z - 16} {x + 64} {z + 16}")
    command(f"tp @s {x} {y + 2} {z + 8} 180 0")
    call("POST", "wait?ticks=60")

    results = [look(species) for species in wanted]
    failed = [r["species"] for r in results if not r["passed"]]
    shots = ROOT / "run/bridge/screenshots"
    print(f"\n{len(results) - len(failed)} of {len(results)} species stood up every model they declare.")
    if failed:
        print(f"  missing models in: {', '.join(failed)}")
    print(f"Frames: {shots}")
    (shots / "model-check-report.json").write_text(json.dumps(results, indent=2), encoding="utf-8")


if __name__ == "__main__":
    main()
