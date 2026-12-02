"""Lion Turtle: model, texture and animations (finding F-6).

Run: python3 build_scripts/creatures/lion_turtle.py
An island-sized creature: a broad domed shell grown over with grass, trees, rocks and moss,
four pillar legs with big flat feet (the front ones with long claws), a heavy scaled tail and a
lion's head with a broad muzzle and a great ring of mane cubes round the face.
Original design in the show's spirit: olive-green hide, sandy-gold mane, mossy brown shell.
"""

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, hash_noise  # noqa: E402
from anim_util import kf, loop_channel, sin  # noqa: E402

M = Model("lion_turtle", "LionTurtle", (1024, 320))

BODY_Y = -20.0  # body pivot height above the feet (model y is down)
HH, HW, HL, SLABS = 14.0, 40.0, 46.0, 7
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, BODY_Y, 0))

# ---- the domed shell: stacked rounded slabs, the upper ones grass-topped ------------------
for i in range(SLABS):
    y0 = -HH + i * (2 * HH / SLABS)
    h = 2 * HH / SLABS
    t = (y0 + h / 2) / HH
    f = (1 - abs(t) ** 2.4) ** (1 / 2.4)
    w = max(4, round(2 * HW * f))
    d = max(4, round(2 * HL * f))
    M.box("body", (-w / 2, y0, -d / 2), (w, h, d), tag="shell")
# the island on top: terraced grass and a rocky knoll
M.box("body", (-20, -18, -24), (40, 4, 44), tag="grass")
M.box("body", (-13, -22, -16), (26, 4, 30), tag="grass")
M.box("body", (-7, -26, -9), (14, 4, 17), tag="grass")
M.box("body", (-30, -15, 12), (14, 3, 14), tag="rock")
M.box("body", (-28, -18, 14), (8, 3, 8), tag="rock")
M.box("body", (20, -16, -26), (12, 3, 12), tag="rock")
M.box("body", (22, -19, -24), (7, 3, 7), tag="moss")
M.box("body", (14, -17, 20), (11, 3, 13), tag="rock")
M.box("body", (-26, -14, -22), (9, 2, 9), tag="moss")

# trees: trunk + stacked leaf clusters. (x, z, base y, trunk height, crown half-width)
M.bone("trees_a", "body", pivot=(0, 0, 0))
M.bone("trees_b", "body", pivot=(0, 0, 0))


def tree(bone, x, z, y0, h, r, pine=False):
    M.box(bone, (x - 2, y0 - h, z - 2), (4, h + 1, 4), tag="trunk")
    top = y0 - h
    if pine:
        for k in range(4):
            w = int(r * 2 - k * 4)
            M.box(bone, (x - w / 2, top - 5 - k * 5 + 4, z - w / 2), (w, 5, w), tag="leaf")
    else:
        M.box(bone, (x - r, top - 7, z - r), (2 * r, 8, 2 * r), tag="leaf")
        M.box(bone, (x - r * 0.65, top - 13, z - r * 0.65), (round(1.3 * r), 7, round(1.3 * r)), tag="leaf")
        M.box(bone, (x + r - 2, top - 3, z - 3), (7, 5, 6), tag="leaf")
        M.box(bone, (x - r - 5, top - 2, z - 2), (7, 5, 5), tag="leaf")


tree("trees_a", 0, -3, -26, 20, 10)               # the great tree on the knoll
tree("trees_a", -12, 8, -22, 14, 8)
tree("trees_a", 12, -14, -22, 12, 7, pine=True)
tree("trees_a", -14, -18, -18, 10, 7)
tree("trees_b", 15, 10, -18, 13, 8, pine=True)
tree("trees_b", -22, -4, -14, 9, 6)
tree("trees_b", 4, 20, -18, 10, 7)
tree("trees_b", 24, -4, -14, 8, 6, pine=True)
tree("trees_b", -6, -26, -18, 9, 6)
for (bx, bz, by) in ((-18, 20, -18), (8, -22, -18), (22, 18, -14), (-26, -10, -14), (16, -2, -22)):
    M.box("trees_b", (bx - 3, by - 4, bz - 3), (6, 4, 6), tag="leaf")  # bushes

