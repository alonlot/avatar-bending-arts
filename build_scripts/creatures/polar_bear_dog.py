"""Polar bear dog: model, texture and animations (creatures spec 3.5).

Run: python3 build_scripts/creatures/polar_bear_dog.py
A huge white bear's body with a dog's long muzzle, tall pointed ears and a curled bushy tail;
a thick ruff at the neck. Water Tribe saddle: blue-dyed leather with white fur trim.
Original design in the show's style.
"""

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, hash_noise  # noqa: E402
from anim_util import kf, loop_channel, sin, slab_body, is_lower_ledge  # noqa: E402

M = Model("polar_bear_dog", "PolarBearDog", (128, 192))

LEG_H = 12
BODY_CY, BODY_HH, BODY_HW, BODY_HL = -20.0, 8.0, 9.0, 15.0
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, BODY_CY, 0))
slab_body(M, "body", 0, BODY_HH, BODY_HW, BODY_HL, 4, tag="fur")
# a thick ruff behind the head and a raised shoulder hump
M.box("body", (-8, -10, -14), (16, 6, 9), tag="fur")
M.box("body", (-9.5, -7, -15.5), (19, 13, 4), inflate=0.5, tag="ruff")

LEGS = {}
for pos, z in (("front", -9), ("back", 9)):
    for side, sx in (("left", 1), ("right", -1)):
        n = f"leg_{pos}_{side}"
        LEGS[n] = (pos, side)
        M.bone(n, "base", pivot=(sx * 5.5, -LEG_H, z))
        M.box(n, (-3.5, 0, -3.5), (7, LEG_H, 7), tag="leg")
        M.box(n, (-3.5, LEG_H - 2, -4.5), (7, 2, 2), tag="paw")

M.bone("head", "body", pivot=(0, -4, -BODY_HL + 1))
M.box("head", (-5, -6, -8), (10, 9, 9), tag="fur")
M.box("head", (-3, -3, -14), (6, 4, 6), tag="muzzle")
M.box("head", (-1.5, -3.6, -14.6), (3, 2, 1), tag="nose")
M.bone("jaw", "head", pivot=(0, 1, -7))
M.box("jaw", (-2.5, 0, -7), (5, 2, 7), tag="muzzle")
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"ear_{side}", "head", pivot=(sx * 3.5, -6, -3), rot=(-8, 0, sx * -12))
    M.box(f"ear_{side}", (-1.5, -5, -0.5), (3, 5, 2), tag="ear")

M.bone("tail", "body", pivot=(0, -6, BODY_HL - 1), rot=(-50, 0, 0))
M.box("tail", (-2.5, -2.5, 0), (5, 5, 6), tag="fur")
M.bone("tail_tip", "tail", pivot=(0, 0, 5.5), rot=(-45, 0, 0))
M.box("tail_tip", (-2, -2, 0), (4, 4, 5), tag="fur")

M.bone("saddle", "body", pivot=(0, -BODY_HH, 0))
M.box("saddle", (-6, -1, -6), (12, 1, 12), tag="saddle")
M.box("saddle", (-6.5, -2, -6.5), (13, 1, 2), tag="saddle_trim")
M.box("saddle", (-6.5, -2, 5), (13, 1, 2), tag="saddle_trim")
M.box("saddle", (-7, 0, -4), (1, 8, 9), tag="saddle_flap")
M.box("saddle", (6, 0, -4), (1, 8, 9), tag="saddle_flap")
M.bone("reins", "head", pivot=(0, -1, -10))
M.box("reins", (-3.3, 0, 0), (0.5, 0.5, 14), tag="rein")
M.box("reins", (2.8, 0, 0), (0.5, 0.5, 14), tag="rein")

FUR = hexc("f6f6f1")
FUR_SHADE = hexc("d6dde2")
NOSE = hexc("1e1c1e")
EYE = hexc("1a1614")
INNER_EAR = hexc("c9b8b4")
PAD = hexc("4a4446")
LEATHER = hexc("2f5a8c")
LEATHER_DARK = hexc("1f3c60")
TRIM = hexc("f2f0ea")


def fur(p, n):
    strand = smooth_noise3((p[0] * 1.5, p[1] * 0.3, p[2] * 1.5), 1.5, seed=13)
    c = shade(FUR, 0.96 + 0.04 * strand)
    low = max(0.0, min(1.0, (p[1] - 24 + 10) / 10.0))  # the lower body and legs a touch cooler
    c = mix(c, FUR_SHADE, 0.35 * low)
    if n[1] > 0.5:
        c = mix(c, FUR_SHADE, 0.6)
    return c


