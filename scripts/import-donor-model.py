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
    """One creature taken from one donor, under the licence named here.

    Paths are found by the creature's name where a donor follows the usual layout. Where it does
    not - and most of them do not - they are given outright, because a regular expression that
    stretches to cover nine donors' habits is harder to check than nine literal paths.
    """

    target: str
    archive: str
    creature: str
    licence: str
    geo: str | None = None
    texture: str | None = None
    glow: str | None = None
    animation: str | None = None
    texture_only: bool = False


# Every peeper there is, so the choice is made by looking rather than by reading bone counts.
# `lostriver` and `mcnautica` ship byte-identical files, so only one of them is here, and `se` and
# the two Minenautica builds have no peeper geometry at all to take.
IMPORTS = [
    # The four geometries. `mcnautica` has a fifth that is byte-identical to `lostriver`'s, down to
    # the md5 of both the model and the texture, so taking it twice would add an egg and nothing to
    # look at.
    Import(target="peeper_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar",
           creature="peeper", licence="Academic Free License v3.0"),
    Import(target="peeper_flow_arctic", archive="subnautica_flow-1.3.0-forge-1.20.1.jar",
           creature="arcticpeeper", licence="Academic Free License v3.0"),
    Import(target="peeper_lostriver", archive="lostriver-1.0.0-beta5.jar",
           creature="peeper", licence="MIT"),
    # Called `newpeeper` there, in a namespace that happens to be `subnautica` as well - which is
    # exactly why everything is imported under a name of ours rather than read in place.
    Import(target="peeper_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar",
           creature="newpeeper", licence="All Rights Reserved"),

    # Textures from donors that drew a peeper but shipped no geometry for it: their models are
    # compiled Java. Each is worn by the best-jointed model we have. A texture drawn against another
    # model's UV layout will not line up, and that is the point of looking at them rather than
    # arguing about them.
    Import(target="peeper_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="peeper",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/peeper.png"),
    Import(target="peeper_ember_arctic", archive="se-1.3.2-neoforge-1.21.8.jar", creature="arcticpeeper",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/arcticpeeper.png",
           glow="assets/se/textures/entities/arcticpeeperglow.png"),
    Import(target="peeper_afterzero", archive="subanuticaafterzero.jar", creature="arcticpeeper",
           licence="Not specified", texture_only=True,
           texture="assets/subanuticaafterzero/textures/entities/arcticpeeper.png"),
    Import(target="peeper_minenautica13", archive="1.13.2 minenautica 2.0.0 pre1.jar", creature="peeper",
           licence="unrecorded", texture_only=True,
           texture="assets/minenautica/textures/entity/fish/peeper.png"),
    Import(target="peeper_minenautica12", archive="Minenautica v1.2.0.jar", creature="peeper",
           licence="unrecorded", texture_only=True,
           texture="assets/minenautica/textures/entity/peeper.png"),
    Import(target="peeper_zoli_old", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="peeper",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/subnautica/textures/entities/peeper.png"),
    Import(target="peeper_belowzero", archive="Below Zero.jar", creature="peeper",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/peepernormal.png"),
    Import(target="peeper_belowzero_arctic", archive="Below Zero.jar", creature="arcticpeeper",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/peeperarctic.png",
           glow="assets/subnautica/textures/peeperarcticglow.png"),
    # The 4546B resource pack draws the fish entirely in its Optifine emissive layer: the base
    # texture is a 1x1 transparent stub and `peeper_e.png` carries the art. So the emissive file is
    # the texture here, and there is no separate glow map to take.
    Import(target="peeper_pack4546b", archive="All Files.zip", creature="peeper",
           licence="unrecorded", texture_only=True,
           texture="4546B Resource Pack/assets/minecraft/textures/creatures/peeper_e.png"),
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
        geo = entry.geo or find(names, GEOMETRY, entry.creature)
        texture = entry.texture or find(names, TEXTURE, entry.creature)
        glow = entry.glow or find(names, GLOW, entry.creature)
        animation = entry.animation or find(names, ANIMATION, entry.creature)
        if entry.texture_only:
            geo = animation = None
        elif not geo:
            raise SystemExit(f"{entry.archive} has no geometry for {entry.creature}")
        if not texture:
            raise SystemExit(f"{entry.archive} has no texture for {entry.creature}")

        (ASSETS / "geo/entity").mkdir(parents=True, exist_ok=True)
        (ASSETS / "textures/entity").mkdir(parents=True, exist_ok=True)
        (ASSETS / "animations/entity").mkdir(parents=True, exist_ok=True)

        wrote = []
        if geo:
            with bundle.open(geo) as source, open(ASSETS / f"geo/entity/{entry.target}.geo.json", "wb") as out:
                shutil.copyfileobj(source, out)
            wrote.append(f"geometry ({describe_geometry(bundle.read(geo))})")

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
