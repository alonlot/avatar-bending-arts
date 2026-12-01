"""Generates Huu's vine construct texture (ruling P-8): an original 128x128 moss, bark and vine skin
painted onto the iron-golem model's UV boxes. No vanilla pixel is read or copied: every box is
filled procedurally, and only the box rectangles (from the model's texture offsets) are used so
the face, the vine wraps and the flowers land on the right faces.

    python3 build_scripts/water/gen_huu_vine_texture.py
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending',
                   'textures', 'entity', 'water', 'huu_vine.png')
SIZE = 128
MOSS = [(58, 92, 34), (74, 110, 40), (92, 126, 48), (50, 78, 30), (66, 100, 38)]
BARK = [(84, 62, 38), (98, 74, 46), (70, 52, 32)]
VINE = (36, 66, 26)
VINE_HI = (64, 104, 40)
SWAMP_WATER = (60, 96, 70)
EYE = (214, 236, 120)
EYE_CORE = (250, 255, 200)
HOLLOW = (22, 30, 16)
FLOWER = [(220, 200, 90), (230, 150, 170), (240, 240, 230)]

# (u, v, w, h, d) of each cuboid, from the iron-golem model's texture offsets and box sizes.
BOXES = {
    'head': (0, 0, 8, 10, 8),
    'nose': (24, 0, 2, 4, 2),
    'body': (0, 40, 18, 12, 11),
    'waist': (0, 70, 9, 5, 6),
    'arm_r': (60, 21, 4, 30, 6),
    'arm_l': (60, 58, 4, 30, 6),
    'leg_r': (37, 0, 6, 16, 5),
    'leg_l': (60, 0, 6, 16, 5),
}


def faces(u, v, w, h, d):
    """Face rectangles (x0, y0, x1, y1) of a cuboid in the standard box UV layout."""
    return {
        'top': (u + d, v, u + d + w, v + d),
        'bottom': (u + d + w, v, u + d + 2 * w, v + d),
        'right': (u, v + d, u + d, v + d + h),
        'front': (u + d, v + d, u + d + w, v + d + h),
        'left': (u + d + w, v + d, u + 2 * d + w, v + d + h),
        'back': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
    }


def jitter(c, rnd, amount=8):
    return tuple(max(0, min(255, x + rnd.randint(-amount, amount))) for x in c) + (255,)


def moss(px, rect, rnd, bark_share=0.12):
    x0, y0, x1, y1 = rect
    for y in range(y0, y1):
        for x in range(x0, x1):
            n = (math.sin(x * 0.61 + y * 0.13) + math.sin(y * 0.47) + math.sin((x - y) * 0.29)) / 3.0
            base = MOSS[int((n + 1.0) * 2.49) % len(MOSS)]
            if rnd.random() < bark_share:
                base = rnd.choice(BARK)
            px[x, y] = jitter(base, rnd)


def bark(px, rect, rnd):
    x0, y0, x1, y1 = rect
    for y in range(y0, y1):
        for x in range(x0, x1):
            grain = BARK[(x * 3 + (y // 3)) % len(BARK)]
            px[x, y] = jitter(grain, rnd, 6)


def vines(px, rect, rnd, count, wrap=False):
    """Vine strands running down a face; wrap=True makes them spiral across it."""
    x0, y0, x1, y1 = rect
    w = x1 - x0
    for i in range(count):
        x = x0 + rnd.randrange(max(1, w))
        phase = rnd.random() * 6.28
        for y in range(y0, y1):
            if wrap:
                x = x0 + int((math.sin(y * 0.45 + phase) * 0.5 + 0.5) * (w - 1))
            elif rnd.random() < 0.3:
                x = max(x0, min(x1 - 1, x + rnd.choice((-1, 1))))
            px[x, y] = jitter(VINE, rnd, 5)
            if x + 1 < x1 and rnd.random() < 0.5:
                px[x + 1, y] = jitter(VINE_HI, rnd, 5)
            if rnd.random() < 0.08 and x + 1 < x1:  # a leaf bud off the strand
                px[x + 1, y] = jitter(MOSS[2], rnd, 4)


def flowers(px, rect, rnd, count):
    x0, y0, x1, y1 = rect
    for _ in range(count):
        x = rnd.randrange(x0, max(x0 + 1, x1))
        y = rnd.randrange(y0, max(y0 + 1, y1))
        px[x, y] = jitter(rnd.choice(FLOWER), rnd, 6)


def face(px, rect, rnd):
    """The front of the head: a mossy mask, a dark hollow brow, two glowing swamp-light eyes."""
    x0, y0, x1, y1 = rect
    moss(px, rect, rnd, bark_share=0.05)
    for x in range(x0, x1):  # the brow: a heavy bark ridge
        px[x, y0 + 3] = jitter(BARK[2], rnd, 4)
    for y in (y0 + 4, y0 + 5):  # the hollow the eyes sit in
        for x in range(x0 + 1, x1 - 1):
            px[x, y] = jitter(HOLLOW, rnd, 3)
    for ex in (x0 + 1, x0 + 5):
        px[ex, y0 + 4] = EYE + (255,)
        px[ex + 1, y0 + 4] = EYE_CORE + (255,)
        px[ex, y0 + 5] = EYE + (255,)
        px[ex + 1, y0 + 5] = EYE + (255,)
    for x in range(x0 + 2, x1 - 2):  # a mouth of roots
        px[x, y1 - 2] = jitter(HOLLOW, rnd, 3)
        if (x - x0) % 2 == 0:
            px[x, y1 - 1] = jitter(BARK[0], rnd, 4)


def main():
    rnd = random.Random(20261130)
    img = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
    px = img.load()
    for name, (u, v, w, h, d) in BOXES.items():
        f = faces(u, v, w, h, d)
        for side, rect in f.items():
            if name == 'nose':
                bark(px, rect, rnd)
                continue
            moss(px, rect, rnd, bark_share=0.2 if name.startswith('leg') else 0.1)
            if side in ('front', 'back', 'left', 'right'):
                if name.startswith('arm'):
                    vines(px, rect, rnd, 2, wrap=True)
                elif name == 'body':
                    vines(px, rect, rnd, 5)
                    flowers(px, rect, rnd, 4)
                elif name.startswith('leg'):
                    vines(px, rect, rnd, 2)
                elif name == 'waist':
                    vines(px, rect, rnd, 2, wrap=True)
            if side == 'bottom' and name.startswith('arm'):  # dripping swamp-water hands
                x0, y0, x1, y1 = rect
                for y in range(y0, y1):
                    for x in range(x0, x1):
                        px[x, y] = jitter(SWAMP_WATER, rnd, 6)
        face(px, f['front'] if name == 'head' else (0, 0, 0, 0), rnd) if name == 'head' else None
        if name == 'head':
            flowers(px, f['top'], rnd, 3)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    img.save(OUT)
    print('wrote', OUT)


if __name__ == '__main__':
    main()
