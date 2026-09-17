#!/usr/bin/env python3
"""
Generates a 16x16 placeholder texture for the Fire Fists scroll item:
assets/avatarbending/textures/item/scroll_fire_fists.png

A simple rolled-parchment placeholder -- a tan parchment body with a red wax/cloth
band around its middle, replaced by the real Python texture pipeline in a later
plan (see task-9-brief.md). Generating it with a script (rather than hand-crafting
PNG bytes or checking in a binary made outside the repo) keeps it reproducible and
matches this project's asset pipeline (compare
build_scripts/generate_empty_gametest_structure.py).

Requires Pillow. Run with:

    python build_scripts/generate_scroll_fire_fists_texture.py
"""
import os

from PIL import Image

WIDTH = 16
HEIGHT = 16

TRANSPARENT = (0, 0, 0, 0)
PARCHMENT = (0xD8, 0xC9, 0xA3, 255)
PARCHMENT_SHADE = (0xC4, 0xB3, 0x88, 255)  # subtle shading for the rolled edges
BAND = (0xA8, 0x32, 0x1E, 255)
OUTLINE = (0x5A, 0x4A, 0x2E, 255)


def build_image():
    img = Image.new("RGBA", (WIDTH, HEIGHT), TRANSPARENT)
    px = img.load()

    # The scroll is drawn diagonally, top-left to bottom-right, as a rolled tube
    # four pixels thick with rounded (inset) end caps, plus a red band across the
    # middle -- a common "scroll icon" silhouette at 16x16.
    for y in range(HEIGHT):
        for x in range(WIDTH):
            d = x - y  # diagonal band index; the tube runs along d in [-2, 2]
            if d < -2 or d > 2:
                continue  # outside the tube entirely

            # Inset the very corners of the tube so the ends look rolled, not square.
            if (x < 2 and y < 2) or (x > 13 and y > 13):
                continue

            if d in (-2, 2):
                color = OUTLINE
            else:
                color = PARCHMENT_SHADE if d == -1 else PARCHMENT

            # The wax/cloth band crosses the middle of the tube perpendicular to it.
            mid = x + y
            if 13 <= mid <= 16 and d != -2 and d != 2:
                color = BAND

            px[x, y] = color

    return img


def main():
    script_dir = os.path.dirname(os.path.abspath(__file__))
    repo_root = os.path.dirname(script_dir)
    out_path = os.path.join(
        repo_root, "src", "main", "resources", "assets", "avatarbending",
        "textures", "item", "scroll_fire_fists.png",
    )
    os.makedirs(os.path.dirname(out_path), exist_ok=True)

    img = build_image()
    img.save(out_path)
    print(f"Wrote {out_path} ({WIDTH}x{HEIGHT})")


if __name__ == "__main__":
    main()
