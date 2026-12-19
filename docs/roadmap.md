# Implementation roadmap

The order in which this mod gets built, and why that order. Written for agents: every phase has a
stable ID, explicit dependencies and a done-when list, so work can be picked up without re-deriving
the plan.

- **Scope:** Subnautica, Below Zero and Subnautica 2 content on NeoForge 1.21.1.
- **Companion documents:** `../AGENTS.md` for the rules, `../README.md` for the commands,
  `configuration.md` for which setting belongs to whom and what it defaults to,
  `resource-inventory.md` for what the donor material is worth,
  `test-bridge-baseline.md` for the values a bridged client last reported for P1 and P2, and
  `../../Resources/Inhalt-der-Resources.md` for what each donor file contains by name.
- **Status values:** `not started` / `in progress` / `done`. Update the table *and* the phase
  heading in the same change.

## How to use this file

1. Find the lowest-numbered phase that is `not started` and whose `Blocked by` phases are `done`.
2. Read that phase's donors in `../../Resources/Inhalt-der-Resources.md` before writing code.
3. Honour the invariants below. They are not negotiable and they are why the order is what it is.
4. When a phase finishes, tick its done-when list, set its status, and append what the next phase
   inherits under *Hand-off*.

Do not reorder phases to chase something visible. The sequence is built so that the expensive,
hard-to-retrofit decisions land while the codebase is small.

## Invariants

These hold in every phase. `../AGENTS.md` states them as rules; here is why they shape the order.

1. **The rendering contract comes before rendered content.** Water, fog, camera and HUD are the
   paths Sodium, Iris and Distant Horizons also own. Retrofitting shader compatibility into
   finished content is far more expensive than deciding it once, early, against an almost empty
   mod. This is why P2 sits before every biome and creature phase.
2. **Optional mods stay behind `OptionalMods.isLoaded`.** A missing mod must never be able to raise
   `NoClassDefFoundError` on a common path.
3. **Client-only code stays behind `Dist.CLIENT`.** The jar keeps loading on a dedicated server, so
   every phase that adds a renderer or screen also adds a server-side smoke check.
4. **Donor code is a behaviour reference, not a source to lift.** Of 16 048 donor classes only
   `lostriver` (95), `mcnautica` (250) and the two source trees (130) are hand-written and worth
   reading. The rest is MCreator output.
5. **Asset provenance is recorded as it is used.** Licences differ per donor; see §11 of
   `../../Resources/Inhalt-der-Resources.md`. Private use is unconstrained, publication is not.
6. **The Overworld stays unchanged by default.** Custom terrain and default natural spawns belong
   to mod dimensions. Players choose when to enter one, and its gameplay features are on by default.
   Prefer mechanics that activate through items, and provide a per-dimension off switch for every
   gameplay rule that applies automatically. Phase dependencies describe implementation order.
   Document runtime requirements and keep unrelated features independently selectable.
7. **Use Subnautica 2 as the preferred quality-of-life reference.** Adapt conveniences to
   Minecraft's controls and multiplayer across the mod.

## Phase table

| ID | Phase | Status | Blocked by | Size |
| --- | --- | --- | --- | --- |
| P0 | Decisions and skeleton hardening | done | — | S |
| P1 | Survival core: oxygen, depth, drowning | done | P0 | M |
| P2 | Rendering foundation: water, fog, light | done | P0 | L |
| P3 | Resource layer: outcrops and ores | done | P0 | M |
| P4 | Fabricator and crafting progression | done | P3 | M |
| P5 | Equipment tiers and tools | done | P1, P4 | M |
| P6 | PDA, scanner and databank | done | P5 | L |
| P7 | Ocean worldgen and biomes | done | P1, P2, P3 | XL |
| P8 | Creatures | in progress | P7 | XL |
| P9 | Vehicles | not started | P4, P5, P7 | L |
| P10 | Base building and power | not started | P3, P4 | L |
| P11 | Structures: lifepod, wrecks, Aurora | not started | P7, P10 | L |
| P12 | Story, audio and the ending | not started | P6, P8, P9, P11 | L |
| P13 | Below Zero | not started | P12 | XL |
| P14 | Subnautica 2 | not started | P13 | XL |
| PX | Cross-cutting: performance, server, polish | continuous | — | — |

Sizes are relative effort: S under a day, M a few days, L a week or more, XL a project of its own.

---

## P0 — Decisions and skeleton hardening

**Status:** done · **Blocked by:** — · **Size:** S

**Goal.** Settle the choices that are cheap now and expensive later, and give the skeleton the
pieces every later phase assumes.

**Configuration requirements**

- Let players and server operators disable each mod dimension through per-world server settings,
  including in single-player. Keep changes to terrain generation, world height and biome layout
  inside mod dimensions.
- Entering a mod dimension is a player choice. In each enabled mod dimension, turn on its
  available features by default, including natural spawns, story, custom oxygen, ambient pressure
  and progression gates. Each automatic rule can be turned off independently per dimension.
- By default, custom mobs spawn naturally only in enabled mod dimensions. Give natural spawning
  its own Overworld opt-in and allow configuration by species, dimension and biome, including spawn
  weight and group size. Overworld spawning must work with mod dimensions and story disabled.
- Default Overworld plants, structures and resource deposits to off. Give each category its own
  opt-in so an Overworld with custom mobs can keep vanilla generation.
- Prefer mechanics that activate when using or equipping an item, such as a tank that extends
  breath while worn. Default automatic story, survival and progression rules to off in the
  Overworld.
- Keep water, fog, HUD presentation and cinematic camera preferences in client settings.
  Document creatures-only setups for both a mod dimension and an Overworld with mob spawning
  enabled, plus the full campaign.

| Decision | Outcome | Why now |
| --- | --- | --- |
| GeckoLib: hard dependency or optional? | **Require GeckoLib on clients and dedicated servers.** | Declare it before P2 so rendering and server checks run with the animation library in place. |
| Overworld or own dimensions? | **Plan separate, configurable dimensions for Subnautica (P7) and Below Zero (P13). Add a Subnautica 2 dimension in P14 if there is enough content to support it.** | Each setting can have its own terrain and biomes. Separate Overworld opt-ins control content additions and natural spawns. |
| World height | **Aim for the deepest practical ocean in its own dimension.** Prototype the Java 1.21.1 floor at Y −2032 using worldgen data. Define depth as the vertical distance below the current dimension's sea level, clamped to zero above it. | Reserve the deepest terrain for the outer ocean and trenches. Use generation, save size and Distant Horizons measurements to choose the final range before locking P7 biome depth bands. |
| Cutscene format | **Play original cutscenes live in Minecraft in P12.** Store scene timing as data and stage scenes using in-game assets. Cutscenes follow the dimension's story setting and the player's camera preference. | The donor sequences contain 3 111 PNGs totaling about 1 GB. Live scenes reuse the mod's models, animations and sounds. |
| Oxygen state storage | **Use server-authoritative NeoForge data attachments for custom player oxygen state.** | Vanilla air and drowning remain the baseline when the automatic oxygen rules are off. Equipped gear can still extend breath. Ambient pressure has its own setting. |

**Depth references.** These values come from the donor jars' `dimension_type` and noise settings.
The depth column measures the distance from sea level to the build floor.

| Dimension | Minimum Y | Height | Sea level | Depth to floor |
| --- | ---: | ---: | ---: | ---: |
| `lostriver:b4546` (1.21.1) | 0 | 256 | 129 | 129 |
| `beyond_the_ocean:dark_ocean` (1.21.1) | −64 | 384 | 130 | 194 |
| `beyond_the_ocean:the_ocean_beyond` (1.21.1) | −64 | 384 | 80 | 144 |
| `mcnautica:b_4546` (26.3) | −1024 | 2048 | 640 | 1664 |
| Deep-floor test for our ocean (1.21.1) | −2032 | 3056 | 640 | 2672 |

**That last row is no longer buildable**, and P7 records what replaced it. Vanilla's generator
fills open space below y = −54 with lava whatever the settings say; our ocean has its own generator
that keeps it water, so with the sea at y 63 and the floor no lower than y −2032 the deepest ocean
that fits holds 2 047 blocks of water, not 2 672.

Use the `mcnautica` dimensions as a starting point for the shallower test. Both test settings
share sea level Y 640 and a highest buildable layer of Y 1023. This isolates additional depth and
leaves the same space for islands and above-water builds. The coordinates are benchmark inputs.

**Work**

- Remove the placeholder `titanium` item and its generated texture in P0. Add the real material
  in P3.
- Declare GeckoLib as required and include it in the default client, server and GameTest runs.
- Add a dedicated-server smoke test that boots with the default settings.
- Add the depth/pressure constants in one place; P1, P2, P7 and P9 all read them.

**Done when**

- [x] Every decision above is recorded in this file with its outcome.
- [x] `./gradlew build` and `./gradlew runGameTestServer` pass, including the dedicated-server
      smoke check with GeckoLib loaded.
- [x] The placeholder titanium item and its generated texture are both removed.

**What it ended up as**

- `com.subnautica.world.Depths` — sea level, the two benchmark geometries, depth below sea level
  and pressure. Depth is answerable only on the server: `Level#getSeaLevel()` returns the vanilla
  Overworld value in every dimension, so the real value comes from the chunk generator. **P1 has
  to send it to the client** instead of letting the HUD compute a depth of its own.
- `com.subnautica.config.Feature` — the eight categories that can be switched off: natural spawns,
  plants, structures, resource deposits, story, custom oxygen, ambient pressure, progression gates.
- `com.subnautica.config.SubnauticaConfig` — one server spec and one client spec, with the P0
  defaults. The roadmap's *Overworld opt-ins* are implemented as `[other_dimensions]`, which covers
  the Nether, the End and other mods' dimensions as well: they deserve the same promise, and one
  set of switches is easier to reason about than two.
- `com.subnautica.config.FeatureSettings` — the only place that answers "is this allowed here".
  Every automatic rule asks it rather than reading the config.
- `com.subnautica.gametest.ServerSmokeTests` — one GameTest on the dedicated server: GeckoLib
  loaded, registries populated, every feature off outside our dimensions, depth measured from the
  dimension's own sea level. Its template is generated by `scripts/make-gametest-structure.py`,
  because Minecraft loads structures only as gzipped NBT and that file cannot be reviewed by hand.
- GeckoLib is `required` on both sides and installed into **every** run directory's mods folder by
  `installRequiredMods`, not put on the run classpath: FML's dev-time classpath locator only treats
  a jar as a mod candidate when its manifest says so, and GeckoLib's does not.

**Hand-off.** `Depths` for P1, P2, P7 and P9. `Feature` plus `FeatureSettings` for every phase that
adds something automatic; add a category there rather than a loose boolean. `SubnauticaConfig` for
every new setting, server or client, with `docs/configuration.md` recording ownership, the defaults
and the three documented setups. `ServerSmokeTests` for the server-side check each phase extends.
P1, P2 and P3 are unblocked and can run in parallel; P2 before any rendered content.

---

## P1 — Survival core: oxygen, depth, drowning

**Status:** done · **Blocked by:** P0 · **Size:** M

**Goal.** Support diving gear that extends time underwater, plus configurable oxygen and depth
rules for worlds that want the full survival loop.

**Why here.** It is the smallest phase with the largest effect on how the game feels, the only one
with well-architected donor source, and it carries no rendering risk. Everything after it is
content hanging off this loop.

**Decisions**

| Decision | Outcome |
| --- | --- |
| Survival switches | Use independent per-dimension settings for automatic custom oxygen and ambient pressure, following the P0 defaults. Gear keeps its own effects under either air system. |
| Tank reserve | Store charge on the individual tank and use one equipped tank at a time. The tank supplies reserve air once personal breath runs out. Refill gradually in breathable air. Equipping, moving or trading a tank preserves its charge. |
| Breathable environments and drowning | Refill personal breath in breathable air and honor existing breathing effects such as Water Breathing. When custom oxygen is enabled, use a single drowning path and begin drowning after both personal breath and the equipped reserve are exhausted. With custom oxygen off, the tank extends vanilla air. |
| Depth and pressure | Measure depth from the current dimension's sea level. Apply ambient pressure only while submerged and when the dimension enables it. A dry air pocket is safe from ambient pressure. Depth-dependent oxygen drain belongs to the custom oxygen rules. Vehicle crush depth belongs to the vehicle in P9. |
| Persistence and respawn | Save remaining personal breath across reconnects and dimension changes, with refill governed by the destination's breathing rules. Respawn with full personal breath. Each retained tank keeps its previous charge. |
| HUD and later systems | Let the server own oxygen values and the client smooth the display between updates. Keep the vanilla air meter in vanilla mode and show tank charge separately while equipped. Expose one air-source interface for equipment in P5 and cabin air in P9. |

**Tank handoff.** P5 implemented automatic swapping to the fullest charged spare when the worn
tank runs dry in an enabled dimension. The two stacks trade places and each retains its charge.
Manual selection is available through the equipment controls.

Tune breath duration, refill rate, depth thresholds and damage after test dives in shallow and
deep water. Use the donor configuration as a starting point for the numbers.

**Donors**

- `Mods Source Code/BetterDiving` — 95 Java files, the reference. Port `capability/oxygen`,
  `capability/energy`, `oxygenprovider`, `client/gui` (the oxygen HUD) and `network/packet`.
  1.16.5 capabilities map onto data attachments.
- `oxygen-critical-2.0+mc1.21.1.jar` — 7 classes, MIT, the fade-to-black at low oxygen. Read the
  mixin, reimplement. The art for it already exists: 20 vignette frames in `All Files.zip`.
- `Dark´s Subnautica Modpack-1.1.zip` — `overrides/config/better_diving.cfg`, 24 KB of tuned
  oxygen and depth values. Start from these numbers instead of inventing them.

**Work.** Oxygen attachment with server authority and client prediction; tank items as capacity
providers; the HUD; the low-oxygen vignette; depth-dependent consumption; death by drowning with
its own death message.

**Done when**

- [x] Remaining personal breath survives save, reload and dimension changes. Respawning restores
      personal breath and preserves the charge of any retained tank.
- [x] With automatic oxygen and ambient pressure disabled, players without diving gear use
      vanilla air and drowning rules and receive no ambient pressure penalties. An equipped tank
      can still extend breath.
- [x] Both HUDs match the server after a two-client desync test with `runClientBridge` and
      `runClientBridge2`.
- [x] The vignette plays and can be turned off while a shader pack is active.
- [x] A dedicated server runs the mod with no client classes touched.

**What it ended up as**

- `com.subnautica.survival.OxygenRules` — the loop as a pure function: a situation in, an outcome
  out. No world, no player, no config, which is why twelve behaviours are unit tested rather than
  dived through. `SurvivalTicker` only reads the world, applies the outcome and deals damage.
- **One drain path.** Air always leaves the lungs; a tank refills them a second at a time, in
  gulps, so surfacing does not hand back what was already taken. Drowning begins at exactly one
  place: lungs empty and no source left. While custom oxygen is on, vanilla air is held full so
  vanilla drowning can never fire alongside ours.
- `OxygenState` is an immutable record in a **synced data attachment**. A data attachment syncs
  when it is *set*, so writing the value and telling the client about it are the same action and
  there is no way to change one without the other. It is synced to its own player only: nobody else
  can read another player's breath, and it changes every tick while diving.
- **Tank charge is an item component**, so it follows the tank through chests, trades and deaths,
  and two tanks in one inventory keep their own air. `AirSource` is the whole interface between the
  loop and whatever feeds it, which is the hand-off P5 and P9 need.
- **Respiration raises capacity** rather than skipping random ticks, because a bar that drains
  steadily can be read at a glance and a randomly stalling one cannot.
- The HUD and the vignette are drawn with primitives in the GUI pass: no texture to keep in step
  with the mechanics, and no shader program, so Iris, Sodium and neither behave alike. The vignette
  reads *total* air, lungs plus tank, so breathing from a tank does not look like dying. Minecraft's
  bubble row is cancelled through `RenderGuiLayerEvent.Pre` while our rules are in force — no mixin.
- **Numbers come from the donor**, as this file asked: 900 ticks of breath, 300 more per
  Respiration level, a 20-block safe depth, one extra unit of air per second every 4 blocks below
  it, a 600-tick tank. `Dark´s Subnautica Modpack` is **not** in `../Resources`, so its tuned
  `better_diving.cfg` could not be used; the BetterDiving defaults stand in. All of it still needs
  tuning after test dives.
- Ambient pressure is its own rule with its own damage type, applied only to a submerged player, so
  a dry air pocket at any depth is safe. Its depth and rate are configured, not invented in code,
  because this is the one number in P1 with no donor behind it.
- When custom suffocation damage is enabled and no breathable air remains, passive healing from
  food and Peaceful difficulty pauses. Potions and First Aid Kits keep their own healing paths.

**Live verification.** `scripts/dive-check.py` drives a disposable Test Bridge save with its own
server config. It checks vanilla air and tank handover in the Overworld, then the custom reserve
and pressure in the Crater. The deep fixture is 220 blocks below sea level. It compares a dry
pocket with a flooded chamber at the same depth and uses Water Breathing in the flooded chamber to
isolate pressure damage from drowning. The script also checks that depleted breath survives
changing dimensions and reopening the save, and that respawn resets breath while keeping a retained
tank's charge. The live run compared the low-air vignette enabled and disabled with Complementary
Reimagined and Distant Horizons active. The original measurements remain in
`test-bridge-baseline.md`.

