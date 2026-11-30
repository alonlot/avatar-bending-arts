"""Badgermole: model, texture and animations (creatures spec 3.3; earth spec "Badgermole").

Run: python3 build_scripts/creatures/badgermole.py
Writes BadgermoleModelGeometry.java, BadgermoleAnimations.java and badgermole.png.

Look: an enormous, blind, hunched burrower. A huge rounded brown body (stacked superellipse slabs
like the flying bison), a low wedge head with a long tapering snout and a pink nose, a white
mask-like face with no visible eyes, one white stripe between two black ones from the nose over
the head and down the whole back, a paler belly, short massive forelegs with huge ivory digging
claws, short hind legs, a stubby tail.
"""

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, hash_noise, edge_factor  # noqa: E402

M = Model("badgermole", "Badgermole", (512, 256))

# ---------------------------------------------------------------- geometry (units, +y down)
BODY_CY, BODY_HH, BODY_HW, BODY_HL = -15.5, 13.5, 20.0, 26.0   # base space (ground y = 0)
M.bone("base", None, pivot=(0, 24, 0))
# The body hangs from a hip pivot over the hind legs, so rearing up lifts the front on the hips.
HIP = (0.0, -8.0, 17.0)
M.bone("hips", "base", pivot=HIP)
M.bone("body", "hips", pivot=(0, BODY_CY - HIP[1], -HIP[2]))


def superellipse(t, k=2.5):
    return (1 - min(1.0, abs(t)) ** k) ** (1 / k)


SLABS = 7
for i in range(SLABS):
    h = 2 * BODY_HH / SLABS
    y0 = -BODY_HH + i * h
    t = (y0 + h / 2) / BODY_HH
    f = superellipse(t)
    w = round(2 * BODY_HW * f)
    d = round(2 * BODY_HL * f)
    # a hunched badger back: the upper slabs sit a little forward (shoulder hump), the lower back
    zc = -3.0 * max(0.0, -t)
    M.box("body", (-w / 2, y0, -d / 2 + zc), (w, h, d), tag="fur")

# head: low and forward, a broad skull narrowing into a long snout
M.bone("head", "body", pivot=(0, 5, -BODY_HL + 4), rot=(10, 0, 0))
M.box("head", (-12, -11, -15), (24, 18, 16), tag="head")         # skull
M.box("head", (-14, -5, -13), (28, 11, 11), tag="head")          # broad cheeks
M.box("head", (-8.5, -7, -23), (17, 13, 10), tag="snout")        # snout base
M.box("head", (-5.5, -4, -29), (11, 9, 6), tag="snout")          # snout tip
M.box("head", (-3.5, -2.5, -31), (7, 5, 2), tag="nose")          # pink nose pad
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"ear_{side}", "head", pivot=(sx * 11, -10, -5))
    M.box(f"ear_{side}", (-1.5, -2, -1.5), (3, 2, 3), tag="ear")

# forelegs: short, massive, with spade paws and three huge ivory claws each (children of the body,
# so they rise when it rears up)
FRONT_Z = -14.0
for side, sx in (("left", 1), ("right", -1)):
    n = f"arm_{side}"
    M.bone(n, "body", pivot=(sx * 15.0, 5.5, FRONT_Z))          # base y = -10
    M.box(n, (-6.5, -4, -6.5), (13, 12, 13), tag="leg")
    M.bone(f"paw_{side}", n, pivot=(0, 7, 0))
    M.box(f"paw_{side}", (-7.5, 0, -8), (15, 3, 14), tag="paw")
    for k, cx in enumerate((-6.5, -1.5, 3.5)):
        M.box(f"paw_{side}", (cx, 0.0, -17), (3, 2.5, 10), tag="claw")
        M.box(f"paw_{side}", (cx + 0.5, 2.0, -18), (2, 1, 4), tag="claw_tip")

