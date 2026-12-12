"""Read a Minecraft entity model out of its Java source.

Two eras are in the donors' trees and both are here. The modern one builds a MeshDefinition from
chained CubeListBuilder calls; the old one assigns ModelRenderer objects to fields. The old
sources are decompiled, so their method names are often MCP's obfuscated ones - func_78790_a and
friends - and the table below is what those mean.

Everything is read with a brace-and-paren scanner rather than one large regular expression,
because the arguments nest and a regular expression that survives that is harder to check than
the scanner.
"""
import re

from .model import Animation, Bone, Cube, Keyframe, Model

# Decompiled 1.12-era sources name these by their MCP symbols.
OLD_NAMES = {
    "func_78790_a": "addBox",  # with an inflate argument
    "func_78789_a": "addBox",  # without one
    "func_78793_a": "setRotationPoint",
    "func_78784_a": "setTextureOffset",
    "func_78792_a": "addChild",
    "field_78090_t": "textureWidth",
    "field_78089_u": "textureHeight",
    "field_78795_f": "rotateAngleX",
    "field_78796_g": "rotateAngleY",
    "field_78808_h": "rotateAngleZ",
}


def _deobfuscate(text):
    for obfuscated, plain in OLD_NAMES.items():
        text = text.replace(obfuscated, plain)
    # 1.15 and 1.16 renumbered addBox with every overload; they all start the same way.
    return re.sub(r"func_2283\d\d_a_", "addBox", text)


def _number(token):
    """A numeric argument, including the one hidden inside `new CubeDeformation(0.2F)`.

    That wrapper is addBox's last argument and it carries the inflate value. Reading it as a bare
    token drops it silently, which is how it was missed until the bytecode reader - which sees
    the constant on the stack with no wrapper around it - disagreed with this one.
    """
    token = token.strip()
    match = re.fullmatch(r"new\s+CubeDeformation\s*\(\s*([-\d.eE]+[FfDd]?)\s*\)", token)
    if match:
        token = match.group(1)
    token = token.rstrip("FfDdLl")
    try:
        return float(token)
    except ValueError:
        return None


def _split_arguments(text, start):
    """The arguments of a call whose opening parenthesis is at `start`, and where it ends."""
    depth, pieces, current, index = 0, [], "", start
    while index < len(text):
        char = text[index]
        if char in "([{":
            depth += 1
            if depth == 1:
                index += 1
                continue
        elif char in ")]}":
            depth -= 1
            if depth == 0:
                pieces.append(current)
                return [piece.strip() for piece in pieces], index + 1
        elif char == "," and depth == 1:
            pieces.append(current)
            current = ""
            index += 1
            continue
        elif char == '"':
            end = text.index('"', index + 1)
            current += text[index:end + 1]
            index = end + 1
            continue
        current += char
        index += 1
    raise ValueError("unbalanced call")


def _numbers(arguments):
    values = [_number(argument) for argument in arguments]
    return [value for value in values if value is not None]


def _read_cube_list(expression):
    """The boxes in one CubeListBuilder chain, in the order they are added."""
    cubes, uv, mirror, index = [], (0, 0), False, 0
    while index < len(expression):
        match = re.compile(r"\.(texOffs|addBox|mirror)\s*\(").search(expression, index)
        if not match:
            break
        arguments, end = _split_arguments(expression, match.end() - 1)
        call = match.group(1)
        if call == "texOffs":
            numbers = _numbers(arguments)
            uv = (int(numbers[0]), int(numbers[1]))
        elif call == "mirror":
            numbers = _numbers(arguments)
            # `.mirror()` turns it on; `.mirror(false)` turns it off again.
            mirror = True if not arguments or arguments == [""] else bool(numbers and numbers[0])
        else:
            numbers = _numbers(arguments)
            if len(numbers) >= 6:
                inflate = numbers[6] if len(numbers) > 6 else 0.0
                cubes.append(Cube(origin=tuple(numbers[0:3]), size=tuple(numbers[3:6]), uv=uv,
                                  inflate=inflate, mirror=mirror))
        index = end
    return cubes


