"""Pillow textures for Fire Nation items. Extended in later tasks as more items are added.

    python build_scripts/generate_fire_item_textures.py
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'item')

GOLD = (232, 185, 35, 255)
GOLD_DARK = (168, 128, 18, 255)
EMBER = (216, 68, 30, 255)
EMBER_DARK = (150, 40, 14, 255)
RED = (168, 32, 28, 255)
BLACK = (26, 22, 20, 255)
PARCHMENT = (216, 201, 163, 255)


def sunstone():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(8, 1), (14, 6), (11, 15), (5, 15), (2, 6)], fill=EMBER, outline=GOLD)
    d.polygon([(8, 4), (11, 7), (9, 12), (7, 12), (5, 7)], fill=GOLD)
    img.save(os.path.join(OUT, 'sunstone.png'))


def eternal_flame():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([4, 9, 12, 14], fill=GOLD_DARK)
    d.polygon([(8, 1), (12, 8), (10, 11), (6, 11), (4, 8)], fill=EMBER)
    d.polygon([(8, 4), (10, 8), (9, 10), (7, 10), (6, 8)], fill=(255, 210, 120, 255))
    img.save(os.path.join(OUT, 'eternal_flame.png'))


def fire_lord_portrait():
    img = Image.new('RGBA', (16, 16), PARCHMENT)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=GOLD, width=1)
    # Fix round 1: bust moved down and the crown drawn inside the 1-px frame so it is visible.
    bust = (60, 30, 26, 255)
    d.ellipse([5, 5, 9, 9], fill=bust)                      # head
    d.rectangle([3, 10, 11, 14], fill=bust)                 # shoulders
    d.line([(3, 4), (11, 4)], fill=GOLD)                    # crown band
    for x in (3, 5, 9, 11):                                 # five prongs, centre one taller
        d.point((x, 3), fill=GOLD)
    d.line([(7, 2), (7, 3)], fill=GOLD)
    img.save(os.path.join(OUT, 'fire_lord_portrait.png'))


# Plan 1E Task 8: scroll textures. Tier is encoded as a colour band so a Master scroll is visibly
# different from a Novice one before reading its tooltip. Canon gives no scroll appearance, so this
# is this mod's own convention, applied consistently. (scroll_fire_fists.png is the 1A placeholder,
# written by generate_scroll_fire_fists_texture.py, and is not touched here.)
TIER_BAND = {
    'novice': (168, 32, 28, 255),   # RED, reused from the 1A placeholder
    'adept': (60, 24, 90, 255),     # deep violet
    'master': GOLD,
}

SCROLLS = {
    'fire_stream': 'novice', 'fireball_barrage': 'novice', 'flame_knives': 'novice',
    'blazing_ring': 'novice',
    'fire_whip': 'adept', 'fire_blade': 'adept', 'flame_shield': 'adept',
    'leg_forms': 'adept', 'flame_charge': 'adept',
    'fire_breathing': 'master', 'jet_propulsion': 'master', 'lightning': 'master',
}


def scroll(name, tier):
    img = Image.new('RGBA', (16, 16), PARCHMENT)
    d = ImageDraw.Draw(img)
    band = TIER_BAND[tier]
    d.rectangle([0, 6, 15, 9], fill=band)
    d.rectangle([1, 0, 14, 2], fill=GOLD_DARK)
    d.rectangle([1, 13, 14, 15], fill=GOLD_DARK)
    img.save(os.path.join(OUT, 'scroll_' + name + '.png'))


# ---------------------------------------------------------------------------------------------
# Plan 1E Task 10: weapon icons (Fire spec section 5). Every sprite is built along the vanilla
# tool diagonal (grip bottom-left, business end top-right) so item/handheld holds it correctly,
# then given a one-pixel dark outline. _diag walks the diagonal (x0+i, y0-i) and each strand is
# shifted sideways by dx, which gives clean 45-degree stair-step bands.
# ---------------------------------------------------------------------------------------------
OUTLINE = (28, 24, 30, 255)
STEEL_W = (238, 242, 248, 255)
STEEL = (184, 190, 202, 255)
STEEL_D = (116, 122, 138, 255)
IRON_D = (78, 82, 96, 255)
IRON = (104, 108, 122, 255)
HAFT = (138, 92, 52, 255)
HAFT_D = (96, 62, 36, 255)
LEATHER = (46, 38, 40, 255)
CRIMSON = (178, 34, 30, 255)
CRIMSON_D = (118, 22, 24, 255)
HORN = (216, 182, 122, 255)
HORN_D = (164, 128, 80, 255)
STRING = (244, 240, 232, 255)
FLAME_RED = (222, 70, 26, 255)
FLAME_ORANGE = (255, 164, 46, 255)
FLAME_YELLOW = (255, 228, 120, 255)


def _px(img, x, y, color):
    if 0 <= x < 16 and 0 <= y < 16:
        img.putpixel((x, y), color)


def _diag(img, x0, y0, strands):
    for dx, i0, i1, color in strands:
        for i in range(i0, i1 + 1):
            _px(img, x0 + i + dx, y0 - i, color)


def _perp(img, cx, cy, k0, k1, color):
    """A short bar across the blade axis (the handguard): cells (cx+k, cy+k)."""
    for k in range(k0, k1 + 1):
        _px(img, cx + k, cy + k, color)


def _line(img, p0, p1, color):
    x0, y0 = p0
    x1, y1 = p1
    n = max(abs(x1 - x0), abs(y1 - y0))
    for k in range(n + 1):
        t = k / n if n else 0
        _px(img, round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t), color)


def _outline(img):
    src = img.copy()
    for y in range(16):
        for x in range(16):
            if src.getpixel((x, y))[3] != 0:
                continue
            for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if 0 <= nx < 16 and 0 <= ny < 16 and src.getpixel((nx, ny))[3] != 0:
                    img.putpixel((x, y), OUTLINE)
                    break


def _blank():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def _save(img, name):
    img.save(os.path.join(OUT, name + '.png'))


def dao():
    """Zuko's dao: a slim, slightly curved single-edged blade, gold guard, crimson-wrapped hilt."""
    img = _blank()
    _diag(img, 1, 14, [(0, 0, 0, GOLD), (0, 1, 1, CRIMSON), (0, 2, 2, LEATHER), (0, 3, 3, CRIMSON),
                        (0, 4, 4, LEATHER), (1, 1, 4, LEATHER)])
    _perp(img, 6, 9, -2, 2, GOLD)
    _perp(img, 6, 10, -1, 1, GOLD_DARK)
    # blade: light edge / steel body / dark spine; the tip drifts toward the spine = the curve
    _diag(img, 1, 14, [(-1, 6, 12, STEEL_W), (0, 6, 12, STEEL), (1, 6, 11, STEEL_D)])
    _diag(img, 1, 14, [(1, 12, 12, STEEL), (2, 12, 12, STEEL_D)])
    _outline(img)
    _save(img, 'fire_dao')


