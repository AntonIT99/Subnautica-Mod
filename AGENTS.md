# Agent instructions

## What this project is

A private NeoForge **1.21.1** mod recreating Subnautica, Below Zero and Subnautica 2 content in
Minecraft, built by reusing assets and code from the donor mods, resource packs and maps in
`../Resources`. It must stay compatible with **Distant Horizons**, **Sodium/Iris** and shader packs.

## What to work on

**`docs/roadmap.md` is the plan.** It sequences the whole mod into phases P0–P14, each with a
status, explicit dependencies and a done-when list. Take the lowest-numbered phase that is
`not started` and whose blockers are `done`; when you finish one, update its status and its
hand-off note in that file.

The order there is deliberate and explains itself — in particular why the rendering foundation (P2)
comes before every biome and creature phase. Do not reorder it to reach something visible sooner.

## Where the facts are

- `docs/implemented.md` — what the mod already does, thematically. Read it first to get your
  bearings, and update the section you touched in the same commit.
- `README.md` — the commands, the run configurations, the shader setup.
- `docs/roadmap.md` — what to build next, in what order, with which donors.
- `docs/configuration.md` — which setting belongs to the server and which to the player, what it
  defaults to, and the three setups the mod has to support. Read it before adding a setting.
- `docs/resource-inventory.md` — what the donor material is worth, with quantities and licences.
- `docs/equipment.md` — the gear a diver wears and carries: the canon set of all three games, what
  is built against it, what each missing piece is blocked on, and where every icon and sound came
  from. Read it before adding a piece of equipment, and keep its tables in step.
- `docs/block-and-flora-sources.md` — which donor every block and plant model and texture came
  from, summarised from the import scripts that are the record. Keep it in step when adding one.
- `docs/porting-creatures.md` — how to get a creature out of a donor and into the mod, and the
  faults that cost a day each. Read it before porting one.
- `../Resources/Inhalt-der-Resources.md` — what each donor file contains **by name**: every mob,
  biome, item, status effect, keybind, model and sound.

Read the inventory before reaching for any donor asset: it records, per archive, what is actually
inside and whether it ports.

## The wiki is the reference for the games

Check a creature's, item's or biome's behaviour, figures and habitat against
`subnautica.fandom.com` before building it, and correct a donor by it. Donors misremember: the
blighter was first built as a pack hunter from the donors' shared model, and the wiki says it hunts
alone.

- **Look in the local copy first.** `../Resources/Wiki/articles/<Title>.wiki` holds every
  article's wikitext, infobox figures included, with `templates/`, `categories/` and
  `redirects.tsv` beside it, so `grep -l` across `articles/` finds every page on a subject.
  `python scripts/import-fandom-dump.py` rebuilds it from the wiki's own database dump, which S3
  serves without the block below.
- **Read the live article in the in-app browser** (`preview_start` with its URL, then
  `get_page_text`) for anything newer than the copy. The dump is regenerated only when a wiki
  administrator asks, and `Special:Statistics` shows its date: 2026-04-03 when this was written,
  before most of Subnautica 2 was documented, so that game is nearly absent from the copy. Fandom
  answers every scripted fetch with HTTP 402 - `WebFetch`, `curl`, `api.php` and `?action=raw`
  alike - so the browser is the only live route.
- **Subnautica 2 has a wiki of its own**, `subnautica2.fandom.com`, since its Early Access release;
  the main wiki's articles on it are redirects there.

## Non-negotiables

1. **Optional mods are accessed only behind a presence check.** Use
   `com.subnautica.compat.OptionalMods`, then enter a dedicated class that holds the references.
   Never let a missing mod cause `NoClassDefFoundError` on a common path.
2. **Rendering mixins are a last resort.** Anything touching water, fog, the camera or the HUD
   must be tried against Sodium, Iris and Distant Horizons before it lands. Prefer a NeoForge
   event or a published API. If a mixin is unavoidable, say in its javadoc which of the three were
   tested and how.
3. **Client-only code stays behind `Dist.CLIENT`.** The jar must keep loading on a dedicated server.
4. **Every access-transformer line gets a comment explaining why.** Remove entries that fall out
   of use; each one is a compatibility risk.
5. **Pinned versions stay pinned.** Platform and dependency versions live in `gradle.properties`
   only. Do not hardcode a version in `build.gradle` or in a script.
6. **Keep the Overworld unchanged by default.** Confine custom terrain generation to configurable
   mod dimensions. Require separate Overworld opt-ins for natural mob spawns, plants, structures and
   other generated content. Players choose when to enter a mod dimension, where its gameplay
   features are on by default. Prefer mechanics tied to using or equipping items. Give every
   automatic gameplay rule a server-side off switch per dimension. `docs/configuration.md` holds
   the ownership and the defaults; `com.subnautica.config.FeatureSettings` is the only place that
   decides whether an automatic rule applies, so ask it instead of reading the config, and add a
   category to `Feature` rather than a loose boolean.
7. **Use Subnautica 2 as the preferred quality-of-life reference.** Adapt conveniences to
   Minecraft's controls and multiplayer, and keep the project's feature settings selectable.

## Before you finish a change

```powershell
./gradlew build
```

Do not pipe a Gradle run through `head`: SonarLint prints a long rule explanation for a finding,
`head` closes the pipe after its lines, and Gradle then blocks forever on the write — a build that
takes six seconds can look like a ten-minute hang. Redirect to a file and search the file.

