"""Sculpted Air Nomad garments: air_garments.json (boxes) + 64x64 textures with shaded folds.

    python build_scripts/air/gen_air_garments.py

Styles (chest pieces plus robe-skirt leggings; boots stay on the vanilla layers):
  young_shawl : yellow shirt, ORANGE shawl box over the shoulders and an orange sash
  monk_robe   : orange robe, yellow V-neck/sash/cuffs, wooden insignia necklace
  nun_robe    : yellow robe, orange mantle/sash/cuffs, wooden insignia necklace
Box coordinates are vanilla HumanoidModel part-local. The necklace is 8 bead boxes in a U across
the upper chest and a 7x7x1 flat wooden medallion (painted Air Nomad spiral) at the sternum, ~0.5 px proud.
  anointing_robe / anointing_hood : plain yellow robe with sash; a procedural voxel-sculpt cloth hood (arch face
  opening, rolled rim, fold bands) whose cowl and front drape lie over the shoulders (head-part boxes, since a helmet item draws only the head part).
  young_skirt (loose gathered trousers) / monk_skirt / nun_skirt : leggings slot, a flared robe skirt per leg + hip box, dark hem.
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
JSON_OUT = os.path.join(ASSETS, 'headgear', 'air_garments.json')
TEX_OUT = os.path.join(ASSETS, 'textures', 'models', 'armor', 'garments')
SIZE = (64, 64)

YELLOW = (236, 190, 60)
ORANGE = (226, 112, 36)
WOOD = (138, 90, 43)
WOOD_DARK = (90, 58, 26)
WOOD_LIGHT = (190, 138, 78)
SWIRL = (240, 224, 186)
DISC = (160, 112, 58)
DISC_DARK = (90, 58, 26)
DISC_LIGHT = (214, 170, 110)
CORD = (118, 74, 34, 255)

RIPPLE = [0, -4, -8, -3, 2, -6]
SLEEVE_INFLATE = 0.12


def shade(c, f):
    """f in -100..100 percent: negative darkens, positive lightens."""
    if f >= 0:
        return tuple(min(255, int(v + (255 - v) * f / 100)) for v in c) + (255,)
    return tuple(max(0, int(v * (100 + f) / 100)) for v in c) + (255,)


def faces(u, v, w, h, d):
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d),
            'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}


def cloth(img, uv, size, base, accent=None, accent_fn=None, hem=True, shoulder=True, inner=None, cuff=None):
    """Paint a cloth box with vertical gradients: dark at the sides and under the arm, light at the centre
    of the front, darker toward the hem; `cuff` = (rows, colour) paints a darker wrist band."""
    w, h, d = size
    px = img.load()
    for name, (x, y, fw, fh) in faces(uv[0], uv[1], w, h, d).items():
        for j in range(fh):
            t = j / max(1, fh - 1)
            for i in range(fw):
                col = base
                if accent_fn and name in ('front', 'back', 'right', 'left') and accent_fn(name, i, j, fw, fh):
                    col = accent
                if cuff and name in ('front', 'back', 'right', 'left') and j >= fh - cuff[0]:
                    col = cuff[1]
                if name == 'top':
                    f = 14
                elif name == 'bottom':
                    f = -40
                else:
                    if name in ('front', 'back'):
                        half = max(0.5, (fw - 1) / 2)
                        cen = 1.0 - abs(i - half) / half
                        f = -20 + 28 * cen
                        if name == 'back':
                            f -= 8
                    else:
                        f = -26 if name == inner else -14
                    f += RIPPLE[(i + 2 * len(name)) % len(RIPPLE)] * (0.5 if fw > 2 else 0.25)
                    f -= 16 * t
                    if shoulder and j == 0:
                        f += 12
                    if hem and j == fh - 1 and fh > 2:
                        f -= 22
                px[x + i, y + j] = shade(col, f)


def wood(img, uv, size):
    w, h, d = size
    px = img.load()
    for name, (x, y, fw, fh) in faces(uv[0], uv[1], w, h, d).items():
        for j in range(fh):
            for i in range(fw):
                f = 10 if (name == 'top' or j == 0) else (-22 if name == 'bottom' else 0)
                px[x + i, y + j] = shade(WOOD, f)
    if w == 7:
        # Only the front face is painted. The rest of the pendant UV is transparent (tan RGB, so mip-mapping does not
        # darken the edge). Front: a 7x7 dark-wood medallion with the corners cut round and ONE cream air swirl
        # (an open square spiral, centre to rim, no closed ring), so it cannot read as a target or an eye.
        x0, y0 = uv
        for j in range(8):
            for i in range(16):
                px[x0 + i, y0 + j] = DISC_LIGHT[:3] + (0,)
        x, y, fw, fh = faces(uv[0], uv[1], w, h, d)['front']
        G = (112, 70, 34, 255)    # dark carved wood field
        L = (244, 228, 188, 255)  # cream swirl
        rows = ('.GLLLG.',
                'GLGGGLG',
                'LGLLLGL',
                'LGLGLGL',
                'LGLGGGL',
                'GGLLLLG',
                '.GGGGG.')
        for j in range(7):
            for i in range(7):
                ch = rows[j][i]
                px[x + i, y + j] = (0, 0, 0, 0) if ch == '.' else (G if ch == 'G' else L)


def box(name, part, uv, origin, size, inflate, mirror=False, rot=None, pivot=None):
    """rot (degrees xyz) + pivot (xyz, part-local) tilt the box about the pivot (optional, see EarthHeadgear)."""
    out = {'name': name, 'part': part, 'uv': list(uv), 'origin': list(origin), 'size': list(size),
           'inflate': inflate, 'mirror': mirror}
    if rot is not None:
        out['rotation'] = list(rot)
        out['pivot'] = list(pivot if pivot is not None else (0, 0, 0))
    return out


def shelf(items, x0=0, y0=0, width=64):
    """Shelf-pack (name, (w, h, d)) boxes into UV origins starting at (x0, y0)."""
    out = {}
    x, y, row = x0, y0, 0
    for name, (w, h, d) in items:
        bw, bh = 2 * d + 2 * w, d + h
        if x + bw > width:
            x, y, row = x0, y + row, 0
        out[name] = (x, y)
        x += bw
        row = max(row, bh)
    return out


PEND_UV = (8, 44)  # 7x7x1 pendant: 16 x 8 px (u 8..24, v 44..52)


def paint_cord(img, mantle):
    """1 px cord painted flat on the torso front (u 4..12, v 4..16): down both sides from the collar to the disc.
    Under the nun's mantle (rows 0-2 hidden) the two strands show below its lower edge, hanging to the disc."""
    px = [(1, 0), (6, 0)]   # 1 px cord going up from the medallion to the collar
    if mantle:
        px = [(0, 3), (7, 3)]
    for i, j in px:
        img.putpixel((4 + i, 4 + j), CORD)


