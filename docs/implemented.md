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
| Vanilla air | In dimensions using vanilla air, the worn tank starts supplying air when the vanilla meter empties. |
| Drowning | Its own damage type, separate from vanilla's. |
| Recovery | Food and Peaceful healing pause during custom suffocation. Breathing again restores normal regeneration. |
| Respiration | Raises capacity rather than skipping ticks, which keeps the bar readable. |

Sea level is tracked per dimension rather than assumed, so depth means the same thing everywhere.

## Getting in

A **Precursor Gateway**: a nether-style frame of a craftable block, lit by pouring a bucket of
water into it rather than by fire. Craft the frame with eight copper ingots around an amethyst
shard. The bucket is spent on lighting and pours nothing; any rectangle from
two by three up to twenty-one each way fills completely, and flowing water cannot wash the
opening out. Travel works both ways; arriving where no gateway stands builds one, so nobody is
stranded. Arriving within 128 blocks of a gateway, at any height, sends the traveller to that one
instead. The gateways are indexed as points of interest, as nether portals are, so a pair built
by one crossing is reused on every crossing after it. Both textures come from `mcnautica` (MIT), the opening animated over
32 frames.

The first time a player enters, a `visited_ocean` flag is set on them, surviving death. Nothing
reads it yet beyond the trigger; P12's story opening hangs on it.

## World

One dimension, `subnautica:crater` ("The Crater"; it was `subnautica:ocean` before 2026-12-16), with
its own dimension type and generator. The sea sits at
y 63, where the Overworld's does and where shader packs expect one, with 1 583 blocks of water and
rock under it and the world's floor at -1520. `OceanChunkGenerator` is vanilla's noise generator
except that open space below y -54 is water rather than lava.

**The ocean is the Crater**, taken from an installed copy of the game by
`scripts/make-crater-map.py --game <folder>`, which reads the game's own terrain voxels, biome map,
placed objects and spawn tables and writes what the mod ships: biomes at 4 m, the seabed and what
floats over it at 8 m, and how much grows, lies and lives in each biome
(`scripts/crater/game-density.json`). The biome is right at 140 of the 141 coordinates the wiki
lists, and the seabed is within 18 m of their depth at the median. `CraterDensity` draws those
heights and adds no noise, so plains, plateaus, dunes and long slopes are the game's; only bumps of
a few blocks are levelled out by the script. Where one height cannot say what is there - about 500
arches, ledges and grottoes, a twentieth of the ground - the columns carry the game's real shape
(`overhangs.txt`, `Overhang`) and fade into the seabed round them. A biome source of our own reads the same map.
The map is the same in every world and repeats every 4 096
blocks; a block's x is the game's x and its z the game's negative z. The caves are laid out at the
wiki's coordinates and depths (`CraterCaves`, from `caves.txt`, which
`scripts/make-crater-caves.py` writes and checks against the 44 points the wiki lists inside a
cave). 49 biomes:

| Where | Biomes |
| --- | --- |
| Open water | Safe Shallows, Kelp Forest, Dense Kelp Forest, Grassy Plateaus, Mushroom Forest, Sparse Reef, Grand Reef, Blood Kelp Zone, Blood Kelp Trench, Dunes, Mountains, Underwater Islands, Bulb Zone, Crash Zone, Crash Zone Mesas, Crash Zone Trench, Crag Field, Sea Treader's Path, Crater Edge (the abyss past the rim, to 1 200 m) |
| Caves | Jellyshroom Cave (135-305 m); the Lost River (525-1 065 m) as its Corridor, Ghost Canyon, Bone Fields, Junction, Tree Cove, Ghost Forest and Mountains Corridor, with the rest of the river between them; the Inactive Lava Zone (`lava_zone`, 960-1 390 m), its Corridor and the Lava Castle, a hollow cone of rock; the Lava Lakes (1 280-1 470 m); the Deep Grand Reef and Deep Sparse Reef |
| Cave systems under open biomes | Blood Kelp, Bone Fields, Bulb Zone, Dunes, Grand Reef, Grassy Plateaus, Kelp Forest, Mountains, Mushroom Forest, Safe Shallows, Sea Treader's Tunnel and Underwater Islands Caves |
| Above the sea | Mountain Island, Floating Island, Crash Zone Spit |

Each biome has the wiki's fauna and flora and its own water and fog colours; the two lava zones are
floored with volcanic rock and have lava vents. How many of each plant and ore a chunk holds, and
the weight each creature spawns with, follow the game's own counts. A chunk of the Safe Shallows
holds about 8 plants and outcrops where it held 140, one of the Dunes 4 where it held 100. All of it is
written by `scripts/make-crater-biomes.py`, one row per biome.

**Flora**: 53 plants (`scripts/import-donor-flora.py`). 39 come from the 4546B resource pack's
models, among them the Creepvine and Bloodvine, which grow as segmented stacks up to 30 blocks
(`TallSeaPlantBlock`), and nine land plants on the islands (`LandPlantBlock`, `LandFloraFeature`).
13 come from Subnautica Ember: Anchor Pods, Bloodroot, Brine Lily, Crab Claw Kelp, Spiked Horn
Grass, Tiger Plant, Jordi's Tung, Pyrocoral, the Membrain Tree, Earthen Coral Tubes, Green Table
Coral, and two that hang from cave roofs (`HangingSeaPlantBlock`): Drooping Stingers and the
Giant Cove Tree's tendrils. The Bulb Bush is our own drawing. Glowing parts are lit at full
brightness. The plants the mod still lacks are listed under P7 in `docs/roadmap.md`.

**Ground and growths**, named by us because the game names none of its ground: Safe Shallows Sand,
Grassy Plateaus Sand and Rock, Kelp Moss, Tree Mushroom and Tree Mushroom Stem, Giant Coral
Tubes, Giant Cove Tree and Cove Tree Gel Sack, all textured from Subnautica Ember. Tree Mushrooms
and Giant Coral Tubes grow as features in their biomes; the Giant Cove Tree grows once, at the
game's position in the Tree Cove.

