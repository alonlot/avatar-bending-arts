"""Earth Kingdom armor (earth spec 5): worn layer sheets (64x32 ``<material>_layer_1/2.png``),
sculpted headgear (geometry JSON + 64x64 textures), one 16x16 icon and one item model per piece.

    python build_scripts/earth/generate_earth_armor_textures.py

Worn sheets follow vanilla's humanoid armor UV net (earth_pixels.faces). Helmets with a canon
silhouette (the pointed conical army helmet, the conical straw hat, the Dai Li official's summer
hat, the Kyoshi Warrior headdress) are real 3D shapes: this script writes their boxes to
``assets/avatarbending/headgear/earth_headgear.json``, which ``client.earth.EarthHeadgear`` turns into
armor models, and paints each box's UV net into
``textures/models/armor/headgear/<style>_<material>.png``. The JSON is the single source of truth
for the geometry; the Java side never repeats a number.

Palette keys: L/B/D cloth light/base/dark; P/p plate light/dark; T/t trim light/dark; A/a accent
light/dark; W/w wrap light/dark; S strap/brass; G lens; g glint; K/k leather/boot; H/h headgear.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_garments import GARMENT_FOR, GARMENTS  # noqa: E402
from earth_pixels import (ARM, ASSETS, BODY, HAT, HEAD, LEG, TEX_ARMOR, TEX_ITEM, emblem, faces,  # noqa: E402
                          fill_rect, grid, hline, item_model, new, put, ramp, save, shade, vline,
                          write_json)

OUTLINE = (30, 24, 20)
GEO_PATH = os.path.join(ASSETS, 'headgear', 'earth_headgear.json')  # not geo/: GeckoLib parses that folder
HEADGEAR_DIR = os.path.join(TEX_ARMOR, 'headgear')
GARMENT_DIR = os.path.join(TEX_ARMOR, 'garments')
CLEAR = (0, 0, 0, 0)


def rgb(c):
    return tuple(c[:3])


def pal(**kw):
    """A full palette from a few named colours; missing keys are derived."""
    p = dict(kw)
    p.setdefault('L', rgb(shade(p['B'], 26)))
    p.setdefault('D', rgb(shade(p['B'], -28)))
    p.setdefault('P', p['B'])
    p.setdefault('p', rgb(shade(p['P'], -34)))
    p.setdefault('T', (222, 184, 64))
    p.setdefault('t', rgb(shade(p['T'], -50)))
    p.setdefault('A', p['T'])
    p.setdefault('a', p['t'])
    p.setdefault('W', p['L'])
    p.setdefault('w', p['D'])
    p.setdefault('K', (92, 64, 40))
    p.setdefault('k', (58, 40, 26))
    p.setdefault('S', (178, 132, 58))
    p.setdefault('G', (40, 46, 52))
    p.setdefault('g', (156, 196, 206))
    p.setdefault('H', p['P'])
    p.setdefault('h', rgb(shade(p['H'], -36)))
    return p


# ------------------------------------------------------------------------------------------
# Palettes, one per material (earth spec 5 colours; "colour reads class": lighter = wealthier)
# ------------------------------------------------------------------------------------------
PALETTES = {
    # green tunic, beige lamellar, yellow touches; the iconic common soldier
    'earth_army_bender': pal(B=(76, 116, 60), P=(206, 186, 138), T=(226, 186, 62), H=(196, 176, 128)),
    # olive drab, heavier plate, a cloth headdress under the helmet, boots
    'earth_army_nonbender': pal(B=(72, 80, 44), P=(126, 128, 80), T=(176, 150, 92), H=(120, 122, 78),
                                W=(150, 140, 100), w=(110, 100, 70)),
    # officers wear yellow armor instead of the standard green
    'earth_officer': pal(B=(70, 108, 56), P=(224, 186, 76), p=(160, 122, 38), T=(116, 70, 36),
                         H=(222, 184, 72), A=(70, 108, 56)),
    # Omashu: the lighter leaf green; its marks are a brown leather brim and a brown sash over the cuirass
    'omashu_leaf_green': pal(B=(106, 166, 72), P=(214, 214, 156), T=(230, 196, 86), H=(118, 172, 84),
                             R=(116, 78, 46), SA=(112, 74, 42)),
    # Ba Sing Se mixed: dark green tunic, light green plates, brown sleeves and tassets, yellow trim
    'ba_sing_se_mixed': pal(B=(46, 80, 48), P=(144, 180, 106), T=(222, 186, 72), K=(118, 82, 48),
                            H=(132, 168, 98), SL=(120, 82, 48), TP=(124, 86, 50), TB=(104, 72, 42)),
    # elite palace guard: deep green plate, heavy gold
    'royal_earthbender_guard': pal(B=(36, 64, 44), P=(64, 104, 68), T=(236, 198, 84), H=(60, 98, 64),
                                   royal=True),
    # Dai Li: near-black green court robe, mandarin square, black lacquered hat
    'dai_li': pal(B=(36, 56, 42), L=(56, 82, 60), D=(22, 34, 26), P=(206, 180, 118), T=(196, 160, 72),
                  H=(30, 30, 32), h=(14, 14, 16), A=(150, 34, 30)),
    # Kyoshi Warriors: green kimono armour, gold plates, white face, red of honour
    'kyoshi_warrior': pal(B=(66, 128, 72), P=(218, 180, 84), p=(160, 120, 44), T=(232, 200, 96),
                          A=(176, 40, 36), a=(120, 24, 24), K=(40, 52, 40), k=(26, 34, 26),
                          H=(222, 184, 82)),
    'si_wong_sandbender': pal(L=(226, 196, 140), B=(196, 160, 104), D=(146, 112, 68), T=(122, 84, 48),
                              t=(88, 58, 32), A=(88, 120, 66), a=(58, 86, 44), W=(176, 140, 92),
                              w=(128, 96, 58)),
    # farmer / refugee: brown tunic, green trousers, straw hat
    'earth_farmer': pal(B=(128, 98, 62), P=(104, 124, 68), T=(196, 170, 104), H=(214, 186, 110),
                        h=(160, 132, 70), K=(150, 120, 72), k=(104, 80, 46)),
    # Metal Clan (Zaofu): green, grey and black, clean lines, metal jewellery
    'metal_clan': pal(B=(62, 100, 70), P=(156, 162, 168), p=(104, 110, 118), T=(200, 206, 212),
                      K=(34, 36, 40), k=(20, 20, 24), H=(150, 156, 162)),
}

# material -> (body style, headgear style or None, pieces)
SETS = {
    'earth_army_bender': ('lamellar', 'conical_helmet', ['helmet', 'chestplate', 'leggings']),
    'earth_army_nonbender': ('lamellar_heavy', 'conical_helmet', ['helmet', 'chestplate', 'leggings', 'boots']),
    'earth_officer': ('lamellar_heavy', 'conical_helmet', ['helmet', 'chestplate', 'leggings', 'boots']),
    'omashu_leaf_green': ('lamellar', 'conical_helmet', ['helmet', 'chestplate', 'leggings']),
    'ba_sing_se_mixed': ('lamellar', 'conical_helmet', ['helmet', 'chestplate', 'leggings']),
    'royal_earthbender_guard': ('lamellar_royal', 'conical_helmet', ['helmet', 'chestplate', 'leggings']),
    'dai_li': ('robe', 'dai_li_hat', ['helmet', 'chestplate', 'leggings']),
    'kyoshi_warrior': ('kimono', 'kyoshi_headdress', ['helmet', 'chestplate', 'leggings', 'boots']),
    'si_wong_sandbender': ('desert', None, ['helmet', 'chestplate', 'leggings', 'boots']),
    'earth_farmer': ('peasant', 'straw_hat', ['helmet', 'chestplate', 'leggings', 'boots']),
    'metal_clan': ('metal', None, ['helmet', 'chestplate', 'leggings', 'boots']),
}

# item ids that do not follow <material>_<piece>
ITEM_ID = {('earth_farmer', 'helmet'): 'conical_straw_hat'}


def item_id(material, piece):
    return ITEM_ID.get((material, piece), material + '_' + piece)


# ------------------------------------------------------------------------------------------
# Shared cloth / plate painters for the 64x32 worn sheets
# ------------------------------------------------------------------------------------------
def cloth(img, x, y, w, h, p, salt, folds=True, top=None, bottom=None):
    ramp(img, x, y, x + w, y + h, top or p['L'], bottom or p['B'], salt=salt, grain=8)
    if folds and w >= 6:
        for fx in (x + 2, x + w - 3):
            vline(img, fx, y + 2, y + h, shade(bottom or p['B'], -18))


def clear(img, x, y, w, h):
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            put(img, xx, yy, CLEAR)


def wraps(img, x, y, w, h, p, salt=0):
    """3px cloth bands climbing one pixel every four across: lit, mid, shadow."""
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            band = (yy * 4 + (xx - x) + salt * 4) // 4 % 3
            put(img, xx, yy, p['W'] if band == 0 else p['B'] if band == 1 else p['w'])


def lamellar(img, x, y, w, h, p, salt=0, rows_h=2):
    """Lamellar plate: rows of small scales, each row lit on top with a dark seam below and
    vertical lacing every 3 px, offset per row."""
    for r, yy in enumerate(range(y, y + h, rows_h)):
        for xx in range(x, x + w):
            for k in range(rows_h):
                if yy + k >= y + h:
                    continue
                c = p['P'] if k == 0 else shade(p['P'], -14)
                if k == rows_h - 1:
                    c = p['p']
                if (xx - x + r) % 3 == 0:
                    c = shade(c, -22)
                put(img, xx, yy + k, shade(c, ((xx * 5 + yy * 3 + salt) % 4 - 1.5) * 2))


def plate(img, x, y, w, h, p, salt=0):
    """Smooth forged plate: lit top edge, dark lower edge."""
    ramp(img, x, y, x + w, y + h, shade(p['P'], 18), p['p'], salt=salt, grain=6)
    hline(img, x, x + w, y, shade(p['P'], 34))
    if h > 3:
        hline(img, x, x + w, y + h - 1, shade(p['p'], -20))


def trim_edges(img, x, y, w, h, c):
    hline(img, x, x + w, y, c)
    hline(img, x, x + w, y + h - 1, c)


# ------------------------------------------------------------------------------------------
# Body styles: layer_1 painter (chest + arms + boots), layer_2 painter (leggings)
# ------------------------------------------------------------------------------------------
def body_lamellar(img, p, pieces, heavy=False, royal=False):
    b = faces(BODY)
    plate_h = 9 if heavy else 8
    for name, (x, y, w, h) in b.items():
        cloth(img, x, y, w, h, p, salt=7)
    for name in ('front', 'back'):
        x, y, w, h = b[name]
        lamellar(img, x, y + 1, w, plate_h, p, salt=3)
        trim_edges(img, x, y + 1, w, plate_h, p['T'])
        hline(img, x, x + w, y + plate_h + 1, p['K'])           # belt
        hline(img, x, x + w, y + plate_h + 2, rgb(shade(p['K'], -24)))
    x, y, w, h = b['front']
    vline(img, x + 3, y, y + 2, p['D'])                         # crossed collar at the neck
    vline(img, x + 4, y, y + 2, p['L'])
    if royal:
        fill_rect(img, x + 1, y + 2, x + 7, y + 8, p['p'], salt=5, grain=4)
        emblem(img, x + 2, y + 2, p['T'])
        for yy in (y + 1, y + 8):
            hline(img, x, x + w, yy, p['T'])
    else:
        emblem(img, x + 2, y + 3, p['T'])
    for name in ('right', 'left'):
        x, y, w, h = b[name]
        lamellar(img, x, y + 1, w, 8, p, salt=9)
    for name, (x, y, w, h) in faces(ARM).items():
        cloth(img, x, y, w, h, p, salt=13, folds=False)
        if name == 'top':
            lamellar(img, x, y, w, h, p, salt=2)
            continue
        if name == 'bottom':
            continue
        sh = 5 if heavy else 4
        lamellar(img, x, y, w, sh, p, salt=2)                   # pauldrons
        hline(img, x, x + w, y + sh, p['T'])
        plate(img, x, y + 8, w, 3, p, salt=4)                    # bracers
        hline(img, x, x + w, y + 8, p['T'])
    if 'boots' in pieces:
        boots_plain(img, p, shin_plate=True)


def legs_lamellar(img, p, pieces, heavy=False, royal=False):
    for name, (x, y, w, h) in faces(BODY).items():
        if name in ('top', 'bottom'):
            continue
        cloth(img, x, y + 8, w, 4, p, salt=19, folds=False)
        hline(img, x, x + w, y + 8, p['K'])
    for name, (x, y, w, h) in faces(LEG).items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, p['D'], salt=23, grain=6)
            continue
        cloth(img, x, y, w, h, p, salt=23, folds=False, top=p['B'], bottom=p['D'])
        if name in ('front', 'back') or heavy:
            th = 6 if heavy else 5
            lamellar(img, x, y, w, th, p, salt=6)                # tassets over the thigh
            hline(img, x, x + w, y + th, p['T'])
        if 'boots' not in pieces:
            # bending troops roll the trousers to the calf: bare feet on the earth
            fill_rect(img, x, y + 7, x + w, y + 8, shade(p['B'], 14), salt=29, grain=6)
            hline(img, x, x + w, y + 8, p['D'])
            clear(img, x, y + 9, w, h - 9)
    if royal:
        x, y, w, h = faces(LEG)['front']
        vline(img, x + 1, y, y + 5, p['T'])


def boots_plain(img, p, shin_plate=False):
    for name, (x, y, w, h) in faces(LEG).items():
        if name == 'top':
            continue
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, p['k'], salt=31, grain=6)
            continue
        ramp(img, x, y + 6, x + w, y + h, p['K'], p['k'], salt=31, grain=8)
        hline(img, x, x + w, y + 6, shade(p['K'], 20))
        hline(img, x, x + w, y + h - 1, shade(p['k'], -16))
        if shin_plate and name == 'front':
            plate(img, x, y + 6, w, 4, p, salt=8)
            hline(img, x, x + w, y + 6, p['T'])


def body_robe(img, p, pieces):
    """Dai Li court robe: long dark robe, crossed collar, the rank badge (mandarin square)
    bearing the emblem, wide sleeves with pale cuffs (weapons hidden in them)."""
    b = faces(BODY)
    for name, (x, y, w, h) in b.items():
        cloth(img, x, y, w, h, p, salt=37)
    x, y, w, h = b['front']
    for i in range(4):
        put(img, x + i, y + i, p['P'])
        put(img, x + w - 1 - i, y + i, p['P'])
        put(img, x + w - 1 - i, y + i + 1, shade(p['P'], -40))
    fill_rect(img, x + 1, y + 3, x + 7, y + 9, p['P'], salt=41, grain=6)   # mandarin square
    trim_edges(img, x + 1, y + 3, 6, 6, p['T'])
    vline(img, x + 1, y + 3, y + 9, p['T'])
    vline(img, x + 6, y + 3, y + 9, p['T'])
    emblem(img, x + 2, y + 4, p['D'])
    xb, yb, wb, hb = b['back']
    fill_rect(img, xb + 1, yb + 3, xb + 7, yb + 9, p['P'], salt=43, grain=6)
    emblem(img, xb + 2, yb + 4, p['D'])
    for name in ('front', 'back', 'right', 'left'):
        fx, fy, fw, fh = b[name]
        hline(img, fx, fx + fw, fy + 10, p['D'])
        hline(img, fx, fx + fw, fy + 9, shade(p['D'], 18))
    for name, (x, y, w, h) in faces(ARM).items():
        cloth(img, x, y, w, h, p, salt=47, folds=False)
        if name in ('top', 'bottom'):
            continue
        fill_rect(img, x, y + 9, x + w, y + 12, p['P'], salt=49, grain=8)
        hline(img, x, x + w, y + 9, p['T'])


def legs_robe(img, p, pieces):
    for name, (x, y, w, h) in faces(BODY).items():
        if name in ('top', 'bottom'):
            continue
        cloth(img, x, y + 8, w, 4, p, salt=53, folds=False)
    for name, (x, y, w, h) in faces(LEG).items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, p['D'], salt=55, grain=6)
            continue
        cloth(img, x, y, w, h, p, salt=55, folds=False, top=p['B'], bottom=p['D'])
        if name in ('front', 'back'):
            vline(img, x + 1, y, y + h, shade(p['D'], -8))
        hline(img, x, x + w, y + h - 1, p['T'])


def body_kimono(img, p, pieces):
    """Kyoshi Warrior: green armoured kimono, gold plates on chest and shoulders, dark obi."""
    b = faces(BODY)
    for name, (x, y, w, h) in b.items():
        cloth(img, x, y, w, h, p, salt=61)
    x, y, w, h = b['front']
    for i in range(5):
        put(img, x + i, y + i, p['T'])
        put(img, x + w - 1 - i, y + i, p['T'])
    plate(img, x + 1, y + 4, w - 2, 4, p, salt=63)
    hline(img, x + 1, x + w - 1, y + 6, p['p'])
    put(img, x + 3, y + 5, p['a'])
    put(img, x + 4, y + 5, p['a'])
    for name in ('front', 'back', 'right', 'left'):
        fx, fy, fw, fh = b[name]
        fill_rect(img, fx, fy + 8, fx + fw, fy + 10, p['K'], salt=67, grain=6)
        hline(img, fx, fx + fw, fy + 9, p['A'])
    for name, (x, y, w, h) in faces(ARM).items():
        cloth(img, x, y, w, h, p, salt=71, folds=False)
        if name == 'top':
            plate(img, x, y, w, h, p, salt=73)
            continue
        if name == 'bottom':
            continue
        plate(img, x, y, w, 4, p, salt=73)
        hline(img, x, x + w, y + 4, p['p'])
        fill_rect(img, x, y + 8, x + w, y + 12, p['K'], salt=75, grain=6)
        hline(img, x, x + w, y + 8, p['T'])
    if 'boots' in pieces:
        boots_plain(img, p)
        x, y, w, h = faces(LEG)['front']
        hline(img, x, x + w, y + 7, p['T'])


def legs_kimono(img, p, pieces):
    for name, (x, y, w, h) in faces(BODY).items():
        if name in ('top', 'bottom'):
            continue
        fill_rect(img, x, y + 8, x + w, y + 12, p['K'], salt=79, grain=6)
    for name, (x, y, w, h) in faces(LEG).items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, p['D'], salt=81, grain=6)
            continue
        cloth(img, x, y, w, h, p, salt=81, folds=False, top=p['B'], bottom=p['D'])
        if name in ('front', 'back'):
            vline(img, x + 1, y, y + h, shade(p['D'], -10))
            vline(img, x + 3, y + 2, y + h, shade(p['D'], -10))
        plate(img, x, y, w, 3, p, salt=83)
        hline(img, x, x + w, y + 3, p['p'])


def body_desert(img, p, pieces):
    b = faces(BODY)
    for name, (x, y, w, h) in b.items():
        cloth(img, x, y, w, h, p, salt=7)
    x, y, w, h = b['front']
    for i in range(5):
        put(img, x + i, y + i, p['T'])
        put(img, x + w - 1 - i, y + i, p['T'])
        if i < 4:
            put(img, x + w - 1 - i, y + i + 1, p['t'])
    for name in ('front', 'back', 'right', 'left'):
        fx, fy, fw, fh = b[name]
        fill_rect(img, fx, fy + 8, fx + fw, fy + 10, p['A'], salt=11, grain=10)
        hline(img, fx, fx + fw, fy + 10, p['a'])
    put(img, x + 2, y + 10, p['a'])
    put(img, x + 2, y + 11, p['A'])
    for name, (x, y, w, h) in faces(ARM).items():
        cloth(img, x, y, w, h, p, salt=13, folds=False)
        if name not in ('top', 'bottom'):
            wraps(img, x, y + 7, w, h - 7, p, salt=1)
    if 'boots' in pieces:
        for name, (x, y, w, h) in faces(LEG).items():
            if name == 'top':
                continue
            if name == 'bottom':
                fill_rect(img, x, y, x + w, y + h, p['t'], salt=17, grain=8)
                continue
            wraps(img, x, y + 5, w, h - 5, p, salt=2)
            hline(img, x, x + w, y + h - 1, p['t'])


def legs_desert(img, p, pieces):
    for name, (x, y, w, h) in faces(BODY).items():
        if name in ('top', 'bottom'):
            continue
        fill_rect(img, x, y + 8, x + w, y + h, p['D'], salt=19, grain=10)
        hline(img, x, x + w, y + 8, p['a'])
    for name, (x, y, w, h) in faces(LEG).items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, p['D'], salt=23, grain=8)
            continue
        ramp(img, x, y, x + w, y + h, p['D'], shade(p['T'], 6), salt=23, grain=10)
        vline(img, x + (2 if name in ('front', 'back') else 1), y + 1, y + 8, shade(p['T'], -10))
        wraps(img, x, y + 8, w, h - 8, p, salt=4)


def head_desert(img, p):
    """Si Wong: a full head wrap with brass goggles; the wrap's tail hangs at the back."""
    f = faces(HEAD)
    for name, (x, y, w, h) in f.items():
        wraps(img, x, y, w, h, p, salt=3)
    x, y, w, h = f['front']
    fill_rect(img, x, y + 5, x + w, y + h, p['B'], salt=5, grain=10)
    hline(img, x, x + w, y + 5, p['D'])
    for name in ('right', 'left', 'back'):
        fx, fy, fw, fh = f[name]
        hline(img, fx, fx + fw, fy + 3, p['S'])
        hline(img, fx, fx + fw, fy + 4, shade(p['S'], -40))
    hline(img, x, x + w, y + 2, shade(p['S'], -40))
    hline(img, x, x + w, y + 3, p['S'])
    hline(img, x, x + w, y + 4, p['S'])
    for lx in (x + 1, x + 5):
        put(img, lx, y + 3, p['G'])
        put(img, lx + 1, y + 3, p['g'])
        put(img, lx, y + 4, p['G'])
        put(img, lx + 1, y + 4, p['G'])
    hf = faces(HAT)
    hx, hy, hw, hh = hf['front']
    for lx in (hx, hx + 4):
        for dx, dy in ((0, 2), (1, 2), (2, 2), (3, 2), (0, 5), (1, 5), (2, 5), (3, 5),
                       (0, 3), (0, 4), (3, 3), (3, 4)):
            put(img, lx + dx, hy + dy, p['S'] if dy == 2 else shade(p['S'], -30))
    bx, by, bw, bh = hf['back']
    for yy in range(by + 4, by + bh):
        put(img, bx + 5, yy, p['W'] if yy % 2 else p['w'])
        put(img, bx + 6, yy, p['w'])


