"""Flying bison CALF: its own model, texture and animations (creatures spec 3.1).

Run: python3 build_scripts/creatures/flying_bison_calf.py
Writes FlyingBisonCalfModelGeometry.java, FlyingBisonCalfAnimations.java and flying_bison_calf.png.

The calf is not the adult scaled down: a baby sky bison has a big, broad, flat face with wide-set
dark eyes on raised brows, a small dark nose pad low in the middle, horn buds, a ruff of shaggy
fur cards round the face, a round chunky barrel built from three overlapping boxes under a coat of
overlapping shag cards, six short thick legs with fur cuffs and dark foot pads, and a broad furry paddle
tail held up behind. No arrow. The model is built at twice the size it is drawn
(FlyingBisonRenderer scales it by 0.5) so the face detail has enough texels.
"""

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, hash_noise  # noqa: E402

M = Model("flying_bison_calf", "FlyingBisonCalf", (256, 384))

# ---------------------------------------------------------------- geometry (units, +y down)
BODY_CY = -23.0   # body bone height above the ground (base space, ground y = 0)
LEG_TOP = -14.0
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, BODY_CY, 0))

# the barrel: stepped overlapping boxes. The back arches (highest at the shoulder/middle-front, falling to the rump),
# the corners are cut, and the belly sags in the middle, so the side silhouette is round, not a block.
M.box("body", (-13, -7.5, -14), (26, 15, 28), tag="fur")          # core drum
M.box("body", (-12, -8, -18.5), (24, 16, 37), tag="fur")            # long drum, cut corners at both ends
M.box("body", (-12.5, -6, -17.5), (25, 12, 35), tag="fur")            # fills the side corners
# arched back, in steps that narrow and shorten as they rise
M.box("body", (-12.5, -11, -15), (25, 3, 26), tag="fur")
M.box("body", (-10.5, -13, -13), (21, 3, 19), tag="fur")
M.box("body", (-8, -14.5, -12), (16, 3, 14), tag="fur")
M.box("body", (-11, -10, 10), (22, 2, 8), tag="fur")            # soft rump top, lower than the middle
# shoulder hump just behind the head, over the front legs
M.box("body", (-9.5, -14.4, -16.5), (19, 3, 9), tag="fur")
M.box("body", (-7, -16.2, -15.5), (14, 3, 6), tag="fur")
# sagging belly, stepped, deepest in the middle
M.box("body", (-11.5, 8, -13), (23, 3, 26), tag="fur")
M.box("body", (-9.5, 10.5, -10), (19, 3, 20), tag="fur")
M.box("body", (-7, 12.5, -6), (14, 2, 12), tag="fur")
# chest and rump rounding
M.box("body", (-10, -6, -20.5), (20, 13, 3), tag="fur")
M.box("body", (-9.5, -5, 18.2), (19, 12, 3), tag="fur")


def jit(name, k, spread):
    return (hash_noise(sum(map(ord, name)), k, seed=5) - 0.5) * 2 * spread


def shag(parent, name, centre, size, tag="shag", rot=None, spread=7.0):
    """An overlapping fur card: a 2-4 unit thick box on its own bone, tilted a little to break the outline."""
    r = rot if rot is not None else (jit(name, 1, spread * 0.7), jit(name, 2, spread * 0.5), jit(name, 3, spread))
    M.bone(name, parent, pivot=centre, rot=r)
    M.box(name, (-size[0] / 2, -size[1] / 2, -size[2] / 2), size, tag=tag)


def tuft(parent, name, x, y, z, w, h, d, tilt=8.0):
    """A short hanging fur tuft: pivot at its root (top), hangs down, random tilt."""
    r = (jit(name, 1, tilt), jit(name, 2, tilt * 0.6), jit(name, 3, tilt))
    M.bone(name, parent, pivot=(x, y, z), rot=r)
    w, h, d = max(2, round(w)), max(2, round(h)), max(2, round(d))
    M.box(name, (-w / 2, 0, -d / 2), (w, h, d), tag="tuft")


