#!/usr/bin/env python3
"""Write this mod's own item and block textures from the maps and recipes below.

    python scripts/make-item-textures.py

Each texture is a 16x16 RGBA PNG written under src/main/resources/assets/subnautica/textures.
The map is the source: a PNG cannot be reviewed in a diff, and a texture whose only definition is
a binary file is a texture nobody can correct.

What is left here is the material and terrain art - the things no donor draws the way this mod
needs them. **The equipment icons are no longer drawn here**: the art pass this file's docstring
once promised happened, and they come from the donors instead, declared row by row in
`import-donor-item-textures.py`. Do not add an item shape back: the two scripts write to the same
directory and the last one run would win.

Re-run it after editing a map; the output is committed.
"""

from __future__ import annotations

import math
import pathlib
import random
import struct
import zlib

TRANSPARENT = (0, 0, 0, 0)

PALETTE = {
    ".": TRANSPARENT,
    "o": (0x38, 0x45, 0x4D, 0xFF),  # outline
    "H": (0xE3, 0xF1, 0xF7, 0xFF),  # highlight, the lit edge
    "B": (0xAF, 0xC2, 0xCC, 0xFF),  # steel body
    "s": (0x7C, 0x8E, 0x99, 0xFF),  # shaded edge
    "C": (0x4F, 0xC3, 0xF7, 0xFF),  # the band, same cyan as the HUD bar
    "V": (0x6E, 0x7F, 0x8A, 0xFF),  # valve
    "g": (0x2E, 0x6B, 0x4F, 0xFF),  # circuit board
    "d": (0x1C, 0x42, 0x31, 0xFF),  # the dial sunk into it
    "p": (0xE8, 0xBB, 0x2E, 0xFF),  # contact pins
    "r": (0xE0, 0x4C, 0x4C, 0xFF),  # the needle's north end
}

# The Compass chip. Drawn here rather than imported because no donor has one: the only compasses
# in ../Resources are the real game's own HUD frames, and this set stays on art a modder or this
# project made. A board with contact pins and a sunken dial, so it reads as a chip first.
COMPASS_CHIP = [
    "................",
    "................",
    "..oooooooooooo..",
    "..oggggggggggo..",
    "..oggddddddggo..",
    ".pogddddddddgop.",
    "..ogdddrrdddgo..",
    ".pogdddrrdddgop.",
    "..ogdddHHdddgo..",
    ".pogdddHHdddgop.",
    "..ogddddddddgo..",
    ".pogddddddddgop.",
    "..oggddddddggo..",
    "..oggggggggggo..",
    "..oooooooooooo..",
    "................",
]

# The fabricator's face: a steel panel with a lit screen in it.
FABRICATOR = [
    "oooooooooooooooo",
    "oHHHHHHHHHHHHHHo",
    "oHBBBBBBBBBBBBso",
    "oHBooooooooooBso",
    "oHBoCCCCCCCCoBso",
    "oHBoCCCCCCCCoBso",
    "oHBoCCCCCCCCoBso",
    "oHBoCCCCCCCCoBso",
    "oHBoooooooooBBso",
    "oHBBBBBBBBBBBBso",
    "oHBoooooooooBBso",
    "oHBoHHHHHHHHoBso",
    "oHBoooooooooBBso",
    "oHBBBBBBBBBBBBso",
    "osssssssssssssso",
    "oooooooooooooooo",
]
BLOCK_MAPS = {"fabricator": FABRICATOR}

# One silhouette for every gathered material, recoloured per material. A set of resources should
# read as a set: same lump, different mineral, so a diver tells them apart by colour at a glance in
# a dark inventory rather than by shape.
CHUNK = [
    "................",
    "................",
    ".....oooo.......",
    "....oHHBso......",
    "...oHHBBBso.....",
    "..oHBBBBBBso....",
    "..oHBBBBBBsso...",
    "..oBBBBBBBsso...",
    "...oBBBBBBsso...",
    "...oBBBBBBso....",
    "....osBBBso.....",
    ".....ossso......",
    "......ooo.......",
    "................",
    "................",
    "................",
]

# A bar with a bevelled top, for anything refined out of raw material.
INGOT = [
    "................",
    "................",
    "................",
    "................",
    "....oooooooo....",
    "...oHHHHHHHso...",
    "..oHHBBBBBBsso..",
    "..oHBBBBBBBsso..",
    "..oBBBBBBBBsso..",
    "..osBBBBBBBsso..",
    "..ossssssssso...",
    "...ooooooooo....",
    "................",
    "................",
    "................",
    "................",
]

