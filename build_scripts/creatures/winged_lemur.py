"""Winged lemur: model, texture and animations (creatures spec 3.2; air spec section 7).

Run: python3 build_scripts/creatures/winged_lemur.py [--uvmap]
Writes WingedLemurModelGeometry.java, WingedLemurAnimations.java and winged_lemur.png.

Look (an original lemur/bat hybrid in the show's style): a big round head with two huge, very
wide leaf-shaped ears, large green eyes in a black face mask, a small black muzzle, a compact
white body with black stripe bands over the back, arms with a fur membrane from the wrist back to
the flank (spread flat when gliding), strong hind legs for leaping and a long tail with black
rings that curls up behind.

The model is built at twice the detail of a vanilla mob (DESIGN units) and drawn at
WingedLemurRenderer.MODEL_SCALE, so the face gets enough texels for readable eyes.
"""

import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, edge_factor  # noqa: E402

M = Model("winged_lemur", "WingedLemur", (128, 192))

# ---------------------------------------------------------------- geometry (units, +y down)
# base space: ground at y = 0, up is negative, the lemur faces -z
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, -12, 0))
M.box("body", (-5, -5, -7), (10, 10, 14), tag="fur")            # core: base y -17..-7
M.box("body", (-6, -3.5, -6), (12, 7, 12), tag="fur")           # wider middle: a round barrel
M.box("body", (-4, -3.5, -7.8), (8, 8, 1), tag="chest")         # fluffy chest bib

# head: big and round, sits high on the front of the body
M.bone("head", "body", pivot=(0, -4, -6))
M.box("head", (-8, -12, -10), (16, 12, 12), tag="fur")           # skull: base y -28..-16
M.box("head", (-9, -9, -9), (18, 7, 10), tag="fur")              # cheeks: rounder middle
M.box("head", (-7, -13, -9), (14, 1, 10), tag="fur")             # crown
M.box("head", (-6, 0, -9), (12, 1, 9), tag="fur")                # chin
M.box("head", (-3, -5, -11.5), (6, 4, 2), tag="muzzle")          # small black muzzle
for side, sx in (("left", 1), ("right", -1)):
    # the big eyes stand a little proud of the face: round (painted), green, black pupils
    M.box("head", (1 if sx > 0 else -7, -10.5, -10.6), (6, 6, 1), tag="eye")
EAR_W, EAR_H = 17, 12
for side, sx in (("left", 1), ("right", -1)):
    n = f"ear_{side}"
    M.bone(n, "head", pivot=(sx * 6.5, -10, -4), rot=(0, sx * -12, sx * -9))
    M.box(n, (0 if sx > 0 else -EAR_W, -7, -1), (EAR_W, EAR_H, 1), tag="ear")

# arms (front legs) with the gliding membrane hanging back from the forearm to the flank
ARM_LEN = 9
WING_H, WING_D = 17, 20
for side, sx in (("left", 1), ("right", -1)):
    n = f"arm_{side}"
    M.bone(n, "body", pivot=(sx * 4.5, 2, -4.5))
    M.box(n, (-1.5, 0, -1.5), (3, ARM_LEN, 3), tag="arm")
    M.box(n, (-1.5, ARM_LEN, -2.5), (3, 1, 4), tag="hand")
    w = f"wing_{side}"
    M.bone(w, n, pivot=(sx * 1.6, 0.5, 1.0))
    M.box(w, (-0.5, 0, 0), (1, WING_H, WING_D), tag="wing")

# Glide pose numbers (degrees / model units). Rotations are added to the bone's rest rotation and applied
# as Rz*Ry*Rx about the pivot, +y down: a limb hanging along +y turns out to the side with z = -90 on the
# left (+x) side, and swings back (+z) with a positive x rotation, forward with a negative one.
GLIDE_PITCH = 8.0                     # the whole animal, nose down (base bone x rotation)
ARM_POSE = (-4.0, 0.0, -90.0)        # horizontal, straight out sideways and a little forward
LEG_POSE = (35.0, 0.0, -100.0)        # out sideways and back, the tip a little above the hip
ARM_REACH, LEG_REACH = 1.7, 1.9      # length scales (the legs are stretched most: a long hind-leg spar)


def _rot(r):
    rx, ry, rz = (math.radians(a) for a in r)
    from creature_model import _rot_x, _rot_y, _rot_z
    return _rot_z(rz) @ _rot_y(ry) @ _rot_x(rx)


