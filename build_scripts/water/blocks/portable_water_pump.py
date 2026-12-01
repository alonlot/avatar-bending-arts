"""The portable water pump (Plan 2B Task 7, water spec 5): a Water Tribe hand pump.

A stave-built wooden tank on a plank skid, bound with two whalebone hoops, a twisted rope wrap
and a blue-painted band with white wave crests; a lid with a wooden pump cylinder rimmed in bone,
a bone lever handle on a pivot post with a rope grip, and a spout with a bone lip at the front.
The model faces north (spout toward -z); the blockstate turns it with FACING.

Textures (16x16, textures/block):
  water_pump_staves    vertical barrel staves: grain, dark seams, wooden pegs
  water_pump_lid       round plank lid seen from above
  water_pump_base      plank skid
  water_pump_fittings  atlas of strips: blue band (rows 0-2), bone (4-7), rope (8-11), dark wood
                       (12-15, cols 0-11) and the spout mouth (cols 12-15, rows 12-15)
"""
import math

from PIL import Image

WOOD = (150, 104, 62)
WOOD_LIGHT = (184, 136, 86)
WOOD_DARK = (102, 66, 36)
SEAM = (58, 36, 20)
PEG = (204, 186, 150)
NAVY = (28, 52, 110)
SEA = (52, 104, 178)
WAVE = (236, 242, 248)
BONE = (232, 222, 196)
BONE_LIGHT = (250, 246, 232)
BONE_SHADOW = (186, 172, 140)
ROPE = (176, 146, 98)
ROPE_DARK = (116, 90, 56)
DARK_WOOD = (84, 56, 34)
DARK_WOOD_LIGHT = (112, 78, 48)
HOLE = (18, 22, 30)


def _clamp(v):
    return max(0, min(255, int(round(v))))


def _shade(rgb, k):
    if k >= 0:
        return tuple(_clamp(c + (255 - c) * k * 0.55) for c in rgb)
    return tuple(_clamp(c * (1 + k * 0.6)) for c in rgb)


def _noise(x, y, seed):
    return ((x * 73856093) ^ (y * 19349663) ^ (seed * 83492791)) % 1000 / 1000.0


