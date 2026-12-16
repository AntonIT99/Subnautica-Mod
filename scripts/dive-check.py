#!/usr/bin/env python3
"""Check P1 in a disposable single-player world. Start with gradlew runClientBridge."""

from __future__ import annotations

import json
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

BRIDGE = "http://127.0.0.1:9876"
WORLD = "subnautica-p1-dive-fixture"
OVERWORLD = "minecraft:overworld"
CRATER = "subnautica:crater"
Z = 8


def bridge(route: str, **params):
    query = urllib.parse.urlencode(params)
    method = "GET" if route in {"health", "state"} else "POST"
    request = urllib.request.Request(f"{BRIDGE}/{route}?{query}", method=method)
    with urllib.request.urlopen(request, timeout=220) as response:
        return json.load(response)


def command(text: str):
    bridge("command", command=text)


def wait(ticks: int):
    bridge("wait", ticks=ticks, timeoutMillis=max(ticks * 200, 10_000))


def state():
    snapshot = bridge("state", sources="subnautica")
    source = snapshot["sources"]["subnautica"]
    return source, snapshot["player"]


def check(condition, name: str, measured):
    if not condition:
        raise AssertionError(f"{name}: {measured}")
    print(f"PASS  {name}: {measured}", flush=True)


def until(condition, name: str, attempts: int = 40):
    for _ in range(attempts):
        snapshot = state()
        if condition(*snapshot):
            return snapshot
        wait(10)
    raise AssertionError(f"{name}: last state was {snapshot}")


def open_world():
    bridge("world", name=WORLD, preset="flat", seed=4546, gamemode="survival", cheats="true", difficulty="peaceful")
    return until(lambda source, player: source["inWorld"], "player loaded")


def teleport(dimension: str, x: int, y: int, underwater: bool):
    command(f"execute in {dimension} run tp @s {x + 0.5} {y} {Z + 0.5} 0 0")
    until(
        lambda source, player: source.get("dimension") == dimension
        and abs(player["position"][0] - x - 0.5) < 0.1
        and abs(player["position"][1] - y) < 3
        and player["fluid"]["underWater"] == underwater,
        f"arrived at {'wet' if underwater else 'dry'} fixture in {dimension}",
        attempts=100,
    )


def chamber(x: int, floor: int, wet: bool):
    command(f"fill {x-2} {floor} {Z-2} {x+2} {floor+4} {Z+2} glass")
    command(f"fill {x-2} {floor} {Z-2} {x+2} {floor} {Z+2} sea_lantern")
    command(f"fill {x-1} {floor+1} {Z-1} {x+1} {floor+3} {Z+1} {'water' if wet else 'air'}")


def vanilla_air():
    command("execute in minecraft:overworld run forceload add 8 8 24 8")
    command("execute in minecraft:overworld run tp @s 12.5 118 8.5")
    until(lambda source, player: source.get("dimension") == OVERWORLD, "Overworld loaded")
    chamber(12, 110, False)
    chamber(20, 110, True)
    command("gamerule naturalRegeneration false")
    command("gamerule doMobSpawning false")
    command("gamerule keepInventory true")
    command("gamerule doImmediateRespawn true")
    command("item replace entity @s armor.chest with air")
    command("item replace entity @s hotbar.8 with air")
    teleport(OVERWORLD, 12, 111, False)
    command("spawnpoint @s 12 111 8")
    command("effect give @s minecraft:instant_health 1 4 true")
    command("gamemode survival")
    wait(20)

    teleport(OVERWORLD, 20, 111, True)
    wait(50)
    source, player = state()
    oxygen = source["oxygen"]
    check(not oxygen["customOxygen"] and not oxygen["ambientPressure"] and 0 < oxygen["vanillaAir"] < 280,
          "default Overworld uses vanilla air with pressure off", oxygen)
    drowned, player = until(lambda source, player: player["health"] < 20, "vanilla drowning occurs", attempts=40)
    check(drowned["oxygen"]["breath"] == oxygen["breath"], "vanilla drowning leaves custom breath alone", player["health"])

    teleport(OVERWORLD, 12, 111, False)
    command("effect give @s minecraft:instant_health 1 4 true")
    command("item replace entity @s armor.chest with subnautica:oxygen_tank[subnautica:oxygen_charge=600]")
    until(lambda source, player: source["oxygen"]["vanillaAir"] >= 299, "vanilla air recovered")
    teleport(OVERWORLD, 20, 111, True)
    wait(60)
    oxygen = state()[0]["oxygen"]
    check(0 < oxygen["vanillaAir"] < 280 and oxygen["tankCharge"] == 600, "vanilla tank stays full while personal air remains", oxygen)
    source, player = until(lambda source, player: source["oxygen"]["tankCharge"] < 600, "vanilla tank hands over")
    check(player["health"] == 20 and source["oxygen"]["vanillaAir"] > 0, "vanilla tank extends the dive before damage", source["oxygen"])
    command("item replace entity @s armor.chest with air")


