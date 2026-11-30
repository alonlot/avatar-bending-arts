"""Icons and hand models for Plan 3D's earth melee weapons (earth spec 6).

    python build_scripts/earth/generate_earth_weapon_textures.py

Each weapon has a 16x16 inventory icon (drawn diagonally, head top-right, like vanilla tools) and,
where the silhouette matters, a 3D model for the hand built from boxes (Forge
``forge:separate_transforms``: flat icon in the GUI and item frames, 3D in hand and on the ground).

Style: Earth Kingdom war gear is dark forged iron with bronze fittings and green-wrapped grips
(the nation's green / tan / bronze palette, earth spec 5). Light comes from the top left.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_pixels import (TEX_ITEM, get, mix, new, put, save, separate_model, shade)  # noqa: E402

OUTLINE = (34, 28, 24)
IRON = [(52, 56, 62), (78, 83, 90), (110, 116, 124), (150, 156, 164), (196, 200, 206)]
BRONZE = [(96, 62, 24), (140, 96, 38), (186, 136, 58), (226, 184, 96)]
WOOD = [(70, 44, 24), (102, 68, 38), (134, 94, 56)]
GRIP = [(30, 62, 34), (52, 98, 52), (86, 138, 76)]


def outline(img, color=OUTLINE):
    """Dark 1px outline on every transparent pixel 4-touching the sprite."""
    src = img.copy()
    for x in range(img.width):
        for y in range(img.height):
            if src.load()[x, y][3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if get(src, x + dx, y + dy)[3] == 255:
                    put(img, x, y, color)
                    break


def diagonal_sprite(paint, cx, cy):
    """Rasterise a tool along the screen diagonal. paint(u, v) -> rgb or None, where u runs along
    the shaft toward the head (up-right) and v across it (+v = up-left, the lit side)."""
    img = new(16, 16)
    for x in range(16):
        for y in range(16):
            px, py = x + 0.5 - cx, y + 0.5 - cy
            u = (px - py) / math.sqrt(2)
            v = (-px - py) / math.sqrt(2)
            rgb = paint(u, v)
            if rgb:
                put(img, x, y, rgb)
    return img


# ------------------------------------------------------------------------------------------
# War hammer: Gow's hammer, a squat iron block head with bronze bands on a short haft.
# ------------------------------------------------------------------------------------------
def war_hammer_icon():
    def paint(u, v):
        # head: a block across the shaft, long axis along v. k counts whole pixel diagonals
        # (x + y is constant along v), so bands and faces are unbroken 1px diagonal lines.
        k = round(v * math.sqrt(2))
        if 3.3 <= u <= 8.9 and abs(k) <= 6:
            if k == 6:
                return IRON[3] if u > 5.0 else IRON[2]      # lit striking face (up-left)
            if k == -6:
                return IRON[0]                               # shadowed face
            if abs(k) in (2, 3):                             # two 2px bronze bands round the head
                return BRONZE[3] if u >= 8.0 else (BRONZE[2] if abs(k) == 3 or k > 0 else BRONZE[1])
            if u >= 8.0:
                return IRON[4] if k > -2 else IRON[3]        # top edge catches the light
            if u <= 4.3:
                return IRON[1]
            return IRON[2] if k > -3 else IRON[1]
        if abs(v) <= 0.75 and -9.8 <= u < 3.3:
            if u < -9.0:
                return BRONZE[2]                             # pommel cap
            if 2.4 <= u:
                return BRONZE[1]                             # collar under the head
            if u < -2.4:                                     # green cord wrap
                return GRIP[2] if (int(math.floor(u)) % 2 == 0 and v > -0.3) else (GRIP[1] if v > -0.3 else GRIP[0])
            return WOOD[2] if v > 0 else WOOD[1]
        return None

    img = diagonal_sprite(paint, 7.5, 8.5)
    outline(img)
    return img


def box(frm, to, tex_uv, faces_uv=None, rotation=None):
    """A model element. tex_uv maps face -> [u0, v0, u1, v1] in the 16x16 model texture space."""
    el = {'from': frm, 'to': to, 'faces': {}}
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        uv = (faces_uv or {}).get(face, tex_uv)
        el['faces'][face] = {'uv': uv, 'texture': '#0'}
    if rotation:
        el['rotation'] = rotation
    return el


def war_hammer_model_texture():
    """16x16 atlas for the 3D model: iron head faces, bronze bands, wood haft, green grip."""
    img = new(16, 16)
    # iron head side (0..8, 0..6): beaten iron, darker rim
    for x in range(0, 8):
        for y in range(0, 6):
            rim = x in (0, 7) or y in (0, 5)
            put(img, x, y, shade(IRON[1] if rim else IRON[2], ((x * 7 + y * 13) % 5 - 2) * 3))
    # iron striking face (8..13, 0..5): worn bright centre
    for x in range(8, 13):
        for y in range(0, 5):
            d = abs(x - 10) + abs(y - 2)
            put(img, x, y, IRON[4] if d == 0 else IRON[3] if d == 1 else IRON[2] if d < 3 else IRON[1])
    # bronze (0..8, 6..8)
    for x in range(0, 8):
        put(img, x, 6, BRONZE[3])
        put(img, x, 7, BRONZE[1])
    # wood haft (13..15 x 0..16)
    for y in range(16):
        for x in (13, 14, 15):
            put(img, x, y, WOOD[2] if x == 13 else WOOD[1] if (y // 3) % 2 else WOOD[0])
    # green grip wrap (0..8, 8..16): diagonal wraps
    for x in range(0, 8):
        for y in range(8, 16):
            put(img, x, y, GRIP[2] if (x + y) % 4 == 0 else GRIP[1] if (x + y) % 4 in (1, 3) else GRIP[0])
    # bronze pommel (8..12, 8..12)
    for x in range(8, 12):
        for y in range(8, 12):
            put(img, x, y, BRONZE[2] if (x + y) % 3 else BRONZE[3])
    return img


def war_hammer_model():
    side = [0, 0, 8, 6]
    face = [8, 0, 13, 5]
    band = [0, 6, 8, 8]
    haft = [13, 0, 15, 16]
    grip = [0, 8, 8, 16]
    pommel = [8, 8, 12, 12]
    elements = [
        # haft: 2x2 square, y -6 .. 17
        box([7, -6, 7], [9, 17, 9], haft),
        # green wrapped grip
        box([6.75, -5, 6.75], [9.25, 5, 9.25], grip),
        # pommel cap
        box([6.5, -7, 6.5], [9.5, -5, 9.5], pommel),
        # head: 10 long (x), 6 tall, 6 deep, striking faces at x ends
        box([3, 16, 5], [13, 22, 11], side, {'east': face, 'west': face}),
        # two bronze bands around the head and a collar where the haft enters
        box([4.5, 15.75, 4.75], [5.75, 22.25, 11.25], band),
        box([10.25, 15.75, 4.75], [11.5, 22.25, 11.25], band),
        box([6.5, 14.5, 6.5], [9.5, 16, 9.5], band),
        # a squat spike on top, as Gow's hammers have a crowned head
        box([7, 22, 7], [9, 23, 9], face),
    ]
    model = {
        'credit': 'Avatar: Bending Arts - generated by build_scripts/earth/generate_earth_weapon_textures.py',
        'texture_size': [16, 16],
        'textures': {'0': 'avatarbending:item/war_hammer_model', 'particle': 'avatarbending:item/war_hammer'},
        'elements': elements,
        'display': {
            # the fist closes on the green grip (model y ~ 0), so the haft is pushed forward 8 units
            'thirdperson_righthand': {'rotation': [0, -90, 0], 'translation': [0, 8.5, 0.75], 'scale': [0.8, 0.8, 0.8]},
            'thirdperson_lefthand': {'rotation': [0, 90, 0], 'translation': [0, 8.5, 0.75], 'scale': [0.8, 0.8, 0.8]},
            'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 5.2, 1.13], 'scale': [0.5, 0.5, 0.5]},
            'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 5.2, 1.13], 'scale': [0.5, 0.5, 0.5]},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 1, 0], 'scale': [0.4, 0.4, 0.4]},
            'head': {'rotation': [0, 0, 0], 'translation': [0, 6, 0], 'scale': [0.8, 0.8, 0.8]},
        },
    }
    return model


# ==========================================================================================
# Plan 3D Task 4: the other nine weapons. Icons are painted on an integer diagonal grid:
# t = x - y runs along the weapon toward the head (top right), s = x + y - c runs across it
# (s = 0 is the lit upper-left line of a 2px shaft, s = 1 its shaded lower-right line). Whole-
# pixel diagonals keep every shaft and edge an unbroken staircase instead of a dotted line.
# ==========================================================================================
STEEL = [(40, 44, 52), (70, 76, 86), (112, 118, 128), (156, 162, 170), (204, 208, 214), (238, 240, 242)]
GOLD = [(150, 104, 26), (214, 168, 52), (246, 214, 112)]
ROPE = [(104, 76, 44), (150, 116, 70), (190, 158, 104)]


def tool_icon(paint, c=15):
    """paint(t, s, x, y) -> rgb or None for every pixel inside the 1px outline margin."""
    img = new(16, 16)
    for x in range(1, 15):
        for y in range(1, 15):
            rgb = paint(x - y, x + y - c, x, y)
            if rgb:
                put(img, x, y, rgb)
    return img


def stamp(img, pixels):
    """Hand-placed overrides: {(x, y): rgb or None (None clears)}."""
    for (x, y), rgb in pixels.items():
        if rgb is None:
            img.load()[x, y] = (0, 0, 0, 0)
        else:
            put(img, x, y, rgb)


def cord(t, s):
    """Green cord wrap: diagonal crossings, lit on the upper-left line."""
    if s <= 0:
        return GRIP[2] if (t // 2) % 2 == 0 else GRIP[1]
    return GRIP[1] if (t // 2) % 2 == 0 else GRIP[0]


def wood(t, s):
    return WOOD[2] if s <= 0 else (WOOD[1] if t % 6 else WOOD[0])


def ring_pixels(cx, cy, r_in, r_out):
    out = []
    for x in range(16):
        for y in range(16):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if r_in <= d <= r_out:
                out.append((x, y, (x + 0.5 - cx) + (y + 0.5 - cy)))   # side: + = lower right
    return out


# --- Kyoshi Warrior katana: slim bright blade, gold tsuba, green diamond-wrapped tsuka ------
def kyoshi_katana_icon():
    def paint(t, s, x, y):
        if -3 <= t <= 13 and s in (0, 1):
            if t == 13 and s == 1:
                return None
            if t <= -2:
                return GOLD[2] if s == 0 else GOLD[1]                    # habaki collar
            if s == 0:
                return STEEL[5] if t >= 9 or t % 6 == 1 else STEEL[4]    # polished edge
            return STEEL[2] if t < 11 else STEEL[3]
        if t in (-5, -4) and -3 <= s <= 4:                               # round tsuba
            if abs(s - 0.5) > 3:
                return None
            return GOLD[2] if s < 0 else GOLD[1] if s < 3 else GOLD[0]
        if -12 <= t <= -6 and s in (0, 1):                               # tsuka: green ito diamonds
            return GRIP[2] if (t + s) % 4 == 0 else GRIP[1] if s == 0 else GRIP[0]
        if t in (-14, -13) and s in (0, 1):
            return GOLD[1] if s == 0 else GOLD[0]                       # kashira
        return None
    img = tool_icon(paint)
    outline(img)
    return img


# --- Dadao: broad single-edged chopping blade, clipped tip, ring pommel ---------------------
def earth_kingdom_dadao_icon():
    def paint(t, s, x, y):
        if -2 <= t <= 13:
            s_min = max(-1, t - 9)
            s_max = 1 if t < 0 else 2 if t < 4 else 3
            if s_min <= s <= s_max:
                if s == s_max:
                    return STEEL[5]                                      # the cutting edge
                if s == s_min:
                    return STEEL[4] if t > 9 else STEEL[3]               # spine, sloped clip
                if s == s_max - 1 and t > 0:
                    return STEEL[3]
                return STEEL[2]
        if t in (-4, -3) and -2 <= s <= 3:
            return BRONZE[3] if s < 0 else BRONZE[2] if s < 2 else BRONZE[1]
        if -10 <= t <= -5 and s in (0, 1):
            return cord(t, s)
        return None
    img = tool_icon(paint)
    for x, y, side in ring_pixels(2.6, 13.4, 0.8, 1.9):
        if get(img, x, y)[3] == 0:
            put(img, x, y, BRONZE[3] if side < -0.5 else BRONZE[2] if side < 0.8 else BRONZE[1])
    outline(img)
    return img


# --- Hook sword: straight blade ending in a crook, crescent hand guard, dagger pommel --------
def hook_sword_icon():
    def paint(t, s, x, y):
        if -4 <= t <= 8 and s in (0, 1):
            return STEEL[4] if s == 0 else STEEL[2]
        # crescent guard beside the grip: a moon blade bowed outward, horns toward tip and pommel
        if -12 <= t <= -2 and s >= 2:
            centre = 1.6 + 3.2 * math.sin(math.pi * (t + 12) / 10.0)
            if abs(s - centre) <= 0.95:
                return STEEL[4] if s - centre < 0 else STEEL[2]
        if t in (-6, -5) and -1 <= s <= 2:
            return BRONZE[3] if s <= 0 else BRONZE[1]                    # guard bar
        if -11 <= t <= -7 and s in (0, 1):
            return cord(t, s)
        if t == -12 and s == 1:
            return STEEL[3]                                              # dagger pommel
        if t == -13 and s == 0:
            return STEEL[4]
        return None
    img = tool_icon(paint, c=17)
    # the crook: the blade rises, bends back over its own spine and points down at the hilt
    for x, y, side in ring_pixels(11.4, 4.0, 1.5, 2.6):
        ang = math.degrees(math.atan2(4.0 - (y + 0.5), (x + 0.5) - 11.4))
        if -25 <= ang <= 215 and y <= 5:
            d = math.hypot(x + 0.5 - 11.4, y + 0.5 - 4.0)
            put(img, x, y, STEEL[5] if (d > 2.1 and side < 0) else STEEL[4] if d > 2.1 else STEEL[2])
    outline(img)
    return img


# --- Earth Army axe: broad crescent bit on the lit side, bronze socket, cord grip ------------
def earth_army_axe_icon():
    def paint(t, s, x, y):
        if 3 <= t <= 12:
            bulge = 5.2 - 0.22 * (t - 7.5) ** 2
            s_min = -1 - int(round(max(0.0, bulge)))
            if s_min <= s <= -1:
                if s == s_min:
                    return STEEL[5]                                      # bright crescent edge
                if s == s_min + 1:
                    return STEEL[4]
                return STEEL[2] if s == -1 else STEEL[3]
            if 6 <= t <= 9 and 2 <= s <= 3:
                return STEEL[2] if s == 2 else STEEL[1]                  # short poll behind
        if 5 <= t <= 10 and s in (0, 1):
            return BRONZE[3] if s == 0 else BRONZE[1]                    # socket
        if -12 <= t <= 11 and s in (0, 1):
            if t <= -6:
                return cord(t, s)
            return wood(t, s)
        if t in (-14, -13) and s in (0, 1):
            return BRONZE[2]
        return None
    img = tool_icon(paint, c=16)
    outline(img)
    return img


# --- Earth Army spear: leaf blade, green horsehair tassel, bronze ferrule, long haft ---------
def earth_army_spear_icon():
    def paint(t, s, x, y):
        if 5 <= t <= 14:
            half = 3.0 * math.sin(math.pi * (t - 4.0) / 11.0) ** 0.7 if t < 14 else 0.3
            if abs(s - 0.5) <= half + 0.01:
                if s < 0:
                    return STEEL[5]
                if s == 0:
                    return STEEL[4]
                if s == 1:
                    return STEEL[2]
                return STEEL[3]
        if t in (3, 4) and s in (0, 1):
            return BRONZE[3] if s == 0 else BRONZE[1]
        if -1 <= t <= 2 and -3 <= s <= 4:                                # tassel flares back
            if abs(s - 0.5) <= 1.0 + 0.9 * (2 - t):
                return GRIP[2] if (s + t) % 3 == 0 else GRIP[1] if s < 2 else GRIP[0]
        if -14 <= t <= 3 and s in (0, 1):
            if t <= -13:
                return BRONZE[2]
            return wood(t, s)
        return None
    img = tool_icon(paint)
    outline(img)
    return img


# --- Earth Army polearm (guandao): broad curved blade with a back spike, dragon collar -------
def earth_army_polearm_icon():
    def paint(t, s, x, y):
        if 5 <= t <= 14:
            k = (t - 5) / 9.0
            s_min = 0 - int(round(2.6 * math.sin(math.pi * min(1.0, k * 1.15))))
            s_max = 2 if t < 12 else 1
            if t >= 13:
                s_min = max(s_min, 0)
            if s_min <= s <= s_max:
                if s == s_min:
                    return STEEL[5]
                if s == s_max:
                    return STEEL[1]
                return STEEL[4] if s == s_min + 1 else STEEL[3] if s <= 0 else STEEL[2]
            if t in (7, 8) and 3 <= s <= 4:
                return STEEL[2]                                          # back spike
        if t in (3, 4) and -1 <= s <= 2:
            return BRONZE[3] if s <= 0 else BRONZE[2] if s == 1 else BRONZE[1]
        if 0 <= t <= 2 and 2 <= s <= 3:
            return GRIP[1] if s == 2 else GRIP[0]                        # tassel under the collar
        if -13 <= t <= 2 and s in (0, 1):
            return wood(t, s)
        if t == -14 and s == 0:
            return STEEL[3]
        return None
    img = tool_icon(paint)
    outline(img)
    return img


# --- Kama: farm sickle; wood handle with cord, a curved blade sweeping left from the top -----
def kama_icon():
    def paint(t, s, x, y):
        if -12 <= t <= 4 and s in (0, 1):
            if t <= -11:
                return BRONZE[2]
            if t <= -6:
                return cord(t, s)
            return wood(t, s)
        if t in (5, 6) and s in (0, 1):
            return BRONZE[3] if s == 0 else BRONZE[1]
        return None
    img = tool_icon(paint, c=18)
    # blade: from the ferrule it sweeps up and left and hooks down at the tip; edge underneath
    stamp(img, {
        (11, 4): STEEL[3], (12, 4): STEEL[2],
        (10, 3): STEEL[4], (11, 3): STEEL[3], (12, 3): STEEL[2],
        (9, 2): STEEL[4], (10, 2): STEEL[4], (11, 2): STEEL[3],
        (5, 2): STEEL[4], (6, 1): STEEL[4], (7, 1): STEEL[4], (8, 1): STEEL[3], (6, 2): STEEL[3],
        (7, 2): STEEL[2], (8, 2): STEEL[3],
        (4, 3): STEEL[3], (3, 4): STEEL[3],
        (5, 3): STEEL[5], (6, 3): STEEL[5], (7, 3): STEEL[5], (8, 3): STEEL[5], (9, 3): STEEL[5],
        (4, 4): STEEL[5],
    })
    outline(img)
    return img


# --- Hammer and chain: a banded sledge head on a short haft, an iron chain and a hand ring ---
def hammer_and_chain_icon():
    def paint(t, s, x, y):
        if 6 <= t <= 12 and -5 <= s <= 5:
            if s == -5:
                return STEEL[4] if t > 7 else STEEL[3]                   # lit striking face
            if s == 5:
                return STEEL[1]
            if s in (-3, 3):
                return BRONZE[3] if t >= 11 else BRONZE[2] if s < 0 else BRONZE[1]
            if t >= 11:
                return STEEL[4] if s < 1 else STEEL[3]
            return STEEL[3] if s < -1 else STEEL[2] if s < 3 else STEEL[1]
        if 0 <= t <= 5 and s in (0, 1):
            return wood(t, s)
        if t == -1 and s in (0, 1):
            return STEEL[3] if s == 0 else STEEL[1]                      # eye bolt
        return None
    img = tool_icon(paint, c=16)
    # the chain hangs from the eye bolt in a slack curve: links alternate face-on (lit) and
    # edge-on (dark), down to the iron hand ring
    path = []
    for i in range(300):
        k = i / 299
        x = 7.6 - 4.4 * k - 1.6 * math.sin(math.pi * k)
        y = 8.9 + 2.4 * k + 1.6 * math.sin(math.pi * k)
        p = (int(x), int(y))
        if not path or path[-1] != p:
            if path and abs(p[0] - path[-1][0]) + abs(p[1] - path[-1][1]) == 2:
                path.append((path[-1][0], p[1]))
            path.append(p)
    for n, p in enumerate(path):
        put(img, p[0], p[1], [STEEL[4], STEEL[3], STEEL[1]][n % 3])
    for x, y, side in ring_pixels(2.9, 12.9, 0.75, 1.85):
        if get(img, x, y)[3] == 0:
            put(img, x, y, STEEL[4] if side < -0.5 else STEEL[3] if side < 0.8 else STEEL[1])
    outline(img)
    return img


# --- Meteor hammer: two iron weights joined by a long twisted rope --------------------------
def meteor_hammer_icon():
    img = new(16, 16)

    def ball(cx, cy, r):
        for x in range(16):
            for y in range(16):
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                d = math.hypot(dx, dy)
                if d <= r:
                    lit = (-dx - dy) / max(d, 0.01)
                    if d < 0.9 and dx < 0 and dy < 0:
                        put(img, x, y, STEEL[5])
                    elif d > r - 0.9:
                        put(img, x, y, STEEL[3] if lit > 0.4 else STEEL[1])
                    else:
                        put(img, x, y, STEEL[3] if lit > 0 else STEEL[2])
    prev = None
    n = 0
    for i in range(400):
        k = i / 399
        p = (int(4.6 + 6.4 * k + 1.7 * math.sin(math.pi * 2 * k)),
             int(10.8 - 6.4 * k + 1.7 * math.sin(math.pi * 2 * k)))
        if p == prev:
            continue
        if prev and abs(p[0] - prev[0]) + abs(p[1] - prev[1]) == 2:
            put(img, prev[0], p[1], ROPE[1])                             # keep the rope 4-connected
        put(img, p[0], p[1], ROPE[2] if n % 2 == 0 else ROPE[0])
        n += 1
        prev = p
    ball(11.8, 3.8, 2.6)
    ball(3.6, 12.0, 2.3)
    put(img, 10, 6, BRONZE[2])
    put(img, 5, 10, BRONZE[2])
    outline(img)
    return img


# ==========================================================================================
# 3D hand models for the nine weapons. All share one 32x32 parts atlas (earth_weapon_parts.png):
# each named region is a small swatch (beaten iron, blade gradient, bright edge, wood grain,
# green cord, Kyoshi diamond wrap, rope, chain link, tassel, bronze, gold, ball weight).
# Model convention: the grip is centred on y = 0 (x, z = 8), the weapon extends along +y, blades
# lie in the x-y plane (thin in z) with the cutting edge toward +x, so one set of display
# transforms puts the fist on every grip.
# ==========================================================================================
PARTS = 'earth_weapon_parts'
REGIONS = {   # name -> (px x, px y, w, h) in the 32x32 atlas
    'iron': (0, 0, 8, 8), 'blade': (8, 0, 4, 8), 'edge': (12, 0, 4, 8), 'steel': (16, 0, 4, 8),
    'steel_dark': (20, 0, 4, 8), 'steel_hi': (24, 0, 4, 8), 'chain': (28, 0, 4, 8),
    'wood': (0, 8, 4, 8), 'wood_dark': (4, 8, 4, 8), 'cord': (8, 8, 4, 8), 'ito': (12, 8, 4, 8),
    'rope': (16, 8, 4, 8), 'tassel': (20, 8, 4, 8), 'bronze': (24, 8, 4, 4), 'bronze_hi': (28, 8, 4, 4),
    'gold': (24, 12, 4, 4), 'gold_hi': (28, 12, 4, 4), 'ball': (0, 16, 8, 8),
}
PALE = (226, 218, 188)


def parts_atlas():
    img = new(32, 32)

    def region(name, fn):
        x0, y0, w, h = REGIONS[name]
        for x in range(w):
            for y in range(h):
                put(img, x0 + x, y0 + y, fn(x, y, w, h))

    region('iron', lambda x, y, w, h: shade(IRON[1] if x in (0, w - 1) or y in (0, h - 1) else IRON[2],
                                            ((x * 7 + y * 13) % 5 - 2) * 3))
    region('blade', lambda x, y, w, h: [STEEL[2], STEEL[3], STEEL[4], STEEL[5]][x])
    region('edge', lambda x, y, w, h: STEEL[5] if (x + y) % 3 else STEEL[4])
    region('steel', lambda x, y, w, h: shade(STEEL[3], ((x * 5 + y * 3) % 3 - 1) * 4))
    region('steel_dark', lambda x, y, w, h: STEEL[1] if (x + y) % 4 else STEEL[2])
    region('steel_hi', lambda x, y, w, h: STEEL[5] if x < 2 else STEEL[4])
    region('chain', lambda x, y, w, h: (STEEL[4] if y in (0, 1) else STEEL[3]) if x in (0, 3) or y in (0, 7)
           else STEEL[0])
    region('wood', lambda x, y, w, h: WOOD[2] if x == 1 else WOOD[1] if (x + y // 3) % 3 else WOOD[0])
    region('wood_dark', lambda x, y, w, h: WOOD[1] if x == 1 else WOOD[0])
    region('cord', lambda x, y, w, h: GRIP[2] if (x + y) % 4 == 0 else GRIP[1] if (x + y) % 4 in (1, 3) else GRIP[0])
    region('ito', lambda x, y, w, h: PALE if (x in (1, 2) and y % 4 in (1, 2)) and (x + y) % 2 == 1
           else GRIP[2] if (x + y) % 4 == 0 else GRIP[1] if (x - y) % 4 == 0 else GRIP[0])
    region('rope', lambda x, y, w, h: ROPE[2] if (x + y) % 3 == 0 else ROPE[1] if (x + y) % 3 == 1 else ROPE[0])
    region('tassel', lambda x, y, w, h: GRIP[2] if x == 1 and y < 6 else GRIP[1] if (x * 3 + y) % 5 else GRIP[0])
    region('bronze', lambda x, y, w, h: BRONZE[2] if (x + y) % 3 else BRONZE[3])
    region('bronze_hi', lambda x, y, w, h: BRONZE[3])
    region('gold', lambda x, y, w, h: GOLD[1] if (x + y) % 3 else GOLD[2])
    region('gold_hi', lambda x, y, w, h: GOLD[2])

    def ball(x, y, w, h):
        dx, dy = x + 0.5 - 2.8, y + 0.5 - 2.8
        d = math.hypot(dx, dy)
        return STEEL[5] if d < 1.0 else STEEL[4] if d < 2.2 else STEEL[3] if d < 4.0 else STEEL[2] if d < 6 else STEEL[1]
    region('ball', ball)
    return img


def uv(name):
    x, y, w, h = REGIONS[name]
    return [x / 2, y / 2, (x + w) / 2, (y + h) / 2]


def part(frm, to, name, faces=None, rotation=None):
    """A model element textured from one atlas region (per-face overrides in ``faces``).

    Shapes below are written with the cutting edge / head toward +x for readability; part()
    mirrors them in x so the edge ends up on -x, the side vanilla tools put their heads on (it
    faces forward and down in third person and toward the screen centre in first person). The
    south face's u is reversed so a spine-to-edge gradient reads the same from both sides."""
    frm, to = [16 - to[0], frm[1], frm[2]], [16 - frm[0], to[1], to[2]]
    el = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': {}}
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        r = uv((faces or {}).get(face, name))
        if face == 'south':
            r = [r[2], r[1], r[0], r[3]]
        el['faces'][face] = {'uv': r, 'texture': '#0'}
    if rotation:
        r = dict(rotation)
        if r['axis'] in ('y', 'z'):
            r['angle'] = -r['angle']
        r['origin'] = [16 - r['origin'][0], r['origin'][1], r['origin'][2]]
        el['rotation'] = r
    return el


