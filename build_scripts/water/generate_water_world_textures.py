"""Procedural textures for every Plan C block, item and entity (Pillow 10.4).

Canon notes (water spec section 3): carved ice honours family histories, elders and legends;
totem poles show animal spirits; chi-path mannequins carry glowing carved lines; the moon gate
is a circular aperture; Tui is white with a black forehead mark, La black with a white mark.

    python build_scripts/water/generate_water_world_textures.py
"""
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from water_nbt import ROOT, noise

ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures')
BLOCK = os.path.join(ASSETS, 'block')
ITEM = os.path.join(ASSETS, 'item')
ENTITY = os.path.join(ASSETS, 'entity')

ICE = (160, 196, 232, 255)
ICE_LIGHT = (206, 228, 250, 255)
ICE_DEEP = (96, 140, 200, 255)
SPRUCE = (104, 78, 48, 255)
SPRUCE_DARK = (72, 52, 30, 255)
BONE = (228, 222, 196, 255)
PAINT_RED = (170, 52, 40, 255)
PAINT_BLUE = (40, 84, 160, 255)
STONE = (206, 204, 196, 255)
STONE_DARK = (150, 148, 140, 255)
CHI_GLOW = (120, 230, 255, 255)
CHI_DIM = (70, 110, 140, 255)
MOSS = (84, 110, 50, 255)
ROOT_BROWN = (92, 66, 40, 255)
PARCHMENT = (226, 210, 170, 255)
ROD = (110, 80, 50, 255)
TIER_BAND = {'novice': (60, 110, 190, 255), 'adept': (90, 60, 170, 255),
             'hama': (120, 20, 30, 255)}

NOVICE = ['stream_the_water', 'water_bullet', 'water_whip', 'water_shield', 'ice_claws']
ADEPT = ['water_cloak', 'ice_spear', 'ice_prison', 'ice_sled', 'ice_breath', 'water_spout',
         'water_rings']


def base(color, salt, spread=10, size=16):
    img = Image.new('RGBA', (size, size), color)
    px = img.load()
    r, g, b, a = color
    for x in range(size):
        for y in range(size):
            n = int((noise(x, y, salt) - 0.5) * 2 * spread)
            px[x, y] = (max(0, min(255, r + n)), max(0, min(255, g + n)),
                        max(0, min(255, b + n)), a)
    return img


def save(img, folder, name):
    os.makedirs(folder, exist_ok=True)
    img.save(os.path.join(folder, name + '.png'))


# --- the decorative family: hand-laid 16x16 pixel art -----------------------------------------
# Each carving is an ASCII map. Ice carvings mark the RECESS with 'c'; carve() shades it as a
# cut into the ice lit from the upper left: the recess floor is deep blue, its upper/left lip
# falls in shadow and its lower/right lip catches a frosted highlight, so the motif reads as
# engraved at block scale instead of as a flat drawing.

ICE_BASE = (136, 176, 246)   # vanilla packed ice averages (141, 180, 250): carvings sit in it
ICE_FROST = (190, 216, 252)
ICE_FLOOR = (66, 108, 200)
ICE_SHADOW = (36, 66, 148)
ICE_GLINT = (226, 240, 255)

# The Water Tribe emblem (water spec section 3, "legend: Tui, the moon spirit"): a crescent moon
# riding above the tribe's waves.
MOON_MAP = [
    '................',
    '.c............c.',
    '.c............c.',
    '..c..........c..',
    '..cc........cc..',
    '...ccc....ccc...',
    '....cccccccc....',
    '......cccc......',
    '................',
    '..cc....cc....c.',
    '.c..c..c..c..c..',
    'c....cc....cc...',
    '................',
    '...cc....cc....c',
    '..c..c..c..c..c.',
    '.c....cc....cc..',
]

# Family history: the tribe's rolling wave, three crests that curl over on themselves.
WAVE_MAP = [
    '................',
    '..ccc.....ccc...',
    '.c...c...c...c..',
    '.c.c.c...c.c.c..',
    '.cc..c...cc..c..',
    '.....cc.....cc..',
    'cccccc.ccccc.ccc',
    '................',
    '.....ccc.....ccc',
    '....c...c...c...',
    '....c.c.c...c.c.',
    '....cc..c...cc..',
    '.........cc.....',
    'ccccccccc.ccccc.',
    '................',
    '................',
]

