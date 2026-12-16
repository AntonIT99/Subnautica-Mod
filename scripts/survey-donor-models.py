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

# Where a mod declares its own licence. Reading this beats any list kept by hand: the first run of
# this survey called 138 of 154 recommendations unlicensed, and most of them say so themselves -
# subnautica_flow, which holds the best model for a hundred creatures, carries an Academic Free
# License v3.0 in its mods.toml that nobody had opened.
METADATA = ("META-INF/mods.toml", "META-INF/neoforge.mods.toml", "mcmod.info", "fabric.mod.json")
# The optional quotes are for fabric.mod.json, whose `"license":` puts a quote between the key and
# the colon. Without them every Fabric donor read as unrecorded, though each one states a licence.
DECLARED = re.compile(r'^\s*"?license"?\s*[=:]\s*"([^"]+)"', re.IGNORECASE | re.MULTILINE)

GEOMETRY = re.compile(r"(?:^|/)geo/(?:.*/)?([^/]+)\.geo\.json$", re.IGNORECASE)
# A Bedrock add-on keeps the same geometry format - it is where GeckoLib's comes from - under
# `models/entity/` with a plain `.json`. Its blocks and projectiles live there too, so only a file
# with an entity texture of the same name counts as a creature.
BEDROCK = (".mcaddon", ".mcpack")
BEDROCK_GEOMETRY = re.compile(r"(?:^|/)models/entity/(?:.*/)?([^/]+)\.json$", re.IGNORECASE)
# Add-on makers prefix every file with a short namespace (`sa_peeper`). Left on, the creature would
# never meet the same species from another donor in the comparison.
BEDROCK_PREFIX = re.compile(r"^[a-z]{1,4}_")
ANIMATION = re.compile(r"(?:^|/)animations/(?:.*/)?([^/]+)\.animation\.json$", re.IGNORECASE)
# Donors disagree on the folder: `entity` and `entities` are both in use. The glow companion is
# worth knowing about separately, because P2 renders emissive maps and a donor that ships one has
# done work we would otherwise redo.
TEXTURE = re.compile(r"(?:^|/)textures/entit(?:y|ies)/(?:.*/)?([^/]+)\.png$", re.IGNORECASE)
GLOW = re.compile(r"(glow|emissive)$", re.IGNORECASE)
SOUND = re.compile(r"\.ogg$", re.IGNORECASE)
# MCreator builds its entity models as Java classes rather than data files. A donor full of those
# has models, just not ones that can be copied: they are a behaviour reference, as AGENTS.md says.
COMPILED_MODEL = re.compile(r"/client/model/.*\.class$", re.IGNORECASE)
# minenautica's skinned meshes, extracted from the game into a gzip binary of its own. This survey
# cannot read their bones, but a donor holding 56 of them must not be listed as textures only.
FOREIGN_MESH = re.compile(r"\.gmdl$", re.IGNORECASE)


def declared_licence(bundle: zipfile.ZipFile) -> str | None:
    """The licence the mod states about itself, if it states one."""
    for entry in METADATA:
        try:
            text = bundle.read(entry).decode("utf-8-sig", errors="replace")
        except KeyError:
            continue
        match = DECLARED.search(text)
        if match and match.group(1).strip():
            return match.group(1).strip()
    return None


@dataclass
class Archive:
    """What one donor turned out to hold. Listed even when it holds nothing, so none can vanish."""

    name: str
    geometries: int = 0
    textures: int = 0
    sounds: int = 0
    compiled: int = 0
    foreign: int = 0
    licence: str = "unrecorded"
    error: str = ""

    def note(self) -> str:
        if self.error:
            return f"unreadable: {self.error}"
        if self.geometries:
            return ""
        if self.foreign:
            return (f"{self.foreign} animated `.gmdl` meshes, not GeckoLib - "
                    "need a converter before they can be compared")
        if self.compiled:
            return f"no geometry data; {self.compiled} compiled model classes, a behaviour reference only"
        if self.textures or self.sounds:
            return "textures and sounds only"
        return "nothing this survey looks for"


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
    declared: str | None = None

    @property
    def licence(self) -> str:
        """What the mod says about itself first, then the inventory, then nothing."""
        if self.declared:
            return self.declared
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

    @property
    def restricted(self) -> bool:
        """Whether the licence stops this being reused, rather than merely asking for credit."""
        licence = self.licence.lower()
        # "Not specified" is a declared non-answer, which is the same position as declaring
        # nothing: it has to be settled with the author before anything is taken.
        return ("all rights reserved" in licence or "gpl" in licence
                or licence in ("unrecorded", "not specified"))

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