def _tip(pivot, rot, length, scale):
    """Body/base-space point at `length` down a limb bone from its pivot, in the glide pose."""
    return np.array(pivot) + _rot(rot) @ np.array([0.0, length * scale, 0.0])


ARM_PIVOT = (4.5, 2.0, -4.5)          # body space
LEG_PIVOT = (4.0, -8.0, 4.0)          # base space
_wrist = _tip(ARM_PIVOT, ARM_POSE, ARM_LEN + 1, ARM_REACH)
_ankle = _tip(LEG_PIVOT, LEG_POSE, 8, LEG_REACH)

# gliding membrane: a flat skin sheet anchored on the BODY flank, shown only when gliding or flapping.
# A quad in the horizontal plane (body space, x absolute): the front edge runs along the outstretched arm to
# the wrist, the outer edge from the wrist to the ankle, the rear edge back along the leg to the hip.
def _scallops(p0, p1, n, dip):
    """Points along p0..p1 (excluding p1) with n shallow scallops: each arc dips toward the body (-x)."""
    out = []
    for k in range(n):
        a = k / n
        out.append((p0[0] + (p1[0] - p0[0]) * a, p0[1] + (p1[1] - p0[1]) * a))
        m = (k + 0.5) / n
        out.append((p0[0] + (p1[0] - p0[0]) * m - dip, p0[1] + (p1[1] - p0[1]) * m))
    return out


_hand = (float(_wrist[0]) + 2.0, float(_wrist[2]) - 1.5)
_wr2 = (float(_wrist[0]) + 1.5, float(_wrist[2]) + 3.0)
_ank = (float(_ankle[0]) + 2.0, float(_ankle[2]) + 1.5)
_tail = (3.0, 15.0)
# front edge along the arm to past the hand tip, the outer edge (two small scallops) to the ankle, the trailing edge
# (three scallops) back to the tail base
MEM_POLY = ([(5.5, -5.5), _hand, _wr2] + _scallops(_wr2, _ank, 2, 1.2)[1:] + _scallops(_ank, _tail, 3, 2.0) + [_tail])
MEM_X0 = 5.0
MEM_W = 25
MEM_Z0 = -12
MEM_D = 31
for side, sx in (("left", 1), ("right", -1)):
    n = f"membrane_{side}"
    M.bone(n, "body", pivot=(sx * MEM_X0, 2.0, 0))
    M.box(n, (0 if sx > 0 else -MEM_W, -0.5, MEM_Z0), (MEM_W, 1, MEM_D), tag="membrane")

# hind legs: big haunches for leaping
for side, sx in (("left", 1), ("right", -1)):
    n = f"leg_{side}"
    M.bone(n, "base", pivot=(sx * 4, -8, 4))
    M.box(n, (-2, -2, -3), (4, 6, 6), tag="fur")                 # thigh
    M.box(n, (-1.5, 4, -1), (3, 3, 3), tag="leg")                # shin
    M.box(n, (-1.5, 7, -3.5), (3, 1, 5), tag="foot")             # long foot

# long ringed tail that curls up behind
TAIL = [  # (bone, parent, pivot, rot, box origin, size)
    ("tail_1", "body", (0, -2, 6.5), (12, 0, 0), (-1.5, -1.5, 0), (3, 3, 9)),
    ("tail_2", "tail_1", (0, 0, 8.5), (24, 0, 0), (-1.5, -1.5, 0), (3, 3, 8)),
    ("tail_3", "tail_2", (0, 0, 7.5), (36, 0, 0), (-1.5, -1.5, 0), (3, 3, 7)),
    ("tail_4", "tail_3", (0, 0, 6.5), (48, 0, 0), (-1, -1, 0), (2, 2, 6)),
]
TAIL_START = {"tail_1": 0.0, "tail_2": 8.5, "tail_3": 16.0, "tail_4": 22.5}
for name, parent, pivot, rot, origin, size in TAIL:
    M.bone(name, parent, pivot=pivot, rot=rot)
    M.box(name, origin, size, tag="tail")

