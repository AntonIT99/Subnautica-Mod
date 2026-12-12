# Playing

A short guide for players. What the mod adds, how it is meant to be played, and how to use the
things it gives you. Numbers are the defaults; a server can change all of them.

## What this is

A survival ocean. The mod adds its own dimension — a sea a thousand blocks deep — where your
breath is limited, depth costs air, and the things living down there are not all harmless. Your
Overworld is left exactly as it was: nothing generates there, nothing spawns there, and nothing
changes until you choose to go.

## Getting there

You build a gateway.

1. Craft **Precursor Gateway Frames**: eight copper ingots around one amethyst shard, three at a
   time. A gateway needs ten.
2. Build a frame like a nether portal — a rectangle at least two wide and three tall on the
   inside. Corners may be left out.
3. **Pour a bucket of water into the opening.** Where a nether portal is lit with fire, this one
   is filled with water.

Step through. The same gateway brings you back, and if you arrive somewhere without one, a
gateway is built around you so you are never stranded.

## Staying alive

Your air is your own, not the vanilla bubble bar.

- A lungful lasts **45 seconds** at the surface, and refills quickly in breathable air.
- Below **20 blocks** under the surface, every further **4 blocks** costs an extra unit of air
  per second. Deep water drains you faster than shallow water.
- Running out hurts you at **2 points a second** until you breathe again.
- Below **200 blocks**, pressure itself starts to hurt — **1 point a second** — unless your gear
  says otherwise.
- **Respiration** on a helmet raises your capacity rather than skipping ticks, so the bar stays
  honest.

## Gear

| Item | What it does |
| --- | --- |
| Diving mask | Worn on the head. Moves your safe depth from 20 blocks to 40. |
| Rebreather | Worn on the head. Moves it to 60. The same idea, further down. |
| Oxygen tank | Carried. Hands air to your lungs in gulps as you need it, and refills in air. |
| Seaglide | Hold use underwater and it pulls you where you are looking. Runs on charge. |
| Scanner | Point at something and hold use. Fills in your databank. |
| Battery, power cell | Charge for the tools above. A power cell holds more. |

A tank that runs dry hands over to a charged spare automatically, if you carry one.

## The PDA

Press **P** to open the databank. It holds what you have scanned: creatures, plants, blocks, and
the fragments of things you have not built yet. Scanning the same target repeatedly completes an
entry, and some entries unlock what you can make.

## The fabricator

Place one and use it. It crafts the mod's own materials and equipment from what you bring up —
titanium, copper, silver, gold, lead, diamond, lithium — mined out of the outcrops that lie on
the seafloor. It is a separate recipe book from the crafting table, and JEI shows it if you have
JEI.

## What lives down there

Seven species so far, in the order you will wish you had met them:

| | |
| --- | --- |
| **Peeper** | Harmless. Flees. |
| **Bleeder** | Bites for 2. Annoying rather than dangerous. |
| **Crashfish** | Detonates on contact. Stays near where it lives, so you can swim around it. |
| **Stalker** | Hunts you and bites for 4. Fifty health; not a fight you pick lightly. |
| **Ampeel** | Bites for 5, and every four seconds discharges through the water — everything living within six blocks takes 3. Backing away does not help; leaving the water does. |
| **Crabsnake** | Big, armoured, and tied to one place. It will not follow you home — swim forty blocks from where it lives and it forgets you. Hurt it enough and it breaks off on its own, so you rarely have to kill one. |
| **Mesmer** | Does not chase. It catches your eye from sixteen blocks and pulls you in, slowly, while your head swims and the screen clouds over. **Look away and it loses its hold** — the screen clearing is how you know it worked. |

Hunters live in the kelp forest and the grand reef. The safe shallows are safe.

## If you only want the creatures

You do not have to go anywhere. Every creature has a spawn egg for every donor model it has —
twenty-eight in all — and they work in any world. Build no gateway, and the mod stays out of
your way entirely.

## How big things are

One block is one metre, so the creatures are the size the game says they are. A peeper is half a
metre and a bleeder a quarter; a stalker is four metres and will fill your view; an ampeel is
fifteen and a crabsnake twenty-five. Individuals vary by about a sixth either way, so the one
coming at you may be a little bigger than the last.

## Settings worth knowing

In `config/subnautica-client.toml`, which is yours alone and changes nothing for anyone else:

- `[presentation]` — the look: our water colour, the depth darkening, the fog, the camera roll,
  the oxygen bars and vignette, and `hypnosis_overlay`, the clouding a mesmer puts on your screen.
  Turn any of them off and the rest stays. The mesmer still holds you and looking away still frees
  you; you just lose the hint.

In `config/subnautica-server.toml`:

- `[creatures]` — which models naturally spawning creatures wear, one list per species. Name
  several and each spawn picks one of them.
- `[survival]` — every number above.
- `[dimensions]` — switch a mod dimension off entirely, which also closes the way to it.
- `[other_dimensions]` — opt the Overworld into any of the mod's generation or rules. **All off
  by default**, which is what keeps your world your own.

`config/subnautica-client.toml` holds what only affects your own screen.