def rot(axis, angle, origin):
    return {'angle': angle, 'axis': axis, 'origin': origin}


def hand_model(name, elements, tilt, long_weapon=False):
    """Display transforms that keep the fist on the grip (model y = 0) whatever the tilt.

    The war hammer (tilt 0, scale 0.8) was fitted by eye: its grip centre lands at item-space
    (0, 2.1, 0.75) in third person and (1.13, 1.57, 2.82) in first person. Item transforms scale,
    then rotate (Z, then Y), then translate, so for another tilt / scale the translation is solved
    to put the grip centre (0, -8 * scale, 0 from the model centre) on that same point. In third
    person the tilt raises the tip ([0, -90, -tilt]); first person keeps vanilla's 25 degrees."""
    s3, fp = 0.8, (0.32 if long_weapon else 0.4)
    th = math.radians(tilt)
    t3 = [0, round(2.1 + 8 * s3 * math.cos(th), 3), round(0.75 + 8 * s3 * math.sin(th), 3)]
    f = math.radians(25)
    t1 = [1.13, round(1.57 + 8 * fp * math.cos(f), 3), round(2.82 - 8 * fp * math.sin(f), 3)]
    return {
        'credit': 'Avatar: Bending Arts - generated by build_scripts/earth/generate_earth_weapon_textures.py',
        'texture_size': [32, 32],
        'textures': {'0': 'avatarbending:item/' + PARTS, 'particle': 'avatarbending:item/' + name},
        'elements': elements,
        'display': {
            'thirdperson_righthand': {'rotation': [0, -90, -tilt], 'translation': t3, 'scale': [s3] * 3},
            'thirdperson_lefthand': {'rotation': [0, 90, tilt], 'translation': t3, 'scale': [s3] * 3},
            'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': t1, 'scale': [fp] * 3},
            'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': t1, 'scale': [fp] * 3},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 1, 0], 'scale': [0.3 if long_weapon else 0.4] * 3},
            'head': {'rotation': [0, 0, 0], 'translation': [0, 6, 0], 'scale': [0.8, 0.8, 0.8]},
        },
    }