def painter(p, n, box, face, s, t):
    tag = box.tag
    if tag in ("fur", "leg", "ruff"):
        c = fur(p, n)
        if box.bone.name == "body" and face == "top" and tag == "fur" and is_lower_ledge(box, -BODY_HH) and box.size[0] > 16:
            c = shade(c, 0.78)
        if tag == "ruff":
            if face == "bottom":
                return (0, 0, 0, 0)
            if face in ("north", "south", "west", "east") and t > 0.75 and hash_noise(int(s * 12), seed=7) > 0.45:
                return (0, 0, 0, 0)
        if box.bone.name == "head" and face == "north":
            for ex in (-2.6, 2.6):
                if abs(p[0] - ex) < 0.9 and 0.38 < t < 0.6:
                    c = EYE
        return c + (255,)
    if tag == "muzzle":
        c = shade(fur(p, n), 0.97)
        if box.bone.name == "jaw" and face == "north" and t < 0.3:
            c = hexc("6d5f5f")
        return c + (255,)
    if tag == "nose":
        return NOSE + (255,)
    if tag == "ear":
        c = fur(p, n)
        if face == "north" and 0.2 < s < 0.8 and t > 0.25:
            c = INNER_EAR
        return c + (255,)
    if tag == "paw":
        c = fur(p, n)
        if face == "north" and t > 0.5:
            c = PAD if int(s * 7) % 2 == 0 else shade(c, 0.9)
        return c + (255,)
    if tag == "saddle":
        c = mix(LEATHER, LEATHER_DARK, 0.2 * smooth_noise3(p, 3, seed=2))
        if face == "top" and (int(s * 12) % 4 == 0):
            c = LEATHER_DARK
        return c + (255,)
    if tag == "saddle_trim":
        return mix(TRIM, FUR_SHADE, 0.3 * hash_noise(int(s * 13), seed=5)) + (255,)
    if tag == "saddle_flap":
        c = mix(LEATHER, LEATHER_DARK, 0.3 * t)
        if t > 0.85:
            c = TRIM
        return c + (255,)
    if tag == "rein":
        return LEATHER_DARK + (255,)
    return (255, 0, 255, 255)


def walk(length, swing):
    ch = {}
    phase = {"leg_front_left": 0.0, "leg_back_right": 0.0, "leg_front_right": 0.5, "leg_back_left": 0.5}
    for leg, off in phase.items():
        ch[leg] = {"rotation": loop_channel(length, 8, lambda ph, o=off: (swing * sin(ph, o), 0, 0)),
                   "position": loop_channel(length, 8, lambda ph, o=off: (0, max(0.0, 1.0 * sin(ph, o + 0.25)), 0))}
    ch["body"] = {"position": loop_channel(length, 8, lambda ph: (0, 0.5 * sin(ph, 0, 2), 0)),
                  "rotation": loop_channel(length, 8, lambda ph: (0, 2 * sin(ph), 2.5 * sin(ph)))}
    ch["head"] = {"rotation": loop_channel(length, 8, lambda ph: (3 * sin(ph, 0.2, 2), 0, 0))}
    ch["tail"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 12 * sin(ph), 0))}
    return ch


M.anim("walk", 1.2, True, walk(1.2, 30))
M.anim("idle", 3.0, True, {
    "tail": {"rotation": loop_channel(3.0, 12, lambda ph: (0, 22 * sin(ph, 0, 3), 0))},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.8, (4, 10, 0)), kf(1.8, (-3, -8, 4)), kf(3.0, (0, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(2.0, (0, 0, 0)), kf(2.12, (-15, 0, -10)), kf(2.3, (0, 0, 0)), kf(3.0, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.6, (0, 0, 0)), kf(0.72, (-15, 0, 10)), kf(0.9, (0, 0, 0)), kf(3.0, (0, 0, 0))]},
    "body": {"scale": loop_channel(3.0, 6, lambda ph: (1 + 0.01 * sin(ph), 1 + 0.02 * sin(ph), 1))},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(1.2, (0, 0, 0)), kf(1.4, (14, 0, 0)), kf(2.2, (14, 0, 0)), kf(2.4, (0, 0, 0)), kf(3.0, (0, 0, 0))]},
})
M.anim("call", 0.9, False, {  # the bark
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.15, (-14, 0, 0)), kf(0.3, (4, 0, 0)), kf(0.45, (-12, 0, 0)), kf(0.6, (4, 0, 0)), kf(0.9, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.15, (30, 0, 0)), kf(0.3, (0, 0, 0)), kf(0.45, (28, 0, 0)), kf(0.6, (0, 0, 0)), kf(0.9, (0, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.15, (-20, 0, 0)), kf(0.9, (0, 0, 0))]},
    "ear_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.15, (-20, 0, 0)), kf(0.9, (0, 0, 0))]},
})
M.anim("attack", 0.6, False, {  # lunge and bite
    "body": {"position": [kf(0, (0, 0, 0)), kf(0.15, (0, 0, 2)), kf(0.3, (0, 0, -3), "linear"), kf(0.6, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.15, (-15, 0, 0)), kf(0.3, (12, 0, 0), "linear"), kf(0.6, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.15, (40, 0, 0)), kf(0.3, (0, 0, 0), "linear"), kf(0.6, (0, 0, 0))]},
    "leg_front_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (-30, 0, 0)), kf(0.6, (0, 0, 0))]},
    "leg_front_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (-30, 0, 0)), kf(0.6, (0, 0, 0))]},
})
M.anim("rear", 1.0, True, {
    "body": {"rotation": loop_channel(1.0, 2, lambda ph: (-35, 0, 0))},
    "head": {"rotation": loop_channel(1.0, 4, lambda ph: (20 + 5 * sin(ph), 0, 0))},
    "jaw": {"rotation": loop_channel(1.0, 4, lambda ph: (20 + 10 * sin(ph, 0, 2), 0, 0))},
    "leg_front_left": {"rotation": loop_channel(1.0, 4, lambda ph: (-50 + 20 * sin(ph, 0, 2), 0, 0))},
    "leg_front_right": {"rotation": loop_channel(1.0, 4, lambda ph: (-50 - 20 * sin(ph, 0, 2), 0, 0))},
})

if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
