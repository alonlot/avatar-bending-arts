"""Flying bison: model, texture and animations (creatures spec 3.1; air spec section 7).

Run: python3 build_scripts/creatures/flying_bison.py
Writes FlyingBisonModelGeometry.java, FlyingBisonAnimations.java and flying_bison.png (+ a
saddled texture is not needed: the saddle is part of the model, hidden unless saddled).

Look: six stubby legs with three toes each, shaggy warm-white fur with ragged fringes on the
flanks, legs and brow, a broad flat manatee tail, two short cream horns, small brown eyes, a wide
mouth, and a brown arrow from the tail tip over the back to the forehead.
"""

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, hash_noise, edge_factor  # noqa: E402

M = Model("flying_bison", "FlyingBison", (256, 320))

# ---------------------------------------------------------------- geometry (units, +y down)
LEG_H = 13
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, -25, 0))
# main loaf: x -18..18, y(base) -38..-12, z -30..30
M.box("body", (-18, -13, -30), (36, 26, 60), tag="fur")
# rounded back: a narrower layer on top
M.box("body", (-15, -16, -27), (30, 3, 54), tag="fur")
# shoulders/haunch rounding at the front and back
M.box("body", (-16, -11, -33), (32, 20, 3), tag="fur")
M.box("body", (-16, -11, 30), (32, 20, 3), tag="fur")

# ragged fur fringes hanging from the flanks (plates along z: bone turned 90 degrees about y)
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"fringe_{side}", "body", pivot=(sx * 18.4, 7, 0), rot=(0, 90, 0))
    M.box(f"fringe_{side}", (-29, 0, 0), (58, 9, 0), tag="fringe")

# legs: three pairs, pivot at the top of each leg
LEG_Z = {"front": -19, "middle": 0, "back": 19}
for pos, z in LEG_Z.items():
    for side, sx in (("left", 1), ("right", -1)):
        n = f"leg_{pos}_{side}"
        M.bone(n, "base", pivot=(sx * 12.5, -LEG_H, z))
        M.box(n, (-5, 0, -5), (10, LEG_H, 10), tag="leg")
        # fur cuff around the top of the leg
        M.box(n, (-5, 0, -5), (10, 5, 10), inflate=0.75, tag="cuff")
        # three toes poking forward
        for i, tx in enumerate((-4.5, -1.5, 1.5)):
            M.box(n, (tx, LEG_H - 3, -7), (3, 3, 3), tag="toe")

# head on the front of the body
M.bone("head", "body", pivot=(0, -2, -31))
M.box("head", (-13, -12, -18), (26, 17, 18), tag="fur")
M.box("head", (-11, -14, -16), (22, 2, 14), tag="fur")  # rounded crown
# brow bangs over the eyes (a thin plate on the front face)
M.box("head", (-13, -13, -18.6), (26, 6, 0), tag="bangs")
M.bone("jaw", "head", pivot=(0, 5, -5))
M.box("jaw", (-12, 0, -13), (24, 5, 13), tag="jaw")
for side, sx in (("left", 1), ("right", -1)):
    n = f"horn_{side}"
    M.bone(n, "head", pivot=(sx * 9, -12, -9), rot=(-25, 0, sx * -28))
    M.box(n, (-2, -5, -2), (4, 5, 4), tag="horn")
    M.box(n, (-1.5, -9, -0.5), (3, 4, 3), tag="horn_tip")
    M.bone(f"ear_{side}", "head", pivot=(sx * 13, -6, -7), rot=(0, 0, sx * -20))
    M.box(f"ear_{side}", (-1 if sx > 0 else -4, -1, -2), (5, 3, 4), tag="ear")

# broad flat tail
M.bone("tail", "body", pivot=(0, -6, 31), rot=(-8, 0, 0))
M.box("tail", (-10, -3, -2), (20, 6, 9), tag="fur")
M.bone("tail_fin", "tail", pivot=(0, 0, 6))
M.box("tail_fin", (-17, -2, 0), (34, 4, 22), tag="tail")

