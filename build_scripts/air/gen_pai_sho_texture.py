"""Original 16x16 texture and item model for the Pai Sho tile set (Western Air Temple's table, as a collectible).

    python build_scripts/air/gen_pai_sho_texture.py
"""
import json
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
WOOD = (150, 104, 60, 255)
WOOD_DARK = (96, 64, 36, 255)
WOOD_LIGHT = (186, 140, 86, 255)
OUTLINE = (40, 28, 18, 255)
TILE = (236, 230, 214, 255)
TILE_DARK = (190, 180, 160, 255)
LOTUS = (60, 70, 90, 255)
RED = (168, 32, 28, 255)


def main():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([1, 3, 14, 13], fill=WOOD, outline=OUTLINE)       # wooden box / board
    d.line([(2, 4), (13, 4)], fill=WOOD_LIGHT)
    d.line([(2, 12), (13, 12)], fill=WOOD_DARK)
    d.rectangle([3, 6, 12, 10], fill=WOOD_DARK)                   # open tray
    for x in (4, 7, 10):                                          # round tiles
        d.ellipse([x, 6, x + 2, 9], fill=TILE, outline=TILE_DARK)
    d.point((8, 7), fill=LOTUS)                                   # white lotus tile in the middle
    d.point((7, 8), fill=LOTUS)
    d.point((9, 8), fill=LOTUS)
    d.point((8, 9), fill=LOTUS)
    d.point((5, 7), fill=RED)
    d.point((11, 7), fill=RED)
    img.save(os.path.join(ASSETS, 'textures', 'item', 'pai_sho_tile_set.png'))
    with open(os.path.join(ASSETS, 'models', 'item', 'pai_sho_tile_set.json'), 'w', encoding='utf-8') as fh:
        json.dump({'parent': 'minecraft:item/generated',
                   'textures': {'layer0': 'avatarbending:item/pai_sho_tile_set'}}, fh, indent=2)
        fh.write('\n')
    print('wrote pai_sho_tile_set')


if __name__ == '__main__':
    main()
