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

M = Model("flying_bison", "FlyingBison", (512, 256))

# ---------------------------------------------------------------- geometry (units, +y down)
# The body is a rounded loaf: an ellipsoid approximated by six stacked slabs whose width and
# length follow a superellipse, so the silhouette reads round from the side, front and above.
BODY_CY, BODY_HH, BODY_HW, BODY_HL = -27.0, 15.0, 20.0, 33.0   # base space (ground y = 0)
LEG_H = 12
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, BODY_CY, 0))


def superellipse(t, k=2.6):
    return (1 - abs(t) ** k) ** (1 / k)


SLABS = 6
for i in range(SLABS):
    y0 = -BODY_HH + i * (2 * BODY_HH / SLABS)
    h = 2 * BODY_HH / SLABS
    t = (y0 + h / 2) / BODY_HH
    f = superellipse(t)
    w = round(2 * BODY_HW * f)
    d = round(2 * BODY_HL * f)
    M.box("body", (-w / 2, y0, -d / 2), (w, h, d), tag="fur")

# ragged fur fringes hanging from the widest part of the flanks, over the tops of the legs
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"fringe_{side}", "body", pivot=(sx * (BODY_HW - 0.2), 0, 0), rot=(0, 90, 0))
    M.box(f"fringe_{side}", (-30, 0, 0), (60, 14, 0), tag="fringe")
# a shaggy bib under the chin and a rump fringe
M.bone("fringe_front", "body", pivot=(0, 2, -BODY_HL + 1.5))
M.box("fringe_front", (-15, 0, 0), (30, 12, 0), tag="fringe")
M.bone("fringe_back", "body", pivot=(0, 2, BODY_HL - 1.5))
M.box("fringe_back", (-15, 0, 0), (30, 11, 0), tag="fringe")

# legs: three pairs of short thick columns under the belly, three toes each
LEG_Z = {"front": -19, "middle": 0, "back": 19}
for pos, z in LEG_Z.items():
    for side, sx in (("left", 1), ("right", -1)):
        n = f"leg_{pos}_{side}"
        M.bone(n, "base", pivot=(sx * 13.5, -LEG_H, z))
        M.box(n, (-5.5, 0, -5.5), (11, LEG_H, 11), tag="leg")
        M.box(n, (-5.5, -1, -5.5), (11, 6, 11), inflate=1.0, tag="cuff")
        for tx in (-5.0, -1.5, 2.0):
            M.box(n, (tx, LEG_H - 3, -7.5), (3, 3, 3), tag="toe")

# head: a big round face in front of the body; the jaw is flush under it and only shows when it opens
M.bone("head", "body", pivot=(0, -3, -BODY_HL + 2))
M.box("head", (-15, -13, -18), (30, 16, 18), tag="fur")          # skull and face
M.box("head", (-12, -16, -16), (24, 3, 14), tag="fur")           # crown
M.box("head", (-16.5, -9, -15), (33, 9, 12), tag="fur")          # cheeks
M.box("head", (-14, -14.5, -18.8), (28, 7, 0), tag="bangs")      # brow fur over the eyes
M.box("head", (-6.5, -3.5, -19.5), (13, 5, 2), tag="nose")       # broad nose pad
M.bone("jaw", "head", pivot=(0, 3, -4))
M.box("jaw", (-13, 0, -13.5), (26, 6, 14), tag="jaw")
for side, sx in (("left", 1), ("right", -1)):
    n = f"horn_{side}"
    M.bone(n, "head", pivot=(sx * 10, -14, -9), rot=(-20, 0, sx * -32))
    M.box(n, (-2.5, -5, -2.5), (5, 5, 5), tag="horn")
    M.box(n, (-1.5, -9, -1), (3, 5, 3), tag="horn_tip")
    M.bone(f"ear_{side}", "head", pivot=(sx * 15.5, -8, -6), rot=(0, 0, sx * -25))
    M.box(f"ear_{side}", (-1 if sx > 0 else -6, -1.5, -2.5), (7, 3, 5), tag="ear")

# broad flat tail: a thick furry stem and a wide paddle
M.bone("tail", "body", pivot=(0, -4, BODY_HL - 3), rot=(-6, 0, 0))
M.box("tail", (-12, -4, -2), (24, 8, 12), tag="fur")
M.bone("tail_fin", "tail", pivot=(0, 0, 9))
M.box("tail_fin", (-19, -3, 0), (38, 6, 26), tag="tail")

# saddle (hidden unless saddled): a broad leather seat with a raised, brass-trimmed rim
TOP = -BODY_HH  # body-space y of the back
M.bone("saddle", "body", pivot=(0, TOP, 3))
M.box("saddle", (-16, -2, -15), (32, 2, 30), tag="saddle")
M.box("saddle", (-16, -5, -15), (32, 3, 2), tag="saddle_rim")
M.box("saddle", (-16, -5, 13), (32, 3, 2), tag="saddle_rim")
M.box("saddle", (-16, -5, -13), (2, 3, 26), tag="saddle_rim")
M.box("saddle", (14, -5, -13), (2, 3, 26), tag="saddle_rim")
M.box("saddle", (-18, -1, -11), (1, 13, 22), tag="saddle_flap")
M.box("saddle", (17, -1, -11), (1, 13, 22), tag="saddle_flap")
M.bone("reins", "head", pivot=(0, -14, -9))
M.box("reins", (-10.5, -0.5, 0), (1, 1, 24), tag="rein")
M.box("reins", (9.5, -0.5, 0), (1, 1, 24), tag="rein")
M.box("reins", (-10.5, -0.5, 23), (21, 1, 1), tag="rein")

