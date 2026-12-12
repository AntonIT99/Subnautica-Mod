#!/usr/bin/env python3
"""Compare the donor mods' creature models, so a species can be taken rather than rebuilt.

    python scripts/survey-donor-models.py

Reads every jar and zip under ../Resources without unpacking them, pulls the metadata out of each
GeckoLib geometry, and matches it to the texture and animation file that share its name. The
result is docs/donor-models.md: one row per creature per donor, with the numbers that decide
which copy to take.

The number that matters most is the bone count. A geometry whose cubes all sit in one bone is a
statue - no tail, no fins, nothing an animation can turn - and that is invisible from the file
name, the licence and the file size alike. `mcnautica`'s peeper looked like a free gift until it
was opened; eighteen cubes, one bone.

Re-run after adding a donor; the output is committed.
"""

from __future__ import annotations

import json
import pathlib
import re
import struct
import zipfile
from collections import defaultdict
from dataclasses import dataclass

RESOURCES = pathlib.Path(__file__).resolve().parent.parent.parent / "Resources"
OUTPUT = pathlib.Path(__file__).resolve().parent.parent / "docs/donor-models.md"

# From the inventory's licence list. An archive that is not named here has no licence on
# record, which is not the same as having none: nobody has looked.
LICENCES = {
    "lostriver": "MIT",
    "mcnautica": "MIT",
    "CrashfishMod": "MIT",
    "nauticality": "MIT",
    "oxygen-critical": "MIT",
    "Descent into Silence": "MIT",
    "FabricatedMod": "GPLv3",
    "the_reaper_leviathan": "CC BY-NC-SA 3.0",
}

GEOMETRY = re.compile(r"(?:^|/)geo/(?:.*/)?([^/]+)\.geo\.json$", re.IGNORECASE)
ANIMATION = re.compile(r"(?:^|/)animations/(?:.*/)?([^/]+)\.animation\.json$", re.IGNORECASE)
# Donors disagree on the folder: `entity` and `entities` are both in use. The glow companion is
# worth knowing about separately, because P2 renders emissive maps and a donor that ships one has
# done work we would otherwise redo.
TEXTURE = re.compile(r"(?:^|/)textures/entit(?:y|ies)/(?:.*/)?([^/]+)\.png$", re.IGNORECASE)
GLOW = re.compile(r"(glow|emissive)$", re.IGNORECASE)


@dataclass
class Model:
    donor: str
    creature: str
    bones: int
    cubes: int
    geometry_texture: tuple[int, int]
    texture: tuple[int, int] | None = None
    animations: int = 0
    glow: bool = False

    @property
    def licence(self) -> str:
        for name, licence in LICENCES.items():
            if name.lower() in self.donor.lower():
                return licence
        return "unrecorded"

    @property
    def animatable(self) -> bool:
        """
        Jointed, or animated anyway.

        <p>More than one bone is usually the difference between a creature and an ornament, but
        a few donors animate a single bone as a whole body, and those move too.
        """
        return self.bones > 1 or self.animations > 0

    def score(self) -> tuple:
        """How good a candidate this is: joints first, then its own animations, then detail."""
        return (self.bones, self.animations, self.cubes, self.texture[0] if self.texture else 0)


