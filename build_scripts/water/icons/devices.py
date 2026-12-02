"""Water Tribe devices (Plan 2B Task 7): Hakoda's tangle mine, "Stink 'n Sink".

Textures here:
  tangle_mine        16x16 icon: a round bundle of tan dried skin in a bright bamboo frame (hoop
                     and ribs), a tied cord on top and one small frond of seaweed below
  tangle_mine_model  32x32 atlas for the 3D model (models/item/tangle_mine_3d.json, written by
                     generate_device_models.py, which reads the REGIONS below for its UVs): tan
                     skin sides and top, bamboo, the rope knot and kelp fronds (alpha)

The pump's block textures live in build_scripts/water/blocks/portable_water_pump.py.
"""
import math

from PIL import Image

from pixelart import *  # noqa: F401,F403

SKIN = (178, 146, 98)            # dried animal skin, tan
SKIN_DARK = (132, 102, 64)
SKIN_LIGHT = (212, 184, 136)
NET = (46, 70, 40)               # wet kelp rope netting, dark green
NET_LIGHT = (84, 116, 60)
KELP = (64, 120, 56)
KELP_LIGHT = (112, 164, 76)
KELP_DARK = (36, 78, 38)
BAMBOO = (156, 188, 78)          # fresh-cut bamboo: yellow-green
BAMBOO_LIGHT = (214, 226, 124)
BAMBOO_NODE = (96, 126, 44)
ROPE = (150, 118, 76)
ROPE_DARK = (96, 70, 42)
OUTLINE = (28, 32, 20)


# --- the icon -------------------------------------------------------------------------------------
BODY = (8.0, 8.6, 6.2, 5.2)      # cx, cy, rx, ry of the bundle


def tangle_mine():
    """A drum of tan dried skin held in a bright bamboo frame (hoop and ribs crossing over it), tied
    shut with a cord on top; a single frond of seaweed pokes out below as an accent."""
    ic = Icon()
    cx, cy, rx, ry = BODY
    # one small frond poking out under the bundle (drawn first: the bundle sits over its root)
    for i, x in enumerate((10, 10, 11)):
        ic.put(x, 13 + i, KELP if i < 2 else KELP_DARK, "frond")
    ic.put(11, 12, KELP_LIGHT, "frond")
    # the bundle: shaded sphere of dried skin with a few hide-stitch flecks
    ic.ellipse(cx, cy, rx, ry, SKIN, "body", shade_strength=0.45)
    body = [q for q in ic.px if ic.layer[q] == "body"]
    for (x, y) in body:
        if (x * 7 + y * 5) % 13 == 0:
            ic.put(x, y, SKIN_DARK, "body")
    # the bamboo frame: an equator hoop and two ribs curving over the bundle (a front meridian and a
    # diagonal one), each a 1 px bright rod with a dark node every few px
    def rod(points):
        for i, (x, y) in enumerate(points):
            if (x, y) in ic.px and ic.layer[(x, y)] == "body":
                ic.put(x, y, BAMBOO_NODE if i % 4 == 3 else (BAMBOO_LIGHT if i % 2 else BAMBOO), "bamboo")
    hy = int(cy)
    rod([(x, hy) for x in range(16)])
    rod([(x, hy + 1) for x in range(16)])
    rod([(8, y) for y in range(16)])
    rod([(9, y) for y in range(16)])
    rod([(int(round(5 + 0.45 * (y - 3))), y) for y in range(3, 14)])
    rod([(int(round(11 - 0.45 * (y - 3))), y) for y in range(3, 14)])
    # the cord that ties the frame shut, a knot on top with two short tails
    for (x, y, c) in ((7, 3, ROPE), (8, 3, ROPE_DARK), (9, 3, ROPE), (8, 2, ROPE), (7, 2, ROPE_DARK),
                      (6, 4, ROPE_DARK), (10, 4, ROPE)):
        ic.put(x, y, c, "knot")
    ic.outline(OUTLINE)
    return ic.image()


# --- the 3D model atlas ---------------------------------------------------------------------------
# Regions in texels (x, y, w, h) of the 32x32 atlas; one texel per model pixel.
REGIONS = {
    "side": (0, 0, 8, 7),        # bundle side (8 wide, 7 high)
    "top": (8, 0, 8, 8),         # bundle top / bottom
    "bamboo": (0, 8, 12, 1),     # a bamboo rod, lengthwise, nodes every 4
    "bamboo_end": (12, 8, 1, 1),
    "knot": (16, 0, 3, 3),       # the rope knot
    "frond": (20, 0, 8, 6),      # kelp frond plane (alpha), hanging down from its top edge
    "tuft": (20, 8, 8, 5),       # kelp tuft plane (alpha), rising from its bottom edge
}
ATLAS = 32


