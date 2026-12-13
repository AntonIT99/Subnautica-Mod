#!/usr/bin/env python3
"""Cut a creature drawn as one flat picture into pieces that can move.

    python scripts/cut-sprite-model.py

The 4546B resource pack draws its small fish as a single quad: a side view of the animal on a
card, which its map hangs on a disguised skeleton's head. Everything that looks like motion in
that map is the skeleton turning. Imported as it stands, the card would be a one-bone model, and
a model with one bone cannot swim.

The picture itself is good, though, and its parts sit apart from each other: the fins stand clear
of the body above and below, and the tail joins it at a narrow waist. So the card is cut along
those lines into one quad per part, each its own bone, and the parts are hinged where they meet.
The animation is ours, since the donor never had one, and lives beside the geometry under
`animations/entity`.

What the map's host did is kept as well. A sprite that names the slot it was worn in gets one
more bone around the whole fish, named for that part of the host - `host_head` for a helmet - and
`HostRig` turns it the way the host's body part turned. That bone pivots on the centre of the
fish rather than on the host's neck: on the map the neck sat a block above the picture, so every
nod swung the fish along an arc, which was an accident of the disguise and not a motion worth
keeping.

The texture is imported unchanged by `import-donor-model.py`; this reads it from the mod's assets
and writes only the geometry. Every cut is a row in SPRITES, so the geometry can be redone and
its provenance is a line of code. A cut that misses an opaque pixel, or takes one twice, fails
here instead of leaving a hole or a doubled patch in the drawn fish.
"""

from __future__ import annotations

import json
import pathlib
from dataclasses import dataclass, field

from PIL import Image

ASSETS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/subnautica"

# Below this a pixel is anti-aliasing haze rather than part of the animal, and leaving it out of
# every piece costs nothing visible.
OPAQUE = 16

# The bone each equipment slot becomes, by the slot's name in the map's MythicMobs files. The names
# must match `HostRig` in the client, and are prefixed so that no donor's own `head` bone is ever
# mistaken for one and turned.
HOST_BONES = {"helmet": "host_head"}


@dataclass(frozen=True)
class Piece:
    """One part of the picture, as a rectangle of texture pixels, hinged at `hinge`.

    `left, top, right, bottom` are pixel edges, right and bottom exclusive. `hinge` is the
    texture pixel the part turns about. It is the point it shares with its parent, so a tail
    swings from the waist and a fin from where it meets the body.
    """

    name: str
    left: int
    top: int
    right: int
    bottom: int
    hinge: tuple[float, float]
    parent: str | None = None


@dataclass(frozen=True)
class Sprite:
    """A creature drawn as one side-on picture, and where to cut it.

    The picture faces left, as the 4546B pack draws all of them, and is laid out along the model's
    length with the head toward -Z, which is the way GeckoLib models face. `pixels_per_unit` sets
    the size: 8 lays a 128-pixel picture out over 16 model units, one block, which is the size the
    pack's own item model gives it before the map scales it on the skeleton.

    `worn` is the equipment slot the map put it in, as a key of HOST_BONES, read off the
    creature's `Equipment:` line in `MythicMobs/Mobs` - `peeper:4` is the helmet.
    """

    target: str
    donor: str
    licence: str
    pieces: list[Piece] = field(default_factory=list)
    pixels_per_unit: float = 8.0
    worn: str | None = None
    note: str = ""


SPRITES = [
    # Cut where the alpha map shows the parts meeting: the dorsal fin's base at row 36, the
    # ventral fin's at row 88, and the waist where the tail's top and bottom notches line up, at
    # column 84.
    Sprite(target="peeper_4546b", donor="4546B Resource Pack (All Files.zip)", licence="unrecorded",
           pieces=[
               Piece("body", 0, 36, 84, 88, hinge=(42, 62)),
               Piece("tail", 84, 36, 128, 88, hinge=(84, 64), parent="body"),
               Piece("fin_top", 20, 6, 58, 36, hinge=(38, 36), parent="body"),
               Piece("fin_bottom", 20, 88, 58, 118, hinge=(38, 88), parent="body"),
           ],
           worn="helmet",
           note="the art is the pack's emissive layer; its plain texture is a 1x1 transparent stub"),
]


