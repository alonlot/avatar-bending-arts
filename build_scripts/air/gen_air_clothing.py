"""Pillow armor layers + item icons/models for the Air Nomad garments (Air spec section 6).

    python build_scripts/air/gen_air_clothing.py

Vanilla humanoid armor UV (64x32): head box at (0,0) 8x8x8, body (16,16) 8x12x4,
right arm (40,16) 4x12x4, right leg (0,16) 4x12x4 (left limbs mirror the right).
layer_1 serves head/chest/feet pieces, layer_2 serves leggings. Verified against Forge 47.4.23's
HumanoidArmorLayer patch: "<ns>:textures/models/armor/<name>_layer_<1|2>.png", 2 for LEGS.
Palette: yellow, orange and brown (line 378).
"""
import json
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ARMOR = os.path.join(ASSETS, 'textures', 'models', 'armor')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
MODEL_ITEM = os.path.join(ASSETS, 'models', 'item')

YELLOW = (232, 184, 56, 255)
ORANGE = (222, 110, 36, 255)
BROWN = (110, 72, 40, 255)
DARK_BROWN = (78, 50, 28, 255)
PALE_YELLOW = (238, 202, 72, 255)
TAN = (168, 140, 100, 255)

HEAD = (0, 0, 8, 8, 8)
BODY = (16, 16, 8, 12, 4)
ARM = (40, 16, 4, 12, 4)
LEG = (0, 16, 4, 12, 4)


def faces(box):
    u, v, w, h, d = box
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d),
            'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}


def rows(img, box, top, bottom, colour, sides=('right', 'front', 'left', 'back')):
    """Paint rows [top, bottom) of the given side faces of a box."""
    d = ImageDraw.Draw(img)
    for name in sides:
        x, y, w, h = faces(box)[name]
        d.rectangle([x, y + top, x + w - 1, y + min(bottom, h) - 1], fill=colour)


def cap(img, box, colour, which='top'):
    x, y, w, h = faces(box)[which]
    ImageDraw.Draw(img).rectangle([x, y, x + w - 1, y + h - 1], fill=colour)


def blank():
    return Image.new('RGBA', (64, 32), (0, 0, 0, 0))


def young_garb():
    l1, l2 = blank(), blank()
    rows(l1, BODY, 0, 12, YELLOW); cap(l1, BODY, ORANGE)       # long-sleeved yellow shirt
    rows(l1, BODY, 0, 4, ORANGE)                                # orange shawl over the shoulders
    rows(l1, BODY, 7, 8, ORANGE)                                # orange sash
    rows(l1, ARM, 0, 12, YELLOW); rows(l1, ARM, 0, 3, ORANGE); cap(l1, ARM, ORANGE)
    rows(l1, LEG, 10, 12, BROWN); cap(l1, LEG, DARK_BROWN, 'bottom')   # ankle boots: the gathered trouser cuff shows above them
    rows(l2, BODY, 8, 12, BROWN)                                # waist
    rows(l2, LEG, 0, 12, BROWN); rows(l2, LEG, 0, 8, YELLOW, ('right', 'front', 'left'))  # double layer
    return l1, l2


def robes(main, trim):
    l1, l2 = blank(), blank()
    rows(l1, BODY, 0, 12, main); cap(l1, BODY, trim)
    rows(l1, BODY, 0, 12, trim, ('front',)); rows(l1, BODY, 2, 10, main, ('front',))
    rows(l1, ARM, 0, 12, main); rows(l1, ARM, 10, 12, trim)
    rows(l2, BODY, 8, 12, trim)
    rows(l2, LEG, 0, 12, main)
    return l1, l2


def nun_robes():
    l1, l2 = robes(PALE_YELLOW, ORANGE)
    rows(l1, BODY, 0, 3, ORANGE)             # shoulder mantle: the visual difference from the monk
    rows(l1, ARM, 0, 3, ORANGE)
    rows(l2, LEG, 9, 12, ORANGE)
    return l1, l2


