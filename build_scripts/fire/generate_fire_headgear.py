"""Sculpted Fire Nation headgear: geometry JSON + 64x64 textures from ONE script, so the boxes and
the paint cannot drift apart.

    python build_scripts/fire/generate_fire_headgear.py

Writes under src/main/resources/assets/avatarbending/:
  headgear/fire_headgear.json                              boxes per style (read by client.gear.SculptedGear)
  textures/models/armor/headgear/<style>_<material>.png    64x64 paint per style

Head-local coordinates: the head box is x -4..4, y -8..0, z -4..4; the face looks toward -z, up is -y.
Each box is (name, origin, size, inflate, paint). UVs are shelf-packed into the 64x64 sheet.
"""
import json
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
GEO_PATH = os.path.join(ASSETS, 'headgear', 'fire_headgear.json')
TEX_DIR = os.path.join(ASSETS, 'textures', 'models', 'armor', 'headgear')
TS = 64


def c(r, g, b):
    return (r, g, b, 255)


def shade(col, d):
    return tuple(max(0, min(255, v + d)) for v in col[:3]) + (255,)


BLACK = c(30, 28, 32)
DARK_RED = c(118, 22, 24)
RED = c(176, 30, 28)
GOLD = c(226, 184, 62)
BONE = c(224, 216, 196)
VOID = c(6, 4, 6)
GUN = c(160, 58, 50)

# paint = base colour name; decorators are looked up by box name in DECOR
FACE_SHADE = {'top': 34, 'front': 0, 'right': -16, 'left': -6, 'back': -30, 'bottom': -48}

STYLES = {
    # (material, boxes)
    'imperial_helmet': ('imperial_firebender', [
        ('shell', (-4, -8, -4), (8, 8, 8), 1.0, BLACK),
        ('mask', (-3.5, -7.5, -5.5), (7, 7, 1), 0.0, GUN),
        ('c1', (-1.5, -11, -1.5), (3, 2, 3), 0.0, BLACK),
        ('c2', (-1, -14, -1), (2, 3, 2), 0.0, RED),
        ('c3', (-0.5, -17, -0.5), (1, 3, 1), 0.0, RED),
        ('c4', (-0.5, -20, -0.5), (1, 3, 1), 0.0, GOLD),
        ('r1', (-4, -11, -1), (2, 2, 2), 0.0, BLACK),
        ('r2', (-5, -13, -1), (2, 2, 2), 0.0, RED),
        ('r3', (-6, -15, -0.5), (1, 2, 1), 0.0, GOLD),
        ('l1', (2, -11, -1), (2, 2, 2), 0.0, BLACK),
        ('l2', (3, -13, -1), (2, 2, 2), 0.0, RED),
        ('l3', (5, -15, -0.5), (1, 2, 1), 0.0, GOLD),
        ('ear_r', (-5.5, -5, -2), (1, 4, 4), 0.0, DARK_RED),
        ('ear_l', (4.5, -5, -2), (1, 4, 4), 0.0, DARK_RED),
    ]),
    'fire_lord_crown': ('fire_lord_headpiece', [
        ('cup', (-1.5, -10, -1.5), (3, 2, 3), 0.0, GOLD),
        ('flare', (-2.5, -11, -1.5), (5, 1, 3), 0.0, GOLD),
        ('p_c', (-0.5, -16, -1), (1, 5, 2), 0.0, GOLD),
        ('p_i1', (-1.5, -14, -1), (1, 3, 2), 0.0, GOLD),
        ('p_i2', (0.5, -14, -1), (1, 3, 2), 0.0, GOLD),
        ('p_o1', (-2.5, -13, -1), (1, 2, 2), 0.0, GOLD),
        ('p_o2', (1.5, -13, -1), (1, 2, 2), 0.0, GOLD),
    ]),
    'crown_prince_crown': ('crown_prince_headpiece', [
        ('cup', (-1.5, -9.5, -1.5), (3, 2, 3), 0.0, GOLD),
        ('p_l', (-1.5, -13.5, -1), (1, 4, 2), 0.0, GOLD),
        ('p_r', (0.5, -12.5, -1), (1, 3, 2), 0.0, GOLD),
    ]),
    'fire_sage_headpiece': ('fire_sage', [
        ('band', (-4, -8, -4), (8, 2, 8), 0.6, GOLD),
        ('p1', (-2.5, -11, -1), (5, 3, 2), 0.0, RED),
        ('p2', (-3.5, -14, -1), (7, 3, 2), 0.0, RED),
        ('p3', (-4.5, -17, -1), (9, 3, 2), 0.0, RED),
        ('f1', (-1.5, -19, -1), (3, 2, 2), 0.0, GOLD),
        ('tip', (-0.5, -20, -0.5), (1, 1, 1), 0.0, GOLD),
    ]),
    'fire_army_heavy_helmet': ('fire_army_heavy', [
        ('shell', (-4, -8, -4), (8, 8, 8), 1.0, DARK_RED),
        ('face', (-3.5, -6, -5.5), (7, 6, 1), 0.0, BONE),
        ('cf', (-1, -10.5, -4), (2, 2, 3), 0.0, BLACK),
        ('cm', (-1, -12.5, -1.5), (2, 4, 4), 0.0, DARK_RED),
        ('cb', (-1, -11.5, 2), (2, 3, 3), 0.0, BLACK),
        ('guard_b', (-6, -1, 5), (12, 5, 1), 0.0, BLACK),
        ('guard_r', (-6, -1, -3), (1, 4, 8), 0.0, DARK_RED),
        ('guard_l', (5, -1, -3), (1, 4, 8), 0.0, DARK_RED),
    ]),
}