def crater_pressure():
    command("gamemode creative")
    command("execute in subnautica:crater run tp @s 12.5 70 8.5")
    until(lambda source, player: source.get("dimension") == CRATER, "Crater loaded")
    wait(30)
    chamber(12, -160, False)
    chamber(20, -160, True)
    chamber(20, -105, True)
    chamber(12, 53, True)
    chamber(20, 53, False)
    teleport(CRATER, 12, -159, False)
    command("gamemode survival")
    wait(50)
    source, player = state()
    check(source["oxygen"]["customOxygen"] and source["oxygen"]["ambientPressure"], "Crater enables custom oxygen and pressure", source["oxygen"])
    check(source["water"]["eyeDepth"] > source["tuning"]["pressureSafeDepth"] and player["health"] == 20,
          "a dry pocket is safe below the configured pressure threshold", source["water"]["eyeDepth"])

    # Keep a slow client from mixing drowning with the pressure being measured.
    command("effect give @s minecraft:water_breathing 60 0 true")
    teleport(CRATER, 20, -159, True)
    wait(50)
    source, player = state()
    oxygen = source["oxygen"]
    check(source["water"]["eyeDepth"] > source["tuning"]["pressureSafeDepth"]
          and 0 < player["health"] < 20 and oxygen["breath"] > 0 and oxygen["vanillaAir"] >= 298,
          "deep water deals pressure damage while both air systems still have breath",
          f"health={player['health']} custom breath={oxygen['breath']:.0f} vanilla air={oxygen['vanillaAir']}")
    teleport(CRATER, 12, -159, False)
    command("effect clear @s minecraft:water_breathing")
    return source["water"]


def custom_reserve():
    command("effect give @s minecraft:instant_health 1 4 true")
    teleport(CRATER, 20, 54, False)
    until(lambda source, player: source["oxygen"]["breath"] >= source["oxygen"]["capacity"], "custom breath recovered")
    teleport(CRATER, 20, -104, True)
    prior = bridge("action", name="set_oxygen_vignette", enabled="true")["result"]["previous"]
    try:
        for percentage in (26, 12):
            source, player = until(
                lambda source, player: source["oxygen"]["breath"] <= source["oxygen"]["capacity"] * percentage / 100,
                f"reached {percentage}% personal breath",
            )
            check(0 < source["oxygen"]["breath"] and player["health"] == 20,
                  "low-air sample taken before drowning", bridge("screenshot", name=f"p1-vignette-{percentage}.png")["file"])
        bridge("action", name="set_oxygen_vignette", enabled="false")
        wait(2)
        print(bridge("screenshot", name="p1-vignette-disabled.png")["file"], flush=True)
    finally:
        bridge("action", name="set_oxygen_vignette", enabled=str(prior).lower())
    command("item replace entity @s armor.chest with subnautica:oxygen_tank[subnautica:oxygen_charge=600]")
    source, player = until(lambda source, player: 0 < source["oxygen"]["tankCharge"] < 600, "custom tank hands over")
    oxygen = source["oxygen"]
    check(player["health"] == 20 and (600 - oxygen["tankCharge"]) % source["tuning"]["tankTransferChunk"] == 0,
          "custom tank gives reserve air in configured chunks", oxygen["tankCharge"])
    command("item replace entity @s armor.chest with air")


