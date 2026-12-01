"""Ostrich horse: model, texture and animations (creatures spec 3.4).

Run: python3 build_scripts/creatures/ostrich_horse.py
A tall flightless bird body with long yellow legs and three-toed feet, carrying a horse's neck
and head with a dark mane: tan coat on the head and neck, warm brown plumage with darker folded
wings, a cream breast, a dark tail plume. Original design in the show's style.
"""

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, hash_noise  # noqa: E402
from anim_util import kf, loop_channel, sin, cos, slab_body, is_lower_ledge  # noqa: E402

M = Model("ostrich_horse", "OstrichHorse", (128, 128))

HIP_Y = -20
BODY_CY, BODY_HH, BODY_HW, BODY_HL = -25.0, 7.0, 8.0, 12.0
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, BODY_CY, 0))
slab_body(M, "body", 0, BODY_HH, BODY_HW, BODY_HL, 4, tag="plume")
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"wing_{side}", "body", pivot=(sx * (BODY_HW - 0.3), -4, -5), rot=(8, 0, sx * -6))
    M.box(f"wing_{side}", (-0.5 if sx > 0 else -1.5, 0, 0), (2, 9, 16), tag="wing")
M.bone("tail", "body", pivot=(0, -3, BODY_HL - 1), rot=(35, 0, 0))
M.box("tail", (-4, -3, 0), (8, 6, 7), tag="tailplume")

# legs: feathered thigh, long scaly shin, three forward toes and a back toe
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"thigh_{side}", "base", pivot=(sx * 4.5, HIP_Y, 1))
    M.box(f"thigh_{side}", (-2.5, -1, -3), (5, 9, 6), tag="thigh")
    M.bone(f"shin_{side}", f"thigh_{side}", pivot=(0, 8, 1))
    M.box(f"shin_{side}", (-1, 0, -1), (2, 11, 2), tag="shin")
    M.bone(f"foot_{side}", f"shin_{side}", pivot=(0, 11, 0))
    for tx, rz in ((-1.6, -18), (0, 0), (1.6, 18)):
        M.box(f"foot_{side}", (tx - 0.5, 0, -4.5), (1, 1, 5), tag="toe")
    M.box(f"foot_{side}", (-0.5, 0, 0), (1, 1, 2), tag="toe")

# neck leans forward; the head is a horse's, long in the face
M.bone("neck", "body", pivot=(0, -4, -BODY_HL + 2), rot=(28, 0, 0))
M.box("neck", (-2.5, -16, -2.5), (5, 17, 5), tag="coat")
M.box("neck", (-0.5, -17, 1.5), (1, 15, 3), tag="mane")
M.bone("head", "neck", pivot=(0, -16, 0), rot=(-38, 0, 0))
M.box("head", (-3, -4, -9), (6, 7, 10), tag="coat")
M.box("head", (-2.5, -2.5, -13), (5, 5, 4), tag="muzzle")
M.box("head", (-0.5, -6, -6), (1, 2, 7), tag="mane")  # forelock
M.bone("jaw", "head", pivot=(0, 2.5, -2))
M.box("jaw", (-2, 0, -10.5), (4, 2, 10), tag="muzzle")
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"ear_{side}", "head", pivot=(sx * 2, -4, -1), rot=(-10, 0, sx * -15))
    M.box(f"ear_{side}", (-0.5, -4, -1), (1.5, 4, 2), tag="ear")

# saddle (Earth Kingdom: green-dyed leather, brass studs) and reins
M.bone("saddle", "body", pivot=(0, -BODY_HH, -1))
M.box("saddle", (-5, -1, -5), (10, 1, 11), tag="saddle")
M.box("saddle", (-1.5, -3, -5.5), (3, 2, 2), tag="saddle_horn")
M.box("saddle", (-6, 0, -3), (1, 7, 7), tag="saddle_flap")
M.box("saddle", (5, 0, -3), (1, 7, 7), tag="saddle_flap")
M.bone("reins", "head", pivot=(0, 0, -8))
M.box("reins", (-3.3, 0, 0), (0.5, 0.5, 12), tag="rein")
M.box("reins", (2.8, 0, 0), (0.5, 0.5, 12), tag="rein")

# ---------------------------------------------------------------- texture
COAT = hexc("caa06a")
COAT_DARK = hexc("a47a48")
PLUME = hexc("9a6a40")
PLUME_DARK = hexc("6c4528")
BREAST = hexc("e8d6b4")
WING = hexc("5e3c24")
WING_EDGE = hexc("8a6240")
MANE = hexc("2c221e")
MUZZLE = hexc("8e6a48")
SHIN = hexc("e2b84a")
SHIN_DARK = hexc("b88a2c")
CLAW = hexc("3a302a")
EYE = hexc("1c1410")
LEATHER = hexc("4d6a3a")
LEATHER_DARK = hexc("2f4424")
BRASS = hexc("d0a84c")


