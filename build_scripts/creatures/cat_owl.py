"""Cat owl: model, texture and animations (creatures spec 3.11).

Run: python3 build_scripts/creatures/cat_owl.py
Writes CatOwlModelGeometry.java, CatOwlAnimations.java and cat_owl.png.

Look: an owl's round upright body and folded wings with a cat's face: a round head with pointed
ears and dark tufts, big yellow eyes with slit pupils, a small pink nose on a pale muzzle,
whiskers; grey-brown feathers barred with darker stripes, a pale barred chest, and a long cat's
tail ringed with dark stripes hanging below the perch. Eyelids (a separate bone) close when it
sleeps. Original design in the show's style.
"""

import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from creature_model import Model, hexc, mix, shade, smooth_noise3, hash_noise  # noqa: E402
from anim_util import kf, loop_channel, sin, slab_body, is_lower_ledge  # noqa: E402

M = Model("cat_owl", "CatOwl", (128, 160))

# ---------------------------------------------------------------- geometry (units, +y down)
# The owl is small: it is modelled at K times its size (K texels per unit, so the cat face, the
# eyes and the whiskers get enough texels) and the renderer scales it by 1 / K.
K = 2


def bone(name, parent, pivot=(0, 0, 0), rot=(0, 0, 0)):
    return M.bone(name, parent, pivot=tuple(v * K for v in pivot), rot=rot)


def box(b, origin, size, tag=""):
    return M.box(b, tuple(v * K for v in origin), tuple(v * K for v in size), tag=tag)


BODY_HH, BODY_HW, BODY_HL = 3.5, 3.5, 3.0
M.bone("base", None, pivot=(0, 24, 0))

bone("body", "base", pivot=(0, -2, 0))
# an egg-shaped body: broad at the shoulders and belly, tapering to the tail (width, depth per slab)
for i, (w, d, zc) in enumerate(((6, 5, 0), (9, 6.5, 0), (10, 7.5, -0.2), (10, 8, -0.3), (9, 7.5, 0),
                                (7.5, 6.5, 0.3), (5.5, 5, 0.6))):
    box("body", (-w / 2, -7 + i, zc - d / 2), (w, 1, d), tag="feather")
# the pale barred belly bib, standing a little proud of the chest
box("body", (-3.5, -6.5, -4.5), (7, 2.5, 1.5), tag="bib")
box("body", (-2.5, -4.0, -4.5), (5, 2.5, 1.5), tag="bib")

bone("head", "body", pivot=(0, -2 * BODY_HH + 0.5, -0.5))
box("head", (-4, -6, -3.5), (8, 6, 6), tag="head")
box("head", (-4.5, -4.5, -2.5), (9, 4, 5), tag="ruff")          # cheek ruffs round the face
box("head", (-3, -6.5, -3), (6, 1, 5), tag="head")              # a rounded crown
box("head", (-1.5, -2, -4.5), (3, 2, 1), tag="muzzle")
for side, sx in (("left", 1), ("right", -1)):
    bone(f"ear_{side}", "head", pivot=(sx * 3.0, -6, -1), rot=(0, 0, sx * 14))
    box(f"ear_{side}", (-1, -2, -0.5), (2, 2, 1), tag="ear")
    box(f"ear_{side}", (-0.5, -3.5, -0.5), (1, 2, 1), tag="tuft")
    # whiskers: a thin plane fanning out from each side of the muzzle (cutout lines)
    bone(f"whisker_{side}", "head", pivot=(sx * 1.5, -1.0, -4.3), rot=(0, sx * 20, 0))
    box(f"whisker_{side}", ((0 if sx > 0 else -4), -1.5, 0), (4, 3, 0), tag="whisker")
# eyelids: shown only while asleep, just in front of the eyes
bone("eyelids", "head", pivot=(0, 0, 0))
for sx in (1, -1):
    box("eyelids", ((0.5 if sx > 0 else -3.0), -4.3, -3.6), (2.5, 3, 0), tag="lid")

# folded wings on the sides of the body: a broad barred shoulder panel and a longer primary tip that
# hangs back and inward, so the two tips cross a little behind the tail base
for side, sx in (("left", 1), ("right", -1)):
    w = f"wing_{side}"
    bone(w, "body", pivot=(sx * 4.6, -5.8, 0.3))
    box(w, ((-0.5 if sx > 0 else -1.5), 0, -3.2), (2, 4.5, 6.4), tag="wing")
    bone(f"{w}_tip", w, pivot=(sx * 0.5, 4.2, 0.3), rot=(18, 0, -sx * 14))
    box(f"{w}_tip", ((-0.5 if sx > 0 else -1.0), 0, -2.6), (1.5, 5, 5.2), tag="primary")
    box(f"{w}_tip", ((-0.25 if sx > 0 else -0.75), 4.5, -1.8), (1, 2, 3.6), tag="primary")

