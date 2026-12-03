#!/usr/bin/env python3
"""List candidate sound files for an ability id.

    python3 build_scripts/trailer/find_sounds.py fire_fists

Reads src/main/resources/assets/avatarbending/sounds.json, keeps the sound events whose name contains
the ability id, and prints each event with its OGG file(s), duration (ffprobe) and size. Files whose
name contains the id but that no event references are listed too. Paths print relative to the sounds
directory, which is what a shotlist `sounds[].file` accepts.
"""
import json
import os
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SOUNDS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "sounds")


def duration(path):
    try:
        out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", path],
                             capture_output=True, text=True, timeout=20).stdout.strip()
        return "%.2fs" % float(out)
    except Exception:
        return "?"


def to_rel(name):
    """'avatarbending:fire/x' -> 'fire/x.ogg'"""
    return name.split(":", 1)[-1] + ".ogg"


def find(ability):
    ability = ability.lower()
    with open(os.path.join(os.path.dirname(SOUNDS), "sounds.json"), encoding="utf-8") as f:
        events = json.load(f)
    rows, seen = [], set()
    for event, spec in sorted(events.items()):
        if ability not in event.lower():
            continue
        for s in spec.get("sounds", []):
            name = s["name"] if isinstance(s, dict) else s
            rel = to_rel(name)
            seen.add(rel)
            rows.append((event, rel))
    for dp, _, fns in os.walk(SOUNDS):
        for fn in sorted(fns):
            rel = os.path.relpath(os.path.join(dp, fn), SOUNDS).replace(os.sep, "/")
            if fn.endswith(".ogg") and ability in fn.lower() and rel not in seen:
                rows.append(("(unreferenced file)", rel))
    return rows


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    rows = find(sys.argv[1])
    if not rows:
        sys.exit("no sounds found for %r" % sys.argv[1])
    for event, rel in rows:
        p = os.path.join(SOUNDS, rel)
        ok = os.path.exists(p)
        print("%-44s %-52s %7s %s" % (event, rel, duration(p) if ok else "-", "" if ok else "MISSING"))


if __name__ == "__main__":
    main()
