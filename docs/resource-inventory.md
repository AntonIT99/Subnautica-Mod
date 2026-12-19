# Resource Inventory

What is in `../Resources`, and what each item can actually contribute to this mod.
Scanned 2026-12-08: 24 mod jars, 6 resource packs and maps, 2 source repositories, ~1.6 GB.
(The three CurseForge/Modrinth modpacks scanned on the same date held no unique content and were
deleted on 2026-12-08.)
Rescanned 2026-12-12 after 17 new downloads: `Resources/Resource Packs and Maps` now holds
24 archives plus a `Skins/` folder, 2.3 GB, and `Resources/` as a whole 4.5 GB. No new mod jars —
§2–§4 are unchanged. The new material is five resource packs, one datapack, ten builds or world
saves and four player skins; every file is named in `../../Resources/Inhalt-der-Resources.md`.
Two more jars came in on 2026-12-16: `minenautica-1.0.0.jar` (§2, Fabric 1.21.1) and
`subnautica_test_one-1.21.1-neoforge-update.jar` (§3, MC 26.1.2 despite its name). The §1
totals below still count the 24 jars of 2026-12-12 and leave both of them out. The same day
brought `Soundnautica_2_OST.zip` (§6), 26 Subnautica 2 soundtrack tracks, and a new folder,
`Resources/Bedrock Addons`, with two Bedrock add-ons (end of §6).

Every jar below was opened and its metadata, asset tree and class packages counted. Numbers are
exact file counts, not estimates.

## 1. Headline

Across all 24 donor jars there are roughly:

| Asset | Count |
| --- | --- |
| Item textures | 1 772 |
| Block textures | 2 338 |
| Entity textures | 1 063 |
| GUI / screen textures | 529 |
| Item models (JSON) | 2 683 |
| Block models (JSON) | 1 717 |
| OBJ / custom models | 492 |
| GeckoLib geometries | 195 |
| GeckoLib animations | 160 |
| Sound files (ogg) | 848 |
| Biome definitions | 122 |
| Recipes | 858 |
| Loot tables | 846 |
| English translation keys | 5 668 |
| Compiled classes | 16 048 |

Plus, outside the mod jars: 377 more ogg files and a complete 4546B resource pack, 51 music
tracks, a full-game Subnautica retexture with 3 988 translation keys, and a playable world save.

**Only four jars load on NeoForge 1.21.1 as they are.** Everything else is a donor: the assets
port (textures, models, sounds and lang files are version-independent), the code does not.

## 2. Loads natively on NeoForge 1.21.1

These four are the only ones that can be dropped into a dev run today and studied live.

### `beyond_the_ocean-1.2.1-neoforge-1.21.1.jar` — 71 MB, the single richest 1.21.1 donor
MCreator-generated (`net.mcreator.beyondtheocean`, 3 326 classes), NeoForge 21.1.190+.
- **1 128 lang keys: 479 items, 238 entities, 208 blocks, 130 GUI strings, 11 biomes.**
- 309 entity textures, 517 item models, 372 block models, 58 OBJ models, 90 particle textures.
- 275 recipes, 211 loot tables, 15 biomes, **18 structures with 29 template pools**, 177
  configured + 177 placed features.
- 170 screen textures — a complete GUI set.
- Optional hooks for `photon` (shaders/lighting), `curios_api`, `jei`. Bundles `ldlib2`.
- **Use for:** the broadest base layer of creatures, flora, items and structures. Because it is
  on our exact platform, its registry and worldgen JSON can be copied with only namespace edits.
- **Caveat:** MCreator output is procedural and verbose. Treat the Java as a behaviour reference,
  not as code to lift.

### `lostriver-1.0.0-beta5.jar` — 7.5 MB, the best-engineered 1.21.1 donor
Hand-written Kotlin (`su.sonoma.lostriver`, 95 classes), MIT licensed.
- Needs `kotlinforforge` 5.6+, `geckolib` 4.7.3+, `cpapireforged` 1.0.11+.
- **18 GeckoLib geometries and 14 animations** — animated creatures that already run on 1.21.1.
- 8 biomes with a custom `noise_settings`, 25 configured + 25 placed features, 2 structures.
- 67 item models, 58 item textures, 27 recipes, 25 loot tables, 101 lang keys.
- MIT means attribution-only reuse. **This is the reference implementation to read first** for
  how Lost River biomes, GeckoLib creatures and custom noise settings fit together on 1.21.1.
- Its worn rebreather and fins (`geo/item/armor/`, `textures/item/armor/`) are imported by
  `scripts/import-donor-item-textures.py` as the models a diver wears. It also models the standard
  and high-capacity tanks on the back; those are not imported, because the tank lives in the gear
  screen and nothing draws gear-screen items on the body yet.

### `subnautica_internal_modules-0.3.0-neoforge-1.21.1.jar` — 0.5 MB
MCreator, 161 classes. 33 recipes, 19 item models, 10 loot tables, 5 screen textures,
2 structures. Small and focused: **vehicle/suit upgrade modules and their crafting UI.**
Good starting point for the module-slot system, which Subnautica needs everywhere.

### `oxygen-critical-2.0+mc1.21.1.jar` — 0.2 MB, **Fabric**
7 classes, one mixin config, bundles `midnightlib`. Implements only the drowning fade-to-black.
- Does **not** load on NeoForge, but it is 7 classes: read the mixin and reimplement.
- **Use for:** the exact shape of the low-oxygen screen effect. Tiny, high value per byte.

### `minenautica-1.0.0.jar` — 228 MB, **Fabric**, the game's own meshes and map
Not related to the older Minenautica jars in §4. Mod id `gargantuan`, display name "Minenautica",
hand-written (`com.garg.gargantuan`, 117 classes, 10 mixins), needs Fabric API. It ports the
Gargantuan Leviathan from the *Return of the Ancients* mod and adds a whole planet around it.
Licence field: "All original assets belong to their authors". The textures are named the way
the game names them (`t_reaper_bc`, `t_gargantuan_adult_head_e`, a mesh part called
`AdultHead_Transparent`), so treat the meshes and textures as extracted from the game. That is
acceptable while the mod stays private, and rules them out the day it is published.
- **52 skinned, animated meshes** in a format of its own: gzip-compressed `GARG` files,
  `garg/*.gmdl` with a bone hierarchy (name, position, rotation as a quaternion, scale) and a
  matching `*.ganm` animation file. They cover 40 fauna, the Reaper, Ghost, Sea Dragon and
  Gargantuan leviathans, the Sea Emperor baby and juvenile, the Reefback and its young, plus the
  Seamoth and the Prawn Suit with its claw and drill. They are loaded by `client/GargModel` and
  drawn by `FaunaRenderer`. None of them is GeckoLib: we need a converter before any can be
  used. `survey-donor-models.py` counts them but cannot read their bones.
- 134 entity textures, up to 2048² for the leviathans with separate `_e` emissive maps; 153 item,
  124 block and 30 particle textures; 13 Lifepod 5 textures.
- **The real map:** `data/gargantuan/planet/terrain.bin` (15.7 MB, header `SNT1`, a 260 × 260
  tile grid of column runs with a biome per column), read by `planet/RealTerrain`. Beside it are
  `structures.bin.gz`, `struct_vox.bin.gz` (voxelised wrecks and bases), `doodads.bin` and
  `lifepod5.bin.gz`. The dimension `planet_4546b` takes its 22 biomes from that map; they are named in
  `Inhalt-der-Resources.md`.
- 359 lang keys: 53 entities, 128 blocks (terrain, coral, flora, hull), 153 items (raw and cooked
  meat for every creature, 12 ores and minerals, nutrient block, filtered water, first aid kit,
  battery). 152 recipes, 173 loot tables.
