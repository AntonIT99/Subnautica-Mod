#!/usr/bin/env python3
"""Copy the Crater's plants out of the 4546B resource pack, one row per plant.

    python scripts/import-donor-flora.py          # write models, textures, block states, loot, names, features
    python scripts/import-donor-flora.py --check  # say whether every shipped texture still matches its donor

Every plant the ocean grows is a row below: our id, its name in Subnautica, what kind of block it
is, the donor models it is drawn with and how much light it gives. The donor is the 4546B pack in
``All Files.zip``: 196 flora files under the game's own names, and its models are ordinary block
models - the pack hung them on vanilla blocks through OptiFine, which is why one of them is called
``beacon.json`` and is a creepvine's crown. The pack records no licence; the inventory says so.

What the script does to a donor model:

- Texture references move to ``subnautica:block/flora/<name>``.
- **Emissive twins.** The pack drew glow as a second texture, ``<name>_e``, which OptiFine lit at
  full brightness. 34 of its plants keep *all* their art in the twin and ship a one-pixel base,
  so for those the twin is the texture and the faces are lit at full brightness. Where the base is
  real and a twin exists, each element is drawn a second time, a hundredth of a pixel larger so the
  two never fight over the same depth, with the twin's texture at full brightness. Full brightness
  is NeoForge's ``neoforge_data`` on the element: Sodium and shader packs may light it as they
  please, and it costs nothing where they ignore it.
- ``minecraft:block/block`` as parent, for its inventory transforms, and the cutout render type.

The block's own light level, which is what lets a diver see by a plant at depth, is the row's.

What is not here, and why, is in ``docs/roadmap.md`` under P7's flora: plants this pack does not
have, or draws with thousands of elements.
"""

from __future__ import annotations

import argparse
import io
import json
import pathlib
import sys
import zipfile

RESOURCES = pathlib.Path(__file__).resolve().parent.parent.parent / "Resources"
ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/subnautica"
DATA = ROOT / "src/main/resources/data/subnautica"
ARCHIVE = "Resource Packs and Maps/All Files.zip"
PACK = "4546B Resource Pack/assets/minecraft/"
LICENCE = "unrecorded"

# Kinds: "sea" stands on the seabed in water, "tall" is "sea" stacked in segments with its own
# bottom, middle and top models, "land" stands on the islands' grass in the air.
#
# id, name in Subnautica, kind, donor models (bottom, middle, top for "tall"), light, height range
FLORA = [
    # The three plants P7 first drew itself now wear the game's names and the donor's models. Their
    # ids stay: a saved world stores blocks by id.
    ("kelp_frond", "Creepvine", "tall", ["block/oak_leaves", "block/dark_oak_leaves", "block/beacon"], 0, (8, 30)),
    ("ribbon_weed", "Writhing Weed", "sea", ["block/acacia_leaves"], 4, None),
    ("acid_mushroom", "Acid Mushroom", "sea", ["block/acid_mushroom"], 5, None),
    ("blood_grass", "Blood Grass", "sea", ["block/tall_bloodgrass"], 0, None),
    ("bloodvine", "Bloodvine", "tall", ["block/gray_stained_glass_pane_noside", "block/bloodkelp_b", "block/black_stained_glass_pane_side"], 7, (6, 24)),
    ("blue_palm", "Blue Palm", "sea", ["block/blue_stained_glass_pane_noside"], 4, None),
    ("brain_coral", "Brain Coral", "sea", ["block/iron_bars_post"], 4, None),
    ("cave_bush", "Cave Bush", "sea", ["block/purple_stained_glass_pane_noside"], 4, None),
    ("coral_shell_plate", "Coral Shell Plate", "sea", ["item/coral_plate"], 3, None),
    ("table_coral", "Table Coral", "sea", ["item/bigcoralplate"], 0, None),
    ("deep_shroom", "Deep Shroom", "sea", ["block/deepshroom"], 6, None),
    ("eye_stalk", "Eye Stalk", "sea", ["block/yellow_stained_glass_pane_noside"], 4, None),
    ("furled_papyrus", "Furled Papyrus", "sea", ["block/red_stained_glass_pane_noside"], 4, None),
    ("gabes_feather", "Gabe's Feather", "sea", ["block/glass_blue"], 6, None),
    ("gel_sack", "Gel Sack", "sea", ["block/glass_gray"], 4, None),
    ("ghost_weed", "Ghost Weed", "sea", ["block/lime_stained_glass_pane_post"], 6, None),
    ("jellyshroom", "Jellyshroom", "sea", ["item/jellyshroom"], 10, None),
    ("pygmy_fan", "Pygmy Fan", "sea", ["block/green_stained_glass_pane_post"], 3, None),
    ("purple_pinecone", "Purple Pinecone", "sea", ["block/glass_silver"], 4, None),
    ("redwort", "Redwort", "sea", ["block/orange_stained_glass_pane_post"], 3, None),
    ("regress_shell", "Regress Shell", "sea", ["block/pink_stained_glass_pane_post"], 3, None),
    ("rouge_cradle", "Rouge Cradle", "sea", ["block/glass_pane_post"], 3, None),
    ("sea_crown", "Sea Crown", "sea", ["block/ice"], 4, None),
    ("spotted_dockleaf", "Spotted Dockleaf", "sea", ["block/light_blue_stained_glass_pane_post"], 4, None),
    ("spotted_reeds", "Spotted Reeds", "sea", ["block/brown_stained_glass_pane_noside"], 3, None),
    ("sulfur_plant", "Sulfur Plant", "sea", ["block/glass_light_blue"], 0, None),
    ("tree_leech", "Tree Leech", "sea", ["block/glass_magenta"], 4, None),
    ("veined_nettle", "Veined Nettle", "sea", ["block/nettle"], 3, None),
    ("violet_beau", "Violet Beau", "sea", ["block/magenta_stained_glass_pane_post"], 3, None),
    ("grub_basket", "Grub Basket", "sea", ["block/orange_tulip"], 5, None),
    ("speckled_rattler", "Speckled Rattler", "land", ["block/glass_purple"], 4, None),
    ("voxel_shrub", "Voxel Shrub", "land", ["block/poppy"], 3, None),
    ("ming_plant", "Ming Plant", "land", ["block/orchid"], 4, None),
    ("fern_palm", "Fern Palm", "land", ["block/pink_tulip"], 3, None),
    ("jaffa_cup", "Jaffa Cup", "land", ["block/glass_orange"], 4, None),
    ("lantern_tree", "Lantern Tree", "land", ["block/lantern_tree_top"], 6, None),
    ("marblemelon_plant", "Marblemelon Plant", "land", ["block/double_paeonia_bottom"], 0, None),
    ("bulbo_tree", "Bulbo Tree", "land", ["block/glass_green"], 3, None),
    ("pink_cap", "Pink Cap", "land", ["block/glass_pink"], 5, None),
]