def body_peasant(img, p, pieces):
    """Farmer / refugee: a plain brown tunic tied with rope, patched; sleeves rolled."""
    b = faces(BODY)
    for name, (x, y, w, h) in b.items():
        cloth(img, x, y, w, h, p, salt=91)
    x, y, w, h = b['front']
    for i in range(4):
        put(img, x + 2 + i // 2, y + i, p['D'])
    fill_rect(img, x + 5, y + 4, x + 7, y + 6, shade(p['B'], -14), salt=93, grain=6)
    put(img, x + 5, y + 4, p['T'])
    for name in ('front', 'back', 'right', 'left'):
        fx, fy, fw, fh = b[name]
        for xx in range(fx, fx + fw):
            put(img, xx, fy + 9, p['T'] if xx % 2 else shade(p['T'], -40))
    put(img, x + 2, y + 10, p['T'])
    put(img, x + 2, y + 11, shade(p['T'], -40))
    for name, (x, y, w, h) in faces(ARM).items():
        cloth(img, x, y, w, h, p, salt=95, folds=False)
        if name in ('top', 'bottom'):
            continue
        hline(img, x, x + w, y + 6, shade(p['B'], 20))
        hline(img, x, x + w, y + 7, p['D'])
        clear(img, x, y + 8, w, h - 8)
    if 'boots' in pieces:                                       # straw sandals with leg ties
        for name, (x, y, w, h) in faces(LEG).items():
            if name == 'top':
                continue
            if name == 'bottom':
                fill_rect(img, x, y, x + w, y + h, p['K'], salt=97, grain=8)
                continue
            hline(img, x, x + w, y + h - 1, p['K'])
            hline(img, x, x + w, y + h - 2, p['k'])
            for yy in (y + 7, y + 9):
                hline(img, x, x + w, yy, p['K'])
            if name == 'front':
                vline(img, x + 1, y + 7, y + h - 2, p['K'])


def legs_peasant(img, p, pieces):
    q = dict(p, L=rgb(shade(p['P'], 22)), B=p['P'], D=rgb(shade(p['P'], -26)))
    for name, (x, y, w, h) in faces(BODY).items():
        if name in ('top', 'bottom'):
            continue
        cloth(img, x, y + 8, w, 4, q, salt=99, folds=False)
    for name, (x, y, w, h) in faces(LEG).items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, q['D'], salt=101, grain=6)
            continue
        cloth(img, x, y, w, h - 3, q, salt=101, folds=False, top=q['B'], bottom=q['D'])
        hline(img, x, x + w, y + 8, shade(q['B'], 18))
        clear(img, x, y + 9, w, h - 9)
        if name == 'front':
            fill_rect(img, x + 1, y + 3, x + 3, y + 5, shade(q['B'], -16), salt=103, grain=4)


