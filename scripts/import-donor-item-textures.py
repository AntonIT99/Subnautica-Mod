#!/usr/bin/env python3
"""Copy the equipment icons this mod ships out of the donor archives that hold them.

    python scripts/import-donor-item-textures.py

Every icon under ``assets/subnautica/textures/item`` that is not drawn by
``make-item-textures.py`` is declared as a row below: our name, the archive it comes from, the path
inside it, and the licence. The table is the provenance record - a PNG in the repository says
nothing about where it came from, and ``docs/equipment.md`` S4 explains why these donors and not
the others.

Run it after adding a row; the output is committed, so a clean run rewrites what is already there.

The house set is ``mcnautica``: MIT, 16x16 like vanilla, and one author's palette across four
tanks, the rebreather, three fins, three suits and most of the tools. Rows that point elsewhere do
so because mcnautica has no such item, and each says why in ``docs/equipment.md``.
"""

from __future__ import annotations

import argparse
import pathlib
import struct
import sys
import zipfile

RESOURCES = pathlib.Path(__file__).resolve().parent.parent.parent / "Resources"
ASSETS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/subnautica"
TEXTURES = ASSETS / "textures"

MCNAUTICA = "Mods/mcnautica-1.0.0-neoforge-26.3.jar"
AFTERZERO = "Mods/subanuticaafterzero.jar"
SE = "Mods/se-1.3.2-neoforge-1.21.8.jar"
MINENAUTICA = "Mods no longer maintained/Minenautica v1.2.0.jar"
ZOLI = "Mods no longer maintained/zoli2D's Subnautica 0.5.1 - 1.16.5.jar"
LOUPIEUR = "Resource Packs and Maps/diving-texture-pack-1-21-4-by-loupieur.zip"
LOST_RIVER = "Mods/lostriver-1.0.0-beta5.jar"

# ours, archive, path inside it, licence as the inventory records it
ITEMS = [
    ("oxygen_tank", MCNAUTICA, "assets/mcnautica/textures/item/oxygentank.png", "MIT"),
    ("high_capacity_o2_tank", MCNAUTICA, "assets/mcnautica/textures/item/highoxygentank.png", "MIT"),
    ("ultra_high_capacity_o2_tank", MCNAUTICA, "assets/mcnautica/textures/item/ultra_high_capacity_tank.png", "MIT"),
    ("lightweight_high_capacity_o2_tank", MCNAUTICA, "assets/mcnautica/textures/item/lightweight_high_capacity_tank.png", "MIT"),
    ("rebreather", MCNAUTICA, "assets/mcnautica/textures/item/rebreather.png", "MIT"),
    ("fins", MCNAUTICA, "assets/mcnautica/textures/item/fins.png", "MIT"),
    ("ultra_glide_fins", MCNAUTICA, "assets/mcnautica/textures/item/ultra_glide_fins.png", "MIT"),
    ("swim_charge_fins", MCNAUTICA, "assets/mcnautica/textures/item/swim_charge_fins.png", "MIT"),
    ("reinforced_dive_suit", MCNAUTICA, "assets/mcnautica/textures/item/reinforced_dive_suit.png", "MIT"),
    ("survival_knife", MCNAUTICA, "assets/mcnautica/textures/item/knife.png", "MIT"),
    ("battery", MCNAUTICA, "assets/mcnautica/textures/item/battery.png", "MIT"),
    ("power_cell", MCNAUTICA, "assets/mcnautica/textures/item/powercell.png", "MIT"),
    ("scanner", MCNAUTICA, "assets/mcnautica/textures/item/scanner.png", "MIT"),
    # mcnautica has no mask, because Subnautica has none either - this rung is BetterDiving's. Not
    # Minenautica's `aepmask` either, which looked right until the two files turned out to be
    # byte-identical to mcnautica's rebreather: two tiers, one icon, and no way to tell them apart
    # in an inventory. This one is a snorkel mask and reads as the rung below a rebreather.
    ("diving_mask", LOUPIEUR, "assets/diving/textures/item/diving_mask.png", "unrecorded"),
    ("first_aid_kit", MINENAUTICA, "assets/minenautica/textures/items/firstaidkit.png", "unrecorded"),
    ("seaglide", AFTERZERO, "assets/subanuticaafterzero/textures/item/seaglide.png", "unrecorded"),
    ("flashlight", AFTERZERO, "assets/subanuticaafterzero/textures/item/flashlight.png", "unrecorded"),
    ("flare", SE, "assets/se/textures/item/flare.png", "unrecorded"),
    ("thermoblade", ZOLI, "assets/subnautica/textures/items/thermoblade.png", "unrecorded"),
    ("air_bladder", ZOLI, "assets/subnautica/textures/blocks/airbladder.png", "unrecorded"),
]

# Worn gear the player model shows. Vanilla draws leggings from the *inner* layer, which
# ArmorMaterial.Layer resolves to `_layer_2`; mcnautica ships its leggings texture at the 64x32
# that layer wants, so the suit is drawn by vanilla's own armour model.
ARMOUR = [
    ("reinforced_dive_suit_layer_2", MCNAUTICA, "assets/mcnautica/textures/entity/equipment/humanoid_leggings/reinforced_dive_suit.png", "MIT"),
]