Every biome has ground of its own, caves included: `CaveGround` lays it on the floors of flooded
caves, which vanilla's surface rules do not recognise as floors because only air, not water, starts
their depth count again.

World features: outcrop patches, seafloor, cave-floor, cave-roof and land flora, the giant
growths, and lava vents. Cave features find their floor or roof with `subnautica:cave_scan`, which
scans further than vanilla's 32 steps. **The Overworld is
untouched by default** - every automatic rule is asked of `FeatureSettings`, never of the config
directly, and each has a per-dimension off switch.

## Resources and crafting

Outcrops and deposits are 3D models lying on the seabed or a cave's floor (`OutcropBlock`), twelve
shapes told apart at a glance: waterlogged, never stacked, and broken off when the ground under
them goes. `scripts/import-donor-ores.py` brings them in, eleven from mcnautica and the limestone
from Descent into Silence.

Limestone, sandstone and shale supply titanium, copper, silver, gold, lead, diamond and lithium.
Crater deposits add quartz and salt in shallower water, metal salvage around kelp and the Crash
Zone, and magnetite, ruby, nickel, crystalline sulfur, kyanite and uraninite farther down.
Creepvine and Bloodvine crowns drop crafting materials. Sulfur Plants, Bladderfish and Stalkers
also have ingredient drops.

The Fabricator starts with a crafting-table recipe made from Crater materials. Choose a blueprint
in its tabbed menu and it pays from the player's main inventory and hotbar. The result goes to
that player when nearby, or waits in the output slot. Jobs survive save and reload. Pre-upgrade
Fabricators return their old input stacks when opened and keep their finished output.

The recipes under `data/subnautica/recipe` include resources, electronics, existing equipment
and tools. JEI shows the ingredients and their quantities when installed.

## Equipment

Twenty-one pieces of gear, every one of them from Subnautica by name, with art and a fabricator
recipe. `docs/equipment.md` is the audit: the canon set game by game, what is built, what is
blocked and on what, and where each icon came from.

| Line | Pieces |
| --- | --- |
| Air | Standard O₂ Tank, High Capacity, Ultra High Capacity, Lightweight High Capacity. The big two cost movement speed; the Lightweight tier buys that back with materials. |
| Head | Diving Mask (+20 blocks of safe depth), Rebreather (+40). |
| Body | Reinforced Dive Suit: three armour points and +10 blocks, worn on the legs. |
| Feet | Fins, Ultra Glide Fins, Swim Charge Fins — speed as a water-movement attribute, so vanilla's own travel code applies it. Swim Charge feeds the tool in hand while you swim. |
| Blades | Survival Knife and Thermoblade, both twice as fast as a sword and weaker. The Thermoblade cooks what it kills, through Minecraft's own smelting recipes. |
| Light | Flashlight, which opens the water out instead of placing a light, and Flare, which is planted and burns for five minutes. |
| Chips | Compass: slotted, it draws a heading tape across the top of the screen; carried, it does nothing, which is what a chip is. |
| Rest | Air Bladder (a shove to the surface), First Aid Kit (five hearts), Scanner, Seaglide, Battery, Power Cell. |

Charge-carrying items share one `PoweredItem` base and a `charge` data component. A crabsquid's
pulse empties them for ten seconds and holds what it took in a `disruption` component on the
stack, which `PoweredItem`'s inventory tick gives back on time, on top of anything put in meanwhile
and no further than full. Nothing wears
out: no piece of gear has durability, because there is no way to repair one at depth.

### Where it is worn

A **dive gear screen** on its own key (`G`) holds the three things vanilla has no slot for: the
tank and two chips. Everything vanilla can hold stays where vanilla holds it — mask on the head,
suit on the legs, fins on the feet — because that is where the worn textures and the attributes
work for free. A menu of its own rather than slots pushed into the inventory screen, so there is
no mixin on anything shared.

**What the wearer looks like.** The suit is a texture on vanilla's leggings model. The rebreather
and the fins are 3D GeckoLib models from Lost River, drawn by GeckoLib's own armour-layer hook
through `WornGearItem` — they are armour to Minecraft, with zero points, only because the head
layer draws anything else in the head slot as a flat icon. The Diving Mask is the other way round:
a plain item whose model swaps in BetterDiving's 3D mask for the `head` display context, so the
head layer draws it like a carved pumpkin. All of it shows on players, mobs and armour stands.

The slots are an immutable attachment synced to their owner, so the HUD can draw the tank's charge
and the compass without asking the server per frame. Gear drops on death unless the world keeps
inventories. A tank worn the old way, in the chest slot, still works: the gear slot is asked
first, not instead.

**Not built, and why:** suits for radiation and cold, the repair tool, the laser cutter and the
habitat builder all wait on a system that does not exist yet. A gloves slot and a body slot wait
on something to put in them.

## PDA

A scanner that accumulates scan progress per target, a databank screen that lists what has been
scanned, and a voice director that queues spoken lines. Scan entries are data-driven.

## Creatures

Seven species, **35 donor models between them**, each with its own `Creature Spawn Egg (Origin Mod)`
in the Subnautica and vanilla Spawn Eggs creative tabs. Natural spawns choose independently from
the species' configured variant list, so several donor variants can share one group. Each list
defaults to Subnautica Ember.

Natural spawning also keeps a cap per species round each player, over the 128 blocks it spawns
in: five stalkers, sandsharks or mesmers, three bonesharks, crabsquids, ampeels or crabsnakes,
four blighters, six lava lizards, eight crashfish, ten biters, bleeders, crawlers or lava larvae,
24 of a small fish (`ModEntities#registerSpawnPlacements`). Vanilla's cap counts all monsters
round a player together, so a biome whose only hostiles were stalkers and bleeders had 59 of them
in sight before this. A spawn egg or command is never refused.

