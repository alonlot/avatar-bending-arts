"""Sculpted Air Nomad garments: air_garments.json (boxes) + 64x64 textures with shaded folds.

    python build_scripts/air/gen_air_garments.py

Styles (chest pieces only; leggings and boots stay on the vanilla layers):
  young_shawl : yellow shirt, ORANGE shawl box over the shoulders and an orange sash
  monk_robe   : orange robe, yellow V-neck/sash/cuffs, wooden insignia necklace
  nun_robe    : yellow robe, orange mantle/sash/cuffs, wooden insignia necklace
Box coordinates are vanilla HumanoidModel part-local. The necklace is 8 bead boxes in a U across
the upper chest and a 3x3x1 pendant at the sternum standing ~0.8 px proud of the robe surface.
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
    if w == 3:
        # 3x3 insignia disc: dark rim pixels at the corners, a 2-tone air curl (light arc, dark tail)
        x, y, fw, fh = faces(uv[0], uv[1], w, h, d)['front']
        rim = WOOD_DARK + (255,)
        body = WOOD + (255,)
        light = WOOD_LIGHT + (255,)
        tail = (110, 70, 34, 255)
        rows = ((rim, light, light), (light, body, tail), (body, tail, rim))
        for j in range(3):
            for i in range(3):
                px[x + i, y + j] = rows[j][i]


def box(name, part, uv, origin, size, inflate, mirror=False):
    return {'name': name, 'part': part, 'uv': list(uv), 'origin': list(origin), 'size': list(size),
            'inflate': inflate, 'mirror': mirror}


BEAD_UV = (0, 44)
PEND_UV = (8, 44)  # 3x3x1 pendant: 8 x 4 px


def necklace_boxes():
    """U-shaped cord of 1 px beads (vertical sides, rounded bottom) with the 3x3x1 pendant at the sternum."""
    left = [(-3.0, 0.3), (-2.9, 1.3), (-2.2, 2.2), (-1.2, 2.7)]
    out = []
    for k, (x, y) in enumerate(left):
        out.append(box('bead_l%d' % k, 'body', BEAD_UV, (x, y, -3.1), (1, 1, 1), 0.0))
        out.append(box('bead_r%d' % k, 'body', BEAD_UV, (-x - 1.0, y, -3.1), (1, 1, 1), 0.0))
    out.append(box('pendant', 'body', PEND_UV, (-1.5, 3.3, -3.4), (3, 3, 1), 0.0))
    return out


def robe(main, trim, necklace, mantle):
    img = Image.new('RGBA', SIZE, (0, 0, 0, 0))
    # torso (0,0) 24x16
    def vneck(name, i, j, fw, fh):
        return name == 'front' and ((j == 0 and 2 <= i <= 5) or (j == 1 and 3 <= i <= 4))
    cloth(img, (0, 0), (8, 12, 4), main, trim, vneck)
    boxes = [box('torso', 'body', (0, 0), (-4, 0, -2), (8, 12, 4), 0.6)]
    # sash (24,0) 24x6
    cloth(img, (24, 0), (8, 2, 4), trim, hem=False, shoulder=False)
    boxes.append(box('sash', 'body', (24, 0), (-4, 7.5, -2), (8, 2, 4), 0.9))
    # sleeves (0,16) and (16,16): 16x16 each, cuff band on the last 2 rows
    cuff = (2, shade(trim, -22)[:3])
    cloth(img, (0, 16), (4, 12, 4), main, inner='left', cuff=cuff, hem=False)
    cloth(img, (16, 16), (4, 12, 4), main, inner='right', cuff=cuff, hem=False)
    boxes.append(box('sleeve_r', 'right_arm', (0, 16), (-3, -2, -2), (4, 12, 4), SLEEVE_INFLATE))
    boxes.append(box('sleeve_l', 'left_arm', (16, 16), (-1, -2, -2), (4, 12, 4), SLEEVE_INFLATE, True))
    if mantle:
        # shoulder mantle (32,16) 30x8, in the trim colour
        cloth(img, (32, 16), (10, 3, 5), trim)
        boxes.append(box('mantle', 'body', (32, 16), (-5, -0.5, -2.5), (10, 3, 5), 0.5))
    if necklace:
        wood(img, BEAD_UV, (1, 1, 1))
        wood(img, PEND_UV, (3, 3, 1))
        boxes += necklace_boxes()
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


def main():
    os.makedirs(TEX_OUT, exist_ok=True)
    os.makedirs(os.path.dirname(JSON_OUT), exist_ok=True)
    styles = {}
    for name, (img, boxes) in {'young_shawl': young_shawl(),
                               'monk_robe': robe(ORANGE, YELLOW, True, False),
                               'nun_robe': robe(YELLOW, ORANGE, True, True)}.items():
        img.save(os.path.join(TEX_OUT, name + '.png'))
        styles[name] = {'texture_size': list(SIZE), 'boxes': boxes}
    with open(JSON_OUT, 'w', encoding='utf-8') as fh:
        json.dump({'texture_size': list(SIZE), 'styles': styles}, fh, indent=2)
    print('wrote', len(styles), 'air garment styles')


if __name__ == '__main__':
    main()