def katana_model():
    return [
        part([7, -7, 7], [9, -6, 9], 'gold'),                            # kashira
        part([7.25, -6, 7.25], [8.75, 4, 8.75], 'ito'),                  # green diamond-wrapped tsuka
        part([5.5, 4, 6.5], [10.5, 5, 9.5], 'gold'),                     # tsuba, an oval of two crossed plates
        part([6.5, 4, 5.5], [9.5, 5, 10.5], 'gold'),
        part([7.1, 5, 7.4], [8.9, 6.5, 8.6], 'gold_hi'),                 # habaki
        part([7.25, 6.5, 7.75], [8.9, 21, 8.25], 'blade'),
        part([8.9, 6.5, 7.85], [9.2, 21, 8.15], 'edge'),
        part([7.1, 6.5, 7.7], [7.45, 21, 8.3], 'steel_dark'),           # mune (back ridge)
        # kissaki: the point rises from the edge to the spine
        part([7.25, 21, 7.8], [9.2, 22.2, 8.2], 'edge'),
        part([7.25, 22.2, 7.82], [8.4, 23.4, 8.18], 'edge'),
        part([7.25, 23.4, 7.85], [7.8, 24.2, 8.15], 'steel_hi'),
    ]


def dadao_model():
    return [
        part([6, -11, 7.5], [10, -10, 8.5], 'bronze'),                   # ring pommel (a square ring)
        part([6, -10, 7.5], [7, -7, 8.5], 'bronze'),
        part([9, -10, 7.5], [10, -7, 8.5], 'bronze'),
        part([6.5, -7, 7.25], [9.5, -6, 8.75], 'bronze_hi'),
        part([7.5, -16, 7.6], [8.5, -11, 8.4], 'tassel'),                # cord tassel from the ring
        part([7, -6, 7], [9, 4, 9], 'cord'),
        part([5.5, 4, 6.5], [10.5, 5.5, 9.5], 'bronze'),                 # guard
        part([7, 5.5, 7.6], [10, 13, 8.4], 'blade'),                     # broad blade, widening
        part([10, 5.5, 7.75], [10.5, 13, 8.25], 'edge'),
        part([7, 13, 7.6], [11, 19, 8.4], 'blade'),
        part([11, 13, 7.75], [11.6, 19.5, 8.25], 'edge'),
        part([8.2, 19, 7.65], [11, 20.5, 8.35], 'blade'),                # the clipped tip
        part([9.6, 20.5, 7.7], [11.6, 21.5, 8.3], 'edge'),
        part([7, 5.5, 7.55], [7.4, 19, 8.45], 'steel_dark'),             # thick spine
    ]