| Species | Models | Health | What it does |
| --- | --- | --- | --- |
| Peeper | 12 | 6 | Flees. The passive baseline. |
| Bleeder | 5 | 4 | Bites for 2. Scavenger; the latch is not built. |
| Crashfish | 6 | 3 | Detonates on contact for 2 blast, harming what is in it and leaving the floor intact. Tethered to where it spawned. |
| Stalker | 7 | 50 | Hunts and bites for 4. Salvage-collecting deferred. |
| Ampeel | 6 | 60 | Bites for 5, and discharges every four seconds: 3 lightning damage to everything living within six blocks, **in the water only**. |
| Crabsnake | 10 | 100 | Armour 4. Keeps the spot it was born in as a den, never wanders, and lunges when something comes close. Loses interest past 40 blocks from the den, and breaks off for 15 seconds after taking 30 damage in one fight. |
| Mesmer | 5 | 60 | Does not chase. Takes hold of a diver's gaze at sixteen blocks and pulls them in, with nausea, until it can bite. Looking away for fifteen ticks breaks the hold, and the screen clouding over is what tells you there is a hold to break. |

All but four variants animate. The donors that compute their animation instead of stating it
are sampled into keyframes; the four that stand still - Below Zero's bleeder, CrashfishMod's
crashfish and both of lostriver's - do so because their donors carry no movement in any form.
They are meant to stay that way: a swim written here would be invention, and the decision was
to leave them still rather than make one up.

The one exception is the 4546B resource pack's peeper, a proof of concept asked for on purpose.
That pack draws its small fish as a single flat picture, and its map makes them look alive by
hanging the picture on a disguised skeleton's head. `scripts/cut-sprite-model.py` cuts the
picture into a body, a tail and two fins along the lines where they meet, and the swim it plays
is ours: a tail beat, a scull of the fins and a bob. Side-on it reads as a fish; from above it is
a line, which is what a card is. It stays a card on purpose, as the map had it.

On top of that it moves the way its wearer moved. The whole fish hangs from a `host_head` bone,
and `HostRig` turns that bone as vanilla's humanoid model turns a head: yaw by how far the head
is turned from the body, pitch by where it looks. A fish's look control points its head along
its course, so the peeper noses up and down as it climbs and dives and leads its turns slightly.
It turns about its own middle, not about the skeleton's neck a block above it, which on the map
swung the fish along an arc.

The other twelve 4546B creatures of species the mod already compares - bladderfish, boomerang,
holefish, hoverfish, eyeye, stalker, ampeel, sand shark, crabsnake, mesmer, bleeder, rockgrub and
crashfish, less the peeper - are not converted at all. They are drawn the way the map's client
drew them, by `DressedRenderer`: the pack's own item models, loaded as standalone models, worn and
held by a vanilla zombie or skeleton model that is posed and never shown. The helmet goes through
`CustomHeadLayer`'s transform and a held part through `ItemInHandLayer`'s, the item renderer
applies each model's display transform, and the body is posed by vanilla's `setupAnim` and
`animateZombieArms`. So the parts sit against each other as on the map and move as they did - a
held part swings with the arm on a bite, a worn one turns with the head, about its own middle as
for the peeper - and they move no other way: no swim is written for them. Which body and which
slots each creature has is in a dress file per variant under `assets/subnautica/dress`, read off
the map's MythicMobs files by `import-donor-model.py`.

Two things differ from the map on purpose. Flat cards get their picture on the back as well,
mirrored, where the map left them transparent; and the whole creature is fitted to its species'
length and set on the middle of its hitbox, measured once from the models at rest, rather than
sized and placed by hand for one disguise. The pack's full-brightness `_e` textures stay that way
on solid creatures - an eyeye glows entirely, a stalker only in its eyes - and a card's picture,
which the pack drew only in that layer, is lit like everything else, as the peeper's is. The
mesmer and the crashfish sit sideways to their heading, because the map held them in a hand their
models were never posed for; that is how they looked there, and it is left alone.

Thirteen species also have a variant from a **Bedrock add-on**, `subnautica addon v4`: ampeel,
biter, blighter, bladderfish, boneshark, boomerang, crabsnake, crabsquid, cuddlefish, eyeye,
peeper, sand shark and stalker, each with an egg marked `(Subnautica Addon v4)`. Bedrock entity
geometry is the format GeckoLib's comes from, so its files load as they are and play the add-on's
own swim. Its rigs are jointed but sparse - its stalker has 20 bones and 33 cubes against Flow's
18 and 153 - so they are there to be compared, not because they rank high on bones. Two differ
from the rest of their species: its cuddlefish is drawn lying along its length rather than
hanging, so it is measured that way, and its sand shark has no buried pose and swims on in the
sand. The same add-on's gasopod, hoopfish and river prowler are imported and wait for those
species.

Shared machinery: `Fauna` holds the variant and syncs it; `FaunaVariant` lets a model state its
own render scale and vertical offset, both read off the donor's renderer; `FaunaRenderer` and
`FaunaModel` resolve assets from the variant. Minenautica's Peeper and Ember's Arctic Peeper
keep their donor cube sizes for texture mapping and scale when drawn.

**What glows.** A variant whose donor drew a glow map is drawn a second time at full brightness
wearing only that map, by a layer in `FaunaRenderer`. Fifteen species met in the wild are lit this
way - ampeel, boomerang, crabsquid, gasopod, hoverfish, lava larva, lava lizard, mesmer, reefback,
reginald, river prowler, sea dragon, sea emperor and its young, and warper - and the rockgrub is lit
all over. The ampeel's sparks run through Ember's four pictures. The light is the animal's own and
falls on nothing around it. The wiki has every creature of the first game glowing but the stalker
and the lava lizard, whose light is its magma shell; still dark for want of a glow map on the model
that spawns are the peeper, biter, blighter, bladderfish, bleeder, blood crawler, boneshark, cave
crawler, crabsnake, crashfish, cuddlefish, eyeye, holefish, reaper and sand shark.


