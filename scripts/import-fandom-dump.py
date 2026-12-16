#!/usr/bin/env python3
"""Fetch the Subnautica wiki's database dump and lay its articles out as one file each.

    python scripts/import-fandom-dump.py            # download, unpack and split
    python scripts/import-fandom-dump.py --offline  # split the dump already downloaded

Fandom refuses every scripted request for a page with HTTP 402, but it publishes a dump of the
whole wiki on S3, linked from ``Special:Statistics``, and S3 serves it to anyone. The dump is one
158 MB XML file in which nine pages in ten are talk pages, user pages and discussion threads, which
makes it slow to search and hard to read. This keeps only what describes the games: the articles,
the templates (the infoboxes take their figures from them) and the categories.

The result lands in ``../Resources/Wiki``, beside the other donor material and outside the
repository:

- ``articles/<Title>.wiki``, ``templates/…`` and ``categories/…``: one page's wikitext each, so
  ``grep -l`` names the pages that mention something and ``Read`` opens one;
- ``redirects.tsv``: each redirect and the page it points to, since many names a donor or a player
  would use, such as ``Blighter (Subnautica)``, are redirects;
- ``dump/``: the archive and the XML as downloaded.

The page shows the date the dump was made, and Fandom regenerates it only when an administrator
asks, so a recent change still has to be read on the live article in a browser.
"""

from __future__ import annotations

import argparse
import pathlib
import re
import shutil
import subprocess
import sys
import urllib.request
import xml.etree.ElementTree as ET

URL = "https://s3.amazonaws.com/wikia_xml_dumps/s/su/subnautica_pages_current.xml.7z"
WIKI = pathlib.Path(__file__).resolve().parent.parent.parent / "Resources" / "Wiki"
DUMP = WIKI / "dump"
ARCHIVE = DUMP / "subnautica_pages_current.xml.7z"
XML = DUMP / "subnautica_pages_current.xml"

# namespace number -> directory; the prefix is stripped from the title of a non-article page
KEPT = {0: ("articles", ""), 10: ("templates", "Template:"), 14: ("categories", "Category:")}

# Windows forbids these in a file name; the title stays readable with them replaced
UNSAFE = re.compile(r'[<>:"/\\|?*]')


def download() -> None:
    DUMP.mkdir(parents=True, exist_ok=True)
    print(f"downloading {URL}")
    with urllib.request.urlopen(URL) as response, ARCHIVE.open("wb") as out:
        shutil.copyfileobj(response, out)
    print(f"unpacking {ARCHIVE.name}")
    subprocess.run(["7za", "x", "-y", f"-o{DUMP}", str(ARCHIVE)], check=True, stdout=subprocess.DEVNULL)


def file_name(title: str) -> str:
    return UNSAFE.sub("_", title) + ".wiki"


def split() -> None:
    if not XML.exists():
        sys.exit(f"{XML} is missing; run without --offline to download it")
    for directory, _ in KEPT.values():
        shutil.rmtree(WIKI / directory, ignore_errors=True)
        (WIKI / directory).mkdir(parents=True)

    counts = {directory: 0 for directory, _ in KEPT.values()}
    redirects: list[tuple[str, str]] = []
    # the export's namespace URI carries its schema version, which changes with MediaWiki
    tag = lambda element: element.tag.rsplit("}", 1)[-1]  # noqa: E731

    for _, element in ET.iterparse(XML, events=("end",)):
        if tag(element) != "page":
            continue
        fields = {tag(child): child for child in element}
        namespace = int(fields["ns"].text)
        if namespace in KEPT:
            title = fields["title"].text
            if "redirect" in fields:
                redirects.append((title, fields["redirect"].get("title")))
            else:
                directory, prefix = KEPT[namespace]
                text = next((c.text for c in fields["revision"] if tag(c) == "text"), None) or ""
                path = WIKI / directory / file_name(title.removeprefix(prefix))
                path.write_text(text, encoding="utf-8", newline="\n")
                counts[directory] += 1
        # the tree would otherwise keep every page it has passed, all 158 MB of them
        element.clear()

    redirects.sort(key=lambda row: row[0].casefold())
    with (WIKI / "redirects.tsv").open("w", encoding="utf-8", newline="\n") as out:
        out.writelines(f"{source}\t{target}\n" for source, target in redirects)

    for directory, count in counts.items():
        print(f"{count:6} {directory}")
    print(f"{len(redirects):6} redirects")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--offline", action="store_true", help="split the dump already downloaded")
    args = parser.parse_args()
    if not args.offline:
        download()
    split()


if __name__ == "__main__":
    main()