# An elder: the warrior's topknot, a strong brow, closed eyes, the long beard of the old masters.
ANCESTOR_MAP = [
    '.......cc.......',
    '......c..c......',
    '.......cc.......',
    '....cccccccc....',
    '...c........c...',
    '...c.cc..cc.c...',
    '...c........c...',
    '..cc...cc...cc..',
    '...c...cc...c...',
    '...c..c..c..c...',
    '...cc.cccc.cc...',
    '....c.c..c.c....',
    '....cc....cc....',
    '.....c.cc.c.....',
    '......c..c......',
    '.......cc.......',
]


def _clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c) + (255,)


def _mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def ice_base(salt):
    """Clear blue ice: faint diagonal frost streaks over a gentle vertical gradient."""
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            c = _mix(ICE_BASE, ICE_FROST, 0.10 + 0.25 * (1 - y / 15.0))
            if (x + 2 * y + int(noise(x, y, salt) * 3)) % 11 == 0:
                c = _mix(c, ICE_FROST, 0.55)
            n = (noise(x, y, salt + 1) - 0.5) * 10
            px[x, y] = _clamp((c[0] + n, c[1] + n, c[2] + n))
    return img


def bevel(img):
    """A cut block edge: frosted top and left rims, a blue shadow along the bottom and right."""
    px = img.load()
    for i in range(16):
        px[i, 0] = _clamp(_mix(px[i, 0][:3], ICE_GLINT, 0.35))
        px[0, i] = _clamp(_mix(px[0, i][:3], ICE_GLINT, 0.25))
        px[i, 15] = _clamp(_mix(px[i, 15][:3], ICE_SHADOW, 0.30))
        px[15, i] = _clamp(_mix(px[15, i][:3], ICE_SHADOW, 0.25))
    return img


def carve(img, rows):
    px = img.load()
    cut = {(x, y) for y, row in enumerate(rows) for x, ch in enumerate(row) if ch == 'c'}
    for (x, y) in cut:
        shade = ICE_FLOOR
        if (x, y - 1) not in cut or (x - 1, y) not in cut:
            shade = _mix(ICE_FLOOR, ICE_SHADOW, 0.7)
        px[x, y] = _clamp(shade)
    for (x, y) in cut:          # the lip below / right of each cut catches the light
        for q in ((x + 1, y), (x, y + 1)):
            if q not in cut and 0 <= q[0] < 16 and 0 <= q[1] < 16:
                px[q] = _clamp(_mix(px[q][:3], ICE_GLINT, 0.7))
    return img


def carved_ice(name, motif):
    rows = {'wave': WAVE_MAP, 'moon': MOON_MAP, 'ancestor': ANCESTOR_MAP}[motif]
    save(carve(bevel(ice_base(11)), rows), BLOCK, name)


def carved_ice_side():
    save(bevel(ice_base(12)), BLOCK, 'water_carved_ice_side')


# Totem poles of animal spirits (water spec section 3). Painted carved spruce: blue and white
# are the tribe's colours, red marks mouths and the carved rings between spirits.
TOTEM_COLORS = {
    'W': (122, 90, 56), 'w': (84, 60, 36), 'l': (156, 120, 80), 'K': (26, 26, 34),
    'H': (236, 236, 226), 'U': (44, 96, 176), 'u': (90, 150, 214), 'R': (172, 46, 38),
    'r': (120, 30, 26),
}

# Base: the wolf, ears up, a long muzzle and bared teeth.
WOLF = [
    'wUUwWWWWWWWWwUUw',
    'wUuUwWWWWWWwUuUw',
    'wUKuUwWWWWwUuKUw',
    'wUUUUUwwwwUUUUUw',
    'wWUUUUUUUUUUUUWw',
    'wWHHKHWWWWHKHHWw',
    'wWwHHwWllWwHHwWw',
    'wWWwwWWllWWwwWWw',
    'wWWWWWlllllWWWWw',
    'wWWWWWlKKKlWWWWw',
    'wuWWWWlllllWWWuw',
    'wuuWWWWlllWWWuuw',
    'wwRRRRRRRRRRRRww',
    'wwRHRHRHRHRHRHww',
    'wwwrRRRRRRRRrwww',
    'wwwwwwwwwwwwwwww',
]