**The leviathans** are placed, not spawned. The game puts each one down by hand and does not
replace it, and `scripts/make-crater-map.py` reads those 121 placements out of the game into
`leviathans.txt`: 25 Reaper Leviathans, 3 grown Ghost Leviathans and 3 juveniles, 3 Sea Dragon
Leviathans, 34 Sea Treader Leviathans, and 30 grown and 23 young Reefback Leviathans.
`LeviathanSpawner` puts each down once per world when a diver comes within 160 blocks, and one that
is killed stays dead. Each keeps to the place it was put.

Each is tens of metres long, so its own box stays at the four-block cap amidships and the rest of
its body is a row of parts that can be hit (`Leviathan`, `LeviathanPart`); it bites with its head.
A hunter circles, charges and draws off (`LeviathanHuntGoal`).

| Species | Models | Health | What it does |
| --- | --- | --- | --- |
| Reaper Leviathan | 4 | 833 | Ignores a diver within four blocks of the surface. Circles for eight seconds, roars, charges and bites for 16. Where a bite would kill it seizes instead: holds its prey at the mandibles for a second, roaring, pulls it in and kills it; nothing gets off. Roars when hurt. |
| Ghost Leviathan | 3 | 1 024 | Circles briefly, charges and bites for 17, a juvenile for 11, then draws off and ignores everyone for half a minute. |
| Sea Dragon Leviathan | 4 | 833 | Swallows what is at its mouth, which kills; swats what is beside it for 8 and throws it; spits a rock for 8 at a diver 16 to 56 blocks off. Immune to fire. |
| Reefback Leviathan | 4 | 1 024 | Harmless. Drifts at the depth it was put at; hurries for five seconds when hurt. The flora on its back is not built. |
| Sea Treader Leviathan | 1 | 500 | Harmless to leave alone. Walks the seabed in herds, turning up shale as it goes, and hurts what it treads on for 6. The game's set routes are not built. |
| Sea Emperor Leviathan | 2 | 1 024 | Harmless. Spawn egg only, until its aquarium exists. |
| Sea Emperor Leviathan Baby | 2 | 60 | Harmless. Spawn egg only, until the story exists. |

Their models are the donors' own: `subnautica_flow`, zoli2D's and the 4546B pack, declared in
`scripts/import-donor-model.py`, and Subnautica Ember's, declared in
`scripts/convert-java-model.py` and worn by natural spawns. Ember draws its Sea Dragon, Reefback
and Sea Emperor as one model each, and its Reaper and Ghost as a head with a row of segments
behind: six for the Reaper, fourteen for the Ghost. Those two are drawn the same way here, the
head's model at the front of the body and the segment's model repeated behind it at Ember's own
distances (`Trail`, `FaunaRenderer`). A body drawn in pieces bends: each part keeps its distance
from the one ahead and follows it, so the row trails the head round a turn, and the boxes a diver
hits bend with it. A body drawn as one model stays straight, so its boxes match its drawing.
Ember's Ghost is drawn as Ember draws it, translucent with its own skin added at full brightness.
Animations play on the occasions Ember plays them: its Ghost runs a second loop for as long as it
hunts, and its Reaper shows a roar when it roars. The Reaper's strike is the animation Ember plays while
it holds its prey: played once at a bite, and over and over through a grab. A segment points where
the body points, down a dive as well as round a turn. The 4546B variants move as that map's did, on a posed host; the Sea Treader is one of them. **All twenty variants have been stood up in a client and measured from above**, nose and tail against
markers at the animal's own height. Ember's Reaper and Ghost came out 76 and 96 blocks long and are now 55
and 107; ten other scales were out by up to a third and are corrected; and every model drawn whole sat
with its head near the animal's middle, half a body behind the boxes a diver hits, because its donor drew
it from the shoulders back. Each is now set forward by a measured distance (`FaunaVariant.renderOffsetForward`),
so that all lie within a few blocks of centred. Lengths are right to about a twentieth: a tail in mid-stroke
moves the figure that much, and the 4546B Sea Emperor's more, whose last correction was not measured again.
Not checked there: any of them swimming, in water, hunting or seizing, and the Sea Treader walking. Their sounds are vanilla ones standing in.

**What the leviathans do not do yet**, each of which the game has:

| Missing | What the game does | What stands in |
| --- | --- | --- |
| The Reaper's grab | Where its next bite would kill a diver it seizes them instead, and it seizes a Seamoth and shakes it. | The diver's is built. The Seamoth's and the Prawn Suit's wait for there to be one. |
| The Sea Treader's herd routes | Herds follow set paths through the Sea Treader's Path, its tunnel and along the Grand Reef's edge, pausing to graze. | The herd, without the routes: they keep company and graze, but each herd wanders round where the game places it. The paths are not in the data this mod reads. |
| The flora on the Reefback | Plants and coral grow on its back, and fall to the seabed when it dies. | Its back is bare. |
| The Ghost and the Cyclops | A grown one pushes, drags and overturns the submarine. | Nothing: there are no vehicles yet. |
| The Sea Emperor's voice | It speaks to the diver telepathically. | Silence. The pack recorded it nine times and gave none of them a far take, and a voice here is a near and a far. |

**The Sea Treader turns up shale, and treads on things.** The game has it spawn "0-3 Shale
Outcrops" with each step, which "slowly sink back into the ground after a short amount of time",
and its perk in the wiki's own infobox is exactly that: *Unearths Shale Outcrops*. Here a step in
three brings up none to two lumps within a couple of blocks of its feet, and each sinks back after
half a minute. The sinking is not decoration - it is the balance. A herd that left permanent shale
would turn the Sea Treader's Path into a quarry, and the game's treaders are a renewable source
precisely because what they leave does not last.

It takes back only its own lumps, which it remembers and saves with itself, so a diver who mines
one and builds there keeps what they built, and a natural outcrop that happens to share the spot
is never in that list. What is left behind is the water the lump displaced, not an air pocket. It
holds at most six at a time.