def persistence(deep_water):
    command("effect give @s minecraft:instant_health 1 4 true")
    teleport(CRATER, 20, 54, False)
    until(lambda source, player: source["oxygen"]["breath"] >= source["oxygen"]["capacity"], "custom breath recovered")
    teleport(CRATER, 12, 54, True)
    wait(170)
    shallow = state()[0]
    wet_breath = shallow["oxygen"]["breath"]
    capacity = shallow["oxygen"]["capacity"]
    check(0 < wet_breath < capacity - 100, "custom air drains underwater", f"{wet_breath:.0f}/{capacity}")
    water = shallow["water"]
    check(water["seaLevel"] == 63 and water["fogApplied"] and deep_water["fogApplied"]
          and water["fogFar"] > deep_water["fogFar"], "fog distance closes with measured Crater depth",
          f"{water['fogFar']:.1f} shallow to {deep_water['fogFar']:.1f} deep")

    teleport(OVERWORLD, 12, 111, False)
    stored = state()[0]["oxygen"]["breath"]
    check(0 < stored <= wet_breath and wet_breath - stored < 60, "remaining breath survives the dimension change", f"{wet_breath:.0f} -> {stored:.0f}")
    bridge("leave")
    reopened, _ = open_world()
    check(reopened["dimension"] == OVERWORLD and reopened["oxygen"]["breath"] == stored, "remaining breath survives world save and reload", stored)
    teleport(CRATER, 12, 54, True)
    reentered = state()[0]["oxygen"]["breath"]
    check(0 < reentered <= stored and stored - reentered < 120, "Crater resumes the saved breath under water", reentered)

    command("item replace entity @s hotbar.8 with subnautica:oxygen_tank[subnautica:oxygen_charge=173]")
    command("kill @s")
    source, player = until(lambda source, player: source.get("dimension") == OVERWORLD and player["health"] > 0, "respawned")
    check(source["oxygen"]["breath"] == source["oxygen"]["capacity"], "respawn starts with full personal breath", source["oxygen"]["breath"])
    wait(65)
    command("execute if items entity @s hotbar.8 subnautica:oxygen_tank[subnautica:oxygen_charge=173] run damage @s 1 minecraft:generic")
    source, player = until(lambda source, player: player["health"] < 20, "respawn retained the tank and its charge")
    check(player["health"] == 19, "retained tank preserves its 173 ticks of charge", player["health"])


def main():
    health = bridge("health")
    check(health["clientReady"], "client ready", health["version"])
    try:
        bridge("leave")
    except urllib.error.HTTPError as error:
        if error.code != 409:
            raise

    open_world()
    bridge("action", name="prepare_dive_fixture")
    profile = Path(bridge("state")["client"]["gameDirectory"]).resolve()
    fixture_config = profile / "saves" / WORLD / "serverconfig" / "subnautica-server.toml"
    bridge("leave")
    fixture_config.parent.mkdir(parents=True, exist_ok=True)
    fixture_config.write_text(
        "[dimensions]\ndisabled = []\ndisabled_features = []\n"
        "[other_dimensions]\ncustom_oxygen = false\nambient_pressure = false\n"
        "[survival]\npressure_safe_depth = 200\npressure_damage_per_second = 1.0\n",
        encoding="utf-8",
    )
    open_world()
    command("gamemode creative")
    vanilla_air()
    deep_water = crater_pressure()
    custom_reserve()
    persistence(deep_water)


if __name__ == "__main__":
    main()
