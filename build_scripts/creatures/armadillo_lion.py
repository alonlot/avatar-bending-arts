"""Armadillo lion: model, texture and animations (creatures spec 3.8).

Run: python3 build_scripts/creatures/armadillo_lion.py
Writes ArmadilloLionModelGeometry.java, ArmadilloLionAnimations.java and armadillo_lion.png.

Look: a lion's body on strong legs, a big shaggy brown mane framing a broad sandy face with amber
eyes, and over the back and hindquarters a row of armadillo bands, brown-grey armour plates that
arch over the spine and down the flanks, ending in a stubby plated tail. Sandy fur, pale belly.
Curled, it is a separate rounded ball of the same bands (the "ball" bone), which the model shows
instead of the lion and spins while it rolls. Original design in the show's style.
"""

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, hash_noise, edge_factor  # noqa: E402
from anim_util import kf, loop_channel, sin, slab_body, is_lower_ledge  # noqa: E402

M = Model("armadillo_lion", "ArmadilloLion", (256, 160))

# ---------------------------------------------------------------- geometry (units, +y down)
LEG_H = 9
BODY_CY, BODY_HH, BODY_HW, BODY_HL = -15.5, 6.5, 7.5, 14.0
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, BODY_CY, 0))
slab_body(M, "body", 0, BODY_HH, BODY_HW, BODY_HL, 4, tag="fur", k=2.4)
M.box("body", (-6.5, -4, -15.5), (13, 11, 8), tag="fur")              # deep chest
for sx in (1, -1):                                                     # haunches over the hind legs
    M.box("body", ((7 if sx > 0 else -10), -3, 5), (3, 8, 9), tag="fur")

# armadillo bands: arches of plates over the back and down the flanks, from behind the shoulders
# to the rump, each a crown, two shoulder steps and two flank skirts so the arch reads round; the
# middle bands stand a little higher (a ridged, domed back)
BANDS = [(-7.5, 0.0), (-3.0, 0.7), (1.5, 1.0), (6.0, 0.7), (10.5, 0.0)]
for i, (z, lift) in enumerate(BANDS):
    top = -BODY_HH - 2.5 - lift
    M.box("body", (-5.5, top, z), (11, 3, 4), tag="plate")                # crown
    for sx in (1, -1):
        M.box("body", ((5.0 if sx > 0 else -8.5), top + 1.2, z), (3.5, 3, 4), tag="plate")   # shoulder step
        M.box("body", ((7.2 if sx > 0 else -9.7), top + 3.6, z), (2.5, 5, 4), tag="plate")   # flank skirt

LEGS = []
for pos, z in (("front", -9.5), ("back", 9.5)):
    for side, sx in (("left", 1), ("right", -1)):
        n = f"leg_{pos}_{side}"
        LEGS.append(n)
        M.bone(n, "base", pivot=(sx * 4.8, -LEG_H - 1, z))
        M.box(n, (-3, -2, -3), (6, LEG_H + 1, 6), tag="leg")
        M.box(n, (-3.5, LEG_H - 2, -4.5), (7, 2, 7), tag="paw")

# head: a broad lion face set into a big round mane
M.bone("head", "body", pivot=(0, -4.0, -BODY_HL - 1))
M.box("head", (-5.5, -6, -9), (11, 10, 8), tag="face")
M.box("head", (-3.5, -1.5, -12.5), (7, 5, 4), tag="muzzle")
M.box("head", (-1.5, -2.2, -13), (3, 2, 1), tag="nose")
M.box("head", (-4.5, -7.5, -8), (9, 2, 5), tag="plate")               # a small brow plate
# the mane: a rounded shaggy collar of stacked layers around and behind the face
for (x0, y0, w, h, z0, d) in ((-8, -12, 16, 3, -4, 9), (-10, -9, 20, 4, -5, 10), (-11, -5, 22, 6, -5.5, 11),
                              (-10, 1, 20, 4, -5, 10), (-8, 5, 16, 3, -4, 9)):
    M.box("head", (x0, y0, z0), (w, h, d), tag="mane")
