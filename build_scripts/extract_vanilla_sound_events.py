"""Writes src/test/resources/vanilla_sound_events.txt: every sound event name vanilla 1.20.1 defines.

The oracle for FireCueTableTest: a typo'd "minecraft:..." layer id fails the build instead of being a
silent runtime error. Source = the keys of vanilla's assets/minecraft/sounds.json, found through the
1.20.1 asset index in the ForgeGradle cache (the file is not inside client.jar).

    python build_scripts/extract_vanilla_sound_events.py [assets_dir]

assets_dir defaults to ~/.gradle/caches/forge_gradle/assets (index "5" is 1.20.1's).
"""
import json
import os
import sys

root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.expanduser("~"), ".gradle", "caches", "forge_gradle", "assets")
with open(os.path.join(root, "indexes", "5.json"), encoding="utf8") as f:
    entry = json.load(f)["objects"]["minecraft/sounds.json"]
h = entry["hash"]
with open(os.path.join(root, "objects", h[:2], h), encoding="utf8") as f:
    names = sorted(json.load(f).keys())
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "test", "resources", "vanilla_sound_events.txt")
os.makedirs(os.path.dirname(out), exist_ok=True)
with open(out, "w", encoding="utf8", newline="\n") as f:
    f.write("\n".join(names) + "\n")
print("wrote %d sound event names to %s" % (len(names), os.path.normpath(out)))