bone("tail", "body", pivot=(0, -1.5, 2.5), rot=(-70, 0, 0))
box("tail", (-1, -1, 0), (2, 2, 5), tag="tail")
bone("tail_tip", "tail", pivot=(0, 0, 4.5), rot=(25, 0, 0))
box("tail_tip", (-1, -1, 0), (2, 2, 5), tag="tail")

for side, sx in (("left", 1), ("right", -1)):
    n = f"leg_{side}"
    bone(n, "base", pivot=(sx * 1.5, -2, -0.5))
    box(n, (-0.5, 0, -0.5), (1, 2, 1), tag="leg")
    box(n, (-1, 1, -2), (2, 1, 3), tag="talon")

# ---------------------------------------------------------------- texture
FEATHER = hexc("8a7b68")
FEATHER_DARK = hexc("5e5245")
STRIPE = hexc("3e352d")
CHEST = hexc("c9bba2")
DISC = hexc("d8ccb6")
EYE = hexc("f6cc2c")
PUPIL = hexc("16110c")
NOSE = hexc("d48a86")
TUFT = hexc("2a221c")
TALON = hexc("b5a37a")


def feather(p, n):
    c = mix(FEATHER_DARK, FEATHER, 0.55 + 0.45 * smooth_noise3(p, 1.5, seed=4))
    return c


def bars(c, y, period=1.6, width=0.45, colour=STRIPE, k=0.75):
    if (y % period) < width:
        return mix(c, colour, k)
    return c


def painter(p, n, box, face, s, t):
    p = (p[0] / K, 24 + (p[1] - 24) / K, p[2] / K)   # back to the owl's own units
    tag = box.tag
    bone = box.bone.name
    y = p[1]
    if tag == "feather":
        c = feather(p, n)
        if face == "north" and abs(p[0]) < 3.2:
            c = mix(c, CHEST, 0.45)            # the breast blends into the bib
        c = bars(c, y + 0.3 * math.sin(p[2]), 1.7, 0.5)
        if face == "bottom":
            c = shade(c, 0.8)
        return c + (255,)
    if tag == "bib":
        c = mix(CHEST, DISC, 0.3 + 0.3 * smooth_noise3(p, 1.0, seed=6))
        if ((y + abs(p[0]) * 0.6) % 1.4) < 0.4:
            c = mix(c, STRIPE, 0.55)
        return c + (255,)
    if tag == "head":
        c = feather(p, n)
        if face == "north":
            # the round pale facial disc with a dark rim; big yellow eyes with slit pupils
            dx, dy = p[0], (t - 0.55) * 6
            r = math.hypot(dx / 3.3, dy / 2.9)
            if r < 1.0:
                c = mix(DISC, FEATHER, 0.15 * smooth_noise3(p, 1.0, seed=9))
            elif r < 1.2:
                c = shade(FEATHER_DARK, 0.8)
            for ex in (-1.7, 1.7):
                ddx = p[0] - ex
                if abs(ddx) < 1.15 and 0.3 < t < 0.7 and not (abs(ddx) < 1.0 and 0.33 < t < 0.67):
                    c = PUPIL   # dark rim round each eye
                if abs(ddx) < 1.0 and 0.33 < t < 0.67:
                    c = EYE
                    if abs(ddx) < 0.3:
                        c = PUPIL
            if 0.16 < t < 0.28 and 0.5 < abs(p[0]) < 3.0:
                c = shade(FEATHER_DARK, 0.7)   # brows over the eyes
        else:
            # the crown and nape: cat-like tabby stripes running back over the head
            if face == "top" and (int(abs(p[0]) * 1.2) % 2 == 0) and abs(p[0]) < 2.6:
                c = mix(c, STRIPE, 0.7)
            if face in ("west", "east", "south"):
                c = bars(c, y, 1.5, 0.45)
        return c + (255,)
    if tag == "muzzle":
        c = DISC
        if face == "north" and t < 0.5 and abs(p[0]) < 0.6:
            c = NOSE
        if face == "north" and t >= 0.5 and abs(p[0]) < 0.25:
            c = shade(FEATHER_DARK, 0.9)
        if face == "top" and abs(p[0]) < 0.6:
            c = NOSE
        return c + (255,)
    if tag == "ruff":
        c = mix(DISC, FEATHER, 0.35 + 0.3 * smooth_noise3(p, 1.0, seed=14))
        if face in ("west", "east"):
            c = bars(feather(p, n), y, 1.4, 0.45)
        if face == "north" and (int(p[0] * 2) % 2 == 0):
            c = shade(c, 0.9)
        return c + (255,)
    if tag == "ear":
        c = feather(p, n)
        if face == "north" and 0.25 < s < 0.75 and t > 0.3:
            c = hexc("c99a8e")
        return c + (255,)
    if tag == "tuft":
        return TUFT + (255,)
    if tag == "whisker":
        # two thin pale whiskers per side, fanning out (the rest of the plane is transparent)
        if face in ("north", "south"):
            row = int(t * 6)
            if row in (0, 4):
                return mix(hexc("efe9dc"), hexc("bdb4a4"), s) + (255,)
        return (0, 0, 0, 0)
    if tag == "lid":
        c = feather(p, n)
        if face in ("north", "south") and 0.45 < t < 0.7:
            c = PUPIL   # the closed eye's line
        return c + (255,)
    if tag in ("wing", "primary"):
        # darker than the body, boldly barred across, pale feather edges toward the tips
        c = mix(FEATHER_DARK, FEATHER, 0.25 + 0.3 * smooth_noise3(p, 1.5, seed=17))
        c = bars(c, y * 1.0 + 0.4 * p[2], 1.6, 0.7, STRIPE, 0.85)
        if tag == "primary":
            c = shade(c, 0.85)
            if face in ("bottom", "south") or t > 0.85:
                c = mix(c, CHEST, 0.35)
        elif face in ("west", "east") and (int(p[2] * 0.7) % 2 == 0):
            c = shade(c, 0.88)
        return c + (255,)
    if tag == "tail":
        c = feather(p, n)
        # cat tail rings, and a dark tip
        z = (p[2] ** 2 + (p[1] - 22) ** 2) ** 0.5
        if (z % 2.0) < 0.8:
            c = STRIPE
        if bone == "tail_tip" and (face == "south" or (face != "north" and t > 0.75)):
            c = TUFT
        return c + (255,)
    if tag == "leg":
        return CHEST + (255,)
    if tag == "talon":
        c = TALON
        if face == "north" and int(s * 4) % 2 == 1:
            c = shade(c, 0.6)
        return c + (255,)
    return (255, 0, 255, 255)