def necklace_boxes(mantle):
    """A 7x7x1 medallion with the air swirl painted on its front, ~0.5 px proud of the robe (nun: lower, below the mantle)."""
    y = 3.4 if mantle else 0.9
    return [box('pendant', 'body', PEND_UV, (-3.5, y, -3.1), (7, 7, 1), 0.0)]


def robe(main, trim, necklace, mantle, plain=False):
    img = Image.new('RGBA', SIZE, (0, 0, 0, 0))
    # torso (0,0) 24x16
    def vneck(name, i, j, fw, fh):
        return name == 'front' and ((j == 0 and 2 <= i <= 5) or (j == 1 and 3 <= i <= 4))
    cloth(img, (0, 0), (8, 12, 4), main, None if plain else trim, None if plain else vneck)
    boxes = [box('torso', 'body', (0, 0), (-4, 0, -2), (8, 12, 4), 0.6)]
    # sash (24,0) 24x6
    cloth(img, (24, 0), (8, 2, 4), trim, hem=False, shoulder=False)
    boxes.append(box('sash', 'body', (24, 0), (-4, 7.5, -2), (8, 2, 4), 0.9))
    # sleeves (0,16) and (16,16): 16x16 each, cuff band on the last 2 rows
    cuff = (2, shade(main if plain else trim, -22)[:3])
    cloth(img, (0, 16), (4, 12, 4), main, inner='left', cuff=cuff, hem=False)
    cloth(img, (16, 16), (4, 12, 4), main, inner='right', cuff=cuff, hem=False)
    boxes.append(box('sleeve_r', 'right_arm', (0, 16), (-3, -2, -2), (4, 12, 4), SLEEVE_INFLATE))
    boxes.append(box('sleeve_l', 'left_arm', (16, 16), (-1, -2, -2), (4, 12, 4), SLEEVE_INFLATE, True))
    if mantle:
        # shoulder mantle (32,16) 30x8, in the trim colour
        cloth(img, (32, 16), (10, 3, 5), trim)
        boxes.append(box('mantle', 'body', (32, 16), (-5, -0.5, -2.5), (10, 3, 5), 0.5))
    if necklace:
        paint_cord(img, mantle)
        wood(img, PEND_UV, (7, 7, 1))
        boxes += necklace_boxes(mantle)
    return img, boxes


