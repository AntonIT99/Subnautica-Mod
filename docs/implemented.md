# What is implemented

A thematic snapshot of what the mod actually does today, for getting your bearings without
reading `roadmap.md` end to end. The roadmap says what comes next and why; this says what is
already there.

**Keep it current.** Update the relevant section whenever a change lands, in the same commit.
A stale snapshot is worse than none, because it is believed.

Last reviewed against the code: 2026-12-12.

---

## Survival

| Piece | State |
| --- | --- |
| Oxygen | A personal breath budget in ticks, stored per player, replacing vanilla's air bar. |
| Depth | Below a configurable safe depth, every few blocks costs an extra unit of air per second. |
| Air sources | An interface, so a tank, a vehicle or a base all refill the same way. |
| Tank handoff | Air moves from a tank into the lungs in gulps, so surfacing does not hand back what was taken. |
| Drowning | Its own damage type, separate from vanilla's. |
| Respiration | Raises capacity rather than skipping ticks, which keeps the bar readable. |

Sea level is tracked per dimension rather than assumed, so depth means the same thing everywhere.

## Getting in

A **Precursor Gateway**: a nether-style frame of a craftable block, lit by pouring a bucket of
water into it rather than by fire. It is the mod's only vanilla crafting recipe - eight copper
ingots around an amethyst shard - because everything else is made at the fabricator, which needs
the ocean the gateway opens. Travel works both ways; arriving where no gateway stands builds
one, so nobody is stranded. Both textures come from `mcnautica` (MIT), the opening animated over
32 frames.

The first time a player enters, a `visited_ocean` flag is set on them, surviving death. Nothing
reads it yet beyond the trigger; P12's story opening hangs on it.

## World

One dimension, `subnautica:ocean`, with its own dimension type. Four biomes:

| Biome | Holds |
| --- | --- |
| `safe_shallows` | Flora and outcrops, deliberately no hunters. |
| `kelp_forest` | Bleeder, crashfish, stalker. |
| `grand_reef` | Bleeder, crashfish, stalker, ampeel. |
| `lava_zone` | Volcanic and molten rock, lava vents. |

Three world features: outcrop patches, seafloor flora and lava vents. **The Overworld is
untouched by default** - every automatic rule is asked of `FeatureSettings`, never of the config
directly, and each has a per-dimension off switch.

## Resources and crafting

Outcrops in three stones, which break into materials. Raw materials: titanium, copper ore,
silver ore, gold, lead, diamond, lithium. Processed: copper wire, titanium ingot.

The fabricator is a block with its own block entity, menu, screen and recipe type, with material
costs declared per recipe. It is exposed to JEI through its own recipe category.

## Equipment

Diving mask, rebreather, battery, power cell, seaglide, scanner, oxygen tank. Charge-carrying
items share one `PoweredItem` base and a `charge` data component; the seaglide adds propulsion.

## PDA

A scanner that accumulates scan progress per target, a databank screen that lists what has been
scanned, and a voice director that queues spoken lines. Scan entries are data-driven.

## Creatures

Seven species, **35 donor models between them**, each with its own `Creature Spawn Egg (Origin Mod)`
in the Subnautica and vanilla Spawn Eggs creative tabs. Natural spawns choose independently from
the species' configured variant list, so several donor variants can share one group. Each list
defaults to Subnautica Ember.

| Species | Models | Health | What it does |
| --- | --- | --- | --- |
| Peeper | 10 | 6 | Flees. The passive baseline. |
| Bleeder | 4 | 4 | Bites for 2. Scavenger; the latch is not built. |
| Crashfish | 5 | 3 | Detonates on contact for 2 blast, harming what is in it and leaving the floor intact. Tethered to where it spawned. |
| Stalker | 5 | 50 | Hunts and bites for 4. Salvage-collecting deferred. |
| Ampeel | 4 | 60 | Bites for 5, and discharges every four seconds: 3 lightning damage to everything living within six blocks, **in the water only**. |
| Crabsnake | 8 | 100 | Armour 4. Keeps the spot it was born in as a den, never wanders, and lunges when something comes close. Loses interest past 40 blocks from the den, and breaks off for 15 seconds after taking 30 damage in one fight. |
| Mesmer | 4 | 60 | Does not chase. Takes hold of a diver's gaze at sixteen blocks and pulls them in, with nausea, until it can bite. Looking away for fifteen ticks breaks the hold, and the screen clouding over is what tells you there is a hold to break. |

