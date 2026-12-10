#!/usr/bin/env python3
"""Write this mod's own item textures from the pixel maps below.

    python scripts/make-item-textures.py

Each texture is a 16x16 RGBA PNG written to src/main/resources/assets/subnautica/textures/item.
The map is the source: a PNG cannot be reviewed in a diff, and a texture whose only definition is
a binary file is a texture nobody can correct. Donor packs are not used here; these are ours, and
they are meant to be replaced when the art pass for the HUD and item set happens.

Re-run it after editing a map; the output is committed.
"""

from __future__ import annotations

import pathlib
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


def chunk(tag: bytes, payload: bytes) -> bytes:
    return (struct.pack(">I", len(payload)) + tag + payload
            + struct.pack(">I", zlib.crc32(tag + payload) & 0xFFFFFFFF))


def png(rows: list[str]) -> bytes:
    size = len(rows)
    for index, row in enumerate(rows):
        if len(row) != size:
            raise ValueError(f"row {index} is {len(row)} wide, expected {size}")

    raw = bytearray()
    for row in rows:
        raw.append(0)  # filter type 0: no prediction, so the bytes stay readable
        for key in row:
            raw.extend(PALETTE[key])

    header = struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0)  # 8-bit RGBA
    return (b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", header)
            + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
            + chunk(b"IEND", b""))


def main() -> None:
    target = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/subnautica/textures/item"
    target.mkdir(parents=True, exist_ok=True)
    for name, rows in TEXTURES.items():
        path = target / f"{name}.png"
        path.write_bytes(png(rows))
        print(f"wrote {path} ({path.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