def dadao():
    """Dadao: a large single-edged broadsword whose blade swells toward a square-cut cleaver tip."""
    img = _blank()
    _diag(img, 1, 14, [(0, 0, 0, CRIMSON_D), (0, 1, 4, LEATHER), (1, 1, 4, CRIMSON_D)])
    _perp(img, 5, 10, -2, 2, GOLD_DARK)
    for i in range(5, 12):
        lo, hi = (-1, 1) if i <= 7 else (-2, 2)
        for dx in range(lo, hi + 1):
            c = STEEL_W if dx == lo else (IRON_D if dx == hi else (STEEL if dx < hi - 1 else STEEL_D))
            _px(img, 1 + i + dx, 14 - i, c)
    # square-cut cleaver end (the dadao has no pointed tip)
    for dx, c in ((-1, STEEL_W), (0, STEEL), (1, STEEL_D), (2, IRON_D)):
        _px(img, 1 + 12 + dx, 14 - 12, c)
    _px(img, 14, 1, STEEL_W)
    _outline(img)
    _save(img, 'dadao')


def spear():
    """Spear: wooden haft, leaf head, and the red tuft below the head (Fire spec section 5)."""
    img = _blank()
    _diag(img, 1, 14, [(0, 0, 8, HAFT), (1, 1, 8, HAFT_D)])
    _diag(img, 1, 14, [(0, 8, 8, GOLD_DARK), (1, 8, 8, GOLD_DARK)])   # socket
    # broad leaf-shaped head: widest at its middle, light edge on the upper-left, dark on the lower-right
    for i, (lo, hi) in {9: (0, 1), 10: (-1, 2), 11: (-1, 2), 12: (-1, 1), 13: (0, 0)}.items():
        for dx in range(lo, hi + 1):
            c = STEEL_W if dx == lo else (STEEL_D if dx == hi else STEEL)
            _px(img, 1 + i + dx, 14 - i, c)
    # the red tuft hangs just below the head: a bound knot with two streaming tails
    for x, y, c in ((8, 7, CRIMSON), (7, 7, CRIMSON), (9, 7, CRIMSON_D), (8, 8, CRIMSON), (7, 8, CRIMSON),
                    (6, 8, CRIMSON_D), (7, 9, CRIMSON_D), (9, 8, CRIMSON_D), (10, 8, CRIMSON_D)):
        _px(img, x, y, c)
    _outline(img)
    _save(img, 'spear')


