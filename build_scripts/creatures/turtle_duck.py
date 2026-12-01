"""Turtle duck: model, texture and animations (creatures spec 3.9).

Run: python3 build_scripts/creatures/turtle_duck.py
A duck's head, neck and webbed feet on a turtle's domed shell: a green-brown shell of hexagonal
plates with a pale rim, a soft yellow-green neck and head, an orange bill, a small tail tuft.
Original design in the show's style.
"""

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3  # noqa: E402
from anim_util import kf, loop_channel, sin, slab_body  # noqa: E402

M = Model("turtle_duck", "TurtleDuck", (64, 64))

M.bone("base", None, pivot=(0, 24, 0))
M.bone("body", "base", pivot=(0, -4, 0))
# the shell dome over a flat underside
slab_body(M, "body", -2.5, 2.5, 4.0, 5.0, 3, tag="shell", k=2.2)
M.box("body", (-4.5, -0.5, -5.5), (9, 1, 11), tag="rim")
M.box("body", (-3.5, 0, -4.5), (7, 2, 9), tag="belly")
M.bone("tail", "body", pivot=(0, -0.5, 5))
M.box("tail", (-1, -1, 0), (2, 1, 2), tag="feather")
M.bone("neck", "body", pivot=(0, -1, -5), rot=(15, 0, 0))
M.box("neck", (-1, -5, -1), (2, 5, 2), tag="feather")
M.bone("head", "neck", pivot=(0, -5, 0), rot=(-15, 0, 0))
M.box("head", (-1.5, -3, -2), (3, 3, 3), tag="feather")
M.box("head", (-1, -1.5, -4), (2, 1, 2), tag="bill")
for side, sx in (("left", 1), ("right", -1)):
    M.bone(f"foot_{side}", "base", pivot=(sx * 2, -3, 0))
    M.box(f"foot_{side}", (-0.5, 0, -0.5), (1, 2, 1), tag="leg")
    M.box(f"foot_{side}", (-1, 2, -2), (2, 1, 2), tag="web")

SHELL = hexc("5c6e36")
SHELL_DARK = hexc("3e4a22")
SHELL_LINE = hexc("2c3418")
RIM = hexc("d7c99a")
BELLY = hexc("e7dbb0")
FEATHER = hexc("b9c46a")
FEATHER_DARK = hexc("8e9a48")
BILL = hexc("ee9a2c")
EYE = hexc("161210")


def hexgrid(x, z, size=2.2):
    """Distance to the nearest hex plate edge (0 at the edge)."""
    q = (x * math.sqrt(3) / 3 - z / 3) / size
    r = (2 * z / 3) / size
    cx, cz = q, r
    cy = -cx - cz
    rx, ry, rz = round(cx), round(cy), round(cz)
    dx, dy, dz = abs(rx - cx), abs(ry - cy), abs(rz - cz)
    if dx > dy and dx > dz:
        rx = -ry - rz
    elif dy > dz:
        ry = -rx - rz
    else:
        rz = -rx - ry
    return max(abs(cx - rx), abs(cy - ry), abs(cz - rz))


def painter(p, n, box, face, s, t):
    tag = box.tag
    if tag == "shell":
        d = hexgrid(p[0], p[2])
        c = mix(SHELL, SHELL_DARK, 0.25 * smooth_noise3(p, 1.5, seed=2))
        if d > 0.42:
            c = SHELL_LINE
        elif d < 0.2:
            c = shade(c, 1.12)
        if face == "top" and box.origin[1] > -4.9:
            c = shade(c, 0.85)
        return c + (255,)
    if tag == "rim":
        return mix(RIM, SHELL_DARK, 0.15 if int(p[2] * 2) % 3 == 0 else 0.0) + (255,)
    if tag == "belly":
        return BELLY + (255,)
    if tag == "feather":
        c = mix(FEATHER, FEATHER_DARK, 0.3 * smooth_noise3(p, 1.0, seed=6))
        if box.bone.name == "head" and face in ("west", "east") and 0.3 < t < 0.6 and 0.55 < s < 0.85 if face == "west" else box.bone.name == "head" and face == "east" and 0.3 < t < 0.6 and 0.15 < s < 0.45:
            c = EYE
        return c + (255,)
    if tag in ("bill", "web", "leg"):
        return (BILL if tag != "leg" else shade(BILL, 0.9)) + (255,)
    return (255, 0, 255, 255)


M.anim("walk", 0.6, True, {
    "foot_left": {"rotation": loop_channel(0.6, 4, lambda ph: (40 * sin(ph), 0, 0))},
    "foot_right": {"rotation": loop_channel(0.6, 4, lambda ph: (-40 * sin(ph), 0, 0))},
    "body": {"rotation": loop_channel(0.6, 4, lambda ph: (0, 0, 8 * sin(ph)))},
    "neck": {"rotation": loop_channel(0.6, 4, lambda ph: (6 * sin(ph, 0, 2), 0, 0))},
})
M.anim("swim", 1.0, True, {
    "foot_left": {"rotation": loop_channel(1.0, 4, lambda ph: (50 + 30 * sin(ph), 0, 0))},
    "foot_right": {"rotation": loop_channel(1.0, 4, lambda ph: (50 - 30 * sin(ph), 0, 0))},
    "body": {"rotation": loop_channel(1.0, 4, lambda ph: (2 * sin(ph), 0, 3 * sin(ph, 0.25)))},
    "tail": {"rotation": loop_channel(1.0, 4, lambda ph: (0, 20 * sin(ph, 0, 2), 0))},
})
M.anim("idle", 3.0, True, {
    "neck": {"rotation": [kf(0, (0, 0, 0)), kf(0.8, (-8, 20, 0)), kf(1.6, (5, -15, 0)), kf(3.0, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(2.2, (0, 0, 0)), kf(2.3, (0, 25, 0)), kf(2.4, (0, -25, 0)), kf(2.5, (0, 0, 0)), kf(3.0, (0, 0, 0))]},
})
M.anim("dabble", 1.2, False, {  # head down into the water/grass
    "neck": {"rotation": [kf(0, (0, 0, 0)), kf(0.25, (70, 0, 0)), kf(0.9, (70, 0, 0)), kf(1.2, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.35, (10, 0, 0)), kf(0.5, (-10, 0, 0)), kf(0.65, (10, 0, 0)), kf(1.2, (0, 0, 0))]},
})

if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
