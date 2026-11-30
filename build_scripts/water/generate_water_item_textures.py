"""Procedural 16x16 item icons for the Water Tribes (Plan 2B).

    python3 build_scripts/water/generate_water_item_textures.py          # write every PNG
    python3 build_scripts/water/generate_water_item_textures.py --check  # canon asserts only

All art is original, drawn pixel by pixel from simple shapes with the helpers in pixelart.py
(shaded by a fixed top-left light, 1 px dark outline, the vanilla icon convention). Each
module in icons/ (one per plan task, so parallel work never edits the same file) exposes
ICONS = {texture_name: () -> RGBA Image (16x16 icons, square 16n atlases for 3D models)} and an optional check(images) with canon asserts.
"""
import importlib
import os
import pkgutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "icons"))
ROOT = os.path.dirname(os.path.dirname(HERE))
ITEM_TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "textures", "item")


def modules():
    for info in sorted(pkgutil.iter_modules([os.path.join(HERE, "icons")]), key=lambda i: i.name):
        yield importlib.import_module(info.name)


def main():
    images, checks = {}, []
    for mod in modules():
        for name, fn in mod.ICONS.items():
            if name in images:
                sys.exit("duplicate icon " + name + " in " + mod.__name__)
            images[name] = fn()
        if hasattr(mod, "check"):
            checks.append((mod.__name__, mod.check))
    for mod_name, fn in checks:
        fn(images)
    print("check ok:", len(images), "icons from", [m for m, _ in checks])
    if "--check" in sys.argv:
        return
    os.makedirs(ITEM_TEX, exist_ok=True)
    for name, im in images.items():
        # 16x16 icons; square multiples of 16 for 3D model atlases (e.g. wolf_shield_model 64x64)
        assert im.size[0] == im.size[1] and im.size[0] % 16 == 0, name
        im.save(os.path.join(ITEM_TEX, name + ".png"))
    print("wrote %d icons" % len(images))


if __name__ == "__main__":
    main()