def opaque_pixels(image: Image.Image) -> set[tuple[int, int]]:
    alpha = image.getchannel("A")
    width, height = image.size
    data = alpha.load()
    return {(x, y) for y in range(height) for x in range(width) if data[x, y] > OPAQUE}


def check_cut(sprite: Sprite, image: Image.Image) -> dict[str, int]:
    """Count each piece's opaque pixels, failing if any pixel is missed or taken twice."""
    owners: dict[tuple[int, int], str] = {}
    counts = {piece.name: 0 for piece in sprite.pieces}
    for pixel in opaque_pixels(image):
        x, y = pixel
        for piece in sprite.pieces:
            if piece.left <= x < piece.right and piece.top <= y < piece.bottom:
                if pixel in owners:
                    raise SystemExit(f"{sprite.target}: pixel {pixel} is in both {owners[pixel]} and {piece.name}")
                owners[pixel] = piece.name
                counts[piece.name] += 1
        if pixel not in owners:
            raise SystemExit(f"{sprite.target}: opaque pixel {pixel} is in no piece")
    return counts


def geometry(sprite: Sprite, width: int, height: int) -> dict:
    """Lay the pieces out as zero-thickness cubes in the model's YZ plane.

    Only one face is declared. GeckoLib draws entities without backface culling, so the one face
    shows from both sides, mirrored, which for a side view is what the other flank looks like. A
    second face would sit in the same plane and flicker against the first.
    """
    scale = sprite.pixels_per_unit
    # The lowest opaque row sits on the model's floor, so the fish is not drawn hovering above
    # its own hitbox.
    opaque = opaque_pixels(Image.open(ASSETS / f"textures/entity/{sprite.target}.png").convert("RGBA"))
    floor = max(y for _, y in opaque) + 1

    def z(u: float) -> float:
        return round(u / scale - width / scale / 2, 4)

    def y(v: float) -> float:
        return round((floor - v) / scale, 4)

    bones = []
    host = HOST_BONES[sprite.worn] if sprite.worn else None
    if host:
        # The middle of the drawn animal, not of the canvas, so the fish turns in place.
        middle_u = (min(u for u, _ in opaque) + max(u for u, _ in opaque) + 1) / 2
        middle_v = (min(v for _, v in opaque) + max(v for _, v in opaque) + 1) / 2
        bones.append({"name": host, "pivot": [0, y(middle_v), z(middle_u)]})
    for piece in sprite.pieces:
        bone = {
            "name": piece.name,
            "pivot": [0, y(piece.hinge[1]), z(piece.hinge[0])],
            "cubes": [{
                "origin": [0, y(piece.bottom), z(piece.left)],
                "size": [0, round((piece.bottom - piece.top) / scale, 4), round((piece.right - piece.left) / scale, 4)],
                "uv": {"west": {"uv": [piece.left, piece.top], "uv_size": [piece.right - piece.left, piece.bottom - piece.top]}},
            }],
        }
        if piece.parent or host:
            bone["parent"] = piece.parent or host
        bones.append(bone)

    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.{sprite.target}",
                "texture_width": width,
                "texture_height": height,
                "visible_bounds_width": 2,
                "visible_bounds_height": 1.5,
                "visible_bounds_offset": [0, 0.5, 0],
            },
            "bones": bones,
        }],
    }


def cut(sprite: Sprite) -> None:
    texture = ASSETS / f"textures/entity/{sprite.target}.png"
    if not texture.exists():
        raise SystemExit(f"{texture} is missing - run import-donor-model.py first")
    image = Image.open(texture).convert("RGBA")
    counts = check_cut(sprite, image)
    width, height = image.size
    out = ASSETS / f"geo/entity/{sprite.target}.geo.json"
    out.write_text(json.dumps(geometry(sprite, width, height), indent=2) + "\n", encoding="utf-8")
    print(f"{sprite.target}  <- {sprite.donor}  [{sprite.licence}]")
    print(f"    {len(sprite.pieces)} bones: " + ", ".join(f"{name} ({count} px)" for name, count in counts.items()))
    if sprite.worn:
        print(f"    worn in the {sprite.worn} slot, so all of it hangs from {HOST_BONES[sprite.worn]}")
    if sprite.note:
        print(f"    {sprite.note}")


def main() -> None:
    for sprite in SPRITES:
        cut(sprite)


if __name__ == "__main__":
    main()
