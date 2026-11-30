"""Procedural 16x16 item icons for the Water Tribes (Plan 2B Task 13, water skin first).

    python build_scripts/water/generate_water_item_textures.py          # write PNGs
    python build_scripts/water/generate_water_item_textures.py --check  # assert canon details

All art is original and drawn here pixel by pixel from simple shapes: an icon is a set of filled
shapes, each with a base colour, shaded by a fixed top-left light, then given a 1 px dark outline
(the vanilla icon convention the mod's fire and air icons follow). Water Tribe palette: deep
navy and sea blue, white fur trim, walrus-ivory bone, tanned seal leather.
"""
import math
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ITEM_TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "textures", "item")

# --- palette -------------------------------------------------------------------------------
NAVY = (28, 52, 110)
SEA = (52, 104, 178)
ICE = (150, 205, 240)
WHITE = (236, 242, 248)
LEATHER = (150, 104, 62)
LEATHER_DARK = (104, 68, 38)
CORD = (70, 46, 28)
CORK = (176, 140, 92)
WATER = (70, 140, 220)

LIGHT = (-0.6, -0.75)  # light comes from the top left (screen y grows downwards)


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(rgb, k):
    """k > 0 brightens toward a warm highlight, k < 0 darkens toward a cool shadow."""
    if k >= 0:
        return tuple(clamp(c + (255 - c) * k * 0.55) for c in rgb)
    return tuple(clamp(c * (1 + k * 0.6)) for c in rgb)


class Icon:
    def __init__(self):
        self.px = {}      # (x, y) -> rgb
        self.layer = {}   # (x, y) -> shape id, for outlining between shapes

    def ellipse(self, cx, cy, rx, ry, rgb, sid, rot=0.0, shade_strength=0.55):
        cos, sin = math.cos(rot), math.sin(rot)
        for y in range(16):
            for x in range(16):
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                u = (dx * cos + dy * sin) / rx
                v = (-dx * sin + dy * cos) / ry
                d = u * u + v * v
                if d <= 1.0:
                    # sphere-ish normal in screen space
                    nz = math.sqrt(max(0.0, 1 - d))
                    nx, ny = dx / max(rx, ry), dy / max(rx, ry)
                    lam = -(nx * LIGHT[0] + ny * LIGHT[1]) + 0.35 * nz - 0.35
                    self.put(x, y, shade(rgb, lam * shade_strength), sid)

    def rect(self, x0, y0, x1, y1, rgb, sid, vertical_shade=False):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                if vertical_shade:
                    t = (x - x0) / max(1, x1 - x0)
                    self.put(x, y, shade(rgb, 0.35 - 0.8 * t), sid)
                else:
                    self.put(x, y, rgb, sid)

    def put(self, x, y, rgb, sid):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[(x, y)] = rgb
            self.layer[(x, y)] = sid

    def line(self, pts, rgb, sid):
        for (x, y) in pts:
            self.put(x, y, rgb, sid)

    def outline(self, rgb=(30, 22, 18), inner=True):
        out = {}
        for (x, y) in list(self.px):
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + dx, y + dy)
                if q not in self.px and 0 <= q[0] < 16 and 0 <= q[1] < 16:
                    out[q] = rgb
        for q, c in out.items():
            self.px[q] = c
            self.layer[q] = "outline"

    def image(self):
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for (x, y), c in self.px.items():
            im.putpixel((x, y), c + (255,))
        return im


# --- the water skin ----------------------------------------------------------------------------
def water_skin(full):
    """Seal-leather water skin as Katara carries it: a soft teardrop pouch, gathered at a short
    neck under a blue Water Tribe tie, a cork stopper, and a shoulder cord. Full = plump, dark,
    wet sheen; empty = slack and pale, with a fold across the belly."""
    ic = Icon()
    cord = [(9, 3), (10, 2), (11, 2), (12, 2), (13, 3), (14, 4), (14, 5), (14, 6), (14, 7), (13, 8)]
    ic.line(cord, CORD, "cord")
    body = LEATHER_DARK if full else LEATHER
    if full:
        ic.ellipse(7.5, 7.6, 2.6, 2.2, body, "body")              # shoulder of the pouch
        ic.ellipse(7.6, 10.6, 5.3, 4.3, body, "body", rot=-0.15)  # round, heavy belly
    else:
        ic.ellipse(7.5, 8.2, 2.2, 1.9, body, "body", shade_strength=0.4)
        ic.ellipse(7.4, 11.4, 4.2, 3.4, body, "body", rot=-0.1, shade_strength=0.4)
    ic.rect(6, 4, 8, 5, LEATHER, "neck", vertical_shade=True)      # short gathered neck
    ic.rect(5, 5, 9, 5, SEA, "tie")                                 # blue tie
    ic.put(5, 5, NAVY, "tie")
    ic.put(9, 5, NAVY, "tie")
    ic.put(10, 6, SEA, "tie")
    ic.put(10, 7, NAVY, "tie")                                      # hanging tie end
    ic.rect(6, 2, 8, 3, CORK, "cork", vertical_shade=True)
    # Water Tribe crest painted on the belly: a white wave curling over a blue swell
    if full:
        wave_white = [(6, 10), (7, 9), (8, 9), (9, 10), (9, 11), (8, 11)]
        wave_blue = [(4, 12), (5, 11), (6, 12), (7, 12), (8, 12), (9, 12), (10, 12), (11, 11)]
    else:
        wave_white = [(6, 11), (7, 10), (8, 10), (9, 11), (8, 12)]
        wave_blue = [(5, 12), (6, 13), (7, 13), (8, 13), (9, 13), (10, 12)]
    for p in wave_white:
        ic.put(p[0], p[1], WHITE, "body")
    for p in wave_blue:
        ic.put(p[0], p[1], SEA, "body")
    if full:
        for p, k in (((4, 8), 0.75), ((4, 9), 0.5), ((5, 8), 0.45)):   # wet sheen
            ic.put(p[0], p[1], shade(LEATHER, k), "body")
    else:
        for p in [(4, 10), (5, 10), (10, 10), (11, 11)]:               # slack fold
            ic.put(p[0], p[1], shade(LEATHER, -0.45), "body")
    ic.outline()
    return ic.image()


ICONS = {
    "water_skin": lambda: water_skin(False),
    "water_skin_full": lambda: water_skin(True),
}


def check(images):
    """Canon assertions: the skin carries Water Tribe blue and the full skin is visibly plumper."""
    def has(im, rgb):
        return any(im.getpixel((x, y))[:3] == rgb for x in range(16) for y in range(16))

    def opaque(im):
        return sum(1 for x in range(16) for y in range(16) if im.getpixel((x, y))[3] > 0)

    for name in ("water_skin", "water_skin_full"):
        assert has(images[name], SEA), name + " must carry the Water Tribe blue tie"
        assert has(images[name], WHITE), name + " must carry the white wave crest"
    assert opaque(images["water_skin_full"]) > opaque(images["water_skin"]) + 8, "full skin must be plumper"
    print("check ok:", ", ".join(sorted(images)))


def main():
    images = {name: fn() for name, fn in ICONS.items()}
    if "--check" in sys.argv:
        check(images)
        return
    os.makedirs(ITEM_TEX, exist_ok=True)
    for name, im in images.items():
        im.save(os.path.join(ITEM_TEX, name + ".png"))
    check(images)
    print("wrote %d icons" % len(images))


if __name__ == "__main__":
    main()
