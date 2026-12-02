"""Sculpted Air Nomad garments: air_garments.json (boxes) + 64x64 textures with shaded folds.

    python build_scripts/air/gen_air_garments.py

Styles (chest pieces only; leggings and boots stay on the vanilla layers):
  young_shawl : yellow shirt, ORANGE shawl box over the shoulders and an orange sash
  monk_robe   : orange robe, yellow V-neck/sash/cuffs, wooden insignia necklace
  nun_robe    : yellow robe, orange mantle/sash/cuffs, wooden insignia necklace
Box coordinates are vanilla HumanoidModel part-local. The necklace is 8 bead boxes in a U across
the upper chest and a 3x3x1 pendant at the sternum standing ~0.5 px proud of the robe surface.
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
WOOD = (150, 98, 54)
WOOD_DARK = (96, 60, 32)
WOOD_LIGHT = (196, 142, 84)
SWIRL = (240, 224, 186)

FOLD = [0, -12, -26, -12, 5, -9, -24, -10]


def shade(c, f):
    """f in -100..100 percent: negative darkens, positive lightens."""
    if f >= 0:
        return tuple(min(255, int(v + (255 - v) * f / 100)) for v in c) + (255,)
    return tuple(max(0, int(v * (100 + f) / 100)) for v in c) + (255,)


def faces(u, v, w, h, d):
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d),
            'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}


def cloth(img, uv, size, base, accent=None, accent_fn=None, hem=True, shoulder=True):
    """Paint a cloth box: vertical fold columns, light top rows, dark hem row."""
    w, h, d = size
    px = img.load()
    for name, (x, y, fw, fh) in faces(uv[0], uv[1], w, h, d).items():
        for j in range(fh):
            for i in range(fw):
                col = base
                if accent_fn and name in ('front', 'back', 'right', 'left') and accent_fn(name, i, j, fw, fh):
                    col = accent
                if name == 'top':
                    f = 16
                elif name == 'bottom':
                    f = -38
                else:
                    f = FOLD[(i + 3 * len(name)) % len(FOLD)]
                    if shoulder and j == 0:
                        f += 14
                    if hem and j == fh - 1 and fh > 2:
                        f -= 28
                px[x + i, y + j] = shade(col, f)


def wood(img, uv, size):
    w, h, d = size
    px = img.load()
    for name, (x, y, fw, fh) in faces(uv[0], uv[1], w, h, d).items():
        for j in range(fh):
            for i in range(fw):
                f = 10 if (name == 'top' or j == 0) else (-22 if name == 'bottom' or (i + j) % 3 == 2 else 0)
                px[x + i, y + j] = shade(WOOD, f)
    # pendant: round-ish disc, 5x5 front, pale-tan three-swirl curls carved on mid-brown wood
    if w == 5:
        x, y, fw, fh = faces(uv[0], uv[1], w, h, d)['front']
        swirl = ('.XXX.', 'X...X', 'X.XX.', 'X....', '.XXX.')
        tan = (214, 176, 118, 255)
        for j in range(5):
            for i in range(5):
                c = shade(WOOD, -6)
                if (i in (0, 4)) and (j in (0, 4)):
                    c = shade(WOOD_DARK, -25)
                elif swirl[j][i] == 'X':
                    c = tan
                px[x + i, y + j] = c


def box(name, part, uv, origin, size, inflate, mirror=False):
    return {'name': name, 'part': part, 'uv': list(uv), 'origin': list(origin), 'size': list(size),
            'inflate': inflate, 'mirror': mirror}


BEAD_UV = (0, 44)
PEND_UV = (8, 44)


def necklace_boxes():
    left = [(-3.6, 0.4), (-3.3, 1.5), (-2.5, 2.5), (-1.5, 3.0)]
    out = []
    for k, (x, y) in enumerate(left):
        out.append(box('bead_l%d' % k, 'body', BEAD_UV, (x, y, -3.1), (1, 1, 1), 0.0))
        out.append(box('bead_r%d' % k, 'body', BEAD_UV, (-x - 1.0, y, -3.1), (1, 1, 1), 0.0))
    out.append(box('pendant', 'body', PEND_UV, (-2.5, 3.4, -3.2), (5, 5, 1), 0.0))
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
    cuff = lambda n, i, j, fw, fh: j >= fh - 2
    cloth(img, (0, 16), (4, 12, 4), main, trim, cuff)
    cloth(img, (16, 16), (4, 12, 4), main, trim, cuff)
    boxes.append(box('sleeve_r', 'right_arm', (0, 16), (-3, -2, -2), (4, 12, 4), 0.4))
    boxes.append(box('sleeve_l', 'left_arm', (16, 16), (-1, -2, -2), (4, 12, 4), 0.4, True))
    if mantle:
        # shoulder mantle (32,16) 30x8, in the trim colour
        cloth(img, (32, 16), (10, 3, 5), trim)
        boxes.append(box('mantle', 'body', (32, 16), (-5, -0.5, -2.5), (10, 3, 5), 0.5))
    if necklace:
        wood(img, BEAD_UV, (1, 1, 1))
        wood(img, PEND_UV, (5, 5, 1))
        boxes += necklace_boxes()
    return img, boxes


def young_shawl():
    img = Image.new('RGBA', SIZE, (0, 0, 0, 0))
    cloth(img, (0, 0), (8, 12, 4), YELLOW)
    cloth(img, (24, 0), (8, 2, 4), ORANGE, hem=False, shoulder=False)
    cloth(img, (0, 16), (4, 12, 4), YELLOW)
    cloth(img, (16, 16), (4, 12, 4), YELLOW)
    cloth(img, (32, 16), (10, 4, 6), ORANGE)   # 32x10 -> 32..64 x 16..26
    boxes = [box('torso', 'body', (0, 0), (-4, 0, -2), (8, 12, 4), 0.6),
             box('sash', 'body', (24, 0), (-4, 7.5, -2), (8, 2, 4), 0.9),
             box('sleeve_r', 'right_arm', (0, 16), (-3, -2, -2), (4, 12, 4), 0.4),
             box('sleeve_l', 'left_arm', (16, 16), (-1, -2, -2), (4, 12, 4), 0.4, True),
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
