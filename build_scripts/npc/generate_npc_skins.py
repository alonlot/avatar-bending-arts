#!/usr/bin/env python3
"""Procedurally generate original 64x64 player-model skins for the NPC benders.

Every pixel is computed here from simple shape rules + a seeded noise; no
external skin is used.  Layout is the standard modern (1.8+) 64x64 skin with
wide (4 px) arms:

    part   base UV  overlay UV   box (w, h, d)
    head   (0,0)    (32,0)       8 x 8 x 8
    body   (16,16)  (16,32)      8 x 12 x 4
    r.arm  (40,16)  (40,32)      4 x 12 x 4
    l.arm  (32,48)  (48,48)      4 x 12 x 4
    r.leg  (0,16)   (0,32)       4 x 12 x 4
    l.leg  (16,48)  (0,48)       4 x 12 x 4

For a box at (u, v): top=(u+d, v), bottom=(u+d+w, v), right=(u, v+d),
front=(u+d, v+d), left=(u+d+w, v+d), back=(u+2d+w, v+d).
"right"/"left" are the character's own right/left.

Run:  python3 build_scripts/npc/generate_npc_skins.py
Writes src/main/resources/assets/avatarbending/textures/entity/npc/<name>.png
"""
import os
import random
from types import SimpleNamespace

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT_DIR = os.path.join(ROOT, "src/main/resources/assets/avatarbending/textures/entity/npc")

PARTS = {
    "head": ((0, 0), (32, 0), (8, 8, 8)),
    "body": ((16, 16), (16, 32), (8, 12, 4)),
    "rarm": ((40, 16), (40, 32), (4, 12, 4)),
    "larm": ((32, 48), (48, 48), (4, 12, 4)),
    "rleg": ((0, 16), (0, 32), (4, 12, 4)),
    "lleg": ((16, 48), (0, 48), (4, 12, 4)),
}

FACE_MUL = {"top": 1.10, "bottom": 0.72, "front": 1.0, "back": 0.90, "right": 0.93, "left": 0.93}


def faces(u, v, w, h, d):
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }


# --------------------------------------------------------------------------
# colour helpers
# --------------------------------------------------------------------------
def clamp(v):
    return max(0, min(255, int(round(v))))


def sh(c, f):
    return tuple(clamp(ch * f) for ch in c[:3])


def mix(a, b, t):
    return tuple(clamp(a[i] * (1 - t) + b[i] * t) for i in range(3))


class Flat(tuple):
    """A colour that must not receive noise/shading (eyes, glow)."""


def flat(c, a=255):
    return Flat((c[0], c[1], c[2], a))


# --------------------------------------------------------------------------
# framework
# --------------------------------------------------------------------------
def paint_skin(name, base_fn, over_fn, noise=0.045, shade=True):
    rng = random.Random("npc-skin-" + name)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()
    for part, (buv, ouv, (w, h, d)) in PARTS.items():
        for layer, (uv, fn) in enumerate(((buv, base_fn), (ouv, over_fn))):
            if fn is None:
                continue
            for face, (fx, fy, fw, fh) in faces(uv[0], uv[1], w, h, d).items():
                for y in range(fh):
                    for x in range(fw):
                        sx = None
                        if face == "right":
                            sx = fw - 1 - x
                        elif face == "left":
                            sx = x
                        # character-relative x for front/back/top (0 = char right)
                        cr = x
                        if face == "back":
                            cr = fw - 1 - x
                        outer = (part in ("rarm", "rleg") and face == "right") or (
                            part in ("larm", "lleg") and face == "left")
                        inner = (part in ("rarm", "rleg") and face == "left") or (
                            part in ("larm", "lleg") and face == "right")
                        ctx = SimpleNamespace(part=part, face=face, x=x, y=y, w=fw, h=fh, sx=sx, cr=cr,
                                              outer=outer, inner=inner, layer=layer,
                                              side=face in ("left", "right"),
                                              left=part in ("larm", "lleg"))
                        c = fn(ctx)
                        if c is None:
                            continue
                        if isinstance(c, Flat):
                            px[fx + x, fy + y] = tuple(c)
                            continue
                        f = 1.0
                        if shade:
                            f = FACE_MUL[face]
                            if face in ("front", "back", "left", "right") and part != "head":
                                f *= 1.04 - 0.08 * (y / max(1, fh - 1))
                            f *= 1.0 + rng.uniform(-noise, noise)
                        rgb = sh(c, f)
                        px[fx + x, fy + y] = (rgb[0], rgb[1], rgb[2], 255)
    return img


# --------------------------------------------------------------------------
# shared palette
# --------------------------------------------------------------------------
EYE_WHITE = (238, 238, 232)
SKINS = {
    "pale": (236, 198, 164),
    "light": (226, 182, 140),
    "medium": (198, 146, 104),
    "tan": (176, 124, 84),
    "brown": (146, 98, 64),
    "dark": (112, 72, 48),
}
HAIR = {
    "black": (26, 22, 24),
    "dkbrown": (58, 38, 26),
    "brown": (88, 58, 36),
    "grey": (150, 148, 146),
    "white": (226, 226, 222),
}
TATTOO = (118, 182, 236)


