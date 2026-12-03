"""Bison whistle (Aang's): a small carved wooden whistle in the shape of a sky bison head.

    python build_scripts/air/gen_bison_whistle.py

Writes under src/main/resources/assets/avatarbending/:
  models/item/bison_whistle.json         3D element model (shape carries the look, not the texture)
  textures/item/bison_whistle_3d.png     16x16 texture the model samples (face art + plain tiles)
  textures/item/bison_whistle.png        16x16 inventory icon

Shape: one warm light-wood family with darker carved grooves, no white muzzle. A head much wider than tall
(10 x 6 x 4 px) with a broad flat forehead, a big dark arrow inlay pointing down to the nose, small low eyes set wide
apart, a flat upper lip almost as wide as the head with two nostrils, short bone horns that go out sideways from the top
corners and curve up (a base and a rotated tip each), a fringe of small bumps along the top edge, and a short round
mouthpiece with a dark hole at the top-back, hung from a thin cord loop of 1 px elements.
Called by gen_air_items.py as well.
"""
import json
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
MODEL_ITEM = os.path.join(ASSETS, 'models', 'item')

PAL = {
    '.': (0, 0, 0, 0),
    'W': (190, 142, 88, 255),    # warm light wood
    'w': (214, 168, 110, 255),   # wood highlight
    'm': (160, 114, 66, 255),    # wood shade
    'd': (112, 74, 40, 255),     # carved groove
    'K': (72, 42, 24, 255),      # arrow inlay / eyes / nostrils
    'H': (240, 228, 192, 255),   # bone horn
    'h': (196, 176, 134, 255),   # bone shade
    'C': (206, 176, 124, 255),   # cord
    'c': (118, 84, 50, 255),     # cord shade
    'O': (30, 18, 10, 255),      # mouthpiece hole
    'o': (52, 32, 18, 255),      # icon outline
}

# --- 3D model texture: face art for the head front and the lip, plus plain tiles for every other face ------------
HEAD_FRONT = (          # 10 x 6 at uv (0, 0): a wide chevron (8 px at its top edge, 4 rows, 2 px point over the nose)
    'wwwwwwwwww',       # arrowhead only on the front; its 2 px shaft is on the top face (tile 'top')
    'WKKKKKKKKW',
    'WWKKKKKKWW',
    'WWWKKKKWWW',
    'WKWWKKWWKW',
    'mWWWWWWWWm',
)
LIP_FRONT = (           # 9 x 2 at uv (0, 6): wide flat upper lip with two nostrils and the mouth line
    'WWKWWWKWW',
    'mmmmmmmmm',
)
TILES = {               # name: (u, v, rows)
    'top': (11, 0, ('WWKWW',) * 4),     # 5 x 4: the arrow shaft runs over the top face toward the back
    'wood': (0, 8, ('WWmW', 'WwWW', 'mWWw', 'WWmW')),
    'dark': (4, 8, ('dmdd', 'mdmd', 'ddmd', 'dmdd')),
    'bone': (8, 8, ('HHhH', 'HHHH', 'hHHH', 'HhHH')),
    'fringe': (12, 8, ('wwWw', 'wWww', 'wwwW', 'Wwww')),
    'cord': (0, 12, ('CcCC', 'CCcC', 'cCCC', 'CCCc')),
    'hole': (4, 12, ('OOOO', 'OOOO', 'OOOO', 'OOOO')),
    'tube': (8, 12, ('mWWm', 'mWwm', 'mWWm', 'mWwm')),
}


def tex_3d():
    img = Image.new('RGBA', (16, 16), PAL['.'])

    def blit(rows, x0, y0):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                img.putpixel((x0 + i, y0 + j), PAL[ch])
    blit(HEAD_FRONT, 0, 0)
    blit(LIP_FRONT, 0, 6)
    for u, v, rows in TILES.values():
        blit(rows, u, v)
    return img