# Gear that is not shaped like armour, and so cannot be a texture on vanilla's armour model: a
# rebreather is a mouthpiece and hoses, fins stick out past the toes. mcnautica's worn texture for
# both is fully transparent - it hides them rather than drawing them - so these come from Lost
# River, which models them in GeckoLib on the bones `GeoArmorRenderer` expects. One pair of fins is
# worn for all three tiers because Lost River drew one. GeckoLib finds them under
# `textures/item/armor`, the folder `DefaultedItemGeoModel` derives from `armor/<name>`.
WORN = [
    ("rebreather", LOST_RIVER, "assets/lostriver/textures/item/armor/rebreather.png", "MIT"),
    ("fins", LOST_RIVER, "assets/lostriver/textures/item/armor/fins.png", "MIT"),
]

# The models those textures are drawn on, and the Diving Mask's, which is a different kind of
# thing: BetterDiving's pack models the mask as an ordinary item model and shows it from the head
# display context, so vanilla's head layer draws it the way it draws a carved pumpkin. Its UVs are
# laid out against `diving_mask_model.png`, so the texture comes from the same pack - an icon's
# texture on that model would be noise. JSON is rewritten only to move the donor's namespace to ours.
#
# ours (path under assets/subnautica), archive, path inside it, licence, namespace references to remap
MODELS = [
    ("geo/item/armor/rebreather.geo.json", LOST_RIVER, "assets/lostriver/geo/item/armor/rebreather.geo.json", "MIT", {}),
    ("geo/item/armor/fins.geo.json", LOST_RIVER, "assets/lostriver/geo/item/armor/fins.geo.json", "MIT", {}),
    ("textures/item/diving_mask_worn.png", LOUPIEUR, "assets/diving/textures/item/diving_mask_model.png", "unrecorded", {}),
    ("models/item/diving_mask_worn.json", LOUPIEUR, "assets/diving/models/item/diving_mask_model.json", "unrecorded",
     {"diving:item/diving_mask_model": "subnautica:item/diving_mask_worn"}),
]

# HUD art, kept apart because it is drawn by a layer rather than held in a hand. Empty until
# something draws one: the Compass strip is ready in `subnauticauiandmore` and waits on the chip
# slot that `docs/equipment.md` S7 specifies, and shipping the PNG before then would put an asset
# in the jar that nothing reads.
GUI = []


def dimensions(data: bytes) -> tuple[int, int]:
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("not a PNG")
    return struct.unpack(">II", data[16:24])


def copy(rows: list[tuple[str, str, str, str]], target: pathlib.Path, check_only: bool) -> list[str]:
    target.mkdir(parents=True, exist_ok=True)
    report = []
    for name, archive, inside, licence in rows:
        path = RESOURCES / archive
        if not path.exists():
            raise SystemExit(f"missing donor archive: {path}")
        with zipfile.ZipFile(path) as donor:
            try:
                data = donor.read(inside)
            except KeyError as missing:
                raise SystemExit(f"{archive} has no {inside}") from missing
        width, height = dimensions(data)
        destination = target / f"{name}.png"
        if check_only:
            if not destination.exists() or destination.read_bytes() != data:
                report.append(f"STALE {name}")
                continue
        else:
            destination.write_bytes(data)
        report.append(f"{name:36s} {width:>3}x{height:<3} {licence:<12s} {archive}")
    return report


def copy_models(rows: list[tuple[str, str, str, str, dict[str, str]]], check_only: bool) -> list[str]:
    report = []
    for name, archive, inside, licence, remap in rows:
        path = RESOURCES / archive
        if not path.exists():
            raise SystemExit(f"missing donor archive: {path}")
        with zipfile.ZipFile(path) as donor:
            try:
                data = donor.read(inside)
            except KeyError as missing:
                raise SystemExit(f"{archive} has no {inside}") from missing
        if remap:
            text = data.decode("utf-8-sig")
            for theirs, ours in remap.items():
                if theirs not in text:
                    raise SystemExit(f"{inside} no longer mentions {theirs}; the remap would silently do nothing")
                text = text.replace(theirs, ours)
            data = text.encode("utf-8")
        destination = ASSETS / name
        if check_only:
            if not destination.exists() or destination.read_bytes() != data:
                report.append(f"STALE {name}")
                continue
        else:
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_bytes(data)
        report.append(f"{name:36s} {'':7} {licence:<12s} {archive}")
    return report


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="report icons that differ from their donor instead of writing them")
    arguments = parser.parse_args()

    lines = []
    lines += copy(ITEMS, TEXTURES / "item", arguments.check)
    lines += copy(ARMOUR, TEXTURES / "models/armor", arguments.check)
    lines += copy(WORN, TEXTURES / "item/armor", arguments.check)
    lines += copy(GUI, TEXTURES / "gui", arguments.check)
    lines += copy_models(MODELS, arguments.check)
    stale = [line for line in lines if line.startswith("STALE")]
    for line in lines:
        print(line)
    if stale:
        print(f"\n{len(stale)} file(s) differ from their donor; run without --check", file=sys.stderr)
        raise SystemExit(1)
    print(f"\n{len(lines)} files from {len({row[1] for row in ITEMS + ARMOUR + WORN + GUI + MODELS})} donors")


if __name__ == "__main__":
    main()
