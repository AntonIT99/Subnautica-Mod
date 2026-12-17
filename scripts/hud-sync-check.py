#!/usr/bin/env python3
"""Compare two live oxygen HUDs with the integrated server through Test Bridge."""

import argparse
import json
import time
from urllib.parse import urlencode
from urllib.request import Request, urlopen

WORLD = "subnautica-p1-hud-fixture"


def bridge(bridge_port, route, **parameters):
    method = "GET" if route in {"state", "health"} else "POST"
    request = Request(f"http://127.0.0.1:{bridge_port}/{route}?{urlencode(parameters)}", method=method)
    with urlopen(request, timeout=220) as response:
        return json.load(response)


def poll(label, sample, accept, timeout=60):
    deadline = time.monotonic() + timeout
    while True:
        value = sample()
        if accept(value):
            print(f"PASS  {label}: {value}", flush=True)
            return value
        if time.monotonic() >= deadline:
            raise AssertionError(f"{label}: {value}")
        time.sleep(0.25)


def run(host, guest, game_port):
    def action(bridge_port, name, **parameters):
        return bridge(bridge_port, "action", name=name, **parameters)["result"]

    def state(port):
        return bridge(port, "state", sources="subnautica")

    def read(port):
        snapshot = state(port)
        source = snapshot["sources"]["subnautica"]
        return source.get("oxygen", {}), source.get("oxygenHud", {}) if snapshot["client"]["screen"] is None else {}

    def server(name):
        return action(host, "hud_fixture_server_state", player=name)["oxygen"]

    def command(text):
        bridge(host, "command", command=text)

    def seed(name, **values):
        action(host, "hud_fixture_seed", player=name, **values)

    def pair_sample():
        readings = []
        for port, name in ((host, "Player1"), (guest, "Player2")):
            before = server(name)
            client, hud = read(port)
            after = server(name)
            readings.append((before, client, hud, after))
        return readings

    def matches(samples):
        for before, client, hud, after in samples:
            if not (client and hud and client["customOxygen"]):
                return False
            if hud["capacity"] != after["capacity"] or hud["tankCapacity"] != after["tankCapacity"]:
                return False
            if abs(hud["breath"] - client["breath"]) > 12:
                return False
            if not min(before["breath"], after["breath"]) - 4 <= client["breath"] <= max(before["breath"], after["breath"]) + 4:
                return False
            if hud["tankCharge"] != client["tankCharge"] or hud["tankCharge"] not in (before["tankCharge"], after["tankCharge"]):
                return False
            if abs(hud["seconds"] - int((after["breath"] + after["tankCharge"]) / 20)) > 1:
                return False
        return True

    for port in (host, guest):
        poll(f"bridge {port} is ready for a new fixture", lambda: state(port)["player"], lambda player: player is None, 10)
    bridge(host, "world", name=WORLD, preset="flat", seed=4546, gamemode="survival", cheats="true", difficulty="peaceful", recreate="true")
    poll("host entered the fixture", lambda: state(host)["player"] and state(host)["player"]["name"], lambda name: name == "Player1")
    action(host, "hud_fixture_listen", port=game_port)
    action(guest, "hud_fixture_join", port=game_port)
    poll("guest joined the same world", lambda: state(guest)["player"] and state(guest)["player"]["name"], lambda name: name == "Player2")

    command("gamerule sendCommandFeedback false")
    command("gamerule doMobSpawning false")
    command("effect give @a minecraft:water_breathing 300 0 true")
    command("execute in subnautica:crater run tp Player1 12.5 56 8.5")
    poll("host entered the Crater", lambda: state(host)["world"]["dimension"], lambda dim: dim == "subnautica:crater")
    command("fill 10 54 6 22 58 10 minecraft:glass hollow")
    command("fill 11 55 7 21 57 9 minecraft:water")
    command("fill 10 54 6 22 54 10 minecraft:sea_lantern")
    for port, name, x in ((host, "Player1", 12), (guest, "Player2", 19)):
        command(f"execute in subnautica:crater run tp {name} {x + 0.5} 55 8.5")
        poll(f"{name} submerged", lambda: state(port)["player"]["fluid"]["underWater"], bool)
        poll(f"{name} can see the HUD after loading terrain", lambda: state(port)["client"]["screen"], lambda screen: screen is None, timeout=90)
    command("effect clear @a minecraft:water_breathing")
    seed("Player1", breath=280, charge=600)
    seed("Player2", breath=720, charge=220, gear="false")
    poll(
        "each HUD shows its owner's breath and tank",
        pair_sample,
        lambda pair: matches(pair) and pair[0][2]["tankCharge"] == 600 and pair[1][2]["tankCharge"] == 220
        and pair[1][2]["breath"] - pair[0][2]["breath"] > 200,
    )

    command("effect give Player1 minecraft:water_breathing 60 0 true")
    poll("host recovered full breath", lambda: server("Player1")["breath"], lambda breath: breath == 900)
    corrupted = action(host, "hud_fixture_desync")["oxygen"]
    assert (corrupted["breath"], corrupted["tankCharge"]) == (60, 7), corrupted
    poll(
        "stale values reached the host HUD while the guest kept its own tank",
        lambda: (read(host)[1], read(guest)[1], server("Player1")),
        lambda snapshot: snapshot[0].get("tankCharge") == 7 and snapshot[0].get("breath", 900) < 150
        and snapshot[1].get("tankCharge") == 220 and snapshot[2]["tankCharge"] == 600 and snapshot[2]["breath"] == 900,
        timeout=8,
    )
    command("effect clear Player1 minecraft:water_breathing")
    seed("Player1", breath=5)
    poll(
        "authoritative breath and a real tank handover corrected the host HUD",
        pair_sample,
        lambda pair: matches(pair) and 7 < pair[0][2]["tankCharge"] < 600 and pair[1][2]["tankCharge"] == 220,
        timeout=10,
    )
    seed("Player2", breath=5)
    poll(
        "the guest HUD follows real consumption from the legacy chest slot",
        pair_sample,
        lambda pair: matches(pair) and 0 < pair[1][2]["tankCharge"] < 220,
        timeout=10,
    )
    for port, name in ((host, "host"), (guest, "guest")):
        print(bridge(port, "screenshot", name=f"p1-hud-{name}.png")["file"], flush=True)

    command("gamerule naturalRegeneration false")
    command("attribute Player1 minecraft:generic.max_health base set 6")
    command("effect give Player1 minecraft:instant_health 1 4 true")
    command("effect give Player1 minecraft:saturation 60 4 true")
    command("effect give Player1 minecraft:water_breathing 60 0 true")
    poll("host is ready for the healing check", lambda: state(host)["player"]["health"], lambda health: health == 6, timeout=8)
    command("damage Player1 4 minecraft:generic")
    poll("host took damage while able to breathe", lambda: state(host)["player"]["health"], lambda health: 0 < health < 6, timeout=5)
    command("gamerule naturalRegeneration true")
    poll("natural healing works while the diver can breathe", lambda: state(host)["player"]["health"], lambda health: health == 6, timeout=8)
    command("effect clear Player1 minecraft:water_breathing")
    seed("Player1", breath=0, charge=0)
    poll(
        "exhausted lungs and tank are fatal with Peaceful regeneration and saturation active",
        lambda: state(host)["player"]["health"],
        lambda health: health <= 0,
        timeout=12,
    )


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--host", type=int, default=9876)
    parser.add_argument("--guest", type=int, default=9877)
    parser.add_argument("--game-port", type=int, default=25576)
    options = parser.parse_args()
    run(options.host, options.guest, options.game_port)