# hind legs: shorter and set wide under the haunches
for side, sx in (("left", 1), ("right", -1)):
    n = f"leg_{side}"
    M.bone(n, "base", pivot=(sx * 14.0, -7, 15))
    M.box(n, (-5.5, -3, -5.5), (11, 8, 12), tag="leg")
    M.box(n, (-6, 4, -7), (12, 3, 13), tag="paw")
    for cx in (-4.5, -1.0, 2.5):
        M.box(n, (cx, 5, -11), (2, 2, 4), tag="claw")

# stubby tail
M.bone("tail", "body", pivot=(0, -4, BODY_HL - 2), rot=(-25, 0, 0))
M.box("tail", (-3.5, -3, 0), (7, 6, 8), tag="tail")

# saddle (hidden unless saddled): a leather pad over the hump with a low rim and side flaps
TOP = -BODY_HH
M.bone("saddle", "body", pivot=(0, TOP - 1, -3))
M.box("saddle", (-13, -2, -11), (26, 2, 22), tag="saddle")
M.box("saddle", (-13, -4, -11), (26, 2, 2), tag="saddle_rim")
M.box("saddle", (-13, -4, 9), (26, 2, 2), tag="saddle_rim")
M.box("saddle", (-16, 0, -8), (1, 12, 16), tag="saddle_flap")
M.box("saddle", (15, 0, -8), (1, 12, 16), tag="saddle_flap")

# ---------------------------------------------------------------- texture
FUR = hexc("7b5433")
FUR_DARK = hexc("5c3d24")
FUR_LIGHT = hexc("9a6e45")
BELLY = hexc("b08a63")
WHITE = hexc("f2ede2")
BLACK = hexc("231a15")
NOSE = hexc("e09a9a")
NOSE_DARK = hexc("b86e72")
CLAW = hexc("ece2c6")
CLAW_DARK = hexc("b9a682")
PAW = hexc("3b2a1e")
LEATHER = hexc("6e4325")
LEATHER_DARK = hexc("4a2b16")
BRASS = hexc("c9a24a")

HEAD_PIVOT_Z = -BODY_HL + 3          # body space
NOSE_Z = None  # filled after the bone matrices are known


def gy(p):
    return p[1] - 24.0  # base-space height: 0 = ground, negative = up


def fur_colour(p, n):
    strand = smooth_noise3((p[0] * 1.3, p[1] * 0.3, p[2] * 1.3), 1.6, seed=5)
    clump = smooth_noise3(p, 5.0, seed=9)
    c = mix(FUR_DARK, FUR_LIGHT, 0.35 + 0.35 * strand + 0.3 * clump)
    h = -gy(p)
    low = max(0.0, min(1.0, (14 - h) / 10.0))
    c = mix(c, BELLY, 0.55 * low)
    if n[1] > 0.5:
        c = shade(c, 0.8)
    return c


def stripe_colour(p, n, base):
    """The dorsal pattern: one white stripe between two black ones, nose to tail, on up-facing fur."""
    if n[1] > -0.3:
        return base
    ax = abs(p[0])
    wobble = 0.35 * (smooth_noise3((0, 0, p[2]), 3.0, seed=17) - 0.5)
    if ax <= 2.6 + wobble:
        return mix(WHITE, hexc("ddd5c6"), 0.3 * smooth_noise3(p, 2.0, seed=19))
    if ax <= 6.4 + wobble:
        return mix(BLACK, hexc("3a2c22"), 0.4 * smooth_noise3(p, 2.0, seed=23))
    if ax <= 7.2 + wobble:
        return mix(BLACK, base, 0.5)
    return base


