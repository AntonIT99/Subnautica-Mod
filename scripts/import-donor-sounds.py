#!/usr/bin/env python3
"""Copy the sounds this mod plays out of the donor archives that hold them.

    python scripts/import-donor-sounds.py

The same idea as ``import-donor-item-textures.py``: one row per sound, with the archive and the
path inside it, so the provenance of an ogg is in the repository rather than in somebody's memory.
``docs/equipment.md`` S5 says which event each one is wired to.

It also prints each file's channel count, which matters more than it looks: Minecraft only
attenuates a **mono** sound with distance. A stereo file plays at full volume wherever the listener
is, which is right for a PDA voice line and wrong for a seaglide two hundred blocks away.
"""

from __future__ import annotations

import argparse
import pathlib
import struct
import sys
import zipfile

RESOURCES = pathlib.Path(__file__).resolve().parent.parent.parent / "Resources"
SOUNDS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/subnautica/sounds"

AFTERZERO = "Mods/subanuticaafterzero.jar"
SE = "Mods/se-1.3.2-neoforge-1.21.8.jar"
PACK_4546B = "Resource Packs and Maps/All Files.zip"
CREATURES = "4546B Resource Pack/assets/minecraft/sounds/creatures/"

# The 4546B pack records each animal twice: close to, and heard from far off. The far takes are
# quieter and duller, which is what makes the pair worth having - a creature can be audible across
# a reef without being as present as one at arm's length. Where a species has several takes they
# are variants of one event, chosen per call, so a long dive beside a stalker does not loop.
#
# The suffixes are the pack's own. A species with one take has it alone, written "" here.
VOICES = [
    ("ampeel", "ampeel", ["a", "b", "c"]),
    ("biter", "biter", ["a", "b", "c"]),
    ("blighter", "blighter", ["a", "b", "c", "d"]),
    ("blood_crawler", "blood_crawler", ["a", "b"]),
    ("boneshark", "boneshark", ["a", "b", "c", "d"]),
    ("cave_crawler", "cave_crawler", ["a"]),
    ("crabsquid", "crabsquid", ["a", "b", "c"]),
    ("crashfish", "crashfish", ["a", "b"]),
    ("lava_larva", "lava_larva", ["a"]),
    ("lava_lizard", "lava_lizard", ["a", "b", "c"]),
    ("sandshark", "sandshark", ["a", "b", "c"]),
    ("stalker", "stalker", ["a", "b", "c"]),
    # The five leviathans the pack recorded near and far. Its ghost leviathan is filed under the
    # species' older name, ghostray, and its reefback has an unsuffixed take beside its "a".
    ("ghost_leviathan", "ghostray", ["a", "b", "c"]),
    ("reaper_leviathan", "reaper", ["a", "b", "c"]),
    ("reefback_leviathan", "reefback", ["", "a"]),
    ("sea_dragon_leviathan", "sea_dragon", ["a", "b", "c", "d"]),
    # Two takes and not three: the pack's sea_treader_c.ogg is an MP3 with an .ogg name - it
    # begins ff fb and not OggS - which Minecraft cannot play. Its distant partner is a real Ogg
    # and is left behind with it, since a far take with no near one has nothing to be far for.
    ("sea_treader_leviathan", "sea_treader", ["a", "b"]),
]


# What an animal does, as against what it says: the pack recorded these against a moment rather
# than against a timer, so each one is wired to the piece of behaviour that fires it.
#
# Spelled out one file at a time rather than expanded from a table like the voices, because the
# shapes do not repeat: the bleeder's bite and the crashfish's blast were recorded once with no
# far take at all, the crabsnake has one close growl against four distant ones, and the lava
# lizard's far take puts the word "distant" in a different place from everybody else's.
EVENTS = [
    ("ampeel/discharge", "ampeel_electricity"),
    ("ampeel/discharge_distant", "ampeel_electricity_distant"),
    ("bleeder/bite", "bleeder_bite"),
    ("blood_crawler/hit", "blood_crawler_hit"),
    ("blood_crawler/hit_distant", "blood_crawler_hit_distant"),
    ("crabsnake/growl", "crabsnake_growl_close"),
    ("crabsnake/growl_distant", "crabsnake_growl_distant"),
    ("crabsnake/growl_distant_a", "crabsnake_growl_distant_a"),
    ("crabsnake/growl_distant_b", "crabsnake_growl_distant_b"),
    ("crabsnake/growl_distant_c", "crabsnake_growl_distant_c"),
    ("crabsquid/emp", "crabsquid_emp"),
    ("crashfish/boom", "crashfish_boom"),
    # No distant step: a footstep is played at vanilla's step volume, which carries about two
    # blocks, so the pack's far takes have nothing to be far for and are left in the archive.
    ("crawler/step", "crawler_step"),
    ("crawler/step_a", "crawler_step_a"),
    ("crawler/step_b", "crawler_step_b"),
    ("crawler/step_c", "crawler_step_c"),
    ("lava_lizard/fire", "lava_lizard_fire"),
    ("lava_lizard/fire_distant", "lava_lizard_distant_fire"),
    ("mesmer/attack", "mesmer_attack"),
    ("mesmer/attack_distant", "mesmer_attack_distant"),
    # The pack recorded the Reaper's grab as its own event, which is the moment it is for.
    ("reaper_leviathan/grab", "reaper_grab"),
    ("reaper_leviathan/grab_distant", "reaper_grab_distant"),
    # A sea treader's step, unlike a crawler's, has a far take and wants one: the animal is
    # twenty metres tall and the game's herds are heard coming.
    ("sea_treader_leviathan/step", "sea_treader_step"),
    ("sea_treader_leviathan/step_distant", "sea_treader_step_distant"),
]


