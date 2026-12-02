"""Hog monkey: model, texture and animations (creatures spec 3.12).

Run: python3 build_scripts/creatures/hog_monkey.py [--uvmap]
Writes HogMonkeyModelGeometry.java, HogMonkeyAnimations.java and hog_monkey.png.

Look (an original design in the show's style): a lean, long-armed monkey on all fours with pinkish
tan skin and big darker brown fur patches over the back, rump and crown; a round pink face with a
wide flat pig snout (two dark nostrils) where a monkey's muzzle would be, and two big floppy pig
ears; long grasping arms, pink hands and feet, and a tightly curled pig tail.
"""

import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3  # noqa: E402
from anim_util import kf, loop_channel, sin, const  # noqa: E402

M = Model("hog_monkey", "HogMonkey", (128, 64))

# ---------------------------------------------------------------- geometry (units, +y down)
# The torso is pitched up (BODY_PITCH) so the beast stands like a knuckle-walking ape: the head
# rides the front of the raised chest, the long arms reach the ground in front, the short hind
# legs fold under the rump. Children are counter-rotated (REST_*) to hang right in world space.
BODY_PITCH = -52
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, -14, 0), rot=(BODY_PITCH, 0, 0))
M.box("body", (-4, -5, -6.5), (8, 9, 13), tag="fur")                 # barrel
M.box("body", (-4.5, -4, 1), (9, 8, 6), tag="fur")                   # round rump
M.box("body", (-5, -7, -6), (10, 3, 7), tag="fur")                   # hunched shoulder hump
M.box("body", (-3.5, 3.5, -6), (7, 1.5, 11), tag="belly")            # pink belly

M.bone("head", "body", pivot=(0, -4, -6.5), rot=(50, 0, 0))
M.box("head", (-5, -8, -7), (10, 9, 9), tag="fur")                   # round skull
M.box("head", (-5.5, -6.5, -6.5), (11, 6, 8), tag="fur")             # cheeks
M.box("head", (-4, -5.5, -8), (8, 6, 1), tag="face")                 # flat pink face plate
M.box("head", (-4.2, -4.0, -11.2), (8.4, 4, 3.2), tag="snout")       # wide pig snout
M.box("head", (-3, -1.0, -8.6), (6, 2, 1.4), tag="chin")             # chin
for sx in (1, -1):
    M.box("head", (1.5 if sx > 0 else -3.5, -5.9, -8.5), (2, 2, 0.7), tag="eye")   # small eyes
for side, sx in (("left", 1), ("right", -1)):
    n = f"ear_{side}"
    # small round monkey ears on the sides of the skull
    M.bone(n, "head", pivot=(sx * 5.0, -4.4, -2.8), rot=(0, 0, sx * -10))
    M.box(n, (-0.5, -2.2, -2.2), (1, 4.4, 4.4), tag="ear")

ARM_REST, LEG_REST, SHIN_REST = 38, 12, 58
for side, sx in (("left", 1), ("right", -1)):
    n = f"arm_{side}"
    M.bone(n, "body", pivot=(sx * 5.4, -1.0, -3.6), rot=(ARM_REST, 0, sx * -4))
    M.box(n, (-1.75, -1.5, -1.75), (3.5, 9, 3.5), tag="arm")           # long upper arm
    M.box(n, (-1.5, 7.5, -1.5), (3, 8, 3), tag="arm")                  # forearm
    M.box(n, (-2.2, 15, -3.4), (4.4, 3.2, 5.6), tag="hand")            # pink knuckle hand
    n = f"leg_{side}"
    M.bone(n, "body", pivot=(sx * 4.2, 0.5, 4.2), rot=(LEG_REST, 0, 0))
    M.box(n, (-2.5, -2, -2.5), (5, 7, 5), tag="fur")                   # thigh
    s = f"shin_{side}"
    M.bone(s, n, pivot=(0, 4.2, 0), rot=(SHIN_REST, 0, 0))
    M.box(s, (-1.5, -0.5, -1.5), (3, 4.5, 3), tag="leg")               # short shin
    M.box(s, (-2, 3.2, -3.6), (4, 2, 5.6), tag="foot")                 # pink foot

# curly corkscrew tail: back, then a tight loop up and over (positive x rotation lifts +z)
TAIL = [  # bone, parent, pivot, rot
    ("tail_1", "body", (0, -2.0, 6.5), (36, 0, 0)),
    ("tail_2", "tail_1", (0, 0, 3.8), (46, 8, 0)),
    ("tail_3", "tail_2", (0, 0, 3.8), (58, 8, 0)),
    ("tail_4", "tail_3", (0, 0, 3.8), (62, 8, 0)),
    ("tail_5", "tail_4", (0, 0, 3.8), (62, 8, 0)),
    ("tail_6", "tail_5", (0, 0, 3.8), (60, 8, 0)),
]
for name, parent, pivot, rot in TAIL:
    M.bone(name, parent, pivot=pivot, rot=rot)
    M.box(name, (-1.6, -1.6, 0), (3.2, 3.2, 4.2), tag="tail")

