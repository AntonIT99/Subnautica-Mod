"""Read a compiled Minecraft entity model and report its cubes.

Donors whose models are Java rather than data still carry every number we need: the cube sizes
and texture offsets are constants in the class file. This walks the bytecode of the method that
builds the model and records the calls in order, which is enough to rebuild the geometry.
"""
import struct

WIDTH = {}
for op in range(256):
    WIDTH[op] = 0
for op in list(range(0x36, 0x3a)) + list(range(0x15, 0x1a)) + [0x10, 0xa9, 0xbc, 0x12]:
    WIDTH[op] = 1
for op in ([0x11, 0x13, 0x14, 0xb2, 0xb3, 0xb4, 0xb5, 0xb6, 0xb7, 0xb8, 0xbb, 0xbd, 0xc0, 0xc1]
           + list(range(0x99, 0xa8)) + [0x84, 0xc6, 0xc7]):
    WIDTH[op] = 2
WIDTH[0x84] = 2
WIDTH[0xb9] = 4
WIDTH[0xba] = 4
WIDTH[0xc5] = 3
WIDTH[0xc8] = 4
WIDTH[0xc9] = 4


def parse_pool(data):
    count = struct.unpack(">H", data[8:10])[0]
    pos, pool, index = 10, {}, 1
    while index < count:
        tag = data[pos]; pos += 1
        if tag == 1:
            ln = struct.unpack(">H", data[pos:pos + 2])[0]; pos += 2
            pool[index] = ("utf8", data[pos:pos + ln].decode("utf-8", "replace")); pos += ln
        elif tag == 3:
            pool[index] = ("int", struct.unpack(">i", data[pos:pos + 4])[0]); pos += 4
        elif tag == 4:
            pool[index] = ("float", struct.unpack(">f", data[pos:pos + 4])[0]); pos += 4
        elif tag == 5:
            pool[index] = ("long", struct.unpack(">q", data[pos:pos + 8])[0]); pos += 8; index += 1
        elif tag == 6:
            pool[index] = ("double", struct.unpack(">d", data[pos:pos + 8])[0]); pos += 8; index += 1
        elif tag in (7, 8, 16, 19, 20):
            pool[index] = ("ref1", struct.unpack(">H", data[pos:pos + 2])[0]); pos += 2
        elif tag == 15:
            pool[index] = ("mh", None); pos += 3
        else:
            pool[index] = ("ref2", struct.unpack(">HH", data[pos:pos + 4])); pos += 4
        index += 1
    return pool, pos


def resolve_name(pool, index):
    kind, value = pool[index]
    if kind != "ref2":
        return "?"
    class_index, nat = value
    name_index = pool[nat][1][0]
    return pool[name_index][1]


def methods(data, pool, pos):
    pos += 6  # access, this, super
    interfaces = struct.unpack(">H", data[pos:pos + 2])[0]; pos += 2 + interfaces * 2
    for _ in range(2):  # fields, then methods - same shape
        count = struct.unpack(">H", data[pos:pos + 2])[0]; pos += 2
        for _ in range(count):
            _, name_index, _ = struct.unpack(">HHH", data[pos:pos + 6])
            attrs = struct.unpack(">H", data[pos + 6:pos + 8])[0]; pos += 8
            code = None
            for _ in range(attrs):
                attr_name, length = struct.unpack(">HI", data[pos:pos + 6]); pos += 6
                if pool[attr_name][1] == "Code":
                    code = data[pos + 8:pos + 8 + struct.unpack(">I", data[pos + 4:pos + 8])[0]]
                pos += length
            yield pool[name_index][1], code
        if _ == 0:
            pass
    return


KEEP = {"texOffs", "addBox", "addOrReplaceChild", "offset", "offsetAndRotation", "create", "mirror",
        "setTextureOffset", "setRotationPoint", "addChild"}


def walk(code, pool):
    """The calls in the order they happen, each with the constants pushed just before it."""
    events, pending, pc = [], [], 0
    while pc < len(code):
        op = code[pc]; pc += 1
        if 0x02 <= op <= 0x08:
            pending.append(op - 0x03)
        elif 0x0b <= op <= 0x0d:
            pending.append(float(op - 0x0b))
        elif op == 0x0e or op == 0x0f:
            pending.append(float(op - 0x0e))
        elif op == 0x10:
            pending.append(struct.unpack(">b", code[pc:pc + 1])[0]); pc += 1
        elif op == 0x11:
            pending.append(struct.unpack(">h", code[pc:pc + 2])[0]); pc += 2
        elif op in (0x12, 0x13, 0x14):
            width = 1 if op == 0x12 else 2
            index = code[pc] if width == 1 else struct.unpack(">H", code[pc:pc + 2])[0]
            pc += width
            kind, value = pool.get(index, ("?", None))
            pending.append(value if kind in ("int", "float", "long", "double") else
                           (pool[value][1] if kind == "ref1" else value))
        elif op == 0x19 or 0x2a <= op <= 0x2d:
            # Which local a reference comes out of is how the bone tree is recovered: the
            # receiver of addOrReplaceChild is the parent.
            slot = code[pc] if op == 0x19 else op - 0x2a
            events.append(("@load", [slot]))
            pc += 1 if op == 0x19 else 0
        elif op == 0x3a or 0x4b <= op <= 0x4e:
            slot = code[pc] if op == 0x3a else op - 0x4b
            events.append(("@store", [slot]))
            pc += 1 if op == 0x3a else 0
        elif op in (0xb6, 0xb7, 0xb8, 0xb9, 0xba):
            index = struct.unpack(">H", code[pc:pc + 2])[0]
            name = resolve_name(pool, index)
            if name in KEEP:
                events.append((name, pending))
                pending = []
            # Anything else - new CubeDeformation(0f), say - sits between a call and its own
            # arguments, so its constants stay on the pile for the call that wanted them.
            pc += WIDTH[op]
        elif op in (0xaa, 0xab):
            pc += (4 - pc % 4) % 4
            if op == 0xaa:
                low, high = struct.unpack(">ii", code[pc + 4:pc + 12])
                pc += 12 + (high - low + 1) * 4
            else:
                pairs = struct.unpack(">i", code[pc + 4:pc + 8])[0]
                pc += 8 + pairs * 8
        elif op == 0xc4:
            pc += 5 if code[pc] != 0x84 else 7
        else:
            pc += WIDTH[op]
    return events