`scripts/hud-sync-check.py` compares both rendered HUDs with the integrated server. The host
recovered from deliberately stale breath and tank data when the server sent a real tank transfer.
The guest kept its own values and tracked consumption from a chest-slot tank. The check passed
with vanilla rendering and with Complementary Reimagined and Distant Horizons. It also checks
that a diver can heal naturally while breathing and still dies with an empty tank and lungs
on Peaceful with saturation active.

**Hand-off.** `AirSource` for tank selection in P5 and breathable cabins in P9 — add slots to
`AirSources.SLOTS` and sources to the interface, not conditions to the loop. `SurvivalTuning` for
anything that needs a number out of the survival config. P2 must not reintroduce a second depth
scale: `Depths` is the one, and a client that needs a depth has to be sent one, because
`Level#getSeaLevel()` lies in every dimension.

---

## P2 — Rendering foundation: water, fog, light

**Status:** done · **Blocked by:** P0 · **Size:** L

**Goal.** Water that looks like Subnautica and still works under Sodium, Iris with a shader pack,
and Distant Horizons — in every combination, including none of them.

**Why here, before any content.** This is the hardest original problem in the project and the one
no donor solves: every donor either ignores shaders or predates Iris on NeoForge. It is also the
most constraining — fog, light attenuation and camera behaviour decide how biomes in P7 are built
and how creatures in P8 are lit. Doing it late means redoing P7 and P8.

**What is already handled upstream.** 17 of the installed shader packs ship Distant Horizons
shaders (`dh_terrain`, `dh_water`, `dh_shadow`): Noble 22 files, LuminaPT 21, SEUS GFME 18, Photon
and SEUS Reforged 16, Solas 15, BSL, Bliss, both Complementary and Prismarine 14, every Sildur's
variant 12, Serie 8. **The shader half of DH compatibility is not ours.** Ours is the mod half:
not fighting the LOD renderer, and not assuming we own the water pass.

**Donors**

- `Mods Source Code/BetterDiving` — commit `f6c168b Improve sky rendering changes when underwater`.
  The only donor code that touches this at all.
- `All Files.zip` — `guis/` has the oxygen, health, hunger and thirst overlays; `vignette/` the
  depth darkening; `flora/` emissive `_e` variants showing how the original pack did glow.

**Work.** Depth-based fog colour and density; light attenuation; the underwater camera and sky;
surface transition. Prefer NeoForge events and Iris/DH APIs over mixins; where a mixin is
unavoidable, its javadoc names which of the three stacks were tested and how.

**Risks.** Sodium replaces chunk rendering, Iris replaces the pipeline, DH draws terrain we do not
control. A mixin into any shared path can break two of three.

**Done when**

- [x] Players can disable the mod's water, fog, lighting and camera effects in client settings.
      Each switch withdraws its own half and leaves the others alone, asserted per stack.
- [x] Looks correct and does not crash in all four combinations: vanilla, `-PwithoutIris`,
      shader pack active, `-PwithDistantHorizons`. Seven stacks in all, the target configuration
      — Distant Horizons *and* a pack together — included.
- [x] Verified with at least three structurally different packs — one Complementary, one SEUS,
      one Sildur's variant — because they drive water differently. They do, and the difference is
      recorded below rather than averaged away.
- [x] `spark` shows no regression beyond an agreed budget against the same scene without the mod.
      Between 0.04 and 0.33 ms a frame, measured on every stack; the profile for the target
      configuration is saved locally.
- [x] Every mixin added here documents its tested combinations. Vacuously: there are none, and the
      phase was built so there would be none.

**What it ended up as**

- `com.subnautica.render.WaterProfile` — the model, and the hand-off. Colour, view distance and
  remaining light at a depth, from one set of absorption-shaped curves, so the three cannot drift
  apart and leave bright water you cannot see through. The hue is the biome's own
  `water_fog_color`, read at the camera and eased over about 1.5 seconds at a border, so a biome
  colours its water by authoring data and no biome writes rendering code. The profile owns the
  curve, not the colour.
- **Light attenuation goes through the fog model, not the light texture.** Iris owns lighting
  outright once a shader pack is loaded and Sodium feeds its own uniforms, so a mixin into the
  lightmap would break two of the three stacks — the risk this phase names. Darkening the fog
  colour and closing the view distance gives the same impression of light dying with depth in every
  combination, through events that are meant to be used.
- **No mixin at all.** `ViewportEvent.ComputeFogColor`, `ViewportEvent.RenderFog` and
  `ViewportEvent.ComputeCameraAngles` carry the whole phase. `RenderFog` only takes effect when the
  event is cancelled, and only terrain fog is touched: taking over sky fog as well makes the
  surface transition flicker as the camera crosses the waterline.
- **The client now knows how deep it is.** `Depths.seaLevel` reads a synced level attachment that
  `SeaLevelTracker` fills from the chunk generator, because `Level#getSeaLevel()` answers with the
  vanilla Overworld number in every dimension. NeoForge syncs level attachments when a player is
  handed a level, so only dimension changes and respawns needed closing by hand. This is what P1's
  hand-off asked for, and P7 inherits it.
- **Four switches that each mean something**: `water` (our colour), `lighting` (whether it darkens
  with depth), `fog` (how far the eye reaches), `camera` (the slow roll). `lighting` is separate so
  that someone who finds the deep too dark can keep the colour and lose the darkening.
- **The Overworld is left alone by default.** `apply_outside_mod_dimensions`, off, keeps our water
  inside our dimensions. It is a client setting, because it changes nothing but what is seen, and
  two players in one world may disagree about it.
- `com.subnautica.compat.IrisCompat` compiles against Iris's stable v0 API and is entered only
  behind a presence check. It answers whether a pack is in use, which every rendering report should
  say, and that is all it will ever do: the visual pass asked whether a pack-specific policy was
  needed and found there is no lever to write one with. The whole of Iris's v0 API — the only one
  its jar ships — is a pack-in-use flag, a revision, the sun path, a text vertex sink and a switch
  that turns shaders off. Nothing sets a uniform or names the loaded pack. The only policy it makes
  possible is turning a player's pack off when they swim under, which is worse than what it fixes.
  The class javadoc carries the measurement behind that.