def painter(p, n, box, face, s, t):
    tag = box.tag
    w, h, d = box.size
    bone = box.bone.name
    if tag == "fur":
        c = fur_colour(p, n)
        if bone == "body" and face == "top" and box.origin[1] > -BODY_HH + 0.1:
            c = shade(c, 0.86)   # a lower slab's ledge: tone it to the flank so the body reads round
        c = stripe_colour(p, n, c)
        return c + (255,)
    if tag in ("head", "snout"):
        c = fur_colour(p, n)
        ax = abs(p[0])
        # the white mask: broad pale patches over the sides of the face where eyes would be, and a
        # pale muzzle; the dark crown band (black stripes) runs between them to the snout
        if tag == "snout":
            c = mix(hexc("a57a52"), hexc("8a6240"), 0.5 * smooth_noise3(p, 2.0, seed=29))
            if n[1] > 0.5:
                c = mix(c, hexc("6e4c32"), 0.5)
        else:
            # the white mask: a broad pale patch over each side of the face, where eyes would be
            yb = gy(p)
            if face in ("west", "east") or (face == "north" and ax > 6.0):
                if -19.5 < yb < -8.0:
                    c = mix(WHITE, hexc("e8e0d0"), 0.3 * smooth_noise3(p, 2.0, seed=31))
        if face == "top" or n[1] < -0.3:
            c = stripe_colour(p, n, c)
        elif face == "north" and tag == "head":
            # the stripes run down the forehead to the snout
            yb = gy(p)
            if yb < -14.0:
                if ax <= 2.6:
                    c = WHITE
                elif ax <= 5.6:
                    c = BLACK
        return c + (255,)
    if tag == "nose":
        c = mix(NOSE, NOSE_DARK, 0.4 * t)
        if face == "north":
            for nx in (-1.5, 1.5):
                if ((p[0] - nx) / 0.9) ** 2 + ((t - 0.55) / 0.3) ** 2 <= 1.0:
                    c = hexc("6b3a3c")
        return c + (255,)
    if tag == "ear":
        return shade(fur_colour(p, n), 0.85) + (255,)
    if tag == "leg":
        c = shade(fur_colour(p, n), 0.9)
        yb = gy(p)
        if yb > -6:
            c = mix(c, PAW, 0.55 * min(1.0, (yb + 6) / 4))
        return c + (255,)
    if tag == "paw":
        c = mix(PAW, hexc("4f3a2a"), 0.4 * smooth_noise3(p, 2.0, seed=37))
        if face == "bottom":
            c = shade(c, 0.7)
        return c + (255,)
    if tag in ("claw", "claw_tip"):
        k = t if face in ("west", "east", "north", "south") else 0.3
        c = mix(CLAW, CLAW_DARK, 0.15 + 0.45 * k)
        if face == "top":
            # darker at the root, near-white at the point
            c = mix(CLAW_DARK, CLAW, t)
        return c + (255,)
    if tag == "tail":
        c = fur_colour(p, n)
        if n[1] < -0.3 or face == "south":
            ax = abs(p[0])
            if ax <= 1.6:
                c = WHITE
            elif ax <= 3.2:
                c = BLACK
        return c + (255,)
    if tag == "saddle":
        c = mix(LEATHER, LEATHER_DARK, 0.3 * smooth_noise3(p, 4.0, seed=41))
        if face == "top" and edge_factor(s, t, w, d, 1.5) > 0.1:
            c = LEATHER_DARK
        return c + (255,)
    if tag == "saddle_rim":
        c = LEATHER_DARK
        if face == "top":
            c = BRASS
        return c + (255,)
    if tag == "saddle_flap":
        c = mix(LEATHER, LEATHER_DARK, 0.25 + 0.2 * t)
        if face in ("west", "east") and edge_factor(s, t, d, h, 1.2) > 0.2:
            c = BRASS
        return c + (255,)
    return (255, 0, 255, 255)


# ---------------------------------------------------------------- animations
ARMS = ["arm_left", "arm_right"]
LEGS = ["leg_left", "leg_right"]


def kf(t, v, i="catmullrom"):
    return (t, v, i)


def loop_channel(length, n, fn, interp="catmullrom"):
    out = []
    for k in range(n + 1):
        ph = k / n
        out.append(kf(round(length * ph, 4), fn(ph % 1.0), interp))
    return out


