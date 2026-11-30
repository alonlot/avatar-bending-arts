"""The swamp skiff's entity texture (Plan 2B Task 8, ruling B-12): original art painted onto the
128x64 UV layout of vanilla's raft model (RaftModel: the hull box 28x20x4 at texOffs 0,0, the
paddles 2x2x18 + 1x6x7 at 0,24 and 40,24), so SwampSkiffRenderer can reuse the flat raft hull with
a look of its own: dark wet swamp-wood planks with grain and knots, moss creeping along the seams
and ends, green vine lashings tied across the deck, gnarled paddles with vine-wrapped grips.

    python3 build_scripts/water/generate_skiff_texture.py          # write the PNG
    python3 build_scripts/water/generate_skiff_texture.py --check  # canon asserts only
"""
import os
import random
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "textures", "entity",
                   "swamp_skiff.png")

PLANK = (92, 68, 42)        # dark wet swamp wood
PLANK_LIGHT = (124, 96, 60)
PLANK_DARK = (60, 42, 26)
GAP = (50, 37, 25)          # the dark seams between planks
KNOT = (46, 32, 20)
MOSS = (92, 136, 50)
MOSS_DARK = (58, 96, 36)
MOSS_LIGHT = (136, 176, 76)
VINE = (52, 98, 38)
VINE_LIGHT = (92, 148, 60)
LEAF = (110, 160, 64)
END_GRAIN = (110, 82, 50)
RING = (72, 52, 32)


def jitter(rng, rgb, amt):
    d = rng.randint(-amt, amt)
    return tuple(max(0, min(255, c + d)) for c in rgb)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


class Canvas:
    def __init__(self):
        self.im = Image.new("RGBA", (128, 64), (0, 0, 0, 0))

    def put(self, x, y, rgb):
        self.im.putpixel((x, y), tuple(rgb) + (255,))

    def get(self, x, y):
        return self.im.getpixel((x, y))[:3]