M.bone("jaw", "head", pivot=(0, 3.0, -8))
M.box("jaw", (-3, 0, -4.5), (6, 2, 5), tag="muzzle")
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"ear_{side}", "head", pivot=(sx * 5.0, -10.5, -4.5))
    M.box(f"ear_{side}", (-1.5, -3, -1), (3, 3, 2), tag="ear")

# a stubby armoured tail of three shrinking plated rings
M.bone("tail", "body", pivot=(0, -2.5, BODY_HL - 1), rot=(-30, 0, 0))
M.box("tail", (-3, -3, 0), (6, 6, 4), tag="plate")
M.bone("tail_tip", "tail", pivot=(0, 0, 3.5), rot=(-15, 0, 0))
M.box("tail_tip", (-2.5, -2.5, 0), (5, 5, 3), tag="plate")
M.box("tail_tip", (-1.5, -1.5, 2.5), (3, 3, 3), tag="plate")

# the curled ball: a rounded stack of plated slabs centred on its own pivot (spins while rolling)
BALL_R = 9.5
M.bone("ball", "base", pivot=(0, -BALL_R, 0))
slab_body(M, "ball", 0, BALL_R, BALL_R, BALL_R, 6, tag="ball", k=2.2)
M.box("ball", (-4, -BALL_R + 1, -BALL_R - 1.5), (8, 6, 3), tag="ball_mane")   # mane peeking out
M.box("ball", (-1.5, BALL_R - 5, BALL_R - 1), (3, 3, 3), tag="plate")       # tail tip tucked

# ---------------------------------------------------------------- texture
FUR = hexc("d6b077")
FUR_DARK = hexc("b58d58")
FUR_LIGHT = hexc("e6c792")
BELLY = hexc("efdcb2")
MANE = hexc("7a4a24")
MANE_DARK = hexc("54301a")
MANE_LIGHT = hexc("9a6234")
PLATE = hexc("847667")
PLATE_DARK = hexc("5a4e43")
PLATE_LIGHT = hexc("a89a88")
EYE = hexc("f0b830")
PUPIL = hexc("1c120c")
NOSE = hexc("5a3424")
MOUTH = hexc("7a2c24")


def gy(p):
    return p[1] - 24.0  # height in base space: 0 = ground, negative = up


def fur(p, n):
    strand = smooth_noise3((p[0] * 1.4, p[1] * 0.35, p[2] * 1.4), 1.4, seed=3)
    c = mix(FUR_DARK, FUR_LIGHT, 0.35 + 0.4 * strand + 0.2 * smooth_noise3(p, 5.0, seed=8))
    low = max(0.0, min(1.0, (gy(p) + 12.0) / 4.0))   # lower flank and belly paler
    c = mix(c, BELLY, 0.6 * low)
    if n[1] > 0.5:
        c = mix(c, BELLY, 0.6)
    return c


def mane(p, n, alpha_edge=False):
    strand = smooth_noise3((p[0] * 2.2, p[1] * 0.4, p[2] * 2.2), 1.2, seed=11)
    clump = smooth_noise3(p, 3.0, seed=12)
    c = mix(MANE_DARK, MANE_LIGHT, 0.2 + 0.55 * strand + 0.25 * clump)
    return c


def plate(p, n, s, t, w, h, face, ridge_axis="z"):
    c = mix(PLATE, PLATE_DARK, 0.25 * smooth_noise3(p, 2.0, seed=21))
    if n[1] < -0.5:
        c = mix(c, PLATE_LIGHT, 0.45)   # light catches the top of each band
    # a dark seam at the front and back of every band, a pale rim just inside it
    if face in ("top", "bottom", "west", "east"):
        u = t if face in ("top", "bottom") else s
        if u < 0.12 or u > 0.88:
            c = PLATE_DARK
        elif u < 0.24:
            c = mix(c, PLATE_LIGHT, 0.5)
    # small scute dots along the band
    if face == "top" and hash_noise(int(p[0] * 0.8), int(p[2]), seed=5) > 0.82:
        c = shade(c, 0.85)
    return c


