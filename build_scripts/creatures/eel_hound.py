"""Eel hound: model, texture and animations (creatures spec 3.6).

Run: python3 build_scripts/creatures/eel_hound.py
A long eel body in five segments with four flipper-legs, a broad flat seal-like head with
whiskers, a fin crest along the spine and a paddle tail fin. Dark sea-blue back fading to a pale
belly, teal fins. Water Tribe saddle: blue leather with white trim. Original design.
"""

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, hash_noise  # noqa: E402
from anim_util import kf, loop_channel, sin  # noqa: E402

M = Model("eel_hound", "EelHound", (128, 128))

Y = -9  # body centre height (base space)
M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, Y, -4))
M.box("body", (-6, -5, -8), (12, 10, 16), tag="skin")
M.box("body", (-0.5, -8, -7), (1, 3, 14), tag="fin")
M.bone("neck", "body", pivot=(0, -1, -8))
M.box("neck", (-5, -4.5, -8), (10, 9, 8), tag="skin")
M.box("neck", (-0.5, -7, -7), (1, 3, 6), tag="fin")
M.bone("head", "neck", pivot=(0, -1, -8))
M.box("head", (-7, -4.5, -10), (14, 9, 10), tag="skin")          # broad skull
M.box("head", (-5.5, -2.5, -15), (11, 6, 5), tag="skin")          # blunt hound muzzle
M.box("head", (-7.4, -5.2, -9), (14.8, 1.2, 4), tag="brow")       # heavy brow over the eyes
for side, sx in (("left", 1), ("right", -1)):
    M.box("head", (sx * 5.5 - (0 if sx > 0 else 4), 1.5, -14.5), (4, 0, 1), tag="whisker")
    M.box("head", (7.0 if sx > 0 else -8.6, -3.5, -4.5), (1.6, 6, 3.5), tag="ear")   # a drooping hound ear
M.bone("jaw", "head", pivot=(0, 3.5, -5))
M.box("jaw", (-5, 0, -10), (10, 2.5, 10), tag="belly")
M.bone("body_mid", "body", pivot=(0, 0, 8))
M.box("body_mid", (-5.5, -4.5, 0), (11, 9, 12), tag="skin")
M.box("body_mid", (-0.5, -7.5, 1), (1, 3, 10), tag="fin")
M.bone("body_back", "body_mid", pivot=(0, 0.5, 12))
M.box("body_back", (-4.5, -4, 0), (9, 8, 11), tag="skin")
M.box("body_back", (-0.5, -6.5, 1), (1, 3, 9), tag="fin")
M.bone("tail", "body_back", pivot=(0, 0.5, 11))
M.box("tail", (-3, -3, 0), (6, 6, 10), tag="skin")
M.bone("tail_fin", "tail", pivot=(0, 0, 9.5))
M.box("tail_fin", (-6, -1, 0), (12, 2, 7), tag="fin")

for pos, bone, z in (("front", "body", -3), ("back", "body_back", 4)):
    for side, sx in (("left", 1), ("right", -1)):
        n = f"flipper_{pos}_{side}"
        M.bone(n, bone, pivot=(sx * 5.5, 3, z), rot=(0, 0, sx * -20))
        M.box(n, (-1.5 if sx < 0 else -1, 0, -2.5), (3, 7, 5), tag="skin")
        M.box(n, (-2 if sx < 0 else -1.5, 6, -4), (4, 1.5, 7), tag="fin")

M.bone("saddle", "body", pivot=(0, -5, 0))
M.box("saddle", (-5, -1, -5), (10, 1, 10), tag="saddle")
M.box("saddle", (-5.5, -2, -5.5), (11, 1, 1.5), tag="saddle_trim")
M.box("saddle", (-6.5, 0, -3), (1, 6, 7), tag="saddle_flap")
M.box("saddle", (5.5, 0, -3), (1, 6, 7), tag="saddle_flap")
M.bone("reins", "head", pivot=(0, -1, -9))
M.box("reins", (-6.3, 0, 0), (0.5, 0.5, 16), tag="rein")
M.box("reins", (5.8, 0, 0), (0.5, 0.5, 16), tag="rein")

BACK = hexc("2a476a")
BACK_DARK = hexc("1d3350")
BELLY = hexc("cbdbe2")
FIN = hexc("3d8f9c")
FIN_DARK = hexc("2a6670")
EYE = hexc("0e1418")
LEATHER = hexc("2f5a8c")
LEATHER_DARK = hexc("1f3c60")
TRIM = hexc("f2f0ea")


def skin(p, n):
    # dark back fading to the pale belly; soft spots along the flanks
    up = -n[1] * 0.5 + 0.5
    height = (Y + 24) - p[1]  # positive above the body's centre line
    k = max(0.0, min(1.0, 0.5 + height / 8.0))
    if n[1] > 0.5:
        k = 0.0
    c = mix(BELLY, BACK, k)
    spot = smooth_noise3(p, 2.2, seed=21)
    if spot > 0.72 and 0.3 < k < 0.95:
        c = mix(c, BELLY, 0.35)
    c = mix(c, BACK_DARK, 0.15 * smooth_noise3(p, 5, seed=3) * up)
    return c