- 92 sounds: 44 biome ambiences, 26 fauna sounds, the Reaper's roars at three distances.
- Client work worth reading: `CausticsRenderer`, `OceanSurfaceRenderer`, `PlanetFogMixin`,
  `EmpHud` (the crabsquid's EMP), `RoarShake`, swim pose and animation mixins.
- Bundles a Fabric port of **SubCraftica** (namespace `subcraftica`): its 25 OBJ models are
  byte-identical to `SubCraftica_2.5_1.12.2.jar` (§4), with Seamoth and Prawn entities in Java
  and 38 vehicle sounds.
- Two built-in resource packs: `texturas_realistas` (34 more realistic textures) and
  `plantas_antigas` (22 hand-drawn flora textures).
- **Use for:** the best creature meshes in the inventory, once a `.gmdl` converter exists, and
  the closest thing anywhere to the real layout of 4546B. Code is a behaviour reference only: it
  is Fabric with intermediary names (`class_1937`).

## 3. NeoForge, but a newer Minecraft — assets port, code needs a version jump

### `se-1.3.2-neoforge-1.21.8.jar` — "Subnautica Ember", 1.1 GB, the largest asset trove
MCreator (`net.mcreator.se`, 2 074 classes), MC 1.21.8 / NeoForge 21.8.31+, All Rights Reserved.
- **1 031 lang keys: 568 items, 146 entities, 52 biomes, 190 subtitles, 36 advancements.**
- **218 ogg sounds** and **52 biome definitions** — by far the widest coverage of both.
- 545 item models, 408 block models, 324 block textures, 270 entity textures, 106 OBJ models.
- 294 loot tables, 193 recipes, 21 mob-effect textures.
- **3 111 PNG frames under `textures/video/`** in two sequences, `aurora` and `neptune`: the
  Subnautica intro and a Neptune-rocket cutscene played frame by frame. This is ~1 GB of the jar.
- Claims to cover "Subnautica and Below Zero" and the biome count supports it.
- **Use for:** the master asset library — sounds, biomes, items, creature textures. Only three
  Minecraft versions away, so its data JSON needs light schema fixes, not a rewrite.
- **Decide early:** whether the cutscene frames are worth 1 GB, or whether to re-encode them.

### `subanuticaafterzero.jar` — 96 MB, MC 26.1.2
MCreator, 788 classes. **343 ogg sounds** — the second-largest audio set.
- 216 item models, 175 block textures, 171 block models, 73 OBJ models, 57 screen textures,
  52 particle textures, 131 loot tables, 10 biomes, 70 advancement strings, 632 lang keys.
- Ships with a matching world save (see §6) that was played with Distant Horizons.
- **Use for:** audio, particles and base-building blocks. Five versions ahead, so expect the
  registry and component schemas to have moved; assets are unaffected.

### `mcnautica-1.0.0-neoforge-26.3.jar` — 3.5 MB, MC 26.3, MIT
Hybrid: hand-written (`net.mcnautica.{creature,vehicle,worldgen,tech,lavazone,brine}`, 250
classes) plus a little MCreator. **MIT licensed, and it already credits Lost River and
Crashfish Mod** — so it is a legitimate, attribution-friendly base.
- **21 GeckoLib geometries**, 63 entity textures, 180 item models, 399 lang keys.
- **20 biomes, 16 density functions, 14 noise settings, a custom `noise_settings`** — the most
  complete procedural-ocean worldgen in the inventory.
- Package names map one-to-one onto the features we need: creature, vehicle, tech, lavazone, brine.
- **Use for:** the architecture blueprint. Read this before designing our own package layout.
- **Taken, for the peeper comparison (P8).** `peeper.geo.json`, its texture and its animation are
  imported as `subnautica:peeper_lostriver` by `scripts/import-donor-model.py`, under MIT. The
  same files ship in `lostriver` and are byte-identical there (md5 `aaff3199…` and `9fbc837d…`),
  which fits this donor crediting Lost River; only one copy is imported.
- **Checked, not used, for the peeper (P8).** Its `peeper.geo.json` is MIT and would have been
  free to take, but all eighteen cubes sit in one bone called `bone`: a rigid export with no
  tail, no fins and nothing an animation can turn. That is not this donor's habit — 13 of its 18
  geometries are properly jointed — but it is a larger share of statues than the unlicensed
  donors carry, and the peeper is one of them. `docs/donor-models.md` has the bone count for
  every geometry in every donor; consult it before choosing one for a species.

### `the_reaper_leviathan-1.0.0-neoforge-1.21.4.jar` — 0.8 MB, MC 1.21.4, CC BY-NC-SA 3.0
20 classes, one entity, 6 sounds, one entity texture. A single well-made Reaper Leviathan.
**Use for:** the model and its roar; the code is a 20-class MCreator entity, trivial to redo.

### `subnautica_test_one-1.21.1-neoforge-update.jar` — 0.2 MB, MC 26.1.2, licence "Not specified"
The file name says 1.21.1, but its `neoforge.mods.toml` requires Minecraft 26.1.2 and NeoForge
26.1.2.95. "1.21.1" is only its version string. It is a small MCreator mod
(`net.mcreator.subnauticatestone`, 54 classes) with one portal dimension, `subnautica_world`, which
mixes one biome of its own with `deep_ocean`, and a custom sun and moon.
- 16 items: Rebreather Helmet, Fins, Power Fins, two oxygen tank tiers (spelled
  `Qxygen Tank Level One`), Survival Knife, Heated Knife, Underwater Drill, Power Drill, Power
  Upgrade, Nautica Key, Nautica Core, Nautica Flower, Oil Bucket. An oil fluid, 13 recipes and 8
  advancements.
- **Three lifepod structures** as `.nbt` (`lifepod1`, `lifepod2`, `upsidedownlifepod`, 1.7–2.3 KB
  each) with structure sets and template pools.
- 50 textures, nearly all 16×16 armour and item icons.
- **Use for:** little. The lifepod NBTs are worth opening in a running client to compare against
  Lifepod 5. Everything else is already covered better elsewhere.

## 4. Forge 1.20.1 and older — asset donors and behaviour references only

| Jar | MC | What it uniquely offers |
| --- | --- | --- |
| `subnautica_flow-1.3.0-forge-1.20.1.jar` (19 MB) | 1.20.1 | **106 GeckoLib geometries + 105 animations, 168 entity textures** — the largest animated-creature set anywhere in the inventory. 623 lang keys, 97 entity names, 74 sounds, 12 biomes, 11 paintings. By Pyro, the same author as `se`. **The creature library.** |
| `zoli2D's Subnautica 0.5.1 - 1.16.5.jar` (20 MB) | 1.16.5 | 39 geometries + 35 animations, **163 OBJ models**, 409 item models, 350 block textures, 603 lang keys (252 blocks). Strong on **base-building blocks** and a builder-tool GUI. |
| `Below Zero.jar` (138 MB) | 1.15.2 | 481 lang keys, **72 sounds**, 237 item models, 133 block textures, 24 paintings, Al-An textures. The only dedicated **Below Zero** donor. Asset naming is chaotic (files like `aaaaaaaa.png`), so expect manual sorting. |
| `Minenautica v1.2.0.jar` (5.4 MB) | 1.7.10 | **359 block + 136 item textures** in the original 2016 Minenautica style. No lang file. Historic but the textures are clean 16×16. |
| `1.13.2 minenautica 2.0.0 pre1.jar` (2.8 MB) | 1.13.2 | 360 block textures, 137 item textures, 13 sounds, 74 lang keys. The 1.13 rewrite of the above. |
| `minenautica_1.19,5.jar` (2.7 MB) | 1.19.2 | 112 item models, 78 block textures, 65 recipes, 139 lang keys, 4 biomes. The most modern Minenautica. |
| `SubCraftica_2.5_1.12.2.jar` (5.6 MB) | 1.12.2 | **A Flan's Mod content pack, not a mod.** `packdefinition.json` plus OBJ models under `objmodels/{parts,vehicles,bullets,decors}`: Seamoth, Prawn suit (arm, drill, jets, engine), moonpool, vehicle bay, torpedoes, power cells, and 38 sounds. The OBJ models are the most complete Seamoth/Prawn part set in the inventory, and the sibling Flan's Mod Ultimate 2.0 checkout can load legacy content packs — so these can be inspected in-game without porting anything. |
| `seamoths-1.5.5-forge-1.20.1.jar` (1.8 MB) | 1.20.1 | 62 recipes for 20 entity textures — a **vehicle-upgrade crafting tree** worked out in detail. Seamoth variants. |
| `subnauticraft-1.0.2-forge-1.20.1.jar` (3.2 MB) | 1.20.1 | 29 entity textures, 14 sounds, Alterra branding sprite, 12 GUI strings. |
| `BetterDiving-1.16.5-1.3.5.jar` (1.3 MB) | 1.16.5 | 49 recipes, 32 item textures, 27 tags. **Source available — see §5.** |
| `CrashfishMod.jar` (56 KB) | 1.19.2 | One GeckoLib crashfish. MIT. Already absorbed by `mcnautica`. |
| `nauticality-0.1.2.jar` (0.2 MB) | Fabric | MIT, submarines and glow fish. Minor. |
| `subnauticauiandmore-1.0-1.20.4.jar` (0.9 MB) | Fabric 1.20.4 | **93 GUI textures overriding `assets/minecraft`** — a vanilla-UI reskin in the Subnautica style. Pure assets, no real code. |
| `the_world_tree-Beta 1-forge-1.20.1.jar` (0.6 MB) | 1.20.1 | 14 classes, 2 effects, one vision texture. Labelled "Subnautica 2". **Essentially empty — the only Subnautica 2 content in the inventory.** |
| `Descent into Silence-1.0.0.jar` (29 MB) | Fabric 1.20.1 | Not Subnautica: an FNaF-themed mod. But it has a **scanner/PDA system** — 32 `scan.*`, 27 `screen.*`, 17 `hud.*`, 43 `menu.*` keys, 134 item and 128 block textures, plus a fabricator. **The closest thing to a PDA/scanner UI reference.** |

## 5. Source code (the only two donors with real source)

### `Mods Source Code/BetterDiving` — Forge 1.16.5, 95 Java files, upstream `Meldexun/BetterDiving`
The best-architected donor by a wide margin. Hand-written, with a deliberate public API:
```
api/capability, api/event, capability/{energy,inventory,oxygen},
client/{audio,event,gui,model,renderer,util}, config, entity, init, integration, inventory/container
```
- **Use for:** the oxygen capability model, energy/battery handling, the oxygen HUD, the Seamoth
  GUI, and underwater sky rendering (there is a commit titled "Improve sky rendering changes when
  underwater" — directly relevant to our shader compatibility goal).
- 1.16.5 capabilities map onto NeoForge 1.21.1 data attachments; this is a port, not a rewrite.
- All Rights Reserved. Fine for a private project; it could never be published.

### `Mods Source Code/FabricatedMod` — Forge 1.20.1, 35 Java files, **GNU GPLv3**
```
blocks, block_entities, client/{model,renderer,screen}, events, init, items,
menu, network/packets, tooltip, util
```
- The Fabricator: a block entity with a GeckoLib model, a custom screen, network packets and a
  tooltip system. Parchment mappings `2023.09.03-1.20.1`, Forge 47.4.0.
- **Closest thing to a drop-in port: 1.20.1 → 1.21.1 is one jump,** and the mod is small and clean.
- **Use for:** the Fabricator, and as the template for every future multi-block crafting station.
- GPLv3 is the only copyleft licence in the inventory. Irrelevant privately; a blocker if this
  ever ships.

## 6. Resource packs, datapacks, music and maps

| Archive | Size | Contents |
| --- | --- | --- |
| `All Files.zip` | 211 MB | **Correction: an OptiFine pack for Minecraft 1.12.2** — its `How To Install.txt` says so, the `.properties` files are CIT and CTM, which nothing reads on 1.21.1, but the `.json` models are vanilla block and item models, not CEM - there is not one `.jem` in the pack - and they load as they are; the PNGs and OGGs are unaffected. The "Project Files" folder is a complete Spigot server, not pack data. Per-creature the pack ships a texture **and** separate near and distant sounds, and **the 24 real PDA voice lines live here**, under `sounds/ai/` (`aurora`, `hull_failure`, `distress`, `sunbeam`, `selfscan1`–3, …). **The 4546B Resource Pack** (4 393 files). 492 block textures, 249 creature textures, **225 PDA textures with 114 PDA models**, 305 HUD models, 185 flora textures, 151 item textures, 126 + 63 "hb" files, 21 vignette textures with 20 models, **377 ogg sounds**, 45 mcmeta animations. Ships OptiFine/shaderpack installers and `options.txt`. **The richest single source of PDA, HUD and vignette art — exactly the UI layer no mod in §2–4 provides well.** |

**One file in `All Files.zip` is not what its name says.** `sounds/creatures/sea_treader_c.ogg`
is an MP3: it begins `ff fb` where an Ogg begins `OggS`, and Minecraft cannot play it. Its distant
partner is a real Ogg. The take is dropped and the Sea Treader has two voices instead of three.
Checked while importing the leviathans, and only because `import-donor-sounds.py` reads the Vorbis
header to record each file's channels and rate and so refused the file outright - it would
otherwise have shipped and been silent. Nothing else in the pack's 183 creature recordings fails
that check. Worth repeating on any other archive before trusting its extensions.

| `subnautica.zip` | 6.8 MB | A 2018 full-game retexture: 539 block, 303 entity, 260 item, 226 font, 57 GUI textures, and **3 988 translation keys** — every vanilla string rewritten in Subnautica language (1 206 blocks, 442 items, 405 subtitles, 354 commands). **Use as the naming and tone reference for all our text.** |
| `Subnautica Background Music v1.4.zip` | 260 MB | **51 ogg music tracks** + a `now_playing` namespace. The complete soundtrack layer. |
| `Soundnautica_2_OST.zip` | 87 MB | Added 2026-12-16. **26 tracks of the Subnautica 2 soundtrack** (Title Screen, Adventure, Aftermath, Atmos, Axum Architecture, Blight, Collector Level A–C and Ending, Cure, Deep Start High and Ending, Dredge, Drone, Erhu, Graveyard, Mercury, Observatory, Power Station, Secret World, Sediments, Shallows, Shimmer Ghosts, Thereminimal, Wrecks): the first Subnautica 2 audio in the inventory. By Souanpt, `pack_format` 34. It is not a vanilla pack: `ReactiveMusic.yaml` maps tracks to the *Reactive Music* mod's events (`UNDERWATER`, `BOSS`, `DEEP_UNDERGROUND`, …). The files are **MP3, which Minecraft cannot play**, so they must be converted to OGG first. The YAML's song names don't match the files either: it calls Blight `05`, and the file is `07`. **Use for:** a Subnautica 2 music layer once converted; the YAML's event mapping is a starting point for which track fits which mood. |
| `Subnautica_AI_v2.0.zip` | 4.8 MB | **Correction: not PDA voice.** The 41 ogg files are `ambient/cave/cave1`–`cave19`, 18 `ambient/nether/*` mood sounds, `entity/player/hurt/drown2` and `ui/toast/in` — vanilla ambience replacements. The 34 GUI textures and 233 `mco.*` keys hang off the Realms menu. **Use the 19 cave sounds as underwater ambience; the real PDA voice is in `All Files.zip`.** |
| `SubnauticaAfterZero.zip` | 562 MB | **A world save, not a pack.** "New World" for `subanuticaafterzero`, with custom dimensions (`intro_start`), a `HigherHeightsUltimateDefault_1.21-1.21.1` datapack, and **`DistantHorizons.sqlite` LOD databases in DIM-1 and DIM1**. Proof that the 1.21.1 DH pipeline works with a Subnautica world, and a ready-made test world. |
| `Beautiful prot. 4.zip` | 0.3 MB | 97 block textures, 81 block models, 36 mcmeta. A small vanilla-namespace pack; marginal. |
| `Subnautica resource pack.zip` | 962 MB | **Four nested zips, one pack.** `1.16.2`, `all 1.17`, `all 1.18`, `1.19 - 1.19.2`; CRC-compared, 1.18 and 1.19 share 547 files and differ by 5–6. One branch has 684 entries: **403 oggs** (124 ambient, 93 mob, 50 music, 25 random, 24 step, 21 liquid, 19 entity, 15 dig, 14 ui, 9 records) and **197 PNGs** (69 item incl. 32 compass frames, 63 block — corals, flowers, prismarine, 27 paintings, 21 GUI with a six-image panorama, 14 entity fish, 5 sky), plus its own font, splashes, credits and end text. Description: "welcome to 4546B, enjoy your stay". Only 30 files overlap `All Files.zip`, 9 overlap `subnautica.zip`, **none** overlap the music or AI packs. **Vanilla-path GUI and title-screen art — the one thing the 4546B pack cannot give us without OptiFine. Keep one branch, delete three and save ~720 MB.** |
| `§6Subnautica Pack.zip` | 0.34 MB | OptiFine CEM/CIT, `pack_format` 15, by -Monke-. **17 `.jem` models and 13 creature textures**: Peeper (cod), Bladderfish (tropical fish), Boomerang, Eyeye (squid), Crash Fish (pufferfish, three sizes), Crab Snake (guardian), Crab Squid (elder guardian), Stalker (drowned), Cave Crawler, Rabbitray (dolphin), Snow Stalker (polar bear), plus 13 CIT spawn eggs and a full rename lang file. OptiFine technique is dead on 1.21.1, but `.jem` opens in Blockbench. **New donor models for Cave Crawler and Crab Squid, which §2–§4 barely cover.** |
| `sub-hud-2d-v0-2.zip` | 5.1 MB | `pack_format` 7, "The 2D Edition of Sub Hud". **207 PNGs on plain vanilla GUI paths** (widgets, hotbar, bars, icons, every container, advancement windows), 14 oggs, and renames: `iron_sword` → Survival Knife, `turtle_helmet` → Alterra Inc. Rebreather, `crossbow` → Alterra Inc. Stasis Rifle. **The Subnautica UI layer we could ship without rework** — smaller than the 4546B art, but free of CEM/CIT. |
| `diving-datapack-1-21-4-by-loupieur.zip` + texture pack | 0.28 + 0.24 MB | **The only datapack in the folder, and the only complete pressure implementation anywhere in the inventory.** Namespace `diving`: a `water_pressure` damage type, a `water_pressure_protection` enchantment (3 levels, +25 damage protection, armour slots), 33 mcfunctions, 6 loot tables, 5 recipes, overlays for 1.21.8/1.21.10/26.1/26.2. Numbers: diving mask grants water breathing just under the surface; fins −6 % on the surface, +10 % submerged; seaglide +40 % movement speed, night vision, particle trail home, 500 durability, iron-repairable; depth limit 30 blocks with a mask, 50 with mask + air tank, then 1.25 / 1.5 / 1.75 damage per depth band, with a `Water depth` actionbar readout. Texture pack adds 10 item textures, 9 models and an `equipment/diving_suit.json` with a humanoid layer — **the first ready-made dive-suit armour texture in the inventory.** |
| `wakemakers.zip` | 0.05 MB | Three textures; retargets `prismarine_crystals` to a wakemaker. Marginal. |
| `Skins/` | 4 files | Antiradiation Suit (128²), two Subnautica 2 wetsuit variants (128² and 64²), Subnautica Steve (64²), all from planetminecraft. |

### Builds and world saves — the new structure material

Ten of the 17 new files are worlds or builds. None is a mod; none is a `structure` JSON. The route
is WorldEdit for the pre-1.13 ones and `/structure save` for the modern ones.

| Archive | World | MC | Built chunks | Build footprint | What it is |
| --- | --- | --- | --- | --- | --- |
| `AuroraStarship.zip` | world | 1.12.2 | 242 / 7 533 | 368 × 192, y 80–255 | **The Aurora as a build**, ~266 000 non-terrain blocks: 103 417 quartz, 77 844 nether brick, 63 863 planks, 9 626 wool, 5 912 gold. `Info.txt` points at the planetminecraft 4546B project — the same project as `All Files.zip`, whose pack it needs to look right. **Closes the single biggest structure gap.** |
| `Trydars Atlas Submarine Tutoria.zip` | Trydar's Atlas Submarine Tutoria | 1.12.2 | 1 077 / 11 739 | 200 × 43 × 49 per its own signs, built 10 times over | A walk-in submarine **with a bill of materials on signs**: 32 589 cyan terracotta, 22 855 white concrete, 2 463 sea lanterns, 160 observers, 134 ladders. The reference for Cyclops interior dimensions. |
| `Trydars Subnautica Buildings 1/2/3.zip` | — | 1.12.2 | 35 / 50 / 170 | 32×304, 256×80, 336×224 | Sea bases: ~4 400, ~37 000 and ~297 000 non-terrain blocks. Room sizes, dome diameters and corridor widths our base blocks have to honour. |
| `mothra fabu.7z` + `jiguangsub.schematic` | mothra | 1.12.2 | 449 / 580 | 240 × 450 (world), 736 × 256 × 720 (schematic) | **The same build twice** — iron block 121 285, wool 78 909, sea lantern 67 194, coal block 18 169 match exactly. The schematic carries the terrain with it (33.2 M blocks, 17.7 M of them water) plus 28 mob spawners and 23 chest minecarts. The world also contains AUNIS Stargate blocks elsewhere, so it is not clean vanilla. Keep one of the two. |
| `SubnauticaMmapC.zip` | world (Paper server) | 1.19.4 | 3 292 / 16 861 | 63 regions, one site ~50 000 blocks out | A **played** survival server: 282 distinct blocks, 367 command blocks, 524 signs, 1 202 beds, 257 villagers. Signs name the whole programme — "Planet 4546B", "4546B Planetarian Lifeforms Visual museum", LIFEPODS, PRAWN BAY, SEAMOTH BAY, DRIVE CORE, ARMORY LEVEL 3 ACCESS, CARGO BAY. **The labelling language for an Aurora interior.** |
| `Modular bases 4.1.3 [1.18.2].zip` | Modular bases | 1.18.2 | all 65 536 | 4 096 × 4 096 superflat | Subnautica base building rebuilt in vanilla: **8 452 command blocks**, 321 distinct blocks, and **1 196 bilingual RU/EN signs that are a module catalogue** — simple and diagonal compartments, interior/exterior modules, external pen/aviary/aquarium/terrarium passages, operating console, specimen analyzer, cargo and supply crates, growbeds, floodlight, plus hull-integrity and power readouts. Also carries a **Distant Horizons LOD database** in 50 `.xz` files under a custom sub-dimension — the second DH proof after AfterZero. **Our module cut and block palette can be read straight off this.** |
| `mercury-ii.zip` | Mercury II | 1.21.4 | 267 / 29 826 | 240 × 496 | A fully fitted ship interior, built with the Axiom editor (the `axiom` datapack is enabled): 470 signs name BRIDGE, CONTROL ROOM, ENGINE ROOM, LEFT/RIGHT THRUSTER, NUCLEAR REACTOR, RESEARCH DEPARTMENT, LABORATORY, CREW QUARTERS, CAFETERIA, INTERIOR GROWBEDS, PRAWN BAY, SEAMOTH, AIRLOCK. 132 blast furnaces, 106 command blocks, 610 banners. **The best wreck-interior reference in the folder; note `pale_oak_*` is 1.21.4-only and must be substituted on export.** |
| `VentGardenWorld Download.zip` | VentGarden 2:1 Scale | **1.21.1** | 96 / 3 646 | 176 × 176 | The Below Zero Vent Garden at 2:1, in light blue stained glass, mushroom stem, warped hyphae, waxed copper and prismarine. **The only new world on our exact version — it loads as-is and exports with `/structure save`.** |
| `subnautica-2.zip` | Subnautica 2 | 1.21.10 | 135 / 6 026 | 304 × 272 | Despite the name, **not Subnautica 2 content**: a base-building catalogue using 2 652 signs, 1 298 banners and 707 shelves as wall panelling, with glyphs (⬛ ■ ● ▼) instead of text. Only five real labels, among them "Half Round Room w/ Hatch" and "Nook". Room shapes and colour choices are the takeaway; the sign trick is useless to a mod. |

### Bedrock add-ons — `Bedrock Addons/`

Added 2026-12-16. Bedrock Edition does not run on Java, but a Bedrock resource pack's entity
geometry (`models/entity/*.json`, `minecraft:geometry`) is the format GeckoLib's `.geo.json`
derives from, and its `animations/*.animation.json` are GeckoLib animations already. The models
come across with a rename; the behaviour JSON is a reference only. `survey-donor-models.py`
reads `.mcaddon` and `.mcpack` since this addition.

| Archive | Size | Contents |
| --- | --- | --- |
| `subnautica addon v4.mcaddon` | 0.4 MB | By "dinomaster", built with Addons Maker (MAM 3.9.4), engine 1.21.30, no licence stated. **16 animated creatures with real bone rigs:** Ampeel (48 bones), Biter, Bladderfish, Blighter, Boneshark, Boomerang, Crabsnake, Crabsquid (53 bones), Cuddlefish, Eyeye, Gasopod, Hoopfish, Peeper, River Prowler, Sand Shark, Stalker. Each has a 32–256 px texture and `flop`, `swim` and often `attack` and `look_at_target` animations with controllers. Plus 7 flora block models (Acid Mushroom, Bloodvine log, leaves and top, Creepvine with seed and top) and 10 spawn rules. The entities are a generic fish template (stalker: 100 HP, `type_family` salmon/fish) and the lang file carries leftovers from the maker's template (Lamborghinis, furniture) with no assets behind them. **By bone count it is now the best donor for 11 creatures in `donor-models.md`**, but its models are low-detail: its stalker has 33 cubes on a 128 px skin against `subnautica_flow`'s 153 on 512 px. Compare in a client before taking one. **Imported 2026-12-16** by `import-donor-model.py` as `<species>_addon`: 13 variants with their own eggs (the blighter on the biter's body), plus the gasopod, hoopfish and river prowler, which wait for their species. The 7 flora models are not taken. |
| `capybara_subnautica_modd.mcaddon` | 200 MB | MCreator (Bedrock), engine 1.21.90. **No models: a picture gallery.** All 336 blocks are flat `geometry.cross` sprites or `full_block` cubes showing an image. **95 use original Subnautica 2 UI icons** (`subnautica-2-t_ui_icon_creatures_collectorleviathan.png` and so on): creatures (Collector Leviathan, Void Leviathan, Bullethead, Cerathecan, Coralcrab, Deepwing Brooder, Epicurean, Flashfish, Foureye, Geordie, Electric Geordie, Halfmoon, Hammerhead, Houndgar, Jellyfisher, Jelly Ring, Jetocaris, Marrowbreach, Needler, Nibbler Mango, Pneumo, Quadrate, Sandspear, Spineytail, Surgejelly, Symbiote, Twin Eels, Waterslug, Waxmoon), flora (Amphora, Aster, Macaron and tube sponges, Boa Kelp, Feather Kelp, Coral Cabbage, Glow Lettuce, Wort Wort, Sea Whip, Male Tallshroom, Titan Rockbore, Cage Gorgon, tunics, raions, …) and base pieces (Hull Plate, Locker Wall, Wall Rack, greebles, Power Transmitter, posters). **130 more are 1000 px renders** of Subnautica and Below Zero creatures, eggs and vehicles, Cyclops, Sea Truck and Hoverbike included. **111 are textures cut from screenshots** (Precursor walls, floors, forcefield and egg containment, Lost River, Inactive Lava Zone, sand, water). 114 items: 23 cooked and 23 cured fish, ores, gear (Ultra High Capacity Tank, Swim Charge Fins, Reinforced Dive Suit, Radiation Suit, Cold Suit, Headlamp, …), 3 tablets. No sounds, only empty definitions. **Use for:** the first visual reference anywhere in the inventory for most of Subnautica 2's creatures and flora. They are game artwork to look at while building, not to ship. |

### The wiki — `Wiki/`

Not a donor but the reference every donor is checked against: the Subnautica Fandom wiki's own
database dump (`subnautica_pages_current.xml.7z`, 11.2 MB packed, 158 MB of XML, dated
2026-04-03), split by `scripts/import-fandom-dump.py` into **1 237 articles, 476 templates, 289
categories** as one `.wiki` file each, plus 1 415 redirects in `redirects.tsv`. Nine pages in ten
in the dump are talk, user and discussion pages and are dropped. Subnautica and Below Zero are
covered throughout (202 article titles name Below Zero); **Subnautica 2 is not**: one article and
13 mentions, since the dump predates most of its pages, so read it live. Text is CC BY-SA, as the
wiki states. `AGENTS.md` says how to use it.

## 7. Coverage against the three games

| Feature | Have it | From |
| --- | --- | --- |
| Creatures, animated | **Strong** | 195 geometries / 160 animations: `subnautica_flow` (106), `zoli2D` (39), `mcnautica` (21), `lostriver` (18) |
| Biomes and ocean worldgen | **Strong** | 122 biomes: `se` (52), `mcnautica` (20, with density functions), `beyond_the_ocean` (15), `subnautica_flow` (12) |
| Sounds and music | **Strong** | 848 in-jar + 377 pack + 51 music + 41 voice |
| Items and materials | **Strong** | 1 772 item textures, 2 683 item models |
| Base building | **Good** | `zoli2D` (163 OBJ, 252 block names), `subanuticaafterzero`, `beyond_the_ocean` |
| Vehicles (Seamoth, Prawn, Cyclops) | **Good, scattered** | `SubCraftica` OBJ parts, `seamoths` upgrade tree, `mcnautica/vehicle`, `subnautica_internal_modules` |
| Oxygen / diving mechanics | **Good, with source and numbers** | `BetterDiving` source, `oxygen-critical` mixin, and `diving-datapack` with depth limits, damage bands and gear bonuses all worked out |
| Fabricator / crafting stations | **Good, with source** | `FabricatedMod` source (GPLv3), `Descent into Silence` fabricator |
| PDA, scanner, HUD | **Assets yes, logic no** | `All Files.zip` (225 PDA textures, 114 PDA models, 305 HUD models), `sub-hud-2d` (207 PNGs on vanilla paths, no OptiFine), `Descent into Silence` scan/screen keys, `subnauticauiandmore` |
| Structures (Aurora, bases, wrecks) | **Builds yes, mod structures no** | As mod data still only `beyond_the_ocean` (18 structures / 29 pools); as world saves now the Aurora, the Atlas sub, three base worlds, the Mercury II interior, a ship build in two formats, the Modular-bases catalogue and the Vent Garden (§6) |
| Below Zero specifically | **Thin, improving** | `Below Zero.jar` (1.15.2), `se`'s claim, and now the Vent Garden build (1.21.1), the Mercury II interior and the diving pack's floater |
| **Subnautica 2** | **Essentially nothing** | `the_world_tree` is 14 classes and 2 effects |
| Story, cutscenes, voice | **Partial** | `se` video frames, the 24 PDA voice lines in `All Files.zip`, `subnautica.zip` text |
| Leviathans | **Partial** | one good Reaper; the rest inside the creature packs |

### Real gaps
1. **Subnautica 2 content does not exist in this inventory.** It will have to be authored.
2. **No PDA/scanner logic anywhere** — only art and lang keys. The system must be written.
3. **Structures exist as builds, not as mod data.** Since 2026-12-12 the Aurora, a large
   submarine, sea bases, a ship interior and a module catalogue are all here as world saves
   (§6) — but every one of them still has to be converted to NBT structures, and the pre-1.13
   ones have to pass through WorldEdit first. Degasi bases remain missing.
4. **Nothing targets Distant Horizons.** No donor has DH-aware code; two world saves — AfterZero
   and `Modular bases 4.1.3`, the latter with LOD data for a custom sub-dimension — only prove
   DH runs with this kind of content. Our LOD integration is original work.
5. **No shader-compatible water anywhere.** Every donor either ignores shaders or predates Iris
   on NeoForge. This is the hardest original problem in the project.

## 8. Practical notes

- **Namespaces to remap:** `se`, `beyond_the_ocean`, `subanuticaafterzero`, `mcnautica`,
  `subnautica_flow`, `minenautica`, `lostriver`, `subcraftica`, `better_diving`, `fabricated`,
  `fnaf_terminal`. Three different mods use the bare id `subnautica` (`Below Zero.jar`,
  `zoli2D`), but all are on 1.15.2/1.16.5 and can never co-load with 1.21.1 — which is why
  `subnautica` is safe as our own mod id.
- **MCreator output dominates:** `se`, `beyond_the_ocean`, `subanuticaafterzero`, `seamoths`,
  `subnauticraft`, `subnautica_internal_modules` and `the_world_tree` are all generated. 16 048
  classes total, but the hand-written ones worth reading are only `lostriver` (95),
  `mcnautica` (250) and the two source trees (130).
- **GeckoLib is effectively required** if we want the 195 geometries and 160 animations. It is
  wired as `compileOnly` plus `-PwithGeckolib` for now; promoting it to a hard dependency is a
  decision, not an accident.
- **What has actually been taken.** Every import is a row in `scripts/import-donor-model.py`, so
  this list and the code cannot drift apart. Re-run it to reproduce the files exactly.

  | Ours | From | Licence | Model | Texture |
  | --- | --- | --- | --- | --- |
  | `peeper_flow` | `subnautica_flow` (author Pyro) | Academic Free License v3.0 | shipped, 4 bones | shipped, glow map |
  | `peeper_flow_arctic` | `subnautica_flow`, arctic | Academic Free License v3.0 | shipped, 4 bones | shipped, glow map |
  | `peeper_lostriver` | `lostriver` (also in `mcnautica`, identical) | MIT | shipped, 1 bone | shipped |
  | `peeper_zoli` | `zoli2D`, where it is `newpeeper` | All Rights Reserved | shipped, 1 bone | shipped |
  | `peeper_ember` | `se` (Subnautica Ember, author Pyro_Os) | All Rights Reserved | recovered, 14 bones | shipped |
  | `peeper_ember_arctic` | `se`, arctic | All Rights Reserved | recovered, 15 bones, scale 1.2 | shipped, glow map |
  | `peeper_afterzero` | `subanuticaafterzero` | Not specified | recovered, 3 bones | shipped |
  | `peeper_belowzero` | `Below Zero` | unrecorded | recovered, 32 cubes | shipped |
  | `peeper_belowzero_arctic` | `Below Zero`, arctic | unrecorded | the same model, as its donor does | shipped, glow map |
  | `peeper_minenautica` | `1.13.2 minenautica` | unrecorded | recovered, 31 bones, scale 0.5 | shipped |
  | `peeper_4546b` | `All Files.zip`, the 4546B resource pack | unrecorded | a flat picture cut into 4 bones by `cut-sprite-model.py`; the swim is ours | shipped, from `peeper_e.png` |

  Eleven peepers are in the mod to be compared against each other in a running client, not because
  eleven peepers are wanted. When one wins, the other ten and their assets go.

  Three of the recovered models brought their animations too - Ember's peeper and arctic peeper
  with `idle`, `idleland` and `swim`, After Zero with one - because those donors state animations
  as keyframes, which convert. Below Zero and Minenautica animate procedurally inside
  `setRotationAngles`, which does not convert, so those two stand still.


  **The bleeder**, P8's second creature, came from four donors. Only `subnautica_flow` shipped a
  model file, with three animations and a glow map; `se`, `mcnautica` and Below Zero keep theirs
  in Java and were recovered. `se`'s turns out to be the same model as `subnautica_flow`'s, bone
  for bone, with different grab pivots - one of the two copied the other. `se` also has four
  bleeder sounds, which nothing uses yet, and an Ember `sucking` animation for the latch that is
  not built.

  | Variant | Model | Texture | Licence |
  | --- | --- | --- | --- |
  | `FLOW` | `subnautica_flow`, 10 bones | the same | Academic Free License v3.0 |
  | `EMBER` | `se`, 10 bones, recovered | the same | All Rights Reserved |
  | `MCNAUTICA` | `mcnautica`, 3 bones, recovered | the same | MIT |
  | `BELOWZERO` | Below Zero, 6 bones, recovered | the same | unrecorded |


  **The crashfish**, P8's third, had the most material of any creature so far: five donors, of
  which `subnautica_flow`, zoli2D's and CrashfishMod shipped geometry and `mcnautica` and `se`
  kept theirs in Java. `mcnautica` and CrashfishMod ship a byte-identical texture over different
  bodies. Below Zero has the entity and no texture, so it is left out. `se`'s is the most
  detailed model in the mod at 92 bones.

  | Variant | Model | Licence |
  | --- | --- | --- |
  | `FLOW` | `subnautica_flow`, 6 bones, 101 cubes, an explosion animation | Academic Free License v3.0 |
  | `ZOLI` | zoli2D's, 4 bones, the clearest read at a glance | All Rights Reserved |
  | `CRASHFISHMOD` | CrashfishMod, 15 bones after dropping two parked spare bodies | unrecorded |
  | `MCNAUTICA` | `mcnautica`, 15 bones, recovered | MIT |
  | `EMBER` | `se`, 92 bones, recovered | All Rights Reserved |


  **The stalker**, P8's fourth, came from four donors after `mcnautica`'s was found byte-identical
  to `lostriver`'s - model and texture both, the same duplication those two had for the peeper.
  `se` keeps its in Java; the other three shipped files. `se`'s model is the same body as
  `subnautica_flow`'s, re-rigged from 18 bones to 116.

  | Variant | Model | Scaled by | Licence |
  | --- | --- | --- | --- |
  | `EMBER` | `se`, 116 bones, recovered, with an attack animation | 0.42 | All Rights Reserved |
  | `FLOW` | `subnautica_flow`, 18 bones, 512px skin | 0.42 | Academic Free License v3.0 |
  | `LOSTRIVER` | `lostriver`, 5 bones, also shipped by `mcnautica` | 0.62 | MIT |
  | `ZOLI` | zoli2D's, 9 bones, own attack animation | 0.53 | All Rights Reserved |

  The scales bring four models drawn at six to ten blocks long to about four, which is the size
  `mcnautica` chose for its own copy and roughly Subnautica's four metres.


  **The gateway** takes both its textures from `mcnautica` (MIT): `precursor_alloy` for the
  frame, chosen because it stays quiet when repeated ten times over, and `precursor_portal` for
  the opening, a green vortex over 32 frames. Sixteen frame candidates and eight openings were
  laid out side by side first; the pair that won is also the only pair from one donor, so the two
  halves match and carry one licence. The opening was already semi-transparent - not one opaque
  pixel - and only needed the model to say so.

  **A fifth stalker** came from Minenautica, which was missed on the first pass: its texture sat
  in the archive listing and was read past. Only the 1.13.2 build has it - `ModelStalker.java` in
  source, a texture, four sounds and a loot table; the 1.7.10 build has nothing but the tooth
  item. 51 bones, scaled 0.74 and lifted -0.95 blocks, licence unrecorded. Checked at the same
  time: Minenautica has **nothing at all** for the bleeder, the crashfish or the ampeel, so that
  donor is now fully accounted for across P8's five species.

  **The quiet four** - bladderfish, hoverfish, rockgrub, cuddlefish - take fifteen models
  between them, which is the most any single piece of work here has used. `subnautica_flow` has
  shipped geometry for all four; `se` has Java models for all four and the only animations among
  the recovered ones; zoli2D's adds a hoverfish and a cuddlefish. Two bladderfish donors, After
  Zero's and Minenautica's, ship a model with no animation at all, so theirs hold a still pose.

  **The last three large species** - river prowler, warper, gasopod - take thirteen models.
  `subnautica_flow` ships geometry for all three, including a 512-pixel warper, the largest skin
  taken from any donor; `se` has Java models and animations for all three; `mcnautica` has a
  Java warper and gasopod and a five-bone river prowler in its own geometry; zoli2D's adds a
  thirty-eight-bone prowler and a gasopod. Two were waiting already: a previous pass took the
  Bedrock add-on's gasopod and river prowler ahead of the creatures, which is the first time that
  foresight has paid off. Worth recording for the next comparison: `se`'s river prowler and
  `subnautica_flow`'s measure the same to a tenth of a unit, 8.4 by 12.3 by 66.7, on rigs of
  seventy-three and twenty-one bones, so one was almost certainly drawn from the other. Both keep
  their own skin and both ship.

  **The small fish** - boomerang, holefish, reginald, eyeye - take twenty-four models from eight
  donors, the widest spread of any batch: `subnautica_flow` ships geometry for all four and
  `lostriver` for the boomerang; `se`, `mcnautica`, Minenautica's 1.13.2 build, Below Zero, After
  Zero and zoli2D keep theirs in Java. `mcnautica`'s boomerang is byte-identical to `lostriver`'s
  and is not taken twice. zoli2D's are its first models recovered from Java rather than imported
  from files, and like Below Zero's boomerang they are single still bones. `se` has no animation
  for its eyeye, and Below Zero binds `eyeye2.png` rather than `eyeye.png`.

  **The biter and the blighter** take six donors each and only five bodies
  between them, because **every donor drew one body for the two**: `subnautica_flow`'s blighter
  loads `geo/biter.geo.json`, `se`'s blighter renderer bakes `ModelBiter`, `mcnautica`'s
  `BlighterModel` is `BiterModel` to the box (and its two animation classes the same file renamed),
  Below Zero calls its class `ModelBiterBlighter`, and zoli2D's blighter renderer holds the same
  `Modelbiter`. So five biter geometries are taken - `subnautica_flow`'s as a file, the other four
  recovered from Java - and each blighter variant wears its own donor's biter body in its own
  donor's blighter skin. The 4546B pack is the exception, with separate `biter` and `blighter`
  item models, both worn on a zombie's head. `se` ships two blighter textures and its renderer
  draws `blighter2.png`; that is the one taken. The 4546B pack also carries near and distant
  sounds for both (`biter_a`-`c`, `blighter_a`-`d` and their `_distant` twins), which nothing uses
  yet, and its MythicMobs spawn tables put the biter in Grassy Plateaus and Mountains and the
  blighter in Blood Kelp.

  | Biter body | Bones | Animation | Licence |
  | --- | --- | --- | --- |
  | `biter_flow` | 6, with jaw and antenna | idle, swim, attack | Academic Free License v3.0 |
  | `biter_ember` | 6 | idle, swim, idleland | All Rights Reserved |
  | `biter_mcnautica` | 5, with a lure | move, idle, attack | MIT |
  | `biter_belowzero` | 13 | swim, sampled from its trigonometry | unrecorded |
  | `biter_zoli` | 1 | none: a still pose | All Rights Reserved |

  **The cave crawler and the blood crawler** take six donors and eleven models.
  `subnautica_flow` ships geometry for both and zoli2D for the cave crawler; `se`, `mcnautica` and
  Below Zero keep both in Java (`ModelCaveCrawler`/`ModelBloodCrawler`, `CaveCrawlerModel`/
  `BloodCrawlerModel`, and model classes nested in Below Zero's entity classes). `mcnautica`'s
  `FloorCrawler` is the hand-written behaviour reference, and it drives its rockgrub and shuttlebug
  as floor crawlers too. The 4546B map made both crawlers MythicMobs spiders disguised as players,
  with a `cave_crawler_body` or `blood_crawler_body` helmet and `_legs` in either hand, and the pack
  carries near and distant sounds and four footstep sounds (`crawler_step_a`-`c`) that nothing uses
  yet. `se` has cave crawler idle, hurt and death sounds of its own.

  **The lava lizard and the lava larva**: `subnautica_flow` ships both as files and zoli2D the
  lizard (`newlavalizard2`, beside a baby for life stages); `se` and `mcnautica` keep both in Java.
  `se`'s and `subnautica_flow`'s larvae and `se`'s lizard have glow maps; `subnautica_flow` also
  ships `lavalizardglow`/`lavalizardglow2` and a second lizard skin, `lavalizard3`, that nothing in
  its code binds. The 4546B map holds its larva and holds its lizard's body with the head worn, on
  zombies, and its pack has near, distant and `fire` sounds for the lizard. `mcnautica`'s
  `LavaLizard` and its `Latcher` are the behaviour references.

  **The boneshark and the crabsquid**: `subnautica_flow` ships both as files, the crabsquid with
  a glow map (`glowcrabsquid`, bound by its `CrabsquidLayer`); zoli2D ships `bonesharknew` and
  `crabsquid2` beside babies for life stages. `se` and `mcnautica` keep both in Java, `se`'s
  crabsquid with `crabsquidglow`. `mcnautica` has an older MCreator crabsquid beside its own; the
  one its renderer draws, `client/model/CrabsquidModel`, is the one taken. The 4546B map holds a
  boneshark body with the head worn, and wears a crabsquid top with `crabsquid_leg` in each hand;
  its top needs `glass_cyan`. `mcnautica`'s `Boneshark` (the charge) and `Crabsquid` (the pulse)
  are the behaviour references.

  **The sand shark**, P8's eighth, has three models from five donors. `subnautica_flow` is the
  only one shipping geometry, and it comes with a `hide` pose; `se` and `mcnautica` keep theirs in
  Java and recover at 60 and 5 bones. zoli2D's and Below Zero have a sand shark entity, a spawn
  egg and textures but no model of their own, so their textures have no body here to go on.

  **The crabsnake**, P8's seventh, is the first species here that could not use all four donors.
  `se` keeps it as two entities - `Modelcrabsnakehead` and `Modelcrabsnaketail` - and the head
  alone recovers as 8 bones, 6 cubes and no animation at all. It is left out rather than shipped
  as a disembodied head or stitched to its own tail at a joint we would have to invent.

  | Variant | Model | Scaled by | Licence |
  | --- | --- | --- | --- |
  | `FLOW` | `subnautica_flow`, 24 bones: eight tail segments with paired flaps, head, two fangs | 0.58 | Academic Free License v3.0 |
  | `ZOLI` | zoli2D's, 8 bones and the longest as drawn at 224 units | 0.36 | All Rights Reserved |
  | `MCNAUTICA` | `mcnautica`, 11 bones, recovered, move/idle/attack sampled | 0.90 | MIT |

  zoli2D's also ships `crabsnakenew.geo.json` and a **baby**, `crabsnakenew2baby`, which is the
  life-stage material the inventory notes for this donor. Neither is imported: the mod has no
  notion of life stages yet, and the body its animation names is the one taken.

  **The mesmer**, P8's sixth, came from the same four donors as the ampeel, in the same split:
  `subnautica_flow` and zoli2D's shipped geometry, `se` and `mcnautica` keep theirs in Java.
  `se`'s is flow's body a **third** time - identical extents, re-rigged from 21 bones to 79 -
  which makes that donor's method plain. It is also the only one with an `idlelure` animation.
  `subnautica_flow` carries more than a body here: a status-effect icon and two screen overlays
  for the hypnosis, unused so far and the obvious material if the lure ever gets a visual.

  | Variant | Model | Scaled by | Licence |
  | --- | --- | --- | --- |
  | `EMBER` | `se`, 79 bones, 95 cubes, recovered, own glow map, five animations | 0.95 | All Rights Reserved |
  | `FLOW` | `subnautica_flow`, 21 bones, 256px skin, idle/swim/aggro/attack | 0.93 | Academic Free License v3.0 |
  | `ZOLI` | zoli2D's, 13 bones, the smallest as drawn | 2.29 | All Rights Reserved |
  | `MCNAUTICA` | `mcnautica`, 9 bones, a body and four radial wings | 1.46 | MIT |

  Flow also drew the hypnosis, and both pieces are now in use: `mob_effect/mesmer.png` is the
  status-effect icon, and `screens/mesmer.png` the overlay. The second was made for the job -
  it carries its own transparency across the whole image, 29% to 57%, with no pixel either solid
  or clear - which is why it can be laid over a view at all.

  Its companion `screens/mesmered.png` (540x360) is **deliberately not imported**: an opaque
  full-screen fractal in saturated rainbow, it leaves nothing of the game visible and flickers
  hard enough to be a real hazard for a photosensitive player. A donor asset existing is not a
  reason to ship it.

  Mcnautica's is the model that showed why a render scale must not be read off a stated extent:
  it states its wings along one axis and fans them out with bone rotations, so it measures two
  units tall and draws twenty-two across. See `docs/porting-creatures.md`.

  **The ampeel**, P8's fifth and the first with reach, came from four donors: `subnautica_flow`
  and zoli2D's shipped geometry, `se` and `mcnautica` keep theirs in Java. `se`'s is flow's body
  again, re-rigged from 55 bones to 125 - the second time that donor has done this.

  | Variant | Model | Scaled by | Licence |
  | --- | --- | --- | --- |
  | `EMBER` | `se`, 125 bones, 236 cubes, recovered, own glow map | 0.76 | All Rights Reserved |
  | `FLOW` | `subnautica_flow`, 55 bones, 512px skin, a bone named `electricity` | 0.76 | Academic Free License v3.0 |
  | `ZOLI` | zoli2D's, 23 bones, eleven blocks long unscaled | 0.46 | All Rights Reserved |
  | `MCNAUTICA` | `mcnautica`, 7 bones over 51 cubes, recovered | 1.10 | MIT |

  Half of them had no model file. Their donors keep models in Java, which is how most donor
  material is kept and why the geometry survey finds so little: Subnautica Ember has 143
  creatures and not one geometry file. `scripts/convert-java-model.py` recovers them at their
  original cube dimensions for texture mapping. The renderer draws Minenautica's Peeper at half
  scale and Ember's Arctic Peeper at 1.2, matching their donor renderers.

  Three deliberate omissions. `mcnautica`'s peeper is byte-identical to `lostriver`'s, down to
  the md5 of model and texture. Minenautica's 1.7.10 build is the same fish with its pivots
  moved. And zoli2D's older peeper texture has no model anywhere, so there is nothing to show it
  on. The 4546B resource pack's peeper was in that list too, until its picture was cut into a
  model of its own - see below.

  Licence is not a filter on what gets imported - the choice is made by looking, and a model left
  out cannot be looked at - but it is recorded here on every row, because it decides nothing
  privately and everything on the day any of this is published.

- **Licences, for the record** (irrelevant privately, decisive if this is ever published):
  MIT — `lostriver`, `mcnautica`, `CrashfishMod`, `nauticality`, `oxygen-critical`,
  `Descent into Silence`. GPLv3 — `FabricatedMod`. CC BY-NC-SA 3.0 — `the_reaper_leviathan`.
  **Academic Free License v3.0 — `subnautica_flow`** (author "Pyro"), which holds the best model
  for about a hundred creatures: permissive, attribution required.
  **All Rights Reserved — `zoli2D's Subnautica`, `se` (Subnautica Ember) and `minenautica_1.19,5`.**
  Nothing may be taken from those, which matters twice over: `zoli2D` is the only donor modelling
  life stages, and `se` is the largest asset trove in the inventory. `beyond_the_ocean`, which
  holds the most entity textures of any donor at 309, declares "Not specified", which is a
  declared non-answer and has to be settled with its author before anything is taken.

  Most of this was read out of the archives themselves rather than looked up:
  `scripts/survey-donor-models.py` takes the `license` field from each mod's own `mods.toml` or
  `fabric.mod.json`, and every one of the 37 archives declares something. The list above was
  short not because the licences were unknown but because nobody had opened the file.
  All Rights Reserved — `se`, `BetterDiving`, `zoli2D`, `minenautica_1.19`.
  Unspecified — most of the rest.

## 9. Precise contents

For what each archive holds **by name** — every mob, biome, item, status effect, keybind, model and
sound — see `../../Resources/Inhalt-der-Resources.md`. This document carries the judgement and the
quantities; that one carries the names.

## 10. Where to start

1. **`lostriver` and `mcnautica`** — read both in full. They are the only hand-written,
   MIT-licensed, modern-platform donors, and `mcnautica`'s package layout is a ready blueprint.
2. **`beyond_the_ocean`** — harvest, do not read. It is on our exact platform, so its worldgen
   and registry JSON transfers with namespace edits alone.
3. **`se`** — **blocked, not a source.** Subnautica Ember declares All Rights Reserved in its own
   `mods.toml` (author `Pyro_Os`), so its 270 entity textures, 218 sounds and 52 biomes cannot be
   taken however convenient they are. It also has no geometry data at all: its 143 mobs are 231
   compiled MCreator model classes, which AGENTS.md already treats as a behaviour reference. The
   1 GB cutscene question answers itself — 3 100 of its PNGs are video frames for the Aurora and
   Neptune sequences, and none of it is ours to use.
4. **`BetterDiving` source** — port the oxygen capability to NeoForge data attachments.
5. **`All Files.zip`** — extract the PDA/HUD/vignette art; it fills our biggest art gap.
6. **`SubnauticaAfterZero.zip`** — keep as the Distant Horizons regression world.
7. **`VentGardenWorld Download.zip`** — open it first of the new builds. It is on 1.21.1, so it
   is the one archive where `/structure save` goes straight into our resources with no
   conversion, and it proves the pipeline before the 1.12.2 builds need WorldEdit.
8. **`Modular bases 4.1.3` and `mercury-ii`** — read the signs before designing base blocks or
   wreck interiors. Between them they list which modules a base needs and how a ship interior is
   laid out and labelled.
9. **`diving-datapack`** — compare its numbers against `SubnauticaConfig` before tuning pressure
   and oxygen ourselves.
10. **`minenautica-1.0.0.jar`** — before porting any further creature, decide whether to write a
    `.gmdl`/`.ganm` converter. Its 52 meshes are the game's own, animated, and cover every
    leviathan the other donors model badly. Its `terrain.bin` is the reference to check the
    Crater's layout against.

## What the 4546B pack is worth, folder by folder

`All Files.zip` is a Subnautica map for vanilla Minecraft with its resource pack: 4,305 pack
files and 309 project files. It was surveyed once, properly, because the answer is different for
every folder and guessing wrong wastes a day either way. Licence unrecorded.

### The creatures are items worn by disguised mobs

65 files under `models/creatures/` cover 54 animals, a wider roster than any mod donor. None of
them is entity geometry, and none is converted into any: the thirteen the mod uses so far are drawn
as items on a posed humanoid, the way the map drew them - see `DressedRenderer` and the peeper below.

- **They are vanilla item models**, `{textures, elements, display}`, and no CIT is involved: each
  creature is an unbreakable diamond pickaxe with its own damage value, and
  `models/item/diamond_pickaxe.json` picks the model by vanilla's damage overrides. The CIT files
  serve the databank, fabricator, lockers and HUD, not the creatures. The creatures in that map
  are items on display, not entities.
- **Not one has a bone, but most come in parts.** All 65 are a flat element list with no groups.
  The motion in the map's showcase is not in the files: `Project Files/plugins/MythicMobs`
  spawns a Guardian for its swimming AI, LibsDisguises shows it as a zombie, skeleton, giant or
  player, and the creature is the items that mob wears and holds. The reaper is a giant holding
  `reaper_head` in its main hand and `reaper_body` in its off hand; a peeper is a skeleton
  wearing `peeper` as a helmet. What moves is the vanilla arm swing and head turn, so the
  `_head`/`_body`/`_legs` split amounts to a two- or three-bone rig, rigid within each part.
- **The small fish are flat pictures.** Peeper, bladderfish, boomerang, holefish, hoopfish,
  spinefish, oculus and magmarang are one zero-thickness quad each. The peeper has been cut into
  four bones by `scripts/cut-sprite-model.py` as a proof of concept, and swims in the mod beside
  the other peepers. The bladderfish, boomerang and holefish are drawn as the cards they are,
  through `DressedRenderer`, with the picture mirrored onto the back. Its wearer's head turn is mirrored too, by `HostRig`, so the motion the map
  had is kept and the swim is added to it.
- **Each pulls up to ten textures**, 4.5 on average, one per face group, where Bedrock geometry
  allows one. Converting even a static one means atlasing those and recomputing 11,214 face UVs,
  which is why they are not converted: as item models they take their textures from the block
  atlas, where `assets/minecraft/atlases/blocks.json` adds the `creature_4546b` folder.

### The blocks and items mostly are usable

The same format that disqualifies the creatures is the right one for blocks and items, and the
budget turns out to be fine for most of them - which is the opposite of what the creature folder
suggests:

| Folder | Files | At a vanilla budget (1-8 elements) | Workable (9-50) | Heavy (51-500) | Props (500+) |
| --- | --- | --- | --- | --- | --- |
| `models/block` | 218 | 103 | 83 | 21 | 11 |
| `models/item` | 234 | 186 | 22 | 6 | 20 |

So 186 of 218 block models and 208 of 234 item models are usable as they stand. The heavy tail is
map scenery - `nuclearreactor` and `watermachine` at 7,156 elements, `gravsphere` at 9,938,
`exosuit` at 8,981 - built to be looked at once in a hand-made world, not placed. Note that the
pack hijacks vanilla blocks as stand-ins, so `orange_glazed_terracotta` is a 9,499-element prop
rather than a block.

Names are Subnautica throughout: `acid_mushroom`, `alien_beacon`, `alien_container`,
`alien_gate`, `aurora_panel`, `aurora_power_cell`, `alien_gateway`.

### The flora is the best of it

**196 files, 185 textures, and 68 of them are emissive twins** - `optifine/emissive.properties`
says `suffix.emissive=_e` outright, so `bloodgrass` and `bloodgrass_e` are a plant and its glow.
Glowing flora is most of what a Subnautica reef looks like at depth. The names are the real
roster: acid mushroom, bloodgrass, blood kelp a/b/c, blue palm, brain coral, bulbo leaf, cave
bush, coral a-e, coral plate, **coral tubes**, cradle, crag field seaplant, creepvine a/b/c.

`coraltubes` matters beyond flora: it is where a crashfish hides, and P8 recorded the ambush as
unbuildable for want of one. The material is here - `textures/flora/coraltubes.png`,
`models/item/coraltubes.json` and a WorldEdit schematic.

### The PDA and HUD are artwork, not models

114 PDA models and 305 HUD models have **exactly one element each** - a flat quad showing a
texture, which is how Optifine draws a 2D overlay. The models are worth nothing and the art
behind them is worth a great deal: **225 PDA textures, 113 of them 1024x1024**, plus the HUD
stripes and 21 vignette textures. That is the interface P11 has to draw and P4's fabricator
screens have to look like.

### Base pieces as schematics

`Project Files/` carries the map's server, and with it **43 WorldEdit schematics** of Subnautica
base parts: moonpool, multipurpose room, observatory, corridor, glass corridor, scanner room,
fabricator, bioreactor, thermal reactor, nuclear reactor, mobile vehicle bay, escape platform,
communications relay, and furniture down to the vending machine and the coffee machine. A
schematic is a block palette with positions and converts to a structure template. There are also
120 region files - the map itself.

### Sounds

**183 creature sounds, 78 of them distant versions**, and another 161 under `custom`, `vehicles`,
`entity`, `ai`, `liquid` and `ambient`. The near/far pairs are the ready-made attenuation scheme
P8's done-when list asks for, covering crashfish (including `crashfish_boom`), reaper, stalker
and bleeder.

### What cannot come across

The 735 CIT and 554 CTM property files are Optifine's, and nothing reads them here. They are
still worth keeping as documentation: they record which textures belong to one connected set and
which item a texture stands in for.
