# Player equipment

What a diver wears and carries: the whole ladder, where each piece comes from, what it does, and
what it is missing. P5 built the first rung of this and called itself done; this file is the audit
that followed, and it is the reference for every piece added after it.

`implemented.md` says what exists today in one line per system. This says what the set is *meant*
to be, item by item, so a gap is visible rather than inferred.

Last reviewed against the code: 2026-12-12.

---

## 1. The three goals

1. **Canon first.** If Subnautica, Below Zero or Subnautica 2 has the piece, build that piece with
   that name. Invent only where the games have nothing and Minecraft needs something.
2. **Donor art, not drawn art.** `../Resources` holds the gear several times over; the mod's own
   generated 16×16 icons were always placeholders — `scripts/make-item-textures.py` says so in its
   own docstring.
3. **Nothing inert.** A piece lands with its behaviour and its sound, or it does not land. An item
   that only exists in the creative tab is a promise, and promises accumulate.

## 2. Where the gear sits

Subnautica gives the diver a dedicated equipment screen: a tank slot, a head slot, two chip slots,
a body slot, gloves and fins, all at once and none of them competing. Minecraft gives four armour
slots and two hands.

So the mod adds the slots vanilla is missing and leaves the rest alone:

| Slot | Holds | Why there |
| --- | --- | --- |
| Head | Diving Mask, Rebreather | vanilla's head and armour layers draw it, and its attributes apply for nothing |
| Chest | free | the tank used to squat here; a chestplate or a future suit tier can have it |
| Legs | Reinforced Dive Suit | the donor's worn texture is a leggings layer, so this is where it is correct |
| Feet | Fins | the speed is a vanilla attribute, and attributes only apply in vanilla slots |
| Hands | Tools and weapons | — |
| **Gear screen** | **Tank, Chip, Chip** | **the three vanilla has no equivalent for** |

The gear screen — `G`, or whatever the player rebinds it to — is a menu of its own rather than
slots pushed into the inventory screen, because reaching into that screen means a mixin on it and
this project treats a mixin on anything shared as a last resort.

**Why only three slots.** Everything that vanilla can hold stays where vanilla holds it, and the
gear screen takes only what was homeless. A fins slot would have cost the fins their attribute; a
suit slot would have cost the suit its worn texture; both would have been slots for the sake of
the picture. Gloves and a body slot go in when there is something to put in them.

## 3. The canon set, and what we have

Legend: **done** — in the mod with behaviour and art · **art only** — would be inert, so not built ·
**blocked** — needs a system that does not exist yet (named in the row) · **—** — not planned here.

### 3.1 Subnautica

| Piece | State | Slot | What it does here |
| --- | --- | --- | --- |
| Standard O₂ Tank | done | chest | 30 s of air |
| High Capacity O₂ Tank | done | chest | 90 s of air, slows the swimmer |
| Ultra High Capacity Tank | done | chest | 135 s of air, slows the swimmer more |
| Lightweight High Capacity Tank | done | chest | 90 s of air and no drag — the tier that costs materials instead of speed |
| Rebreather | done | head | safe depth +40 blocks |
| Diving Mask | done | head | safe depth +20 blocks. `BetterDiving`'s rung, kept because the ladder needs a first step. The one name in this table that is ours: no game has the piece. Subnautica 2's published equipment list has no mask; translated item databases hint at a `scuba-mask` id, so revisit when an English name is confirmed |
| Fins | done | feet | +20 % swim speed |
| Ultra Glide Fins | done | feet | +45 % swim speed |
| Swim Charge Fins | done | feet | +20 % swim speed, and charges the tool in your hand while you swim |
| Reinforced Dive Suit | done | legs | 20 % less damage from creatures, safe depth +10 |
| Radiation Suit | blocked — no radiation | legs | waits on the Aurora (P11) |
| Stillsuit | blocked — no thirst | legs | Minecraft has no thirst; needs a system first |
| Survival Knife | done | hand | 5 damage, fast swing |
| Thermoblade | done | hand | 6 damage and cooks what it kills |
| Flashlight | done | hand | toggled, lights the water ahead, spends charge while on |
| Flare | done | hand | thrown or placed; burns for five minutes, lights the floor, works underwater |
| Air Bladder | done | hand | inflates and carries you up fast; useless above water |
| First Aid Kit | done | hand | heals five hearts |
| Scanner | done | hand | PDA scanning (P6) |
| Seaglide | done | hand | propulsion (P5) |
| Battery, Power Cell | done | — | charge (P5) |
| Beacon | art only | hand | needs a marker HUD; `Descent into Silence` has the art and the idea |
| Repair Tool | blocked — nothing breaks | hand | waits on vehicles and bases (P9, P10) |
| Laser Cutter | blocked — no wrecks | hand | waits on P11 |
| Habitat Builder | blocked — no bases | hand | waits on P10 |
| Propulsion Cannon, Repulsion Cannon | — | hand | physics-grab; a project of its own, no donor logic |
| Stasis Rifle | — | hand | a freeze field; same |
| Compass chip | done | chip slot | a heading tape across the top of the screen while it is slotted. Nothing in an inventory, which is what a chip is |
| Scanner Room HUD chip | blocked — no scanner room | chip slot | waits on P10. The slot is there now |

