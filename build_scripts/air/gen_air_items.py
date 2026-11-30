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


def whistle():
    img = canvas()
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([2, 6, 13, 10], radius=2, fill=WOOD, outline=WOOD_DARK)
    d.rectangle([10, 7, 11, 8], fill=WOOD_DARK)   # the voicing hole
    d.line([2, 8, 0, 8], fill=WOOD_DARK)          # mouthpiece
    return img


def triskele(d, cx, cy, colour):
    d.arc([cx - 3, cy - 3, cx + 1, cy + 1], 0, 270, fill=colour)
    d.arc([cx - 1, cy - 1, cx + 3, cy + 3], 120, 390, fill=colour)
    d.arc([cx - 3, cy - 1, cx + 1, cy + 3], 240, 510, fill=colour)


def beads():
    img = canvas()
    d = ImageDraw.Draw(img)
    for i in range(12):
        x = 8 + round(5 * math.cos(i * 0.5236))
        y = 6 + round(4 * math.sin(i * 0.5236))
        d.point((x, y), fill=(92, 52, 30, 255))
    d.ellipse([5, 10, 11, 15], fill=(196, 150, 70, 255), outline=WOOD_DARK)
    triskele(d, 8, 12, (70, 40, 20, 255))
    return img


def necklace():
    img = canvas()
    d = ImageDraw.Draw(img)
    d.arc([2, 0, 13, 11], 20, 160, fill=(70, 50, 30, 255))
    d.ellipse([4, 7, 11, 14], fill=WOOD, outline=WOOD_DARK)
    d.arc([5, 8, 10, 13], 0, 300, fill=WOOD_DARK)  # carved insignia whorl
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
    save_item('bison_whistle', whistle())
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