# --------------------------------------------------------------------------
# head (base layer) – face, hair, beard
# --------------------------------------------------------------------------
def make_head(P):
    skin = P["skin"]
    hair = P.get("hair", HAIR["black"])
    style = P.get("style", "short")
    beard = P.get("beard")
    beard_c = P.get("beard_c", hair)
    brow = P.get("brow", sh(hair, 0.9) if style != "bald" else (60, 44, 34))
    eye = P.get("eye", (70, 48, 30))
    lip = P.get("lip", mix(skin, (120, 50, 50), 0.35))
    mouth = P.get("mouth", "neutral")
    old = P.get("old", False)
    tattoo = P.get("tattoo", False)
    paint = P.get("paint")
    stubble = mix(skin, hair, 0.4)
    brim_shadow = P.get("brim_shadow", False)

    def hair_px(cx, cy):
        # tiny strand variation
        return sh(hair, 0.86) if (cx * 3 + cy * 5) % 7 == 0 else hair

    def f(c):
        x, y, face = c.x, c.y, c.face
        if face == "top":
            if style == "bald":
                if tattoo and x in (3, 4):
                    return TATTOO
                return sh(skin, 1.03)
            if style == "wolftail" and x in (0, 7):
                return stubble
            if style == "topknot":
                # hair combed toward the knot: darker radial lines
                if (x + y) % 3 == 0:
                    return sh(hair, 0.85)
            return hair_px(x, y)
        if face == "bottom":
            if beard:
                return beard_c
            if P.get("stubble"):
                return stubble
            return sh(skin, 0.85)
        if face == "front":
            col = skin
            # --- base face shading
            if y == 5 and x == 3:
                col = sh(skin, 0.84)
            elif y == 5 and x == 4:
                col = sh(skin, 0.92)
            elif y == 4 and x == 3:
                col = sh(skin, 0.95)
            elif y == 7:
                col = sh(skin, 0.93)
            if x in (0, 7):
                col = sh(col, 0.95)
            if brim_shadow and y == 2:
                col = sh(col, 0.78)
            if old:
                if y == 2 and x in (2, 3, 5):
                    col = sh(skin, 0.88)
                if y == 5 and x in (1, 6):
                    col = sh(skin, 0.9)
            if paint is not None and ((y == 5 and x in (0, 1, 6, 7)) or (y == 2 and x in (3, 4))):
                col = paint
            if P.get("stubble") and y in (6, 7):
                col = mix(col, hair, 0.22)
            # --- eyes / brows
            if y == 4:
                if x in (1, 6):
                    return flat(EYE_WHITE)
                if x in (2, 5):
                    return flat(eye)
            if y == 3 and x in (1, 2, 5, 6):
                col = brow
            if P.get("thick_brow") and y == 2 and x in (1, 2, 5, 6):
                col = mix(skin, brow, 0.55)
            if mouth == "stern" and y == 3 and x in (3, 4):
                col = sh(skin, 0.86)  # frown crease
            if P.get("lashes") and y == 3 and x in (1, 6):
                col = (40, 28, 24)
            # --- child face: big eyes (two rows), rosy cheeks, small mouth
            if P.get("child"):
                if y == 5 and x in (1, 2, 5, 6):
                    return flat(EYE_WHITE) if x in (1, 6) else flat(eye)
                if y == 4 and x in (2, 5):
                    return flat(sh(eye, 0.7))
                if y == 6 and x in (1, 6):
                    col = mix(skin, (210, 90, 80), 0.35)  # cheeks
                if y == 7 and x in (3, 4):
                    col = lip
            # --- mouth
            if y == 6:
                if mouth == "stern":
                    if x in (2, 3, 4, 5):
                        col = sh(lip, 0.8)
                elif mouth == "smile":
                    if x in (3, 4):
                        col = lip
                    elif x in (2, 5):
                        col = mix(skin, lip, 0.5)
                else:
                    if x in (3, 4):
                        col = lip
            # --- beard
            if beard == "short":
                if y == 7 or (y == 6 and x in (0, 1, 2, 5, 6, 7)) or (y == 5 and x in (0, 7)):
                    col = beard_c
            elif beard == "long":
                if y == 7 or (y == 6 and x not in (3, 4)) or (y == 5 and x in (0, 1, 2, 5, 6, 7)):
                    col = beard_c if (x + y) % 3 else sh(beard_c, 0.9)
                if y == 5 and x in (2, 5):
                    col = sh(beard_c, 1.05)
                if y == 6 and x in (3, 4):
                    col = sh(beard_c, 0.75)
            # --- tattoo
            if tattoo:
                if (y == 0 and x in (3, 4)) or (y == 1 and 2 <= x <= 5) or (y == 2 and x in (3, 4)):
                    return TATTOO
            # --- hair
            if style == "short" and (y <= 1 or (y == 2 and x in (0, 7))):
                return hair_px(x, y)
            if style == "topknot" and (y == 0 or (y == 1 and x not in (3, 4))):
                return hair_px(x, y)
            if style == "wolftail" and (y == 0 or (y == 1 and 1 <= x <= 6)):
                return hair_px(x, y)
            if style == "long" and (y <= 1 or (x in (0, 7) and y <= 6)):
                return hair_px(x, y)
            return col
        if face in ("left", "right"):
            s = c.sx
            col = sh(skin, 0.97)
            if s == 4 and y in (4, 5):
                col = sh(skin, 0.82)  # ear
            elif s == 3 and y == 4:
                col = sh(skin, 0.9)
            if P.get("stubble") and s <= 3 and y >= 5:
                col = stubble
            if beard == "short" and ((y >= 6 and s <= 3) or (y >= 3 and s == 2)):
                col = beard_c
            if beard == "long" and ((y >= 5 and s <= 4) or (y >= 3 and s == 2)):
                col = beard_c if (s + y) % 3 else sh(beard_c, 0.9)
            if style in ("short", "topknot"):
                top = 2 if style == "short" else 1
                if y <= top or (s >= 5 and y <= 6) or (s == 2 and y == 3 and style == "short"):
                    return hair_px(s, y)
            elif style == "long":
                if y <= 2 or s >= 4 or (s == 3 and y >= 3) or s == 0:
                    return hair_px(s, y)
            elif style == "wolftail":
                if y == 0 and s <= 6:
                    return hair_px(s, y)
                if y >= 1 and not (s == 4 and y in (4, 5)):
                    return stubble if not (beard and col == beard_c) else col
                if y == 0:
                    return hair
            return col
        if face == "back":
            if style == "bald":
                if tattoo and x in (3, 4):
                    return TATTOO
                return sh(skin, 0.97) if y < 7 else sh(skin, 0.9)
            if style == "long":
                if x in (3, 4) and y >= 4:
                    return sh(hair, 0.8) if (y % 2 == x % 2) else sh(hair, 1.15)
                return hair_px(x, y)
            if style == "wolftail":
                if y <= 1:
                    return hair_px(x, y)
                if x in (3, 4) and y <= 4:
                    return (40, 70, 140) if y == 2 else hair
                return stubble
            if y <= 6:
                return hair_px(x, y)
            return sh(skin, 0.9)
        return skin

    return f


def topknot_hat(hair, crown=None):
    """Hat-layer topknot, optionally with a little gold flame crown."""
    def f(c):
        x, y, face = c.x, c.y, c.face
        if face == "top":
            if crown and x in (3, 4) and 2 <= y <= 4:
                if y == 2:
                    return sh(crown, 1.2)
                return crown if x == 3 else sh(crown, 0.85)
            if 2 <= x <= 5 and 2 <= y <= 5:
                if (x in (2, 5) or y in (2, 5)):
                    return sh(hair, 0.85)
                return sh(hair, 1.1)
            return None
        if face == "front" and y == 0:
            if crown and x in (3, 4):
                return flat(sh(crown, 1.15)) if x == 3 else crown
            if x in (2, 5) or (not crown and x in (3, 4)):
                return hair
        if face == "back" and y == 0 and 2 <= x <= 5:
            return sh(hair, 0.9)
        if face in ("left", "right") and y == 0 and 2 <= c.sx <= 5:
            return sh(hair, 0.9) if not (crown and c.sx == 2) else crown
        return None
    return f


def hand(c, skin, y0, darker_tip=True):
    """Skin hand for rows >= y0 of an arm."""
    if c.face == "bottom":
        return sh(skin, 0.9)
    if c.y >= y0:
        col = skin
        if c.y == c.h - 1 and darker_tip:
            col = sh(skin, 0.9)
        if c.face == "front" and c.y == y0 and c.x in (1, 2):
            col = sh(skin, 0.95)
        return col
    return None