def _read_modern(text, name, source):
    """MeshDefinition / PartDefinition sources, 1.17 and later."""
    root = None
    match = re.search(r"(\w+)\s*=\s*\w+\.getRoot\s*\(", text)
    if match:
        root = match.group(1)

    bones, index = [], 0
    pattern = re.compile(r"(?:(\w+)\s*=\s*)?(\w+)\s*\.addOrReplaceChild\s*\(")
    while True:
        match = pattern.search(text, index)
        if not match:
            break
        arguments, end = _split_arguments(text, match.end() - 1)
        index = end
        if len(arguments) < 3:
            continue
        bone_name = arguments[0].strip().strip('"')
        parent = match.group(2)
        pivot, rotation = (0.0, 0.0, 0.0), (0.0, 0.0, 0.0)
        pose = re.search(r"PartPose\.(offsetAndRotation|offset|rotation)\s*\(", arguments[2])
        if pose:
            values = _numbers(_split_arguments(arguments[2], pose.end() - 1)[0])
            if pose.group(1) == "offset" and len(values) >= 3:
                pivot = tuple(values[0:3])
            elif pose.group(1) == "rotation" and len(values) >= 3:
                rotation = tuple(values[0:3])
            elif len(values) >= 6:
                pivot, rotation = tuple(values[0:3]), tuple(values[3:6])
        bones.append(Bone(name=bone_name, parent=None if parent == root else parent,
                          pivot=pivot, rotation=rotation, cubes=_read_cube_list(arguments[1])))

    # The parents are variable names; the bones are known by their string names. MCreator names
    # the variable after the bone, which is what makes the tree recoverable at all.
    known = {bone.name for bone in bones}
    for bone in bones:
        if bone.parent and bone.parent not in known:
            bone.parent = None

    width, height = 64, 32
    size = re.search(r"LayerDefinition\.create\s*\(", text)
    if size:
        values = _numbers(_split_arguments(text, size.end() - 1)[0])
        if len(values) >= 2:
            width, height = int(values[-2]), int(values[-1])
    return Model(name=name, texture_width=width, texture_height=height, bones=bones, source=source)


def _read_old(text, name, source):
    """ModelRenderer sources: 1.12 and earlier, and MCreator's 1.14 to 1.16 output.

    Read a statement at a time. These eras chain their calls - `part.setTextureOffset(10, 20)
    .addBox(...)` - so the receiver is whatever the statement opens with, not whatever precedes
    each call.
    """
    bones, order, cursor = {}, [], {}

    def bone_for(variable):
        if variable not in bones:
            bones[variable] = Bone(name=variable)
            order.append(variable)
            cursor[variable] = (0, 0)
        return bones[variable]

    call_pattern = re.compile(r"\.\s*(setRotationPoint|setTextureOffset|addBox|addChild)\s*\(")
    for statement in text.split(";"):
        opening = re.search(r"(?:this\.)?([A-Za-z_]\w*)\s*(?:=|\.)", statement)
        if not opening:
            continue
        variable = opening.group(1)

        if re.search(r"=\s*new\s+ModelRenderer\s*\(", statement):
            arguments, _ = _split_arguments(statement, statement.index("ModelRenderer") + len("ModelRenderer"))
            bone = bone_for(variable)
            numbers = _numbers(arguments)
            if len(numbers) >= 2:
                cursor[variable] = (int(numbers[0]), int(numbers[1]))
            continue

        if variable not in bones:
            continue
        bone = bones[variable]
        index = 0
        while True:
            match = call_pattern.search(statement, index)
            if not match:
                break
            arguments, index = _split_arguments(statement, match.end() - 1)
            call, numbers = match.group(1), _numbers(arguments)
            if call == "setRotationPoint" and len(numbers) >= 3:
                bone.pivot = tuple(numbers[0:3])
            elif call == "setTextureOffset" and len(numbers) >= 2:
                cursor[variable] = (int(numbers[0]), int(numbers[1]))
            elif call == "addChild":
                child = re.sub(r"^this\.", "", arguments[0].strip())
                if child in bones:
                    bones[child].parent = variable
            elif call == "addBox" and len(numbers) >= 6:
                bone.cubes.append(Cube(origin=tuple(numbers[0:3]), size=tuple(numbers[3:6]),
                                       uv=cursor[variable],
                                       inflate=numbers[6] if len(numbers) > 6 else 0.0,
                                       mirror="true" in [a.strip() for a in arguments]))

    for axis, index in (("rotateAngleX", 0), ("rotateAngleY", 1), ("rotateAngleZ", 2)):
        for match in re.finditer(rf"(?:this\.)?(\w+)\s*\.\s*{axis}\s*=\s*([-\d.FfEe]+)", text):
            if match.group(1) in bones:
                value = _number(match.group(2))
                if value is not None:
                    rotation = list(bones[match.group(1)].rotation)
                    rotation[index] = value
                    bones[match.group(1)].rotation = tuple(rotation)

    # A helper named setRotation(part, x, y, z) is near universal in the older models, and it is
    # spelled three ways. The singular `setRotationAngle` is MCreator's, and missing it costs the
    # whole model its rotations without any sign that something was dropped: every Below Zero
    # entity uses it, and its bleeder came out as five detached boxes.
    for match in re.finditer(r"(?:this\.)?setRotation(?:Angles?)?\s*\(", text):
        arguments, _ = _split_arguments(text, match.end() - 1)
        if len(arguments) == 4:
            variable = re.sub(r"^this\.", "", arguments[0].strip())
            numbers = _numbers(arguments[1:])
            if variable in bones and len(numbers) == 3:
                bones[variable].rotation = tuple(numbers)

    width = height = None
    for field_name, target in (("textureWidth", "w"), ("textureHeight", "h")):
        match = re.search(rf"{field_name}\s*=\s*(\d+)", text)
        if match:
            if target == "w":
                width = int(match.group(1))
            else:
                height = int(match.group(1))
    return Model(name=name, texture_width=width or 64, texture_height=height or 32,
                 bones=[bones[variable] for variable in order], source=source)


