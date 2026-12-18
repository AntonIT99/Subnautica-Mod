# Configuration

Who owns which setting, what it defaults to, and how to get the three setups the project has to
support. Settled in P0; later phases add keys here rather than config systems of their own.

## Two files, one rule each

| File | Type | Owns | Synced |
| --- | --- | --- | --- |
| `config/subnautica-server.toml` | `SERVER` | What the world does: dimensions, generation, spawns, story, survival rules | Yes, to joining clients |
| `config/subnautica-client.toml` | `CLIENT` | What the game draws: water, fog, lighting, camera, HUD | No |

A world overrides the server file from its own `serverconfig/` folder, so one instance can hold
several differently configured saves. Single-player uses the same file as a dedicated server: there
is no second code path, and no client can disagree with the server about a gameplay rule.

Presentation is never a server setting. A player may turn our water, fog, lighting, camera moves
and HUD off at any time; that is also how a rendering bug gets bisected against vanilla.

## The default: your world stays your world

Two defaults, from `AGENTS.md` invariant 6:

- **A mod dimension does everything it can.** Entering one is already the player's decision, so
  inside it natural spawns, generation, story, custom oxygen, ambient pressure and progression
  gates are all on. Each of them has its own off switch.
- **Every other dimension does nothing.** The Overworld, the Nether, the End and any other mod's
  dimensions keep their vanilla terrain, height, biomes and survival rules until a category is
  opted in, one at a time.

`com.subnautica.config.FeatureSettings` is the only place that resolves those two halves into a yes
or no. Nothing else reads the config to decide whether a rule applies.

Equipment is outside all of it: a tank extends breath because it is worn, under every setting.
Where a choice exists between an ambient rule and an item-driven mechanic, the item wins.

## Features

These are the categories in `com.subnautica.config.Feature`. Each is a key in
`[other_dimensions]`, and each can be switched off per mod dimension.

| Key | What it covers | Arrives in |
| --- | --- | --- |
| `natural_spawns` | Natural spawning of this mod's creatures | P8 |
| `plants` | Generation of this mod's plants | P7 |
| `structures` | Lifepod, wrecks, Aurora and the rest | P11 |
| `resource_deposits` | Outcrops and ore deposits | P3 |
| `terrain_features` | Terrain of this mod's own, such as the lava zone's vents | P7 |
| `story` | Radio messages, triggers, cinematics, the ending | P12 |
| `custom_oxygen` | Custom oxygen and drowning instead of vanilla air | P1, live |
| `ambient_pressure` | Pressure penalties while submerged | P1, live |
| `automatic_tank_handoff` | Automatic handoff from a spent tank to a charged spare | P5, live |
| `progression_gates` | Gates on blueprints and fragments | P4, P6 |

Per-species spawn weights and group sizes are a separate, finer layer that belongs to P8. They sit
under `natural_spawns`: with it off for a dimension, no species setting can spawn anything there.

## Server settings

```toml
[dimensions]
    # Mod dimensions switched off entirely: no generation, no spawns, no story, no travel to them.
    disabled = []
    # Single rules switched off in one dimension, written "<dimension id>/<feature>".
    disabled_features = []

[other_dimensions]
    # Opt-ins for every dimension that is not ours, the Overworld first among them. All off.
    natural_spawns = false
    plants = false
    structures = false
    resource_deposits = false
    terrain_features = false
    story = false
    custom_oxygen = false
    ambient_pressure = false
    automatic_tank_handoff = false
    progression_gates = false
```

### Natural creature variants

