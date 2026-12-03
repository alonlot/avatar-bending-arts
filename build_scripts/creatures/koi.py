"""Koi: model, four pattern textures and animations (creatures spec 3.10).

Run: python3 build_scripts/creatures/koi.py
A long-bodied carp with a flowing forked tail, pectoral fins and two barbels. Patterns:
red_white, gold, black_white (black with white markings) and white_crown (white with a black crown mark).
Original design.
"""

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3  # noqa: E402
from anim_util import loop_channel, sin  # noqa: E402

M = Model("koi", "Koi", (64, 32))

M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, -2.5, -2))
M.box("body", (-1.5, -2, -3), (3, 4, 6), tag="body")
M.box("body", (-1, -2.5, -2), (2, 1, 4), tag="body")
M.box("body", (-1, -1.5, -5), (2, 3, 2), tag="head")
M.box("body", (-0.5, 0.5, -5.5), (0, 1, 1), tag="barbel")
M.box("body", (0.5, 0.5, -5.5), (0, 1, 1), tag="barbel")
M.box("body", (0, -4, -1), (0, 2, 4), tag="fin")  # dorsal fin
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"fin_{side}", "body", pivot=(sx * 1.5, 1, -2), rot=(0, sx * 30, sx * -30))
    M.box(f"fin_{side}", (0 if sx > 0 else -2, 0, -0.5), (2, 0, 2), tag="fin")
M.bone("tail", "body", pivot=(0, 0, 3))
M.box("tail", (-1, -1.5, 0), (2, 3, 3), tag="body")
M.bone("tail_fin", "tail", pivot=(0, 0, 3))
M.box("tail_fin", (0, -2.5, 0), (0, 5, 4), tag="tailfin")

PATTERNS = {
    "red_white": dict(base=hexc("fffaf0"), patch=hexc("ff4a12"), patch2=None),
    "gold": dict(base=hexc("ffc20a"), patch=hexc("fff0a0"), patch2=None),
    "black_white": dict(base=hexc("0e0e14"), patch=hexc("ffffff"), patch2=None),
    "white_crown": dict(base=hexc("f8f6f0"), patch=None, patch2=hexc("141418")),
}


def make_painter(name):
    pat = PATTERNS[name]

    def painter(p, n, box, face, s, t):
        tag = box.tag
        c = pat["base"]
        if tag in ("body", "head"):
            blob = smooth_noise3((p[0] * 0.8, p[1] * 0.8, p[2]), 1.8, seed=sum(map(ord, name)) % 97)
            if pat["patch"] is not None and blob > 0.55:
                c = pat["patch"]
            # the white crown koi: one round black mark on the forehead
            if pat["patch2"] is not None and tag == "head" and n[1] < -0.5 and (p[0] ** 2 + (p[2] + 4.0) ** 2) < 1.2:
                c = pat["patch2"]
            if name == "black_white" and tag == "head" and n[1] < -0.5 and (p[0] ** 2 + (p[2] + 4.0) ** 2) < 1.2:
                c = hexc("f2f0ea")  # the black-white koi's white forehead mark
            if n[1] > 0.5:
                c = mix(c, hexc("fffaf2"), 0.12)
            # scale shimmer
            if (int((p[2] + 10) * 2) + int((p[1] + 10) * 2)) % 2 == 0:
                c = shade(c, 0.94)
            if tag == "head" and face in ("west", "east") and 0.25 < t < 0.5 and (0.55 < s < 0.8 if face == "west" else 0.2 < s < 0.45):
                c = hexc("101010")
            return c + (255,)
        if tag in ("fin", "tailfin"):
            fc = mix(pat["base"], hexc("ffffff"), 0.35)
            if name == "black_white":
                fc = hexc("3a3a44")
            # translucent-looking rays, ragged trailing edge
            if tag == "tailfin" and t > 0.85 and (int(s * 8) % 2 == 0):
                return (0, 0, 0, 0)
            if int(s * 6) % 2 == 0:
                fc = shade(fc, 0.9)
            return fc + (230,)
        if tag == "barbel":
            return shade(pat["base"], 0.8) + (255,)
        return (255, 0, 255, 255)
    return painter


M.anim("swim", 0.8, True, {
    "body": {"rotation": loop_channel(0.8, 6, lambda ph: (0, 6 * sin(ph), 0))},
    "tail": {"rotation": loop_channel(0.8, 6, lambda ph: (0, -18 * sin(ph, 0.15), 0))},
    "tail_fin": {"rotation": loop_channel(0.8, 6, lambda ph: (0, -24 * sin(ph, 0.3), 0))},
    "fin_left": {"rotation": loop_channel(0.8, 6, lambda ph: (0, 10 * sin(ph), 0))},
    "fin_right": {"rotation": loop_channel(0.8, 6, lambda ph: (0, -10 * sin(ph), 0))},
})
M.anim("flop", 0.5, True, {
    "body": {"rotation": loop_channel(0.5, 4, lambda ph: (0, 0, 90 + 15 * sin(ph))),
             "position": loop_channel(0.5, 4, lambda ph: (0, -max(0.0, 2 * sin(ph)), 0))},
    "tail": {"rotation": loop_channel(0.5, 4, lambda ph: (0, 30 * sin(ph), 0))},
})

if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    for name in PATTERNS:
        print(M.paint(make_painter(name), out_name="koi_" + name))
