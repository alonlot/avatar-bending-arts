"""Pillow textures for the Dancing Dragon mechanic blocks and the awakening brazier.

    python build_scripts/generate_fire_block_textures.py
"""
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'block')

STONE = (91, 86, 80, 255)
STONE_DARK = (63, 59, 55, 255)
EMBER = (199, 58, 30, 255)
EMBER_DARK = (140, 36, 16, 255)
SAND = (201, 168, 105, 255)
SAND_DARK = (163, 132, 78, 255)
GOLD = (232, 185, 35, 255)
GOLD_BRIGHT = (255, 214, 92, 255)


def dragon_step_plate():
    img = Image.new('RGBA', (16, 16), STONE)
    px = img.load()
    for x in range(16):
        for y in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = STONE_DARK
    for x in range(6, 10):
        for y in range(6, 10):
            px[x, y] = EMBER if (x + y) % 2 == 0 else EMBER_DARK
    img.save(os.path.join(OUT, 'dragon_step_plate.png'))


def rising_pedestal(name, glow):
    img = Image.new('RGBA', (16, 16), SAND)
    px = img.load()
    for x in range(16):
        px[x, 2] = GOLD_BRIGHT if glow else GOLD
        px[x, 13] = GOLD_BRIGHT if glow else GOLD
    for y in range(16):
        if y % 4 < 2:
            for x in range(16):
                if (x, y) not in ((x, 2), (x, 13)):
                    px[x, y] = SAND if (x + y) % 3 else SAND_DARK
    img.save(os.path.join(OUT, name + '.png'))


def awakening_brazier():
    img = Image.new('RGBA', (16, 16), STONE_DARK)
    px = img.load()
    for x in range(2, 14):
        for y in range(2, 14):
            px[x, y] = EMBER if (x + y) % 2 == 0 else EMBER_DARK
    for x in range(6, 10):
        for y in range(5, 11):
            px[x, y] = (255, 210, 120, 255)
    img.save(os.path.join(OUT, 'awakening_brazier.png'))


def main():
    os.makedirs(OUT, exist_ok=True)
    dragon_step_plate()
    rising_pedestal('rising_pedestal_lowered', glow=False)
    rising_pedestal('rising_pedestal_raised', glow=True)
    awakening_brazier()
    print('wrote 4 textures to', OUT)


if __name__ == '__main__':
    main()
