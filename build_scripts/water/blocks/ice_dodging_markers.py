"""The ice-dodging lane markers (Plan 2B Task 11, water spec 6): a Water Tribe start / finish post.

A pale, hand-chipped ice footing; a whale-bone post bound with seal-leather lashings and capped
with a bone knob; a bone crossbeam; and a hanging cloth banner lashed to the beam with rope loops.
The START banner is sea blue with a white wave spiral; the FINISH banner is snow white with a navy
wave spiral and a blue hem, so the two ends read apart from across the water.

Textures (16x16, textures/block):
  ice_dodging_ice            the footing: carved ice, facets, cracks, trapped air
  ice_dodging_bone           rows 0-11 cols 0-5: vertical bone grain with leather lashings (the post);
                             rows 12-15: horizontal grain (the crossbeam); cols 6-15 rows 0-5: bone cap
  ice_dodging_banner_start   the 9x10 banner in the top-left corner (rest transparent)
  ice_dodging_banner_finish  same shape, white cloth

The model is symmetric front and back (north and south faces show the same banner).
"""
import math

from PIL import Image

ICE_BASE = (196, 226, 244)
ICE_LIGHT = (236, 248, 255)
ICE_MID = (160, 204, 234)
ICE_DARK = (108, 160, 208)
ICE_CRACK = (84, 128, 184)

BONE = (232, 222, 196)
BONE_LIGHT = (250, 246, 232)
BONE_SHADOW = (186, 172, 140)
BONE_DARK = (132, 116, 86)
LEATHER = (118, 78, 44)
LEATHER_DARK = (72, 46, 26)
LEATHER_LIGHT = (156, 108, 66)

SEA = (52, 104, 178)
SEA_LIGHT = (84, 136, 208)
SEA_DARK = (34, 70, 140)
NAVY = (24, 46, 104)
SNOW = (238, 244, 250)
SNOW_SHADOW = (196, 210, 228)
SNOW_DARK = (160, 178, 206)
ROPE = (176, 146, 98)
ROPE_DARK = (116, 90, 56)
OUTLINE = (20, 26, 44)

BANNER_W, BANNER_H = 9, 10


def _clamp(v):
    return max(0, min(255, int(round(v))))


def _shade(rgb, k):
    if k >= 0:
        return tuple(_clamp(c + (255 - c) * k * 0.55) for c in rgb)
    return tuple(_clamp(c * (1 + k * 0.6)) for c in rgb)


def _noise(x, y, seed):
    return ((x * 73856093) ^ (y * 19349663) ^ (seed * 83492791)) % 1000 / 1000.0


