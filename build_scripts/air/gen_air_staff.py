"""Pillow textures + item models for the airbender staff, the mechanist's glider (closed and open)
and the metal fans (Air spec section 3 "Construction", line 160, line 389).

    python build_scripts/air/gen_air_staff.py

Two layers of art, both procedural and original:
* 16x16 / 32x32 flat icons (inventory): the diagonal closed staffs, the top-down open gliders and the
  fan pair, drawn pixel by pixel with dark outlines.
* 3D held models (block-model elements, one packed texture each, `*_3d`): a pale-wood quarterstaff with
  a folded-glider bundle (orange-red/yellow panels, dark-brown ribs, brass caps) along its upper third;
  the open glider (shaft, two swept main wings cranked up 22.5 degrees, two tail wings, brass hubs);
  the mechanist's steel-and-blue versions; and a crossed pair of open war fans (pale leaf, red rim,
  steel guards, red wrapped grips). The item models use Forge `forge:separate_transforms`: base = the
  3D model (hand, ground, frame), perspectives.gui = the flat icon.
Shapes are painted per texel in model space (silhouettes cut out with alpha), then packed per face.
"""
import json
import math
import os
import zlib
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending')
TEX_ITEM = os.path.join(ASSETS, 'textures', 'item')
MODEL_ITEM = os.path.join(ASSETS, 'models', 'item')

CLEAR = (0, 0, 0, 0)
OUTLINE = (38, 24, 20, 255)
# pale monk-carved wood
WOOD_HI = (244, 228, 188, 255)
WOOD = (222, 196, 146, 255)
WOOD_SH = (184, 148, 100, 255)
WOOD_DK = (130, 94, 58, 255)
# wax-surfaced wing fabric, orange into yellow, on dark red-brown spars
FAB_HI = (255, 222, 104, 255)
FAB = (248, 172, 54, 255)
FAB_SH = (226, 112, 38, 255)
FAB_DK = (186, 70, 30, 255)
RIB = (120, 34, 24, 255)
RIB_HI = (156, 52, 32, 255)
# brass hinge rods
BRASS_HI = (255, 236, 150, 255)
BRASS = (224, 176, 62, 255)
BRASS_SH = (160, 112, 32, 255)
# mechanist's glider
MSTEEL_HI = (190, 196, 200, 255)
MSTEEL = (140, 146, 152, 255)
MSTEEL_SH = (96, 100, 108, 255)
MBLUE_HI = (120, 170, 236, 255)
MBLUE = (64, 116, 204, 255)
MBLUE_SH = (40, 76, 150, 255)
MBLUE_DK = (26, 46, 96, 255)
# dark war-fan steel
STEEL_GLINT = (214, 222, 232, 255)
STEEL_HI = (146, 156, 172, 255)
STEEL = (106, 114, 130, 255)
STEEL_SH = (78, 84, 100, 255)
STEEL_DK = (40, 44, 56, 255)
GRIP = (110, 34, 30, 255)
GRIP_HI = (156, 56, 44, 255)


def canvas(size=16):
    return Image.new('RGBA', (size, size), CLEAR)