# saddle (hidden unless saddled): a broad leather seat with a raised, brass-trimmed rim
M.bone("saddle", "body", pivot=(0, -16, 2))
M.box("saddle", (-15, -2, -14), (30, 2, 28), tag="saddle")
M.box("saddle", (-15, -5, -14), (30, 3, 2), tag="saddle_rim")
M.box("saddle", (-15, -5, 12), (30, 3, 2), tag="saddle_rim")
M.box("saddle", (-15, -5, -12), (2, 3, 24), tag="saddle_rim")
M.box("saddle", (13, -5, -12), (2, 3, 24), tag="saddle_rim")
M.box("saddle", (-16.5, -1, -10), (1, 14, 20), tag="saddle_flap")
M.box("saddle", (15.5, -1, -10), (1, 14, 20), tag="saddle_flap")
# reins: from the horns back over the neck
M.bone("reins", "head", pivot=(0, -12, -9))
M.box("reins", (-9.5, -0.5, 0), (1, 1, 22), tag="rein")
M.box("reins", (8.5, -0.5, 0), (1, 1, 22), tag="rein")
M.box("reins", (-9.5, -0.5, 21), (19, 1, 1), tag="rein")

# ---------------------------------------------------------------- texture
FUR = hexc("f4efe6")
FUR_SHADOW = hexc("cfcac4")
FUR_BELLY = hexc("dcd6cf")
ARROW = hexc("7b5233")
ARROW_DARK = hexc("5d3c24")
HORN = hexc("e3d3ad")
HORN_DARK = hexc("b9a37a")
EYE = hexc("4b2e1b")
MOUTH = hexc("6e5a52")
TOE = hexc("8c8279")
LEATHER = hexc("7a4b2a")
LEATHER_DARK = hexc("54321b")
BRASS = hexc("c9a24a")
REIN = hexc("5a3a22")



def gy(p):
    return p[1] - 24.0  # height in base space: 0 = ground, negative = up


def fur_colour(p, n, base=FUR):
    # shaggy strands: stretched noise along the hanging direction
    strand = smooth_noise3((p[0] * 1.3, p[1] * 0.22, p[2] * 1.3), 1.6, seed=3)
    clump = smooth_noise3(p, 5.0, seed=7)
    c = shade(base, 0.92 + 0.07 * strand + 0.05 * clump)
    # lower parts and the belly are a little greyer (soft painted ambient shading)
    h = -gy(p)
    low = max(0.0, min(1.0, (22 - h) / 14.0))
    c = mix(c, FUR_BELLY, 0.45 * low)
    if n[1] > 0.5:  # facing down
        c = mix(c, FUR_SHADOW, 0.55)
    return c


def on_arrow(p, n):
    if n[1] > -0.35:  # only surfaces facing up (or the front face of the head, handled below)
        return False
    hw = arrow_halfwidth(p[2])
    return hw > 0 and abs(p[0]) <= hw


