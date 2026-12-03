"""Original 16x16 textures for avatarbending:cave_crystal and cave_crystal_large: glowing green
crystal shards (the Cave of Two Lovers) drawn from scratch, transparent background, translucent edges.

    python3 build_scripts/earth/generate_cave_crystal_textures.py
"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'block')

DARK = (24, 104, 58)
MID = (46, 178, 92)
BRIGHT = (120, 236, 140)
HOT = (214, 255, 214)


def shard(px, cx, base, w, h, lean=0):
    """A faceted pointed prism: left facet bright, right facet mid, dark rim, hot core line."""
    for dy in range(h):
        y = base - dy
        t = dy / max(1, h - 1)
        half = max(0.0, (w / 2.0) * (1 - t ** 1.7))          # tapers to a point
        c = cx + lean * t
        x0, x1 = int(round(c - half)), int(round(c + half))
        for x in range(x0, x1 + 1):
            if not (0 <= x < 16 and 0 <= y < 16):
                continue
            if x1 == x0:
                col, a = BRIGHT, 255
            elif x == x0 or x == x1:
                col, a = DARK, 255 if dy < h - 1 else 200
            elif x < c:
                col, a = (BRIGHT if dy % 5 != 3 else MID), 255
            elif x == int(round(c)):
                col, a = HOT, 255
            else:
                col, a = MID, 255
            if dy == 0:
                a = 215                                      # translucent foot where it meets the rock
            px[x, y] = col + (a,)
        if dy == h - 1:
            px[x0, y] = BRIGHT + (255,)


def make(name, shards):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()
    for s in shards:
        shard(px, *s)
    # a soft translucent halo one pixel round the shards
    halo = [(x, y) for x in range(16) for y in range(16) if px[x, y][3] == 0 and any(
        0 <= x + dx < 16 and 0 <= y + dy < 16 and px[x + dx, y + dy][3] == 255
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    for x, y in halo:
        px[x, y] = (90, 220, 120, 70)
    im.save(os.path.join(OUT, name + '.png'))


if __name__ == '__main__':
    make('cave_crystal', [(4, 15, 4, 8, -1), (8, 15, 5, 13, 1), (12, 15, 4, 7, 1), (6, 15, 3, 5, -2)])
    make('cave_crystal_large', [(8, 15, 8, 15, 0), (3, 15, 5, 10, -1), (13, 15, 5, 9, 1), (6, 15, 3, 6, 0),
                                (10, 15, 3, 7, 1)])
