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
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'gear'))
import voxel_sculpt as vs  # noqa: E402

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
HAIR = c(38, 24, 20)
IRON = c(38, 38, 43)
IRON_HI = c(69, 69, 77)
IRON_SH = c(20, 20, 23)
IRON_EDGE = c(96, 96, 104)
TRIM_RED = c(92, 18, 20)
CLEAR = (0, 0, 0, 0)
DARK_RED = c(118, 22, 24)
RED = c(176, 30, 28)
GOLD = c(226, 184, 62)
BONE = c(224, 216, 196)
VOID = c(6, 4, 6)
FLAME = c(226, 96, 30)
GUN = c(160, 58, 50)

# paint = base colour name; decorators are looked up by box name in DECOR
FACE_SHADE = {'top': 34, 'front': 0, 'right': -16, 'left': -6, 'back': -30, 'bottom': -48}

STYLES = {
    # (material, boxes)
    # bell helmet: dome, two flaring skirt boxes, a faceplate with three see-through eye holes, three spikes
    'imperial_helmet': ('imperial_firebender', [
        ('dome', (-4, -8, -4), (8, 6, 8), 0.6, IRON),
        ('flare1', (-4, -2, -4), (8, 2, 8), 1.5, IRON),
        ('flare2', (-4, 0, -4), (8, 1, 8), 2.2, IRON),
        ('mask', (-5, -6, -6.6), (10, 6, 1), 0.0, IRON),
        # three tapered spikes (stacked boxes); the side ones step outward as they rise
        ('spike_c1', (-1.5, -10.6, -1.5), (3, 2, 3), 0.0, IRON),
        ('spike_c2', (-1, -13.6, -1), (2, 3, 2), 0.0, IRON),
        ('spike_c3', (-0.5, -15.6, -0.5), (1, 2, 1), 0.0, IRON),
        ('spike_r1', (-4.5, -10.6, -1), (2, 2, 2), 0.0, IRON),
        ('spike_r2', (-5.5, -12.6, -0.5), (1, 2, 1), 0.0, IRON),
        ('spike_r3', (-6, -13.6, -0.5), (1, 1, 1), 0.0, IRON),
        ('spike_l1', (2.5, -10.6, -1), (2, 2, 2), 0.0, IRON),
        ('spike_l2', (4.5, -12.6, -0.5), (1, 2, 1), 0.0, IRON),
        ('spike_l3', (5, -13.6, -0.5), (1, 1, 1), 0.0, IRON),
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
        ('p_fb', (-1, -11.5, -1.5), (2, 2, 1), 0.0, GOLD),
        ('p_ft', (-1, -13.5, -1), (2, 2, 1), 0.0, GOLD),
        ('p_bb', (-1, -11.5, 0.5), (2, 2, 1), 0.0, GOLD),
        ('p_bt', (-1, -12.5, 1), (2, 1, 1), 0.0, GOLD),
    ]),
    'fire_sage_headpiece': ('fire_sage', [
        ('band', (-4, -8, -4), (8, 2, 8), 0.6, GOLD),
        # ONE tall flame/spade plate: 11 wide x 14 tall x 2 deep, outline cut by alpha in the paint (see decor),
        # plus a thin keel behind it so the plate has depth from the side
        ('plate', (-5, -21.5, -1.5), (10, 14, 2), 0.0, RED),
        ('spine', (-1, -20, -1), (2, 12, 3), 0.0, DARK_RED),
    ]),
    'fire_army_heavy_helmet': ('fire_army_heavy', [
        ('shell', (-4, -8, -4), (8, 8, 8), 1.0, DARK_RED),
        ('face', (-3.5, -6, -5.5), (7, 6, 1), 0.0, BONE),
        ('cf', (-1, -10.5, -4), (2, 2, 3), 0.0, BLACK),
        ('cm', (-1, -12.5, -1.5), (2, 4, 4), 0.0, DARK_RED),
        ('cm2', (-1, -15.5, -1), (2, 3, 3), 0.0, FLAME),
        ('cb', (-1, -11.5, 2), (2, 3, 3), 0.0, BLACK),
        ('guard_b', (-7, 0, 5), (14, 6, 1), 0.0, BLACK),
        ('guard_r', (-7, 0, -3), (2, 4, 8), 0.0, DARK_RED),
        ('guard_l', (5, 0, -3), (2, 4, 8), 0.0, DARK_RED),
    ]),
    # Yuyan Archer: thin headband, small raised triangle plate on the forehead, dark top-knot, two cloth tails
    'yuyan_headband': ('yuyan_archer', [
        ('hair', (-4, -8, -4), (8, 1, 8), 0.8, HAIR),
        ('band', (-4, -6.5, -4), (8, 2, 8), 0.25, DARK_RED),
        ('tri', (-2.5, -7.5, -5.5), (5, 3, 1), 0.0, GOLD),
        ('knot', (-1.5, -11, -1.5), (3, 3, 3), 0.0, BLACK),
        ('tail', (-1, -7, 4.4), (2, 4, 1), 0.0, RED),
    ]),
}


