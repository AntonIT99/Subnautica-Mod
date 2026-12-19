#!/usr/bin/env python3
"""Copy a creature's model, texture and animation out of a donor and into this mod's namespace.

    python scripts/import-donor-model.py

The rule is to take an existing model rather than build one, and this is the taking. Every import
is declared in the table below, so re-running reproduces exactly what is committed and the
provenance of each file is a line of code rather than a memory.

It prints what it took, including the animation names inside the file, because those differ per
donor — `subnautica_flow` calls its animation `animation.Peeper.swim`, with a capital, and code
that guesses the name renders a motionless fish and no error.

Check `docs/donor-models.md` before adding a row, and record the import in
`docs/resource-inventory.md` afterwards. Every variant is imported, whatever its licence says,
because the choice is made by looking at them in a running client and a model nobody can see is
not in the comparison. The licence is still carried on the row: it decides nothing privately, and
it decides everything the day any of this is published, so it travels with the file rather than
being looked up again later.
"""

from __future__ import annotations

import json
import pathlib
import re
import shutil
import zipfile
from dataclasses import dataclass

RESOURCES = pathlib.Path(__file__).resolve().parent.parent.parent / "Resources"
ASSETS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/subnautica"

GEOMETRY = re.compile(r"(?:^|/)geo/(?:.*/)?{name}\.geo\.json$", re.IGNORECASE)
ANIMATION = re.compile(r"(?:^|/)animations/(?:.*/)?{name}\.animation\.json$", re.IGNORECASE)
TEXTURE = re.compile(r"(?:^|/)textures/entit(?:y|ies)/(?:.*/)?{name}\.png$", re.IGNORECASE)
GLOW = re.compile(r"(?:^|/)textures/entit(?:y|ies)/(?:.*/)?{name}(?:glow|_glow|emissive)\.png$", re.IGNORECASE)


@dataclass
class Import:
    """One creature taken from one donor, under the licence named here.

    Paths are found by the creature's name where a donor follows the usual layout. Where it does
    not - and most of them do not - they are given outright, because a regular expression that
    stretches to cover nine donors' habits is harder to check than nine literal paths.
    """

    target: str
    archive: str
    creature: str
    licence: str
    geo: str | None = None
    texture: str | None = None
    glow: str | None = None
    animation: str | None = None
    texture_only: bool = False
    hide: tuple[str, ...] = ()
    # The glow map is otherwise looked for by the creature's name, and a donor may ship one its
    # renderer never binds.
    no_glow: bool = False


