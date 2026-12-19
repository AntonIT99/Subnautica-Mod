# Porting a creature from a donor

What P8's first fish cost, written down so the next one does not cost it again. Everything here
was established by doing it: where a claim was checked in a running client, it says so, and where
it was reasoned out and turned out wrong, it says that too.

Read `docs/resource-inventory.md` for what each donor holds and
`../Resources/Inhalt-der-Resources.md` for what is in it by name. This file is about getting one
creature from there to here.

## The order to do it in

1. **Find every donor that has the creature**, not just the ones with a model file. Search the
   archives for the name across `.geo.json`, `.animation.json`, `.png` and `.class`. Ten archives
   hold something called peeper; four ship geometry. Stopping at those four left nine peepers out.
2. **Decide what each donor can give.** A donor with a `.geo.json` gives a model directly. A donor
   with only textures and compiled classes still has its model - in Java - and
   `scripts/convert-java-model.py` recovers it. A donor with only a texture and no model anywhere
   gives nothing usable, because a texture needs the body it was drawn against.
3. **Check for duplicates before importing.** Compare the md5 of model and texture, and failing
   that the set of cubes. `mcnautica`'s peeper is byte-identical to `lostriver`'s; Minenautica's
   two builds are the same fish with the pivots moved. Both would have been an extra variant and
   nothing to look at.
4. **Import or convert**, declaring each one as a row in `scripts/import-donor-model.py` or
   `scripts/convert-java-model.py`. Never edit the assets by hand: the table is what keeps the
   files and the record from drifting apart. A Bedrock add-on's `models/entity/*.json` and
   `animations/*.animation.json` are already GeckoLib's format and import as they are. The
   importer rewrites every row, not only the new ones, and writes JSON with different line
   breaks from the committed files; run `./gradlew spotlessApply` straight after, and `git status`
   shows only what really changed.
5. **Look at it in a client**, side by side with a model known to be right. This is not optional.
   Every fault below renders a wrong model rather than failing, so nothing here is believed until
   it has been seen.

## Never put one donor's texture on another donor's body

A texture is drawn against one model's UV layout and is nonsense on any other. This was tried as
a shortcut for the nine peepers whose donors shipped no model file, and all nine looked wrong.
Recovering the real model is the only honest option; if that is impossible, drop the variant.