def pack(boxes):
    out = {}
    x = y = shelf = 0
    for name, _o, size, _i, _p, *_x in boxes:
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


def paint_iron(img, fc):
    """Near-black iron: vertical gradient (lighter up top), darker sides, dull metal edge line."""
    side_sh = {'top': 1.0, 'front': 0.45, 'right': 0.0, 'left': 0.15, 'back': 0.0, 'bottom': 0.0}
    for fname, (x, y, w, h) in fc.items():
        for yy in range(y, y + h):
            t = (yy - y) / max(1, h - 1)
            for xx in range(x, x + w):
                if fname == 'top':
                    col = IRON_HI
                else:
                    k = side_sh[fname] * (1.0 - t * 0.8) + (1.0 - side_sh[fname]) * 0.0
                    lo, hi = IRON_SH, IRON_HI
                    mix = 0.30 + 0.45 * k - 0.30 * t
                    mix = max(0.0, min(1.0, mix))
                    col = tuple(int(lo[i] + (hi[i] - lo[i]) * mix) for i in range(3)) + (255,)
                    col = shade(col, noise(xx, yy))
                edge = xx in (x, x + w - 1) or yy in (y, y + h - 1)
                if edge and w >= 3 and h >= 2 and fname != 'bottom':
                    col = tuple(int(col[i] * 0.5 + IRON_EDGE[i] * 0.5) for i in range(3)) + (255,)
                img.putpixel((xx, yy), col)


def paint_box(img, fc, base, name):
    if base == IRON:
        paint_iron(img, fc)
        return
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


# flame / spade silhouette, widths top to bottom (plate is 10 wide): a 2x2 gold tip block, widest 10 px,
# narrowing to a 3 px neck at the head band
PLATE_WIDTHS = [2, 2, 4, 4, 6, 6, 8, 8, 10, 10, 8, 6, 4, 4]
FLAME_EMBLEM = ['..#..', '.##..', '.###.', '#####', '##.##', '.###.', '..#..']


def plate_mask(j):
    w = PLATE_WIDTHS[j]
    return (10 - w) // 2, (10 - w) // 2 + w


