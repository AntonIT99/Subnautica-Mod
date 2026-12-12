"""Write a Model as a Bedrock geometry file, which is what GeckoLib loads.

The two formats disagree about which way is up and which way is left. Minecraft's entity models
count Y downwards from a point 24 units above the feet and X towards the model's left; Bedrock
counts Y upwards from the feet and X the other way. So every coordinate is mirrored in X and
flipped in Y, and a box has to be given by the corner that is lowest in Bedrock's terms rather
than the one Minecraft names. Rotations follow the same two axes: X and Y change sign, Z does not.

Getting this wrong produces a model that renders inside out or upside down rather than one that
fails, which is why `convert-java-model.py` prints the bounds and the result is looked at in a
running client before it is believed.
"""
import json
import math

ENTITY_ORIGIN = 24.0  # Minecraft's entity models hang from here


def _pivot(absolute):
    x, y, z = absolute
    return [round(-x, 4), round(ENTITY_ORIGIN - y, 4), round(z, 4)]


def _rotation(radians):
    x, y, z = radians
    if x == y == z == 0:
        return None
    return [round(-math.degrees(x), 4), round(-math.degrees(y), 4), round(math.degrees(z), 4)]


def _cube(cube, bone_absolute):
    # The box corner Minecraft gives is its minimum in X and Y; after mirroring X and flipping Y
    # the minimum corner is the opposite one, so the size has to be added in before converting.
    x = bone_absolute[0] + cube.origin[0]
    y = bone_absolute[1] + cube.origin[1]
    z = bone_absolute[2] + cube.origin[2]
    out = {
        "origin": [round(-(x + cube.size[0]), 4), round(ENTITY_ORIGIN - (y + cube.size[1]), 4), round(z, 4)],
        "size": [round(value, 4) for value in cube.size],
        "uv": [cube.uv[0], cube.uv[1]],
    }
    if cube.inflate:
        out["inflate"] = round(cube.inflate, 4)
    if cube.mirror:
        out["mirror"] = True
    return out


def to_geometry(model, identifier):
    """The model as a Bedrock geometry document, ready to be written out."""
    bones = []
    for bone in model.bones:
        absolute = model.absolute_pivot(bone)
        entry = {"name": bone.name, "pivot": _pivot(absolute)}
        if bone.parent:
            entry["parent"] = bone.parent
        rotation = _rotation(bone.rotation)
        if rotation:
            entry["rotation"] = rotation
        if bone.cubes:
            entry["cubes"] = [_cube(cube, absolute) for cube in bone.cubes]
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


def write(model, identifier, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(to_geometry(model, identifier), indent=2) + "\n", encoding="utf-8")


def bounds(model):
    """The model's extent in Bedrock coordinates, as a sanity check on the conversion."""
    corners = []
    for bone in model.bones:
        absolute = model.absolute_pivot(bone)
        for cube in bone.cubes:
            box = _cube(cube, absolute)
            corners.append(box["origin"])
            corners.append([box["origin"][i] + box["size"][i] for i in range(3)])
    if not corners:
        return None
    return (
        [round(min(c[i] for c in corners), 2) for i in range(3)],
        [round(max(c[i] for c in corners), 2) for i in range(3)],
    )