def hook_sword_model():
    return [
        part([7.75, -11, 7.75], [8.25, -9, 8.25], 'steel_hi'),           # dagger pommel
        part([7.4, -9, 7.4], [8.6, -6, 8.6], 'steel'),
        part([7.25, -6, 7.25], [8.75, 3, 8.75], 'cord'),
        part([6.5, 3, 7.25], [11, 4, 8.75], 'bronze'),                   # guard bar out to the crescent
        part([11, -3, 7.6], [12, 3, 8.4], 'steel'),                      # crescent guard, horns to tip and pommel
        part([10.4, 3, 7.6], [11.4, 6, 8.4], 'steel'),
        part([9.9, 6, 7.7], [10.6, 8.5, 8.3], 'edge'),
        part([10.4, -6, 7.6], [11.4, -3, 8.4], 'steel'),
        part([9.9, -8.5, 7.7], [10.6, -6, 8.3], 'edge'),
        part([12, -2, 7.75], [12.4, 2, 8.25], 'edge'),
        part([7.25, 4, 7.7], [8.75, 22, 8.3], 'blade'),                  # straight blade
        part([8.75, 5, 7.8], [9.1, 21.5, 8.2], 'edge'),
        part([6.6, 22, 7.7], [9.1, 24.5, 8.3], 'blade'),                 # the crook over the spine
        part([6.2, 24.5, 7.7], [8.6, 25.5, 8.3], 'edge'),
        part([4.4, 23.4, 7.7], [6.8, 25.5, 8.3], 'edge'),
        part([3.4, 21, 7.7], [5.2, 24.4, 8.3], 'blade'),
        part([3.7, 19, 7.75], [4.8, 21, 8.25], 'edge'),                  # hook tip, pointing back down
    ]