PALE = (240, 204, 76)
SASH_TAN = (214, 140, 58)


def band(img, uv, size, rows, delta):
    """Darken (delta < 0) or lighten the listed rows of the four side faces of a painted box: soft horizontal fold bands."""
    px = img.load()
    w, h, d = size
    for name, (x, y, fw, fh) in faces(uv[0], uv[1], w, h, d).items():
        if name in ('top', 'bottom'):
            continue
        for j in rows:
            if 0 <= j < fh:
                for i in range(fw):
                    r, g, b, a = px[x + i, y + j]
                    if a:
                        px[x + i, y + j] = shade((r, g, b), delta)


def anointing_robe():
    """Yellow ceremonial robe with fold shading and an orange-tan sash. The shoulder cowl belongs to the hood style
    (head-part boxes of anointing_hood), so the robe itself stays a plain robe."""
    return robe(PALE, SASH_TAN, False, False, plain=True)


HOOD_PALETTE = {
    'light': (242, 207, 107), 'base': (227, 179, 65), 'shade': (184, 134, 42), 'deep': (156, 110, 30),
    'rim': (248, 224, 146), 'inner': (140, 98, 28),
    'drape': (214, 164, 54), 'drape_sh': (176, 126, 38), 'drape_hem': (150, 104, 30),
}
HEAD_BLOCK = dict(x=4.2, z=4.2, y0=-8.2, y1=0.2)


def _in_head(P, margin=0.0):
    """True where a voxel (centre P, half size margin) reaches more than 0.25 px into the head cube."""
    margin = max(0.0, margin - 0.25)
    return ((np.abs(P[:, 0]) < HEAD_BLOCK['x'] + margin) & (np.abs(P[:, 2]) < HEAD_BLOCK['z'] + margin)
            & (P[:, 1] > HEAD_BLOCK['y0'] - margin) & (P[:, 1] < HEAD_BLOCK['y1'] + margin))


def _superdome(ax, az, zc, cy, ry, power=3.0):
    """Soft rounded-square plan, cylinder below cy, ellipse above: the hood body."""
    def g(P):
        q = (np.abs(P[:, 0] / ax) ** power + np.abs((P[:, 2] - zc) / az) ** power) ** (1.0 / power)
        v = np.maximum(cy - P[:, 1], 0) / ry
        return q * q + v * v - 1.0
    return vs.implicit(g)


def _arch_half_width(y):
    """Half width of the face opening: round arch on top, vertical along the cheeks, tapering in toward the chin."""
    top, yc, hw = -9.6, -4.8, 4.45
    arch = hw * np.clip(1.0 - (np.abs(np.minimum(y - yc, 0)) / (yc - top)) ** 2.4, 0, 1) ** (1 / 2.4)
    taper = 1.0 - 1.35 * np.clip((y + 0.5) / 2.2, 0, 1)
    return np.where(y < yc, arch, hw) * np.where(y > -0.5, taper, 1.0)


ARCH_TOP = -9.6


def _opening(P):
    """Signed distance (approx, px) to the arch opening in the xy plane: negative inside the opening."""
    ox = _arch_half_width(P[:, 1])
    return np.maximum(np.abs(P[:, 0]) - ox, ARCH_TOP - P[:, 1]) * 0.8 + 0.0


def _fold(P, centre_z, count=4):
    """Fold phase 0..1 running diagonally around the head: dark bands where the phase is below 0.28."""
    th = np.arctan2(P[:, 0], -(P[:, 2] - centre_z))
    u = th / np.pi * count * 0.5 + P[:, 1] * 0.09
    return u - np.floor(u)