def body_metal(img, p, pieces):
    """Metal Clan: clean grey plates over green, black undersuit, metal bracelets."""
    b = faces(BODY)
    blk = dict(p, L=rgb(shade(p['K'], 16)), B=p['K'], D=p['k'])
    for name, (x, y, w, h) in b.items():
        cloth(img, x, y, w, h, blk, salt=111, folds=False)
    x, y, w, h = b['front']
    fill_rect(img, x + 1, y, x + 7, y + 9, p['B'], salt=113, grain=6)
    plate(img, x, y, w, 4, p, salt=115)
    vline(img, x + 3, y + 4, y + 9, p['T'])
    vline(img, x + 4, y + 4, y + 9, p['p'])
    hline(img, x, x + w, y + 9, p['T'])
    xb, yb, wb, hb = b['back']
    plate(img, xb, yb, wb, 4, p, salt=117)
    for name, (x, y, w, h) in faces(ARM).items():
        cloth(img, x, y, w, h, blk, salt=119, folds=False)
        if name == 'top':
            plate(img, x, y, w, h, p, salt=121)
            continue
        if name == 'bottom':
            continue
        plate(img, x, y, w, 3, p, salt=121)
        for yy in (y + 7, y + 9):
            hline(img, x, x + w, yy, p['T'])
    if 'boots' in pieces:
        boots_plain(img, p, shin_plate=True)