def staves():
    im = Image.new("RGBA", (16, 16))
    edges = [0, 4, 8, 12, 16]   # four staves
    for i in range(len(edges) - 1):
        x0, x1 = edges[i], edges[i + 1]
        tone = (0.06, -0.04, 0.1, -0.02)[i]
        for x in range(x0, x1):
            for y in range(16):
                k = tone + 0.18 - 0.36 * (x / 15)                  # light from the left
                if x == x0:
                    c = _shade(WOOD_DARK, k - 0.2)                 # the seam between staves
                elif x == x0 + 1:
                    c = _shade(WOOD_LIGHT, k)                      # lit bevel next to the seam
                else:
                    c = _shade(WOOD, k)
                    n = _noise(x, y // 3, i)
                    if n < 0.18:
                        c = _shade(WOOD_DARK, k)                   # grain streaks
                    elif n > 0.9:
                        c = _shade(WOOD_LIGHT, k)
                im.putpixel((x, y), c + (255,))
        # a wooden peg near top and bottom of each stave
        px = (x0 + x1) // 2
        for py in (1, 14):
            im.putpixel((px, py), PEG + (255,))
    return im


def lid():
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            plank = y // 4
            c = _shade(WOOD, (0.12, 0.0, 0.08, -0.06)[plank] + 0.15 - 0.3 * (x + y) / 30)
            if y % 4 == 0:
                c = SEAM
            elif _noise(x // 2, y, 7) < 0.15:
                c = _shade(WOOD_DARK, 0.0)
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7.2:
                c = _shade(c, -0.35)                               # worn rim
            im.putpixel((x, y), c + (255,))
    return im


def base():
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = _shade(DARK_WOOD_LIGHT, 0.1 - 0.25 * x / 15)
            if x % 5 == 0:
                c = SEAM
            elif _noise(x, y // 2, 3) < 0.2:
                c = DARK_WOOD
            im.putpixel((x, y), c + (255,))
    return im


def fittings():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    # blue band, rows 0-2: navy edges, sea blue field with a white wave crest every 4 px
    for x in range(16):
        im.putpixel((x, 0), NAVY + (255,))
        im.putpixel((x, 2), NAVY + (255,))
        crest = x % 4
        im.putpixel((x, 1), (WAVE if crest == 1 else (_shade(SEA, 0.2) if crest == 2 else SEA)) + (255,))
    for x in range(16):
        im.putpixel((x, 3), _shade(SEA, -0.3) + (255,))
    # bone, rows 4-7: ivory with a highlight on top, a shadow beneath and hairline cracks
    for y in range(4, 8):
        for x in range(16):
            c = (BONE_LIGHT, BONE, BONE, BONE_SHADOW)[y - 4]
            if _noise(x, y, 11) < 0.08:
                c = BONE_SHADOW
            im.putpixel((x, y), c + (255,))
    # rope, rows 8-11: twisted strands running diagonally
    for y in range(8, 12):
        for x in range(16):
            c = ROPE if (x + y) % 3 else ROPE_DARK
            if y == 11:
                c = _shade(c, -0.3)
            im.putpixel((x, y), c + (255,))
    # dark wood, rows 12-15 cols 0-11 (spout, cylinder, pivot post)
    for y in range(12, 16):
        for x in range(12):
            c = DARK_WOOD_LIGHT if y == 12 else (DARK_WOOD if _noise(x // 2, y, 5) > 0.2 else SEAM)
            im.putpixel((x, y), c + (255,))
    # the spout mouth, cols 12-15 rows 12-15: bone rim around a dark hole
    for y in range(12, 16):
        for x in range(12, 16):
            rim = x in (12, 15) or y in (12, 15)
            im.putpixel((x, y), ((BONE if (x + y) % 2 else BONE_SHADOW) if rim else HOLE) + (255,))
    return im


TEXTURES = {
    "water_pump_staves": staves,
    "water_pump_lid": lid,
    "water_pump_base": base,
    "water_pump_fittings": fittings,
}

# ----------------------------------------------------------------------------------------- model
BLOCK = "avatarbending:block/"
BAND = [0, 0, 16, 2.5]
BONE_UV = [0, 4, 16, 5]
BONE_BIG = [0, 4, 16, 8]
ROPE_UV = [0, 8, 16, 9.5]
DARK = [0, 12, 12, 16]
MOUTH = [12, 12, 16, 16]


def _box(f, t, tex, uv=None, up=None, down=None, rot=None, faces=("north", "south", "east", "west", "up", "down"),
         special=None):
    fc = {}
    for d in faces:
        u = uv
        if d == "up" and up is not None:
            u = up
        if d == "down" and down is not None:
            u = down
        fc[d] = {"texture": tex}
        if u is not None:
            fc[d]["uv"] = u
    if special:
        fc.update(special)
    e = {"from": f, "to": t, "faces": fc}
    if rot:
        e["rotation"] = rot
    return e


def _round(y0, y1, inset, tex, uv, up=None, down=None):
    """A rounded ring of three boxes (wide in x, wide in z, a chamfer square) from y0 to y1.
    inset: distance of the straight faces from the block edge."""
    a, b, c = inset, inset + 1.5, inset + 0.7
    return [
        _box([a, y0, b], [16 - a, y1, 16 - b], tex, uv, up, down),
        _box([b, y0, a], [16 - b, y1, 16 - a], tex, uv, up, down),
        _box([c, y0, c], [16 - c, y1, 16 - c], tex, uv, up, down),
    ]


def elements():
    s, l, ba, ft = "#staves", "#lid", "#base", "#fit"
    els = []
    # plank skid the tank stands on
    els.append(_box([1, 0, 2], [15, 1.5, 14], ba, None))
    els.append(_box([2, 0, 1], [14, 1.0, 15], ba, None))
    # the stave tank (rounded); its top shows the lid texture
    els += _round(1.5, 13, 2.5, s, [0, 2, 16, 14], up=[0, 0, 16, 16], down=[0, 0, 16, 16])
    for e in els[-3:]:
        e["faces"]["up"]["texture"] = l
    # whalebone hoops top and bottom, the rope wrap, the blue-painted band
    els += _round(2.5, 3.5, 2.1, ft, BONE_UV)
    els += _round(11, 12, 2.1, ft, BONE_UV)
    els += _round(4.5, 5.5, 2.25, ft, ROPE_UV)
    els += _round(7, 9.5, 2.1, ft, BAND, up=[0, 3, 16, 4], down=[0, 3, 16, 4])
    # lid board and the pump cylinder with its bone rim
    els.append(_box([4, 13, 4], [12, 13.8, 12], l, None))
    els.append(_box([6.5, 13.8, 6.5], [9.5, 15.2, 9.5], ft, DARK, up=MOUTH))
    els.append(_box([6.2, 15.2, 6.2], [9.8, 16, 9.8], ft, BONE_BIG, up=MOUTH))
    # pivot post at the back and the bone lever handle, rising toward the back, rope grip on its end
    els.append(_box([7.3, 13.8, 11.4], [8.7, 17.0, 12.6], ft, DARK))
    lever = {"angle": -22.5, "axis": "x", "origin": [8, 16.6, 12]}
    els.append(_box([7.5, 16.1, 7.5], [8.5, 17.1, 16.5], ft, BONE_UV, rot=lever))
    els.append(_box([7.2, 15.8, 14.2], [8.8, 17.4, 16.6], ft, ROPE_UV, rot=lever))
    # the spout at the front (north) with a bone lip around its dark mouth
    els.append(_box([7, 9.8, 0.3], [9, 11.8, 3.2], ft, DARK))
    els.append(_box([6.6, 9.4, -0.3], [9.4, 12.2, 0.7], ft, BONE_UV, special={"north": {"texture": ft, "uv": MOUTH}}))
    # a support strut under the spout, lashed to the band
    els.append(_box([7.5, 6.5, 1.3], [8.5, 9.8, 2.6], ft, DARK))
    return els


def _model():
    return {
        "parent": "minecraft:block/block",
        "ambientocclusion": False,
        "textures": {
            "particle": BLOCK + "water_pump_staves",
            "staves": BLOCK + "water_pump_staves",
            "lid": BLOCK + "water_pump_lid",
            "base": BLOCK + "water_pump_base",
            "fit": BLOCK + "water_pump_fittings",
        },
        "elements": elements(),
    }


ASSETS = {
    "blockstates/portable_water_pump.json": {"variants": {
        "facing=north": {"model": BLOCK + "portable_water_pump"},
        "facing=east": {"model": BLOCK + "portable_water_pump", "y": 90},
        "facing=south": {"model": BLOCK + "portable_water_pump", "y": 180},
        "facing=west": {"model": BLOCK + "portable_water_pump", "y": 270},
    }},
    "models/block/portable_water_pump.json": _model(),
    "models/item/portable_water_pump.json": {"parent": BLOCK + "portable_water_pump"},
}


def check(images):
    f = images["water_pump_fittings"]
    row = [f.getpixel((x, 1))[:3] for x in range(16)]
    assert NAVY == f.getpixel((0, 0))[:3] and SEA in row and WAVE in row, "the band is blue-painted with white crests"
    assert f.getpixel((3, 5))[:3] in (BONE, BONE_SHADOW), "bone fittings"
    assert f.getpixel((13, 13))[:3] == HOLE, "the spout has a dark mouth"
    s = images["water_pump_staves"]
    assert all(sum(s.getpixel((4, y))[:3]) < sum(s.getpixel((5, y))[:3]) for y in range(16)), "staves are separated by dark seams"
    left = sum(sum(s.getpixel((x, y))[:3]) for y in range(16) for x in range(8))
    right = sum(sum(s.getpixel((x, y))[:3]) for y in range(16) for x in range(8, 16))
    assert left > right, "staves are lit from the left"
    els = ASSETS["models/block/portable_water_pump.json"]["elements"]
    assert any(e["to"][2] - e["from"][2] < 3 and e["from"][2] < 1 for e in els), "a spout sticks out at the front"
    assert len(els) > 12, "a proper model, not a cube"
