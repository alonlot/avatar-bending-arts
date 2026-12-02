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

M = Model("lion_turtle", "LionTurtle", (1024, 1024))

BODY_Y = -28.0  # body pivot height above the feet (model y is down)
HW, HL = 40.0, 46.0
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, BODY_Y, 0))
BODY_ABS_Y = 24 + BODY_Y  # entity-space y of the body pivot
ISLAND_LY = -8.0           # body-local y above which the shell is the island's earth

# ---- the domed shell: stacked octagonal slabs (a cross of two boxes plus a chamfered core) --
# (y0, height, fraction of the full planform); the top four are the island's earth and grass,
# the lower ones the scuted carapace down to the belly.
SLABS = [(-20, 4, 0.50), (-16, 4, 0.64), (-12, 4, 0.77), (-8, 4, 0.88), (-4, 4, 0.95),
         (0, 5, 1.0), (5, 4, 0.97), (9, 4, 0.88), (13, 3, 0.70), (16, 2, 0.46)]
for (y0, h, f) in SLABS:
    w, d = 2 * HW * f, 2 * HL * f
    M.box("body", (-w / 2, y0, -d * 0.35), (w, h, d * 0.7), tag="shell")
    M.box("body", (-w * 0.35, y0, -d / 2), (w * 0.7, h, d), tag="shell")
    M.box("body", (-w * 0.44, y0, -d * 0.44), (w * 0.88, h, d * 0.88), tag="shell")

# the marginal scutes: a ring of dark plates round the waist, the shell's visible rim
RIM_N = 38
for k in range(RIM_N):
    a = 2 * math.pi * k / RIM_N
    cx, cz = (HW + 2) * math.cos(a), (HL + 2) * math.sin(a)
    # plate width follows the perimeter, so neighbours touch
    M.box("body", (cx - 5.5, 1, cz - 5.5), (11, 8, 11), tag="rim")

# island furniture: rock outcrops, moss and a few terrace lips on the earth
M.box("body", (-26, -19, 10), (14, 3, 12), tag="rock")
M.box("body", (-24, -22, 12), (8, 3, 8), tag="rock")
M.box("body", (18, -18, -26), (12, 3, 12), tag="rock")
M.box("body", (20, -21, -24), (7, 3, 7), tag="moss")
M.box("body", (12, -18, 18), (11, 3, 13), tag="rock")
M.box("body", (-22, -18, -24), (9, 2, 9), tag="moss")
M.box("body", (-8, -26, -10), (16, 6, 20), tag="island")   # a knoll of earth
M.box("body", (-4, -30, -6), (8, 4, 12), tag="island")

# trees: trunk + stacked leaf clusters. (x, z, base y, trunk height, crown half-width)
M.bone("trees_a", "body", pivot=(0, 0, 0))
M.bone("trees_b", "body", pivot=(0, 0, 0))


def tree(bone, x, z, y0, h, r, pine=False):
    tw = max(4, int(r * 0.6))
    M.box(bone, (x - tw / 2, y0 - h, z - tw / 2), (tw, h + 1, tw), tag="trunk")
    top = y0 - h
    if pine:
        for k in range(5):
            w = int(r * 2 - k * r * 0.35)
            M.box(bone, (x - w / 2, top - 6 - k * 6 + 5, z - w / 2), (w, 6, w), tag="leaf")
    else:
        M.box(bone, (x - r, top - 8, z - r), (2 * r, 9, 2 * r), tag="leaf")
        M.box(bone, (x - r * 0.7, top - 15, z - r * 0.7), (round(1.4 * r), 8, round(1.4 * r)), tag="leaf")
        M.box(bone, (x + r - 3, top - 4, z - 4), (9, 6, 8), tag="leaf")
        M.box(bone, (x - r - 6, top - 3, z - 3), (9, 6, 7), tag="leaf")
        M.box(bone, (x - 4, top - 4, z + r - 3), (8, 6, 9), tag="leaf")