# ---- legs -------------------------------------------------------------------------------
LEGS = []
for pos, z, hip_x in (("front", -28, 36), ("back", 29, 34)):
    for side, sx in (("left", 1), ("right", -1)):
        n = f"leg_{pos}_{side}"
        LEGS.append(n)
        M.bone(n, "base", pivot=(sx * hip_x, -24, z))
        M.box(n, (-9, -3, -10), (18, 17, 20), tag="hide")
        M.bone(f"{n}_foot", n, pivot=(0, 14, 0))
        M.box(f"{n}_foot", (-8, 0, -9), (16, 10, 18), tag="hide")
        if pos == "front":
            for k, cx in enumerate((-7.5, -2.5, 2.5, 7.5)):
                # long claws reaching forward past the foot, each tipped with a downward hook
                M.box(f"{n}_foot", (cx - 1.5, 4, -21), (3, 3, 12), tag="claw")
                M.box(f"{n}_foot", (cx - 1, 6, -23), (2, 3, 2), tag="claw")
        else:
            for cx in (-5, 0, 5):
                M.box(f"{n}_foot", (cx - 1.5, 6, -13), (3, 3, 5), tag="claw")

# ---- neck, head, mane --------------------------------------------------------------------
M.bone("neck", "body", pivot=(0, -4, -42))
M.box("neck", (-11, -9, -19), (22, 20, 24), tag="hide")
M.bone("head", "neck", pivot=(0, -1, -19))
M.box("head", (-13, -12, -22), (26, 24, 22), tag="face")            # skull
M.box("head", (-8, -2, -32), (16, 11, 11), tag="face")              # broad muzzle
M.box("head", (-4.5, -3, -34), (9, 5, 3), tag="nose")
M.box("head", (-13, -14, -23), (26, 3, 5), tag="brow")              # heavy brow
M.box("head", (-6, -6, -23.5), (12, 3, 2), tag="brow")
M.box("head", (-17, -13, -8), (5, 7, 6), tag="face")                # ears
M.box("head", (12, -13, -8), (5, 7, 6), tag="face")
M.box("head", (-7, 8, -31), (3, 3, 2), tag="tooth")                 # fangs
M.box("head", (4, 8, -31), (3, 3, 2), tag="tooth")
M.bone("jaw", "head", pivot=(0, 9, -8))
M.box("jaw", (-7, 0, -23), (14, 4, 22), tag="face")
M.bone("mane", "head", pivot=(0, 0, 0))
M.bone("mane_out", "mane", pivot=(0, 0, 0))
for k in range(16):
    a = 2 * math.pi * k / 16
    cx, cy = 20.5 * math.cos(a), 20 * math.sin(a)
    M.box("mane", (cx - 6, cy - 6, -17), (12, 12, 13), tag="mane")
for k in range(16):
    a = 2 * math.pi * (k + 0.5) / 16
    cx, cy = 30 * math.cos(a), 29 * math.sin(a)
    sz = 10 + (k % 3)
    M.box("mane_out", (cx - sz / 2, cy - sz / 2, -13 + (k % 2) * 4), (sz, sz, 11), tag="mane_out")
M.box("mane", (-12, 12, -22), (24, 9, 14), tag="mane")              # beard
M.box("mane", (-8, 19, -18), (16, 7, 9), tag="mane_out")
M.box("mane", (-24, -24, -4), (48, 48, 8), tag="mane_back")          # fills the ring behind the head

# ---- tail -------------------------------------------------------------------------------
M.bone("tail", "body", pivot=(0, 6, 42))
M.box("tail", (-8, -7, 0), (16, 14, 22), tag="hide")
M.bone("tail2", "tail", pivot=(0, 1, 21))
M.box("tail2", (-6, -5, 0), (12, 10, 18), tag="hide")
M.bone("tail3", "tail2", pivot=(0, 1, 17))
M.box("tail3", (-4, -3.5, 0), (8, 7, 12), tag="hide")
M.box("tail3", (-5, -4.5, 10), (10, 9, 7), tag="mane")

# ---- colours ----------------------------------------------------------------------------
HIDE = hexc("6f7c4a")
HIDE_DARK = hexc("4d5a35")
HIDE_PALE = hexc("b4b084")
FACE = hexc("c9a96a")
FACE_DARK = hexc("8f7240")
SHELL = hexc("6b5a3e")
SHELL_DARK = hexc("3f3424")
GRASS = hexc("5c9a3a")
GRASS_DARK = hexc("3d7228")
DIRT = hexc("6d5033")
LEAF = hexc("3a7a2c")
LEAF_DARK = hexc("27561f")
LEAF_LIGHT = hexc("5da63a")
TRUNK = hexc("5a3d24")
ROCK = hexc("8a8a84")
ROCK_DARK = hexc("5e5e5a")
MOSS = hexc("4f8a35")
MANE = hexc("d0a24e")
MANE_DARK = hexc("8f5e22")
MANE_LIGHT = hexc("ebcf86")
CLAW = hexc("efe6c8")
EYE = hexc("f2c230")
NOSE = hexc("3a2a22")


