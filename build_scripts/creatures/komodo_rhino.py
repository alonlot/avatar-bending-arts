"""Komodo rhino: model, texture and animations (creatures spec 3.7).

Run: python3 build_scripts/creatures/komodo_rhino.py
A heavy, low, plated lizard with splayed legs, a rhino's horn on the snout (and a smaller one
behind it), bony ridge plates along the spine and a long tail ending in a club. Grey-green
scales, a paler belly, lighter dorsal plates, ivory horns, amber eyes. Fire Nation saddle: red leather with gold trim.
Original design in the show's style.
"""

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, hash_noise  # noqa: E402
from anim_util import kf, loop_channel, sin, slab_body, is_lower_ledge  # noqa: E402

M = Model("komodo_rhino", "KomodoRhino", (128, 208))

BODY_CY, BODY_HH, BODY_HW, BODY_HL = -13.0, 8.0, 9.5, 15.0
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, BODY_CY, 0))
slab_body(M, "body", 0, BODY_HH, BODY_HW, BODY_HL, 4, tag="scale")
for z, w in ((-11, 5), (-6, 6), (-1, 7), (4, 6), (9, 5)):
    M.box("body", (-w / 2, -BODY_HH - 2.5, z), (w, 3, 4), tag="ridge")

LEGS = []
for pos, z in (("front", -9), ("back", 9)):
    for side, sx in (("left", 1), ("right", -1)):
        n = f"leg_{pos}_{side}"
        LEGS.append(n)
        # a sprawl: the upper leg goes out to the side, the elbow bends outward, the lower leg comes down
        M.bone(n, "base", pivot=(sx * 7, -8, z))
        M.box(n, (0 if sx > 0 else -9, -3, -3), (9, 5, 6), tag="scale")
        M.bone(f"{n}_lower", n, pivot=(sx * 9, 0, 0), rot=(22 if pos == "front" else -22, 0, sx * -16))
        M.box(f"{n}_lower", (-3, -2, -3), (6, 10, 6), tag="scale")
        for tx in (-2.5, -0.5, 1.5):
            M.box(f"{n}_lower", (tx, 8.5, -5), (1, 1, 3), tag="claw")

M.bone("head", "body", pivot=(0, -1, -BODY_HL + 1))
M.box("head", (-5, -4.5, -10), (10, 8, 10), tag="scale")
M.box("head", (-3.5, -3, -16), (7, 5, 6), tag="scale")  # a long lizard snout
M.box("head", (-3, -2.5, -21), (6, 4, 5), tag="scale")
M.box("head", (-2, -7, -19), (4, 4, 5), tag="horn")  # the horn, twice the size
M.box("head", (-1.5, -12, -18.5), (3, 5, 3), tag="horn")
M.box("head", (-1, -17, -18), (2, 5, 2), tag="horn")
M.box("head", (-0.5, -20, -17.5), (1, 3, 1), tag="horn")
M.box("head", (-1.5, -8, -9), (3, 3, 3), tag="horn")
M.box("head", (-5.5, -6, -4), (11, 2, 4), tag="plate")  # a bony frill behind the eyes
M.bone("jaw", "head", pivot=(0, 3.5, -6))
M.box("jaw", (-4, 0, -9), (8, 2.5, 10), tag="belly")

M.bone("tail", "body", pivot=(0, -2, BODY_HL - 1))
M.box("tail", (-4, -3, 0), (8, 6, 11), tag="scale")
M.bone("tail_mid", "tail", pivot=(0, 0.5, 10))
M.box("tail_mid", (-2.5, -2, 0), (5, 4, 10), tag="scale")
M.bone("tail_club", "tail_mid", pivot=(0, 0, 9.5))
M.box("tail_club", (-3.5, -2.5, 0), (7, 5, 5), tag="plate")

