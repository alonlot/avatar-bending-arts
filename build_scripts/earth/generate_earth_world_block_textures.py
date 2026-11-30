"""16x16 block textures for Plan 3C's Earth Kingdom world blocks.

    python build_scripts/earth/generate_earth_world_block_textures.py

Writes to src/main/resources/assets/avatarbending/textures/block/:
  earthbent_gate.png              -- the gate slab face (all six faces). Seamless: a 5x9 gate is
                                     one stone, so no mortar grid; faint vertical draw-marks from
                                     being pulled up out of the ground.
  chute_lift_pad_top.png          -- stone bricks with an Earth Kingdom green chevron pointing
                                     north (texture up); the blockstate rotates it to FACING.
  earth_awakening_stone_top.png   -- smooth stone carved with the Earth Kingdom emblem (a square
                                     inscribed with a circle around a much smaller square).
  earth_awakening_stone_side.png  -- smooth stone with a carved band.
Deterministic (hash noise, no RNG) so re-running never dirties git.
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'block')

EK_GREEN = (0x4E, 0x8A, 0x3A, 255)
EK_GREEN_DARK = (0x2F, 0x5A, 0x24, 255)
GROOVE = (0x5C, 0x5A, 0x55, 255)


def noise(x, y, salt=0):
    h = (x * 73856093) ^ (y * 19349663) ^ (salt * 83492791)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def grey(level, warm=0):
    level = max(0, min(255, level))
    return (level, max(0, level - warm), max(0, level - 2 * warm), 255)


def earthbent_gate():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = grey(112 + int(noise(x, y, 1) * 26), warm=3)
    for x in (2, 7, 11):                          # draw-marks, broken so they do not read as seams
        for y in range(16):
            if noise(x, y, 2) < 0.65:
                r, g, b, a = px[x, y]
                px[x, y] = (r - 16, g - 16, b - 16, a)
    img.save(os.path.join(OUT, 'earthbent_gate.png'))


def chute_lift_pad_top():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            mortar = y in (0, 8) or (x == 0 and y < 8) or (x == 8 and y >= 8)
            px[x, y] = grey(88, 2) if mortar else grey(122 + int(noise(x, y, 3) * 16), 2)
    # chevron pointing to texture-up (north): the uphill direction
    for i in range(6):
        for t in range(2):
            y = 5 + i + t
            for x in (7 - i, 8 + i):
                if 0 <= x < 16 and y < 16:
                    px[x, y] = EK_GREEN if t == 0 else EK_GREEN_DARK
    img.save(os.path.join(OUT, 'chute_lift_pad_top.png'))


def earth_awakening_stone_top():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = grey(160 + int(noise(x, y, 4) * 12), 1)
    for x in range(16):
        for y in range(16):
            u, v = x - 7.5, y - 7.5
            cheb = max(abs(u), abs(v))
            d = (u * u + v * v) ** 0.5
            if abs(cheb - 6.5) < 0.5 or abs(d - 5.0) < 0.55 or (abs(cheb - 1.5) < 0.5):
                px[x, y] = GROOVE
    img.save(os.path.join(OUT, 'earth_awakening_stone_top.png'))


def earth_awakening_stone_side():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = grey(152 + int(noise(x, y, 5) * 12), 1)
            if y in (3, 12):
                px[x, y] = GROOVE
    img.save(os.path.join(OUT, 'earth_awakening_stone_side.png'))


def main():
    os.makedirs(OUT, exist_ok=True)
    earthbent_gate()
    chute_lift_pad_top()
    earth_awakening_stone_top()
    earth_awakening_stone_side()
    print('wrote 4 block textures to', OUT)


if __name__ == '__main__':
    main()
