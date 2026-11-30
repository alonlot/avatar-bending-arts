"""Textures for the large earth coin (earth spec 6, plan Task 7): the 16x16 item icon, the 64x64
face (alpha-cut disc: bevelled rim, carved ring, raised square boss, the square hole) and the
128x64 rim texture used by the stepped-disc boxes.

    python build_scripts/earth/generate_large_earth_coin_textures.py

Canon: the coin is the Earth Kingdom insignia made physical, bent from rock, ten feet across with a
three-foot square hole. Stone, not metal: warm grey rock with strata on the rim.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import TEX_ENTITY, TEX_ITEM, hash01, item_model, new, put, save, shade  # noqa: E402

ROCK = [(78, 72, 64), (106, 98, 88), (138, 128, 114), (166, 156, 140), (196, 188, 172)]
OUTLINE = (40, 36, 32)


def face(size=64):
    """The disc face. Radius = size/2 maps to the coin's 1.5-block radius; the hole is 1 block
    across, i.e. a third of the diameter."""
    img = new(size, size)
    c = (size - 1) / 2.0
    R = size / 2.0
    hole = size / 6.0                   # half the hole: 1 block of 3
    boss = hole + size * 0.07           # the raised square round the hole
    for x in range(size):
        for y in range(size):
            dx, dy = x - c, y - c
            r = math.hypot(dx, dy)
            if r > R - 0.3 or (abs(dx) < hole and abs(dy) < hole):
                continue
            light = (-dx - dy) / max(r, 0.01)              # +1 toward the top-left light
            grain = (hash01(x, y, 7) - 0.5) * 16
            if r > R - 3.5:                                # bevelled outer rim
                base = ROCK[4] if light > 0.35 else ROCK[3] if light > -0.35 else ROCK[1]
                if r > R - 1.3:
                    base = ROCK[1] if light > 0 else ROCK[0]
            elif abs(r - R * 0.70) < 1.2:                 # carved ring: the emblem's circle
                base = ROCK[1] if light > 0 else ROCK[3]
            elif max(abs(dx), abs(dy)) < boss:             # raised square boss round the hole
                edge = max(abs(dx), abs(dy)) > boss - 2.5
                if edge:
                    lit = (dx < 0 and abs(dx) >= abs(dy)) or (dy < 0 and abs(dy) > abs(dx))
                    base = ROCK[4] if lit else ROCK[1]
                else:
                    base = ROCK[3]
            else:
                base = ROCK[2]
            put(img, x, y, shade(base, grain))
    # hole walls in shadow: one dark pixel ring inside the boss
    for x in range(size):
        for y in range(size):
            dx, dy = x - c, y - c
            if hole - 1.0 <= max(abs(dx), abs(dy)) < hole + 0.01 and img.load()[x, y][3]:
                put(img, x, y, ROCK[0])
    # weathering: a few cracks radiating from the rim
    for k, (ang, length) in enumerate(((0.6, 9), (2.3, 6), (3.9, 8), (5.2, 5))):
        for t in range(length):
            rr = R - 3 - t
            x = int(round(c + math.cos(ang + t * 0.04) * rr))
            y = int(round(c + math.sin(ang + t * 0.04) * rr))
            if img.load()[x, y][3]:
                put(img, x, y, ROCK[0])
    return img


def rim(w=128, h=64):
    """Rock strata for the box faces: horizontal bands with grain."""
    img = new(w, h)
    for x in range(w):
        for y in range(h):
            band = ROCK[1 + (y // 3 + (x // 11) % 2) % 3]
            put(img, x, y, shade(band, (hash01(x, y, 3) - 0.5) * 18))
    return img


def icon():
    img = new(16, 16)
    c = 7.5
    for x in range(16):
        for y in range(16):
            dx, dy = x - c, y - c
            r = math.hypot(dx, dy)
            if r > 7.4 or (abs(dx) < 2.1 and abs(dy) < 2.1):
                continue
            light = (-dx - dy) / max(r, 0.01)
            if r > 6.5:
                put(img, x, y, OUTLINE)
            elif r > 5.4:
                put(img, x, y, ROCK[4] if light > 0.4 else ROCK[3] if light > -0.3 else ROCK[1])
            elif abs(dx) < 3.1 and abs(dy) < 3.1:
                put(img, x, y, ROCK[4] if (dx < -2.1 or dy < -2.1) else ROCK[1])
            else:
                put(img, x, y, ROCK[2] if (x + y) % 5 else ROCK[1])
    for x, y in ((5, 5), (10, 5), (5, 10), (10, 10)):
        put(img, x, y, OUTLINE)
    return img


def main():
    save(face(), TEX_ENTITY, 'large_earth_coin_face.png')
    save(rim(), TEX_ENTITY, 'large_earth_coin.png')
    save(icon(), TEX_ITEM, 'large_earth_coin.png')
    item_model('large_earth_coin')


if __name__ == '__main__':
    main()