# ---------------------------------------------------------------- texture
FUR = hexc("f7f4ef")
FUR_SHADOW = hexc("d9d3cb")
FUR_BELLY = hexc("ece6dc")
BLACK = hexc("1f1c1f")
STRIPE = hexc("2a2526")
FACE = hexc("221f22")
MUZZLE = hexc("2c2729")
NOSE = hexc("4f3b41")
EYE = hexc("9ad63f")
EYE_DARK = hexc("4f8f1f")
PUPIL = hexc("0c0b0c")
EAR_IN = hexc("e3cfc9")
EAR_IN_DARK = hexc("c9aea8")
MEMBRANE = hexc("e6e0d7")
MEMBRANE_DARK = hexc("c2b9ad")
SKIN_NEAR = hexc("ecdcc2")
SKIN_FAR = hexc("d8c5a8")
SKIN_RIM = hexc("a48e76")
PAW = hexc("5b5154")

_inv = {}


def local(box, p):
    """Entity-space point -> the box's bone space."""
    name = box.bone.name
    if name not in _inv:
        _inv[name] = np.linalg.inv(M.bone_matrix(name))
    return (_inv[name] @ np.array([p[0], p[1], p[2], 1.0]))[:3]


def gy(p):
    return p[1] - 24.0  # base space: 0 = ground, negative = up


def fur(p, n, base=FUR):
    strand = smooth_noise3((p[0] * 1.3, p[1] * 0.3, p[2] * 1.3), 1.6, seed=5)
    c = shade(base, 0.965 + 0.035 * strand)
    h = -gy(p)
    low = max(0.0, min(1.0, (12 - h) / 6.0))
    c = mix(c, FUR_BELLY, 0.5 * low)
    if n[1] > 0.5:
        c = mix(c, FUR_SHADOW, 0.55)
    return c


BACK_STRIPES = [(-3.2, 1.1), (0.4, 1.2), (3.9, 1.1)]  # (entity z centre, half width)


def back_stripe(p):
    """Black bands across the back (strongest on top, fading down the flanks)."""
    y = gy(p)
    if y > -12.5:
        return 0.0
    for zc, hw in BACK_STRIPES:
        # the bands bow forward a little at the spine, like a chevron
        z = p[2] + 0.06 * abs(p[0]) ** 1.6
        if abs(z - zc) <= hw:
            fade = min(1.0, (-12.5 - y) / 1.5)
            return fade
    return 0.0


def mask(p):
    """The black face: an oval mask over the eyes and muzzle on the front of the head."""
    dx = p[0] / 7.8
    dy = (gy(p) + 21.0) / 5.3
    return dx * dx + dy * dy <= 1.0


def poly_info(x, z):
    """(inside, distance to the nearest OUTER edge, nearest edge is the body-side one) for MEM_POLY."""
    pts = MEM_POLY
    inside = False
    best, best_root = 1e9, False
    for i in range(len(pts)):
        (x1, z1), (x2, z2) = pts[i], pts[(i + 1) % len(pts)]
        if (z1 > z) != (z2 > z) and x < (x2 - x1) * (z - z1) / (z2 - z1) + x1:
            inside = not inside
        dx, dz = x2 - x1, z2 - z1
        k = max(0.0, min(1.0, ((x - x1) * dx + (z - z1) * dz) / (dx * dx + dz * dz)))
        d = math.hypot(x - (x1 + k * dx), z - (z1 + k * dz))
        if d < best:
            best, best_root = d, (i == len(pts) - 1)
    return inside, best, best_root