The other direction is fine: one donor's second skin on the same donor's body. Some species are
drawn that way by every donor that has them - the blighter is the biter's model with another
texture in all five, and the donors say so in their own code (a blighter renderer that bakes the
biter's model, a class named `ModelBiterBlighter`). Check the renderer before converting a
species twice; for those two it saved four conversions that would each have produced the same
boxes.

## Recovering a model from Java

`scripts/javamodel` reads a donor's entity model and writes the geometry GeckoLib loads. The
reader and the writer are separate, so supporting a new era of Minecraft's model API means adding
a reader and nothing else.

```python
from javamodel import read_model, write_geometry
model = read_model(path)                      # .java, or .class when there is no source
write_geometry(model, "peeper_ember", out)
```

Prefer the source. 23 of the donor archives ship one, with 784 model classes among them, and the
source is exact where the bytecode is inference. The class reader exists for the archives that
have no tree.

### What the conversion has to get right

- **Y flips, X does not.** Minecraft hangs entity models from a point 24 units above the feet and
  counts downwards, so `y_out = 24 - y_in`, and a box has to be given by the corner that is lowest
  once flipped. X and Z are unchanged.
- **Rotations are passed through unchanged.** This is the one that looks wrong and is not.
  GeckoLib negates `rotation.x` and `rotation.y` itself while loading, and the entity renderer
  mirrors them again with `scale(-1, -1, 1)`; the two cancel. Converting them here as well negates
  them twice, and the symptom is rotated parts hanging in the air beside the model rather than
  attached to it. Found by putting three conventions side by side in one client.
- **`inflate` hides inside `new CubeDeformation(0.2F)`.** It is `addBox`'s last argument and it is
  not a bare number, so a reader that only takes numbers drops it silently.
- **The donor's render scale is part of the model and is nowhere in the model class.** Look in the
  renderer: a `scale()` override in modern code, `GlStateManager.scale(...)` in
  `preRenderCallback` in old code. Minenautica halves its peeper, Ember draws its arctic peeper at
  1.2. Set it in `FaunaVariant.renderScale()` so GeckoLib can use the original cube dimensions
  for box UVs. Resizing the cubes changes the rectangles GeckoLib samples from the skin.
- **The third argument to a renderer's `super(...)` is the shadow radius, not a scale.** Both are
  often `0.5F`. Mistaking one for the other silently halves a model.

### The check that catches what reasoning misses

Convert the same model from the source and from the compiled class and compare the output. They
should be byte-identical. That disagreement is what found the dropped `inflate`, after the source
reader had looked correct for a day.

### The fault that leaves no trace: a rotation helper spelled another way

The older donors rarely assign `rotateAngleX` directly. They call a helper they generated
themselves, and it is spelled three ways - `setRotation`, `setRotationAngles`, and MCreator's
singular `setRotationAngle`. Miss one spelling and every rotation in the model is dropped. The
conversion still succeeds, the bone count still matches the donor, and nothing warns: the model
simply comes out as a heap of axis-aligned boxes. Below Zero's bleeder arrived as five detached
blocks that way, and every entity in that donor uses the same helper.

The tell is in the bone names. Blockbench calls a rotated cube's bone `cube_r1`, `cube_r2` and so
on, so a model full of `cube_rN` bones with no rotation on any of them has lost them. Check for
that before looking at the thing in the water - it is faster, and the eye forgives a lot at the
size these creatures render.

### A donor may keep several bodies in one file

Blockbench lets a modeller park unused parts off to the side, and some donors use that to hold
several versions of a creature in one geometry: CrashfishMod's file has `body_large`, `body_mid`
and `body_small` as three separate root bones, the last two sitting sixteen blocks to either
side, and the mod shows one at a time from code. Imported as it comes, all three render at once
and the creature looks like it came apart in mid-water.

The tell is more than one root bone - a bone with no parent - with pivots far from the origin.
`scripts/import-donor-model.py` takes a `hide` list for this, which drops the named bones and
everything under them at import, so the file on disk stays a reproducible copy of the donor's
rather than something edited by hand afterwards.

### Donors disagree about size more than about anything else

The stalker is drawn at six to ten blocks long by four different donors, where Subnautica's is
about four metres. Only one of the four scales its own model, and the rest render it as it comes.
Left alone, putting them side by side compares scales rather than models, and the creature does
not fit the world either.

`FaunaVariant.renderScale()` is where that is settled: each variant names the factor that brings
its model to the length the creature should be, and `FaunaRenderer` applies it per entity rather
than per renderer, because one renderer draws every species. Where a donor states its own scale,
use that - it is part of the model. Where none does, pick one target length for the species and
scale every variant to it.

### Test the test before believing it

Two creatures looked broken - neither would bite a diver in the water - and both were fine. The
diver had been given `resistance 4`, which is Resistance V, which is total immunity: the bites
landed and did nothing. A failing observation about a creature is worth one look at the
measurement that produced it before anything is changed in the creature.

The cheaper check is a game test. `aHunterBitesWhatItIsAimingAt` sets the target by hand and puts
the prey within reach, so it answers one question - does the melee goal land a blow - and it
answers it in a second, every build, for good.

### A donor that computes its animation still has one

The older donors state no animation; they compute one, every tick, inside `setRotationAngles`:

```java
this.tail.rotateAngleY = MathHelper.cos(limbSwing * 0.6662F) * limbSwingAmount;
```

There is no keyframe to read, so these creatures used to arrive as still poses. But the curve is
fully determined - amplitude, frequency, phase - so `javamodel.procedural` samples one period of
it into keyframes. That is the donor's own animation, not one invented here. It runs
automatically in `convert-java-model.py`: keyframes first, the curve second, a still pose only
when the donor has neither.

Three things are worth knowing before trusting its output.

- **Runtime scalars are taken at one.** `limbSwingAmount`, and `limbSwing` where it multiplies
  rather than drives, say how hard the creature is swimming. One is the animation for a creature
  under way.
- **The swing often hides inside a bracket.** `bone.rotateAngleX = bone.rotateAngleX + (-0.05F +
  -0.05F * cos(...))` has the rest pose in the first two terms and the swing in the third. Read
  the whole expression as a sum and take only the term holding the trig call, or the amplitude
  comes out as one radian - 57 degrees - and the creature thrashes.
- **The method is named four ways.** `setRotationAngles`, `setupAnim`, `setAngles`, and the
  obfuscated `func_78087_a` and `func_225597_a_`. Below Zero uses the last of those, and missing
  it looks exactly like a donor that never animated.

A donor that assigns no rotation at all is a different case and keeps its still pose: Below
Zero's bleeder is one, and lostriver ships animation files whose only entries are empty.

### The donor's renderer holds more than the scale

A model's scale is not in its model file; it is in the renderer, and so is its vertical offset.
Minenautica's stalker is modelled a whole block above its own origin and its renderer puts it
back with a `translate` standing next to the `scale`:

```java
GlStateManager.scale(1.5F, 1.5F, 1.5F);
GlStateManager.translate(0.0F, 1.0F, 0.0F);
```

Read both, or the creature swims a block above where it is - and it does so silently, because
nothing about it is an error. `FaunaVariant.renderOffsetY` carries the figure, in blocks. Only
one donor has needed it so far, so it defaults to nothing; a variant that needs one states it in
its own constant body rather than adding a parameter every other variant would pass as zero.

Remember that the third argument of an old renderer's `super(...)` is the shadow radius, not a
scale.

### A water navigation stops well short of the floor

`WaterBoundPathNavigation` counts a node as reached once the entity's box overlaps it, so a wide
flat animal is "there" while it is still two blocks above the sand. The sand shark's bury goal
pathed down, the navigation reported itself done at 2.5 blocks up, and the shark hung there
forever - the goal could neither finish nor fail. Path to the seabed, then swim the last stretch
deliberately with a small downward push, and judge arrival by the distance rather than by
`isDone()`.

### Read where the debugging went quiet, not only what it printed

The same bug first looked like the bury condition never coming true: a print inside `canUse` ran
three times and then stopped. The prints stopping *was* the answer - a goal's `canUse` is not
polled once the goal is running, so the silence meant it had started. Two guesses had already been
spent on the condition before the absence was read as evidence.

## How big a creature is

**One block is one metre**, as it is for the player at 1.8. Every creature is scaled to the length
its species is given in the Subnautica wiki's
[size comparison table](https://subnautica.fandom.com/wiki/Size_comparison), which is the only
list that covers the whole roster in one place and in one unit. Those the mod has so far:

| Species | Length | Species | Length |
| --- | --- | --- | --- |
| Rockgrub | 0.2 m | Mesmer | 1.5 m |
| Bleeder | 0.25 m | Stalker | 4 m |
| Peeper | 0.5 m | Sandshark | 4.5 m |
| Bladderfish | 0.5 m | Ampeel | 15 m |
| Hoverfish | 0.6 m | Crabsnake | 25 m |
| Crashfish | 0.7 m | Eyeye | 0.4 m * |
| Cuddlefish | 0.8 m, upright | Boomerang | 0.5 m * |
| Biter | 1.5 m | Reginald | 0.6 m * |
| Cave Crawler | 1 m, across | | |
| Blood Crawler | 2 m, across | Lava Larva | 1 m * |
| Lava Lizard | 5 m | Boneshark | 7 m |
| Crabsquid | 15 m, longest side | Warper | 5 m, upright |
| Gasopod | 6 m, along its length | Holefish | 0.8 m * |
| River Prowler | 7 m * | Blighter | 1.5 m * |

The leviathans are far past every figure above, and the box rule does not stretch to them: each has
the capped box amidships and a row of parts along the rest of its body (`Leviathan`).

| Species | Length | Species | Length |
| --- | --- | --- | --- |
| Reaper Leviathan | 55 m | Ghost Leviathan | 107 m, juvenile 67 m |
| Sea Dragon Leviathan | 112 m | Sea Emperor Leviathan | 180 m (the wiki: 160-200) |
| Reefback Leviathan | 70 m *, young a quarter | Sea Treader Leviathan | 20 m tall * |
| Sea Emperor Leviathan Baby | 5 m * | | |

The three marked are estimates too: the wiki's pages give them no length.

A leviathan's scale is set by measuring it, not by computing it from its model. The first scales
were computed from each geometry's extent and were out by up to a third: a model's longest extent is
often its width - a Reaper's mandibles, a Sea Dragon's arms - and its animation moves the tail a long way
from its rest pose. Stand the variant up with `NoAI` and `Size:1f`, photograph it from straight above with
and without the animal from the same camera, and take the difference: what changed is the animal, and two
marker blocks at its own height give the scale of the picture. The same frame shows where the model sits
on the body, which for every model drawn whole was far behind the middle; `renderOffsetForward` sets it right.

Two faults that pass every test and only show in a client, both met drawing Ember's Reaper in pieces:
a model drawn through `reRender` outside the renderer's own pass is turned to the animal's heading by
GeckoLib but **not scaled**, so a segment came out a third of the head's size; and turning it to its own
yaw on top of GeckoLib's turn looks right on an animal facing north and is a quarter turn out on one
facing west. Photograph a new arrangement at two headings, and after a turn as well as before one.

\* The table and the species' own pages give no length for these, so they are estimates set
against the fish that do have one: the eyeye smaller than a peeper, the boomerang a peeper's
size, the reginald a hoverfish's, the holefish as long as the cuddlefish, the lava larva a metre - mid-sized, as the wiki has
it, and well short of the lizard - and the blighter its
cousin the biter's, since every donor draws the two on one body. Correct them if a source turns
up; one number per species changes and the variants' rows are recomputed from it.

Every variant of a species is drawn at that one length, the 4546B dresses included: a dress
carries its length in its `dress/*.json`, set by its `Worn` row in `import-donor-model.py`. Two
were wrong until the table was checked against the models: the biter and blighter had been given
an estimated metre while the wiki could not be read, though the table says a metre and a half,
and the 4546B sand shark had been fitted to 7.7 m, the length one donor happened to draw, rather
than the species' 4.5. Measure every variant against this table after adding one.

**The longer horizontal side is not always the length.** Two species have now caught this rule
out, and in opposite directions. The cuddlefish is drawn hanging, so its lore figure is its
height; and the gasopod is drawn broader than it is long, because its side flippers span a hundred
and seven units against a body of seventy-one, so the longer horizontal side is its *width*.
Taking the flippers for the length drew every gasopod at two thirds of its size.

The reliable way to settle it costs one short script: print each bone's own extent and find where
the head and the tail sit. The gasopod's head is at one end of the z axis in every donor's rig and
its tail at the other, which answered it in a line. Do not reach for a ratio instead - fish here
run from 0.90 to 1.13 times as tall as long and the cuddlefish from 1.34 to 2.46, so a threshold
would separate those two cases and then decide the next creature silently, and be silently wrong
for the first one that is neither. The axis is stated per species in the measuring script, by
hand, because that is a judgement and not a measurement.

**Measure a model converted from Java in the client, not only on paper.** `geo.rotated_extent`
applies each bone's rotation, which is right for the mesmer's fanned wings and for every `.geo`
file tried, but wrong for `se`'s boneshark and crabsquid: it put the crabsquid's legs sixty-six
units below its origin when they hang nineteen, and scaled it to ten blocks rather than fifteen.
Their unrotated extent, which `convert-java-model.py` prints, matched what was drawn. Stand each
variant beside a marker post of the species' length and look.

**A model taller than its capped box needs a lift.** A swimmer's origin can sit anywhere in its
geometry - `se`'s crabsquid has it at the mantle, `mcnautica`'s twelve units above the legs - and
the box starts at the origin. The variant's lift, in blocks at its ordinary size, moves the model's
lowest point to the box's floor; `FaunaRenderer` scales it with the individual's size.

The species pages' own infobox `size` field is the item's inventory footprint, not the animal.

The table does not list the river prowler, and its own page gives no length either, so its seven
metres are the boneshark's figure. That is not a guess dressed up: the species was called the Lost
River Bone Shark while it was being made, and shipped running the boneshark's AI. Where a species
has no number of its own, the creature it was built from is a better source than a screenshot.

The page is community-written and not always consistent with itself, but it is
consistent with itself, which matters more than any one number: creatures are compared against
each other far more often than against a ruler.

### Working out a variant's numbers

Everything below comes from `javamodel.rotated_extent`, never from the stated extent.

1. **Say which axis the lore figure measures**, per species, and write it down beside the
   length. Almost everything here *swims*: it is drawn lying along a horizontal axis, so its
   length is `max(x, z)` and not its longest dimension - several fish are as tall as they are
   long once their fins are counted, and scaling a peeper by its height makes it a third too
   small. The cuddlefish *hangs*: it is drawn upright with its tentacles down, so its eighty
   centimetres are its height, and measuring it horizontally gave it a box two blocks tall.

   The two cases do separate cleanly in the numbers - fish come out between 0.90 and 1.13 times
   as tall as they are long, the cuddlefish between 1.34 and 2.46 - but the choice is stated per
   species rather than read off that ratio. A threshold would quietly decide it for the next
   creature, and quietly be wrong for the first one that is neither.
2. `scale = metres * 16 / length_in_units`.
3. The box, in blocks at that scale: `width = min(length, 4)` and
   `height = clamp(drawn height, 0.2, 4)`. A Minecraft hitbox has a square footprint, so the
   width already covers both horizontal axes and the height is only the vertical one - folding
   girth into the height, as the first version of this rule did, gave mcnautica's flat mesmer a
   box ten times its own thickness. The floor of 0.2 keeps a flat animal something the physics
   engine and the crosshair can both find. Past about four blocks a box stops describing an
   animal and starts covering open water, and nothing in Minecraft can give a twenty-five metre
   snake a box that follows its body - which is why `se` ships its crabsnake as two entities.
4. All three go into the variant's `Body(scale, width, height)` record. One parameter, so a
   constructor that already names six things stays inside what a constructor may ask for.
5. The entity type's own `sized(...)` gets the **default variant's** box: it is what a creature
   has before its variant is known, and what spawn placement tests against.

Doing this for the seven species already built changed every one of them. The bleeder had a box
four times its own height; the stalker, a four-metre animal, had one smaller than the mesmer's.
Scaling by lore length also fixed something that had looked like a modelling fault: the donors'
long creatures were drawn eleven times longer than thick and looked like ribbons, because they
had been squashed to five blocks. At fifteen and twenty-five metres they are as thick as their
donors drew them.

**A walker also needs its floor.** A fish drawn a little above or below its box is never seen to
be; a crawler whose feet are in the stone or an inch over it is the first thing anyone notices.
For a creature that stands, measure the model's lowest point at rest with every bone rotation
applied - not the stated extent, which leaves a splayed leg where it was before it turned - and
lift it by that, in blocks at the variant's scale, through `renderOffsetY`. `mcnautica`'s blood
crawler reaches nine units below its own origin once its legs are turned, and drawn as it came it
stood most of a block into the floor. Then check it standing on stone in a client: of everything
here, that is the one a game test cannot see. A walker's length is also its widest span, as
`max(x, z)` gives it, and for a crawler that is usually across the legs rather than along the body.

### Individuals differ

`Fauna` carries a synced, saved `Size` - a multiple of its variant's ordinary size - rolled on
every spawn from `natural_size_variation` (default 0.15, so 15% either way; 0 for a fixed size).
Two draws are averaged rather than one, so most are near ordinary and the extremes are rare; a
flat distribution makes a shoal read as a random assortment rather than a species.

It reaches the drawn model through the renderer and the box through `getDefaultDimensions`, which
are set in different places and can drift apart. `SizeTests` holds them together, because the
failure is quiet: a creature drawn larger than what you can hit looks like bad aim.

**A lore-sized giant will not fit a game test arena.** `basin` is nine blocks across and an ampeel
fills four of them. Shrink it with `setSize(0.25F)` and say so in a comment; the behaviour being
tested - a den, a discharge radius, a change of heart - is the same at any size.

### Riding a creature to find out where it is moves it

The bridge reports the diver's position and nothing else, so the trick for locating a mob is
`tp @s @e[type=...,limit=1]` and then reading the position back. It works, and on anything small
it also shoves the animal: the diver materialises inside it and the collision pushes it clear,
upward for preference. A rockgrub measured this way settled at exactly 2.00 blocks above the
floor three readings running - a tidy number produced entirely by the measuring. Server-side, in
a game test where nobody is standing on it, the same grub settles under a block from the rock.

Use it to find a creature that is far away and stationary, as the sand shark's probe does. Do not
use it to measure a distance that the teleport itself can change, and when a reading looks
suspiciously round, suspect the probe before the code.

### Put the probe's diver in survival before expecting to be attacked

No mob targets a player in creative, so every predator reads as broken. The sand shark's ambush
was measured three times against a creative diver and reported dead each time, at ten, five and
three blocks. Say `gamemode survival` in the probe itself and print the mode back, rather than
assuming the mode the world was set up in survived the setup.

### Park the probe's diver outside the creature's follow range

The sand shark would not bury in the client however long it was left, while the game tests said it
buried every time. The diver had been parked twenty blocks away to watch - inside the
twenty-four-block follow range, so the shark had a target the whole time and was hunting, not
idling. Anything that waits for a creature to lose interest needs the diver well outside its
follow range: eighty blocks, not twenty.

### Build the scene from the ground height you read back

The same probe, on its second run, hardcoded the sea floor at y -60 instead of reading the player
position after the world loaded. The pool was carved inside solid ground, the shark was never in
water and the diver suffocated. Both failures looked exactly like the creature misbehaving. Read
the height, build from it, and assert the diver is alive at every step.

### Check the diver is alive before believing anything a probe says

A dead player in the bridged client reads exactly like a harmless creature. Mobs do not target a
corpse, so every behaviour probe comes back negative, and the position readings keep working
because teleports still move the body. The crabsnake was declared broken twice on this: it had
killed the diver in an earlier step, and eleven probes after that - including a bleeder and a
stalker run as controls, which "failed" too - were measuring nothing at all.

Two habits make it cheap to avoid:

- Read `health` at the start of every probe and stop outright if it is zero. A control that fails
  is not reassurance that the subject is innocent; it is a sign the harness is broken.
- Give the diver `resistance 4` for any test of a predator, and a fresh world if one does die.
  There is no respawn through the bridge: the death screen needs a button nobody can press.

The same applies to the game mode. A creative diver is not a target either, which produces the
identical silent negative.

### A predator that does nothing is usually asking for a line of sight

`new NearestAttackableTargetGoal<>(this, Player.class, true)` reads like "hunts players", and the
third argument is `mustSee`. Underwater, with a big hitbox and an animal that lives low against
the floor, that sight check fails often enough that the creature simply never acquires anyone:
the crabsnake watched a diver hang eight blocks off its den for a hundred ticks and did not
move, and nothing in the log said why. The bleeder has carried `false, false` and a comment about
the murk since it was built; the four-argument form is the one to reach for.

It costs little here, because what makes these creatures fair is elsewhere - the crabsnake's
leash, the mesmer's look-away - and not in whether they can see through a rock.

### An extent is not a size: bone rotations move the cubes

`bounds` adds up cube corners where the cubes are *stated*, which is the right check on a
conversion and the wrong number to read a render scale off. A rig that states its limbs along one
axis and fans them out with bone rotations measures nothing like what it draws.

mcnautica's mesmer is the clear case: nine bones, four of them empty wings turned to -45, -135,
-225 and -315 degrees so the wings they parent spread around the body. Stated, it is 17 x 2 x 8.
Turned, it is 21.9 x 2 x 21.9. A scale read off the flat figure put it in the water at a third of
the size of the other three donors' mesmers, and the screenshot was what caught it.

`scripts/convert-java-model.py` now prints both, and the second is the one to use:

```
    9 bones, 21 cubes, texture 64x32, extent [-14.5, 5.0, -4.0] to [2.5, 7.0, 4.0]
    turned, it spans 21.92 x 2.0 x 21.92
```

`javamodel.rotated_extent(document)` computes it from the written geometry, walking each bone's
parent chain and turning the corners about every pivot on the way.

### A creature with its AI off is blind, so a sight-gated attack never fires

`getSensing().hasLineOfSight` is refreshed from the AI step, and every leviathan in a game test is
stood still with `setNoAi(true)`. So the cache is never filled, the mob sees nothing, and anything
written as "if it can see the target" simply does not happen however long the test ticks it. The
Sea Dragon's Fire Breath cost three builds to work this out: the dragon held its target, was seven
blocks from its mouth the whole time, and never breathed. A test that says only "zero fireballs"
cannot tell you which of those three it was; make it report its own state and one run answers.

The consequence is bigger than one test. **No game test here has ever exercised an attack gated on
sight**, the Sea Dragon's molten rock included, whatever the test names suggest.

The way out is the one `LeviathanTests` already uses without saying so: `swat` and `strike` are
public so that a test can call the attack directly, rather than building a world in which `tick`
decides to. `openWide` is public for the same reason. Test what the attack does; leave when it
fires to the client.

Two more things about that file, since both cost time:

- `empty.nbt` is **three blocks cubed**. Every leviathan test puts its entities well outside its
  own arena - a quarter-scale Sea Dragon is twenty-eight blocks long and its mouth is fourteen
  blocks ahead of its position - and into whatever the shared test world holds there, which may be
  a neighbour's arena. Fine for arithmetic; not fine for a ray, and not fine for anything that
  expects to be alone. Clear up what you spawn.
- A leviathan's middle and its mouth are nowhere near each other. `distanceTo` is the body;
  `fromMouth` is the teeth. For an animal 112 blocks long they differ by fifty-four.

### A game test cannot give a creature a player to react to

`GameTestHelper#makeMockPlayer` builds a `Player` and never adds it to the level. It is in no
player list, so `Level#getNearestPlayer` cannot see it, and it never ticks, so `isInWater()` stays
false however much water is around it. It exists for `useBlock`, which needs a holder for an item
and nothing else.

Anything whose behaviour keys on a player - the mesmer's lure, and whatever else follows - is
therefore not testable end to end in a game test. Two things do work:

- Pull the decision out as a function over plain values and test that. `Mesmer.isFacing` is the
  rule the hold turns on, and a test feeds it vectors directly.
- Check the behaviour itself against a real player in the bridged client, and measure it rather
  than looking at it. Teleport in, wait a fixed number of ticks, read the position back.

Keep the two halves of a measurement apart. The mesmer's first run showed the pull working and
then stopping, which read as the counterplay succeeding; it was the bite, which releases the hold
and starts a 600-tick pause. Looking away had not been tested at all.

### Two donors' models may be one model

`se`'s stalker has exactly the dimensions of `subnautica_flow`'s, re-rigged from 18 bones to 116.
Its ampeel has exactly the dimensions of flow's, re-rigged from 55 to 125. Twice is a habit, so
check the extents before treating two models as independent work: equal length, height and width
to the decimal is not a coincidence, and it tells you which donor to credit.

Measuring the extents is also how a species' scales get set, so it costs nothing to look.

## Animations

Two kinds, and only one of them converts.

**Keyframe animations convert.** The modern donors state them as code - an `AnimationDefinition`
built from `Keyframe` arrays - and that is the same thing the format we ship states as a map from
time to pose. `read_animations` takes them; times are seconds in both, rotations are degrees in
both, and Catmull-Rom is spelled the same way. Declare the animation source in the conversion row
beside the model and the whole set comes across under its own names.

Position is the one to watch. The donor writes `KeyframeAnimations.posVec(0, 2, 0)` and Minecraft
negates Y inside that call, so the number in the source already means what this format means by
it: the values pass through as written. Where a model was rescaled on the way in, its position
offsets are scaled with it, and its rotations are not.

**Procedural animations do not.** The older donors move their models with trigonometry inside
`setRotationAngles`. There are no keyframes there to read, and sampling that curve into keyframes
is a different job than this one. Those creatures get a still pose, and the conversion says so
rather than inventing a movement. Of the five peepers recovered from Java, three had keyframes
and two stand still.

**Check that it moves.** Photograph the same fish four times a few ticks apart and count the
pixels that change, with a creature known to be still in the same frame as the control. Ember's
swim changed 294 pixels over three frames where the still Minenautica changed none. Note that
facing south puts negative world X on the right of the screen, which is an easy way to read the
result backwards.

## GeckoLib, as found in 4.9.6

- Assets go in `assets/subnautica/geo/entity/<name>.geo.json`,
  `textures/entity/<name>.png` and `animations/entity/<name>.animation.json`.
- An emissive map must be named `<texture>_glowmask.png`. Donors call theirs `glow`, `_e` or
  `overlay`; the importer renames them.
- **Do not add `AutoGlowingGeoLayer`.** It renders the base texture of every model it is attached
  to pure black, with or without a mask, leaving only the glow pixels visible. Measured: with the
  layer a peeper is black on white concrete in Overworld noon while a vanilla cod and an armour
  stand in the same frame are lit correctly; without it, all of them render in colour. No shader
  pack was loaded. The masks are innocent, at 1 % to 9 % opaque. This is also why the peepers
  looked "dark" for a while and why this file previously blamed the textures.
- **Glow is drawn by `FaunaRenderer`'s own layer**: the model again through `RenderType.EYES` at full
  brightness, wearing `<texture>_glowmask.png` if there is one. A donor that lit a creature some
  other way says so in `FaunaVariant.glow`, as Ember's rockgrub and ampeel do.
- **Which blend depends on the game the donor ran on.** Vanilla's eyes pass added colour whole and
  ignored alpha until 1.21.2, and has blended by alpha since (MC-235953). Flow's maps sit at a tenth
  alpha and mean full strength; Ember's, for 1.21.8, mean what their alpha says. `glowAdds` decides.
- **Check which file the donor's renderer binds, not which is named for it.** Ember ships an
  `ampeelglow.png` it never draws, a strip of four pictures; it draws `ampeelglow2.png` and
  `ampeel1.png` to `ampeel4.png`.

## Textures

- Measure the mean and brightest repeated colour over the opaque pixels; it is a fair source for
  a spawn egg's two colours and tells you how a creature will read in deep water. The donors
  differ a lot: `flow` sits at median luminance 37 of 255, `zoli` at 65.
- A declared texture size smaller than the PNG is the ordinary HD trick, not a fault.
- Resource packs built for Optifine may draw a creature entirely in the emissive layer: the 4546B
  pack's `creatures/peeper.png` is a 1x1 transparent stub and `peeper_e.png` carries the art.

## Re-running the import script

`scripts/import-donor-model.py` is the record, so re-running it is how you find out whether what
is shipped is still what was declared. Two things to know before you read its output.

**Run it as `python scripts/import-donor-model.py`, not `python -I`.** Pillow lives in the user
site-packages, which isolated mode excludes, and the script needs it only when it reaches the
4546B dresses - so under `-I` it imports everything else happily and then dies at `take_worn`
with `ModuleNotFoundError: No module named 'PIL'`. A run that dies there has already written most
of its files, which makes it look like it worked.

**Expect formatting churn that is not a change.** The script writes its JSON expanded, one array
element per line, while much of what is shipped was written compact. A re-run therefore reports
about a hundred modified files whose content is identical once parsed. Check before reverting or
committing them, with something that compares the parsed documents rather than the bytes:

```powershell
git status --short | Select-String '^ M' | ForEach-Object { $_.Line.Substring(3) }
```

and for each, `json.loads(git show HEAD:<path>)` against `json.loads(<path>)`. When the two agree,
revert the file; shipping the reformat would bury the real change in it. This is how the five
missing leviathan dresses were found: ninety-seven files were churn and sixty-five were new.

## Porting a creature in a shared checkout

More than one session works in this tree at once, and a creature is a wide change: fourteen model
files, three entities, three registries, the language file and sixteen biome files in one pass.
Two things follow, and both were learnt the hard way in the same hour.

**A source file that does not compile is everybody's broken build.** Gradle compiles the whole
source set, so a half-written entity of yours fails the build of a session that has not touched a
line of it. "I have not built yet" is no defence: the sources on disk are the shared thing, not
your build. The neighbour cannot even work out whose fault it is, because the first error hides
the next - when my `DamageSource` import was fixed, three missing imports surfaced under it, and
then a `registerVariantEggs` call that took the enum class twice. The neighbour's compile never
reached any of them.

So: write new files to a scratchpad and move them into `src/` only when you can compile, or
compile early and often enough that the tree is never broken for long. A game test is the easy one
to get wrong, since writing it feels like documentation rather than code.

**`compileJava` is a build.** It writes the same classes a full build does, and a client already
running picks them up half-written. The symptom is a `NoClassDefFoundError` out of nowhere, or a
failure to load `com.subnautica.Subnautica`; the cure is to rebuild, and the cost is the run. Three
clients have been killed this way so far.

**Never write code against a line you have not added yet.** `RiverProwler.java` called
`SubnauticaConfig.naturalRiverProwlerModels()` while the getter was still somebody else's edit
away, which broke the build for both of us. If your creature needs a line in a file another
session holds, either wait for the line or write nothing that refers to it. The neighbour here
added the three config entries rather than hand the file back, which was generous and is not
something to rely on.

Tell the other sessions which files you hold, say before every Gradle run and every bridged
client, and commit by explicit path. A build in a shared tree overwrites the classes under a
running client: the symptom is a `NoClassDefFoundError` out of nowhere, and the cost is the run.

## Looking at a creature through the bridge

- **A client's reported biome lags a long teleport.** The biome in `/state` is the client's, and
  the client only knows a biome once the chunks for it have arrived. Read it twenty ticks after a
  three-thousand-block jump and it answers with the biome the player has just left. A census of
  sixty probes came back with one biome for all sixty, and the single probe that looked right was
  only the read that had waited long enough for the *previous* jump to register. Forty ticks of
  settling fixed the whole thing.

  Worth knowing not only for biomes: when a bridge reports success and the world appears not to
  have changed, suspect the read before the write. This was first blamed here on a neighbouring
  session's build overwriting the client's classes, which was wrong, and the wrong version of this
  note stood in this file for an hour. A probe fault looks exactly like a mod fault, and twice now
  it has looked exactly like somebody else's fault.

- **A `/fill` of more than 32768 blocks places nothing, and the bridge still answers `ok`.** That
  is Minecraft's limit on the command, not the bridge's; the command fails in the game and
  `/command` reports `{"ok":true}` for it exactly as for one that worked. Nothing anywhere says a
  stage was not built. It had never been met because a stage sized from a creature's hitbox is a
  few thousand blocks, and every leviathan clears it at once: the Sea Dragon's clearing pass in
  `scripts/model-check.py` is 196,080 blocks, the Ghost's 141,360, and the smallest of the seven,
  the Reaper's, is still 97,680. The script now cuts every fill into slabs under the limit.

  Two companions to it, found at the same time and silent in the same way. `setblock` above the
  world's build height also fails without a word, which a ruler one block per metre tall hits at
  the Sea Emperor: a post for a 180-metre animal from the stage at y 200 wants y 380 in a world
  that stops at 320. And a frame taken from further back than the client's render distance comes
  back empty, which is indistinguishable from a model that never spawned - and the census that
  guards against the second case passes cheerfully through the first.

  The general shape, which is the part worth carrying: **anything that depends on a number nobody
  has yet made big is untested at the size where it breaks.** All three of these had been exercised
  dozens of times on creatures between 0.2 and 7 metres and all three failed on the first animal
  past 20. Before photographing, measuring or staging anything an order of magnitude larger than
  what a harness has seen, work out what it asks the game for and whether the game will say no
  quietly.

- **Commands run in the Overworld** unless prefixed with `execute in subnautica:crater run`. A bare
  `kill @e[type=subnautica:peeper]` silently does nothing.
- **Sky light dies with depth.** At 14 blocks under the ocean's surface it is down to 1 and every
  creature is a silhouette. For judging a model, put it in the Overworld at noon on white concrete,
  or just under the surface with glowstone above and below.
- **Wait for the chunks.** A screenshot taken too early is a smooth gradient that looks like sky.
  Around 300 ticks after entering a fresh world, and 40 after each teleport.
- **Name the creatures.** `CustomNameVisible:1b` with the variant's name in `CustomName` is the
  difference between a comparison and a row of fish. Keep them 2.4 blocks apart or the labels
  overlap, and photograph in groups of four or five rather than all at once.
- Spawn them with `NoAI:1b,NoGravity:1b,Silent:1b,Invulnerable:1b,PersistenceRequired:1b` and a
  fixed `Rotation`, or they swim out of frame.
- The client pauses when its window loses focus, so a long sleep between teleport and screenshot
  gives a pause menu over the scene. `close_screen` immediately before each shot.
- A small model at four blocks' distance with a name tag over it can look like a heap of
  fragments. Before concluding a conversion is broken, put the suspect next to a model known to be
  right, at the same distance.

## What a comparison costs

Each variant has an enum constant, its own spawn egg and a row in the donor tables. Use the
creature's in-game Subnautica name for the entity display name, such as `Peeper` or `Crashfish`.

Name the item `Creature Spawn Egg (Origin Mod)`. Use the donor mod's readable name, as in
`Peeper Spawn Egg (Minenautica)`. Use the variant's own creature name when it has one, as in
`Arctic Peeper Spawn Egg (Subnautica Ember)` for a variant of the shared Peeper entity.
Include the donor's licence in the tooltip.

List the variants eligible for natural spawning in the server config so players can see several
versions in the same world.