def survey(archive: pathlib.Path) -> tuple[list[Model], Archive]:
    models: list[Model] = []
    summary = Archive(name=archive.name)
    try:
        with zipfile.ZipFile(archive) as bundle:
            names = bundle.namelist()
            declared = declared_licence(bundle)
            summary.licence = declared or next(
                (licence for key, licence in LICENCES.items() if key.lower() in archive.name.lower()),
                "unrecorded")
            summary.sounds = sum(1 for name in names if SOUND.search(name))
            summary.compiled = sum(1 for name in names if COMPILED_MODEL.search(name))
            summary.foreign = sum(1 for name in names if FOREIGN_MESH.search(name))
            textures = {}
            animations = {}
            for name in names:
                match = TEXTURE.search(name)
                if match:
                    textures.setdefault(match.group(1).lower(), name)
                match = ANIMATION.search(name)
                if match:
                    animations.setdefault(match.group(1).lower(), name)
            bedrock = archive.suffix.lower() in BEDROCK
            for name in names:
                match = GEOMETRY.search(name)
                if not match and bedrock:
                    match = BEDROCK_GEOMETRY.search(name)
                    if match and match.group(1).lower() not in textures:
                        match = None
                if not match:
                    continue
                parsed = read_geometry(bundle.read(name))
                if not parsed:
                    continue
                bones, cubes, size = parsed
                creature = match.group(1).lower()
                model = Model(donor=archive.name, creature=creature, bones=bones, cubes=cubes,
                              geometry_texture=size, declared=declared)
                if creature in textures:
                    model.texture = png_size(bundle.read(textures[creature]))
                model.glow = any(GLOW.search(name) and name.startswith(creature) for name in textures)
                if creature in animations:
                    try:
                        content = json.loads(bundle.read(animations[creature]).decode("utf-8-sig"))
                        model.animations = len(content.get("animations") or {})
                    except (UnicodeDecodeError, json.JSONDecodeError):
                        model.animations = 0
                if bedrock:
                    model.creature = BEDROCK_PREFIX.sub("", creature)
                models.append(model)
            summary.textures = len(textures)
            summary.geometries = len(models)
    except (zipfile.BadZipFile, OSError) as error:
        # Reported rather than swallowed: the first version of this script returned an empty list
        # here, and a 1.1 GB donor would have disappeared from the comparison without a word.
        summary.error = type(error).__name__
    return models, summary


def main() -> None:
    # Most jars are here twice: once under Mods, once beside their source under Mods Source Code.
    # Scanning both would double every row, so the first copy of a name wins.
    seen: set[str] = set()
    archives = []
    for path in sorted(RESOURCES.rglob("*")):
        if path.suffix.lower() in (".jar", ".zip", *BEDROCK) and path.name not in seen:
            seen.add(path.name)
            archives.append(path)
    models: list[Model] = []
    summaries: list[Archive] = []
    for archive in archives:
        found, summary = survey(archive)
        models.extend(found)
        summaries.append(summary)

    by_creature: dict[str, list[Model]] = defaultdict(list)
    for model in models:
        by_creature[model.creature].append(model)

    usable = [m for m in models if m.animatable]
    best = {creature: max(found, key=Model.score) for creature, found in by_creature.items()}
    picks = sum(1 for model in best.values() if model.animatable)
    flagged = sum(1 for model in best.values() if model.animatable and model.restricted)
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
        "The licence column is what the mod declares about itself in its own metadata, falling back",
        "to the inventory's list. `unrecorded` means neither has one — the archive states nothing",
        "and nobody has looked it up.",
        "",
        f"{len(models)} geometries in {len(archives)} archives, {len(usable)} of them jointed or "
        f"animated, covering {len(by_creature)} named creatures.",
        "",
        f"**{flagged} of the {picks} recommendations below carry a licence that forbids reuse**,",
        "marked ⚠ — overwhelmingly `zoli2D`, which declares All Rights Reserved and is the only",
        "donor modelling life stages. Everything it holds has to be built rather than taken.",
        "",
        "The rest is better than it first looked. `subnautica_flow` holds the best model for about",
        "a hundred creatures and declares an Academic Free License v3.0: permissive, attribution",
        "required. Record the credit as it is used, the way the inventory asks.",
        "",
        "## Every archive, and what it holds",
        "",
        "Listed in full, including the ones with no geometry at all. A donor that yields nothing to",
        "this survey has not necessarily nothing to give — `se` holds 272 entity textures and 218",
        "sounds behind 231 compiled model classes — and a donor that silently vanishes from a",
        "comparison is how a decision gets made on half the evidence.",
        "",
        "| Donor | Geometries | Entity textures | Sounds | Licence | Note |",
        "| --- | ---: | ---: | ---: | --- | --- |",
    ]
    for summary in sorted(summaries, key=lambda a: (-a.geometries, -a.textures, a.name)):
        lines.append(f"| {summary.name} | {summary.geometries} | {summary.textures} | {summary.sounds} "
                     f"| {summary.licence} | {summary.note()} |")
    lines += [
        "",
        "## Every creature, best model first",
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
                # The arrow is a quality judgement only. A licence that forbids reuse is flagged
                # beside it rather than demoting the model: privately the licence decides nothing,
                # and on publication it is a blocker no ranking can soften.
                mark = " **←**" + (" ⚠" if model.restricted else "")
            lines.append(f"| {creature}{mark} | {model.donor} | {model.bones} | {model.cubes} "
                         f"| {texture} | {'yes' if model.glow else '—'} | {model.animations} | {model.licence} |")
    OUTPUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"{len(models)} geometries, {len(usable)} jointed, {len(by_creature)} creatures -> {OUTPUT.name}")


if __name__ == "__main__":
    main()