def event_rows() -> list[tuple[str, str, str, str]]:
    """One row per recording, since no two of these events have the same shape."""
    return [(f"creature/{ours}", PACK_4546B, f"{CREATURES}{theirs}.ogg", "unrecorded") for ours, theirs in EVENTS]


def voice_rows() -> list[tuple[str, str, str, str]]:
    """A near and a far row per take, spelled out so the printed run lists every file."""
    rows = []
    for ours, theirs, takes in VOICES:
        for take in takes:
            tail = f"_{take}" if take else ""
            rows.append((f"creature/{ours}/near{tail}", PACK_4546B, f"{CREATURES}{theirs}{tail}.ogg", "unrecorded"))
            rows.append((f"creature/{ours}/distant{tail}", PACK_4546B, f"{CREATURES}{theirs}_distant{tail}.ogg", "unrecorded"))
    return rows

# ours, archive, path inside it, licence as the inventory records it
SOUND_ROWS = [
    ("equipment/seaglide_loop", AFTERZERO, "assets/subanuticaafterzero/sounds/seaglideloop.ogg", "unrecorded"),
    ("equipment/scanner_scan", SE, "assets/se/sounds/scannerscann3sec.ogg", "unrecorded"),
    ("equipment/scanner_complete", SE, "assets/se/sounds/scannersuccess.ogg", "unrecorded"),
    ("equipment/gear_equip", AFTERZERO, "assets/subanuticaafterzero/sounds/battery_power_on.ogg", "unrecorded"),
    ("equipment/charge_insert", AFTERZERO, "assets/subanuticaafterzero/sounds/pickup_battery.ogg", "unrecorded"),
    ("equipment/switch", AFTERZERO, "assets/subanuticaafterzero/sounds/fabricator_button_click.ogg", "unrecorded"),
    ("survival/oxygen_50", AFTERZERO, "assets/subanuticaafterzero/sounds/oxygen_50.ogg", "unrecorded"),
    ("survival/oxygen_25", AFTERZERO, "assets/subanuticaafterzero/sounds/oxygen_25.ogg", "unrecorded"),
    ("survival/oxygen_10", AFTERZERO, "assets/subanuticaafterzero/sounds/oxygen_10.ogg", "unrecorded"),
    ("survival/oxygen_blip", AFTERZERO, "assets/subanuticaafterzero/sounds/oxygen_blip.ogg", "unrecorded"),
    ("survival/mask_breath_1", AFTERZERO, "assets/subanuticaafterzero/sounds/mask_breath_1.ogg", "unrecorded"),
    ("survival/mask_breath_2", AFTERZERO, "assets/subanuticaafterzero/sounds/mask_breath_2.ogg", "unrecorded"),
    ("survival/mask_breath_3", AFTERZERO, "assets/subanuticaafterzero/sounds/mask_breath_3.ogg", "unrecorded"),
    ("survival/mask_breath_4", AFTERZERO, "assets/subanuticaafterzero/sounds/mask_breath_4.ogg", "unrecorded"),
] + voice_rows() + event_rows()


def vorbis_header(data: bytes) -> tuple[int, int]:
    """Channels and sample rate out of the Vorbis identification header in the first Ogg page."""
    if data[:4] != b"OggS":
        raise ValueError("not an Ogg stream")
    marker = data.find(b"\x01vorbis")
    if marker < 0:
        raise ValueError("no Vorbis identification header")
    channels = data[marker + 11]
    rate = struct.unpack("<I", data[marker + 12:marker + 16])[0]
    return channels, rate


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="report sounds that differ from their donor instead of writing them")
    arguments = parser.parse_args()

    stale = []
    for name, archive, inside, licence in SOUND_ROWS:
        path = RESOURCES / archive
        if not path.exists():
            raise SystemExit(f"missing donor archive: {path}")
        with zipfile.ZipFile(path) as donor:
            try:
                data = donor.read(inside)
            except KeyError as missing:
                raise SystemExit(f"{archive} has no {inside}") from missing
        channels, rate = vorbis_header(data)
        destination = SOUNDS / f"{name}.ogg"
        if arguments.check:
            if not destination.exists() or destination.read_bytes() != data:
                stale.append(name)
                continue
        else:
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_bytes(data)
        print(f"{name:30s} {len(data) / 1024:7.1f} KiB  {'mono  ' if channels == 1 else 'stereo'} {rate} Hz  {licence:<12s} {archive}")

    if stale:
        print(f"\nstale: {', '.join(stale)}; run without --check", file=sys.stderr)
        raise SystemExit(1)
    print(f"\n{len(SOUND_ROWS)} sounds")


if __name__ == "__main__":
    main()