def combine(*fns):
    """First non-None result wins."""
    def f(c):
        for fn in fns:
            if fn is None:
                continue
            r = fn(c)
            if r is not None:
                return r
        return None
    return f


def only(part_map):
    """Dispatch by part name."""
    def f(c):
        fn = part_map.get(c.part)
        return fn(c) if fn else None
    return f


def flame_motif(x, y, ox, oy):
    """3x4 flame bitmap anchored at (ox, oy) top-left. Returns 0 none, 1 body, 2 core."""
    rows = [".#.", "##.", "#*#", ".#."]
    lx, ly = x - ox, y - oy
    if 0 <= lx < 3 and 0 <= ly < 4:
        ch = rows[ly][lx]
        return {".": 0, "#": 1, "*": 2}[ch]
    return 0


def lamellar3(c, plate, lace, top_row):
    """Earth-style lamellar: two plate rows then one dotted lacing row."""
    x, y = c.x, c.y
    band = (y - top_row) // 3
    r = (y - top_row) % 3
    if r == 2:
        return lace if x % 2 == 0 else sh(plate, 0.72)
    if (x + band * 2) % 4 == 0:
        return sh(plate, 0.8)
    return sh(plate, 1.08) if r == 0 else plate


def lamellar(c, plate, lace, top_row, bot_row, edge=None):
    """Rows of small plates: plate rows on even y, lacing on odd y."""
    x, y = c.x, c.y
    if not (top_row <= y <= bot_row):
        return None
    if edge is not None and y in (top_row, bot_row):
        return edge
    if (y - top_row) % 2 == 1:
        return lace
    # vertical gaps between plates, offset per row
    if (x + (y - top_row) // 2) % 3 == 0:
        return sh(plate, 0.82)
    if (x + (y - top_row) // 2) % 3 == 1:
        return sh(plate, 1.12)
    return plate


# ==========================================================================
# FIRE NATION
# ==========================================================================
F_TUNIC = (132, 26, 24)
F_TUNIC_D = (94, 16, 18)
F_LAC = (34, 28, 32)
F_LAC_H = (66, 56, 62)
F_GOLD = (214, 168, 60)
F_GOLD_D = (154, 110, 38)
F_TROUS = (48, 30, 30)
F_BOOT = (26, 22, 24)
F_BONE = (230, 224, 206)
F_HELM = (86, 18, 20)
F_SASH = (182, 32, 30)


def fire_soldier(skin, trim, officer=False, cheek=None):
    head = make_head(dict(skin=skin, hair=HAIR["black"], style="short", mouth="stern"))

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return F_TUNIC
        if f == "bottom":
            return F_TUNIC_D
        if y == 7:
            if f == "front" and x in (3, 4):
                return F_GOLD if officer else trim
            return F_LAC
        if y >= 8:
            if f == "front" and x in (2, 5):
                return sh(F_TUNIC_D, 0.85)
            return F_TUNIC_D
        if f == "front" and y <= 1 and x in (3, 4):
            return F_LAC
        return F_TUNIC

    def arm(c):
        y = c.y
        h = hand(c, skin, 10)
        if h is not None:
            return h
        if c.face == "top":
            return F_TUNIC
        if y == 7:
            return trim
        if y >= 8:
            return F_LAC_H if (y == 8 and c.face == "front") else F_LAC
        if y == 4 and c.outer:
            return sh(F_TUNIC, 0.85)
        return F_TUNIC

    def leg(c):
        y = c.y
        if c.face == "bottom":
            return sh(F_BOOT, 0.7)
        if c.face == "top":
            return F_TROUS
        if y >= 8:
            if y == 8:
                return F_TUNIC_D if not officer else F_GOLD_D
            if y == 11:
                return sh(F_BOOT, 0.75)
            if c.face == "front" and y == 10:
                return sh(F_BOOT, 1.6)
            return F_BOOT
        if c.outer and y in (2, 5):
            return sh(F_TROUS, 0.8)
        return F_TROUS

    lace = mix(F_LAC, trim, 0.45) if officer else F_LAC_H

    def jacket(c):
        x, y, f = c.x, c.y, c.face
        if f == "bottom":
            return None
        if f == "top":
            if x in (3, 4) and y in (1, 2):
                return None
            if officer and c.cr in (0, 1):
                return F_SASH
            return F_LAC
        if officer:
            # sash over char-right shoulder to char-left hip
            if f == "front" and y <= 7 and c.cr in (y, y + 1):
                return sh(F_SASH, 0.8) if c.cr == y + 1 else F_SASH
            if f == "back" and y <= 7 and c.cr in (y, y + 1):
                return sh(F_SASH, 0.8) if c.cr == y + 1 else F_SASH
            if f == "right" and y <= 1:
                return F_SASH
        if y <= 5:
            if f == "front":
                if y == 0:
                    return trim if x not in (3, 4) else None
                if 2 <= y <= 3 and x in (3, 4):
                    return F_GOLD if officer else trim
                if y == 5:
                    return trim
            r = lamellar(c, F_LAC, lace, 0, 5, edge=None)
            if y == 5:
                return trim
            return r
        if y >= 8:
            if f == "front" and x in (3, 4):
                return None
            if y == 11:
                return trim
            return F_LAC if y % 2 == 0 else lace
        return None

    def sleeve(c):
        y, f = c.y, c.face
        if f == "bottom":
            return None
        if f == "top":
            return F_LAC
        if c.inner:
            return None
        if y <= 3:
            if y == 3:
                return trim if not officer else F_GOLD
            return F_LAC if y % 2 == 0 else lace
        if officer and y == 8:
            return F_GOLD
        return None

    def helmet(c):
        x, y, f = c.x, c.y, c.face
        if f == "bottom":
            return None
        if f == "top":
            if x in (3, 4):
                if officer:
                    return F_SASH if 1 <= y <= 6 else F_GOLD
                return F_LAC_H
            if officer and x in (2, 5):
                return F_GOLD
            if x in (0, 7) or y in (0, 7):
                return sh(F_HELM, 0.8)
            return F_HELM
        if f == "front":
            if y == 0:
                if officer and x in (3, 4):
                    return F_SASH
                if officer and x in (2, 5):
                    return F_GOLD
                return F_HELM
            if y == 1:
                return trim if not officer else F_GOLD
            # bone mask
            hole = (y == 4 and x in (1, 2, 5, 6)) or (y == 3 and x in (1, 6))
            if hole:
                return flat((18, 12, 14))
            if y == 6 and 2 <= x <= 5:
                return flat((52, 36, 36)) if x in (2, 5) else flat((30, 20, 22))
            col = F_BONE
            if cheek and y == 5 and x in (1, 6):
                col = cheek
            if y == 2:
                col = sh(F_BONE, 0.9)
            if x == 3 and y in (4, 5):
                col = sh(F_BONE, 0.88)
            if y == 7:
                col = sh(F_BONE, 0.82)
            if x in (0, 7):
                col = sh(col, 0.86)
            return col
        # sides/back: flap
        if f in ("left", "right") and c.sx == 0 and 2 <= y <= 6:
            return sh(F_BONE, 0.8)
        if y == 0:
            return F_HELM
        if y == 1:
            return trim if not officer else F_GOLD
        if y == 7:
            return trim if not officer else F_GOLD
        return F_LAC if y % 2 == 0 else lace

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": helmet, "body": jacket, "rarm": sleeve, "larm": sleeve})
    return base, over


def fire_master(skin, hair, old=False, eye=(90, 60, 30)):
    ROBE, ROBE_D, BLK = (142, 22, 22), (100, 14, 16), (26, 22, 24)
    head = make_head(dict(skin=skin, hair=hair, style="topknot", eye=eye, old=old,
                          beard="long" if old else None, beard_c=hair,
                          mouth="stern" if not old else "neutral"))
    V = {0: (2, 5), 1: (3, 4), 2: (3, 4)}

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            if x in (3, 4) and y >= 1:
                return BLK
            return ROBE
        if f == "bottom":
            return ROBE_D
        if y == 6:
            return F_GOLD
        if y == 7:
            if f == "front" and x in (3, 4):
                return F_GOLD
            return BLK
        if f == "front":
            if y in V:
                lo, hi = V[y]
                if lo <= x <= hi:
                    return BLK
                if x in (lo - 1, hi + 1):
                    return F_GOLD
            if y >= 8:
                if x == 4:
                    return F_GOLD
                return ROBE_D if x == 5 else ROBE
            return ROBE
        if f == "back":
            m = flame_motif(x, y, 2, 1) or flame_motif(x, y, 3, 1)
            if 1 <= y <= 4 and 2 <= x <= 5:
                pass
            # simple centred flame
            shape = {1: (4, 4), 2: (3, 4), 3: (2, 5), 4: (2, 5), 5: (3, 4)}
            if y in shape and shape[y][0] <= x <= shape[y][1]:
                return F_GOLD if not (y == 4 and x in (3, 4)) else (240, 120, 40)
            return ROBE
        return ROBE

    def arm(c):
        y = c.y
        h = hand(c, skin, 10)
        if h is not None:
            return h
        if c.face == "top":
            return ROBE
        if y == 8:
            return F_GOLD
        if y == 9:
            return BLK
        if c.outer and y in (3, 6):
            return sh(ROBE, 0.82)
        return ROBE

    def leg(c):
        y = c.y
        if c.face == "bottom":
            return (14, 12, 12)
        if y >= 9:
            if y == 11:
                return (16, 14, 14)
            return (30, 26, 28) if not (c.face == "front" and y == 10) else (60, 54, 56)
        return (36, 28, 30)

    def jacket(c):
        x, y, f = c.x, c.y, c.face
        if f in ("top", "bottom") or y < 8:
            return None
        if y == 11:
            return F_GOLD
        if f == "front":
            if x == 4:
                return F_GOLD
            if x == 3:
                return None
        return ROBE if f != "back" else ROBE_D

    def sleeve(c):
        y, f = c.y, c.face
        if f == "bottom" or c.inner:
            return None
        if f == "top":
            return ROBE_D if (c.x + c.y) % 2 else F_GOLD_D
        if y <= 2:
            if y == 2:
                return F_GOLD
            if c.outer:
                m = flame_motif(c.x, y + 1, 1, 0)
                if m:
                    return F_GOLD
            return ROBE_D
        return None

    def pants(c):
        x, y, f = c.x, c.y, c.face
        if f in ("top", "bottom") or y > 6:
            return None
        if c.inner:
            return None
        if y == 6:
            return F_GOLD
        if f == "front":
            if (c.part == "rleg" and x == 3) or (c.part == "lleg" and x == 0):
                return F_GOLD
            ox = 0 if c.part == "rleg" else 1
            m = flame_motif(x, y, ox, 2)
            if m == 2:
                return (240, 130, 40)
            if m:
                return F_GOLD
        return ROBE if f != "back" else ROBE_D

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": topknot_hat(hair, crown=F_GOLD), "body": jacket, "rarm": sleeve, "larm": sleeve,
                 "rleg": pants, "lleg": pants})
    return base, over


