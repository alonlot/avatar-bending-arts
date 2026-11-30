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


@texture('block/meditation_mat')
def meditation_mat():
    img = woven(ORANGE, ORANGE_DARK)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=YELLOW)
    return img


@texture('block/meditation_mat_zephyr')
def meditation_mat_zephyr():
    img = woven(SKY, SKY_DARK)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=YELLOW)
    return img


@texture('block/bagua_centre')
def bagua_centre():
    """The eight trigrams around a centre: three stacked bars on each of eight sides."""
    img = Image.new('RGBA', (16, 16), STONE)
    d = ImageDraw.Draw(img)
    for k in range(8):
        a = k * math.pi / 4
        for j in range(3):
            r = 5 + j * 1.2
            x, y = 8 + r * math.cos(a), 8 + r * math.sin(a)
            d.point((x, y), fill=STONE_DARK if (k + j) % 2 else BROWN_DARK)
    d.ellipse([6, 6, 9, 9], fill=BROWN_DARK)
    return img


@texture('block/straw_burner_side')
def straw_burner_side():
    img = Image.new('RGBA', (16, 16), STONE_DARK)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 2], fill=STONE)
    return img


@texture('block/straw_burner_top_lit')
def straw_burner_top_lit():
    img = Image.new('RGBA', (16, 16), (60, 40, 30, 255))
    d = ImageDraw.Draw(img)
    d.ellipse([3, 3, 12, 12], fill=(240, 150, 40, 255))
    d.ellipse([6, 6, 9, 9], fill=(255, 230, 140, 255))
    return img


@texture('block/straw_burner_top')
def straw_burner_top():
    img = Image.new('RGBA', (16, 16), (60, 40, 30, 255))
    ImageDraw.Draw(img).ellipse([3, 3, 12, 12], fill=(40, 34, 30, 255))
    return img


@texture('block/straw_bundle')
def straw_bundle():
    img = Image.new('RGBA', (16, 16), (214, 186, 96, 255))
    px = img.load()
    for x in range(16):
        for y in range(16):
            if (x * 3 + y) % 5 == 0:
                px[x, y] = (178, 150, 70, 255)
    for x in range(16):
        px[x, 5] = BROWN_DARK  # binding
        px[x, 11] = BROWN_DARK
    return img


@texture('block/straw_bundle_burning')
def straw_bundle_burning():
    img = Image.new('RGBA', (16, 16), (70, 50, 34, 255))
    px = img.load()
    for x in range(16):
        for y in range(8):
            if (x + y) % 3 == 0:
                px[x, y] = (230, 120, 30, 255)
    return img


@texture('block/gate_panel_board')
def gate_panel_board():
    """A lacquered wooden panel with the insignia -- the airbending gates' boards."""
    img = Image.new('RGBA', (16, 16), WOOD)
    d = ImageDraw.Draw(img)
    for y in range(0, 16, 4):
        d.line([(0, y), (15, y)], fill=WOOD_DARK)
    d.rectangle([0, 0, 15, 15], outline=BROWN_DARK)
    insignia(d, 8, 8, 4, ORANGE)
    return img


@texture('block/gate_panel_post')
def gate_panel_post():
    img = Image.new('RGBA', (16, 16), BROWN)
    d = ImageDraw.Draw(img)
    d.line([(7, 0), (7, 15)], fill=BROWN_DARK)
    return img


@texture('item/airball')
def airball():
    """Hollow wood with slotted sides (spec 7)."""
    img = Image.new('RGBA', (16, 16), CLEAR)
    d = ImageDraw.Draw(img)
    d.ellipse([1, 1, 14, 14], fill=WOOD, outline=WOOD_DARK)
    for x in (4, 7, 10):
        d.line([(x, 3), (x + 1, 12)], fill=(40, 26, 14, 255), width=1)  # the slots
    d.arc([1, 1, 14, 14], 200, 300, fill=(190, 150, 100, 255))
    return img


@texture('block/airball_goal_board')
def airball_goal_board():
    """A wooden square with an embedded circle (spec 8)."""
    img = Image.new('RGBA', (16, 16), WOOD)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=WOOD_DARK)
    d.ellipse([3, 3, 12, 12], fill=CLEAR, outline=ORANGE)
    return img


@texture('block/airball_goal_post')
def airball_goal_post():
    img = Image.new('RGBA', (16, 16), BROWN)
    ImageDraw.Draw(img).line([(7, 0), (7, 15)], fill=BROWN_DARK)
    return img


@texture('block/air_door')
def air_door():
    """Large thick dark wood with iron-less joinery and a carved swirl band."""
    img = Image.new('RGBA', (16, 16), (70, 48, 30, 255))
    d = ImageDraw.Draw(img)
    for x in (0, 5, 10, 15):
        d.line([(x, 0), (x, 15)], fill=(52, 34, 20, 255))
    d.line([(0, 7), (15, 7)], fill=ORANGE_DARK)
    return img


@texture('block/air_door_lock')
def air_door_lock():
    """The ring of horn-like pipes (spec 5): eight bell mouths around a hub."""
    img = Image.new('RGBA', (16, 16), (70, 48, 30, 255))
    d = ImageDraw.Draw(img)
    for k in range(8):
        a = k * math.pi / 4
        x, y = 8 + 5 * math.cos(a), 8 + 5 * math.sin(a)
        d.ellipse([x - 1.5, y - 1.5, x + 1.5, y + 1.5], fill=(196, 160, 84, 255), outline=(30, 20, 12, 255))
    d.ellipse([6, 6, 9, 9], fill=(30, 20, 12, 255))
    return img


@texture('block/air_door_bellows')
def air_door_bellows():
    img = Image.new('RGBA', (16, 16), (132, 92, 58, 255))
    d = ImageDraw.Draw(img)
    for y in range(2, 14, 3):
        d.line([(2, y), (13, y)], fill=(96, 64, 38, 255))  # leather folds
    d.rectangle([6, 13, 9, 15], fill=(196, 160, 84, 255))    # nozzle
    return img


@texture('block/air_door_side')
def air_door_side():
    return Image.new('RGBA', (16, 16), (52, 34, 20, 255))


@texture('block/master_seat_top')
def master_seat_top():
    img = woven(ORANGE, ORANGE_DARK)
    insignia(ImageDraw.Draw(img), 8, 8, 6, YELLOW)
    return img


@texture('block/master_seat_side')
def master_seat_side():
    img = Image.new('RGBA', (16, 16), BROWN)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 5], fill=ORANGE)
    d.line([(0, 6), (15, 6)], fill=YELLOW)
    return img


def main():
    for rel, fn in TEXTURES:
        path = os.path.join(ASSETS, rel + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        fn().save(path)
    print('wrote', len(TEXTURES), 'textures under', ASSETS)


if __name__ == '__main__':
    main()
