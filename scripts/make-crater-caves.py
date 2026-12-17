#!/usr/bin/env python3
"""Writes the Crater's caves: every cave biome the game has, at the wiki's coordinates and depths.

    python scripts/make-crater-caves.py          # write caves.txt and check it
    python scripts/make-crater-caves.py --check  # check the shipped caves.txt against the wiki only

``CraterCaves`` reads the result, ``src/main/resources/com/subnautica/world/crater/caves.txt``,
one shape a line. The shapes are written here in the game's own coordinates - x east, depth down,
z north - so every number can be held against the wiki's *Crater Map* article, which lists the
entrances and landmarks of each cave. Where the wiki lists them, the cave is drawn through them;
the routes between listed points are ours, kept inside each cave's canon depth range.

Four cave biomes have no coordinates in the wiki, only a description: the Safe Shallows Caves
("multiple small cave systems found throughout"), the Grand Reef Caves ("narrow"), the Underwater
Islands Caves (inside "some of the larger islands") and the Bone Fields Caves (in the Bone Fields'
ceiling). Those are placed from the map, by a seeded choice of positions that fit the
description, so the result is the same every run.

The check is that every point the wiki lists inside a cave falls inside that cave and is given its
biome - the same arithmetic ``CraterCaves`` does, without the wall's wobble.

Shapes:

    chamber  BIOME  x depth z  rx ry rz          an ellipsoid
    tube     BIOME  x depth z  x depth z  r      a passage between two points, wider than tall
    shaft    BIOME  x z  x depth z  r            a tube whose upper end opens on the seabed at x, z
    pillar   -      x top z  base r              solid rock: a cone from depth ``base`` up to ``top``
    chamber! / tube!                             carved again after the pillars, so a pillar can be hollow
"""

from __future__ import annotations

import argparse
import math
import pathlib
import random
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
MAP = ROOT / "src/main/resources/com/subnautica/world/crater"
OUT = MAP / "caves.txt"
HALF = 2048
DEPTH_CELL = 8
BIOME_CELL = 4

caves: list[tuple] = []


def chamber(biome, x, depth, z, rx, ry, rz, inner=False):
    caves.append(("chamber!" if inner else "chamber", biome, x, depth, z, rx, ry, rz))


def tube(biome, a, b, r, inner=False):
    caves.append(("tube!" if inner else "tube", biome, *a, *b, r))


def route(biome, points, r):
    for a, b in zip(points, points[1:]):
        tube(biome, a, b, r)


def shaft(biome, x, z, to, r):
    caves.append(("shaft", biome, x, z, *to, r))


def pillar(x, top, z, base, r):
    caves.append(("pillar", "-", x, top, z, base, r))


# --- The Jellyshroom Cave, 135-305 m, under the Grassy Plateaus and the Safe Shallows ----------
# Listed inside it: (-575, -300, -190), (-420, -270, -220), (-310, -275, -50) and the abandoned
# base at (95, -250, -375). Entrances at (-725, -105, 0), (-495, -90, 15), (-360, -110, -225) and
# (130, -95, -390).
J = "jellyshroom_cave"
chamber(J, -575, 280, -190, 75, 32, 60)
chamber(J, -420, 262, -220, 85, 38, 70)
chamber(J, -310, 262, -50, 70, 34, 75)
chamber(J, -130, 268, -300, 75, 34, 60)
chamber(J, 100, 240, -370, 120, 55, 100)
route(J, [(-575, 280, -190), (-420, 262, -220), (-310, 262, -50)], 18)
route(J, [(-420, 262, -220), (-130, 268, -300), (100, 240, -370)], 20)
shaft(J, -725, 0, (-600, 270, -150), 9)
shaft(J, -495, 15, (-330, 255, -60), 9)
shaft(J, -360, -225, (-400, 250, -220), 9)
shaft(J, 130, -390, (110, 220, -380), 9)

