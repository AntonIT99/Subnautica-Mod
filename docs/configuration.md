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

### Which peeper the world spawns

```toml
[creatures]
    natural_peeper_model = "EMBER"
    natural_bleeder_model = "EMBER"
    natural_crashfish_model = "EMBER"
```

The defaults follow one rule, which holds for creatures not yet added: **Subnautica Ember where
it drew the creature, `subnautica_flow` where it did not.** Ember's models are consistently the
most detailed of the donors'. A third fallback is not decided yet; nothing has needed one.

Only natural spawning is affected. Every donor's model stays in the mod with its own spawn egg,
because the comparison is the point and an egg is a deliberate act rather than an automatic one.

Temporary, and it says so in the file. The peeper has ten models in the mod at once, one from
every donor that drew one, and this picks the one natural spawning uses:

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

### Which bleeder the world spawns

The same arrangement for the bleeder, which has four:

| Value | Body | Where it came from |
| --- | --- | --- |
| `FLOW` | `subnautica_flow`, ten bones, three tentacles, own glow map | a model file, imported |
| `EMBER` | `se`, ten bones, and a `sucking` animation nothing uses yet | recovered from Java |
| `MCNAUTICA` | `mcnautica`, three bones, the coarsest | recovered from Java |
| `BELOWZERO` | Below Zero, six bones, holds still | recovered from Java |

Below Zero's animates procedurally in its donor rather than from keyframes, so it does not move.


Every one of them wears its own donor's model. Five were recovered from Java by
`scripts/convert-java-model.py`, because their donors keep models in code rather than in files.

Server-side, because it changes what the world contains rather than how it is drawn. Spawn eggs
ignore it entirely: there is one egg per model, each spawns its own, and each names its donor and
that donor's licence in the tooltip. The setting and the nine losing models go once a model is
chosen.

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
promise as the Overworld, and one set of switches is easier to reason about than two.

The dimension ids below are the planned ones: `subnautica:crater` arrives with P7 and
`subnautica:below_zero` with P13. Until then `[dimensions]` has nothing to point at.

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

**3. Creatures only, in the Overworld.** Our fauna in the world you already have, with vanilla
generation, vanilla air and no story. Mod dimensions can stay available or be switched off
entirely — spawning in the Overworld does not depend on them:

```toml
[dimensions]
    disabled = ["subnautica:crater", "subnautica:below_zero"]

[other_dimensions]
    natural_spawns = true
```

Leave `plants`, `structures`, `resource_deposits` and `terrain_features` off and the Overworld
keeps its own generation; turn one on and only that category is added.

## Client settings

```toml
[presentation]
    water = true
    fog = true
    lighting = true
    camera = true
    hud = true
    oxygen_vignette = true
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
| `voice_lines` | The PDA speaks: a sound and a caption when something happens. Muting silences both | `true` |

`lighting` is separate from `water` for a reason: the deep is meant to be dark, and someone who
finds it too dark to play in can keep the colour and lose the darkening rather than turn the water
off altogether.

`apply_outside_mod_dimensions` is off, so your Overworld ocean keeps looking like Minecraft. Our
water is a different colour and far murkier — wanted in our ocean, a surprise in yours. Turn it on
if you want the look everywhere. It is a client setting because it changes nothing but what you
see, and two players in the same world may disagree about it without consequence.

`hud` and `oxygen_vignette` are live from P1, `water`, `fog`, `lighting` and `camera` from P2.
The HUD and the vignette are drawn in the GUI pass and the water effects go through NeoForge's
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
4. Values read every tick or every spawn attempt are cached on config load, as the two lists in
   `SubnauticaConfig` are.