def sin(ph, o=0.0, mult=1.0):
    return math.sin(2 * math.pi * (ph * mult + o))


# walk: a heavy diagonal gait (front left with hind right), the body rolling side to side
WALK = 1.4
M.anim("walk", WALK, True, {
    "arm_left": {"rotation": loop_channel(WALK, 8, lambda ph: (26 * sin(ph), 0, 0)),
                 "position": loop_channel(WALK, 8, lambda ph: (0, max(0.0, 1.5 * math.cos(2 * math.pi * ph)), 0))},
    "arm_right": {"rotation": loop_channel(WALK, 8, lambda ph: (26 * sin(ph, 0.5), 0, 0)),
                  "position": loop_channel(WALK, 8, lambda ph: (0, max(0.0, 1.5 * math.cos(2 * math.pi * (ph + 0.5))), 0))},
    "leg_left": {"rotation": loop_channel(WALK, 8, lambda ph: (22 * sin(ph, 0.5), 0, 0))},
    "leg_right": {"rotation": loop_channel(WALK, 8, lambda ph: (22 * sin(ph), 0, 0))},
    "body": {"rotation": loop_channel(WALK, 8, lambda ph: (0, 1.5 * sin(ph), 2.5 * sin(ph))),
             "position": loop_channel(WALK, 8, lambda ph: (0, 0.6 * sin(ph, 0.25, 2), 0))},
    "head": {"rotation": loop_channel(WALK, 8, lambda ph: (3 * sin(ph, 0.1, 2), -4 * sin(ph), 0))},
    "tail": {"rotation": loop_channel(WALK, 8, lambda ph: (0, 10 * sin(ph), 0))},
})

# idle: breathing, the snout sniffing in short bursts, the head swaying to listen
M.anim("idle", 4.0, True, {
    "body": {"scale": loop_channel(4.0, 8, lambda ph: (1 + 0.012 * sin(ph), 1 + 0.02 * sin(ph), 1))},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.6, (4, -10, 0)), kf(0.75, (1, -10, 0)), kf(0.9, (4, -10, 0)),
                          kf(1.05, (1, -10, 0)), kf(1.2, (4, -10, 0)), kf(2.0, (0, 8, 0)), kf(2.6, (5, 12, -3)),
                          kf(2.75, (2, 12, -3)), kf(2.9, (5, 12, -3)), kf(3.05, (2, 12, -3)), kf(4.0, (0, 0, 0))]},
    "tail": {"rotation": loop_channel(4.0, 4, lambda ph: (0, 6 * sin(ph), 0))},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(1.9, (0, 0, 0)), kf(2.0, (-20, 0, 0)), kf(2.1, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.5, (0, 0, 0)), kf(0.6, (-20, 0, 0)), kf(0.7, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
})

# sniff: head low toward the still player, quick snout twitches
M.anim("sniff", 1.0, True, {
    "head": {"rotation": loop_channel(1.0, 8, lambda ph: (14 + 3.5 * sin(ph, 0, 4), 3 * sin(ph), 0))},
    "body": {"rotation": loop_channel(1.0, 4, lambda ph: (3, 0, 0))},
})

# dig: the forelegs alternate big scooping strokes, head tucked, body pitched into the face
DIG = 0.8
M.anim("dig", DIG, True, {
    "arm_left": {"rotation": loop_channel(DIG, 8, lambda ph: (-55 + 55 * sin(ph), 0, -6))},
    "arm_right": {"rotation": loop_channel(DIG, 8, lambda ph: (-55 + 55 * sin(ph, 0.5), 0, 6))},
    "paw_left": {"rotation": loop_channel(DIG, 8, lambda ph: (25 * sin(ph, 0.15), 0, 0))},
    "paw_right": {"rotation": loop_channel(DIG, 8, lambda ph: (25 * sin(ph, 0.65), 0, 0))},
    "hips": {"rotation": loop_channel(DIG, 8, lambda ph: (2 + 1.5 * sin(ph, 0, 2), 0, 0))},
    "body": {"rotation": loop_channel(DIG, 8, lambda ph: (0, 0, 3 * sin(ph)))},
    "head": {"rotation": loop_channel(DIG, 8, lambda ph: (16 + 3 * sin(ph, 0, 2), 5 * sin(ph), 0))},
    "tail": {"rotation": loop_channel(DIG, 4, lambda ph: (-15, 0, 0))},
})