Treading hurts 6 of a diver's 20, with a second between treads, and it spares other treaders: a
herd walks close together and the game's do not trample each other. Both of these hang off the
step, which is the same hook its footstep sound uses.

**It walks in a herd, though not on the game's routes.** "The Sea Treader travels in herds", and
those herds "follow predetermined paths" through the Sea Treader's Path, the biome's cave system
and the edge of the Grand Reef. The paths are not in the data this mod reads and are still not
built. The herd is, and it is the half a diver actually sees: a treader that has wandered away
from company closes the gap and then goes back to grazing.

Which one leads is settled by a rule that sounds arbitrary and is not. Each follows the nearest
treader with a lower id than its own, which is a total order, so there is always exactly one
animal that follows nobody and the rest close on it directly or through each other. Two animals
each walking towards the other is how a herd ends up oscillating on the spot; an order is the
cheapest way never to have that. Which of them leads does not matter. That one of them does is
what makes it a herd rather than a crowd.

**The Sea Dragon breathes fire.** The game calls it the Fire Breath and describes "a sustained
barrage of small fireballs covering a wide area" that "can deal lots of damage in a short time",
after which "it will often swat the vehicle soon after". So it is the near answer where the molten
rock is the far one: within twenty-four blocks of its mouth and not already in it, the dragon opens
wide and breathes for three seconds - eleven fireballs, one every fifth tick, each thrown up to a
fifth of its speed wide of the aim. Any one of them is two of a diver's twenty against the single
rock's eight, and most of them miss somebody who keeps moving; standing in all of it is what hurts.
Its arm comes free the moment the mouth closes, because the game's follows the breath with a swat.
The fireballs are the lava lizard's spit, which has already cooled and lights nothing.

**A mouth attack is now measured from the mouth.** `Leviathan.fromMouth` exists because
`distanceTo` measures from the middle of the body, and on a 112-block animal the Sea Dragon's teeth
sit some fifty-four blocks ahead of its position - so a diver "twenty blocks away" can be beside its
ribs and nowhere near being in front of it. `reaches` was already doing this arithmetic inline and
now shares it. **Both of the Sea Dragon's throws use it**: the breath within twenty-four blocks of
the mouth, the molten rock between sixteen and fifty-six of it. The rock used to measure from the
body, which meant it could spit at something behind its own head; it was left that way for one
commit rather than have an attack's range change as a side effect of building a different one, and
then changed on purpose. The two bands overlap between sixteen and twenty-four blocks, which is
deliberate: the breath is checked first and wins while it is off its pause, and the rock is what
the dragon has the rest of the time.

What still measures from the body is right to: how far it notices a diver at all, and the swat,
which is an arm against its flank.

**Five of the seven leviathans have their own voices**, which is the one thing about a Reaper that
everybody who has played Subnautica remembers: it is heard long before it is seen. Until now that
was a ravager's roar. The 4546B pack recorded the Reaper, the Ghost, the Sea Dragon, the Reefback
and the Sea Treader near and far - the Ghost under the species' older name, ghostray - so all five
go out per listener through `CreatureVoices` like the twelve smaller species, and the Reaper's own
roar on a charge and on being hurt is now its own three takes rather than vanilla's.

Two of their moments were recorded as events and are wired to the moment rather than to a timer.
The Reaper's **grab** has a recording of its own, which plays as it seizes a diver, with the roar
through it. And the Sea Treader's **step** is the only footstep here with a far take, which it
earns: a crawler's step plays at vanilla's step volume and carries about two blocks, while this
animal is twenty metres tall and the game's herds are heard coming. So its step goes out per
listener too, where a crawler's does not.

The Sea Emperor is the one the pack recorded that stays silent. It has nine takes and no far one
among them, and a voice here is a near take and a far take; a one-sided voice would want a path
through `CreatureVoices` that does not exist yet. The same gap keeps Subnautica Ember's own
recordings out - a `gasopod_fart`, a `riverprowler_ambient` and more sit in that donor unused.

One file in the pack is not what its name says: `sea_treader_c.ogg` is an MP3 behind an `.ogg`
extension, which Minecraft cannot play. The import script reads the Vorbis header to record each
file's channels and rate, so it refused the file outright rather than shipping something silent.
That take and its distant partner are dropped and the Sea Treader has two voices instead of three.

## The quiet half of the reef

Seven predators and one prey fish is not an ecosystem, so four species went in together. They
share `PreyFish` where they can and differ where it matters, because four sets of flee numbers
would have been one species wearing four skins.

- **Bladderfish** (0.5 m) - the easiest thing in the water to catch: four blocks of patience and
  a slow retreat. It is what a diver filters for water later, so it is deliberately not a peeper.
- **Hoverfish** (0.6 m) - holds its place on six legs a side, wandering in short hops rather than
  crossings. The flattest creature in the mod; every donor draws it under a tenth of a block
  thick.
- **Rockgrub** (0.2 m) - the smallest, and the only quiet one that does not flee at all. It keeps
  to the floor instead: left to a swimming goal it would drift up the water column, which is the
  one thing an animal named for rock must not do. It emits no light; that is a biome decision.
- **Cuddlefish** (0.8 m) - the only creature here that comes *to* a diver. It notices one at
  twelve blocks, swims over, and keeps two and a half blocks' company. Not tameable and not
  hatched from an egg: both need items and a container, which is P10's.

Seventeen donor models between them, and the cuddlefish is the first species measured down its
vertical axis - it is drawn hanging, so its length is its height.

## The small fish

Four more, and with them every common small fish of Subnautica's shallows and reef is in. Each
does one thing the others do not:

- **Boomerang** (0.5 m) - swims in shoals. `ShoalGoal` keeps it with its own kind: every fish
  in range follows the one with the lowest entity id, which they all work out alike, so a shoal
  holds together instead of splitting into pairs chasing each other. A diver scatters it and it
  regathers. The first creature that pays attention to another of its species.
