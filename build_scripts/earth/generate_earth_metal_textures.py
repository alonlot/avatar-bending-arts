"""Icons for Plan 3D's metal, money and trophy items (earth spec 6).

    python build_scripts/earth/generate_earth_metal_textures.py

Hand-placed 16x16 pixel art (``grid``) for shapes with straight edges, lit procedural shading for
round ones. Light from the top left, 1px dark outline, Earth Kingdom bronze / copper / iron.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import TEX_ITEM, grid, item_model, new, put, save  # noqa: E402

OUTLINE = (34, 28, 24)


# ------------------------------------------------------------------------------------------
# Earth Kingdom coin: a round copper-bronze coin with a square hole, a raised rim and a raised
# inner ring round the hole (the cash-coin shape the show's money uses).
# ------------------------------------------------------------------------------------------
COPPER = [(92, 50, 22), (132, 76, 34), (172, 108, 50), (206, 146, 74), (236, 196, 128)]
VERDIGRIS = (88, 140, 112)


def earth_kingdom_coin():
    img = new(16, 16)
    cx, cy = 7.5, 7.5
    for x in range(16):
        for y in range(16):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            hole = abs(dx) <= 1.5 and abs(dy) <= 1.5
            if r > 7.3 or hole:
                continue
            light = (-dx - dy) / max(r, 0.01)            # +1 facing the top-left light
            if r > 6.3:                                  # outline ring
                put(img, x, y, OUTLINE)
            elif r > 5.2:                                # raised rim: lit top-left, dark bottom-right
                put(img, x, y, COPPER[4] if light > 0.5 else COPPER[3] if light > -0.3 else COPPER[1])
            elif abs(dx) <= 2.5 and abs(dy) <= 2.5:      # raised square boss round the hole
                edge_lit = (dx <= -2 or dy <= -2)
                put(img, x, y, COPPER[4] if edge_lit else COPPER[1])
            else:                                        # the field, sunk under the rim
                put(img, x, y, COPPER[1] if light > 0.4 else COPPER[2])
    # square hole outline (hole pixels are transparent; their walls are dark)
    for x, y in [(6, 6), (9, 6), (6, 9), (9, 9)]:
        put(img, x, y, OUTLINE)
    # four characters stamped round the hole: tiny dark marks at N, S, E, W, and a fleck of
    # verdigris on the lower rim (an old coin passed through many hands)
    for x, y in [(7, 3), (8, 3), (12, 7), (12, 8), (7, 12), (8, 12), (3, 7), (3, 8)]:
        put(img, x, y, COPPER[0])
    put(img, 11, 12, VERDIGRIS)
    put(img, 12, 11, VERDIGRIS)
    return img


# ------------------------------------------------------------------------------------------
# Spool of metal cable: a wooden reel with dark-iron flanges, steel cable wound between them and
# a loose end hanging out with its hooked tip.
# ------------------------------------------------------------------------------------------
SPOOL = [
    '................',
    '..OOO.....OOO...',
    '.OWWwO...OWWwO..',
    '.OWwwOOOOOWwwO..',
    '.OWwwHHHHHWwwO..',
    '.OWwwCCCCCWwwO..',
    '.OWwwcckccWwwO..',
    '.OWwwHHHHHWwwO..',
    '.OWwwCCCCCWwwO..',
    '.OWwwcckccWwwO..',
    '.OWwwHHHHHWwwOO.',
    '.OWwwOOOOOWwwOkO',
    '.OWwwO...OWwwOkO',
    '..OOO.....OOOOkO',
    '............OIIO',
    '.............OO.',
]
SPOOL_PAL = {
    'O': OUTLINE,
    'W': (156, 112, 66), 'w': (112, 76, 42),       # wooden flanges, lit edge and face
    'H': (206, 212, 218), 'C': (150, 156, 164),    # wound steel cable: lit crest, body ...
    'c': (96, 102, 110), 'k': (70, 74, 82),        # ... shadowed underside, the twist line
    'I': (120, 124, 132),                          # the hooked tip
}


# ------------------------------------------------------------------------------------------
# Meteorite ingot: "space metal" - a near-black bar with a cold violet-blue sheen and bright
# nickel-iron flecks.
# ------------------------------------------------------------------------------------------
INGOT = [
    '................',
    '................',
    '................',
    '................',
    '......OOOOOOOO..',
    '....OOTTsTTTTSO.',
    '..OOTTTTTTsTTSO.',
    '.OTTsTTTTTTTSSO.',
    '.OHHHHHHHHHFSSO.',
    '.OFFFfFFFFFFSO..',
    '.OFFFFFFFfFFSO..',
    '.ODDDDDDDDDDO...',
    '..OOOOOOOOOOO...',
    '................',
    '................',
    '................',
]
INGOT_PAL = {
    'O': (18, 16, 24),
    'T': (92, 88, 112), 's': (178, 186, 222),      # lit top face, nickel flecks
    'H': (148, 140, 184),                          # sharp front edge catching light
    'F': (58, 54, 72), 'f': (124, 118, 160),       # front face, a fleck
    'D': (38, 36, 48),                             # underside
    'S': (46, 44, 60),                             # right end in shadow
}


def from_grid(rows, pal):
    img = new(16, 16)
    grid(img, 0, 0, rows, pal)
    return img


# ------------------------------------------------------------------------------------------
# Meteorite bracelet (Toph's): a thin band of the same near-black space metal, seen at an angle,
# with a raised clasp.
# ------------------------------------------------------------------------------------------
def meteorite_bracelet():
    img = new(16, 16)
    cx, cy, rx, ry = 7.5, 8.5, 6.6, 4.4
    for x in range(16):
        for y in range(16):
            dx, dy = (x - cx) / rx, (y - cy) / ry
            r = math.hypot(dx, dy)
            if 0.62 <= r <= 1.0:
                inner = r < 0.78
                front = dy > 0                                 # the near half of the ring
                c = INGOT_PAL['T'] if (front and not inner) else INGOT_PAL['F'] if front else INGOT_PAL['D']
                if not front and inner:
                    c = INGOT_PAL['S']
                if front and dy > 0.75 and not inner:
                    c = INGOT_PAL['H']                         # lit rim nearest the eye
                put(img, x, y, c)
    for x, y in ((4, 11), (10, 12), (12, 9), (2, 8)):
        put(img, x, y, INGOT_PAL['s'])                         # nickel flecks
    grid(img, 6, 11, ['OOOO', 'OHHO', 'OOOO'], {'O': INGOT_PAL['O'], 'H': (196, 188, 230)})  # clasp
    return outline16(img)


def outline16(img, color=(18, 16, 24)):
    src = img.copy()
    for x in range(16):
        for y in range(16):
            if src.load()[x, y][3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < 16 and 0 <= ny < 16 and src.load()[nx, ny][3] == 255:
                    put(img, x, y, color)
                    break
    return img


STONE = {'O': OUTLINE, 'L': (170, 166, 158), 'B': (132, 128, 122), 'D': (96, 92, 88), 'C': (70, 66, 64),
         'G': (52, 84, 58)}

# Dai Li rock glove: a fist of rough stone, knuckles forward, a crack across the back
ROCK_GLOVE = [
    '................',
    '................',
    '.....OOOOO......',
    '....OLLLBBOO....',
    '...OLLBBBBBBO...',
    '..OLLBBBCBBBDO..',
    '..OLBBBBBCBBDO..',
    '..OLDBBDBBDBDO..',
    '..OLLCLLCLLCDO..',
    '..OLBCBBCBBCDO..',
    '..OBBCBBCBBCDO..',
    '...OBDBBDBBDO...',
    '....OGGGGGGO....',
    '....OGGGGGGO....',
    '.....OOOOOO.....',
    '................',
]
# Dai Li rock shoe: a stone sole moulded round the foot, flat for sliding
ROCK_SHOE = [
    '................',
    '................',
    '................',
    '................',
    '................',
    '.......OOOO.....',
    '......OGGGGO....',
    '......OGGGGO....',
    '.....OLLGGGLO...',
    '...OOLLBBBBBLO..',
    '..OLLBBBBBCBBO..',
    '.OLBBBBCBBBBBDO.',
    '.OBBBBBBBBBBDDO.',
    '.ODDDDDDDDDDDCO.',
    '..OOOOOOOOOOOO..',
    '................',
]


def pai_sho_tile():
    """A round Pai Sho tile, pale ivory wood, the Earth Kingdom emblem inlaid in green."""
    img = new(16, 16)
    cx = cy = 7.5
    for x in range(16):
        for y in range(16):
            r = math.hypot(x - cx, y - cy)
            if r > 7.3:
                continue
            light = (-(x - cx) - (y - cy)) / max(r, 0.01)
            if r > 6.3:
                put(img, x, y, OUTLINE)
            elif r > 5.4:
                put(img, x, y, (238, 224, 192) if light > 0.3 else (196, 176, 136))
            else:
                put(img, x, y, (224, 206, 168))
    green, dark = (60, 112, 62), (34, 70, 40)
    grid(img, 4, 4, ['########',
                     '#..##..#',
                     '#.#..#.#',
                     '##.##.##',
                     '##.##.##',
                     '#.#..#.#',
                     '#..##..#',
                     '########'], {'#': green})
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        put(img, x, y, dark)
    return img


# Earth Rumble championship belt: a gold plate with a green emblem on a dark red strap
BELT = [
    '................',
    '................',
    '................',
    '..OOO......OOO..',
    '.ORRrO....ORRrO.',
    'ORRrOOOOOOOORRrO',
    'ORrOYYYYYYYYOrrO',
    'ORrOYyGGGGyYOrrO',
    'ORrOYyGyyGyYOrrO',
    'ORrOYyGGGGyYOrrO',
    'ORrOYYYYYYYYOrrO',
    '.OrOOOOOOOOOOrO.',
    '..OO........OO..',
    '................',
    '................',
    '................',
]
BELT_PAL = {'O': OUTLINE, 'R': (150, 40, 34), 'r': (104, 26, 24), 'Y': (234, 196, 80), 'y': (180, 140, 46),
            'G': (64, 120, 66)}


def jennamite_block():
    """Creeping crystal: pale jade prisms growing out of a dark matrix, each with a lit left
    facet, a shadowed right facet and a bright ridge (light from the top left)."""
    from PIL import ImageDraw
    img = new(16, 16)
    matrix, deep = (58, 104, 84), (40, 78, 62)
    for x in range(16):
        for y in range(16):
            put(img, x, y, matrix if (x * 7 + y * 3) % 5 else deep)
    lit, mid, dark, ridge = (176, 228, 196), (126, 192, 156), (82, 146, 114), (226, 250, 234)
    d = ImageDraw.Draw(img)
    # (tip, base-left, base-right): tall shards leaning up and to the right
    shards = [((5, 0), (1, 9), (6, 10)), ((12, 2), (8, 12), (13, 13)), ((3, 10), (0, 15), (4, 15)),
              ((10, 11), (8, 16), (12, 16)), ((15, 7), (13, 15), (16, 15))]
    for tip, bl, br in shards:
        mx = ((bl[0] + br[0]) / 2, (bl[1] + br[1]) / 2)
        d.polygon([tip, bl, mx], fill=lit + (255,))
        d.polygon([tip, mx, br], fill=dark + (255,))
        d.line([tip, mx], fill=ridge + (255,))
        d.line([tip, bl], fill=mid + (255,))
    return img


def main_extra():
    from earth_pixels import TEX_BLOCK, cube_block
    save(meteorite_bracelet(), TEX_ITEM, 'meteorite_bracelet.png')
    item_model('meteorite_bracelet')
    save(from_grid(ROCK_GLOVE, STONE), TEX_ITEM, 'rock_gloves.png')
    item_model('rock_gloves')
    save(from_grid(ROCK_SHOE, STONE), TEX_ITEM, 'rock_shoes.png')
    item_model('rock_shoes')
    save(pai_sho_tile(), TEX_ITEM, 'pai_sho_rock_tile.png')
    item_model('pai_sho_rock_tile')
    save(from_grid(BELT, BELT_PAL), TEX_ITEM, 'earth_rumble_belt.png')
    item_model('earth_rumble_belt')
    save(jennamite_block(), TEX_BLOCK, 'jennamite_crystal.png')
    cube_block('jennamite_crystal')


def main():
    save(earth_kingdom_coin(), TEX_ITEM, 'earth_kingdom_coin.png')
    item_model('earth_kingdom_coin')
    save(from_grid(SPOOL, SPOOL_PAL), TEX_ITEM, 'metal_cable_spool.png')
    item_model('metal_cable_spool')
    save(from_grid(INGOT, INGOT_PAL), TEX_ITEM, 'meteorite_ingot.png')
    item_model('meteorite_ingot')
    main_extra()


if __name__ == '__main__':
    main()