# --- The Lost River, 525-1 065 m, and its seven sub-biomes --------------------------------------
LR = "lost_river"
CORRIDOR = "lost_river_corridor"
CANYON = "lost_river_ghost_canyon"
BONES = "lost_river_bone_fields"
JUNCTION = "lost_river_junction"
COVE = "lost_river_tree_cove"
FOREST = "lost_river_ghost_forest"
MOUNTAINS_CORRIDOR = "lost_river_mountains_corridor"

# The Corridor: from the Blood Kelp Trench, opening at (-1220, -610, -325), to the Bone Fields.
shaft(CORRIDOR, -1220, -325, (-1210, 640, -320), 24)
route(CORRIDOR, [(-1210, 640, -320), (-1060, 680, -220), (-930, 700, -230)], 28)

# The Ghost Canyon: from the Trench at (-1137, -613, -446), past the Laboratory Cache at
# (-1111, -685, -655) and the Ancient Skeleton at (-1070, -685, -568), north to the Bone Fields and
# south to the Deep Grand Reef.
shaft(CANYON, -1137, -446, (-1120, 650, -470), 22)
chamber(CANYON, -1095, 672, -570, 65, 42, 130)
route(CANYON, [(-1095, 672, -470), (-1000, 690, -360), (-900, 705, -300)], 28)
route(CANYON, [(-1100, 680, -680), (-950, 640, -820), (-760, 580, -950)], 26)

# The Bone Fields, around the Gargantuan Fossil at (-705, -760, -260); listed Lost River points at
# (-820, -750, -200), (-800, -720, -250), (-750, -750, -100), (-920, -750, -40), (-1000, -690, -50).
chamber(BONES, -780, 705, -230, 190, 70, 150)
chamber(BONES, -950, 715, -50, 110, 55, 90)
# Its ceiling caves, 610-730 m, reached through holes in the roof.
chamber("bone_fields_caves", -760, 625, -300, 40, 16, 35)
chamber("bone_fields_caves", -690, 620, -170, 35, 15, 30)
tube("bone_fields_caves", (-760, 625, -300), (-760, 660, -280), 9)
tube("bone_fields_caves", (-690, 620, -170), (-700, 655, -180), 8)

# North out of the Bone Fields, through (-590, -760, -110), to the Junction.
route(LR, [(-750, 745, -100), (-590, 760, -110), (-560, 810, 150), (-590, 830, 260)], 30)

# The Junction, a plateau in a ring of brine, round the Sea Dragon skeleton at (-625, -830, 285);
# listed points (-645, -840, 355), (-600, -850, 260), (-570, -830, 350), (-530, -810, 200).
chamber(JUNCTION, -600, 835, 290, 120, 55, 110)

# The Tree Cove round the Giant Cove Tree at (-920, -860, 425); listed points (-1070, -900, 520),
# (-1030, -910, 370), (-930, -910, 310). Its northern passage leads to the Junction.
chamber(COVE, -1000, 890, 415, 150, 62, 145)
route(LR, [(-700, 850, 320), (-860, 875, 400)], 30)

# The Inactive Lava Zone Corridor: from behind the tree, at (-1280, -970, 400), spiralling down
# east into the Inactive Lava Zone, 960-1 390 m.
route(COVE, [(-1080, 920, 440), (-1280, 970, 400)], 28)
route("inactive_lava_zone_corridor", [(-1280, 970, 400), (-1170, 1040, 240), (-820, 1080, 150), (-470, 1110, 100), (-330, 1130, 80)], 32)

# The Ghost Forest, entered from the Northern Blood Kelp at (-705, -565, 1090); listed points
# (-884, -590, 866) and the Alien Arch at (-931, -611, 991). Its brine river runs to the Junction.
shaft(FOREST, -705, 1090, (-760, 585, 1020), 24)
chamber(FOREST, -890, 600, 920, 120, 55, 120)
route(LR, [(-850, 625, 800), (-760, 720, 600), (-650, 800, 400)], 30)