# ---------------------------------------------------------------- texture
FUR = hexc("fffcf6")
FUR_SHADOW = hexc("e2ded8")
FUR_BELLY = hexc("ece8e1")
ARROW = hexc("80522f")
ARROW_DARK = hexc("6a4226")
HORN = hexc("efe2c2")
HORN_DARK = hexc("c8b088")
EYE = hexc("3b2414")
MOUTH = hexc("5c4a44")
NOSE = hexc("6b5a55")
TOE = hexc("9a9089")
LEATHER = hexc("7a4b2a")
LEATHER_DARK = hexc("54321b")
BRASS = hexc("d1aa4e")
REIN = hexc("5a3a22")

HEAD_FRONT_Z = -BODY_HL + 2 - 18       # entity z of the face
HEAD_TOP_Y = BODY_CY - 3 - 16          # base y of the crown


def gy(p):
    return p[1] - 24.0  # height in base space: 0 = ground, negative = up


def fur_colour(p, n, base=FUR):
    strand = smooth_noise3((p[0] * 1.4, p[1] * 0.25, p[2] * 1.4), 1.7, seed=3)
    clump = smooth_noise3(p, 6.0, seed=7)
    c = shade(base, 0.965 + 0.035 * strand + 0.02 * clump)
    h = -gy(p)
    low = max(0.0, min(1.0, (20 - h) / 12.0))
    c = mix(c, FUR_BELLY, 0.5 * low)
    if n[1] > 0.5:  # facing down
        c = mix(c, FUR_SHADOW, 0.6)
    return c


def arrow_halfwidth(z):
    """Half width (x) of the brown arrow at entity z: from the tail tip over the back to a point on the forehead."""
    if z > 40:   # the tail paddle: a broad band
        return 10.5 - (z - 40) * 0.1
    if z > -31:  # along the back
        return 8.5
    tip, back = HEAD_FRONT_Z - 0.5, -31.0
    if z < tip:
        return -1
    return 14.0 * (z - tip) / (back - tip)


def arrow_colour(p):
    return mix(ARROW, ARROW_DARK, 0.4 * smooth_noise3(p, 3.0, seed=11))


CALF = False  # the calf texture has no arrow: calves are born without one


def on_arrow(p, n):
    if CALF or n[1] > -0.35:
        return False
    hw = arrow_halfwidth(p[2])
    return hw > 0 and abs(p[0]) <= hw