# the great tree on the knoll, then ring after ring of smaller ones on the terraces
tree("trees_a", 0, 0, -30, 26, 13)
tree("trees_a", -16, 12, -20, 20, 10)
tree("trees_a", 15, -16, -20, 18, 9, pine=True)
tree("trees_a", -18, -20, -16, 16, 9)
tree("trees_a", 22, 14, -16, 15, 8, pine=True)
tree("trees_a", -26, -4, -12, 14, 8, pine=True)
tree("trees_b", 16, 8, -20, 18, 10)
tree("trees_b", -4, 24, -16, 15, 9)
tree("trees_b", 2, -26, -16, 16, 9, pine=True)
tree("trees_b", 28, -6, -12, 12, 7)
tree("trees_b", -12, -8, -20, 16, 8)
tree("trees_b", 8, 20, -20, 11, 7, pine=True)
for (bx, bz, by) in ((-18, 24, -16), (10, -22, -20), (24, 22, -16), (-30, -12, -12), (16, 0, -20), (-8, 16, -20)):
    M.box("trees_b", (bx - 4, by - 5, bz - 4), (8, 5, 8), tag="leaf")  # bushes

# ---- legs: broad thigh, shin, flat flipper foot with claws -------------------------------
LEGS = []
for pos, z, hip_x in (("front", -28, 35), ("back", 29, 33)):
    for side, sx in (("left", 1), ("right", -1)):
        n = f"leg_{pos}_{side}"
        LEGS.append(n)
        M.bone(n, "base", pivot=(sx * hip_x, -24, z))
        M.box(n, (-14, -3, -15), (28, 14, 30), tag="hide")        # thick thigh
        M.box(n, (-11, 11, -12), (22, 9, 24), tag="hide")         # narrower shin
        for k in range(3):                                         # dark scale plates down the front
            M.box(n, (-9 + k * 6.5, -2, -16.5), (5, 12, 2), tag="scale")
        M.bone(f"{n}_foot", n, pivot=(0, 20, 0))
        M.box(f"{n}_foot", (-13, 0, -15), (26, 4, 30), tag="hide")  # flipper
        M.box(f"{n}_foot", (-12, -1, -2), (24, 2, 12), tag="scale")
        if pos == "front":
            for k, cx in enumerate((-9.5, -3.2, 3.2, 9.5)):
                M.box(f"{n}_foot", (cx - 2, 0, -22), (4, 4, 8), tag="claw")
                M.box(f"{n}_foot", (cx - 1.5, 2, -24), (3, 4, 3), tag="claw")
        else:
            for cx in (-7, 0, 7):
                M.box(f"{n}_foot", (cx - 2, 0, -19), (4, 4, 5), tag="claw")

# ---- neck, head, mane --------------------------------------------------------------------
M.bone("neck", "body", pivot=(0, -6, -44))
M.box("neck", (-12, -9, -19), (24, 22, 24), tag="hide")
M.bone("head", "neck", pivot=(0, -1, -19))
M.box("head", (-14, -13, -22), (28, 26, 22), tag="face")            # skull
M.box("head", (-9, -2, -33), (18, 12, 12), tag="face")              # broad muzzle
M.box("head", (-5, -3, -35), (10, 6, 3), tag="nose")
M.box("head", (-14, -15, -23), (28, 4, 5), tag="brow")              # heavy brow
M.box("head", (-6, -6, -23.5), (12, 3, 2), tag="brow")
M.box("head", (-18, -14, -8), (5, 8, 6), tag="face")                # ears
M.box("head", (13, -14, -8), (5, 8, 6), tag="face")
M.box("head", (-8, 9, -32), (3, 3, 2), tag="tooth")                 # fangs
M.box("head", (5, 9, -32), (3, 3, 2), tag="tooth")
M.bone("jaw", "head", pivot=(0, 9, -8))
M.box("jaw", (-8, 0, -24), (16, 4, 23), tag="face")
M.bone("mane", "head", pivot=(0, 0, 0))
M.bone("mane_out", "mane", pivot=(0, 0, 0))
for k in range(16):
    a = 2 * math.pi * k / 16
    cx, cy = 22 * math.cos(a), 21 * math.sin(a)
    M.box("mane", (cx - 6.5, cy - 6.5, -17), (13, 13, 13), tag="mane")
