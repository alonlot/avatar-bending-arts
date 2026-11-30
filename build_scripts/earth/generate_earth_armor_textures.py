"""Earth Kingdom armor (earth spec 5): worn layer sheets (64x32 ``<material>_layer_1/2.png``),
one 16x16 icon and one item model per piece.

    python build_scripts/earth/generate_earth_armor_textures.py

Worn sheets follow vanilla's humanoid armor UV net (see earth_pixels.faces). Each set is a
palette + a style per slot; the painters below draw the canon look of each style.
Icons are hand-placed templates recoloured per set.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import (ARM, BODY, HAT, HEAD, LEG, TEX_ARMOR, TEX_ITEM, faces, fill_rect,  # noqa: E402
                          grid, hline, item_model, new, put, ramp, save, shade, vline)

OUTLINE = (30, 24, 20)

# ------------------------------------------------------------------------------------------
# Palettes. Keys: L light, B base, D dark (main cloth or plate), T trim, t trim dark,
# A accent (sash / emblem), a accent dark, W wrap light, w wrap dark, S strap, G lens, g glint.
# ------------------------------------------------------------------------------------------
SI_WONG = {
    'L': (226, 196, 140), 'B': (196, 160, 104), 'D': (146, 112, 68),
    'T': (122, 84, 48), 't': (88, 58, 32),
    'A': (88, 120, 66), 'a': (58, 86, 44),
    'W': (176, 140, 92), 'w': (128, 96, 58),
    'S': (178, 132, 58), 'G': (40, 46, 52), 'g': (156, 196, 206),
}

# ------------------------------------------------------------------------------------------
# Icon templates (16x16). 'O' is the outline; every other char is a palette key.
# ------------------------------------------------------------------------------------------
ICON_WRAP_GOGGLES = [
    '................',
    '.....OOOOOO.....',
    '...OOLLLLLBOO...',
    '..OLLLBBBBBBDO..',
    '..OLBBwBBBwBDO..',
    '.OLBBBBBBBBBBDO.',
    '.OSSSSSSSSSSSSO.',
    '.OSGgGSSSSGgGSO.',
    '.OSGGGSSSSGGGSO.',
    '.OBSSSBBBBSSSDO.',
    '.OBBwBBBBBBwBDO.',
    '..OBBBBBBBBBDO..',
    '..ODBBwBBBBDDOO.',
    '...OODDDDDDOOwO.',
    '.....OOOOOOOWwO.',
    '...........OOO..',
]
ICON_ROBE = [
    '................',
    '..OOOO....OOOO..',
    '.OLLLBO..OBLLLO.',
    '.OLBBBTOOTBBBLO.',
    '.OBBBBBTTBBBBBO.',
    '.OBBBOBLTBOBBBO.',
    '.ODBBOBLTBOBBDO.',
    '.OWwWOBLTBOWwWO.',
    '..OOOBBLTBBOOO..',
    '....OAAAAAAO....',
    '....OaAAAAaO....',
    '....OBBLTBBO....',
    '....OBBLTBDO....',
    '....ODBBTBDO....',
    '....OOOOOOOO....',
    '................',
]
ICON_TROUSERS = [
    '................',
    '...OOOOOOOOOO...',
    '...OAAAAAAAAO...',
    '...OaaAAAAaaO...',
    '...OLBBBBBBBO...',
    '...OLBBOOBBDO...',
    '..OLBBBOOBBBDO..',
    '..OLBBO..OBBDO..',
    '..OLBBO..OBBDO..',
    '..OBBDO..OBBDO..',
    '..OBBDO..OBBDO..',
    '..OWWWO..OWWWO..',
    '..OwwwO..OwwwO..',
    '..OWWWO..OWWWO..',
    '..OOOOO..OOOOO..',
    '................',
]
ICON_FOOT_WRAPS = [
    '................',
    '................',
    '................',
    '................',
    '................',
    '................',
    '..OOOO....OOOO..',
    '..OWwO....OWwO..',
    '..OwWO....OwWO..',
    '..OWwO....OWwO..',
    '..OwWO....OwWO..',
    '.OWwWO...OWwWO..',
    '.OWWWWO..OWWWWO.',
    '.OttttO..OttttO.',
    '.OOOOOO..OOOOOO.',
    '................',
]


def icon(template, pal):
    img = new(16, 16)
    grid(img, 0, 0, template, dict(pal, O=OUTLINE))
    return img


# ------------------------------------------------------------------------------------------
# Worn-sheet painters
# ------------------------------------------------------------------------------------------
def cloth(img, x, y, w, h, pal, salt, folds=True):
    """Woven cloth: lit-to-shadow ramp with grain and soft vertical fold lines."""
    ramp(img, x, y, x + w, y + h, pal['L'], pal['B'], salt=salt, grain=8)
    if folds and w >= 6:
        for fx in (x + 2, x + w - 3):                 # two long soft folds
            for fy in range(y + 2, y + h):
                put(img, fx, fy, shade(pal['B'], -18))


def wraps(img, x, y, w, h, pal, salt=0):
    """Diagonal cloth wrapping (head wraps, forearm and shin wraps)."""
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            # 3px bands climbing one pixel every 4 across: lit cloth, its fold, the shadowed edge
            band = (yy * 4 + (xx - x) + salt * 4) // 4 % 3
            c = pal['W'] if band == 0 else pal['B'] if band == 1 else pal['w']
            put(img, xx, yy, c)


def si_wong_layer_1(pal):
    img = new(64, 32)
    # --- head: a full wrap with goggles across the eyes ---
    f = faces(HEAD)
    for name, (x, y, w, h) in f.items():
        wraps(img, x, y, w, h, pal, salt=3)
    x, y, w, h = f['front']
    # mouth cloth below the goggles: flat (pulled taut), not wrapped
    fill_rect(img, x, y + 5, x + w, y + h, pal['B'], salt=5, grain=10)
    hline(img, x, x + w, y + 5, pal['D'])
    # goggles: brass strap round the whole head at eye height (rows 2-4 of the side faces)
    for name in ('right', 'left', 'back'):
        fx, fy, fw, fh = f[name]
        hline(img, fx, fx + fw, fy + 3, pal['S'])
        hline(img, fx, fx + fw, fy + 4, shade(pal['S'], -40))
    hline(img, x, x + w, y + 2, shade(pal['S'], -40))
    hline(img, x, x + w, y + 3, pal['S'])
    hline(img, x, x + w, y + 4, pal['S'])
    for lx in (x + 1, x + 5):                       # two round dark lenses with a sky glint
        put(img, lx, y + 3, pal['G'])
        put(img, lx + 1, y + 3, pal['g'])
        put(img, lx, y + 4, pal['G'])
        put(img, lx + 1, y + 4, pal['G'])
    # --- hat overlay: the goggle frames stand proud, and the wrap's loose tail hangs at the back
    hf = faces(HAT)
    hx, hy, hw, hh = hf['front']
    for lx in (hx, hx + 4):
        for dx, dy in ((0, 2), (1, 2), (2, 2), (3, 2), (0, 5), (1, 5), (2, 5), (3, 5),
                       (0, 3), (0, 4), (3, 3), (3, 4)):
            put(img, lx + dx, hy + dy, pal['S'] if dy == 2 else shade(pal['S'], -30))
    bx, by, bw, bh = hf['back']
    for yy in range(by + 4, by + bh):
        put(img, bx + 5, yy, pal['W'] if yy % 2 else pal['w'])
        put(img, bx + 6, yy, pal['w'])
    # --- body: a loose desert robe, crossed collar, green sash ---
    b = faces(BODY)
    for name, (x, y, w, h) in b.items():
        cloth(img, x, y, w, h, pal, salt=7)
    x, y, w, h = b['front']
    for i in range(5):                               # crossed collar (right over left)
        put(img, x + i, y + i, pal['T'])
        put(img, x + w - 1 - i, y + i, pal['T'])
        if i < 4:
            put(img, x + w - 1 - i, y + i + 1, pal['t'])
    for name in ('front', 'back', 'right', 'left'):  # sash at the waist
        fx, fy, fw, fh = b[name]
        fill_rect(img, fx, fy + 8, fx + fw, fy + 10, pal['A'], salt=11, grain=10)
        hline(img, fx, fx + fw, fy + 10, pal['a'])
    put(img, x + 2, y + 10, pal['a'])                # the knot's hanging end
    put(img, x + 2, y + 11, pal['A'])
    # --- arms: robe sleeves, forearm wraps ---
    for name, (x, y, w, h) in faces(ARM).items():
        cloth(img, x, y, w, h, pal, salt=13, folds=False)
        if name not in ('top', 'bottom'):
            wraps(img, x, y + 7, w, h - 7, pal, salt=1)
    # --- boots: shin and foot wraps over the lower leg ---
    for name, (x, y, w, h) in faces(LEG).items():
        if name == 'top':
            continue
        if name == 'bottom':
            fill_rect(img, x, y, x + w, y + h, pal['t'], salt=17, grain=8)
            continue
        wraps(img, x, y + 5, w, h - 5, pal, salt=2)
        hline(img, x, x + w, y + h - 1, pal['t'])    # the leather sole edge
    return img


def si_wong_layer_2(pal):
    img = new(64, 32)
    # waist of the trousers: the sash's lower edge and a drawstring band
    for name, (x, y, w, h) in faces(BODY).items():
        if name in ('top', 'bottom'):
            continue
        fill_rect(img, x, y + 8, x + w, y + h, pal['D'], salt=19, grain=10)
        hline(img, x, x + w, y + 8, pal['a'])
    # loose trousers, darker than the robe, gathered by wraps at the shin
    for name, (x, y, w, h) in faces(LEG).items():
        if name in ('top', 'bottom'):
            fill_rect(img, x, y, x + w, y + h, pal['D'], salt=23, grain=8)
            continue
        ramp(img, x, y, x + w, y + h, pal['D'], shade(pal['T'], 6), salt=23, grain=10)
        vline(img, x + (2 if name in ('front', 'back') else 1), y + 1, y + 8, shade(pal['T'], -10))
        wraps(img, x, y + 8, w, h - 8, pal, salt=4)
    return img


SETS = {
    # material: (palette, layer1 painter, layer2 painter, {piece: icon template})
    'si_wong_sandbender': (SI_WONG, si_wong_layer_1, si_wong_layer_2, {
        'helmet': ICON_WRAP_GOGGLES, 'chestplate': ICON_ROBE,
        'leggings': ICON_TROUSERS, 'boots': ICON_FOOT_WRAPS}),
}


def main():
    for material, (pal, layer1, layer2, pieces) in SETS.items():
        save(layer1(pal), TEX_ARMOR, material + '_layer_1.png')
        save(layer2(pal), TEX_ARMOR, material + '_layer_2.png')
        for piece, template in pieces.items():
            name = material + '_' + piece
            save(icon(template, pal), TEX_ITEM, name + '.png')
            item_model(name)


if __name__ == '__main__':
    main()
