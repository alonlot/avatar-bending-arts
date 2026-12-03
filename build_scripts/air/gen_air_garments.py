"""Sculpted Air Nomad garments: air_garments.json (boxes) + 64x64 textures with shaded folds.

    python build_scripts/air/gen_air_garments.py

Styles (chest pieces plus robe-skirt leggings; boots stay on the vanilla layers):
  young_shawl : yellow shirt, ORANGE shawl box over the shoulders and an orange sash
  monk_robe   : orange robe, yellow V-neck/sash/cuffs, wooden insignia necklace
  nun_robe    : yellow robe, orange mantle/sash/cuffs, wooden insignia necklace
Box coordinates are vanilla HumanoidModel part-local. The necklace is 8 bead boxes in a U across
the upper chest and a 7x7x1 flat wooden medallion (painted Air Nomad spiral) at the sternum, ~0.5 px proud.
  anointing_robe / anointing_hood : plain yellow robe with sash; hooded head piece with a dark face rim.
  young_skirt (loose gathered trousers) / monk_skirt / nun_skirt : leggings slot, a flared robe skirt per leg + hip box, dark hem.
"""
import json
import os
from PIL import Image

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
    """Yellow ceremonial robe with fold shading and an orange-tan sash, plus a wide soft cowl collar on the body:
    a shoulder ring, a front drape and a longer back drape tilted outward, and two sloping shoulder flaps."""
    img, boxes = robe(PALE, SASH_TAN, False, False, plain=True)
    parts = [('cowl_top', (12, 1, 6)), ('cowl_f', (10, 4, 1)), ('cowl_b', (11, 4, 1)),
             ('cowl_r', (3, 2, 5)), ('cowl_l', (3, 2, 5))]
    uv = shelf(parts, 0, 32)
    for name, size in parts:
        cloth(img, uv[name], size, PALE, hem=name in ('cowl_f', 'cowl_b'))
        band(img, uv[name], size, [1] if size[1] >= 3 else [], -9)
    boxes += [
        box('cowl_top', 'body', uv['cowl_top'], (-6, -1.2, -3), (12, 1, 6), 0.3),
        box('cowl_f', 'body', uv['cowl_f'], (-5, -0.5, -3.3), (10, 4, 1), 0.25, rot=(-20, 0, 0), pivot=(0, -0.5, -3.3)),
        box('cowl_b', 'body', uv['cowl_b'], (-5.5, -0.2, 2.3), (11, 4, 1), 0.15, rot=(12, 0, 0), pivot=(0, -0.2, 2.3)),
        box('cowl_r', 'body', uv['cowl_r'], (-8.2, -1.4, -2.5), (3, 2, 5), 0.2, rot=(0, 0, -30), pivot=(-5.2, -1.4, 0)),
        box('cowl_l', 'body', uv['cowl_l'], (5.2, -1.4, -2.5), (3, 2, 5), 0.2, mirror=True, rot=(0, 0, 30), pivot=(5.2, -1.4, 0)),
    ]
    return img, boxes


# arch-shaped face opening on the 8 wide x 9 tall front face of the hood: columns that are cut away, per row
ARCH = {3: (3, 4), 4: (2, 5), 5: (1, 6), 6: (1, 6), 7: (1, 6), 8: (1, 6)}