def painter(p, n, box, face, s, t):
    tag = box.tag
    w, h, d = box.size
    if tag in ("fur", "chest", "leg"):
        c = fur(p, n)
        bone = box.bone.name
        if bone == "body":
            k = back_stripe(p)
            if k > 0:
                c = mix(c, STRIPE, k)
        if bone == "head":
            front = n[2] < -0.5
            # the mask wraps a little onto the sides of the face
            if (front or (abs(n[0]) > 0.5 and p[2] < -14.5)) and mask(p):
                c = mix(FACE, hexc("2e2a2d"), 0.3 * smooth_noise3(p, 2.0, seed=9))
        if bone.startswith("leg") and tag == "leg":
            c = shade(c, 0.95)
        if tag == "chest":
            c = mix(c, hexc("fffdf8"), 0.5)
            if face in ("north",) and t > 0.85:
                c = shade(c, 0.93)
        return c + (255,)
    if tag == "eye":
        if face != "north":
            return FACE + (255,)
        lx = (s - 0.5) * w  # -3..3
        ly = (t - 0.5) * h
        r = math.hypot(lx, ly)
        if r > 3.05:
            return (0, 0, 0, 0)
        if r > 2.45:
            return FACE + (255,)
        c = mix(EYE, EYE_DARK, max(0.0, (ly + 0.3) / 2.4) * 0.8)
        if (lx / 1.3) ** 2 + (ly / 1.65) ** 2 <= 1.0:
            c = PUPIL
        if math.hypot(lx + 0.95, ly + 1.0) <= 0.75:
            c = hexc("ffffff")
        return c + (255,)
    if tag == "muzzle":
        c = mix(MUZZLE, BLACK, 0.3 * t)
        if face in ("north", "top"):
            lx = (s - 0.5) * w
            if face == "north" and t < 0.45 and abs(lx) < 1.6:
                c = NOSE
            if face == "top" and t > 0.55 and abs(lx) < 1.6:
                c = NOSE
        return c + (255,)
    if tag == "ear":
        lp = local(box, p)
        u = abs(lp[0]) / EAR_W                # 0 at the root .. 1 at the tip
        yc = -1.0 - 2.6 * u                   # the ear's midline rises toward the tip
        hh = 5.9 * max(0.0, 1 - u ** 1.7) ** 0.75
        dy = lp[1] - yc
        if abs(dy) > hh or u > 0.995:
            return (0, 0, 0, 0)
        edge = hh - abs(dy)
        if face == "north":  # the inner ear faces forward
            c = EAR_IN if edge > 1.2 and u < 0.9 else FUR
            if edge > 1.2 and u < 0.9:
                c = mix(EAR_IN, EAR_IN_DARK, 0.6 * (1 - u) * max(0.0, 1 - abs(dy) / max(hh, 0.1)))
            return c + (255,)
        c = fur(p, n)
        if face in ("top", "bottom", "west", "east"):
            c = shade(c, 0.94)
        return c + (255,)
    if tag == "arm":
        c = fur(p, n)
        lp = local(box, p)
        if 3.0 <= lp[1] <= 4.6:     # a black band on the forearm
            c = STRIPE
        return c + (255,)
    if tag == "hand":
        return mix(PAW, BLACK, 0.3 * (1 - t)) + (255,) if face == "bottom" else shade(fur(p, n), 0.92) + (255,)
    if tag == "foot":
        if face == "bottom":
            return PAW + (255,)
        return shade(fur(p, n), 0.93) + (255,)
    if tag == "wing":
        lp = local(box, p)
        a = max(0.0, lp[1]) / WING_H     # down the arm (0 at the shoulder)
        b = max(0.0, lp[2]) / WING_D    # back toward the flank / ankle
        if a ** 3 + b ** 3 > 1.0:
            return (0, 0, 0, 0)
        # a clear membrane: pale warm cream, translucent (the renderer draws the model translucent)
        c = mix(MEMBRANE, MEMBRANE_DARK, 0.15 + 0.35 * b)
        alpha = 155
        # a black band along the membrane's leading edge, near the arm
        if lp[2] < 1.4:
            c = STRIPE
            alpha = 255
        # a darker trailing rim
        if a ** 3 + b ** 3 > 0.8:
            c = mix(c, MEMBRANE_DARK, 0.7)
            alpha = 200
        if face in ("west", "east"):
            # the flat faces of the sheet: thin veins from the wrist fanning back
            if abs(((lp[1] * 0.6 + lp[2] * 1.2) % 4.0) - 2.0) < 0.28:
                c = shade(c, 0.85)
                alpha = 190
        return c + (alpha,)
    if tag == "membrane":
        lp = local(box, p)
        x = MEM_X0 + abs(lp[0])
        z = lp[2]
        inside, dist, root = poly_info(x, z)
        if not inside:
            return (0, 0, 0, 0)
        u = abs(lp[0]) / MEM_W
        c = mix(SKIN_NEAR, SKIN_FAR, min(1.0, u * 1.1))
        # faint veins fanning from the shoulder toward the outer edge
        ang = math.atan2(z + 5.5, max(0.1, x - MEM_X0))
        if abs(((ang * 7.0) % 1.0) - 0.5) < 0.07 and u > 0.1:
            c = shade(c, 0.86)
        alpha = 232
        if not root and dist < 1.3:
            c = SKIN_RIM
            alpha = 245
        return c + (alpha,)
    if tag == "tail":
        c = fur(p, n)
        lp = local(box, p)
        along = TAIL_START[box.bone.name] + lp[2]
        if along > 2.0 and (along - 2.0) % 4.6 < 2.0:
            c = STRIPE
        if along > 27.0:
            c = STRIPE  # a black tip
        return c + (255,)
    return (255, 0, 255, 255)