# Middle: the whale, spout rising, white belly, a fluke curled up behind.
WHALE = [
    'wwwwwwwwwwwwwwww',
    'wWWWWuWuWWWWWWWw',
    'wWWWWWuWWWWWUuUw',
    'wWWWWWuWWWWWWUWw',
    'wWWUUUUUUUWWWUWw',
    'wWUUuuUUUUUUUUWw',
    'wUUHKUUUUUUUUWWw',
    'wUUKKUUUUUUUUWWw',
    'wUUUUUUUUUUUUWWw',
    'wRRRRRRRHHHUUWWw',
    'wWHHHHHHHHHUWWWw',
    'wWWHHHHHHHWWWWWw',
    'wWWWWWWWWWWWWWWw',
    'wrrrrrrrrrrrrrrw',
    'wRRRRRRRRRRRRRRw',
    'wwwwwwwwwwwwwwww',
]

# Top: the owl, ear tufts, ringed eyes, wings spread wide over the pole.
OWL = [
    'wwwwKwwwwwwKwwww',
    'wWWWKKWWWWKKWWWw',
    'wWWUUUUUUUUUUWWw',
    'wWUHHHUUUUHHHUWw',
    'wWUHKHUUUUHKHUWw',
    'wWUHHHURRUHHHUWw',
    'wWWUUUURRUUUUWWw',
    'UuWWUUUUrUUUWWuU',
    'UUuuWUUUUUUWuuUU',
    'HUUUuuUHHUuuUUUH',
    'wHUUUUuHHuUUUUHw',
    'wwHUUUUHHUUUUHww',
    'wwwHHUWHHWUHHwww',
    'wwwwwWWWWWWwwwww',
    'wRRRRRRRRRRRRRRw',
    'wwwwwwwwwwwwwwww',
]


def paint(rows, salt):
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            c = TOTEM_COLORS[ch]
            n = (noise(x, y, salt) - 0.5) * (14 if ch in 'Ww' else 6)
            px[x, y] = _clamp((c[0] + n, c[1] + n, c[2] + n))
    return img


def totem(section):
    rows = {'base': WOLF, 'middle': WHALE, 'top': OWL}[section]
    save(paint(rows, 21 + len(section)), BLOCK, 'water_totem_' + section)