**What the dive check proved.** The fog the renderer was handed matches the model exactly at two
depths: at the surface 0x2E8FA8 with a 44-block view, at 117 blocks down (11, 37, 45) with a
20.7-block view — the values `WaterProfile.DEFAULT` predicts to the digit. Sea level arrives from
the server correctly in two different generators (63 in a normal world, −63 in a superflat one,
which is the value vanilla's own method would never have given). Depth clamps to zero above the
surface. All of it under plain vanilla rendering, with no Sodium, Iris or Distant Horizons present.

**What the visual pass found.** `scripts/render-check.py` dives the Crater on one rendering stack
per run and writes its frames and its numbers into `run/bridge/screenshots`. Seven stacks, 49 to 50
checks each, all passed:

| Stack | Pack in use | Frame without ours | Ours costs |
| --- | --- | --- | --- |
| vanilla (`-PwithoutIris`) | — | 1.498 ms | +0.200 ms |
| Sodium + Iris, no pack | no | 0.635 ms | +0.038 ms |
| Complementary Unbound r5.10.1 | yes | 3.034 ms | +0.042 ms |
| SEUS PTGI HRR Test 2.1 | yes | 5.721 ms | +0.284 ms |
| Sildur's Vibrant High 2.02 | yes | 2.353 ms | +0.211 ms |
| `-PwithDistantHorizons`, no pack | no | 2.552 ms | +0.326 ms |
| Distant Horizons **and** Complementary | yes | 6.928 ms | +0.125 ms |

Four things came out of it that were not known before.

- **The events survive every stack.** The colour and the view distance the renderer is handed match
  `WaterProfile` to within a channel step at all seven depths from 0.5 to 320 blocks, under a pack
  as under none, with the LOD renderer present as without. The fog is applied on exactly the frames
  the camera is under water, and out of the water it leaves no numbers behind: the surface
  transition was crossed a step at a time rather than waited at, in both directions.
- **A pack owns the picture, and most of them own it completely.** Measured by switching our water
  off and differencing the two frames, as a mean pixel difference out of 255: no pack 58, Sildur's
  Vibrant High 47, Complementary Unbound 2, SEUS PTGI 1, SEUS PTGI GFME 2. **Only Sildur's carries
  our water into the frame.** The first version of this entry said Complementary kept our colour
  and only SEUS replaced it; that was read off a screenshot, and it was wrong — Complementary's own
  water simply resembles ours. It is not a defect either way: nothing crashes, our numbers reach
  the renderer unchanged underneath, and a pack owning its water is what a pack is for.
- **The cost is a fifth of a millisecond, not a percentage.** The per-cent column people reach for
  is misleading here: 11.8 % of a vanilla frame and 1.4 % of a Complementary one are the same two
  hundred microseconds. Against the target configuration — Distant Horizons and a pack together,
  which is the only one that matters for a budget — it is 0.125 ms of a 6.9 ms frame.
- **Distant Horizons warns about the garbage collector**, not about us, and it was right. Measured
  from the JVM's own counters over a minute of the same scene: G1 stopped the world 47 times for
  22.9 ms each, 1.8 per cent of the minute; generational ZGC stopped it 15 times for 0.01 ms each.
  A 23 ms pause at 220 fps is a frame five times its neighbours' length. The client runs now pass
  `-XX:+UseZGC -XX:+ZGenerational`, which costs nothing in mean frame rate. P8 can measure
  creature counts against Distant Horizons without that noise underneath.

**The curve has since been tuned, and the hue taken from the biome.** Both came out of looking at
the frames rather than at the model, and the second forced the first. Every one of the Crater's 44
biomes authors a `water_fog_color` — 37 distinct values — and the renderer was drawing all of them
in the Safe Shallows' teal. Reading the biome fixed that and immediately broke something else: the
authored hues are already dark, because they were written for the depth each biome sits at, so the
curve darkened them a second time and everything below about 90 blocks came out the same black.
The Mushroom Forest at its own depth was a void with a lit seabed in it.

So `DEFAULT` now falls over 600 blocks rather than 320 and floors at 25 per cent of surface light
rather than 8. A biome keeps its hue down to where it lives, the bottom of the Crater is still
black, and the cost is paid by the same curve's other job: the view closes more slowly, 21 blocks
at 220 down where it used to be 13. `docs/test-bridge-baseline.md` has the numbers and the trap
that cost the most time — the colour arriving on the fog event is the biome's hue normalised to
full brightness, so building on it would have thrown the authored darkness away.

What is still untuned is the sway amplitude, and nobody has yet sat in this water and played.

**Hand-off.** `WaterProfile` is the fog and light model P7 biomes configure rather than
reimplement, and the synced sea level is how any client-side depth is answered. P8 creature
rendering inherits the same rule: prefer an event, and if a mixin is unavoidable, say in its javadoc
which of the three stacks were tested and how. It also inherits the harness: `render-check.py` takes
a `--name` per stack and a `--spark`, and the `set_render_feature` and `confirm_world_warning`
bridge actions are there to be reused. A creature that is lit wrongly under one pack and right
under another is the same shape of problem as SEUS's water, and the same seven runs will show it.

---

## P3 — Resource layer: outcrops and ores

**Status:** done · **Blocked by:** P0 · **Size:** M

**Goal.** Subnautica's gathering model: break an outcrop, get a chunk, not vanilla ore veins.

**Why here.** Nothing can be crafted before materials exist, so this gates P4, P5, P9 and P10. It
is also almost pure data, so it is cheap.

**Donors**

- `BetterDiving` — `Limestone Outcrop`, `Sandstone Outcrop`, `Shale Outcrop` plus `*_Chunk` items
  and 49 recipes. The cleanest expression of the model, with source.
- `mcnautica-1.0.0-neoforge-26.3.jar` — the most complete chain: Copper Ore, Diamond Ore, Kyanite,
  Crystalline Sulfur, Cave Sulfur, plus `Large ... Deposit` blocks and the refined tier
  (Plasteel Ingot, Enameled Glass, Fiber Mesh, Aerogel, Benzene, Polyaniline, Hydrochloric Acid).
- `1.13.2 minenautica 2.0.0 pre1.jar` — Ore/Rock/Block three-way split per material, 360 clean
  16×16 block textures.
- `subanuticaafterzero.jar` — `Limestone`, `Sandstone` and `Shale` exist there as entities, which
  is one way to do breakable outcrops; weigh against plain blocks.

**Decisions**

| Decision | Outcome |
| --- | --- |
| Outcrops as blocks or entities? | **Blocks.** `subanuticaafterzero` makes them entities, which buys free placement and rotation for a per-entity tick, its own persistence and its own renderer. An ocean carries thousands of them, and blocks drop through loot tables and place through worldgen features for nothing. |
| What does breaking one give? | **The material itself**, from a weighted loot table per rock type, as in the original. The rock is the same block everywhere; what it contains is data, so a dimension can be richer or poorer in one material without a new block. |
| Our materials or vanilla's? | **Ours, all of them**, diamond and gold included. Two economies would meet in P4's fabricator and force every recipe to say which diamond it meant. |

**Done when**

- [x] Materials for the equipment chain and planned construction tiers have textures and survival
      sources. Fabricated components have their own data recipes.
- [x] Outcrops generate in the Crater and drop materials. Overworld deposits require an opt-in.
- [x] No vanilla ore generation is relied upon. There is none: the materials come out of our own
      rock, through our own tables.

**What it ended up as**

- `OutcropBlock` plus three registered rocks — limestone, sandstone and shale — each soft enough to
  break by hand in about a second. A diver's air is the cost of taking one; a tool requirement
  would put the first material behind the first tool.
- Loot tables in `data/subnautica/loot_table/blocks` carry the split: limestone gives titanium or
  copper, sandstone lead, silver or gold, shale diamond, lithium or gold.
- `ResourceTests` breaks each rock 24 times in a real world and asserts that every drop belongs to
  that rock's table and that at least two materials appear. One break proves the block is wired to
  a table; many prove it is the right one, because a weighted roll that only ever yields its first
  entry is a table that lost its others. The test found a real trap: `GameTestHelper#destroyBlock`
  passes `dropBlock=false`, so a test written with it would have passed against no loot at all.
- `OutcropPatchFeature` scatters rocks on the seafloor and asks `FeatureSettings` first, so the
  opt-in is checked where generation happens rather than when biomes are built: a world switched on
  starts producing outcrops in its next new chunks, and one switched off keeps the terrain it has.
- **It scans downward instead of using the ocean-floor heightmap**, which is worth knowing before
  someone "fixes" it back. That heightmap is a worldgen-only structure: it exists while a chunk is
  generated and not afterwards, so a game test over a flooded floor placed nothing while the code
  was correct. The scan reads the same two blocks, works in a finished world as well as a
  generating one, and finds floors under overhangs and inside flooded caves that the heightmap
  steps over.
- Two more game tests guard the halves separately: one asserts that a dimension which never opted
  in comes back from generation with its floor untouched, which is invariant 6 under test, and one
  that the rocks land in water on something solid.
- Textures are generated by `scripts/make-item-textures.py`: one chunk silhouette recoloured per
  material, so the set reads as a set, and three speckled rock faces from a seeded generator, so a
  diff that says a texture changed means somebody changed it.

- The Crater places dedicated patches for quartz, salt, metal salvage, magnetite, ruby, nickel,
  crystalline sulfur, kyanite and uraninite. Their distribution lives in
  `scripts/make-crater-biomes.py` and uses the existing `resource_deposits` setting. Kelp and
  Bloodvine crowns, Sulfur Plants, Bladderfish and Stalkers supply the organic inputs.

**Hand-off.** Use the mod's resource and component items in vehicle and habitat recipes. Give
any new material a survival source alongside its first recipe.

---

## P4 — Fabricator and crafting progression

**Status:** done · **Blocked by:** P3 · **Size:** M

**Goal.** The Fabricator, and the recipe gating that turns materials into progression.

**Why here.** It supplies the crafting gates for the full campaign and has the shortest port path
in the inventory.

**Donors**

- `Mods Source Code/FabricatedMod` — Forge 1.20.1, 35 files, **GPLv3**, one version jump from us.
  Block, block entity, GeckoLib model, screen, network packets, tooltip system, plus Recipe and
  Batch upgrade modules. Use as the template for every later crafting station.
- `subnautica_internal_modules-0.3.0-neoforge-1.21.1.jar` — on our platform, with a working
  Fabricator, Medical Kit Fabricator and Radio and 33 recipes.
- `Descent into Silence-1.0.0.jar` — a second fabricator implementation plus the tooltip style.

**Note.** GPLv3 is the only copyleft licence among the donors. Irrelevant privately; a blocker if
this is ever published. Record where the code came from.

**What it ended up as**

- `FabricatingRecipe` with `MaterialCost`, read from `data/subnautica/recipe`, plus the machine:
  `FabricatorBlock`, `FabricatorBlockEntity`, `FabricatorMenu` and `FabricatorScreen`.
- The menu groups blueprints by category. The diver orders a recipe and pays from their main
  inventory and hotbar. The recipe allocator can combine stacks or redistribute ingredients when
  two recipe lines accept the same material.
- A finished result goes to the diver who ordered it if they are nearby, or waits in the output
  slot. The paid result and progress are saved together, so a datapack reload cannot change a
  running job. Old input stacks are returned on the first open after upgrading.
- Progress rides on `ContainerData`, and the selected recipe travels as a vanilla menu button.
  The server checks payment and the requesting player's blueprint.
- The screen's background is drawn by `scripts/make-item-textures.py` from the same slot
  coordinates the menu uses, so the wells cannot drift away from the slots.

**Decisions**

| Decision | Outcome |
| --- | --- |
| Where does the JEI plugin sit? | In `com.subnautica.compat.jei`, mentioning JEI types freely and **without** a presence check in front of it. JEI finds the class by scanning for its own annotation, so it is loaded by JEI, only when JEI is there. A check would be asking whether the code already running is running. Nothing else in the mod refers to the class. |
| Use `FabricatedMod` as the template? | **No.** It is GPLv3, the only copyleft donor, and code derived from it would be a problem if this is ever published. Minecraft's own furnace and crafting table are the better models for a block, a block entity and a menu, and cost nothing. The risk is avoided rather than documented. |
| How are amounts expressed? | A `MaterialCost` of ingredient plus count. A crafting grid says "ten" by filling ten cells; a fabricator reads "ten titanium" off a list, so the count has to live in the recipe. |

**Done when**

- [x] GameTests cover ordering, payment, refusal, job persistence and old inventory migration.
- [x] Recipe categories and ingredients are defined under `data/subnautica/recipe`.
- [x] With progression gates disabled, a player who has never scanned can craft gated gear.
- [x] JEI registers Fabricator recipes and the dedicated server runs without JEI.

**Hand-off.** P9 owns the gates-off vehicle check once vehicles can be built. Its crafting
stations can reuse `MaterialCost` and the allocation and blueprint checks from P4.

---

## P5 — Equipment tiers and tools

**Status:** done · **Blocked by:** P1, P4 · **Size:** M

**Goal.** The gear ladder: tanks, fins, suits, and the tools that make the ocean navigable.

**Donors**

- `BetterDiving` — the full ladder with source: Diving Mask → Reinforced, Fins → Reinforced →
  Ultra Glide, Wetsuit Leggings in three tiers, Standard → Reinforced → High Capacity O₂ Tank,
  Rebreather, Battery, Power Cell.
- `mcnautica` — Standard, High Capacity, Lightweight and Ultra High Capacity tanks, Rebreather,
  Reinforced Dive Suit, Radiation Suit, Lead Suit, Swim Charge Fins, Ultra Glide Fins, plus
  Survival Knife, Laser Cutter, Repair Tool and Scanner.
- `subanuticaafterzero` — Seaglide and Broken Seaglide, Flashlight.
- `zoli2D's Subnautica` — Air Bladder, Grav Trap, builder tool GUI, 163 OBJ models.
- `seamoths-1.5.5-forge-1.20.1.jar` — 62 recipes for 20 textures: the most worked-out upgrade and
  dye tree in the inventory. Read as a recipe-design reference.

**What it ended up as**

- A second tank tier, `high_capacity_o2_tank`, which is the same class with a different number and
  no change anywhere else. A game test puts both tanks on a wearer in turn and reads the capacity
  the loop sees, which is what makes "not by special-casing item ids" a fact rather than a claim.
- `DivingGear`, an interface for worn equipment that moves the safe depth down, and two tiers of it:
  the mask reaches 40 blocks and the rebreather 60, against a base of 20. This closes a hook P1 left
  open — the survival loop passed a hard-coded zero where gear belonged, and now asks what the diver
  is wearing.
- Charge as a shared base, `PoweredItem`: a battery (100 units), a power cell (300) and the first
  thing that spends power, the seaglide (400). A unit is one tick of a tool running flat out, so the
  tooltip number is also seconds times twenty. An absent charge component means **full**, not empty,
  because the component records what has been spent — without that rule a freshly fabricated
  seaglide would come out flat and look broken.
- The seaglide decides its push on the server and tells the client, which is what the done-when
  asks for. Player motion is normally the client's to decide, so it sets `hurtMarked`, the same
  mechanism knockback uses to make the server state a player's velocity.
- The current equipment costs are in the Fabricator's recipe datapack. P4 updated the original
  seven recipes and added the components used by the expanded equipment chain.
- `TankHandoff` is written against a `LivingEntity` and a `Container` rather than a player, which
  is what makes the rule testable at all, and the mark lives on the tank rather than as a slot
  number in player data, so it survives the tank being stored or handed to someone else.
- The tests use an armour stand rather than a mock player, and the reason is in the file:
  `makeMockServerPlayerInLevel` joins a player over a fake connection, and joining runs the initial
  attachment sync, which refuses to send our oxygen attachment to a channel no client is on. Both
  things under test are written against `LivingEntity` so they need no player at all.

**Done when**

- [x] Tanks extend the P1 oxygen attachment through its API, not by special-casing item ids. Proven
      by adding a tier and changing nothing else.
- [x] Adopted, and all four parts checked. A spent tank hands off to the fullest charged spare; a
      tank the player marked wins even against a fuller one, because a mark is an instruction and
      guessing better than the player is not the rule's job; with nothing charged carried, no swap
      happens and the spent tank stays put. Each tank keeps its own charge — the swap moves two
      stacks past each other and merges nothing, which a test asserts by identity on the stacks.
      **Both air systems** are covered by construction rather than by two tests: the loop calls the
      handoff once, before it decides which system is in force, so there is no second path to
      diverge. **Manual selection** is right-click to wear a tank and sneak-right-click to mark one
      as the next spare, neither gated, because acting on a held item never is. The automatic swap
      is gated: `automatic_tank_handoff`, off outside mod dimensions like every other rule, and a
      test asks the real switch in the real test world rather than a mock.
- [x] Battery and power cell charge state persists and is shown. The charge lives in a component on
      the individual stack, so two batteries in one inventory keep their own levels; a game test
      writes a part-used battery out and reads it back, which is what a chest and a world save do to
      it. Shown as a durability-style bar and a tooltip.
- [x] Seaglide movement is server-authoritative. The push is decided and applied on the server and
      sent to the client via `hurtMarked`; the client never predicts it. Five unit tests cover the
      arithmetic — thrust along the view, a top speed rather than an acceleration, momentum kept
      below the cap — and a game test spends the charge down to nothing and checks that an empty
      glide stops pushing. **Not seen:** a real player being carried by it. Driving the glide needs
      a held right-click and the test bridge has no input injection, so the server half is proven
      and the ride is not.

**The audit, and what followed.** P5 called itself done with four pieces of gear, generated
placeholder icons and no sounds at all. `docs/equipment.md` is the audit that followed: the canon
set of Subnautica, Below Zero and Subnautica 2 item by item, what we have against it, what each
missing piece is blocked on, and where every icon comes from. Acting on it closed most of the gap:

- **Twelve more pieces**, all canon and all with behaviour — Ultra High Capacity and Lightweight
  tanks, three pairs of fins, the Reinforced Dive Suit, Survival Knife, Thermoblade, Flashlight,
  Flare, Air Bladder and First Aid Kit — each with a fabricator recipe and a donor icon.
- **The art pass this phase deferred.** Every equipment icon now comes from a donor, declared row
  by row with its licence in `scripts/import-donor-item-textures.py`. `mcnautica` is the house set
  because it covers most of the ladder in one hand. `make-item-textures.py` keeps the materials
  and the terrain and has stopped drawing gear.
- **The mod's first sounds**: a registry, ten events and fourteen donor recordings, including the
  PDA counting the air down. They are sent to the diver rather than played into the level, because
  the donor files are stereo and Minecraft does not attenuate those with distance.
- **Speed is an attribute**, not a tick of our code: fins and heavy tanks move
  `WATER_MOVEMENT_EFFICIENCY` and `MOVEMENT_SPEED`, so vanilla's own travel code applies them and
  sprint-swimming, currents and Dolphin's Grace keep working without a line here.

**Then the gear screen**, which the audit named as the one thing blocked on us rather than on a
later phase. A three-slot attachment — tank, chip, chip — with its own menu and screen behind `G`,
synced to its owner, and no mixin: everything vanilla can hold stays in a vanilla slot, where the
worn textures and the attributes work for nothing, and the screen takes only what was homeless.
The **Compass** is the first thing it made possible, and the first piece of equipment here bought
with a slot rather than with a hand. The chest slot is free again as a side effect.

**What is still blocked.** Suits for radiation and cold, the repair tool, the laser cutter and the
habitat builder each wait on a system that does not exist (P9, P10, P11), and that is the right
order. The Scanner Room chip and Below Zero's Booster Tank now wait only on their own systems. A
gloves slot and a body slot wait on something to put in them.

---

## P6 — PDA, scanner and databank

**Status:** done · **Blocked by:** P5 · **Size:** L

**Goal.** The PDA: scanning, the databank, blueprints unlocked by scanning fragments, and the
voice that comments on it.

**Why here.** This is Subnautica's identity more than any creature is, and it is the phase where
the inventory helps least with logic and most with art. It needs the scanner item from P5 and it
gates the fragment-driven progression that P9 vehicles and P11 structures rely on.

**The gap.** Art exists in abundance; **logic exists nowhere on our platform.**

**Donors**

- `Descent into Silence-1.0.0.jar` — **the only donor with a working PDA.** MIT. Keybinds
  `Open PDA`, `Next Camera`, `Previous Camera`; 143 UI strings that are real scan entries in PDA
  voice ("A flat calcium-based coral. Contains useful enzymes for water purification and microchip
  crafting."). Fabric 1.20.1, so read and reimplement.
- `All Files.zip` — the art: 339 PDA files (`blank_pda`, `blueprints`, `databank`, `inventory`,
  plus one `inventory_<item>` per entry), 305 HUD stripe files, 13 GUI overlays. **It is an
  OptiFine 1.12.2 pack**, so its CEM `.json` and CIT `.properties` are unusable; the PNGs are not.
- `All Files.zip` again — the 24 PDA voice lines under `sounds/ai/`: `aurora`, `aurora1`–`aurora4`,
  `calorie`, `disable`, `disable_fail`, `distress`, `fluid`, `hq`, `hull_failure`, `landing`,
  `launch`, `lifegrows`, `medkit`, `oxygen_10`, `radiomessage`, `reboot`, `selfscan1`–`selfscan3`,
  `sunbeam`.
- `Below Zero.jar` — PDA items per lifepod (2, 3, 4, 6, 7, 13, 17, 19): story finds as objects.
- `zoli2D's Subnautica` — `Admin PDA`, `Alterra PDA`.
- `subnauticauiandmore-1.0-1.20.4.jar` — 93 GUI textures in the Subnautica style.
- `subnautica.zip` — 3 988 translation keys, the tone reference for every string written here.

**What it ended up as so far**

- `ScanEntry` is a **datapack registry** (`data/<pack>/subnautica/scan_entry/`), not a list in
  code. An entry names a block or an entity type, how many scans complete it, and optionally the
  blueprint it grants. Nothing in Java names a specific block, creature or recipe, and because the
  registry is sent to clients a databank screen will be able to read titles without asking the
  server. Entry titles and bodies follow from the entry id by convention, so a new entry is a JSON
  file and two language keys.
- The directory is the trap worth knowing about: a custom datapack registry loads from
  `data/<pack>/<registry namespace>/<registry path>/`, one segment longer than it looks, and a
  wrong path yields an empty registry in silence — a PDA that knows nothing, looking like a scanner
  bug. A game test counts the entries for exactly that reason.
- `ScanProgress` is a synced, serialized attachment kept **across death**, because knowledge is the
  one thing a diver should not have to earn twice. Half-finished fragments are stored separately
  from finished blueprints, so a datapack raising a fragment count keeps earlier progress; a unit
  test pins that.
- `Knowledge` is the hand-off P9 and P11 were promised: one answer to "may this player build this",
  one switch that turns it off. Its logic is split from its storage — `apply` is arithmetic on a
  progress record, `scan` only saves the result — which is what makes any of it testable, since a
  game test cannot create a player without joining one.
- The Fabricator checks the blueprint of the player who orders the job. A scan entry can opt a
  recipe into progression gating by claiming it.
- Five entries to exercise it: the three outcrops, a cod to prove entity scanning, and the
  fabricator as a three-scan fragment that unlocks the power cell. Their text is written for this
  mod rather than taken from a donor.
- The databank screen on `P`, drawn rather than textured so it scales with any GUI size, and three
  bridge actions so a check can open it, read it back and photograph it. Driving it this way turned
  up two real faults that no test would have: an action that handed work to `Minecraft.submit` and
  waited for it froze the client — actions already run on the client thread — and the fabricating
  recipes were being filed into the vanilla recipe book, which logged a warning per recipe on every
  world join until they were marked special.

**Done when**

- [x] Scanning a target writes a databank entry and can unlock a blueprint. The transition is unit
      tested in both directions, including an entry that unlocks nothing. **Not seen:** a scan in a
      running client — that needs a right-click and the test bridge has no input injection, so the
      item's wiring is reasoned and its logic is proven.
- [x] Fragments are scannable and partial progress persists. Progress is kept per entry and only
      the last scan completes one; the attachment is serialized and copied on death. **Not
      verified:** a save-and-reload round trip of the attachment itself, as opposed to the record's
      own arithmetic.
- [x] The PDA screen is data-driven: adding an entry needs no Java. The screen names no entry and
      no category: it walks the synced registry and the player's progress, derives titles and bodies
      from entry ids by convention, and falls back to the raw category name for a category it has no
      translation for, rather than printing a lang path at the player. Entries never scanned are not
      listed at all — a databank showing every blank page would be a table of contents for the whole
      game. **Seen running:** `scripts/databank-check.py` learns three entries and half of a
      fragment, opens the screen and photographs it, then finishes the fragment and photographs it
      again; 14 of 14 checks pass and the two screenshots show the categories, the dimmed incomplete
      entry turning bright, and the count going from 3 of 5 to 4 of 5.
- [x] Voice lines fire on their events and can be muted. Lines are datapack objects: a trigger, a
      sound id, a caption, a cooldown. Every trigger is something the client can see in state the
      server already syncs — breath, depth, tank charge, scan progress — so the voice costs no
      packets and muting it on the client genuinely silences it rather than asking the server to
      stop sending. Checked in a running client: with the voice muted, three entries were completed
      and nothing was said; unmuting replayed no backlog; finishing the fragment announced the
      blueprint. **The audio is a placeholder.** The lines point at vanilla sounds, because the
      recorded PDA voice in the donor packs is somebody else's work and does not enter this
      repository until its attribution is in the resource inventory. Swapping it in is a change to
      six JSON files.

**Hand-off.** `com.subnautica.pda.Knowledge` is the blueprint-unlock API: `isBlueprintLocked` for a
player, `isBlueprintLockedAt` for a machine at a position. A recipe no scan entry claims is never
gated, so P9 and P11 gate a thing by adding an entry that unlocks it, not by writing a check.

**A bug worth remembering.** The cooldown gate used `tickCount - Integer.MIN_VALUE` as "never
played", which overflows to a negative gap and silenced every line for the whole session. The unit
tests passed throughout: they covered the decision about *what* should fire and not the gate in
front of *whether* it may. It was only visible in a running client, and only diagnosable because the
bridge published the watcher's tick count and last sampled moment — which told apart "never ran"
from "ran and saw the change". Both the fix and that pair of counters are kept.

---

## P7 — Ocean worldgen and biomes

**Status:** done, with the LOD box carried upstream · **Blocked by:** P1, P2, P3 · **Size:** XL

**Goal.** The first campaign's dedicated ocean dimension: the Crater, laid out and as deep as the
game has it, from the Safe Shallows down to the Lava Lakes.

**Why here.** It needs the depth model (P1), the fog and light model (P2) and the materials (P3).
Built before P2 it would be rebuilt after it.

**Donors**, in the order to read them

1. `mcnautica` — **the blueprint.** 20 biomes, 16 density functions, 14 noise entries, its own
   `noise_settings`, 73 placed features. Hand-written, MIT, and the Lost River sub-biomes are
   modelled separately (Bone Fields, Corridor, Ghost Forest, Junction, Tree Cove).
2. `lostriver` — 8 biomes with their own `noise_settings`, 25 configured and 25 placed features,
   on our exact platform and MIT.
3. `se-1.3.2-neoforge-1.21.8.jar` — 52 biome names covering both games; the widest naming and
   coverage reference even though the code is three versions off.
4. `beyond_the_ocean` — on our platform: 177 configured and 177 placed features, 15 biomes,
   29 template pools. Its creatures do not fit, its worldgen data does.

**What it ended up as so far**

- `subnautica:ocean`, its own dimension with its own generator: floor at **y −1024**, ceiling at
  256, **sea level 0**. Sea level zero is the useful part — depth becomes simply −y, and P1 already
  reads the number from the chunk generator rather than from `Level#getSeaLevel`, which answers 63
  everywhere. Verified in a running client: the ocean reports 0 and the Overworld still reports 63,
  in the same session.
- The floor is a shallow global gradient that a large-scale noise moves up and down by hundreds of
  blocks, so depth is somewhere you travel to rather than a number on a screen.
- Four biomes on a vertical ladder — safe shallows, kelp forest, grand reef, lava zone — selected
  by the generator's `depth` function and nothing else. Every other climate parameter is zero, which
  is what makes "reached by descending, not by walking" true by construction rather than by
  tuning. Their water and fog colours walk the same line P2's `WaterProfile` draws.
- The outcrops from P3 are placed per biome: limestone shallow, sandstone through the middle, shale
  deep.
- **A dimension cannot be checked in a game test.** `minecraft:dimension` is read from the datapack
  when a world is created, and the game test server builds its world from a fixed set, so neither
  its level nor its level stem registry ever contains ours — measured against a freshly deleted
  test world, not assumed. `scripts/crater-check.py` does it in a running client instead: 21 of 21,
  travelling to four depths and reading back dimension, biome, sea level and depth at each.

- **The seafloor is tuned against a measurement, not an opinion.** `SeafloorTests` assembles a
  generator from the same noise settings a server would use and asks it for the floor height of 576
  columns 160 blocks apart — no chunk generation, about a second. The shape it reports now:

  | land | shallows | kelp | reef | lava | mean | range |
  | --- | --- | --- | --- | --- | --- | --- |
  | 11 % | 16 % | 24 % | 25 % | 24 % | −251 | −784 to +256 |

  The bounds are asserted, so a later change to the generator has to argue with them. They were
  written loose at first and had to be tightened: a pass that satisfied "every band is reachable"
  put 56 % of the floor in the lava zone, which is a trench with an ocean in it.

  Two findings came out of the loop. The first shape had its mean floor 410 blocks down because
  vanilla's noise functions do not produce the range a reading of the gradient suggests — the
  numbers here are calibrated from measurements, and `scripts/make-crater-noise.py` keeps the
  arithmetic next to them. The second is sharper: **`minecraft:ridge` contributes nothing.** The
  basin term was written against it and raising its factor from 9 to 16 to 100 left the survey
  identical to the digit, which is how a term that is exactly zero announces itself; the same
  expression against `minecraft:continentalness` bit immediately.

- **Flora grows per biome.** Three plants of our own: ribbon weed in the shallows, kelp fronds that
  stack into a bed, and the glow bulb, which carries light into the reef and the deep. One feature
  places all three from data (`SeafloorFloraFeature`), gated on the `plants` feature setting, and
  the seafloor scan it needs was lifted out of the outcrop feature into `Seafloor` rather than
  copied.

  The game tests cover the planting, the stacking, the opt-in, the glow bulb's light, and the
  configured feature read from its own JSON and grown. What they cannot cover is chunk generation;
  the step after the data — whether each biome lists the placed feature — fails loudly on its own,
  since an unresolved id aborts registry loading before any test runs.

- **The ocean was half lava, and that is why nothing grew.** Minecraft fills open space below
  y = -54 with lava rather than with the settings' own `default_fluid`, whatever that says. The
  ocean ran from y 0 down to -1024, so it was water for fifty-four blocks and lava for the other
  nine hundred and seventy. Every feature that needs to stand in water — all the flora, and the
  P3 outcrops with it — found none and placed nothing, anywhere below the first few metres.

  The fix is to lift the whole column over that line: the sea now sits at **y 1024** and the floor
  of the world at **-48**, with the same 1024-block span and the same calibrated terrain, measured
  from a different number. Depth is what the bands and the checks talk about now, not height,
  because height turned out to be the thing that had to move. (Superseded below: the sea is back at
  63, and the generator rather than the height keeps the water.)

  Counted afterwards on a located seafloor, in a 16-by-16 column: **100 ribbon weed and 25 glow
  bulbs**, and no kelp and no limestone — which is exactly what `grand_reef` lists and does not
  list. The ladder, the biomes and the planting all work; they had simply never had water to work
  in.

  How it was found is worth keeping, because three wrong answers came first. The symptom was that
  nothing generated. A hand-placed garden proved the blocks and the light were fine. A game test
  proved the feature plants and that the dimension's gate says yes. `/place feature` then failed
  in the world where vanilla's own seagrass succeeded in the same column, which ruled out the
  position — and one log line printed what the feature was actually looking at:
  `here=minecraft:lava, below=minecraft:sand`.

  **The sea moved back down to y 63, because shader packs could not live with 1 024** (2026-12-16).
  Weird lighting under several packs turned out to be no conflict between Sodium, Iris, Euphoria
  Patches and the SEUS patcher - those check out against each other - but the height: packs
  hard-code the Overworld's numbers. Complementary puts its ocean at 61.9, its atmospheric fog at 63
  and its clouds at 192 and 288; Noble and Photon define `SEA_LEVEL 63`; BSL and Prismarine anchor
  height fog at 62 and 70. Over a sea at 1 024 they drew the clouds 800 blocks under the player, no
  haze, and never darkened the deep, because every depth was still far above their cave line.

  The fix keeps the water and moves the number. `OceanChunkGenerator` is vanilla's noise generator
  with one rule replaced: the fluid picker that puts lava under y -54 now answers the settings' own
  fluid at every height (one access-transformer line opens the field). The sea sits at **63**, the
  floor of the world at **-1024**, the top at 271, with the same 1 024-block span and the same
  calibrated terrain. `SeafloorTests` now builds the deepest column it finds and asserts the water
  just above its floor is water, which is the check that replaced "the floor stays above -54".
  A side effect worth having: vanilla's `Level#getSeaLevel()`, hard-coded to 63, is now right here
  too, and so is every vanilla spawn rule that reads it.

  **Seen, finally, and the first reading of it was wrong.** Three screenshots came back black and
  were written up here as "P2's fog beats a light level of 11". They were not: the camera was
  inside the seabed. Teleporting into an unloaded chunk drops the player — one jump to y=-20 ended
  at y=-79 two seconds later — so every shot was taken from wherever they had fallen to, which
  twice was solid rock. A red-orange frame from the same run had the same shape of cause: falling
  through air leaves the camera dry, our fog hook returns early, and vanilla paints the biome's own
  fog, which in `lava_zone` is red. There was never any lava. Teleport twice, so the second jump
  lands in a chunk the first one loaded, cut a pocket of water, and the deep reads as intended: the
  glow bulbs light a pool of seabed around themselves at y=-350, with the dark closing in at the
  nine blocks P2's profile allows.

  **Found while writing them: the outcrop test had been passing on its own scaffolding.** Its
  helper flooded y=1 and laid no floor, and the template's stone is at y=-1, so the only sturdy
  block beneath the water was the game test's own structure block in one corner — sixteen scattered
  attempts could only ever succeed there. Both tests now lay a seabed and ignore that corner.

- **The lava zone has lava, and it is buried because Minecraft will not keep it any other way.**
  `LiquidBlock#shouldSpreadLiquid` turns a lava source with water above it or beside it into
  obsidian on the next block update, and flowing lava into cobblestone. An open lava lake on the
  floor of an ocean is therefore not something this game permits — not a placement detail, but the
  shape of the whole biome. So a vent is two halves: a sealed chamber of real lava a few blocks
  under the seabed, wrapped in one block of rock on every side, and a chimney over it whose cracks
  and mouth glow, which is the sign that says there is lava under this spot. `LavaVentFeature`
  writes nothing until it knows the chamber fits, because a chimney with no lava under it is the
  thing the feature exists to stop being true.

  The rule is a game test of its own — a bare lava block placed in water, asserted to be obsidian
  a line later — so that a later change which tidies the shell away fails with the explanation
  attached rather than in a world nobody is looking at. A second test sweeps the whole basin and
  asserts no lava block anywhere touches water on any side, and that there was lava to find.

  Two blocks came with it. **Volcanic rock** is the floor, and it is laid by a surface rule keyed
  to the biome rather than by a feature, so the deep is burnt rock before anything decorates it;
  the rule lives in the noise settings next to the density functions, which are still written by
  `scripts/make-crater-noise.py`. **Molten rock** is what shows in the cracks, at light 13, and is
  rock rather than lava for exactly the reason above: the only glow that can stand in open water
  down here is a glow that is not lava. Nothing here adds a gameplay rule — what the lava does to
  a diver who digs into it is Minecraft's business — so the only new switch is the `terrain_features`
  category, which exists so that turning off P11's wrecks does not also turn off the seafloor.

  Counted in a running client on a seabed 812 down, in a box of 27 648 blocks: **169 lava, 15
  molten rock and 2 268 volcanic rock** — about five chambers, which is the density `count: 2` per
  chunk predicts. The grand reef above gets one vent in five chunks, as a word about what is below.

- **Two measurements lied first, in the same way.** Twelve probes thousands of blocks apart
  reported the same seabed to the digit: the arrival wait watched the dimension and the height, and
  every probe flew at one height, so each reading came back from the column before it. That is the
  second time this phase that a number which does not move turned out to be a number that was never
  taken — the first was `minecraft:ridge`. Then the fixed probes found nothing below 471 in an ocean
  whose floor reaches 812, because the deep lies in basins a thousand blocks and more across and a
  scatter of points misses them; `scripts/crater-check.py` now walks downhill from its deepest probe.
  It also reads the seabed from the bridge, which publishes the first solid block under the player,
  so "the lava zone's floor is ours" is an assertion rather than a screenshot somebody agreed with.
  23 of 23 in a freshly created world.

- **How deep the ocean should be, measured rather than argued.** `scripts/depth-benchmark.py`
  generates the same 1 024-chunk footprint from the same seed into a fresh world for each
  geometry, with nothing else loaded in the dimension, and weighs it. `scripts/make-crater-noise.py
  --depth N` writes the geometry; it owns the dimension type as well as the noise settings now, so
  the two cannot drift apart.

  | | base | deep |
  | --- | ---: | ---: |
  | water under the sea | 1 024 | 1 824 |
  | sections per chunk | 80 | 130 |
  | generation, per 1 000 chunks | 285 s | 403 s |
  | chunk data, 1 024 chunks | 1 836 257 B | 2 066 081 B |
  | per chunk | 1 793 B | 2 018 B |
  | space taken on disk | 4 194 304 B | 4 194 304 B |
  | Distant Horizons, this dimension, after shutdown | 37.9 MiB | 39.2 MiB |

  Measured with Distant Horizons 3.4.0, eight minutes parked at one spot with its stock LOD
  radius. The figure is the dimension's own database read after the client has quit, for the two
  reasons below: a live one reads two and a half times larger, and the save's total is mostly the
  Overworld's.

  **The deepest ocean that fits was 1 824 blocks when this was measured**, because the floor had to
  stay over y = -54. With the sea back at 63 and our own generator keeping the deep water, the limit
  is Minecraft's floor at y = -2032 instead, which leaves 2 047 blocks. The script does that
  arithmetic itself and refuses anything deeper, with the number that does fit. The 1 824-block
  benchmark row was measured with the sea at 1 024; its costs scale with the span, not the height.

  What the measurements say is that **depth is cheap in storage and dear in time.** Chunk data
  grows 12.5 % for 78 % more water, which is sub-linear because the extra space is uniform water
  and uniform air, and Minecraft stores a section of one block as a palette with one entry. On
  disk even that disappears: the region format hands out 4 KiB sectors and both geometries fit a
  chunk in one, so a thousand chunks occupy exactly 4 MiB either way. Distant Horizons costs 3.5 %
  more — and costs **twenty times the chunk data** in both, which is the number worth remembering
  about Distant Horizons rather than anything about depth. Generation is where depth is paid for:
  41 % longer, roughly the ratio of the heights.

  **The choice recorded here is to stay at 1 024 for now.** Not because the deeper ocean costs too
  much, but because its terrain is not the same terrain: the density gradient is anchored to the
  span, so stretching it moves every band and the shape calibrated in this phase would have to be
  measured again from scratch. The depth is worth buying when there is content that needs it — the
  Lost River and the Inactive Lava Zone - and the price is now known rather than guessed.

- **Four of the measurements lied before any of them told the truth**, all in the same shape, and
  they are worth listing because the benchmark only became trustworthy once each was caught.
  Generation was called finished when the save folder stopped growing, which a folder that has not
  started growing also does: 1 024 chunks in 65 seconds and nothing written. The folder's size was
  then the wrong thing to weigh at all — it holds the border chunks Minecraft drags in, and their
  number varies, so the same geometry weighed 13.8 MB in one run and 15.9 MB in the next, which is
  more noise than the effect. The benchmark now reads the 1 024 footprint chunks out of the region
  headers by their own length; two runs of one geometry then agreed to 0.01 %. Distant Horizons
  was not installed at all for the run that was meant to measure it, see below. And its database
  reads 378 MiB while open and 143 MiB once the client has quit, because it is compacted on
  shutdown — of which most was the **Overworld's**, where the player stands during generation, so
  the figure to compare is the dimension's own file and not the save's total.

- **The bridged client never had Sodium, Iris, the shader packs or Distant Horizons.** Found while
  the benchmark measured an empty cache for eight minutes. `installClientDevelopmentMods` ran only
  for the five run tasks named in `clientRunTaskNames`, and `runClientBridge` was not among them;
  its mods folder was not among `clientModDirectories` either, and `shaderPackDirectories` left it
  out in the same way. Only the required mods reached it, through the separate task that does name
  it. So the one client every check script drives was the one client that rendered with vanilla,
  while this project's notes promised Sodium and Iris in every run — and every visual check made
  through the bridge, in this phase and the ones before it, was made without them. Both lists now
  include the bridged run.

- **A descent costs nothing worth worrying about, and the budget is now a number.**
  `scripts/descent-profile.py` falls from the surface to 844 blocks down at fourteen blocks a
  second — far faster than anyone swims, which is the point, since it asks for chunks faster than
  play ever will — and reads the frame rate off the bridge rather than off a screenshot, because
  the client publishes its own counter. spark runs alongside and is stopped into a local file.
  Never with `--timeout`: a profiler that stops by itself uploads its result to a web service, and
  this project's work does not go there.

  Measured in the configuration PX asks for rather than against vanilla: Sodium, Iris with
  Complementary Unbound r5.10.1, and Distant Horizons 3.4.1, on a machine with an RTX 5070 Ti and
  twenty cores. From a cold client, 61 readings: **96 fps at worst, 112 on average**, crossing all
  four biomes and ending in the lava zone. The budget the script asserts is 30 fps at worst and 60
  on average, which leaves the better part of a threefold margin; both numbers and the machine are
  written down here because a frame rate without them is an anecdote.

  Two things the dive showed that an opinion would have got backwards. The slow steps are all in
  the **kelp forest**, between 88 and 144 blocks down, where the flora is; the lava zone at 800
  down is among the fastest parts of the dive. Depth is not what costs — content is. And the first
  dive of all dipped to 15 fps once, which looked like a finding until the same dive from a cold
  client with a longer warm-up held 96: the dip was the shader pack still compiling and the first
  chunks still arriving. The warm-up in the script is 45 seconds for that reason, and the dip is
  recorded here rather than quietly dropped, because "it was only the warm-up" is exactly the kind
  of explanation that should be shown rather than asserted.

  The three captures are in `run/bridge/config/spark`, which is where they land and which
  `tools/spark` could not see until now: its capture roots named the plain and second-client runs
  and not the bridged one, the same omission as the mods and the shader packs. Reading them needs
  `scripts/setup-spark.ps1` and the spark MCP server; the frame rate answered the question without
  them.

- **Distant Horizons and the ocean do not agree under water. The Overworld is fine.**
  `scripts/lod-check.py` puts the camera in the same three places before and after a dimension
  change, waits the same ninety seconds for the level of detail each time, and photographs the
  seam. Vanilla render distance 8 so the seam is close, no shader pack so that what the frames
  differ by is the LOD alone. Six frames in `run/bridge/screenshots/lod-*.png`.

  The Overworld passes, and passes *after* a round trip through the ocean: near trees run into
  distant hills with no step and no stale ocean terrain in sight. That is the control, and it
  matters — it says the dimension change itself does not poison the cache, so what follows is
  about this dimension rather than about switching.

  The sea surface looks right. Three hundred blocks down does not. The first frame shows **sky and
  clouds** out where the loaded chunks end, with the distant sea floor standing in it as dry
  columns: the level of detail carries no water, so beyond the real chunks the ocean simply stops
  being an ocean. The second frame, same spot after the round trip, is worse in a different way —
  the far sea floor is shot through with dense black striping where LOD geometry and real geometry
  occupy the same space and fight over it.

  Not ticked, and not a blocker for anything in this phase. Two things are worth knowing before
  anyone works on it. It is invisible in play as long as the player is below the surface and P2's
  fog is doing its work, which is why the descent profile never showed it; the frames above were
  taken by a spectator who outran the fog. And it is Distant Horizons' own water handling, not our
  terrain — the same geometry renders correctly close up in every other check this phase.

  **There is no handle for it on our side, and that was checked rather than assumed.** The obvious
  suspicion was sea level: P1 already records that `Level#getSeaLevel()` lies in every dimension,
  and a renderer that asked the client level where the sea is would be told 63 in an ocean whose
  surface is at 1 024, which would leave exactly these dry columns. It remains a suspicion — what
  can be said is that the pinned API offers nothing to correct it. All 155 source files of
  `distanthorizonsapi` 7.3.0 contain no mention of sea level at all. The one neighbouring handle is
  `DhApiBlockStateWrapperCreatedEvent` with `EDhApiBlockMaterial`, which says what a *block* is
  made of, not where a water column begins or ends.

  So this is upstream work or a rendering-pass concern, not a P7 task.

  **The sea-level suspicion is dead** (checked against the 3.4.1 jar, 2026-12-16). The only
  place Distant Horizons reads a sea level is `DhRoughSurfaceGenerator`, and it asks
  `ChunkGenerator#getSeaLevel()`, which is our noise settings' value (then 1 024, now 63), not `Level#getSeaLevel()`.
  That generator is not even used here: `chunkGeneratorMode = "FEATURES"` builds LODs from real
  chunks. So the water is in the LOD data; what is wrong is how it is drawn from beneath.
  The 7.3.0 API does give handles, just not the one first looked for: `IDhApiGraphicsConfig`
  exposes `overdrawPreventionRadius()` (the striping is LOD drawn behind real blocks, `-1.0`
  auto by default), `transparency()`, `caveCullingEnabled()` and the whole `fog()` group, all
  overridable at runtime. `compat.DistantHorizonsCompat` now uses them: while P2's underwater
  fog is drawing, it holds Distant Horizons' far fog fully opaque in the world fog colour (which
  P2 has already made the water's) and its overdraw prevention at the whole vanilla render
  distance; leaving the water clears the overrides, which hands back the player's own values.
  That hides the tear rather than fixing it, which is the most a mod can do from outside.

  **The far terrain itself was wrong under anything that has water beneath it** (2026-12-17, seen
  while checking the arches). The generator was right - every column of the Floating Island has
  water under its rock - and the LODs still drew it as a pillar to the seabed, and every Tree
  Mushroom as a drum. Raising `verticalQuality` changed nothing. `enableCaveCulling` was the cause:
  it drops what is below `caveCullingHeight` and unlit by the sky, which under a sea is all the
  water under an island, a cap or an arch. `DistantHorizonsCompat` holds it off while the camera is
  in the Crater. The holes past the loaded chunks under water are still there and still upstream.
  **Built and compiled, not yet seen:** re-run `scripts/lod-check.py` with `-PwithDistantHorizons`
  before ticking the box. Watch for holes past the loaded chunks from the overdraw radius.

- **The ocean is the Crater now, not a ladder** (2026-12-16). The four depth bands were the right
  way to prove the generator, and the wrong world: in the game a biome is a *place*, and the
  Grassy Plateaus are 100 m down to the west of the lifepod because that is where they are, not
  because 100 m is grassy. So the map was traced instead of invented. `scripts/crater/` holds two
  grids read off the wiki's maps - the biome map at 16 m a cell and the elevation map at 32 m - and
  `scripts/make-crater-map.py` reconciles them (the two traces differ in scale by 2.4 %, fitted by
  overlap to 0.955), cuts the Aurora out, separates floating ground from the floor under it, and
  writes the three grids `CraterMap` reads. Its `--check` compares the result with the 141
  coordinates the wiki's *Crater Map* article lists outside caves: **the biome is right at 139 and
  the seabed is within 24 m at the median, 69 m at the 80th percentile.**

  The terrain is code rather than noise settings, because the shape is data and vanilla's
  density functions cannot read a grid. `CraterDensity` is a density function type of our own,
  wrapped in `minecraft:interpolated` so it is asked once per cell corner; `CraterTerrain` blends
  the traced floor with a relief per biome - dunes as long ridges, spires in the Crag Field and
  the Mountains, plateaus with steps, reefs with outcrops - and lays the Mountain Island and the
  Floating Island over open water. `CraterBiomeSource` answers from the same map, so the biome and
  the ground can never disagree. The map is identical in every world and repeats every 4 096
  blocks, because the gateway carries the horizontal position across and every gateway needs a
  Crater to arrive in.

  **The caves are laid out, not generated**: `CraterCaves` writes the Jellyshroom Cave, the Lost
  River, the Inactive Lava Zone and the Lava Lakes as tubes and chambers in the game's own
  coordinates, so each number can be checked against an infobox - the Lost River's listed points at
  970 and 909 m, the Jellyshroom Cave's base at 264, the Lava Lakes at 1 440. The routes between the
  listed points are ours. Entrances open where the game has them: the Blood Kelp trenches, the Deep
  Grand Reef, the Mountains and the Jellyshroom Cave's shafts. That needed the depth this phase
  priced and put off - **the world's floor is −1520 now**, 1 583 blocks under the sea, the Lava
  Lakes' 1 470 plus bedrock. `scripts/make-crater-noise.py` still writes the geometry.

  **21 biomes**, each with the wiki's fauna and flora, its own water and fog colours, and the P3
  outcrops: Safe Shallows, Kelp Forest, Grassy Plateaus, Mushroom Forest, Sparse Reef, Grand Reef,
  Blood Kelp Zone, Dunes, Mountains, Underwater Islands, Bulb Zone, Crash Zone, Crag Field, Sea
  Treader's Path, Crater Edge, the four caves, and the two islands. `scripts/make-crater-biomes.py`
  writes them from one row each. The ids `safe_shallows`, `kelp_forest`, `grand_reef` and
  `lava_zone` stayed - the last is the Inactive Lava Zone - so saved worlds keep their biomes.

  `SeafloorTests` checks the place rather than the distribution: it assembles the server's
  generator and reads the seabed at eight listed coordinates (the Dunes come out at 400 m where the
  wiki says 400, the Bulb Zone at 273 against 275), that the islands stand out of the sea and the
  Floating Island has water under it, and that the four caves are open water, roofed, at their
  listed points. Writing it found two faults a screenshot would have taken an evening over: the
  map was read from the wrong resource path, and the Inactive Lava Zone's tube, wider than the Lost
  River's, claimed the Lost River's own listed point at the junction.

- **The Crater is read out of the game, not traced** (2026-12-17). Playing the traced map showed what
  was wrong with it: one height every 32 m had noise laid over it, with wavelengths of 12 to 64
  blocks, so every biome was bumpy and none was flat, and the flora tiers planted about 140 things
  on a chunk where the game has ten. `make-crater-map.py` now reads an installed copy: the octrees for the
  ground, `biomeMap.bin` for the zones, `CellsCache` for every placed plant, and the slots with
  `EntityDistributions` for ores and creatures. Its docstring describes each format. Three things
  cost time and are worth knowing. A slot's chance is divided by its density, and leaving that out
  gives ten times the ore. One height a column sees through the holes over the Deep Grand Reef down
  to the cave floor, so the script closes them and `CraterCaves` opens the listed entrances. And a
  biome with no row in `make-crater-noise.py`'s `GROUND` generates as bare stone; the script now
  refuses that.

  **Arches and overhangs** came after, as an exception to the one height a column rather than in its
  place: full voxels would have brought every pebble back with them. The script looks for open
  water under rock less than 25 m thick, keeps what the sea reaches from the side and is at least ten
  columns of 4 m across, and writes those columns' rock from the top down. Thicker rock is a cave's
  roof and stays with `CraterCaves`. The generator samples every eight blocks of height, so rock
  thinner than that is thickened to it, or it would come and go with where it happens to lie.

  Five places the wiki describes and the 44 biomes had folded into others are biomes now: the Dense
  Kelp Forest, the Blood Kelp Trench, and the Crash Zone's Mesas, Trench and Spit. That covers every
  biome and named part of one in the first game.

- **The flora is the game's, from one donor.** The three plants of our own gave way to 39 from the
  4546B resource pack in `All Files.zip`, imported by `scripts/import-donor-flora.py` with one row
  each: the two kept ids are the Creepvine (`kelp_frond`) and Writhing Weed (`ribbon_weed`), and the
  Bulb Bush (`glow_bulb`) is still our drawing because the pack has none. Creepvine and Bloodvine
  are segmented (`TallSeaPlantBlock`: foot, stem, crown), and grow 8-30 and 6-24 blocks; nine land
  plants grow on the islands through `LandFloraFeature`. 34 of the pack's textures are 1×1
  placeholders whose real colour is in the glow twin, so those plants are drawn from the twin at
  full brightness; the rest get the twin as an overlay, which is P2's emissive handling.

- **The dimension is named for its place: `subnautica:ocean` became `subnautica:crater`**
  (2026-12-16), with its dimension type and noise settings, `CraterDimension` in code, "The Crater"
  in the language file, and `make-crater-noise.py` and `crater-check.py` as the scripts. The other
  two are reserved the same way - `sector_zero` for P13 and `proteus` for P14 - because naming by
  game repeats the namespace and naming by planet would not tell the Crater from Sector Zero, which
  are both on 4546B. The chunk generator's type keeps the id `subnautica:ocean`: it is the generator
  that keeps deep water water, which Sector Zero will use too. Worlds made before the rename lose
  their ocean chunks and send a player logged out there to the Overworld spawn; nothing migrates
  them, since the Crater had just replaced that terrain anyway.

- **Every biome of the first game, caves included: 44 instead of 21** (2026-12-16). The wiki
  splits what the map drew as one cave or one open biome into the places a diver actually names,
  and so does the mod now: the Lost River's Corridor, Ghost Canyon, Bone Fields, Junction, Tree
  Cove, Ghost Forest and Mountains Corridor; the Inactive Lava Zone's Corridor and the Lava Castle;
  the Deep Grand Reef and the Deep Sparse Reef; and a cave system under each open biome that has
  one - Blood Kelp, Bone Fields, Bulb Zone, Dunes, Grand Reef, Grassy Plateaus, Kelp Forest,
  Mountains, Mushroom Forest, Safe Shallows, Sea Treader's Tunnel and Underwater Islands. Biome
  ids of the earlier 21 stayed.

  The caves became data: `scripts/make-crater-caves.py` writes `caves.txt` beside `CraterCaves`,
  198 chambers, tubes, shafts and pillars in the game's coordinates, and fails if any of the 44
  points the wiki lists inside a cave lands outside it. The routes between those points, and the
  small caves the wiki names but does not place (ten under the Safe Shallows, six under the Grand
  Reef, four under the Underwater Islands), are ours and seeded, held under the deepest seabed
  their footprint crosses so that they never break it open. A point is carved in three passes -
  caves, then pillars, then inner caves - which is what lets the Lava Castle stand as a cone of
  rock with a chamber inside it.

  Cave features scan to their floor or roof with `subnautica:cave_scan`, a placement modifier of
  ours, because vanilla's `environment_scan` stops at 32 steps and a Lost River chamber is 120
  high. Every biome's feature lists are sorted, because the vanilla sorter refuses a dimension
  whose biomes order the same two features differently - `theBiomesAgreeOnTheirFeatureOrder`
  builds the sorter over all 44 so that a new row cannot reintroduce it.

  `scripts/crater-survey.py` checks it in a running client: 14 stops from the Safe Shallows to the
  Lava Lakes, each in its biome, and 397 creatures of 20 species within 128 blocks of them, every
  hunter at or under its cap (P8). It found two faults the game tests could not: the Lava Castle's
  outer wall answered no biome, which let the open sea's biome 1 100 blocks up claim the water
  beside it and spawn Safe Shallows fish there, and hostiles filled vanilla's whole monster cap.

- **The missing flora, from Subnautica Ember** (`se`, All Rights Reserved, recorded per row):
  Anchor Pods, Bloodroot, Brine Lily, Crab Claw Kelp, Spiked Horn Grass, Tiger Plant, Jordi's
  Tung, Pyrocoral, the Membrain Tree, Earthen Coral Tubes, Green Table Coral, and two that hang
  from a roof through `HangingSeaPlantBlock` - Drooping Stingers and the Giant Cove Tree's
  tendrils. `import-donor-flora.py` flattens the donor's Blockbench parents and refuses an element
  Minecraft would reject. The large ones are features rather than blocks: Tree Mushrooms, Giant
  Coral Tubes, and the Giant Cove Tree, which grows once, at the game's (−920, −860, 425), from the
  chunk that holds that point. Nine ground and growth blocks came with them, named by us because
  the game has no block names for its ground: Safe Shallows Sand, Grassy Plateaus Sand and Rock,
  Kelp Moss, Tree Mushroom and its stem, Giant Coral Tubes, Giant Cove Tree and the Cove Tree Gel
  Sack. 53 plants now.

**Still to do in this phase**

- **Flora the mod does not have yet**: the Creepvine Seed Cluster, Grue Cluster, Slanted and
  Veined Shell Plates and the Chinese Potato Plant have no donor model in any archive surveyed,
  and the Bulb Bush is still drawn by `make-item-textures.py`. Each wants a model of ours.
- **Places the Crater does not have yet**: the Crash Zone Mesas, the Lava Geysers as their own
  feature (the lava biomes use P3's vents in their place), the brine pools of the Lost River, and
  the Primary Containment Facility. The Aurora's crash site is open seabed until P11.
- Entering is by the Precursor Gateway: a craftable frame lit with a bucket of water, two-way,
  building its counterpart on arrival (`PrecursorGatewayBlock`, `GatewayTests`). That closes the
  first box below; P11 no longer owes the way in.
- The one box still open is the level-of-detail tear, which sits upstream in Distant Horizons.
  Nothing in P7 itself is waiting on anyone, so P7 is done.


**Done when**

- [x] Players choose when to enter the ocean dimension. It has its own generator and height and
      can be disabled in config. The Overworld keeps its terrain and height under every setting,
      and mod plants and resource deposits appear there only when their respective Overworld
      options are enabled.
- [x] Compare the deep candidate against the Y −1024 baseline in fresh saves, with the same seed,
      the same footprint and only the vertical bounds differing; record generation time and saved
      bytes per 1 000 chunks after a clean shutdown, world data and Distant Horizons cache apart.
      Done, with the numbers above. The candidate is 1 824 blocks of water rather than Y −2032,
      which the lava rule has made unbuildable, and the choice is to stay at 1 024 until there is
      content that needs the depth.
- [x] ~~Biomes are reached by descending, not by walking.~~ Superseded by the Crater: biomes are
      places, laid out as the game has them, and `SeafloorTests` checks each against the wiki's
      coordinates and depths. `scripts/crater-check.py` visits five of them in a running client.
- [x] Flora generates per biome with the P2 emissive handling: 53 plants, placed per biome from the
      wiki's lists.
- [ ] Verified with `-PwithDistantHorizons` that LOD terrain matches close terrain after switching
      between the Overworld and the ocean dimension.
- [x] `spark` profile of a descent from surface to lava zone stays inside budget: 96 fps at worst
      against a 30 fps floor, with Distant Horizons and a shader pack loaded.

**Hand-off.** The dimension is `subnautica:crater`: sea level 63, floor −1520, bedrock below that,
and the Crater's 49 biomes where the game has them - `com.subnautica.world.crater` holds the map,
the caves and the biome source. A coordinate in the mod is the game's x and the negative of its z.
A creature belongs to the biomes the wiki's fauna tab puts it in, and its row in
`scripts/make-crater-biomes.py` is where it goes; re-run the script rather than editing
`data/subnautica/worldgen/biome/*.json`. Cave features cannot use a heightmap - it stops at the
seabed hundreds of metres above them - so they scan down from a height inside the cave's range, as
the script's do, with `subnautica:cave_scan`; a new cave goes in `make-crater-caves.py`, which
checks it against the wiki's listed points. Never compute a depth from `Level#getSeaLevel()`: P1 says why - ask `Depths`.

`FeatureSettings.isEnabled(Feature.NATURAL_SPAWNS, level)` is the switch every automatic spawn has
to pass, the same way `TERRAIN_FEATURES` gates vents and `PLANTS` gates flora. Add a category to
`Feature` rather than a loose boolean, and ask `FeatureSettings` rather than the config.

Two rules of this ocean bite anything placed in it. Lava only survives sealed in rock, because
water turns a source to obsidian and a flow to cobblestone through the block above and the four
horizontals — `LavaVentFeature` is the worked example. And vanilla's generator fills open space
below y −54 with lava whatever the dimension's fluid says; `OceanChunkGenerator` replaces that rule
for the ocean, so a new dimension that needs water down there has to use it (or its own) rather
than `minecraft:noise`.

Four scripts check a running client and are the fastest way to see a change: `crater-check.py` for
the dimension and its biomes, `crater-survey.py` for what spawns where, `descent-profile.py` for
the frame-rate budget, `lod-check.py` for the Distant Horizons seam. All four drive the bridged client, which since this phase finally
loads Sodium, Iris, the shader packs and Distant Horizons — every visual check made through it
before that was made with vanilla rendering and is worth repeating. The bridge counts creatures with
the `fauna_census` action; it has to run in creative, since nothing spawns around a spectator.

---

## P8 — Creatures

**Status:** in progress · **Blocked by:** P7 · **Size:** XL

**Goal.** The fauna, from Peeper to Sea Dragon Leviathan.

**Why here.** Creatures need biomes to live in and the P2 lighting to be lit by. Build them in
ascending order of danger, because the AI gets harder in the same direction: passive fish →
scavengers → ambush predators → leviathans.

**Donors**

- `subnautica_flow-1.3.0-forge-1.20.1.jar` — **the animation library.** 105 GeckoLib geometries
  with 105 animations, 168 entity textures, 95 named mobs including Phantom Moth Leviathan and
  Al-An, 74 sounds. Also 16 real status effects to reuse in P12: Khaara, Enzyme 42, Mesmer Effect,
  Symbiote Pathing, Precusor Holding Ray, EMP, Frozen, Leached, Panic, Attracted, Psyke.
- `zoli2D's Subnautica` — 38 geometries, and the only donor modelling **life stages**: Baby Ampeel,
  Boneshark, Crabsnake, Crabsquid, Crashfish, Cuddlefish, Gasopod, Jellyray, Lavalizard, Stalker.
- `mcnautica` — 21 geometries and the cleanest Subnautica-1 roster (50 mobs), MIT.
- `lostriver` — 14 geometries on our platform, MIT.
- `se` — 143 mob names including every Sea Emperor stage, Gargantuan and Six Eyes Gargantuan
  Leviathan with separate segment entities, Ice Worm, Shadow Leviathan, Chelicerate, Ventgarden.
  **Multi-part creatures are separate entities there**; decide early whether to copy that.
- `the_reaper_leviathan-1.0.0-neoforge-1.21.4.jar` — one well-made Reaper with six sounds,
  CC BY-NC-SA 3.0.
- `All Files.zip` — `creatures/`, 499 files: per animal a texture **and** separate near and distant
  sounds. A ready-made distance-attenuation scheme.

**What is built**

- **The last three large species**: river prowler, warper and gasopod, which closes the list of
  named creatures this phase was waiting on. Thirteen donor models, and two of them were taken
  ahead of time by an earlier pass - the add-on's gasopod and river prowler - which is the first
  time that foresight has paid for itself.

  The gasopod is the first thing in the water that is neither prey nor a hunter: no bite at all,
  fifty health, and pods it sheds only at what crowds its *front*, a ninety-degree cone, which
  burst three seconds later into clouds of acid. It sleeps, too - at night its guard shrinks from
  six blocks to two. The river prowler is the boneshark's Lost River twin and separates from it on
  the two lines its data bank gives: it keeps a target it cannot see, and it wears no armour at
  all. The warper is the first creature here that need not swim to reach a diver - past six blocks
  it arrives instead, and a claw that lands sends the diver ten to sixteen blocks off through the
  same gate.

  Four of the seven things learnt here were faults in the checking rather than in the code, which
  is becoming the pattern: a cod killed by the claw it was measuring, a world clock that does not
  answer a write until it ticks, and a box assertion that called 4.39 absurd when the four-block
  cap is the variant's and an individual is scaled off it. All four are written down.

- **The biter and the blighter**: two small hunters that bite and leave. `Skirmisher` holds what
  they share: after each bite the hunter swims clear for 40 ticks, and anything that hurts it
  sends it off for 160. Both are the game's own figures - a bite at most every two seconds, eight
  seconds of flight after any damage - and both are what the donors arrived at too: the 4546B
  map's biter flees after nine bites in ten, `mcnautica`'s pack fish run for 160 ticks.

  Only the biter hunts in packs, which `Skirmisher.huntsInPacks` decides per species. A biter pack
  keeps together through `ShoalGoal`, and when one member takes a target every idle member within
  twelve blocks takes it too, handed on through the pack in `setTarget`. The blighter hunts alone.
  It was first built as a biter pack in another skin, which is what the donors' shared model
  suggested; the game's own description, read once Codex could reach it, calls it more solitary
  and less aggressive, and the base class was renamed from `PackHunter` when it stopped being true
  of both.

  The biter sees twenty blocks, the game's figure; the blighter eight, `mcnautica`'s figure for
  the game's shorter range. The blighter is slower and carries `se`'s three armour. Both have ten
  health, as the game has it, and bite for two: the game's seven of a hundred is a point and a
  half of Minecraft's twenty.

  Twelve variants, five bodies. **Every donor drew the blighter on its own biter's model** - the
  donors' renderers and class names say so - so five biter geometries were taken (one file, four
  recovered from Java) and each blighter wears its donor's biter in its donor's blighter skin. The
  4546B pack dressed the two separately, on a zombie's head. Both are a metre and a half, the
  biter's length in the wiki's size table; the blighter has no figure there and takes its cousin's,
  flagged as an estimate. They were first an estimated metre, set while the wiki could not be read.

  They live in bands rather than in their own biomes, as the ampeel does: the biter in the kelp
  forest in twos and threes and the blighter singly in the grand reef, the depths of the Grassy
  Plateaus and the Blood Kelp where the game and the 4546B map put them.

  Four behaviour tests and a box test: the biter pack shares its quarry, a blighter keeps its own,
  a bite is followed by a break, a wound drives one off for longer. The rally and the break were
  run once with each behaviour switched off as a control, and failed with their own messages, so
  they measure the behaviour and not the pool. The sight ranges key on a player and are
  not game-testable. **Looked at since** (2026-12-17), with `scripts/model-check.py`: all fourteen
  models - seven each, not twelve, two having been added since this was written - stand, face the
  same way and carry their donor's skin.

  One fault, in both species, **found and fixed**: zoli2D's model was drawn from 0.90 to 1.80
  blocks above the creature, while its box ends at 0.62 and every other model of the two starts at
  0. It swam a body's length above what a diver could hit. Its lowest cube sits at 6 of 16 units
  and its render scale is 2.4, so a lift of -0.9 puts it on the box floor where its five
  neighbours are, and the frames agree. This was first written up as the 4546B dress floating,
  with an explanation about dresses to match; **that was wrong on both counts** - the close frame
  centred on the dress shows it resting on the floor, and the floater one place to its left is
  zoli's. The row frame alone did not say which model was which.

  A pack has still not been watched against a diver.

  Also fixed: the egg tests checked the first seven species only, so the eleven added since had
  never had their egg contents or tooltips tested. All eighteen are in both now.

- **The cave crawler and the blood crawler**: the first creatures that walk. `Crawler` swaps a
  fish's swimming setup for a wall-climbing ground navigator and the ordinary controls, keeps its
  air full on land - the game has both amphibious - and sinks it at half its weight in water, since
  vanilla's sixteenth left a crawler that leapt hanging in the sea. Walking pace underwater is
  vanilla's `WATER_MOVEMENT_EFFICIENCY` at its full value, and climbing is vanilla's too:
  `LivingEntity.travel` lifts anything against a wall and on something climbable, in water as on
  land. `mcnautica`'s hand-written `FloorCrawler` was the reference.

  The cave crawler leaps (`LeapAtTargetGoal`, which jumps at where the target is, as the game says
  its lunge does), throws hard with `mcnautica`'s knockback of 1.5, sees twelve blocks and is
  fire-immune. The blood crawler does not leap, is faster and sees sixteen. Both have 25 health,
  `subnautica_flow`'s, against the game's 50, which here would equal the stalker the game makes six
  times tougher; both bite for 1, the game's 5 of 100. Lengths are the wiki's: 1 m and 2 m.

  Eleven variants from six donors: `subnautica_flow` (both) and zoli2D (cave) as files, `se`,
  `mcnautica` and Below Zero (both) recovered from Java, and the 4546B map's, which made both
  spiders disguised as players wearing the body and holding the legs - drawn on a skeleton's pose,
  which is a player's. Each is lifted by its lowest point at rest so it stands on the floor, and all
  eleven were checked standing on stone through the test bridge. Groups are left to spawning: the
  game describes packs that gather on carrion, not packs that share a hunt.

  Blood crawlers spawn in twos and threes on the grand reef's floor, the Blood Kelp's stand-in.
  **The cave crawler has no natural spawn**: its homes - the islands, the Dunes, the Aurora and the
  caves under them - were not built when it was written. A floor-only spawn rule
  (`Crawler.canSpawnOnFloor`, on the `OCEAN_FLOOR` heightmap) waited for them, and P7's Crater now
  spawns it in the Dunes and the Crag Field, and the blood crawler in the Blood Kelp Zone itself.

  Seven tests: a crawler sinks to the floor, walks the floor to its quarry without rising into the
  water, climbs a pillar to what it cannot path to, does not drown in air, the fire rule, the
  floor-only spawn rule, and the boxes.

- **The lava lizard and the lava larva**, the lava zone's pair. The lizard's crust is the game's
  shell of hardened lava, and both its armour and its spit follow from it: with the crust it has
  `subnautica_flow`'s five armour and spits at a target five to sixteen blocks off on
  `mcnautica`'s cadence; a blow struck by the attacker's own hand breaks it, and touching lava,
  magma or `molten_rock` forms it again. The spit is `LavaSpit`, vanilla's small fireball with its
  hit replaced - six damage, nothing set alight - so the client needs no renderer of ours. Bite and
  spit are 6, the game's 30 of 100; health 35, under the stalker as the game's 200 is under 300.
  Every donor animates the lizard swimming, so it is a `Fauna`, not a `Crawler`.

  The larva is a `PreyFish` that also panics when hurt. Its latch onto vehicles, which is the
  whole of its threat in the game, waits for P9 as the bleeder's does. Its length is an estimated
  metre; the size table has none.

  Nine variants: Flow (both) and zoli2D (lizard) as files, `se` and `mcnautica` (both) from Java,
  and the 4546B map's, a held larva and a lizard body held with its head worn. All nine were
  looked at in a client, and the two dresses' boxes are their measured heights. Both spawn in
  `lava_zone`, fire-immune. Five tests: a crusted lizard spits from range and has the armour, a
  broken crust takes both, the crust forms again on molten rock, neither burns, and the boxes.
  Flow's import found a lizard glow map by name that nothing in Flow binds; `Import.no_glow` now
  says so.

- **The boneshark and the crabsquid**, the grand reef's large hunters. The boneshark hunts divers
  and prey fish, and charges a target six to twenty-two blocks off for thirty ticks on `mcnautica`'s
  burst, screeching; it butts its own kind once and lets go. Bite 6, health 35, armour 6.

  The crabsquid goes for a diver at ten blocks, or twenty-four carrying a lit flashlight, and when a
  lit flashlight within sixteen blocks is held on it, it pulses on `mcnautica`'s range and cadence:
  every `PoweredItem` within twelve blocks is emptied for 200 ticks. The charge is held on the stack
  in a `Disruption` component and given back by `PoweredItem.inventoryTick`, so it survives the
  item being dropped or stored. Slash 8, health 80.

  Ten variants, all looked at in a client beside a marker post. The crabsquid is measured along its
  longest side, since two donors draw it upright, and every variant carries a lift to stand it on
  its box's floor. The look found two renderer faults, both fixed: `FaunaRenderer`'s lift ignored
  an individual's size, and `DressedRenderer` centred a dress taller than its box on that box, which
  buried the 4546B crabsquid's legs. `se`'s two models were measured unrotated; the rotated extent
  was wrong for them. Both spawn alone in `grand_reef`. Six tests: the charge, the butt, the pulse
  from a flashlight held on it emptying a bystander's battery too, the rule for what counts as
  shining at it, the charge coming back on time, and the boxes.

- **The rest of the small fish**: boomerang, holefish, reginald and eyeye, so every common small
  fish of the shallows and the reef is now in. Twenty-four donor models, seven of them
  boomerangs. Each species does one thing of its own rather than wearing another set of flee
  numbers:

  - The **boomerang shoals**. `ShoalGoal` follows the fish with the lowest entity id in range,
    which every member works out the same way; following the nearest neighbour instead splits a
    shoal into pairs chasing each other. Vanilla's `FollowFlockLeaderGoal` does the same job but
    is typed to `AbstractSchoolingFish`, which `Fauna` cannot be.
  - The **eyeye watches** a diver within eight blocks and lets them within three before leaving.
  - The **reginald** is the fastest thing that flees; the **holefish** the biggest and slowest.

  A game test drops three boomerangs in three corners of a pool and checks they end up within
  four blocks of their leader. It was run once with the goal switched off as a control and failed
  at 6.7 blocks, so it is measuring the shoal and not the size of the pool. The eyeye's watching
  cannot be game-tested - a mock player never joins the level - and has **not yet been checked in
  a client**.

  **The models have been looked at since** (2026-12-17), all twenty-nine of them - not
  twenty-four - with `scripts/model-check.py`. The boomerangs are the best of the four: nine
  models, one size, all on the floor. The holefish and the reginalds are sound, though the
  reginalds are worth knowing about - their bodies run from 0.40 to 0.87 blocks deep at the same
  0.6 m length, so Ember's and flow's read as a different, slighter animal beside the other
  three. That is the donors disagreeing, not a fault. One fault: **`mcnautica`'s eyeye comes
  apart**, its body and a blue piece of it standing a visible gap away from each other, which is
  the detached-bone fault `docs/porting-creatures.md` describes. `mcnautica`'s holefish is also
  worth a second look - three boxes abutting rather than one fish - though that one may be the
  donor's own crudeness.

  Two things found on the way. zoli2D's models are in its renderers as inner classes, and convert
  like any other Java model: one bone each, still, because the only motion they compute is the
  head turning to look. And `SubnauticaConfig`'s hand-written list of settings to reload had
  stopped at the crabsnake, so the five species after it ignored their `natural_*_model` line.
  Each setting now adds itself to that list.

  The wiki gives no length for these four. Theirs are estimates, flagged in the size table.

- **Four quiet species at once**: bladderfish, hoverfish, rockgrub and cuddlefish. Built together
  because the reef had seven predators and one prey fish, and the lava zone had nothing at all -
  P8's "species in every band" box cannot close on predators alone.

  They share `PreyFish`, pulled out of the peeper, which holds the pattern that was by then
  written five times: a flee distance, two flee speeds, a wander interval. Two of the four do not
  use it, and that is the point. The rockgrub does not flee - it keeps to the floor instead,
  since a swimming goal alone would drift it up the water column - and the cuddlefish comes
  *towards* a diver and keeps two and a half blocks' company, which is the first friendly thing
  in the water.

  Fifteen donor models, the most any one piece of work here has taken. The cuddlefish is the
  first species measured down its **vertical** axis: it is drawn hanging, so its eighty
  centimetres are its height, and the horizontal rule had given it a box two blocks tall. The
  axis is now stated per species in the measuring script rather than guessed from the model's
  proportions - the two cases separate cleanly in the numbers, but a threshold would decide it
  silently for the next creature.

  The cuddlefish's approach is the one behaviour here that cannot be game-tested, for the reason
  the mesmer's lure could not: a mock player never joins the level. It is measured in the bridged
  client instead. The rockgrub's floor-keeping and all fifteen hitboxes are tested.

- **The sand shark**, the first creature that is invisible while it hunts. Left alone over ground
  it could dig it swims down and settles into the seabed; the renderer sinks it so only its back
  shows, and two of the three donors supply a buried pose of their own (`subnautica_flow`'s
  `hide`, `se`'s `idlesand`). It ignores anything beyond six blocks while it is down - its follow
  range is 24, and striking at that distance would make the hiding decoration - and comes up
  through the sand for anything closer, throwing a cloud of whatever it was lying in. Over stone
  it stays in the open, deliberately: an invisible predator in rock would be a threat with no
  tell. 70 health behind 6 armour, 7 damage, against `mcnautica`'s 250 and 6, scaled to this
  ladder.

  Four game tests, all of which need no player: a target can be handed over directly. One of them
  earned its keep twice over - the shark would not bury at all, first because finding the seabed
  and being close enough to settle into it had been written as one question, and then because
  `WaterBoundPathNavigation` reports itself done a good two blocks above the floor. It swims the
  last stretch itself now.

  **Three donor models, not five.** zoli2D's and Below Zero ship a sand shark entity and a texture
  but no model of their own, and a texture belongs to one UV layout.

- **The crabsnake**, the first ambush predator and the first danger that is a *place*. It takes
  where it spawned as a den, never wanders, lunges 25 ticks at 0.12 when a target appears, drops
  anything that gets more than 40 blocks from the den, and breaks off for 300 ticks once it has
  taken 30 damage in one fight - so the way past one is to hurt it, not to kill it. All of that
  is `mcnautica`'s design, the only hand-written crabsnake among the donors; the numbers are
  scaled to this ladder, since its roster puts the crabsnake at 300 health and the sand shark at
  250. 100 health, 8 damage, armour 4.

  Two game tests, and unlike the mesmer's lure they need no player: a den is a position and morale
  is arithmetic. The first caught a real fault - steering the move control straight at the den
  moved the animal so little that it sat where it was dropped, because `Fauna` swims with a small
  in-water factor. It paths home through the navigation now.

  Checked in the client against a living diver: it notices one who arrives after it has settled,
  it does not follow past 65 blocks, and it is back at its den afterwards. The target goal asks
  for no line of sight, as the bleeder's has not since it was built - requiring one left a
  crabsnake that ignored a diver hanging eight blocks off its den.

  **Three donor models, not four.** `se` splits the animal into a head entity and a tail entity,
  and the head alone recovers as 8 bones, 6 cubes and no animation; a head is not a crabsnake,
  and joining it to the tail would mean inventing where they meet. The natural default therefore
  falls to `subnautica_flow`, which is what the rule says to do when Ember has not drawn one.

- **The mesmer**, the first that does not come to you at all. It takes hold of a diver's gaze
  at sixteen blocks and pulls, about a fifth of a block each tick, with nausea, until it is close
  enough to bite for four; then it lets go for half a minute. **Looking away for fifteen ticks
  breaks the hold** - `mcnautica`'s rule, and the best idea in any of the donors, because it is
  the counterplay a player will reach for unprompted. Measured in the client: 5.8 blocks drawn in
  30 ticks while facing it, 0 once turned away. Four donor models, 60 health, `se`'s numbers
  rather than `mcnautica`'s 100 and 7 - the threat is the pull, not the fight. The lure cannot
  be game-tested, because a mock player never joins the level; the rule it turns on is tested as
  a function instead, and the lure itself in the bridged client.

  The hold shows itself: a `subnautica:hypnosis` status effect carries flow's icon and, because
  effects sync to the player they are on, tells the client to draw flow's overlay without a packet
  of our own. Vanilla nausea still does the disorientation, applied beside it with its icon and
  particles off so one thing reads as one thing. The overlay clouds as the hold takes and clears
  as it breaks, which is what makes "look away" discoverable rather than something a player has
  to be told. `hypnosis_overlay` in the client config turns it off; the lure is unchanged without
  it.

- **The ampeel**, the first creature here that does not have to reach you: it discharges, and
  everything living in the water within six blocks takes three points of lightning damage at
  once. Both donors that implement it agree on six blocks; `mcnautica` deals three and `se`
  eight plus slowness, weakness, nausea and knockback every four seconds, which on a creature
  that also bites for five is a drowning rather than a predator. Four donor models, 60 health.
  A game test holds the one piece of physics the donors bothered with: the discharge travels
  through water and stops at the surface.

- **The stalker**, the kelp forest's predator and the first creature here that is a real fight:
  four donor models, 50 health, four damage. Measured in the water - it closes on a diver and
  bites for four after about seven seconds. Its salvage-collecting and its dropped tooth are item
  behaviour and wait for P10.

- **A variant can state its render scale.** The donors disagree about the stalker's size by a
  factor of two, so each variant names the factor that brings its model to about four blocks and
  `FaunaRenderer` applies it per entity. A comparison is then between models, not between scales.

- **Twelve species can be heard, and heard differently from across a reef.** The 4546B pack
  recorded each animal twice, close to and from far off, and the far takes are quieter, duller
  recordings rather than the same take turned down - which is what lets a creature carry across
  open water without being as present as one at arm's length. Which of the two a diver hears is
  decided per diver and sent to them alone, in `com.subnautica.sound.CreatureVoices`: Minecraft
  has no way to say "this sound, but another recording for a listener further off", because a
  sound played into the level is one event for everyone in range.

  The close take carries 24 blocks and the far one 96. Those are not volumes chosen by ear: a
  sound's reach in Minecraft is sixteen blocks per unit of volume, so the volume is the range
  divided by sixteen, and `Carry` states it that way round so the two cannot drift apart. A near
  recording whose volume fell short of its own switching distance would leave a ring of divers
  who are sent a sound and hear nothing, which reads as the animal having gone quiet.

  Sixty-four takes across twelve species, every one mono - a stereo file is not attenuated at all
  and would arrive at full strength ninety blocks away. A species has a voice by being registered
  under a name `ModSounds` knows, so no entity class says anything about sound, and the interval
  is 240 ticks rather than vanilla's 80: the same animal calling every four seconds stops being a
  creature and becomes a metronome.

- **A species is invited to a dimension by name, and the gate alone was an empty corridor.**
  The Overworld opt-in was one switch for every species at once, and reading the code for it turned
  up something the switch could not have fixed: there was nothing behind it. `natural_spawns`
  decides whether a creature *proposed by the world* may appear, and outside our dimensions nothing
  proposes ours — the Overworld's biomes are Minecraft's and hold no entry of ours — so the switch
  opened onto an empty corridor. Setup 3 in `docs/configuration.md` had been describing something
  that could not happen.

  So `[other_dimensions]` gained `spawns`, a list of `"<dimension id>/<species>"` lines in the same
  grammar `disabled_features` already uses, and `SpeciesSpawns` holds the reading of it. Per species
  rather than per dimension because that is the question an operator has: "I want peepers in my
  ocean" should not also bring the warpers. Any dimension can be named, another mod's included, and
  a line naming something that does not exist yet is kept and does nothing, as a disabled entry for
  a dimension still to come already was.

  `GuestSpawner` does the proposing that the Overworld will not: a few positions near each player
  every two seconds, in water, and the creature's own `SpawnPlacements` rule decides whether it may
  stand there — the water check, the floor check for a walker, the gate and the crowd limit are not
  written a second time. The crowd limit is also what keeps a sea from filling, since nothing here
  counts a population.

  The shorter road was a biome modifier adding our species to the vanilla ocean, and it is the wrong
  one. Minecraft picks one entry from a biome's weighted list per attempt and then asks whether it
  may spawn; a refused entry spends that attempt. Entries of ours in the vanilla ocean would thin
  out Minecraft's own fish for everyone who installs the mod and invites nothing, and P0's promise
  is that an unmodified world stays unmodified — "unless you count the cod" is not that promise.

  Measured in a client, with a control, because the first four runs of `scripts/invited-check.py`
  all "passed" while proving nothing. A world keeps its config between runs and rewrites it from
  memory when it unloads, so editing a config while that world was open had the world put the
  previous run's invitation straight back; a creature is saved with its chunk, so a census in a
  reused world counts the last run as well as this one. The control therefore agreed with the
  experiment - twenty-four peepers in a sea that nobody had invited anything into - and a control
  that agrees with its experiment is not a control. It is clean now: the run leaves any open world
  before writing a config, recreates the world, clears what it is about to count, and only then
  asks. An uninvited sea stays empty for forty seconds; an invited peeper reaches its crowd limit
  of twenty-four in about forty-five, holds there for the two minutes after, and nothing else turns
  up beside it.

  The pace is a setting and the first value was wrong. Six attempts a player every two seconds put
  two dozen peepers in an empty sea in ten seconds, which reads as an infestation arriving rather
  than a place being lived in. Two attempts puts a guest in the same forty-to-ninety-second range a
  reef at home fills in, and the crowd limit decides where it stops either way.

  A mutation test earned its keep on the way. `SpeciesSpawnsTest` claimed the grammar had a trap in
  it, that splitting an entry on the first slash rather than the last would misread a dimension
  whose own id holds one. Splitting the other way and running the tests: all six still passed. The
  claim was wrong — a lookup never splits an entry at all, it puts the halves back together and
  compares whole strings, so both splits accept exactly the same lines. The real trap was one line
  further down, where `in()` collects a dimension's invitations by prefix: drop the slash from that
  prefix and `minecraft:overworld` quietly collects everything written for `minecraft:overworld_deep`.
  That mutation the tests do catch. A test that passes against a planted fault was testing a story
  about the code rather than the code.

  One harness note worth keeping, since it cost twenty minutes and an accusation I had to withdraw:
  the biome in the bridge's `/state` comes from the client, which only knows a biome once its chunks
  have arrived. Read it twenty ticks after a three-thousand-block teleport and it reports the biome
  the player left, which looks exactly like a teleport that did not happen - and, when a second
  session had just run Gradle over the same checkout, looks even more exactly like a client running
  on half-written classes. It was neither. Forty ticks of settling fixed it; `@s` and `@p` both work
  from the bridge, and nothing was lying.

- **Every biome a diver can reach fills up, and the band was the wrong unit.**
  `scripts/band-check.py` visits one place in each of the nineteen surface biomes and waits until
  the count stops climbing. All eighteen that should hold life do, between three and ten species
  each and ten to sixty-three animals, from the Safe Shallows at 30 m to the Crater Edge at 1200.
  The Crater Edge is the exception and is right to be: in the game it holds three adult Ghost
  Leviathans and nothing else.

  The first version sampled by depth down one column and said something useful by failing: every
  stop from 10 m to 1250 m reported `kelp_forest`. The Crater's biome grid is one letter per
  column, so a diver going straight down never leaves the biome they started in, and below the
  seabed they are inside rock, where the census reads zero for a reason that has nothing to do
  with spawning. A depth band is not a layer in this world, it is a place - the same thing the
  Crater rewrite said in 2026-12-16, arriving a second time from the other direction. So the
  stops are places, read out of `biomes.txt` and `floor.txt` as `CraterMap` reads them, one per
  biome at the cell whose floor is nearest that biome's median. Reading the grids beats keeping a
  table of coordinates: the stops follow the map when the map moves.

  Two things the run is not. The census counts everything within 96 blocks, so it says there is
  life at a place, not that the place's own list produced it - the Crash Zone Trench came back
  with eight species on an empty list of its own, which is the Crash Zone leaning in over the
  rim. That is not a rare edge: measured on the grids, the 96 blocks round the Blood Kelp Trench
  stop are about 1010 trench cells against 700 Dunes and 80 Sea Treader's Path, so two fifths of
  that census is somebody else's biome, and it is what put nine cave crawlers in a trench whose
  list has none. Across the whole trench, 60 % of its cells have the Dunes inside 96 blocks. A
  census at this radius is always partly a census of the neighbours. And the thirty cave and
  sub-biomes are not in the surface grid, so they were not visited.

  Also checked on the way, and worth keeping: at all nineteen stops the biome the client reported
  matched the letter in the grid, which is the generator and the world agreeing at depths from
  30 m to 1200 m.

  The four biomes with no fauna in their files are all correct as they stand, each waiting on a
  species nobody has built: the Crater Edge and the Crash Zone Trench on the leviathans, the
  Crash Zone Spit - which is land - on the skyray, and Bone Fields Caves on the shoal of fish and
  the spinefish. The cuddlefish spawns nowhere on purpose: the wiki is explicit that it is
  hatched from an egg and that there are no wild specimens.

- **The model harness framed every creature from its hitbox, which for a leviathan is a lie.**
  `scripts/model-check.py` sized the stage, the ruler and the camera from `Body`'s width. For a
  fish that is the animal. For a leviathan it is the capped box amidships - a Ghost's is 4 x 4
  while the animal drawn around it is 107 blocks long - so the camera stood eight blocks from a
  creature twenty-six times that, and the deferred worry about trailed variants being cropped was
  the smaller half of the problem. It now reads the length out of the size table in
  `docs/porting-creatures.md`, the way the biome walk reads its stops out of the Crater's own
  grids: 34 species parse, and the one name that did not match - the registry's
  `sea_emperor_baby` against the table's `Sea Emperor Leviathan Baby` - is resolved by trying the
  word both ways rather than by a list of exceptions.

  Putting real lengths in uncovered three failures that are all silent, and that is the part worth
  keeping. Every leviathan's stage clears more than Minecraft's 32768-block `/fill` limit - the
  Sea Dragon's pass is 196,080 blocks - and the bridge answers `{"ok":true}` to a refused fill
  exactly as to one that worked, so the stage would have been built out of nothing and the empty
  frames blamed on the models. The Sea Emperor's ruler post, one block per metre, would have
  stood to y 380 in a world that stops at 320, where `setblock` fails just as quietly. And a row
  of four Sea Dragons needs a camera 640 blocks back, well past any render distance, which returns
  an empty frame that looks exactly like a model that never spawned - the same shape as the
  census that passes while measuring nothing. Fills are now cut into slabs under the limit, the
  post is capped at 12 and the floor carries the long measure, and a frame that needs more than
  eight chunks of render distance says so before it is taken.

  Two smaller things fixed with them. The row frame fitted the distance between the first and last
  model and so cut both of them in half, length-wise; it now fits the row plus a length. And the
  summon had no `Size`, so every frame was of an individual rather than of the model - `Fauna`
  rolls a size within 15 % on each spawn, which makes the same variant differ by up to a third
  between two runs.

  **Checked without a client**, by running the harness against a recorder in place of the bridge:
  across eight species from the peeper to the Sea Emperor, no fill exceeds the limit, nothing is
  placed above the build height, and the giants switch to the overhead frame. **Not checked in a
  client**: whether the frames are any good. That wants the next bridged run.

- **A full reef costs about a fifth of the frame rate, and the floor is never close.**
  `scripts/reef-budget.py` sits a diver at three places, lets spawning fill the water round them,
  and measures the same place twice: as the reef settles, then with every creature of ours killed
  and spawning off. One frame rate on its own says what the place costs, which is not the
  question; the difference is what the creatures cost, and that is the only part a cap can act on.

  Measured in the configuration PX asks for - Sodium, Iris with Complementary Unbound r5.10.1 and
  Distant Horizons, render and simulation distance 12, on the RTX 5070 Ti - with spark running
  across all three stops and stopped into a local file.

  | Place | Creatures | Worst | Full | Empty | The creatures cost |
  |---|---|---|---|---|---|
  | Safe Shallows, 12 down | 63 | 66 fps | 81 fps | 105 fps | 24 fps |
  | Kelp Forest, 20 down | 63 | 61 fps | 89 fps | 86 fps | nothing measurable |
  | Grand Reef, 220 down | 34 | 73 fps | 109 fps | 124 fps | 15 fps |

  The budget is the descent's, 30 fps at worst and 60 on average, and the worst reading anywhere
  was 61. The kelp forest came out 3 fps faster full than empty, which is not a reef that speeds
  a client up: it is the run-to-run spread, and it sets the resolution of the other two figures.
  The honest reading is that a settled reef costs somewhere between nothing and a quarter of the
  frame rate, and that the floor has twice the room it needs.

  Three things worth keeping. A reef fills in 40 to 150 seconds and then holds: the shallows and
  the kelp forest both settle near 63, with biter, bleeder, crashfish, sandshark and mesmer each
  standing at exactly the cap their registry gives them. The grand reef settles at half that, 34,
  because the deep biomes list fewer species, so depth buys frame rate - the same thing the
  descent found, where the slow steps were all in the kelp and the lava zone was among the
  fastest. And a cap is not a population limit: the grand reef holds four bonesharks against a
  cap of three and has held nine mesmers against five, because `Fauna#spawnRule` refuses a spawn
  where the species is already at its cap within 128 blocks and says nothing about an animal that
  spawned further out and swam in. The check called that a failure at first and the check was
  wrong; it now asserts what a broken rule would actually look like, a species many times over,
  and prints the drift.

  Not covered: the leviathans, which are placed but not yet drawn, and 53 persistent Reefbacks
  outside the caps are exactly the case this measurement does not reach.

  Four tests, on the rule rather than on the sound: a game test has no players in it, so
  `carryAt` answers in distances and volumes and is asked directly, as the mesmer's lure is. The
  rest is seen rather than heard, by `scripts/voice-check.py`: a sound cannot be listened to
  through the bridge, so the check photographs the subtitle. Eight biters at ten blocks wrote
  "Biter calls"; the same eight at sixty wrote "Biter calls, far off"; a blighter left standing
  nearby wrote its own close line in both frames, with the direction arrow Minecraft adds. The
  two recordings carry different subtitles on purpose - a player reading them should know whether
  the thing is beside them or across the reef - and that is also what makes the switch visible.

- **The crashfish**, the first that lurks and then detonates: five donor models, a spawn egg
  each, and a blast that hurts what is near it and leaves the seafloor alone - two donors pass
  DESTROY and one passes BREAK, which carves a crater, and nothing here lets a creature edit the
  world. Measured in the water: it swims eight blocks to a diver in about six seconds and takes
  twelve of twenty hearts' worth of health, and the concrete floor under it is untouched.

- **The crashfish has no coral tube to hide in, and the material for one exists.** The 4546B
  pack carries `textures/flora/coraltubes.png`, an item model and a WorldEdit schematic. A tube
  block would give the ambush its hiding place, let `animation.Crashfish.exp` play as a wind-up,
  and let the fish move to the shallows where Subnautica puts it. See the pack's entry in
  `docs/resource-inventory.md`.

- **Natural spawns default to Subnautica Ember's model**, and each species can list multiple models
  to spawn together. Each spawn egg offers one donor's model.

- **The bleeder**, the first creature here that hunts the player: four donor models to choose
  between, a spawn egg each, a server setting for natural spawns, and a home in the kelp forest
  and the grand reef but never the safe shallows. It is a `MONSTER` for spawn-cap purposes, so a
  hunter stays rarer than its prey.

- **The variant machinery is no longer the peeper's.** `FaunaVariant`, the variant storage in
  `Fauna`, one generic spawn-egg item, one generic model and one generic renderer now serve any
  species with a comparison running. Adding the bleeder's four models cost an enum and two
  overrides; the peeper's own class shrank from 150 lines to 54.

- **The fauna foundation, and the peeper on top of it.** `com.subnautica.entity.Fauna` is the base
  every species sits on: smooth swimming control, water-bound navigation, a GeckoLib controller
  that plays the species' own swim animation, and `canSpawn`, which is the whole spawn rule in one
  place. A species adds its goals and its attributes and nothing else. `Peeper` is forty lines.

  The spawn switch reads `Feature.NATURAL_SPAWNS`, and reads it **only for natural spawns**. A
  spawn egg, a command or a spawner is somebody saying yes on purpose, so the dimension is not
  asked again — the same distinction P0 draws between automatic rules and deliberate acts. The
  placement is registered with `Operation.REPLACE` rather than `AND`, because a vanilla default
  left in place would quietly reintroduce the spawning the switch exists to stop.

  **Natural spawns have a cap per player and species** (2026-12-16), `Fauna#spawnRule(crowd)`: no
  natural spawn when that many of its species are within 128 blocks of the player it spawns for.
  `scripts/crater-survey.py` found what vanilla's caps do to a sea of few hostiles: they share the
  monster cap of 70, so the Kelp Forest had 43 bleeders and 16 stalkers within 64 blocks and the
  Grassy Plateaus 46 biters and 21 sandsharks. A first try counted a 48-block box round the spawn
  itself; it held there and still let 40 bleeders fill the range round one player, back within 50
  ticks of being killed. Vanilla's `spawn_costs` were the data-driven alternative and were passed
  over: their charge field repels a creature's own pack, so biters and peepers could not spawn in
  groups. The caps are in `ModEntities#registerSpawnPlacements`, one per species.

- **The models are the donors', and there are two of them on purpose.** The first peeper here was
  built from scratch, which was the wrong instinct: the project's rule is to take an existing model
  and build only where no donor covers the object. That model is gone, and with it the generator
  that made it — both are in the history if a creature ever genuinely has no donor.

  `scripts/import-donor-model.py` takes a creature out of an archive and into our namespace, one
  declared row per import, so provenance is code rather than memory. It prints the animation names
  it finds, which matters more than it sounds: donors name them as they please, and a guessed name
  renders a motionless fish with nothing in the log.

  Two peepers are in the mod at once so they can be judged in a running client rather than from
  their bone counts. `PeeperVariant` switches geometry, texture and animation per entity, set by
  `/summon subnautica:peeper ~ ~ ~ {Variant:1}`. When one wins the other goes, and the variant
  switch goes with it.

  Thirteen variants, listed with their bodies and licences in `docs/configuration.md` and
  `docs/resource-inventory.md`. Four brought geometry (`subnautica_flow` and its arctic peeper,
  `lostriver`, `zoli2D`); the other nine are a donor's texture worn by one of those bodies. One
  spawn egg each, naming the donor on the item and its licence in the tooltip. The server config's
  `natural_peeper_model` lists the models natural spawning can use.

- **Every donor that drew a peeper has one worth looking at, model or no model.** The first pass
  took only donors that shipped geometry and called four archives the whole field. That was the
  wrong cut. Nine more donors drew a peeper and shipped the texture alone, because their models
  are compiled Java rather than data: Subnautica Ember has 143 mobs and not one geometry file.
  Separating body from texture in `PeeperVariant` brought all of them in, including
  `subnautica_flow`'s arctic peeper, a second model sitting beside the one already taken.

  `mcnautica` is the single deliberate omission: its peeper is byte-identical to `lostriver`'s,
  down to the md5 of both model and texture.

  The 4546B resource pack taught the importer something. Its `creatures/peeper.png` is a 1×1
  transparent stub and the fish is drawn entirely in `peeper_e.png`, Optifine's emissive layer, so
  the emissive file is the texture there. The importer can now take a texture without a model,
  which is what made the other eight possible.

- **Animations come across too, where the donor used keyframes.** `scripts/javamodel` reads an
  `AnimationDefinition` and writes the animation format GeckoLib loads; the two agree about what a
  keyframe is, so the reader is short. Three of the five recovered peepers animate - Ember's two
  and After Zero's - and two stand still, because Below Zero and Minenautica move their models
  with trigonometry inside `setRotationAngles` and there are no keyframes there to read. Sampling
  a curve into keyframes is a different job and has not been done.

- **What this phase learned is in `docs/porting-creatures.md`.** The peeper cost a day in faults
  that each render a wrong model rather than failing: a texture on the wrong body, rotations
  negated twice, `inflate` dropped silently, a donor's render scale left behind, and GeckoLib's
  glowing layer blanking every base texture. The next creature should cost none of them.

- **They rendered dark because of our own renderer, and the first explanation here was wrong.**
  Asked why some peepers came out nearly black, this file first said the donors drew dark
  textures, with median luminances to back it. The measurement was real; the conclusion was not.
  Putting all thirteen on white concrete in Overworld noon settled it: a vanilla cod and an armour
  stand in the same frame are lit correctly while every peeper is black, bar the four whose glow
  pixels show through. Taking `AutoGlowingGeoLayer` off the renderer makes all thirteen render in
  full colour in that same frame.

  So GeckoLib 4.9.6's automatic glowing layer blanks the base texture of every model it is added
  to, with or without a mask — `lostriver` has none and was black too. The masks are not at fault
  either: they are 1 % to 9 % opaque, which is what a glow mask should be. The layer is gone and
  the cause belongs upstream. The emissive maps lay unused until `FaunaRenderer` got a layer of its
  own, which draws the model again over the first pass and leaves the skin alone.

  What the brightness measurement is still good for: the donors do differ, `flow` at median 37 of
  255 against `zoli` at 65, which matters when choosing between them for deep water. It was never
  why they were black.

- **Five tests, and one of them taught me the platform.** The first version asserted
  `canBreatheUnderwater()` and failed: no vanilla fish returns true for it either. A `WaterAnimal`
  does not breathe water — it refills its air while submerged and drowns on land. The test now
  asserts that behaviour instead of the flag, which is the difference between testing a name and
  testing what the fish depends on. 37 tests pass, up from 32.

**Still to do in this phase**

- The peeper drops nothing when killed. Edible fish belong with P10's food and items, so the loot
  table waits for that rather than inventing an item here.
- **The event sounds are wired, each to the moment that makes it.** Nine of them: the bleeder's
  bite and the blood crawler's strike on a landed hit, both crawlers' scuttle in place of the
  floor's own step sound, the crabsnake's growl when it settles on a diver, the mesmer's lure as
  it takes hold, the ampeel's discharge, the lava lizard's fire as it spits, the crashfish's
  blast before it is gone, and the crabsquid's EMP when a lamp is shone at it. No timer behind
  any of them.

  Five carry a far take and go out per listener through `CreatureVoices`, the same way the
  voices do. Three were recorded once - the bite, the EMP and the blast - and are played the
  ordinary way, with the reach written as a distance and turned into a volume rather than a
  volume picked by ear: sixteen blocks for a bite, forty-eight for the pulse, sixty-four for the
  blast, which is what a vanilla explosion carries. The footsteps are the odd ones: the pack has
  distant takes and they are not used, because a step plays at vanilla's step volume and reaches
  about two blocks, so a far take has nothing to be far for.

  These are constants in `ModSounds` rather than names looked up at the call site. A voice is
  chosen by whatever species a creature is registered as; an event is written into one piece of
  behaviour, and a misspelt key there should not compile.

  Seen firing in a client, since a test cannot reach the half that matters - whether the moment
  in the code is a moment that arrives in a game. `scripts/event-sound-check.py` puts a diver in
  survival in a flooded box with one species at a time and photographs the subtitles, then keeps
  only the frames that caught one and stacks them into a sheet. Three faults in the harness
  before it read anything: eight species round one diver, where a frame that does catch a
  subtitle cannot say which animal made it; a dry floor, on which every swimmer drowned in air;
  and a frame every fifteen seconds against a subtitle that is up for three. The crabsquid is
  the one done by hand - it answers light and nothing else, and a flashlight placed by command
  does not stay lit.
- The nine small fish have no recordings, because the pack made none. That is probably right -
  a holefish is silent in the game too - but it is an absence by default rather than a decision.
- Still to come: the leviathans.
  The crabsquid's pulse should shut down vehicles and bases once P9 has them, and it should be
  drawn to the seaglide's and vehicles' lights as well as the flashlight's. The lava lizard should turn on warpers, which the game has it do, once
  there are warpers.
- The lava larva does not latch: that waits for vehicles in P9.
- The cave crawler spawns on the islands, in the Dunes and their caves, the Crag Field and the
  Underwater Islands' caves; the Aurora waits for P11's structures. The floor rule needs no
  heightmap for a cave: the `OCEAN_FLOOR` registered with it is read only by chunk-generation
  spawns, and natural spawning asks the predicate alone.
- The biter, the blighter and the crawlers play only their swim or their walk and rest.
  `subnautica_flow` and `mcnautica` ship an `attack` animation for all four and for the lava
  lizard, which wants a second
  animation controller on `Fauna`.

- The bleeder does not latch. In Subnautica it attaches and drains, and the donors model that -
  `subnautica_flow` rides the player and applies Wither, `se` has a `sucking` animation for it.
  It bites instead, and the latch is left for when riding and a drain of our own are worth
  building properly.

**Done when**

- [x] By default, custom mobs spawn naturally only in enabled mod dimensions, within their
      configured biomes and depth bands. Every one of the nineteen surface biomes was visited and
      censused; all but the Crater Edge fill, and that one is empty in the game too.
- [x] With Overworld mob spawning enabled, configured species spawn there with mod dimensions,
      story, other Overworld content, progression gates, custom oxygen and ambient pressure off.
      An invited peeper fills an Overworld ocean to its crowd limit in about forty-five seconds; an
      uninvited one leaves it empty.
- [ ] Leviathan AI is server-side and does not stutter under DH.
- [x] Near/distant sound switching works.
- [x] Entity count at a reef stays inside the `spark` budget.

---

## P9 — Vehicles

**Status:** not started · **Blocked by:** P4, P5, P7 · **Size:** L

**Goal.** Seamoth, then Prawn Suit, then Cyclops — each a moving, powered, upgradeable, breakable
vehicle with its own depth limit.

**Donors**

- `mcnautica` — vehicles as entities with Fragment items and full Depth Modules MK1–MK3 for
  Seamoth, Prawn and Cyclops, plus Mobile Vehicle Bay. MIT, and the module logic transfers directly.
- `SubCraftica_2.5_1.12.2.jar` — **the best part set:** 26 OBJ models including `seamoth`,
  `seamothengine`, `seamothorient`, `seamothprop`, `seamothtorpedo`, `prawn`, `prawnarm`,
  `prawnadrill`, `prawnengine`, `prawnjet`, `prawnjetrotor`, `prawnator`, `prawntracpad`,
  `moonpool`, `subnautica_vehiclebay_decor`, `powercell`, `seat`. It is a Flan's Mod content pack,
  and the sibling `Flans-Mod-Ultimate-2.0-1.21.1` checkout can load it, so the models can be
  inspected in-game before any porting.
- `seamoths` — 62 recipes, the upgrade and colour tree.
- `BetterDiving` — Seamoth entity with its GUI, with source.
- `se` — Prawn Suit arm upgrades: Grappling Arm, Propulsion Cannon, Thruster, plus Snowfox and
  escape rocket parts.
- `the Ocean Of Subnautica.zip` — the modlist points at Valkyrien Skies + Eureka! Ships for
  physics-based vehicles. Evaluate, do not assume: it is a heavy dependency on a different platform.

**Done when**

- [ ] A second player sees the vehicle move and ride correctly (`runClient2`).
- [ ] Depth modules raise the crush depth and the hull takes damage past it.
- [ ] Power draws from the P5 battery system.
- [ ] Entering and leaving transfers the P1 oxygen source.
- [ ] With progression gates disabled, players can build enabled vehicles without campaign unlocks.

---

## P10 — Base building and power

**Status:** not started · **Blocked by:** P3, P4 · **Size:** L

**Goal.** Habitats: hull pieces, corridors, windows, hatches, moonpool, power, and hull integrity.

**Donors**

- `zoli2D's Subnautica` — **the strongest set:** 424 items and blocks across 12 creative tabs
  including Indoor Modules, Outdoor Modules and Building Blocks; 252 block names, Airlock,
  Air Lock Trapdoor, Ladder, Aquarium, Anchor Pods.
- `minenautica_1.19,5.jar` — Foundation, Floor, Base Light, Base Railing, Base Roof, Hatch,
  Habitat Builder, Glass Trapdoor, Blue Titanium Wall.
- `subanuticaafterzero` — Alterra Hatch, Bulkhead, Bulkhead Barrier, Locker, plus a Precursor
  construction set (Floor, Floor Detailed, Light, Big Light, Button, Fan, Databank) and Ion Cube
  as block, stand and grabber.
- `se` — Base Hull, Base Hatch, Base Hull Stairs, Lifepod Hull variants 2–19.
- `beyond_the_ocean` — Hull Module tiers 1–3, on our platform.

**Done when**

- [ ] Hull integrity is computed from placed pieces and shown.
- [ ] Flooding is a state, not an instant kill.
- [ ] Power generation and storage feed the P5 charging logic.

---

## P11 — Structures: lifepod, wrecks, Aurora

**Status:** not started · **Blocked by:** P7, P10 · **Size:** L

**Goal.** The places that hold the story: Lifepod 5, wrecks with fragments, Degasi bases, the
Aurora.

**Why here, and why it is hard.** This is the **weakest asset area in the entire inventory.**
Only `beyond_the_ocean` ships a real structure set (18 structures, 29 template pools), and its
fiction is different. The Aurora exists as interior blocks in `zoli2D` (Aurora Floor 1–5, Light
1–4, Coil, Battery, Black Box, Captains Data) and as `Aurora Hull Burning` in `se`, but **not as a
finished structure anywhere.** Degasi bases and wrecks are absent. Budget authoring time, not
porting time.

**Donors.** `beyond_the_ocean` for the template-pool mechanics; `zoli2D` and `se` for interior
blocks; `Below Zero.jar` for the per-lifepod PDA items that give wrecks their payload;
`Minenautica v1.2.0.jar` had a `Schematics` package, an idea worth a look for prefabs.

**Done when**

- [ ] Players who choose the campaign start arrive at a reachable lifepod in the campaign
      dimension. The default Overworld spawn works normally.
- [ ] Wrecks carry scannable fragments that feed the P6 blueprint system.
- [ ] Structures place correctly in enabled dimensions without floating or burial. Overworld
      structure generation requires its own opt-in.

---

## P12 — Story, audio and the ending

**Status:** not started · **Blocked by:** P6, P8, P9, P11 · **Size:** L

**Goal.** The arc: Sunbeam, the Aurora explosion, Kharaa, Enzyme 42, the Sea Emperor, the rocket.

**Cutscenes.** The server triggers story events and advances objectives. A scene timeline cues
entities, animations, sound and effects in the world. Players can use an optional cinematic camera,
skip it during a scene, or disable it in client settings. Story events and objective updates work
the same way for players who keep their own camera. Check cinematic camera behavior against the
P2 rendering compatibility requirements.

**Donors**

- `subnautica_flow` — Khaara and Enzyme 42 as working status effects, with syringe items and death
  messages, plus 14 paintings.
- `All Files.zip` — the 24 PDA voice lines; `aurora`, `sunbeam`, `hull_failure`, `distress` are
  exactly the story beats.
- `Subnautica Background Music v1.4.zip` — 51 original tracks by Simon Chylinski and Ben Prunty,
  including `a_familiar_room`, `ancestry`, `crescent_dunes`, `left_to_bloom`, and `end/credits`.
  They sit on vanilla music slots and must be rehung on our own events for biome-bound music.
- `Subnautica_AI_v2.0.zip` — 19 cave ambience files for underwater atmosphere. **Not voice lines**,
  despite the name.
- `se` — Sea Emperor in every stage, Neptune Rocket, Neptune Player Rocket, escape rocket parts,
  Quarantine Check Terminal and Sunbeam Cutscene Player as a story-trigger reference.
- `subanuticaafterzero` — its world save shows an `intro_start` dimension used purely for an
  opening scene: a clean pattern for a cutscene without touching the main world.
- `mcnautica`, `subanuticaafterzero` — Precursor blocks, Ion Cube, Databank Keys for the gated
  Precursor facilities.

**Done when**

- [ ] The arc is completable from lifepod to launch.
- [ ] In a dimension with story disabled, the mod starts no story timers, radio events, campaign
      effects or cutscenes, even while story is enabled in another dimension.
- [ ] A live scene plays from in-game assets. In multiplayer, skipping or disabling the cinematic
      camera is local to each player, and all participants receive the same story progression.
- [ ] Kharaa progresses on a timer and is cured by Enzyme 42.
- [ ] Music is biome- and tension-driven, not slot-driven.

---

## P13 — Below Zero

**Status:** not started · **Blocked by:** P12 · **Size:** XL

**Goal.** A separate, configurable Below Zero dimension with arctic biomes, Seatruck, Snowfox,
Al-An and land sections. Its id is reserved: `subnautica:sector_zero`, after Sector Zero, the
arctic region of Planet 4546B where the game is set. With a second destination the Precursor
Gateway needs a way to choose where it leads, which is this phase's decision.

**Donors.** `se` for Arctic Spires, Glacial Basin, Twisty Bridges, Purple Vents, Lilypad Islands,
Thermal Spires, Outpost Zero, Delta Island and the Pengling family; `Below Zero.jar`, the only
dedicated donor, with Al-AN, Seatruck, Snowfox, Chelicerate, Glow Whale, Brinewing and the
ColdSuit — but with chaotic asset names that need sorting; `subanuticaafterzero` for 343 sounds and
the Precursor set; `subnautica_flow` for the Below Zero creatures among its 105 geometries.

**Note.** Land traversal and cold management are new systems, not ports. Treat them as P1-scale
work inside this phase.

---

## P14 — Subnautica 2

**Status:** not started · **Blocked by:** P13 · **Size:** XL

**Goal.** Original content in the Subnautica 2 setting. Add a dedicated dimension if the available
biomes, creatures and gameplay can support a distinct exploration loop. Its id is reserved:
`subnautica:proteus`, after Proteus, the ocean moon of the Eido-Thea system the game is set on.

The game entered Early Access on 14 May 2026 and has its own wiki now, `subnautica2.fandom.com`;
the main wiki's article is a redirect to it, and the local copy predates the release.

**The honest position.** **The inventory contains nothing.** `the_world_tree-Beta 1-forge-1.20.1.jar`
is 14 classes, one status effect called `World Tree Syndrome` and a vision texture. That is the
entire Subnautica 2 material in the Resources folder.

Everything here has to be authored: biomes, creatures, items, story. Plan it as original design work
reusing the systems P1–P12 built, not as a porting phase. Revisit when more is publicly known about
the game.

---

## PX — Cross-cutting work

**Status:** continuous · **Blocked by:** — · **Size:** —

Not a phase. Done inside every phase, and never deferred to the end.

- **Performance.** `./gradlew runClientProfile` writes a JFR recording; `prepareSpark` puts the
  spark profiler in every run and `tools/spark` exposes its analysis. Measure against Distant
  Horizons and a shader pack, not against vanilla alone, because that is the target configuration.
- **Server correctness.** Every phase that adds a renderer, screen or keybind also proves the mod
  still loads on `runServer`, whose game directory is deliberately separate from the client's.
- **Multiplayer.** `runClient2` exists for this. Vehicles, bases and oxygen are the parts that
  break with two players.
- **Shader regression.** After rendering changes, check at least one Complementary, one SEUS and
  one Sildur's variant, plus `-PwithoutIris` for vanilla rendering.
- **Attribution.** Record the donor for anything substantial as it is used. Licences are listed in
  §11 of `../../Resources/Inhalt-der-Resources.md`.
- **Text tone.** `subnautica.zip` holds 3 988 translated vanilla strings. Use it as the vocabulary
  reference so our wording stays consistent.

---

## Why not a different order

Three orderings were considered and rejected.

**Creatures first.** The most visible, and the inventory supports it best — 195 geometries ready to
go. Rejected: creatures without the P1 breath loop are decoration, and creatures lit before P2 is
settled get relit later. Visible progress bought with rework.

**Worldgen first.** Also tempting, since `mcnautica` hands over a near-complete design. Rejected
for the same reason, more sharply: biomes are tuned against fog and light, so P2 must precede P7 or
P7 happens twice.

**Rendering first, before the survival loop.** Defensible, and it was close. Rejected because P2 is
the hardest phase and starting there risks a long stretch with nothing playable, while P1 is small,
has donor source, and gives P2 something concrete to be correct about. P1 then P2 keeps the
hard-to-retrofit decision early without opening with the riskiest work.