def png_size(payload: bytes) -> tuple[int, int] | None:
    if len(payload) < 24 or payload[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    width, height = struct.unpack(">II", payload[16:24])
    return width, height


def read_geometry(payload: bytes) -> tuple[int, int, tuple[int, int]] | None:
    """Bone count, cube count and the texture size the geometry expects."""
    try:
        data = json.loads(payload.decode("utf-8-sig"))
    except (UnicodeDecodeError, json.JSONDecodeError):
        return None
    entries = data.get("minecraft:geometry")
    if isinstance(entries, list) and entries:
        bones = []
        description = {}
        for entry in entries:
            bones.extend(entry.get("bones") or [])
            description = description or entry.get("description") or {}
    else:  # the older single-object layout some donors still ship
        geometry = next((value for key, value in data.items() if key.startswith("geometry.")), None)
        if not isinstance(geometry, dict):
            return None
        bones = geometry.get("bones") or []
        description = geometry
    cubes = sum(len(bone.get("cubes") or []) for bone in bones)
    size = (int(description.get("texture_width") or 0), int(description.get("texture_height") or 0))
    return len(bones), cubes, size


def survey(archive: pathlib.Path) -> list[Model]:
    models: list[Model] = []
    try:
        with zipfile.ZipFile(archive) as bundle:
            names = bundle.namelist()
            textures = {}
            animations = {}
            for name in names:
                match = TEXTURE.search(name)
                if match:
                    textures.setdefault(match.group(1).lower(), name)
                match = ANIMATION.search(name)
                if match:
                    animations.setdefault(match.group(1).lower(), name)
            for name in names:
                match = GEOMETRY.search(name)
                if not match:
                    continue
                parsed = read_geometry(bundle.read(name))
                if not parsed:
                    continue
                bones, cubes, size = parsed
                creature = match.group(1).lower()
                model = Model(donor=archive.name, creature=creature, bones=bones, cubes=cubes,
                              geometry_texture=size)
                if creature in textures:
                    model.texture = png_size(bundle.read(textures[creature]))
                model.glow = any(GLOW.search(name) and name.startswith(creature) for name in textures)
                if creature in animations:
                    try:
                        content = json.loads(bundle.read(animations[creature]).decode("utf-8-sig"))
                        model.animations = len(content.get("animations") or {})
                    except (UnicodeDecodeError, json.JSONDecodeError):
                        model.animations = 0
                models.append(model)
    except (zipfile.BadZipFile, OSError):
        return []
    return models


def main() -> None:
    # Most jars are here twice: once under Mods, once beside their source under Mods Source Code.
    # Scanning both would double every row, so the first copy of a name wins.
    seen: set[str] = set()
    archives = []
    for path in sorted(RESOURCES.rglob("*")):
        if path.suffix.lower() in (".jar", ".zip") and path.name not in seen:
            seen.add(path.name)
            archives.append(path)
    models: list[Model] = []
    for archive in archives:
        models.extend(survey(archive))

    by_creature: dict[str, list[Model]] = defaultdict(list)
    for model in models:
        by_creature[model.creature].append(model)

    usable = [m for m in models if m.animatable]
    best = {creature: max(found, key=Model.score) for creature, found in by_creature.items()}
    picks = sum(1 for model in best.values() if model.animatable)
    flagged = sum(1 for model in best.values() if model.animatable and model.licence == "unrecorded")
    lines = [
        "# Donor creature models, compared",
        "",
        "Written by `scripts/survey-donor-models.py`; do not edit by hand.",
        "",
        "The rule is to take an existing model rather than build one, so this table exists to say",
        "which copy to take. **Bones is the column that decides it.** A geometry with one bone is a",
        "statue whatever its licence or its cube count says, because nothing on it can move — and",
        "nothing about the file name tells you that in advance.",
        "",
        "`unrecorded` in the licence column means the inventory has no licence for that archive —",
        "not that the archive has none. Finding out is work nobody has done yet.",
        "",
        f"{len(models)} geometries in {len(archives)} archives, {len(usable)} of them jointed or",
        f"animated, covering {len(by_creature)} named creatures.",
        "",
        f"**{flagged} of the {picks} recommendations below come from an archive with no recorded",
        f"licence** — {flagged * 100 // max(picks, 1)} per cent of them, marked ⚠. That is not a",
        "spread of small gaps: the best-rigged donors are the ones the inventory never licensed,",
        "and the MIT ones carry a larger share of single-bone statues. Privately that does not",
        "decide anything; before anything is published it decides everything, and it is cheaper to",
        "know now than after a species is built on one.",
        "",
        "| Creature | Donor | Bones | Cubes | Texture | Glow | Animations | Licence |",
        "| --- | --- | ---: | ---: | --- | :-: | ---: | --- |",
    ]
    for creature in sorted(by_creature):
        for model in sorted(by_creature[creature], key=Model.score, reverse=True):
            texture = f"{model.texture[0]}×{model.texture[1]}" if model.texture else "—"
            pick = model is max(by_creature[creature], key=Model.score) and model.animatable
            mark = ""
            if pick:
                # The arrow is a quality judgement only. An unrecorded licence is flagged beside it
                # rather than demoting the model, because privately the licence does not decide and
                # on publication it is a blocker no ranking can soften.
                mark = " **←**" + ("" if model.licence != "unrecorded" else " ⚠")
            lines.append(f"| {creature}{mark} | {model.donor} | {model.bones} | {model.cubes} "
                         f"| {texture} | {'yes' if model.glow else '—'} | {model.animations} | {model.licence} |")
    OUTPUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"{len(models)} geometries, {len(usable)} jointed, {len(by_creature)} creatures -> {OUTPUT.name}")


if __name__ == "__main__":
    main()
