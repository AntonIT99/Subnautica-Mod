# Test Bridge baseline

The numbers a bridged client reported for P1 and P2 on **2026-12-10**, against commit `a956627`,
and for P2's rendering pass on **2026-12-17**, which is a section of its own at the end.
This is the reference a later rendering or survival change gets compared against: when a water,
fog or oxygen change moves one of these values, either the change is wrong or this file is out of
date, and the commit that moves it says which.

Companion documents: `../README.md` for the run commands, `roadmap.md` for what P1 and P2 are,
`../../Minecraft-Test-Bridge/README.md` for the bridge itself and its endpoints.

## How these were produced

```powershell
./gradlew runClientBridge
```

The run needs nothing else: `build.gradle` puts GeckoLib into `run/bridge/mods` and deliberately
keeps Sodium and Iris out, so a bridged client is plain vanilla rendering. **Every number here is
therefore a vanilla-rendering number.** Iris replaces fog handling, so a run with it is not
comparable and must not be used to refresh this file.

Then, against the bridge on `127.0.0.1:9876`:

```
POST /world?preset=normal&recreate=true
POST /command   gamemode creative | time set noon | weather clear | gamerule doDaylightCycle false
POST /command   fill -7 -59 -7 7 62 7 air      (clear the column)
POST /command   fill -7  63 -7 7 110 7 air     (clear the sky above it, or every shot is black)
POST /command   fill -7 -59 -7 7 62 7 water    (27450 blocks)
POST /command   tp @s 0 <y> 0   →   POST /wait?ticks=60   →   GET /state?sources=subnautica
```

Sea level is 63, so `eyeDepth` is `63 - y` give or take the eye offset. Values are what the
renderer and the survival loop *applied*, not a recomputation — see `SubnauticaBridgeHooks`.

**The screenshots named below are not in the repository.** `run/` is ignored by git, and
`recreate=true` deletes the world each run, so treat every image here as a reproducible artefact:
the commands above regenerate it, and the tables are the part that is actually under version
control.

`scripts/dive-check.py` asserts the behaviour; this file records the values. Run the script when
you want a pass/fail, read this file when you want to know what a number used to be.

## On land

At y 120, out of the water. The whole point of this row is that the fog is switched **off**: the
`water-surface` row below is still inside water, so nothing there proves the renderer lets go when
the camera leaves it.

| Field | Value |
| --- | --- |
| `water.seaLevel` | 63 |
| `water.eyeDepth` | 0 |
| `water.fogApplied` | **false** |
| `water.fogDepth`, `fogNear`, `fogFar`, `fogColour` | all 0 |
| `oxygen.breath` / `capacity` | 900 / 900 (45.0 s) |
| `oxygen.tankCharge` / `tankCapacity` | 0 / 0 (no tank worn) |
| `oxygen.vanillaAir` / `vanillaMaxAir` | 300 / 300 |
| `oxygen.customOxygen`, `ambientPressure` | true, true |

Screenshot: `run/bridge/screenshots/baseline-01-land.png` — open sky, no water tint, which is what
`fogApplied: false` should look like.

## Applied fog by depth

Creative mode, lungs full, so only the depth varies. `fogColour` is reported as floats; the 0–255
column is those floats times 255, which is how the water profile is written down elsewhere.

| Depth (`eyeDepth`) | Fog colour 0–255 | Hex | `fogNear` | `fogFar` |
| --- | --- | --- | --- | --- |
| 0.26 (at the surface, in water) | 45, 142, 167 | `#2D8EA7` | 0.25 | 43.92 |
| 4.26 | 43, 136, 160 | `#2B88A0` | 0.25 | 42.64 |
| 19.26 | 36, 114, 135 | `#247287` | 0.25 | 38.23 |
| 49.26 | 26, 81, 96 | `#1A5160` | 0.25 | 31.06 |
| 116.26 | 12, 38, 45 | `#0C262D` | 0.25 | 20.77 |

