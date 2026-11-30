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


def main():
    save(earth_kingdom_coin(), TEX_ITEM, 'earth_kingdom_coin.png')
    item_model('earth_kingdom_coin')
    save(from_grid(SPOOL, SPOOL_PAL), TEX_ITEM, 'metal_cable_spool.png')
    item_model('metal_cable_spool')
    save(from_grid(INGOT, INGOT_PAL), TEX_ITEM, 'meteorite_ingot.png')
    item_model('meteorite_ingot')


if __name__ == '__main__':
    main()