# The Junction to the Disease Research Facility's cave, then the Mountains Corridor east through
# (250, -833, 742), (450, -740, 980), (640, -680, 1020), (712, -670, 965) and (865, -600, 965) to
# its opening between the Bulb Zone and the Mountains at (1166, -410, 889).
route(LR, [(-520, 825, 320), (-250, 805, 540)], 32)
chamber(LR, -250, 800, 560, 90, 50, 80)
route(MOUNTAINS_CORRIDOR, [(-250, 805, 560), (250, 833, 742), (450, 740, 980), (640, 680, 1020), (865, 600, 965), (1010, 520, 930)], 32)
shaft(MOUNTAINS_CORRIDOR, 1166, 889, (1010, 520, 930), 24)
# The pit that drops from the corridor into the Inactive Lava Zone, its top at (270, -909, 688).
tube(MOUNTAINS_CORRIDOR, (250, 833, 742), (270, 909, 688), 30)

# --- The Inactive Lava Zone, 960-1 390 m, and the Lava Lakes, 1 280-1 470 m ----------------------
ILZ = "lava_zone"
# Down the pit, starting a little below its top so the wider tube does not claim the corridor's point.
route(ILZ, [(255, 940, 640), (120, 1010, 420), (60, 1100, 320)], 34)
# Listed points (57, -1158, 307) and (-96, -1101, -118); the Lava Pit at (-285, -1325, -155) and a
# Reaper Leviathan skeleton at (-230, -1250, -17) on its floor.
chamber(ILZ, -120, 1180, 80, 280, 170, 260)
chamber(ILZ, 60, 1160, 300, 150, 110, 130)
chamber(ILZ, -285, 1305, -155, 60, 40, 60)
# The Lava Castle: a spire of hardened lava from the floor up to its apex at (-75, -1070, 130),
# hollow inside, entered at (-79, -1180, 0) and (-20, -1180, 210).
pillar(-75, 1070, 130, 1345, 95)
chamber("lava_castle", -65, 1170, 125, 42, 55, 45, inner=True)
tube("lava_castle", (-79, 1180, 0), (-68, 1175, 110), 10, inner=True)
tube("lava_castle", (-20, 1180, 210), (-55, 1175, 140), 10, inner=True)

LL = "lava_lakes"
# From the Lava Pit at (-250, -1340, -80) and from the zone itself at (75, -1260, 340), down to the
# lakes round (100, -1400, -90) and the Primary Containment Facility at (200, -1440, -222).
route(LL, [(-250, 1340, -80), (-60, 1380, -80), (100, 1400, -90)], 40)
route(LL, [(75, 1260, 340), (110, 1330, 150), (120, 1385, 20)], 30)
chamber(LL, 100, 1400, -90, 120, 60, 100)
chamber(LL, 180, 1395, -220, 230, 85, 210)

# --- The Deep Grand Reef, 390-640 m ------------------------------------------------------------
# Listed inside: (-720, -520, -1110), (-615, -495, -1235), (-615, -480, -1140), (-560, -560, -900)
# and Degasi Seabase 3 at (-680, -515, -941). Seven openings in the Grand Reef above.
DGR = "deep_grand_reef"
chamber(DGR, -690, 525, -1020, 130, 55, 140)
chamber(DGR, -610, 495, -1200, 100, 45, 90)
chamber(DGR, -560, 560, -900, 75, 40, 70)
route(DGR, [(-690, 525, -1020), (-610, 495, -1200)], 30)
route(DGR, [(-690, 525, -1020), (-560, 560, -900)], 26)
for x, z, to in [(-840, -1335, (-700, 520, -1150)), (-710, -1190, (-680, 520, -1100)), (-670, -1280, (-630, 500, -1230)),
                 (-650, -1100, (-670, 520, -1060)), (-640, -1205, (-620, 495, -1190)), (-510, -1220, (-570, 495, -1210)),
                 (-460, -1020, (-540, 550, -930))]:
    shaft(DGR, x, z, to, 10)

# --- Caves under the open biomes ----------------------------------------------------------------
# Blood Kelp Caves, 285-675 m, in the trench walls: system (1) entered at (-1150, -395, -510) and
# (-1025, -370, -610); system (2) at (-1065, -440, -530), (-1015, -435, -500), (-950, -420, -580);
# and one more at (-1320, -435, -260).
BK = "blood_kelp_caves"
chamber(BK, -1110, 455, -575, 45, 22, 45)
shaft(BK, -1150, -510, (-1115, 450, -565), 8)
shaft(BK, -1025, -610, (-1080, 450, -590), 8)
chamber(BK, -990, 520, -545, 45, 22, 45)
for x, z in [(-1065, -530), (-1015, -500), (-950, -580)]:
    shaft(BK, x, z, (-990, 515, -545), 8)