# warn: rear up on the hips, forelegs raised with the claws spread, head up, then drop with a stomp
M.anim("warn", 1.6, False, {
    "hips": {"rotation": [kf(0, (0, 0, 0)), kf(0.45, (-34, 0, 0)), kf(1.05, (-36, 0, 0)), kf(1.3, (4, 0, 0), "linear"),
                          kf(1.6, (0, 0, 0))]},
    "arm_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.45, (-95, 0, -18)), kf(0.75, (-80, 0, -24)), kf(1.05, (-95, 0, -18)),
                              kf(1.3, (10, 0, 0), "linear"), kf(1.6, (0, 0, 0))]},
    "arm_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.45, (-95, 0, 18)), kf(0.75, (-80, 0, 24)), kf(1.05, (-95, 0, 18)),
                               kf(1.3, (10, 0, 0), "linear"), kf(1.6, (0, 0, 0))]},
    "paw_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.45, (-30, 0, 0)), kf(1.05, (-30, 0, 0)), kf(1.6, (0, 0, 0))]},
    "paw_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.45, (-30, 0, 0)), kf(1.05, (-30, 0, 0)), kf(1.6, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.45, (8, 0, 0)), kf(0.7, (2, -8, 0)), kf(0.9, (2, 8, 0)), kf(1.05, (8, 0, 0)),
                          kf(1.35, (18, 0, 0)), kf(1.6, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(0.45, (30, 0, 0)), kf(1.05, (30, 0, 0)), kf(1.6, (0, 0, 0))]},
})

# swipe: a lunge and one huge raking stroke of the right claws
M.anim("swipe", 0.75, False, {
    "hips": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (-12, 0, 0)), kf(0.4, (5, 0, 0), "linear"), kf(0.75, (0, 0, 0))]},
    "body": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (0, 10, -4)), kf(0.4, (0, -12, 5), "linear"), kf(0.75, (0, 0, 0))]},
    "arm_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (-110, 0, 20)), kf(0.38, (25, 0, -8), "linear"), kf(0.75, (0, 0, 0))]},
    "paw_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (-35, 0, 0)), kf(0.38, (20, 0, 0), "linear"), kf(0.75, (0, 0, 0))]},
    "arm_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (-20, 0, 0)), kf(0.75, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (-6, -10, 0)), kf(0.4, (10, 12, 0)), kf(0.75, (0, 0, 0))]},
})

# tranquil: the slow contented sway of a badgermole listening to music
TQ = 3.2
M.anim("tranquil", TQ, True, {
    "body": {"rotation": loop_channel(TQ, 8, lambda ph: (0, 4 * sin(ph), 6 * sin(ph)))},
    "hips": {"rotation": loop_channel(TQ, 8, lambda ph: (-3 + 2 * sin(ph, 0.25, 2), 0, 0))},
    "head": {"rotation": loop_channel(TQ, 8, lambda ph: (-6 + 3 * sin(ph, 0.25, 2), -14 * sin(ph, 0.1), -8 * sin(ph, 0.1)))},
    "arm_left": {"rotation": loop_channel(TQ, 8, lambda ph: (-6 * sin(ph), 0, 0))},
    "arm_right": {"rotation": loop_channel(TQ, 8, lambda ph: (6 * sin(ph), 0, 0))},
    "tail": {"rotation": loop_channel(TQ, 8, lambda ph: (0, 18 * sin(ph, 0.2), 0))},
})


if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