All but four variants animate. The donors that compute their animation instead of stating it
are sampled into keyframes; the four that stand still - Below Zero's bleeder, CrashfishMod's
crashfish and both of lostriver's - do so because their donors carry no movement in any form.
They are meant to stay that way: a swim written here would be invention, and the decision was
to leave them still rather than make one up.

Shared machinery: `Fauna` holds the variant and syncs it; `FaunaVariant` lets a model state its
own render scale and vertical offset, both read off the donor's renderer; `FaunaRenderer` and
`FaunaModel` resolve assets from the variant. Minenautica's Peeper and Ember's Arctic Peeper
keep their donor cube sizes for texture mapping and scale when drawn.

## Size

Every creature is scaled to its species' length from the Subnautica wiki's size table, one block
to the metre: bleeder 0.25 m, peeper 0.5, crashfish 0.7, mesmer 1.5, stalker 4, ampeel 15,
crabsnake 25. Each donor variant carries its own `Body(scale, width, height)`, measured from the
model with bone rotations applied, so the hitbox is the drawn animal rather than a guess - capped
at four blocks, past which a box covers open water instead of a creature.

Individuals differ. A synced, saved `Size` multiplies both the drawn model and the box, rolled on
every spawn from `natural_size_variation` (default 0.15 either way, 0 for a fixed size), with two
draws averaged so most are ordinary and the extremes are rare.

## Rendering

Underwater rendering and a water profile per biome, an oxygen HUD layer, a vignette layer and
the mesmer's hypnosis overlay — all three in the GUI pass, which is why they behave the same with
shaders, with Sodium alone and with neither.
**No rendering mixins** - the package holds only a `package-info`. Iris is reached through a
compat class behind a presence check.

## Configuration

Five sections: `dimensions`, `other_dimensions`, `creatures`, `survival`, `presentation`.
Ten feature categories gate automatic behaviour: natural spawns, plants, structures, resource
deposits, terrain features, story, custom oxygen, ambient pressure, automatic tank handoff and
progression gates. `docs/configuration.md` owns the defaults.

## Compatibility

Sodium, Iris, Distant Horizons and JEI are each checked for presence before anything touches
them. The jar loads on a dedicated server; client-only code sits behind `Dist.CLIENT`.

## Tooling

| Tool | Purpose |
| --- | --- |
| `scripts/import-donor-model.py` | Declares every donor import; can hide unwanted bones and write a still pose. |
| `scripts/convert-java-model.py` | Recovers models that donors keep in Java, from source or compiled class, and samples a donor's procedural animation into keyframes. |
| `scripts/survey-donor-models.py` | Regenerates `docs/donor-models.md`. |
| Test Bridge | Drives and screenshots a live client over loopback HTTP, for visual checks. It has no right-click, so an interaction is tested by posting its event in a game test instead. |
| `installShaderPacks` | Puts 22 pinned shader packs in `run/shaderpacks`. |

## Testing

`./gradlew runGameTestServer` runs 45 game tests. SonarLint runs as part of `build` but fails
nothing, so its output has to be read: `grep -E "^(ERROR|WARNING): \[" build.log`.

## For players

`playing.md` is the player-facing guide: how to get in, how the survival loop works, what each
piece of gear does, and what lives down there. Keep it in step with this file.

## Not built yet

Vehicles, base building and power, structures (lifepod, wrecks, Aurora), the story and ending,
Below Zero and Subnautica 2 content. Within what exists: leviathans, near/far sound switching,
loot tables, the crashfish's coral tube and the bleeder's latch. `roadmap.md` has the order.