### 3.2 Below Zero

Below Zero is P13 and arrives with its own dimension; the gear is listed so the ladder it needs is
already designed, not so it is built now.

| Piece | State | Note |
| --- | --- | --- |
| Cold Suit (+ helmet, gloves) | blocked — no cold | the suit set that P13's cold management is built around. `se` and `Below Zero.jar` both ship it |
| Booster Tank | blocked — nothing to build it from yet | trades air for a dash; the tank slot holds it the day it is written |
| Mineral Detector | blocked — no deposits worth finding | P3's outcrops do not hide anything yet |
| Spy Pengling | — | a remote-controlled creature, closer to a vehicle than to gear |

### 3.3 Subnautica 2

Subnautica 2 entered early access on 14 May 2026 and is still changing patch to patch; its item
list is community-sourced, not published. The gear that is reported and that we could build:

| Piece | State | Note |
| --- | --- | --- |
| Survival Multitool | — | one tool replacing knife, cutter and repair tool. Worth revisiting once P9–P11 exist, because it only makes sense when all three jobs do |
| Scanner, Flashlight, Air Bladder, Repair Tool | done or listed above | SN2 keeps them, under its own names |
| Basic Fins, Improved Fins | done, as Fins and Ultra Glide Fins | the same two rungs with different names |
| Standard / High Capacity Air Tank | done | ditto |
| Bioscanner, Sonic Resonator, Wakemaker, Tracking Tag | — | P14. `wakemakers.zip` in `../Resources` is the only material we hold, and it is a map, not a tool |

Treat every SN2 row as provisional. The roadmap's position — P14 is authored, not ported — is
unchanged by this file.

## 4. Where the art comes from

**The house set is `mcnautica`** (MIT, NeoForge 1.21): one author, one palette, 16×16 like vanilla,
and it covers more of the ladder than any other donor — four tanks, the rebreather, three fins,
three suits, knife, scanner, battery, power cell, chip, laser cutter and repair tool. Mixing donors
per item would make the hotbar look like a scrapbook, so everything it covers comes from it.

The gaps, chosen by looking at every candidate side by side rather than by reading file names:

| Piece | From | Why not the house set |
| --- | --- | --- |
| Diving Mask | `diving-texture-pack` (loupieur) | mcnautica has no mask, because Subnautica has none either — only the rebreather. Minenautica's `aepmask` was the first choice and was wrong: it is byte-identical to mcnautica's rebreather, so two rungs of the ladder had one icon. This is a snorkel mask, which reads as the rung below one |
| Seaglide | `subanuticaafterzero` | mcnautica has no seaglide; this one is the Seaglide's actual silhouette |
| Flashlight | `subanuticaafterzero` | ditto, and it ships a held variant |
| Flare | `se` | the only flare in a maintained donor |
| First Aid Kit | `Minenautica` | the only first aid kit in a donor |
| Thermoblade | `zoli2D's Subnautica` | the only thermoblade anywhere in `../Resources` |
| Air Bladder | `zoli2D's Subnautica` | ditto |
| Compass strip | `subnauticauiandmore`, when the chip slot exists | a HUD element, so no style clash with the item set. Not imported yet: an asset nothing reads has no business in the jar |

`scripts/import-donor-item-textures.py` is where this table lives as code: one row per texture,
source archive and path included, so the provenance is in the repository rather than in a memory.
Re-running it reproduces every icon the mod ships.

**Worn models** are a separate question from icons, because mcnautica's worn textures for the
rebreather and the fins are fully transparent — it hides them on the diver rather than drawing
them. So what is seen on the body comes from wherever a donor actually modelled it:

