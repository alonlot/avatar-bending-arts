#!/usr/bin/env python3
"""Original 64x64 civilian skins for the four nations (NpcRole.CIVILIAN), show style.

Reuses the skin framework of generate_npc_skins.py. Per nation: _0 plain adult tunic,
_1 merchant / elder robe, _2 child (short tunic, big face features); fire and earth also have _3, a second child.

Run:  python3 build_scripts/npc/generate_civilian_skins.py
Writes src/main/resources/assets/avatarbending/textures/entity/npc/<nation>_civilian_<n>.png
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_npc_skins as g
from generate_npc_skins import (SKINS, HAIR, make_head, topknot_hat, only, sh, mix, paint_skin)


def civilian(skin, hair, style, body_c, trim, trousers, boot, kind="tunic", hat=None,
             beard=None, mouth="neutral", child=False, hair_c=None):
    """kind: tunic (waist length over trousers), robe (full length), parka (fur trimmed)."""
    head = make_head(dict(skin=skin, hair=hair, style=style, beard=beard, mouth="smile" if child else mouth,
                          eye=(70, 48, 30), brim_shadow=(hat == "wide"), child=child))
    knot = topknot_hat(hair) if style == "topknot" else None
    body_d = sh(body_c, 0.74)
    fur = g.W_FUR

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return body_c
        if f == "bottom":
            return body_d
        if y == 0 and f in ("front", "back") and 2 <= x <= 5 and f == "front":
            return skin if kind != "parka" else fur
        if child and y > 6:
            return trousers  # short tunic: the hem ends at the belt, trousers below
        if y == (6 if child else 8):
            return trim  # belt / sash
        if f == "front" and kind == "robe" and x in (3, 4) and y > 0:
            return sh(body_c, 0.86)  # robe overlap seam
        return body_c

    def arm(c):
        f, y = c.face, c.y
        if f == "top":
            return body_c
        if f == "bottom":
            return sh(skin, 0.9)
        cuff = 4 if child else (9 if kind in ("robe", "parka") else 6)
        if y < cuff:
            return body_c if y != cuff - 1 else body_d
        if kind == "parka" and y == cuff:
            return fur
        if y < 7 and kind == "tunic":
            return body_c
        return sh(skin, 0.9) if y == 11 else skin

    def leg(c):
        y, f = c.y, c.face
        if f == "bottom":
            return sh(boot, 0.7)
        if y >= (8 if child else 10):
            return boot if y == (8 if child else 10) else sh(boot, 0.75)
        if kind == "robe":
            return body_c if (c.x + y) % 5 else body_d
        return trousers

    def jacket(c):
        x, y, f = c.x, c.y, c.face
        if f in ("top", "bottom"):
            return None
        if kind == "parka":
            if y <= 1 and f in ("front", "back", "left", "right"):
                return fur if (x + y) % 3 else g.W_FUR_S
            if y >= 10:
                return fur if (x + y) % 3 else g.W_FUR_S
            return None
        if kind == "robe":
            if f in ("front", "back") and y >= 9:
                return body_c if (x + y) % 4 else body_d
            if f == "front" and x in (0, 7) and y <= 8:
                return trim
            return None
        return None

    def skirt(c):
        # robe skirt on the leg overlay layer
        if kind != "robe" or c.face in ("top", "bottom") or c.y > 9:
            return None
        return body_c if (c.x + c.y) % 4 else body_d

    def hatfn(c):
        x, y, f = c.x, c.y, c.face
        if hat == "wide":  # wide-brim merchant hat: flat brim row and crown
            if f == "bottom":
                return None
            if f == "top":
                return sh(body_d, 0.8)
            if y == 1:
                return sh(body_d, 0.7)
            if y <= 0:
                return sh(body_d, 0.9) if (x + y) % 2 else body_d
            return None
        if hat == "hood":
            # blue hood with a solid white fur rim framing the face
            if f == "bottom":
                return None
            if f == "top":
                return body_c
            if f == "front":
                return fur if (y <= 1 or x in (0, 7)) and y <= 5 else None
            if f in ("left", "right"):
                if c.sx == 0 and y <= 5:
                    return fur
                return body_c if y <= 6 else None
            return body_c if y <= 6 else None  # back
        if knot:
            return knot(c)
        return None

    sleeve = None
    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"head": hatfn, "body": jacket, "rleg": skirt, "lleg": skirt})
    return base, over


def acolyte(skin, hair, child=False, sash=False):
    """Air civilian: plain yellow robes, orange sash, no arrow tattoos."""
    head = make_head(dict(skin=skin, style="bald", tattoo=False, eye=(90, 80, 70),
                          mouth="smile", brow=(70, 52, 40)))
    Y, YD, O, OD = g.A_YEL, g.A_YEL_D, g.A_ORA, g.A_ORA_D

    def body(c):
        x, y, f = c.x, c.y, c.face
        if f == "top":
            return Y
        if f == "bottom":
            return YD
        if y == 7 or (y == 8 and sash):
            return OD if y == 7 else O
        if f == "front" and y == 0 and 2 <= x <= 5:
            return skin
        if f == "front" and x in (3, 4) and y >= 1 and y <= 6:
            return YD
        return Y

    def arm(c):
        f, y = c.face, c.y
        if f == "top":
            return Y
        if f == "bottom":
            return sh(skin, 0.9)
        if y <= 6:
            return Y if y != 6 else O
        return sh(skin, 0.9) if y == 11 else skin

    def leg(c):
        y, f = c.y, c.face
        if f == "bottom":
            return (70, 44, 26)
        if y >= 10:
            return (110, 72, 40)
        return Y if (c.x + y) % 4 else YD

    def skirt(c):
        if c.face in ("top", "bottom") or c.y > 3:
            return None
        return O if c.y == 3 else Y

    base = only({"head": head, "body": body, "rarm": arm, "larm": arm, "rleg": leg, "lleg": leg})
    over = only({"rleg": skirt, "lleg": skirt})
    return base, over


F_RED = (150, 34, 30)
F_MAROON = (104, 24, 30)
SPECS = {
    "fire_civilian_0": lambda: civilian(SKINS["light"], HAIR["black"], "topknot", F_RED, g.F_GOLD_D, (52, 36, 34), g.F_BOOT),
    "fire_civilian_1": lambda: civilian(SKINS["medium"], HAIR["dkbrown"], "topknot", F_MAROON, g.F_GOLD, (40, 28, 30), g.F_BOOT,
                                        kind="robe", beard="short", mouth="smile"),
    "fire_civilian_2": lambda: civilian(SKINS["light"], HAIR["black"], "short", (196, 70, 44), g.F_GOLD_D, (60, 44, 38), g.F_BOOT, child=True),
    "earth_civilian_0": lambda: civilian(SKINS["tan"], HAIR["dkbrown"], "short", (92, 138, 70), g.E_BROWN, (176, 160, 108), g.E_BOOT),
    "earth_civilian_1": lambda: civilian(SKINS["medium"], HAIR["black"], "short", (38, 72, 42), g.E_YELLOW, (150, 134, 90), g.E_BOOT,
                                         kind="robe", hat="wide", beard="short", mouth="smile"),
    "earth_civilian_2": lambda: civilian(SKINS["light"], HAIR["brown"], "short", (150, 170, 92), g.E_BROWN, (176, 160, 108), g.E_BOOT, child=True),
    "water_civilian_0": lambda: civilian(SKINS["brown"], HAIR["dkbrown"], "long", g.W_PARKA, g.W_BELT, g.W_PANTS, g.W_BOOT, kind="parka"),
    "water_civilian_1": lambda: civilian(SKINS["dark"], HAIR["black"], "short", g.W_PARKA_D, g.W_BELT, g.W_PANTS, g.W_BOOT,
                                         kind="parka", hat="hood", beard="short", mouth="smile"),
    "water_civilian_2": lambda: civilian(SKINS["brown"], HAIR["black"], "short", (88, 138, 206), g.W_BELT, g.W_PANTS, g.W_BOOT,
                                         kind="parka", child=True),
    "fire_civilian_3": lambda: civilian(SKINS["medium"], HAIR["dkbrown"], "short", (230, 150, 50), g.F_GOLD_D, (86, 40, 34), g.F_BOOT, child=True),
    "earth_civilian_3": lambda: civilian(SKINS["brown"], HAIR["black"], "short", (196, 150, 84), g.E_BROWN, (84, 118, 74), g.E_BOOT, child=True),
    "air_civilian_0": lambda: acolyte(SKINS["light"], None),
    "air_civilian_1": lambda: acolyte(SKINS["brown"], None, sash=True),
    "air_civilian_2": lambda: acolyte(SKINS["medium"], None, child=True),
}


def main():
    os.makedirs(g.OUT_DIR, exist_ok=True)
    for name, spec in SPECS.items():
        base, over = spec()
        img = paint_skin(name, base, over)
        path = os.path.join(g.OUT_DIR, name + ".png")
        img.save(path)
        print("wrote", os.path.relpath(path, g.ROOT))


if __name__ == "__main__":
    main()
