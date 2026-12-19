"""Stands every donor's model of a species side by side in a client and photographs them.

    python scripts/model-check.py                       # the species never looked at
    python scripts/model-check.py --species biter       # one species
    python scripts/model-check.py --species all         # all 24

`docs/porting-creatures.md` says looking at a model beside one known to be right is not optional,
and it is the step that keeps getting skipped: the biter, the blighter and the four small fish
were all built while the test bridge was down, so 43 models went in unseen. The faults this
catches do not fail a test - a texture on the wrong body, rotations negated twice, a donor's
render scale left behind - they just draw the wrong animal.

What it builds: a white platform in the Overworld at noon, a banded floor, and the whole species in
a row on it, with a marker post beside them for anything short enough that a post helps. How it
photographs them depends on how big they are. A species that fits against a back wall is shot from
the side, as everything up to the crabsnake is. A leviathan is shot from straight above over the
banded floor, which is how the leviathans' lengths were measured in the first place and needs no
wall 130 blocks tall. The row frame is taken only when the whole row fits inside a camera distance
a client will actually draw; past that the models are shot one at a time and the run says so.

The sizes come from the table in `docs/porting-creatures.md`, never from the hitbox. A leviathan
carries a capped box amidships - a Ghost's is 4 x 4 - and the animal drawn around it is 107 blocks
long. White concrete because it is neutral - that is the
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
ENTITIES_DOC = ROOT / "docs/porting-creatures.md"
# Minecraft refuses a /fill of more than 32768 blocks, and the bridge answers ok to a refused
# command exactly as it does to one that worked. Sized from the hitbox the stage was a few
# thousand blocks and nobody ever met the limit; sized from a leviathan's real length every one
# of them clears it - the Sea Dragon's clearing pass alone is 196,080 blocks - so the stage would
# have been built out of nothing and the frames blamed on the model.
FILL_LIMIT = 32768
# As tall as the species is long is the right ruler for a fish and an absurdity for a leviathan:
# the Sea Emperor's post would stand to y 380 in a world that stops at 320, where setblock fails
# as quietly as fill does. Past this the striped floor is the ruler instead, which is the one the
# animal is lying on anyway.
POST_MAX = 12
# How tall a back wall is worth building. Past it the subject is photographed from above over the
# striped floor instead, which is how the leviathans were measured in the first place.
WALL_MAX = 48
# Minecraft's field of view is 70 degrees, so a span of s blocks needs about s / 1.4 of distance;
# a quarter again leaves the subject off the edges of the frame.
FIT = 1.4
MARGIN = 1.25
# How far back the camera may go: twelve chunks, the render distance a development client is
# usually left at. Beyond its own render distance the client draws no chunk and the frame comes
# back empty, which looks exactly like a model that failed to spawn. A row of four Sea Dragons
# would need 640 blocks; they are photographed one at a time instead.
MAX_CAMERA = 192.0
# Past eight chunks the frame depends on a setting this script cannot read, so it says so.
SAFE_CAMERA = 128.0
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
# A row of the size table: "| Reaper Leviathan | 55 m | Ghost Leviathan | 107 m, juvenile 67 m |".
# Two species to a line, and the first figure of a cell is the species' own - the qualifiers after
# it are a juvenile, a young one, or the wiki's range.
LENGTH_CELL = re.compile(r"\|\s*([A-Z][A-Za-z' ]+?)\s*\|\s*([0-9.]+)\s*m[^|]*")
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
    """Put the camera `distance` south of a point and tilt it onto that point.

    The eye rises to meet a subject taller than the camera stands. Pinned to the floor it worked
    for everything a metre long and tilts almost vertically at a leviathan: aiming at the middle
    of a 107-block Ghost from a block above the floor is a 60-degree look upward, which puts the
    near flank across the whole frame and the rest of the animal behind it. Level with the middle
    the pitch falls to nothing and the animal lies across the picture at its own proportions."""
    eye = max(STAGE[1] + 1.0, at_y)
    pitch = math.degrees(math.atan2(eye - at_y, distance))
    command(f"tp @s {at_x} {eye - EYE_HEIGHT} {at_z + distance} 180 {pitch:.1f}")


def overhead(at_x: float, at_y: float, at_z: float, height: float):
    """Put the camera `height` above a point and look straight down on it.

    The frame for anything too big to stand against a wall. The backdrop is the striped floor,
    which is neutral, lit the same everywhere and carries a metre ruler under the whole animal -
    and looking down is how the leviathans' lengths were measured, so a frame here can be held
    against the figures in docs/porting-creatures.md without converting anything."""
    command(f"tp @s {at_x} {at_y + height - EYE_HEIGHT} {at_z} 180 90")


def fill(x1: int, y1: int, z1: int, x2: int, y2: int, z2: int, block: str):
    """A /fill of any size, cut into slabs Minecraft will accept.

    One command per slab, split along x because that is the long axis of every stage here. The
    whole point is that the refusal it replaces is invisible: /command answers {"ok":true} to a
    fill of 196,080 blocks and places none of them."""
    lo_x, hi_x = min(x1, x2), max(x1, x2)
    depth = (abs(y2 - y1) + 1) * (abs(z2 - z1) + 1)
    step = max(1, FILL_LIMIT // max(1, depth))
    at = lo_x
    while at <= hi_x:
        command(f"fill {at} {y1} {z1} {min(at + step - 1, hi_x)} {y2} {z2} {block}")
        at += step


def needs_render(distance: float, label: str):
    """Say when a frame depends on the client's render distance, which no command here can set.

    An empty frame and a frame of a model that never spawned look identical, and the census that
    guards the second one passes cheerfully while the first happens."""
    if distance > SAFE_CAMERA:
        print(f"  {label}: camera {distance:.0f} blocks back; the client needs a render distance "
              f"of at least {math.ceil(distance / 16) + 1} chunks or the frame is empty.")


def species_length(species: str) -> float:
    """How long the species is, read from the size table in docs/porting-creatures.md.

    The hitbox is not this number and must not be used for it. A leviathan carries a capped box
    amidships - a Ghost's is 4 x 4 - while the animal drawn around it is 107 blocks long, so a
    frame built from the box put the camera eight blocks from a creature longer than the stage.
    The table is the mod's one record of the figure every model is scaled to, the same way the
    enums are its record of which models exist."""
    text = ENTITIES_DOC.read_text(encoding="utf-8")
    table = dict((name.strip().lower().replace(" ", "_"), float(metres))
                 for name, metres in LENGTH_CELL.findall(text))
    # The registry drops the word the wiki keeps: sea_emperor_baby against the table's
    # sea_emperor_leviathan_baby. Tried both ways round rather than kept as a list of exceptions,
    # which would be one more thing to forget when a species is renamed.
    for key in (species, species.replace("_leviathan", ""), species.replace("_", "_leviathan_", 1)):
        if key in table:
            return table[key]
    for key, metres in table.items():
        if key.replace("_leviathan", "") == species.replace("_leviathan", ""):
            return metres
    # Names what was read, not only what was wanted: the two differ exactly when somebody has
    # reformatted a cell, and a row that no longer matches "| Name | 55 m |" drops out of the
    # table without a word. Saying "34 rows read, nearest sea_emperor_leviathan" points at the
    # row; saying "no length for sea_emperor_baby" points at the species, which is innocent.
    near = sorted(key for key in table if any(word in key for word in species.split("_")))
    sys.exit(f"{species} has no length in docs/porting-creatures.md. {len(table)} rows read"
             + (f"; nearest {', '.join(near[:4])}" if near else "; no row resembles it")
             + '. A cell no longer shaped "| Name | 55 m |" leaves the table silently, so look at '
               "the row before adding another.")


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


def stage(length: float, count: int, spacing: float, from_above: bool):
    """A white floor, a back wall where one is worth building, and a banded post for scale.

    White concrete because it is neutral and bright: this is the floor that settled the
    peepers-are-black question, where every model read as a silhouette until the glowing layer
    came off. A back wall as well as a floor, or a small fish is photographed against the sky and
    its outline is the only thing the frame shows.

    A leviathan gets no wall. The frame that holds a 107-block animal is 134 blocks tall, and a
    wall that size is 80,000 blocks of concrete to stand behind one photograph; it is shot from
    above over the floor instead, which needs no wall and carries the ruler under the animal."""
    x, y, z = STAGE
    run = round(spacing * count + 6)
    # Deep enough to hold the animal across as well as along. Seventeen blocks is the whole stage
    # for a fish and a sliver under a Sea Dragon, which measures 40 to 57 blocks across its arms.
    reach = max(10, round(length * 0.75)) if from_above else 10
    near, far = z - reach + 4, z + reach
    fill(x - 4, y - 1, near, x + run, y - 1, far, "white_concrete")
    # The floor banded, so each frame carries a ruler at the models' own depth. Without it a frame
    # says which model is longer and never how long any of them is, and a species scaled to half a
    # metre looked about a metre with nothing to check it against.
    # One stripe every metre is a ruler under a fish and invisible under a leviathan: from the
    # 161 blocks a Sea Emperor needs, a one-block band is under a pixel and the floor reads as
    # flat grey. Ten metres at that range is a band the eye can count, and it cuts the Sea
    # Dragon's stage from 473 commands to 150.
    step = 10 if from_above else 2
    for stripe in range(-4, run + 1, step):
        fill(x + stripe, y - 1, near, x + stripe, y - 1, far, "light_gray_concrete")
    wall = 0 if from_above else min(WALL_MAX, max(14, round(length * MARGIN)))
    if wall:
        fill(x - 4, y, near, x + run, y + wall, near, "white_concrete")
    # Cleared to whatever the tallest thing here could be, so a stage built for a leviathan does
    # not leave its wall standing behind the next species photographed on the same spot.
    fill(x - 4, y, near + 1, x + run, y + max(wall, POST_MAX) + 1, far, "air")
    # A ruler the eye can count: one block per metre, up to a post that still fits the frame and
    # the world's build height. Seen from directly above a post is a single block, so a species
    # photographed that way gets none and reads its scale off the floor.
    post = 0 if from_above else max(1, min(round(length), POST_MAX))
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
    # The species' length, not its hitbox. found[0]["width"] is the box, which for every
    # leviathan is capped at 4 and says nothing about the animal drawn around it.
    length = species_length(species)
    box = found[0]["width"]
    print(f"\n{species}  -  {len(found)} models, {length:g} m long, box {box:g}")
    print(f"  {'model':<12} {'donor':<34} {'scale':>6} {'box w x h':>12}  licence")
    for v in found:
        print(f"  {v['name']:<12} {v['donor']:<34} {v['scale']:>6.3f} {v['width']:>5.2f} x {v['height']:<4.2f}  {v['licence']}")

    clear()
    gap = spacing_for(length)
    # Side-on against a wall while the wall is a sane size; from above once it is not.
    from_above = length * MARGIN > WALL_MAX
    post = stage(length, len(found), gap, from_above)
    x, y, z = STAGE
    for v in found:
        at = x + gap * v["ordinal"]
        # Yaw 90 turns every model's flank to a camera looking north. Left to spawn whatever
        # facing it liked, half a row stands edge-on and reads as a sliver a third the length of
        # its neighbour - the first boomerang row looked like nine wildly different sizes and was
        # nine fish pointing different ways.
        # Size:1f, or every frame is of an individual rather than of the model: Fauna rolls a
        # size within 15% on each spawn, so the same variant photographed twice differs by up to
        # a third and a row of three reads as three scales that were never set.
        command(f"summon subnautica:{species} {at} {y + 1} {z} "
                f"{{Variant:{v['ordinal']},Size:1f,Rotation:[90f,0f],NoAI:1b,Invulnerable:1b,"
                f"Silent:1b,PersistenceRequired:1b}}")
    call("POST", "wait?ticks=40")

    standing = census(species)
    ok = standing >= len(found)
    print(f"  {'PASS' if ok else 'FAIL'}  every model the enum declares is standing  "
          f"[{standing} of {len(found)}]")

    # The row, from far enough back that the whole species is in one frame and scales compare.
    # Half a length past the outermost model at each end, which the old framing left out: it fitted
    # the distance between the first and last model and cut both of them in half.
    run = gap * (len(found) - 1)
    span = run + length
    distance = max(5.0, span / FIT * MARGIN)
    if distance <= MAX_CAMERA:
        needs_render(distance, "row")
        aim(x + run / 2, y + 1 + max(post, length) / 2.0, z, distance)
        shoot(f"models-{species}-row", CHAT_FADE)
    else:
        # Said rather than skipped quietly: an absent row frame is otherwise read as a failed run.
        print(f"  no row frame: the whole row needs a camera {distance:.0f} blocks back, "
              f"past the {MAX_CAMERA:.0f} a client will draw. The models are shot one by one.")

    for v in found:
        at = x + gap * v["ordinal"]
        # From the species' length and the model's own height, whichever needs more room.
        alone = max(2.0, max(length, v["height"]) / FIT * MARGIN)
        if from_above:
            overhead(at, y + 1, z, alone)
        else:
            aim(at, y + 1 + min(length, v["height"]) / 2.0, z, alone)
        needs_render(alone, v["name"])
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
