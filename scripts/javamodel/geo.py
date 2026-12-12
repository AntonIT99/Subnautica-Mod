"""Write a Model as a Bedrock geometry file, which is what GeckoLib loads.

Minecraft's entity models count Y downwards from a point 24 units above the feet; this format
counts Y upwards from them. So Y is flipped, and a box has to be given by the corner that is
lowest once flipped rather than the one Minecraft names.

Nothing else changes, and that is the part worth explaining, because it is not what the axes
suggest. GeckoLib negates X and the X and Y rotations itself while loading, and the entity
renderer then mirrors X and Y again with scale(-1, -1, 1). The two cancel. Converting those
values here as well - which is what the axes look like they want - negates them twice and leaves
a model whose rotated parts hang in the air beside it, which is exactly how this was found: three
conventions side by side in a running client, and only the one that touches neither held
together. Getting it wrong renders a broken model rather than failing, so a conversion is not
believed until it has been looked at.
"""
import json
import math

ENTITY_ORIGIN = 24.0  # Minecraft's entity models hang from here


def _round(value):
    """Rounded, and never negative zero: it makes two identical models compare as different."""
    return round(value, 4) or 0.0


def _pivot(absolute, scale):
    x, y, z = absolute
    return [_round(x * scale), _round((ENTITY_ORIGIN - y) * scale), _round(z * scale)]


def _rotation(radians):
    x, y, z = radians
    if x == y == z == 0:
        return None
    return [_round(math.degrees(x)), _round(math.degrees(y)), _round(math.degrees(z))]


def _cube(cube, bone_absolute, scale):
    # The corner Minecraft names is the minimum in Y as it counts; flipping Y makes the opposite
    # corner the minimum, so the height has to be added in before converting. X and Z keep theirs.
    x = bone_absolute[0] + cube.origin[0]
    y = bone_absolute[1] + cube.origin[1]
    z = bone_absolute[2] + cube.origin[2]
    out = {
        "origin": [_round(x * scale), _round((ENTITY_ORIGIN - (y + cube.size[1])) * scale),
                   _round(z * scale)],
        "size": [_round(value * scale) for value in cube.size],
        "uv": [cube.uv[0], cube.uv[1]],
    }
    if cube.inflate:
        out["inflate"] = _round(cube.inflate * scale)
    if cube.mirror:
        out["mirror"] = True
    return out


def to_geometry(model, identifier, scale=1.0):
    """The model as a Bedrock geometry document, ready to be written out.

    `scale` is whatever the donor's own renderer applied before drawing the model, which is part
    of the model as the donor intended it and is nowhere in the model class: Minenautica's
    renderer halves its peeper and Ember's arctic peeper is drawn at 1.2. Baking it in here keeps
    the fish the size its donor meant, and scaling about the feet - the origin in this format -
    is what the renderer did too.
    """
    bones = []
    for bone in model.bones:
        absolute = model.absolute_pivot(bone)
        entry = {"name": bone.name, "pivot": _pivot(absolute, scale)}
        if bone.parent:
            entry["parent"] = bone.parent
        rotation = _rotation(bone.rotation)
        if rotation:
            entry["rotation"] = rotation
        if bone.cubes:
            entry["cubes"] = [_cube(cube, absolute, scale) for cube in bone.cubes]
        bones.append(entry)

    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": f"geometry.{identifier}",
                    "texture_width": model.texture_width,
                    "texture_height": model.texture_height,
                    "visible_bounds_width": 3,
                    "visible_bounds_height": 3,
                    "visible_bounds_offset": [0, 1, 0],
                },
                "bones": bones,
            }
        ],
    }


def write(model, identifier, path, scale=1.0):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(to_geometry(model, identifier, scale), indent=2) + "\n", encoding="utf-8")


def bounds(model, scale=1.0):
    """The model's extent in Bedrock coordinates, as a sanity check on the conversion."""
    corners = []
    for bone in model.bones:
        absolute = model.absolute_pivot(bone)
        for cube in bone.cubes:
            box = _cube(cube, absolute, scale)
            corners.append(box["origin"])
            corners.append([box["origin"][i] + box["size"][i] for i in range(3)])
    if not corners:
        return None
    return (
        [round(min(c[i] for c in corners), 2) for i in range(3)],
        [round(max(c[i] for c in corners), 2) for i in range(3)],
    )
