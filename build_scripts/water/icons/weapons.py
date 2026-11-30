"""Water Tribe weapons (Plan 2B Task 4): the bone-headed spear and the notched wolf armor shield.

Textures here:
  bone_spear        16x16 inventory / item-frame icon (diagonal, head top right)
  bone_spear_model  16x16 atlas for the 3D in-hand spear (models/item/bone_spear_in_hand.json)
  wolf_shield_model 64x64 atlas for the 3D hexagonal shield (models/item/wolf_shield.json)

The shield's outline lives in SHIELD_ROWS, shared with generate_weapon_models.py, so the painted
rim follows the modelled hexagon and its two side notches exactly.
"""
import math
import random

from PIL import Image

from pixelart import *  # noqa: F401,F403

WOOD = (138, 96, 58)          # driftwood / spruce haft
WOOD_DARK = (92, 60, 34)
BONE = (232, 222, 196)        # carved bone and whale-tooth ivory
BONE_SHADOW = (186, 170, 136)
BONE_DEEP = (140, 124, 94)
LEATHER_GRIP = (96, 64, 40)   # seal-leather wrap
OUTLINE = (30, 22, 18)
NAVY_DEEP = (18, 32, 72)


# --- the shield's shape (model pixels, JSON frame: x across, y up, plate centred on 0) ----------
def _shield_rows():
    """(y0, y1, half_width) bands, bottom to top. A tall hexagon: straight sides from y=-6 to 6,
    45-degree shoulders to blunt 2 px points at y=+-11, and a notch 2 px deep, 3 px tall, cut into
    each side at mid-height for the spear (water spec 4)."""
    top = []
    for i in range(10):
        hw = max(1.0, 6 - 0.5 * (i + 1))
        top.append((6 + 0.5 * i, 6.5 + 0.5 * i, hw))
    body = [(1.5, 6.0, 6.0), (1.0, 1.5, 5.0), (-1.0, 1.0, 4.0), (-1.5, -1.0, 5.0), (-6.0, -1.5, 6.0)]
    bottom = [(-y1, -y0, hw) for (y0, y1, hw) in top]
    return bottom[::-1] + body[::-1] + top


SHIELD_ROWS = _shield_rows()
NOTCH_Y = (-1.0, 1.0)
NOTCH_HALF_WIDTH = 4.0
PLATE_HALF_WIDTH = 6.0
SHIELD_TEX = 64          # atlas size; 1 UV unit = 4 texels
SHIELD_DENSITY = 2       # texels per model pixel on the painted faces
FRONT_ORIGIN = (0, 0)    # front painting: 24 x 44 texels
BACK_ORIGIN = (24, 0)    # back boards: 24 x 44 texels
RIM_SWATCH = (48, 0, 52, 4)        # bone for the plate's edges
GRIP_SWATCH = (48, 8, 56, 32)      # leather-wrapped wooden grip
FRONT_W, FRONT_H = 12 * SHIELD_DENSITY, 22 * SHIELD_DENSITY


def shield_half_width(y):
    """Half width of the plate at model height y (0 outside it)."""
    for (y0, y1, hw) in SHIELD_ROWS:
        if y0 <= y < y1:
            return hw
    return 0.0


def _front_inside(tx, ty):
    """Is front texel (tx, ty) on the plate? Texel centre to model coordinates."""
    x = (tx + 0.5) / SHIELD_DENSITY - 6
    y = 11 - (ty + 0.5) / SHIELD_DENSITY
    return abs(x) < shield_half_width(y)


def _edge_distance(tx, ty, inside):
    """Chebyshev distance in texels from (tx, ty) to the nearest texel off the plate."""
    for d in range(1, 6):
        for dy in range(-d, d + 1):
            for dx in range(-d, d + 1):
                if max(abs(dx), abs(dy)) != d:
                    continue
                q = (tx + dx, ty + dy)
                if not inside(*q):
                    return d
    return 6