def legs_metal(img, p, pieces):
    blk = dict(p, L=rgb(shade(p['K'], 16)), B=p['K'], D=p['k'])
    for name, (x, y, w, h) in faces(BODY).items():
        if name in ('top', 'bottom'):
            continue
        cloth(img, x, y + 8, w, 4, blk, salt=123, folds=False)
        hline(img, x, x + w, y + 8, p['T'])
    for name, (x, y, w, h) in faces(LEG).items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, p['k'], salt=125, grain=6)
            continue
        cloth(img, x, y, w, h, blk, salt=125, folds=False)
        if name in ('front', 'right', 'left'):
            plate(img, x, y + 1, w, 4, p, salt=127)
        if name == 'front':
            vline(img, x + 1, y + 5, y + h, p['B'])


def head_metal_clan(img, p):
    """Metal Clan helmet: a close grey skullcap with a green crest line and cheek plates."""
    f = faces(HEAD)
    for name, (x, y, w, h) in f.items():
        if name == 'bottom':
            continue
        if name == 'top':
            plate(img, x, y, w, h, p, salt=131)
            vline(img, x + 3, y, y + h, p['B'])
            vline(img, x + 4, y, y + h, p['B'])
            continue
        plate(img, x, y, w, 3, p, salt=131)
        hline(img, x, x + w, y + 3, p['T'])
        if name in ('right', 'left'):
            plate(img, x + 2, y + 3, w - 2, 4, p, salt=133)
        if name == 'back':
            plate(img, x, y + 3, w, 3, p, salt=135)
        if name == 'front':
            vline(img, x + 3, y, y + 3, p['B'])
            vline(img, x + 4, y, y + 3, p['B'])