def bellyy(z):
    """body-space y of the lower edge of the barrel at z (sags in the middle)."""
    return 9.0 + 3.2 * max(0.0, 1 - (abs(z) / 17.0) ** 2)


# fur fringe along the lower body: uneven overlapping tufts on both flanks, chest and rump
n = 0
for side, sx in (("l", 1), ("r", -1)):
    z = -17.0
    while z < 17.5:
        n += 1
        nm = f"fringe_{side}{n}"
        h = 2.5 + 4.0 * hash_noise(n, 3, seed=41)
        w = 2.2 + 1.6 * hash_noise(n, 4, seed=43)
        yb = min(bellyy(z) - 1.5, 9.5) + 1.0 * hash_noise(n, 5, seed=47)
        tuft("body", nm, sx * (12.6 + 1.2 * hash_noise(n, 6, seed=49)), yb - 3.0 * hash_noise(n, 7, seed=51), z, w, h + 3.0, 4.2,
             tilt=9.0)
        z += 2.0 + 1.6 * hash_noise(n, 8, seed=53)
# dense overlapping rows of tufts over the flank wall (three staggered rows) so the side is shaggy, not a flat plane
for side, sx in (("l", 1), ("r", -1)):
    for row, y0 in enumerate((-6.5, -1.0, 4.5)):
        z = -16.0 + 1.5 * row
        while z < 16.5:
            n += 1
            nm = f"flank_{side}{n}"
            tuft("body", nm, sx * (13.2 + 0.9 * hash_noise(n, 10, seed=57)), y0 + 1.5 * hash_noise(n, 9, seed=55), z,
                 3.0 + 1.5 * hash_noise(n, 11, seed=59), 4.5 + 3.5 * hash_noise(n, 12, seed=61), 3.0, tilt=12.0)
            z += 2.6 + 1.8 * hash_noise(n, 13, seed=63)
for side, sx in (("l", 1), ("r", -1)):
    z = -14.0
    while z < 14:
        n += 1
        nm = f"back_{side}{n}"
        yt = -11.0 - 2.5 * (1 - (abs(z + 4) / 16.0) ** 2) + 2.0 * hash_noise(n, 14, seed=65)
        tuft("body", nm, sx * (7.5 + 3.5 * hash_noise(n, 15, seed=67)), yt, z, 3.0, 3.0 + 2.5 * hash_noise(n, 16, seed=69), 3.4, tilt=12.0)
        z += 3.4 + 2.4 * hash_noise(n, 17, seed=71)
# chest and rump fringe
for j, x in enumerate((-9, -6, -3, 0, 3, 6, 9)):
    for zz, nmz, sg in ((-20.2, "chest", -1), (20.2, "rump", 1)):
        n += 1
        tuft("body", f"{nmz}_{j}", x + jit(nmz, j, 1.0), 3.0 + 3.0 * hash_noise(n, 18, seed=73), zz, 3.4, 5.0 + 4.0 * hash_noise(n, 19, seed=75), 3.0, tilt=9.0)

# six short thick legs (three a side), each with a fur cuff and a dark foot pad
LEG_Z = {"front": -13.5, "middle": 0, "back": 13.5}
for pos, z in LEG_Z.items():
    for side, sx in (("left", 1), ("right", -1)):
        n = f"leg_{pos}_{side}"
        M.bone(n, "base", pivot=(sx * 11, LEG_TOP, z))
        M.box(n, (-3.5, 0, -3.5), (7, 14, 7), tag="leg")
        M.box(n, (-4.5, 4.5, -4.5), (9, 5, 9), tag="cuff")
        M.box(n, (-4, 12, -5), (8, 2, 10), tag="pad")
        # shaggy fur tufts round the upper leg, over the cuff
        for k in range(8):
            ang = k * math.pi / 4 + 0.3 * jit(n, k, 1)
            rx, rz = 4.4 * math.cos(ang), 4.4 * math.sin(ang)
            tuft(n, f"{n}_fur{k}", rx, 3.0 + 1.5 * hash_noise(k, 2, seed=81), rz, 3.0, 3.2 + 2.2 * hash_noise(k, 3, seed=83), 3.0, tilt=14.0)

