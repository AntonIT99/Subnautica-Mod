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

    Keep the donor's cube dimensions for box UVs. GeckoLib uses those dimensions to derive the
    face rectangles on the texture, so apply the donor's render scale in the entity renderer.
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


def rotated_extent(document):
    """How much space the written geometry really takes up, in Bedrock units.

    `bounds` measures the conversion, so it adds up cube corners where they are stated and
    ignores that a bone may turn them somewhere else. For choosing a render scale that is not
    good enough: mcnautica's mesmer states four wings along one axis and fans them out with bone
    rotations of -45, -135, -225 and -315 degrees, which reads as two units tall and twenty-two
    across, not seventeen by two. A scale taken from the flat figure made it a third of the size
    of the other donors' in the water.

    Returns (width, height, depth) with every bone's rotation, and its parents', applied.
    """
    geometry = document["minecraft:geometry"][0]
    bones = {bone["name"]: bone for bone in geometry["bones"]}
    points = []
    for bone in geometry["bones"]:
        chain = []
        node = bone
        while node is not None:
            chain.append(node)
            node = bones.get(node.get("parent"))
        for cube in bone.get("cubes", []):
            origin, size = cube["origin"], cube["size"]
            corners = [(origin[0] + dx * size[0], origin[1] + dy * size[1], origin[2] + dz * size[2])
                       for dx in (0, 1) for dy in (0, 1) for dz in (0, 1)]
            for corner in corners:
                point = corner
                for link in chain:
                    turn = link.get("rotation")
                    if turn:
                        pivot = link.get("pivot", [0.0, 0.0, 0.0])
                        moved = _turn([point[i] - pivot[i] for i in range(3)], turn)
                        point = tuple(moved[i] + pivot[i] for i in range(3))
                points.append(point)
    if not points:
        return None
    return tuple(round(max(p[i] for p in points) - min(p[i] for p in points), 2) for i in range(3))


def _turn(point, degrees):
    """One bone's rotation, in the order Bedrock applies it: Z, then Y, then X."""
    x, y, z = point
    rx, ry, rz = (math.radians(d) for d in degrees)
    cos, sin = math.cos(rz), math.sin(rz)
    x, y = x * cos - y * sin, x * sin + y * cos
    cos, sin = math.cos(ry), math.sin(ry)
    x, z = x * cos + z * sin, -x * sin + z * cos
    cos, sin = math.cos(rx), math.sin(rx)
    y, z = y * cos - z * sin, y * sin + z * cos
    return [x, y, z]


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
