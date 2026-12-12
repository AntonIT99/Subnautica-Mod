"""Bake a donor's procedural animation into keyframes.

The older donors do not state an animation; they compute one. Every tick they assign each bone's
rotation from a sine or cosine of how long the creature has lived or how far it has swum:

    this.tail.rotateAngleY = MathHelper.cos(limbSwing * 0.6662F) * limbSwingAmount;

There is no keyframe to read, which is why those creatures arrived here as still poses. But the
curve is fully determined - amplitude, frequency, phase - so it can be sampled. One period of it,
written out as keyframes, is the donor's own animation and not an invention of ours.

Two things are decided rather than read. The runtime scalars (`limbSwingAmount`, and `limbSwing`
where it multiplies rather than drives) stand for how hard the creature is swimming, between zero
and one; they are taken at one, which is the animation for a creature under way. And where the
bones disagree about frequency, the commonest wins and the odd ones out are reported, because a
bone quietly dropped is the fault this project has already paid for once.
"""
import math
import re

from .model import Animation, Keyframe

# How many points per cycle. Sixteen is smooth under Catmull-Rom and still small on disk.
SAMPLES = 16

_AXES = {"xRot": 0, "rotateAngleX": 0, "field_78795_f": 0,
         "yRot": 1, "rotateAngleY": 1, "field_78796_g": 1,
         "zRot": 2, "rotateAngleZ": 2, "field_78808_h": 2}

_SIN = ("sin", "func_76126_a")
_COS = ("cos", "func_76134_b")

_METHOD = re.compile(
    r"(?:public\s+)?void\s+(?:setRotationAngles|setupAnim|setAngles|func_78087_a|func_225597_a_)\s*\(([^)]*)\)\s*\{")

_ASSIGN = re.compile(
    r"(?:this\s*\.\s*)?(\w+)\s*\.\s*(" + "|".join(_AXES) + r")\s*\+?=\s*([^;]+);")

_TRIG = re.compile(r"(?:Mth|MathHelper)\s*\.\s*(" + "|".join(_SIN + _COS) + r")\s*\(")

_NUMBER = re.compile(r"^-?\d+(?:\.\d+)?[FfDd]?$")


def _body(text, start):
    """The text of a block whose opening brace is at `start`, braces balanced."""
    depth, i = 0, start
    while i < len(text):
        if text[i] == "{":
            depth += 1
        elif text[i] == "}":
            depth -= 1
            if depth == 0:
                return text[start + 1:i]
        i += 1
    return text[start + 1:]


def _value(token):
    token = token.strip().rstrip("FfDd")
    try:
        return float(token)
    except ValueError:
        return None


def _split_top(text, separator):
    """Split on a separator that is not inside brackets."""
    parts, depth, current = [], 0, ""
    for char in text:
        if char in "([":
            depth += 1
        elif char in ")]":
            depth -= 1
        if char == separator and depth == 0:
            parts.append(current)
            current = ""
        else:
            current += char
    parts.append(current)
    return parts


def _call_argument(text, open_paren):
    depth, i = 0, open_paren
    while i < len(text):
        if text[i] == "(":
            depth += 1
        elif text[i] == ")":
            depth -= 1
            if depth == 0:
                return text[open_paren + 1:i], i + 1
        i += 1
    return text[open_paren + 1:], len(text)


def _read_inner(argument):
    """`limbSwing * 0.6662F + (float) Math.PI` -> (frequency, phase, driver)."""
    phase = 0.0
    terms = _split_top(argument, "+")
    head = terms[0]
    for extra in terms[1:]:
        cleaned = re.sub(r"\(\s*float\s*\)", "", extra)
        if "Math.PI" in cleaned or "PI" in cleaned:
            factor = _value(cleaned.replace("Math.PI", "").replace("PI", "").strip(" *")) or 1.0
            phase += math.pi * factor
        else:
            phase += _value(cleaned) or 0.0

    frequency, driver = 1.0, None
    for factor in _split_top(head, "*"):
        number = _value(factor)
        if number is not None:
            frequency *= number
        else:
            name = factor.strip().strip("()").strip()
            if name:
                driver = name
    return frequency, phase, driver


