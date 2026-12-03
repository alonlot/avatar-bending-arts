"""Sculpted Water Tribe headgear: geometry JSON + textures from ONE script (boxes and paint cannot drift).

    python3 build_scripts/water/generate_water_headgear.py

Writes under src/main/resources/assets/avatarbending/:
  headgear/water_gear.json                                   boxes per style (read by client.gear.SculptedGear)
  textures/models/armor/headgear/<style>_<material>.png      64x64 paint per head style
  textures/models/armor/garments/<style>_<material>.png      64x64 paint per chest garment

Styles:
  southern_face_paint  Southern warrior head piece, sculpted rather than painted: a dark brown hair shell (top, back, top 3 px
                       of the sides, hairline on the forehead), a tied wolf tail rising from the crown-back (knot, light-blue
                       tie, two rotated tail segments) and the war paint as a zero-depth plane just in front of the face
                       (black over the eyes and a V on the forehead, white cheeks and chin). Nothing wraps to the sides.
  southern_parka       Southern warrior chest garment (textures/models/armor/garments/): blue parka with a brown belt,
                       grey bracers, a thick white fur collar ring, fur hem and fur cuffs.
  leaf_brim_hat        Foggy Swamp: a wide, round, flat leaf laid on the head like a lily pad (a 1 px thick
                       disc built from seven strips, 18 px across, wider than the head) with a small low
                       crown and a wooden stem; leaf veins run continuously across the strips.

Head-local coordinates: head box x -4..4, y -8..0, z -4..4; the face looks toward -z, up is -y.
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending")
GEO_PATH = os.path.join(ASSETS, "headgear", "water_gear.json")
TEX_DIR = os.path.join(ASSETS, "textures", "models", "armor", "headgear")
GARMENT_DIR = os.path.join(ASSETS, "textures", "models", "armor", "garments")
TS = 64

CLEAR = (0, 0, 0, 0)
BLACK = (22, 22, 28, 255)
WHITE = (240, 242, 246, 255)
LEAF = (86, 146, 52)
LEAF_DARK = (44, 92, 30)
LEAF_LIGHT = (146, 200, 88)
WOOD = (128, 88, 50)
WOOD_DARK = (84, 56, 30)

# brim strips (z0, depth, half-width): a round disc, 18 px across, 1 px thick
BRIM_Y = -7.5
STRIPS = [(-9, 2, 5), (-7, 2, 7), (-5, 2, 8), (-3, 6, 9), (3, 2, 8), (5, 2, 7), (7, 2, 5)]


def tone(rgb, k):
    return tuple(max(0, min(255, int(v + (255 - v) * k if k > 0 else v * (1 + k)))) for v in rgb[:3]) + (255,)


def noise(x, y, seed=0):
    return ((x * 73856093) ^ (y * 19349663) ^ (seed * 83492791)) % 1000 / 1000.0


def leaf_px(wx, wz):
    """Leaf colour at brim pixel (wx, wz) (each -9..8): midrib along z, diagonal side veins, darker rim."""
    u = abs(wx + 0.5)
    r = math.hypot(wx + 0.5, wz + 0.5)
    k = 0.10 - 0.22 * (r / 9.5) + (noise(wx, wz, 5) - 0.5) * 0.14
    col = tone(LEAF, k)
    if wx in (-1, 0):
        return tone(LEAF_LIGHT, 0.05 + (noise(wx, wz, 6) - 0.5) * 0.08)
    if int(round(wz + u * 0.9)) % 4 == 0 and u < 8.5 and r < 8.4:
        col = tone(LEAF_LIGHT, -0.12)
    return col


def pack(sizes):
    out = {}
    x = y = shelf = 0
    for name, (w, h, d) in sizes:
        nw, nh = 2 * d + 2 * w, d + h
        if x + nw > TS:
            x, y, shelf = 0, y + shelf, 0
        if y + nh > TS:
            raise ValueError("UVs do not fit")
        out[name] = (x, y)
        x += nw
        shelf = max(shelf, nh)
    return out


def faces(uv, size):
    u, v = uv
    w, h, d = size
    return {"right": (u, v + d, d, h), "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h),
            "back": (u + 2 * d + w, v + d, w, h), "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d)}


def fill(img, face, fn):
    x0, y0, w, h = face
    for y in range(h):
        for x in range(w):
            c = fn(x, y)
            if c is not None:
                img.putpixel((x0 + x, y0 + y), c)


def grid(rows, mirror=False):
    def fn(x, y):
        ch = rows[y][7 - x if mirror else x]
        if ch == "B":
            return tone(BLACK[:3], 0.10 * noise(x, y, 42))
        if ch == "W":
            return tone(WHITE[:3], -0.08 * noise(x, y, 41))
        return None
    return fn


# --- Southern warrior: hair shell, wolf tail, front-plane war paint -------------------------------------------
HAIR = (70, 44, 28)
HAIR_LIGHT = (104, 70, 44)
HAIR_DARK = (48, 30, 20)
TIE = (150, 196, 222)      # light-blue tie band
FUR = (238, 234, 222)
FUR_GREY = (178, 176, 170)
FUR_SHADE = (206, 202, 192)
PARKA = (52, 100, 176)
PARKA_DARK = (34, 70, 134)
PARKA_LIGHT = (86, 134, 206)
LEATHER = (122, 84, 52)
LEATHER_DARK = (82, 54, 32)
BONE = (230, 222, 196)
GRAY = (128, 134, 142)
GRAY_DARK = (88, 94, 104)

# 8x8 paint on the plane just in front of the face (row 0 = top): B black, W white, . clear (skin shows).
# Nothing wraps to the sides: the plane has no depth, so no band can show on the head's edges.
FRONT = [
    "........",
    "..B..B..",
    "...BB...",
    ".BBBBBB.",
    "B..BB..B",
    "WW....WW",
    "WWW..WWW",
    ".WWWWWW.",
]


def hair_px(x, y, seed):
    """Dark brown hair with lighter strands running down the face (columns drift a little)."""
    n = noise(x, y, seed)
    strand = (x * 5 + seed) % 3 == 0
    col = HAIR_LIGHT if strand and n > 0.35 else HAIR
    if n < 0.18:
        col = HAIR_DARK
    return tone(col, (noise(x, y, seed + 3) - 0.5) * 0.08)


def fur_px(x, y, seed, base=FUR):
    """Fluffy fur: cream with grey tufts in short diagonal flicks."""
    n = noise(x, y, seed)
    if (x + 2 * y + seed) % 5 == 0 and n > 0.25:
        return tone(FUR_GREY, (n - 0.5) * 0.1)
    if (x + y * 3 + seed) % 7 == 0:
        return tone(FUR_SHADE, 0.0)
    return tone(base, (n - 0.5) * 0.06)


def cloth_px(x, y, seed, base=PARKA, weave=0.07):
    n = noise(x, y, seed)
    k = (n - 0.5) * weave + (0.025 if (x + y) % 2 else -0.025)
    return tone(base, k)


def leather_px(x, y, seed, base=GRAY):
    return tone(base, (noise(x, y, seed) - 0.5) * 0.12)


def paint_box(img, uv, size, fn, only=None, mirror=False):
    """Fill the faces of box (uv, size) with fn(face, x, y) -> colour or None."""
    fc = faces(uv, size)
    for name, rect in fc.items():
        if only and name not in only:
            continue
        fill(img, rect, lambda x, y, name=name: fn(name, x, y))


def southern():
    """Hair shell (top and back, hairline on the forehead), tied wolf tail, front-plane war paint."""
    # name, origin, size, inflate, extra (rotation / pivot)
    boxes = [
        ("hair_cap", (-4, -8, -4), (8, 3, 8), 0.3, {}),                  # top, back, top 3 px of the sides
        ("hair_nape", (-4, -5, 1), (8, 4, 3), 0.2, {}),                  # back of the head down to the nape
        ("knot", (-1, -10, 0.5), (2, 2, 2), 0.3, {}),                    # tied knot at the crown-back
        ("tie", (-1, -11, 0.5), (2, 1, 2), 0.4, {}),                     # light-blue tie band
        ("tail_a", (-1, -13, 0.5), (2, 2, 2), 0.1, {"rotation": [-25, 0, 0], "pivot": [0, -11, 1.5]}),
        ("tail_b", (-1, -14.813, 1.345), (2, 2, 2), 0.0, {"rotation": [-45, 0, 0], "pivot": [0, -12.813, 2.345]}),
        ("paint", (-4, -8, -4.05), (8, 8, 0), 0.0, {}),                  # zero-depth war-paint plane
    ]
    layout = pack([(n, tuple(int(v) for v in s)) for n, _o, s, _i, _e in boxes])
    img = Image.new("RGBA", (TS, TS), CLEAR)

    def hair(seed, skip=()):
        return lambda f, x, y: None if f in skip else hair_px(x, y, seed)

    # cap: the front keeps only its top row (hairline); sides show hair only in their 3 rows; underside is inside the head
    def cap(f, x, y):
        if f in ("bottom",) or (f == "front" and y > 0):
            return None
        c = hair_px(x, y, 3)
        if f == "front":                      # ragged hairline: darker row
            return tone(HAIR_DARK, (noise(x, y, 4) - 0.5) * 0.1)
        return c
    paint_box(img, layout["hair_cap"], (8, 3, 8), cap)
    # nape: only the back face (the sides and the underside stay clear, so no slab shows below the cropped sides)
    paint_box(img, layout["hair_nape"], (8, 4, 3), lambda f, x, y: hair_px(x, y + 3, 9) if f == "back" else None)
    paint_box(img, layout["knot"], (2, 2, 2), lambda f, x, y: hair_px(x, y, 12))
    paint_box(img, layout["tie"], (2, 1, 2),
              lambda f, x, y: tone(TIE, (noise(x, y, 14) - 0.5) * 0.1 + (0.08 if f == "top" else 0)))
    paint_box(img, layout["tail_a"], (2, 2, 2), lambda f, x, y: hair_px(x + 1, y, 16))
    paint_box(img, layout["tail_b"], (2, 2, 2),
              lambda f, x, y: tone(HAIR_LIGHT, -0.12 + (noise(x, y, 18) - 0.5) * 0.1) if f == "top"
              else hair_px(x, y + 1, 17))
    # paint plane: only the front face is painted (the back face of a zero-depth box stays clear)
    paint_box(img, layout["paint"], (8, 8, 0), lambda f, x, y: grid(FRONT)(x, y) if f == "front" else None)
    return boxes, layout, img


# --- Southern warrior parka (chest garment): body, sleeves with grey bracers, fur collar, hem and cuffs -----------
def southern_parka():
    boxes = [
        ("torso", "body", (-4, 0, -2), (8, 12, 4), 0.6, {}),
        ("hem", "body", (-4, 10, -2), (8, 2, 4), 0.85, {}),                 # white fur hem
        ("collar_f", "body", (-5, -1, -3), (10, 2, 2), 0.4, {}),             # thick fur collar ring, 10 x 2 x 6
        ("collar_b", "body", (-5, -1, 1), (10, 2, 2), 0.4, {}),
        ("collar_r", "body", (-5, -1, -1), (2, 2, 2), 0.4, {}),
        ("collar_l", "body", (3, -1, -1), (2, 2, 2), 0.4, {}),
        ("sleeve_r", "right_arm", (-3, -2, -2), (4, 6, 4), 0.5, {}),
        ("bracer_r", "right_arm", (-3, 4, -2), (4, 6, 4), 0.5, {}),
        ("cuff_r", "right_arm", (-3, 3, -2), (4, 2, 4), 0.8, {}),            # fur at the top edge of the bracer
        ("sleeve_l", "left_arm", (-1, -2, -2), (4, 6, 4), 0.5, {"mirror": True}),
        ("bracer_l", "left_arm", (-1, 4, -2), (4, 6, 4), 0.5, {"mirror": True}),
        ("cuff_l", "left_arm", (-1, 3, -2), (4, 2, 4), 0.8, {"mirror": True}),
    ]
    unique = [b for b in boxes if not b[0].endswith("_l") or b[0].startswith("collar")]
    layout = pack([(n, tuple(int(v) for v in s)) for n, _p, _o, s, _i, _e in unique])
    for n in ("sleeve", "bracer", "cuff"):
        layout[n + "_l"] = layout[n + "_r"]
    img = Image.new("RGBA", (TS, TS), CLEAR)
    size = {n: tuple(int(v) for v in s) for n, _p, _o, s, _i, _e in boxes}

    def torso(f, x, y):
        if f in ("top", "bottom"):
            return cloth_px(x, y, 2, PARKA_DARK)
        c = cloth_px(x, y, 3 if f != "back" else 5)
        if y in (8, 9):                                      # brown belt
            c = leather_px(x, y, 7, LEATHER_DARK if y == 9 else LEATHER)
            if f == "front" and y == 8 and x in (3, 4):
                c = tone(BONE, -0.1 * (x - 3))
        elif f == "front" and x in (3, 4) and y < 8:         # closure seam down the front
            c = tone(PARKA_DARK, 0.0 if x == 3 else -0.08)
        elif y == 7:
            c = tone(PARKA_DARK, 0.02)
        elif f in ("right", "left") and x == 1:
            c = tone(PARKA_LIGHT, -0.15)
        return c
    paint_box(img, layout["torso"], size["torso"], torso)
    for n in ("hem", "collar_f", "collar_b", "collar_r", "collar_l", "cuff_r"):
        seed = 20 + len(n)
        paint_box(img, layout[n], size[n], lambda f, x, y, seed=seed: fur_px(x, y, seed))
    # collar outer faces fluff a touch lighter on top, grey tufts on the underside
    paint_box(img, layout["collar_f"], size["collar_f"], lambda f, x, y: fur_px(x, y, 31, FUR_SHADE) if f == "bottom" else fur_px(x, y, 30), only=("top", "bottom"))
    sleeve = lambda f, x, y: cloth_px(x, y, 41, PARKA_DARK if f in ("top", "bottom") else PARKA)
    paint_box(img, layout["sleeve_r"], size["sleeve_r"], sleeve)

    def bracer(f, x, y):
        c = leather_px(x, y, 43, GRAY_DARK if f in ("top", "bottom") else GRAY)
        if f not in ("top", "bottom") and y == 5:
            c = tone(GRAY, -0.3)                             # lower stitch line
        return c
    paint_box(img, layout["bracer_r"], size["bracer_r"], bracer)
    return boxes, layout, img


def leaf_hat():
    boxes = []
    for i, (z0, d, hw) in enumerate(STRIPS):
        boxes.append(("brim%d" % i, (-hw, BRIM_Y, z0), (2 * hw, 1, d), 0.0))
    boxes.append(("crown", (-3.5, -9.5, -3.5), (7, 2, 7), 0.0))
    boxes.append(("stem", (-1, -10.5, -1), (2, 1, 2), 0.0))
    layout = pack([(n, tuple(int(v) for v in s)) for n, _o, s, _i in boxes])
    img = Image.new("RGBA", (TS, TS), CLEAR)
    for (name, origin, size, _i) in boxes:
        s = tuple(int(v) for v in size)
        fc = faces(layout[name], s)
        if name.startswith("brim"):
            hw, z0 = size[0] // 2, origin[2]
            # top: image row 0 is the back (+z) edge, row d-1 the front edge
            fill(img, fc["top"], lambda x, y, hw=hw, z0=z0, d=s[2]: leaf_px(x - hw, int(z0) + (d - 1 - y)))
            fill(img, fc["bottom"], lambda x, y, hw=hw, z0=z0: tone(leaf_px(x - hw, int(z0) + y), -0.25))
            for f in ("front", "back", "left", "right"):
                fill(img, fc[f], lambda x, y: tone(LEAF_DARK, -0.1 + 0.1 * noise(x, y, 9)))
        elif name == "crown":
            for f in ("front", "back", "left", "right"):
                fill(img, fc[f], lambda x, y: tone(LEAF, -0.18 + (noise(x, y, 11) - 0.5) * 0.12) if y == 0
                     else tone(WOOD_DARK, 0.0 + (noise(x, y, 12) - 0.5) * 0.1))
            fill(img, fc["top"], lambda x, y: tone(LEAF, -0.05 + (noise(x, y, 13) - 0.5) * 0.12))
            fill(img, fc["bottom"], lambda x, y: tone(LEAF_DARK, -0.3))
        else:
            for f in fc:
                fill(img, fc[f], lambda x, y: tone(WOOD, -0.05 + (noise(x, y, 14) - 0.5) * 0.2))
    return boxes, layout, img


STYLES = {
    "southern_face_paint": ("southern_warrior", southern),
    "leaf_brim_hat": ("foggy_swamp", leaf_hat),
    "southern_parka": ("southern_warrior", southern_parka),
}
GARMENTS = {"southern_parka"}   # chest garments live under textures/models/armor/garments/


def box_json(layout, b):
    """One box record: leaf_hat gives (name, origin, size, inflate), the others add (part) and extras."""
    if len(b) == 4:
        n, o, s, i = b
        part, extra = None, {}
    elif len(b) == 5:
        n, o, s, i, extra = b
        part = None
    else:
        n, part, o, s, i, extra = b
    out = {"name": n}
    if part:
        out["part"] = part
    out.update({"uv": list(layout[n]), "origin": list(o), "size": list(s), "inflate": i})
    out.update(extra)
    return out


def build():
    os.makedirs(os.path.dirname(GEO_PATH), exist_ok=True)
    os.makedirs(TEX_DIR, exist_ok=True)
    geo = {"texture_size": [TS, TS], "styles": {}}
    for style, (material, fn) in STYLES.items():
        boxes, layout, img = fn()
        geo["styles"][style] = {"texture_size": [TS, TS], "boxes": [box_json(layout, b) for b in boxes]}
        out_dir = GARMENT_DIR if style in GARMENTS else TEX_DIR
        os.makedirs(out_dir, exist_ok=True)
        img.save(os.path.join(out_dir, "%s_%s.png" % (style, material)))
    with open(GEO_PATH, "w") as f:
        json.dump(geo, f, indent=1)
        f.write("\n")
    print("wrote water_gear.json and %d sculpted textures" % len(STYLES))


if __name__ == "__main__":
    build()