def pack(boxes):
    out = {}
    x = y = shelf = 0
    for name, _o, size, _i, _p in boxes:
        w, h, d = (int(v) for v in size)
        nw, nh = 2 * d + 2 * w, d + h
        if x + nw > TS:
            x, y, shelf = 0, y + shelf, 0
        if y + nh > TS:
            raise ValueError('UVs do not fit')
        out[name] = (x, y)
        x += nw
        shelf = max(shelf, nh)
    return out


def faces(uv, size):
    u, v = uv
    w, h, d = (int(s) for s in size)
    return {'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h),
            'back': (u + 2 * d + w, v + d, w, h), 'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d)}


def noise(x, y):
    return ((x * 7 + y * 13 + x * y) % 5 - 2)


def paint_box(img, fc, base, name):
    for fname, (x, y, w, h) in fc.items():
        sh = FACE_SHADE[fname]
        for yy in range(y, y + h):
            # vertical ramp: lighter near the top of a side face
            ramp = 0
            if fname not in ('top', 'bottom') and h > 1:
                ramp = int(14 * (0.5 - (yy - y) / (h - 1)))
            for xx in range(x, x + w):
                col = shade(base, sh + ramp + noise(xx, yy))
                edge = xx in (x, x + w - 1) or yy in (y, y + h - 1)
                if edge and w >= 3 and h >= 3:
                    col = shade(col, -20)
                if yy == y and fname == 'front' and w >= 2:
                    col = shade(col, 18)
                img.putpixel((xx, yy), col)


def rect(img, x0, y0, x1, y1, col):
    for yy in range(y0, y1):
        for xx in range(x0, x1):
            img.putpixel((xx, yy), col)


def decor(img, style, name, fc):
    if style == 'imperial_helmet':
        if name == 'shell':
            x, y, w, h = fc['front']
            # forehead eye on the shell above the mask rim
            rect(img, x + 3, y + 0, x + 5, y + 1, shade(GOLD, -40))
            for fn in ('right', 'left', 'back'):
                fx, fy, fw, fh = fc[fn]
                rect(img, fx, fy + fh - 2, fx + fw, fy + fh - 1, shade(GOLD, -30))   # lower gold trim
                rect(img, fx, fy + fh - 1, fx + fw, fy + fh, shade(DARK_RED, 0))
        if name == 'mask':
            x, y, w, h = fc['front']        # 7 x 7
            for ex in (x + 1, x + 4):
                rect(img, ex, y + 2, ex + 2, y + 4, VOID)                          # two eye holes 2x2
                rect(img, ex, y + 1, ex + 2, y + 2, shade(GOLD, -20))              # gold brow
            rect(img, x + 3, y + 0, x + 4, y + 1, VOID)                            # forehead eye (3rd)
            rect(img, x + 2, y + 0, x + 5, y + 1, shade(GOLD, -20))
            rect(img, x + 3, y + 0, x + 4, y + 1, VOID)
            # jagged mouth grille
            rect(img, x + 1, y + 5, x + 6, y + 7, VOID)
            for i in range(5):
                rect(img, x + 1 + i, y + 5 + (i % 2), x + 2 + i, y + 6 + (i % 2), shade(BLACK, 30))
            rect(img, x + 3, y + 4, x + 4, y + 5, shade(BLACK, -14))
        if name.startswith(('c', 'r', 'l')) and name[1:].isdigit():
            pass
    elif style == 'fire_lord_crown' or style == 'crown_prince_crown':
        if name.startswith('cup'):
            for fn in ('front', 'right', 'left', 'back'):
                x, y, w, h = fc[fn]
                rect(img, x, y + h - 1, x + w, y + h, shade(GOLD, -70))              # dark lower edge
        if name.startswith('p_'):
            for fn in ('front', 'back'):
                x, y, w, h = fc[fn]
                rect(img, x, y, x + w, y + 1, shade(GOLD, 40))                       # bright tip
    elif style == 'fire_sage_headpiece':
        if name == 'band':
            for fn in ('front', 'right', 'left', 'back'):
                x, y, w, h = fc[fn]
                rect(img, x, y + h - 1, x + w, y + h, shade(RED, -20))
        if name in ('p1', 'p2', 'p3'):
            x, y, w, h = fc['front']
            rect(img, x, y, x + w, y + 1, shade(GOLD, 0))                            # gold top trim
            rect(img, x, y, x + 1, y + h, shade(GOLD, -30))
            rect(img, x + w - 1, y, x + w, y + h, shade(GOLD, -30))
            if name == 'p2':
                rect(img, x + w // 2, y + 1, x + w // 2 + 1, y + 3, shade(GOLD, 0))  # emblem pip
    elif style == 'fire_army_heavy_helmet':
        if name == 'shell':
            x, y, w, h = fc['front']
            rect(img, x, y, x + w, y + 2, BLACK)                                      # brow band
            for fn in ('right', 'left', 'back'):
                fx, fy, fw, fh = fc[fn]
                rect(img, fx, fy + fh - 1, fx + fw, fy + fh, BLACK)
        if name == 'face':
            x, y, w, h = fc['front']        # 7 x 6 skull
            rect(img, x + 1, y + 1, x + 3, y + 3, VOID)                               # eye sockets
            rect(img, x + 4, y + 1, x + 6, y + 3, VOID)
            rect(img, x + 3, y + 3, x + 4, y + 4, shade(BONE, -90))                   # nose hole
            rect(img, x + 1, y + 5, x + 6, y + 6, shade(BONE, -110))                  # teeth line
            for tx in range(x + 2, x + 6, 2):
                rect(img, tx, y + 4, tx + 1, y + 6, shade(BONE, -110))
        if name in ('cf', 'cm', 'cb'):
            for fn in ('right', 'left'):
                x, y, w, h = fc[fn]
                rect(img, x, y, x + w, y + 1, c(238, 112, 32))                        # flame-orange edge


def build():
    geo = {'texture_size': [TS, TS], 'styles': {}}
    os.makedirs(os.path.dirname(GEO_PATH), exist_ok=True)
    os.makedirs(TEX_DIR, exist_ok=True)
    for style, (material, boxes) in STYLES.items():
        layout = pack(boxes)
        geo['styles'][style] = {'texture_size': [TS, TS], 'boxes': [
            {'name': n, 'uv': list(layout[n]), 'origin': list(o), 'size': list(s), 'inflate': i}
            for n, o, s, i, _p in boxes]}
        img = Image.new('RGBA', (TS, TS), (0, 0, 0, 0))
        for n, _o, s, _i, base in boxes:
            fc = faces(layout[n], s)
            paint_box(img, fc, base, n)
            decor(img, style, n, fc)
        img.save(os.path.join(TEX_DIR, '%s_%s.png' % (style, material)))
    with open(GEO_PATH, 'w') as f:
        json.dump(geo, f, indent=1)
        f.write('\n')


if __name__ == '__main__':
    build()
    print('ok')