def painter(p, n, box, face, s, t):
    tag = box.tag
    w, h, d = box.size
    if tag in ("fur", "jaw", "cuff", "ear"):
        c = fur_colour(p, n)
        if on_arrow(p, n) and tag != "jaw":
            c = mix(ARROW, ARROW_DARK, 0.35 * smooth_noise3(p, 3.0, seed=11))
            # soft fur edge on the arrow's border
            hw = arrow_halfwidth(p[2])
            if hw - abs(p[0]) < 1.0:
                c = mix(c, fur_colour(p, n), 0.4)
        # the arrow's point continues down the forehead
        if box.bone.name == "head" and face == "north" and tag == "fur":
            depth = gy(p) - (-40.0)  # units below the crown
            if 0 <= depth <= 6 and abs(p[0]) <= 6.0 * (1 - depth / 6.5):
                c = mix(ARROW, ARROW_DARK, 0.3)
            # eyes
            for ex in (-7.5, 7.5):
                dx, dy = p[0] - ex, gy(p) - (-31.5)
                r = (dx / 2.1) ** 2 + (dy / 2.4) ** 2
                if r <= 1.0:
                    c = EYE
                    if -1.2 <= dx <= -0.2 and -1.6 <= dy <= -0.6:
                        c = hexc("f8f4ea")
                elif r <= 1.6 and dy < 0:
                    c = shade(c, 0.82)  # lid shadow above the eye
            # nostrils: two small dark ovals low on the face
            for nx in (-3.0, 3.0):
                if ((p[0] - nx) / 1.3) ** 2 + ((gy(p) - (-26.5)) / 0.9) ** 2 <= 1.0:
                    c = MOUTH
        if tag == "jaw" and face == "north":
            # the wide mouth: a line along the top of the jaw's front, curling up at the ends
            curl = 0.9 * max(0.0, abs(p[0]) - 8.5)
            if abs(gy(p) - (-24.6 - curl * 0.35)) < 0.6 and abs(p[0]) < 11:
                c = MOUTH
        if tag == "cuff":
            # ragged hanging fur: transparent tips at the bottom of the cuff
            if face not in ("top", "bottom"):
                cut = 0.55 + 0.45 * hash_noise(round(s * 10), seed=int(abs(p[0]) * 7 + abs(p[2]) * 3) % 97)
                if t > cut:
                    return (0, 0, 0, 0)
            if face == "bottom":
                return (0, 0, 0, 0)
        return c + (255,)
    if tag == "fringe":
        # a plate of hanging fur: ragged transparent lower edge
        if face in ("top", "bottom", "west", "east"):
            return (0, 0, 0, 0)
        col = round(s * 58)
        cut = 0.45 + 0.5 * hash_noise(col, seed=5) * (0.6 + 0.4 * hash_noise(col // 3, seed=9))
        if t > cut:
            return (0, 0, 0, 0)
        c = fur_colour(p, n, FUR)
        return mix(c, FUR_SHADOW, 0.35 * t) + (255,)
    if tag == "bangs":
        if face != "north" and face != "south":
            return (0, 0, 0, 0)
        col = round(s * 26)
        cut = 0.5 + 0.45 * hash_noise(col, seed=21)
        if t > cut:
            return (0, 0, 0, 0)
        c = fur_colour(p, n)
        if abs(p[0]) <= 6.0 and t < 0.6:  # the arrow tip shows through the bangs
            c = mix(ARROW, ARROW_DARK, 0.3)
        return c + (255,)
    if tag == "leg":
        c = fur_colour(p, n)
        return shade(c, 0.96) + (255,)
    if tag == "toe":
        c = mix(TOE, hexc("b3aaa0"), 0.4 * (1 - t))
        return c + (255,)
    if tag == "tail":
        c = fur_colour(p, n)
        if n[1] < -0.5 and on_arrow(p, n):
            c = mix(ARROW, ARROW_DARK, 0.35 * smooth_noise3(p, 3.0, seed=11))
        # round the fin's corners: transparent outside a rounded rectangle in the top view
        if face in ("top", "bottom"):
            u = (s - 0.5) * 34
            v = (1 - t) * 22  # 0 at the root .. 22 at the tip
            rx, ry = 17 - 6, 22 - 7
            if abs(u) > rx and v > ry:
                if ((abs(u) - rx) / 6) ** 2 + ((v - ry) / 7) ** 2 > 1:
                    return (0, 0, 0, 0)
            # the fin's tip has a shallow notch in the middle (a flat tail like a beaver/manatee)
        if face in ("west", "east", "south"):
            c = shade(c, 0.9)
        return c + (255,)
    if tag in ("horn", "horn_tip"):
        k = t if face not in ("top", "bottom") else 0.0
        c = mix(HORN, HORN_DARK, 0.25 + 0.35 * k if tag == "horn" else 0.1 * k)
        if tag == "horn" and face not in ("top", "bottom") and abs(t - 0.5) < 0.12:
            c = shade(c, 0.85)  # a growth ring
        return c + (255,)
    if tag == "saddle":
        c = mix(LEATHER, LEATHER_DARK, 0.3 * smooth_noise3(p, 4.0, seed=31))
        if face == "top" and (edge_factor(s, t, w, d, 1.5) > 0.1):
            c = LEATHER_DARK
        if face == "top" and (abs(round(s * w) - s * w) < 0.12):
            c = shade(c, 0.9)
        return c + (255,)
    if tag == "saddle_rim":
        c = LEATHER_DARK
        if face == "top":
            c = mix(BRASS, hexc("8f6f2a"), 0.3 * smooth_noise3(p, 2.0, seed=41))
        return c + (255,)
    if tag == "saddle_flap":
        c = mix(LEATHER, LEATHER_DARK, 0.25 + 0.2 * t)
        if face in ("west", "east") and (edge_factor(s, t, d, h, 1.2) > 0.2):
            c = BRASS
        return c + (255,)
    if tag == "rein":
        return REIN + (255,)
    return (255, 0, 255, 255)


def arrow_halfwidth(z):
    """Half width (x) of the brown arrow at entity z: tail tip z ~ +59 .. forehead tip z ~ -50."""
    if z > 36:
        return 9.0 - (z - 36) * 0.08
    if z > -31:
        return 6.5
    tip, back = -50.5, -31.0
    if z < tip:
        return -1
    return 12.0 * (z - tip) / (back - tip)


# ---------------------------------------------------------------- animations
LEGS = [f"leg_{p}_{s}" for p in ("front", "middle", "back") for s in ("left", "right")]


def kf(t, v, i="catmullrom"):
    return (t, v, i)


def loop_channel(length, n, fn, interp="catmullrom"):
    """n evenly spaced keyframes of fn(phase in [0,1)) closing the loop."""
    out = []
    for k in range(n + 1):
        ph = k / n
        out.append(kf(round(length * ph, 4), fn(ph % 1.0), interp))
    return out


def walk_anim(length, swing, lift, body_bob):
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
        "position": loop_channel(length, 8, lambda ph: (0, body_bob * math.sin(4 * math.pi * ph), 0)),
        "rotation": loop_channel(length, 8, lambda ph: (0, 0, 1.5 * math.sin(2 * math.pi * ph))),
    }
    ch["head"] = {"rotation": loop_channel(length, 8, lambda ph: (2.5 * math.sin(4 * math.pi * ph + 0.6), 0, 0))}
    ch["tail"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 6 * math.sin(2 * math.pi * ph), 0))}
    ch["fringe_left"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 0, 4 * math.sin(4 * math.pi * ph)))}
    ch["fringe_right"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 0, -4 * math.sin(4 * math.pi * ph)))}
    return ch