def jii():
    """Jii: a halberd-spear with a crescent blade swept off one side of a spear point."""
    img = _blank()
    _diag(img, 1, 14, [(0, 0, 8, HAFT), (1, 1, 8, HAFT_D)])
    _diag(img, 1, 14, [(0, 7, 7, GOLD), (1, 7, 7, GOLD_DARK)])         # socket ring
    # spear point on the axis
    _diag(img, 1, 14, [(0, 8, 13, STEEL), (-1, 9, 11, STEEL_W)])
    # crescent: an arc swept off the lower-right, tips curling back toward the point
    for x, y, c in ((10, 9, STEEL_D), (11, 9, STEEL_D), (12, 8, STEEL_D), (13, 8, STEEL), (13, 7, STEEL),
                    (14, 6, STEEL_W), (14, 5, STEEL_W), (13, 4, STEEL_W), (10, 8, STEEL_D),
                    (11, 8, STEEL), (12, 7, STEEL), (12, 6, STEEL_W)):
        _px(img, x, y, c)
    _outline(img)
    _save(img, 'jii')


def kanabo():
    """Kanabo: a spiked iron-studded club, thin grip swelling into a heavy head."""
    img = _blank()
    _diag(img, 1, 14, [(0, 0, 0, CRIMSON_D), (0, 1, 5, HAFT), (1, 1, 5, HAFT_D)])
    heads = {6: (-1, 1), 7: (-2, 2), 8: (-3, 2), 9: (-3, 3), 10: (-3, 3), 11: (-2, 3), 12: (-1, 2)}
    for i, (a, b) in heads.items():
        for dx in range(a, b + 1):
            c = IRON_D if dx >= 2 else (STEEL_D if dx >= 0 else IRON)
            _px(img, 1 + i + dx, 14 - i, c)
    # studs on the head and spikes that break the silhouette
    for x, y, c in ((7, 8, STEEL_W), (9, 7, STEEL), (11, 6, STEEL_W), (8, 5, STEEL), (10, 4, STEEL_W),
                    (12, 3, STEEL), (11, 8, STEEL)):
        _px(img, x, y, c)
    _outline(img)
    for x, y in ((6, 6), (7, 2), (10, 1), (14, 5), (14, 8), (4, 8)):          # spike tips
        _px(img, x, y, STEEL_W)
    _outline(img)
    _save(img, 'kanabo')