# ---------------------------------------------------------------- animations
def kf(t, v, i="catmullrom"):
    return (t, v, i)


def loop_channel(length, n, fn, interp="catmullrom"):
    out = []
    for k in range(n + 1):
        ph = k / n
        out.append(kf(round(length * ph, 4), fn(ph % 1.0), interp))
    return out


def const(length, v):
    return [kf(0, v), kf(length, v)]


SIN = lambda ph, k=1, o=0.0: math.sin(2 * math.pi * (k * ph + o))  # noqa: E731

# idle: breathing, ear twitches, a slow tail curl and a curious head tilt
M.anim("idle", 4.0, True, {
    "body": {"scale": loop_channel(4.0, 8, lambda ph: (1 + 0.02 * SIN(ph, 2), 1 + 0.03 * SIN(ph, 2), 1))},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(1.4, (0, 0, 0)), kf(1.7, (-4, 6, 12)), kf(2.6, (-4, 6, 12)),
                          kf(2.9, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.8, (0, 0, 0)), kf(0.88, (0, -10, -22)), kf(0.96, (0, 0, 0)),
                              kf(1.04, (0, -10, -18)), kf(1.14, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(3.0, (0, 0, 0)), kf(3.08, (0, 10, 22)), kf(3.18, (0, 0, 0)),
                               kf(4.0, (0, 0, 0))]},
    "tail_1": {"rotation": loop_channel(4.0, 8, lambda ph: (4 * SIN(ph), 8 * SIN(ph, 1, 0.25), 0))},
    "tail_2": {"rotation": loop_channel(4.0, 8, lambda ph: (8 * SIN(ph, 1, -0.1), 0, 0))},
    "tail_3": {"rotation": loop_channel(4.0, 8, lambda ph: (12 * SIN(ph, 1, -0.2), 0, 0))},
    "tail_4": {"rotation": loop_channel(4.0, 8, lambda ph: (16 * SIN(ph, 1, -0.3), 0, 0))},
})


def hop(length):
    """A bounding hop: hind legs push together, arms reach and land, the body arcs."""
    ch = {
        "base": {"position": loop_channel(length, 8, lambda ph: (0, 2.5 * max(0.0, SIN(ph)), 0))},
        "body": {"rotation": loop_channel(length, 8, lambda ph: (-8 * SIN(ph, 1, 0.1), 0, 0))},
        "head": {"rotation": loop_channel(length, 8, lambda ph: (7 * SIN(ph, 1, 0.1), 0, 0))},
        "tail_1": {"rotation": loop_channel(length, 8, lambda ph: (-10 * SIN(ph, 1, 0.3), 0, 0))},
        "tail_2": {"rotation": loop_channel(length, 8, lambda ph: (-8 * SIN(ph, 1, 0.4), 0, 0))},
        "ear_left": {"rotation": loop_channel(length, 8, lambda ph: (0, 0, 8 * SIN(ph, 1, 0.35)))},
        "ear_right": {"rotation": loop_channel(length, 8, lambda ph: (0, 0, -8 * SIN(ph, 1, 0.35)))},
    }
    for side in ("left", "right"):
        ch[f"leg_{side}"] = {"rotation": loop_channel(length, 8, lambda ph: (38 * SIN(ph, 1, 0.0), 0, 0))}
        ch[f"arm_{side}"] = {"rotation": loop_channel(length, 8, lambda ph: (-40 * SIN(ph, 1, 0.3), 0, 0))}
    return ch


M.anim("walk", 0.5, True, hop(0.5))


def spread(sx):
    """Arm, membrane and leg rotations of the open glide pose for one side."""
    return {
        f"arm_{sx[0]}": (ARM_POSE[0], 0, ARM_POSE[2] * sx[1]),
        f"wing_{sx[0]}": (0, 0, 0),
        f"leg_{sx[0]}": (LEG_POSE[0], 0, LEG_POSE[2] * sx[1]),
    }


SIDES = (("left", 1), ("right", -1))

GLIDE = {}
for side in SIDES:
    for bone, rot in spread(side).items():
        GLIDE[bone] = rot