def worley(u, v, scale, seed):
    """Distance gap (second nearest minus nearest) of a jittered cell grid: low on cell seams."""
    gx, gy = u / scale, v / scale
    cx, cy = math.floor(gx), math.floor(gy)
    d1 = d2 = 9.0
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            fx = cx + dx + 0.15 + 0.7 * hash_noise(cx + dx, cy + dy, seed=seed)
            fy = cy + dy + 0.15 + 0.7 * hash_noise(cx + dx, cy + dy, seed=seed + 7)
            d = math.hypot(fx - gx, fy - gy)
            if d < d1:
                d1, d2 = d, d1
            elif d < d2:
                d2 = d
    return d2 - d1


def projected(p, n):
    ax = max(range(3), key=lambda i: abs(n[i]))
    return (p[0], p[2]) if ax == 1 else ((p[2], p[1]) if ax == 0 else (p[0], p[1]))


def grass_color(p):
    c = mix(GRASS, GRASS_DARK, smooth_noise3(p, 3.0, seed=2) * 0.9)
    return mix(c, hexc("86bd4a"), 0.35 * hash_noise(p[0] * 1.7, p[2] * 1.7, seed=5))


def painter(p, n, box, face, s, t):
    tag = box.tag
    up = n[1] < -0.5
    if tag == "shell":
        if up and p[1] < 24 - 28:
            c = grass_color(p)
        else:
            u, v = projected(p, n)
            gap = worley(u, v, 11.0, 3)
            c = mix(SHELL, SHELL_DARK, 0.5 * smooth_noise3(p, 4.0, seed=1))
            if gap < 0.13:
                c = mix(SHELL_DARK, hexc("2a2218"), 0.4)
            elif gap > 0.4:
                c = shade(c, 1.1)
            top_rim = (24 - p[1]) - 20  # height of the point above the shell's waist
            if top_rim > -1 and smooth_noise3(p, 4.0, seed=9) > 0.38:
                c = mix(c, MOSS, 0.85)  # moss hangs over the upper rim
            elif smooth_noise3(p, 6.0, seed=11) > 0.78:
                c = mix(c, MOSS, 0.6)
        return c + (255,)
    if tag == "grass":
        if up:
            return grass_color(p) + (255,)
        c = mix(DIRT, hexc("4a361f"), smooth_noise3(p, 2.5, seed=4))
        if t < 0.3:
            c = mix(c, GRASS_DARK, 0.9)
        return c + (255,)
    if tag == "rock":
        u, v = projected(p, n)
        c = mix(ROCK, ROCK_DARK, smooth_noise3(p, 3.0, seed=6))
        if worley(u, v, 5.0, 8) < 0.1:
            c = shade(c, 0.7)
        return c + (255,)
    if tag == "moss":
        return mix(MOSS, GRASS_DARK, smooth_noise3(p, 2.0, seed=12)) + (255,)
    if tag == "trunk":
        c = mix(TRUNK, hexc("3b2616"), smooth_noise3((p[0] * 4, p[1], p[2] * 4), 2.0, seed=13))
        if int(p[1]) % 5 == 0:
            c = shade(c, 0.85)
        return c + (255,)
    if tag == "leaf":
        c = mix(LEAF, LEAF_DARK, smooth_noise3(p, 2.2, seed=14) * 1.2)
        if hash_noise(p[0] * 1.3, p[1] * 1.3, p[2] * 1.3, seed=15) > 0.78:
            c = mix(c, LEAF_LIGHT, 0.8)
        if up:
            c = mix(c, LEAF_LIGHT, 0.35)
        return c + (255,)
    if tag in ("hide", "hide_pale", "face"):
        base = HIDE_PALE if tag == "hide_pale" else (FACE if tag == "face" else HIDE)
        u, v = projected(p, n)
        c = mix(base, FACE_DARK if tag == "face" else HIDE_DARK, 0.55 * smooth_noise3(p, 3.0, seed=16))
        gap = worley(u, v, 4.0, 21)
        if gap < 0.12:
            c = shade(c, 0.78)
        if box.bone.name.startswith("leg") and n[1] > 0.5 and tag == "hide":
            c = shade(c, 0.8)
        if box.bone.name == "head" and face == "north" and box.size == (26, 24, 22):
            # amber slit-pupil eyes beside the muzzle
            for ex in (-10.2, 10.2):
                if abs(p[0] - ex) < 1.5 and 4.0 < t * 24 < 8.0:
                    c = hexc("1a1208") if abs(p[0] - ex) < 0.45 else EYE
        if box.bone.name == "head" and box.size == (16, 11, 11) and face == "north" and t > 0.55:
            c = mix(c, hexc("e6d6a4"), 0.75)
        return c + (255,)
    if tag == "brow":
        return mix(hexc("6e4f26"), hexc("4a3319"), smooth_noise3(p, 2.0, seed=18)) + (255,)
    if tag == "nose":
        c = NOSE
        if face == "north":
            for nx in (-2.2, 2.2):
                if abs(p[0] - nx) < 0.8 and 0.3 < t < 0.7:
                    c = hexc("0e0805")
        return c + (255,)
    if tag == "tooth":
        return hexc("f4efd8") + (255,)
    if tag == "claw":
        return mix(CLAW, hexc("b9a97c"), 0.6 * t) + (255,)
    if tag in ("mane", "mane_out", "mane_back"):
        c = mix(MANE, MANE_DARK, 0.7 * smooth_noise3(p, 3.0, seed=19))
        # strands: bands running outward from the face
        ang = math.atan2(p[1] - (24 - 27 - 4.5), p[0])
        if hash_noise(math.floor(ang * 14), seed=20) > 0.55:
            c = mix(c, MANE_LIGHT, 0.55)
        if tag == "mane_out":
            c = mix(c, MANE_DARK, 0.25)
        if tag == "mane_back":
            c = mix(c, MANE_DARK, 0.5)
        return c + (255,)
    return (255, 0, 255, 255)