def composite_bow(pull=0):
    """Yuyan Archer composite (horn and sinew) bow: tan recurved limbs, crimson grip wrap, white
    string. pull 0 = at rest (string is the straight chord); 1..3 = the three vanilla-style draw
    stages (item model names pulling_0..2), with an arrow nocked and the string drawn back."""
    import math
    img = _blank()
    cx, cy, r = 13.0, 13.0, 11.0
    seen = set()
    for k in range(0, 91, 3):
        a = math.radians(90 + k)
        x, y = round(cx + r * math.cos(a)), round(cy - r * math.sin(a))
        if (x, y) in seen:
            continue
        seen.add((x, y))
        _px(img, x, y, HORN)
        _px(img, x + 1, y + 1, HORN_D)     # inner edge, for roundness
    for x, y in ((13, 2), (14, 2), (15, 1), (2, 13), (2, 14), (1, 15)):      # recurved tips
        _px(img, x, y, HORN_D)
    for x, y in ((4, 4), (5, 4), (4, 5), (5, 5), (6, 3), (3, 6)):             # grip wrap
        _px(img, x, y, CRIMSON)
    _outline(img)
    top, bottom = (13, 2), (2, 13)
    if pull == 0:
        _line(img, top, bottom, STRING)
    else:
        nock = {1: (9, 9), 2: (10, 10), 3: (11, 11)}[pull]
        _line(img, top, nock, STRING)
        _line(img, nock, bottom, STRING)
        _line(img, (nock[0] - 1, nock[1] - 1), (2, 2), HAFT)                  # arrow shaft
        _px(img, 1, 1, STEEL_W)
        _px(img, 2, 1, STEEL)
        _px(img, 1, 2, STEEL)
        _px(img, nock[0] - 1, nock[1], CRIMSON)                               # fletching
        _px(img, nock[0], nock[1] - 1, CRIMSON)
    _save(img, 'composite_bow' if pull == 0 else 'composite_bow_pulling_%d' % (pull - 1))


def flaming_arrow():
    """Yuyan Archer ammunition: a wooden shaft, crimson fletching, and a burning head."""
    img = _blank()
    _diag(img, 1, 14, [(0, 1, 10, HAFT), (0, 11, 11, STEEL)])
    _diag(img, 1, 14, [(-1, 0, 2, CRIMSON), (1, 0, 2, CRIMSON_D), (0, 0, 0, STEEL_W)])
    _outline(img)
    # flames over the head (drawn after the outline so they stay bright)
    for x, y, c in ((12, 3, FLAME_RED), (13, 2, FLAME_ORANGE), (14, 1, FLAME_YELLOW), (13, 1, FLAME_ORANGE),
                    (14, 2, FLAME_RED), (12, 2, FLAME_RED), (13, 3, FLAME_RED), (14, 0, FLAME_ORANGE),
                    (12, 1, FLAME_RED), (15, 1, FLAME_RED), (15, 3, FLAME_RED)):
        _px(img, x, y, c)
    _save(img, 'flaming_arrow')


def stiletto():
    """Mai's throwing stiletto: a slim needle blade, small guard, black grip with a crimson cord."""
    img = _blank()
    _diag(img, 1, 14, [(0, 0, 0, CRIMSON), (0, 1, 1, LEATHER), (0, 2, 2, CRIMSON), (0, 3, 3, LEATHER)])
    _perp(img, 5, 10, -1, 1, STEEL_D)
    _diag(img, 1, 14, [(0, 5, 12, STEEL), (-1, 5, 9, STEEL_W), (0, 13, 13, STEEL_W)])
    _outline(img)
    _save(img, 'stiletto')


WEAPON_ICONS = ['fire_dao', 'dadao', 'spear', 'jii', 'kanabo', 'composite_bow',
                'composite_bow_pulling_0', 'composite_bow_pulling_1', 'composite_bow_pulling_2',
                'flaming_arrow', 'stiletto']


def weapons():
    dao()
    dadao()
    spear()
    jii()
    kanabo()
    for pull in (0, 1, 2, 3):
        composite_bow(pull)
    flaming_arrow()
    stiletto()


def main():
    os.makedirs(OUT, exist_ok=True)
    sunstone()
    eternal_flame()
    fire_lord_portrait()
    for name, tier in SCROLLS.items():
        scroll(name, tier)
    weapons()
    print('wrote', 3 + len(SCROLLS) + len(WEAPON_ICONS), 'item textures to', OUT)


if __name__ == '__main__':
    main()