def read(path):
    """Read a model from a Java source file, whichever era wrote it."""
    text = _deobfuscate(path.read_text(encoding="utf-8", errors="replace"))
    text = re.sub(r"//[^\n]*", " ", text)
    text = re.sub(r"/\*.*?\*/", " ", text, flags=re.S)
    name = path.stem
    if "addOrReplaceChild" in text:
        return _read_modern(text, name, str(path))
    if "ModelRenderer" in text:
        return _read_old(text, name, str(path))
    raise ValueError(f"{path.name} holds no entity model this understands")


# How Minecraft spells its interpolations, and how this format does.
INTERPOLATIONS = {"LINEAR": "linear", "CATMULLROM": "catmullrom"}

TARGETS = {"ROTATION": "rotation", "POSITION": "position", "SCALE": "scale"}


def read_animations(path):
    """Every keyframe animation defined in a Java source file.

    Only the keyframe kind. A model that animates procedurally - trigonometry inside
    `setRotationAngles`, which is how the older donors do it - has no keyframes to read, and
    sampling that into keyframes would be a different job with a different name. Those come back
    as an empty list rather than as something invented.
    """
    text = path.read_text(encoding="utf-8", errors="replace")
    text = re.sub(r"//[^\n]*", " ", text)
    text = re.sub(r"/\*.*?\*/", " ", text, flags=re.S)

    animations = []
    for match in re.finditer(r"AnimationDefinition\s+(\w+)\s*=\s*(?:AnimationDefinition\.)?Builder\s*\.withLength\s*\(", text):
        name = match.group(1)
        arguments, cursor = _split_arguments(text, match.end() - 1)
        length = _number(arguments[0]) if arguments else 0.0

        # The builder chain runs to the semicolon that ends the field.
        end = text.index(";", cursor)
        chain = text[cursor:end]
        animation = Animation(name=name, length=length or 0.0,
                              loop=".looping()" in chain.replace(" ", ""), source=str(path))

        index = 0
        while True:
            call = re.compile(r"\.addAnimation\s*\(").search(chain, index)
            if not call:
                break
            parts, index = _split_arguments(chain, call.end() - 1)
            if len(parts) < 2:
                continue
            bone = parts[0].strip().strip('"')
            target = re.search(r"Targets\.(\w+)", parts[1])
            if not target:
                continue
            frames = []
            for frame in re.finditer(
                    r"new\s+Keyframe\s*\(\s*([-\d.eEFf]+)\s*,\s*KeyframeAnimations\.\w+\s*\(([^)]*)\)\s*,\s*(?:AnimationChannel\.)?Interpolations\.(\w+)",
                    parts[1]):
                values = [_number(v) for v in frame.group(2).split(",")]
                if len(values) != 3 or any(v is None for v in values):
                    continue
                frames.append(Keyframe(time=_number(frame.group(1)) or 0.0, vector=tuple(values),
                                       interpolation=INTERPOLATIONS.get(frame.group(3), "linear")))
            if frames:
                animation.add(bone, TARGETS.get(target.group(1), target.group(1).lower()), frames)
        if animation.channels:
            animations.append(animation)
    return animations