# ---------------------------------------------------------------- texture
SKIN = hexc("e2b896")        # pinkish tan
SKIN_LIGHT = hexc("eccaaa")
PINK = hexc("ebaaa4")        # face and hands
PINK_DEEP = hexc("d98d8c")
FUR_DARK = hexc("4e3122")
FUR_MID = hexc("7d5238")
FUR_LIGHT = hexc("a67a54")
NOSTRIL = hexc("5a2f33")
EYE = hexc("2a1a14")

_inv = {}


def local(box, p):
    name = box.bone.name
    if name not in _inv:
        _inv[name] = np.linalg.inv(M.bone_matrix(name))
    return (_inv[name] @ np.array([p[0], p[1], p[2], 1.0]))[:3]


def patch(p, bias=0.0):
    """Darker brown fur patches, large blobs (entity space, so they run across boxes)."""
    v = smooth_noise3((p[0] * 0.9, p[1] * 1.0, p[2] * 0.9), 5.0, seed=11) + bias
    w = smooth_noise3(p, 1.6, seed=3)
    return max(0.0, min(1.0, (v - 0.5) * 7.0)) * (0.85 + 0.15 * w)


def skin(p, n, bias=0.0):
    """Brown fur: mid brown with darker blotches and a lighter tan on undersides."""
    fine = smooth_noise3((p[0] * 1.2, p[1] * 0.4, p[2] * 1.2), 1.4, seed=7)
    c = mix(FUR_MID, FUR_LIGHT, 0.35 * fine + max(0.0, -bias) * 0.6)
    if n[1] > 0.5:
        c = mix(c, FUR_LIGHT, 0.5)
    k = patch(p, bias)
    if k > 0:
        c = mix(c, mix(FUR_MID, FUR_DARK, 0.5 + 0.5 * fine), k * 0.8)
    return c


def painter(p, n, box, face, s, t):
    tag = box.tag
    w, h, d = box.size
    if tag in ("fur", "leg"):
        bone = box.bone.name
        bias = 0.0
        if bone == "body":
            bias = 0.12 if p[1] < 14 else -0.1   # more brown on the back, paler flanks
        if bone == "head":
            bias = -0.45                          # pale cheeks and sides
            if face == "top" or p[1] < 3.7:
                bias = 0.45                       # a brown cap
            if n[2] < -0.5 and p[1] > 4.5:
                return PINK + (255,)
        c = skin(p, n, bias)
        if bone.startswith("leg") and tag == "leg":
            c = shade(c, 0.97)
        return c + (255,)
    if tag == "belly":
        return mix(SKIN_LIGHT, PINK, 0.4) + (255,)
    if tag == "face":
        c = PINK
        lx = (s - 0.5) * w
        if face == "north":
            c = mix(PINK, SKIN_LIGHT, 0.25 * (1 - t))
            # darker brow shadow above the eyes
            if t < 0.28:
                c = mix(c, PINK_DEEP, 0.4)
        return c + (255,)
    if tag == "eye":
        if face != "north":
            return PINK_DEEP + (255,)
        lx, ly = (s - 0.5) * w, (t - 0.5) * h
        if (lx / 1.0) ** 2 + (ly / 1.0) ** 2 > 1.0:
            return PINK_DEEP + (255,)
        c = hexc("fbf3ea")
        if (lx / 0.7) ** 2 + (ly / 0.85) ** 2 <= 1.0:
            c = EYE
            if math.hypot(lx + 0.25, ly + 0.3) < 0.25:
                c = hexc("ffffff")
        return c + (255,)
    if tag == "snout":
        c = mix(PINK, hexc("f4b8b6"), 0.5)
        if face == "north":
            lx = (s - 0.5) * w
            ly = (t - 0.5) * h
            # two big nostrils on the flat disc, and a faint ring edge
            for cx in (-1.7, 1.7):
                if ((lx - cx) / 0.95) ** 2 + ((ly - 0.2) / 1.05) ** 2 <= 1.0:
                    return NOSTRIL + (255,)
            e = min(s * w, (1 - s) * w, t * h, (1 - t) * h)
            if e < 0.9:
                c = mix(c, PINK_DEEP, 0.55)
        elif face in ("top", "west", "east", "bottom"):
            c = shade(c, 0.93)
        return c + (255,)
    if tag == "chin":
        return mix(PINK, SKIN_LIGHT, 0.3) + (255,)
    if tag == "ear":
        # small round ear: pink inner disc ringed with fur on the two broad faces
        if face in ("west", "east"):
            lx, ly = (s - 0.5) * 2, (t - 0.5) * 2
            r = math.hypot(lx, ly)
            if r < 0.62:
                return mix(PINK, PINK_DEEP, 0.5) + (255,)
        return skin(p, n, 0.0) + (255,)
    if tag == "arm":
        return skin(p, n, 0.1) + (255,)
    if tag in ("hand", "foot"):
        c = mix(PINK, PINK_DEEP, 0.3 + 0.3 * t)
        if face == "bottom":
            c = PINK_DEEP
        return c + (255,)
    if tag == "tail":
        k = int(box.bone.name[-1])
        c = PINK if k % 2 else mix(PINK, PINK_DEEP, 0.55)   # banded corkscrew
        return c + (255,)
    return (255, 0, 255, 255)