Three things to hold onto, because a regression would break one of them first:

- Every channel falls monotonically with depth, and so does `fogFar`: 43.9 blocks of view at the
  surface down to 20.8 at 116. Water that stops darkening, or a view distance that stops closing,
  is the failure this table exists to catch.
- `fogNear` is **constant at 0.25** at every depth. It is not part of the depth curve today. If a
  change starts moving it, that is a deliberate decision and belongs in the commit message.
- `fogDepth` tracks `eyeDepth` to within about 0.03 — the two are sampled a frame apart, not from
  the same value, so small disagreement is expected and a large one is not.

These agree with the independent run recorded in commit `a956627`, which measured `#2E8FA8` at
`eyeDepth` 0 and (11, 37, 45) at 117: the same curve, sampled at slightly different depths.

### The pictures to compare against

A water column cut straight down through terrain is a lightless shaft, and every screenshot taken
in one is black — true to the game, useless for judging a colour. These three were taken with the
terrain above the column cleared as well, so daylight reaches the water:

| Screenshot | `eyeDepth` | Fog colour 0–255 | `fogFar` |
| --- | --- | --- | --- |
| `baseline-05-lit-depth-3.png` | 3.76 | 44, 137, 161 | 42.80 |
| `baseline-06-lit-depth-11.png` | 11.76 | 40, 125, 147 | 40.36 |
| `baseline-07-lit-depth-20.png` | 19.73 | 36, 114, 134 | 38.10 |

The shallow one is the reference image: the surface is visible overhead and the walls are lit, so
the water's hue can actually be judged. By 20 blocks down vanilla skylight has nearly gone and the
scene is dim whatever the fog does — so compare the deep rows by their numbers, not by eye, and
keep `baseline-01-land.png` and `baseline-05-lit-depth-3.png` as the two images worth diffing.

`baseline-04-draining.png` is the HUD under water: it reads `16s` at the moment `secondsLeft` was
around 16, so the bar and the state source agree. A HUD that disagrees with this number is a bug in
one of the two, and this is the screenshot that shows it.

## Oxygen

Survival mode, submerged, sinking slowly, starting from full lungs.

**Without a tank** — breath in ticks, 20 ticks is one second of air:

| Elapsed | `breath` | `secondsLeft` | `eyeDepth` | Drain over the preceding 5 s |
| --- | --- | --- | --- | --- |
| 0 s | 860.0 | 43.00 | 19.3 | — |
| 5 s | 760.0 | 38.00 | 21.8 | 20.0 /s |
| 10 s | 659.5 | 32.97 | 24.3 | 20.1 /s |
| 15 s | 554.5 | 27.72 | 26.8 | 21.0 /s |
| 20 s | 446.9 | 22.35 | 29.3 | 21.5 /s |

The drain rate is not flat: it rises from 20.0 to 21.5 ticks per second as the player sinks from
19 to 29 blocks. That is the **custom oxygen** depth penalty, not ambient pressure. `safe_depth` is
20 and `depth_penalty_interval` is 4, so every 4 blocks below the safe depth costs one more unit of
air per second, and this sample crosses two of those bands. A flat 20.0 /s at increasing depth
would mean the penalty is gone, which is a regression in `Feature.CUSTOM_OXYGEN` — that feature
owns depth-dependent drain, as P1 decided.

`Feature.AMBIENT_PRESSURE` is a separate rule and never touches consumption: it only deals damage
below `pressure_safe_depth`. Reading the drain curve as evidence about pressure would pass
unchanged with the pressure rule switched off entirely, which is the opposite of a check.

This historical run stayed above the default pressure threshold. The current
`scripts/dive-check.py` sets up a separate save and checks pressure in Survival at roughly
220 blocks of depth, with the default 200-block threshold.

### What these numbers depend on

