# Subnautica for Minecraft

An unofficial, **private** reimplementation of Subnautica, Below Zero and Subnautica 2 content
for **Minecraft 1.21.1 on NeoForge**, built to stay compatible with **Distant Horizons**,
**Sodium/Iris** and shader packs.

Not affiliated with Unknown Worlds Entertainment. Not for distribution.

## Requirements

- JDK 21 (the Gradle toolchain resolves one automatically)
- Node 20+, only for the optional development tools in `tools/`

## Building

Every command in this file runs **from this folder**, the one holding `gradlew` — not from the
project root one level up, where there is no wrapper:

```powershell
cd C:\Users\alpha\Documents\Minecraft-Development\Minecraft-Subnautica-Project\Subnautica-Mod
```

```powershell
./gradlew build
```

Produces `build/libs/subnautica-1.21.1-<version>.jar`.

## Development runs

| Task | What it does |
| --- | --- |
| `runClient` | Primary client, username `Player1` |
| `runClient2` | Second client in `run/second-client`, username `Player2` — for testing vehicles and bases with two players |
| `runClientDebug` | Client at DEBUG log level |
| `runClientProfile` | DEBUG plus a 3-minute JFR recording written to `startup.jfr` |
| `runClientMcp` | Client with the pinned Minecraft MCP mod, so an agent can drive and screenshot it |
| `runClientBridge` | Client with our own test bridge in `run/bridge`, driven over loopback HTTP |
| `runClientBridge2` | Second bridged client in `run/bridge-second`, username `Player2`, HTTP port 9877 |
| `runServer` | Dedicated server, no GUI, in `run/server` |
| `runGameTestServer` | GameTest server for the `subnautica` namespace, in `run/gametest`. Runs the dedicated-server smoke check |
| `runData` | Data generation into `build/datagen`, run directory `run-data` |

### The test bridge, and the checks that use it

`runClientBridge` starts a client with the **test bridge**, a small mod of ours that exposes the
running game over `http://127.0.0.1:9876`: `/state`, `/command`, `/world`, `/wait`, `/screenshot`,
`/action`, `/input`, `/quit`. Use `-PwithoutIris` for a vanilla-rendering baseline or
`-PwithDistantHorizons` to include the LOD renderer.

These checks assert against the state the client reports:

```powershell
python scripts/dive-check.py
```

The dive check creates its own save and server settings for vanilla air in the Overworld and
custom oxygen in the Crater. It checks reserve air, pressure, and persistence across travel,
reload and respawn. Vignette samples go to `run/bridge/screenshots`.

For the multiplayer oxygen HUD check, start `runClientBridge` and then `runClientBridge2` in
separate terminals with both clients at their title screens. Run `python scripts/hud-sync-check.py`.
The script creates a disposable save and connects the guest over loopback. It compares both
rendered HUDs with the server, injects stale breath and tank data into the host client, and checks
that a real tank transfer corrects the HUD. It also checks that a diver with natural regeneration
and full saturation can heal while breathing and still drowns after both air reserves run out.
Both bridge profiles get a screenshot.

```powershell
python scripts/render-check.py --name sodium-iris
```

`render-check.py` is P2's pass: it dives the Crater, asserts that the colour and the view distance
our fog events hand the renderer are the ones `WaterProfile` predicts at every depth, crosses the
waterline a step at a time in both directions, turns each of the four client switches off and
checks that it withdraws its own half and nothing else, and measures what our rendering costs a
frame with all four switches off against all four on. One run covers one rendering stack, because
Iris reads its pack from `run/bridge/config/iris.properties` at startup: set `shaderPack=` there,
launch, and pass `--name` so the frames and the report are labelled. `--expect-pack` fails the run
if Iris reports no pack, which is how a pack that silently failed to load is caught rather than
passed. `--spark` saves a profile locally, `--frames-only` re-measures a stack whose checks have
already passed, and `--recreate` throws the saved world away.