# ---------------------------------------------------------------- animations
SIDES = (("left", 1), ("right", -1))


def tail_wobble(length, amp=1.0):
    return {
        "tail_2": {"rotation": loop_channel(length, 8, lambda ph: (6 * amp * sin(ph), 0, 5 * amp * sin(ph, 0.25)))},
        "tail_4": {"rotation": loop_channel(length, 8, lambda ph: (-9 * amp * sin(ph, 0.1), 0, 0))},
    }


# idle: sits upright on its haunches, arms resting forward, looks around, sniffs, scratches an ear
SIT = -24  # extra pitch of the torso while sitting
idle = {
    "base": {"position": const(4.0, (0, 3.0, 2.0))},
    "body": {"rotation": loop_channel(4.0, 8, lambda ph: (SIT + 1.2 * sin(ph, 0, 2), 0, 0))},
    "head": {"rotation": [kf(0, (SIT * -1 - 4, 0, 0)), kf(0.7, (SIT * -1 - 4, 24, 4)), kf(1.5, (SIT * -1 - 4, 24, 4)),
                          kf(1.7, (SIT * -1 + 2, 22, 4)), kf(1.85, (SIT * -1 - 8, 22, 4)),
                          kf(2.0, (SIT * -1 + 2, 22, 4)), kf(2.15, (SIT * -1 - 8, 22, 4)),
                          kf(2.5, (SIT * -1 - 4, -22, -4)), kf(3.4, (SIT * -1 - 4, -22, -4)),
                          kf(3.8, (SIT * -1 - 4, 0, 0)), kf(4.0, (SIT * -1 - 4, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.8, (0, 0, 0)), kf(0.9, (0, 28, 0)), kf(1.0, (0, 0, 0)),
                              kf(4.0, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(2.8, (0, 0, 0)), kf(2.9, (0, -28, 0)), kf(3.0, (0, 0, 0)),
                               kf(4.0, (0, 0, 0))]},
    "arm_left": {"rotation": loop_channel(4.0, 8, lambda ph: (SIT * -1 - 6 + 2 * sin(ph, 0, 2), 0, 0))},
    # the right hand comes up to scratch the cheek around t = 2.7
    "arm_right": {"rotation": [kf(0, (SIT * -1 - 6, 0, 0)), kf(2.2, (SIT * -1 - 6, 0, 0)), kf(2.6, (-95, 0, 10)),
                               kf(2.8, (-105, 0, 10)), kf(3.0, (-95, 0, 10)), kf(3.4, (SIT * -1 - 6, 0, 0)),
                               kf(4.0, (SIT * -1 - 6, 0, 0))]},
    "tail_1": {"rotation": const(4.0, (8, 0, 0))},
}
for side, sx in SIDES:
    idle[f"leg_{side}"] = {"rotation": const(4.0, (6, 0, 0))}
idle.update(tail_wobble(4.0))
M.anim("idle", 4.0, True, idle)


def walk_channels(length, swing, bounce, ear):
    """Knuckle-walk: the long arms plant and push in turn, the hind legs hop in a bunch."""
    ch = {
        "base": {"position": loop_channel(length, 8, lambda ph: (0, -bounce * abs(sin(ph, 0, 2)), 0))},
        "body": {"rotation": loop_channel(length, 8, lambda ph: (4.0 * sin(ph, 0.25, 2) + 4, 0, 4 * sin(ph)))},
        "head": {"rotation": loop_channel(length, 8, lambda ph: (-4 * sin(ph, 0.25, 2) - 4, -5 * sin(ph), 0))},
        "ear_left": {"rotation": loop_channel(length, 8, lambda ph: (0, ear * sin(ph, 0.2, 2), 0))},
        "ear_right": {"rotation": loop_channel(length, 8, lambda ph: (0, -ear * sin(ph, 0.2, 2), 0))},
        "tail_1": {"rotation": loop_channel(length, 8, lambda ph: (0, 6 * sin(ph, 0.1), 0))},
        "tail_3": {"rotation": loop_channel(length, 8, lambda ph: (7 * sin(ph, 0.1, 2), 0, 0))},
    }
    for side, sx in SIDES:
        off = 0.0 if sx > 0 else 0.5
        ch[f"arm_{side}"] = {"rotation": loop_channel(length, 8, lambda ph, o=off: (-4 + swing * sin(ph, o), 0, 0))}
        ch[f"leg_{side}"] = {"rotation": loop_channel(length, 8, lambda ph, o=off: (-swing * 0.45 * sin(ph, o + 0.1), 0, 0))}
        ch[f"shin_{side}"] = {"rotation": loop_channel(length, 8, lambda ph, o=off: (swing * 0.35 * (1 + sin(ph, o + 0.35)), 0, 0))}
    return ch


M.anim("walk", 0.8, True, walk_channels(0.8, 34, 0.8, 18))

# leap: crouch, spring with arms reaching and legs trailing, land and settle (one-shot)
leap = {
    "base": {"position": [kf(0, (0, 0, 0)), kf(0.14, (0, 2.0, 0)), kf(0.3, (0, -4.5, -1)), kf(0.5, (0, -2.5, 0)),
                          kf(0.64, (0, 1.5, 0)), kf(0.8, (0, 0, 0))]},
    "body": {"rotation": [kf(0, (0, 0, 0)), kf(0.14, (14, 0, 0)), kf(0.3, (-22, 0, 0)), kf(0.5, (-8, 0, 0)),
                          kf(0.64, (12, 0, 0)), kf(0.8, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.14, (-12, 0, 0)), kf(0.3, (16, 0, 0)), kf(0.64, (-6, 0, 0)),
                          kf(0.8, (0, 0, 0))]},
    "tail_2": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (-18, 0, 0)), kf(0.8, (0, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (0, 25, 0)), kf(0.8, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (0, -25, 0)), kf(0.8, (0, 0, 0))]},
}
for side, sx in SIDES:
    leap[f"arm_{side}"] = {"rotation": [kf(0, (0, 0, 0)), kf(0.14, (24, 0, 0)), kf(0.3, (-120, 0, sx * -8)),
                                        kf(0.5, (-70, 0, 0)), kf(0.64, (-20, 0, 0)), kf(0.8, (0, 0, 0))]}
    leap[f"leg_{side}"] = {"rotation": [kf(0, (0, 0, 0)), kf(0.14, (-20, 0, 0)), kf(0.3, (50, 0, 0)),
                                        kf(0.5, (20, 0, 0)), kf(0.64, (-16, 0, 0)), kf(0.8, (0, 0, 0))]}
    leap[f"shin_{side}"] = {"rotation": [kf(0, (0, 0, 0)), kf(0.14, (30, 0, 0)), kf(0.3, (-40, 0, 0)),
                                         kf(0.5, (0, 0, 0)), kf(0.64, (20, 0, 0)), kf(0.8, (0, 0, 0))]}
