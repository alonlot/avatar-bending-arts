"""Sculpted Water Tribe headgear: geometry JSON + textures from ONE script (boxes and paint cannot drift).

    python3 build_scripts/water/generate_water_headgear.py

Writes under src/main/resources/assets/avatarbending/:
  headgear/water_gear.json                                   boxes per style (read by client.gear.SculptedGear)
  textures/models/armor/headgear/<style>_<material>.png      64x64 paint per style

Styles:
  southern_face_paint  Southern warrior: war paint laid ON the face (a 0.25 px shell over the head cube, no
                       spikes, no ears): a black band over the eyes that sweeps up the forehead, white
                       framing the cheeks and chin, the eyes left clear.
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
TS = 64

CLEAR = (0, 0, 0, 0)
BLACK = (22, 22, 28, 255)
WHITE = (240, 242, 246, 255)
LEAF = (86, 146, 52)
LEAF_DARK = (44, 92, 30)
LEAF_LIGHT = (146, 200, 88)
WOOD = (128, 88, 50)
WOOD_DARK = (84, 56, 30)

# 8x8 paint on the front of the head: W white, B black, . clear (skin shows)
FRONT = [
    "..BBBB..",
    ".BBBBBB.",
    "BBBBBBBB",
    "BBBBBBBB",
    "B..BB..B",
    "WBBBBBBW",
    "WWWWWWWW",
    ".WWWWWW.",
]
# the wearer's right side, col 7 touches the front (the left side is mirrored)
SIDE = [
    "........",
    "........",
    "....BBBB",
    "....BBBB",
    "....BBBB",
    "....WBBW",
    "...WWWWW",
    "....WWWW",
]
TOP = [
    "........",
    "........",
    "........",
    "..BBBB..",
    "..BBBB..",
    ".BBBBBB.",
    ".BBBBBB.",
    "BBBBBBBB",
]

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


def southern():
    boxes = [("paint", (-4, -8, -4), (8, 8, 8), 0.25)]
    layout = pack([(n, s) for n, _o, s, _i in boxes])
    img = Image.new("RGBA", (TS, TS), CLEAR)
    fc = faces(layout["paint"], (8, 8, 8))
    fill(img, fc["front"], grid(FRONT))
    fill(img, fc["right"], grid(SIDE))
    fill(img, fc["left"], grid(SIDE, mirror=True))
    fill(img, fc["top"], grid(TOP))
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
}


def build():
    os.makedirs(os.path.dirname(GEO_PATH), exist_ok=True)
    os.makedirs(TEX_DIR, exist_ok=True)
    geo = {"texture_size": [TS, TS], "styles": {}}
    for style, (material, fn) in STYLES.items():
        boxes, layout, img = fn()
        geo["styles"][style] = {"texture_size": [TS, TS], "boxes": [
            {"name": n, "uv": list(layout[n]), "origin": list(o), "size": list(s), "inflate": i}
            for n, o, s, i in boxes]}
        img.save(os.path.join(TEX_DIR, "%s_%s.png" % (style, material)))
    with open(GEO_PATH, "w") as f:
        json.dump(geo, f, indent=1)
        f.write("\n")
    print("wrote water_gear.json and %d headgear textures" % len(STYLES))


if __name__ == "__main__":
    build()
