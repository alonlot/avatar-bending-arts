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


# ==== Plan 4C Task 12 Step 1 (lane-air-world): the flying-bison painting ====
# Kept in one block here (not above main()) so it merges cleanly with the temple-block textures.

BISON_FUR = (244, 242, 236, 255)
BISON_SHADE = (206, 200, 188, 255)
BISON_LINE = (120, 106, 90, 255)
BISON_ARROW = (122, 82, 44, 255)
PAINT_SKY = (132, 190, 228, 255)
PAINT_SKY_LIGHT = (168, 212, 238, 255)
CLOUD = (250, 252, 255, 255)
CLOUD_LINE = (196, 220, 238, 255)


def cloud_swirl(d, cx, cy, r):
    """A flat Air Nomad cloud: three lobes and one spiral curl."""
    for dx, rr in ((-r, r * 0.7), (0, r), (r, r * 0.75)):
        d.ellipse([cx + dx - rr, cy - rr * 0.8, cx + dx + rr, cy + rr * 0.5], fill=CLOUD)
    d.rectangle([cx - r * 1.6, cy, cx + r * 1.7, cy + r * 0.5], fill=CLOUD)
    pts = []
    for i in range(10):
        t = i / 9.0
        a = math.pi * 0.2 + t * math.pi * 1.6
        rr = r * 0.55 * (1 - 0.7 * t)
        pts.append((cx + rr * math.cos(a), cy - r * 0.1 + rr * math.sin(a)))
    d.line(pts, fill=CLOUD_LINE, width=1)


@texture('painting/flying_bison')
def flying_bison_painting():
    """Spec 5 Hanging Temple: "flying bison paintings on the walls". A white six-legged sky bison
    flying right over cloud swirls: broad flat beaver tail, horns, the brown arrow from tail to
    forehead (spec 7), framed in Air Nomad orange. 64 x 32 = a 4 x 2 block painting."""
    img = Image.new('RGBA', (64, 32), PAINT_SKY)
    d = ImageDraw.Draw(img)
    for y in range(2, 10):                                   # lighter sky near the top
        d.line([(0, y), (63, y)], fill=PAINT_SKY_LIGHT)
    for cx, cy, r in ((9, 27, 4), (31, 29, 3), (53, 27, 4), (9, 6, 2), (58, 6, 2)):
        cloud_swirl(d, cx, cy, r)
    for y in (13, 18):                                       # wind lines behind it
        d.line([(2, y), (5, y)], fill=CLOUD)
    # broad flat tail, fanned out behind
    d.polygon([(6, 10), (14, 13), (14, 18), (6, 21), (4, 15)], fill=BISON_FUR, outline=BISON_LINE)
    d.line([(6, 15), (12, 15)], fill=BISON_SHADE)
    # six legs (three pairs, the far leg of each pair shaded), drawn before the body
    for x in (16, 26, 36):
        d.rectangle([x + 4, 19, x + 6, 24], fill=BISON_SHADE, outline=BISON_LINE)
        d.rectangle([x, 19, x + 2, 25], fill=BISON_FUR, outline=BISON_LINE)
    # the big body, belly shaded, a scalloped fur fringe underneath
    d.ellipse([12, 8, 46, 23], fill=BISON_FUR, outline=BISON_LINE)
    d.chord([14, 13, 44, 22], 10, 170, fill=BISON_SHADE)
    for x in range(17, 43, 4):
        d.point((x, 22), fill=BISON_LINE)
    # the head: wide face, pale muzzle with a dark nose, an eye
    d.ellipse([41, 9, 55, 22], fill=BISON_FUR, outline=BISON_LINE)
    d.ellipse([49, 15, 57, 21], fill=BISON_SHADE, outline=BISON_LINE)
    d.point((55, 17), fill=(52, 40, 34, 255))                # nose
    d.rectangle([49, 13, 50, 13], fill=(30, 24, 20, 255))    # eye
    # horns: short, curving up and forward from the top of the head
    horn, horn_dark = (226, 208, 166, 255), (150, 128, 92, 255)
    d.line([(44, 10), (44, 7), (46, 5)], fill=horn_dark, width=2)
    d.line([(44, 10), (44, 7), (46, 5)], fill=horn, width=1)
    d.line([(50, 10), (51, 7), (53, 6)], fill=horn_dark, width=2)
    d.line([(50, 10), (51, 7), (53, 6)], fill=horn, width=1)
    # the brown arrow: shaft along the back from the tail tip, head on the forehead pointing at
    # the face
    d.line([(5, 15), (14, 12), (24, 10), (38, 10), (44, 11)], fill=BISON_ARROW, width=2)
    d.polygon([(43, 8), (50, 11), (43, 14)], fill=BISON_ARROW)
    d.rectangle([0, 0, 63, 31], outline=ORANGE_DARK)         # orange frame
    d.rectangle([1, 1, 62, 30], outline=ORANGE)
    return img
