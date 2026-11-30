"""Writes structures/water/pieces/arena.nbt: an empty 24x12x24 GameTest volume.

The shared empty.nbt (16x6x12) is too low for the canal-lock chamber and too small for the
awakening courtyard, so the water GameTests reserve this larger block-free box instead. The
GameTest framework clears the whole volume before each test.

    python build_scripts/water/gametest_arena.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

SIZE = (24, 12, 24)


def main():
    W.save(os.path.join(W.PIECES, 'arena.nbt'), {}, SIZE)


if __name__ == '__main__':
    main()