M.anim("leap", 0.8, False, leap)

# panic: a frantic scamper, ears pinned back, mouth-first low run
M.anim("panic", 0.5, True, walk_channels(0.5, 46, 1.4, -24))

# climb: upright against the wall, arms and legs reaching in turn
climb = {
    "body": {"rotation": const(0.9, (-26, 0, 0)), "position": const(0.9, (0, -2, 5))},
    "head": {"rotation": loop_channel(0.9, 6, lambda ph: (18 + 3 * sin(ph, 0, 2), 6 * sin(ph), 0))},
    "tail_1": {"rotation": const(0.9, (-10, 0, 0))},
}
for side, sx in SIDES:
    off = 0.0 if sx > 0 else 0.5
    climb[f"arm_{side}"] = {"rotation": loop_channel(0.9, 8, lambda ph, o=off: (-117 + 30 * sin(ph, o), 0, 0))}
    climb[f"leg_{side}"] = {"rotation": loop_channel(0.9, 8, lambda ph, o=off: (-32 - 30 * sin(ph, o + 0.5), 0, 0))}
    climb[f"shin_{side}"] = {"rotation": loop_channel(0.9, 8, lambda ph, o=off: (25 + 25 * sin(ph, o + 0.5), 0, 0))}
M.anim("climb", 0.9, True, climb)


if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