M.anim("walk", 1.6, True, walk_anim(1.6, 22.0, 1.2, 0.5))

# idle: slow breathing, ear flicks, a lazy tail sway
M.anim("idle", 4.0, True, {
    "body": {"position": loop_channel(4.0, 8, lambda ph: (0, -0.45 * math.sin(2 * math.pi * ph), 0)),
             "scale": loop_channel(4.0, 8, lambda ph: (1 + 0.012 * math.sin(2 * math.pi * ph), 1 + 0.02 * math.sin(2 * math.pi * ph), 1))},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(1.2, (3, -4, 0)), kf(2.4, (-1, 3, 0)), kf(3.4, (1, 0, 0)), kf(4.0, (0, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(2.6, (0, 0, 0)), kf(2.75, (0, 0, -25)), kf(2.9, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(1.0, (0, 0, 0)), kf(1.15, (0, 0, 25)), kf(1.3, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "tail": {"rotation": loop_channel(4.0, 8, lambda ph: (2 * math.sin(2 * math.pi * ph), 5 * math.sin(2 * math.pi * ph + 1), 0))},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(3.0, (0, 0, 0)), kf(3.3, (8, 0, 0)), kf(3.6, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
})


def fly_anim(length, stroke, paddle):
    ch = {}
    for leg in LEGS:
        _, pos, side = leg.split("_")
        tuck = {"front": 55.0, "middle": 62.0, "back": 70.0}[pos]
        off = {"front": 0.0, "middle": 0.15, "back": 0.3}[pos] + (0.5 if side == "right" else 0)
        ch[leg] = {"rotation": loop_channel(length, 8, lambda ph, tk=tuck, o=off: (tk + paddle * math.sin(2 * math.pi * (ph + o)), 0, 0))}
    # the tail does the work: big slow up-down strokes, the fin lagging behind the stem
    ch["tail"] = {"rotation": loop_channel(length, 8, lambda ph: (stroke * math.sin(2 * math.pi * ph), 0, 0))}
    ch["tail_fin"] = {"rotation": loop_channel(length, 8, lambda ph: (0.7 * stroke * math.sin(2 * math.pi * ph - 1.1), 0, 0))}
    # the body rises and dips against the stroke; the head stays level
    ch["base"] = {"position": loop_channel(length, 8, lambda ph: (0, -1.6 * math.sin(2 * math.pi * ph + 0.9), 0)),
                  "rotation": loop_channel(length, 8, lambda ph: (2.5 * math.sin(2 * math.pi * ph + 0.4), 0, 0))}
    ch["head"] = {"rotation": loop_channel(length, 8, lambda ph: (-2.5 * math.sin(2 * math.pi * ph + 0.4) - 4, 0, 0))}
    ch["fringe_left"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 0, -14 + 6 * math.sin(4 * math.pi * ph)))}
    ch["fringe_right"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 0, 14 - 6 * math.sin(4 * math.pi * ph)))}
    ch["ear_left"] = {"rotation": loop_channel(length, 4, lambda ph: (0, 0, -30))}
    ch["ear_right"] = {"rotation": loop_channel(length, 4, lambda ph: (0, 0, 30))}
    return ch


M.anim("fly", 2.4, True, fly_anim(2.4, 24.0, 9.0))
M.anim("glide", 4.0, True, fly_anim(4.0, 8.0, 4.0))

# takeoff: crouch, then a hard downward tail beat that throws the body up
M.anim("takeoff", 1.2, False, {
    "base": {"position": [kf(0, (0, 0, 0)), kf(0.35, (0, -2.5, 0)), kf(0.6, (0, 1.5, 0)), kf(1.2, (0, 0, 0))],
             "rotation": [kf(0, (0, 0, 0)), kf(0.35, (-4, 0, 0)), kf(0.6, (8, 0, 0)), kf(1.2, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (35, 0, 0)), kf(0.6, (-30, 0, 0)), kf(1.2, (0, 0, 0))]},
    "tail_fin": {"rotation": [kf(0, (0, 0, 0)), kf(0.4, (25, 0, 0)), kf(0.7, (-25, 0, 0)), kf(1.2, (0, 0, 0))]},
    **{leg: {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (-10, 0, 0)), kf(0.7, (50, 0, 0)), kf(1.2, (60, 0, 0))]} for leg in LEGS},
})

