#!/usr/bin/env python3
"""Recolour the airbender glider's open wings from vivid orange-red with yellow flames to the show's
muted brick red-brown (light #8B3A26, dark #6E2C1E), keeping the tan wood frame. Repeatable: pixels are
mapped by hue/saturation, so running it twice changes nothing.

Usage: python3 build_scripts/air/recolor_glider_wings.py
"""
import colorsys
from pathlib import Path
from PIL import Image

TEX = Path(__file__).resolve().parents[2] / "src/main/resources/assets/avatarbending/textures/item"
FILES = ["airbender_staff_open.png", "airbender_staff_open_3d.png"]
LIGHT = (0x8B, 0x3A, 0x26)
DARK = (0x6E, 0x2C, 0x1E)
HILITE = (0x9A, 0x44, 0x30)  # the one lighter tone, so the wing is not flat


def wing_colour(rgb):
    """Brick tone for a wing or flame pixel, or None for frame/wood pixels."""
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in rgb))
    h *= 360
    if s < 0.55:
        return None  # cream, tan and wood: the frame
    if h < 30 and v >= 0.6:  # vivid orange-red
        return HILITE if v >= 0.9 else (LIGHT if v >= 0.8 else DARK)
    if 30 <= h <= 55 and s >= 0.6 and v >= 0.6:  # yellow flame detail (and gold): drop the pattern
        return LIGHT if v < 0.9 else HILITE
    if 30 <= h <= 55 and s >= 0.35 and v >= 0.95:  # pale yellow highlights
        return HILITE
    return None


def main():
    for name in FILES:
        path = TEX / name
        im = Image.open(path).convert("RGBA")
        px = im.load()
        changed = 0
        for y in range(im.height):
            for x in range(im.width):
                r, g, b, a = px[x, y]
                if a == 0:
                    continue
                new = wing_colour((r, g, b))
                if new:
                    px[x, y] = (*new, a)
                    changed += 1
        im.save(path)
        print(f"{name}: {changed} wing texels recoloured")


if __name__ == "__main__":
    main()
