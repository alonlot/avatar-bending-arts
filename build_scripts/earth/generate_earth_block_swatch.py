"""Review-only swatch of Plan 3C's blocks: a 5 x 4 gate in a wall, and (as Tasks 3 and 4 add them
to SWATCH) a chute pad under a rail and the awakening stone set in paving.

    python build_scripts/earth/generate_earth_block_swatch.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import REVIEW, fill, put, rail, write_structure

SWATCH = ['gate', 'pad', 'stone']          # Task 3 appends 'pad', Task 4 appends 'stone'


def main():
    b = {}
    fill(b, 0, 0, 0, 12, 0, 6, 'minecraft:polished_andesite')
    if 'gate' in SWATCH:
        fill(b, 0, 1, 1, 6, 5, 2, 'minecraft:stone_bricks')
        fill(b, 1, 1, 1, 5, 4, 2, 'avatarbending:earthbent_gate', {'open': 'false'})
    if 'pad' in SWATCH:
        for x in range(8, 12):
            put(b, (x, 0, 3), 'avatarbending:chute_lift_pad', {'facing': 'east'})
            rail(b, (x, 1, 3), 'east_west')
    if 'stone' in SWATCH:
        put(b, (9, 0, 5), 'avatarbending:earth_awakening_stone')
    write_structure('earth_blocks_swatch', b, out_dir=REVIEW)


if __name__ == '__main__':
    main()