M.bone("saddle", "body", pivot=(0, -BODY_HH, -1))
M.box("saddle", (-6, -1.5, -6), (12, 1.5, 12), tag="saddle")
M.box("saddle", (-6, -4, 5), (12, 3, 1.5), tag="saddle_back")
M.box("saddle", (-7, 0, -4), (1, 8, 9), tag="saddle_flap")
M.box("saddle", (6, 0, -4), (1, 8, 9), tag="saddle_flap")
M.bone("reins", "head", pivot=(0, -2, -10))
M.box("reins", (-4.8, 0, 0), (0.5, 0.5, 15), tag="rein")
M.box("reins", (4.3, 0, 0), (0.5, 0.5, 15), tag="rein")

SCALE = hexc("7f9468")
SCALE_DARK = hexc("55693f")
BELLY = hexc("c3c096")
PLATE = hexc("4d5a3c")
RIDGE = hexc("a9b78e")
HORN = hexc("ebdec2")
HORN_DARK = hexc("b9a682")
EYE = hexc("f0a426")
CLAW = hexc("2a2220")
RED = hexc("a8281f")
RED_DARK = hexc("6e1812")
GOLD = hexc("d8aa3e")


def scales(p, n):
    # round scales in a staggered grid, each with a lighter top and darker rim
    gx, gz = p[0] / 1.6, (p[2] + (0.8 if int(p[1]) % 2 else 0)) / 1.6
    fx, fz = gx - int(gx // 1) - 0.5, gz - int(gz // 1) - 0.5
    rim = (fx * fx + fz * fz) > 0.16
    c = mix(SCALE, SCALE_DARK, 0.45 if rim else 0.1 * smooth_noise3(p, 2.0, seed=17))
    if n[1] > 0.4 or (p[1] - 24) > BODY_CY + 3:
        c = mix(c, BELLY, 0.75 if n[1] > 0.4 else 0.35)
    return c


def painter(p, n, box, face, s, t):
    tag = box.tag
    if tag == "scale":
        c = scales(p, n)
        if box.bone.name == "body" and face == "top" and is_lower_ledge(box, -BODY_HH):
            c = shade(c, 0.8)
        if box.bone.name == "head" and face in ("west", "east") and box.size[2] == 10:
            if 0.55 < (s if face == "east" else 1 - s) < 0.72 and 0.18 < t < 0.38:
                c = EYE if abs(((s if face == "east" else 1 - s) - 0.635)) > 0.03 else hexc("1a1210")
        if box.bone.name == "head" and face == "north" and box.size[2] == 5:
            for nx in (-2.0, 2.0):
                if abs(p[0] - nx) < 0.6 and 0.35 < t < 0.55:
                    c = hexc("1a1210")
        return c + (255,)
    if tag == "belly":
        c = mix(BELLY, SCALE, 0.25 * smooth_noise3(p, 2.0, seed=3))
        if face == "north" and t < 0.25:
            c = hexc("6b2c2a")
        return c + (255,)
    if tag == "plate":
        c = mix(PLATE, SCALE_DARK, 0.3 * smooth_noise3(p, 1.5, seed=9))
        if face == "top":
            c = shade(c, 1.15)
        return c + (255,)
    if tag == "ridge":
        c = mix(RIDGE, SCALE, 0.35 * smooth_noise3(p, 1.5, seed=5))
        if face == "top":
            c = shade(c, 1.12)
        return c + (255,)
    if tag == "horn":
        return mix(HORN, HORN_DARK, 0.5 * t) + (255,)
    if tag == "claw":
        return CLAW + (255,)
    if tag in ("saddle", "saddle_back"):
        c = mix(RED, RED_DARK, 0.2 * smooth_noise3(p, 2.5, seed=4))
        if face == "top" and (s < 0.08 or s > 0.92 or t < 0.08 or t > 0.92):
            c = GOLD
        if tag == "saddle_back" and face == "north" and abs(s - 0.5) < 0.12 and 0.2 < t < 0.8:
            c = GOLD  # a flame crest
        return c + (255,)
    if tag == "saddle_flap":
        c = mix(RED, RED_DARK, 0.35 * t)
        if t > 0.86:
            c = GOLD
        return c + (255,)
    if tag == "rein":
        return RED_DARK + (255,)
    return (255, 0, 255, 255)


def walk(length, swing):
    ch = {}
    phase = {"leg_front_left": 0.0, "leg_back_right": 0.0, "leg_front_right": 0.5, "leg_back_left": 0.5}
    for leg, off in phase.items():
        sx = 1 if leg.endswith("left") else -1
        # a lizard's legs swing forward and back around the vertical axis, lifting as they come forward
        ch[leg] = {"rotation": loop_channel(length, 8, lambda ph, o=off, sx=sx: (0, swing * sin(ph, o) * sx, -sx * max(0.0, 14 * sin(ph, o + 0.25))))}
        ch[f"{leg}_lower"] = {"rotation": loop_channel(length, 8, lambda ph, o=off: (swing * 0.6 * sin(ph, o), 0, 0))}
    # the whole body snakes from side to side, the tail counter-swinging
    ch["body"] = {"rotation": loop_channel(length, 8, lambda ph: (0, 7 * sin(ph), 0))}
    ch["head"] = {"rotation": loop_channel(length, 8, lambda ph: (0, -6 * sin(ph), 0))}
    ch["tail"] = {"rotation": loop_channel(length, 8, lambda ph: (0, -12 * sin(ph, 0.1), 0))}
    ch["tail_mid"] = {"rotation": loop_channel(length, 8, lambda ph: (0, -14 * sin(ph, 0.25), 0))}
    ch["tail_club"] = {"rotation": loop_channel(length, 8, lambda ph: (0, -10 * sin(ph, 0.4), 0))}
    return ch


M.anim("walk", 1.4, True, walk(1.4, 26))
M.anim("idle", 4.0, True, {
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(1.2, (-4, 12, 0)), kf(2.6, (2, -10, 0)), kf(4.0, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(3.0, (0, 0, 0)), kf(3.15, (10, 0, 0)), kf(3.3, (0, 0, 0)), kf(4.0, (0, 0, 0))]},
    "tail": {"rotation": loop_channel(4.0, 8, lambda ph: (0, 8 * sin(ph), 0))},
    "tail_mid": {"rotation": loop_channel(4.0, 8, lambda ph: (0, 10 * sin(ph, 0.15), 0))},
    "tail_club": {"rotation": loop_channel(4.0, 8, lambda ph: (0, 8 * sin(ph, 0.3), 0))},
    "body": {"scale": loop_channel(4.0, 8, lambda ph: (1 + 0.015 * sin(ph), 1 + 0.02 * sin(ph), 1))},
})
M.anim("call", 1.2, False, {  # the bellow: head up, jaw wide
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (-25, 0, 0)), kf(0.9, (-22, 0, 0)), kf(1.2, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.3, (35, 0, 0)), kf(0.9, (30, 0, 0)), kf(1.2, (0, 0, 0))]},
})
M.anim("attack", 0.8, False, {  # head down, horn up: the ram
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (25, 0, 0)), kf(0.4, (-30, 0, 0), "linear"), kf(0.8, (0, 0, 0))]},
    "body": {"position": [kf(0, (0, 0, 0)), kf(0.2, (0, 1, 2)), kf(0.4, (0, -1, -3), "linear"), kf(0.8, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(0.4, (-15, 0, 0)), kf(0.8, (0, 0, 0))]},
})
M.anim("rear", 1.0, True, {
    "body": {"rotation": loop_channel(1.0, 2, lambda ph: (-20, 0, 0))},
    "head": {"rotation": loop_channel(1.0, 4, lambda ph: (-10 + 6 * sin(ph), 0, 0))},
    "jaw": {"rotation": loop_channel(1.0, 4, lambda ph: (25, 0, 0))},
})

if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