```toml
[creatures]
    natural_peeper_model = ["EMBER", "FLOW", "MINENAUTICA"]
    natural_bleeder_model = ["EMBER"]
    natural_crashfish_model = ["EMBER"]
    natural_stalker_model = ["EMBER"]
    natural_ampeel_model = ["EMBER"]
    natural_sandshark_model = ["EMBER"]
    natural_bladderfish_model = ["EMBER"]
    natural_hoverfish_model = ["EMBER"]
    natural_rockgrub_model = ["EMBER"]
    natural_cuddlefish_model = ["EMBER"]
    natural_boomerang_model = ["EMBER"]
    natural_holefish_model = ["EMBER"]
    natural_reginald_model = ["EMBER"]
    natural_eyeye_model = ["EMBER"]
    natural_biter_model = ["EMBER"]
    natural_blighter_model = ["EMBER"]
    natural_cave_crawler_model = ["EMBER"]
    natural_blood_crawler_model = ["EMBER"]
    natural_lava_larva_model = ["EMBER"]
    natural_lava_lizard_model = ["EMBER"]
    natural_boneshark_model = ["EMBER"]
    natural_crabsquid_model = ["EMBER"]
    natural_river_prowler_model = ["EMBER"]
    natural_warper_model = ["EMBER"]
    natural_gasopod_model = ["EMBER"]
    natural_size_variation = 0.15
```

Each naturally spawned creature independently picks a variant with equal probability from its
species' list, so one group can contain several versions. Every current species defaults to
`["EMBER"]` except the crabsnake, which defaults to `["FLOW"]` because Ember drew it only as a
separate head and tail. An existing single value such as `natural_peeper_model = "FLOW"` still
works. Names are case-insensitive, and duplicate entries count once. Use at least one valid entry
per species. NeoForge restores the default for an empty list or a list containing an unknown
name.

Ember's eyeye holds still - `se` drew it no animation - so `natural_eyeye_model = ["FLOW"]` is the
line to change for one that swims.

`mcnautica`'s river prowler holds a still pose, since that donor shipped it no animation, so
`natural_river_prowler_model = ["MCNAUTICA"]` gives a seven-metre eel that does not move. The same
is true of two bladderfish donors. Ember drew all three of the newest species, animation included.

Until the small fish went in, five of these settings were saved and never read: the sand shark,
bladderfish, hoverfish, rockgrub and cuddlefish always spawned their default model whatever the
file said. They are read now, so a server that set one of them will see it take effect.

`natural_size_variation` is how much individuals of one species differ in size, as a fraction
either way. At the default 0.15 a creature is drawn anywhere from 15 percent under to 15 percent
over its species' size, with most near the middle and the extremes rare, and its hitbox follows
what is drawn. Set it to 0 for a fixed size, which is what every creature did before the setting
existed. A size is rolled once, when the creature spawns, and saved with it: changing the setting
affects the next thing to hatch, not what is already swimming.

Species sizes themselves are not configurable. They come from the Subnautica wiki's size table -
one block to the metre - and `docs/porting-creatures.md` has the list and the arithmetic.

The dimension's `natural_spawns` switch still controls whether the lists apply. Each spawn egg
always uses the variant named on the item, such as **Peeper Spawn Egg (Minenautica)**.

#### Peeper variants

| Value | Body | Texture from |
| --- | --- | --- |
| `FLOW` | `subnautica_flow`, four bones, own glow map | the same |
| `FLOW_ARCTIC` | `subnautica_flow`'s arctic peeper | the same |
| `LOSTRIVER` | `lostriver`, one bone | the same |
| `ZOLI` | `zoli2D`, one bone | the same |
| `EMBER` | Subnautica Ember, 14 bones, recovered from its Java model | the same |
| `EMBER_ARCTIC` | Ember's arctic peeper, 15 bones, drawn at 1.2 | the same |
| `AFTERZERO` | `subanuticaafterzero`, 3 bones | the same |
| `BELOWZERO` | Below Zero, 32 cubes | the same |
| `BELOWZERO_ARCTIC` | the same body, which is what its donor uses | Below Zero, arctic |
| `MINENAUTICA` | Minenautica, 31 bones, drawn at half size | the same |

#### Bleeder variants

| Value | Body | Where it came from |
| --- | --- | --- |
| `FLOW` | `subnautica_flow`, ten bones, three tentacles, own glow map | a model file, imported |
| `EMBER` | `se`, ten bones, and a `sucking` animation nothing uses yet | recovered from Java |
| `MCNAUTICA` | `mcnautica`, three bones, the coarsest | recovered from Java |
| `BELOWZERO` | Below Zero, six bones, holds still | recovered from Java |

Below Zero's animates procedurally in its donor rather than from keyframes, so it does not move.

#### Other species