chamber(BK, -1310, 475, -255, 40, 20, 35)
shaft(BK, -1320, -260, (-1310, 470, -255), 8)

# Bulb Zone Caves, 220-315 m: (1) entered at (860, -235, 520) and joined to the Mushroom Forest
# Caves at (740, -185, 580), with (775, -250, 510) inside; (2) at (910, -220, 615) and (910, -220,
# 650); (3) and (4) at (1205, -250, 560) and (1215, -230, 565).
BZ = "bulb_zone_caves"
chamber(BZ, 800, 275, 520, 70, 28, 50)
shaft(BZ, 860, 520, (830, 255, 520), 8)
tube(BZ, (790, 255, 540), (745, 250, 582), 9)
chamber(BZ, 925, 275, 635, 40, 18, 40)
shaft(BZ, 910, 615, (920, 270, 625), 7)
shaft(BZ, 910, 650, (920, 270, 645), 7)
chamber(BZ, 1205, 305, 585, 45, 20, 40)
shaft(BZ, 1205, 560, (1205, 300, 575), 7)
shaft(BZ, 1215, 565, (1212, 300, 580), 7)

# Mushroom Forest Caves, 170-250 m: the end joined to the Bulb Zone Caves at (740, -185, 580),
# the caves under the Giant Tree Mushroom at (-890, -155, 590) and (-855, -150, 575), and the
# fissure at (-990, -190, 710).
MF = "mushroom_forest_caves"
# The seabed here is 215 m down, so this one lies lower than the wiki's entrance suggests.
chamber(MF, 720, 255, 600, 50, 16, 45)
shaft(MF, 740, 580, (730, 250, 590), 8)
chamber(MF, -870, 205, 590, 40, 22, 35)
shaft(MF, -890, 590, (-880, 190, 590), 7)
shaft(MF, -855, 575, (-860, 190, 580), 7)
chamber(MF, -985, 222, 715, 30, 15, 25)
shaft(MF, -990, 710, (-985, 210, 712), 6)

# Dunes Caves, 400-420 m, in the walls of the Giant Sinkhole: (1) at (-1640, -255, 700) and
# (-1620, -270, 775); the rest at (-1500, -400, 530), (-1490, -340, 580), (-1475, -415, 515) and
# (-1470, -400, 465).
DU = "dunes_caves"
chamber(DU, -1630, 412, 740, 45, 14, 45)
shaft(DU, -1640, 700, (-1635, 408, 715), 7)
shaft(DU, -1620, 775, (-1625, 408, 760), 7)
# Our sinkhole floor is 20 m deeper than the wiki's 400, so its caves sit under ours rather than at 418.
chamber(DU, -1480, 445, 520, 55, 14, 55)
for x, z in [(-1500, 530), (-1490, 580), (-1475, 515), (-1470, 465)]:
    shaft(DU, x, z, (-1480, 440, 520), 7)

# Grassy Plateaus Caves, 120-245 m: (1) at (-700, -115, -100) and (-680, -130, -140), with
# (-645, -125, -150) and (-505, -100, -100) beside them; (2) at (65, -115, -610) and (115, -120,
# -715); the Sea Crown caves at (-800, -130, -150) and (-625, -125, -195).
GP = "grassy_plateaus_caves"
chamber(GP, -650, 175, -130, 60, 22, 45)
for x, z in [(-700, -100), (-680, -140), (-645, -150), (-625, -195)]:
    shaft(GP, x, z, (-650, 170, -130), 7)
tube(GP, (-600, 175, -125), (-520, 165, -105), 9)
shaft(GP, -505, -100, (-520, 160, -105), 7)
chamber(GP, 90, 170, -660, 45, 20, 60)
shaft(GP, 65, -610, (80, 165, -625), 7)
shaft(GP, 115, -715, (100, 165, -700), 7)
chamber(GP, -800, 165, -150, 30, 14, 30)
shaft(GP, -800, -150, (-800, 160, -150), 6)