BODY_STYLES = {
    'lamellar': (body_lamellar, legs_lamellar),
    'lamellar_heavy': (lambda i, p, s: body_lamellar(i, p, s, heavy=True),
                       lambda i, p, s: legs_lamellar(i, p, s, heavy=True)),
    'lamellar_royal': (lambda i, p, s: body_lamellar(i, p, s, royal=True),
                       lambda i, p, s: legs_lamellar(i, p, s, royal=True)),
    'robe': (body_robe, legs_robe),
    'kimono': (body_kimono, legs_kimono),
    'desert': (body_desert, legs_desert),
    'peasant': (body_peasant, legs_peasant),
    'metal': (body_metal, legs_metal),
}

# ------------------------------------------------------------------------------------------
# Sculpted headgear. Head-local coordinates: the head box is x -4..4, y -8..0, z -4..4 and the
# face looks toward -z. Each box: name, origin (x, y, z), size (w, h, d) ints, inflate.
# UVs are shelf-packed by this script into a 64x64 sheet.
# ------------------------------------------------------------------------------------------
HEADGEAR = {
    # Earth Army helmet: a pointed metal cone with a flared rim over a skullcap; emblem in front
    'conical_helmet': [
        ('shell', (-4, -8, -4), (8, 8, 8), 1.0),
        ('rim', (-7, -10, -7), (14, 1, 14), 0.0),
        ('tier1', (-5, -13, -5), (10, 3, 10), 0.0),
        ('tier2', (-3.5, -15, -3.5), (7, 2, 7), 0.0),
        ('tier3', (-2, -17, -2), (4, 2, 4), 0.0),
        ('tip', (-1, -19, -1), (2, 2, 2), 0.0),
    ],
    # the conical straw hat: broad for shade, tied under the chin with a string
    'straw_hat': [
        ('shell', (-4, -8, -4), (8, 8, 8), 1.0),
        ('rim', (-8, -10, -8), (16, 1, 16), 0.0),
        ('tier1', (-6, -11, -6), (12, 1, 12), 0.0),
        ('tier2', (-4, -12, -4), (8, 1, 8), 0.0),
        ('tier3', (-2.5, -13, -2.5), (5, 1, 5), 0.0),
        ('tip', (-1, -14, -1), (2, 1, 2), 0.0),
    ],
    # Dai Li: the black official's summer hat - a wide lacquered cone with a knob on top
    'dai_li_hat': [
        ('shell', (-4, -8, -4), (8, 8, 8), 1.0),
        ('rim', (-7, -10, -7), (14, 1, 14), 0.0),
        ('tier1', (-5.5, -12, -5.5), (11, 2, 11), 0.0),
        ('tier2', (-4, -14, -4), (8, 2, 8), 0.0),
        ('tier3', (-2.5, -15, -2.5), (5, 1, 5), 0.0),
        ('tip', (-1, -17, -1), (2, 2, 2), 0.0),
    ],
    # Kyoshi Warrior: a gold headdress - a band, a tall front crest and two side wings - over
    # the white-and-red face paint
    'kyoshi_headdress': [
        ('shell', (-4, -8, -4), (8, 8, 8), 1.0),
        ('band', (-5, -10, -5), (10, 2, 10), 0.0),
        ('crest', (-3, -15, -5.5), (6, 5, 1), 0.0),
        ('crest_top', (-1, -17, -5.5), (2, 2, 1), 0.0),
        ('wing_r', (-6, -12, -2), (1, 4, 4), 0.0),
        ('wing_l', (5, -12, -2), (1, 4, 4), 0.0),
    ],
}

TEX_SIZE = 64


def pack(boxes, tw=None, th=None):
    """Shelf-pack each box's UV net (width 2d+2w, height d+h) into a tw x th sheet."""
    tw = tw or TEX_SIZE
    th = th or TEX_SIZE
    out = {}
    x = y = shelf = 0
    for box in boxes:
        name, size = box[0], box[2] if len(box) == 4 else box[3]
        w, h, d = (int(v) for v in size)
        nw, nh = 2 * d + 2 * w, d + h
        if x + nw > tw:
            x, y, shelf = 0, y + shelf, 0
        if y + nh > th or nw > tw:
            raise ValueError('UVs do not fit in %dx%d' % (tw, th))
        out[name] = (x, y)
        x += nw
        shelf = max(shelf, nh)
    return out


def box_faces(uv, size):
    w, h, d = size
    return faces((uv[0], uv[1], w, h, d))


def paint_tier(img, fc, metal, dark, straw=False, lacquer=False):
    for name, (x, y, w, h) in fc.items():
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, shade(dark, -24), salt=x + y, grain=4)
            continue
        if name == 'top':
            for xx in range(x, x + w):
                for yy in range(y, y + h):
                    if straw:
                        c = shade(metal, 10 if (xx + yy) % 2 else -8)       # woven straw
                        if (abs(xx - (x + w / 2 - 0.5)) + abs(yy - (y + h / 2 - 0.5))) % 3 < 1:
                            c = shade(metal, -22)
                    elif lacquer:
                        c = shade(metal, 22 if (xx - x) == (yy - y) else 0)  # lacquer sheen
                    else:
                        c = shade(metal, ((xx * 7 + yy * 11) % 5 - 2) * 3)
                    put(img, xx, yy, c)
            continue
        light = {'front': 0, 'right': -10, 'left': 6, 'back': -18}[name]
        ramp(img, x, y, x + w, y + h, shade(metal, light + 12), shade(dark, light), salt=x, grain=6)
        if straw:
            for xx in range(x, x + w, 2):
                vline(img, xx, y, y + h, shade(dark, light - 6))


def paint_shell(img, fc, style, material, p):
    """The skullcap under the hat. Its front face stays clear (the player's face shows) except
    for a brow band; the Kyoshi shell carries the face paint."""
    if style == 'kyoshi_headdress':
        white, red, red_d = (238, 236, 228), p['A'], p['a']
        for name, (x, y, w, h) in fc.items():
            if name == 'front':
                fill_rect(img, x, y, x + w, y + h, white, salt=3, grain=4)
                for ex in (x + 1, x + 5):
                    hline(img, ex, ex + 2, y + 2, (40, 30, 26))     # brows
                    hline(img, ex, ex + 2, y + 3, red)              # the red of honour
                    put(img, ex, y + 4, (30, 26, 24))               # eyes
                    put(img, ex + 1, y + 4, (240, 240, 240))
                    hline(img, ex, ex + 2, y + 5, red_d)
                hline(img, x + 3, x + 5, y + 6, red)                # lips
                continue
            if name == 'bottom':
                continue
            fill_rect(img, x, y, x + w, y + (h if name == 'top' else 6), (40, 30, 24), salt=9, grain=8)
        return
    for name, (x, y, w, h) in fc.items():
        if name == 'bottom':
            continue
        if style == 'conical_helmet':
            if material == 'earth_army_nonbender':
                # a cloth headdress under the helmet, falling to the neck at the sides and back
                if name == 'front':
                    fill_rect(img, x, y, x + w, y + 1, p['W'], salt=11, grain=8)
                    hline(img, x, x + w, y + 1, p['w'])
                    vline(img, x, y, y + h, p['W'])
                    vline(img, x + w - 1, y, y + h, p['W'])
                else:
                    fill_rect(img, x, y, x + w, y + h, p['W'], salt=11, grain=10)
                    for yy in range(y + 2, y + h, 3):
                        hline(img, x, x + w, yy, p['w'])
                continue
            if name == 'front':
                # only a thin brow band under the brim: the wearer's face shows below it
                fill_rect(img, x, y, x + w, y + 1, p['H'], salt=13, grain=6)
                hline(img, x, x + w, y + 1, p['T'])
            elif name == 'top':
                fill_rect(img, x, y, x + w, y + h, p['H'], salt=13, grain=6)
            else:
                ramp(img, x, y, x + w, y + 3, p['H'], p['h'], salt=13, grain=6)
                hline(img, x, x + w, y + 3, p['T'])
        elif style == 'straw_hat':
            if name in ('right', 'left'):
                vline(img, x + 4, y + 2, y + h, (196, 180, 140))   # the chin string
            if name == 'front':
                hline(img, x + 1, x + w - 1, y + h - 1, (196, 180, 140))
        elif style == 'dai_li_hat':
            if name in ('right', 'left', 'back', 'top'):
                fill_rect(img, x, y, x + w, y + (h if name == 'top' else 3), (26, 22, 20), salt=15, grain=6)


