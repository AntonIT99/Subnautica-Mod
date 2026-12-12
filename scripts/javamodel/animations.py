"""Write animations in the format GeckoLib loads.

Minecraft states an animation as code - a builder with keyframe arrays - and this format states
it as a map from time to pose. The two agree about what a keyframe is, which is why this file is
short: times are seconds in both, rotations are degrees in both, and Catmull-Rom is spelled the
same way.

Position is the one that needs care. The donor writes `KeyframeAnimations.posVec(0, 2, 0)` and
Minecraft negates Y inside that call, so the number in the source already means "up" in the sense
this format uses. The values therefore pass through as written. Where the model was rescaled on
the way in, its position offsets are scaled with it; rotations are not.
"""
import json


def _vector(keyframe, scale, target):
    values = [v * scale if target == "position" else v for v in keyframe.vector]
    return [round(v, 4) or 0.0 for v in values]


def to_document(animations, identifier, scale=1.0):
    """The animations as one GeckoLib animation document."""
    out = {}
    for animation in animations:
        bones = {}
        for bone, targets in animation.channels.items():
            channels = {}
            for target, keyframes in targets.items():
                frames = {}
                for keyframe in keyframes:
                    entry = {"vector": _vector(keyframe, scale, target)}
                    if keyframe.interpolation != "linear":
                        entry["lerp_mode"] = keyframe.interpolation
                    frames[f"{round(keyframe.time, 4)}"] = entry
                channels[target] = frames
            bones[bone] = channels
        document = {"animation_length": round(animation.length, 4)}
        if animation.loop:
            document["loop"] = True
        if bones:
            document["bones"] = bones
        out[f"animation.{identifier}.{animation.name}"] = document
    return {"format_version": "1.8.0", "animations": out}


def write(animations, identifier, path, scale=1.0):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(to_document(animations, identifier, scale), indent=2) + "\n",
                    encoding="utf-8")