# Kelp Forest Caves, 90-170 m: (1) at (-110, -55, 450), (-25, -40, 470) and (55, -60, 475);
# (2) at (-90, -60, 265) and (80, -80, 245), with (25, -90, 245) inside; (3) at (180, -80, 630),
# (205, -70, 570) and (300, -75, 635).
KF = "kelp_forest_caves"
chamber(KF, -30, 120, 470, 75, 16, 28)
for x, z in [(-110, 450), (-25, 470), (55, 475)]:
    shaft(KF, x, z, (x * 0.8 - 6, 116, 470), 6)
chamber(KF, 0, 105, 255, 90, 14, 24)
shaft(KF, -90, 265, (-75, 102, 262), 6)
shaft(KF, 80, 245, (70, 102, 248), 6)
chamber(KF, 230, 118, 610, 60, 16, 45)
for x, z in [(180, 630), (205, 570), (300, 635)]:
    shaft(KF, x, z, ((x + 230) / 2, 115, (z + 610) / 2), 6)

# Mountains Caves, 0-380 m: entrances at (860, -345, 1360), (885, -295, 1515), (960, -350, 1200),
# (985, -285, 1385), (1085, -366, 1325) and (1315, -430, 1320), with (945, -345, 1440) and
# (1045, -365, 1270) inside; and the Mountain Island's, from its summit at (335, 10, 1025) down to
# its underwater portion at (240, -120, 970).
MC = "mountains_caves"
chamber(MC, 950, 350, 1420, 55, 24, 55)
chamber(MC, 1040, 365, 1280, 55, 24, 55)
route(MC, [(950, 350, 1420), (1000, 360, 1350), (1040, 365, 1280)], 14)
tube(MC, (1080, 370, 1290), (1280, 375, 1320), 10)
for x, z, to in [(860, 1360, (920, 345, 1390)), (885, 1515, (930, 345, 1460)), (960, 1200, (1010, 360, 1250)),
                 (985, 1385, (970, 350, 1400)), (1085, 1325, (1060, 362, 1300)), (1315, 1320, (1280, 375, 1320))]:
    shaft(MC, x, z, to, 7)
route(MC, [(335, -8, 1025), (300, 40, 1000), (255, 100, 975), (240, 120, 970)], 7)
chamber(MC, 245, 125, 970, 30, 14, 25)

# Sea Treader's Tunnel Caves, 200-340 m: entered at (-1260, -320, -680) and (-1200, -210, -830).
ST = "sea_treaders_tunnel_caves"
chamber(ST, -1230, 300, -755, 50, 20, 60)
shaft(ST, -1260, -680, (-1245, 295, -705), 7)
shaft(ST, -1200, -830, (-1215, 290, -805), 7)

# Deep Sparse Reef, 210-290 m: a destroyed lifepod at (-808, -298, -873), the Sanctuary Cache at
# (-880, -305, -790) and an Alien Vent entrance at (-725, -300, -725).
DS = "deep_sparse_reef"
chamber(DS, -850, 285, -820, 90, 30, 75)
chamber(DS, -740, 298, -735, 40, 22, 40)
tube(DS, (-790, 282, -790), (-750, 280, -745), 16)


# --- Caves the wiki describes but does not locate ----------------------------------------------

def grid(name: str) -> list[list[float]]:
    return [[float(v) for v in line.split()] for line in (MAP / name).read_text(encoding="utf-8").splitlines()]


FLOOR = grid("floor.txt")
ISLAND_TOP = grid("island-top.txt")
ISLAND_THICKNESS = grid("island-thickness.txt")
ZONES = (MAP / "biomes.txt").read_text(encoding="utf-8").splitlines()