def anointing_hood():
    """Soft cloth hood: a tall main box whose front face is cut to an ARCH (rounded top edge) with a thin lighter rolled
    rim around it, three stepped tiers narrowing to a crown that peaks slightly backward, side drapes that flare
    outward toward the bottom, and a tail of cloth behind. Fold bands are painted as shade stripes. The shoulder cowl
    lives on the robe (body part), not here."""
    parts = [('hood', (8, 9, 8)), ('tier2', (7, 2, 7)), ('tier3', (5, 2, 5)), ('peak', (3, 3, 3)),
             ('side_r', (1, 6, 7)), ('side_l', (1, 6, 7)), ('rim_top', (5, 1, 1)), ('rim_r', (1, 6, 1)),
             ('rim_l', (1, 6, 1)), ('tail', (5, 10, 1))]
    uv = shelf(parts)
    img = Image.new('RGBA', SIZE, (0, 0, 0, 0))
    sizes = dict(parts)
    for name, size in parts:
        base = PALE
        cloth(img, uv[name], size, base, hem=name in ('hood', 'side_r', 'side_l', 'tail'),
              inner='left' if name == 'side_r' else ('right' if name == 'side_l' else None))
    px = img.load()
    # soft fold bands across the big box and the drapes
    band(img, uv['hood'], sizes['hood'], [2, 6], -10)
    band(img, uv['hood'], sizes['hood'], [4], 8)
    for n in ('side_r', 'side_l', 'tail'):
        band(img, uv[n], sizes[n], [1, 4], -9)
        band(img, uv[n], sizes[n], [2], 7)
    for n in ('tier2', 'tier3'):
        band(img, uv[n], sizes[n], [1], -12)
    # top faces: shade from front (dark) to back (light), so the dome reads rounded
    for n in ('hood', 'tier2', 'tier3', 'peak'):
        tx, ty, tw, th = faces(uv[n][0], uv[n][1], *sizes[n])['top']
        for j in range(th):
            for i in range(tw):
                px[tx + i, ty + j] = shade(PALE, -24 + 44 * j / max(1, th - 1))
    for n in ('rim_top', 'rim_r', 'rim_l'):
        cloth(img, uv[n], sizes[n], shade(PALE, 22)[:3], hem=False, shoulder=False)
    # arch opening: the front face of the hood
    fx, fy, fw, fh = faces(uv['hood'][0], uv['hood'][1], *sizes['hood'])['front']
    for j, (c0, c1) in ARCH.items():
        for i in range(c0, c1 + 1):
            px[fx + i, fy + j] = (0, 0, 0, 0)
    # cheek folds just beside the opening
    for j in range(3, 9):
        for i in (0, 7):
            r, g, b, a = px[fx + i, fy + j]
            px[fx + i, fy + j] = shade((r, g, b), -8)
    boxes = [
        box('hood', 'head', uv['hood'], (-4, -9, -4), (8, 9, 8), 0.5),
        box('tier2', 'head', uv['tier2'], (-3.5, -11, -3.5), (7, 2, 7), 0.25),
        box('tier3', 'head', uv['tier3'], (-2.5, -12.5, -2.5), (5, 2, 5), 0.1),
        box('peak', 'head', uv['peak'], (-1.5, -14, -0.5), (3, 3, 3), 0.0, rot=(-28, 0, 0), pivot=(0, -11.5, 1)),
        box('side_r', 'head', uv['side_r'], (-5.1, -3.5, -3.5), (1, 6, 7), 0.0, rot=(0, 0, 14), pivot=(-4.6, -3.5, 0)),
        box('side_l', 'head', uv['side_l'], (4.1, -3.5, -3.5), (1, 6, 7), 0.0, mirror=True, rot=(0, 0, -14), pivot=(4.6, -3.5, 0)),
        box('rim_top', 'head', uv['rim_top'], (-2.5, -7.3, -5.0), (5, 1, 1), 0.0),
        box('rim_r', 'head', uv['rim_r'], (-4, -6.3, -5.0), (1, 6, 1), 0.0),
        box('rim_l', 'head', uv['rim_l'], (3, -6.3, -5.0), (1, 6, 1), 0.0),
        box('tail', 'head', uv['tail'], (-2.5, -3, 2.9), (5, 10, 1), 0.1, rot=(5, 0, 0), pivot=(0, -3, 2.9)),
    ]
    return img, boxes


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
    for name, (img, boxes) in {'young_shawl': young_shawl(),
                               'monk_robe': robe(ORANGE, YELLOW, True, False),
                               'nun_robe': robe(YELLOW, ORANGE, True, True),
                               'anointing_robe': anointing_robe(),
                               'anointing_hood': anointing_hood(),
                               'young_skirt': trousers((238, 156, 44), (176, 82, 22)),
                               'monk_skirt': skirt(ORANGE, shade(ORANGE, -38)[:3]),
                               'nun_skirt': skirt(YELLOW, shade(YELLOW, -38)[:3])}.items():
        img.save(os.path.join(TEX_OUT, name + '.png'))
        styles[name] = {'texture_size': list(SIZE), 'boxes': boxes}
    with open(JSON_OUT, 'w', encoding='utf-8') as fh:
        json.dump({'texture_size': list(SIZE), 'styles': styles}, fh, indent=2)
    print('wrote', len(styles), 'air garment styles')


if __name__ == '__main__':
    main()