# land: legs reach forward, body settles
M.anim("land", 0.8, False, {
    "base": {"position": [kf(0, (0, 0, 0)), kf(0.3, (0, -1.5, 0)), kf(0.5, (0, -2.0, 0)), kf(0.8, (0, 0, 0))]},
    **{leg: {"rotation": [kf(0, (45, 0, 0)), kf(0.3, (-12, 0, 0)), kf(0.8, (0, 0, 0))]} for leg in LEGS},
    "tail": {"rotation": [kf(0, (-10, 0, 0)), kf(0.4, (15, 0, 0)), kf(0.8, (0, 0, 0))]},
})

# rest: lying down, legs folded out, head low
M.anim("rest", 4.0, True, {
    # vanilla posVec negates y: posVec(0, -10, 0) moves the part DOWN 10 units (lying on the ground)
    "base": {"position": loop_channel(4.0, 4, lambda ph: (0, -10.0, 0))},
    **{leg: {"rotation": loop_channel(4.0, 4, lambda ph, l=leg: (-80 if "front" in l else 80 if "back" in l else 0,
                                                              0, (85 if "left" in l else -85) if "middle" in l else 0))}
       for leg in LEGS},
    "head": {"rotation": loop_channel(4.0, 8, lambda ph: (8 + 1.5 * math.sin(2 * math.pi * ph), 0, 0))},
    "tail": {"rotation": loop_channel(4.0, 4, lambda ph: (10, 4 * math.sin(2 * math.pi * ph), 0))},
    "body": {"scale": loop_channel(4.0, 8, lambda ph: (1 + 0.015 * math.sin(2 * math.pi * ph), 1 + 0.025 * math.sin(2 * math.pi * ph), 1))},
})

# tail slam: rear the front up, raise the tail high, slam it down (the shockwave)
M.anim("tail_slam", 1.1, False, {
    "base": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (-10, 0, 0)), kf(0.55, (6, 0, 0)), kf(1.1, (0, 0, 0))],
             "position": [kf(0, (0, 0, 0)), kf(0.35, (0, 2, 0)), kf(0.55, (0, -1, 0)), kf(1.1, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (55, 0, 0), "catmullrom"), kf(0.5, (-35, 0, 0), "linear"), kf(0.7, (-28, 0, 0)), kf(1.1, (0, 0, 0))]},
    "tail_fin": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (30, 0, 0)), kf(0.5, (-30, 0, 0), "linear"), kf(1.1, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (-15, 0, 0)), kf(0.6, (5, 0, 0)), kf(1.1, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (22, 0, 0)), kf(0.7, (18, 0, 0)), kf(1.1, (0, 0, 0))]},
})

# graze: head down to the grass, chewing
M.anim("graze", 2.0, False, {
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.4, (32, 0, 0)), kf(1.6, (32, 0, 0)), kf(2.0, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.5, (0, 0, 0)), kf(0.7, (14, 0, 0)), kf(0.9, (0, 0, 0)), kf(1.1, (14, 0, 0)),
                         kf(1.3, (0, 0, 0)), kf(1.5, (12, 0, 0)), kf(1.7, (0, 0, 0)), kf(2.0, (0, 0, 0))]},
})

# the groan: head up, mouth open
M.anim("groan", 1.4, False, {
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (-14, 0, 0)), kf(1.0, (-12, 0, 0)), kf(1.4, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (24, 0, 0)), kf(1.0, (20, 0, 0)), kf(1.4, (0, 0, 0))]},
})


if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
