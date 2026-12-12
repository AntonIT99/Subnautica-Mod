"""Read an entity model out of a compiled class, for donors that shipped no source.

Fourteen of the donor archives have no source tree, and their models are as unreachable as the
rest were. The numbers survive compilation unchanged - a box's size is a constant pushed onto the
stack - so the same model can be recovered from the bytecode, with two caveats worth stating.

A compiler is free to reorder what it likes and the local variable names are gone, so the bones
come back named after the strings the model gives them and the tree is recovered from which
variable each `addOrReplaceChild` was called on. Where a source file exists it is read instead,
because it is exact and this is inference.
"""
import re

from ._classfile import methods, parse_pool, walk
from .model import Bone, Cube, Model


def _cube_list(events, start, end):
    cubes, uv, mirror = [], (0, 0), False
    for name, arguments in events[start:end]:
        numbers = [a for a in arguments if isinstance(a, (int, float))]
        if name == "texOffs" and len(numbers) >= 2:
            uv = (int(numbers[0]), int(numbers[1]))
        elif name == "mirror":
            mirror = not numbers or bool(numbers[0])
        elif name == "addBox" and len(numbers) >= 6:
            cubes.append(Cube(origin=tuple(float(v) for v in numbers[0:3]),
                              size=tuple(float(v) for v in numbers[3:6]),
                              uv=uv, inflate=float(numbers[6]) if len(numbers) > 6 else 0.0,
                              mirror=mirror))
    return cubes


def read(path):
    data = path.read_bytes() if hasattr(path, "read_bytes") else open(path, "rb").read()
    pool, pos = parse_pool(data)

    best = None
    for method, code in methods(data, pool, pos):
        if code is None:
            continue
        events = walk(code, pool)
        if any(name in ("addBox", "addOrReplaceChild") for name, _ in events):
            if best is None or len(events) > len(best[1]):
                best = (method, events)
    if best is None:
        raise ValueError(f"{getattr(path, 'name', path)} holds no entity model this understands")

    events = best[1]
    bones, open_at, texture = [], 0, (64, 32)
    in_local = {}  # local variable slot -> the bone held there, so a receiver names its parent
    for index, (name, arguments) in enumerate(events):
        if name == "addOrReplaceChild":
            label = next((a for _, args in events[open_at:index + 1] for a in args
                          if isinstance(a, str)), None)
            receiver = next((args[0] for n, args in reversed(events[open_at:index + 1])
                             if n == "@load"), None)
            stored = next((args[0] for n, args in events[index + 1:index + 3] if n == "@store"), None)
            pose = next(((n, args) for n, args in events[open_at:index + 1]
                         if n in ("offset", "offsetAndRotation", "rotation")), (None, []))
            numbers = [a for a in pose[1] if isinstance(a, (int, float))]
            pivot, rotation = (0.0, 0.0, 0.0), (0.0, 0.0, 0.0)
            if pose[0] == "offset" and len(numbers) >= 3:
                pivot = tuple(float(v) for v in numbers[0:3])
            elif pose[0] == "rotation" and len(numbers) >= 3:
                rotation = tuple(float(v) for v in numbers[0:3])
            elif len(numbers) >= 6:
                pivot = tuple(float(v) for v in numbers[0:3])
                rotation = tuple(float(v) for v in numbers[3:6])
            if label:
                bones.append(Bone(name=label, parent=in_local.get(receiver),
                                  pivot=pivot, rotation=rotation,
                                  cubes=_cube_list(events, open_at, index)))
                if stored is not None:
                    in_local[stored] = label
            open_at = index + 1
        elif name == "create":
            numbers = [a for a in arguments if isinstance(a, (int, float))]
            if len(numbers) >= 2:
                texture = (int(numbers[-2]), int(numbers[-1]))

    known = {bone.name for bone in bones}
    for bone in bones:
        if bone.parent not in known:
            bone.parent = None

    name = re.sub(r"\.class$", "", getattr(path, "name", str(path)))
    return Model(name=name, texture_width=texture[0], texture_height=texture[1],
                 bones=bones, source=str(path))