The measurements above used local settings that enabled `custom_oxygen` and `ambient_pressure`
for the Overworld and lowered `pressure_safe_depth` to 40. The current check configures its own
save and exercises the default behavior in the Overworld and the Crater.

**With a 600-charge tank worn**, same dive: `breath` fell 824 → 69.8 over 35 seconds while
`tankCharge` stayed at **600 the whole time**. The tank is seen by the loop (`tankCapacity: 600`)
but supplies nothing until the lungs are empty, which is the intended handover. The handover
itself — exactly one 20-tick chunk — is asserted by `scripts/dive-check.py`, not here.

**`vanillaAir` stayed at 300/300**, dipping to 299 for single samples. That dip is the client
predicting air locally between server syncs, not a leak: judge this value by its trend over several
samples, never by one reading. A steady fall towards zero would mean vanilla drowning is running
beside ours.

## Two traps that cost time in this run

**A dead player keeps reporting, and reports nonsense.** After drowning, the client sits on the
death screen, and leaving the world and re-entering it does *not* revive the player — single-player
restores the death state, and there is no mouse here to click Respawn with. Measured in that state,
`water.eyeDepth` followed the teleported body (2.4, 10.4, 18.4 blocks down) while `fogApplied` was
`false` and every fog value was zero: the camera had not followed. The signature is exactly that
disagreement — a non-zero `eyeDepth` with `fogApplied: false`. Check `player.health` before
believing a reading, and recreate the world (`recreate=true`) rather than rejoining.

**Creative mode silently removes the air mechanic.** Lungs do not drain there, so an oxygen reading
taken in creative is only a "full" reference and proves nothing about consumption. The fog table
above is deliberately creative, the oxygen tables deliberately survival.

## What the 2026-12-10 run does not cover

- **The low-air vignette**, which had still never been seen then. It needs under 30 % of total air
  including the tank, so a dive without a tank and a tight polling loop is the way to catch it.
- **Any dimension but the Overworld.** The section below is the one that dives the Crater.

Shaders, Sodium, Iris, Distant Horizons and frame time were open here too. They are the subject of
the section below.

## P2's rendering pass, 2026-12-17

Produced by `python scripts/render-check.py --name <stack>`, one run per rendering stack, each
against its own client. Unlike everything above, these are **not** vanilla-rendering numbers: the
whole point is that five of the seven runs have Sodium, Iris, a pack or Distant Horizons in them.

The scene is the Crater rather than a built column: the Grand Reef at x −900, z 1430, which has 459
blocks of open water over its floor and is the only kind of place the bottom of the profile can be
read in. Shallow, lit frames come from the Safe Shallows at x 65, z 85. Both are
`crater-survey.py`'s stops with the wiki's z negated, which is the conversion that script makes.

Everything is measured in **spectator** mode. A player in creative sinks, and the first version of
this check waited out a sixty-second chunk load while the body fell seventy blocks past the depth
it meant to measure. Our fog applies to a spectator exactly as it does to a diver — the camera's
fluid is what both read.

### Applied fog by depth

Identical on all seven stacks, to the digit: these are what our events handed the renderer, and a
pack overriding the picture does not change them.

**These numbers are the Grand Reef's**, not every biome's. The ladder is measured in one column,
and since 2026-12-17 the hue is the biome's own — the Grand Reef's `#0B2E3C` here. Read the shape
of the table rather than its absolute values, and compare a later run in the same column.

| `fogDepth` | Fog colour 0–255 | Hex | `fogNear` | `fogFar` |
| --- | --- | --- | --- | --- |
| 0.50 | 10, 45, 59 | `#0A2D3B` | 0.25 | 43.91 |
| 4.00 | 10, 45, 58 | `#0A2D3A` | 0.25 | 43.31 |
| 20.00 | 9, 41, 54 | `#092936` | 0.25 | 40.67 |
| 50.00 | 8, 35, 46 | `#08232E` | 0.25 | 36.26 |
| 116.00 | 6, 25, 33 | `#061921` | 0.25 | 28.60 |
| 220.00 | 3, 15, 21 | `#030F15` | 0.25 | 20.65 |
| 320.00 | 2, 9, 13 | `#02090D` | 0.25 | 16.07 |