- **Holefish** (0.8 m) - the largest and sturdiest, six health, unhurried: long crossings and a
  slow retreat.
- **Reginald** (0.6 m) - the quick one of the reef. It notices a diver at seven blocks and leaves
  faster than anything else that flees.
- **Eyeye** (0.4 m) - watches you. Within eight blocks it keeps its eye on the nearest diver, and
  only leaves when they are within three.

Twenty-six donor models between them, eight boomerangs alone - every donor that drew a fish drew
one. The first models taken from zoli2D's Java rather than its files are here too: single bones
inside its renderers. The wiki gives no length for any of the four, so theirs are estimates set
against the fish already in (see `docs/porting-creatures.md`).

## The sand shark

The first creature that is not there until it is. Left alone over ground it could dig - sand,
gravel, clay or dirt - it swims down and settles into the seabed, where the renderer sinks it so
only its back shows. It stays down for anything further off than six blocks and comes up through
the sand for anything closer, throwing up a cloud of whatever it was lying in. Over stone it
cannot hide and behaves like any other predator, which keeps invisible animals out of places the
player has no way to read.

Armoured rather than healthy: 70 health behind 6 armour, against the crabsnake's 100 behind 4.
Two of the four donors drew a buried pose - `subnautica_flow` calls it `hide`, `se` `idlesand` -
and the variant plays its own.

## The biter and the blighter

Two small hunters that bite and leave. They share `Skirmisher`, which does two things:

- **It bites and leaves.** After every bite it swims clear for two seconds before coming round
  again. The game itself lets either bite at most once every two seconds.
- **It does not stay to be hurt.** Anything that hurts one sends it off for eight seconds, the
  game's own flee time and `mcnautica`'s too, so a diver who fights back scatters the fish they
  hit.

The **biter** hunts in packs of two or three, as the game has it. Members keep company through
`ShoalGoal`, as the boomerang does, and when one takes a target every idle member within twelve
blocks takes it too - passed on through the pack, so a straggling one joins in without any one
fish reaching all of it. The break after each bite is what keeps that fair: a pack's bites come
in turns. It notices a diver from twenty blocks, the game's figure.

The **blighter** hunts alone. The game calls it more solitary and less aggressive than the biter,
so it neither keeps company nor shares its quarry; it was first built as a biter pack in another
skin and corrected once the game's own description could be read. It notices a diver only within
eight blocks (`mcnautica`'s figure for the game's shorter range), is slower, and carries `se`'s
three armour, so it is something you swim into rather than something that comes for you.

Both have ten health and bite for two: the game's seven of a diver's hundred is a point and a
half of Minecraft's twenty. Both are a metre and a half long, the biter's figure in the wiki's
size table; the blighter has none of its own and takes its cousin's.

Every donor drew the blighter on its own biter's body, so the two species share six geometries
and differ in skin; the 4546B pack, which dressed both, is the exception. Biters spawn in packs
of two to three on the Grassy Plateaus, the Mountains, the Crash Zone and the Jellyshroom Cave,
and blighters singly in the Blood Kelp Zone and its caves, as the wiki has them.

## The crawlers

The first creatures that walk. The **cave crawler** and the **blood crawler** share `Crawler`,
which undoes what a fish is given: a ground navigator that paths up walls instead of a swimming
one, the ordinary walking controls, air that never runs down - the game has both live on land as
readily as in the sea - and a sink of half its weight in water, where vanilla lets a mob drift
down at a sixteenth and a crawler that leapt would hang there for seconds. They walk the seabed at
walking pace through vanilla's `WATER_MOVEMENT_EFFICIENCY` and climb whatever they are pushed
against, underwater as on land, which is how the game describes both.

The **cave crawler** lunges, `mcnautica`'s leap at where its target stands rather than where it is
going - the game says its jump does not lead, so a diver who keeps moving is rarely hit - and its
bite throws hard, as the game says it does on land. It notices a diver at twelve blocks, and fire
does not hurt it. The **blood crawler** does not lunge; it is quicker on its feet, as the game
makes it, sees sixteen blocks, and stands taller than a diver on its legs.

Both have 25 health, `subnautica_flow`'s figure: the game gives each fifty, which here would make
one as hard to kill as the stalker the game makes six times tougher. Both bite for 1, the game's
five of a diver's hundred. Eleven variants, six cave crawlers and five blood crawlers. The
4546B map built both as spiders disguised as players, the body worn as a helmet and the legs held
in either hand, and `DressedRenderer` draws them so on a skeleton's pose, which has a player's.

A walker shows something a fish hides: whether it stands on the floor. Each variant is lifted by
the lowest point of its model at rest, bone rotations applied, and all eleven were checked
standing on a stone floor in a running client. Blood crawlers spawn in twos and threes in the
Blood Kelp Zone, its caves and the Ghost Forest; cave crawlers on the islands, in the Dunes and
their caves, the Crag Field and the Underwater Islands' caves. The Aurora waits for P11.

## The lava zone's pair

The **lava lizard** wears the lava it swims through. The game gives it a shell of hardened lava
that acts as armour and breaks to a knife, and says the same lava lets it spit molten rock, so here
the crust is one thing and both follow from it. With its crust it has five armour and spits a
cooled chunk of lava at a diver five to sixteen blocks off before closing to bite; a blow struck by
hand breaks the crust, and until it touches lava, magma or a vent's molten rock again it has
neither, only its bite. The spit is vanilla's small fireball with its arrival replaced: it does the
lizard's damage and lights nothing, since it has cooled. Bite and spit are each the game's thirty
of a hundred, six here; 35 health keeps it under the stalker, as the game's 200 against 300 does.
It notices a diver at eighteen blocks. Every donor draws it swimming, so it swims.

The **lava larva** is the game's parasite with nothing to feed on: it latches onto vehicles and
drains their power, and there are no vehicles yet. Until then it drifts, keeps away from divers
and flees when hurt. Its length is an estimate, a metre; the wiki has none.

