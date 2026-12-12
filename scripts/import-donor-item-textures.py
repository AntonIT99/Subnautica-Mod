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
TEXTURES = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/subnautica/textures"

MCNAUTICA = "Mods/mcnautica-1.0.0-neoforge-26.3.jar"
AFTERZERO = "Mods/subanuticaafterzero.jar"
SE = "Mods/se-1.3.2-neoforge-1.21.8.jar"
MINENAUTICA = "Mods no longer maintained/Minenautica v1.2.0.jar"
ZOLI = "Mods no longer maintained/zoli2D's Subnautica 0.5.1 - 1.16.5.jar"
LOUPIEUR = "Resource Packs and Maps/diving-texture-pack-1-21-4-by-loupieur.zip"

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
# that layer wants, which is why the suit is the one piece of our gear that is visible on a diver.
ARMOUR = [
    ("reinforced_dive_suit_layer_2", MCNAUTICA, "assets/mcnautica/textures/entity/equipment/humanoid_leggings/reinforced_dive_suit.png", "MIT"),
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


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="report icons that differ from their donor instead of writing them")
    arguments = parser.parse_args()

    lines = []
    lines += copy(ITEMS, TEXTURES / "item", arguments.check)
    lines += copy(ARMOUR, TEXTURES / "models/armor", arguments.check)
    lines += copy(GUI, TEXTURES / "gui", arguments.check)
    stale = [line for line in lines if line.startswith("STALE")]
    for line in lines:
        print(line)
    if stale:
        print(f"\n{len(stale)} icon(s) differ from their donor; run without --check", file=sys.stderr)
        raise SystemExit(1)
    print(f"\n{len(lines)} textures from {len({row[1] for row in ITEMS + ARMOUR + GUI})} donors")


if __name__ == "__main__":
    main()