# head: a broad flat face (30 wide, about the body's width), raised brows, muzzle, nose pad, horn buds
M.bone("head", "body", pivot=(0, -2, -17))
M.box("head", (-15, -9, -14), (30, 19, 14), tag="face")
# a broad coat-coloured muzzle (wider than tall) that protrudes; the nose is painted on its face, no nose-pad cube
M.box("head", (-10, 0.5, -17.5), (20, 8.5, 4), tag="muzzle")
M.box("head", (-8, 8.5, -16.5), (16, 2.5, 3), tag="muzzle")
M.box("head", (-12.5, -7.5, -15.5), (7, 3, 2), tag="brow")
M.box("head", (5.5, -7.5, -15.5), (7, 3, 2), tag="brow")
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"horn_{side}", "head", pivot=(sx * 9, -9, -5), rot=(-10, 0, sx * -24))
    M.box(f"horn_{side}", (-2.5, -4, -2.5), (5, 4, 5), tag="horn")
    M.box(f"horn_{side}", (-1.5, -6.5, -1.5), (3, 3, 3), tag="horn_tip")
    M.bone(f"ear_{side}", "head", pivot=(sx * 15, -5, -5), rot=(0, 0, sx * 28))
    M.box(f"ear_{side}", (0 if sx > 0 else -5, -2, -2), (5, 4, 4), tag="ear")
# the fringe round the face: brow bangs, cheek tufts and a chin ruff, all overlapping cards
for i, x in enumerate((-10.5, -3.5, 3.5, 10.5)):
    shag("head", f"bang_{i}", (x, -9.5, -14), (8, 5, 4))
for side, sx in (("l", 1), ("r", -1)):
    shag("head", f"cheek_a_{side}", (sx * 15.5, -1, -9), (4, 9, 9), rot=(jit(side, 1, 5), jit(side, 2, 5), sx * 12))
    shag("head", f"cheek_b_{side}", (sx * 15.0, 6, -9), (4, 8, 9), rot=(jit(side, 4, 5), jit(side, 5, 5), sx * 16))
for i, x in enumerate((-11.5, -4, 4, 11.5)):
    shag("head", f"ruff_{i}", (x, 10, -11), (8, 5, 4))

# the broad beaver paddle: a thick root that droops down-back in a gentle curve and flattens into one wide rounded fan.
# It is a chain of four abutting slabs (width swells then rounds off, thickness tapers 7 -> 2) bent a little more at
# each joint, so the side view shows depth and a curve and the top view one solid oval with a fur fringe.
M.bone("tail", "body", pivot=(0, -3, 18), rot=(-14, 0, 0))
M.box("tail", (-8, -4.5, -1), (16, 9, 6), tag="stem")
# the fan: ONE broad slab (one flat top surface, 6 units thick at the root) with a thinner rounded tip slab bent down a
# little more, so it droops in a gentle curve; fur cards on the corners and tip round the outline
M.bone("tail_fin", "tail", pivot=(0, 0, 5.0), rot=(-6, 0, 0))
M.box("tail_fin", (-14, -3.0, 0), (28, 6.0, 14), tag="tail")
M.bone("tail_fin2", "tail_fin", pivot=(0, 0, 13.0), rot=(-10, 0, 0))
M.box("tail_fin2", (-11, -2.2, 0), (22, 4.4, 5), tag="tail")
for i, (x, z, rz) in enumerate(((-14.6, 3.0, -14), (14.6, 3.0, 14), (-14.6, 9.0, -10), (14.6, 9.0, 10))):
    shag("tail_fin", f"tail_edge_{i}", (x, 0, z), (2.6, 3.2, 6), rot=(0, 0, rz))