# A coil, which is what wire looks like before it is part of something.
WIRE = [
    "................",
    "................",
    "...oooooooo.....",
    "..oHHHHHHHso....",
    "..oBooooooBo....",
    "..oBoHHHHoBo....",
    "..oBoBooBoBo....",
    "..oBoBooBoBo....",
    "..oBoHHHHoBo....",
    "..oBoooooo.o....",
    "..osBBBBBBso....",
    "...osssssso.....",
    "....oooooo......",
    "................",
    "................",
    "................",
]

MESH = [
    "................",
    "................",
    "....oooooooo....",
    "...oHBHBHBHso...",
    "..oHBHBHBHBsso..",
    "..oBHBHBHBHsso..",
    "..oHBHBHBHBsso..",
    "..oBHBHBHBHsso..",
    "..oHBHBHBHBsso..",
    "..oBBBBBBBBsso..",
    "...osssssssso...",
    "....oooooooo....",
    "................",
    "................",
    "................",
    "................",
]

VIAL = [
    "................",
    "......oooo......",
    ".....oHHBso.....",
    ".....osssso.....",
    ".....oHBBso.....",
    "....oHHBBBso....",
    "....oHBBBBso....",
    "....oHBBBBso....",
    "....oBBBBBso....",
    "....oBBBBBso....",
    "....oBBBBBso....",
    "....osssssso....",
    ".....oooooo.....",
    "................",
    "................",
    "................",
]

CHIP = [
    "................",
    "................",
    "...o.o.o.o.o....",
    "..oooooooooooo..",
    ".ooHBBBBBBBBsoo.",
    "..oHBoHHHoBBso..",
    ".ooHBoBBBoBBsoo.",
    "..oBBoBBBoBBso..",
    ".ooBBBoooBBBsoo.",
    "..oBBBBBBBBBso..",
    ".ooosssssssssoo.",
    "..oooooooooooo..",
    "...o.o.o.o.o....",
    "................",
    "................",
    "................",
]


def material_palette(body: tuple) -> tuple:
    highlight = tuple(round(channel + (255 - channel) * 0.48) for channel in body)
    shade = tuple(round(channel * 0.70) for channel in body)
    outline = tuple(round(channel * 0.38) for channel in body)
    return highlight, body, shade, outline

# highlight, body, shade, outline
MATERIALS = {
    "titanium": ((0xE8, 0xEE, 0xF2), (0xB4, 0xC0, 0xC8), (0x7D, 0x8A, 0x93), (0x3A, 0x43, 0x49)),
    "copper_ore": ((0xF0, 0xA8, 0x72), (0xC8, 0x6E, 0x3C), (0x8E, 0x48, 0x24), (0x45, 0x23, 0x12)),
    "silver_ore": ((0xF4, 0xF6, 0xF8), (0xC6, 0xCE, 0xD6), (0x8C, 0x95, 0x9E), (0x43, 0x49, 0x50)),
    "gold": ((0xFF, 0xE3, 0x8A), (0xE8, 0xBB, 0x2E), (0xA8, 0x83, 0x14), (0x4F, 0x3D, 0x0A)),
    "lead": ((0xA8, 0xA8, 0xB8), (0x78, 0x78, 0x8C), (0x53, 0x53, 0x64), (0x2B, 0x2B, 0x35)),
    "diamond": ((0xDC, 0xFC, 0xF8), (0x8E, 0xE8, 0xE0), (0x4F, 0xA8, 0xA4), (0x25, 0x5A, 0x5C)),
    "lithium": ((0xF2, 0xE8, 0xF8), (0xCB, 0xB4, 0xDE), (0x92, 0x7C, 0xA6), (0x47, 0x3A, 0x55)),
    "quartz": material_palette((0xe2, 0xe5, 0xe6)),
    "salt": material_palette((0xe1, 0xbd, 0xa5)),
    "magnetite": material_palette((0x71, 0x64, 0xa0)),
    "ruby": material_palette((0xcc, 0x40, 0x51)),
    "nickel_ore": material_palette((0x7d, 0x97, 0x7b)),
    "crystalline_sulfur": material_palette((0xf1, 0xbb, 0x29)),
    "kyanite": material_palette((0x4c, 0xa3, 0xec)),
    "uraninite_crystal": material_palette((0x8b, 0xc3, 0x4a)),
    "metal_salvage": material_palette((0x7f, 0xab, 0xae)),
    "creepvine_seed_cluster": material_palette((0xe2, 0xad, 0x4b)),
    "cave_sulfur": material_palette((0xe1, 0x8b, 0x37)),
    "blood_oil": material_palette((0xb2, 0x29, 0x44)),
    "stalker_tooth": material_palette((0xd9, 0xc8, 0x99)),
    "bladderfish": material_palette((0xab, 0x76, 0xc0)),
}

