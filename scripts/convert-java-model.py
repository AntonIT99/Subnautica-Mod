"""Convert donor entity models from Java into geometry this mod can load.

Most donors keep their models in code: a class per creature, built out of boxes. That put the
larger part of the donor material out of reach, because a model in code cannot be imported the
way a file can. This reads the code - the source where the donor's tree has it, the compiled
class otherwise - and writes a `.geo.json` beside our own.

Every conversion is a row in CONVERSIONS, so this file and the assets cannot drift apart. Run it
with no arguments to redo them all:

    python scripts/convert-java-model.py
    python scripts/convert-java-model.py peeper_ember        # just one
    python scripts/convert-java-model.py --list              # what it would do

The geometry is checked by looking at it in a running client, not by trusting this script: the
two formats disagree about which way is up, so a mistake in the conversion renders a fish that is
inside out rather than one that fails.
"""
import sys
from dataclasses import dataclass
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from javamodel import bounds, read_model, write_geometry  # noqa: E402

SOURCES = Path(__file__).resolve().parents[2] / "Resources" / "Mods Source Code"
ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/subnautica"


@dataclass
class Conversion:
    """One model taken from one donor, under the licence named here."""

    target: str
    donor: str
    licence: str
    model: str
    scale: float = 1.0  # what the donor's own renderer applied before drawing it
    note: str = ""


CONVERSIONS = [
    Conversion("peeper_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelPeeper.java"),
    # Its renderer overrides scale() with 1.2, so the fish is meant to be bigger than the model.
    Conversion("peeper_ember_arctic", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelArcticPeeper.java", scale=1.2),
    Conversion("peeper_afterzero", "subanuticaafterzero", "Not specified",
               "subnautica-after-zero-26.1.2/src/net/mcreator/subanuticaafterzero/client/model/Modelarctic_peeper.java"),
    # Its arctic peeper is the same model to the cube, so the arctic texture wears this one.
    Conversion("peeper_belowzero", "Below Zero", "unrecorded",
               "below-zero-1.15.2/src/net/mcreator/subnautica/entity/PeeperEntity.java",
               note="shared with the arctic texture"),
    # The 1.7.10 build has the same fish with its pivots moved, so it is not taken twice.
    # Its renderer halves the model in preRenderCallback; without that it stands twice as tall
    # as it should and reads as floating.
    Conversion("peeper_minenautica", "Minenautica", "unrecorded",
               "minenautica-1.13.2/src/viperfish2000/minenautica/client/model/ModelPeeper.java", scale=0.5),
]

STUB_ANIMATION = {
    "format_version": "1.8.0",
    "animations": {},
}


def stub_animation(target):
    """A do-nothing loop, so a converted model has an animation to be asked for.

    The donors' animations are Java too - keyframe classes, not data - and converting those is a
    separate job. A model that only has to be looked at does not need one, but GeckoLib asks for
    the file regardless, so there is one.
    """
    import copy
    document = copy.deepcopy(STUB_ANIMATION)
    document["animations"][f"animation.{target}.swim"] = {"loop": True, "animation_length": 1.0}
    return document


def convert(entry, quiet=False):
    path = SOURCES / entry.model
    if not path.exists():
        raise SystemExit(f"{entry.target}: no source at {path}")
    model = read_model(path)
    write_geometry(model, entry.target, ASSETS / f"geo/entity/{entry.target}.geo.json", entry.scale)

    import json
    animation = ASSETS / f"animations/entity/{entry.target}.animation.json"
    animation.parent.mkdir(parents=True, exist_ok=True)
    animation.write_text(json.dumps(stub_animation(entry.target), indent=2) + "\n", encoding="utf-8")

    if not quiet:
        extent = bounds(model, entry.scale)
        print(f"{entry.target}  <- {entry.donor}  [{entry.licence}]")
        print(f"    {len(model.bones)} bones, {model.cube_count()} cubes, texture "
              f"{model.texture_width}x{model.texture_height}, scale {entry.scale}, "
              f"extent {extent[0]} to {extent[1]}")
        if entry.note:
            print(f"    note: {entry.note}")
    return model


def main(argv):
    if "--list" in argv:
        for entry in CONVERSIONS:
            print(f"{entry.target:26} {entry.donor:24} {entry.licence}")
        return 0
    wanted = [a for a in argv if not a.startswith("-")]
    chosen = [e for e in CONVERSIONS if not wanted or e.target in wanted]
    if not chosen:
        raise SystemExit(f"nothing matches {wanted}; try --list")
    for entry in chosen:
        convert(entry)
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