It also switches our water off and differences the two frames, which is the only part of the pass
that looks at the picture rather than at what the renderer was handed. Without a pack that
difference has to be large, and it is asserted; under a pack it is reported and not judged,
because a pack owning its own water is the normal outcome rather than a fault. Of the four packs
tried, only Sildur's carries our water into the frame at all.

The frame numbers need an uncapped client: `run/bridge/options.txt` had `enableVsync:true` and
`maxFps:120`, which held every reading at 118 whatever the rendering did. The check says so when a
run comes back flat. `docs/test-bridge-baseline.md` holds the values seven stacks reported.

```powershell
python scripts/databank-check.py
```

```powershell
python scripts/crater-check.py
```

```powershell
python scripts/crater-survey.py
```

`crater-survey.py` visits fourteen of the Crater's biomes and caves, checks each is where the wiki
puts it and counts the creatures that spawned there.

The Crater is data, each part written by a script rather than edited by hand:
`scripts/make-crater-map.py` (the biome and depth map, read from an installed copy of Subnautica), `scripts/make-crater-caves.py` (every
cave, at the wiki's coordinates), `scripts/make-crater-biomes.py` (fauna, flora and colours per
biome), `scripts/make-crater-noise.py` (the dimension's height and surface rules) and
`scripts/import-donor-flora.py` (the plants and ground blocks). Each checks its result against the
wiki or the donor; run the one you changed, then the game tests.

`POST /input?action=use_block` activates the block under the crosshair. After the menu opens,
`POST /input?action=click&screen=...&x=...&y=...` clicks the container in scaled GUI coordinates.
The screen class and scale come from `/state`. Install the current Test Bridge checkout locally
with its `gradlew install` task for these inputs.

The mod registers actions such as `open_databank`, `learn_entry` and `fauna_census` through
`com.subnautica.client.SubnauticaBridgeHooks`. For example, `learn_entry` grants knowledge through
the same `Knowledge.scan` the scanner calls.

Actions and state sources are **called on the client thread**. Handing work to
`Minecraft.submit(...)` and waiting for it inside one is that thread waiting for itself; it froze a
client in this project once, with `/health` still answering and the tick count stuck. Do client work
directly, and hop threads only for server state.

### Comparing a creature's donor models

```powershell
python scripts/model-check.py                  # the species never looked at
python scripts/model-check.py --species biter  # one species
python scripts/model-check.py --species all    # all 24
```

Needs a bridged client (`./gradlew runClientBridge`). It builds a white stage high above a flat
world, stands every model a species declares in a row facing the same way, and photographs the
row and each model on its own into `run/bridge/screenshots/models-*.png`. The floor is striped one
block per metre, so a frame says how long a model is and not only which is longer, and a post as
tall as the species is long stands at the left. The models hold still and cannot drown.

It reads each species' variant enum for the list, so a model added there is photographed without
touching the script, and it counts what is standing through the bridge rather than trusting the
summons. `docs/porting-creatures.md` says looking at a model beside one known to be right is not
optional; this is how that is done.

### Whether every biome fills up

```powershell
python scripts/band-check.py --only grand_reef
```

Needs a bridged client, and takes about two minutes a biome. Visits one place in each of the
nineteen surface biomes - read out of the Crater's own grids, so the stops follow the map - waits
for spawning to settle and censuses what is there. Counts everything within 96 blocks, so it
answers "is there life here", not "did this biome's list produce it".

### What a full reef costs

```powershell
python scripts/reef-budget.py --stop kelp_forest
```

Needs a bridged client. Sits a diver at the shallows, the kelp forest and the grand reef, lets
spawning fill the water, then measures each place twice - once as it settles and once with every
creature killed and spawning off - so the number is what the creatures cost rather than what the
place costs. Reads the spawn caps out of `ModEntities` rather than keeping a copy. `--no-spark`
skips the profiler; `--stop` measures one place.

### Seeing what a creature does

```powershell
python scripts/event-sound-check.py --only crabsnake
```

Needs a bridged client. The event sounds fire from behaviour rather than from a timer, so this
stands a diver in front of one species at a time and photographs the subtitles, keeping only the
frames that caught one. The crabsquid is not in it: it answers a lit flashlight, and a lamp
placed by command does not stay lit, so its pulse is checked by hand.

### Seeing a creature's call

```powershell
python scripts/voice-check.py --species stalker
```

Needs a bridged client. A sound cannot be listened to through the bridge, so this photographs the
subtitle instead: it stands eight of a species at ten blocks and then at sixty, and takes a frame
of each. The near recording's subtitle names the species, the far one says it is far off, so the
pair of frames shows whether the distance switch is switching. `CreatureVoicesTest` covers the
rule itself without a client.

### The client runs use a concurrent collector

Every client run passes `-XX:+UseZGC -XX:+ZGenerational`. Distant Horizons asks for this on every
start, and measuring it agreed: over a minute of the same underwater scene, G1 stopped the world
47 times for 22.9 ms each while generational ZGC stopped it 15 times for 0.01 ms. Mean frame rate
is the same either way. ModDevGradle passes VM arguments in an argfile, so they are not visible in
the process command line - ask the JVM with `jcmd <pid> VM.flags` rather than reading `ps` output.

### Shaders are always available

**Sodium and Iris load in every client run, with no flag.** Shader compatibility is a requirement
of this mod rather than an occasional test, so `runClient` is a shader-capable client out of the
box: launch it, then pick a pack under *Options → Video Settings → Shader Packs*.

A pinned set of shader packs comes with the checkout:

```powershell
./gradlew installShaderPacks
```

That installs 22 packs into `run/shaderpacks/` and `run/second-client/shaderpacks/`, then prints
the ones it cannot fetch. Every Modrinth download is verified against the published SHA-512, and
the task is idempotent. Pins live in `tools/shaderpacks/targets.json`; the task is explicit rather
than a dependency of `runClient`, because it pulls about 110 MB.

With the two packs Euphoria Patches generates and the one Reforged generates, the Shader Packs
screen ends up with 25 entries. Sildur's Vibrant is there in all six variants so a frame-time regression can be bisected
down the performance ladder rather than only at Extreme.

| Pack | Pinned | Source |
| --- | --- | --- |
| Photon | v1.4 | Modrinth |
| Complementary Unbound | r5.10.1 | Modrinth |
| Complementary Reimagined | r5.10.1 | Modrinth |
| Euphoria Patches | 1.11.6-r5.10.1 | Modrinth, **a NeoForge mod, not a pack** |
| Solas | 3.9 | Modrinth |
| BSL | 10.1.9 | Modrinth |
| Bliss | 2.1.2 | Modrinth |
| Prismarine | 5.0 | Modrinth |
| Sildur's Vibrant | 2.02, all six variants: Lite, Medium, High, High-MB, Extreme, Extreme-VL | Modrinth |
| LuminaPT | 3.0.0 | Modrinth |
| Serie | 6.30.2026b | Modrinth |
| Noble | 1.9.9 | Modrinth |
| Kappa Shader | 5.3 | Modrinth, free stand-in for KappaPT |
| Nostalgia Shader | 5.1 | Modrinth, free stand-in for NostalgiaVX |
| SEUS PTGI HRR Test 2.1 | 17.12.2020 | Sonic Ether, free |
| SEUS PTGI HRR 2.1 Reforged | v9.1 | GitHub, **a NeoForge mod**, MIT |
| Eclipse | `Unstable@e89e6c6eda` | GitHub, no releases |
| IterationRP | `0.7.7@c070e15d27` | GitHub, no releases |

Euphoria Patches is a mod rather than a shaderpack: it installs with Sodium and Iris into
`run/mods`, and at startup it writes two extra packs next to the originals,
`ComplementaryUnbound_r5.10.1 + EuphoriaPatches_1.11.6` and the Reimagined equivalent.

Eclipse and IterationRP publish no releases, so they are pinned to a commit and installed as
directories, re-rooted so `shaders/` sits at the top rather than inside the archive's
`<repo>-<commit>/` wrapper.

#### Not installable, and why

| Pack | Reason |
| --- | --- |
| KappaPT | Patreon Tier 3 (10 €). The author's free Kappa Shader is installed in its place. |
| NostalgiaVX | Patreon-exclusive. The author names Nostalgia Shader as the free alternative, and that is installed instead. |
| SEUS PTGI GFME | Installed except for one step you run yourself — see below. **Correction: it is not paid.** |

`installShaderPacks` prints these three every time it runs, so the gap stays visible.

#### The SEUS PTGI family

**Correction.** An earlier version of this file called SEUS PTGI HRR Test 2.1 paid content, and
that was wrong. Sonic Ether's own site states “SEUS PTGI is now available for free!” and lists
**SEUS PTGI HRR Test 2.1 (17.12.2020)** among the downloads. The GFME installer's message
“Please download zipped PTGI HRR 2.1 file form patreon“ names where the free file is hosted, not a
paywall. `installShaderPacks` now fetches it, hash-verified, like every other pack.

The pack ships under a licence that permits **personal use and modification and forbids
redistribution**, so it only ever lands in `run/`, which is not tracked, and never in an artifact.

Three things come out of that one original:

| | How it gets installed |
| --- | --- |
| **SEUS PTGI HRR Test 2.1** | Downloaded by `installShaderPacks`. A complete pack on its own. |
| **SEUS PTGI HRR 2.1 Reforged v9.1** | Fully automatic. It is a **NeoForge mod**, MIT licensed, `modId seus_ptgi_hrr_2_1_reforged`, minecraft `[1.16.4,26.3]`, and it installs into `run/mods` with Sodium and Iris. At startup it writes `SEUS PTGI HRR 2.1 Reforged v9.1.zip` next to the original, exactly as Euphoria Patches does for Complementary. |
| **SEUS PTGI GFME v1.22** | One manual step, once. After that `installShaderPacks` takes it over. Adds 18 `dh_*` shaders for Distant Horizons that the original has none of. |

Reforged needs no action at all — it is a mod, so `runClient` produces its pack by itself.

##### The one GFME step

GFME ships only a standalone installer jar, in all 19 of its releases. `prepareSeusGfmeInstaller`
downloads it, verifies its SHA-256 and copies the original next to it under the exact name the
installer demands:

```powershell
./gradlew prepareSeusGfmeInstaller
```

Then run the installer and copy its output in:

```powershell
cd build/shaderpacks/seus-gfme; java -jar "SEUS_PTGI_HRR_Test_2.1_GFME_v1.22.jar"
```

```powershell
Copy-Item "build/shaderpacks/seus-gfme/SEUS PTGI HRR Test 2.1 GFME 1.22 RC1.zip" run/shaderpacks/
```

**This build never executes a downloaded jar, so that step stays with you.** What it does instead:
the staged original's MD5 is `a2f6feaf818e09dafd9a2afedcae5ba0`, which is the value the installer
checks, so it cannot fail on a wrong input. Static analysis of `none/geforcelegend/Main.class`, the
jar's only class, shows it reads `SEUS PTGI HRR Test 2.1.zip` from its own folder, checks that MD5
and writes `SEUS PTGI HRR Test 2.1 GFME 1.22 RC1.zip`; the constant pool holds no socket, HTTP or
process-execution references, only `URL` and `CodeSource`, the usual way a jar locates itself. The
installer is a plain console program with no window — run it from a terminal, or you will see
nothing. It prints `Export success.`

**You only do this once.** The output stays in `build/shaderpacks/seus-gfme`, and from then on
`installShaderPacks` installs it from there like any other pack, verifying its SHA-512. Wiping
`run/` does not cost another manual round; wiping `build/` does.

Packs you place in `run/shaderpacks` by hand are never touched by `installShaderPacks`, which only
removes what it installed itself, recorded in `.installed-by-gradle`.

#### Distant Horizons support comes from the packs

Worth knowing before we write any LOD code: **17 of the installed packs already ship Distant
Horizons shaders** — `dh_terrain`, `dh_water` and `dh_shadow` variants. Counting the `dh_*` files:
Noble 22, LuminaPT 21, GFME 18, Photon and Reforged 16, Solas 15, BSL, Bliss, both Complementary
packs and Prismarine 14, every Sildur's variant 12, Serie 8. The plain SEUS PTGI HRR Test 2.1 has
none, which is one of the things GFME adds.

So the shader half of DH compatibility is handled upstream. Ours is the mod half: the water, fog
and camera code must not fight the LOD renderer.

#### Expected log noise

Complementary with Euphoria Patches logs four caught `RuntimeException`s on 1.21.1 —
`BIOME_PALE_GARDEN`, `BIOME_SULFUR_CAVES`, `BIOME_ICE_CAVES` and `endFlashIntensity` — because
those custom uniforms reference identifiers that only exist on later Minecraft versions. Iris
disables just those uniforms and builds the pipeline anyway. Verified: no `[ERROR]` lines, no
crash report, title screen reached.

With no pack selected Iris logs `Shaders are disabled because no valid shaderpack is selected`,
which is the expected state before you pick one.

To bisect a rendering bug against vanilla rendering, take both mods out:

```powershell
./gradlew runClient -PwithoutIris
```

#### How they are installed

`installClientDevelopmentMods` copies the resolved jars into `run/mods` and
`run/second-client/mods`, prefixed `zz-dev-`, and every `runClient*` task depends on it. Changing a
pin or a flag replaces or removes them; mods you drop in by hand are left alone.

They go in the mods folder rather than on the run classpath because FML's dev-time classpath
locator does not reliably treat a third-party jar as a mod candidate. Sodium is picked up from the
classpath — its manifest declares `FMLModType` and a module name — but **Iris is silently skipped,
with nothing logged even at DEBUG**. The mods folder is always scanned, so it works for both.

This is also why `runServer` and `runGameTestServer` have their own game directories: they must
never see the client mods folder.

#### Pinning Sodium and Iris together

These two pins are coupled and cannot be bumped independently:

- Sodium 0.8.15 declares Iris **below 1.8.13** as an `incompatible` dependency.
- Iris declares **Embeddium** `incompatible` and asks for Sodium 0.8, so Sodium is the right
  companion on this platform, not Embeddium.
- `1.8.14-beta.1` is the newest NeoForge 1.21.1 Iris build; Modrinth marks it a release despite
  the name, and it is the only one at or above 1.8.13.

Read both mods' `META-INF/neoforge.mods.toml` before changing either pin.

### GeckoLib is required, and installed everywhere

**GeckoLib is a hard dependency on both sides**, declared `required` in `neoforge.mods.toml`.
Creature animation in P8 and vehicle animation in P9 are built on it, and most donor mods ship
GeckoLib models and animations, so the alternative would be an animation runtime of our own.

`installRequiredMods` copies it into the mods folder of **every** run directory — both clients,
`run/server`, `run/gametest` and `run-data` — prefixed `zz-req-`, and every `run*` task depends on
it. It is not put on the run classpath for the same reason Iris is not: FML's dev-time classpath
locator only treats a jar as a mod candidate when its manifest says so, and GeckoLib's manifest
does not. The mods folder is always scanned.

So a dedicated server, the GameTest server and datagen all boot with the animation library in
place, which is what makes `runGameTestServer` a meaningful server smoke check.

### Other optional mods

These stay behind a flag:

```powershell
./gradlew runClient -PwithDistantHorizons
```

```powershell
./gradlew runClient -PwithJei
```

Distant Horizons is opt-in because it builds a persistent LOD database for whatever world it runs
against, which is slow and outlives the run. It is installed into the client mods folder like
Sodium and Iris. JEI loads on both sides and comes in through `localRuntime`.

Two of these are also compiled against, API only, so our compatibility code can make typed calls
instead of reflection: Distant Horizons through its API jar, and Iris through its stable v0 API.
Neither ever ships in our jar, and both are reached only from a class entered behind
`OptionalMods.isLoaded` — `com.subnautica.compat.IrisCompat` is the Iris one, and the `-PwithoutIris`
run exists partly to prove that check holds.

Flags combine. Version pins live in `gradle.properties`; Sodium, Iris and GeckoLib are pinned by
Modrinth version id because their version numbers contain characters Maven coordinates reject.

## Analysis and formatting

```powershell
./gradlew spotlessApply
```

```powershell
./gradlew spotlessCheck sonarlintMain sonarlintTest
```

Formatting is never checked by `build`: run `spotlessApply` yourself.

**SonarLint is part of `build`**, through `check`, but it never fails it: `build.gradle` sets
`ignoreFailures = true` for those tasks, so a finding only prints — including one printed as
`ERROR:`. Measured, not assumed: an `ERROR:` finding for `java:S1845` went past a green
`./gradlew build` with exit code 0. The consequence is that findings are easy to walk past, so
search the output rather than trusting the exit code:

```powershell
./gradlew build | Select-String "ERROR:|WARN:"
```

To see the findings on their own:

```powershell
./gradlew sonarlintMain sonarlintTest
```

Deprecated APIs are named with their line when you ask for them, which is how a vanilla method
NeoForge has replaced gets noticed at once rather than at the next update:

```powershell
./gradlew compileJava --rerun-tasks -Pdeprecation
```

## Development tools

`tools/` holds optional Node bridges, adapted from the sibling Flan's Mod Ultimate 2.0 project.
Install their dependencies with `scripts/setup-spark.ps1` and `scripts/setup-minecraft-mcp.ps1`.
`.mcp.json` registers both for agent use.

- **spark** — resolves the pinned spark profiler (SHA-512 verified) into every dev run and exposes
  its profile analysis. The way to measure Distant Horizons and shader performance.
- **minecraft-mcp** — downloads the pinned `minecraft-mod-mcp` development mod (SHA-256 verified)
  and attaches it to `runClientMcp` only, so an agent can take screenshots and send input to a
  live client. The Flan's-specific "mapped UI" tools are deliberately absent; only the generic
  upstream tools are registered.

### Generated assets

Two files in `src/main/resources` cannot be read in a diff, so each has a script as its source
instead of being a binary nobody can correct:

```powershell
python scripts/make-gametest-structure.py
```

```powershell
python scripts/make-item-textures.py
```

The first writes the GameTest template the server smoke check runs in — Minecraft loads structures
only as gzipped NBT. The second writes the item textures from pixel maps you can edit in the
script. Both outputs are committed; re-run a script only when its source changes.

#### What the minecraft bridge can and cannot do, as pinned

Driving the client from an agent works for menus and observation, and not for anything that
changes the world. Measured on `mcpmod` 0.4.40 with 1.21.1, not guessed:

- **Works:** `enter_control_mode`, GUI navigation (`get_screen_buttons`, `click_button_index`),
  `get_player_info`, `get_world_info`, and screenshots. Enough to create a world, load one, and
  watch it. Input reaches the game without its window being focused.
- **Does not work:** `execute_command` fails with `no command method found` on `LocalPlayer`, in
  0.4.40 as in 0.4.21 — its reflection predates 1.21.1, where a client sends a command through its
  connection rather than a method on the player. Typing does not work either: `paste_text` and
  `ctrl+v` leave the chat line empty, and movement keys change nothing, so `hotkey` appears to
  reach key *mappings* (pressing `t` does open chat) but not character input or held keys.
- **So an agent can drive menus and read state, but cannot set up a dive**: no commands, no typing,
  no movement. Someone has to be at the keyboard for that.

`mcp.remote_control` is set for this run, because the run exists to be driven; from 0.4.40 the mod
otherwise refuses control until a human clicks *MCP Take Over* in game. No other run sets it.

Single-player pauses itself when its window loses focus, which freezes the world an agent is
driving. `run/options.txt` in the development profile has `pauseOnLostFocus:false` for that reason.

The pin went from 0.4.21 to 0.4.40 to get here: 0.4.21 crashed natively in `glfw.dll` on the render
thread on about half its startups, leaving a `hs_err_pid*.log` in `run/`. 0.4.40 has not crashed.

Flan's `tools/mineflayer` was **not** carried over: its bot bridge speaks Flan's own packet
protocol and cannot work until this mod has a network protocol of its own.

## What gets built next

`docs/roadmap.md` holds the implementation order: phases P0–P14 from the survival core to
Subnautica 2, each with dependencies, the donor material to draw on, and a done-when list. It also
records the standing decisions (GeckoLib, dimension, world height), current phase status and
the open checks.

P2 added the rendering foundation: water colour, view distance and remaining light from one model,
plus a camera that is never quite still underwater. It goes through NeoForge's viewport events with
no mixin anywhere, so Sodium, Iris with a pack, Distant Horizons and plain vanilla rendering all
keep working. Light attenuation is part of the fog model on purpose — Iris owns lighting once a
pack is loaded, and the lightmap is not ours to take. Our look stays inside our dimensions unless
you turn on `apply_outside_mod_dimensions`.

P1 added the survival loop: personal breath, a worn tank that takes over when the lungs run out,
air that costs more with depth, drowning with its own death message, ambient pressure, and the
oxygen HUD with the low-air vignette. All of it is behind the per-dimension feature switches, so an
unmodified world still breathes like Minecraft.

`docs/configuration.md` says which setting belongs to the server and which to the player, what
everything defaults to, and how to configure the three setups this mod supports: the full
campaign, creatures without the campaign, and creatures in an otherwise vanilla Overworld. The
short version: a mod dimension does everything it can, and every other dimension does nothing
until it is opted in, one category at a time.

## Layout

```
build.gradle, gradle.properties   platform and version pins
config/spotless/                  Eclipse formatter used by Spotless
docs/roadmap.md                   implementation order, phases P0-P14
docs/configuration.md             who owns which setting, and what it defaults to
docs/resource-inventory.md        what is in ../Resources and what it can provide
scripts/                          tooling: spark, minecraft-mcp, generated assets
src/main/java/com/subnautica/
    registry/                     deferred registers: items, components, attachments, tabs
    config/                       the server and client specs, and the feature switches
    world/                        depth and pressure, read by every phase that needs them
    survival/                     oxygen, tanks, drowning and pressure
    render/                       the water fog and light model, shared by both sides
    item/                         item classes
    client/                       client-only entry point and rendering
    client/hud/                   the oxygen readout and the low-air vignette
    client/render/                underwater fog, light and camera, through viewport events
    compat/                       presence checks for optional mods
    gametest/                     the dedicated-server smoke checks
    mixin/                        mixins, listed in subnautica.mixins.json
src/main/resources/META-INF/      neoforge.mods.toml, accesstransformer.cfg
src/main/resources/data/          datapack content, including the GameTest template
tools/                            Node bridges for the development tools
```

## Compatibility rules

These three are the project's reason for existing on this platform, so they are not optional:

1. **Never reference an optional mod's classes from a common code path.** Check
   `OptionalMods.isLoaded` first, then enter a dedicated class. A missing mod must not be able to
   raise `NoClassDefFoundError`.
2. **Any mixin touching water, fog, the camera or the HUD must be tested against Sodium, Iris and
   Distant Horizons before it lands.** Those mods replace large parts of the same rendering paths.
   Prefer a NeoForge event or a published API over a mixin wherever one exists.
3. **Keep the jar loadable on a dedicated server.** Client-only code stays behind `Dist.CLIENT`.
