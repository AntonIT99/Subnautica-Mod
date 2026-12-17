#!/usr/bin/env python3
"""Copies the models of the outcrops and deposits out of the donors, one row per block.

    python scripts/import-donor-ores.py          # write models, textures, block states
    python scripts/import-donor-ores.py --check  # say whether every shipped texture still matches its donor

They used to be full cubes with a drawn texture, which a diver read as one more block of seabed.
Every one is a thing lying on the ground now, with a silhouette of its own, as in the game.

All donors that have a model were drawn side by side before choosing (2026-12-17). mcnautica is
the only one with a distinct model for every block here, so they look like one set; Ember's veins
all share one shape hung on a wall. The exception is limestone, where mcnautica's is a bright yellow
mound and Descent into Silence has the game's pale boulder of broken lumps.
"""

from __future__ import annotations

import argparse
import json
import pathlib
import sys
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
RESOURCES = ROOT.parent / "Resources"
ASSETS = ROOT / "src/main/resources/assets/subnautica"

# name: archive, namespace, licence
DONORS = {
    "mcnautica": ("Mods/mcnautica-1.0.0-neoforge-26.3.jar", "mcnautica", "MIT"),
    "silence": ("Mods/Descent into Silence-1.0.0.jar", "fnaf_terminal", "Not specified"),
}

# our block, donor, the donor's block model
ORES = [
    ("limestone_outcrop", "silence", "limestone_outcrop"),
    ("sandstone_outcrop", "mcnautica", "sandstone"),
    ("shale_outcrop", "mcnautica", "shale_outcrop"),
    ("quartz_deposit", "mcnautica", "quartz"),
    ("salt_deposit", "mcnautica", "salt_deposit"),
    ("magnetite_deposit", "mcnautica", "magnetite_crystal"),
    ("ruby_deposit", "mcnautica", "ruby_crystal"),
    ("nickel_ore_deposit", "mcnautica", "nickel_ore"),
    ("crystalline_sulfur_deposit", "mcnautica", "crystalline_sulfur_cluster"),
    ("kyanite_deposit", "mcnautica", "kyanite_crystal"),
    ("uraninite_crystal_deposit", "mcnautica", "uraninite_crystal"),
    ("metal_salvage_scrap", "mcnautica", "metal_salvage"),
]

# What vanilla accepts in a block model; a donor past it fails to load rather than drawing wrong. The
# limestone's lumps lean by 14 degrees, some about two axes at once, so each keeps the axis it leans
# about most, at the nearest angle there is.
LEGAL_ANGLES = {-45.0, -22.5, 0.0, 22.5, 45.0}


class Donor:
    def __init__(self, name: str) -> None:
        archive, self.namespace, self.licence = DONORS[name]
        self.zip = zipfile.ZipFile(RESOURCES / archive)

    def model(self, path: str) -> dict:
        """A model with its parents flattened in, as far as they are the donor's own."""
        model = json.loads(self.zip.read(f"assets/{self.namespace}/models/{path}.json").decode("utf-8-sig"))
        parent = model.get("parent", "")
        if parent.startswith(self.namespace + ":"):
            base = self.model(parent.split(":", 1)[1])
            return {**base, **model, "textures": {**base.get("textures", {}), **model.get("textures", {})}}
        return model

    def texture(self, ref: str) -> bytes:
        return self.zip.read(f"assets/{self.namespace}/textures/{ref.split(':')[-1]}.png")


def rows():
    donors = {name: Donor(name) for name in DONORS}
    for block, name, source in ORES:
        yield block, donors[name], donors[name].model("block/" + source)


def texture_files(block: str, model: dict) -> dict[str, tuple[str, str]]:
    """For each of the model's own textures: our file's name and the donor's reference."""
    files = {}
    for key, ref in model["textures"].items():
        if key != "particle" and not ref.startswith("#"):
            files[key] = (ref.split("/")[-1], ref)
    return files


def write_json(path: pathlib.Path, value: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8", newline="\n")


def write() -> None:
    for block, donor, model in rows():
        used = {face["texture"].lstrip("#") for element in model["elements"] for face in element["faces"].values()}
        files = {key: file for key, file in texture_files(block, model).items() if key in used}
        if used - set(files):
            raise SystemExit(f"{block}: faces with no texture: {used - set(files)}")
        for element in model["elements"]:
            if "rotation" in element:
                turn = element["rotation"]
                axis = turn.get("axis") or max("xyz", key=lambda a: abs(turn.get(a, 0)))
                angle = turn["angle"] if "angle" in turn else turn.get(axis, 0)
                element["rotation"] = {"angle": min(LEGAL_ANGLES, key=lambda legal: abs(legal - angle)), "axis": axis, "origin": turn["origin"]}
            if min(element["from"]) < -16 or max(element["to"]) > 32:
                raise SystemExit(f"{block}: an element vanilla would refuse ({element['from']}..{element['to']})")
        for name, ref in files.values():
            out = ASSETS / f"textures/block/ore/{name}.png"
            out.parent.mkdir(parents=True, exist_ok=True)
            out.write_bytes(donor.texture(ref))
        textures = {key: f"subnautica:block/ore/{name}" for key, (name, _) in files.items()}
        write_json(ASSETS / f"models/block/{block}.json", {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {**textures, "particle": next(iter(textures.values()))}, "elements": model["elements"]})
        write_json(ASSETS / f"models/item/{block}.json", {"parent": f"subnautica:block/{block}"})
        turned = [{"model": f"subnautica:block/{block}", **({"y": y} if y else {})} for y in (0, 90, 180, 270)]
        write_json(ASSETS / f"blockstates/{block}.json", {"variants": {"": turned}})
        low = [min(e["from"][a] for e in model["elements"]) for a in range(3)]
        high = [max(e["to"][a] for e in model["elements"]) for a in range(3)]
        print(f"{block}: {len(model['elements'])} elements, {low} to {high}, from {donor.namespace} ({donor.licence})")


def check() -> int:
    stale = 0
    for block, donor, model in rows():
        for name, ref in texture_files(block, model).values():
            out = ASSETS / f"textures/block/ore/{name}.png"
            if out.exists() and out.read_bytes() != donor.texture(ref):
                print(f"differs from its donor: {out.relative_to(ROOT)}")
                stale += 1
    print("all ore textures match their donor" if not stale else f"{stale} differ")
    return 1 if stale else 0


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--check", action="store_true")
    if parser.parse_args().check:
        sys.exit(check())
    write()


if __name__ == "__main__":
    main()