COMPONENTS = {
    "glass": (INGOT, material_palette((0xa9, 0xdc, 0xe6))),
    "plasteel_ingot": (INGOT, material_palette((0xa0, 0x97, 0xc5))),
    "silicone_rubber": (INGOT, material_palette((0x72, 0x6a, 0x60))),
    "fiber_mesh": (MESH, material_palette((0xc6, 0xce, 0xaa))),
    "lubricant": (VIAL, material_palette((0xe1, 0xc1, 0x50))),
    "wiring_kit": (CHIP, material_palette((0xcd, 0xb5, 0x76))),
    "computer_chip": (CHIP, material_palette((0x41, 0xb1, 0x96))),
    "advanced_wiring_kit": (CHIP, material_palette((0xb8, 0x77, 0xcf))),
    "enameled_glass": (INGOT, material_palette((0x57, 0xb8, 0xc5))),
    "aerogel": (MESH, material_palette((0xdb, 0x8d, 0x93))),
    "benzene": (VIAL, material_palette((0xb5, 0x41, 0x63))),
    "synthetic_fibers": (MESH, material_palette((0xa5, 0xbc, 0xf0))),
    "hydrochloric_acid": (VIAL, material_palette((0x87, 0xb9, 0x43))),
    "polyaniline": (CHIP, material_palette((0xde, 0xa5, 0x48))),
    "titanium_ingot": (INGOT, MATERIALS["titanium"]),
    "copper_wire": (WIRE, MATERIALS["copper_ore"]),
}

# base, light, dark, accent - the accent is the mineral showing through the rock.
ROCKS = {
    "limestone_outcrop": ((0xCB, 0xC3, 0xA6), (0xE0, 0xD9, 0xBE), (0xA3, 0x9B, 0x80), (0xB6, 0xC2, 0xC8)),
    "sandstone_outcrop": ((0xC8, 0x9E, 0x6A), (0xDF, 0xB9, 0x8A), (0x9B, 0x76, 0x4A), (0xD8, 0xC0, 0x7A)),
    "shale_outcrop": ((0x4C, 0x4F, 0x58), (0x63, 0x67, 0x72), (0x33, 0x35, 0x3C), (0x8E, 0xE8, 0xE0)),
    # The lava zone's floor. Appended rather than inserted: the seed each rock is drawn from is its
    # position in this table, so a new entry in the middle would redraw the three above it.
    "volcanic_rock": ((0x2B, 0x27, 0x29), (0x3B, 0x36, 0x38), (0x1A, 0x17, 0x18), (0x6E, 0x3B, 0x27)),
    **{
        name: (MATERIALS[material][2], MATERIALS[material][1], MATERIALS[material][3], MATERIALS[material][0])
        for name, material in (
            ("quartz_deposit", "quartz"),
            ("salt_deposit", "salt"),
            ("magnetite_deposit", "magnetite"),
            ("ruby_deposit", "ruby"),
            ("nickel_ore_deposit", "nickel_ore"),
            ("crystalline_sulfur_deposit", "crystalline_sulfur"),
            ("kyanite_deposit", "kyanite"),
            ("uraninite_crystal_deposit", "uraninite_crystal"),
            ("metal_salvage_scrap", "metal_salvage"),
        )
    },
}

# What shows through a vent's cracks. Dark basalt with heat in it, and the heat is the point: see
# ModBlocks.MOLTEN_ROCK for why this is a rock and not lava.
MOLTEN_BASE = ((0x24, 0x1E, 0x1E), (0x31, 0x29, 0x28), (0x16, 0x12, 0x12))
MOLTEN_HEAT = ((0x8A, 0x2B, 0x0E), (0xD4, 0x5A, 0x11), (0xF5, 0xA6, 0x29), (0xFF, 0xE9, 0x8A))


def recoloured_chunk(colours: tuple) -> list[list[tuple]]:
    highlight, body, shade, outline = colours
    palette = {".": TRANSPARENT, "o": outline + (0xFF,), "H": highlight + (0xFF,),
               "B": body + (0xFF,), "s": shade + (0xFF,)}
    return [[palette[key] for key in row] for row in CHUNK]


