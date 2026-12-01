"""Icon for the coin purse (plan Task 10): the master's lesson kit, a green silk drawstring pouch
with the Earth Kingdom emblem stitched in gold and copper coins at its mouth.

    python build_scripts/earth/generate_coin_purse_texture.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import TEX_ITEM, grid, item_model, new, save  # noqa: E402

PURSE = [
    '................',
    '.....OOO.OOO....',
    '....OCcCOCcCO...',
    '....OccOOOccO...',
    '.....OTTTTTO....',
    '....OtTTtTTtO...',
    '...OLLLLBBBBDO..',
    '..OLLBBBBBBBBDO.',
    '..OLBBBYYYBBBDO.',
    '.OLBBBYBBBYBBBDO',
    '.OLBBBYBYBYBBBDO',
    '.OBBBBYBBBYBBDDO',
    '.OBBBBBYYYBBBDDO',
    '..OBBBBBBBBBDDO.',
    '...ODDDDDDDDDO..',
    '....OOOOOOOOO...',
]
PAL = {'O': (32, 26, 22), 'L': (104, 162, 92), 'B': (70, 126, 68), 'D': (44, 86, 46),
       'T': (196, 170, 104), 't': (140, 116, 64),          # the drawstring
       'Y': (228, 190, 76),                                # gold emblem stitching
       'C': (206, 146, 74), 'c': (150, 96, 44)}            # copper coins at the mouth


def main():
    img = new(16, 16)
    grid(img, 0, 0, PURSE, PAL)
    save(img, TEX_ITEM, 'coin_purse.png')
    item_model('coin_purse')


if __name__ == '__main__':
    main()