for k in range(16):
    a = 2 * math.pi * (k + 0.5) / 16
    cx, cy = 32 * math.cos(a), 31 * math.sin(a)
    sz = 11 + (k % 3)
    M.box("mane_out", (cx - sz / 2, cy - sz / 2, -13 + (k % 2) * 4), (sz, sz, 11), tag="mane_out")
M.box("mane", (-13, 12, -22), (26, 9, 14), tag="mane")              # beard
M.box("mane", (-9, 19, -18), (18, 7, 9), tag="mane_out")
M.box("mane", (-25, -25, -4), (50, 50, 8), tag="mane_back")          # fills the ring behind the head

# ---- tail: a heavy scaled tail hanging low behind the shell ------------------------------
M.bone("tail", "body", pivot=(0, 10, 42))
M.box("tail", (-9, -7, 0), (18, 14, 16), tag="hide")
M.bone("tail2", "tail", pivot=(0, 1, 15))
M.box("tail2", (-7, -5.5, 0), (14, 11, 14), tag="hide")
M.bone("tail3", "tail2", pivot=(0, 1, 13))
M.box("tail3", (-5, -4, 0), (10, 8, 10), tag="hide")
M.box("tail3", (-6, -5, 8), (12, 10, 8), tag="mane")

# ---- colours ----------------------------------------------------------------------------
HIDE = hexc("6f7c4a")
HIDE_DARK = hexc("4d5a35")
FACE = hexc("dcdad0")        # the show's pale grey-white face
FACE_DARK = hexc("a3a296")
SHELL = hexc("7a6542")
SHELL_LIGHT = hexc("9c8559")
SHELL_DARK = hexc("33281a")
RIM = hexc("3b2d1d")
RIM_LIGHT = hexc("5d4a30")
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
MANE = hexc("8a5a2b")        # a dark ring of mane round the pale face
MANE_DARK = hexc("4a2e14")
MANE_LIGHT = hexc("c0904a")
CLAW = hexc("efe6c8")
EYE = hexc("f2c230")
NOSE = hexc("3a2a22")


def worley(u, v, scale, seed):
    """Distance gap (second nearest minus nearest) of a jittered cell grid: low on cell seams."""
    return worley_cell(u, v, scale, seed)[0]


def worley_cell(u, v, scale, seed):
    """(seam gap, id of the nearest cell in [0,1)) of a jittered cell grid."""
    gx, gy = u / scale, v / scale
    cx, cy = math.floor(gx), math.floor(gy)
    d1 = d2 = 9.0
    best = (cx, cy)
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            fx = cx + dx + 0.15 + 0.7 * hash_noise(cx + dx, cy + dy, seed=seed)
            fy = cy + dy + 0.15 + 0.7 * hash_noise(cx + dx, cy + dy, seed=seed + 7)
            d = math.hypot(fx - gx, fy - gy)
            if d < d1:
                d1, d2 = d, d1
                best = (cx + dx, cy + dy)
            elif d < d2:
                d2 = d
    return d2 - d1, hash_noise(best[0], best[1], seed=seed + 13)


def projected(p, n):
    ax = max(range(3), key=lambda i: abs(n[i]))
    return (p[0], p[2]) if ax == 1 else ((p[2], p[1]) if ax == 0 else (p[0], p[1]))


def grass_color(p):
    c = mix(GRASS, GRASS_DARK, smooth_noise3(p, 3.0, seed=2) * 0.9)
    return mix(c, hexc("86bd4a"), 0.35 * hash_noise(p[0] * 1.7, p[2] * 1.7, seed=5))