# ---------------------------------------------------------------- animations
WINGS = ("wing_left", "wing_right")


def wing(side, z):
    """A wing's zRot for the left wing; mirrored for the right."""
    return (0, 0, z if side == "wing_left" else -z)


# perch idle: sits still, the head swivelling far to one side, back, far to the other, a blink of
# the tail; the owl's head turn is the signature beat
PERCH = 7.0
M.anim("perch", PERCH, True, {
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.9, (0, 0, 0)), kf(1.25, (0, 110, 0)), kf(2.6, (0, 110, 0)),
                          kf(2.9, (0, 0, 0)), kf(3.6, (0, 0, 0)), kf(3.95, (0, -110, 0)), kf(5.2, (0, -110, 0)),
                          kf(5.4, (-6, -100, 8)), kf(5.6, (0, -110, 0)), kf(6.0, (0, 0, 0)), kf(7.0, (0, 0, 0))]},
    "body": {"scale": loop_channel(PERCH, 7, lambda ph: (1 + 0.02 * sin(ph, 0, 3), 1 + 0.02 * sin(ph, 0, 3), 1))},
    "tail": {"rotation": loop_channel(PERCH, 7, lambda ph: (0, 0, 6 * sin(ph, 0, 2)))},
    "tail_tip": {"rotation": [kf(0, (0, 0, 0)), kf(3.0, (0, 0, 0)), kf(3.2, (20, 0, 0)), kf(3.5, (0, 0, 0)), kf(7.0, (0, 0, 0))]},
    "ear_left": {"rotation": [kf(0, (0, 0, 0)), kf(4.5, (0, 0, 0)), kf(4.6, (-20, 0, 15)), kf(4.75, (0, 0, 0)), kf(7.0, (0, 0, 0))]},
})

# sleep: head sunk into the shoulders, fluffed up, slow breathing, tail hanging still
SLEEP = 4.0
M.anim("sleep", SLEEP, True, {
    "head": {"position": loop_channel(SLEEP, 4, lambda ph: (0, -1.2 * K, 0.3 * K)),
             "rotation": loop_channel(SLEEP, 8, lambda ph: (8 + 2 * sin(ph), 0, 4))},
    "body": {"scale": loop_channel(SLEEP, 8, lambda ph: (1.06 + 0.03 * sin(ph), 1.0 + 0.03 * sin(ph), 1.06))},
    "ear_left": {"rotation": loop_channel(SLEEP, 2, lambda ph: (0, 0, -20))},
    "ear_right": {"rotation": loop_channel(SLEEP, 2, lambda ph: (0, 0, 20))},
})