def outline(img, color=OUTLINE):
    """Give every opaque region a 1px outline (4-neighbourhood), drawn on transparent pixels."""
    src = img.copy()
    w, h = img.size
    for y in range(h):
        for x in range(w):
            if src.getpixel((x, y))[3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and src.getpixel((nx, ny))[3] and src.getpixel((nx, ny)) != color:
                    img.putpixel((x, y), color)
                    break
    return img


# ---------------------------------------------------------------------------------------------
# Closed airbender staff (16x16): diagonal, butt at the lower left, lift wings folded at the top.
# t runs along the staff (x - y), w across it (x + y - 15); the shaft is w in {0, 1}.
# ---------------------------------------------------------------------------------------------
def diag_staff(zone_of, t_min=-12, t_max=12):
    img = canvas()
    for y in range(16):
        for x in range(16):
            t, w = x - y, x + y - 15
            if t < t_min or t > t_max:
                continue
            c = zone_of(t, w)
            if c:
                img.putpixel((x, y), c)
    return outline(img)


def staff_closed():
    """Uniform 2px shaft (pale wood, lit on the upper-left), the folded wings showing as flush
    orange bands crossed by the bold dark-red spars, brass diamonds at the quarters."""
    def zone(t, w):
        if w in (-1, 2) and (-5 <= t <= -4 or 4 <= t <= 9):   # folded wing edges, flush-ish
            return FAB_HI if w == -1 else FAB_DK
        if w not in (0, 1):
            return None
        lit = w == 0
        if t <= -11:                                   # butt
            return WOOD if lit else WOOD_DK
        if t in (-7, 2):                               # diamond pieces + brass rods
            return BRASS_HI if lit else BRASS_SH
        if -6 <= t <= -3:                              # folded stabilisers
            if t in (-6, -3):
                return RIB_HI if lit else RIB
            return FAB_HI if lit else FAB_SH
        if 3 <= t <= 10:                               # folded lift wings
            if t in (3, 6, 10):
                return RIB_HI if lit else RIB
            return FAB_HI if lit else (FAB if t % 2 else FAB_SH)
        if t >= 12:                                    # top cap
            return WOOD if lit else WOOD_DK
        return WOOD_HI if lit else WOOD_SH
    img = diag_staff(zone)
    # the diamond pieces stand proud of the shaft: one brass pixel either side
    for t in (-7, 2):
        for w, c in ((-1, BRASS), (2, BRASS_SH)):
            x2, y2 = t + w + 15, w + 15 - t
            if x2 % 2 == 0 and y2 % 2 == 0:
                img.putpixel((x2 // 2, y2 // 2), c)
    return img


# ---------------------------------------------------------------------------------------------
# Open gliders (32x32, seen from below): vertical shaft, lift wings up top, stabilisers below.
# ---------------------------------------------------------------------------------------------
def fan_wing(img, hinge, side, length, spread_from, spread_to, spars=4, scallop=True,
             ramp=(FAB_HI, FAB, FAB_SH, FAB_DK), rib=RIB):
    """A fabric wing on `spars` thin spars radiating from `hinge`, the fabric sagging between
    them (scalloped trailing edge). Angles in degrees from straight up, mirrored by `side`."""
    hx, hy = hinge
    w, h = img.size
    a0, a1 = math.radians(spread_from), math.radians(spread_to)
    spar_angles = [a0 + (a1 - a0) * i / (spars - 1) for i in range(spars)]
    for y in range(h):
        for x in range(w):
            dx, dy = (x + 0.5 - hx) * side, (y + 0.5 - hy)
            r = math.hypot(dx, dy)
            if r < 0.5:
                continue
            ang = math.atan2(dx, -dy)  # 0 = up, +90 = outward
            if not (a0 - 0.02 <= ang <= a1 + 0.02):
                continue
            # distance to the nearest spar, as a fraction of the gap: scallop the edge
            gap = (a1 - a0) / (spars - 1)
            k = min(range(spars), key=lambda i: abs(ang - spar_angles[i]))
            frac = abs(ang - spar_angles[k]) / gap  # 0 on a spar, 0.5 mid-panel
            reach = length * (1 - (0.42 * frac * frac if scallop else 0))
            if r > reach:
                continue
            # bold spar: within ~0.6px of a spar line
            if abs(ang - spar_angles[k]) * r < 0.85 and r > 1.2:
                img.putpixel((x, y), rib if k else RIB_HI)
                continue
            # shading: lit near the leading spar / root, darker toward the trailing edge
            u = (ang - a0) / (a1 - a0)
            v = r / length
            s = 0.55 * u + 0.45 * v + 0.25 * frac
            c = ramp[0] if s < 0.38 else ramp[1] if s < 0.62 else ramp[2] if s < 0.82 else ramp[3]
            img.putpixel((x, y), c)


def vertical_shaft(img, x0, y0, y1, ramp=(WOOD_HI, WOOD, WOOD_SH), cap=WOOD_DK):
    for y in range(y0, y1 + 1):
        img.putpixel((x0, y), ramp[0])
        img.putpixel((x0 + 1, y), ramp[1])
        if y in (y0, y1):
            img.putpixel((x0, y), ramp[1])
            img.putpixel((x0 + 1, y), cap)
    return img


def brass_diamond(img, cx, cy):
    for (x, y, c) in ((cx, cy - 2, BRASS_HI), (cx + 1, cy - 2, BRASS),
                      (cx - 1, cy - 1, BRASS_HI), (cx, cy - 1, BRASS_HI), (cx + 1, cy - 1, BRASS), (cx + 2, cy - 1, BRASS_SH),
                      (cx - 1, cy, BRASS), (cx, cy, BRASS_HI), (cx + 1, cy, BRASS_SH), (cx + 2, cy, BRASS_SH),
                      (cx, cy + 1, BRASS), (cx + 1, cy + 1, BRASS_SH)):
        img.putpixel((x, y), c)


def staff_open():
    img = canvas(32)
    for side in (-1, 1):
        fan_wing(img, (16, 8.5), side, 15.0, 68, 142)     # lift wings
        fan_wing(img, (16, 24.5), side, 8.0, 76, 150)     # stabilisers
    vertical_shaft(img, 15, 0, 31)
    brass_diamond(img, 15, 9)
    brass_diamond(img, 15, 25)
    return outline(img)


def mechanist_closed():
    def zone(t, w):
        shaft = w in (0, 1)
        if 2 <= t <= 9 and w in (-1, 0, 1, 2):              # folded blue panels
            if t in (2, 9):
                return MBLUE_DK
            return {-1: MBLUE_HI, 0: MBLUE, 1: MBLUE_SH, 2: MBLUE_DK}[w]
        if t in (-3, -2) and w in (-2, -1, 2, 3):          # the handle bar
            return MSTEEL_HI if w < 0 else MSTEEL_SH
        if shaft:
            return MSTEEL_HI if w == 0 else MSTEEL
        return None
    return diag_staff(zone)


def rect_wing(img, x0, y0, x1, y1):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            edge = y in (y0, y1) or x in (x0, x1)
            c = MBLUE_DK if edge else (MBLUE_HI if y - y0 < 2 else MBLUE if (y - y0) < (y1 - y0) * 0.7 else MBLUE_SH)
            if not edge and (x - x0) % 4 == 0:
                c = MSTEEL_SH  # riveted ribs
            img.putpixel((x, y), c)


def mechanist_open():
    img = canvas(32)
    rect_wing(img, 2, 5, 14, 14)
    rect_wing(img, 17, 5, 29, 14)
    rect_wing(img, 8, 23, 14, 27)
    rect_wing(img, 17, 23, 23, 27)
    vertical_shaft(img, 15, 0, 31, ramp=(MSTEEL_HI, MSTEEL, MSTEEL_SH), cap=MSTEEL_SH)
    for x in range(11, 21):                                  # handle bars
        if x in (15, 16):
            continue
        img.putpixel((x, 18), MSTEEL_HI)
        img.putpixel((x, 19), MSTEEL_SH)
    return outline(img)


def war_fan(pivot, toward_deg, half_spread_deg, radius, blades, ramp, plate=1.8):
    """One spread war fan on its own outlined layer: a solid steel guard plate round the pivot,
    then broad blades alternating lit and unlit (the pleats), each ending in a point with a honed
    bright edge; a wrapped grip and a brass rivet at the pivot."""
    lit, unlit, edge, base = ramp
    img = canvas()
    px, py = pivot
    centre = math.radians(toward_deg)
    half = math.radians(half_spread_deg)
    step = 2 * half / blades
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - px, y + 0.5 - py
            r = math.hypot(dx, dy)
            ang = math.atan2(dx, -dy) - centre
            ang = (ang + math.pi) % (2 * math.pi) - math.pi
            if abs(ang) > half + 0.08 or r > radius:
                continue
            pos = min(blades - 1e-6, max(0.0, (ang + half) / step))
            i, f = int(pos), pos - int(pos)
            if r > radius - 1.8 * abs(f - 0.5) * 2:              # notch between the blade points
                continue
            if r < plate:
                c = base
            elif r > radius - 1.4 and abs(f - 0.5) < 0.3:
                c = edge
            else:
                c = lit if i % 2 == 0 else unlit
            img.putpixel((x, y), c)
    # grip, running from the pivot away from the blades
    gx, gy = -math.sin(centre), math.cos(centre)
    for k in range(1, 4):
        x, y = int(math.floor(px + gx * k)), int(math.floor(py + gy * k))
        if 0 <= x < 16 and 0 <= y < 16:
            img.putpixel((x, y), GRIP_HI if k == 1 else GRIP)
    img.putpixel((int(math.floor(px)), int(math.floor(py))), BRASS_HI)   # pivot rivet
    return outline(img)


def metal_fans():
    back = war_fan((6.0, 12.0), -12, 60, 8.0, 6, (STEEL, STEEL_DK, STEEL_HI, STEEL_SH))       # behind
    front = war_fan((9.0, 13.5), 8, 60, 8.5, 6, (STEEL_HI, STEEL_SH, STEEL_GLINT, STEEL))     # in front
    back.alpha_composite(front)
    return back


# =============================================================================================
# 3D held models (block-model elements). The 16x16 / 32x32 sprites above stay as the inventory
# icons (Forge `forge:separate_transforms`: base = the 3D model, perspectives.gui = the flat icon).
# =============================================================================================
import numpy as np

TPU = 2                       # texels per model unit in the 3D textures
DARK = (88, 52, 34, 255)      # dark-brown wing ribs
DARK_HI = (126, 80, 50, 255)
RED_ORG = (214, 84, 36, 255)  # panel A: orange-red
RED_ORG_HI = (240, 128, 52, 255)
RED_ORG_SH = (186, 68, 32, 255)
YEL_ORG = (255, 204, 72, 255)  # panel B: yellow-orange
YEL_ORG_HI = (255, 230, 120, 255)
YEL_ORG_SH = (236, 160, 48, 255)
LEAF = (252, 246, 228, 255)
LEAF_SH = (236, 226, 198, 255)
LEAF_RED = (178, 38, 36, 255)
LEAF_RED_SH = (132, 26, 28, 255)


def _hash(*a):
    return (zlib.crc32(repr(a).encode()) & 0xFFFFFF) / float(1 << 24)


class Ctx:
    __slots__ = ('face', 'x', 'y', 'z', 'fu', 'fv', 'i', 'j', 'W', 'H', 'key')


class Model3D:
    """Elements + one shelf-packed texture. Face painters are called per texel with the texel's
    model-space coordinates, so shapes can be drawn as silhouettes in model space (alpha = cut-out)."""

    def __init__(self, size=128):
        self.size = size
        self.img = Image.new('RGBA', (size, size), CLEAR)
        self.elements = []
        self.cx = self.cy = self.rowh = 0

    def alloc(self, w, h):
        pad = 2
        if self.cx + w + pad > self.size:
            self.cx, self.cy, self.rowh = 0, self.cy + self.rowh + pad, 0
        if self.cy + h + pad > self.size:
            raise RuntimeError('texture full (%d)' % self.size)
        x, y = self.cx, self.cy
        self.cx += w + pad
        self.rowh = max(self.rowh, h)
        return x, y

    @staticmethod
    def _face_map(face, f, t):
        (x1, y1, z1), (x2, y2, z2) = f, t
        dx, dy, dz = x2 - x1, y2 - y1, z2 - z1
        if face == 'up':    return dx, dz, lambda fu, fv: (x1 + fu * dx, y2, z1 + fv * dz)
        if face == 'down':  return dx, dz, lambda fu, fv: (x1 + fu * dx, y1, z2 - fv * dz)
        if face == 'north': return dx, dy, lambda fu, fv: (x2 - fu * dx, y2 - fv * dy, z1)
        if face == 'south': return dx, dy, lambda fu, fv: (x1 + fu * dx, y2 - fv * dy, z2)
        if face == 'west':  return dz, dy, lambda fu, fv: (x1, y2 - fv * dy, z1 + fu * dz)
        if face == 'east':  return dz, dy, lambda fu, fv: (x2, y2 - fv * dy, z2 - fu * dz)
        raise ValueError(face)

    def box(self, name, f, t, painters, rot=None, shade=True):
        """painters: {face: callable(ctx) -> RGBA|None} (face 'all' covers every unlisted face)."""
        faces = {}
        for face in ('north', 'east', 'south', 'west', 'up', 'down'):
            p = painters.get(face, painters.get('all'))
            if p is None:
                continue
            fw, fh, mp = self._face_map(face, f, t)
            W, H = max(1, round(fw * TPU)), max(1, round(fh * TPU))
            ox, oy = self.alloc(W, H)
            for j in range(H):
                for i in range(W):
                    c = Ctx()
                    c.face, c.fu, c.fv, c.i, c.j, c.W, c.H = face, (i + .5) / W, (j + .5) / H, i, j, W, H
                    c.x, c.y, c.z = mp(c.fu, c.fv)
                    c.key = name
                    col = p(c)
                    if col is not None:
                        self.img.putpixel((ox + i, oy + j), col)
            k = 16.0 / self.size
            faces[face] = {'uv': [round(ox * k, 4), round(oy * k, 4), round((ox + W) * k, 4), round((oy + H) * k, 4)],
                           'texture': '#0'}
        el = {'name': name, 'from': [round(v, 4) for v in f], 'to': [round(v, 4) for v in t], 'faces': faces}
        if not shade:
            el['shade'] = False
        if rot:
            axis, angle, origin = rot
            el['rotation'] = {'origin': list(origin), 'axis': axis, 'angle': angle}
        self.elements.append(el)

    def json(self, tex_name, display):
        return {'credit': 'original art', 'texture_size': [self.size, self.size],
                'textures': {'0': 'avatarbending:item/' + tex_name, 'particle': 'avatarbending:item/' + tex_name},
                'elements': self.elements, 'display': display}


# ---- face painters -------------------------------------------------------------------------
def side_light(c):
    """0 lit .. 2 shaded, across a side face; flat faces get 1."""
    if c.face in ('up', 'down'):
        return 1
    return 0 if c.fu < .34 else (1 if c.fu < .7 else 2)


def p_wood(c, ramp=(WOOD_HI, WOOD, WOOD_SH), dark=WOOD_DK, grain=True):
    s = side_light(c)
    col = ramp[s]
    if grain:
        r = _hash(c.key, c.face, c.i, c.j // 4)
        if r < .10:
            col = ramp[min(2, s + 1)]
        elif r > .93:
            col = ramp[max(0, s - 1)]
    if c.face in ('up', 'down'):
        col = dark if c.face == 'down' else ramp[1]
    return col


def p_brass(c):
    s = side_light(c)
    col = (BRASS_HI, BRASS, BRASS_SH)[s]
    if c.face in ('up', 'down'):
        col = BRASS if c.face == 'up' else BRASS_SH
    if c.j == 0 and c.face not in ('up', 'down'):
        col = BRASS_HI if s < 2 else BRASS
    return col


def p_steel(c):
    s = side_light(c)
    return (MSTEEL_HI, MSTEEL, MSTEEL_SH)[s]


def p_dark(c):
    s = side_light(c)
    return (DARK_HI, DARK, (66, 38, 26, 255))[s]


def p_panel(ramp, pleats=True):
    hi, mid, sh = ramp

    def f(c):
        s = side_light(c)
        col = (hi, mid, sh)[s]
        if c.face in ('up', 'down'):
            return sh if c.face == 'down' else mid
        if pleats and c.i % 3 == 2 and c.W > 2:      # folded pleat line
            col = sh if s < 2 else DARK
        if c.j == 0:
            col = hi if s < 2 else mid
        return col
    return f


# ---- glider wing silhouettes (model space, right-hand wing; the left one mirrors x about 8) ----
def _lerp(a, b, t):
    return a + (b - a) * t


def _seg_dist(px, py, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
    return math.hypot(px - (ax + t * dx), py - (ay + t * dy))


class Wing:
    """A swept trapezoid wing on radiating spars. root/tip x; leading/trailing y at each."""

    def __init__(self, x0, x1, lead0, lead1, trail0, trail1, ribs, scallop, origin_y=None, ramp_a=None, ramp_b=None):
        self.x0, self.x1, self.l0, self.l1, self.t0, self.t1 = x0, x1, lead0, lead1, trail0, trail1
        self.n, self.sc = ribs, scallop
        self.o = (x0, origin_y if origin_y is not None else lead0 - 0.4)
        self.ra = ramp_a or (RED_ORG_HI, RED_ORG, RED_ORG_SH)
        self.rb = ramp_b or (YEL_ORG_HI, YEL_ORG, YEL_ORG_SH)
        self.rib_pts = [(_lerp(x0, x1, k / (ribs - 1)), _lerp(trail0, trail1, k / (ribs - 1))) for k in range(ribs)]
        self.rib_ang = [math.atan2(py - self.o[1], px - self.o[0]) for px, py in self.rib_pts]
        self.lead_ang = math.atan2(lead1 - self.o[1], x1 - self.o[0])

    def color(self, x, y, under):
        x = 8 + abs(x - 8)
        if x < self.x0 - 1e-6 or x > self.x1:
            return None
        t = (x - self.x0) / (self.x1 - self.x0)
        yl, yt = _lerp(self.l0, self.l1, t), _lerp(self.t0, self.t1, t)
        fr = (t * (self.n - 1)) % 1.0
        yt += self.sc * 4 * fr * (1 - fr) * (0.5 + 0.5 * t)
        if not (yt <= y <= yl):
            return None
        ox, oy = self.o
        # leading spar and tip edge
        if yl - y < 0.5 or (self.x1 - x) < 0.45:
            return DARK_HI if (yl - y) < 0.25 else DARK
        for (px, py) in self.rib_pts[1:-1]:
            if math.hypot(x - ox, y - oy) > 1.8 and _seg_dist(x, y, ox, oy, px, py) < 0.3:
                return DARK if under else RED_ORG_SH
        ang = math.atan2(y - oy, x - ox)
        pa = sorted([self.lead_ang] + self.rib_ang, reverse=True)
        k = sum(1 for a in pa if a > ang) - 1
        ramp = self.ra if k % 2 == 0 else self.rb
        depth = (yl - y) / max(0.1, yl - yt)
        col = ramp[0] if depth < .3 else ramp[1] if depth < .75 else ramp[2]
        if not under and col == ramp[0]:
            col = ramp[1]
        return col


MAIN_WING = Wing(8.7, 15.8, 13.3, 8.8, 5.8, 4.4, 5, 1.0, origin_y=12.9)
TAIL_WING = Wing(8.7, 12.9, 4.3, 2.6, 0.9, 0.8, 3, 0.4, origin_y=4.0)


class MechWing:
    """Mechanist glider: a rectangular blue panel in a steel frame with riveted ribs."""

    def __init__(self, x0, x1, y0, y1, ribs):
        self.x0, self.x1, self.y0, self.y1, self.ribs = x0, x1, y0, y1, ribs

    def color(self, x, y, under):
        x = 8 + abs(x - 8)
        if not (self.x0 <= x <= self.x1 and self.y0 <= y <= self.y1):
            return None
        e = min(x - self.x0, self.x1 - x, y - self.y0, self.y1 - y)
        if e < 0.55:
            return MSTEEL_HI if (y - self.y0 > (self.y1 - self.y0) / 2) else MSTEEL_SH
        step = (self.x1 - self.x0) / self.ribs
        rx = (x - self.x0) % step
        if min(rx, step - rx) < 0.28 and under:
            return MSTEEL
        k = int((x - self.x0) / step)
        v = (y - self.y0) / (self.y1 - self.y0)
        base = MBLUE_HI if v > .75 else MBLUE if v > .35 else MBLUE_SH
        if (k % 2) and base == MBLUE:
            base = (52, 100, 190, 255)
        # rivets on the frame line
        if under and e < 1.1 and int((x + y) * 2) % 5 == 0:
            return MSTEEL_HI
        return base


def p_wing(shape, under_face):
    def f(c):
        return shape.color(c.x, c.y, c.face == under_face)
    return f


# ---- builders --------------------------------------------------------------------------------
THEMES = {
    'wood': dict(shaft=lambda c: p_wood(c), cap=p_brass, band=p_dark, a=p_panel((RED_ORG_HI, RED_ORG, RED_ORG_SH)),
                 b=p_panel((YEL_ORG_HI, YEL_ORG, YEL_ORG_SH)), spar=p_dark),
    'steel': dict(shaft=p_steel, cap=lambda c: (MSTEEL_HI, MSTEEL_SH, (70, 74, 82, 255))[side_light(c)],
                  band=lambda c: (MSTEEL_SH, (80, 84, 92, 255), (58, 62, 70, 255))[side_light(c)],
                  a=p_panel((MBLUE_HI, MBLUE, MBLUE_SH)), b=p_panel((MBLUE_HI, (52, 100, 190, 255), MBLUE_SH)),
                  spar=lambda c: (MSTEEL_HI, MSTEEL, MSTEEL_SH)[side_light(c)]),
}

# one display block shared by every perspective that is not the held/icon one
def _R(rx, ry, rz):
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    Rx = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Ry = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Rz = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Rx @ Ry @ Rz          # JOML rotationXYZ: z first, then y, then x


def held(rot, scale, grip, center=(8, 8, 8), extra=(0, 0, 0)):
    """Display transform that puts model point `grip` at the hand origin."""
    g = np.array(grip, float) - np.array(center, float)
    t = -(_R(*rot) @ (g * scale)) + np.array(extra, float)
    return {'rotation': list(rot), 'translation': [round(float(v), 2) for v in t], 'scale': [scale] * 3}


def staff_model(theme):
    th = THEMES[theme]
    m = Model3D(256)
    # staff axis along Y from -12 (butt) to 29.8 (finial); the glider bundle fills the upper third
    m.box('shaft', (7.2, -10, 7.2), (8.8, 26, 8.8), {'all': th['shaft']})
    m.box('butt_cap', (6.7, -12, 6.7), (9.3, -9.6, 9.3), {'all': th['cap']})
    m.box('butt_tip', (7.4, -13.2, 7.4), (8.6, -12, 8.6), {'all': th['cap']})
    m.box('grip_ring', (6.9, 4.2, 6.9), (9.1, 4.9, 9.1), {'all': th['cap']})
    m.box('collar', (6.5, 11.0, 6.5), (9.5, 12.2, 9.5), {'all': th['cap']})
    panels = [(12.2, 16.6, 'a'), (17.4, 21.8, 'b'), (22.6, 25.8, 'a')]
    for k, (y0, y1, which) in enumerate(panels):
        m.box('wings_%d' % k, (6.2, y0, 6.6), (9.8, y1, 9.4), {'all': th[which]})
    for k, y0 in enumerate((16.6, 21.8, 25.8)):
        m.box('rib_%d' % k, (5.9, y0, 6.3), (10.1, y0 + 0.8, 9.7), {'all': th['band']})
    for k, (x, z) in enumerate(((5.95, 6.35), (9.55, 6.35), (5.95, 9.15), (9.55, 9.15))):      # corner spars
        m.box('spar_%d' % k, (x, 12.2, z), (x + 0.5, 25.8, z + 0.5), {'all': th['spar']})
    m.box('top_cap', (6.7, 26.6, 6.7), (9.3, 28.4, 9.3), {'all': th['cap']})
    m.box('finial', (7.3, 28.4, 7.3), (8.7, 29.8, 8.7), {'all': th['cap']})
    return m


def glider_model(theme):
    th = THEMES[theme]
    m = Model3D(128)
    mech = theme == 'steel'
    main = MechWing(8.7, 15.7, 5.4, 12.6, 4) if mech else MAIN_WING
    tail = MechWing(8.7, 12.6, 1.4, 4.2, 2) if mech else TAIL_WING
    dihedral = 0 if mech else 22.5
    for side in (1, -1):
        hx = 8 + side * (3.0 if not mech else 0)
        for (nm, shape, xa, xb, y0, y1, ang) in (
                ('main_in', main, 8.7, 11.6, 3.8, 13.4, 0), ('main_out', main, 11.6, 15.9, 3.8, 13.4, dihedral),
                ('tail', tail, 8.7, 12.9, 0.6, 4.5, 0)):
            if mech and nm == 'main_in':
                xb = 15.9      # one flat panel
            if mech and nm == 'main_out':
                continue
            if side > 0:
                f, t = (xa, y0, 7.5), (xb, y1, 8.1)
            else:
                f, t = (16 - xb, y0, 7.5), (16 - xa, y1, 8.1)
            rot = None
            if ang:
                rot = ('y', ang * side, (8 + side * 3.6, 8, 8))     # hinge line of the cranked outer panel
            m.box('%s_%s' % (nm, 'r' if side > 0 else 'l'), f, t,
                  {'south': p_wing(shape, 'south'), 'north': p_wing(shape, 'south')}, rot=rot)
    m.box('shaft', (7.4, 0, 7.4), (8.6, 16, 8.6), {'all': th['shaft']})
    m.box('nose_cap', (6.9, 14.9, 6.9), (9.1, 16, 9.1), {'all': th['cap']})
    m.box('tail_cap', (6.9, -0.3, 6.9), (9.1, 0.9, 9.1), {'all': th['cap']})
    m.box('hub_front', (6.8, 12.4, 6.8), (9.2, 13.8, 9.2), {'all': th['cap']}, rot=('y', 45, (8, 8, 8)))
    m.box('hub_rear', (7.0, 3.6, 7.0), (9.0, 4.6, 9.0), {'all': th['cap']}, rot=('y', 45, (8, 8, 8)))
    m.box('grip_bar', (4.8, 8.0, 8.3), (11.2, 8.7, 9.0), {'all': th['spar']})
    return m


def p_fan_leaf(c):
    """Steel war-fan leaf: 6 broad flat plates (alternating light and darker steel, no noise), a dark steel spoke line
    between plates, one continuous brass band near the rim, a bright honed edge and dark guard sticks at both sides."""
    px, py = 8.0, 3.2
    dx, dy = c.x - px, c.y - py
    r = math.hypot(dx, dy)
    ang = math.degrees(math.atan2(dx, dy))          # 0 = straight up
    half = 64.0
    if r < 0.9:
        return BRASS_HI if dx + dy > 0 else BRASS
    if abs(ang) > half + 2 or r > 8.9:
        return None
    n = 6                                            # plates
    step = 2 * half / n
    k = min(n - 1, max(0, int((ang + half) / step)))
    fr = ((ang + half) / step) - k                   # 0..1 across the plate
    reach = 8.6 - 0.8 * (2 * fr - 1) ** 2            # scalloped rim: a plate bulges mid-way
    if abs(ang) > half - 3.5 and r > 1.0:            # guard sticks: dark steel, to the rim
        return STEEL_DK if r > 2.2 else STEEL_SH
    if r > reach:
        return None
    if r > reach - 0.8:                              # honed bright edge of every plate
        return STEEL_GLINT
    if r < 2.6:
        return STEEL_HI if k % 2 == 0 else STEEL     # guard plate round the pivot
    if 6.2 <= r < 7.3:                               # brass trim band round the rim
        return BRASS_HI if k % 2 == 0 else BRASS
    if fr < 0.05 or fr > 0.95:                       # the spoke between two plates
        return STEEL_DK
    return STEEL_HI if k % 2 == 0 else STEEL


def p_grip(c):
    s = side_light(c)
    stripe = (c.j // 2) % 2 == 0
    if c.face in ('up', 'down'):
        return GRIP
    return (GRIP_HI if stripe else GRIP, GRIP if stripe else (84, 24, 22, 255), (84, 24, 22, 255))[s]


def fans_model():
    m = Model3D(128)
    for k, (ang, z0) in enumerate(((-22.5, 6.9), (22.5, 8.5))):
        org = (8, -0.5, z0 + .4)
        m.box('leaf_%d' % k, (-1.0, 3.2 - 0.0, z0 + 0.2), (17.0, 12.0, z0 + 0.8),
              {'south': p_fan_leaf, 'north': p_fan_leaf}, rot=('z', ang, org))
        m.box('grip_%d' % k, (7.2, -3.5, z0 - 0.1), (8.8, 3.6, z0 + 1.1), {'all': p_grip}, rot=('z', ang, org))
        m.box('pommel_%d' % k, (7.0, -4.3, z0 - 0.3), (9.0, -3.5, z0 + 1.3), {'all': p_brass}, rot=('z', ang, org))
        m.box('rivet_%d' % k, (7.0, 2.7, z0 - 0.1), (9.0, 3.9, z0 + 1.1), {'all': p_brass}, rot=('z', ang, org))
    return m


def open_icon(shape_main, shape_tail, mech, shaft_theme):
    """32x32 top-down flat icon of the open glider (inventory while gliding)."""
    img = canvas(32)
    for py in range(32):
        for px in range(32):
            x, y = (px + .5) / 2.0, 16 - (py + .5) / 2.0
            col = shape_main.color(x, y, True) or shape_tail.color(x, y, True)
            if col:
                img.putpixel((px, py), col)
    ramp = (MSTEEL_HI, MSTEEL, MSTEEL_SH) if mech else (WOOD_HI, WOOD, WOOD_SH)
    for py in range(32):
        img.putpixel((15, py), ramp[0])
        img.putpixel((16, py), ramp[1])
    for (a, b) in ((0, 1), (30, 31)):
        for py in (a, b):
            img.putpixel((15, py), BRASS_HI if not mech else MSTEEL_SH)
            img.putpixel((16, py), BRASS_SH if not mech else MSTEEL_SH)
    return outline(img)


def write_json(path, body):
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(body, fh, indent=2)
        fh.write('\n')


def separate(base_parent, gui_texture, overrides=None, gui_parent='minecraft:item/handheld', particle=None):
    body = {'loader': 'forge:separate_transforms', 'gui_light': 'front',
            'textures': {'particle': particle or gui_texture},
            'base': {'parent': base_parent},
            'perspectives': {'gui': {'parent': gui_parent, 'textures': {'layer0': gui_texture}}}}
    if overrides:
        body['overrides'] = overrides
    return body


# Held displays. Hand frame (arm hanging): +Z = up the arm, +Y = player forward, +X = player's right;
# `held()` solves the translation that puts the grip point at the palm.
def staff_display():
    third = held((78, 90, 0), 0.74, (8, 1.5, 8))
    first = held((0, 0, 12), 0.9, (8, -4, 8), extra=(0, 0, 0))
    return {
        'thirdperson_righthand': third, 'thirdperson_lefthand': third,
        'firstperson_righthand': first, 'firstperson_lefthand': first,
        'ground': {'rotation': [90, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
        'fixed': {'rotation': [0, 0, -45], 'translation': [0, 0, 0], 'scale': [0.42, 0.42, 0.42]},
    }


def fans_display():
    third = held((40, 80, 0), 0.72, (8, 0.5, 8))
    first = held((-8, 20, 0), 0.9, (8, 0, 8), extra=(0, 0, 0))
    return {
        'thirdperson_righthand': third, 'thirdperson_lefthand': third,
        'firstperson_righthand': first, 'firstperson_lefthand': first,
        'ground': {'rotation': [90, 0, 0], 'translation': [0, 2, 0], 'scale': [0.7, 0.7, 0.7]},
        'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
    }


def glider_display():
    third = dict(_OPEN_HELD)
    first = {'rotation': [-80, 0, 0], 'translation': [0, 2, -1], 'scale': [1.1, 1.1, 1.1]}
    return {
        'thirdperson_righthand': third, 'thirdperson_lefthand': third,
        'firstperson_righthand': first, 'firstperson_lefthand': first,
        'ground': {'rotation': [90, 0, 0], 'translation': [0, 2, 0], 'scale': [0.8, 0.8, 0.8]},
        'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
    }


# Open gliders are held overhead in the hanging pose (Task 11): both arms straight up
# (xRot = pi, roll 0.2 rad outward, client/air GliderPoseRenderer and the air_glider_glide clip).
# Derived through ItemInHandLayer's hand transform so that the glider lies flat about 11 px above the
# shoulders, centred over the head, nose forward. The left hand uses the same values: ItemTransform
# mirrors them for the left hand itself.
_OPEN_HELD = {'rotation': [0, -11.5, 180], 'translation': [-3.2, 4, -4.2], 'scale': [2.0, 2.0, 2.0]}


def main():
    os.makedirs(TEX_ITEM, exist_ok=True)
    os.makedirs(MODEL_ITEM, exist_ok=True)
    # --- flat icons (inventory) ---
    for name, img in (('airbender_staff', staff_closed()), ('mechanist_glider', mechanist_closed()),
                      ('metal_fans', metal_fans()),
                      ('airbender_staff_open', open_icon(MAIN_WING, TAIL_WING, False, 'wood')),
                      ('mechanist_glider_open', open_icon(MechWing(8.7, 15.7, 5.4, 12.6, 4),
                                                          MechWing(8.7, 12.6, 1.4, 4.2, 2), True, 'steel'))):
        img.save(os.path.join(TEX_ITEM, name + '.png'))
    # --- 3D models ---
    jobs = (('airbender_staff_3d', staff_model('wood'), staff_display()),
            ('mechanist_glider_3d', staff_model('steel'), staff_display()),
            ('airbender_staff_open_3d', glider_model('wood'), glider_display()),
            ('mechanist_glider_open_3d', glider_model('steel'), glider_display()),
            ('metal_fans_3d', fans_model(), fans_display()))
    for name, m, disp in jobs:
        m.img.save(os.path.join(TEX_ITEM, name + '.png'))
        write_json(os.path.join(MODEL_ITEM, name + '.json'), m.json(name, disp))
    for base in ('airbender_staff', 'mechanist_glider'):
        write_json(os.path.join(MODEL_ITEM, base + '.json'),
                   separate('avatarbending:item/' + base + '_3d', 'avatarbending:item/' + base,
                            [{'predicate': {'avatarbending:open': 1}, 'model': 'avatarbending:item/' + base + '_open'}]))
        write_json(os.path.join(MODEL_ITEM, base + '_open.json'),
                   separate('avatarbending:item/' + base + '_open_3d', 'avatarbending:item/' + base + '_open'))
    write_json(os.path.join(MODEL_ITEM, 'metal_fans.json'),
               separate('avatarbending:item/metal_fans_3d', 'avatarbending:item/metal_fans',
                        gui_parent='minecraft:item/generated'))
    print('wrote 10 textures and 8 models')


if __name__ == '__main__':
    main()