`build` runs SonarLint as part of `check`, but `build.gradle` sets `ignoreFailures = true` for
those tasks, so **no finding fails the build at any severity** — not even one printed as `ERROR:`.
Read the output, and match the prefix SonarLint actually prints, which is `WARNING:` and not
`WARN:`: `./gradlew build > build.log 2>&1; grep -E "^(ERROR|WARNING): \[" build.log`. Searching
for `WARN:` finds nothing and looks like a clean run - 13 findings had accumulated behind that
mistake before it was noticed.

`build` does not check formatting either, so run `./gradlew spotlessApply` before you finish. Deprecation
details, which matter because NeoForge replaces vanilla methods, come from
`./gradlew compileJava --rerun-tasks -Pdeprecation`.

Every client run already has Sodium and Iris, and `./gradlew installShaderPacks` puts a pinned set
of 22 packs in `run/shaderpacks`, so a rendering change can be checked under real shaders straight
away — no flag needed. If the change touches rendering, water, fog or the HUD, check
it three ways: under a shader pack, with `-PwithoutIris` for vanilla rendering, and with
`-PwithDistantHorizons` for the LOD path.

## Conventions

- Java 21. Allman braces, as the Spotless Eclipse config enforces. Run `./gradlew spotlessApply`.
- Mod id and asset namespace: `subnautica`. Package root: `com.subnautica`.
- Use `Subnautica.id(path)` instead of building a `ResourceLocation` by hand.
- Registries are `DeferredRegister` holders in `com.subnautica.registry`, registered from the mod
  constructor.
- Use the creature's in-game Subnautica name as its entity display name, such as `Peeper`. Name
  each egg `Creature Spawn Egg (Origin Mod)`, using the actual creature variant's name and the
  donor mod's readable name, as in `Arctic Peeper Spawn Egg (Subnautica Ember)`.
- **Standardised names, as far as possible.** Every name a player sees - item, block, creature,
  biome, status effect, databank entry - is the in-game one, spelled as the game spells it: from
  Subnautica, else Below Zero, else Subnautica 2, so `Standard O₂ Tank` and not `Oxygen Tank`. A
  donor's name is not canon; donors misname things, so check it against the game. Only something
  none of the three games has gets a name of ours, and the doc for its area says so
  (`docs/equipment.md` for gear). Registry ids stay as they are; renaming one breaks every saved
  world that holds it.
- Comments explain **why**, not what. A comment that restates the code is noise.

## Reusing donor material

- **Equipment icons and sounds are declared, not copied by hand.**
  `scripts/import-donor-item-textures.py` and `scripts/import-donor-sounds.py` hold one row per
  file: our name, the donor archive, the path inside it and the licence. Add a row and re-run the
  script; both take `--check`, which says whether a shipped file still matches its donor.
  `make-item-textures.py` draws the materials and the terrain and must not draw gear again - the
  two write to the same directory and the last one run would win.
- **Take an existing model or texture rather than building one.** `docs/donor-models.md` compares
  all 180 donor geometries by creature — bones, cubes, texture size, glow map, animations and
  licence — so the choice is a lookup, not a guess. Build something new only when no donor covers
  the object usefully, and say in the commit why. Regenerate the comparison with
  `python scripts/survey-donor-models.py` after adding a donor.
- **Import every variant, whatever its licence, and compare them in a running client.** The choice
  is made by looking; a model left out of the comparison cannot be looked at. Record the licence on
  the import row regardless: it decides nothing while this is private and everything if it is ever
  published. `scripts/import-donor-model.py` is where imports are declared.
- **A donor that ships no `.geo.json` may still have its model.** Most keep it in Java - a class
  per creature, built from boxes - which is why `docs/donor-models.md` finds geometry in so few
  archives. `scripts/convert-java-model.py` recovers those, reading the donor's source where its
  tree has one and the compiled class otherwise. Declare each conversion as a row in that script.
  Never put a donor's texture on another donor's body: a texture is drawn against one UV layout
  and is nonsense on any other. `docs/porting-creatures.md` has the rest, including the three
  faults that each render a wrong model rather than failing.
- Bones decide whether a model is usable. A geometry with one bone cannot move, however good its
  texture or its licence; 5 of `mcnautica`'s 18 are like that, against 3 of `subnautica_flow`'s 105.
- Check `docs/resource-inventory.md` first; it says which jars load natively on 1.21.1 (only four)
  and which are asset-only donors.
- Remap namespaces when copying assets. The inventory lists every namespace in use.
- Most donor code is MCreator-generated and verbose. Treat it as a behaviour reference, not as
  code to lift. The hand-written donors worth reading are `lostriver`, `mcnautica`, and the two
  source trees under `../Resources/Mods Source Code`.
- Record where anything substantial came from, so attribution stays possible if this ever leaves
  private use. Licences are listed in the inventory.

## Development tools

`tools/spark` and `tools/minecraft-mcp` are optional Node bridges registered in `.mcp.json`.
Install with `scripts/setup-spark.ps1` / `scripts/setup-minecraft-mcp.ps1`. Use spark to measure
performance against Distant Horizons and shaders, and `runClientMcp` plus the minecraft bridge to
drive and screenshot a live client when a change has to be checked visually.