`fogNear` is still constant at 0.25 at every depth. The earlier run of this ladder, before the hue
came from the biome and before the curve was retuned, read 45, 142, 167 at the surface and 0, 2, 3
at 320 with the view closing from 43.8 to 10.7 blocks; it was the Safe Shallows' colour drawn in
the Grand Reef, which is the bug the per-biome hue fixed.

### The hue is the biome's, and it is read from the biome

Every Crater biome authors `water_fog_color`, 37 distinct values across 44 biomes, and until
2026-12-17 the renderer drew all of them in the Safe Shallows' teal. It now reads the biome at the
camera and eases between them over about 1.5 seconds.

**It does not take the colour the fog event arrives carrying**, which was the first attempt and is
a trap worth recording: that colour is the biome's hue normalised to full brightness. Measured, in
four biomes at once —

| Biome | `water_fog_color` | What the event carried | Ratio |
| --- | --- | --- | --- |
| Safe Shallows | `#2E8FA8` | `#46D9FF` | ×1.52 |
| Mushroom Forest | `#144868` | `#31B1FF` | ×2.45 |
| Grand Reef | `#0B2E3C` | `#2FC4FF` | ×4.26 |
| Blood Kelp Zone | `#0E1424` | `#638EFF` | ×7.08 |

— each biome's brightest channel arrives at 255 exactly. Building on that would have thrown away
the difference between a bright shallow and a dark deep, which is the part P7 authored.

### Frame time, by stack

The frame the scene costs **without** our rendering — all four switches off, which is as close as a
development run gets to "without the mod" — and what turning them on adds. Twenty samples a second
apart in each state, at 20 blocks down in the Safe Shallows, render distance 12.

| Stack | Pack in use | Frame without ours | Ours costs | Per cent |
| --- | --- | --- | --- | --- |
| vanilla (`-PwithoutIris`) | — | 1.498 ms | +0.200 ms | 11.8 % |
| Sodium + Iris, no pack | no | 0.635 ms | +0.038 ms | 5.6 % |
| Complementary Unbound r5.10.1 | yes | 3.034 ms | +0.042 ms | 1.4 % |
| SEUS PTGI HRR Test 2.1 | yes | 5.721 ms | +0.284 ms | 4.7 % |
| Sildur's Vibrant High 2.02 | yes | 2.353 ms | +0.211 ms | 8.2 % |
| `-PwithDistantHorizons`, no pack | no | 2.552 ms | +0.326 ms | 11.3 % |
| Distant Horizons **and** Complementary | yes | 6.928 ms | +0.125 ms | 1.8 % |

**Read the milliseconds, not the per cent.** 11.8 % of a vanilla frame and 1.4 % of a Complementary
one are the same two hundred microseconds; the percentage only says how fast the frame already was.
The spread between stacks, 0.04 to 0.33 ms, is as much sampling noise as it is real difference —
twenty samples cannot separate a tenth of a millisecond from the weather.

Measured, not argued: the Sodium + Iris row was taken twice on the same machine on the same day,
once at 0.635 ms a frame with ours costing +0.038 ms and once at 0.507 ms with ours costing
−0.002 ms. The second is a negative cost, which nothing can be. **Treat any single row's cost as
"under a third of a millisecond" and nothing finer**, and re-measure before believing that one
stack is dearer than another.

**The client has to be uncapped for any of this to mean anything.** `run/bridge/options.txt`
shipped with `enableVsync:true` and `maxFps:120`, and every reading sat at 118 whatever the
rendering did. It is now `false` and `260`. The check prints a warning when a run comes back flat,
because that reading is a cap and not a budget.