# ==== end Plan 4C flying-bison painting ====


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
    """Hollow slatted wood sphere (spec 7): pale wood, an equator band, curved meridian slots that meet at the poles."""
    img = Image.new('RGBA', (16, 16), CLEAR)
    d = ImageDraw.Draw(img)
    light = (226, 184, 118, 255)
    d.ellipse([1, 1, 14, 14], fill=light, outline=WOOD_DARK)
    slot = (52, 32, 16, 255)
    d.ellipse([3, 1, 12, 14], outline=slot)           # meridian slot, left and right
    d.ellipse([5, 1, 10, 14], outline=slot)           # inner meridian pair
    d.line([(1, 7), (14, 7)], fill=(150, 104, 60, 255))  # equator seam
    d.arc([2, 2, 13, 13], 200, 290, fill=(250, 226, 170, 255))  # highlight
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


@texture('block/incense_burner')
def incense_burner():
    img = Image.new('RGBA', (16, 16), (150, 110, 60, 255))  # bronze
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 2], fill=(190, 150, 90, 255))
    for x in range(1, 15, 3):
        d.point((x, 8), fill=(90, 60, 30, 255))
    return img


@texture('block/wind_chimes')
def wind_chimes():
    img = Image.new('RGBA', (16, 16), CLEAR)
    d = ImageDraw.Draw(img)
    d.line([(2, 1), (13, 1)], fill=BROWN_DARK, width=2)
    for x, ln in ((3, 9), (6, 12), (9, 10), (12, 13)):
        d.line([(x, 2), (x, 2 + ln)], fill=(214, 190, 120, 255), width=1)
    return img


@texture('block/air_nomad_banner')
def air_nomad_banner():
    """Yellow cloth between two wooden poles, the insignia in orange (spec 7)."""
    img = Image.new('RGBA', (16, 16), CLEAR)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 1, 15], fill=WOOD_DARK)
    d.rectangle([14, 0, 15, 15], fill=WOOD_DARK)
    d.rectangle([2, 1, 13, 14], fill=YELLOW)
    insignia(d, 8, 7, 4, ORANGE)
    return img


@texture('block/presiding_master_top')
def presiding_master_top():
    img = woven(YELLOW, YELLOW_DARK)
    insignia(ImageDraw.Draw(img), 8, 8, 6, ORANGE_DARK)
    return img


@texture('block/presiding_master_side')
def presiding_master_side():
    img = Image.new('RGBA', (16, 16), (70, 48, 30, 255))
    ImageDraw.Draw(img).rectangle([0, 0, 15, 3], fill=ORANGE)
    return img


@texture('block/sand_painting')
def sand_painting():
    img = Image.new('RGBA', (16, 16), (214, 208, 196, 255))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=(170, 164, 152, 255))
    return img


@texture('block/sand_grain')
def sand_grain():
    img = Image.new('RGBA', (16, 16), (255, 255, 255, 255))
    px = img.load()
    for x in range(16):
        for y in range(16):
            if (x * 7 + y * 13) % 5 == 0:
                px[x, y] = (226, 226, 226, 255)
    return img


@texture('block/air_insignia')
def air_insignia():
    img = Image.new('RGBA', (16, 16), (226, 222, 214, 255))  # calcite
    insignia(ImageDraw.Draw(img), 8, 8, 6, SKY_DARK)
    return img


def main():
    for rel, fn in TEXTURES:
        path = os.path.join(ASSETS, rel + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        fn().save(path)
    print('wrote', len(TEXTURES), 'textures under', ASSETS)


if __name__ == '__main__':
    main()