def fire_sage():
    ROBE, ROBE_D = (154, 24, 22), (108, 14, 16)
    skin = SKINS["light"]
    head = make_head(dict(skin=skin, hair=HAIR["grey"], style="short", beard="long", beard_c=HAIR["grey"],
                          old=True, eye=(60, 40, 30)))

    def robe_core(c, legs=False):
        x, y, f = c.x, c.y, c.face
        if f == "front":
            if not legs and x in (3, 4):
                if y in (3, 4):
                    return ROBE_D if (x + y) % 2 else (240, 120, 40)
                return F_GOLD
            if legs and ((c.part == "rleg" and x == 3) or (c.part == "lleg" and x == 0)):
                return F_GOLD
            if not legs and x in (2, 5):
                return F_GOLD_D if y not in (7,) else ROBE_D
        return ROBE

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return F_GOLD if y <= 1 else ROBE
        if f == "bottom":
            return ROBE_D
        if y == 0:
            return F_GOLD
        if y == 7:
            return F_GOLD_D if not (f == "front" and x in (3, 4)) else ROBE_D
        return robe_core(c)

    def arm(c):
        y = c.y
        h = hand(c, skin, 10)
        if h is not None:
            return h
        if c.face == "top":
            return F_GOLD
        if y in (7, 9):
            return F_GOLD
        if y == 8:
            return F_GOLD_D
        if c.outer and y == 4:
            return ROBE_D
        return ROBE

    def leg(c):
        y = c.y
        if c.face == "bottom":
            return (20, 16, 16)
        if y == 11:
            return (30, 24, 24)
        if y == 10:
            return F_GOLD
        if y == 9:
            return F_GOLD_D
        return robe_core(c, legs=True)

    def pants(c):
        if c.face in ("top", "bottom") or c.y > 10:
            return None
        if c.inner:
            return None
        return leg(c)

    def jacket(c):
        if c.face in ("top", "bottom") or c.y < 8:
            return None
        return robe_core(c)

    def sleeve(c):
        y, f = c.y, c.face
        if f == "bottom" or c.inner:
            return None
        if f == "top":
            return F_GOLD
        if y <= 2:
            return F_GOLD if y < 2 else ROBE_D
        return None

    def hat(c):
        x, y, f = c.x, c.y, c.face
        if f == "bottom":
            return None
        if f == "top":
            if x in (3, 4):
                return F_GOLD
            if x in (0, 7) or y in (0, 7):
                return F_GOLD_D
            return ROBE
        if f == "front":
            if y == 0:
                return F_GOLD if x in (3, 4) else None
            if y == 1:
                return F_GOLD if x in (2, 5) else ((240, 120, 40) if x in (3, 4) else None)
            if y == 2:
                if x in (1, 6):
                    return F_GOLD
                return ROBE if 2 <= x <= 5 else None
            if y == 3:
                return F_GOLD if x % 2 == 0 else F_GOLD_D
            return None
        if y <= 3:
            if y == 3:
                return F_GOLD_D
            if f == "back" and x in (3, 4):
                return F_GOLD
            if f in ("left", "right") and c.sx <= 2 - y + 1 and y < 3:
                return F_GOLD if c.sx == 2 - y + 1 else ROBE
            return ROBE
        return None

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": hat, "body": jacket, "rarm": sleeve, "larm": sleeve, "rleg": pants, "lleg": pants})
    return base, over