def sample(cells, x, z):
    """Bilinear in the game's coordinates, as CraterMap reads it in Minecraft's (z mirrored)."""
    fx = (x + HALF) / DEPTH_CELL - 0.5
    fz = (HALF - z) / DEPTH_CELL - 0.5
    i0, j0 = math.floor(fx), math.floor(fz)
    tx, tz = fx - i0, fz - j0
    n = len(cells)

    def at(j, i):
        return cells[min(n - 1, max(0, j))][min(n - 1, max(0, i))]

    a = at(j0, i0) * (1 - tx) + at(j0, i0 + 1) * tx
    b = at(j0 + 1, i0) * (1 - tx) + at(j0 + 1, i0 + 1) * tx
    return a * (1 - tz) + b * tz


def zone(x, z):
    i = min(len(ZONES) - 1, max(0, int((x + HALF) // BIOME_CELL)))
    j = min(len(ZONES) - 1, max(0, int((HALF - z) // BIOME_CELL)))
    return ZONES[j][i]


def deepest(x, z, reach):
    """The deepest the seabed gets over a footprint, so a roof clears all of it."""
    return max(-sample(FLOOR, x + a * reach, z + b * reach) for a in (-1, 0, 1) for b in (-1, 0, 1))


def spots(letter, count, accept, spacing, seed):
    """Seeded positions in a zone that pass a test, at least ``spacing`` apart."""
    rng = random.Random(seed)
    chosen: list[tuple[int, int]] = []
    for _ in range(20000):
        if len(chosen) == count:
            break
        x, z = rng.randrange(-1800, 1800), rng.randrange(-1800, 1800)
        if zone(x, z) != letter or not accept(x, z):
            continue
        if all(math.hypot(x - a, z - b) >= spacing for a, b in chosen):
            chosen.append((x, z))
    return chosen


# Safe Shallows Caves, 10-75 m: small chambers a little under a seabed between 25 and 60 m, each
# with one way in.
for x, z in spots("S", 10, lambda x, z: 25 <= -sample(FLOOR, x, z) <= 60, 120, 4546):
    depth = deepest(x + 14, z, 20) + 14
    chamber("safe_shallows_caves", x + 14, depth, z, 18, 6, 14)
    shaft("safe_shallows_caves", x, z, (x + 8, depth, z), 4)

# Grand Reef Caves, 120-420 m: narrow passages in the reef, one of them through (-756, -430, -1444).
tube("grand_reef_caves", (-800, 440, -1480), (-720, 445, -1420), 8)
shaft("grand_reef_caves", -800, -1480, (-795, 435, -1475), 6)
for x, z in spots("A", 6, lambda x, z: 150 <= -sample(FLOOR, x, z) <= 380, 160, 4547):
    depth = max(deepest(x, z, 10), deepest(x + 50, z + 30, 10)) + 18
    tube("grand_reef_caves", (x, depth, z), (x + 50, depth + 6, z + 30), 7)
    shaft("grand_reef_caves", x, z, (x + 4, depth, z + 2), 5)

# Underwater Islands Caves, 195-370 m, inside the thickest islands: a chamber half way down one.
for x, z in spots("U", 4, lambda x, z: min(sample(ISLAND_THICKNESS, x + a, z + b) for a in (-20, 0, 20) for b in (-18, 0, 18)) > 32, 80, 4548):
    depth = round(-sample(ISLAND_TOP, x, z) + sample(ISLAND_THICKNESS, x, z) / 2)
    chamber("underwater_islands_caves", x, depth, z, 20, 9, 18)
    tube("underwater_islands_caves", (x, depth, z), (x + 30, depth - 10, z + 30), 6)


# --- The check -----------------------------------------------------------------------------------

LISTED = [
    # (x, depth, z, biome): points the wiki puts inside a cave.
    (-575, 300, -190, J), (-420, 270, -220, J), (-310, 275, -50, J), (95, 250, -375, J),
    (-1111, 685, -655, CANYON), (-1070, 685, -568, CANYON),
    (-776, 684, -256, BONES), (-820, 750, -200, BONES), (-800, 720, -250, BONES), (-920, 750, -40, BONES), (-1000, 690, -50, BONES),
    (-625, 830, 285, JUNCTION), (-645, 840, 355, JUNCTION), (-600, 850, 260, JUNCTION), (-570, 830, 350, JUNCTION),
    (-920, 860, 425, COVE), (-1070, 900, 520, COVE), (-1030, 910, 370, COVE), (-930, 910, 310, COVE),
    (-884, 590, 866, FOREST), (-931, 611, 991, FOREST),
    (250, 833, 742, MOUNTAINS_CORRIDOR), (450, 740, 980, MOUNTAINS_CORRIDOR), (640, 680, 1020, MOUNTAINS_CORRIDOR),
    (865, 600, 965, MOUNTAINS_CORRIDOR), (270, 905, 688, MOUNTAINS_CORRIDOR),
    (57, 1158, 307, ILZ), (-96, 1101, -118, ILZ), (-230, 1250, -17, ILZ), (-285, 1300, -155, ILZ),
    (-65, 1170, 125, "lava_castle"),
    (100, 1400, -90, LL), (200, 1420, -222, LL),
    (-720, 520, -1110, DGR), (-615, 495, -1235, DGR), (-615, 480, -1140, DGR), (-560, 560, -900, DGR), (-680, 515, -941, DGR),
    (775, 250, 510, BZ), (25, 100, 245, KF), (945, 345, 1440, MC), (1045, 365, 1270, MC),
    (-880, 290, -790, DS), (-808, 290, -873, DS),
]


def carve(shape, x, y, z):
    """How far inside a shape a point lies, without the wobble. Positive inside."""
    kind = shape[0].rstrip("!")
    if kind == "chamber":
        _, _, cx, cd, cz, rx, ry, rz = shape
        q = math.sqrt(((x - cx) / rx) ** 2 + ((y - cd) / ry) ** 2 + ((z - cz) / rz) ** 2)
        return (1 - q) * ry
    if kind in ("tube", "shaft"):
        if kind == "tube":
            _, _, ax, ad, az, bx, bd, bz, r = shape
        else:
            _, _, ax, az, bx, bd, bz, r = shape
            ad = -sample(FLOOR, ax, az) - r * 0.5
        dx, dd, dz = bx - ax, bd - ad, bz - az
        length = dx * dx + dd * dd + dz * dz
        t = 0 if length == 0 else max(0.0, min(1.0, ((x - ax) * dx + (y - ad) * dd + (z - az) * dz) / length))
        px, pd, pz = ax + dx * t - x, ad + dd * t - y, az + dz * t - z
        return r - math.sqrt(px * px + pd * pd * 2 + pz * pz)
    _, _, cx, top, cz, base, r = shape
    if not top <= y <= base:
        return -1e9
    return r * (y - top) / (base - top) - math.hypot(x - cx, z - cz)


def biome_at(x, y, z):
    best, biome = 0.0, None
    for shape in caves:
        if shape[0] in ("chamber", "tube", "shaft"):
            c = carve(shape, x, y, z)
            if c > best:
                best, biome = c, shape[1]
    if any(s[0] == "pillar" and carve(s, x, y, z) > 0 for s in caves):
        best, biome = 0.0, None
    for shape in caves:
        if shape[0].endswith("!"):
            c = carve(shape, x, y, z)
            if c > best:
                best, biome = c, shape[1]
    return biome


def check() -> int:
    wrong = [(x, d, z, want, biome_at(x, d, z)) for x, d, z, want in LISTED if biome_at(x, d, z) != want]
    for x, d, z, want, got in wrong:
        print(f"  ({x}, -{d}, {z}) should be in {want}, is in {got}")
    biomes = sorted({s[1] for s in caves if s[1] != "-"})
    print(f"{len(caves)} shapes in {len(biomes)} cave biomes; {len(LISTED) - len(wrong)} of {len(LISTED)} listed points in their cave")
    return 1 if wrong else 0


def write() -> None:
    lines = ["# The Crater's caves, written by scripts/make-crater-caves.py - edit that, not this.",
             "# Game coordinates: x east, depth down, z north. Shapes are explained in the script."]
    for shape in caves:
        lines.append(" ".join(str(round(v, 1)) if isinstance(v, float) else str(v) for v in shape))
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    if not args.check:
        write()
    sys.exit(check())


if __name__ == "__main__":
    main()