def feather(p, base, dark, scale=2.0):
    """Scalloped feather rows: a darker crescent at the lower edge of each overlapping feather."""
    row = (-p[1]) / scale
    off = 0.5 * (math.floor(row) % 2)
    u = p[2] / scale + off
    fy = row - math.floor(row)
    fx = (u - math.floor(u)) - 0.5
    edge = fy < 0.25 and abs(fx) < 0.45
    c = mix(base, dark, 0.55 if edge else 0.08 * smooth_noise3(p, 3.0, seed=4))
    return c


def painter(p, n, box, face, s, t):
    tag = box.tag
    w, h, d = box.size
    if tag == "plume":
        c = feather(p, PLUME, PLUME_DARK)
        # cream breast on the front-lower body
        if p[2] < -4 and p[1] - 24 > BODY_CY - 1:
            c = mix(c, BREAST, 0.85)
        if n[1] > 0.5:
            c = shade(c, 0.85)
        if face == "top" and box.bone.name == "body" and is_lower_ledge(box, -BODY_HH):
            c = shade(c, 0.78)
        return c + (255,)
    if tag == "wing":
        c = feather(p, WING, WING_EDGE, 1.6)
        if face in ("south",) or t > 0.85:
            c = WING_EDGE
        return c + (255,)
    if tag == "tailplume":
        c = mix(MANE, PLUME_DARK, 0.4 * smooth_noise3(p, 1.5, seed=8))
        if face == "south" and hash_noise(int(s * 8), seed=3) > 0.6 and t > 0.7:
            return (0, 0, 0, 0)
        return c + (255,)
    if tag == "thigh":
        c = feather(p, PLUME, PLUME_DARK, 1.5)
        if face == "bottom":
            return (0, 0, 0, 0)
        if face not in ("top",) and t > 0.8 and hash_noise(int(s * 6), seed=int(abs(p[0]) * 3)) > 0.5:
            return (0, 0, 0, 0)
        return c + (255,)
    if tag == "shin":
        c = mix(SHIN, SHIN_DARK, 0.45 if (int(-p[1]) % 2 == 0) else 0.1)  # scale rings
        return c + (255,)
    if tag == "toe":
        c = SHIN if s < 0.7 else CLAW
        if face == "north":
            c = CLAW
        return c + (255,)
    if tag in ("coat", "muzzle", "ear"):
        c = mix(COAT, COAT_DARK, 0.15 * smooth_noise3(p, 2.5, seed=6))
        if tag == "muzzle":
            c = mix(c, MUZZLE, 0.6)
            if face == "north" and box.bone.name == "head":
                for nx in (-1.2, 1.2):
                    if abs(p[0] - nx) < 0.6 and abs(t - 0.4) < 0.15:
                        c = EYE
        if tag == "ear" and face in ("north",):
            c = shade(c, 0.75)
        if box.bone.name == "head" and tag == "coat" and face in ("west", "east"):
            # eyes high on the side of the head, a little forward
            if 0.15 < s < 0.35 and 0.2 < t < 0.42 if face == "east" else 0.65 < s < 0.85 and 0.2 < t < 0.42:
                c = EYE
        if n[1] > 0.5:
            c = shade(c, 0.85)
        return c + (255,)
    if tag == "mane":
        c = mix(MANE, hexc("4a3a32"), 0.3 * smooth_noise3(p, 1.2, seed=2))
        return c + (255,)
    if tag == "saddle":
        c = mix(LEATHER, LEATHER_DARK, 0.25)
        if face == "top" and (s < 0.1 or s > 0.9 or t < 0.1 or t > 0.9):
            c = BRASS
        return c + (255,)
    if tag == "saddle_horn":
        return BRASS + (255,)
    if tag == "saddle_flap":
        return mix(LEATHER, LEATHER_DARK, 0.4 * t) + (255,)
    if tag == "rein":
        return LEATHER_DARK + (255,)
    return (255, 0, 255, 255)


