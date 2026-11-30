"""Shared Pillow helpers for Plan 3D's texture scripts (Earth Kingdom equipment).

Deterministic: no RNG anywhere (grain comes from a coordinate hash), so a re-run with no design
change is byte-identical and does not dirty git.

Two drawing styles are used:
- hand-placed pixel art: ``grid(img, x, y, rows, palette)`` paints a list of strings, one char per
  pixel, through a palette dict ('.' and ' ' are transparent);
- shaded fills for larger sheets (armor layers, entity skins): ``fill_rect`` + ``ramp``.
"""
import json
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
TEX_BLOCK = os.path.join(ASSETS, 'textures', 'block')
TEX_ENTITY = os.path.join(ASSETS, 'textures', 'entity')
TEX_ARMOR = os.path.join(ASSETS, 'textures', 'models', 'armor')
MODELS_ITEM = os.path.join(ASSETS, 'models', 'item')
MODELS_BLOCK = os.path.join(ASSETS, 'models', 'block')
BLOCKSTATES = os.path.join(ASSETS, 'blockstates')
CLEAR = (0, 0, 0, 0)


def hash01(x, y, salt=0):
    h = (x * 73856093) ^ (y * 19349663) ^ (salt * 83492791)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def shade(rgb, amount):
    return tuple(max(0, min(255, int(c + amount))) for c in rgb[:3]) + (255,)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)


def fill_rect(img, x0, y0, x1, y1, rgb, salt=0, grain=12):
    """Fill [x0, x1) x [y0, y1) with rgb plus deterministic grain."""
    px = img.load()
    for x in range(max(0, x0), min(img.width, x1)):
        for y in range(max(0, y0), min(img.height, y1)):
            px[x, y] = shade(rgb, (hash01(x, y, salt) - 0.5) * grain)


def ramp(img, x0, y0, x1, y1, top, bottom, salt=0, grain=10):
    """Vertical gradient fill with grain: light from above, as on every Minecraft texture."""
    px = img.load()
    h = max(1, y1 - y0 - 1)
    for y in range(max(0, y0), min(img.height, y1)):
        base = mix(top, bottom, (y - y0) / h)
        for x in range(max(0, x0), min(img.width, x1)):
            px[x, y] = shade(base, (hash01(x, y, salt) - 0.5) * grain)


def hline(img, x0, x1, y, rgb):
    for x in range(x0, x1):
        put(img, x, y, rgb)


def vline(img, x, y0, y1, rgb):
    for y in range(y0, y1):
        put(img, x, y, rgb)


def put(img, x, y, rgb):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.load()[x, y] = tuple(rgb[:3]) + ((rgb[3],) if len(rgb) > 3 else (255,))


def get(img, x, y):
    if 0 <= x < img.width and 0 <= y < img.height:
        return img.load()[x, y]
    return CLEAR


def grid(img, x0, y0, rows, palette):
    """Paint hand-placed pixel art. Unknown chars raise, so a typo in a sprite is loud."""
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch in '. ':
                continue
            if ch not in palette:
                raise KeyError('sprite char %r has no palette entry' % ch)
            put(img, x0 + dx, y0 + dy, palette[ch])


def new(w, h):
    return Image.new('RGBA', (w, h), CLEAR)


def save(img, *parts):
    path = os.path.join(*parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, optimize=False)
    return path


def write_json(obj, *parts):
    path = os.path.join(*parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(obj, fh, indent=2)
        fh.write('\n')
    return path


def item_model(name, parent='minecraft:item/generated', texture=None):
    write_json({'parent': parent, 'textures': {'layer0': texture or ('avatarbending:item/' + name)}},
               MODELS_ITEM, name + '.json')


def separate_model(name, hand_model, gui_parent='minecraft:item/generated'):
    """Flat pixel icon in the inventory, a 3D model in hand / on the ground (Forge 47's
    ``forge:separate_transforms`` loader). ``hand_model`` is a full model dict with elements."""
    flat = {'parent': gui_parent, 'textures': {'layer0': 'avatarbending:item/' + name}}
    model = {
        'loader': 'forge:separate_transforms',
        'gui_light': 'front',
        'base': hand_model,
        'perspectives': {'gui': flat, 'fixed': flat},
    }
    write_json(model, MODELS_ITEM, name + '.json')


def cube_block(name, texture=None):
    """cube_all block model + a single-variant blockstate + the block item model."""
    tex = texture or ('avatarbending:block/' + name)
    write_json({'parent': 'minecraft:block/cube_all', 'textures': {'all': tex}}, MODELS_BLOCK, name + '.json')
    write_json({'variants': {'': {'model': 'avatarbending:block/' + name}}}, BLOCKSTATES, name + '.json')
    write_json({'parent': 'avatarbending:block/' + name}, MODELS_ITEM, name + '.json')


EMBLEM = ['.###.',
          '#...#',
          '#.#.#',
          '#...#',
          '.###.']


def emblem(img, x0, y0, rgb):
    """The Earth Kingdom emblem in 5x5: a square inscribed with a circle around a much smaller
    square (earth spec 5)."""
    for dy, row in enumerate(EMBLEM):
        for dx, ch in enumerate(row):
            if ch == '#':
                put(img, x0 + dx, y0 + dy, rgb)


# --- vanilla 64x32 humanoid armor UV layout -------------------------------------------------
# box(u, v, w, h, d): faces in the net are top (u+d, v, w, d), bottom (u+d+w, v, w, d),
# right (u, v+d, d, h), front (u+d, v+d, w, h), left (u+d+w, v+d, d, h), back (u+2d+w, v+d, w, h).
HEAD, HAT, BODY, ARM, LEG = (0, 0, 8, 8, 8), (32, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)


def faces(box):
    u, v, w, h, d = box
    return {
        'top': (u + d, v, w, d),
        'bottom': (u + d + w, v, w, d),
        'right': (u, v + d, d, h),
        'front': (u + d, v + d, w, h),
        'left': (u + d + w, v + d, d, h),
        'back': (u + 2 * d + w, v + d, w, h),
    }


def side_strip(box):
    """The four side faces as one continuous strip (right, front, left, back): x0, y0, width, h."""
    u, v, w, h, d = box
    return u, v + d, 2 * d + 2 * w, h


def paint_box(img, box, painter):
    """Call painter(img, face_name, x, y, w, h) for each of the six faces."""
    for name, (x, y, w, h) in faces(box).items():
        painter(img, name, x, y, w, h)