def anointing_hood():
    """Soft cloth hood built as a voxel sculpt (see build_scripts/gear/voxel_sculpt.py): an egg-shaped hood shell with a
    soft point toward the back, an ARCH face opening with a lighter rolled rim, cheek panels that taper in toward the
    chin, vertical fold bands, and a cowl that widens over the shoulders with a front drape (all on the head part:
    a helmet item only renders head parts)."""
    outer = _superdome(5.3, 5.5, 0.5, -5.0, 5.4)
    inner = _superdome(4.3, 4.5, 0.5, -5.0, 4.4)
    tail_o = vs.capsule((0, -7.4, 2.2), (0, -7.0, 5.9), 2.8, 1.2)
    tail_i = vs.capsule((0, -7.4, 2.2), (0, -7.0, 5.9), 1.8, 0.2)
    shell_out = vs.union(outer, tail_o)
    shell_in = vs.union(inner, tail_i)
    bottom = 1.3
    hood = lambda P: np.maximum.reduce([shell_out(P), -shell_in(P), P[:, 1] - bottom])
    grown = vs.offset(shell_out, -0.5)   # rolled rim: the outer surface pushed out 0.5
    grown = lambda P: shell_out(P) - 0.5
    rim_zone = lambda P: np.maximum.reduce([grown(P), -shell_in(P), P[:, 1] - bottom, P[:, 2] + 3.2,
                                            _opening(P) - 0.75])

    def front_open(P):
        return (P[:, 2] < -0.5) & (_opening(P) < 0)

    def hood_color(P):
        n = vs.normals(shell_out, P)
        depth = -shell_out(P)
        # a lit crown, shaded lower back, and four vertical fold bands (wide, so the runs merge)
        keys = np.where(n[:, 1] < -0.8, 'light', 'base')
        keys = np.where((P[:, 1] > -1.5) & (keys == 'base'), 'shade', keys)     # darker toward the lower edge
        th = np.arctan2(P[:, 0], -(P[:, 2] - 0.5)) / np.pi          # -1..1 around the head, 0 = front
        slant = P[:, 1] * 0.012
        for c0, w0, k in ((0.34, 0.04, 'shade'), (0.62, 0.045, 'deep'), (0.9, 0.05, 'shade')):
            d = np.abs(np.abs(th) - c0 - slant)
            keys = np.where((d < w0) & (n[:, 1] > -0.8) & (P[:, 1] > -8.6) & (P[:, 2] > -1.5), k, keys)
        near_open = (_opening(P) < 1.1) & (P[:, 2] < 0.5)
        keys = np.where((depth > 0.5) & near_open & (P[:, 1] > -7.5), 'inner', keys)
        return keys.astype(object)

    def rim_color(P):
        return np.full(len(P), 'rim', dtype=object)

    # cowl (a helmet item only draws the head part, so it is head-part geometry too): a bell that widens toward the shoulders plus a flat shoulder cap
    def cowl(P):
        t = np.clip(P[:, 1] / 3.4, 0, 1)
        rx = 8.0 + 0.5 * t
        rz = 3.9 + 0.6 * t
        q = (np.abs(P[:, 0] / rx) ** 5 + np.abs(P[:, 2] / rz) ** 5) ** (1 / 5)
        d_out = (q - 1.0) * rz
        d_in = q * rz - (rz - 1.0)
        bell = np.maximum.reduce([d_out, -d_in, -0.25 - P[:, 1], P[:, 1] - 3.4])
        cap = vs.subtract(vs.ellipsoid((0, -1.1, 0), (9.0, 1.2, 4.4)), vs.ellipsoid((0, -1.1, 0), (8.0, 0.5, 3.6)))(P)
        return np.minimum(bell, cap)

    def cowl_carve(P, h):
        arm = (np.abs(P[:, 0]) > 3.8) & (P[:, 1] > -0.3) & (np.abs(P[:, 2]) < 2.6)
        return arm | _in_head(P, h)

    def cowl_color(P):
        ph = _fold(P, 0.0, 5)
        keys = np.where(P[:, 1] < -0.6, 'light', np.where(ph < 0.2, 'shade', 'base'))
        return keys.astype(object)

    drape_out = lambda P: vs.ellipsoid((0, -1.0, -0.5), (3.6, 7.0, 4.6))(P)

    def drape(P):
        return np.maximum.reduce([drape_out(P), -(vs.ellipsoid((0, -1.0, -0.5), (2.9, 6.2, 3.8))(P)),
                                  P[:, 2] + 2.5, 0.3 - P[:, 1], P[:, 1] - 5.4])

    def drape_color(P):
        return np.where(P[:, 1] > 4.6, 'drape_hem', np.where(_fold(P, 0.0, 6) < 0.3, 'drape_sh', 'drape')).astype(object)

    head_carve = lambda P, h: _in_head(P, h) | front_open(P)
    fine = lambda P: (P[:, 2] < 0.5) | (P[:, 1] < -8.0) | (np.abs(P[:, 0]) > 4.4)   # all but the back centre in 0.5 px
    body_layers = [
        vs.voxelize(cowl, cowl_color, (-8, 8), (-3, 6), (-6, 6), res=1.0, carve=cowl_carve),
        vs.voxelize(drape, drape_color, (-5, 5), (-1, 6), (-7, 0), res=1.0, carve=cowl_carve),
    ]
    head_boxes = vs.sculpt_boxes(hood, hood_color, (-6, 6), (-11, 2), (-7, 8), fine=fine, carve=head_carve,
                                 overlay=(rim_zone, rim_color))
    body_boxes = vs.merge_boxes(vs.merge_layers(body_layers), res=1.0)
    jb, img, ts = vs.pack_boxes({'head': head_boxes + body_boxes}, HOOD_PALETTE, name_prefix='k')
    return img, jb, ts