# ==========================================================================
# WATER TRIBE
# ==========================================================================
W_PARKA = (48, 92, 162)
W_PARKA_D = (30, 60, 118)
W_FUR = (238, 238, 230)
W_FUR_S = (196, 202, 210)
W_PANTS = (26, 42, 86)
W_BOOT = (104, 68, 42)
W_BOOT_D = (72, 46, 28)
W_BELT = (74, 52, 34)


def fur(c):
    return W_FUR if (c.x + c.y * 2) % 3 else W_FUR_S


def water_warrior(skin, hair, paint=None):
    head = make_head(dict(skin=skin, hair=hair, style="wolftail", eye=(60, 110, 180), paint=paint,
                          mouth="neutral"))

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return fur(c) if 2 <= x <= 5 else W_PARKA
        if f == "bottom":
            return W_PARKA_D
        if y == 11:
            return fur(c)
        if y == 7:
            if f == "front" and x in (3, 4):
                return (176, 170, 150)
            return W_BELT
        if f == "front":
            if y == 0 and 1 <= x <= 6:
                return fur(c)
            if y == 1 and 2 <= x <= 5:
                return fur(c)
            if x == 4 and y >= 2:
                return W_PARKA_D
            if x == 3 and y in (3, 5, 9):
                return (220, 210, 180)
            return W_PARKA
        if f in ("left", "right") and y == 3:
            return sh(W_PARKA, 0.88)
        return W_PARKA

    def arm(c):
        y = c.y
        h = hand(c, skin, 10)
        if h is not None:
            return h
        if c.face == "top":
            return W_PARKA
        if y == 9:
            return fur(c)
        if c.outer and y == 4:
            return W_PARKA_D
        return W_PARKA

    def leg(c):
        y, f = c.y, c.face
        if f == "bottom":
            return sh(W_BOOT_D, 0.7)
        if f == "top":
            return W_PANTS
        if y == 8:
            return fur(c)
        if y >= 9:
            if y == 11:
                return W_BOOT_D
            if f == "front" and c.x in (1, 2) and y == 9:
                return W_BOOT_D
            return W_BOOT
        if c.outer and y == 4:
            return sh(W_PANTS, 0.8)
        return W_PANTS

    def jacket(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return fur(c) if (x in (1, 2, 5, 6) or y == 0) else None
        if f == "bottom":
            return None
        if f == "back" and y <= 3:
            if y == 0 or x in (0, 7):
                return fur(c)
            if y == 3:
                return fur(c) if 2 <= x <= 5 else W_PARKA_D
            return sh(W_PARKA_D, 0.85)
        if y == 0 and f in ("front", "left", "right"):
            if f == "front" and x in (3, 4):
                return None
            return fur(c)
        if y == 11:
            return fur(c)
        return None

    def sleeve(c):
        if c.face in ("top", "bottom"):
            return None
        return fur(c) if c.y == 9 else None

    def pants(c):
        if c.face in ("top", "bottom"):
            return None
        return fur(c) if c.y == 8 else None

    def hat(c):
        x, y, f = c.x, c.y, c.face
        if f == "back" and x in (3, 4) and 1 <= y <= 4:
            return (40, 70, 140) if y == 1 else sh(hair, 1.1 if x == 3 else 0.9)
        if f == "top" and x in (3, 4) and y == 0:
            return hair
        return None

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": hat, "body": jacket, "rarm": sleeve, "larm": sleeve, "rleg": pants, "lleg": pants})
    return base, over


def water_healer():
    ROBE, ROBE_D, SASH = (124, 172, 216), (88, 132, 182), (40, 70, 132)
    skin, hair = SKINS["brown"], HAIR["dkbrown"]
    head = make_head(dict(skin=skin, hair=hair, style="long", eye=(70, 130, 200), mouth="smile", lashes=True,
                          lip=(150, 80, 74)))

    def braid(c):
        if c.face == "back" and c.x in (3, 4) and c.y <= 9:
            return sh(hair, 0.8) if (c.x + c.y) % 2 else sh(hair, 1.2)
        if c.face == "back" and c.x in (3, 4) and c.y == 10:
            return (60, 120, 200)
        return None

    def body(c):
        x, y, f = c.x, c.y, c.face
        b = braid(c)
        if b:
            return b
        if f == "top":
            return fur(c)
        if f == "bottom":
            return ROBE_D
        if y in (6, 7):
            if f == "front" and x in (3, 4):
                return sh(SASH, 1.4)
            return SASH if y == 6 else sh(SASH, 0.85)
        if f == "front":
            if y == 0 or (y == 1 and 1 <= x <= 6):
                return fur(c)
            if 2 <= y <= 5 and x == y:
                return ROBE_D
            if y >= 8 and x in (2, 5):
                return ROBE_D
        return ROBE

    def arm(c):
        y = c.y
        h = hand(c, skin, 10)
        if h is not None:
            return h
        if c.face == "top":
            return fur(c)
        if y == 9:
            return fur(c)
        return ROBE if not (c.outer and y == 5) else ROBE_D

    def leg(c):
        y, f = c.y, c.face
        if f == "bottom":
            return sh(W_BOOT_D, 0.7)
        if y >= 10:
            return W_BOOT if y == 10 else W_BOOT_D
        if y == 9:
            return fur(c)
        if f == "front" and ((c.part == "rleg" and c.x == 3) or (c.part == "lleg" and c.x == 0)):
            return ROBE_D
        return ROBE

    def pants(c):
        if c.face in ("top", "bottom") or c.y > 9 or c.inner:
            return None
        return leg(c)

    def jacket(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return fur(c) if (y == 0 or x in (0, 1, 6, 7)) else None
        if f == "bottom":
            return None
        if y == 0:
            if f == "front" and x in (3, 4):
                return None
            if f == "back" and x in (3, 4):
                return None
            return fur(c)
        if y >= 8 and f != "back":
            return ROBE if not (f == "front" and x in (2, 5)) else ROBE_D
        return None

    def hat(c):
        x, y, f = c.x, c.y, c.face
        # hair loopies framing the face
        if f == "front" and x in (0, 7) and 2 <= y <= 5:
            return hair if y < 5 else (60, 120, 200)
        if f == "back" and x in (3, 4) and y >= 5:
            return sh(hair, 0.85) if (x + y) % 2 else sh(hair, 1.15)
        return None

    def sleeve(c):
        return fur(c) if c.y == 9 and c.face not in ("top", "bottom") else None

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": hat, "body": jacket, "rarm": sleeve, "larm": sleeve, "rleg": pants, "lleg": pants})
    return base, over


def water_master():
    ROBE, ROBE_L, TRIM = (26, 42, 90), (40, 64, 124), (100, 150, 210)
    skin, hair = SKINS["tan"], HAIR["white"]
    head = make_head(dict(skin=skin, hair=hair, style="topknot", beard="long", beard_c=hair, old=True,
                          brow=(168, 168, 166), eye=(60, 100, 160), mouth="stern"))

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return TRIM if c.cr in (2, 3) else ROBE
        if f == "bottom":
            return ROBE
        if y in (6, 7):
            if f == "front" and x == 2:
                return W_FUR
            return TRIM if y == 6 else sh(TRIM, 0.8)
        if f == "front":
            if y <= 5:
                if x == y + 2:
                    return TRIM
                if x > y + 2:
                    return ROBE_L
                if x < y + 2 and y <= 1 and x >= 1:
                    return (200, 196, 186)  # inner white collar
            else:
                if x == 6:
                    return TRIM
        return ROBE

    def arm(c):
        y = c.y
        h = hand(c, skin, 10)
        if h is not None:
            return h
        if c.face == "top":
            return ROBE
        if y in (8, 9):
            return TRIM if y == 8 else W_FUR
        return ROBE if not (c.outer and y in (3, 6)) else sh(ROBE, 0.8)

    def leg(c):
        y, f = c.y, c.face
        if f == "bottom":
            return sh(W_BOOT_D, 0.7)
        if y >= 9:
            return W_BOOT if y < 11 else W_BOOT_D
        return (20, 30, 60)

    def pants(c):
        x, y, f = c.x, c.y, c.face
        if f in ("top", "bottom") or y > 7 or c.inner:
            return None
        if y == 7:
            return TRIM
        if f == "front" and c.part == "lleg" and x == 2:
            return TRIM
        return ROBE

    def jacket(c):
        x, y, f = c.x, c.y, c.face
        if f in ("top", "bottom") or y < 8:
            return None
        if y == 11:
            return TRIM
        if f == "front" and x == 6:
            return TRIM
        return ROBE

    def hat(c):
        r = topknot_hat(hair)(c)
        if r is not None:
            return r
        if c.face == "front" and c.y == 7 and 2 <= c.x <= 5:
            return hair if c.x in (3, 4) else sh(hair, 0.9)
        return None

    def sleeve(c):
        if c.face in ("top", "bottom") or c.inner:
            return None
        if c.y <= 1:
            return ROBE_L if c.y == 0 else TRIM
        return None

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": hat, "body": jacket, "rarm": sleeve, "larm": sleeve, "rleg": pants, "lleg": pants})
    return base, over


# ==========================================================================
# EARTH KINGDOM
# ==========================================================================
E_GREEN = (54, 98, 52)
E_GREEN_D = (32, 62, 34)
E_TAN = (180, 154, 106)
E_YELLOW = (214, 180, 62)
E_BROWN = (102, 70, 40)
E_TROUS = (42, 36, 32)
E_BOOT = (34, 28, 24)
E_OLIVE = (114, 122, 60)
E_OLIVE_D = (78, 84, 40)


def earth_soldier(skin, hair, plate=E_TAN, officer=False):
    head = make_head(dict(skin=skin, hair=hair, style="short", brim_shadow=True,
                          mouth="stern" if officer else "neutral", eye=(70, 56, 30)))
    lace = E_GREEN_D

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return E_GREEN
        if f == "bottom":
            return E_GREEN_D
        if y == 7:
            if f == "front" and x in (3, 4):
                return (180, 170, 130)
            return E_BROWN
        if y >= 8:
            return E_GREEN_D if not (f == "front" and x in (2, 5)) else sh(E_GREEN_D, 0.8)
        return E_GREEN

    def arm(c):
        y = c.y
        h = hand(c, skin, 10)
        if h is not None:
            return h
        if c.face == "top":
            return E_GREEN
        if 7 <= y <= 9:
            return E_BROWN if y == 8 else sh(E_BROWN, 0.75)
        return E_GREEN if not (c.outer and y == 5) else E_GREEN_D

    def leg(c):
        y, f = c.y, c.face
        if f == "bottom":
            return sh(E_BOOT, 0.7)
        if y >= 9:
            if y == 11:
                return sh(E_BOOT, 0.75)
            return E_BOOT if not (f == "front" and y == 10) else sh(E_BOOT, 1.7)
        if y in (7, 8):
            return E_TAN if (c.x + y) % 2 else sh(E_TAN, 0.8)
        return E_TROUS

    def jacket(c):
        x, y, f = c.x, c.y, c.face
        if f == "bottom":
            return None
        if f == "top":
            return None if (x in (3, 4) and y in (1, 2)) else plate
        if y <= 6:
            if y == 0:
                return E_GREEN if not (f == "front" and x in (3, 4)) else None
            if y == 6:
                return E_GREEN_D
            if f == "front" and officer and 2 <= y <= 3 and x in (3, 4):
                return E_GREEN
            return lamellar3(c, plate, lace, 1)
        if y >= 8:
            if f == "front" and x in (3, 4):
                return None
            if y == 11:
                return E_GREEN_D
            if y == 10:
                return lace if x % 2 == 0 else sh(plate, 0.72)
            return lamellar3(c, plate, lace, 8)
        return None

    def sleeve(c):
        if c.face == "bottom" or c.inner:
            return None
        if c.face == "top":
            return plate
        if c.y <= 3:
            if c.y == 3:
                return E_GREEN_D
            return lamellar3(c, plate, lace, 0)
        return None

    def helmet(c):
        x, y, f = c.x, c.y, c.face
        if f == "bottom":
            return None
        if f == "top":
            r = max(abs(x - 3.5), abs(y - 3.5))
            if r < 1:
                return sh(E_OLIVE, 1.25)
            if r < 2:
                return sh(E_OLIVE, 1.1)
            if r < 3:
                return E_OLIVE
            return E_OLIVE_D
        if y <= 1:
            k = c.sx if c.sx is not None else x
            if f == "front" and y == 0 and x in (3, 4):
                return sh(E_OLIVE, 1.3)
            if k % 3 == 0:
                return sh(E_OLIVE, 0.85)
            return sh(E_OLIVE, 1.08) if y == 0 else E_OLIVE
        if y == 2:
            return E_OLIVE_D if (x + (c.sx or 0)) % 2 else sh(E_OLIVE_D, 0.8)
        if f in ("left", "right") and c.sx == 2 and 3 <= y <= 6:
            return E_BROWN  # chin strap
        return None

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": helmet, "body": jacket, "rarm": sleeve, "larm": sleeve})
    return base, over


def earth_agent():
    ROBE, ROBE_L, BLK = (30, 64, 40), (62, 106, 66), (22, 22, 22)
    STONE = (112, 106, 98)
    skin, hair = SKINS["light"], HAIR["black"]
    head = make_head(dict(skin=skin, hair=hair, style="short", mouth="stern", eye=(50, 70, 40),
                          brow=(20, 18, 18)))

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return ROBE
        if f == "bottom":
            return ROBE
        if y == 7:
            return BLK if not (f == "front" and x in (3, 4)) else (150, 130, 80)
        if f == "front":
            if y <= 1 and (x == 2 + y or x == 5 - y):
                return ROBE_L
            if y == 0 and x in (3, 4):
                return BLK
            if 2 <= y <= 5 and 2 <= x <= 5:
                if y in (2, 5) or x in (2, 5):
                    return (196, 170, 104)
                return (196, 170, 104) if (x + y) % 2 == 0 else (24, 44, 28)
            if y >= 8 and x in (3, 4):
                return ROBE_L if x == 3 else ROBE
        if f == "back" and y <= 1:
            return ROBE_L if y == 0 else ROBE
        return ROBE

    def arm(c):
        y = c.y
        if c.face == "bottom":
            return sh(STONE, 0.8)
        if y >= 9:
            if (c.x + y * 2) % 5 == 0:
                return sh(STONE, 0.7)
            return STONE if y != 9 else sh(STONE, 1.15)
        if c.face == "top":
            return ROBE
        if y == 8:
            return ROBE_L
        return ROBE

    def leg(c):
        y, f = c.y, c.face
        if f == "bottom":
            return BLK
        if y == 11:
            return BLK
        if y == 10:
            return ROBE_L
        if f == "front" and ((c.part == "rleg" and c.x == 3) or (c.part == "lleg" and c.x == 0)):
            return ROBE_L
        return ROBE

    def pants(c):
        if c.face in ("top", "bottom") or c.y > 10 or c.inner:
            return None
        return leg(c)

    def jacket(c):
        if c.face in ("top", "bottom") or c.y < 8:
            return None
        if c.face == "front" and c.x in (3, 4):
            return ROBE_L if c.x == 3 else ROBE
        return ROBE

    def sleeve(c):
        if c.face in ("top", "bottom") or c.inner:
            return None
        if 6 <= c.y <= 8:
            return ROBE_L if c.y == 8 else ROBE  # wide cuffs
        return None

    def hat(c):
        x, y, f = c.x, c.y, c.face
        if f == "bottom":
            return None
        if f == "top":
            if x in (0, 7) or y in (0, 7):
                return (52, 52, 54)
            return BLK if (x + y) % 4 else (34, 34, 36)
        if y == 0:
            return BLK
        if y == 1:
            return (60, 92, 58) if f == "front" else BLK
        if f == "back" and x in (3, 4) and y >= 2:
            return sh(hair, 1.3) if (x + y) % 2 else hair  # long braid
        return None

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": hat, "body": jacket, "rarm": sleeve, "larm": sleeve, "rleg": pants, "lleg": pants})
    return base, over


def earth_master():
    skin, hair = SKINS["tan"], HAIR["black"]
    head = make_head(dict(skin=skin, hair=hair, style="short", thick_brow=True, stubble=True, mouth="stern",
                          eye=(60, 80, 40)))
    VEST = E_BROWN

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return E_GREEN
        if f == "bottom":
            return E_GREEN_D
        if 6 <= y <= 8:
            if f == "front" and x in (5, 6) and y == 7:
                return sh(E_TAN, 0.85)
            return E_TAN if y != 8 else sh(E_TAN, 0.8)
        if f == "front" and y <= 3:
            lo, hi = {0: (2, 5), 1: (3, 4), 2: (3, 4), 3: (9, 9)}[y]
            if lo <= x <= hi:
                return skin if y < 2 else sh(skin, 0.85)
        return E_GREEN if not (f == "front" and x in (1, 6) and y > 8) else E_GREEN_D

    def arm(c):
        y = c.y
        if c.face == "bottom":
            return sh(skin, 0.9)
        if c.face == "top":
            return E_GREEN
        if y <= 3:
            return E_GREEN
        if y == 4:
            return sh(E_GREEN, 1.3)
        if y in (8, 9):
            return VEST if y == 8 else sh(VEST, 0.8)
        col = skin
        if y in (5, 6) and c.face == "front" and c.x in (0, 3):
            col = sh(skin, 0.86)  # muscle definition
        if y == 7 and c.outer:
            col = sh(skin, 0.9)
        if y == 11:
            col = sh(skin, 0.9)
        return col

    def leg(c):
        y, f = c.y, c.face
        if f == "bottom":
            return (30, 24, 20)
        if y >= 10:
            return (40, 32, 26) if y == 10 else (28, 22, 18)
        if y in (8, 9):
            return E_TAN if (c.x + y) % 2 else sh(E_TAN, 0.78)
        return sh(E_BROWN, 0.85)

    def jacket(c):
        x, y, f = c.x, c.y, c.face
        if f == "bottom":
            return None
        if f == "top":
            return VEST if (c.cr in (0, 1, 6, 7)) else None
        if y <= 5:
            if f == "front":
                if x in (0, 1, 6, 7):
                    return VEST if x in (0, 7) else sh(VEST, 1.15)
                return None
            return VEST
        if y >= 9:
            return E_GREEN if not (f == "front" and x in (3, 4)) else None
        return None

    def hat(c):
        x, y, f = c.x, c.y, c.face
        if f in ("top", "bottom"):
            return None
        if y == 1:
            return E_GREEN if (x + (c.sx or 0)) % 3 else E_GREEN_D
        if f == "back" and x in (3, 4) and y in (2, 3, 4):
            return E_GREEN_D
        return None

    def sleeve(c):
        if c.face in ("top", "bottom") or c.inner:
            return None
        return sh(E_GREEN, 1.25) if c.y == 4 else None

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": hat, "body": jacket, "rarm": sleeve, "larm": sleeve})
    return base, over


# ==========================================================================
# AIR NOMADS
# ==========================================================================
A_YEL = (238, 172, 52)
A_YEL_D = (206, 138, 36)
A_ORA = (214, 106, 30)
A_ORA_D = (166, 72, 22)


def air_monk(skin, elder=False):
    head = make_head(dict(skin=skin, style="bald", tattoo=True, eye=(110, 110, 120),
                          old=elder, beard="long" if elder else None, beard_c=HAIR["white"],
                          brow=(220, 220, 216) if elder else (70, 52, 40),
                          mouth="neutral" if elder else "smile"))

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return A_YEL
        if f == "bottom":
            return A_YEL_D
        if y == 7:
            return A_ORA_D
        if f == "front":
            if y == 0 and 2 <= x <= 5:
                return A_ORA
            if y == 1 and x in (3, 4):
                return A_ORA
            if y >= 8 and x in (2, 5):
                return A_YEL_D
        return A_YEL

    def arm(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return A_YEL
        if f == "bottom":
            return sh(skin, 0.9)
        if y <= 5:
            return A_YEL if not (c.outer and y == 3) else A_YEL_D
        if y == 6:
            return A_ORA
        # bare forearm + hand, arrow on the back (outer face)
        if c.outer:
            if 7 <= y <= 8 and x in (1, 2):
                return TATTOO
            if y == 9:
                return TATTOO
            if y == 10 and x in (1, 2):
                return TATTOO
        col = skin
        if y == 11:
            col = sh(skin, 0.9)
        return col

    def leg(c):
        y, f = c.y, c.face
        if f == "bottom":
            return (70, 44, 26)
        if y >= 10:
            return (110, 72, 40) if y == 10 else (80, 52, 30)
        if y == 9:
            return A_ORA
        if c.outer and y == 5:
            return A_YEL_D
        return A_YEL

    def in_shawl_front(cr, y):
        cen = 6.5 - y * 0.8
        return abs(cr - cen) <= 1.6 and y <= 8, abs(cr - cen) > 0.9

    def jacket(c):
        x, y, f = c.x, c.y, c.face
        if f == "bottom":
            return None
        if elder and f == "front" and ((y <= 2 and 2 <= x <= 5) or (y == 3 and x in (3, 4))):
            return W_FUR if (x + y) % 3 else (200, 200, 196)
        if f == "top":
            return A_ORA if c.cr >= 4 else None
        if f in ("front", "back"):
            cen = 6.5 - y * 0.8
            d = abs(c.cr - cen)
            if y <= 8 and d <= 1.6:
                return A_ORA_D if d > 0.9 else A_ORA
            return None
        if f == "left" and y <= 2:
            return A_ORA if y < 2 else A_ORA_D
        if f == "right" and y in (7, 8):
            return A_ORA
        return None

    def sleeve(c):
        if c.part != "larm" or c.face == "bottom":
            return None
        if c.face == "top":
            return A_ORA
        if c.inner:
            return None
        if c.y <= 3:
            return A_ORA if c.y < 3 else A_ORA_D
        return None

    def pants(c):
        x, y, f = c.x, c.y, c.face
        if f in ("top", "bottom") or y > 3 or c.inner:
            return None
        if y == 3:
            return A_ORA
        return A_YEL

    def hat(c):
        if not elder:
            return None
        if c.face == "front" and c.y == 7 and 1 <= c.x <= 6:
            return W_FUR if c.x in (2, 3, 4, 5) else (200, 200, 196)
        if c.face == "front" and c.y == 6 and c.x in (1, 6):
            return W_FUR
        return None

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": hat, "body": jacket, "rarm": sleeve, "larm": sleeve, "rleg": pants, "lleg": pants})
    return base, over


# ==========================================================================
# AVATAR STATE GLOW (emissive overlay)
# ==========================================================================
GLOW = (206, 236, 255)


def avatar_glow():
    def base(c):
        x, y, f, p = c.x, c.y, c.face, c.part
        g = flat(GLOW)
        if p == "head":
            if f == "front":
                if y == 4 and x in (1, 2, 5, 6):
                    return flat((255, 255, 255))
                if (y == 0 and x in (3, 4)) or (y == 1 and 2 <= x <= 5) or (y == 2 and x in (3, 4)):
                    return g
            if f in ("top", "back") and x in (3, 4):
                return g
            return None
        if p == "body":
            if f == "back" and x in (3, 4) and y <= 10:
                return g
            if f == "top" and x in (3, 4) and y == 0:
                return g
            return None
        if p in ("rarm", "larm"):
            if f == "top" and x in (1, 2):
                return g
            if f == "back" and y <= 8 and x in (1, 2):
                return g
            if c.outer:
                if y <= 8 and x in (1, 2):
                    return g
                if y == 9:
                    return g
                if y == 10 and x in (1, 2):
                    return g
            return None
        if p in ("rleg", "lleg"):
            if f == "back":
                if y <= 9 and x in (1, 2):
                    return g
                if y == 10:
                    return g
                if y == 11 and x in (1, 2):
                    return g
            return None
        return None

    return base, None


# ==========================================================================
SPECS = {
    "fire_soldier_0": lambda: fire_soldier(SKINS["light"], F_GOLD),
    "fire_soldier_1": lambda: fire_soldier(SKINS["medium"], (196, 54, 40), cheek=(170, 36, 32)),
    "fire_officer_0": lambda: fire_soldier(SKINS["pale"], F_GOLD, officer=True),
    "fire_master_0": lambda: fire_master(SKINS["medium"], HAIR["black"], eye=(150, 100, 30)),
    "fire_master_1": lambda: fire_master(SKINS["light"], HAIR["grey"], old=True),
    "fire_sage_0": fire_sage,
    "water_warrior_0": lambda: water_warrior(SKINS["brown"], HAIR["dkbrown"]),
    "water_warrior_1": lambda: water_warrior(SKINS["dark"], HAIR["black"], paint=(52, 96, 176)),
    "water_healer_0": water_healer,
    "water_master_0": water_master,
    "earth_soldier_0": lambda: earth_soldier(SKINS["light"], HAIR["dkbrown"]),
    "earth_soldier_1": lambda: earth_soldier(SKINS["tan"], HAIR["black"]),
    "earth_officer_0": lambda: earth_soldier(SKINS["medium"], HAIR["black"], plate=E_YELLOW, officer=True),
    "earth_agent_0": earth_agent,
    "earth_master_0": earth_master,
    "air_monk_0": lambda: air_monk(SKINS["brown"]),
    "air_monk_1": lambda: air_monk(SKINS["light"]),
    "air_elder_0": lambda: air_monk(SKINS["light"], elder=True),
    "avatar_glow": avatar_glow,
}


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    for name, spec in SPECS.items():
        base, over = spec()
        img = paint_skin(name, base, over, shade=(name != "avatar_glow"))
        path = os.path.join(OUT_DIR, name + ".png")
        img.save(path)
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