def axe_model():
    return [
        part([6.75, -11, 6.75], [9.25, -10, 9.25], 'bronze'),
        part([7, -10, 7], [9, 20, 9], 'wood'),
        part([6.75, -9, 6.75], [9.25, 1, 9.25], 'cord'),
        part([7.25, 20, 7.25], [8.75, 21, 8.75], 'bronze_hi'),
        part([6.6, 13, 6.6], [9.4, 19, 9.4], 'bronze'),                  # socket
        part([9.4, 13.5, 7.5], [13, 18.5, 8.5], 'iron'),                 # cheek
        part([13, 11.5, 7.6], [15, 20.5, 8.4], 'blade'),                 # flaring bit
        part([15, 11, 7.7], [15.8, 21, 8.3], 'edge'),
        part([14, 9.8, 7.75], [15.6, 11.5, 8.25], 'edge'),               # crescent horns
        part([14, 20.5, 7.75], [15.6, 22.2, 8.25], 'edge'),
        part([4.8, 14.5, 7.25], [6.6, 17.5, 8.75], 'steel_dark'),        # poll
    ]


def spear_model():
    return [
        part([7, -16, 7], [9, -14, 9], 'bronze'),                        # butt cap
        part([7.25, -14, 7.25], [8.75, 22, 8.75], 'wood'),
        part([7, -3, 7], [9, 3, 9], 'cord'),                             # hand wrap
        part([7.1, 14, 7.1], [8.9, 16, 8.9], 'tassel'),                  # green horsehair tassel,
        part([6.6, 16, 6.6], [9.4, 19, 9.4], 'tassel'),                  # flaring back from the socket
        part([6.9, 19, 6.9], [9.1, 22, 9.1], 'bronze'),                  # socket
        part([7.4, 22, 7.6], [8.6, 23, 8.4], 'blade'),                   # leaf head, widest low
        part([6.2, 23, 7.6], [9.8, 27, 8.4], 'blade'),
        part([5.8, 24, 7.7], [10.2, 26, 8.3], 'edge'),
        part([6.6, 27, 7.65], [9.4, 29.5, 8.35], 'blade'),
        part([7.1, 29.5, 7.7], [8.9, 31, 8.3], 'edge'),
        part([7.6, 31, 7.75], [8.4, 32, 8.25], 'edge'),
        part([7.75, 22, 7.4], [8.25, 30.5, 8.6], 'steel_hi'),            # midrib
    ]