def headgear_texture(style, material, p, layout, boxes):
    img = new(TEX_SIZE, TEX_SIZE)
    for name, pos, size, infl in boxes:
        fc = box_faces(layout[name], size)
        if name == 'shell':
            paint_shell(img, fc, style, material, p)
            continue
        if style == 'kyoshi_headdress':
            gold = p['H']
            paint_tier(img, fc, gold, p['p'])
            if name == 'crest':
                x, y, w, h = fc['front']
                fill_rect(img, x + 1, y + 1, x + w - 1, y + h - 1, shade(gold, 18), salt=7, grain=4)
                for dx, dy, c in ((2, 2, p['A']), (3, 2, p['A']), (2, 3, p['a']), (3, 3, p['a'])):
                    put(img, x + dx, y + dy, c)                     # a red jewel in the crest
                vline(img, x, y, y + h, p['p'])
                vline(img, x + w - 1, y, y + h, p['p'])
            if name == 'band':
                for f in ('front', 'right', 'left', 'back'):
                    x, y, w, h = fc[f]
                    hline(img, x, x + w, y + h - 1, p['p'])
                    for xx in range(x + 1, x + w, 3):
                        put(img, xx, y, shade(gold, 30))
            continue
        paint_tier(img, fc, p['H'], p['h'], straw=style == 'straw_hat', lacquer=style == 'dai_li_hat')
        if style == 'conical_helmet':
            if name == 'rim' and 'R' in p:                       # a leather brim in a second colour
                for f in fc:
                    paint_tier(img, {f: fc[f]}, p['R'], shade(p['R'], -30))
            if name == 'rim':
                edge = shade(p['R'], 26) if 'R' in p else p['T']      # Omashu: a brown leather brim edge
                for f in ('front', 'right', 'left', 'back'):
                    x, y, w, h = fc[f]
                    hline(img, x, x + w, y, edge)
                x, y, w, h = fc['top']
                hline(img, x, x + w, y, edge)
                hline(img, x, x + w, y + h - 1, edge)
                vline(img, x, y, y + h, edge)
                vline(img, x + w - 1, y, y + h, edge)
            if name == 'tier1':
                x, y, w, h = fc['front']
                grid(img, x + 3, y, ['####', '#..#', '####'], {'#': p['T']})   # the emblem
                put(img, x + 4, y + 1, p['t'])
                put(img, x + 5, y + 1, p['t'])
            if name in ('tier2', 'tier3'):
                for f in ('front', 'right', 'left', 'back'):
                    x, y, w, h = fc[f]
                    hline(img, x, x + w, y + h - 1, p['h'])
            if name == 'tip':
                for f in fc.values():
                    x, y, w, h = f
                    fill_rect(img, x, y, x + w, y + h, p['T'], salt=3, grain=8)
        if style == 'dai_li_hat':
            if name == 'tier1':
                for f in ('front', 'right', 'left', 'back'):
                    x, y, w, h = fc[f]
                    hline(img, x, x + w, y + h - 1, p['B'])          # dark green crown band
            if name == 'tip':
                for f in fc.values():
                    x, y, w, h = f
                    fill_rect(img, x, y, x + w, y + h, p['A'], salt=5, grain=10)
                    put(img, x, y, p['T'])
            if name == 'rim':
                x, y, w, h = fc['top']
                hline(img, x, x + w, y, shade(p['H'], 30))
        if style == 'straw_hat' and name == 'rim':
            for f in ('front', 'right', 'left', 'back'):
                x, y, w, h = fc[f]
                hline(img, x, x + w, y, shade(p['H'], 20))
    return img


