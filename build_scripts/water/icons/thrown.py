"""Thrown weapons (Plan 2B Task 6): Sokka's boomerang and Misu's frozen flower throwing stars.

Textures here (16x16 icons; the item models extrude them, and the flying entities draw that same
3D item model spinning, see client/water/SpinningThrownRenderer):
  boomerang    carved wooden boomerang: two curved arms meeting at a rounded elbow, wood grain,
               a seal-leather wrapped grip on one arm
  flower_star  a small frozen blossom: five sharp, translucent ice-blue petals, frost veins, a
               pale frozen heart
"""
import math

from PIL import Image

from pixelart import *  # noqa: F401,F403

# carved wood (Sokka's boomerang is a pale, well-handled hardwood)
WOOD = (176, 128, 78)
WOOD_LIGHT = (214, 170, 112)
WOOD_DARK = (120, 80, 44)
GRAIN = (140, 96, 56)
WRAP = (78, 48, 28)            # dark seal-leather strip
WRAP_LIGHT = (206, 184, 146)   # pale sinew cord binding it
OUTLINE_WOOD = (40, 26, 16)

# frozen blossom
PETAL = (150, 205, 240)        # = pixelart.ICE
PETAL_DEEP = (96, 160, 214)
FROST = (226, 244, 255)
HEART = (240, 250, 255)
HEART_RING = (120, 186, 236)
OUTLINE_ICE = (34, 74, 128)
PETAL_ALPHA = 190              # translucent ice
FROST_ALPHA = 225
HEART_ALPHA = 235


def _bezier(p0, p1, p2, n=60):
    pts = []
    for i in range(n + 1):
        t = i / n
        a, b, c = (1 - t) ** 2, 2 * (1 - t) * t, t * t
        pts.append((a * p0[0] + b * p1[0] + c * p2[0], a * p0[1] + b * p1[1] + c * p2[1], t))
    return pts


# --- the boomerang -----------------------------------------------------------------------------
# Arm centre lines (pixel coordinates, y down): the elbow sits bottom left, one arm sweeps up,
# the other sweeps right; both bow outward like a real boomerang's banana curve.
ELBOW = (3.4, 12.2)
ARM_UP = (ELBOW, (2.4, 7.0), (6.6, 1.8))
ARM_RIGHT = (ELBOW, (8.6, 13.8), (14.2, 9.6))
GRIP_T = (0.16, 0.50)          # the wrap covers this stretch of the right arm


def _arm_hit(arm, x, y):
    """(distance to the centre line, t along the arm, offset vector) of the nearest centre point."""
    return min(((math.hypot(x - px, y - py), t, (x - px, y - py)) for (px, py, t) in _bezier(*arm)),
               key=lambda h: h[0])


def _half_width(t):
    return 1.45 - 0.5 * t ** 1.5      # broad at the elbow, tapering to rounded tips


def boomerang():
    ic = Icon()
    for y in range(16):
        for x in range(16):
            cx, cy = x + 0.5, y + 0.5
            hits = [("up", _arm_hit(ARM_UP, cx, cy)), ("right", _arm_hit(ARM_RIGHT, cx, cy))]
            name, (d, t, off) = min(hits, key=lambda h: h[1][0] / _half_width(h[1][1]))
            if d > _half_width(t):
                continue
            edge = d / _half_width(t)
            lit = off[0] * LIGHT[0] + off[1] * LIGHT[1] > 0      # this side of the arm faces the light
            if edge > 0.6:
                c = WOOD_LIGHT if lit else WOOD_DARK              # carved bevel along both edges
            else:
                c = shade(WOOD, 0.12 if lit else -0.06)
                if not lit and 0.25 < edge and 0.15 < t < 0.85:
                    c = GRAIN                                     # a grain line running along the arm
            if name == "right" and GRIP_T[0] <= t <= GRIP_T[1]:
                band = int((t - GRIP_T[0]) / (GRIP_T[1] - GRIP_T[0]) * 4.999)
                c = WRAP_LIGHT if band % 2 == 0 else WRAP         # seal-leather strips, crossed
                if edge > 0.6 and not lit:
                    c = shade(c, -0.35)
            ic.put(x, y, c, name)
    ic.outline(OUTLINE_WOOD)
    return ic.image()


