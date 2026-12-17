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

The second donor is Subnautica Ember (``se-1.3.2-neoforge-1.21.8.jar``), for what the 4546B pack
does not have: Anchor Pods, Bloodroot, Brine Lily, Crab Claw Kelp, Spiked Horn Grass, Tiger Plant,
Jordi's Tung, Pyrocoral, the Membrain Tree, Earthen Coral Tubes, Green Table Coral and Drooping
Stingers, and the ground and giant growths in ``SE_TERRAIN``. Its models are Blockbench files hung
as parents under ``se:custom/``; the script flattens each into one model of ours. Its textures land
in ``textures/block/se/``, apart from the pack's, so where a file came from stays visible. All
Rights Reserved, which decides nothing while this is private; the inventory records it.

What is not here, and why, is in ``docs/roadmap.md`` under P7's flora.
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

SE_ARCHIVE = "Mods/se-1.3.2-neoforge-1.21.8.jar"
SE_LICENCE = "All Rights Reserved"

# Kinds as above, plus "hanging", which grows down from a cave's roof.
# id, name in Subnautica, kind, se block models (bottom, middle, top for "tall"), light, height range
SE_FLORA = [
    ("anchor_pods", "Anchor Pods", "tall", ["anchor_pod_stem_post", "anchor_pod_stem_post", "anchor_pod"], 3, (4, 14)),
    ("bloodroot", "Bloodroot", "tall", ["blood_root", "blood_root", "blood_root_top"], 3, (2, 4)),
    ("brine_lily", "Brine Lily", "sea", ["brine_lily"], 8, None),
    ("crab_claw_kelp", "Crab Claw Kelp", "sea", ["crab_claw_kelp"], 6, None),
    ("spiked_horn_grass", "Spiked Horn Grass", "sea", ["spiked_horn_grass"], 3, None),
    ("tiger_plant", "Tiger Plant", "sea", ["tiger_plant"], 4, None),
    ("jordis_tung", "Jordi's Tung", "sea", ["jordis_tung"], 6, None),
    ("pyrocoral", "Pyrocoral", "sea", ["pyro_coral"], 9, None),
    ("membrain_tree", "Membrain Tree", "sea", ["membrain_tree"], 6, None),
    ("earthen_coral_tubes", "Earthen Coral Tubes", "sea", ["earthen_coral_tubes"], 2, None),
    ("green_table_coral", "Green Table Coral", "sea", ["table_coral_green"], 4, None),
    ("drooping_stingers", "Drooping Stingers", "hanging", ["dropping_stingers"], 7, (1, 3)),
    # Ours: the game's tree has tendrils but gives them no name of their own.
    ("cove_tree_tendril", "Giant Cove Tree Tendril", "hanging", ["big_tree_cove_tendril"], 5, (1, 4)),
]

# Ground and the bodies of the giant growths. The game names none of the ground, so those names are
# ours. id, name, se block model, shape ("cube" or "pillar"), texture override
SE_TERRAIN = [
    # se tops this one with a purple crust whose border repeats every block. Across a plain with few
    # plants on it that is a grid, so it wears the plain sand se gives its sides.
    ("safe_shallows_sand", "Safe Shallows Sand", "safe_shallows_sand", "cube", "sesand"),
    ("grassy_plateaus_sand", "Grassy Plateaus Sand", "grassy_plateau_sand", "cube", None),
    ("grassy_plateaus_rock", "Grassy Plateaus Rock", "grassy_plateau_stone", "cube", None),
    ("kelp_moss", "Kelp Moss", "kelp_moss", "cube", None),
    ("tree_mushroom_stem", "Tree Mushroom Stem", "mushroom_tree_wood", "pillar", None),
    ("tree_mushroom", "Tree Mushroom", "tree_mushroom", "cube", None),
    ("giant_coral_tubes", "Giant Coral Tubes", "coral_tube_block", "cube", None),
    ("giant_cove_tree", "Giant Cove Tree", "tree_cove_log", "pillar", None),
    # se draws its gel sack block with base glass; its gel sack texture is the gel sack.
    ("cove_tree_gel_sack", "Cove Tree Gel Sack", "tree_cove_gel_sack_core", "cube", "gelsack"),
]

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


class SeDonor:
    """Subnautica Ember's jar, read as a resource pack."""

    def __init__(self) -> None:
        self.zip = zipfile.ZipFile(RESOURCES / SE_ARCHIVE)
        self.names = set(self.zip.namelist())

    def model(self, path: str) -> dict:
        return json.loads(self.zip.read(f"assets/se/models/{path}.json"))

    def texture(self, name: str) -> bytes | None:
        path = f"assets/se/textures/block/{name}.png"
        return self.zip.read(path) if path in self.names else None


# Vanilla's legal element rotations, and how far an element may reach; a donor past either fails
# to load rather than drawing wrong, so the script refuses it here instead.
LEGAL_ANGLES = {-45.0, -22.5, 0.0, 22.5, 45.0}