def polearm_model():
    return [
        part([7, -16, 7], [9, -13, 9], 'steel'),                         # butt ferrule
        part([7.25, -13, 7.25], [8.75, 17, 8.75], 'wood'),
        part([7, -2, 7], [9, 2, 9], 'cord'),
        part([6.8, 16, 6.8], [9.2, 17, 9.2], 'gold'),
        part([6.5, 17, 6.5], [9.5, 20, 9.5], 'bronze'),                  # dragon-mouth collar
        part([5.9, 12.5, 7.6], [7.25, 17, 8.4], 'tassel'),
        part([7, 20, 7.6], [10.5, 22.5, 8.4], 'blade'),                  # broad crescent blade, the
        part([10.5, 20.5, 7.75], [11.1, 22.5, 8.25], 'edge'),            # edge bellying forward
        part([7, 22.5, 7.6], [12, 26, 8.4], 'blade'),
        part([12, 22.5, 7.75], [12.7, 26, 8.25], 'edge'),
        part([7, 26, 7.6], [12.6, 29, 8.4], 'blade'),
        part([12.6, 26, 7.75], [13.3, 29, 8.25], 'edge'),
        part([7.6, 29, 7.6], [12, 31, 8.4], 'blade'),
        part([12, 29, 7.75], [12.7, 31, 8.25], 'edge'),
        part([8.4, 31, 7.65], [11.4, 32, 8.35], 'edge'),                 # point sweeping back
        part([5.2, 23, 7.7], [7, 24.5, 8.3], 'steel_dark'),              # back spike
        part([4.4, 23.4, 7.75], [5.2, 24.2, 8.25], 'steel'),
        part([7, 20, 7.55], [7.4, 31, 8.45], 'steel_dark'),              # thick spine
    ]


