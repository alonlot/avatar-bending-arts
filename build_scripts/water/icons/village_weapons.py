"""Water Tribe village weapons (Plan 2B Task 5; water spec 5): the battle club, the jaw blade, the
whale's tooth scimitar, the machete with whale teeth and the Water Tribe axe.

Each icon is a 16x16 pixel map, one character per pixel, with the shading painted into the map
(light from the top left: upper-left edges use the light letter, lower-right edges the dark one),
then a gentle diagonal light ramp and the 1 px dark outline of every water icon. All five are
held like vanilla swords/axes (models/item/<id>.json parent minecraft:item/handheld): grip bottom
left, business end top right.
"""
from pixelart import *  # noqa: F401,F403

OUTLINE_C = (30, 22, 18)
BONE_L = (246, 240, 222)       # carved polar-bear bone / whale-tooth ivory, lit
BONE_C = (226, 214, 184)
BONE_S = (184, 166, 128)
BONE_D = (132, 114, 82)
TOOTH_L = (252, 252, 246)      # teeth: whiter and glossier than the bone they sit in
TOOTH_S = (206, 204, 196)
LEATHER_L = (160, 112, 70)     # seal-leather grip wrap
LEATHER_D = (96, 62, 36)
SEA_C = (52, 104, 178)         # Water Tribe blue wrap and paint
NAVY_C = (28, 52, 110)
ICE_C = (164, 214, 244)        # polished edge glint
STEEL_L = (214, 222, 230)      # the machete's broad blade
STEEL_C = (162, 172, 186)
STEEL_D = (104, 114, 132)

LEGEND = {
    "B": BONE_L, "b": BONE_C, "d": BONE_S, "D": BONE_D,
    "W": TOOTH_L, "w": TOOTH_S,
    "L": LEATHER_L, "l": LEATHER_D,
    "S": SEA_C, "N": NAVY_C, "I": ICE_C, "H": WHITE,
    "G": STEEL_L, "g": STEEL_C, "k": STEEL_D,
    "O": OUTLINE_C,
}
FLAT = "O"   # letters the light ramp leaves alone


def draw(rows, ramp=0.18):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    ic = Icon()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            rgb = LEGEND[ch]
            if ch not in FLAT:
                rgb = shade(rgb, ramp * (0.5 - (x + y) / 30.0))
            ic.put(x, y, rgb, ch)
    ic.outline(OUTLINE_C)
    return ic.image()


# ---------------------------------------------------------------- battle club
# The battle club: a polar-bear femur. Knobbed bone pommel, seal-leather grip under a blue band,
# the long shaft with a second blue band under the heavy ball head, and the hooking notch: a bone
# prong standing off the shaft, open toward the head, with a gap that catches an enemy's blade.
BATTLE_CLUB = [
    "................",
    "..........BBb...",
    ".........BHbbd..",
    ".........Bbbbdd.",
    ".........bbbddD.",
    "..........bdDD..",
    "........BbdD....",
    ".......SN.......",
    "......Bd...bd...",
    ".....Bd...bd....",
    "....BdBd.bd.....",
    "...SN..bdd......",
    "..Ll............",
    ".bLl............",
    ".Bd.............",
    "................",
]

# ---------------------------------------------------------------- jaw blade
# The jaw blade: the jawbone and teeth of an arctic wolf. A row of white teeth (the sawing edge) with
# the long canine at the tip, the smooth darker underside scrapes hides, the jaw's hinge rises at
# the heel as a guard; blue band and seal-leather grip.
JAW_BLADE = [
    "................",
    "............W...",
    "...........Wwd..",
    "..........W.bd..",
    ".........WBbdD..",
    "........W.bdD...",
    ".......WBbdD....",
    "......W.bdD.....",
    ".....WBbdD......",
    "...BdBbdD.......",
    "....BbDD........",
    "....SN..........",
    "...Ll...........",
    "..Ll............",
    ".Bd.............",
    "................",
]

# ---------------------------------------------------------------- whale's tooth scimitar
# The whale's tooth scimitar: one long curved ivory blade, the sharp convex edge polished ice-blue,
# a bone cross-guard, a blue-wrapped grip and a whale-tooth pommel.
SCIMITAR = [
    "................",
    "...........IIB..",
    ".........IIBbdd.",
    "........IBbdd...",
    ".......IBbd.....",
    "......IBbd......",
    "......IBd.......",
    ".....IBd........",
    ".....IBd........",
    "...BbbbdD.......",
    "....SN..........",
    "...SN...........",
    "..SN............",
    ".Bd.............",
    "................",
    "................",
]