def rock(colours: tuple, seed: int) -> list[list[tuple]]:
    """A speckled stone face with mineral showing through.

    Deterministic from the seed, so re-running the script does not produce a different rock and a
    diff that says a texture changed means someone changed it.
    """
    import random

    base, light, dark, accent = colours
    rng = random.Random(seed)
    pixels = []
    for y in range(16):
        row = []
        for x in range(16):
            roll = rng.random()
            if roll < 0.14:
                colour = light
            elif roll < 0.30:
                colour = dark
            else:
                colour = base
            row.append(colour + (0xFF,))
        pixels.append(row)
    # Mineral speckles last, in small clusters rather than single pixels, so they read as veins
    # rather than as noise.
    for _ in range(7):
        x, y = rng.randrange(1, 15), rng.randrange(1, 15)
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            if rng.random() < 0.75:
                pixels[(y + dy) % 16][(x + dx) % 16] = accent + (0xFF,)
    return pixels


# The Bulb Bush, still drawn here: the 4546B pack's model of it has lost its texture, so it is
# the one plant no donor supplies. The rest of the flora is imported by import-donor-flora.py.
GLOW_STALK = ((0x12, 0x36, 0x42), (0x20, 0x58, 0x62))
GLOW_HEAD = ((0x3A, 0xC8, 0xD4), (0xEA, 0xFF, 0xFF))


def glow_bulb() -> list[list[tuple]]:
    """A few stalks, each ending in a lit head. The light is the point: see ModBlocks.GLOW_BULB."""
    dark, stalk = GLOW_STALK
    halo, core = GLOW_HEAD
    pixels = [[TRANSPARENT] * 16 for _ in range(16)]
    rng = random.Random(97)
    for root, height in ((4, 9), (9, 12), (12, 6)):
        lean = rng.uniform(-0.2, 0.2)
        tip = root
        for step in range(height):
            row = 15 - step
            tip = root + int(round(step * lean))
            for column, shade in ((tip, dark), (tip + 1, stalk)):
                if 0 <= column < 16:
                    pixels[row][column] = shade + (0xFF,)
        head = 15 - height
        for dy, dx, shade in ((0, 0, halo), (0, 1, halo), (-1, 0, core), (-1, 1, core), (-2, 0, halo), (-2, 1, halo), (-1, -1, halo), (-1, 2, halo)):
            row, column = head + dy, tip + dx
            if 0 <= row < 16 and 0 <= column < 16:
                pixels[row][column] = shade + (0xFF,)
    return pixels


def molten() -> list[list[tuple]]:
    """Cracked rock with lava in the cracks, drawn as walks rather than as a pattern.

    Three cracks wander across the face, each hot at its centre and cooling outwards, so the seams
    read as depth rather than as orange lines painted on stone.
    """
    base, light, dark = MOLTEN_BASE
    deep, body, bright, white = MOLTEN_HEAT
    rng = random.Random(61)
    pixels = []
    for _ in range(16):
        row = []
        for _ in range(16):
            roll = rng.random()
            row.append((light if roll < 0.18 else dark if roll < 0.38 else base) + (0xFF,))
        pixels.append(row)

    def heat(x: int, y: int, colour: tuple) -> None:
        pixels[y % 16][x % 16] = colour + (0xFF,)

    for start, vertical in ((2, False), (9, False), (6, True)):
        position = start
        for step in range(16):
            position += rng.choice((-1, 0, 0, 1))
            x, y = (position, step) if vertical else (step, position)
            # Hottest at the seam, with one cooler pixel either side: a crack has edges.
            heat(x, y, white if rng.random() < 0.25 else bright)
            heat(x + (0 if vertical else 0), y + (0 if vertical else 1), body)
            heat(x + (1 if vertical else 0), y - (0 if vertical else 1), deep)
    return pixels


def chunk(tag: bytes, payload: bytes) -> bytes:
    return (struct.pack(">I", len(payload)) + tag + payload
            + struct.pack(">I", zlib.crc32(tag + payload) & 0xFFFFFFFF))


def png(rows: list[str] | list[list[tuple]]) -> bytes:
    height = len(rows)
    width = len(rows[0])
    for index, row in enumerate(rows):
        if len(row) != width:
            raise ValueError(f"row {index} is {len(row)} wide, expected {width}")

    raw = bytearray()
    for row in rows:
        raw.append(0)  # filter type 0: no prediction, so the bytes stay readable
        for key in row:
            raw.extend(PALETTE[key] if isinstance(key, str) else key)

    header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)  # 8-bit RGBA
    return (b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", header)
            + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
            + chunk(b"IEND", b""))


# A container background, drawn rather than mapped: 176 by 166 of pixel art would be unreadable in
# a diff, and the only thing that actually matters is that the wells sit under the menu's slots.
GUI_WIDTH, GUI_HEIGHT = 176, 166
PANEL = (0xC6, 0xC6, 0xC6, 0xFF)
PANEL_LIGHT = (0xFF, 0xFF, 0xFF, 0xFF)
PANEL_DARK = (0x55, 0x55, 0x55, 0xFF)
WELL = (0x8B, 0x8B, 0x8B, 0xFF)
WELL_DARK = (0x37, 0x37, 0x37, 0xFF)