def planks(c, rng, x0, y0, w, h, plank=4, along_u=True, moss_edges=True, lashings=()):
    """Planks running along u (the hull's length), `plank` texels wide, with gaps, grain, knots."""
    for y in range(y0, y0 + h):
        row = (y - y0) % plank
        base = PLANK if (y - y0) // plank % 2 == 0 else mix(PLANK, PLANK_DARK, 0.25)
        for x in range(x0, x0 + w):
            if row == plank - 1:
                rgb = GAP
            else:
                rgb = jitter(rng, base, 6)
                if row == 0:
                    rgb = mix(rgb, PLANK_LIGHT, 0.45)       # each plank's lit upper edge
                if rng.random() < 0.18:                       # grain streak
                    rgb = mix(rgb, PLANK_DARK, 0.5)
            c.put(x, y, rgb)
    # grain lines: long darker streaks along each plank
    for _ in range(w * h // 18):
        x = rng.randrange(x0, x0 + w - 4)
        y = rng.randrange(y0, y0 + h)
        if (y - y0) % plank in (1, 2):
            for i in range(rng.randint(3, 7)):
                if x + i < x0 + w:
                    c.put(x + i, y, mix(c.get(x + i, y), PLANK_DARK, 0.45))
    # knots
    for _ in range(max(1, w * h // 140)):
        x = rng.randrange(x0 + 1, x0 + w - 1)
        y = rng.randrange(y0, y0 + h)
        if (y - y0) % plank in (1, 2):
            c.put(x, y, KNOT)
            c.put(x - 1, y, mix(PLANK_DARK, KNOT, 0.5))
    # moss creeping out of the seams and over the ends
    if moss_edges:
        for _ in range(w * h // 9):
            x = rng.randrange(x0, x0 + w)
            y = rng.randrange(y0, y0 + h)
            near_end = min(x - x0, x0 + w - 1 - x) < 4
            in_gap = (y - y0) % plank in (0, plank - 1)
            if near_end or (in_gap and rng.random() < 0.55):
                c.put(x, y, rng.choice([MOSS, MOSS_DARK, MOSS_LIGHT, MOSS]))
    # vine lashings tied across the deck (perpendicular to the planks), with leaves
    for lx in lashings:
        for y in range(y0, y0 + h):
            c.put(x0 + lx, y, VINE if y % 3 else VINE_LIGHT)
            c.put(x0 + lx + 1, y, mix(VINE, GAP, 0.3) if y % 3 == 1 else VINE)
            if rng.random() < 0.22:
                side = rng.choice((-1, 2))
                c.put(x0 + lx + side, y, LEAF)


def end_grain(c, rng, x0, y0, w, h):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            rgb = jitter(rng, END_GRAIN, 6)
            if (y - y0) % 4 == 3:
                rgb = GAP
            elif (x - x0 + y) % 3 == 0:
                rgb = mix(rgb, RING, 0.6)
            if rng.random() < 0.25:
                rgb = rng.choice([MOSS, MOSS_DARK])
            c.put(x, y, rgb)


def paddle(c, rng, u, v):
    """One paddle (vanilla UV block at u, v): shaft 2x2x18 and blade 1x6x7, sharing the same origin."""
    shaft = [(u + 18, v, 4, 18), (u, v + 18, 40, 2)]        # top/bottom faces and the 4 long sides
    for (x0, y0, w, h) in shaft:
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                rgb = jitter(rng, mix(PLANK, PLANK_LIGHT, 0.3), 6)
                if rng.random() < 0.15:
                    rgb = mix(rgb, PLANK_DARK, 0.6)
                c.put(x, y, rgb)
    # vine-wrapped grip near the shaft's top end and a band near the blade
    for y in range(v, v + 4):
        for x in range(u + 18, u + 22):
            c.put(x, y, VINE if (y + x) % 2 else VINE_LIGHT)
    for x in range(u + 18, u + 22):
        c.put(x, v + 12, VINE)
    for x in list(range(u, u + 4)) + list(range(u + 20, u + 24)):
        for y in (v + 18, v + 19):
            c.put(x, y, VINE if (x + y) % 2 else VINE_LIGHT)
    # the blade: a gnarled, darker board, mossy at the tip
    blade = [(u + 7, v, 2, 7), (u, v + 7, 16, 6)]
    for (x0, y0, w, h) in blade:
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                rgb = jitter(rng, PLANK, 7)
                if (x - x0) % 5 == 4:
                    rgb = mix(rgb, PLANK_DARK, 0.6)
                c.put(x, y, rgb)
    for x in range(u, u + 16):
        if rng.random() < 0.6:
            c.put(x, v + 12, rng.choice([MOSS, MOSS_DARK]))


def paint():
    rng = random.Random(0x5A1FF)
    c = Canvas()
    # the hull box (texOffs 0,0, size 28 x 20 x 4)
    planks(c, rng, 4, 0, 28, 4, plank=4, lashings=(6, 20))        # long side faces: one plank strake
    planks(c, rng, 32, 0, 28, 4, plank=4, lashings=(6, 20))
    planks(c, rng, 4, 4, 28, 20, plank=4, lashings=(5, 13, 21))   # the two deck faces
    planks(c, rng, 36, 4, 28, 20, plank=4, lashings=(5, 13, 21))
    end_grain(c, rng, 0, 4, 4, 20)                                 # bow and stern ends
    end_grain(c, rng, 32, 4, 4, 20)
    paddle(c, rng, 0, 24)
    paddle(c, rng, 40, 24)
    # waterline: the side strakes are darker and mossier at their lower edge
    for x0 in (4, 32):
        for x in range(x0, x0 + 28):
            c.put(x, 3, mix(c.get(x, 3), MOSS_DARK, 0.6))
    return c.im


def check(im):
    assert im.size == (128, 64)
    px = [im.getpixel((x, y)) for x in range(4, 32) for y in range(4, 24)]
    green = sum(1 for p in px if p[1] > p[0] + 20)
    brown = sum(1 for p in px if p[0] > p[2] + 20 and p[0] >= p[1])
    assert green >= 60, "the deck carries moss and vine lashings (%d green texels)" % green
    assert brown >= 300, "the deck is wood (%d brown texels)" % brown
    mean = sum(sum(p[:3]) for p in px) / (3 * len(px))
    assert mean < 110, "swamp wood is dark (mean %.0f), unlike the pale vanilla bamboo raft" % mean
    # every texel the raft model samples is painted (vanilla's used area)
    used = [(x, y) for x in range(4, 60) for y in range(0, 4)] + [(x, y) for x in range(0, 64) for y in range(4, 24)]
    used += [(x, y) for x in range(18, 22) for y in range(24, 42)] + [(x, y) for x in range(0, 40) for y in range(42, 44)]
    used += [(x, y) for x in range(0, 16) for y in range(31, 37)]
    for (x, y) in used:
        assert im.getpixel((x, y))[3] == 255, "unpainted texel %d,%d" % (x, y)


def main():
    im = paint()
    check(im)
    print("skiff texture checks passed")
    if "--check" in sys.argv:
        return
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    im.save(OUT)
    print("wrote", os.path.relpath(OUT, ROOT))


if __name__ == "__main__":
    main()