# ---------------------------------------------------------------- machete with whale teeth
# The machete with whale teeth: a broad grey chopping blade with whale teeth set along its dull
# back, a bone bolster, a blue-wrapped grip and a whale-tooth pommel.
MACHETE = [
    "................",
    "............GGk.",
    "..........WGggk.",
    "...........Gggk.",
    "........WGgggk..",
    ".........Gggk...",
    "......WGgggk....",
    ".......Gggk.....",
    ".....BGggk......",
    "....BbDkk.......",
    "....bSd.........",
    "....SN..........",
    "...SN...........",
    "..SN............",
    ".Bd.............",
    "................",
]

# ---------------------------------------------------------------- Water Tribe axe
# The Water Tribe axe: a blue-and-white blade (white cutting edge, blue body darkening toward the
# haft), lashed with seal leather to a medium white bone handle with blue bands.
WATER_TRIBE_AXE = [
    "................",
    "...HH.......Bb..",
    "...HSSS....Bbd..",
    "..HSSSSNNNBbd...",
    "..HSSSSNNlLd....",
    "..HSSSNNBbd.....",
    "...HSSNBbd......",
    "...HH.Bbd.......",
    ".....Bbd........",
    "....Bbd.........",
    "...SN...........",
    "..Bd............",
    ".SN.............",
    ".Bd.............",
    "................",
    "................",
]


ICONS = {
    "battle_club": lambda: draw(BATTLE_CLUB),
    "jaw_blade": lambda: draw(JAW_BLADE),
    "whale_tooth_scimitar": lambda: draw(SCIMITAR),
    "whale_tooth_machete": lambda: draw(MACHETE),
    "water_tribe_axe": lambda: draw(WATER_TRIBE_AXE),
}


def _cls(p):
    """Material class of one pixel: '' transparent, 'outline', 'blue', 'ice', 'tooth', 'bone',
    'steel', 'leather'."""
    r, g, b, a = p
    if a == 0:
        return ""
    if max(r, g, b) < 60:
        return "outline"
    if b > r + 40:
        return "ice" if r > 120 else "blue"
    if min(r, g, b) > 190 and r - b < 16:
        return "tooth"
    if g < 0.78 * r:
        return "leather"
    if r >= b + 16:
        return "bone"
    return "steel"


def check(images):
    def classes(name):
        im = images[name]
        return {(x, y): _cls(im.getpixel((x, y))) for x in range(16) for y in range(16)}

    def count(c, kind):
        return sum(1 for v in c.values() if v == kind)

    for name in ICONS:
        c = classes(name)
        assert c[(0, 0)] == "" and c[(15, 15)] == "", name + " keeps transparent corners"
        assert count(c, "blue") >= 2, name + " carries the Water Tribe blue wrap"
        assert count(c, "bone") + count(c, "tooth") >= 8, name + " is bone or whale tooth"

    club = classes("battle_club")
    # the hooking notch: below the ball head a transparent gap lies between the shaft and the prong
    gap = [(x, y) for y in range(7, 11) for x in range(1, 15) if club[(x, y)] == ""
           and any(club.get((x - d, y)) == "bone" for d in (1, 2, 3))
           and any(club.get((x + d, y)) == "bone" for d in (1, 2, 3))]
    assert gap, "battle club needs the hooking notch (a gap between shaft and prong)"
    assert sum(1 for y in range(1, 6) for x in range(8, 15) if club[(x, y)] == "bone") >= 18, \
        "battle club needs the heavy ball head"

    jaw = classes("jaw_blade")
    assert count(jaw, "tooth") >= 6, "jaw blade needs its row of teeth"
    assert count(jaw, "leather") >= 4, "jaw blade needs the seal-leather grip"

    sc = classes("whale_tooth_scimitar")
    left = {y: min(x for x in range(16) if sc[(x, y)] not in ("", "outline")) for y in range(1, 9)}
    assert abs(left[6] - left[8]) <= 1 and left[2] >= left[7] + 3, "the scimitar blade must curve"
    assert count(sc, "ice") >= 5, "the scimitar's polished convex edge"

    ma = classes("whale_tooth_machete")
    assert count(ma, "steel") >= 18, "the machete has a broad blade"
    assert count(ma, "tooth") >= 3, "whale teeth along the machete's dull side"

    axe = classes("water_tribe_axe")
    head = {(x, y): v for (x, y), v in axe.items() if y <= 7 and x <= 9}
    assert sum(1 for v in head.values() if v == "blue") >= 12, "the axe blade is blue..."
    assert sum(1 for v in head.values() if v == "tooth") >= 5, "...and white (spec 5)"
    assert count(axe, "bone") >= 10, "medium white handle"