| Worn piece | From | How it is drawn |
| --- | --- | --- |
| Reinforced Dive Suit | `mcnautica` (MIT) | a texture on vanilla's leggings model |
| Rebreather | `lostriver` (MIT) | GeckoLib model on the armour bones, via `WornGearItem` |
| Fins, all three tiers | `lostriver` (MIT) | ditto; Lost River drew one pair, so the tiers differ only in the icon |
| Diving Mask | `diving-texture-pack` (loupieur) | an item model shown from the `head` display context, the pack's own method |

The same script declares these, in its `WORN` and `MODELS` tables.

**What was deliberately not used.** `All Files.zip` carries the real game's icons at 64×64 and they
are the best-looking art in the folder by a distance. They are also Unknown Worlds' own files, not
a modder's work, and the rest of this mod is built on donors whose licences are recorded and
permissive. The set stays on fan-made, licensed art; the one exception considered and rejected was
the compass strip, which `subnauticauiandmore` covers anyway.

## 5. Sound

The mod had no sounds at all before this: no `sounds.json`, no registry, and the PDA voice pointing
at vanilla events. The equipment set is where that starts, because gear is what a player triggers
on purpose.

| Event | Sound | From |
| --- | --- | --- |
| Seaglide running | `seaglideloop` | `subanuticaafterzero` |
| Scanner scanning / finishing | `scannerscann3sec`, `scannersuccess` | `se` |
| Tank or suit put on | `battery_power_on` | `subanuticaafterzero` |
| Charge picked up or inserted | `pickup_battery` | `subanuticaafterzero` |
| Flashlight toggled | `fabricator_button_click` | `subanuticaafterzero` |
| Air running low | `oxygen_50`, `oxygen_25`, `oxygen_10`, `oxygen_blip` | `subanuticaafterzero` |
| Breathing through a tank | `mask_breath_1`–`7` | `subanuticaafterzero` |

The air warnings and the breathing loop belong to the survival loop rather than to an item, so they
are registered here and wired by P1's ticker.

## 6. What a piece needs before it counts as done

A checklist, because the first pass through P5 shipped four items without three of these:

1. Registered in `ModItems` with its tier numbers stated at the registration, not inside the class.
2. A behaviour that a player can feel, and a game test or unit test over the arithmetic of it.
3. A fabricator recipe, so it is climbed to rather than given.
4. A donor icon, declared as a row in `scripts/import-donor-item-textures.py`.
5. A sound on the action that defines it, where it has one.
6. A line in `playing.md`, a row in §3 of this file, and a scan entry if it is scannable.

## 7. The gear screen, and what it cost

Built. An attachment on the player holding three slots, its own menu and screen behind a keybind,
and no mixin anywhere. The pieces worth knowing, because each one was a decision:

- **The attachment is an immutable record, synced to its owner.** A mutable handler would never
  tell the client anything, and the client draws the tank's charge every frame and the compass
  tape from a chip. `DiveGearContainer` is the working copy a menu edits; every edit writes the
  whole set back, which is also what syncs it.
- **A tank in a gear slot syncs on every drain.** `GearAirSource` sets the gear again after the
  charge moves, because an attachment only reaches the client when it is set. That is one small
  packet per tick for a diver actually breathing from a tank — the same bargain the breath itself
  already makes — and nothing for anyone else.
- **A tank in a gear slot has its weight applied by hand.** Vanilla applies item attribute
  modifiers from equipment slots, and this is not one, so `EquipmentTicker` reads the tank's drag
  and writes a transient modifier. Transient on purpose: it is recomputed from the gear every tick
  and never saved, so nothing can leave a diver permanently slow.
- **Gear drops on death unless the world keeps inventories**, through `GearDrops`. The attachment
  is deliberately not `copyOnDeath`, which would have kept a copy *and* dropped the original.
- **The chest slot is asked after the gear slot, not instead of it.** A world saved before this
  has tanks in chest slots and they keep working, and an armour stand — which has no gear — can
  still wear one, which is what the game tests use.

**What it unblocked, and what it did not.** The Compass exists because of it. The Scanner Room
chip and Below Zero's Booster Tank now wait only on their own systems rather than on a slot. A
gloves slot and a body slot are still absent, and deliberately: there is nothing to put in them,
and a slot with nothing to hold is the same empty promise as an item with nothing to do.