# ------------------------------------------------------------------------------------------
# Icons (16x16): hand-placed templates recoloured per set. 'O' is the outline.
# ------------------------------------------------------------------------------------------
ICONS = {
    'conical_helmet': [
        '................',
        '.......OO.......',
        '......OTTO......',
        '.....OHHHhO.....',
        '....OHHHHHhO....',
        '....OHHTTHhO....',
        '...OHHTttThhO...',
        '...OHHHTTHHhO...',
        '..OHHHHHHHHhhO..',
        '.OTTTTTTTTTTTTO.',
        'OhhhhhhhhhhhhhhO',
        '.OOOOOOOOOOOOOO.',
        '....OHO..OHO....',
        '....OhO..OhO....',
        '.....O....O.....',
        '................',
    ],
    'straw_hat': [
        '................',
        '................',
        '.......OO.......',
        '......OHHO......',
        '.....OHHHhO.....',
        '....OHhHhHhO....',
        '...OHHHhHHhhO...',
        '..OHhHHHhHHhHO..',
        '.OHHHhHHHhHHhhO.',
        'OhhhhhhhhhhhhhhO',
        '.OOOOOOOOOOOOOO.',
        '.....OT..TO.....',
        '......OT.T......',
        '.......OTO......',
        '........O.......',
        '................',
    ],
    'dai_li_hat': [
        '................',
        '................',
        '.......OO.......',
        '......OAAO......',
        '......OOOO......',
        '.....OHHHhO.....',
        '....OHLHHHhO....',
        '...OHHLHHHHhO...',
        '...OBBBBBBBBO...',
        '..OHHHHHHHHHhO..',
        '.OHLHHHHHHHHhhO.',
        'OhhhhhhhhhhhhhhO',
        '.OOOOOOOOOOOOOO.',
        '................',
        '................',
        '................',
    ],
    'kyoshi_headdress': [
        '................',
        '.......OO.......',
        '......OHHO......',
        '.....OHHHHO.....',
        '....OOHAAHOO....',
        '...OHOHaaHOHO...',
        '...OHOHHHHOHO...',
        '...OHHHHHHHHO...',
        '...OppppppppO...',
        '...OVVVVVVVVO...',
        '...OVAAVVAAVO...',
        '...OVOVVVVOVO...',
        '...OVVVVVVVVO...',
        '....OVVAAVVO....',
        '.....OOOOOO.....',
        '................',
    ],
    'wrap_goggles': [
        '................',
        '.....OOOOOO.....',
        '...OOLLLLLBOO...',
        '..OLLLBBBBBBDO..',
        '..OLBBwBBBwBDO..',
        '.OLBBBBBBBBBBDO.',
        '.OSSSSSSSSSSSSO.',
        '.OSGgGSSSSGgGSO.',
        '.OSGGGSSSSGGGSO.',
        '.OBSSSBBBBSSSDO.',
        '.OBBwBBBBBBwBDO.',
        '..OBBBBBBBBBDO..',
        '..ODBBwBBBBDDOO.',
        '...OODDDDDDOOwO.',
        '.....OOOOOOOWwO.',
        '...........OOO..',
    ],
    'metal_cap': [
        '................',
        '................',
        '.....OOOOOO.....',
        '...OOHHBBHHOO...',
        '..OHHHHBBHHHhO..',
        '..OHHHHBBHHHhO..',
        '.OHHHHHBBHHHhhO.',
        '.OTTTTTTTTTTTTO.',
        '.OHhO......OHhO.',
        '.OHhO......OHhO.',
        '.OHhO......OHhO.',
        '..OO........OO..',
        '................',
        '................',
        '................',
        '................',
    ],
    'lamellar': [
        '................',
        '..OOOO....OOOO..',
        '.OPPPPO..OPPPPO.',
        '.OppppOLLOppppO.',
        '.OPPPPTTTTPPPPO.',
        '.OBOPPPPPPPPOBO.',
        '.OBOpppTTpppOBO.',
        '.OBOPPTttTPPOBO.',
        '.OPOpppTTpppOPO.',
        '..OOPPPPPPPPOO..',
        '...OKKKKKKKKO...',
        '...OBBBBBBBBO...',
        '...OBBBBBBBDO...',
        '...ODBBBBBBDO...',
        '...OOOOOOOOOO...',
        '................',
    ],
    'robe': [
        '................',
        '..OOOO....OOOO..',
        '.OLBBPO..OPBBLO.',
        '.OBBBBPOOPBBBDO.',
        '.OBBBOTTTTOBBDO.',
        '.OBBBOTPPTOBBDO.',
        '.OBBBOTDDTOBBDO.',
        '.OPPPOTTTTOPPPO.',
        '.OTTTOBBBBOTTTO.',
        '..OOODDDDDDOO...',
        '....OBBBBBBO....',
        '....OBBBBBDO....',
        '....OBBBBBDO....',
        '....ODBBBBDO....',
        '....OOOOOOOO....',
        '................',
    ],
    'kimono': [
        '................',
        '..OOOO....OOOO..',
        '.OPPPPO..OPPPPO.',
        '.OppppTOOTppppO.',
        '.OBBBBBTTBBBBBO.',
        '.OBBBOPPPPOBBBO.',
        '.OBBBOPaaPOBBBO.',
        '.OKKKOppppOKKKO.',
        '..OOOBBTBBBOOO..',
        '....OKKKKKKO....',
        '....OAAAAAAO....',
        '....OBBTBBBO....',
        '....OBBTBBDO....',
        '....ODBTBBDO....',
        '....OOOOOOOO....',
        '................',
    ],
    'desert_robe': [
        '................',
        '..OOOO....OOOO..',
        '.OLLLBO..OBLLLO.',
        '.OLBBBTOOTBBBLO.',
        '.OBBBBBTTBBBBBO.',
        '.OBBBOBLTBOBBBO.',
        '.ODBBOBLTBOBBDO.',
        '.OWwWOBLTBOWwWO.',
        '..OOOBBLTBBOOO..',
        '....OAAAAAAO....',
        '....OaAAAAaO....',
        '....OBBLTBBO....',
        '....OBBLTBDO....',
        '....ODBBTBDO....',
        '....OOOOOOOO....',
        '................',
    ],
    'tunic': [
        '................',
        '..OOOO....OOOO..',
        '.OLBBBO..OBBBLO.',
        '.OBBBBBOOBBBBDO.',
        '.OBBBBBDBBBBBDO.',
        '.OBBBOBDBBOBBDO.',
        '.OOOOOBBDBOOOOO.',
        '....OBBBDBBO....',
        '....OBBBBDDO....',
        '....OTtTtTtO....',
        '....OBBBDDBO....',
        '....OBBBDDBO....',
        '....OBBBBBDO....',
        '....ODBBBBDO....',
        '....OOOOOOOO....',
        '................',
    ],
    'metal_chest': [
        '................',
        '..OOOO....OOOO..',
        '.OPPPPO..OPPPPO.',
        '.OppppOPPOppppO.',
        '.OKKKOPPPPOKKKO.',
        '.OKKKOpppTOKKKO.',
        '.OTKKOBBTBOKKTO.',
        '.OKKKOBBTBOKKKO.',
        '.OTKKOBBTBOKKTO.',
        '..OOOBBBTBBOOO..',
        '....OTTTTTTO....',
        '....OKKKKKKO....',
        '....OKKKKKkO....',
        '....OkKKKKkO....',
        '....OOOOOOOO....',
        '................',
    ],
    'tasset_trousers': [
        '................',
        '...OOOOOOOOOO...',
        '...OKKKKKKKKO...',
        '...OPPPPPPPPO...',
        '...OppppppppO...',
        '...OPPPOOPPPO...',
        '..OTTTTOOTTTTO..',
        '..OBBBO..OBBBO..',
        '..OBBBO..OBBBO..',
        '..OBBDO..OBBDO..',
        '..OBBDO..OBBDO..',
        '..OLLLO..OLLLO..',
        '..ODDDO..ODDDO..',
        '..OOOOO..OOOOO..',
        '................',
        '................',
    ],
    'robe_skirt': [
        '................',
        '...OOOOOOOOOO...',
        '...OBBBBBBBBO...',
        '...OBBBDBBBBO...',
        '...OBBBDBBBDO...',
        '..OBBBBDBBBBDO..',
        '..OBBBBDBBBBDO..',
        '..OBBBBDBBBBDO..',
        '.OBBBBBDBBBBBDO.',
        '.OBBBBBDBBBBBDO.',
        '.OBBBBBDBBBBBDO.',
        '.OTTTTTTTTTTTTO.',
        '.OOOOOOOOOOOOOO.',
        '................',
        '................',
        '................',
    ],
    'hakama': [
        '................',
        '...OOOOOOOOOO...',
        '...OKKKKKKKKO...',
        '...OPPPPPPPPO...',
        '...OBDBBBBDBO...',
        '..OBBDBOOBDBBO..',
        '..OBBDBOOBDBBO..',
        '..OBBDO..OBDBO..',
        '.OBBBDO..OBDBBO.',
        '.OBBBDO..OBDBBO.',
        '.OBBBDO..OBDBBO.',
        '.ODDDDO..ODDDDO.',
        '.OOOOOO..OOOOOO.',
        '................',
        '................',
        '................',
    ],
    'trousers': [
        '................',
        '...OOOOOOOOOO...',
        '...OAAAAAAAAO...',
        '...OaaAAAAaaO...',
        '...OLBBBBBBBO...',
        '...OLBBOOBBDO...',
        '..OLBBBOOBBBDO..',
        '..OLBBO..OBBDO..',
        '..OLBBO..OBBDO..',
        '..OBBDO..OBBDO..',
        '..OBBDO..OBBDO..',
        '..OWWWO..OWWWO..',
        '..OwwwO..OwwwO..',
        '..OWWWO..OWWWO..',
        '..OOOOO..OOOOO..',
        '................',
    ],
    'rolled_trousers': [
        '................',
        '...OOOOOOOOOO...',
        '...OTtTtTtTtO...',
        '...OPPPPPPPPO...',
        '...OPPPPPPPpO...',
        '...OPPPOOPPpO...',
        '..OPPPPOOPPPpO..',
        '..OPPpPO.OPPpO..',
        '..OPPPpO.OPPpO..',
        '..OLLLLO.OLLLLO.',
        '..OOOOOO.OOOOOO.',
        '................',
        '................',
        '................',
        '................',
        '................',
    ],
    'metal_legs': [
        '................',
        '...OOOOOOOOOO...',
        '...OTTTTTTTTO...',
        '...OKKKKKKKKO...',
        '...OPPPKKPPPO...',
        '...OPPpOOPPpO...',
        '..OPPPpOOPPPpO..',
        '..OKBKO..OKBKO..',
        '..OKBKO..OKBKO..',
        '..OKBKO..OKBKO..',
        '..OKBkO..OKBkO..',
        '..OKBkO..OKBkO..',
        '..OOOOO..OOOOO..',
        '................',
        '................',
        '................',
    ],
    'boots': [
        '................',
        '................',
        '................',
        '................',
        '................',
        '..OOOO....OOOO..',
        '..OKKO....OKKO..',
        '..OPPO....OPPO..',
        '..OTTO....OTTO..',
        '..OKkO....OKkO..',
        '..OKkO....OKkO..',
        '.OKKkO...OKKkO..',
        '.OKKKKO..OKKKKO.',
        '.OkkkkO..OkkkkO.',
        '.OOOOOO..OOOOOO.',
        '................',
    ],
    'foot_wraps': [
        '................',
        '................',
        '................',
        '................',
        '................',
        '................',
        '..OOOO....OOOO..',
        '..OWwO....OWwO..',
        '..OwWO....OwWO..',
        '..OWwO....OWwO..',
        '..OwWO....OwWO..',
        '.OWwWO...OWwWO..',
        '.OWWWWO..OWWWWO.',
        '.OttttO..OttttO.',
        '.OOOOOO..OOOOOO.',
        '................',
    ],
    'sandals': [
        '................',
        '................',
        '................',
        '................',
        '................',
        '................',
        '................',
        '..OO......OO....',
        '..OKO.....OKO...',
        '..OKO.....OKO...',
        '.OKOO....OKOO...',
        '.OKO.O...OKO.O..',
        'OKKKKKO.OKKKKKO.',
        'OkkkkkO.OkkkkkO.',
        '.OOOOO...OOOOO..',
        '................',
    ],
}

