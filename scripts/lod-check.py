"""Photographs the seam between loaded chunks and Distant Horizons' level of detail.

The roadmap asks whether distant terrain still matches close terrain after switching between the
Overworld and the ocean. That verdict is a visual one — a mismatch shows as a step where the real
chunks end and the LOD begins, or as one dimension's terrain appearing in the other — so this
script does not judge. It puts the camera in the same places before and after a dimension change,
waits the same time for Distant Horizons each time, and writes the frames to compare.

Run the client with -PwithDistantHorizons, a small vanilla render distance so the seam is close
enough to see, and no shader pack, so that what the frames differ by is the LOD and nothing else.
"""

from __future__ import annotations

import json
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

BASE = "http://127.0.0.1:9876"
OCEAN = "subnautica:ocean"
OVERWORLD = "minecraft:overworld"
SEED = 4546
SEA_LEVEL = 1024

# How long to let Distant Horizons work before each frame. It builds in the background, so a frame
# taken too early shows a hole rather than a mismatch.
BUILD_SECONDS = 90

# Where to stand and where to look. Yaw and pitch are written down so the second visit frames the
# same view as the first; a comparison of two different views proves nothing.
VIEWS = [
    ("overworld-hill", OVERWORLD, (0, 140, 0), (45, 8)),
    ("ocean-surface", OCEAN, (0, SEA_LEVEL + 12, 0), (45, 2)),
    ("ocean-deep", OCEAN, (0, SEA_LEVEL - 300, 0), (45, 0)),
]


def call(method: str, path: str, data: str | None = None, timeout: int = 300) -> dict:
    body = data.encode("utf-8") if data is not None else None
    request = urllib.request.Request(f"{BASE}/{path}", data=body, method=method)
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return json.load(response)


def command(text: str) -> None:
    call("POST", "command", text)


def state() -> dict:
    return call("GET", "state?sources=subnautica").get("sources", {}).get("subnautica") or {}


def visit(name: str, dimension: str, position: tuple[int, int, int], look: tuple[int, int], pass_number: int) -> str:
    x, y, z = position
    yaw, pitch = look
    command(f"execute in {dimension} run tp @s {x} {y} {z} {yaw} {pitch}")
    for _ in range(60):
        here = state()
        if here.get("dimension") == dimension and abs(here.get("y", 9999) - y) < 3:
            break
        call("POST", "wait?ticks=10")
    time.sleep(BUILD_SECONDS)
    call("POST", "action?name=close_screen")
    call("POST", "wait?ticks=10")
    here = state()
    file = call("POST", f"screenshot?name={urllib.parse.quote(f'lod-{name}-{pass_number}.png')}")["file"]
    print(f"  {name} pass {pass_number}: {here.get('dimension')} {here.get('biome')} -> {file}", flush=True)
    return file


def main() -> int:
    call("GET", "health")
    try:
        call("POST", "leave")
    except urllib.error.HTTPError:
        pass
    call("POST", f"world?name=lod-check&preset=normal&seed={SEED}&recreate=true", timeout=600)
    for _ in range(90):
        if call("GET", "state?sources=subnautica").get("player"):
            break
        time.sleep(2)
    command("gamemode spectator")

    # Twice through the same three views. The second pass is the one the roadmap asks about: by
    # then the client has been in both dimensions, so stale level-of-detail data has had its
    # chance to show up in the wrong one.
    for pass_number in (1, 2):
        print(f"pass {pass_number}")
        for name, dimension, position, look in VIEWS:
            visit(name, dimension, position, look, pass_number)
    return 0


if __name__ == "__main__":
    sys.exit(main())
