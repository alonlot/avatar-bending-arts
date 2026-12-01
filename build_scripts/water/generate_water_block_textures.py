"""Procedural block textures, block models, blockstates and block-item models for Water Tribe
blocks (Plan 2B).

    python3 build_scripts/water/generate_water_block_textures.py          # write everything
    python3 build_scripts/water/generate_water_block_textures.py --check  # canon asserts only

Each module in blocks/ (one per block or task, so parallel work never edits the same file)
exposes:
    TEXTURES = {texture_name: () -> 16x16 RGBA Image}    written to textures/block/<name>.png
    ASSETS   = {path under assets/avatarbending/: dict}  blockstates/..., models/block/..., models/item/...
    check(images)                                        optional canon asserts on its textures
All art is original, drawn texel by texel (fixed top-left light, material texture, dark seams).
A name or path claimed by two modules is an error.
"""
import importlib
import json
import os
import pkgutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "blocks"))
ROOT = os.path.dirname(os.path.dirname(HERE))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending")


def modules():
    for info in sorted(pkgutil.iter_modules([os.path.join(HERE, "blocks")]), key=lambda i: i.name):
        yield importlib.import_module(info.name)


def main():
    images, assets, checks = {}, {}, []
    for mod in modules():
        for name, fn in mod.TEXTURES.items():
            if name in images:
                sys.exit("duplicate block texture " + name + " in " + mod.__name__)
            images[name] = fn()
        for path, data in getattr(mod, "ASSETS", {}).items():
            if path in assets:
                sys.exit("duplicate asset " + path + " in " + mod.__name__)
            assets[path] = data
        if hasattr(mod, "check"):
            checks.append((mod.__name__, mod.check))
    for _, fn in checks:
        fn(images)
    print("check ok:", len(images), "block textures,", len(assets), "assets from", [m for m, _ in checks])
    if "--check" in sys.argv:
        return
    tex = os.path.join(ASSETS, "textures", "block")
    os.makedirs(tex, exist_ok=True)
    for name, im in images.items():
        assert im.size == (16, 16), name
        im.save(os.path.join(tex, name + ".png"))
    for path, data in assets.items():
        out = os.path.join(ASSETS, path)
        os.makedirs(os.path.dirname(out), exist_ok=True)
        with open(out, "w", encoding="utf-8", newline="\n") as fh:
            json.dump(data, fh, indent=2)
            fh.write("\n")
    print("wrote %d block textures and %d assets" % (len(images), len(assets)))


if __name__ == "__main__":
    main()