# --- 16x16 icon: wide head, big arrow, sideways up-curved horns, fringe, mouthpiece and cord -----------------------
def icon_rows():
    """Hand-placed pixel rows (kept in code so the icon is reproducible); see the preview when editing."""
    g = [list('.' * 16) for _ in range(16)]

    def put(x, y, ch):
        g[y][x] = ch

    def rect(x0, y0, x1, y1, ch):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                put(x, y, ch)
    # cord loop (the horizontal mouthpiece is behind the head and not visible from the front)
    for x in (6, 7, 8, 9):
        put(x, 0, 'C')
    for y in (1, 2, 3):
        put(5, y, 'C')
        put(10, y, 'C')
    put(6, 4, 'C')
    put(9, 4, 'C')
    # fringe: bumps along the top of the head (none over the arrow shaft on the top face)
    for x in (4, 5, 10, 11):
        put(x, 5, 'w')
    for x in (3, 12):
        put(x, 5, 'W')
    for y in (4, 5):
        put(7, y, 'K')                  # the arrow shaft seen end-on over the top edge
        put(8, y, 'K')
    # head: 10 wide x 6 high, flat top and flat brow
    rect(3, 6, 12, 11, 'W')
    rect(3, 6, 12, 6, 'w')
    for x in range(3, 13):
        put(x, 11, 'm')
    put(3, 6, 'm')
    put(12, 6, 'm')
    # horns: out sideways from the top corners, then curving up and outward (bone), ears in the main wood tone
    for sx in (1, -1):
        def hx(x):
            return x if sx == 1 else 15 - x
        rect(min(hx(1), hx(2)), 7, max(hx(1), hx(2)), 8, 'H')        # base, out from the corner
        rect(min(hx(0), hx(1)), 5, max(hx(0), hx(1)), 6, 'H')         # rising
        put(hx(0), 4, 'H')                                          # tip
        put(hx(1), 8, 'h')
        put(hx(2), 8, 'h')
        put(hx(0), 6, 'h')
        rect(min(hx(1), hx(2)), 9, max(hx(1), hx(2)), 10, 'W')
    # wide arrowhead only (8 px top edge, rows 8/6/4/2) pointing at the nose; the shaft is on the top face
    rect(4, 7, 11, 7, 'K')
    rect(5, 8, 10, 8, 'K')
    rect(6, 9, 9, 9, 'K')
    rect(7, 10, 8, 10, 'K')
    # eyes: 1 px, just below the chevron's outer corners
    put(4, 10, 'K')
    put(11, 10, 'K')
    # upper lip (flat, nearly the head width) with nostrils, and the mouth line
    rect(4, 12, 11, 13, 'w')
    put(6, 12, 'K')
    put(9, 12, 'K')
    rect(4, 13, 11, 13, 'm')
    # mouthpiece: dark collar ring under the lip, bone tube with a black blow hole at its end
    rect(5, 14, 10, 14, 'd')
    put(6, 15, 'H')
    put(9, 15, 'H')
    rect(7, 15, 8, 15, 'O')
    return [''.join(r) for r in g]