# Ours, drawn by make-item-textures.py: no donor has a usable Bulb Bush (the 4546B model's texture is
# missing from the pack). It keeps its id and its art and takes the game's name.
OWN = [("glow_bulb", "Bulb Bush")]

PARTS = ("bottom", "middle", "top")
OVERLAY_GROWTH = 0.01


class Donor:
    def __init__(self) -> None:
        self.zip = zipfile.ZipFile(RESOURCES / ARCHIVE)
        self.names = set(self.zip.namelist())

    def model(self, path: str) -> dict:
        return json.loads(self.zip.read(f"{PACK}models/{path}.json"))

    def texture(self, name: str) -> bytes | None:
        path = f"{PACK}textures/{name}.png"
        return self.zip.read(path) if path in self.names else None

    def meta(self, name: str) -> bytes | None:
        path = f"{PACK}textures/{name}.png.mcmeta"
        return self.zip.read(path) if path in self.names else None


def png_size(data: bytes) -> tuple[int, int]:
    return int.from_bytes(data[16:20], "big"), int.from_bytes(data[20:24], "big")


def placeholder(donor: Donor, name: str) -> bool:
    data = donor.texture(name)
    return data is None or png_size(data) == (1, 1)


def convert(donor: Donor, source: str, copied: set[str]) -> dict:
    """A donor model as one of ours, with its emissive twins resolved."""
    model = donor.model(source)
    textures: dict[str, str] = {}
    lit: set[str] = set()
    twins: dict[str, str] = {}
    for key, ref in model.get("textures", {}).items():
        name = ref.split(":")[-1]
        base, twin = name, name + "_e"
        if placeholder(donor, base) and donor.texture(twin) is not None:
            base = twin
            lit.add(key)
        elif donor.texture(twin) is not None:
            twins[key] = twin
        copied.add(base)
        textures[key] = "subnautica:block/" + base
        if key in twins:
            copied.add(twin)
            textures[key + "_e"] = "subnautica:block/" + twin
    textures["particle"] = next(iter(textures.values()))

    elements = []
    for element in model.get("elements", []):
        keys = {face["texture"].lstrip("#") for face in element["faces"].values()}
        element = dict(element)
        if keys & lit:
            element["neoforge_data"] = {"block_light": 15, "sky_light": 15}
            element["shade"] = False
        elements.append(element)
        glowing = keys & set(twins)
        if glowing:
            overlay = json.loads(json.dumps(element))
            # Vanilla refuses an element outside -16..32, and some donor plants already touch it.
            overlay["from"] = [max(-16.0, v - OVERLAY_GROWTH) for v in overlay["from"]]
            overlay["to"] = [min(32.0, v + OVERLAY_GROWTH) for v in overlay["to"]]
            for face in overlay["faces"].values():
                key = face["texture"].lstrip("#")
                if key in twins:
                    face["texture"] = f"#{key}_e"
            # Only the faces that have a glow are drawn again; the rest would be a second copy of
            # the plant for nothing.
            overlay["faces"] = {d: f for d, f in overlay["faces"].items() if f["texture"].endswith("_e")}
            overlay["neoforge_data"] = {"block_light": 15, "sky_light": 15}
            overlay["shade"] = False
            elements.append(overlay)
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures, "elements": elements}