def young_shawl():
    img = Image.new('RGBA', SIZE, (0, 0, 0, 0))
    cloth(img, (0, 0), (8, 12, 4), YELLOW)
    cloth(img, (24, 0), (8, 2, 4), ORANGE, hem=False, shoulder=False)
    cuff = (2, shade(ORANGE, -10)[:3])
    cloth(img, (0, 16), (4, 12, 4), YELLOW, inner='left', cuff=cuff, hem=False)
    cloth(img, (16, 16), (4, 12, 4), YELLOW, inner='right', cuff=cuff, hem=False)
    cloth(img, (32, 16), (10, 4, 6), ORANGE)   # 32x10 -> 32..64 x 16..26
    boxes = [box('torso', 'body', (0, 0), (-4, 0, -2), (8, 12, 4), 0.6),
             box('sash', 'body', (24, 0), (-4, 7.5, -2), (8, 2, 4), 0.9),
             box('sleeve_r', 'right_arm', (0, 16), (-3, -2, -2), (4, 12, 4), SLEEVE_INFLATE),
             box('sleeve_l', 'left_arm', (16, 16), (-1, -2, -2), (4, 12, 4), SLEEVE_INFLATE, True),
             box('shawl', 'body', (32, 16), (-5, -0.6, -3), (10, 4, 6), 0.4)]
    return img, boxes


def trousers(main, cuff_col):
    """Young airbender leggings slot: loose gathered trousers, not a skirt. Two separate legs: a straight upper leg,
    a baggy puffed lower leg (inflate 0.8) and a narrow darker cuff band at the shin (inflate 0.45), ending
    2 px above the ankle where the boots start."""
    img = Image.new('RGBA', SIZE, (0, 0, 0, 0))
    parts = {'hip': ((0, 0), (8, 3, 4)), 'upper': ((24, 0), (4, 5, 4)), 'lower': ((40, 0), (4, 3, 4)),
             'hem': ((0, 9), (4, 2, 4))}
    px = img.load()
    for key, (uv, size) in parts.items():
        w, h, d = size
        for name, (x, y, fw, fh) in faces(uv[0], uv[1], w, h, d).items():
            for j in range(fh):
                for i in range(fw):
                    if name == 'top':
                        f = 10
                    elif name == 'bottom':
                        f = -45
                    else:
                        fold = (4, -10, -20, -6)[(i + (0 if name == 'front' else 1)) % 4]
                        if name in ('left', 'right'):
                            fold -= 8
                        if name == 'back':
                            fold -= 8
                        t = j / max(1, fh - 1)
                        # the puffed lower leg is lit on top (bulge) and shadowed where it gathers into the cuff
                        f = fold + (8 - 24 * t if key == 'lower' else -8 * t)
                        if key == 'hem':
                            f = f - 6 + (-14 if j == 0 else 0)
                    px[x + i, y + j] = shade(cuff_col if key == 'hem' else main, f)
    boxes = [box('hip', 'body', (0, 0), (-4, 9, -2), (8, 3, 4), 0.75)]
    for side, part, mir in (('r', 'right_leg', False), ('l', 'left_leg', True)):
        boxes += [box('upper_' + side, part, (24, 0), (-2, 0, -2), (4, 5, 4), 0.5, mir),
                  box('lower_' + side, part, (40, 0), (-2, 5, -2), (4, 3, 4), 0.8, mir),
                  box('hem_' + side, part, (0, 9), (-2, 8, -2), (4, 2, 4), 0.45, mir)]
    return img, boxes