for i, (x, rz) in enumerate(((-11.6, -12), (11.6, 12))):
    shag("tail_fin2", f"tail_corner_{i}", (x, 0, 1.5), (2.6, 3.0, 4), rot=(0, 0, rz))
for i, x in enumerate((-8, -2.7, 2.7, 8)):
    shag("tail_fin2", f"tail_tip_{i}", (x, 0, 5.4), (5.6, 3.0, 2.4), rot=(-8 + jit("tt", i, 4), 0, 0))

# ---------------------------------------------------------------- texture
FUR = hexc("f0e4cc")
FUR_LIGHT = hexc("f9f1e0")
FUR_SHADOW = hexc("b6a58f")
FUR_BELLY = hexc("cdbfa8")
HORN = hexc("e8d6a8")
HORN_DARK = hexc("b59c68")
NOSE = hexc("4a3a36")
NOSE_DARK = hexc("2e1c14")
PAD = hexc("34261e")
LEG_DARK = hexc("5a4c46")
LEG_TOP_C = hexc("7a6a5e")
EYE = hexc("14100e")
EYE_RING = hexc("8a755f")
MOUTH = hexc("6b4a3a")


def gy(p):
    return p[1] - 24.0  # base-space height: 0 = ground, negative = up


def fur_colour(p, n, base=FUR):
    strand = smooth_noise3((p[0] * 1.7, p[1] * 0.22, p[2] * 1.7), 1.3, seed=3)
    fine = hash_noise(int(math.floor(p[0] * 1.3)), int(math.floor(p[2] * 1.3)), seed=9)
    clump = smooth_noise3(p, 5.0, seed=7)
    c = shade(base, 0.9 + 0.1 * strand + 0.05 * fine + 0.03 * clump)
    h = -gy(p)
    low = max(0.0, min(1.0, (22 - h) / 14.0))
    c = mix(c, FUR_BELLY, 0.55 * low)
    if h < 12:
        c = mix(c, FUR_SHADOW, 0.35 * max(0.0, (12 - h) / 12.0))
    if n[1] > 0.5:
        c = mix(c, FUR_SHADOW, 0.55)
    return c


