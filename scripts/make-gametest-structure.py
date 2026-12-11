#!/usr/bin/env python3
"""Write the GameTest templates this mod's checks run in.

Minecraft only loads structure templates as gzipped NBT, so the file cannot be reviewed or
hand-edited like the rest of our data. This script is the source it is generated from:

    python scripts/make-gametest-structure.py

It writes two templates under src/main/resources/data/subnautica/structure, each a stone floor
with nothing above it. GameTest clears the space and walls it in itself, so a test that only
inspects server state needs no more than a floor to stand on:

  empty.nbt  3x3x3,   enough for one plant and the state checks
  basin.nbt  9x24x9,  enough to lay a seabed, flood it, and build a lava vent through both

Re-run it only when the template has to change; the output is committed.
"""

from __future__ import annotations

import gzip
import pathlib
import struct

# 1.21.1. Written into the file so Minecraft's data fixers leave the template alone.
DATA_VERSION = 3955

TAG_END = 0
TAG_INT = 3
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10

# A vent needs room under the floor as well as over it: its chamber is buried, so a template
# that is only as deep as the seabed would push the test's assertions outside the structure.
TEMPLATES = {"empty": (3, 3, 3), "basin": (9, 24, 9)}
FLOOR_BLOCK = "minecraft:stone"


def string_payload(value: str) -> bytes:
    encoded = value.encode("utf-8")
    return struct.pack(">H", len(encoded)) + encoded


def named(tag_type: int, name: str, payload: bytes) -> bytes:
    return struct.pack(">B", tag_type) + string_payload(name) + payload


def int_payload(value: int) -> bytes:
    return struct.pack(">i", value)


def int_list_payload(values: tuple[int, ...]) -> bytes:
    return struct.pack(">Bi", TAG_INT, len(values)) + b"".join(int_payload(v) for v in values)


def compound_payload(entries: bytes) -> bytes:
    return entries + struct.pack(">B", TAG_END)


def compound_list_payload(compounds: list[bytes]) -> bytes:
    if not compounds:
        return struct.pack(">Bi", TAG_END, 0)
    body = b"".join(compound_payload(entries) for entries in compounds)
    return struct.pack(">Bi", TAG_COMPOUND, len(compounds)) + body


def block_entry(x: int, y: int, z: int, state: int) -> bytes:
    return named(TAG_LIST, "pos", int_list_payload((x, y, z))) + named(TAG_INT, "state", int_payload(state))


def build(size: tuple[int, int, int]) -> bytes:
    floor = [block_entry(x, 0, z, 0) for x in range(size[0]) for z in range(size[2])]
    palette = [named(TAG_STRING, "Name", string_payload(FLOOR_BLOCK))]

    root = b"".join([
        named(TAG_INT, "DataVersion", int_payload(DATA_VERSION)),
        named(TAG_LIST, "size", int_list_payload(size)),
        named(TAG_LIST, "palette", compound_list_payload(palette)),
        named(TAG_LIST, "blocks", compound_list_payload(floor)),
        named(TAG_LIST, "entities", compound_list_payload([])),
    ])
    return named(TAG_COMPOUND, "", compound_payload(root))


def main() -> None:
    folder = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data/subnautica/structure"
    folder.mkdir(parents=True, exist_ok=True)
    for name, size in TEMPLATES.items():
        target = folder / f"{name}.nbt"
        # mtime 0 keeps the output byte-identical between runs.
        with gzip.GzipFile(filename=str(target), mode="wb", mtime=0) as out:
            out.write(build(size))
        print(f"wrote {target} ({target.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