# ---------------------------------------------------------------- animations
def walk(length, swing):
    ch = {}
    for side, off in (("left", 0.0), ("right", 0.5)):
        ch[f"thigh_{side}"] = {"rotation": loop_channel(length, 8, lambda ph, o=off: (swing * sin(ph, o), 0, 0))}
        # the shin folds back while the leg swings forward, then straightens to push
        ch[f"shin_{side}"] = {"rotation": loop_channel(length, 8, lambda ph, o=off: (max(0.0, 40 * sin(ph, o + 0.25)), 0, 0))}
        ch[f"foot_{side}"] = {"rotation": loop_channel(length, 8, lambda ph, o=off: (-max(0.0, 30 * sin(ph, o + 0.25)), 0, 0))}
    # the bird's head bob: the neck pumps forward and back twice per stride
    ch["neck"] = {"rotation": loop_channel(length, 8, lambda ph: (7 * sin(ph, 0, 2), 0, 0))}
    ch["head"] = {"rotation": loop_channel(length, 8, lambda ph: (-6 * sin(ph, 0, 2), 0, 0))}
    ch["body"] = {"position": loop_channel(length, 8, lambda ph: (0, 0.8 * abs(sin(ph)), 0)),
                  "rotation": loop_channel(length, 8, lambda ph: (0, 0, 3 * sin(ph)))}
    ch["tail"] = {"rotation": loop_channel(length, 8, lambda ph: (5 * sin(ph, 0, 2), 0, 0))}
    ch["wing_left"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 0, -4 * sin(ph, 0, 2)))}
    ch["wing_right"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 0, 4 * sin(ph, 0, 2)))}
    ch["reins"] = {"rotation": loop_channel(length, 8, lambda ph: (3 * sin(ph, 0, 2), 0, 0))}
    return ch


M.anim("walk", 1.0, True, walk(1.0, 34))
M.anim("idle", 4.0, True, {
    "neck": {"rotation": [kf(0, (0, 0, 0)), kf(1.0, (-6, 8, 0)), kf(2.2, (4, -10, 0)), kf(3.2, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(1.0, (5, 6, 0)), kf(2.2, (-4, -8, 0)), kf(3.2, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(2.8, (0, 0, 0)), kf(2.95, (10, 8, 0)), kf(3.1, (0, -8, 0)), kf(3.3, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "wing_left": {"rotation": [kf(0, (0, 0, 0)), kf(1.6, (0, 0, 0)), kf(1.75, (0, 0, -18)), kf(1.95, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "wing_right": {"rotation": [kf(0, (0, 0, 0)), kf(1.6, (0, 0, 0)), kf(1.75, (0, 0, 18)), kf(1.95, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "ear_left": {"rotation": loop_channel(4.0, 4, lambda ph: (0, 0, -6 * sin(ph)))},
    "ear_right": {"rotation": loop_channel(4.0, 4, lambda ph: (0, 0, 6 * sin(ph)))},
    "body": {"position": loop_channel(4.0, 8, lambda ph: (0, 0.3 * sin(ph), 0))},
})
# a call: neck up, beak-mouth open, wings flare
M.anim("call", 1.2, False, {
    "neck": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (-22, 0, 0)), kf(0.9, (-20, 0, 0)), kf(1.2, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (-10, 0, 0)), kf(0.9, (-8, 0, 0)), kf(1.2, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (25, 0, 0)), kf(0.55, (10, 0, 0)), kf(0.75, (25, 0, 0)), kf(1.2, (0, 0, 0))]},
    "wing_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (0, 0, -35)), kf(0.9, (0, 0, -30)), kf(1.2, (0, 0, 0))]},
    "wing_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (0, 0, 35)), kf(0.9, (0, 0, 30)), kf(1.2, (0, 0, 0))]},
})
# kick: a forward strike with one leg (its attack)
M.anim("attack", 0.7, False, {
    "thigh_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (35, 0, 0)), kf(0.35, (-55, 0, 0), "linear"), kf(0.7, (0, 0, 0))]},
    "shin_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (60, 0, 0)), kf(0.35, (0, 0, 0), "linear"), kf(0.7, (0, 0, 0))]},
    "neck": {"rotation": [kf(0, (0, 0, 0)), kf(0.25, (-12, 0, 0)), kf(0.7, (0, 0, 0))]},
})
# rear: up on the haunches, wings out (vanilla's standing)
M.anim("rear", 1.0, True, {
    "body": {"rotation": loop_channel(1.0, 2, lambda ph: (-30, 0, 0))},
    "neck": {"rotation": loop_channel(1.0, 4, lambda ph: (-15 + 4 * sin(ph), 0, 0))},
    "wing_left": {"rotation": loop_channel(1.0, 4, lambda ph: (0, 0, -40 - 15 * sin(ph, 0, 2)))},
    "wing_right": {"rotation": loop_channel(1.0, 4, lambda ph: (0, 0, 40 + 15 * sin(ph, 0, 2)))},
})

if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
