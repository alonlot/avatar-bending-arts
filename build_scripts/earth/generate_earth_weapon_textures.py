"""Icons and hand models for Plan 3D's earth melee weapons (earth spec 6).

    python build_scripts/earth/generate_earth_weapon_textures.py

Each weapon has a 16x16 inventory icon (drawn diagonally, head top-right, like vanilla tools) and,
where the silhouette matters, a 3D model for the hand built from boxes (Forge
``forge:separate_transforms``: flat icon in the GUI and item frames, 3D in hand and on the ground).

Style: Earth Kingdom war gear is dark forged iron with bronze fittings and green-wrapped grips
(the nation's green / tan / bronze palette, earth spec 5). Light comes from the top left.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import (TEX_ITEM, get, mix, new, put, save, separate_model, shade)  # noqa: E402

OUTLINE = (34, 28, 24)
IRON = [(52, 56, 62), (78, 83, 90), (110, 116, 124), (150, 156, 164), (196, 200, 206)]
BRONZE = [(96, 62, 24), (140, 96, 38), (186, 136, 58), (226, 184, 96)]
WOOD = [(70, 44, 24), (102, 68, 38), (134, 94, 56)]
GRIP = [(30, 62, 34), (52, 98, 52), (86, 138, 76)]


def outline(img, color=OUTLINE):
    """Dark 1px outline on every transparent pixel 4-touching the sprite."""
    src = img.copy()
    for x in range(img.width):
        for y in range(img.height):
            if src.load()[x, y][3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if get(src, x + dx, y + dy)[3] == 255:
                    put(img, x, y, color)
                    break


def diagonal_sprite(paint, cx, cy):
    """Rasterise a tool along the screen diagonal. paint(u, v) -> rgb or None, where u runs along
    the shaft toward the head (up-right) and v across it (+v = up-left, the lit side)."""
    img = new(16, 16)
    for x in range(16):
        for y in range(16):
            px, py = x + 0.5 - cx, y + 0.5 - cy
            u = (px - py) / math.sqrt(2)
            v = (-px - py) / math.sqrt(2)
            rgb = paint(u, v)
            if rgb:
                put(img, x, y, rgb)
    return img


# ------------------------------------------------------------------------------------------
# War hammer: Gow's hammer, a squat iron block head with bronze bands on a short haft.
# ------------------------------------------------------------------------------------------
def war_hammer_icon():
    def paint(u, v):
        # head: a block across the shaft, long axis along v. k counts whole pixel diagonals
        # (x + y is constant along v), so bands and faces are unbroken 1px diagonal lines.
        k = round(v * math.sqrt(2))
        if 3.3 <= u <= 8.9 and abs(k) <= 6:
            if k == 6:
                return IRON[3] if u > 5.0 else IRON[2]      # lit striking face (up-left)
            if k == -6:
                return IRON[0]                               # shadowed face
            if abs(k) in (2, 3):                             # two 2px bronze bands round the head
                return BRONZE[3] if u >= 8.0 else (BRONZE[2] if abs(k) == 3 or k > 0 else BRONZE[1])
            if u >= 8.0:
                return IRON[4] if k > -2 else IRON[3]        # top edge catches the light
            if u <= 4.3:
                return IRON[1]
            return IRON[2] if k > -3 else IRON[1]
        if abs(v) <= 0.75 and -9.8 <= u < 3.3:
            if u < -9.0:
                return BRONZE[2]                             # pommel cap
            if 2.4 <= u:
                return BRONZE[1]                             # collar under the head
            if u < -2.4:                                     # green cord wrap
                return GRIP[2] if (int(math.floor(u)) % 2 == 0 and v > -0.3) else (GRIP[1] if v > -0.3 else GRIP[0])
            return WOOD[2] if v > 0 else WOOD[1]
        return None

    img = diagonal_sprite(paint, 7.5, 8.5)
    outline(img)
    return img


def box(frm, to, tex_uv, faces_uv=None, rotation=None):
    """A model element. tex_uv maps face -> [u0, v0, u1, v1] in the 16x16 model texture space."""
    el = {'from': frm, 'to': to, 'faces': {}}
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        uv = (faces_uv or {}).get(face, tex_uv)
        el['faces'][face] = {'uv': uv, 'texture': '#0'}
    if rotation:
        el['rotation'] = rotation
    return el


def war_hammer_model_texture():
    """16x16 atlas for the 3D model: iron head faces, bronze bands, wood haft, green grip."""
    img = new(16, 16)
    # iron head side (0..8, 0..6): beaten iron, darker rim
    for x in range(0, 8):
        for y in range(0, 6):
            rim = x in (0, 7) or y in (0, 5)
            put(img, x, y, shade(IRON[1] if rim else IRON[2], ((x * 7 + y * 13) % 5 - 2) * 3))
    # iron striking face (8..13, 0..5): worn bright centre
    for x in range(8, 13):
        for y in range(0, 5):
            d = abs(x - 10) + abs(y - 2)
            put(img, x, y, IRON[4] if d == 0 else IRON[3] if d == 1 else IRON[2] if d < 3 else IRON[1])
    # bronze (0..8, 6..8)
    for x in range(0, 8):
        put(img, x, 6, BRONZE[3])
        put(img, x, 7, BRONZE[1])
    # wood haft (13..15 x 0..16)
    for y in range(16):
        for x in (13, 14, 15):
            put(img, x, y, WOOD[2] if x == 13 else WOOD[1] if (y // 3) % 2 else WOOD[0])
    # green grip wrap (0..8, 8..16): diagonal wraps
    for x in range(0, 8):
        for y in range(8, 16):
            put(img, x, y, GRIP[2] if (x + y) % 4 == 0 else GRIP[1] if (x + y) % 4 in (1, 3) else GRIP[0])
    # bronze pommel (8..12, 8..12)
    for x in range(8, 12):
        for y in range(8, 12):
            put(img, x, y, BRONZE[2] if (x + y) % 3 else BRONZE[3])
    return img


def war_hammer_model():
    side = [0, 0, 8, 6]
    face = [8, 0, 13, 5]
    band = [0, 6, 8, 8]
    haft = [13, 0, 15, 16]
    grip = [0, 8, 8, 16]
    pommel = [8, 8, 12, 12]
    elements = [
        # haft: 2x2 square, y -6 .. 17
        box([7, -6, 7], [9, 17, 9], haft),
        # green wrapped grip
        box([6.75, -5, 6.75], [9.25, 5, 9.25], grip),
        # pommel cap
        box([6.5, -7, 6.5], [9.5, -5, 9.5], pommel),
        # head: 10 long (x), 6 tall, 6 deep, striking faces at x ends
        box([3, 16, 5], [13, 22, 11], side, {'east': face, 'west': face}),
        # two bronze bands around the head and a collar where the haft enters
        box([4.5, 15.75, 4.75], [5.75, 22.25, 11.25], band),
        box([10.25, 15.75, 4.75], [11.5, 22.25, 11.25], band),
        box([6.5, 14.5, 6.5], [9.5, 16, 9.5], band),
        # a squat spike on top, as Gow's hammers have a crowned head
        box([7, 22, 7], [9, 23, 9], face),
    ]
    model = {
        'credit': 'Avatar: Bending Arts - generated by build_scripts/earth/generate_earth_weapon_textures.py',
        'texture_size': [16, 16],
        'textures': {'0': 'avatarbending:item/war_hammer_model', 'particle': 'avatarbending:item/war_hammer'},
        'elements': elements,
        'display': {
            # the fist closes on the green grip (model y ~ 0), so the haft is pushed forward 8 units
            'thirdperson_righthand': {'rotation': [0, -90, 0], 'translation': [0, 8.5, 0.75], 'scale': [0.8, 0.8, 0.8]},
            'thirdperson_lefthand': {'rotation': [0, 90, 0], 'translation': [0, 8.5, 0.75], 'scale': [0.8, 0.8, 0.8]},
            'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 5.2, 1.13], 'scale': [0.5, 0.5, 0.5]},
            'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 5.2, 1.13], 'scale': [0.5, 0.5, 0.5]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 1, 0], 'scale': [0.4, 0.4, 0.4]},
            'head': {'rotation': [0, 0, 0], 'translation': [0, 6, 0], 'scale': [0.8, 0.8, 0.8]},
        },
    }
    return model


def main():
    save(war_hammer_icon(), TEX_ITEM, 'war_hammer.png')
    save(war_hammer_model_texture(), TEX_ITEM, 'war_hammer_model.png')
    separate_model('war_hammer', war_hammer_model(), gui_parent='minecraft:item/handheld')


if __name__ == '__main__':
    main()