def ragged(s, t, cols, seed, lo=0.5, hi=0.95):
    col = int(s * cols)
    cut = lo + (hi - lo) * hash_noise(col, seed=seed) * (0.55 + 0.45 * hash_noise(col // 2, seed=seed + 1))
    return t > cut


def painter(p, n, box, face, s, t):
    tag = box.tag
    w, h, d = box.size
    tint = 0.93 + 0.12 * hash_noise(int(box.origin[0] * 3), int(box.origin[2] * 3), len(box.bone.name) * 7 + int(p[1] // 8), seed=17)
    if tag == "fur":
        c = fur_colour(p, n)
        return c + (255,)
    if tag == "face":
        c = fur_colour(p, n)
        if face == "north":
            i, j = int(s * w), int(t * h)
            for ex in (5, 22):                      # two 3x3 eyes, wide apart, in a dark ring
                if ex - 1 <= i <= ex + 3 and 4 <= j <= 8:
                    c = EYE_RING
                if ex <= i <= ex + 2 and 5 <= j <= 7:
                    c = EYE
                    if i == ex + 2 and j == 5:
                        c = hexc("fffaf0")           # the highlight
        return c + (255,)
    if tag == "muzzle":
        c = fur_colour(p, n, FUR_LIGHT)
        c = shade(c, 0.97 + 0.06 * hash_noise(int(s * w), int(t * h), seed=4))
        if face == "north" and w > 19:
            i, j = s * w, t * h
            # a soft dark-grey nose shape, wider than tall, low on the muzzle, with feathered edges; no nostril dots
            dx, dy = (i - 10.0) / 5.4, (j - 4.8) / 1.5
            d = dx * dx + dy * dy
            if d < 1.6:
                k = max(0.0, min(1.0, (1.6 - d) / 0.9))
                c = mix(c, hexc("a89888"), 0.8 * k)
            if j > 6.6 and 5.5 < i < 14.5 and abs(i - 10) > 0.5 and int(j) == 7:
                c = mix(c, MOUTH, 0.3)
        return c + (255,)
    if tag == "brow":
        c = shade(fur_colour(p, n), 0.9 + 0.08 * t)
        return c + (255,)
    if tag == "shag":
        if face in ("top", "bottom"):
            c = fur_colour(p, n)
            return shade(c, tint) + (255,)
        # side faces: a ragged lower edge so each card ends in tufts; roots dark, tips light
        if ragged(s, t, max(w, d) if face in ("west", "east") else w, int(abs(p[0]) * 5 + abs(p[2]) * 3 + h) % 89, 0.55, 0.97):
            return (0, 0, 0, 0)
        c = fur_colour(p, n, FUR_LIGHT if t > 0.5 else FUR)
        return shade(c, tint * (0.88 + 0.16 * t)) + (255,)
    if tag == "tuft":
        c = fur_colour(p, n, FUR_LIGHT if t > 0.55 else FUR)
        return shade(c, tint * (0.82 + 0.2 * t)) + (255,)
    if tag == "leg":
        # dark grey-brown from the knee down, a lighter fur colour only at the very top
        c = mix(LEG_TOP_C, LEG_DARK, min(1.0, t * 2.2))
        return shade(c, 0.94 + 0.1 * hash_noise(int(s * 7), int(t * 14), seed=6)) + (255,)
    if tag == "cuff":
        if face == "bottom":
            return (0, 0, 0, 0)
        if face != "top" and ragged(s, t, w if face in ("north", "south") else d, int(abs(p[0]) * 7 + abs(p[2]) * 3) % 97, 0.5, 0.97):
            return (0, 0, 0, 0)
        return shade(mix(LEG_TOP_C, FUR_SHADOW, 0.3), tint * (0.9 + 0.12 * t)) + (255,)
    if tag == "pad":
        c = mix(PAD, hexc("6a4a38"), 0.4 * (1 - t) * (face not in ("bottom",)))
        return shade(c, 0.95 + 0.1 * hash_noise(int(s * 9), int(t * 9), seed=2)) + (255,)
    if tag in ("horn", "horn_tip"):
        k = t if face not in ("top", "bottom") else 0.0
        c = mix(HORN, HORN_DARK, 0.2 + 0.4 * k if tag == "horn" else 0.1 * k)
        return c + (255,)
    if tag == "ear":
        c = fur_colour(p, n)
        if face in ("west", "east"):
            c = mix(c, hexc("c9a38a"), 0.5)
        return c + (255,)
    if tag in ("stem", "tail"):
        c = fur_colour(p, n)
        if tag == "tail":
            # fur strands streaming from the root to the tip
            strand = smooth_noise3((p[0] * 2.2, 0.0, p[2] * 0.35), 1.1, seed=19)
            c = shade(c, 0.9 + 0.2 * strand)
            if face == "bottom":
                c = shade(mix(c, FUR_SHADOW, 0.35), 0.92)
        return c + (255,)
    return (255, 0, 255, 255)


# ---------------------------------------------------------------- animations
LEGS = [f"leg_{p}_{s}" for p in ("front", "middle", "back") for s in ("left", "right")]


def kf(t, v, i="catmullrom"):
    return (t, v, i)


def loop_channel(length, n, fn, interp="catmullrom"):
    out = []
    for k in range(n + 1):
        ph = k / n
        out.append(kf(round(length * ph, 4), fn(ph % 1.0), interp))
    return out


def walk_anim(length, swing, lift, bob):
    ch = {}
    phase = {"front": 0.0, "middle": 1 / 3, "back": 2 / 3}
    for leg in LEGS:
        _, pos, side = leg.split("_")
        off = phase[pos] + (0.5 if side == "right" else 0.0)
        ch[leg] = {
            "rotation": loop_channel(length, 8, lambda ph, o=off: (swing * math.sin(2 * math.pi * (ph + o)), 0, 0)),
            "position": loop_channel(length, 8, lambda ph, o=off: (0, max(0.0, lift * math.cos(2 * math.pi * (ph + o))), 0)),
        }
    ch["body"] = {
        "position": loop_channel(length, 8, lambda ph: (0, bob * math.sin(4 * math.pi * ph), 0)),
        "rotation": loop_channel(length, 8, lambda ph: (0, 0, 2.0 * math.sin(2 * math.pi * ph))),
    }
    ch["head"] = {"rotation": loop_channel(length, 8, lambda ph: (3 * math.sin(4 * math.pi * ph + 0.6), 3 * math.sin(2 * math.pi * ph), 0))}
    ch["tail"] = {"rotation": loop_channel(length, 8, lambda ph: (3 * math.sin(4 * math.pi * ph), 9 * math.sin(2 * math.pi * ph), 0))}
    ch["tail_fin"] = {"rotation": loop_channel(length, 8, lambda ph: (2 * math.sin(4 * math.pi * ph - 1.0), 0, 0))}
    ch["tail_fin2"] = {"rotation": loop_channel(length, 8, lambda ph: (3 * math.sin(4 * math.pi * ph - 1.6), 0, 0))}
    ch["ear_left"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 0, 6 * math.sin(4 * math.pi * ph)))}
    ch["ear_right"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 0, -6 * math.sin(4 * math.pi * ph)))}
    return ch


