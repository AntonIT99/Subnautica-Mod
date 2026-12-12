"""Turn a donor's Java entity model into geometry we can ship.

Most donor mods keep their models in code rather than in files: a Java class per creature, built
from boxes. Those models cannot be imported the way a `.geo.json` can, which left the better part
of the donor material unreachable - Subnautica Ember alone has 143 creatures and not one model
file. This package reads the code and writes the geometry.

    from javamodel import read_model, write_geometry
    model = read_model(Path("ModelPeeper.java"))
    write_geometry(model, "peeper_ember", Path("peeper_ember.geo.json"))

`read_model` takes a `.java` source, which is exact, and falls back to a compiled `.class` when
no source is in the tree. Both produce the same `Model`, so anything written against it works for
either. See `scripts/convert-java-model.py` for the command line over this.
"""
from pathlib import Path

from .animations import to_document, write as write_animations
from .geo import bounds, rotated_extent, to_geometry, write as write_geometry
from .model import Animation, Bone, Cube, Keyframe, Model
from . import source

__all__ = ["read_model", "read_animations", "write_geometry", "write_animations",
           "to_geometry", "to_document", "bounds", "rotated_extent", "Model", "Bone", "Cube", "Animation", "Keyframe"]


def read_animations(path):
    """Read every keyframe animation from a Java source file; procedural ones yield nothing."""
    return source.read_animations(Path(path))


def read_model(path):
    """Read an entity model from a Java source file or a compiled class."""
    path = Path(path)
    if path.suffix == ".java":
        return source.read(path)
    if path.suffix == ".class":
        from . import bytecode
        return bytecode.read(path)
    raise ValueError(f"{path.name}: expected a .java or .class file")