Every donor drew the blighter on its own biter's body, so each blighter value but `PACK_4546B` is
the biter of the same name in that donor's blighter skin.

| Species | Values |
| --- | --- |
| Crashfish | `FLOW`, `ZOLI`, `CRASHFISHMOD`, `MCNAUTICA`, `EMBER` |
| Stalker | `EMBER`, `FLOW`, `LOSTRIVER`, `ZOLI`, `MINENAUTICA` |
| Ampeel | `EMBER`, `FLOW`, `ZOLI`, `MCNAUTICA` |
| Mesmer | `EMBER`, `FLOW`, `ZOLI`, `MCNAUTICA` |
| Crabsnake | `FLOW`, `ZOLI`, `MCNAUTICA` |
| Sandshark | `EMBER`, `FLOW`, `MCNAUTICA` |
| Bladderfish | `EMBER`, `FLOW`, `AFTERZERO`, `MINENAUTICA` |
| Hoverfish | `EMBER`, `FLOW`, `ZOLI`, `MCNAUTICA` |
| Rockgrub | `EMBER`, `FLOW`, `MCNAUTICA` |
| Cuddlefish | `EMBER`, `FLOW`, `ZOLI`, `MCNAUTICA` |
| Boomerang | `EMBER`, `FLOW`, `LOSTRIVER`, `AFTERZERO`, `MINENAUTICA`, `BELOWZERO`, `ZOLI` |
| Holefish | `EMBER`, `FLOW`, `MCNAUTICA`, `MINENAUTICA`, `BELOWZERO`, `ZOLI` |
| Reginald | `EMBER`, `FLOW`, `MCNAUTICA`, `MINENAUTICA`, `ZOLI` |
| Eyeye | `EMBER`, `FLOW`, `MCNAUTICA`, `MINENAUTICA`, `BELOWZERO`, `ZOLI` |
| Biter | `EMBER`, `FLOW`, `MCNAUTICA`, `BELOWZERO`, `ZOLI`, `PACK_4546B` |
| Blighter | `EMBER`, `FLOW`, `MCNAUTICA`, `BELOWZERO`, `ZOLI`, `PACK_4546B` |
| Cave Crawler | `EMBER`, `FLOW`, `ZOLI`, `MCNAUTICA`, `BELOWZERO`, `PACK_4546B` |
| Blood Crawler | `EMBER`, `FLOW`, `MCNAUTICA`, `BELOWZERO`, `PACK_4546B` |
| Lava Larva | `EMBER`, `FLOW`, `MCNAUTICA`, `PACK_4546B` |
| Lava Lizard | `EMBER`, `FLOW`, `ZOLI`, `MCNAUTICA`, `PACK_4546B` |
| Boneshark | `EMBER`, `FLOW`, `ZOLI`, `MCNAUTICA`, `PACK_4546B` |
| Crabsquid | `EMBER`, `FLOW`, `ZOLI`, `MCNAUTICA`, `PACK_4546B` |

### The survival numbers

```toml
[survival]
    breath_ticks = 900              # 45 seconds at the surface
    respiration_bonus_ticks = 300   # per level of Respiration
    breath_refill_per_tick = 25.0
    safe_depth = 20                 # blocks that cost no extra air
    depth_penalty_interval = 4      # blocks per extra unit of air per second
    tank_refill_per_tick = 2        # deliberately slow
    tank_transfer_chunk = 20        # air moved into the lungs at once
    drowning_damage_per_second = 2.0
    pressure_safe_depth = 200
    pressure_damage_per_second = 1.0
```

Air is counted in **ticks of surface breathing**, 20 to the second, and a tank holds the same unit,
so one number means the same thing in the lungs, in the tank and on the HUD.

Depth costs air in bands rather than smoothly: at `safe_depth` a dive costs one unit per tick, and
every `depth_penalty_interval` blocks below it adds one more unit per second. At 100 blocks with
the defaults that is double the surface rate. Diving gear raises the safe depth from P5 on.

The defaults come from the BetterDiving donor, which the roadmap asks us to start from rather than
invent. They are a starting point: breath duration, refill rate, depth bands and damage are still
to be tuned after test dives in shallow and deep water.

`custom_oxygen` and `ambient_pressure` are independent, and that is deliberate:

| `custom_oxygen` | `ambient_pressure` | What a player gets |
| --- | --- | --- |
| off | off | Vanilla air and vanilla drowning. A worn tank still extends vanilla air. |
| on | off | Our breath, tank reserve, depth cost, HUD and vignette. Depth never hurts directly. |
| off | on | Vanilla breathing, but the deep crushes you. |
| on | on | The full loop. |

A tank works under every combination, because it works by being worn rather than by a rule being
on. That is the P0 preference for item-driven mechanics, and it is why the table above has no row
where diving gear stops mattering.

`[other_dimensions]` is what the roadmap calls the Overworld opt-ins. It is named for every
dimension that is not ours, because the Nether and another mod's dimensions deserve the same
promise as the Overworld, and one set of switches is easier to reason about than two. Its
`natural_spawns` applies to every species at once and its `spawns` list to one species at a time;
the difference between them is worth a section of its own, below.

Each dimension is named for its place: `subnautica:crater` is P7's, and `subnautica:sector_zero`
(P13) and `subnautica:proteus` (P14) are reserved for the two still to come. A disabled entry for
one of those is accepted and does nothing until it exists.

## The three setups

**1. The full campaign.** The defaults. Enter `subnautica:crater`, and the dimension runs the whole
loop; the Overworld you left is untouched.

**2. Creatures only, in a mod dimension.** An ocean to dive in with no story and no progression
gates, and vanilla air:

```toml
[dimensions]
    disabled_features = [
        "subnautica:crater/story",
        "subnautica:crater/progression_gates",
        "subnautica:crater/custom_oxygen",
        "subnautica:crater/ambient_pressure",
    ]
```

**3. Named creatures, in the Overworld.** Some of our fauna in the world you already have, with
vanilla generation, vanilla air and no story. Mod dimensions can stay available or be switched off
entirely — this does not depend on them:

```toml
[dimensions]
    disabled = ["subnautica:crater", "subnautica:sector_zero"]

[other_dimensions]
    spawns = [
        "minecraft:overworld/peeper",
        "minecraft:overworld/bladderfish",
        "minecraft:overworld/boomerang",
    ]
```

Each line is one species in one dimension, written `"<dimension id>/<species>"` — the same grammar
`disabled_features` uses for a dimension and a feature. The species is a creature's registry name
without the namespace, so `peeper`, `blood_crawler`, `lava_lizard`. Any dimension can be named,
including the Nether and another mod's, and a line naming a species or a dimension that does not
exist is kept and does nothing, so a config can be written before the thing it names arrives.

Invite deliberately. A peeper is a fish; a **warper** stops swimming past six blocks and simply
arrives within three blocks of you, and a claw that lands sends you ten to sixteen blocks away
through a gate — it refuses anything more than twice its own height, so a leviathan is safe, which
is no comfort to a player. A **mesmer** takes over the screen, and a **crabsquid** disables what you
are carrying. At the other end, a **gasopod** attacks nothing and can only hurt someone who swims at
its head. Inviting one of these invites what it does, not a new shape in the water, and in the
Overworld it arrives among players who have no reason to expect it.

One thing a guest brings with it: a creature that reads the time of day lives under its host's
clock. The gasopod slows down and draws in its guard radius at night, which it will do in the
Overworld and never in a dimension whose time is fixed. If a species behaves differently at home
than as a guest, the clock is the first place to look.

Leave `plants`, `structures`, `resource_deposits` and `terrain_features` off and the Overworld
keeps its own generation; turn one on and only that category is added.

### Why there are two switches, and what each one does

`natural_spawns` and `spawns` both say "creatures may spawn here", and they are not the same tool.

`natural_spawns` is a gate: it decides whether a creature proposed by the world may appear. In our
dimensions the proposing is done by our biomes, whose spawn lists say which species belongs where,
so the gate is all that is needed and the switch is the whole answer. Outside our dimensions
nothing proposes our creatures at all — the Overworld's biomes are Minecraft's and contain no entry
of ours — so the gate on its own opens onto an empty corridor.