def write_json(path: pathlib.Path, value: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8", newline="\n")


def rotations(model: str) -> list[dict]:
    """Four turns of the same model, so a bed of one plant does not stand in ranks."""
    return [{"model": model}] + [{"model": model, "y": y} for y in (90, 180, 270)]


def feature(block_id: str, kind: str, heights: tuple[int, int] | None) -> dict:
    config: dict = {"plant": {"type": "minecraft:simple_state_provider", "state": {"Name": f"subnautica:{block_id}"}}}
    if heights:
        config["height"] = {"type": "minecraft:uniform", "min_inclusive": heights[0], "max_inclusive": heights[1]}
    config["attempts"] = 10 if kind == "tall" else 16
    config["spread"] = 6
    return {"type": "subnautica:land_flora" if kind == "land" else "subnautica:seafloor_flora", "config": config}


def write_all(donor: Donor) -> None:
    copied: set[str] = set()
    lang_path = ASSETS / "lang/en_us.json"
    lang = json.loads(lang_path.read_text(encoding="utf-8"))
    for block_id, name, kind, models, _light, heights in FLORA:
        if kind == "tall":
            variants = {}
            for part, source in zip(PARTS, models):
                model_name = f"subnautica:block/flora/{block_id}_{part}"
                write_json(ASSETS / f"models/block/flora/{block_id}_{part}.json", convert(donor, source, copied))
                variants[f"part={part}"] = rotations(model_name)
            write_json(ASSETS / f"blockstates/{block_id}.json", {"variants": variants})
            item_parent = f"subnautica:block/flora/{block_id}_bottom"
        else:
            write_json(ASSETS / f"models/block/flora/{block_id}.json", convert(donor, models[0], copied))
            write_json(ASSETS / f"blockstates/{block_id}.json", {"variants": {"": rotations(f"subnautica:block/flora/{block_id}")}})
            item_parent = f"subnautica:block/flora/{block_id}"
        write_json(ASSETS / f"models/item/{block_id}.json", {"parent": item_parent})
        write_json(DATA / f"loot_table/blocks/{block_id}.json",
                   {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"subnautica:{block_id}"}]}]})
        write_json(DATA / f"worldgen/configured_feature/flora/{block_id}.json", feature(block_id, kind, heights))
        lang[f"block.subnautica.{block_id}"] = name
    for block_id, name in OWN:
        # Drawn by make-item-textures.py rather than taken from a donor, but planted like the rest.
        write_json(DATA / f"worldgen/configured_feature/flora/{block_id}.json", feature(block_id, "sea", None))
        lang[f"block.subnautica.{block_id}"] = name
    lang_path.write_text(json.dumps(dict(sorted(lang.items())), indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")

    for name in sorted(copied):
        out = ASSETS / f"textures/block/{name}.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_bytes(donor.texture(name))
        meta = donor.meta(name)
        if meta is not None:
            out.with_name(out.name + ".mcmeta").write_bytes(meta)
    print(f"{len(FLORA)} plants, {len(copied)} textures from {ARCHIVE} ({LICENCE})")


def check(donor: Donor) -> int:
    stale = 0
    for out in sorted((ASSETS / "textures/block/flora").glob("*.png")):
        data = donor.texture("flora/" + out.stem)
        if data != out.read_bytes():
            print(f"differs from its donor: {out.relative_to(ROOT)}")
            stale += 1
    print("all flora textures match their donor" if not stale else f"{stale} differ")
    return 1 if stale else 0


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    donor = Donor()
    if args.check:
        sys.exit(check(donor))
    write_all(donor)


if __name__ == "__main__":
    main()