def convert_se(donor: SeDonor, name: str, copied: set[str], override: str | None = None) -> dict:
    """An se block model as one of ours: its Blockbench parent flattened in, its textures moved."""
    model = donor.model("block/" + name)
    textures = {}
    for key, ref in model.get("textures", {}).items():
        texture = override or ref.split("/")[-1]
        copied.add(texture)
        textures[key] = f"subnautica:block/se/{texture}"
    parent = model.get("parent", "")
    if parent.startswith("se:custom/"):
        body = donor.model(parent.split(":", 1)[1])
        for element in body["elements"]:
            angle = float(element.get("rotation", {}).get("angle", 0))
            if angle not in LEGAL_ANGLES or min(element["from"]) < -16 or max(element["to"]) > 32:
                raise SystemExit(f"{name}: an element vanilla would refuse ({angle} degrees, {element['from']}..{element['to']})")
        out = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures, "elements": body["elements"]}
        if "display" in body:
            out["display"] = body["display"]
        return out
    out = {"parent": "minecraft:" + parent.split(":")[-1], "textures": textures}
    if parent.split("/")[-1] in ("cross", "fence_post", "crop"):
        out["render_type"] = "minecraft:cutout"
    return out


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


FEATURE_TYPES = {"land": "subnautica:land_flora", "hanging": "subnautica:hanging_flora"}


CARPETS = {"blood_grass": (17, 5)}


def feature(block_id: str, kind: str, heights: tuple[int, int] | None) -> dict:
    config: dict = {"plant": {"type": "minecraft:simple_state_provider", "state": {"Name": f"subnautica:{block_id}"}}}
    if heights:
        config["height"] = {"type": "minecraft:uniform", "min_inclusive": heights[0], "max_inclusive": heights[1]}
    # A clump, not a bed: make-crater-biomes.py counts on three to a clump when it turns the game's
    # plants per chunk into clumps per chunk. Blood Grass alone is a carpet.
    config["attempts"], config["spread"] = CARPETS.get(block_id, (3, 2))
    return {"type": FEATURE_TYPES.get(kind, "subnautica:seafloor_flora"), "config": config}


def plant_loot(block_id: str) -> dict:
    pools = [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"subnautica:{block_id}"}]}]
    harvests = {
        "kelp_frond": ("creepvine_seed_cluster", "top"),
        "bloodvine": ("blood_oil", "top"),
        "sulfur_plant": ("cave_sulfur", None),
    }
    if block_id in harvests:
        item, part = harvests[block_id]
        extra = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"subnautica:{item}"}]}
        if part is not None:
            extra["conditions"] = [{"condition": "minecraft:block_state_property", "block": f"subnautica:{block_id}", "properties": {"part": part}}]
        pools.append(extra)
    return {"type": "minecraft:block", "pools": pools}


def write_se(donor: SeDonor, lang: dict) -> int:
    """The se rows: plants as the pack's are written, then the ground and the giant growths."""
    copied: set[str] = set()
    for block_id, name, kind, models, _light, heights in SE_FLORA:
        if kind == "tall":
            variants = {}
            for part, source in zip(PARTS, models):
                write_json(ASSETS / f"models/block/flora/{block_id}_{part}.json", convert_se(donor, source, copied))
                variants[f"part={part}"] = rotations(f"subnautica:block/flora/{block_id}_{part}")
            write_json(ASSETS / f"blockstates/{block_id}.json", {"variants": variants})
            # The crown is the plant a diver recognises; an anchor pod's foot is a bare stem.
            item_parent = f"subnautica:block/flora/{block_id}_top"
        else:
            write_json(ASSETS / f"models/block/flora/{block_id}.json", convert_se(donor, models[0], copied))
            write_json(ASSETS / f"blockstates/{block_id}.json", {"variants": {"": rotations(f"subnautica:block/flora/{block_id}")}})
            item_parent = f"subnautica:block/flora/{block_id}"
        write_json(ASSETS / f"models/item/{block_id}.json", {"parent": item_parent})
        write_json(DATA / f"loot_table/blocks/{block_id}.json", plant_loot(block_id))
        write_json(DATA / f"worldgen/configured_feature/flora/{block_id}.json", feature(block_id, kind, heights))
        lang[f"block.subnautica.{block_id}"] = name
    for block_id, name, source, shape, override in SE_TERRAIN:
        write_json(ASSETS / f"models/block/{block_id}.json", convert_se(donor, source, copied, override))
        model = f"subnautica:block/{block_id}"
        if shape == "pillar":
            variants = {"axis=y": {"model": model}, "axis=x": {"model": model, "x": 90, "y": 90}, "axis=z": {"model": model, "x": 90}}
        else:
            variants = {"": {"model": model}}
        write_json(ASSETS / f"blockstates/{block_id}.json", {"variants": variants})
        write_json(ASSETS / f"models/item/{block_id}.json", {"parent": model})
        write_json(DATA / f"loot_table/blocks/{block_id}.json",
                   {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"subnautica:{block_id}"}]}]})
        lang[f"block.subnautica.{block_id}"] = name
    for texture in sorted(copied):
        out = ASSETS / f"textures/block/se/{texture}.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_bytes(donor.texture(texture))
    print(f"{len(SE_FLORA)} plants and {len(SE_TERRAIN)} blocks, {len(copied)} textures from {SE_ARCHIVE} ({SE_LICENCE})")
    return len(copied)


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
        write_json(DATA / f"loot_table/blocks/{block_id}.json", plant_loot(block_id))
        write_json(DATA / f"worldgen/configured_feature/flora/{block_id}.json", feature(block_id, kind, heights))
        lang[f"block.subnautica.{block_id}"] = name
    write_se(SeDonor(), lang)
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
    se = SeDonor()
    for out in sorted((ASSETS / "textures/block/se").glob("*.png")):
        if se.texture(out.stem) != out.read_bytes():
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