# Every peeper there is, so the choice is made by looking rather than by reading bone counts.
# `lostriver` and `mcnautica` ship byte-identical files, so only one of them is here, and `se` and
# the two Minenautica builds have no peeper geometry at all to take.
IMPORTS = [
    # The four geometries. `mcnautica` has a fifth that is byte-identical to `lostriver`'s, down to
    # the md5 of both the model and the texture, so taking it twice would add an egg and nothing to
    # look at.
    Import(target="peeper_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar",
           creature="peeper", licence="Academic Free License v3.0"),
    Import(target="peeper_flow_arctic", archive="subnautica_flow-1.3.0-forge-1.20.1.jar",
           creature="arcticpeeper", licence="Academic Free License v3.0"),
    Import(target="peeper_lostriver", archive="lostriver-1.0.0-beta5.jar",
           creature="peeper", licence="MIT"),
    # Called `newpeeper` there, in a namespace that happens to be `subnautica` as well - which is
    # exactly why everything is imported under a name of ours rather than read in place.
    Import(target="peeper_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar",
           creature="newpeeper", licence="All Rights Reserved"),

    # Textures from donors that keep their models in Java rather than in files. Each one's own
    # model is recovered by `convert-java-model.py`, so these textures sit on the body they were
    # drawn against. Two further textures were dropped for having no model anywhere: zoli2D's
    # older peeper, whose model the mod no longer ships. The 4546B resource pack's is further down.
    # The quiet half of the reef. Seven predators and one prey fish is not an ecosystem, so these
    # four go in together: they share a base and differ in what they do about a diver.
    Import(target="bladderfish_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="bladderfish",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/bladderfish.geo.json",
           texture="assets/subnautica_flow/textures/entities/bladderfish.png",
           animation="assets/subnautica_flow/animations/bladderfish.animation.json"),
    Import(target="bladderfish_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="bladderfish",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/bladderfish.png"),
    Import(target="bladderfish_afterzero", archive="subanuticaafterzero.jar", creature="bladderfish",
           licence="Not specified", texture_only=True,
           texture="assets/subanuticaafterzero/textures/entities/bladderfish.png"),
    Import(target="bladderfish_minenautica", archive="1.13.2 minenautica 2.0.0 pre1.jar", creature="bladderfish",
           licence="Not specified", texture_only=True,
           texture="assets/minenautica/textures/entity/fish/bladderfish.png"),

    Import(target="hoverfish_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="hoverfish",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/hoverfish.geo.json",
           texture="assets/subnautica_flow/textures/entities/hoverfish.png",
           glow="assets/subnautica_flow/textures/entities/hoverfishglow.png",
           animation="assets/subnautica_flow/animations/hoverfish.animation.json"),
    Import(target="hoverfish_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="hoverfish",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newhoverfish.geo.json",
           texture="assets/subnautica/textures/entities/newhoverfish.png",
           animation="assets/subnautica/animations/newhoverfish.animation.json"),
    Import(target="hoverfish_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="hoverfish",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/hoverfish.png"),
    Import(target="hoverfish_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="hoverfish",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/hoverfish.png"),

    Import(target="rockgrub_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="rockgrub",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/rockgrub.geo.json",
           texture="assets/subnautica_flow/textures/entities/rockgrub.png",
           animation="assets/subnautica_flow/animations/rockgrub.animation.json"),
    Import(target="rockgrub_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="rockgrub",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/rockgrub.png"),
    Import(target="rockgrub_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="rockgrub",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/rockgrub.png"),

    Import(target="cuddlefish_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="cuddlefish",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/cuddlefish.geo.json",
           texture="assets/subnautica_flow/textures/entities/cuddlefish.png",
           animation="assets/subnautica_flow/animations/cuddlefish.animation.json"),
    Import(target="cuddlefish_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="cuddlefish",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/cuddlefish.geo.json",
           texture="assets/subnautica/textures/entities/cuddlefish.png",
           animation="assets/subnautica/animations/cuddlefish.animation.json"),
    Import(target="cuddlefish_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="cuddlefish",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/cuddlefish.png"),
    Import(target="cuddlefish_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="cuddlefish",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/cuddlefish.png"),

    # The rest of the common small fish: boomerang, holefish, reginald and eyeye. subnautica_flow
    # ships a geometry for each and lostriver one more boomerang; every other donor keeps its
    # model in Java, so only its texture comes from here and convert-java-model.py does the body.
    # mcnautica's boomerang geometry and texture are byte-identical to lostriver's, so it is not
    # taken twice - the same duplication the peeper and the stalker had between the two.
    Import(target="boomerang_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="boomerang",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/boomerang.geo.json",
           texture="assets/subnautica_flow/textures/entities/boomerang.png",
           glow="assets/subnautica_flow/textures/entities/boomerangglow.png",
           animation="assets/subnautica_flow/animations/boomerang.animation.json"),
    Import(target="boomerang_lostriver", archive="lostriver-1.0.0-beta5.jar", creature="boomerang", licence="MIT"),
    Import(target="boomerang_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="boomerang",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/boomerang.png",
           glow="assets/se/textures/entities/boomerangglow.png"),
    # After Zero calls it the boomerangfish, and draws its glow as Optifine's `_e` layer.
    Import(target="boomerang_afterzero", archive="subanuticaafterzero.jar", creature="boomerang",
           licence="Not specified", texture_only=True,
           texture="assets/subanuticaafterzero/textures/entities/boomerangfish.png",
           glow="assets/subanuticaafterzero/textures/entities/boomerangfish_e.png"),
    Import(target="boomerang_minenautica", archive="1.13.2 minenautica 2.0.0 pre1.jar", creature="boomerang",
           licence="unrecorded", texture_only=True,
           texture="assets/minenautica/textures/entity/fish/boomerang.png"),
    Import(target="boomerang_belowzero", archive="Below Zero.jar", creature="boomerang",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/boomerang.png"),
    Import(target="boomerang_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="boomerang",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/subnautica/textures/entities/boomerang.png"),

    Import(target="holefish_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="holefish",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/holefish.geo.json",
           texture="assets/subnautica_flow/textures/entities/holefish.png",
           animation="assets/subnautica_flow/animations/holefish.animation.json"),
    Import(target="holefish_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="holefish",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/holefish.png"),
    Import(target="holefish_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="holefish",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/holefish.png"),
    Import(target="holefish_minenautica", archive="1.13.2 minenautica 2.0.0 pre1.jar", creature="holefish",
           licence="unrecorded", texture_only=True,
           texture="assets/minenautica/textures/entity/fish/holefish.png"),
    Import(target="holefish_belowzero", archive="Below Zero.jar", creature="holefish",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/holefish.png"),
    Import(target="holefish_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="holefish",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/subnautica/textures/entities/holefish.png"),

    # flow names its reginald's glow the other way round, `glowreginald`.
    Import(target="reginald_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="reginald",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/reginald.geo.json",
           texture="assets/subnautica_flow/textures/entities/reginald.png",
           glow="assets/subnautica_flow/textures/entities/glowreginald.png",
           animation="assets/subnautica_flow/animations/reginald.animation.json"),
    Import(target="reginald_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="reginald",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/reginald.png",
           glow="assets/se/textures/entities/reginaldglow.png"),
    Import(target="reginald_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="reginald",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/reginald.png"),
    Import(target="reginald_minenautica", archive="1.13.2 minenautica 2.0.0 pre1.jar", creature="reginald",
           licence="unrecorded", texture_only=True,
           texture="assets/minenautica/textures/entity/fish/reginald.png"),
    Import(target="reginald_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="reginald",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/subnautica/textures/entities/reginald.png"),

    # The eyeye. Red eyeyes are a species of their own in the lava zone and wait for their own rows.
    Import(target="eyeye_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="eyeye",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/eyeye.geo.json",
           texture="assets/subnautica_flow/textures/entities/eyeye.png",
           animation="assets/subnautica_flow/animations/eyeye.animation.json"),
    Import(target="eyeye_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="eyeye",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/eyeye.png"),
    Import(target="eyeye_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="eyeye",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/eyeye.png"),
    Import(target="eyeye_minenautica", archive="1.13.2 minenautica 2.0.0 pre1.jar", creature="eyeye",
           licence="unrecorded", texture_only=True,
           texture="assets/minenautica/textures/entity/fish/eyeye.png"),
    # Below Zero ships an eyeye.png and an eyeye2.png; its renderer binds the second.
    Import(target="eyeye_belowzero", archive="Below Zero.jar", creature="eyeye",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/eyeye2.png"),
    Import(target="eyeye_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="eyeye",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/subnautica/textures/entities/eyeye.png"),

    # The sand shark, which buries itself. Only subnautica_flow shipped geometry; se and
    # mcnautica keep theirs in Java. zoli2D's and Below Zero have textures and an entity but no
    # model of their own, so there is nothing of theirs to put a texture on.
    Import(target="sandshark_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="sandshark",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/sandshark.geo.json",
           texture="assets/subnautica_flow/textures/entities/sandshark.png",
           glow="assets/subnautica_flow/textures/entities/sandsharkglow.png",
           animation="assets/subnautica_flow/animations/sandshark.animation.json"),
    Import(target="sandshark_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="sandshark",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/sandshark.png"),
    Import(target="sandshark_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="sandshark",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/sand_shark.png"),

    # The crabsnake, which keeps a den. zoli2D's shipped three bodies and we take the one its
    # animation names; its baby is a life stage the mod has no notion of yet.
    #
    # se is absent on purpose. It splits the animal into a head entity and a tail entity, and
    # the head alone recovers as 8 bones, 6 cubes and no animation whatsoever - a disembodied
    # head is not a crabsnake, and joining it to the tail would mean inventing where the two
    # meet, which the donor decides with logic we are not taking.
    Import(target="crabsnake_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="crabsnake",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/crabsnake.geo.json",
           texture="assets/subnautica_flow/textures/entities/crabsnake.png",
           animation="assets/subnautica_flow/animations/crabsnake.animation.json"),
    Import(target="crabsnake_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="crabsnake",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/crabsnakenew2.geo.json",
           texture="assets/subnautica/textures/entities/crabsnakenew2.png",
           animation="assets/subnautica/animations/crabsnakenew2.animation.json"),
    Import(target="crabsnake_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="crabsnake",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/crabsnake.png"),

    # The mesmer. Two donors shipped geometry; se and mcnautica keep theirs in Java.
    Import(target="mesmer_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="mesmer",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/mesmer.geo.json",
           texture="assets/subnautica_flow/textures/entities/mesmer.png",
           glow="assets/subnautica_flow/textures/entities/mesmerglow.png",
           animation="assets/subnautica_flow/animations/mesmer.animation.json"),
    Import(target="mesmer_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="mesmer",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/mesmer.geo.json",
           texture="assets/subnautica/textures/entities/mesmer.png",
           animation="assets/subnautica/animations/mesmer.animation.json"),
    Import(target="mesmer_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="mesmer",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/mesmer.png",
           glow="assets/se/textures/entities/mesmerglow.png"),
    Import(target="mesmer_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="mesmer",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/mesmer.png"),

    # The ampeel, which electrocutes rather than bites. Two donors shipped geometry; se and
    # mcnautica keep theirs in Java and only their textures come from here.
    Import(target="ampeel_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="ampeel",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/ampeel.geo.json",
           texture="assets/subnautica_flow/textures/entities/ampeel.png",
           glow="assets/subnautica_flow/textures/entities/ampeelglow.png",
           animation="assets/subnautica_flow/animations/ampeel.animation.json"),
    Import(target="ampeel_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="ampeel",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newampeel.geo.json",
           texture="assets/subnautica/textures/entities/newampeel.png",
           animation="assets/subnautica/animations/newampeel.animation.json"),
    Import(target="ampeel_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="ampeel",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/ampeel.png",
           # Not ampeelglow.png, a strip of four pictures Ember's renderer never binds: it draws this
           # one, which stays lit, and one of the four sparks below over it, each for two ticks.
           glow="assets/se/textures/entities/ampeelglow2.png"),
    *(Import(target=f"ampeel_ember_spark_{picture}", archive="se-1.3.2-neoforge-1.21.8.jar", creature=f"ampeel{picture}",
             licence="All Rights Reserved", texture_only=True, no_glow=True,
             texture=f"assets/se/textures/entities/ampeel{picture}.png") for picture in range(1, 5)),
    Import(target="ampeel_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="ampeel",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/ampeel.png"),

    # The stalker, the kelp forest's predator. Four donors shipped geometry and se keeps its in
    # Java. The snow stalker and the juveniles several donors also drew are other creatures and
    # other life stages; they are not variants of this one and are left for their own rows.
    Import(target="stalker_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="stalker",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/stalker.geo.json",
           texture="assets/subnautica_flow/textures/entities/stalker.png",
           animation="assets/subnautica_flow/animations/stalker.animation.json"),
    # mcnautica's stalker is byte-identical to this one, model and texture both, so only one of
    # the two is here - the same duplication the peeper had between the same two donors.
    Import(target="stalker_lostriver", archive="lostriver-1.0.0-beta5.jar", creature="stalker",
           licence="MIT"),
    Import(target="stalker_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="stalker",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newstalker.geo.json",
           texture="assets/subnautica/textures/entities/newstalker.png",
           animation="assets/subnautica/animations/newstalker.animation.json"),
    Import(target="stalker_minenautica", archive="1.13.2 minenautica 2.0.0 pre1.jar", creature="stalker",
           licence="unrecorded", texture_only=True,
           texture="assets/minenautica/textures/entity/stalker/stalker.png"),
    Import(target="stalker_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="stalker",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/stalker.png"),

    # The crashfish, the first that lurks and then detonates. Three donors shipped geometry;
    # two more keep theirs in Java and only their textures come from here. Below Zero drew no
    # crashfish texture at all, so its model is left out - a body with nothing to wear.
    Import(target="crashfish_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar",
           creature="crashfish", licence="Academic Free License v3.0"),
    Import(target="crashfish_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="crashfish",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newcrashfish.geo.json",
           texture="assets/subnautica/textures/entities/newcrashfish.png",
           animation="assets/subnautica/animations/newcrashfish.animation.json"),
    Import(target="crashfish_crashfishmod", archive="CrashfishMod.jar", creature="crashfish",
           licence="unrecorded",
           geo="assets/crashfishmod/models/custom/model.geo.json",
           texture="assets/crashfishmod/textures/entities/crashfish.png",
           # Three bodies in one file, two of them parked sixteen blocks to either side and shown
           # one at a time from the donor's code. We render what is in the file, so the spares go.
           hide=("body_mid", "body_small")),
    Import(target="crashfish_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="crashfish",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entities/crashfish.png"),
    Import(target="crashfish_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="crashfish",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/crashfish.png"),

    # The bleeder, P8's first creature that bites back. subnautica_flow ships a whole model;
    # the other three keep theirs in Java and only their textures are taken here.
    Import(target="bleeder_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar",
           creature="bleeder", licence="Academic Free License v3.0"),
    Import(target="bleeder_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="bleeder",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/bleeder.png"),
    Import(target="bleeder_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="bleeder",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/bleeder.png"),
    Import(target="bleeder_belowzero", archive="Below Zero.jar", creature="bleeder",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/bleeder.png"),

    # The biter and the blighter, the two that hunt in packs. Every donor that drew them drew
    # one body and two skins: flow's blighter loads geo/biter.geo.json, se's blighter renderer
    # bakes ModelBiter, mcnautica's two model classes are the same boxes, and Below Zero names
    # its class ModelBiterBlighter outright. So each blighter texture here goes on its own
    # donor's biter body, which is the body it was drawn against - not a texture borrowed across
    # donors. Only subnautica_flow ships geometry; the rest keep it in Java.
    Import(target="biter_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="biter",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/biter.geo.json",
           texture="assets/subnautica_flow/textures/entities/biter.png",
           animation="assets/subnautica_flow/animations/biter.animation.json"),
    Import(target="blighter_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="blighter",
           licence="Academic Free License v3.0", texture_only=True,
           texture="assets/subnautica_flow/textures/entities/blighter.png"),
    Import(target="biter_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="biter",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/biter.png"),
    # se's renderer draws blighter2.png; the blighter.png beside it is referenced by nothing.
    Import(target="blighter_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="blighter",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/blighter2.png"),
    Import(target="biter_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="biter",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/biter.png"),
    Import(target="blighter_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="blighter",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/blighter.png"),
    Import(target="biter_belowzero", archive="Below Zero.jar", creature="biter",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/biterblighter.png"),
    Import(target="blighter_belowzero", archive="Below Zero.jar", creature="blighter",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/blighter.png"),
    Import(target="biter_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="biter",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/subnautica/textures/entities/biter.png"),
    Import(target="blighter_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="blighter",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/subnautica/textures/entities/blighter.png"),
    # The crawlers. subnautica_flow and zoli2D ship geometry files; se, mcnautica and Below Zero
    # keep theirs in Java, so only their textures come from here and the bodies are converted.
    Import(target="cave_crawler_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="cavecrawler",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/cavecrawler.geo.json",
           texture="assets/subnautica_flow/textures/entities/cavecrawler.png",
           animation="assets/subnautica_flow/animations/cavecrawler.animation.json"),
    Import(target="cave_crawler_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="cavecrawler",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/cavecrawler.geo.json",
           texture="assets/subnautica/textures/entities/cavecrawler.png",
           animation="assets/subnautica/animations/cavecrawler.animation.json"),
    Import(target="cave_crawler_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="cave_crawler",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/cave_crawler.png"),
    Import(target="cave_crawler_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="cave_crawler",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/cave_crawler.png"),
    Import(target="cave_crawler_belowzero", archive="Below Zero.jar", creature="cave_crawler",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/cave_crawler.png"),
    Import(target="blood_crawler_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="bloodcrawler",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/bloodcrawler.geo.json",
           texture="assets/subnautica_flow/textures/entities/bloodcrawler.png",
           animation="assets/subnautica_flow/animations/bloodcrawler.animation.json"),
    Import(target="blood_crawler_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="bloodcrawler",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/bloodcrawler.png"),
    Import(target="blood_crawler_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="blood_crawler",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/blood_crawler.png"),
    Import(target="blood_crawler_belowzero", archive="Below Zero.jar", creature="bloodcrawler",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/bloodcrawler2.png"),

    # The lava zone's pair. subnautica_flow ships both as files and zoli2D the lizard; se and
    # mcnautica keep both in Java. se's and flow's larva glow, and se's lizard; flow's lizard glow
    # maps are in the jar but nothing in its code binds them, so they are left there.
    Import(target="lava_larva_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="lavalarva",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/lavalarva.geo.json",
           texture="assets/subnautica_flow/textures/entities/lavalarva.png",
           glow="assets/subnautica_flow/textures/entities/lavalarvaglow.png",
           animation="assets/subnautica_flow/animations/lavalarva.animation.json"),
    Import(target="lava_larva_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="lavalarva",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/lavalarva.png",
           glow="assets/se/textures/entities/lavalarvaglow.png"),
    Import(target="lava_larva_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="lava_larva",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/lava_larva.png"),
    Import(target="lava_lizard_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="lavalizard",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/lavalizard.geo.json",
           texture="assets/subnautica_flow/textures/entities/lavalizard.png", no_glow=True,
           animation="assets/subnautica_flow/animations/lavalizard.animation.json"),
    # Its adult; the baby beside it waits for life stages.
    Import(target="lava_lizard_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="newlavalizard2",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newlavalizard2.geo.json",
           texture="assets/subnautica/textures/entities/newlavalizard.png",
           animation="assets/subnautica/animations/newlavalizard2.animation.json"),
    Import(target="lava_lizard_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="lava_lizard",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/lava_lizard.png",
           glow="assets/se/textures/entities/lava_lizardglow.png"),
    Import(target="lava_lizard_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="lava_lizard",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/lava_lizard.png"),

    # The grand reef's two large hunters. subnautica_flow and zoli2D ship both as files; se and
    # mcnautica keep both in Java. Flow's and se's crabsquids glow; zoli2D's babies wait.
    # The last three large species the roadmap still named: the Lost River's prowler, the warper
    # that teleports, and the gasopod that is harmless until you swim at its head.
    Import(target="river_prowler_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="riverprowler",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/riverprowler.geo.json",
           texture="assets/subnautica_flow/textures/entities/riverprowler.png",
           glow="assets/subnautica_flow/textures/entities/riverprowlerglow2.png",
           animation="assets/subnautica_flow/animations/riverprowler.animation.json"),
    Import(target="river_prowler_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="riverprowler",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newriverprowler.geo.json",
           texture="assets/subnautica/textures/entities/riverprowler.png",
           glow="assets/subnautica/textures/entities/riverprowlerglow.png",
           animation="assets/subnautica/animations/newriverprowler.animation.json"),
    Import(target="river_prowler_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="riverprowler",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/river_prowler.png",
           glow="assets/se/textures/entities/river_prowler_glow.png"),
    # Five bones and no animation, which is near enough a statue, but it is a body of its own and a
    # skin without one would have to be put on another donor's.
    Import(target="river_prowler_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="riverprowler",
           licence="MIT", no_glow=True,
           geo="assets/mcnautica/geo/entity/river_prowler.geo.json",
           texture="assets/mcnautica/textures/entity/river_prowler.png"),

    Import(target="warper_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="warper",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/warper.geo.json",
           texture="assets/subnautica_flow/textures/entities/warper.png", no_glow=True,
           animation="assets/subnautica_flow/animations/warper.animation.json"),
    Import(target="warper_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="warper",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/warper.png",
           glow="assets/se/textures/entities/warperglow.png"),
    Import(target="warper_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="warper",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/warper.png"),

    Import(target="gasopod_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="gasopod",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/gasopod.geo.json",
           texture="assets/subnautica_flow/textures/entities/gasopod.png",
           glow="assets/subnautica_flow/textures/entities/gasopodglow.png",
           animation="assets/subnautica_flow/animations/gasopod.animation.json"),
    Import(target="gasopod_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="gasopod",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newgasopod.geo.json",
           texture="assets/subnautica/textures/entities/gasopod.png",
           glow="assets/subnautica/textures/entities/gasopodglow.png",
           animation="assets/subnautica/animations/newgasopod.animation.json"),
    Import(target="gasopod_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="gasopod",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/gasopod.png",
           glow="assets/se/textures/entities/gasopodglow.png"),
    Import(target="gasopod_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="gasopod",
           licence="MIT", texture_only=True,
           texture="assets/mcnautica/textures/entity/gasopod.png"),

    Import(target="boneshark_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="boneshark",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/boneshark.geo.json",
           texture="assets/subnautica_flow/textures/entities/boneshark.png", no_glow=True,
           animation="assets/subnautica_flow/animations/boneshark.animation.json"),
    Import(target="boneshark_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="bonesharknew",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/bonesharknew.geo.json",
           texture="assets/subnautica/textures/entities/newboneshark.png", no_glow=True,
           animation="assets/subnautica/animations/bonesharknew.animation.json"),
    Import(target="boneshark_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="boneshark",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/boneshark.png"),
    Import(target="boneshark_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="boneshark",
           licence="MIT", texture_only=True, no_glow=True,
           texture="assets/mcnautica/textures/entity/boneshark.png"),
    Import(target="crabsquid_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="crabsquid",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/crabsquid.geo.json",
           texture="assets/subnautica_flow/textures/entities/crabsquid.png",
           glow="assets/subnautica_flow/textures/entities/glowcrabsquid.png",
           animation="assets/subnautica_flow/animations/crabsquid.animation.json"),
    Import(target="crabsquid_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="crabsquid2",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/crabsquid2.geo.json",
           texture="assets/subnautica/textures/entities/crabsquid2.png", no_glow=True,
           animation="assets/subnautica/animations/crabsquid2.animation.json"),
    Import(target="crabsquid_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="crabsquid",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/crabsquid.png",
           glow="assets/se/textures/entities/crabsquidglow.png"),
    Import(target="crabsquid_mcnautica", archive="mcnautica-1.0.0-neoforge-26.3.jar", creature="crabsquid",
           licence="MIT", texture_only=True, no_glow=True,
           texture="assets/mcnautica/textures/entity/crabsquid.png"),

    Import(target="peeper_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="peeper",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/peeper.png"),
    Import(target="peeper_ember_arctic", archive="se-1.3.2-neoforge-1.21.8.jar", creature="arcticpeeper",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/arcticpeeper.png",
           glow="assets/se/textures/entities/arcticpeeperglow.png"),
    Import(target="peeper_afterzero", archive="subanuticaafterzero.jar", creature="arcticpeeper",
           licence="Not specified", texture_only=True,
           texture="assets/subanuticaafterzero/textures/entities/arcticpeeper.png"),
    # The 1.7.10 build ships the same model with its pivots moved, so only this one is taken.
    Import(target="peeper_minenautica", archive="1.13.2 minenautica 2.0.0 pre1.jar", creature="peeper",
           licence="unrecorded", texture_only=True,
           texture="assets/minenautica/textures/entity/fish/peeper.png"),
    Import(target="peeper_belowzero", archive="Below Zero.jar", creature="peeper",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/peepernormal.png"),
    Import(target="peeper_belowzero_arctic", archive="Below Zero.jar", creature="arcticpeeper",
           licence="unrecorded", texture_only=True,
           texture="assets/subnautica/textures/peeperarctic.png",
           glow="assets/subnautica/textures/peeperarcticglow.png"),
    # The 4546B pack's peeper, which its map draws as one flat picture on a skeleton's head. It
    # was left out while that meant a model with no bones; `cut-sprite-model.py` now cuts the
    # picture into a body, a tail and two fins. The pack made it Optifine-emissive, so the
    # plain `peeper.png` is a 1x1 transparent stub and the art is all in `peeper_e.png`.
    Import(target="peeper_4546b", archive="All Files.zip", creature="peeper",
           licence="unrecorded", texture_only=True,
           texture="4546B Resource Pack/assets/minecraft/textures/creatures/peeper_e.png"),

    # The leviathans. Only donors that ship a model as a file are here, taken as they come:
    # `subnautica_flow` has five of the six species and zoli2D four. Ember's Sea Dragon, Reefback
    # Reaper, Ghost and Sea Emperor are in Java and are declared in convert-java-model.py, with
    # their skins below. The game's own meshes in `minenautica-1.0.0.jar` are not taken. zoli2D's first Sea
    # Dragon and its grown Reefback are older drafts of the two models that are.
    Import(target="reaper_leviathan_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="reaper",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/reaper.geo.json",
           texture="assets/subnautica_flow/textures/entities/reaper.png", no_glow=True,
           animation="assets/subnautica_flow/animations/reaper.animation.json"),
    Import(target="reaper_leviathan_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="newreaperleviathan",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newreaperleviathan.geo.json",
           texture="assets/subnautica/textures/entities/newreaperleviathan2.png", no_glow=True,
           animation="assets/subnautica/animations/newreaperleviathan.animation.json"),
    Import(target="ghost_leviathan_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="ghostleviathan",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/ghostleviathan.geo.json",
           texture="assets/subnautica_flow/textures/entities/ghostleviathan.png",
           glow="assets/subnautica_flow/textures/entities/ghostleviathanglow.png",
           animation="assets/subnautica_flow/animations/ghostleviathan.animation.json"),
    Import(target="ghost_leviathan_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="newghostleviathan",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newghostleviathan.geo.json",
           texture="assets/subnautica/textures/entities/newghostleviathan.png", no_glow=True,
           animation="assets/subnautica/animations/newghostleviathan.animation.json"),
    Import(target="sea_dragon_leviathan_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="seadragon",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/seadragon.geo.json",
           texture="assets/subnautica_flow/textures/entities/seadragon.png",
           glow="assets/subnautica_flow/textures/entities/seadragonglow.png",
           animation="assets/subnautica_flow/animations/seadragon.animation.json"),
    Import(target="sea_dragon_leviathan_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="newseadragon",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newseadragon.geo.json",
           texture="assets/subnautica/textures/entities/newseadragon.png", no_glow=True,
           animation="assets/subnautica/animations/newseadragon.animation.json"),
    Import(target="reefback_leviathan_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="reefback",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/reefback.geo.json",
           texture="assets/subnautica_flow/textures/entities/reefback.png", no_glow=True,
           animation="assets/subnautica_flow/animations/reefback.animation.json"),
    Import(target="reefback_leviathan_zoli", archive="zoli2D's Subnautica 0.5.1 - 1.16.5.jar", creature="newreefback",
           licence="All Rights Reserved",
           geo="assets/subnautica/geo/newreefback.geo.json",
           texture="assets/subnautica/textures/entities/newreefback.png", no_glow=True,
           animation="assets/subnautica/animations/newreefback.animation.json"),
    Import(target="sea_emperor_baby_flow", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", creature="babyseaemperor",
           licence="Academic Free License v3.0",
           geo="assets/subnautica_flow/geo/babyseaemperor.geo.json",
           texture="assets/subnautica_flow/textures/entities/babyseaemperor.png",
           glow="assets/subnautica_flow/textures/entities/glowbabyseaemperor.png",
           animation="assets/subnautica_flow/animations/babyseaemperor.animation.json"),
    # The skins of Ember's Reaper and Ghost: one for the head, and one for each place a segment
    # can take in the row behind it. Ember's renderers choose among them by the segment's index.
    Import(target="reaper_leviathan_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="reaperhead",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/reaperhead.png"),
    Import(target="reaper_leviathan_ember_segment_1", archive="se-1.3.2-neoforge-1.21.8.jar", creature="reapersegment1",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/reapersegment1.png"),
    Import(target="reaper_leviathan_ember_segment_2", archive="se-1.3.2-neoforge-1.21.8.jar", creature="reapersegment2",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/reapersegment2.png"),
    Import(target="reaper_leviathan_ember_segment_3", archive="se-1.3.2-neoforge-1.21.8.jar", creature="reapersegment3",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/reapersegment3.png"),
    Import(target="reaper_leviathan_ember_segment_4", archive="se-1.3.2-neoforge-1.21.8.jar", creature="reapersegment4",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/reapersegment4.png"),
    Import(target="reaper_leviathan_ember_segment_5", archive="se-1.3.2-neoforge-1.21.8.jar", creature="reapersegment5",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/reapersegment5.png"),
    Import(target="reaper_leviathan_ember_segment_6", archive="se-1.3.2-neoforge-1.21.8.jar", creature="reapersegment6",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/reapersegment6.png"),
    Import(target="ghost_leviathan_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="ghostleviheadnew",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/ghostleviheadnew.png"),
    Import(target="ghost_leviathan_ember_segment_1", archive="se-1.3.2-neoforge-1.21.8.jar", creature="ghostlevitail1",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/ghostlevitail1.png"),
    Import(target="ghost_leviathan_ember_segment_2", archive="se-1.3.2-neoforge-1.21.8.jar", creature="ghostlevitail2",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/ghostlevitail2.png"),
    Import(target="ghost_leviathan_ember_segment_3", archive="se-1.3.2-neoforge-1.21.8.jar", creature="ghostlevitail3",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/ghostlevitail3.png"),
    Import(target="ghost_leviathan_ember_segment_4", archive="se-1.3.2-neoforge-1.21.8.jar", creature="ghostlevitail4",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/ghostlevitail4.png"),
    Import(target="ghost_leviathan_ember_segment_5", archive="se-1.3.2-neoforge-1.21.8.jar", creature="ghostlevitail5",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/ghostlevitail5.png"),
    Import(target="ghost_leviathan_ember_segment_6", archive="se-1.3.2-neoforge-1.21.8.jar", creature="ghostlevitail6",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/ghostlevitail6.png"),
    Import(target="ghost_leviathan_ember_segment_7", archive="se-1.3.2-neoforge-1.21.8.jar", creature="ghostlevitail7",
           licence="All Rights Reserved", texture_only=True, no_glow=True,
           texture="assets/se/textures/entities/ghostlevitail7.png"),
    # The skins of the three leviathans Ember drew whole, whose models convert-java-model.py recovers.
    Import(target="sea_dragon_leviathan_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="sea_dragon",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/sea_dragon.png",
           glow="assets/se/textures/entities/sea_dragon_glow.png"),
    Import(target="reefback_leviathan_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="reefback",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/reefback.png",
           glow="assets/se/textures/entities/reefbackglow.png"),
    Import(target="sea_emperor_leviathan_ember", archive="se-1.3.2-neoforge-1.21.8.jar", creature="seaemperor",
           licence="All Rights Reserved", texture_only=True,
           texture="assets/se/textures/entities/seaemperor.png",
           glow="assets/se/textures/entities/seaemperorglow.png"),
] + [
    # A Bedrock add-on by "dinomaster", built with Addons Maker, which states no licence. Bedrock
    # entity geometry is the format GeckoLib's comes from, so its files load as they are; only
    # the layout differs, every file prefixed `sa_` and the textures in a `pamobile` folder. Its
    # rigs are jointed - twenty bones for the stalker, fifty-three for the crabsquid - but sparse in
    # cubes and small in skin, which is why it ranks high on bones and still has to be looked at.
    Import(target=f"{species}_addon", archive="subnautica addon v4.mcaddon", creature=donor_name,
           licence="unrecorded",
           geo=f"subnautica addon v4_resource_pack/models/entity/sa_{donor_name}.json",
           texture=f"subnautica addon v4_resource_pack/textures/entity/pamobile/sa_{donor_name}.png",
           animation=f"subnautica addon v4_resource_pack/animations/sa_{donor_name}.animation.json")
    for species, donor_name in (
        ("ampeel", "ampeel"), ("biter", "biter"), ("bladderfish", "bladderfish"),
        ("boneshark", "boneshark"), ("boomerang", "boomerang"), ("crabsnake", "crabsnake"),
        ("crabsquid", "crabsquid"), ("cuddlefish", "cuddlefish"), ("eyeye", "eyeye"),
        ("peeper", "peeper"), ("sandshark", "sand_shark"), ("stalker", "stalker"),
        # No species of ours yet: taken now so the model is waiting when the creature is built.
        ("gasopod", "gasopod"), ("hoopfish", "hoopfish"), ("river_prowler", "river_prowler"),
    )
] + [
    # Its blighter's geometry is its biter's, bone for bone, as in every other donor that has the
    # pair, so only the second skin is taken and the blighter is drawn on `biter_addon`.
    Import(target="blighter_addon", archive="subnautica addon v4.mcaddon", creature="blighter",
           licence="unrecorded", texture_only=True,
           texture="subnautica addon v4_resource_pack/textures/entity/pamobile/sa_blighter.png"),
]


def find(names: list[str], pattern: re.Pattern, creature: str) -> str | None:
    compiled = re.compile(pattern.pattern.format(name=re.escape(creature)), pattern.flags)
    return next((name for name in names if compiled.search(name)), None)


def archive_path(name: str) -> pathlib.Path:
    for path in RESOURCES.rglob(name):
        return path
    raise SystemExit(f"donor not found under {RESOURCES}: {name}")


def without_bones(payload: bytes, unwanted: tuple[str, ...]) -> tuple[bytes, str]:
    """Drop named bones and everything hanging off them.

    Some donors keep several versions of a body in one file and park the unused ones off to the
    side - CrashfishMod's `body_mid` and `body_small` sit sixteen blocks either way - then show
    one at a time from code. Rendered as they come, all of them appear at once and the creature
    looks like it fell apart. Naming them here drops them at import, so the file stays a
    reproducible copy of the donor's rather than something edited by hand afterwards.
    """
    document = json.loads(payload.decode("utf-8-sig"))
    geometry = document["minecraft:geometry"][0]
    doomed = set(unwanted)
    # Children name their parent, so one pass outward from the named bones catches the whole tree.
    while True:
        more = {bone["name"] for bone in geometry["bones"] if bone.get("parent") in doomed}
        if more <= doomed:
            break
        doomed |= more
    geometry["bones"] = [bone for bone in geometry["bones"] if bone["name"] not in doomed]
    return json.dumps(document, indent=2).encode("utf-8"), ", ".join(sorted(doomed))


@dataclass(frozen=True)
class BlockTexture:
    """A block texture taken from a donor, with its animation if it has one.

    Creatures need geometry, a texture and an animation together; a block needs one image, so
    these are declared apart rather than bent into `Import`. `frames` is how many stacked
    pictures the strip holds - GeckoLib has nothing to do with it, vanilla reads a `.mcmeta`
    beside the texture - and `frametime` is ticks per picture.

    `folder` is the one under `textures/`, so the same row serves a block, a screen overlay or a
    status-effect icon. They differ only in where they are looked up.
    """

    target: str
    archive: str
    name: str
    licence: str
    folder: str = "block"
    frames: int = 1
    frametime: int = 1


BLOCK_IMPORTS = [
    # The mesmer's hypnosis. subnautica_flow drew both and used neither in a way we follow: its
    # other screen, mesmered.png, is an opaque full-screen fractal that leaves nothing visible
    # and flickers hard enough to be a hazard, so it is deliberately not imported.
    BlockTexture(target="hypnosis", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", folder="gui",
                 name="assets/subnautica_flow/textures/screens/mesmer.png",
                 licence="Academic Free License v3.0"),
    BlockTexture(target="hypnosis", archive="subnautica_flow-1.3.0-forge-1.20.1.jar", folder="mob_effect",
                 name="assets/subnautica_flow/textures/mob_effect/mesmer.png",
                 licence="Academic Free License v3.0"),

    # Both halves of the gateway come from one donor, so they match and carry one licence.
    BlockTexture(target="precursor_gateway_frame", archive="mcnautica-1.0.0-neoforge-26.3.jar",
                 name="assets/mcnautica/textures/block/precursor_alloy.png", licence="MIT"),
    BlockTexture(target="precursor_gateway", archive="mcnautica-1.0.0-neoforge-26.3.jar",
                 name="assets/mcnautica/textures/block/precursor_portal.png", licence="MIT",
                 frames=32, frametime=2),
]


def take_block(entry: BlockTexture) -> None:
    with zipfile.ZipFile(archive_path(entry.archive)) as archive:
        payload = archive.read(entry.name)
    out = ASSETS / f"textures/{entry.folder}/{entry.target}.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_bytes(payload)
    wrote = ["texture"]
    if entry.frames > 1:
        meta = {"animation": {"frametime": entry.frametime}}
        out.with_suffix(".png.mcmeta").write_text(json.dumps(meta, indent=2) + "\n", encoding="utf-8")
        wrote.append(f"an animation of {entry.frames} frames at {entry.frametime} ticks each")
    print(f"{entry.target}  <- {entry.archive}  [{entry.licence}]")
    print(f"    took: {', '.join(wrote)}")


def take(entry: Import) -> None:
    path = archive_path(entry.archive)
    with zipfile.ZipFile(path) as bundle:
        names = bundle.namelist()
        geo = entry.geo or find(names, GEOMETRY, entry.creature)
        texture = entry.texture or find(names, TEXTURE, entry.creature)
        glow = None if entry.no_glow else entry.glow or find(names, GLOW, entry.creature)
        animation = entry.animation or find(names, ANIMATION, entry.creature)
        if entry.texture_only:
            geo = animation = None
        elif not geo:
            raise SystemExit(f"{entry.archive} has no geometry for {entry.creature}")
        if not texture:
            raise SystemExit(f"{entry.archive} has no texture for {entry.creature}")

        (ASSETS / "geo/entity").mkdir(parents=True, exist_ok=True)
        (ASSETS / "textures/entity").mkdir(parents=True, exist_ok=True)
        (ASSETS / "animations/entity").mkdir(parents=True, exist_ok=True)

        wrote = []
        if geo:
            payload = bundle.read(geo)
            if entry.hide:
                payload, dropped = without_bones(payload, entry.hide)
                wrote.append(f"geometry ({describe_geometry(payload)}), dropping {dropped}")
            else:
                wrote.append(f"geometry ({describe_geometry(payload)})")
            (ASSETS / f"geo/entity/{entry.target}.geo.json").write_bytes(payload)

        if texture:
            with bundle.open(texture) as source, open(ASSETS / f"textures/entity/{entry.target}.png", "wb") as out:
                shutil.copyfileobj(source, out)
            wrote.append("texture")
        if glow:
            # FaunaVariant.glow looks for exactly this suffix; any other name and the emissive map
            # is simply never found, with nothing in the log to say so.
            with bundle.open(glow) as source, open(ASSETS / f"textures/entity/{entry.target}_glowmask.png", "wb") as out:
                shutil.copyfileobj(source, out)
            wrote.append("glow map")
        animations: list[str] = []
        if animation:
            payload = bundle.read(animation)
            (ASSETS / f"animations/entity/{entry.target}.animation.json").write_bytes(payload)
            animations = list((json.loads(payload.decode("utf-8-sig")).get("animations") or {}).keys())
            wrote.append("animation")
        elif geo:
            # A model with no animation file still has one asked for: GeckoLib derives the path
            # from the model's name and fails the render when it is missing. A donor that animates
            # in code rather than in data gets a still loop here, the same as a converted one does,
            # so the creature appears rather than vanishing with a stack trace.
            still = {"format_version": "1.8.0",
                     "animations": {f"animation.{entry.target}.swim": {"loop": True, "animation_length": 1.0}}}
            (ASSETS / f"animations/entity/{entry.target}.animation.json").write_text(
                json.dumps(still, indent=2) + "\n", encoding="utf-8")
            wrote.append("a still pose, since the donor shipped no animation")

    print(f"{entry.target}  <- {entry.archive}  [{entry.licence}]")
    print(f"    took: {', '.join(wrote)}")
    if animations:
        print(f"    animation names: {', '.join(animations)}")


def describe_geometry(payload: bytes) -> str:
    data = json.loads(payload.decode("utf-8-sig"))
    geometry = data["minecraft:geometry"][0]
    bones = [bone["name"] for bone in geometry.get("bones") or []]
    return f"{len(bones)} bones: {', '.join(bones)}"


@dataclass(frozen=True)
class Worn:
    """A 4546B creature, taken the way the map drew it: item models on an invisible humanoid.

    The map has no entity models. Its creatures are diamond pickaxes, one damage value each, whose
    models the pack swaps by vanilla's damage overrides, and MythicMobs puts them on a zombie or a
    skeleton that LibsDisguises shows in a guardian's place. The pack blanks the host's own skin.
    Every row here comes off a creature's `Equipment:` line in `MythicMobs/Mobs` - `:4` is the
    helmet, `:0` the main hand, `:5` the off hand - and the client draws the parts through the
    same head and hand layers, on the same body pose, as the map's client did.

    `length` is how long the drawn animal is made, in blocks: the length the species is drawn at
    by the other donors' variants, so that a comparison compares models rather than scales.
    """

    target: str
    host: str
    length: float
    parts: tuple[tuple[str, str], ...]


WORN_ARCHIVE = "All Files.zip"
WORN_PACK = "4546B Resource Pack/assets/minecraft/"
WORN_LICENCE = "unrecorded"

WORN_IMPORTS = [
    Worn("bladderfish_4546b", "skeleton", 0.5, (("head", "bladderfish"),)),
    Worn("boomerang_4546b", "skeleton", 0.5, (("head", "boomerang"),)),
    Worn("holefish_4546b", "skeleton", 0.8, (("head", "holefish"),)),
    Worn("hoverfish_4546b", "skeleton", 0.6, (("head", "hoverfish"),)),
    Worn("eyeye_4546b", "skeleton", 0.4, (("head", "eyeye"),)),
    Worn("stalker_4546b", "zombie", 4.0, (("head", "stalker_body"), ("mainhand", "stalker_head"))),
    Worn("ampeel_4546b", "zombie", 15.0, (("mainhand", "ampeel_body"), ("head", "ampeel_head"))),
    Worn("sandshark_4546b", "zombie", 4.5, (("mainhand", "sandshark_body"), ("head", "sandshark_head"))),
    Worn("crabsnake_4546b", "zombie", 25.0, (("head", "crabsnake"),)),
    # Held in the hand on the map, though its model only says how to sit on a head; in the hand it
    # takes no transform at all, which is how the map drew it too.
    Worn("mesmer_4546b", "zombie", 1.5, (("mainhand", "mesmer"),)),
    Worn("bleeder_4546b", "zombie", 0.25, (("mainhand", "bleeder"),)),
    Worn("rockgrub_4546b", "zombie", 0.2, (("mainhand", "rockgrub"),)),
    Worn("crashfish_4546b", "zombie", 0.7, (("mainhand", "crashfish"),)),
    Worn("biter_4546b", "zombie", 1.5, (("head", "biter"),)),
    Worn("blighter_4546b", "zombie", 1.5, (("head", "blighter"),)),
    # The map made both crawlers spiders disguised as players: the body worn as a helmet and the
    # legs held in either hand, swung by the walk. The skeleton has a player's pivots and pose.
    Worn("cave_crawler_4546b", "skeleton", 1.0,
         (("head", "cave_crawler_body"), ("mainhand", "cave_crawler_legs"), ("offhand", "cave_crawler_legs"))),
    Worn("blood_crawler_4546b", "skeleton", 2.0,
         (("head", "blood_crawler_body"), ("mainhand", "blood_crawler_legs"), ("offhand", "blood_crawler_legs"))),
    # The larva's length is an estimate: the wiki's size table has none for it.
    Worn("lava_larva_4546b", "zombie", 1.0, (("mainhand", "lava_larva"),)),
    Worn("lava_lizard_4546b", "zombie", 5.0, (("mainhand", "lavalizard_body"), ("head", "lavalizard_head"))),
    Worn("boneshark_4546b", "zombie", 7.0, (("mainhand", "boneshark_body"), ("head", "boneshark_head"))),
    # The map's item is crabsquid_leg in either hand; the model it draws is crabsquid_legs.
    Worn("crabsquid_4546b", "zombie", 15.0, (("head", "crabsquid_top"), ("mainhand", "crabsquid_legs"), ("offhand", "crabsquid_legs"))),
    # The leviathans, which the map drew on a giant: its body in the off hand and its head in the
    # main hand, or all of it in one. The host here is the zombie every other row uses; the length
    # says how big it is drawn. The Sea Treader is the one species only this pack has as a file.
    Worn("reaper_leviathan_4546b", "zombie", 55.0, (("offhand", "reaper_body"), ("mainhand", "reaper_head"))),
    Worn("sea_dragon_leviathan_4546b", "zombie", 112.0, (("offhand", "sea_dragon_body"), ("mainhand", "sea_dragon_head"))),
    Worn("reefback_leviathan_4546b", "zombie", 70.0, (("mainhand", "reefback"),)),
    Worn("sea_treader_leviathan_4546b", "zombie", 20.0, (("mainhand", "sea_treader"),)),
    Worn("sea_emperor_leviathan_4546b", "zombie", 180.0, (("mainhand", "sea_emperor_body"), ("offhand", "sea_emperor_head"))),
]

# Which face of a zero-thickness element looks out the other way, and which texture axis turns
# over when it does: seen from behind, a picture is the same picture mirrored, so the copy on the
# back face has its UVs swapped along the axis that runs across the view.
OPPOSITE_FACE = {"east": ("west", "u"), "west": ("east", "u"), "north": ("south", "u"),
                 "south": ("north", "u"), "up": ("down", "v"), "down": ("up", "v")}
FLAT = 0.01


def is_blank(payload: bytes) -> bool:
    """Whether a texture draws nothing: the pack's stand-in where the art is all in the `_e` twin."""
    import io

    from PIL import Image

    image = Image.open(io.BytesIO(payload)).convert("RGBA")
    return image.getchannel("A").getbbox() is None


def is_card(elements: list[dict]) -> bool:
    """A creature drawn as pictures on planes, every element flat along one axis."""
    return all(any(abs(e["to"][i] - e["from"][i]) < FLAT for i in range(3)) for e in elements)


def worn_textures(bundle: zipfile.ZipFile, model: dict, card: bool) -> tuple[dict, dict]:
    """Decide, per texture key, what is drawn lit by the world and what is drawn at full light.

    The pack draws a texture's `_e` twin at full brightness on top of it, Optifine's emissive
    layer, and blanks the base where the whole part glows. That is kept for solid creatures. A
    card is the exception: it was drawn entirely in the emissive layer, and the peeper settled
    that such a picture is drawn lit like everything else, so its twin becomes its base.
    """
    names = set(bundle.namelist())
    base: dict[str, str | None] = {}
    glow: dict[str, str | None] = {}
    for key, path in model["textures"].items():
        if "invisible" in path:
            base[key] = glow[key] = None
            continue
        twin = f"{path}_e" if f"{WORN_PACK}textures/{path}_e.png" in names else None
        blank = is_blank(bundle.read(f"{WORN_PACK}textures/{path}.png"))
        if card:
            base[key], glow[key] = (twin if blank else path), None
        else:
            base[key], glow[key] = (None if blank else path), twin
    return base, glow


def mirror_backs(elements: list[dict], base: dict) -> None:
    """Give a flat element's empty back face the picture on its front, mirrored.

    The map left the back of every card transparent, so a fish seen from its other side was not
    there at all. A face whose texture is set but drawn nothing is treated as missing.
    """
    for element in elements:
        for axis, (low, high) in enumerate((("west", "east"), ("down", "up"), ("north", "south"))):
            if abs(element["to"][axis] - element["from"][axis]) >= FLAT:
                continue
            faces = element["faces"]
            for front, back in ((low, high), (high, low)):
                shown = faces.get(front)
                hidden = faces.get(back)
                if not shown or "rotation" in shown or base.get(shown["texture"][1:]) is None:
                    continue
                if hidden and base.get(hidden["texture"][1:]) is not None:
                    continue
                u1, v1, u2, v2 = shown["uv"]
                flipped = [u2, v1, u1, v2] if OPPOSITE_FACE[front][1] == "u" else [u1, v2, u2, v1]
                faces[back] = {"uv": flipped, "texture": shown["texture"]}


def worn_model(model: dict, textures: dict, prefix: str) -> dict | None:
    """The model with only the faces that draw something in this pass, textures in our namespace."""
    elements = []
    for element in model["elements"]:
        faces = {side: dict(face) for side, face in element["faces"].items() if textures.get(face["texture"][1:])}
        if faces:
            kept = {key: value for key, value in element.items() if key in ("from", "to", "rotation", "shade")}
            kept["faces"] = faces
            elements.append(kept)
    if not elements:
        return None
    used = sorted({face["texture"][1:] for element in elements for face in element["faces"].values()})
    remapped = {key: f"subnautica:{prefix}/{pathlib.PurePosixPath(textures[key]).name}" for key in used}
    remapped["particle"] = remapped[used[0]]
    return {"textures": remapped, "elements": elements, "display": model.get("display", {})}


def take_worn(entry: Worn) -> None:
    folder = "creature_4546b"
    with zipfile.ZipFile(archive_path(WORN_ARCHIVE)) as bundle:
        (ASSETS / f"models/{folder}").mkdir(parents=True, exist_ok=True)
        (ASSETS / f"textures/{folder}").mkdir(parents=True, exist_ok=True)
        (ASSETS / "dress").mkdir(parents=True, exist_ok=True)
        parts = []
        notes = []
        for slot, name in entry.parts:
            model = json.loads(bundle.read(f"{WORN_PACK}models/creatures/{name}.json").decode("utf-8-sig"))
            card = is_card(model["elements"])
            base, glow = worn_textures(bundle, model, card)
            if card:
                mirror_backs(model["elements"], base)
            part = {"slot": slot}
            for suffix, textures in (("", base), ("_glow", glow)):
                written = worn_model(model, textures, folder)
                if written is None:
                    continue
                (ASSETS / f"models/{folder}/{name}{suffix}.json").write_text(json.dumps(written, indent=2) + "\n", encoding="utf-8")
                for texture in {path for path in textures.values() if path}:
                    stem = pathlib.PurePosixPath(texture).name
                    (ASSETS / f"textures/{folder}/{stem}.png").write_bytes(bundle.read(f"{WORN_PACK}textures/{texture}.png"))
                    meta = f"{WORN_PACK}textures/{texture}.png.mcmeta"
                    if meta in bundle.namelist():
                        (ASSETS / f"textures/{folder}/{stem}.png.mcmeta").write_bytes(bundle.read(meta))
                # A part may have no lit pass at all: the eyeye glows entirely, as the map drew it.
                part["glow" if suffix else "model"] = f"subnautica:{folder}/{name}{suffix}"
            parts.append(part)
            notes.append(f"{name} in the {slot} slot ({len(model['elements'])} elements"
                         f"{', a card' if card else ''}{', glowing parts' if 'glow' in part else ''})")
        dress = {"host": entry.host, "length": entry.length, "parts": parts}
        (ASSETS / f"dress/{entry.target}.json").write_text(json.dumps(dress, indent=2) + "\n", encoding="utf-8")
    print(f"{entry.target}  <- {WORN_ARCHIVE}, on a {entry.host}  [{WORN_LICENCE}]")
    for note in notes:
        print(f"    {note}")


def main() -> None:
    for entry in BLOCK_IMPORTS:
        take_block(entry)
    for entry in IMPORTS:
        take(entry)
    for entry in WORN_IMPORTS:
        take_worn(entry)


if __name__ == "__main__":
    main()