def skirt(main, hem_col):
    """Leggings slot: hip box on the body, per leg a flared upper + lower box and a darker hem band, ending
    ~2 px above the ankle (boots draw at inflate 1.0, so the flare uses 0.5 / 1.15 / 1.3). Folds: vertical stripes."""
    img = Image.new('RGBA', SIZE, (0, 0, 0, 0))
    parts = {'hip': ((0, 0), (8, 3, 4)), 'upper': ((24, 0), (4, 5, 4)), 'lower': ((40, 0), (4, 4, 4)),
             'hem': ((0, 9), (4, 1, 4))}
    px = img.load()
    for key, (uv, size) in parts.items():
        w, h, d = size
        for name, (x, y, fw, fh) in faces(uv[0], uv[1], w, h, d).items():
            for j in range(fh):
                for i in range(fw):
                    if name == 'top':
                        f = 10
                    elif name == 'bottom':
                        f = -45
                    else:
                        fold = (0, -12, -22, -8)[(i + (0 if name == 'front' else 1)) % 4]
                        if name in ('left', 'right'):
                            fold -= 10
                        if name == 'back':
                            fold -= 8
                        f = fold - 10 * j / max(1, fh - 1)
                        if key == 'hip':
                            f += 4
                    col = hem_col if key == 'hem' else main
                    px[x + i, y + j] = shade(col, f if key != 'hem' else f - 18)
    boxes = [box('hip', 'body', (0, 0), (-4, 9, -2), (8, 3, 4), 0.75)]
    for side, ox, part, mir in (('r', -2, 'right_leg', False), ('l', -2, 'left_leg', True)):
        boxes += [box('upper_' + side, part, (24, 0), (ox, 0, -2), (4, 5, 4), 0.5, mir),
                  box('lower_' + side, part, (40, 0), (ox, 5, -2), (4, 4, 4), 1.15, mir),
                  box('hem_' + side, part, (0, 9), (ox, 9, -2), (4, 1, 4), 1.3, mir)]
    return img, boxes


def main():
    os.makedirs(TEX_OUT, exist_ok=True)
    os.makedirs(os.path.dirname(JSON_OUT), exist_ok=True)
    styles = {}
    hood_img, hood_boxes, hood_ts = anointing_hood()
    for name, (img, boxes) in {'young_shawl': young_shawl(),
                               'monk_robe': robe(ORANGE, YELLOW, True, False),
                               'nun_robe': robe(YELLOW, ORANGE, True, True),
                               'anointing_robe': anointing_robe(),
                               'anointing_hood': (hood_img, (hood_boxes, [hood_ts, hood_ts])),
                               'young_skirt': trousers((238, 156, 44), (176, 82, 22)),
                               'monk_skirt': skirt(ORANGE, shade(ORANGE, -38)[:3]),
                               'nun_skirt': skirt(YELLOW, shade(YELLOW, -38)[:3])}.items():
        ts = list(SIZE)
        if name == 'anointing_hood':
            boxes, ts = boxes
        img.save(os.path.join(TEX_OUT, name + '.png'))
        styles[name] = {'texture_size': ts, 'boxes': boxes}
    with open(JSON_OUT, 'w', encoding='utf-8') as fh:
        json.dump({'texture_size': list(SIZE), 'styles': styles}, fh, indent=2)
    print('wrote', len(styles), 'air garment styles')


if __name__ == '__main__':
    main()