def painter(p, n, box, face, s, t):
    tag = box.tag
    bone = box.bone.name
    w, h, d = box.size
    if tag == "fur":
        c = fur(p, n)
        if bone == "body" and face == "top" and is_lower_ledge(box, -BODY_HH):
            c = shade(c, 0.85)
        return c + (255,)
    if tag == "leg":
        c = fur(p, n)
        return shade(c, 0.95) + (255,)
    if tag == "paw":
        c = mix(FUR_LIGHT, BELLY, 0.4)
        if face == "north" and t > 0.4 and int(s * 6) % 2 == 1:
            c = shade(c, 0.72)   # toe gaps
        if face == "bottom":
            c = hexc("6a4a36")
        return c + (255,)
    if tag == "mane":
        c = mane(p, n)
        if face == "bottom":
            c = shade(c, 0.8)
        # ragged strand tips on the mane's outer edge (cutout)
        if bone == "head" and face in ("north", "south") and edge_factor(s, t, w, h, 1.0) > 0.5:
            if hash_noise(int(s * w), int(t * h), seed=31) > 0.55:
                return (0, 0, 0, 0)
        return c + (255,)
    if tag in ("face", "cheek"):
        c = fur(p, n)
        if tag == "face" and face == "north":
            # amber eyes with a dark slit under a heavy brow; a pale muzzle patch below
            for ex in (-2.6, 2.6):
                dx = p[0] - ex
                if abs(dx) < 1.5 and 0.33 < t < 0.55:
                    c = EYE
                    if abs(dx) < 0.45:
                        c = PUPIL
                if 0.25 < t < 0.33 and abs(dx) < 2.0 and (dx * ex > -0.5):
                    c = shade(MANE_DARK, 0.9)   # a heavy, angry brow sloping to the nose
                if abs(dx) < 1.7 and 0.55 < t < 0.6:
                    c = shade(FUR_DARK, 0.75)
            if t > 0.62:
                c = mix(c, BELLY, 0.5)
        if tag == "cheek":
            c = mix(c, BELLY, 0.3)
        return c + (255,)
    if tag == "muzzle":
        c = mix(fur(p, n), BELLY, 0.55)
        if bone == "jaw" and face in ("top", "north") and (face == "top" or t < 0.4):
            c = MOUTH
        if bone == "head" and face == "north" and t > 0.55 and abs(p[0]) < 0.4:
            c = shade(NOSE, 1.1)  # philtrum line
        if bone == "head" and face == "north" and t > 0.8:
            c = shade(c, 0.85)
        return c + (255,)
    if tag == "nose":
        return NOSE + (255,)
    if tag == "ear":
        c = shade(fur(p, n), 0.9)
        if face == "north" and 0.25 < s < 0.75 and t > 0.3:
            c = hexc("8a5c3c")
        if face == "south" or face == "top":
            c = MANE_DARK
        return c + (255,)
    if tag == "plate":
        return plate(p, n, s, t, w, h, face) + (255,)
    if tag == "ball":
        # the curled body's bands wrap round the ball like rings round a curled spine: seams at
        # regular angles about the x axis, and concentric rings on the flat sides
        ang = math.atan2(p[1] - (24 - BALL_R), p[2])
        k = (ang / (2 * math.pi) * 9.0) % 1.0
        c = mix(PLATE, PLATE_DARK, 0.25 * smooth_noise3(p, 2.0, seed=41))
        if k < 0.1:
            c = PLATE_DARK
        elif k < 0.24:
            c = mix(c, PLATE_LIGHT, 0.55)
        if abs(n[0]) > 0.5:
            r = math.hypot(p[1] - (24 - BALL_R), p[2])
            if (r % 3.0) < 0.6:
                c = PLATE_DARK
            elif r < 2.0:
                c = mix(PLATE_DARK, PLATE, 0.4)   # the tight centre of the curl
        if face == "top" and is_lower_ledge(box, -BALL_R):
            c = shade(c, 0.82)
        return c + (255,)
    if tag == "ball_mane":
        return mane(p, n) + (255,)
    return (255, 0, 255, 255)


