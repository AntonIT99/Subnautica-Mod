"""The shape every reader produces and every writer consumes.

Minecraft has described entity models in several ways over the years and the donors use most of
them, but they all say the same thing: a tree of bones, each with a pivot, a rotation and some
boxes. Readers translate their era into this; writers translate this into a format we can ship.
Nothing here knows about Java, bytecode or Bedrock.
"""
from dataclasses import dataclass, field


@dataclass
class Cube:
    """One box, in the coordinates its own bone uses."""

    origin: tuple  # (x, y, z) of the box corner, relative to the bone's pivot
    size: tuple  # (width, height, depth)
    uv: tuple  # (u, v) top-left of the box's patch in the texture
    inflate: float = 0.0
    mirror: bool = False


@dataclass
class Bone:
    name: str
    parent: str | None = None
    pivot: tuple = (0.0, 0.0, 0.0)  # relative to the parent's pivot
    rotation: tuple = (0.0, 0.0, 0.0)  # radians, as Minecraft states them
    cubes: list = field(default_factory=list)


@dataclass
class Model:
    """A whole model, with the texture it was drawn against."""

    name: str
    texture_width: int
    texture_height: int
    bones: list = field(default_factory=list)
    source: str = ""  # where it was read from, for the record

    def by_name(self, name):
        for bone in self.bones:
            if bone.name == name:
                return bone
        return None

    def absolute_pivot(self, bone):
        """A bone's pivot in model space, which is what Bedrock asks for."""
        x, y, z = bone.pivot
        parent = self.by_name(bone.parent) if bone.parent else None
        seen = {bone.name}
        while parent is not None and parent.name not in seen:
            seen.add(parent.name)
            x += parent.pivot[0]
            y += parent.pivot[1]
            z += parent.pivot[2]
            parent = self.by_name(parent.parent) if parent.parent else None
        return x, y, z

    def cube_count(self):
        return sum(len(bone.cubes) for bone in self.bones)


@dataclass
class Keyframe:
    """One pose at one moment, in the units the donor wrote it in."""

    time: float  # seconds
    vector: tuple
    interpolation: str = "linear"


@dataclass
class Animation:
    """One named, timed movement of a model's bones.

    `channels` is keyed by bone name, then by what is being moved - rotation, position or scale -
    because that is how both Minecraft and the format we write state it.
    """

    name: str
    length: float
    loop: bool = False
    channels: dict = field(default_factory=dict)
    source: str = ""

    def add(self, bone, target, keyframes):
        self.channels.setdefault(bone, {})[target] = keyframes

    def keyframe_count(self):
        return sum(len(frames) for bone in self.channels.values() for frames in bone.values())
