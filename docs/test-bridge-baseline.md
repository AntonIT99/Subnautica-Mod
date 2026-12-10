# Test Bridge baseline

The numbers a bridged client reported for P1 and P2 on **2026-12-10**, against commit `a956627`.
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

**This run does not cover ambient pressure at all**, and no reproducible check does yet. The fog
series ran in creative, where `tickPressure` returns immediately on `invulnerable`, and the oxygen
series stayed between 19 and 29 blocks, above any threshold worth testing. A crush death has been
seen once, during the dive recorded in `a956627`, but only because `pressure_safe_depth` had been
set to 40 by hand. The checked-in default is 200, and `scripts/dive-check.py` reaches 118 blocks,
so a fresh checkout triggers no pressure damage and proves nothing either way. Covering it needs a
run that is deeper than the threshold, in survival, with the threshold recorded.

### What these numbers depend on

The measurements above were taken with three server settings that are **not** in the repository:
`custom_oxygen` and `ambient_pressure` on, and `pressure_safe_depth` lowered from its default of
200 to 40. They live in `run/bridge/config/subnautica-server.toml`, and `run/` is ignored by git.
Everything else — `breath_ticks` 900, `safe_depth` 20, `depth_penalty_interval` 4,
`tank_transfer_chunk` 20 — is the checked-in default, which is why the drain curve and the tank
handover reproduce from a clean checkout and the pressure numbers do not.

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

## What this baseline does not cover

- **Shaders, Sodium, Iris, Distant Horizons.** The bridged run is deliberately vanilla. `AGENTS.md`
  requires a rendering change to be checked under a shader pack and with `-PwithDistantHorizons`
  as well; none of that is in these numbers.
- **The low-air vignette**, which has still never been seen. It needs under 30 % of total air
  including the tank, so a dive without a tank and a tight polling loop is the way to catch it.
- **Frame time.** No spark measurement was taken against this scene.
- **Any dimension but the Overworld.** The P7 ocean puts sea level at 640, and no bridged run has
  entered it yet.