def paint_flame_plate(img, fc):
    """Red fill with fold shading, 1 px gold rim along the stepped outline, gold flame in the middle.
    Everything outside the silhouette is transparent (also the top and bottom faces and the narrow side rows)."""
    for fname, (x, y, w, h) in fc.items():
        rect(img, x, y, x + w, y + h, CLEAR)
    fx, fy, fw, fh = fc['front']
    bx, by, _, _ = fc['back']

    def inside(i, j):
        if j < 0 or j >= 14:
            return False
        lo, hi = plate_mask(j)
        return lo <= i < hi

    for j in range(14):
        for i in range(10):
            if not inside(i, j):
                continue
            rim = j < 2 or not (inside(i - 1, j) and inside(i + 1, j) and inside(i, j - 1) and inside(i, j + 1))
            fold = (0, -10, -22, -10, 0, 8)[(i * 5 // 3) % 6] if (i + j // 5) % 2 == 0 else (4, -6, -16, -6)[i % 4]
            col = shade(RED, fold - 2 * j // 2 + 8)
            if rim:
                col = shade(GOLD, -10 if j % 2 else 6)
            img.putpixel((fx + i, fy + j), col)
            img.putpixel((bx + (9 - i), by + j), shade(DARK_RED, fold // 2) if not rim else shade(GOLD, -40))
    for jj, row in enumerate(FLAME_EMBLEM):
        for ii, ch in enumerate(row):
            if ch == '#':
                img.putpixel((fx + 2 + ii, fy + 5 + jj), shade(GOLD, 10 if jj < 4 else -8))
    # side faces: only the widest rows exist at x = +-5.5
    for fn in ('right', 'left'):
        sx, sy, sw, sh = fc[fn]
        for j in range(14):
            if PLATE_WIDTHS[j] == 10:
                rect(img, sx, sy + j, sx + sw, sy + j + 1, shade(GOLD, -30))


def decor(img, style, name, fc):
    if style == 'imperial_helmet':
        if name == 'dome':
            x, y, w, h = fc['front']
            rect(img, x, y + 4, x + w, y + 6, CLEAR)           # eye strip: the mask in front carries the holes
        if name == 'flare1':
            x, y, w, h = fc['front']
            rect(img, x, y, x + w, y + h, CLEAR)               # hidden behind the faceplate anyway
        if name == 'flare2':
            for fn in ('front', 'right', 'left', 'back'):
                x, y, w, h = fc[fn]
                rect(img, x, y + h - 1, x + w, y + h, TRIM_RED)  # thin dark-red trim line on the lip
        if name == 'mask':
            for fn in ('front', 'back'):
                x, y, w, h = fc[fn]                             # 10 x 6, three 2x3? holes: rows 2-3
                rect(img, x, y + 1, x + w, y + 2, shade(IRON_SH, -4))             # brow shadow
                for ex in (1, 4, 7):
                    rect(img, x + ex, y + 2, x + ex + 2, y + 4, CLEAR)            # three see-through eyes, 2x2
                for gx in range(1, 9, 2):
                    rect(img, x + gx, y + 5, x + gx + 1, y + 6, IRON_SH)          # subtle grille ticks
        if name.startswith('spike'):
            for fn in ('front', 'back', 'right', 'left'):
                x, y, w, h = fc[fn]
                rect(img, x, y, x + w, y + 1, IRON_HI)                              # lit tip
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
        if name == 'plate':
            paint_flame_plate(img, fc)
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
        if name in ('cf', 'cm', 'cm2', 'cb'):
            for fn in ('right', 'left'):
                x, y, w, h = fc[fn]
                rect(img, x, y, x + w, y + 1, c(238, 112, 32))                        # flame-orange edge

    elif style == 'yuyan_headband':
        if name == 'band':
            for fn in ('front', 'right', 'left', 'back'):
                x, y, w, h = fc[fn]
                rect(img, x, y, x + w, y + 1, shade(DARK_RED, 26))
                rect(img, x, y + h - 1, x + w, y + h, shade(DARK_RED, -30))
        if name == 'hair':
            for fn in ('front', 'right', 'left', 'back'):
                x, y, w, h = fc[fn]
                for i in range(x, x + w, 2):
                    rect(img, i, y, i + 1, y + h, shade(HAIR, -10))                                 # strands
            x, y, w, h = fc['top']
            rect(img, x + 3, y, x + 4, y + h, shade(HAIR, 22))                                      # parting sheen
        if name == 'tri':
            for fn, (x, y, w, h) in fc.items():
                rect(img, x, y, x + w, y + h, CLEAR)
            widths = [1, 3, 5]
            for fn, ox in (('front', 0), ('back', 0)):
                x, y, w, h = fc[fn]
                for j, tw in enumerate(widths):
                    lo = (5 - tw) // 2
                    for i in range(lo, lo + tw):
                        edge = j == 2 or i in (lo, lo + tw - 1)
                        img.putpixel((x + i, y + j), shade(GOLD, -6) if edge else shade(RED, 6 + 6 * j))
            for fn in ('right', 'left'):
                x, y, w, h = fc[fn]
                rect(img, x, y + 2, x + w, y + 3, shade(GOLD, -40))
            x, y, w, h = fc['top']
            rect(img, x + 2, y, x + 3, y + 1, shade(GOLD, 24))
            x, y, w, h = fc['bottom']
            rect(img, x, y, x + w, y + h, shade(GOLD, -50))
        if name == 'knot':
            for fn in ('front', 'right', 'left', 'back'):
                x, y, w, h = fc[fn]
                rect(img, x, y + h - 1, x + w, y + h, RED)                                          # red tie
                rect(img, x + 1, y, x + 2, y + 1, shade(BLACK, 30))                                 # sheen
        if name == 'tail':
            for fn in ('front', 'back'):
                x, y, w, h = fc[fn]
                rect(img, x + 1, y, x + 2, y + h, shade(RED, -26))

# ---------------------------------------------------------------- Fire Army light helmet: procedural voxel sculpt
# A low egg-shaped dome (hollow superellipsoid shell, 0.5 px voxels), a crest ridge ending in a short gold point,
# a thin gold brow line, two side flaps that flare outward, and a wide back neck guard (a sloped skirt shell).
ARMY_PALETTE = {
    'hi': (172, 34, 38), 'mid': (140, 26, 32), 'lo': (108, 20, 26), 'dk': (80, 14, 20),
    'inner': (30, 8, 11), 'ridge': (74, 12, 17), 'ridge_hi': (104, 18, 24),
    'gold': (226, 184, 62), 'hem': (58, 10, 14),
}
HEAD_X, HEAD_Z, HEAD_Y0, HEAD_Y1 = 4.2, 4.2, -8.2, 0.2


def _in_head(P, margin=0.0):
    """True where a voxel centre is inside the head cube; coarse (1 px) voxels are rejected if their box touches it."""
    margin = margin if margin > 0.3 else 0.0
    return ((np.abs(P[:, 0]) < HEAD_X + margin) & (np.abs(P[:, 2]) < HEAD_Z + margin)
            & (P[:, 1] > HEAD_Y0 - margin) & (P[:, 1] < HEAD_Y1 + margin))


def _dome_field(ax, az, zc, cy, ry, power=3.5):
    """Superellipsoid shell field: a rounded-square plan that is a cylinder below cy and an ellipse above it."""
    def g(P):
        q = (np.abs(P[:, 0] / ax) ** power + np.abs((P[:, 2] - zc) / az) ** power) ** (1.0 / power)
        v = np.maximum(cy - P[:, 1], 0) / ry
        return q * q + v * v - 1.0
    return vs.implicit(g)


def _brow_y(z):
    """Lower edge of the dome: high on the forehead, down over the ears, lowest at the back."""
    return -5.8 + 1.7 * vs.smoothstep((z + 4.5) / 7.0)


def army_light_sculpt():
    outer = _dome_field(5.5, 5.6, 0.2, -6.7, 3.9)
    inner = _dome_field(4.6, 4.7, 0.2, -6.7, 3.0)
    dome = lambda P: np.maximum(np.maximum(outer(P), -inner(P)), P[:, 1] - _brow_y(P[:, 2]))
    ridge_grow = _dome_field(5.5, 5.6, 0.2, -6.7, 4.9)
    ridge_zone = lambda P: np.maximum.reduce([ridge_grow(P), -inner(P), np.abs(P[:, 0]) - 0.5,
                                              P[:, 2] - 4.4, -5.0 - P[:, 2], P[:, 1] - (-7.0)])
    tip = vs.capsule((0, -9.9, -3.2), (0, -8.3, -5.9), 0.55, 0.15)

    # side flaps: inner surface flares outward with height above the hem
    def flap_in(y):
        return 4.5 + 1.8 * np.clip((y + 3.6) / 4.2, 0, 1) ** 2

    def flap(P):
        xin = flap_in(P[:, 1])
        ax = np.abs(P[:, 0])
        d_wall = np.maximum(xin - ax, ax - (xin + 1.0))
        plan = (np.abs(P[:, 2] - 0.7) / 2.9) ** 3 + (np.maximum(P[:, 1] + 1.6, 0) / 2.6) ** 3 - 1.0
        return np.maximum.reduce([d_wall, plan * 1.4, -4.4 - P[:, 1]])

    # neck guard: a half cone skirt at the back, flaring out and down
    def guard(P):
        t = np.clip((P[:, 1] + 5.6) / 9.8, 0, 1)
        rx = 6.2 + 3.3 * t ** 1.1
        rz = 5.9 + 1.6 * t ** 1.1
        q = (np.abs(P[:, 0] / rx) ** 3 + np.abs(P[:, 2] / rz) ** 3) ** (1 / 3)
        d_out = (q - 1.0) * rz
        d_in = q * rz - (rz - 1.0)   # shell 1 px thick
        shell = np.maximum(d_out, -d_in)
        return np.maximum.reduce([shell, 1.2 - P[:, 2], -5.6 - P[:, 1], P[:, 1] - 4.2])

    def dome_color(P):
        n = vs.normals(vs.offset(outer, 0), P)
        depth = -outer(P)                    # how far below the outer surface
        lit = np.clip(-n[:, 1] * 0.85 - n[:, 2] * 0.15, 0, 1)
        keys = np.where(lit > 0.72, 'hi', np.where(lit > 0.45, 'mid', np.where(lit > 0.18, 'lo', 'dk')))
        keys = np.where((depth > 0.5) & (P[:, 1] > _brow_y(P[:, 2]) - 0.6), 'inner', keys)
        gold = (P[:, 1] > _brow_y(P[:, 2]) - 1.0) & (P[:, 2] < -0.3)
        return np.where(gold, 'gold', keys).astype(object)

    def ridge_color(P):
        return np.where(P[:, 1] < -10.2, 'ridge_hi', 'ridge').astype(object)

    def tip_color(P):
        return np.full(len(P), 'gold', dtype=object)

    def flap_color(P):
        xin = flap_in(P[:, 1])
        outside = np.abs(P[:, 0]) > xin + 0.5
        low = P[:, 1] > -1.0
        keys = np.where(low, 'lo', 'mid')
        keys = np.where(P[:, 1] > 0.2, 'dk', keys)
        return keys.astype(object)

    def guard_color(P):
        t = np.clip((P[:, 1] + 5.6) / 9.8, 0, 1)
        rx = 6.2 + 3.3 * t ** 1.1
        rz = 5.9 + 1.6 * t ** 1.1
        q = (np.abs(P[:, 0] / rx) ** 3 + np.abs(P[:, 2] / rz) ** 3) ** (1 / 3)
        keys = np.where(t > 0.9, 'hem', np.where(t > 0.55, 'dk', np.where(t > 0.25, 'lo', 'mid')))
        return keys.astype(object)

    layers = [
        vs.voxelize(guard, guard_color, (-10, 10), (-5, 5), (0, 8), res=1.0,
                     carve=_in_head),
        vs.voxelize(flap, flap_color, (-8, 8), (-5, 2), (-4, 5), carve=_in_head),
        vs.voxelize(dome, dome_color, (-6, 6), (-12, -1), (-6.5, 6.5), carve=_in_head),
        vs.voxelize(ridge_zone, ridge_color, (-1, 1), (-12, -5), (-6, 5), carve=_in_head),
        vs.voxelize(tip, tip_color, (-1, 1), (-11, -7), (-7, -2), carve=_in_head),
    ]
    boxes = vs.merge_boxes(vs.merge_layers(layers[1:]))
    boxes += vs.merge_boxes(layers[0], res=1.0)
    jb, img, ts = vs.pack_boxes({'head': boxes}, ARMY_PALETTE, name_prefix='h', with_part=False)
    return {'texture_size': [ts, ts], 'boxes': jb}, img


def box_json(layout, b):
    n, o, s, i, _p, *x = b
    out = {'name': n, 'uv': list(layout[n]), 'origin': list(o), 'size': list(s), 'inflate': i}
    if x:
        out['rotation'] = list(x[0]['rot'])
        out['pivot'] = list(x[0]['pivot'])
    return out


def build():
    geo = {'texture_size': [TS, TS], 'styles': {}}
    os.makedirs(os.path.dirname(GEO_PATH), exist_ok=True)
    os.makedirs(TEX_DIR, exist_ok=True)
    sculpt = army_light_sculpt()
    geo['styles']['fire_army_light_helmet'] = sculpt[0]
    sculpt[1].save(os.path.join(TEX_DIR, 'fire_army_light_helmet_fire_army_light.png'))
    for style, (material, boxes) in STYLES.items():
        layout = pack(boxes)
        geo['styles'][style] = {'texture_size': [TS, TS], 'boxes': [
            box_json(layout, b) for b in boxes]}
        img = Image.new('RGBA', (TS, TS), (0, 0, 0, 0))
        for n, _o, s, _i, base, *_x in boxes:
            fc = faces(layout[n], s)
            paint_box(img, fc, base, n)
            decor(img, style, n, fc)
        img.save(os.path.join(TEX_DIR, '%s_%s.png' % (style, material)))
    order = ['imperial_helmet', 'fire_lord_crown', 'crown_prince_crown', 'fire_sage_headpiece',
             'fire_army_heavy_helmet', 'fire_army_light_helmet', 'yuyan_headband']
    geo['styles'] = {k: geo['styles'][k] for k in order}
    with open(GEO_PATH, 'w') as f:
        json.dump(geo, f, indent=1)
        f.write('\n')


if __name__ == '__main__':
    build()
    print('ok')
