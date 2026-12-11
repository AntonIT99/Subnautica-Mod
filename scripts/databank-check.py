"""Drives the test bridge through the PDA: learn entries, open the databank, read it back.

Scanning needs a held right-click and the bridge cannot send input, so the knowledge is granted
through the mod's own Knowledge.scan by way of the learn_entry action. What that means is worth
stating plainly: this proves the databank screen opens and shows what the player knows, and it does
not prove that pointing a scanner at a rock works. The screenshot is for the part only an eye can
judge.

Exit code 0 when every check passed, 1 otherwise.
"""

from __future__ import annotations

import json
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

BASE = "http://127.0.0.1:9876"

checks: list[tuple[bool, str, str]] = []


def call(method: str, path: str, data: str | None = None, timeout: int = 180) -> dict:
    body = data.encode("utf-8") if data is not None else None
    request = urllib.request.Request(f"{BASE}/{path}", data=body, method=method)
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return json.load(response)


def action(name: str, **params: object) -> dict:
    """The action's own result, unwrapped: the bridge nests it under "result"."""
    query = "".join(f"&{key}={urllib.parse.quote(str(value))}" for key, value in params.items())
    return call("POST", f"action?name={name}{query}").get("result", {})


def state() -> dict:
    return call("GET", "state?sources=subnautica").get("sources", {}).get("subnautica", {})


def shot(name: str) -> str:
    return call("POST", f"screenshot?name={urllib.parse.quote(name)}")["file"]


def check(ok: bool, what: str, measured: object = "") -> None:
    checks.append((bool(ok), what, str(measured)))
    print(f"  [{'ok' if ok else 'FAIL'}] {what}{f'  ({measured})' if measured != '' else ''}")


def wait_for_player(attempts: int = 60) -> bool:
    for _ in range(attempts):
        if state().get("inWorld"):
            return True
        time.sleep(2)
    return False


def main() -> int:
    print("Databank-Prüfung")
    call("GET", "health")

    try:
        call("POST", "leave")
    except urllib.error.HTTPError:
        pass
    call("POST", "world?preset=flat&recreate=true", timeout=300)
    check(wait_for_player(), "player is in a world")
    call("POST", "wait?ticks=40")

    before = state()
    check(before.get("entriesInRegistry") == 5, "the client received the scan entries", before.get("entriesInRegistry"))
    check(before.get("entriesSeen") == 0, "a fresh player knows nothing", before.get("entriesSeen"))

    # Muted first, so that what follows proves silence rather than inferring it: three entries are
    # completed with the voice off and nothing may have played.
    check(action("set_voice", enabled="false").get("voiceEnabled") is False, "the voice is muted")

    # Two finished entries in different categories, and one fragment deliberately left part done,
    # so the screen has to render a complete entry and an incomplete one side by side.
    # Entry ids, not scan targets: the cod entry is subnautica:cod and only its target is
    # minecraft:cod. Passing the target got "no such entry" and looked like a broken action.
    for entry in ("subnautica:limestone_outcrop", "subnautica:shale_outcrop", "subnautica:cod"):
        result = action("learn_entry", entry=entry)
        check(result.get("known") is True, f"learned {entry}", result.get("error") or result.get("scans"))

    partial = action("learn_entry", entry="subnautica:fabricator", scans=2)
    check(partial.get("scans") == 2 and partial.get("known") is False, "the fabricator entry is part done", partial.get("scans"))

    call("POST", "wait?ticks=20")
    check(state().get("lastVoiceLine") == "none", "nothing was said while muted", state().get("lastVoiceLine"))

    # Unmuting must not deliver a backlog: the watcher forgets the moment it was muted at, so the
    # three entries just completed stay unannounced.
    check(action("set_voice", enabled="true").get("voiceEnabled") is True, "the voice is back on")
    call("POST", "wait?ticks=20")
    check(state().get("lastVoiceLine") == "none", "unmuting did not replay what was missed", state().get("lastVoiceLine"))

    learned = state()
    check(learned.get("entriesSeen") == 4, "four entries are on record", learned.get("entriesSeen"))
    # The one finished fragment-free entry that unlocks nothing must not have granted a blueprint;
    # the fabricator has not finished, so no blueprint should exist yet at all.
    check(learned.get("blueprints") == 0, "no blueprint before the fragment is finished", learned.get("blueprints"))

    opened = action("open_databank")
    check(opened.get("screen") == "DatabankScreen", "the databank opened", opened.get("screen"))
    call("POST", "wait?ticks=10")
    check(state().get("screen") == "DatabankScreen", "it is still open a moment later", state().get("screen"))
    print(f"  [shot] {shot('databank-partial.png')}")

    # Finish the fragment and look again: the entry should now read as complete and the blueprint
    # should exist, which is the whole promise of fragment scanning.
    finished = action("learn_entry", entry="subnautica:fabricator")
    check(finished.get("known") is True, "the fabricator entry completed", finished.get("scans"))
    call("POST", "wait?ticks=20")
    after = state()
    check(after.get("blueprints") == 1, "finishing it granted the blueprint", after.get("blueprints"))
    # Both lines fire on the same tick and the blueprint is the later of the two, so this is the
    # one the PDA was left saying.
    check(after.get("lastVoiceLine") == "subnautica:blueprint_unlocked", "the PDA announced the blueprint", after.get("lastVoiceLine"))
    check(after.get("voiceLines") == 6, "the voice lines came from data", after.get("voiceLines"))
    action("open_databank")
    call("POST", "wait?ticks=10")
    print(f"  [shot] {shot('databank-complete.png')}")

    action("close_screen")
    check(state().get("screen") == "none", "the screen closes again", state().get("screen"))

    print()
    failed = [c for c in checks if not c[0]]
    print(f"{len(checks) - len(failed)} von {len(checks)} Prüfungen bestanden")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
