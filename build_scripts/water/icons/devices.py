"""Water Tribe devices (Plan 2B Task 7): Hakoda's tangle mine, "Stink 'n Sink".

Textures here:
  tangle_mine        16x16 icon: a round bundle of dried skin over a bamboo frame, netted with
                     dark kelp rope, a bamboo hoop round its middle, a rope knot and a kelp tuft on
                     top and seaweed fronds trailing below
  tangle_mine_model  32x32 atlas for the 3D model (models/item/tangle_mine_3d.json, written by
                     generate_device_models.py, which reads the REGIONS below for its UVs): netted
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
BAMBOO = (196, 182, 96)
BAMBOO_LIGHT = (226, 214, 138)
BAMBOO_NODE = (128, 114, 52)
ROPE = (150, 118, 76)
ROPE_DARK = (96, 70, 42)
OUTLINE = (28, 32, 20)


# --- the icon -------------------------------------------------------------------------------------
BODY = (8.0, 8.6, 6.2, 5.2)      # cx, cy, rx, ry of the bundle


def tangle_mine():
    ic = Icon()
    cx, cy, rx, ry = BODY
    # kelp fronds trailing below (drawn first: the bundle sits over their roots)
    for x0, sway, n in ((4.6, -1, 3), (7.6, 1, 3), (10.8, 0.6, 3)):
        for i in range(n):
            x = int(x0 + sway * math.sin(i * 1.3))
            ic.put(x, 13 + i, KELP if i < n - 1 else KELP_DARK, "frond")
    # the bundle: shaded sphere of dried skin
    ic.ellipse(cx, cy, rx, ry, SKIN, "body", shade_strength=0.45)
    body = [q for q in ic.px if ic.layer[q] == "body"]
    for (x, y) in body:
        dx, dy = x + 0.5 - cx, y + 0.5 - cy
        lit = dx * LIGHT[0] + dy * LIGHT[1] > 1.0
        # a regular diamond net of wet kelp rope, every 4 px on both diagonals
        if (x + y) % 4 == 1 or (x - y) % 4 == 1:
            ic.put(x, y, NET_LIGHT if lit else NET, "body")
    # bamboo hoop round the middle, two px tall, with dark nodes
    hy = int(cy)
    for x in range(16):
        for y, c in ((hy, BAMBOO_LIGHT), (hy + 1, BAMBOO)):
            if (x, y) in ic.px and ic.layer[(x, y)] == "body":
                ic.put(x, y, BAMBOO_NODE if x % 4 == 2 else c, "body")
    # the rope knot that ties the net shut, sitting flat on top
    for (x, y, c) in ((7, 3, ROPE), (8, 3, ROPE_DARK), (6, 3, ROPE_DARK), (9, 3, ROPE)):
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


def _skin_with_net(w, h, top):
    tile = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            # light from the top left; the bundle's curve darkens the far edges
            k = 0.18 - 0.5 * (x / max(1, w - 1)) * 0.6 - 0.4 * (y / max(1, h - 1)) * (0.0 if top else 0.6)
            c = shade(SKIN, k)
            if (x * 7 + y * 3) % 11 == 0:
                c = SKIN_LIGHT if k > 0 else SKIN_DARK      # hide grain and stitch marks
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                c = NET_LIGHT if k > 0.05 else NET          # the netting, a diamond mesh
            if top and (x in (0, w - 1) or y in (0, h - 1)):
                c = shade(c, -0.25)
            if not top and y == h // 2 and x % 4 == 2:
                c = KELP                                    # seaweed caught in the net
            tile.putpixel((x, y), c + (255,))
    return tile


def tangle_mine_model():
    im = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
    x, y, w, h = REGIONS["side"]
    im.paste(_skin_with_net(w, h, False), (x, y))
    x, y, w, h = REGIONS["top"]
    im.paste(_skin_with_net(w, h, True), (x, y))
    x, y, w, h = REGIONS["bamboo"]
    for i in range(w):
        im.putpixel((x + i, y), (BAMBOO_NODE if i % 4 == 0 else (BAMBOO_LIGHT if i % 2 else BAMBOO)) + (255,))
    x, y, _, _ = REGIONS["bamboo_end"]
    im.putpixel((x, y), BAMBOO_NODE + (255,))
    x, y, w, h = REGIONS["knot"]
    for j in range(h):
        for i in range(w):
            im.putpixel((x + i, y + j), (ROPE if (i + j) % 2 == 0 else ROPE_DARK) + (255,))
    # frond: three wavy kelp ribbons hanging from the top edge, thinning toward their tips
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
    for colour, what in ((NET, "kelp-rope netting"), (SKIN_DARK, "a shaded skin bundle"),
                         (BAMBOO_NODE, "a bamboo frame"), (KELP, "seaweed"), (ROPE, "a rope knot")):
        if colour == SKIN_DARK:
            assert any(p[3] and sum(p[:3]) < sum(SKIN) and p[0] > p[2] + 30 for p in px), "tangle mine needs " + what
        else:
            assert any(p[:3] == colour for p in px), "tangle mine needs " + what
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