# ---- animation ---------------------------------------------------------------------------
L = 8.0
M.anim("idle", L, True, {
    "body": {"position": loop_channel(L, 8, lambda ph: (0, -0.5 * sin(ph), 0)),
             "scale": loop_channel(L, 8, lambda ph: (1 + 0.006 * sin(ph), 1 + 0.012 * sin(ph), 1 + 0.006 * sin(ph)))},
    "neck": {"rotation": loop_channel(L, 8, lambda ph: (2.5 * sin(ph, 0.1), 3 * sin(ph, 0.25), 0))},
    "head": {"rotation": loop_channel(L, 8, lambda ph: (-3 * sin(ph, 0.3), 9 * sin(ph, 0.0), 2 * sin(ph, 0.5)))},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(5.0, (0, 0, 0)), kf(5.6, (7, 0, 0)), kf(6.4, (0, 0, 0)), kf(L, (0, 0, 0))]},
    "mane": {"rotation": loop_channel(L, 8, lambda ph: (0, 0, 2.5 * sin(ph, 0.2))),
             "scale": loop_channel(L, 8, lambda ph: (1 + 0.012 * sin(ph, 0.1), 1 + 0.012 * sin(ph, 0.1), 1))},
    "mane_out": {"rotation": loop_channel(L, 8, lambda ph: (0, 0, -5 * sin(ph, 0.35))),
                 "position": loop_channel(L, 8, lambda ph: (0.8 * sin(ph, 0.55), 0.6 * sin(ph, 0.3), 0))},
    "trees_a": {"rotation": loop_channel(L, 8, lambda ph: (0.5 * sin(ph, 0.3), 0, 1.4 * sin(ph)))},
    "trees_b": {"rotation": loop_channel(L, 8, lambda ph: (0.4 * sin(ph, 0.6), 0, 1.4 * sin(ph, 0.4)))},
    "tail": {"rotation": loop_channel(L, 8, lambda ph: (0, 6 * sin(ph, 0.1), 0))},
    "tail2": {"rotation": loop_channel(L, 8, lambda ph: (0, 8 * sin(ph, 0.25), 0))},
    "tail3": {"rotation": loop_channel(L, 8, lambda ph: (0, 10 * sin(ph, 0.4), 0))},
    "leg_front_left": {"rotation": loop_channel(L, 8, lambda ph: (2.0 * sin(ph, 0.0), 0, 0))},
    "leg_front_right": {"rotation": loop_channel(L, 8, lambda ph: (2.0 * sin(ph, 0.5), 0, 0))},
})

if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
