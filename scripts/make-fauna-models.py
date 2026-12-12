#!/usr/bin/env python3
"""Write this mod's creature geometry and entity textures from the box declarations below.

    python scripts/make-fauna-models.py

A creature is declared once, as boxes with sizes and colours. The script derives both the GeckoLib
geometry and the texture from that one declaration, which is the point: box UV coordinates that
are written twice drift apart, and a model whose texture no longer lines up is a bug nobody can
see in a diff. Here they cannot disagree, because the same numbers produce both.

The donor packs are not used for this. `mcnautica` ships an MIT-licensed peeper geometry, but all
eighteen of its cubes sit in a single bone, so nothing on it can move - no tail, no fins. A fish
that cannot swim is not worth the attribution, so these are ours and properly jointed.

Re-run after editing a declaration; the output is committed.
"""

from __future__ import annotations

import json
import pathlib
import struct
import zlib
from dataclasses import dataclass, field

ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/subnautica"

PALETTE = {
    ".": (0, 0, 0, 0),
    "o": (0x6B, 0x33, 0x12, 0xFF),  # outline and eye ring
    "W": (0xF2, 0xE4, 0xC2, 0xFF),  # the white of the eye
    "P": (0x1A, 0x12, 0x0C, 0xFF),  # pupil
    "b": (0xE8, 0x8A, 0x2E, 0xFF),  # body, the peeper's orange
    "d": (0xC2, 0x66, 0x1C, 0xFF),  # the shaded upper surface
    "l": (0xF7, 0xD9, 0x8A, 0xFF),  # the pale belly
    "f": (0xF0, 0xA5, 0x4E, 0xFF),  # fins and tail, lighter than the body
}

# The eye is what a peeper is. Stamped on both flanks, centred along the flank rather than set
# forward: the fore-and-aft orientation of a box-UV side face is easy to get backwards, and a
# centred eye cannot be on the wrong end. Move it once a running client has shown which way is
# which.
EYE = [
    ".ooo.",
    "oWWWo",
    "oWPWo",
    "oWWWo",
    ".ooo.",
]


@dataclass
class Box:
    """One cube, in Blockbench coordinates: origin is the corner, size runs +x, +y, +z."""

    bone: str
    pivot: tuple[int, int, int]
    origin: tuple[int, int, int]
    size: tuple[int, int, int]
    uv: tuple[int, int]
    base: str
    belly: str
    parent: str | None = None
    eye: bool = False

    def faces(self) -> dict[str, tuple[int, int, int, int]]:
        """The six rectangles of a box unwrap, as (x, y, width, height) in texture pixels."""
        u, v = self.uv
        w, h, d = self.size
        return {
            "up": (u + d, v, w, d),
            "down": (u + d + w, v, w, d),
            "east": (u, v + d, d, h),
            "north": (u + d, v + d, w, h),
            "west": (u + d + w, v + d, d, h),
            "south": (u + d + w + d, v + d, w, h),
        }


@dataclass
class Creature:
    name: str
    texture: tuple[int, int]
    boxes: list[Box] = field(default_factory=list)


# A peeper: a fat little body, a forked tail that can wag, and two wing fins that can beat. The
# entity is 0.6 by 0.4 blocks, so the body is eight units long and five tall, and the parts hang
# off it at the pivots the animation turns.
PEEPER = Creature(
    name="peeper",
    texture=(32, 32),
    boxes=[
        Box(bone="body", pivot=(0, 0, 0), origin=(-2, -2, -4), size=(4, 5, 8), uv=(0, 0),
            base="b", belly="l", eye=True),
        Box(bone="tail", parent="body", pivot=(0, 0, 4), origin=(-1, -2, 4), size=(2, 4, 4),
            uv=(0, 14), base="f", belly="f"),
        Box(bone="fin_right", parent="body", pivot=(2, -1, -1), origin=(2, -1, -2), size=(3, 1, 3),
            uv=(12, 14), base="f", belly="f"),
        Box(bone="fin_left", parent="body", pivot=(-2, -1, -1), origin=(-5, -1, -2), size=(3, 1, 3),
            uv=(12, 19), base="f", belly="f"),
    ],
)

CREATURES = [PEEPER]


def chunk(tag: bytes, payload: bytes) -> bytes:
    return (struct.pack(">I", len(payload)) + tag + payload
            + struct.pack(">I", zlib.crc32(tag + payload) & 0xFFFFFFFF))


def png(pixels: list[list[tuple]]) -> bytes:
    height = len(pixels)
    width = len(pixels[0])
    raw = bytearray()
    for row in pixels:
        raw.append(0)  # filter type 0, so the bytes stay readable
        for colour in row:
            raw.extend(colour)
    header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)  # 8-bit RGBA
    return (b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", header)
            + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
            + chunk(b"IEND", b""))


def geometry(creature: Creature) -> dict:
    """The GeckoLib geometry. One bone per box, parented so the animation has joints to turn."""
    bones = []
    for box in creature.boxes:
        bone: dict = {"name": box.bone, "pivot": list(box.pivot)}
        if box.parent:
            bone["parent"] = box.parent
        bone["cubes"] = [{"origin": list(box.origin), "size": list(box.size), "uv": list(box.uv)}]
        bones.append(bone)
    width, height = creature.texture
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.{creature.name}",
                "texture_width": width,
                "texture_height": height,
                "visible_bounds_width": 2,
                "visible_bounds_height": 1.5,
                "visible_bounds_offset": [0, 0.25, 0],
            },
            "bones": bones,
        }],
    }


def texture(creature: Creature) -> list[list[tuple]]:
    width, height = creature.texture
    pixels = [[PALETTE["."] for _ in range(width)] for _ in range(height)]

    def fill(rectangle: tuple[int, int, int, int], key: str) -> None:
        x0, y0, w, h = rectangle
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                pixels[y][x] = PALETTE[key]

    for box in creature.boxes:
        faces = box.faces()
        for name, rectangle in faces.items():
            if name == "down":
                fill(rectangle, box.belly)
            elif name == "up":
                fill(rectangle, "d")
            else:
                fill(rectangle, box.base)
        if box.eye:
            for name in ("east", "west"):
                x0, y0, w, h = faces[name]
                left = x0 + (w - len(EYE[0])) // 2
                top = y0 + (h - len(EYE)) // 2
                for row, line in enumerate(EYE):
                    for column, key in enumerate(line):
                        if key != ".":
                            pixels[top + row][left + column] = PALETTE[key]
    return pixels


def main() -> None:
    geo = ROOT / "geo/entity"
    textures = ROOT / "textures/entity"
    geo.mkdir(parents=True, exist_ok=True)
    textures.mkdir(parents=True, exist_ok=True)
    for creature in CREATURES:
        (geo / f"{creature.name}.geo.json").write_text(
            json.dumps(geometry(creature), indent=2) + "\n", encoding="utf-8")
        (textures / f"{creature.name}.png").write_bytes(png(texture(creature)))
        print(f"wrote {creature.name}: geometry and a {creature.texture[0]}x{creature.texture[1]} texture")


if __name__ == "__main__":
    main()
