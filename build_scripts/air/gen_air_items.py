"""Pillow textures + item/block models for Plan 4A's small Air Nomad items and the moon peach crop.

    python build_scripts/air/gen_air_items.py

Palette: Air spec line 378 ("yellow, orange and brown"); wood per line 385-387.
"""
import json
import math
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
TEX_BLOCK = os.path.join(ASSETS, 'textures', 'block')
MODEL_ITEM = os.path.join(ASSETS, 'models', 'item')
MODEL_BLOCK = os.path.join(ASSETS, 'models', 'block')
BLOCKSTATES = os.path.join(ASSETS, 'blockstates')

WOOD = (150, 104, 60, 255)
WOOD_DARK = (96, 64, 36, 255)
CRUST = (214, 170, 104, 255)
CRUST_DARK = (160, 112, 60, 255)
GLASS = (210, 236, 240, 200)
GLASS_EDGE = (150, 190, 200, 255)
LEAF = (86, 150, 60, 255)
PIE = {'orange': (236, 132, 36, 255), 'purple': (128, 64, 160, 255),
       'red': (200, 40, 48, 255), 'yellow': (240, 208, 64, 255)}
SAND = {'red': (196, 72, 56, 255), 'yellow': (226, 196, 96, 255),
        'blue': (72, 120, 200, 255), 'green': (88, 160, 84, 255)}