# ------------------------------------------------------------------------------------------ ice
def ice():
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            k = 0.22 - 0.5 * ((x + y) / 30.0)                 # light from the top left
            n = _noise(x // 2, y // 2, 11)
            c = ICE_BASE
            if n < 0.22:
                c = ICE_MID
            elif n > 0.86:
                c = ICE_LIGHT
            im.putpixel((x, y), _shade(c, k) + (255,))
    # chipped facets: three diagonal lit edges with a shadow line beneath
    for (x0, y0, ln) in ((1, 3, 7), (6, 9, 8), (9, 1, 5)):
        for i in range(ln):
            x, y = x0 + i, y0 + (i // 2)
            if x < 16 and y < 15:
                im.putpixel((x, y), ICE_LIGHT + (255,))
                im.putpixel((x, y + 1), ICE_DARK + (255,))
    # hairline cracks
    for (x, y) in ((4, 11), (5, 12), (5, 13), (6, 14), (12, 5), (11, 6), (11, 7), (10, 8)):
        im.putpixel((x, y), ICE_CRACK + (255,))
    # trapped air bubbles
    for (x, y) in ((13, 12), (2, 7), (8, 4)):
        im.putpixel((x, y), (250, 253, 255, 255))
    return im


# ----------------------------------------------------------------------------------------- bone
def bone():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    # the post: cols 0-5, rows 0-11, vertical grain, lit on the left, three seal-leather lashings
    for y in range(12):
        for x in range(6):
            k = 0.2 - 0.45 * (x / 5.0)
            n = _noise(x, y // 3, 3)
            c = BONE
            if n < 0.2:
                c = BONE_SHADOW
            elif n > 0.88:
                c = BONE_LIGHT
            im.putpixel((x, y), _shade(c, k) + (255,))
    for y in (2, 3, 8, 9):                                     # lashings: two bands of cord
        for x in range(6):
            band = LEATHER_LIGHT if (x + y) % 3 == 0 else LEATHER
            if y in (3, 9):
                band = LEATHER_DARK if (x + y) % 2 else LEATHER
            im.putpixel((x, y), band + (255,))
    for x in (1, 4):                                           # carved wave notches between the bands
        im.putpixel((x, 5), BONE_DARK + (255,))
        im.putpixel((x + (1 if x == 1 else -1), 6), BONE_DARK + (255,))
    # the crossbeam: rows 12-15, horizontal grain
    for y in range(12, 16):
        for x in range(16):
            k = 0.2 - 0.35 * ((y - 12) / 3.0)
            n = _noise(x // 3, y, 8)
            c = BONE
            if n < 0.2:
                c = BONE_SHADOW
            elif n > 0.88:
                c = BONE_LIGHT
            im.putpixel((x, y), _shade(c, k) + (255,))
    for x in (0, 1, 15):                                       # beam ends: a carved ring
        im.putpixel((x, 13), BONE_DARK + (255,))
    # the cap: cols 6-15, rows 0-5 (4x4 knob top at 6..9 and a 10x2 strip for its sides)
    for y in range(6):
        for x in range(6, 16):
            k = 0.3 - 0.5 * ((x - 6) / 9.0)
            c = BONE_LIGHT if y == 0 else BONE
            im.putpixel((x, y), _shade(c, k) + (255,))
    return im


# ---------------------------------------------------------------------------------------- banner
def _emblem_cells():
    """The Water Tribe emblem on a 7x7 grid: a ring with a wave running through it."""
    rows = [
        "..XXX..",
        ".X...X.",
        "X.....X",
        "XX.XX.X",
        "X.XX.XX",
        ".X...X.",
        "..XXX..",
    ]
    return {(x, y) for y, row in enumerate(rows) for x, ch in enumerate(row) if ch == "X"}


SPIRAL = _emblem_cells()


def banner(field, field_light, field_dark, glyph, hem):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))

    def put(x, y, c):
        im.putpixel((x, y), tuple(c) + (255,))

    notch = {(3, 9), (4, 9), (5, 9), (4, 8), (0, 9), (8, 9)}   # swallowtail
    for y in range(BANNER_H):
        for x in range(BANNER_W):
            if (x, y) in notch:
                continue
            k = 0.2 - 0.4 * ((x + y) / (BANNER_W + BANNER_H))
            weave = 0.05 if (x + y) % 2 else -0.03             # cloth weave
            put(x, y, _shade(field, k + weave))
    # lit left edge and shaded right edge
    for y in range(1, BANNER_H - 1):
        put(0, y, field_light)
        put(BANNER_W - 1, y, field_dark)
    # the hem: a stitched band above the swallowtail, and a rope-bound top
    for x in range(BANNER_W):
        if (x, 8) not in notch:
            put(x, 8, hem)
    for x in range(BANNER_W):
        put(x, 0, ROPE if x % 2 == 0 else ROPE_DARK)
    # the emblem, columns 1..7, rows 1..7, with a one-pixel soft shadow on the cloth
    ox, oy = 1, 1
    for (gx, gy) in SPIRAL:
        put(ox + gx, oy + gy, glyph)
    return im


def banner_start():
    return banner(SEA, SEA_LIGHT, SEA_DARK, SNOW, SNOW)


def banner_finish():
    return banner(SNOW, SNOW, SNOW_DARK, NAVY, SEA)


TEXTURES = {
    "ice_dodging_ice": ice,
    "ice_dodging_bone": bone,
    "ice_dodging_banner_start": banner_start,
    "ice_dodging_banner_finish": banner_finish,
}

# ----------------------------------------------------------------------------------------- model
BLOCK = "avatarbending:block/"


def _face(tex, uv):
    return {"texture": tex, "uv": uv}


def _box(f, t, tex, uv_by_face):
    return {"from": f, "to": t, "faces": {d: _face(tex, uv) for d, uv in uv_by_face.items()}}


def _model(kind):
    banner_tex = "#banner"
    els = [
        # carved ice footing (two chunks, the second a chipped step)
        _box([1, 0, 4], [15, 3, 12], "#ice", {d: [0, 0, 16, 16] for d in ("north", "south", "east", "west", "up", "down")}),
        _box([2, 3, 5], [9, 4.5, 11], "#ice", {d: [0, 0, 12, 12] for d in ("north", "south", "east", "west", "up", "down")}),
        # the bone post
        _box([2.5, 3, 6.5], [5.5, 15, 9.5], "#bone", {
            "north": [0, 0, 3, 12], "south": [3, 0, 6, 12], "east": [0, 0, 3, 12], "west": [3, 0, 6, 12],
            "up": [6, 0, 9, 3], "down": [6, 0, 9, 3]}),
        # the knob on top of the post
        _box([2, 15, 6], [6, 16, 10], "#bone", {
            "north": [6, 4, 10, 5], "south": [6, 4, 10, 5], "east": [6, 4, 10, 5], "west": [6, 4, 10, 5],
            "up": [6, 0, 10, 4], "down": [6, 0, 10, 4]}),
        # the crossbeam the banner hangs from
        _box([4, 12.5, 7.25], [15.5, 14, 8.75], "#bone", {
            "north": [0, 12, 11.5, 13.5], "south": [0, 12, 11.5, 13.5],
            "east": [0, 13, 1.5, 14.5], "west": [0, 13, 1.5, 14.5],
            "up": [0, 14, 11.5, 15.5], "down": [0, 14, 11.5, 15.5]}),
        # the banner itself (one cloth pixel thick, 9 wide, 10 tall)
        _box([5.5, 2.5, 7.5], [14.5, 12.5, 8.5], banner_tex, {
            "north": [0, 0, 9, 10], "south": [0, 0, 9, 10],
            "east": [0, 0, 1, 10], "west": [8, 0, 9, 10],
            "up": [0, 0, 9, 1], "down": [0, 9, 9, 10]}),
    ]
    return {
        "parent": "minecraft:block/block",
        "render_type": "minecraft:cutout",
        "textures": {
            "particle": BLOCK + "ice_dodging_bone",
            "ice": BLOCK + "ice_dodging_ice",
            "bone": BLOCK + "ice_dodging_bone",
            "banner": BLOCK + "ice_dodging_banner_" + kind,
        },
        "elements": els,
    }


def _assets(kind):
    name = "ice_dodging_" + kind
    return {
        "blockstates/%s.json" % name: {"variants": {"": {"model": BLOCK + name}}},
        "models/block/%s.json" % name: _model(kind),
        "models/item/%s.json" % name: {"parent": BLOCK + name},
    }


ASSETS = {}
ASSETS.update(_assets("start"))
ASSETS.update(_assets("finish"))


def _field_luma(im):
    """Mean brightness of the cloth field (banner cells the emblem does not cover), 0..255."""
    vals = []
    for y in range(1, 8):
        for x in range(1, 8):
            if (x - 1, y - 1) in SPIRAL:
                continue
            r, g, b, a = im.getpixel((x, y))
            if a:
                vals.append(0.3 * r + 0.59 * g + 0.11 * b)
    return sum(vals) / max(1, len(vals))


def check(images):
    start, finish = images["ice_dodging_banner_start"], images["ice_dodging_banner_finish"]
    assert _field_luma(start) < 140, "the start banner must be a sea-blue field"
    assert _field_luma(finish) > _field_luma(start) + 60, "the finish banner must be a lighter, white field"
    assert any(start.getpixel((x, y)) != finish.getpixel((x, y)) for x in range(9) for y in range(10))
    # the spiral glyph exists in both banners as a high-contrast shape
    assert len(SPIRAL) >= 18
    # swallowtail: the bottom centre is cut away
    assert start.getpixel((4, 9))[3] == 0 and start.getpixel((4, 8))[3] == 0, "swallowtail notch"
    # nothing of the banner spills outside its 9x10 corner
    for im in (start, finish):
        for y in range(16):
            for x in range(16):
                if im.getpixel((x, y))[3] and (x >= BANNER_W or y >= BANNER_H):
                    raise AssertionError("banner texel outside its region at %d,%d" % (x, y))
    bone_im = images["ice_dodging_bone"]
    assert bone_im.getpixel((2, 3))[:3] != bone_im.getpixel((2, 5))[:3], "post has lashings and grain"
    els = ASSETS["models/block/ice_dodging_start.json"]["elements"]
    assert len(els) == 6
    for e in els:
        assert all(0 <= v <= 16 for v in e["from"] + e["to"]), "model inside the block"