def icon():
    """The icon with a 1 px dark outline round the head; the thin cord loop is drawn after the outline (it stays 1 px)."""
    img = Image.new('RGBA', (16, 16), PAL['.'])
    rows = icon_rows()
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch not in '.C':
                img.putpixel((i, j), PAL[ch])
    src = img.copy()
    for y in range(16):
        for x in range(16):
            if src.getpixel((x, y))[3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and src.getpixel((nx, ny))[3] > 0:
                        img.putpixel((x, y), PAL['o'])
                        break
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch == 'C':
                img.putpixel((i, j), PAL['C'])
    return img


# --- 3D element model ---------------------------------------------------------------------------------------
def tile(name):
    u, v, _rows = TILES[name]
    return [u, v, u + 4, v + 4]


def all_faces(name, **special):
    f = {k: {'uv': tile(name), 'texture': '#t'} for k in ('north', 'east', 'south', 'west', 'up', 'down')}
    for k, uv in special.items():
        f[k] = {'uv': uv, 'texture': '#t'}
    return f


def el(name, frm, to, faces, rotation=None):
    e = {'name': name, 'from': frm, 'to': to, 'faces': faces}
    if rotation:
        axis, angle, origin = rotation
        e['rotation'] = {'angle': angle, 'axis': axis, 'origin': origin}
    return e


def whistle_model():
    els = [
        # head: 10 wide x 6 high x 4 deep, broad flat forehead carrying the arrow inlay
        el('head', [3, 4, 6], [13, 10, 10], all_faces('wood', south=[0, 0, 10, 6], up=[11, 0, 16, 4])),
        # wide flat upper lip, one pixel proud of the face, nearly the head width
        el('lip', [3.5, 2, 10], [12.5, 4, 11.5], all_faces('wood', south=[0, 6, 9, 8])),
    ]
    # fringe: small bumps along the top edge of the forehead
    for i in (0, 1, 3, 4):   # none over the arrow shaft
        x0 = 3.2 + 2 * i
        els.append(el('fringe_%d' % i, [x0, 10, 8], [x0 + 1.6, 10.5 if i % 2 else 11, 10], all_faces('fringe')))
    # horns: a base going out sideways from the top corner, a tip rotated up and outward (bone)
    els += [
        el('horn_base_l', [1, 7.5, 6.5], [3, 10, 9.5], all_faces('bone')),
        el('horn_tip_l', [0, 9.5, 7], [2, 13, 9], all_faces('bone'), ('z', 22.5, [1.5, 9.5, 8])),
        el('horn_base_r', [13, 7.5, 6.5], [15, 10, 9.5], all_faces('bone')),
        el('horn_tip_r', [14, 9.5, 7], [16, 13, 9], all_faces('bone'), ('z', -22.5, [14.5, 9.5, 8])),
        # floppy ears under the horns
        el('ear_l', [1.5, 5, 7], [3, 7.5, 9], all_faces('wood')),
        el('ear_r', [13, 5, 7], [14.5, 7.5, 9], all_faces('wood')),
    ]
    # mouthpiece: a light bone tube out of the chin / lower lip pointing down and forward (visible from the front),
    # a dark ring at its base and a black blow hole at its tip; the cord loop rises from the top of the head
    els += [
        # (+z is the front; a +45 degree x rotation tips a tube that points forward down by 45 degrees)
        el('mouthpiece', [6.5, 0, 10.5], [9.5, 3, 15.5], all_faces('bone'), ('x', 45, [8, 1.5, 10.5])),
        el('mouthpiece_collar', [6, -0.5, 11.5], [10, 3.5, 12.7], all_faces('dark'), ('x', 45, [8, 1.5, 10.5])),
        el('mouthpiece_collar2', [6, -0.5, 14.2], [10, 3.5, 15.2], all_faces('dark'), ('x', 45, [8, 1.5, 10.5])),
        el('mouthpiece_hole', [7, 0.5, 15.5], [9, 2.5, 15.9], all_faces('hole'), ('x', 45, [8, 1.5, 10.5])),
        el('cord_l', [6.5, 10, 6.5], [7.5, 14, 7.5], all_faces('cord')),
        el('cord_r', [8.5, 10, 6.5], [9.5, 14, 7.5], all_faces('cord')),
        el('cord_top', [6.5, 14, 6.5], [9.5, 15, 7.5], all_faces('cord')),
    ]
    hand = lambda ry, rz, t: {'rotation': [0, ry, rz], 'translation': t, 'scale': [0.5, 0.5, 0.5]}
    tp = {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [0.65, 0.65, 0.65]}
    return {
        'textures': {'t': 'avatarbending:item/bison_whistle_3d', 'particle': 'avatarbending:item/bison_whistle'},
        'gui_light': 'front',
        'elements': els,
        'display': {
            'gui': {'rotation': [20, 0, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.3, 0.3, 0.3]},
            'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [0.8, 0.8, 0.8]},
            'fixed': {'rotation': [0, 180, 0], 'translation': [0, 2, 0], 'scale': [1.0, 1.0, 1.0]},
            'thirdperson_righthand': tp,
            'thirdperson_lefthand': tp,
            # first person: the hand view already turns the item 45 degrees, so -40 / 40 leaves the face nearly square
            # to the camera; moved up and inward so the whole whistle (tube included) is on screen
            'firstperson_righthand': hand(-40, 8, [-8, 12, 0]),
            'firstperson_lefthand': hand(40, -8, [8, 12, 0]),
        },
    }


def write():
    os.makedirs(TEX_ITEM, exist_ok=True)
    os.makedirs(MODEL_ITEM, exist_ok=True)
    icon().save(os.path.join(TEX_ITEM, 'bison_whistle.png'))
    tex_3d().save(os.path.join(TEX_ITEM, 'bison_whistle_3d.png'))
    with open(os.path.join(MODEL_ITEM, 'bison_whistle.json'), 'w', encoding='utf-8') as fh:
        json.dump(whistle_model(), fh, indent=2)


if __name__ == '__main__':
    write()
    print('wrote bison_whistle model, 3D texture and icon')