def _skin_tile(w, h, top):
    """Tan dried skin: soft shading, hide grain, and a row of dark stitches along the seam."""
    tile = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            k = 0.18 - 0.5 * (x / max(1, w - 1)) * 0.6 - 0.4 * (y / max(1, h - 1)) * (0.0 if top else 0.6)
            c = shade(SKIN, k)
            if (x * 7 + y * 3) % 11 == 0:
                c = SKIN_LIGHT if k > 0 else SKIN_DARK      # hide grain
            if not top and y == h // 2 + 2 and x % 2 == 0:
                c = SKIN_DARK                               # a row of stitches
            if top and (x in (0, w - 1) or y in (0, h - 1)):
                c = shade(c, -0.25)
            tile.putpixel((x, y), c + (255,))
    return tile


def tangle_mine_model():
    im = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
    x, y, w, h = REGIONS["side"]
    im.paste(_skin_tile(w, h, False), (x, y))
    x, y, w, h = REGIONS["top"]
    im.paste(_skin_tile(w, h, True), (x, y))
    x, y, w, h = REGIONS["bamboo"]
    for i in range(w):
        im.putpixel((x + i, y), (BAMBOO_NODE if i % 4 == 0 else (BAMBOO_LIGHT if i % 2 else BAMBOO)) + (255,))
    x, y, _, _ = REGIONS["bamboo_end"]
    im.putpixel((x, y), BAMBOO_NODE + (255,))
    x, y, w, h = REGIONS["knot"]
    for j in range(h):
        for i in range(w):
            im.putpixel((x + i, y + j), (ROPE if (i + j) % 2 == 0 else ROPE_DARK) + (255,))
    # frond: wavy kelp ribbons hanging from the top edge, thinning toward their tips
    x, y, w, h = REGIONS["frond"]
    for root, phase in ((1, 0.0), (4, 1.7), (6, 0.8)):
        for j in range(h):
            cxp = root + 0.9 * math.sin(j * 1.1 + phase)
            for i in range(w):
                d = abs(i + 0.5 - cxp)
                width = 1.1 - 0.12 * j
                if d < width:
                    c = KELP_LIGHT if (i + 0.5) < cxp else KELP
                    if j == h - 1 or d > width - 0.3:
                        c = KELP_DARK
                    im.putpixel((x + i, y + j), c + (255,))
    # tuft: short kelp blades rising from the knot
    x, y, w, h = REGIONS["tuft"]
    for root, lean in ((2, -0.5), (4, 0.2), (6, 0.6)):
        for j in range(h):
            yy = h - 1 - j
            cxp = root + lean * j
            for i in range(w):
                if abs(i + 0.5 - cxp) < 0.95 - 0.12 * j:
                    im.putpixel((x + i, y + yy), (KELP_LIGHT if j % 2 else KELP) + (255,))
    return im


ICONS = {
    "tangle_mine": tangle_mine,
    "tangle_mine_model": tangle_mine_model,
}


def check(images):
    icon = images["tangle_mine"]
    px = [icon.getpixel((x, y)) for y in range(16) for x in range(16)]
    opaque = [p for p in px if p[3] > 0]
    assert 70 <= len(opaque) <= 170, "tangle mine must be a round bundle, got %d px" % len(opaque)
    for colour, what in ((SKIN_DARK, "a shaded skin bundle"), (BAMBOO_NODE, "a bamboo frame"),
                         (BAMBOO_LIGHT, "bright bamboo ribs"), (KELP, "a seaweed accent"), (ROPE, "a tied cord")):
        if colour == SKIN_DARK:
            assert any(p[3] and sum(p[:3]) < sum(SKIN) and p[0] > p[2] + 30 for p in px), "tangle mine needs " + what
        else:
            assert any(p[:3] == colour for p in px), "tangle mine needs " + what
    bamboo = sum(1 for p in px if p[3] and p[:3] in (BAMBOO, BAMBOO_LIGHT, BAMBOO_NODE))
    seaweed = sum(1 for p in px if p[3] and p[:3] in (KELP, KELP_LIGHT, KELP_DARK))
    skin = sum(1 for p in px if p[3] and p[0] > p[2] + 40 and p[1] > 70)
    assert bamboo >= 25, "the bamboo frame must be clearly visible (%d px)" % bamboo
    assert seaweed <= 8, "seaweed is only an accent (%d px)" % seaweed
    assert skin >= 40, "the tan skin must dominate (%d px)" % skin
    # round, not square: the corners of the body's bounding box are empty
    assert icon.getpixel((2, 4))[3] == 0 and icon.getpixel((13, 4))[3] == 0, "tangle mine must be round"
    atlas = images["tangle_mine_model"]
    assert atlas.size == (ATLAS, ATLAS)
    for name, (x, y, w, h) in REGIONS.items():
        alpha = [atlas.getpixel((x + i, y + j))[3] for j in range(h) for i in range(w)]
        if name in ("frond", "tuft"):
            assert 0 < sum(1 for a in alpha if a) < len(alpha), name + " must be a cut-out plane"
        else:
            assert all(a == 255 for a in alpha), name + " must be solid"