def scute(p, n):
    """Hexagon-like carapace plates: seams, growth rings and a warm tint per plate."""
    if n[1] < -0.5:
        u, v = p[0], p[2]
    else:  # round the shell, so the plates run unbroken along the side
        u, v = math.atan2(p[2] / HL, p[0] / HW) * 40.0, (p[1] - BODY_ABS_Y) * 1.15
    gap, cid = worley_cell(u, v, 15.0, 3)
    c = mix(SHELL, SHELL_LIGHT, cid)
    c = mix(c, SHELL_DARK, 0.25 * smooth_noise3(p, 4.0, seed=1))
    ring = 0.5 + 0.5 * math.sin(gap * 16.0)
    c = shade(c, 0.92 + 0.14 * ring)
    if gap < 0.2:
        c = mix(SHELL_DARK, hexc("21190f"), 0.5)
    elif gap < 0.3:
        c = shade(c, 0.78)
    return c


def painter(p, n, box, face, s, t):
    tag = box.tag
    up = n[1] < -0.5
    ly = p[1] - BODY_ABS_Y
    if tag in ("shell", "island"):
        if tag == "island" or ly < ISLAND_LY:
            if up:
                return grass_color(p) + (255,)
            # earth cliff under a grass lip, with rock strata
            c = mix(DIRT, hexc("4a361f"), smooth_noise3(p, 2.5, seed=4))
            if int(ly) % 4 == 0:
                c = shade(c, 0.85)
            if ((ly - 0.5) % 4.0) > 3.0 or (tag == "island" and t < 0.25):
                c = mix(c, GRASS_DARK, 0.85)
            return c + (255,)
        return scute(p, n) + (255,)
    if tag == "rim":
        c = mix(RIM, RIM_LIGHT, 0.6 * smooth_noise3(p, 3.0, seed=22))
        edge = min(s, 1 - s)
        if edge < 0.09 or t < 0.08 or t > 0.93:
            c = shade(c, 0.55)          # dark seams between marginal plates
        elif up:
            c = shade(c, 1.35)
        else:
            c = shade(c, 1.0 + 0.4 * (1 - t) * 0.5)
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
    if tag == "scale":
        return mix(hexc("3e4a2a"), hexc("2c3620"), smooth_noise3(p, 2.0, seed=23)) + (255,)
    if tag in ("hide", "face"):
        base = FACE if tag == "face" else HIDE
        u, v = projected(p, n)
        c = mix(base, FACE_DARK if tag == "face" else HIDE_DARK, 0.55 * smooth_noise3(p, 3.0, seed=16))
        gap = worley(u, v, 5.0, 21)
        if gap < 0.12:
            c = shade(c, 0.78)
        if box.bone.name.startswith("leg") and n[1] > 0.5 and tag == "hide":
            c = shade(c, 0.8)
        if box.bone.name == "head" and face == "north" and box.size == (28, 26, 22):
            # big amber slit-pupil eyes beside the muzzle
            for ex in (-10.5, 10.5):
                if abs(p[0] - ex) < 2.6 and 4.0 < t * 26 < 9.0:
                    c = hexc("1a1208") if abs(p[0] - ex) < 0.8 else EYE
            if t * 26 < 3.0:
                c = mix(c, hexc("6a5a40"), 0.7)  # a darker forehead
        if box.bone.name == "head" and box.size == (18, 12, 12) and face == "north" and t > 0.55:
            c = mix(c, hexc("f0e8d0"), 0.6)
        return c + (255,)
    if tag == "brow":
        return mix(hexc("5e4526"), hexc("3a2814"), smooth_noise3(p, 2.0, seed=18)) + (255,)
    if tag == "nose":
        c = NOSE
        if face == "north":
            for nx in (-2.8, 2.8):
                if abs(p[0] - nx) < 1.0 and 0.3 < t < 0.7:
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
        if hash_noise(math.floor(ang * 14), seed=20) > 0.6:
            c = mix(c, MANE_LIGHT, 0.5)
        if tag == "mane_out":
            c = mix(c, MANE_DARK, 0.35)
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