# ---------------------------------------------------------------- animations
ALL_LION = ["body", "head", "jaw", "tail", "tail_tip"] + LEGS


def walk(length, swing, low=0.0):
    ch = {}
    phase = {"leg_front_left": 0.0, "leg_back_right": 0.0, "leg_front_right": 0.5, "leg_back_left": 0.5}
    for leg, off in phase.items():
        ch[leg] = {"rotation": loop_channel(length, 8, lambda ph, o=off: (swing * sin(ph, o), 0, 0)),
                   "position": loop_channel(length, 8, lambda ph, o=off: (0, max(0.0, 1.2 * sin(ph, o + 0.25)) - low * 0.5, 0))}
    ch["body"] = {"position": loop_channel(length, 8, lambda ph: (0, -low + 0.4 * sin(ph, 0, 2), 0)),
                  "rotation": loop_channel(length, 8, lambda ph: (0, 2 * sin(ph), 2 * sin(ph)))}
    ch["head"] = {"rotation": loop_channel(length, 8, lambda ph: ((8 if low else 0) + 3 * sin(ph, 0.2, 2), -3 * sin(ph), 0))}
    ch["tail"] = {"rotation": loop_channel(length, 8, lambda ph: ((25 if low else 0), 15 * sin(ph), 0))}
    return ch


M.anim("walk", 1.1, True, walk(1.1, 32))

# stalk: crouched low, slow deliberate steps, head down and forward, tail low with a twitching tip
STALK = 1.8
st = walk(STALK, 22, low=3.5)
st["head"] = {"rotation": loop_channel(STALK, 8, lambda ph: (14 + 2 * sin(ph, 0.2, 2), 0, 0)),
              "position": loop_channel(STALK, 4, lambda ph: (0, -1.0, -1.0))}
st["tail_tip"] = {"rotation": loop_channel(STALK, 8, lambda ph: (0, 30 * sin(ph, 0, 2), 0))}
M.anim("stalk", STALK, True, st)

M.anim("idle", 4.0, True, {
    "body": {"scale": loop_channel(4.0, 8, lambda ph: (1 + 0.012 * sin(ph), 1 + 0.025 * sin(ph), 1))},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.9, (-4, 16, 0)), kf(1.8, (-4, 16, 0)), kf(2.6, (2, -12, 3)),
                          kf(3.4, (2, -12, 3)), kf(4.0, (0, 0, 0))]},
    "tail": {"rotation": loop_channel(4.0, 8, lambda ph: (0, 10 * sin(ph), 0))},
    "tail_tip": {"rotation": [kf(0, (0, 0, 0)), kf(2.8, (0, 0, 0)), kf(2.95, (0, 30, 0)), kf(3.1, (0, -25, 0)),
                              kf(3.3, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(1.2, (0, 0, 0)), kf(1.3, (-20, 0, -15)), kf(1.45, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(3.5, (0, 0, 0)), kf(3.6, (-20, 0, 15)), kf(3.75, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(2.0, (0, 0, 0)), kf(2.2, (10, 0, 0)), kf(2.5, (10, 0, 0)), kf(2.7, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
})

# roar: rock back on the haunches, head up and thrust out, jaw wide, mane bristling
ROAR = 1.5
M.anim("roar", ROAR, False, {
    "body": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (-8, 0, 0)), kf(0.5, (4, 0, 0)), kf(1.2, (3, 0, 0)), kf(1.5, (0, 0, 0))],
             "position": [kf(0, (0, 0, 0)), kf(0.3, (0, 0, 1.5)), kf(0.5, (0, 0, -1.5)), kf(1.2, (0, 0, -1.0)), kf(1.5, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (-22, 0, 0)), kf(0.5, (-8, 0, 0)), kf(0.8, (-10, 6, 0)),
                          kf(1.0, (-10, -6, 0)), kf(1.2, (-8, 0, 0)), kf(1.5, (0, 0, 0))],
             "scale": [kf(0, (1, 1, 1)), kf(0.45, (1.1, 1.1, 1.05)), kf(1.2, (1.1, 1.1, 1.05)), kf(1.5, (1, 1, 1))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (10, 0, 0)), kf(0.5, (48, 0, 0)), kf(1.15, (44, 0, 0)), kf(1.5, (0, 0, 0))]},
    "leg_front_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.5, (-14, 0, -6)), kf(1.2, (-14, 0, -6)), kf(1.5, (0, 0, 0))]},
    "leg_front_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.5, (-14, 0, 6)), kf(1.2, (-14, 0, 6)), kf(1.5, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(0.5, (25, 0, 0)), kf(1.2, (25, 0, 0)), kf(1.5, (0, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.4, (25, 0, 20)), kf(1.2, (25, 0, 20)), kf(1.5, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.4, (25, 0, -20)), kf(1.2, (25, 0, -20)), kf(1.5, (0, 0, 0))]},
})

