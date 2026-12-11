#!/usr/bin/env python3
"""Write this mod's own item and block textures from the maps and recipes below.

    python scripts/make-item-textures.py

Each texture is a 16x16 RGBA PNG written under src/main/resources/assets/subnautica/textures.
The map is the source: a PNG cannot be reviewed in a diff, and a texture whose only definition is
a binary file is a texture nobody can correct. Donor packs are not used here; these are ours, and
they are meant to be replaced when the art pass for the HUD and item set happens.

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
}

# An upright tank with a valve on top and a band around the middle.
OXYGEN_TANK = [
    "................",
    "......ooo.......",
    "......oVo.......",
    "......oVo.......",
    ".....oooooo.....",
    "....oHBBBBso....",
    "....oHBBBBso....",
    "....oHCCCCso....",
    "....oHCCCCso....",
    "....oHBBBBso....",
    "....oHBBBBso....",
    "....oHBBBBso....",
    "....oHBBBBso....",
    "....oHBBBBso....",
    ".....oooooo.....",
    "................",
]

TEXTURES = {"oxygen_tank": OXYGEN_TANK}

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

# A lens with a strap. One shape for the whole mask line; the tier is the colour of the glass.
MASK = [
    "................",
    "................",
    "...oooooooooo...",
    "..oHHHHHHHHHHo..",
    ".oHBooooooooBso.",
    "oHBoCCCCCCCCoBso",
    "oHBoCCCCCCCCoBso",
    "oHBoCCCCCCCCoBso",
    "oHBoCCCCCCCCoBso",
    ".oBoooooooooBso.",
    "..oBBBBBBBBBso..",
    "...osssssssso...",
    "....oo....oo....",
    "................",
    "................",
    "................",
]

# A cell standing on end, with a terminal on top.
BATTERY = [
    "................",
    "................",
    ".....oooo.......",
    ".....oCCo.......",
    "...oooooooo.....",
    "...oHHBBBso.....",
    "...oHHBBBso.....",
    "...oHHBBBso.....",
    "...oHHBBBso.....",
    "...oHHBBBso.....",
    "...oHHBBBso.....",
    "...oHHBBBso.....",
    "...osssssso.....",
    "...oooooooo.....",
    "................",
    "................",
]

# The same idea, wider and with two terminals: more of it, in one block.
POWER_CELL = [
    "................",
    "...oooo..oooo...",
    "...oCCo..oCCo...",
    ".oooooooooooooo.",
    ".oHHBBBBBBBBBso.",
    ".oHHBBBBBBBBBso.",
    ".oHHBBBBBBBBBso.",
    ".oHHBBBBBBBBBso.",
    ".oHHBBBBBBBBBso.",
    ".oHHBBBBBBBBBso.",
    ".oHHBBBBBBBBBso.",
    ".osssssssssssso.",
    ".oooooooooooooo.",
    "................",
    "................",
    "................",
]

# A body with an intake at the nose and a grip underneath.
SEAGLIDE = [
    "................",
    "................",
    "...oooooooooo...",
    "..oCHHBBBBBBso..",
    "..oCHHBBBBBBso..",
    "..oCHHBBBBBBso..",
    "...oossBBssoo...",
    "......oBBo......",
    "......oBBo......",
    "......oBBo......",
    "......osso......",
    "......oooo......",
    "................",
    "................",
    "................",
    "................",
]

# A handheld with a lens at the top and a grip below.
SCANNER = [
    "................",
    "....oooooooo....",
    "...oHHBBBBBso...",
    "...oHBoooooso...",
    "...oHBoCCCoso...",
    "...oHBoCCCoso...",
    "...oHBoooooso...",
    "...oHHBBBBBso...",
    "...osssssssso...",
    "....oBBBBBBo....",
    "....oBssssso....",
    "....oooooooo....",
    "................",
    "................",
    "................",
    "................",
]

# Everything else that is one shape in one colour: the accent says which item it is.
PAINTED = {
    "battery": (BATTERY, (0xE8, 0xBB, 0x2E)),
    "power_cell": (POWER_CELL, (0xF0, 0x7A, 0x2E)),
    "seaglide": (SEAGLIDE, (0x4F, 0xC3, 0xF7)),
    "scanner": (SCANNER, (0x7D, 0xE8, 0x6A)),
}

# The band around a tank says which tank it is.
TANK_BANDS = {"oxygen_tank": (0x4F, 0xC3, 0xF7), "high_capacity_o2_tank": (0xE8, 0xBB, 0x2E)}
# The glass of a mask says how deep it takes you.
MASK_GLASS = {"diving_mask": (0x8E, 0xE8, 0xE0), "rebreather": (0xB4, 0xA8, 0xF0)}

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

# highlight, body, shade, outline
MATERIALS = {
    "titanium": ((0xE8, 0xEE, 0xF2), (0xB4, 0xC0, 0xC8), (0x7D, 0x8A, 0x93), (0x3A, 0x43, 0x49)),
    "copper_ore": ((0xF0, 0xA8, 0x72), (0xC8, 0x6E, 0x3C), (0x8E, 0x48, 0x24), (0x45, 0x23, 0x12)),
    "silver_ore": ((0xF4, 0xF6, 0xF8), (0xC6, 0xCE, 0xD6), (0x8C, 0x95, 0x9E), (0x43, 0x49, 0x50)),
    "gold": ((0xFF, 0xE3, 0x8A), (0xE8, 0xBB, 0x2E), (0xA8, 0x83, 0x14), (0x4F, 0x3D, 0x0A)),
    "lead": ((0xA8, 0xA8, 0xB8), (0x78, 0x78, 0x8C), (0x53, 0x53, 0x64), (0x2B, 0x2B, 0x35)),
    "diamond": ((0xDC, 0xFC, 0xF8), (0x8E, 0xE8, 0xE0), (0x4F, 0xA8, 0xA4), (0x25, 0x5A, 0x5C)),
    "lithium": ((0xF2, 0xE8, 0xF8), (0xCB, 0xB4, 0xDE), (0x92, 0x7C, 0xA6), (0x47, 0x3A, 0x55)),
}

# base, light, dark, accent - the accent is the mineral showing through the rock.
ROCKS = {
    "limestone_outcrop": ((0xCB, 0xC3, 0xA6), (0xE0, 0xD9, 0xBE), (0xA3, 0x9B, 0x80), (0xB6, 0xC2, 0xC8)),
    "sandstone_outcrop": ((0xC8, 0x9E, 0x6A), (0xDF, 0xB9, 0x8A), (0x9B, 0x76, 0x4A), (0xD8, 0xC0, 0x7A)),
    "shale_outcrop": ((0x4C, 0x4F, 0x58), (0x63, 0x67, 0x72), (0x33, 0x35, 0x3C), (0x8E, 0xE8, 0xE0)),
    # The lava zone's floor. Appended rather than inserted: the seed each rock is drawn from is its
    # position in this table, so a new entry in the middle would redraw the three above it.
    "volcanic_rock": ((0x2B, 0x27, 0x29), (0x3B, 0x36, 0x38), (0x1A, 0x17, 0x18), (0x6E, 0x3B, 0x27)),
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


# The flora, drawn rather than mapped. Blades are too fiddly to count out by hand in a character
# grid, and a map would give every patch the same silhouette: these are grown from a seed, so each
# plant has its own lean while staying the same species.
PLANT_COLOURS = {
    "ribbon_weed": ((0x1C, 0x55, 0x43), (0x2E, 0x87, 0x5D), (0x58, 0xBC, 0x88)),
    "kelp_frond": ((0x19, 0x3E, 0x20), (0x2B, 0x66, 0x30), (0x50, 0x97, 0x41)),
}

GLOW_STALK = ((0x12, 0x36, 0x42), (0x20, 0x58, 0x62))
GLOW_HEAD = ((0x3A, 0xC8, 0xD4), (0xEA, 0xFF, 0xFF))


def blades(colours: tuple, seed: int, count: int, shortest: int, tallest: int, thickness: int) -> list[list[tuple]]:
    """Grows a tuft of leaves from the bottom edge, each leaning on its own phase."""
    dark, mid, light = colours
    shades = (dark, mid, light)
    pixels = [[TRANSPARENT] * 16 for _ in range(16)]
    rng = random.Random(seed)
    for _ in range(count):
        root = rng.randrange(1, 15)
        height = rng.randint(shortest, tallest)
        phase = rng.random() * math.tau
        lean = rng.uniform(0.25, 0.45)
        for step in range(height):
            row = 15 - step
            # The sway grows with height, so a blade is anchored at the floor and loose at the tip.
            sway = int(round(math.sin(step * lean + phase) * (0.4 + step * 0.22)))
            for offset in range(thickness):
                column = root + sway + offset
                if 0 <= column < 16:
                    pixels[row][column] = shades[min(offset, 2)] + (0xFF,)
    return pixels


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
INPUT_SLOTS = [(26 + index * 22, 35) for index in range(3)]
OUTPUT_SLOT = (134, 35)
PLAYER_SLOTS = ([(8 + column * 18, 84 + row * 18) for row in range(3) for column in range(9)]
                + [(8 + column * 18, 142) for column in range(9)])


def gui() -> list[list[tuple]]:
    pixels = [[PANEL for _ in range(GUI_WIDTH)] for _ in range(GUI_HEIGHT)]

    def rectangle(x, y, w, h, colour):
        for row in range(max(0, y), min(GUI_HEIGHT, y + h)):
            for column in range(max(0, x), min(GUI_WIDTH, x + w)):
                pixels[row][column] = colour

    # Outer bevel: light top and left, dark bottom and right, as every vanilla panel has.
    rectangle(0, 0, GUI_WIDTH, 1, PANEL_LIGHT)
    rectangle(0, 0, 1, GUI_HEIGHT, PANEL_LIGHT)
    rectangle(0, GUI_HEIGHT - 1, GUI_WIDTH, 1, PANEL_DARK)
    rectangle(GUI_WIDTH - 1, 0, 1, GUI_HEIGHT, PANEL_DARK)

    for x, y in INPUT_SLOTS + [OUTPUT_SLOT] + PLAYER_SLOTS:
        rectangle(x - 1, y - 1, 18, 18, WELL_DARK)
        rectangle(x, y, 16, 16, WELL)

    # The track the progress bar fills, between the inputs and the output.
    rectangle(94, 34, 34, 10, WELL_DARK)
    rectangle(95, 35, 32, 8, WELL)
    return pixels


def main() -> None:
    textures = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/subnautica/textures"
    items, blocks = textures / "item", textures / "block"
    items.mkdir(parents=True, exist_ok=True)
    blocks.mkdir(parents=True, exist_ok=True)

    written = 0
    for name, rows in TEXTURES.items():
        (items / f"{name}.png").write_bytes(png(rows))
        written += 1
    for name, colours in MATERIALS.items():
        (items / f"{name}.png").write_bytes(png(recoloured_chunk(colours)))
        written += 1
    # Crafted items borrow the colours of what they are made of, so a diver reads the chain.
    for name, shape, source in (("titanium_ingot", INGOT, "titanium"), ("copper_wire", WIRE, "copper_ore")):
        highlight, body, shade, outline = MATERIALS[source]
        palette = {".": TRANSPARENT, "o": outline + (0xFF,), "H": highlight + (0xFF,),
                   "B": body + (0xFF,), "s": shade + (0xFF,)}
        (items / f"{name}.png").write_bytes(png([[palette[key] for key in row] for row in shape]))
        written += 1
    # Tanks and masks share a shape and differ by one colour, so they are painted, not re-drawn.
    for name, band in TANK_BANDS.items():
        painted = dict(PALETTE)
        painted["C"] = band + (0xFF,)
        (items / f"{name}.png").write_bytes(png([[painted[key] for key in row] for row in OXYGEN_TANK]))
        written += 1
    for name, glass in MASK_GLASS.items():
        painted = dict(PALETTE)
        painted["C"] = glass + (0xFF,)
        (items / f"{name}.png").write_bytes(png([[painted[key] for key in row] for row in MASK]))
        written += 1
    for name, (rows, accent) in PAINTED.items():
        painted = dict(PALETTE)
        painted["C"] = accent + (0xFF,)
        (items / f"{name}.png").write_bytes(png([[painted[key] for key in row] for row in rows]))
        written += 1
    for name, rows in BLOCK_MAPS.items():
        (blocks / f"{name}.png").write_bytes(png(rows))
        written += 1
    screens = textures / "gui"
    screens.mkdir(parents=True, exist_ok=True)
    (screens / "fabricator.png").write_bytes(png(gui()))
    written += 1
    for seed, (name, colours) in enumerate(ROCKS.items()):
        (blocks / f"{name}.png").write_bytes(png(rock(colours, seed)))
        written += 1
    (blocks / "ribbon_weed.png").write_bytes(png(blades(PLANT_COLOURS["ribbon_weed"], 11, 7, 6, 14, 2)))
    (blocks / "kelp_frond.png").write_bytes(png(blades(PLANT_COLOURS["kelp_frond"], 23, 4, 11, 16, 3)))
    (blocks / "glow_bulb.png").write_bytes(png(glow_bulb()))
    (blocks / "molten_rock.png").write_bytes(png(molten()))
    written += 4
    print(f"wrote {written} textures under {textures}")


if __name__ == "__main__":
    main()