# fly: body tipped forward, legs trailing, deep round wing beats with the tips lagging behind
FLY = 0.5
M.anim("fly", FLY, True, {
    "body": {"rotation": loop_channel(FLY, 8, lambda ph: (60, 0, 0)),
             "position": loop_channel(FLY, 8, lambda ph: (0, 1.0 * K * sin(ph, 0.25), 0))},
    "head": {"rotation": loop_channel(FLY, 4, lambda ph: (-55, 0, 0))},
    "wing_left": {"rotation": loop_channel(FLY, 8, lambda ph: wing("wing_left", -95 + 55 * sin(ph)))},
    "wing_right": {"rotation": loop_channel(FLY, 8, lambda ph: wing("wing_right", -95 + 55 * sin(ph)))},
    "wing_left_tip": {"rotation": loop_channel(FLY, 8, lambda ph: wing("wing_left", 25 * sin(ph, -0.15)))},
    "wing_right_tip": {"rotation": loop_channel(FLY, 8, lambda ph: wing("wing_right", 25 * sin(ph, -0.15)))},
    "leg_left": {"rotation": loop_channel(FLY, 2, lambda ph: (70, 0, 0)), "position": loop_channel(FLY, 2, lambda ph: (0, 2 * K, 2 * K))},
    "leg_right": {"rotation": loop_channel(FLY, 2, lambda ph: (70, 0, 0)), "position": loop_channel(FLY, 2, lambda ph: (0, 2 * K, 2 * K))},
    "tail": {"rotation": loop_channel(FLY, 8, lambda ph: (55 + 6 * sin(ph), 0, 0))},
    "tail_tip": {"rotation": loop_channel(FLY, 8, lambda ph: (-20 + 8 * sin(ph, 0.2), 0, 0))},
})

# glide: wings held out, a slow wobble, the tail steering
GLIDE = 2.0
M.anim("glide", GLIDE, True, {
    "body": {"rotation": loop_channel(GLIDE, 8, lambda ph: (55, 0, 6 * sin(ph))),
             "position": loop_channel(GLIDE, 8, lambda ph: (0, 0.5 * K * sin(ph), 0))},
    "head": {"rotation": loop_channel(GLIDE, 8, lambda ph: (-50, 10 * sin(ph, 0.1), 0))},
    "wing_left": {"rotation": loop_channel(GLIDE, 8, lambda ph: wing("wing_left", -92 + 5 * sin(ph)))},
    "wing_right": {"rotation": loop_channel(GLIDE, 8, lambda ph: wing("wing_right", -92 - 5 * sin(ph)))},
    "wing_left_tip": {"rotation": loop_channel(GLIDE, 4, lambda ph: wing("wing_left", 8))},
    "wing_right_tip": {"rotation": loop_channel(GLIDE, 4, lambda ph: wing("wing_right", 8))},
    "leg_left": {"rotation": loop_channel(GLIDE, 2, lambda ph: (70, 0, 0)), "position": loop_channel(GLIDE, 2, lambda ph: (0, 2 * K, 2 * K))},
    "leg_right": {"rotation": loop_channel(GLIDE, 2, lambda ph: (70, 0, 0)), "position": loop_channel(GLIDE, 2, lambda ph: (0, 2 * K, 2 * K))},
    "tail": {"rotation": loop_channel(GLIDE, 8, lambda ph: (55, 12 * sin(ph), 0))},
})

# pounce: wings flung up and back, talons thrown forward, then the strike
POUNCE = 0.7
M.anim("pounce", POUNCE, False, {
    "body": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (-25, 0, 0)), kf(0.4, (20, 0, 0), "linear"), kf(0.7, (0, 0, 0))]},
    "head": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (20, 0, 0)), kf(0.4, (30, 0, 0)), kf(0.7, (0, 0, 0))]},
    "wing_left": {"rotation": [kf(0, wing("wing_left", 0)), kf(0.2, wing("wing_left", -160)), kf(0.4, wing("wing_left", -70), "linear"), kf(0.7, wing("wing_left", 0))]},
    "wing_right": {"rotation": [kf(0, wing("wing_right", 0)), kf(0.2, wing("wing_right", -160)), kf(0.4, wing("wing_right", -70), "linear"), kf(0.7, wing("wing_right", 0))]},
    "leg_left": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (-60, 0, 0)), kf(0.4, (-20, 0, 0)), kf(0.7, (0, 0, 0))]},
    "leg_right": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (-60, 0, 0)), kf(0.4, (-20, 0, 0)), kf(0.7, (0, 0, 0))]},
    "tail": {"rotation": [kf(0, (0, 0, 0)), kf(0.2, (40, 0, 0)), kf(0.7, (0, 0, 0))]},
})


if __name__ == "__main__":
    rows = M.pack()
    print("texture rows used:", rows, "of", M.tex_h)
    print(M.write_java_geometry())
    print(M.write_java_animations())
    print(M.paint(painter, uvmap="--uvmap" in sys.argv))