def canvas():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def pie(filling, raised):
    img = canvas()
    d = ImageDraw.Draw(img)
    d.ellipse([1, 8, 14, 14], fill=CRUST, outline=CRUST_DARK)
    d.ellipse([3, 8, 12, 12], fill=filling)
    if raised:  # line 395: the filling airbent up into a spiral cone
        for i, y in enumerate(range(7, 1, -1)):
            half = max(0, 3 - i // 2)
            d.line([7 - half, y, 8 + half, y], fill=filling)
        d.point([(6, 6), (9, 5), (7, 3), (8, 2)], fill=(255, 255, 255, 170))
    return img


def tart():
    img = canvas()
    d = ImageDraw.Draw(img)
    d.ellipse([2, 5, 13, 13], fill=CRUST, outline=CRUST_DARK)
    d.ellipse([4, 6, 11, 11], fill=(246, 214, 96, 255))
    d.point([(6, 8), (9, 7), (8, 10)], fill=(196, 130, 50, 255))
    return img


def moon_peach():
    img = canvas()
    d = ImageDraw.Draw(img)
    d.ellipse([3, 4, 12, 13], fill=(244, 176, 128, 255), outline=(200, 110, 80, 255))
    d.arc([5, 5, 11, 12], 200, 300, fill=(255, 220, 190, 255))
    d.polygon([(8, 4), (11, 1), (12, 3)], fill=LEAF)
    return img


def pit():
    img = canvas()
    d = ImageDraw.Draw(img)
    d.ellipse([5, 5, 10, 11], fill=(120, 72, 44, 255), outline=(80, 44, 24, 255))
    d.line([7, 6, 8, 10], fill=(90, 54, 30, 255))
    return img


def outline16(img, col=(56, 34, 18, 255)):
    """1 px dark outline round every opaque pixel (only on empty neighbours)."""
    src = img.copy()
    for y in range(16):
        for x in range(16):
            if src.getpixel((x, y))[3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and src.getpixel((nx, ny))[3] > 0:
                        img.putpixel((x, y), col)
                        break
    return img


BONE = (236, 220, 176, 255)
BONE_SH = (190, 164, 112, 255)
ORANGE = (232, 120, 40, 255)
ORANGE_HI = (255, 170, 70, 255)
SWIRL_ROWS = ('.GLLLG.',
              'GLGGGLG',
              'LGLLLGL',
              'LGLGLGL',
              'LGLGGGL',
              'GGLLLLG',
              '.GGGGG.')


WHISTLE_PAL = {'.': (0, 0, 0, 0), 'W': (150, 104, 60, 255), 'w': (190, 140, 84, 255), 'd': (96, 64, 36, 255),
               'H': (240, 226, 186, 255), 'h': (188, 160, 108, 255), 'B': (84, 52, 26, 255),
               'K': (30, 18, 10, 255), 'M': (118, 76, 42, 255), 'm': (166, 112, 66, 255)}
# Bison whistle seen from the front: a rounded carved head with the blue arrow on the forehead, two cream horns that
# curve out to the sides and up, a muzzle with nostrils and a short mouthpiece underneath (air hole at its tip).
WHISTLE_ROWS = (
    '................',
    'HH............HH',
    'HH............HH',
    'HH...wwwwww...HH',
    'HH..wWWBBWWw..HH',
    'HHHHwWBBBBWwHHHH',
    '.hhhwWWBBWWwhhh.',
    '....wKWWWWKw....',
    '....wWWWWWWw....',
    '....wWHHHHWw....',
    '....wWKHHKWw....',
    '....dwwwwwwd....',
    '.......Mm.......',
    '.......Mm.......',
    '.......KK.......',
    '................')
# extra tiles for the 3D model's side faces, in the empty corners of the model texture
WHISTLE_TILES = (('wood', (0, 8), 'W', 'w'), ('dark', (0, 12), 'd', 'W'), ('horn', (12, 8), 'H', 'h'),
                 ('mouth', (12, 12), 'M', 'm'))


def whistle(tiles=False):
    """Bison whistle icon; with tiles=True also the plain colour tiles the 3D model uses on its other faces."""
    img = canvas()
    for j, row in enumerate(WHISTLE_ROWS):
        for i, ch in enumerate(row):
            if ch != '.':
                img.putpixel((i, j), WHISTLE_PAL[ch])
    outline16(img)
    if tiles:
        img.putpixel((0, 7), WHISTLE_PAL['K'])   # the dark air hole at the end of the mouthpiece
        for _n, (x0, y0), c1, c2 in WHISTLE_TILES:
            for j in range(4):
                for i in range(4):
                    img.putpixel((x0 + i, y0 + j), WHISTLE_PAL[c1 if (i + j) % 3 else c2])
    return img


def whistle_model():
    """3D item model: head block, two horn pieces each (a base that goes out and an upright that rises), a mouthpiece.
    The front is the south face (the way flat items face the viewer); display transforms are those of item/generated."""
    def faces(front, other, down=None):
        f = {'south': {'uv': front, 'texture': '#t'}}
        for k in ('north', 'east', 'west', 'up'):
            f[k] = {'uv': other, 'texture': '#t'}
        f['down'] = {'uv': down or other, 'texture': '#t'}
        return f
    wood, dark, horn, mouth = [0, 8, 4, 12], [0, 12, 4, 16], [12, 8, 16, 12], [12, 12, 16, 16]
    els = [
        {'name': 'head', 'from': [4, 4, 5], 'to': [12, 13, 11], 'faces': faces([4, 3, 12, 12], wood, dark)},
        {'name': 'horn_base_r', 'from': [0, 9, 6], 'to': [4, 11, 10], 'faces': faces([0, 5, 4, 7], horn)},
        {'name': 'horn_up_r', 'from': [0, 11, 6], 'to': [2, 15, 10], 'faces': faces([0, 1, 2, 5], horn)},
        {'name': 'horn_base_l', 'from': [12, 9, 6], 'to': [16, 11, 10], 'faces': faces([12, 5, 16, 7], horn)},
        {'name': 'horn_up_l', 'from': [14, 11, 6], 'to': [16, 15, 10], 'faces': faces([14, 1, 16, 5], horn)},
        {'name': 'mouthpiece', 'from': [7, 0, 7], 'to': [9, 4, 9], 'faces': faces([7, 12, 9, 15], mouth, [0, 7, 1, 8])},
    ]
    return {
        'textures': {'t': 'avatarbending:item/bison_whistle_3d', 'particle': 'avatarbending:item/bison_whistle'},
        'gui_light': 'front',
        'elements': els,
        'display': {
            'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.3, 0.3, 0.3]},
            'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
            'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
            'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [0.3, 0.3, 0.3]},
            'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [0.3, 0.3, 0.3]},
            'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.38, 0.38, 0.38]},
            'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.38, 0.38, 0.38]}}}


def triskele(d, cx, cy, colour):
    d.arc([cx - 3, cy - 3, cx + 1, cy + 1], 0, 270, fill=colour)
    d.arc([cx - 1, cy - 1, cx + 3, cy + 3], 120, 390, fill=colour)
    d.arc([cx - 3, cy - 1, cx + 1, cy + 3], 240, 510, fill=colour)


def swirl_disc(img, x0, y0):
    """The 7x7 air-swirl medallion (same pattern as the monk and nun robe pendant) at (x0, y0)."""
    for j, row in enumerate(SWIRL_ROWS):
        for i, ch in enumerate(row):
            if ch != '.':
                img.putpixel((x0 + i, y0 + j), (112, 70, 34, 255) if ch == 'G' else (244, 228, 188, 255))


def beads():
    """Prayer beads: a loop of 2 px wooden beads (dark and warm wood alternating, a highlight each), a large orange
    guru bead at the bottom and an orange tassel."""
    img = canvas()
    d = ImageDraw.Draw(img)
    cols = [(86, 50, 28, 255), (176, 116, 62, 255)]
    pts = []
    for i in range(16):
        a = math.pi / 2 + (i + 0.5) * (2 * math.pi / 16)
        pts.append((round(7.5 + 5.6 * math.cos(a)), round(6.5 + 4.6 * math.sin(a))))
    for i, (x, y) in enumerate(pts):
        d.rectangle([x - 1, y - 1, x, y], fill=cols[i % 2])
        d.point((x - 1, y - 1), fill=(236, 190, 120, 255) if i % 2 else (140, 90, 50, 255))
    d.ellipse([6, 10, 9, 13], fill=ORANGE, outline=(120, 52, 20, 255))   # guru bead
    d.point((7, 11), fill=ORANGE_HI)
    d.line([7, 14, 7, 15], fill=ORANGE_HI)
    d.line([8, 14, 8, 15], fill=ORANGE)
    return img


def necklace():
    """Air Nomad insignia necklace: a cord loop over a 7x7 dark-wood medallion with the cream air swirl."""
    img = canvas()
    d = ImageDraw.Draw(img)
    d.line([3, 0, 5, 6], fill=(150, 110, 70, 255))     # cord, left strand
    d.line([12, 0, 10, 6], fill=(150, 110, 70, 255))   # cord, right strand
    medal = canvas()
    swirl_disc(medal, 4, 6)
    outline16(medal, (200, 150, 70, 255))              # pale wood rim round the medallion
    img.alpha_composite(medal)
    d.point((4, 6), fill=(0, 0, 0, 0))
    return img


def sand_vial(colour):
    img = canvas()
    d = ImageDraw.Draw(img)
    d.rectangle([6, 1, 9, 3], fill=(150, 104, 60, 255))
    d.rounded_rectangle([4, 3, 11, 14], radius=2, fill=GLASS, outline=GLASS_EDGE)
    d.rectangle([5, 9, 10, 13], fill=colour)
    return img


def crop_stage(stage):
    img = canvas()
    d = ImageDraw.Draw(img)
    height = [4, 7, 11, 14][stage]
    for x in (3, 7, 11):
        d.line([x, 15, x + 1, 15 - height], fill=LEAF)
    if stage == 3:
        for x, y in ((3, 5), (9, 3), (12, 7)):
            d.ellipse([x, y, x + 3, y + 3], fill=(244, 176, 128, 255))
    return img


def item_model(name):
    with open(os.path.join(MODEL_ITEM, name + '.json'), 'w', encoding='utf-8') as fh:
        json.dump({'parent': 'minecraft:item/generated',
                   'textures': {'layer0': 'avatarbending:item/' + name}}, fh, indent=2)


def save_item(name, img):
    img.save(os.path.join(TEX_ITEM, name + '.png'))
    item_model(name)


def main():
    for folder in (TEX_ITEM, TEX_BLOCK, MODEL_ITEM, MODEL_BLOCK, BLOCKSTATES):
        os.makedirs(folder, exist_ok=True)

    for colour, rgba in PIE.items():
        save_item('fruit_pie_' + colour, pie(rgba, False))
        save_item('raised_fruit_pie_' + colour, pie(rgba, True))
    for colour, rgba in SAND.items():
        save_item('sand_vial_' + colour, sand_vial(rgba))
    save_item('egg_custard_tart', tart())
    save_item('moon_peach', moon_peach())
    save_item('moon_peach_pit', pit())
    whistle().save(os.path.join(TEX_ITEM, 'bison_whistle.png'))
    whistle(tiles=True).save(os.path.join(TEX_ITEM, 'bison_whistle_3d.png'))
    with open(os.path.join(MODEL_ITEM, 'bison_whistle.json'), 'w', encoding='utf-8') as fh:
        json.dump(whistle_model(), fh, indent=2)
    save_item('prayer_beads', beads())
    save_item('air_nomad_necklace', necklace())

    for stage in range(4):
        name = f'moon_peach_crop_stage{stage}'
        crop_stage(stage).save(os.path.join(TEX_BLOCK, name + '.png'))
        with open(os.path.join(MODEL_BLOCK, name + '.json'), 'w', encoding='utf-8') as fh:
            json.dump({'parent': 'minecraft:block/crop', 'render_type': 'minecraft:cutout',
                       'textures': {'crop': 'avatarbending:block/' + name}}, fh, indent=2)

    age_to_stage = {0: 0, 1: 0, 2: 1, 3: 1, 4: 2, 5: 2, 6: 2, 7: 3}
    variants = {f'age={age}': {'model': f'avatarbending:block/moon_peach_crop_stage{stage}'}
                for age, stage in age_to_stage.items()}
    with open(os.path.join(BLOCKSTATES, 'moon_peach_crop.json'), 'w', encoding='utf-8') as fh:
        json.dump({'variants': variants}, fh, indent=2)

    print('wrote 18 item textures/models, 4 crop stages, 1 blockstate')


if __name__ == '__main__':
    main()
