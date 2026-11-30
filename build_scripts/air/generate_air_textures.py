"""Pillow textures for the Air Nomad temple blocks, items and paintings (Plan 4C).

    python build_scripts/air/generate_air_textures.py

Palette: spec 5/6 -- pale stone, dark timber, ochre/orange, yellow cloth, sky blue for the
Southern temple. Later tasks INSERT new @texture functions above `def main()`.
"""
import math
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures')
TEXTURES = []

YELLOW = (232, 178, 48, 255)
YELLOW_DARK = (196, 140, 30, 255)
ORANGE = (214, 112, 34, 255)
ORANGE_DARK = (170, 82, 22, 255)
BROWN = (110, 74, 42, 255)
BROWN_DARK = (78, 52, 30, 255)
CREAM = (236, 226, 200, 255)
BURLAP = (176, 148, 102, 255)
BURLAP_DARK = (140, 114, 76, 255)
SKY = (142, 196, 230, 255)
SKY_DARK = (92, 150, 196, 255)
WOOD = (146, 104, 64, 255)
WOOD_DARK = (104, 72, 42, 255)
BAMBOO = (150, 170, 70, 255)
BAMBOO_DARK = (104, 124, 44, 255)
STONE = (196, 192, 184, 255)
STONE_DARK = (150, 146, 138, 255)
CLEAR = (0, 0, 0, 0)


def texture(rel):
    def deco(fn):
        TEXTURES.append((rel, fn))
        return fn
    return deco


def insignia(draw, cx, cy, r, color, width=1):
    """The Air Nomad insignia: a circle with three coiling wind lines (spec 7 banner)."""
    draw.ellipse([cx - r, cy - r, cx + r, cy + r], outline=color, width=width)
    for k in range(3):
        pts = []
        for i in range(12):
            t = i / 11.0
            a = k * 2 * math.pi / 3 + t * math.pi * 1.2
            rr = r * (0.15 + 0.8 * t)
            pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
        draw.line(pts, fill=color, width=width)


def woven(base, dark, step=2):
    img = Image.new('RGBA', (16, 16), base)
    px = img.load()
    for x in range(16):
        for y in range(16):
            if (x // step + y // step) % 2 == 0 and (x + y) % 3 == 0:
                px[x, y] = dark
    return img


@texture('block/trial_mat_start')
def trial_mat_start():
    img = woven(YELLOW, YELLOW_DARK)
    insignia(ImageDraw.Draw(img), 8, 8, 5, ORANGE_DARK)
    return img


@texture('block/trial_mat_finish')
def trial_mat_finish():
    img = woven(ORANGE, ORANGE_DARK)
    insignia(ImageDraw.Draw(img), 8, 8, 5, YELLOW)
    return img


@texture('block/sandbag')
def sandbag():
    img = woven(BURLAP, BURLAP_DARK, step=1)
    d = ImageDraw.Draw(img)
    d.line([(0, 2), (15, 2)], fill=BROWN_DARK)  # the tie
    return img


@texture('block/pole_ground')
def pole_ground():
    img = Image.new('RGBA', (16, 16), (200, 186, 150, 255))
    px = img.load()
    for x in range(16):
        for y in range(16):
            if y % 4 == 0 or (y % 4 == 1 and (x + y) % 5 == 0):  # raked lines
                px[x, y] = (168, 154, 118, 255)
    return img


@texture('block/pole_cap_top')
def pole_cap_top():
    img = Image.new('RGBA', (16, 16), BAMBOO)
    d = ImageDraw.Draw(img)
    d.ellipse([2, 2, 13, 13], outline=BAMBOO_DARK)
    d.ellipse([6, 6, 9, 9], fill=YELLOW)  # a marked cap
    return img


@texture('block/pole_cap_side')
def pole_cap_side():
    img = Image.new('RGBA', (16, 16), BAMBOO)
    d = ImageDraw.Draw(img)
    for y in (0, 7, 15):
        d.line([(0, y), (15, y)], fill=BAMBOO_DARK)
    d.line([(3, 0), (3, 15)], fill=(176, 196, 96, 255))
    return img


@texture('block/wind_ring')
def wind_ring():
    img = Image.new('RGBA', (16, 16), SKY)
    d = ImageDraw.Draw(img)
    for x in range(0, 16, 4):
        d.line([(x, 0), (x + 3, 15)], fill=SKY_DARK)
    return img


@texture('block/track_gate')
def track_gate():
    img = Image.new('RGBA', (16, 16), ORANGE)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=ORANGE_DARK)
    return img


def main():
    for rel, fn in TEXTURES:
        path = os.path.join(ASSETS, rel + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        fn().save(path)
    print('wrote', len(TEXTURES), 'textures under', ASSETS)


if __name__ == '__main__':
    main()
