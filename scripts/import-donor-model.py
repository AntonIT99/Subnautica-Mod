#!/usr/bin/env python3
"""Copy a creature's model, texture and animation out of a donor and into this mod's namespace.

    python scripts/import-donor-model.py

The rule is to take an existing model rather than build one, and this is the taking. Every import
is declared in the table below, so re-running reproduces exactly what is committed and the
provenance of each file is a line of code rather than a memory.

It prints what it took, including the animation names inside the file, because those differ per
donor — `subnautica_flow` calls its animation `animation.Peeper.swim`, with a capital, and code
that guesses the name renders a motionless fish and no error.

Check `docs/donor-models.md` before adding a row, and record the import in
`docs/resource-inventory.md` afterwards. Every variant is imported, whatever its licence says,
because the choice is made by looking at them in a running client and a model nobody can see is
not in the comparison. The licence is still carried on the row: it decides nothing privately, and
it decides everything the day any of this is published, so it travels with the file rather than
being looked up again later.
"""

from __future__ import annotations

import json
import pathlib
import re
import shutil
import zipfile
from dataclasses import dataclass

RESOURCES = pathlib.Path(__file__).resolve().parent.parent.parent / "Resources"
ASSETS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/subnautica"

GEOMETRY = re.compile(r"(?:^|/)geo/(?:.*/)?{name}\.geo\.json$", re.IGNORECASE)
ANIMATION = re.compile(r"(?:^|/)animations/(?:.*/)?{name}\.animation\.json$", re.IGNORECASE)
TEXTURE = re.compile(r"(?:^|/)textures/entit(?:y|ies)/(?:.*/)?{name}\.png$", re.IGNORECASE)
GLOW = re.compile(r"(?:^|/)textures/entit(?:y|ies)/(?:.*/)?{name}(?:glow|_glow|emissive)\.png$", re.IGNORECASE)


@dataclass
class Import:
    """One creature taken from one donor, under the licence named here."""

    target: str
    archive: str
    creature: str
    licence: str


# Every peeper there is, so the choice is made by looking rather than by reading bone counts.
# `lostriver` and `mcnautica` ship byte-identical files, so only one of them is here, and `se` and
# the two Minenautica builds have no peeper geometry at all to take.
IMPORTS = [
    Import(target="peeper_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar",
           creature="peeper", licence="Academic Free License v3.0"),
    Import(target="peeper_lostriver", archive="lostriver-1.0.0-beta5.jar",
           creature="peeper", licence="MIT"),
    # Called `newpeeper` there, in a namespace that happens to be `subnautica` as well - which is
    # exactly why everything is imported under a name of ours rather than read in place.
    Import(target="peeper_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar",
           creature="newpeeper", licence="All Rights Reserved"),
]


def find(names: list[str], pattern: re.Pattern, creature: str) -> str | None:
    compiled = re.compile(pattern.pattern.format(name=re.escape(creature)), pattern.flags)
    return next((name for name in names if compiled.search(name)), None)


def archive_path(name: str) -> pathlib.Path:
    for path in RESOURCES.rglob(name):
        return path
    raise SystemExit(f"donor not found under {RESOURCES}: {name}")


def take(entry: Import) -> None:
    path = archive_path(entry.archive)
    with zipfile.ZipFile(path) as bundle:
        names = bundle.namelist()
        geo = find(names, GEOMETRY, entry.creature)
        if not geo:
            raise SystemExit(f"{entry.archive} has no geometry for {entry.creature}")
        texture = find(names, TEXTURE, entry.creature)
        glow = find(names, GLOW, entry.creature)
        animation = find(names, ANIMATION, entry.creature)

        (ASSETS / "geo/entity").mkdir(parents=True, exist_ok=True)
        (ASSETS / "textures/entity").mkdir(parents=True, exist_ok=True)
        (ASSETS / "animations/entity").mkdir(parents=True, exist_ok=True)

        with bundle.open(geo) as source, open(ASSETS / f"geo/entity/{entry.target}.geo.json", "wb") as out:
            shutil.copyfileobj(source, out)
        bones = describe_geometry(bundle.read(geo))
        wrote = [f"geometry ({bones})"]

        if texture:
            with bundle.open(texture) as source, open(ASSETS / f"textures/entity/{entry.target}.png", "wb") as out:
                shutil.copyfileobj(source, out)
            wrote.append("texture")
        if glow:
            # GeckoLib's AutoGlowingGeoLayer looks for exactly this suffix; any other name and the
            # emissive map is simply never found, with nothing in the log to say so.
            with bundle.open(glow) as source, open(ASSETS / f"textures/entity/{entry.target}_glowmask.png", "wb") as out:
                shutil.copyfileobj(source, out)
            wrote.append("glow map")
        animations: list[str] = []
        if animation:
            payload = bundle.read(animation)
            (ASSETS / f"animations/entity/{entry.target}.animation.json").write_bytes(payload)
            animations = list((json.loads(payload.decode("utf-8-sig")).get("animations") or {}).keys())
            wrote.append("animation")

    print(f"{entry.target}  <- {entry.archive}  [{entry.licence}]")
    print(f"    took: {', '.join(wrote)}")
    if animations:
        print(f"    animation names: {', '.join(animations)}")


def describe_geometry(payload: bytes) -> str:
    data = json.loads(payload.decode("utf-8-sig"))
    geometry = data["minecraft:geometry"][0]
    bones = [bone["name"] for bone in geometry.get("bones") or []]
    return f"{len(bones)} bones: {', '.join(bones)}"


def main() -> None:
    for entry in IMPORTS:
        take(entry)


if __name__ == "__main__":
    main()