`spawns` is the invitation that does the proposing. A species named for a dimension is offered
positions near the players in it, a few every two seconds, and whether it may stand in one is
decided by that creature's ordinary spawn rule: in water, on the floor if it walks, and not where
its own kind is already crowded. So the population of an invited species settles at the same crowd
limit it has at home, and an invitation is per species because that is the question an operator
actually has — "I want peepers in my ocean" should not also bring the warpers.

We deliberately do not add our species to the vanilla ocean's spawn lists, which would have been
the shorter road. Minecraft picks one entry from a biome's weighted list per attempt and then asks
whether it may spawn; an entry that is refused spends that attempt. Entries of ours sitting in the
vanilla ocean would therefore thin out Minecraft's own fish a little for everyone who installs the
mod and invites nothing, and the promise in this document is that an unmodified world stays
unmodified.

## Client settings

```toml
[presentation]
    water = true
    fog = true
    lighting = true
    camera = true
    hud = true
    oxygen_vignette = true
    hypnosis_overlay = true
    apply_outside_mod_dimensions = false
```

Each switch covers one thing a player might object to on its own:

| Key | On | Off |
| --- | --- | --- |
| `water` | Our water colour | Minecraft's water colour |
| `lighting` | That colour darkens with depth | The surface colour at every depth |
| `fog` | Our view distance, closing in with depth | Vanilla's water fog |
| `camera` | The slow roll while submerged | A still camera |
| `hud` | The oxygen and tank bars | No bars |
| `oxygen_vignette` | The screen closes in on the last air | No darkening |
| `hypnosis_overlay` | The screen clouds and breathes while a mesmer holds you | No overlay |
| `voice_lines` | The PDA speaks: a sound and a caption when something happens. Muting silences both | `true` |

`lighting` is separate from `water` for a reason: the deep is meant to be dark, and someone who
finds it too dark to play in can keep the colour and lose the darkening rather than turn the water
off altogether.

`apply_outside_mod_dimensions` is off, so your Overworld ocean keeps looking like Minecraft. Our
water is a different colour and far murkier — wanted in our ocean, a surprise in yours. Turn it on
if you want the look everywhere. It is a client setting because it changes nothing but what you
see, and two players in the same world may disagree about it without consequence.

`hypnosis_overlay` is how the mesmer's lure shows itself, and how a player finds out that
looking away breaks it: the screen clouds as the hold takes and clears the moment it goes, which
makes turning your head an answer rather than a guess. It is a switch because a slow full-screen
pulse is exactly the kind of thing a player may need gone, and turning it off costs only the hint
- the lure, the pull and the way out all work the same without it.

`hud` and `oxygen_vignette` are live from P1, `water`, `fog`, `lighting` and `camera` from P2,
`hypnosis_overlay` from P8.
The HUD, the vignette and the hypnosis overlay are drawn in the GUI pass and the water effects go through NeoForge's
viewport events, so none of them has a shader program of its own and all of them behave the same
with Iris and a shader pack, with Sodium alone, and with neither. A shader pack can still override
the water it draws itself; that is the pack's right, and the switches are how you get our look back
or get rid of it.

`camera` will also cover the cinematic camera moves P12 uses, so a player who dislikes them keeps
the rest of the mod.

### What the water looks like

The colour, the view distance and the light left at depth come from one model,
`com.subnautica.render.WaterProfile`, and from nowhere else. P7 biomes will configure a profile
each instead of writing rendering code. The curves are shaped like absorption in real water: most
of the light and most of the visibility go in the first stretch below the surface, and the rest
approaches a floor rather than reaching nothing.

Light attenuation is deliberately part of that model rather than a change to the light texture.
Iris owns lighting outright once a shader pack is loaded, so touching the lightmap would break two
of the three rendering stacks this project exists to support.

## Adding a setting

1. If it decides what happens in the world, it goes in the server spec. If it decides what the
   player sees, the client spec. Nothing goes in both.
2. If it switches off something automatic, it is a `Feature`, not a loose boolean, so it inherits
   the per-dimension off switch and the opt-in default.
3. Comment it for whoever reads the generated `.toml`, not for whoever reads the Java.
4. Values read every tick or every spawn attempt are cached on config load, like the dimension
   and creature variant lists in `SubnauticaConfig`.