Both are fire-immune and spawn in the Inactive Lava Zone, its Corridor, the Lava Castle and the
Lava Lakes: larvae in twos to fours, lizards alone. Nine
variants - Flow's, Ember's and mcnautica's of both, zoli2D's lizard, and the 4546B map's two,
which held the larva and held the lizard's body while wearing its head on a zombie - each checked
in a running client.

## The grand reef's hunters

The **boneshark** charges whatever it sees. It hunts divers within twenty-four blocks and prey fish
alike, and once its target is six to twenty-two blocks off and in sight it screeches and throws
itself at it for a second and a half - `mcnautica`'s burst - before the ordinary chase resumes; a
diver who circles out of its sight loses it, as the game's advice to swim in circles expects. It
goes for its own kind too, rarely and only to butt: one bite and it lets go. Bite 6, the game's 30
of 100; health 35 and six armour, between Flow's none and `se`'s twenty.

The **crabsquid** answers light with an electromagnetic pulse. It goes for a diver within ten
blocks, or twenty-four with a lit flashlight, and eats prey fish; when anything within sixteen
blocks holds a lit flashlight on it - within about twenty-five degrees, in sight - it pulses, and
every powered item within twelve blocks, a player's whole inventory or another creature's hands
and armour, drops to nothing for ten seconds and then gets all of it back. A flashlight goes dark
with it and stays off until switched on. Slash 8, the game's 40; health 80, the game's 500 against
the stalker's 300. The vehicles and bases the game's pulse also shuts down wait for P9.

Both spawn alone: the boneshark on the Grand Reef, the Bulb Zone, the Mushroom Forest, the Crag
Field, the Crash Zone and the Underwater Islands, the crabsquid on the Grand Reef and the Deep
Grand Reef, in the Blood Kelp and in the Lost River's Corridor and Ghost Canyon. Twelve variants -
Flow's, zoli2D's and the Bedrock add-on's as files, `se`'s and
`mcnautica`'s from Java, and the 4546B map's, a boneshark body held with its head worn and a
crabsquid top worn with a set of legs in each hand - each checked standing beside a marker post in
a running client. The crabsquid is fifteen metres along its longest side, since zoli2D and `se`
draw it upright, and each variant carries a lift that stands the model on its box's floor: the
donors' origins run from the feet to the mantle. That check found the lift was never scaled with
an individual's size, now fixed in `FaunaRenderer`, and that a dress taller than its capped box was
centred on it with its legs in the ground; `DressedRenderer` now stands such a dress on the floor.

## The last three large species

The roadmap named what was missing by species - "the rest of the large predators - river prowler,
warper - and the leviathans" - so these are the two it named, and a third that filled a hole it had
not: with seven hunters and ten kinds of prey, nothing in the water was simply *minding its own
business*.

The **gasopod** is that. The game calls its attitude defensive, it has no bite at all, and three
hundred health - fifty here, on the scale that made the boneshark's two hundred thirty-five -
makes it the toughest thing in the Safe Shallows. What it has instead is its tail. Crowd it and it
sheds three of the pods growing round its tail; each sits where it was dropped for three seconds
and then bursts into a cloud of acid three blocks across that poisons whatever is in it, diver and
fish alike. Two details out of the game make it a creature rather than a damage radius. It answers
only to what comes at its **front** - a cone of ninety degrees either side of the way it is facing,
so a diver who keeps behind it can swim alongside it all day - and it sleeps: at night its reach
drops from six blocks to two and it slows to a drift, which is the game's "most commonly stop in
the water, giving the indication that they are sleeping". The pods are vanilla `AreaEffectCloud`s
with a fuse, which is what that entity's wait time is for. A gas pod in the game is also an item a
diver can snatch before it goes off; that is P10's, and these can only be swum away from.

The **river prowler** and the boneshark are close kin, and the interesting question was what makes
it a second species rather than a second skin. The game made it as the Lost River's boneshark - it
was called the Lost River Bone Shark, then the Spine Eel, and shipped running the boneshark's AI
and playing its sounds - and its data bank entry is what separates them, twice. "It will
aggressively keep its jaws facing its opponent": where the boneshark here is lost by a diver who
circles out of its sight, the prowler keeps its target whether or not it can see it and turns its
head to it every tick, so it never shows a flank. And "its eel-like torso is highly vulnerable,
consisting predominantly of spinal column and cartilage": the boneshark's plates are worth six
armour here and the prowler has none at all. Harder to shake, easier to kill, and quicker than the
boneshark besides, which is the rest of what the entry says - "a fast, agile predator discovered at
great depths". It lives only in the Lost River, in the five of its biomes the wiki lists.

The **warper** is the first creature here that does not have to swim to reach a diver, or to be rid
of one. It opens a gate. Past six blocks it stops swimming and simply appears within three blocks
of what it is hunting, on a six-second count, so distance is no defence - every other hunter here
can be outswum and this one cannot. And a claw that lands sends the diver ten to sixteen blocks
away through the same gate, which is the game's warper pulling one out of a vehicle, with no
vehicle to pull from yet. It is not damage and against a diver with air it is barely a setback;
what it does is take the fight away from whatever the diver was doing. Both gates search up to
twenty-four spots for water the traveller fits in and give up quietly if none is clear, because a
gate that drops a diver inside the rock of the Lost River is a drowning rather than a warp, and
both refuse anything more than twice its own height, as the game refuses anything larger than
itself. Its claws are deliberately weak - a stage-two claw is 23 of a diver's 100, five here - since
a warper that could only claw would be a slow stalker with a strange shape. The game turns its
hostility on a diver's infection stage, passive at one and at five and aggressive between; there is
no infection until P12, so it is simply aggressive, and that gate is one more thing P12 owes.

Thirteen donor models between the three, and two of them were already waiting: an earlier pass took
the Bedrock add-on's gasopod and river prowler ahead of the creatures themselves, which is the
first time that foresight has paid for itself. All three default to Ember's model, which drew every
one of them.

