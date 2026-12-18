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

from javamodel import bounds, read_animations, read_model, rotated_extent, write_animations, write_geometry  # noqa: E402
from javamodel import procedural  # noqa: E402

SOURCES = Path(__file__).resolve().parents[2] / "Resources" / "Mods Source Code"
ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/subnautica"


@dataclass
class Conversion:
    """One model taken from one donor, under the licence named here."""

    target: str
    donor: str
    licence: str
    model: str
    animations: str = ""  # the donor's keyframe animations, where it has any
    note: str = ""


CONVERSIONS = [
    # Ember's leviathans. Three are one model each; the Sea Emperor's is also its baby's and its
    # juvenile's, drawn smaller by their renderers. The Reaper and the Ghost are a head and one
    # segment model that Ember repeats behind it, so each is two rows, and Trail lays them out.
    Conversion("reaper_leviathan_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/Modelreaper.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/reaperAnimation.java"),
    Conversion("reaper_leviathan_ember_segment", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/Modelreapersegments.java"),
    Conversion("ghost_leviathan_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/Modelghostleviathanhead.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/ghostleviathanheadAnimation.java"),
    Conversion("ghost_leviathan_ember_segment", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/Modelghostleviathantail.java"),
    Conversion("sea_dragon_leviathan_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelSeaDragon.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/SeaDragonAnimation.java"),
    Conversion("reefback_leviathan_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/Modelreefbackleviathan.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/reefbackleviathanAnimation.java"),
    Conversion("sea_emperor_leviathan_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelSeaEmperor.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/SeaEmperorAnimation.java"),
    Conversion("peeper_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelPeeper.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/PeeperAnimation.java"),
    # PeeperVariant applies the donor renderer's 1.2 scale to preserve the original box UVs.
    Conversion("peeper_ember_arctic", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelArcticPeeper.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/ArcticPeeperAnimation.java"),
    Conversion("peeper_afterzero", "subanuticaafterzero", "Not specified",
               "subnautica-after-zero-26.1.2/src/net/mcreator/subanuticaafterzero/client/model/Modelarctic_peeper.java",
               animations="subnautica-after-zero-26.1.2/src/net/mcreator/subanuticaafterzero/client/model/animations/arctic_peeperAnimation.java"),
    # Its arctic peeper is the same model to the cube, so the arctic texture wears this one.
    Conversion("peeper_belowzero", "Below Zero", "unrecorded",
               "below-zero-1.15.2/src/net/mcreator/subnautica/entity/PeeperEntity.java",
               note="shared with the arctic texture; animates procedurally, now sampled into keyframes"),
    # The 1.7.10 build has the same fish with its pivots moved, so it is not taken twice.
    # PeeperVariant applies the donor renderer's half scale to preserve the original box UVs.
    Conversion("peeper_minenautica", "Minenautica", "unrecorded",
               "minenautica-1.13.2/src/viperfish2000/minenautica/client/model/ModelPeeper.java",
               note="animates procedurally in setRotationAngles, now sampled into keyframes"),

    # The bleeder. Three donors keep its model in Java; subnautica_flow ships a file instead and
    # is imported rather than converted.
    Conversion("bleeder_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelBleeder.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/BleederAnimation.java"),
    Conversion("bleeder_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/BleederModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/BleederAnims.java"),
    Conversion("bleeder_belowzero", "Below Zero", "unrecorded",
               "below-zero-1.15.2/src/net/mcreator/subnautica/entity/BleederEntity.java",
               note="animates procedurally, now sampled into keyframes"),

    # The crashfish. Two donors keep its model in Java; three shipped files and are imported.
    Conversion("crashfish_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcreator/mcnautica/client/model/Modelcrashfish.java",
               note="animates procedurally, now sampled into keyframes"),
    Conversion("crashfish_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelCrashfish.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/CrashfishAnimation.java"),
    Conversion("stalker_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelStalker.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/StalkerAnimation.java"),
    Conversion("stalker_minenautica", "Minenautica", "unrecorded",
               "minenautica-1.13.2/src/viperfish2000/minenautica/client/model/ModelStalker.java",
               note="its renderer scales by 1.5; here it is normalised with the other stalkers instead"),
    Conversion("bladderfish_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelBladderFish.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/BladderFishAnimation.java"),
    Conversion("bladderfish_afterzero", "Subnautica After Zero", "Not specified",
               "subnautica-after-zero-26.1.2/src/net/mcreator/subanuticaafterzero/client/model/Modelbladderfish.java"),
    Conversion("bladderfish_minenautica", "Minenautica", "Not specified",
               "minenautica-1.13.2/src/viperfish2000/minenautica/client/model/ModelBladderfish.java"),
    Conversion("hoverfish_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/Modelhoverfish.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/hoverfishAnimation.java"),
    Conversion("hoverfish_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/HoverfishModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/HoverfishAnims.java"),
    Conversion("rockgrub_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelRockgrub.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/RockgrubAnimation.java"),
    Conversion("rockgrub_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/RockgrubModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/RockgrubAnims.java"),
    Conversion("cuddlefish_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelCuddlefish.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/CuddlefishAnimation.java"),
    Conversion("cuddlefish_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/CuddlefishModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/CuddlefishAnims.java"),
    Conversion("river_prowler_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelRiverProwler.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/RiverProwlerAnimation.java"),
    Conversion("warper_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/Modelwarper.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/warperAnimation.java"),
    Conversion("warper_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/WarperModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/WarperAnims.java"),
    Conversion("gasopod_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/Modelgasopod.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/gasopodAnimation.java"),
    Conversion("gasopod_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/GasopodModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/GasopodAnims.java"),
    Conversion("sandshark_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/Modelsandshark.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/sandsharkAnimation.java"),
    Conversion("sandshark_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/SandSharkModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/SandSharkAnims.java"),
    Conversion("crabsnake_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/CrabsnakeModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/CrabsnakeAnims.java"),
    Conversion("mesmer_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelMesmer.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/MesmerAnimation.java"),
    Conversion("mesmer_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/MesmerModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/MesmerAnims.java"),
    Conversion("ampeel_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelAmpeel.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/AmpeelAnimation.java"),
    Conversion("ampeel_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/AmpeelModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/AmpeelAnims.java"),

    # The rest of the common small fish. zoli2D's models here are the first taken from that
    # donor's Java rather than its files: they sit as inner classes of its renderers, one bone
    # each, and the only motion they compute is the head turning to look, which is not a swim.
    Conversion("boomerang_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelBoomerang.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/BoomerangAnimation.java"),
    Conversion("boomerang_afterzero", "Subnautica After Zero", "Not specified",
               "subnautica-after-zero-26.1.2/src/net/mcreator/subanuticaafterzero/client/model/ModelBoomerangfish.java",
               animations="subnautica-after-zero-26.1.2/src/net/mcreator/subanuticaafterzero/client/model/animations/BoomerangfishAnimation.java"),
    Conversion("boomerang_minenautica", "Minenautica", "unrecorded",
               "minenautica-1.13.2/src/viperfish2000/minenautica/client/model/ModelBoomerang.java",
               note="animates procedurally, now sampled into keyframes"),
    Conversion("boomerang_belowzero", "Below Zero", "unrecorded",
               "below-zero-1.15.2/src/net/mcreator/subnautica/entity/BoomerangEntity.java",
               note="one bone, and its setupAnim is empty: a still pose"),
    Conversion("boomerang_zoli", "zoli2D's Subnautica", "All Rights Reserved",
               "zoli2d-subnautica-1.16.5/src/net/mcreator/subnautica/entity/renderer/BoomerangRenderer.java",
               note="one bone; it only turns its head, so it holds a still pose"),
    Conversion("holefish_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelHolefish.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/HolefishAnimation.java"),
    Conversion("holefish_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/HolefishModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/HolefishAnims.java"),
    Conversion("holefish_minenautica", "Minenautica", "unrecorded",
               "minenautica-1.13.2/src/viperfish2000/minenautica/client/model/ModelHolefish.java",
               note="animates procedurally, now sampled into keyframes"),
    Conversion("holefish_belowzero", "Below Zero", "unrecorded",
               "below-zero-1.15.2/src/net/mcreator/subnautica/entity/HoleFishEntity.java",
               note="animates procedurally, now sampled into keyframes"),
    Conversion("holefish_zoli", "zoli2D's Subnautica", "All Rights Reserved",
               "zoli2d-subnautica-1.16.5/src/net/mcreator/subnautica/entity/renderer/HolefishRenderer.java",
               note="one bone; it only turns its head, so it holds a still pose"),
    Conversion("reginald_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelReginald.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/ReginaldAnimation.java"),
    Conversion("reginald_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/ReginaldModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/ReginaldAnims.java"),
    Conversion("reginald_minenautica", "Minenautica", "unrecorded",
               "minenautica-1.13.2/src/viperfish2000/minenautica/client/model/ModelReginald.java",
               note="animates procedurally, now sampled into keyframes"),
    Conversion("reginald_zoli", "zoli2D's Subnautica", "All Rights Reserved",
               "zoli2d-subnautica-1.16.5/src/net/mcreator/subnautica/entity/renderer/ReginaldRenderer.java",
               note="one bone; it only turns its head, so it holds a still pose"),
    # se drew no animation for its eyeye at all, unlike every other fish in this batch.
    Conversion("eyeye_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelEyeye.java",
               note="se ships no animation class for it: a still pose"),
    Conversion("eyeye_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/EyeyeModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/EyeyeAnims.java"),
    # Below Zero's eyeye is nearly Minenautica's - three boxes, two of them the same size - but
    # laid out differently and drawn against another UV map, so it is a model of its own.
    Conversion("eyeye_minenautica", "Minenautica", "unrecorded",
               "minenautica-1.13.2/src/viperfish2000/minenautica/client/model/ModelEyeye.java"),
    Conversion("eyeye_belowzero", "Below Zero", "unrecorded",
               "below-zero-1.15.2/src/net/mcreator/subnautica/entity/EyeyeEntity.java"),
    Conversion("eyeye_zoli", "zoli2D's Subnautica", "All Rights Reserved",
               "zoli2d-subnautica-1.16.5/src/net/mcreator/subnautica/entity/renderer/EyeyeRenderer.java",
               note="one bone; it only turns its head, so it holds a still pose"),

    # The biter's body, which is the blighter's too in every donor that drew both: the blighter
    # variants wear these geometries with their own donor's blighter texture, and nothing is
    # converted twice. mcnautica's BlighterModel is BiterModel to the box, and its two animation
    # classes are the same file with the name changed.
    Conversion("biter_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelBiter.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/BiterAnimation.java",
               note="its blighter renderer bakes this same model"),
    Conversion("biter_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/BiterModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/BiterAnims.java",
               note="BlighterModel is the same boxes"),
    Conversion("biter_belowzero", "Below Zero", "unrecorded",
               "below-zero-1.15.2/src/net/mcreator/subnautica/entity/BiterEntity.java",
               note="the class is ModelBiterBlighter, one body for both"),
    Conversion("biter_zoli", "zoli2D's Subnautica", "All Rights Reserved",
               "zoli2d-subnautica-1.16.5/src/net/mcreator/subnautica/entity/renderer/BiterRenderer.java",
               note="its BlighterRenderer holds the same Modelbiter class"),

    # The crawlers, which walk rather than swim. subnautica_flow and zoli2D ship files instead.
    Conversion("cave_crawler_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelCaveCrawler.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/CaveCrawlerAnimation.java"),
    Conversion("cave_crawler_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/CaveCrawlerModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/CaveCrawlerAnims.java"),
    Conversion("cave_crawler_belowzero", "Below Zero", "unrecorded",
               "below-zero-1.15.2/src/net/mcreator/subnautica/entity/CaveCrawlerEntity.java"),
    Conversion("blood_crawler_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelBloodCrawler.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/BloodCrawlerAnimation.java"),
    Conversion("blood_crawler_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/BloodCrawlerModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/BloodCrawlerAnims.java"),
    Conversion("blood_crawler_belowzero", "Below Zero", "unrecorded",
               "below-zero-1.15.2/src/net/mcreator/subnautica/entity/BloodCrawlerEntity.java"),

    # The lava zone's pair. subnautica_flow ships both as files and zoli2D the lizard.
    Conversion("lava_larva_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelLavaLarva.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/LavaLarvaAnimation.java"),
    Conversion("lava_larva_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/LavaLarvaModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/LavaLarvaAnims.java"),
    Conversion("lava_lizard_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelLavaLizard.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/LavaLizardAnimation.java",
               note="its renderer scales it by 1.2, which the length fit makes moot"),
    Conversion("lava_lizard_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/LavaLizardModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/LavaLizardAnims.java"),

    # The grand reef's two large hunters. mcnautica has an older MCreator crabsquid beside its own;
    # the one taken is the one its renderer draws.
    Conversion("boneshark_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelBoneshark.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/BonesharkAnimation.java"),
    Conversion("boneshark_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/fauna/BonesharkModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/fauna/BonesharkAnims.java"),
    Conversion("crabsquid_ember", "se (Subnautica Ember)", "All Rights Reserved",
               "se-1.21.8/src/net/mcreator/se/client/model/ModelCrabsquid.java",
               animations="se-1.21.8/src/net/mcreator/se/client/model/animations/CrabsquidAnimation.java"),
    Conversion("crabsquid_mcnautica", "mcnautica", "MIT",
               "mcnautica-26.3/src/net/mcnautica/client/model/CrabsquidModel.java",
               animations="mcnautica-26.3/src/net/mcnautica/client/model/CrabsquidAnims.java"),
]

def still_pose(target):
    """A do-nothing loop, for a donor that has no animation of any kind.

    Two kinds of donor used to end up here. The ones that animate in code, with trigonometry
    inside `setRotationAngles`, are now sampled into keyframes by `javamodel.procedural`, so they
    move. What is left is the donor that genuinely never moves its model - Below Zero's bleeder
    assigns no rotation at all - and for those this is the honest answer rather than a movement
    invented here. GeckoLib asks for the file either way.
    """
    return {"format_version": "1.8.0",
            "animations": {f"animation.{target}.swim": {"loop": True, "animation_length": 1.0}}}


def convert(entry, quiet=False):
    path = SOURCES / entry.model
    if not path.exists():
        raise SystemExit(f"{entry.target}: no source at {path}")
    model = read_model(path)
    path_geo = ASSETS / f"geo/entity/{entry.target}.geo.json"
    write_geometry(model, entry.target, path_geo)

    import json
    path_out = ASSETS / f"animations/entity/{entry.target}.animation.json"
    animations = read_animations(SOURCES / entry.animations) if entry.animations else []
    baked = False
    if not animations:
        # No keyframes to read, so look for a curve to sample instead.
        note = (lambda _line: None) if quiet else print
        animations = procedural.read(path.read_text(encoding="utf-8", errors="replace"), "swim", note)
        baked = bool(animations)
    if animations:
        write_animations(animations, entry.target, path_out)
    else:
        path_out.parent.mkdir(parents=True, exist_ok=True)
        path_out.write_text(json.dumps(still_pose(entry.target), indent=2) + "\n", encoding="utf-8")

    if not quiet:
        extent = bounds(model)
        print(f"{entry.target}  <- {entry.donor}  [{entry.licence}]")
        print(f"    {len(model.bones)} bones, {model.cube_count()} cubes, texture "
              f"{model.texture_width}x{model.texture_height}, "
              f"extent {extent[0]} to {extent[1]}")
        span = rotated_extent(json.loads(path_geo.read_text(encoding="utf-8")))
        if span:
            # Read a render scale off this line, not off the extent above: that one adds up cube
            # corners where they are stated and ignores the bone that turns them elsewhere.
            print(f"    turned, it spans {span[0]} x {span[1]} x {span[2]}")
        if animations:
            kind = "baked from the donor's trigonometry" if baked else "read as keyframes"
            print(f"    animations ({kind}): " + ", ".join(
                f"{a.name} ({round(a.length, 3)}s, {a.keyframe_count()} keyframes)" for a in animations))
        else:
            print("    animations: the donor has none at all - a still pose was written")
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