def anointing_robe():
    l1, l2 = robes(PALE_YELLOW, PALE_YELLOW)
    for side in ('right', 'left', 'back'):   # hood covers the head except the face
        rows(l1, HEAD, 0, 8, PALE_YELLOW, (side,))
    cap(l1, HEAD, PALE_YELLOW)
    rows(l1, HEAD, 0, 2, PALE_YELLOW, ('front',))
    return l1, l2


def _tone(c, f):
    return tuple(max(0, min(255, int(v * (100 + f) / 100))) for v in c[:3]) + (255,)


def pilgrim_wrap():
    """Travel-worn tan cloth: three fold tones, a diagonal brown wrap band across the chest, a twisted rope belt,
    darker patched hems and cloth wraps at the wrists and shins."""
    BAND = (128, 92, 56, 255)
    ROPE = (176, 140, 78, 255)
    PATCH = (146, 112, 74, 255)
    l1, l2 = blank(), blank()
    folds = (0, -9, -16, -5)

    def cloth_rows(img, box, top, bottom, sides=('right', 'front', 'left', 'back')):
        px = img.load()
        for name in sides:
            x, y, w, h = faces(box)[name]
            for j in range(top, min(bottom, h)):
                for i in range(w):
                    f = folds[(i + len(name)) % 4] - (6 if name in ('left', 'right') else 0) - j
                    px[x + i, y + j] = _tone(TAN, f)
    cap(l1, BODY, _tone(TAN, 8)); cap(l1, BODY, _tone(TAN, -30), 'bottom')
    cloth_rows(l1, BODY, 0, 12)
    cloth_rows(l1, ARM, 0, 12); cap(l1, ARM, _tone(TAN, 8)); cap(l1, ARM, _tone(TAN, -30), 'bottom')
    px = l1.load()
    bx, by, bw, bh = faces(BODY)['front']
    for j in range(0, 8):                       # diagonal band from the left shoulder to the right hip
        for i in range(bw):
            d = i - (1 + j)
            if -1 <= d <= 1:
                px[bx + i, by + j] = _tone(BAND, -12 if d else 4)
    for name in ('front', 'right', 'left', 'back'):   # rope belt, twisted: light/dark alternate
        x, y, w, h = faces(BODY)[name]
        for i in range(w):
            px[x + i, y + 7] = ROPE if i % 2 == 0 else _tone(ROPE, -30)
            px[x + i, y + 8] = _tone(ROPE, -24) if i % 2 == 0 else _tone(ROPE, -4)
    for i in range(bw):                          # worn, patched hem
        px[bx + i, by + 11] = _tone(BAND, -6)
    for (i, j, pw, ph) in ((1, 9, 2, 2), (5, 3, 2, 2)):
        for a in range(pw):
            for b in range(ph):
                px[bx + i + a, by + j + b] = PATCH if (a + b) % 2 else _tone(PATCH, 12)
    for name in ('right', 'front', 'left', 'back'):   # wrist wraps on the sleeves
        x, y, w, h = faces(ARM)[name]
        for j in range(8, 12):
            for i in range(w):
                px[x + i, y + j] = _tone(BAND, -8 if j % 2 else 6)
    # leggings: tan legs, patched knee, shin wraps in alternating bands, ragged dark hem
    cloth_rows(l2, BODY, 8, 12)
    cloth_rows(l2, LEG, 0, 12)
    p2 = l2.load()
    for name in ('right', 'front', 'left', 'back'):
        x, y, w, h = faces(LEG)[name]
        for j in range(6, 12):
            for i in range(w):
                p2[x + i, y + j] = _tone(BAND, 6 if j % 2 == 0 else -14)
        for j in (11,):
            for i in range(w):
                p2[x + i, y + j] = _tone(BAND, -30)
    fx, fy, fw, fh = faces(LEG)['front']
    for a in range(2):
        for b in range(2):
            p2[fx + 1 + a, fy + 3 + b] = PATCH if (a + b) % 2 else _tone(PATCH, 12)
    return l1, l2