def kama_model():
    return [
        part([7, -8, 7], [9, -7, 9], 'bronze'),
        part([7.25, -7, 7.25], [8.75, 9, 8.75], 'wood'),
        part([7, -6, 7], [9, 0, 9], 'cord'),
        part([7, 8, 7], [9, 10.5, 9], 'bronze'),                         # ferrule
        part([8, 9, 7.75], [13, 11, 8.25], 'blade'),                     # blade sweeps forward, curving down
        part([8.5, 8.5, 7.85], [13, 9, 8.15], 'edge'),
        part([13, 8.4, 7.75], [17, 10.4, 8.25], 'blade'),
        part([13, 7.9, 7.85], [17, 8.4, 8.15], 'edge'),
        part([17, 7.3, 7.8], [19.5, 9.2, 8.2], 'blade'),
        part([17, 6.8, 7.85], [19.5, 7.3, 8.15], 'edge'),
        part([19.5, 6.2, 7.85], [21, 8.4, 8.15], 'edge'),                # hooked point
    ]


def hammer_and_chain_model():
    els = [
        part([6, -8, 7.5], [10, -7, 8.5], 'steel'),                      # hand ring at the chain's end
        part([6, -7, 7.5], [7, -5, 8.5], 'steel'),
        part([9, -7, 7.5], [10, -5, 8.5], 'steel'),
        part([7, -5, 7], [9, 3, 9], 'cord'),                             # wrapped hand grip
    ]
    y = 3.0
    flat = True
    while y < 22:                                                        # links, alternating planes
        if flat:
            els.append(part([7.1, y, 7.75], [8.9, y + 3, 8.25], 'chain'))
        else:
            els.append(part([7.75, y, 7.1], [8.25, y + 3, 8.9], 'chain'))
        flat = not flat
        y += 2.4
    els += [
        part([7.5, y, 7.5], [8.5, y + 1, 8.5], 'steel_dark'),            # eye bolt
        part([7, y + 1, 7], [9, 26, 9], 'wood'),                         # short haft
        part([3, 26, 5], [13, 32, 11], 'iron', {'east': 'steel', 'west': 'steel'}),   # sledge head
        part([4.6, 25.75, 4.75], [5.8, 32, 11.25], 'bronze'),
        part([10.2, 25.75, 4.75], [11.4, 32, 11.25], 'bronze'),
    ]
    return els