ICON_FOR = {
    'conical_helmet': 'conical_helmet', 'straw_hat': 'straw_hat', 'dai_li_hat': 'dai_li_hat',
    'kyoshi_headdress': 'kyoshi_headdress',
    ('desert', 'helmet'): 'wrap_goggles', ('metal', 'helmet'): 'metal_cap',
    ('lamellar', 'chestplate'): 'lamellar', ('lamellar_heavy', 'chestplate'): 'lamellar',
    ('lamellar_royal', 'chestplate'): 'lamellar', ('robe', 'chestplate'): 'robe',
    ('kimono', 'chestplate'): 'kimono', ('desert', 'chestplate'): 'desert_robe',
    ('peasant', 'chestplate'): 'tunic', ('metal', 'chestplate'): 'metal_chest',
    ('lamellar', 'leggings'): 'tasset_trousers', ('lamellar_heavy', 'leggings'): 'tasset_trousers',
    ('lamellar_royal', 'leggings'): 'tasset_trousers', ('robe', 'leggings'): 'robe_skirt',
    ('kimono', 'leggings'): 'hakama', ('desert', 'leggings'): 'trousers',
    ('peasant', 'leggings'): 'rolled_trousers', ('metal', 'leggings'): 'metal_legs',
    ('lamellar_heavy', 'boots'): 'boots', ('kimono', 'boots'): 'boots', ('metal', 'boots'): 'boots',
    ('desert', 'boots'): 'foot_wraps', ('peasant', 'boots'): 'sandals',
}


def icon(template, p):
    img = new(16, 16)
    grid(img, 0, 0, ICONS[template], dict(p, O=OUTLINE, V=(238, 236, 228)))
    return img


def main():
    geo = {'texture_size': [TEX_SIZE, TEX_SIZE], 'styles': {}}
    layouts = {}
    for style, boxes in HEADGEAR.items():
        layout = pack(boxes)
        layouts[style] = layout
        geo['styles'][style] = [
            {'name': n, 'uv': list(layout[n]), 'origin': list(pos), 'size': list(size), 'inflate': infl}
            for n, pos, size, infl in boxes]
    for style, g in GARMENTS.items():
        tw, th = g['texture']
        layout = pack(g['boxes'], tw, th)
        layouts[style] = layout
        geo['styles'][style] = {'texture_size': [tw, th], 'boxes': [
            {'name': n, 'part': part, 'uv': list(layout[n]), 'origin': list(pos), 'size': list(size),
             'inflate': infl, 'mirror': mirror}
            for n, part, pos, size, infl, mirror, _ in g['boxes']]}
    write_json(geo, GEO_PATH)

    for (material, piece), style in GARMENT_FOR.items():
        g = GARMENTS[style]
        img = new(*g['texture'])
        for n, part, pos, size, infl, mirror, painter in g['boxes']:
            painter(img, box_faces(layouts[style][n], size), PALETTES[material])
        save(img, HEADGEAR_DIR if g['slot'] == 'helmet' else GARMENT_DIR, style + '_' + material + '.png')

    for material, (body, headgear, pieces) in SETS.items():
        p = PALETTES[material]
        body_paint, legs_paint = BODY_STYLES[body]
        l1, l2 = new(64, 32), new(64, 32)
        body_paint(l1, p, pieces)
        legs_paint(l2, p, pieces)
        if headgear is None:
            (head_desert if body == 'desert' else head_metal_clan)(l1, p)
        save(l1, TEX_ARMOR, material + '_layer_1.png')
        save(l2, TEX_ARMOR, material + '_layer_2.png')
        if headgear and (material, 'helmet') not in GARMENT_FOR:      # a garment helmet has its own texture
            tex = headgear_texture(headgear, material, p, layouts[headgear], HEADGEAR[headgear])
            save(tex, HEADGEAR_DIR, headgear + '_' + material + '.png')
        for piece in pieces:
            template = ICON_FOR[headgear] if (piece == 'helmet' and headgear) else ICON_FOR[(body, piece)]
            name = item_id(material, piece)
            save(icon(template, p), TEX_ITEM, name + '.png')
            item_model(name)


if __name__ == '__main__':
    main()