# --- the frozen flower star ---------------------------------------------------------------------
STAR_CENTRE = (7.5, 7.5)
PETALS = 5
PETAL_LENGTH = 7.4
HEART_R = 1.6


PETAL_WIDTH = 2.2
PETAL_CLEFT = 27  # degrees either side of a petal's axis


def _petal(r, theta, k):
    """(u along petal k's axis, |v| across it, inside?) for polar (r, theta). Petal 0 points up."""
    axis = -math.pi / 2 + k * 2 * math.pi / PETALS
    u, v = r * math.cos(theta - axis), abs(r * math.sin(theta - axis))
    off = abs((theta - axis + math.pi) % (2 * math.pi) - math.pi)
    # a cleft between neighbouring petals (beyond the heart) keeps the five petals apart
    inside = (0 < u < PETAL_LENGTH and v <= PETAL_WIDTH * math.sin(math.pi * u / PETAL_LENGTH) ** 0.5
              and (r < HEART_R + 0.9 or off < math.radians(PETAL_CLEFT)))
    return u, v, inside


def flower_star():
    """Lens-shaped petals, widest at mid length and drawn to a sharp frozen tip, around a pale heart."""
    ic = Icon()
    kind = {}
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - STAR_CENTRE[0], y + 0.5 - STAR_CENTRE[1]
            r, theta = math.hypot(dx, dy), math.atan2(dy, dx)
            if r <= HEART_R:
                c, k = (HEART if r < 1.0 else HEART_RING), "heart"
            else:
                hits = [h for h in (_petal(r, theta, i) for i in range(PETALS)) if h[2]]
                if not hits:
                    continue
                u, v, _ = min(hits, key=lambda h: h[1])
                lit = dx * LIGHT[0] + dy * LIGHT[1] > 0
                if v < 0.55 and u < PETAL_LENGTH - 1.2:
                    c, k = FROST, "vein"                   # frost vein down each petal
                elif u > PETAL_LENGTH - 1.3:
                    c, k = FROST, "vein"                   # sharp, frosted tip
                else:
                    c = PETAL if v < PETAL_WIDTH * 0.55 else PETAL_DEEP
                    c, k = shade(c, 0.25 if lit else -0.1), "petal"
            ic.put(x, y, c, "star")
            kind[(x, y)] = k
    ic.outline(OUTLINE_ICE)
    im = ic.image()
    for (x, y), k in kind.items():
        r, g, b, _ = im.getpixel((x, y))
        a = {"petal": PETAL_ALPHA, "vein": FROST_ALPHA, "heart": HEART_ALPHA}[k]
        im.putpixel((x, y), (r, g, b, a))
    return im


ICONS = {
    "boomerang": boomerang,
    "flower_star": flower_star,
}


def check(images):
    def px(im):
        return [im.getpixel((x, y)) for y in range(16) for x in range(16)]

    b = images["boomerang"]
    opaque = [p for p in px(b) if p[3] > 0]
    assert 40 <= len(opaque) <= 130, "boomerang must be a slim two-armed shape, got %d px" % len(opaque)
    assert any(p[:3] in (WRAP, WRAP_LIGHT) for p in opaque), "boomerang must carry its wrapped grip"
    assert any(p[:3] == GRAIN for p in opaque), "boomerang must show wood grain"
    # an L/V: the arm-free top-right corner and the boomerang's hollow must be empty
    assert b.getpixel((13, 2))[3] == 0 and b.getpixel((10, 6))[3] == 0, "boomerang must be V-shaped, not a blob"

    s = images["flower_star"]
    alphas = [p[3] for p in px(s) if p[3] > 0]
    assert any(a < 255 for a in alphas), "flower star must be translucent ice"
    assert any(p[:3] == FROST for p in px(s)), "flower star must carry frost veins"
    # five petals: walk a circle at r = 5 and count transitions into the blossom
    inside = []
    for i in range(180):
        a = 2 * math.pi * i / 180
        x, y = int(STAR_CENTRE[0] + 5.2 * math.cos(a)), int(STAR_CENTRE[1] + 5.2 * math.sin(a))
        p = s.getpixel((x, y))
        inside.append(p[3] > 0 and p[:3] != OUTLINE_ICE)
    runs = sum(1 for i in range(180) if inside[i] and not inside[i - 1])
    assert runs == PETALS, "flower star must have exactly five petals, counted %d" % runs
