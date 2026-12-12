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

The mod currently maps onto vanilla slots:

| Vanilla slot | Holds | Collides with |
| --- | --- | --- |
| Head | Diving Mask, Rebreather | a helmet |
| Chest | Oxygen Tank (all tiers) | a chestplate, **and the suit** |
| Legs | Suits | leggings |
| Feet | Fins | boots |
| Hands | Tools and weapons | — |

Two things do not fit and are **deferred, not forgotten**:

- **The suit and the tank both want the chest.** Until there is a gear screen the suit lives in the
  legs slot, which is where `BetterDiving` put its wetsuit for the same reason. It is a compromise
  and it is the only one in this file.
- **Chips have no slot at all.** A chip is not held, not worn and not armour; there is nowhere in
  vanilla to put one. The Compass and every HUD chip after it wait on §7.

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
| Diving Mask | done | head | safe depth +20 blocks. `BetterDiving`'s rung, kept because the ladder needs a first step |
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
| Compass chip | blocked — no chip slot | §7 | the art and the 32-frame strip are both ready |
| Scanner Room HUD chip | blocked — no scanner room | §7 | waits on P10 |

### 3.2 Below Zero

Below Zero is P13 and arrives with its own dimension; the gear is listed so the ladder it needs is
already designed, not so it is built now.

| Piece | State | Note |
| --- | --- | --- |
| Cold Suit (+ helmet, gloves) | blocked — no cold | the suit set that P13's cold management is built around. `se` and `Below Zero.jar` both ship it |
| Booster Tank | blocked — needs §7 | trades air for a dash; our tank slot can hold it the moment it exists |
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

## 7. The next thing: a gear screen

Everything above that is blocked on a slot is blocked on the same slot. Subnautica's equipment
screen is the piece of UI the whole ladder is designed around, and without it the suit is squatting
in the leggings slot and chips cannot exist at all.

The shape it would take, so the decision is a decision and not a design exercise:

- An attachment on the player holding seven slots — tank, head, body, gloves, fins, chip, chip —
  serialised with the player and synced like `OxygenState` already is.
- Its own menu and screen, opened by a keybind, rather than slots injected into the vanilla
  inventory screen: that needs a mixin on `InventoryScreen`, and rendering mixins are a last resort
  here for good reasons.
- `AirSources` reads the tank slot instead of the chest slot; `DivingGear.bonusFor` reads the gear
  slots as well as the armour ones. Both already ask an interface rather than an item id, which is
  why this is a small change in both.
- Chips then become real: the Compass draws its strip from the HUD layer that the oxygen bar
  already uses, and the Scanner Room chip has somewhere to live when P10 builds the room.

It is a day of work and it unblocks six rows above. It is not in this change because moving where
the tank is worn is a decision about how the mod plays, and that is not a decision to slip into an
art pass.