# Slot positions, mirrored from FabricatorMenu. If the two drift, the wells stop lining up.
PLAYER_SLOTS = ([(8 + column * 18, 84 + row * 18) for row in range(3) for column in range(9)]
                + [(8 + column * 18, 142) for column in range(9)])
FABRICATOR_SLOTS = ([(8 + column * 18, 140 + row * 18) for row in range(3) for column in range(9)]
                    + [(8 + column * 18, 198) for column in range(9)] + [(80, 96)])


# Slot positions, mirrored from DiveGearMenu. Same rule as above: if the two drift, the wells and
# the slots stop lining up and nothing says so.
GEAR_SLOTS = [(62 + index * 18, 36) for index in range(3)]


def panel(height: int = GUI_HEIGHT) -> list[list[tuple]]:
    """A blank vanilla-style panel: the bevel every container screen is drawn on."""
    pixels = [[PANEL for _ in range(GUI_WIDTH)] for _ in range(height)]
    for column in range(GUI_WIDTH):
        pixels[0][column] = PANEL_LIGHT
        pixels[height - 1][column] = PANEL_DARK
    for row in range(height):
        pixels[row][0] = PANEL_LIGHT
        pixels[row][GUI_WIDTH - 1] = PANEL_DARK
    return pixels


def wells(pixels: list[list[tuple]], slots: list[tuple]) -> None:
    """Sinks a slot-sized well at each position, which is all a slot is in a vanilla screen."""
    for x, y in slots:
        for row in range(max(0, y - 1), min(len(pixels), y + 17)):
            for column in range(max(0, x - 1), min(GUI_WIDTH, x + 17)):
                inside = y <= row < y + 16 and x <= column < x + 16
                pixels[row][column] = WELL if inside else WELL_DARK


def dive_gear() -> list[list[tuple]]:
    """The gear screen: a tank well and two chip wells over the diver's own inventory."""
    pixels = panel()
    wells(pixels, GEAR_SLOTS + PLAYER_SLOTS)
    # A rule under the gear row, so the three slots read as equipment rather than as storage that
    # happens to be higher up the screen.
    for column in range(7, GUI_WIDTH - 7):
        pixels[62][column] = WELL_DARK
        pixels[63][column] = PANEL_LIGHT
    return pixels


def gui() -> list[list[tuple]]:
    pixels = panel(222)
    wells(pixels, FABRICATOR_SLOTS)
    for row in range(100, 110):
        for column in range(7, 75):
            pixels[row][column] = WELL if 101 <= row < 109 and 8 <= column < 74 else WELL_DARK
    return pixels


def main() -> None:
    textures = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/subnautica/textures"
    items, blocks = textures / "item", textures / "block"
    items.mkdir(parents=True, exist_ok=True)
    blocks.mkdir(parents=True, exist_ok=True)

    written = 0
    for name, colours in MATERIALS.items():
        (items / f"{name}.png").write_bytes(png(recoloured_chunk(colours)))
        written += 1
    # Crafted items borrow the colours of what they are made of, so a diver reads the chain.
    for name, (shape, colours) in COMPONENTS.items():
        highlight, body, shade, outline = colours
        palette = {".": TRANSPARENT, "o": outline + (0xFF,), "H": highlight + (0xFF,),
                   "B": body + (0xFF,), "s": shade + (0xFF,)}
        (items / f"{name}.png").write_bytes(png([[palette[key] for key in row] for row in shape]))
        written += 1
    (items / "compass.png").write_bytes(png(COMPASS_CHIP))
    written += 1
    for name, rows in BLOCK_MAPS.items():
        (blocks / f"{name}.png").write_bytes(png(rows))
        written += 1
    screens = textures / "gui"
    screens.mkdir(parents=True, exist_ok=True)
    (screens / "fabricator.png").write_bytes(png(gui()))
    (screens / "dive_gear.png").write_bytes(png(dive_gear()))
    written += 2
    for seed, (name, colours) in enumerate(ROCKS.items()):
        (blocks / f"{name}.png").write_bytes(png(rock(colours, seed)))
        written += 1
    (blocks / "glow_bulb.png").write_bytes(png(glow_bulb()))
    (blocks / "molten_rock.png").write_bytes(png(molten()))
    written += 2
    print(f"wrote {written} textures under {textures}")


if __name__ == "__main__":
    main()