def ragged(s, t, cols, seed, lo=0.5, hi=0.95):
    col = int(s * cols)
    cut = lo + (hi - lo) * hash_noise(col, seed=seed) * (0.55 + 0.45 * hash_noise(col // 3, seed=seed + 1))
    return t > cut


def painter(p, n, box, face, s, t):
    tag = box.tag
    w, h, d = box.size
    if tag in ("fur", "jaw", "cuff", "ear"):
        c = fur_colour(p, n)
        # a lower slab's ledge is lit like a roof by vanilla's face shading: tone it down to the
        # flank's brightness so the stacked body reads as one rounded mass, not a pile of mattresses
        if box.bone.name == "body" and face == "top" and box.origin[1] > -BODY_HH + 0.1:
            c = shade(c, 0.74)
        if on_arrow(p, n) and tag in ("fur",):
            c = arrow_colour(p)
            if arrow_halfwidth(p[2]) - abs(p[0]) < 1.0:
                c = mix(c, fur_colour(p, n), 0.45)
        if box.bone.name == "head" and face == "north" and tag == "fur":
            yb = gy(p)
            depth = yb - HEAD_TOP_Y - 3  # below the crown's front edge
            if not CALF and -3 <= depth <= 6 and abs(p[0]) <= 7.5 * (1 - (depth + 3) / 9.5):
                c = arrow_colour(p)  # the arrow's point on the forehead
            for ex in (-8.5, 8.5):
                dx, dy = p[0] - ex, yb - (HEAD_TOP_Y + 8.5)
                r = (dx / 2.2) ** 2 + (dy / 2.6) ** 2
                if r <= 1.0:
                    c = EYE
                    if -1.3 <= dx <= -0.2 and -1.8 <= dy <= -0.7:
                        c = hexc("fbf8f0")
                elif r <= 1.9 and dy < -0.5:
                    c = shade(c, 0.8)
        if tag == "jaw" and face == "north":
            # the long friendly mouth line along the top of the jaw, curling up at the corners
            curl = max(0.0, abs(p[0]) - 9.0)
            if abs((gy(p) - (BODY_CY - 3 + 3)) + curl * 0.45) < 0.65 and abs(p[0]) < 12:
                c = MOUTH
        if tag == "cuff":
            if face == "bottom":
                return (0, 0, 0, 0)
            if face != "top" and ragged(s, t, 11, int(abs(p[0]) * 7 + abs(p[2]) * 3) % 97, 0.45, 0.95):
                return (0, 0, 0, 0)
        return c + (255,)
    if tag == "nose":
        c = mix(NOSE, hexc("4d403c"), 0.3 * t)
        if face == "north":
            for nx in (-3.2, 3.2):
                if ((p[0] - nx) / 1.4) ** 2 + ((t - 0.5) / 0.28) ** 2 <= 1.0:
                    c = hexc("2e2522")
        return c + (255,)
    if tag == "fringe":
        if face not in ("north", "south"):
            return (0, 0, 0, 0)
        if ragged(s, t, int(w * 1.0), 5 + w, 0.4, 0.97):
            return (0, 0, 0, 0)
        c = fur_colour(p, n)
        return mix(c, FUR_SHADOW, 0.3 * t) + (255,)
    if tag == "bangs":
        if face not in ("north", "south"):
            return (0, 0, 0, 0)
        if ragged(s, t, 28, 21, 0.45, 0.95):
            return (0, 0, 0, 0)
        c = fur_colour(p, n)
        if not CALF and abs(p[0]) <= 7.5 * (1 - t * 0.8):
            c = arrow_colour(p)
        return c + (255,)
    if tag == "leg":
        return shade(fur_colour(p, n), 0.97) + (255,)
    if tag == "toe":
        return mix(TOE, hexc("c2b9b0"), 0.45 * (1 - t)) + (255,)
    if tag == "tail":
        c = fur_colour(p, n)
        if n[1] < -0.5 and on_arrow(p, n):
            c = arrow_colour(p)
        if face in ("top", "bottom"):
            u = (s - 0.5) * w
            v = (1 - t) * d  # 0 at the root .. d at the tip
            rx, ry, cr = w / 2 - 8, d - 9, (8, 9)
            if abs(u) > rx and v > ry and ((abs(u) - rx) / cr[0]) ** 2 + ((v - ry) / cr[1]) ** 2 > 1:
                return (0, 0, 0, 0)
        if face in ("west", "east", "south"):
            c = shade(c, 0.95)
        return c + (255,)
    if tag in ("horn", "horn_tip"):
        k = t if face not in ("top", "bottom") else 0.0
        c = mix(HORN, HORN_DARK, 0.2 + 0.35 * k if tag == "horn" else 0.1 * k)
        if tag == "horn" and face not in ("top", "bottom") and abs(t - 0.45) < 0.12:
            c = shade(c, 0.86)
        return c + (255,)
    if tag == "saddle":
        c = mix(LEATHER, LEATHER_DARK, 0.3 * smooth_noise3(p, 4.0, seed=31))
        if face == "top" and edge_factor(s, t, w, d, 1.5) > 0.1:
            c = LEATHER_DARK
        return c + (255,)
    if tag == "saddle_rim":
        c = LEATHER_DARK
        if face == "top":
            c = mix(BRASS, hexc("8f6f2a"), 0.3 * smooth_noise3(p, 2.0, seed=41))
        return c + (255,)
    if tag == "saddle_flap":
        c = mix(LEATHER, LEATHER_DARK, 0.25 + 0.2 * t)
        if face in ("west", "east") and edge_factor(s, t, d, h, 1.2) > 0.2:
            c = BRASS
        return c + (255,)
    if tag == "rein":
        return REIN + (255,)
    return (255, 0, 255, 255)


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
M.anim("tail_slam", 1.5, False, {
    # anticipation 0..0.55s (rear up, tail swung high and held), the slam lands at 0.6s (tick 12), then a slow recovery
    "base": {"rotation": [kf(0, (0, 0, 0)), kf(0.5, (-16, 0, 0), "catmullrom"), kf(0.6, (-16, 0, 0)), kf(0.68, (9, 0, 0), "linear"), kf(1.5, (0, 0, 0))],
             "position": [kf(0, (0, 0, 0)), kf(0.5, (0, 3, 0), "catmullrom"), kf(0.6, (0, 3, 0)), kf(0.68, (0, -2, 0), "linear"), kf(1.5, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(0.4, (80, 0, 0), "catmullrom"), kf(0.55, (88, 0, 0)), kf(0.6, (-45, 0, 0), "linear"), kf(0.9, (-38, 0, 0)), kf(1.5, (0, 0, 0))]},
    "tail_fin": {"rotation": [kf(0, (0, 0, 0)), kf(0.4, (40, 0, 0)), kf(0.55, (45, 0, 0)), kf(0.6, (-40, 0, 0), "linear"), kf(0.9, (-30, 0, 0)), kf(1.5, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.5, (-18, 0, 0)), kf(0.7, (8, 0, 0)), kf(1.5, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.4, (24, 0, 0)), kf(0.9, (18, 0, 0)), kf(1.5, (0, 0, 0))]},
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
    # the calf has its own model and texture: build_scripts/creatures/flying_bison_calf.py