M.anim("walk", 1.2, True, walk_anim(1.2, 28.0, 1.2, 0.5))

M.anim("idle", 4.0, True, {
    "body": {"position": loop_channel(4.0, 8, lambda ph: (0, -0.4 * math.sin(2 * math.pi * ph), 0)),
             "scale": loop_channel(4.0, 8, lambda ph: (1 + 0.015 * math.sin(2 * math.pi * ph), 1 + 0.025 * math.sin(2 * math.pi * ph), 1))},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(1.2, (4, -6, 0)), kf(2.4, (-2, 5, 0)), kf(3.4, (2, 0, 0)), kf(4.0, (0, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(2.6, (0, 0, 0)), kf(2.75, (0, 0, -22)), kf(2.9, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(1.0, (0, 0, 0)), kf(1.15, (0, 0, 22)), kf(1.3, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "tail": {"rotation": loop_channel(4.0, 8, lambda ph: (4 * math.sin(2 * math.pi * ph + 0.5), 7 * math.sin(2 * math.pi * ph + 1), 0))},
    "tail_fin": {"rotation": loop_channel(4.0, 8, lambda ph: (2 * math.sin(2 * math.pi * ph - 0.6), 0, 0))},
})

# the groan: a deep breath (the barrel swells), the head lifts and tips back, the ears go back
M.anim("groan", 1.4, False, {
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (-20, 0, 0)), kf(1.0, (-17, 0, 0)), kf(1.4, (0, 0, 0))],
             "position": [kf(0, (0, 0, 0)), kf(0.35, (0, -1.5, 0)), kf(1.0, (0, -1.2, 0)), kf(1.4, (0, 0, 0))]},
    "body": {"scale": [kf(0, (1, 1, 1)), kf(0.35, (1.05, 1.05, 1)), kf(1.0, (1.04, 1.04, 1)), kf(1.4, (1, 1, 1))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (0, 0, -18)), kf(1.0, (0, 0, -18)), kf(1.4, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (0, 0, 18)), kf(1.0, (0, 0, 18)), kf(1.4, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(0.4, (8, 0, 0)), kf(1.0, (8, 0, 0)), kf(1.4, (0, 0, 0))]},
})

# graze: head down to the grass
M.anim("graze", 2.0, False, {
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.4, (34, 0, 0)), kf(1.6, (34, 0, 0)), kf(2.0, (0, 0, 0))]},
})


if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