def _lit(rgb, tx, ty, w, h, strength):
    """Gentle dome shading of the whole plate, lit from the top left."""
    nx, ny = (tx + 0.5) / w * 2 - 1, (ty + 0.5) / h * 2 - 1
    lam = -(nx * LIGHT[0] + ny * LIGHT[1]) * 0.5
    return shade(rgb, lam * strength)


# The Water Tribe wolf head, front view, white on the blue field: two solid pricked ears with dark
# inner fur and blue sky between them, a dark widow's-peak stripe on the brow, slanted eyes with an
# ice-blue glint, a long muzzle that narrows between the two notches, dark nose. W white, S shaded
# white, C dark fur, I eye glint, K nose/eye. Top-left corner at WOLF_AT (front texels); a navy
# outline is painted around it.
WOLF = [
    "...W....W...",
    "..WW....WW..",
    "..WCW..WCW..",
    ".WWCW..WCWW.",
    "WWWWWWWWWWWW",
    "WWWWWCCWWWWW",
    "WIKWWCCWWKIW",
    "SWWKWWWWKWWS",
    "SWWWWWWWWWWS",
    ".SWWWWWWWWS.",
    "..SWWWWWWS..",
    "...WWWWWW...",
    "...SWWWWS...",
    "...WWWWWW...",
    "....WWWW....",
    "....WWWW....",
    "....SWWS....",
    "....KKKK....",
    ".....KK.....",
]
WOLF_AT = (6, 7)
WOLF_COLOURS = {"W": WHITE, "S": (196, 206, 220), "C": (66, 88, 134), "I": ICE, "K": NAVY_DEEP}
WAVE = [(7, 32), (8, 31), (9, 31), (10, 32), (11, 33), (12, 33), (13, 32), (14, 31), (15, 31), (16, 32)]


def _wolf_pixel(tx, ty):
    c, r = tx - WOLF_AT[0], ty - WOLF_AT[1]
    if 0 <= r < len(WOLF) and 0 <= c < len(WOLF[0]) and WOLF[r][c] != ".":
        return WOLF[r][c]
    return None