GARMENTS = {
    'young_garb': young_garb(),
    'monk_robes': robes(ORANGE, YELLOW),
    'nun_robes': nun_robes(),
    'anointing_robe': anointing_robe(),
    'pilgrim_wrap': pilgrim_wrap(),
}

# item name -> (icon shape, main colour, trim colour)
PIECES = {
    'young_airbender_shawl': ('shawl', ORANGE, YELLOW),
    'young_airbender_trousers': ('legs', YELLOW, BROWN),
    'young_airbender_boots': ('boots', BROWN, DARK_BROWN),
    'monk_robe': ('chest', ORANGE, YELLOW),
    'monk_trousers': ('legs', ORANGE, YELLOW),
    'nun_robe': ('chest', PALE_YELLOW, ORANGE),
    'nun_trousers': ('legs', PALE_YELLOW, ORANGE),
    'anointing_hood': ('hood', PALE_YELLOW, ORANGE),
    'anointing_robe': ('chest', PALE_YELLOW, PALE_YELLOW),
    'pilgrim_wrap': ('chest', TAN, BROWN),
    'pilgrim_leggings': ('legs', TAN, BROWN),
}


def icon(shape, main, trim):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if shape == 'chest':
        d.polygon([(2, 3), (6, 1), (9, 1), (13, 3), (12, 7), (11, 6), (11, 14), (4, 14), (4, 6), (3, 7)],
                  fill=main, outline=DARK_BROWN)
        d.line([5, 3, 10, 3], fill=trim)
    elif shape == 'shawl':  # yellow shirt, orange shawl over the shoulders
        d.polygon([(2, 3), (6, 1), (9, 1), (13, 3), (12, 7), (11, 6), (11, 14), (4, 14), (4, 6), (3, 7)],
                  fill=trim, outline=DARK_BROWN)
        d.polygon([(2, 3), (6, 1), (9, 1), (13, 3), (12, 5), (10, 7), (8, 9), (7, 9), (5, 7), (3, 5)],
                  fill=main, outline=DARK_BROWN)
        d.line([7, 10, 8, 10], fill=main)
    elif shape == 'legs':
        d.rectangle([4, 1, 11, 4], fill=trim, outline=DARK_BROWN)
        d.rectangle([4, 4, 7, 14], fill=main, outline=DARK_BROWN)
        d.rectangle([8, 4, 11, 14], fill=main, outline=DARK_BROWN)
    elif shape == 'boots':
        d.rectangle([3, 3, 6, 12], fill=main, outline=DARK_BROWN)
        d.rectangle([9, 3, 12, 12], fill=main, outline=DARK_BROWN)
        d.rectangle([2, 12, 6, 14], fill=trim)
        d.rectangle([9, 12, 13, 14], fill=trim)
    else:  # hood
        d.pieslice([2, 2, 13, 18], 180, 360, fill=main, outline=DARK_BROWN)
        d.rectangle([5, 7, 10, 10], fill=(0, 0, 0, 0))
    return img


def main():
    for folder in (TEX_ARMOR, TEX_ITEM, MODEL_ITEM):
        os.makedirs(folder, exist_ok=True)
    for name, (l1, l2) in GARMENTS.items():
        l1.save(os.path.join(TEX_ARMOR, name + '_layer_1.png'))
        l2.save(os.path.join(TEX_ARMOR, name + '_layer_2.png'))
    for name, (shape, main_c, trim) in PIECES.items():
        icon(shape, main_c, trim).save(os.path.join(TEX_ITEM, name + '.png'))
        with open(os.path.join(MODEL_ITEM, name + '.json'), 'w', encoding='utf-8') as fh:
            json.dump({'parent': 'minecraft:item/generated',
                       'textures': {'layer0': 'avatarbending:item/' + name}}, fh, indent=2)
    print('wrote', len(GARMENTS) * 2, 'armor layers and', len(PIECES), 'item icons/models')


if __name__ == '__main__':
    main()