A spark profile of the target configuration — Distant Horizons and Complementary together — is
saved locally under `run/bridge/config/spark/`, with `--save-to-file` rather than the upload spark
would otherwise do to its web service.

### The garbage collector, measured rather than taken on trust

Distant Horizons warns in chat on every start that a G1 collector will stutter and asks for ZGC or
Shenandoah. It is right, and the frame rate is the wrong instrument to see it with: a collection
is one long frame, which a mean over sixty samples hides. The JVM's own counters
(`jcmd <pid> PerfCounter.print`, `sun.gc.collector.*`) show it directly. Same scene, 20 blocks down
in the Safe Shallows, Distant Horizons and Complementary loaded, one minute each, back to back:

| Collector | Collections | Total pause | Each | Share of the minute |
| --- | --- | --- | --- | --- |
| G1 | 47 | 1 077 ms | 22.9 ms | 1.80 % |
| Generational ZGC | 15 | 0.2 ms | 0.01 ms | 0.0004 % |

A 23 ms pause at 220 fps is a frame that takes five times as long as its neighbours, which is
exactly the stutter being complained about. The client runs now pass `-XX:+UseZGC
-XX:+ZGenerational`; `build.gradle` says why, and the toolchain JDK has no Shenandoah to offer.

Mean frame rate is unchanged within the noise — 221.6 fps against G1's 215.2 over the same thirty
seconds, with ZGC slightly ahead on the minimum as well. The point is the pauses, not the mean.

**Check the flag reached the JVM, do not assume it.** ModDevGradle passes VM arguments in an
argfile, so they do not appear in the process command line and a check that reads the command line
reports them missing; one did, and sent this measurement down a false trail for a while. Ask the
JVM: `jcmd <pid> VM.flags`. An earlier attempt to set them through `runs { configureEach { ... } }`
configured without complaint and reached no JVM at all.

### What the packs do to the picture

The numbers above are identical everywhere; the frames are not. The frames are in
`run/bridge/screenshots/<stack>-*.png` and are reproducible rather than committed, like every other
image named in this file.

How much of our water reaches the picture is measured rather than looked at: each switch is turned
off, the frame is taken again, and the two are differenced. A mean pixel difference out of 255,
which `render-check.py` now prints on every run:

| Stack | Water off | Fog off | Lighting off |
| --- | --- | --- | --- |
| vanilla | 44.2 | 13.6 | 7.7 |
| Sodium + Iris, no pack | 58.0 | 19.3 | 10.6 |
| `-PwithDistantHorizons`, no pack | 51.8 | 16.2 | 9.1 |
| Sildur's Vibrant High | 46.7 | 18.6 | 19.0 |
| Complementary Unbound | 1.5 | 1.4 | 2.6 |
| Complementary with Distant Horizons | 1.7 | 1.3 | 0.8 |
| SEUS PTGI HRR Test 2.1 | 1.2 | 1.6 | 1.8 |
| SEUS PTGI GFME 1.22 | 1.6 | 2.2 | 2.7 |

**Only Sildur's carries our water into the frame.** Under the other three packs, turning our
rendering off moves the picture by one to three parts in 255, which is the frame-to-frame noise of
waving plants and caustics — our water is not there at all. Without a pack it moves it by 44 to 58.

This table replaces an earlier claim in this file that Complementary kept our colour and only SEUS
replaced it. That was read off a pair of screenshots, and Complementary's own water is a close
enough teal to pass for ours by eye. Reading the pack's source said the same wrong thing a second
time — Complementary really does take `fogColor` in, as `pow(fogColor, vec3(0.33, 0.21, 0.26))`,
and those exponents flatten any input so far towards white that ours stops mattering. **Difference
the frames; do not judge them.**

A pack owning its own water is expected rather than a fault, and
`com.subnautica.compat.IrisCompat` holds the decision not to fight it, with the reasons.