def wolf_shield_model():
    rnd = random.Random(4)
    im = Image.new("RGBA", (SHIELD_TEX, SHIELD_TEX), (0, 0, 0, 0))
    inside = _front_inside
    for ty in range(FRONT_H):
        for tx in range(FRONT_W):
            if not inside(tx, ty):
                continue
            e = _edge_distance(tx, ty, inside)
            if e <= 2:
                # carved bone rim: lighter outer texel, small segment joints every 5 texels
                c = BONE if e == 1 else BONE_SHADOW
                if (tx + ty) % 5 == 0 and e == 2:
                    c = BONE_DEEP
                c = _lit(c, tx, ty, FRONT_W, FRONT_H, 0.5)
            elif e == 3 and not _wolf_pixel(tx, ty):
                c = NAVY_DEEP                     # painted line inside the rim (the ear tips may cross it)
            else:
                # painted hide over wood: deep sea blue, darker toward the rim, a little brush noise
                base = SEA if e >= 5 else NAVY
                c = shade(base, rnd.uniform(-0.08, 0.06))
                c = _lit(c, tx, ty, FRONT_W, FRONT_H, 0.45)
                k = _wolf_pixel(tx, ty)
                if k:
                    c = _lit(WOLF_COLOURS[k], tx, ty, FRONT_W, FRONT_H, 0.3)
                elif any(_wolf_pixel(tx + dx, ty + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    c = NAVY_DEEP                 # painted outline around the head
                elif (tx, ty) in WAVE:
                    c = WHITE                     # the Water Tribe swell: a white wave crest
                elif (tx, ty - 1) in WAVE:
                    c = shade(SEA, 0.35)
            im.putpixel((FRONT_ORIGIN[0] + tx, FRONT_ORIGIN[1] + ty), c + (255,))

    # back: vertical driftwood boards with two seal-leather straps and bone pegs, bone rim
    for ty in range(FRONT_H):
        for tx in range(FRONT_W):
            if not inside(tx, ty):
                continue
            e = _edge_distance(tx, ty, inside)
            if e <= 1:
                c = BONE_SHADOW
            else:
                board = tx // 6
                c = shade(WOOD, (-0.12, 0.05, -0.04, 0.1)[board % 4])
                if tx % 6 == 0:
                    c = WOOD_DARK                 # seam between boards
                elif rnd.random() < 0.18:
                    c = shade(c, -0.15)           # grain streak
                if ty in (12, 13, 30, 31):
                    c = LEATHER_DARK if ty in (13, 31) else LEATHER
                    if tx % 6 == 3:
                        c = BONE                  # bone peg through the strap
                c = _lit(c, tx, ty, FRONT_W, FRONT_H, 0.3)
            im.putpixel((BACK_ORIGIN[0] + tx, BACK_ORIGIN[1] + ty), c + (255,))

    x0, y0, x1, y1 = RIM_SWATCH
    for y in range(y0, y1):
        for x in range(x0, x1):
            im.putpixel((x, y), shade(BONE, -0.08 * ((x + y) % 3)) + (255,))
    x0, y0, x1, y1 = GRIP_SWATCH
    for y in range(y0, y1):
        for x in range(x0, x1):
            c = LEATHER_GRIP if (y // 2) % 2 else shade(LEATHER_GRIP, 0.18)  # wrapped thong
            im.putpixel((x, y), c + (255,))
    return im


# --- the bone-headed spear --------------------------------------------------------------------
def bone_spear():
    """Inventory icon: a long driftwood haft on the diagonal, a blue-and-white binding, and a
    carved leaf-shaped bone head with a ridge, top right; a bone butt cap bottom left."""
    ic = Icon()
    for x in range(1, 10):
        y = 15 - x
        ic.put(x, y, shade(WOOD, 0.15 if x % 3 else -0.1), "haft")
    for x in range(2, 9):
        ic.put(x + 1, 15 - x, WOOD_DARK, "haft")      # shadow side of the round haft
    ic.put(0, 15, BONE, "cap")
    ic.put(1, 15, BONE_SHADOW, "cap")
    # seal-leather grip a third of the way up
    ic.put(4, 11, LEATHER_GRIP, "haft")
    ic.put(5, 10, LEATHER_GRIP, "haft")
    ic.put(5, 11, shade(LEATHER_GRIP, -0.3), "haft")
    # binding: white / blue / white wraps where head meets haft
    ic.put(9, 6, WHITE, "bind")
    ic.put(10, 6, shade(WHITE, -0.25), "bind")
    ic.put(10, 5, SEA, "bind")
    ic.put(11, 5, NAVY, "bind")
    ic.put(9, 5, SEA, "bind")
    # carved bone head, leaf shaped, lit top left, shadow bottom right, ridge down the middle
    head_light = [(11, 3), (12, 2), (10, 4), (13, 1)]
    head_mid = [(11, 4), (12, 3), (13, 2), (14, 1), (14, 0)]
    head_shadow = [(12, 4), (13, 3), (14, 2), (11, 5)]
    for p in head_light:
        ic.put(p[0], p[1], shade(BONE, 0.3), "head")
    for p in head_mid:
        ic.put(p[0], p[1], BONE, "head")
    for p in head_shadow:
        ic.put(p[0], p[1], BONE_SHADOW, "head")
    ic.put(15, 0, BONE_SHADOW, "head")
    ic.outline()
    return ic.image()


# 3D spear atlas (16x16, 1 texel per model pixel). Regions used by bone_spear_in_hand.json:
SPEAR_WOOD = (0, 0, 4, 16)      # four haft strips, one per side
SPEAR_GRIP = (4, 0, 6, 6)
SPEAR_BIND = (6, 0, 8, 4)
SPEAR_BLADE = (8, 0, 11, 8)     # blade face: u = x + 9.5 for x in [-1.5, 1.5], v = 10.5 - y
SPEAR_BONE = (12, 0, 14, 2)     # bone for edges, cap and socket
SPEAR_BLADE_ROWS = [(3.0, 4.0, 1.0), (4.0, 7.0, 1.5), (7.0, 9.0, 1.0), (9.0, 10.5, 0.5)]


def bone_spear_model():
    rnd = random.Random(7)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x in range(0, 4):
        for y in range(16):
            c = shade(WOOD, (0.05, -0.05, 0.1, -0.12)[x] + rnd.uniform(-0.08, 0.08))
            if rnd.random() < 0.15:
                c = WOOD_DARK                     # knot / grain line
            im.putpixel((x, y), c + (255,))
    for x in range(4, 6):
        for y in range(6):
            im.putpixel((x, y), (LEATHER_GRIP if y % 2 else shade(LEATHER_GRIP, 0.2)) + (255,))
    for x in range(6, 8):
        for y in range(4):
            im.putpixel((x, y), (WHITE if y in (0, 2) else SEA) + (255,))
    for x in range(8, 11):
        for y in range(8):
            yy = 10.5 - (y + 0.5)
            xx = x - 9.5 + 0.5
            c = BONE
            if abs(xx) < 0.6:
                c = shade(BONE, 0.25)             # carved central ridge catches the light
            elif xx > 0:
                c = BONE_SHADOW
            if yy < 4.0 and y % 2 == 0:
                c = BONE_DEEP                     # carved grooves at the socket
            im.putpixel((x, y), c + (255,))
    for x in range(12, 14):
        for y in range(2):
            im.putpixel((x, y), (BONE if (x + y) % 2 else BONE_SHADOW) + (255,))
    return im


ICONS = {
    "bone_spear": bone_spear,
    "bone_spear_model": bone_spear_model,
    "wolf_shield_model": wolf_shield_model,
}


def check(images):
    def count(im, pred):
        return sum(1 for x in range(im.width) for y in range(im.height) if pred(im.getpixel((x, y))))

    spear = images["bone_spear"]
    assert count(spear, lambda p: p[3] and p[:3] == SEA) >= 1, "spear binding must be Water Tribe blue"
    assert count(spear, lambda p: p[3] and p[:3] == WHITE) >= 1, "spear binding must carry white"
    assert count(spear, lambda p: p[3] and p[0] > 200 and p[1] > 190 and p[2] > 160) >= 4, "spear needs a bone head"
    shield = images["wolf_shield_model"]
    assert shield.size == (SHIELD_TEX, SHIELD_TEX)
    front = shield.crop((0, 0, FRONT_W, FRONT_H))
    blue = count(front, lambda p: p[3] and p[2] > p[0] + 40)
    white = count(front, lambda p: p[3] and min(p[:3]) > 190 and p[2] >= p[0])
    assert blue > 200, "the shield face is painted blue (spec 4), got %d" % blue
    assert white > 80, "white wolf head and bone rim, got %d" % white
    # the notch: at mid-height the plate is narrower on both sides than above and below it
    assert shield_half_width(0.0) <= PLATE_HALF_WIDTH - 2 and shield_half_width(3.0) == PLATE_HALF_WIDTH
    assert shield_half_width(-3.0) == PLATE_HALF_WIDTH
    mid = FRONT_H // 2
    row = [front.getpixel((x, mid))[3] for x in range(FRONT_W)]
    assert row[0] == 0 and row[-1] == 0 and row[FRONT_W // 2], "painted face must show both notches"
    # rim pixel on the left edge at y=+3 is bone
    r = front.getpixel((0, int((11 - 3) * SHIELD_DENSITY)))
    assert r[3] and min(r[:3]) > 150, "the rim is white bone-like material (spec 4)"
