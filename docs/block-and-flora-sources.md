# Where the blocks and the flora come from

A summary, not the record. The record is the import scripts: every borrowed model and texture is
a row in one of them, so the assets and their provenance cannot drift apart. When this page and a
script disagree, the script is right and this page is stale.

| Script | What it is the record for |
| --- | --- |
| `scripts/import-donor-flora.py` | every plant, the seabed and land blocks, and the giant growths |
| `scripts/import-donor-model.py` (`BLOCK_IMPORTS`) | the precursor gateway, and the mesmer's hypnosis screen |
| `scripts/import-donor-ores.py` | the twelve outcrops and deposits |
| `scripts/make-item-textures.py` | what is drawn here: volcanic rock, the fabricator, the Bulb Bush |
| `scripts/import-donor-item-textures.py` | equipment icons (not blocks; see `docs/equipment.md`) |

Creatures have their own page, `docs/donor-models.md`. Licences as the donors declare them are in
`docs/resource-inventory.md`.

## The sources

| Source | Archive | Licence | Lands in |
| --- | --- | --- | --- |
| The 4546B resource pack | `Resource Packs and Maps/All Files.zip` | unrecorded | `textures/block/flora/`, `textures/block/blocks/` |
| Subnautica Ember | `Mods/se-1.3.2-neoforge-1.21.8.jar` | All Rights Reserved | `textures/block/se/` |
| mcnautica | `Mods/mcnautica-1.0.0-neoforge-26.3.jar` | MIT | `textures/block/`, `textures/block/ore/` |
| Descent into Silence | `Mods/Descent into Silence-1.0.0.jar` | not specified | `textures/block/ore/` |
| Drawn here | `scripts/make-item-textures.py` | ours | `textures/block/` |

The folders are kept apart on purpose: where a PNG sits says which donor it came from.

## Flora from the 4546B pack — 39 plants

The pack's models are ordinary block models that OptiFine hung on vanilla blocks, which is why the
donor file names look wrong (`beacon.json` is a creepvine's crown). Glow came as a second texture,
`<name>_e`; the import turns it into a full-brightness overlay or, where the base is a one-pixel
placeholder, into the texture itself.

**In the sea:** Creepvine (`kelp_frond`, tall), Writhing Weed (`ribbon_weed`), Acid Mushroom,
Blood Grass, Bloodvine (tall), Blue Palm, Brain Coral, Cave Bush, Coral Shell Plate, Table Coral,
Deep Shroom, Eye Stalk, Furled Papyrus, Gabe's Feather, Gel Sack, Ghost Weed, Jellyshroom,
Pygmy Fan, Purple Pinecone, Redwort, Regress Shell, Rouge Cradle, Sea Crown, Spotted Dockleaf,
Spotted Reeds, Sulfur Plant, Tree Leech, Veined Nettle, Violet Beau, Grub Basket.

**On land:** Speckled Rattler, Voxel Shrub, Ming Plant, Fern Palm, Jaffa Cup, Lantern Tree,
Marblemelon Plant, Bulbo Tree, Pink Cap.

`kelp_frond`, `ribbon_weed` and `acid_mushroom` were first drawn by the mod and now wear the
pack's models; their ids stayed because saved worlds store blocks by id. `textures/block/blocks/`
(`darksand`, `invisible`) is the pack's too, pulled in by two of these models.

## Flora and terrain from Subnautica Ember — 13 plants, 9 blocks

Ember's models are Blockbench files hung as parents under `se:custom/`; the import flattens each
into one model of ours. It fills what the 4546B pack does not have.

**Plants:** Anchor Pods (tall), Bloodroot (tall), Brine Lily, Crab Claw Kelp, Spiked Horn Grass,
Tiger Plant, Jordi's Tung, Pyrocoral, Membrain Tree, Earthen Coral Tubes, Green Table Coral,
Drooping Stingers (hanging), Giant Cove Tree Tendril (hanging; the name is ours).

**Ground and giant growths:** Safe Shallows Sand, Grassy Plateaus Sand, Grassy Plateaus Rock,
Kelp Moss, Tree Mushroom Stem, Tree Mushroom, Giant Coral Tubes, Giant Cove Tree, Cove Tree Gel
Sack. The game names none of the ground, so those names are ours.

All Rights Reserved: it decides nothing while the mod is private, and has to be settled before it
is not.

## From mcnautica

| Block | Donor texture |
| --- | --- |
| `precursor_gateway_frame` | `precursor_alloy.png` |
| `precursor_gateway` | `precursor_portal.png`, animated, 32 frames |

Both halves from one donor, so they match and carry one licence (MIT).

Also from mcnautica: the models of Sandstone and Shale Outcrop and of the Quartz, Salt, Magnetite,
Ruby, Nickel Ore, Crystalline Sulfur, Kyanite, Uraninite Crystal and Metal Salvage deposits. The
Limestone Outcrop is Descent into Silence's, whose boulder is nearer the game's than mcnautica's
yellow mound.

## Drawn here

No donor draws these the way the mod needs them, so `make-item-textures.py` draws them from maps
and palettes in code:

- **Rock:** Volcanic Rock, Molten Rock.
- **Fabricator** — the block's face and its screen.
- **Bulb Bush** (`glow_bulb`) — the 4546B pack has a model but has lost its texture.

The lit flare (`lit_flare`) is vanilla's torch model wearing the flare's item icon, which comes
from Ember (see `import-donor-item-textures.py`).

## Checking it

```
python scripts/import-donor-flora.py --check
python scripts/import-donor-ores.py --check
```

say whether every shipped flora and ore texture still matches its donor byte for byte. What is not here
yet, and why, is in `docs/roadmap.md` under P7's flora.