glide_ch = {bone: {"rotation": loop_channel(1.6, 8, lambda ph, r=rot, b=bone: (
    r[0] + (3 * SIN(ph) if b.startswith("arm") else 0), r[1],
    r[2] + (3 * SIN(ph, 1, 0.2) * (1 if "left" in b else -1) if b.startswith("arm") else 0)))}
    for bone, rot in GLIDE.items()}
for side, sx in SIDES:
    # the limbs are stretched in the glide so the skin spans about 3x the body width
    glide_ch[f"arm_{side}"]["scale"] = const(1.6, (1, ARM_REACH, 1))
    glide_ch[f"leg_{side}"]["scale"] = const(1.6, (1, LEG_REACH, 1))
    glide_ch[f"membrane_{side}"] = {"rotation": loop_channel(1.6, 8, lambda ph, k=sx: (0, 0, 1.5 * SIN(ph, 1, 0.2) * k))}
# the whole animal is a near-level kite, nose a little down; the tail trails straight back
glide_ch["base"] = {"rotation": const(1.6, (GLIDE_PITCH, 0, 0))}
glide_ch["body"] = {"rotation": loop_channel(1.6, 8, lambda ph: (0, 0, 3 * SIN(ph)))}
glide_ch["head"] = {"rotation": const(1.6, (-10, 0, 0))}
glide_ch["ear_left"] = {"rotation": const(1.6, (0, -22, 10))}
glide_ch["ear_right"] = {"rotation": const(1.6, (0, 22, -10))}
glide_ch["tail_1"] = {"rotation": loop_channel(1.6, 8, lambda ph: (-20, 6 * SIN(ph), 0))}
glide_ch["tail_2"] = {"rotation": loop_channel(1.6, 8, lambda ph: (-24, 5 * SIN(ph, 1, -0.15), 0))}
glide_ch["tail_3"] = {"rotation": loop_channel(1.6, 8, lambda ph: (-34, 5 * SIN(ph, 1, -0.3), 0))}
glide_ch["tail_4"] = {"rotation": loop_channel(1.6, 8, lambda ph: (-44, 4 * SIN(ph, 1, -0.45), 0))}
M.anim("glide", 1.6, True, glide_ch)

# flap: two quick strong beats of the spread arms (one-shot, absolute: replaces the glide pose)
flap_ch = {}
AZ = ARM_POSE[2]
FLAP_T = (0.0, 0.1, 0.22, 0.34, 0.46, 0.6)
FLAP_AZ = (AZ, AZ + 42, AZ - 30, AZ + 42, AZ - 30, AZ)   # down-stroke toward the belly, up-stroke above the back
for side, sx in SIDES:
    flap_ch[f"arm_{side}"] = {
        "rotation": [kf(t, (ARM_POSE[0], 0, az * sx)) for t, az in zip(FLAP_T, FLAP_AZ)],
        "scale": const(0.6, (1, ARM_REACH, 1))}
    flap_ch[f"leg_{side}"] = {"rotation": const(0.6, (LEG_POSE[0], 0, LEG_POSE[2] * sx)),
                              "scale": const(0.6, (1, LEG_REACH, 1))}
    # the skin follows the beat at half the arm's swing
    flap_ch[f"membrane_{side}"] = {"rotation": [kf(t, (0, 0, (az - AZ) * sx * 0.5)) for t, az in zip(FLAP_T, FLAP_AZ)]}
flap_ch["base"] = {"rotation": const(0.6, (GLIDE_PITCH, 0, 0))}
flap_ch["body"] = {"position": [kf(0, (0, 0, 0)), kf(0.22, (0, 1.2, 0)), kf(0.34, (0, 0, 0)), kf(0.46, (0, 1.2, 0)),
                                kf(0.6, (0, 0, 0))]}
flap_ch["head"] = {"rotation": const(0.6, (-10, 0, 0))}
flap_ch["tail_1"] = {"rotation": const(0.6, (-20, 0, 0))}
flap_ch["tail_2"] = {"rotation": const(0.6, (-24, 0, 0))}
flap_ch["tail_3"] = {"rotation": const(0.6, (-34, 0, 0))}
flap_ch["tail_4"] = {"rotation": const(0.6, (-44, 0, 0))}
M.anim("flap", 0.6, False, flap_ch)