def totem_side():
    """Spruce grain with carved grooves at both edges and the red ring between spirits."""
    rows = []
    for y in range(16):
        if y == 15:
            rows.append('w' * 16)
        elif y == 14:
            rows.append('w' + 'R' * 14 + 'w')
        else:
            rows.append(''.join('w' if x in (0, 15) else
                                ('l' if (x * 7 + y // 5) % 5 == 0 else 'W') for x in range(16)))
    save(paint(rows, 22), BLOCK, 'water_totem_side')


def totem_end():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            c = TOTEM_COLORS['l'] if int(r) % 3 == 0 else TOTEM_COLORS['W']
            if r > 6.8:
                c = TOTEM_COLORS['w']
            n = (noise(x, y, 23) - 0.5) * 8
            px[x, y] = _clamp((c[0] + n, c[1] + n, c[2] + n))
    save(img, BLOCK, 'water_totem_end')


# The moon gate: dressed white stone, faintly blue-veined, its joints picked out in pale grey.
GATE_STONE = (234, 230, 224)   # vanilla quartz averages (235, 229, 222): the gate sits in it
GATE_JOINT = (204, 200, 196)
GATE_VEIN = (196, 214, 236)


def moon_gate():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            c = GATE_STONE
            if (x + y * 3 + int(noise(x, y, 71) * 4)) % 13 == 0:
                c = _mix(c, GATE_VEIN, 0.6)
            if y in (7, 15) or (x == 15 and y < 8) or (x == 7 and y >= 8):
                c = GATE_JOINT
            n = (noise(x, y, 72) - 0.5) * 8
            px[x, y] = _clamp((c[0] + n, c[1] + n, c[2] + n))
    save(img, BLOCK, 'water_moon_gate')


def simple(name, color, salt, border=None):
    img = base(color, salt)
    if border:
        ImageDraw.Draw(img).rectangle([0, 0, 15, 15], outline=border)
    save(img, BLOCK, name)


def target(name, lit):
    img = base(SPRUCE, 31)
    d = ImageDraw.Draw(img)
    ring = CHI_GLOW if lit else BONE
    d.ellipse([2, 2, 13, 13], outline=ring)
    d.ellipse([5, 5, 10, 10], outline=ring)
    d.point((7, 7), fill=PAINT_RED)
    save(img, BLOCK, name)


def chi_node(name, lit):
    img = base(BONE, 41, spread=6)
    d = ImageDraw.Draw(img)
    line = CHI_GLOW if lit else CHI_DIM
    d.line([0, 8, 15, 8], fill=line)
    d.line([8, 0, 8, 15], fill=line)
    d.ellipse([6, 6, 10, 10], fill=line)
    save(img, BLOCK, name)


def mannequin(face):
    img = base(BONE, 51, spread=6)
    d = ImageDraw.Draw(img)
    if face == 'front':          # the carved figure's head and the start of its chi lines
        d.ellipse([5, 1, 10, 6], outline=SPRUCE_DARK)
        d.line([7, 6, 7, 14], fill=CHI_DIM)
        d.line([3, 8, 12, 8], fill=CHI_DIM)
    save(img, BLOCK, 'water_chi_mannequin_' + face)


def lock_front():
    img = base(ICE_DEEP, 61)
    d = ImageDraw.Draw(img)
    d.rectangle([1, 1, 14, 14], outline=ICE_LIGHT)
    for x in range(3, 13, 3):    # the rising water the stone commands
        d.line([x, 11, x + 1, 4], fill=ICE_LIGHT)
    save(img, BLOCK, 'water_canal_lock_stone_front')


def scroll(name, tier):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 3, 13, 12], fill=PARCHMENT)
    d.rectangle([2, 7, 13, 8], fill=TIER_BAND[tier])
    d.rectangle([1, 2, 14, 3], fill=ROD)
    d.rectangle([1, 12, 14, 13], fill=ROD)
    if tier == 'hama':           # a dark stain: the scroll of a forbidden art
        d.point((5, 5), fill=TIER_BAND['hama'])
        d.point((10, 10), fill=TIER_BAND['hama'])
    save(img, ITEM, name)


def koi(name, body, mark):
    """32x32 on CodModel's UV layout (verified: head texOffs(11,0), box 2x4x3): body colour
    everywhere, the contrasting forehead mark over the head's top and front faces."""
    img = Image.new('RGBA', (32, 32), body)
    d = ImageDraw.Draw(img)
    d.rectangle([14, 0, 15, 2], fill=mark)
    d.rectangle([14, 3, 15, 5], fill=mark)
    save(img, ENTITY, name)


def main():
    carved_ice('water_carved_ice_wave', 'wave')
    carved_ice('water_carved_ice_moon', 'moon')
    carved_ice('water_carved_ice_ancestor', 'ancestor')
    carved_ice_side()
    for section in ('base', 'middle', 'top'):
        totem(section)
    totem_side()
    totem_end()
    moon_gate()
    simple('water_moon_gate_threshold_top', STONE_DARK, 72, border=BONE)
    target('water_training_target', False)
    target('water_training_target_lit', True)
    simple('water_masters_lectern_side', SPRUCE, 81)
    simple('water_masters_lectern_top', PARCHMENT, 82, border=SPRUCE_DARK)
    img = base(SPRUCE, 83)
    ImageDraw.Draw(img).ellipse([4, 4, 11, 11], outline=PAINT_BLUE)
    save(img, BLOCK, 'water_masters_lectern_front')
    for face in ('front', 'side', 'top'):
        mannequin(face)
    chi_node('water_chi_node', False)
    chi_node('water_chi_node_lit', True)
    lock_front()
    simple('water_canal_lock_stone_side', ICE_DEEP, 62, border=ICE)
    simple('water_canal_lock_gate', ICE_DEEP, 63, border=ICE_LIGHT)
    simple('water_swamp_elder_seat_side', ROOT_BROWN, 91)
    simple('water_swamp_elder_seat_top', MOSS, 92)
    img = base(ROOT_BROWN, 93)
    ImageDraw.Draw(img).line([2, 12, 13, 12], fill=MOSS)
    save(img, BLOCK, 'water_swamp_elder_seat_front')
    for n in NOVICE:
        scroll('scroll_' + n, 'novice')
    for n in ADEPT:
        scroll('scroll_' + n, 'adept')
    scroll('hama_scroll', 'hama')
    koi('water_spirit_koi_tui', (236, 236, 230, 255), (20, 20, 24, 255))
    koi('water_spirit_koi_la', (24, 24, 28, 255), (236, 236, 230, 255))
    print('wrote Plan C textures under', os.path.relpath(ASSETS, ROOT))


if __name__ == '__main__':
    main()