# bite: a short lunge, jaw snapping shut on the target
M.anim("bite", 0.55, False, {
    "body": {"position": [kf(0, (0, 0, 0)), kf(0.15, (0, 0, 1.5)), kf(0.28, (0, 0, -3), "linear"), kf(0.55, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.15, (-18, 0, 0)), kf(0.28, (14, 0, 0), "linear"), kf(0.55, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.15, (45, 0, 0)), kf(0.28, (0, 0, 0), "linear"), kf(0.55, (0, 0, 0))]},
    "leg_front_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.28, (-30, 0, 0)), kf(0.55, (0, 0, 0))]},
    "leg_front_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.28, (-24, 0, 0)), kf(0.55, (0, 0, 0))]},
})

# curl: tuck the head under, fold the legs in, wrap the tail round, the whole body shrinking into
# a ball (the model then swaps to the ball bone). Uncurl is the same, reversed.
CURL = 0.5
TUCK = {
    # the body hunches and shrinks toward a ball; the legs fold up under the belly (they hang from
    # the base, so they only rise and tuck, never swing out); the head tucks between the forepaws
    "body": {"rotation": (20, 0, 0), "position": (0, -3, 0), "scale": (0.9, 1.15, 0.72)},
    "head": {"rotation": (75, 0, 0), "position": (0, -2, 3), "scale": (0.9, 0.9, 0.9)},
    "leg_front_left": {"rotation": (35, 0, 0), "position": (0, 5, 3), "scale": (1, 0.5, 1)},
    "leg_front_right": {"rotation": (35, 0, 0), "position": (0, 5, 3), "scale": (1, 0.5, 1)},
    "leg_back_left": {"rotation": (-35, 0, 0), "position": (0, 5, -3), "scale": (1, 0.5, 1)},
    "leg_back_right": {"rotation": (-35, 0, 0), "position": (0, 5, -3), "scale": (1, 0.5, 1)},
    "tail": {"rotation": (70, 0, 0), "position": (0, 0, 0), "scale": (1, 1, 1)},
}


def curl_channels(rev):
    ch = {}
    for bone, targets in TUCK.items():
        ch[bone] = {}
        for tgt, v in targets.items():
            rest = (1, 1, 1) if tgt == "scale" else (0, 0, 0)
            mid = tuple(r + (x - r) * 0.55 for r, x in zip(rest, v))
            frames = [kf(0, rest), kf(CURL * 0.45, mid), kf(CURL, v)]
            if rev:
                frames = [kf(0, v), kf(CURL * 0.55, mid), kf(CURL, rest)]
            ch[bone][tgt] = frames
    return ch


M.anim("curl", CURL, False, curl_channels(False))
M.anim("uncurl", CURL, False, curl_channels(True))

# roll: the ball spins forward (top toward the front) and bounces a little on the plates
ROLL = 0.4
M.anim("roll", ROLL, True, {
    "ball": {"rotation": [kf(ROLL * k / 8, (360 * k / 8, 0, 0), "linear") for k in range(9)],
             "position": loop_channel(ROLL, 4, lambda ph: (0, 0.5 * abs(sin(ph, 0, 2)), 0))},
})


if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