# sit: up on the haunches, paws together, the tail wrapped around to the front
M.anim("sit", 3.0, True, {
    "body": {"rotation": const(3.0, (-38, 0, 0)), "position": const(3.0, (0, -2.0, 1.5)),
             "scale": loop_channel(3.0, 6, lambda ph: (1 + 0.02 * SIN(ph), 1 + 0.03 * SIN(ph), 1))},
    "head": {"rotation": loop_channel(3.0, 6, lambda ph: (34, 4 * SIN(ph), 0))},
    "arm_left": {"rotation": const(3.0, (18, 0, 14))},
    "arm_right": {"rotation": const(3.0, (18, 0, -14))},
    "leg_left": {"rotation": const(3.0, (-55, 0, -12)), "position": const(3.0, (0, -1.0, -1.0))},
    "leg_right": {"rotation": const(3.0, (-55, 0, 12)), "position": const(3.0, (0, -1.0, -1.0))},
    "tail_1": {"rotation": const(3.0, (-30, 30, 0))},
    "tail_2": {"rotation": loop_channel(3.0, 6, lambda ph: (-30, 35 + 5 * SIN(ph), 0))},
    "tail_3": {"rotation": const(3.0, (-36, 30, 0))},
    "tail_4": {"rotation": loop_channel(3.0, 6, lambda ph: (-40, 30 + 10 * SIN(ph, 1, 0.3), 0))},
})

# shoulder perch: crouched low, hind feet tucked, paws gripping, the tail hanging down the back
M.anim("shoulder", 3.0, True, {
    "body": {"position": const(3.0, (0, -1.0, 0)),
             "scale": loop_channel(3.0, 6, lambda ph: (1 + 0.02 * SIN(ph), 1 + 0.03 * SIN(ph), 1))},
    "head": {"rotation": loop_channel(3.0, 6, lambda ph: (-4, 10 * SIN(ph), 3 * SIN(ph, 1, 0.25)))},
    "arm_left": {"rotation": const(3.0, (-24, 0, 6))},
    "arm_right": {"rotation": const(3.0, (-24, 0, -6))},
    "leg_left": {"rotation": const(3.0, (-30, 0, -10)), "position": const(3.0, (0, 1.0, 0))},
    "leg_right": {"rotation": const(3.0, (-30, 0, 10)), "position": const(3.0, (0, 1.0, 0))},
    "ear_left": {"rotation": loop_channel(3.0, 6, lambda ph: (0, 0, 10 + 3 * SIN(ph)))},
    "ear_right": {"rotation": loop_channel(3.0, 6, lambda ph: (0, 0, -10 - 3 * SIN(ph)))},
    "tail_1": {"rotation": loop_channel(3.0, 6, lambda ph: (-62, 0, 8 * SIN(ph)))},
    "tail_2": {"rotation": loop_channel(3.0, 6, lambda ph: (-28, 0, 6 * SIN(ph, 1, -0.15)))},
    "tail_3": {"rotation": loop_channel(3.0, 6, lambda ph: (-28, 0, 6 * SIN(ph, 1, -0.3)))},
    "tail_4": {"rotation": loop_channel(3.0, 6, lambda ph: (-30, 0, 6 * SIN(ph, 1, -0.45)))},
})

# eat: paws up to the mouth, quick nibbles, ears twitching
M.anim("eat", 1.4, False, {
    "arm_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.25, (-72, -20, 10)), kf(1.15, (-72, -20, 10)), kf(1.4, (0, 0, 0))]},
    "arm_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.25, (-72, 20, -10)), kf(1.15, (-72, 20, -10)), kf(1.4, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.25, (16, 0, 0)), kf(0.4, (8, 0, 0)), kf(0.55, (16, 0, 0)),
                          kf(0.7, (8, 0, 0)), kf(0.85, (16, 0, 0)), kf(1.0, (8, 0, 0)), kf(1.15, (14, 0, 0)),
                          kf(1.4, (0, 0, 0))]},
    "body": {"rotation": [kf(0, (0, 0, 0)), kf(0.25, (-12, 0, 0)), kf(1.15, (-12, 0, 0)), kf(1.4, (0, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.5, (0, 0, -12)), kf(0.6, (0, 0, 0)), kf(0.9, (0, 0, -12)),
                              kf(1.0, (0, 0, 0)), kf(1.4, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.55, (0, 0, 12)), kf(0.65, (0, 0, 0)), kf(0.95, (0, 0, 12)),
                               kf(1.05, (0, 0, 0)), kf(1.4, (0, 0, 0))]},
})


if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