def painter(p, n, box, face, s, t):
    tag = box.tag
    if tag == "skin":
        c = skin(p, n)
        if box.bone.name == "head" and box.size == (14, 9, 10) and face in ("west", "east"):
            # a clear round eye with a bright highlight, set just behind the muzzle
            ss = s if face == "east" else 1 - s
            ring = ((ss - 0.2) / 0.1) ** 2 + ((t - 0.36) / 0.17) ** 2
            if ring < 1.0:
                c = EYE
                if (ss - 0.17) ** 2 + (t - 0.3) ** 2 < 0.0016:
                    c = hexc("f4fbfd")
            elif ring < 1.8:
                c = hexc("e9f1f3")  # pale lid ring round the eye
        if box.bone.name == "head" and box.size == (11, 6, 5):
            if face in ("west", "east") and t > 0.78:
                c = hexc("3a2428")  # the mouth line along the muzzle
            if face == "north":
                if t > 0.82:
                    c = hexc("3a2428")
                for nx in (-2.2, 2.2):
                    if abs(p[0] - nx) < 0.9 and 0.15 < t < 0.4:
                        c = EYE  # nostrils
        return c + (255,)
    if tag == "brow":
        return mix(BACK_DARK, BACK, 0.3) + (255,)
    if tag == "ear":
        return mix(FIN_DARK, BACK_DARK, 0.5) + (255,)
    if tag == "belly":
        c = mix(BELLY, skin(p, n), 0.3)
        if face in ("west", "east") and t < 0.22:
            c = hexc("3a2428")  # the jaw line, a dark edge where the lips meet
        if face == "north" and t < 0.5:
            c = hexc("6a3036")
        return c + (255,)
    if tag == "fin":
        c = mix(FIN, FIN_DARK, 0.4 * t + 0.2 * smooth_noise3(p, 1.0, seed=5))
        # ribbed rays
        if int((p[2] + 40) * 1.2) % 2 == 0:
            c = shade(c, 0.88)
        if face in ("west", "east") and t < 0.4 and hash_noise(int(s * 10), seed=9) > 0.7 and box.size[1] >= 3:
            return (0, 0, 0, 0)
        return c + (255,)
    if tag == "whisker":
        return hexc("d8e4e8") + (255,)
    if tag == "saddle":
        return mix(LEATHER, LEATHER_DARK, 0.2) + (255,)
    if tag == "saddle_trim":
        return TRIM + (255,)
    if tag == "saddle_flap":
        return (TRIM if t > 0.85 else mix(LEATHER, LEATHER_DARK, 0.3 * t)) + (255,)
    if tag == "rein":
        return LEATHER_DARK + (255,)
    return (255, 0, 255, 255)


SEGMENTS = ["neck", "body_mid", "body_back", "tail", "tail_fin"]


def swim(length, amp, flip):
    ch = {}
    for i, seg in enumerate(SEGMENTS):
        a = amp * (0.5 + 0.35 * i)
        ch[seg] = {"rotation": loop_channel(length, 8, lambda ph, i=i, a=a: (0, a * sin(ph, -0.12 * i), 0))}
    ch["head"] = {"rotation": loop_channel(length, 8, lambda ph: (0, -amp * 0.6 * sin(ph, 0.1), 0))}
    ch["body"] = {"rotation": loop_channel(length, 8, lambda ph: (0, amp * 0.3 * sin(ph, 0.05), 3 * sin(ph)))}
    for pos in ("front", "back"):
        for side, sx in (("left", 1), ("right", -1)):
            ch[f"flipper_{pos}_{side}"] = {"rotation": loop_channel(length, 8, lambda ph, sx=sx, o=(0.0 if pos == "front" else 0.3):
                                                                    (flip * sin(ph, o), 0, sx * (-50 + 10 * sin(ph, o))))}
    return ch


M.anim("swim", 1.2, True, swim(1.2, 14, 35))
M.anim("walk", 1.4, True, {**swim(1.4, 10, 0), **{
    f"flipper_{pos}_{side}": {"rotation": loop_channel(1.4, 8, lambda ph, o=(0.0 if (pos == "front") == (side == "left") else 0.5):
                                                       (40 * sin(ph, o), 0, 0))}
    for pos in ("front", "back") for side in ("left", "right")}})
M.anim("idle", 3.0, True, {
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.9, (-6, 10, 0)), kf(2.0, (4, -8, 0)), kf(3.0, (0, 0, 0))]},
    "tail": {"rotation": loop_channel(3.0, 6, lambda ph: (0, 10 * sin(ph), 0))},
    "tail_fin": {"rotation": loop_channel(3.0, 6, lambda ph: (0, 14 * sin(ph, -0.15), 0))},
    "body_back": {"rotation": loop_channel(3.0, 6, lambda ph: (0, 5 * sin(ph, 0.1), 0))},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(2.2, (0, 0, 0)), kf(2.35, (12, 0, 0)), kf(2.5, (0, 0, 0)), kf(3.0, (0, 0, 0))]},
})
M.anim("call", 1.0, False, {
    "neck": {"rotation": [kf(0, (0, 0, 0)), kf(0.25, (-25, 0, 0)), kf(0.8, (-20, 0, 0)), kf(1.0, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.25, (28, 0, 0)), kf(0.5, (10, 0, 0)), kf(0.7, (26, 0, 0)), kf(1.0, (0, 0, 0))]},
})
M.anim("attack", 0.6, False, {
    "neck": {"rotation": [kf(0, (0, 0, 0)), kf(0.15, (-15, 0, 0)), kf(0.3, (15, 0, 0), "linear"), kf(0.6, (0, 0, 0))]},
    "jaw": {"rotation": [kf(0, (0, 0, 0)), kf(0.15, (40, 0, 0)), kf(0.3, (0, 0, 0), "linear"), kf(0.6, (0, 0, 0))]},
})
M.anim("leap", 1.0, False, {
    "body": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (-30, 0, 0)), kf(0.6, (25, 0, 0)), kf(1.0, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (30, 0, 0)), kf(0.6, (-25, 0, 0)), kf(1.0, (0, 0, 0))]},
})

if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