The warper is the species most likely to be invited into an Overworld without being read about
first, so the configuration says plainly what inviting one means.

## Size

Every creature is scaled to its species' length from the Subnautica wiki's size table, one block
to the metre: rockgrub 0.2 m, bleeder 0.25, peeper and bladderfish 0.5, hoverfish 0.6, crashfish
0.7, cuddlefish 0.8, biter and mesmer 1.5, stalker 4, sand shark 4.5, ampeel 15, crabsnake 25.
Where the table has no figure - the eyeye, boomerang, reginald, holefish and blighter - the length
is an estimate against those that do, and `docs/porting-creatures.md` marks it. Each donor variant carries its own `Body(scale, width, height)`, measured from the
model with bone rotations applied, so the hitbox is the drawn animal rather than a guess - capped
at four blocks, past which a box covers open water instead of a creature.

Individuals differ. A synced, saved `Size` multiplies both the drawn model and the box, rolled on
every spawn from `natural_size_variation` (default 0.15 either way, 0 for a fixed size), with two
draws averaged so most are ordinary and the extremes are rare.

## Sound

A sound registry, ten events, and fourteen donor recordings behind them: the seaglide's motor, the
scanner working and finishing, gear sealing, charge moving, a switch, the PDA calling the air down
at a half, a quarter and a tenth of a lung, and four takes of breathing through a tank.

Gear sounds are sent to the diver who caused them rather than played into the level. Not style:
the donor files are mostly **stereo**, and Minecraft does not attenuate a stereo sound with
distance, so one played into the world is heard at full volume across the map. `GearSounds` holds
that reasoning, and `scripts/import-donor-sounds.py` prints each file's channel count.

## Rendering

Underwater rendering in every biome's own colour - the hue is the biome's authored
`water_fog_color`, read at the camera and eased over about 1.5 seconds at a border, with one
absorption curve darkening it and closing the view as the diver descends - an oxygen HUD layer, creature voices that change recording with the listener's distance, event sounds tied to a bite, a growl or a blast rather than to a timer, a vignette layer and
the mesmer's hypnosis overlay, and the compass tape a chip asks for — all in the GUI pass, which is why they behave the same with
shaders, with Sodium alone and with neither. A lit flashlight is part of this rather than part of
the world: it opens the fog out and lifts the water's colour through the same viewport events, so
there is no moving light block for Sodium and Distant Horizons to fight over.
**No rendering mixins** - the package holds only a `package-info`. Iris is reached through a
compat class behind a presence check.
Checked on seven rendering stacks, from plain vanilla to Distant Horizons with a pack: the colour
and the view distance the renderer is handed are the model's at every depth on every one of them,
each of the four client switches withdraws its own half and nothing else, and our rendering costs
between 0.04 and 0.33 ms a frame. `scripts/render-check.py` is the pass and
`docs/test-bridge-baseline.md` the numbers. A pack still owns the picture, and most of them own it
outright: of the four tried, only Sildur's carries our water into the frame, while Complementary
and both SEUS variants draw their own. Measured by differencing the frame with our water on and
off, not by looking at it.

## Configuration

Five sections: `dimensions`, `other_dimensions`, `creatures`, `survival`, `presentation`.
Ten feature categories gate automatic behaviour: natural spawns, plants, structures, resource
deposits, terrain features, story, custom oxygen, ambient pressure, automatic tank handoff and
progression gates. `docs/configuration.md` owns the defaults.

## Compatibility

Sodium, Iris, Distant Horizons and JEI are each checked for presence before anything touches
them. The jar loads on a dedicated server; client-only code sits behind `Dist.CLIENT`.

Below the surface of our ocean, Distant Horizons' far terrain shows sky through its water and
stripes the near sea floor. While the underwater fog is drawing, `DistantHorizonsCompat` holds
Distant Horizons' far fog opaque in the water colour and keeps its LODs out of the vanilla render
distance, through the API's overrides, so the player's own settings come back the moment they
surface or leave. It follows the client `fog` setting. Compiled, not yet checked in a client.

In the Crater it also switches Distant Horizons' cave culling off, above the water as well as under
it. That option leaves out whatever lies below a set height without light from the sky, and under
a sea that is the water beneath anything: the Floating Island was drawn as a pillar down to the
seabed, each Tree Mushroom as a solid drum, an arch filled in. Seen right with Distant Horizons
3.4.1 at its own defaults.

## Tooling

| Tool | Purpose |
| --- | --- |
| `scripts/import-donor-model.py` | Declares every donor import; can hide unwanted bones and write a still pose. |
| `scripts/convert-java-model.py` | Recovers models that donors keep in Java, from source or compiled class, and samples a donor's procedural animation into keyframes. |
| `scripts/survey-donor-models.py` | Regenerates `docs/donor-models.md`. |
| `scripts/import-donor-item-textures.py` | Declares every equipment icon's donor, path and licence; `--check` says whether a shipped icon still matches it. |
| `scripts/import-donor-sounds.py` | The same for sounds, and prints each one's channel count. |
| Test Bridge | Drives and screenshots a live client over loopback HTTP, for visual checks. It has no right-click, so an interaction is tested by posting its event in a game test instead. |
| `installShaderPacks` | Puts 22 pinned shader packs in `run/shaderpacks`. |

## Testing

`./gradlew runGameTestServer` runs 116 game tests. SonarLint runs as part of `build` but fails
nothing, so its output has to be read: `grep -E "^(ERROR|WARNING): \[" build.log`.

## For players

`playing.md` is the player-facing guide: how to get in, how the survival loop works, what each
piece of gear does, and what lives down there. Keep it in step with this file.

## Not built yet

Vehicles, base building and power, structures (lifepod, wrecks, Aurora), the story and ending,
Below Zero and Subnautica 2 content. Within what exists: leviathans, near/far sound switching,
loot tables, the crashfish's coral tube and the bleeder's latch. `roadmap.md` has the order.