def _terms(expression):
    """Top-level additive terms, each keeping its own sign."""
    out, depth, current, sign = [], 0, "", 1
    i = 0
    while i < len(expression):
        char = expression[i]
        if char in "([":
            depth += 1
        elif char in ")]":
            depth -= 1
        if depth == 0 and char in "+-" and current.strip() and not current.rstrip().endswith("*"):
            out.append((sign, current))
            sign = 1 if char == "+" else -1
            current = ""
        elif depth == 0 and char == "-" and not current.strip():
            sign = -sign
        else:
            current += char
        i += 1
    out.append((sign, current))
    return [(s, t) for s, t in out if t.strip()]


def _read_expression(expression):
    """`-f * 0.3F * MathHelper.sin(0.6F * ageInTicks)` -> amplitude, frequency, phase, trig.

    Only the additive term that holds the trig call is read. The donors like to write
    `bone.rotateAngleX = bone.rotateAngleX + (-0.05F + -0.05F * cos(...))`, where the first two
    terms are the bone's rest pose and the third is the swing; a channel states the swing.
    """
    expression = expression.strip()
    while expression.startswith("(") and expression.endswith(")"):
        inner = expression[1:-1]
        if _split_top(inner, ")")[0] == inner.split(")")[0]:
            expression = inner.strip()
        else:
            break

    for sign, term in _terms(expression):
        match = _TRIG.search(term)
        if not match:
            continue
        # `bone.rotateAngleX + (-0.05F + -0.05F * cos(...))`: the swing is inside a bracket of
        # its own, so the amplitude is only visible one level down.
        stripped = term.strip()
        if stripped.startswith("(") and stripped.endswith(")"):
            inner = _read_expression(stripped[1:-1])
            if inner is not None:
                amplitude, frequency, phase, trig, driver = inner
                return amplitude * sign, frequency, phase, trig, driver
        argument, after = _call_argument(term, match.end() - 1)
        frequency, phase, driver = _read_inner(argument)
        if not frequency:
            return None

        amplitude = float(sign)
        outside = term[:match.start()] + term[after:]
        for factor in _split_top(outside, "*"):
            factor = factor.strip()
            if not factor:
                continue
            if factor.startswith("-"):
                amplitude = -amplitude
                factor = factor.lstrip("-").strip()
            number = _value(factor)
            if number is not None:
                amplitude *= number
            # Anything else is a runtime scalar; the module docstring says why it is taken at one.
        trig = math.sin if match.group(1) in _SIN else math.cos
        return amplitude, frequency, phase, trig, driver
    return None


def read(text, name, note=print):
    """Every procedural rotation in `text`, as one looping animation. Empty if there is none."""
    found = _METHOD.search(text)
    if not found:
        return []
    body = _body(text, text.index("{", found.end() - 1))

    curves, skipped = [], []
    for bone, field, expression in _ASSIGN.findall(body):
        parsed = _read_expression(expression)
        if parsed is None:
            if _TRIG.search(expression):
                skipped.append(f"{bone}.{field}")
            continue
        amplitude, frequency, phase, trig, driver = parsed
        if amplitude:
            curves.append((bone, _AXES[field], amplitude, frequency, phase, trig, driver))

    if skipped:
        note("    could not read the curve for: " + ", ".join(skipped))
    if not curves:
        return []

    # One period of the commonest frequency. Bones that disagree would not close the loop, so
    # they are left out loudly rather than written out wrong.
    frequencies = [abs(c[3]) for c in curves]
    common = max(set(frequencies), key=frequencies.count)
    odd = {c[0] for c in curves if abs(c[3]) != common}
    if odd:
        note(f"    left out, their cycle does not close with the rest: {', '.join(sorted(odd))}")
    curves = [c for c in curves if abs(c[3]) == common]

    period_ticks = 2.0 * math.pi / common
    length = period_ticks / 20.0

    channels = {}
    for bone, axis, amplitude, frequency, phase, trig, _driver in curves:
        frames = []
        for step in range(SAMPLES + 1):
            ticks = period_ticks * step / SAMPLES
            radians = amplitude * trig(frequency * ticks + phase)
            vector = [0.0, 0.0, 0.0]
            vector[axis] = math.degrees(radians)
            frames.append(Keyframe(time=ticks / 20.0, vector=tuple(vector),
                                   interpolation="catmullrom"))
        channels.setdefault(bone, {}).setdefault("rotation", []).extend(frames)

    note(f"    baked {len(curves)} curves over {length:.3f}s from the donor's own trigonometry")
    return [Animation(name=name, length=length, loop=True, channels=channels)]