def meteor_hammer_model():
    def weight(cx, cy):
        return [
            part([cx - 2, cy - 2, 6], [cx + 2, cy + 2, 10], 'ball'),
            part([cx - 1.5, cy - 2.5, 6.5], [cx + 1.5, cy + 2.5, 9.5], 'ball'),
            part([cx - 2.5, cy - 1.5, 6.5], [cx + 2.5, cy + 1.5, 9.5], 'ball'),
            part([cx - 1.5, cy - 1.5, 5.5], [cx + 1.5, cy + 1.5, 10.5], 'ball'),
        ]
    s, c = math.sin(math.radians(22.5)), math.cos(math.radians(22.5))
    bend_x, bend_y = 8 - 8 * s, 12 + 8 * c                               # top of the leaning segment
    return [
        part([7, -2, 7], [9, 3, 9], 'rope'),                             # rope wound round the hand
        part([7.6, -9, 7.6], [8.4, -2, 8.4], 'rope'),                    # short end, hanging weight
        *weight(8, -12.5),
        part([7.6, -9.6, 7.6], [8.4, -9, 8.4], 'bronze_hi'),
        part([7.6, 3, 7.6], [8.4, 12, 8.4], 'rope'),                     # long end: an S-curve in flight
        part([7.6, 12, 7.6], [8.4, 20, 8.4], 'rope', rotation=rot('z', 22.5, [8, 12, 8])),
        part([bend_x - 0.4, bend_y, 7.6], [bend_x + 0.4, bend_y + 8, 8.4], 'rope',
             rotation=rot('z', -22.5, [bend_x, bend_y, 8])),
        part([7.6, 26.6, 7.6], [8.4, 27.4, 8.4], 'bronze_hi'),
        *weight(8, 29.4),
    ]


MODELS = {   # name -> (builder, third-person tilt in degrees, long weapon)
    'hammer_and_chain': (hammer_and_chain_model, 15, True),
    'meteor_hammer': (meteor_hammer_model, 15, True),
    'kama': (kama_model, 40, False),
    'earth_army_axe': (axe_model, 35, False),
    'earth_army_spear': (spear_model, 25, True),
    'earth_army_polearm': (polearm_model, 25, True),
    'earth_kingdom_dadao': (dadao_model, 40, False),
    'hook_sword': (hook_sword_model, 40, False),
    'kyoshi_katana': (katana_model, 40, False),
}


ICONS = {
    'hammer_and_chain': hammer_and_chain_icon,
    'meteor_hammer': meteor_hammer_icon,
    'kama': kama_icon,
    'earth_army_axe': earth_army_axe_icon,
    'earth_army_spear': earth_army_spear_icon,
    'earth_army_polearm': earth_army_polearm_icon,
    'earth_kingdom_dadao': earth_kingdom_dadao_icon,
    'hook_sword': hook_sword_icon,
    'kyoshi_katana': kyoshi_katana_icon,
}


def main():
    save(war_hammer_icon(), TEX_ITEM, 'war_hammer.png')
    save(war_hammer_model_texture(), TEX_ITEM, 'war_hammer_model.png')
    separate_model('war_hammer', war_hammer_model(), gui_parent='minecraft:item/handheld')
    save(parts_atlas(), TEX_ITEM, PARTS + '.png')
    for name, draw in ICONS.items():
        save(draw(), TEX_ITEM, name + '.png')
        build, tilt, long_weapon = MODELS[name]
        separate_model(name, hand_model(name, build(), tilt, long_weapon), gui_parent='minecraft:item/handheld')
    print('wrote %d weapon icons and hand models (+ war hammer)' % len(ICONS))


if __name__ == '__main__':
    main()
