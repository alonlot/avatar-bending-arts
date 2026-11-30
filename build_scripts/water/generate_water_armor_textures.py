"""Pillow textures and item models for the five Water Tribe armor sets (water spec section 4;
Plan 2B Task 3).

    python3 build_scripts/water/generate_water_armor_textures.py          # write sheets + models
    python3 build_scripts/water/generate_water_armor_textures.py --check  # verify canon details

Armor sheets are 64x32 humanoid armor layers (textures/models/armor/<set>_layer_1.png for the
helmet, chestplate and boots; _layer_2.png for the leggings), painted face by face on the vanilla
HumanoidModel box-UV layout (head 8x8x8 at (0,0), hat shell at (32,0), body 8x12x4 at (16,16),
arm 4x12x4 at (40,16), leg 4x12x4 at (0,16)) so every canon detail lands on the right part:

  parka         blue hood with a white fur ring framing an open face (the ring stands proud on the
                hat shell), wave band across the coat, fur collar with string-like fur hangings,
                fur cuffs, fur-trimmed leggings, fur-topped seal-leather mukluks
  southern      black-and-white wolf-pattern face paint (eyes left clear), blue tunic, gray bracers
                and greaves each marked with a small white circle
  wolf          wolf-head helmet on the hat shell (ears, amber eyes, white muzzle, black nose, the
                wearer's face open below the snout), blue lacquered plates rimmed in bone white
  northern      dark hood, a face mask over the mouth, white paint with THREE RED LINES across the
                forehead above the black eye band, dark coat with white fur collar and wave hem
  foggy swamp   single giant leaf hat (the whole hat-shell top, drooping at the brim), bare chest
                with a simple wooden chest guard on vine straps, wooden arm guards, green armbands,
                loincloth, shin wrappings, bare feet

Shading: light from the top left, cool shadows; material texture per pixel (fur strands, leather
grain and stitching, cloth weave, wood grain, leaf veins); deterministic (hash noise, no RNG state).
The 20 inventory icons live in icons/armor.py (drift D-13) and are written by
generate_water_item_textures.py; this script writes the 20 item models that point at them.

--check re-opens the written PNGs and asserts every canon detail at its pixel position (and that
no layer paints UV space its slot never samples), so a refactor that drops a detail fails loudly.
"""
import json
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelart import shade  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(HERE))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending")
TEX_ARMOR = os.path.join(ASSETS, "textures", "models", "armor")
TEX_ITEM = os.path.join(ASSETS, "textures", "item")
MODELS = os.path.join(ASSETS, "models", "item")

PIECES = ("helmet", "chestplate", "leggings", "boots")
SETS = ("water_tribe_parka", "southern_warrior", "wolf_armor", "northern_water_warrior", "foggy_swamp")

# --- palette (rgb) -----------------------------------------------------------------------------
FUR = (232, 228, 216)
FUR_SHADOW = (178, 172, 160)
PARKA = (52, 100, 176)
PARKA_DARK = (30, 62, 126)
PARKA_LIGHT = (112, 162, 222)
NAVY = (26, 40, 86)
NAVY_DEEP = (16, 24, 56)
NORTH = (22, 34, 76)
WHITE = (240, 242, 246)
BLACK = (20, 20, 26)
RED = (204, 32, 30)
GRAY = (128, 134, 142)
GRAY_DARK = (88, 94, 104)
TUNIC = (62, 104, 168)
LEATHER = (122, 84, 52)
LEATHER_DARK = (82, 54, 32)
SEAL = (104, 88, 74)
BONE = (230, 222, 196)
SILVER = (176, 186, 200)
WOLF = (104, 116, 138)
WOLF_DARK = (66, 74, 94)
AMBER = (240, 190, 40)
ARMOR = (36, 70, 140)
LEAF = (86, 146, 52)
LEAF_DARK = (48, 96, 30)
LEAF_LIGHT = (140, 196, 84)
WOOD = (128, 88, 50)
WOOD_DARK = (84, 56, 30)
WRAP = (186, 160, 112)
VINE = (64, 118, 46)
CLOTH = (110, 84, 54)


# --- box-UV layout -----------------------------------------------------------------------------
def box(u, v, w, h, d):
    """Face rectangles (x, y, width, height) of a vanilla model box at texOffs(u, v). 'right' is the
    wearer's right side (and, mirrored, the outer side of the left arm/leg too)."""
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + d + w + d, v + d, w, h),
    }


HEAD = box(0, 0, 8, 8, 8)
HAT = box(32, 0, 8, 8, 8)
BODY = box(16, 16, 8, 12, 4)
ARM = box(40, 16, 4, 12, 4)
LEG = box(0, 16, 4, 12, 4)
SIDES = ("front", "right", "back", "left")


# --- deterministic noise and materials ---------------------------------------------------------
def noise(x, y, seed=0):
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def tone(rgb, k):
    return shade(rgb, max(-1.0, min(1.0, k)))


def fur(base=FUR, seed=1):
    """Fur: short vertical strands - each column has its own phase, so light and shadow streak."""
    def f(x, y, w, h):
        phase = int(noise(x, 0, seed) * 3)
        band = (y + phase) % 3
        k = (0.25, 0.0, -0.32)[band] + (noise(x, y, seed + 7) - 0.5) * 0.25
        return tone(base, k)
    return f


def cloth(base, seed=2, weave=0.06):
    def f(x, y, w, h):
        k = ((x + y) % 2) * weave - weave / 2 + (noise(x, y, seed) - 0.5) * 0.12
        return tone(base, k)
    return f


def leather(base, seed=3):
    def f(x, y, w, h):
        n = noise(x, y, seed)
        k = (n - 0.5) * 0.22 - (0.25 if n > 0.93 else 0.0)
        return tone(base, k)
    return f


def wood(base=WOOD, seed=4, vertical=False):
    def f(x, y, w, h):
        a, b = (x, y) if vertical else (y, x)
        wobble = int(noise(a, b // 3, seed) * 2)
        grain = (a + wobble) % 3
        k = (0.12, -0.05, -0.3)[grain] + (noise(x, y, seed + 3) - 0.5) * 0.12
        return tone(base, k)
    return f


def plate(base, seed=5):
    """Lacquered leather plate: smooth, a soft sheen near the top of each face."""
    def f(x, y, w, h):
        k = 0.18 - 0.36 * y / max(1, h - 1) + (noise(x, y, seed) - 0.5) * 0.08
        return tone(base, k)
    return f


def solid(rgb):
    return lambda x, y, w, h: rgb


# --- painting ----------------------------------------------------------------------------------
class Sheet:
    def __init__(self):
        self.img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))

    def paint(self, face, mat, rows=None, cols=None, light=True):
        x0, y0, w, h = face
        rows = range(h) if rows is None else rows
        cols = range(w) if cols is None else cols
        for y in rows:
            for x in cols:
                if 0 <= x < w and 0 <= y < h:
                    rgb = mat(x, y, w, h)
                    if light:  # top-left light across each face
                        rgb = tone(rgb, 0.10 - 0.22 * y / max(1, h - 1) + 0.06 - 0.12 * x / max(1, w - 1))
                    self.img.putpixel((x0 + x, y0 + y), rgb + (255,))

    def dot(self, face, x, y, rgb):
        x0, y0, w, h = face
        if 0 <= x < w and 0 <= y < h:
            self.img.putpixel((x0 + x, y0 + y), tuple(rgb[:3]) + (255,))

    def get(self, face, x, y):
        x0, y0, _, _ = face
        return self.img.getpixel((x0 + x, y0 + y))

    def clear(self, face, x, y):
        x0, y0, _, _ = face
        self.img.putpixel((x0 + x, y0 + y), (0, 0, 0, 0))

    def darken(self, face, rows, cols, k=-0.3):
        x0, y0, w, h = face
        for y in rows:
            for x in cols:
                if 0 <= x < w and 0 <= y < h:
                    c = self.img.getpixel((x0 + x, y0 + y))
                    if c[3]:
                        self.img.putpixel((x0 + x, y0 + y), tone(c[:3], k) + (255,))

    def all_sides(self, box_, mat, rows=None, light=True):
        for s in SIDES:
            self.paint(box_[s], mat, rows=rows, light=light)

    def fur_ring(self, box_, rows, seed=11):
        """A fur band around all four sides with a ragged lower edge (strands hang over the seam)."""
        last = max(rows)
        for s in SIDES:
            self.paint(box_[s], fur(seed=seed), rows=rows)
            x0, y0, w, h = box_[s]
            for x in range(w):
                if noise(x, last, seed + ord(s[0])) > 0.45 and last + 1 < h:
                    self.dot(box_[s], x, last + 1, tone(FUR, -0.15))
            self.darken(box_[s], [last], range(w), -0.12)

    def stitches(self, face, row, rgb, cols=None):
        _, _, w, _ = face
        for x in (range(w) if cols is None else cols):
            if x % 2 == 0:
                self.dot(face, x, row, rgb)

    def wave(self, face, top, crest=WHITE, swell=PARKA_LIGHT, under=None):
        """The Water Tribe wave: a travelling crest line with a lighter swell beneath it."""
        offsets = (1, 0, 0, 1, 2, 2, 1, 0)
        _, _, w, _ = face
        for x in range(w):
            dy = offsets[x % len(offsets)]
            self.dot(face, x, top + dy, tone(crest, 0.05 if dy == 0 else -0.05))
            for y in range(top + dy + 1, top + 3):
                self.dot(face, x, y, tone(swell, -0.12 * (y - top - dy)))
            if under is not None:
                self.dot(face, x, top + 3, under)


# --- the five sets -----------------------------------------------------------------------------
def water_tribe_parka():
    l1, l2 = Sheet(), Sheet()
    blue = cloth(PARKA, seed=21)
    # Hood: blue over top, back and sides, the side faces carry the fur ring at their front edge.
    for f in ("top", "back", "right", "left"):
        l1.paint(HEAD[f], blue)
    l1.darken(HEAD["back"], [7], range(8), -0.25)
    for x in range(8):                       # a faint seam down the back of the hood
        l1.dot(HEAD["back"], 3 if x < 4 else 4, x, tone(PARKA, -0.25))
    # Face opening: fur frame on the head shell (row 0, cols 0 and 7), face itself open.
    l1.paint(HEAD["front"], fur(seed=12), rows=[0])
    l1.paint(HEAD["front"], fur(seed=13), cols=[0, 7])
    # The fur ring stands proud on the hat shell: a thick frame around the face, wrapping the sides.
    l1.paint(HAT["front"], fur(seed=14), rows=[0, 1])
    l1.paint(HAT["front"], fur(seed=15), cols=[0, 7])
    for y in (2, 4, 6):                      # inner ragged fringe of the ring
        l1.dot(HAT["front"], 1, y, tone(FUR, -0.2))
        l1.dot(HAT["front"], 6, y + 1, tone(FUR, -0.2))
    l1.paint(HAT["right"], fur(seed=16), cols=[7])
    l1.paint(HAT["left"], fur(seed=17), cols=[0])
    l1.paint(HAT["top"], fur(seed=18), rows=[7])
    l1.paint(HAT["bottom"], fur(seed=19), rows=[0], cols=range(8))
    # Coat.
    for f in SIDES + ("top",):
        l1.paint(BODY[f], blue)
    for f in SIDES:                          # wave band across the coat, on a darker field
        l1.paint(BODY[f], cloth(PARKA_DARK, seed=22), rows=range(6, 10))
        l1.wave(BODY[f], 6, WHITE, PARKA_LIGHT)
    l1.fur_ring(BODY, [0, 1], seed=23)       # fur collar
    l1.paint(BODY["top"], fur(seed=24), rows=[0, 1, 2, 3])
    for x, n in ((2, 3), (5, 4)):            # string-like fur hangings from the collar (men's parka)
        for y in range(2, 2 + n):
            l1.dot(BODY["front"], x, y, tone(FUR, 0.1 - 0.12 * (y - 2)))
        l1.dot(BODY["front"], x, 2 + n, tone(FUR_SHADOW, -0.2))
    l1.fur_ring(BODY, [11], seed=25)         # fur hem
    l1.darken(BODY["front"], range(2, 6), [0, 7], -0.15)
    # Sleeves with fur cuffs and a wave band at the forearm.
    for f in SIDES + ("top",):
        l1.paint(ARM[f], blue)
    l1.paint(ARM["top"], fur(seed=26), rows=[0, 1])
    for f in SIDES:
        l1.paint(ARM[f], cloth(PARKA_DARK, seed=27), rows=range(6, 9))
        l1.wave(ARM[f], 6, WHITE, PARKA_LIGHT)
    l1.fur_ring(ARM, [10, 11], seed=28)
    l1.paint(ARM["bottom"], fur(seed=29))
    # Mukluks (boots, layer 1 legs): seal-leather boots, a pale fur turn-down, stitched seam, sole.
    for f in SIDES:
        l1.paint(LEG[f], leather(SEAL, seed=30), rows=range(6, 12))
        l1.stitches(LEG[f], 9, tone(SEAL, 0.35))
        l1.paint(LEG[f], leather(LEATHER_DARK, seed=31), rows=[11])
    l1.fur_ring(LEG, [5, 6], seed=32)
    l1.paint(LEG["bottom"], leather(LEATHER_DARK, seed=33))
    # Fur-trimmed leggings (layer 2): dark blue, a belt at the waist, fur trim at the hem.
    trousers = cloth(NAVY, seed=34)
    for f in SIDES:
        l2.paint(BODY[f], trousers, rows=range(7, 12))
        l2.paint(BODY[f], leather(LEATHER, seed=35), rows=[7])
        l2.paint(LEG[f], trousers, rows=range(0, 10))
    l2.fur_ring(LEG, [8, 9], seed=36)
    for f in SIDES:
        l2.darken(LEG[f], range(0, 8), [3] if f in ("front", "back") else [], -0.18)  # inseam shadow
    return l1, l2


SOUTHERN_PAINT = [
    # 8x8 face paint on the head shell: W white, B black, . clear (skin shows)
    "........",
    ".W....W.",
    "WWWBBWWW",
    "BBBBBBBB",
    "B..BB..B",
    "WBB..BBW",
    "WW....WW",
    ".W....W.",
]


def southern_warrior():
    l1, l2 = Sheet(), Sheet()
    # Face paint: black-and-white wolf pattern, the eyes (row 4, cols 1-2 and 5-6) left clear.
    for y, row in enumerate(SOUTHERN_PAINT):
        for x, ch in enumerate(row):
            if ch == "W":
                l1.dot(HEAD["front"], x, y, tone(WHITE, -0.08 * noise(x, y, 41)))
            elif ch == "B":
                l1.dot(HEAD["front"], x, y, tone(BLACK, 0.12 * noise(x, y, 42)))
    for f, cols in (("right", (5, 6, 7)), ("left", (0, 1, 2))):   # the stripes wrap onto the cheeks
        for x in cols:
            l1.dot(HEAD[f], x, 3, BLACK)
            l1.dot(HEAD[f], x, 5, WHITE)
    # Tunic: blue, a dark-blue wrapped collar, a leather belt.
    tunic = cloth(TUNIC, seed=43)
    for f in SIDES + ("top",):
        l1.paint(BODY[f], tunic)
    for y, cols in ((0, range(2, 6)), (1, range(3, 5)), (2, range(3, 5))):   # V-neck, dark lining
        for x in cols:
            l1.dot(BODY["front"], x, y, tone(NAVY, -0.1 + 0.1 * y))
    for y in range(0, 4):                    # the wrap's edge running down from the neck
        l1.dot(BODY["front"], 5 + y // 2, y + 1, tone(NAVY, 0.15))
    for f in SIDES:
        l1.paint(BODY[f], cloth(NAVY, seed=44), rows=[0])
        l1.paint(BODY[f], leather(LEATHER, seed=45), rows=[8, 9])
        l1.paint(BODY[f], cloth(NAVY, seed=46), rows=[11])
    l1.dot(BODY["front"], 3, 8, BONE)       # bone belt toggle
    l1.dot(BODY["front"], 4, 8, tone(BONE, -0.2))
    # Sleeves and gray bracers, each bracer marked with a small white circle on the outer side.
    for f in SIDES + ("top",):
        l1.paint(ARM[f], tunic, rows=range(0, 6) if f != "top" else None)
    for f in SIDES:
        l1.paint(ARM[f], leather(GRAY, seed=47), rows=range(6, 12))
        l1.darken(ARM[f], [6], range(4), -0.35)
        l1.stitches(ARM[f], 11, tone(GRAY, -0.35))
    l1.paint(ARM["bottom"], leather(GRAY_DARK, seed=48))
    for face in (ARM["right"], ARM["front"]):
        circle(l1, face, 1, 8)
    # Greaves (boots slot): gray with the white circle; dark leather foot.
    for f in SIDES:
        l1.paint(LEG[f], leather(GRAY, seed=49), rows=range(4, 11))
        l1.darken(LEG[f], [4], range(4), -0.35)
        l1.paint(LEG[f], leather(LEATHER_DARK, seed=50), rows=[11])
    for face in (LEG["front"], LEG["right"]):
        circle(l1, face, 1, 6)
    l1.paint(LEG["bottom"], leather(LEATHER_DARK, seed=51))
    # Leggings (layer 2): dark blue trousers with a sash.
    for f in SIDES:
        l2.paint(BODY[f], cloth(NAVY, seed=52), rows=range(7, 12))
        l2.paint(BODY[f], cloth(TUNIC, seed=53), rows=[7])
        l2.paint(LEG[f], cloth(NAVY, seed=54), rows=range(0, 9))
    return l1, l2


def circle(sheet, face, x, y):
    """A small white circle centred on (x, y) of a 4-px-wide bracer or greave: a white plus with
    its corners blended half-way into the gray, which reads round at armor scale."""
    for dx, dy in ((0, -1), (-1, 0), (0, 0), (1, 0), (0, 1)):
        sheet.dot(face, x + dx, y + dy, WHITE if (dx, dy) != (0, 1) else tone(WHITE, -0.1))
    for dx, dy in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        g = sheet.get(face, x + dx, y + dy)
        sheet.dot(face, x + dx, y + dy, tuple((a + b) // 2 for a, b in zip(g[:3], WHITE)))


WOLF_FACE = [
    # hat-shell front: F fur, D dark fur, P inner ear, E amber eye, M white muzzle, N black nose, . clear
    "DPFFFFPD",
    "FDEFFEDF",
    "FFMNNMFF",
    ".FMMMMF.",
    "..M..M..",
    "........",
    "........",
    "........",
]


def wolf_armor():
    l1, l2 = Sheet(), Sheet()
    wolf_fur = fur(WOLF, seed=61)
    # Helmet shell: wolf pelt over top, back and sides with dark streaks; a fur brow on the face.
    for f in ("top", "back", "right", "left"):
        l1.paint(HEAD[f], wolf_fur)
    for f in ("back", "right", "left"):
        l1.darken(HEAD[f], range(8), [1, 4, 6], -0.25)
    l1.paint(HEAD["front"], wolf_fur, rows=[0, 1])
    l1.paint(HEAD["front"], wolf_fur, cols=[0, 7], rows=range(2, 5))
    l1.darken(HEAD["front"], [1], range(8), -0.4)          # shadow under the snout
    # The wolf's face sits on the hat shell above the wearer's brow.
    for y, row in enumerate(WOLF_FACE):
        for x, ch in enumerate(row):
            c = {"F": tone(WOLF, 0.15 - 0.1 * y + (noise(x, y, 62) - 0.5) * 0.2),
                 "D": tone(WOLF_DARK, -0.1), "E": AMBER, "M": tone(WHITE, -0.06 * y),
                 "N": BLACK, "P": (186, 140, 140)}.get(ch)
            if c:
                l1.dot(HAT["front"], x, y, c)
    # Ears: two pointed ears at the front corners of the hat top, and the pelt down the hat sides.
    l1.paint(HAT["top"], fur(WOLF, seed=63))
    for (x, y) in ((0, 5), (0, 6), (1, 6), (0, 7), (1, 7), (2, 7), (7, 5), (7, 6), (6, 6), (7, 7), (6, 7), (5, 7)):
        l1.dot(HAT["top"], x, y, tone(WOLF_DARK, -0.15))
    for (x, y) in ((1, 7), (6, 7)):
        l1.dot(HAT["top"], x, y, (196, 150, 150))           # pink inner ear
    for f, col in (("right", 7), ("left", 0)):
        l1.paint(HAT[f], fur(WOLF, seed=64), rows=[0, 1, 2], cols=[col, 6 if col == 7 else 1])
    l1.paint(HAT["back"], fur(WOLF, seed=65), rows=range(0, 6))   # the pelt hangs down the back
    for x in range(8):
        if noise(x, 6, 66) > 0.4:
            l1.dot(HAT["back"], x, 6, tone(WOLF, -0.25))
    # Cuirass: a navy padded coat under one lacquered blue chest plate rimmed in bone white
    # (shaped like the shield: wide at the chest, tapering to the belt), a fur-lined collar.
    blue = plate(ARMOR, seed=67)
    for f in SIDES + ("top",):
        l1.paint(BODY[f], cloth(NAVY, seed=68))
    l1.paint(BODY["top"], fur(WOLF, seed=60), rows=[0, 1])
    for f in SIDES:
        l1.paint(BODY[f], fur(WOLF, seed=59), rows=[0])
        l1.paint(BODY[f], leather(LEATHER_DARK, seed=58), rows=[9])  # belt
    plate_rows = {1: range(1, 7), 2: range(0, 8), 3: range(0, 8), 4: range(0, 8), 5: range(0, 8),
                  6: range(1, 7), 7: range(2, 6), 8: range(3, 5)}
    for face, rows_ in (("front", plate_rows), ("back", {y: range(1, 7) for y in range(1, 8)})):
        for y, cols in rows_.items():
            for x in cols:
                edge = x == cols[0] or x == cols[-1] or y == min(rows_) or y == max(rows_)
                c = tone(BONE, -0.1 * noise(x, y, 69)) if edge else blue(x, y, 8, 12)
                l1.dot(BODY[face], x, y, c)
    for y in (3, 5):
        l1.darken(BODY["front"], [y], range(2, 6), -0.3)                   # lames
    l1.dot(BODY["front"], 3, 9, BONE)                                        # bone buckle
    l1.dot(BODY["front"], 4, 9, tone(BONE, -0.25))
    # Pauldrons and bracers: blue lacquer with bone rims, navy sleeve between.
    for f in SIDES + ("top",):
        l1.paint(ARM[f], cloth(NAVY, seed=72))
    l1.paint(ARM["top"], blue)
    for f in SIDES:
        l1.paint(ARM[f], blue, rows=range(0, 4))
        l1.paint(ARM[f], leather(BONE, seed=71), rows=[3])
        l1.paint(ARM[f], blue, rows=range(7, 12))
        l1.paint(ARM[f], leather(BONE, seed=73), rows=[7, 11])
    # Greaves: blue with a bone rim at the knee and a centre ridge; dark leather foot.
    for f in SIDES:
        l1.paint(LEG[f], blue, rows=range(4, 11))
        l1.paint(LEG[f], leather(BONE, seed=74), rows=[4])
        l1.paint(LEG[f], leather(LEATHER_DARK, seed=75), rows=[11])
    for y in range(5, 11):
        l1.dot(LEG["front"], 1, y, tone(ARMOR, 0.35))
    l1.paint(LEG["bottom"], leather(LEATHER_DARK, seed=76))
    # Leggings (layer 2): navy trousers, blue thigh tassets with bone rims.
    for f in SIDES:
        l2.paint(BODY[f], cloth(NAVY, seed=77), rows=range(7, 12))
        l2.paint(LEG[f], cloth(NAVY, seed=78), rows=range(0, 9))
        l2.paint(LEG[f], plate(ARMOR, seed=79), rows=range(0, 4))
        l2.paint(LEG[f], leather(BONE, seed=80), rows=[4])
    return l1, l2


NORTH_FACE = [
    # head-shell front: H hood, B black paint, R red line, W white paint, . clear eye, S silver mask rim, M mask
    # Black forehead paint carrying the three red lines (red on black reads as war paint, never
    # as red-and-white stripes), a white paint band round the eyes, and a navy mask edged in silver.
    "HHHHHHHH",
    "HBRBRBRH",
    "HBRBRBRH",
    "WWWWWWWW",
    "W..WW..W",
    "SSSSSSSS",
    "MMMMMMMM",
    "MMMMMMMM",
]


def northern_water_warrior():
    l1, l2 = Sheet(), Sheet()
    hood = cloth(NORTH, seed=81)
    for f in ("top", "back", "right", "left"):
        l1.paint(HEAD[f], hood)
    for y, row in enumerate(NORTH_FACE):
        for x, ch in enumerate(row):
            c = {"H": tone(NORTH, 0.05), "W": tone(WHITE, -0.05 * noise(x, y, 82)), "R": RED,
                 "B": BLACK, "S": tone(SILVER, 0.1 - 0.25 * noise(x, y, 80)),
                 "M": tone(NORTH, 0.12 - 0.08 * (y - 5) + (noise(x, y, 83) - 0.5) * 0.1)}.get(ch)
            if c:
                l1.dot(HEAD["front"], x, y, c)
    for x in range(1, 7):                    # the mask's fold under the nose
        l1.dot(HEAD["front"], x, 6, tone(BONE, -0.15) if x in (2, 5) else l1.get(HEAD["front"], x, 6))  # bone toggles
    for f, cols in (("right", range(4, 8)), ("left", range(0, 4))):   # mask ties across the cheeks
        for x in cols:
            l1.dot(HEAD[f], x, 5, tone(NORTH, 0.25))
    # The hood stands proud of the face on the hat shell: a frame plus the crown.
    l1.paint(HAT["front"], cloth(NORTH, seed=84), rows=[0])
    l1.paint(HAT["front"], cloth(NORTH, seed=85), cols=[0, 7], rows=range(0, 8))
    l1.paint(HAT["top"], cloth(NORTH, seed=86))
    for f, col in (("right", 7), ("left", 0)):
        l1.paint(HAT[f], cloth(NORTH, seed=87), cols=[col])
    for x in range(8):
        l1.dot(HAT["front"], x, 0, tone(PARKA_LIGHT, -0.25))  # pale hood lining at the brim
    # Coat: dark, a white fur collar, a crossed wrap, a sash, the wave at the hem.
    coat = cloth(NORTH, seed=88)
    for f in SIDES + ("top",):
        l1.paint(BODY[f], coat)
    l1.fur_ring(BODY, [0, 1], seed=89)
    l1.paint(BODY["top"], fur(seed=90), rows=[0, 1, 2, 3])
    for y in range(2, 8):                    # wrap closure running down the coat's front
        l1.dot(BODY["front"], min(7, 2 + y // 2), y, tone(PARKA_LIGHT, -0.3))
    for f in SIDES:
        l1.paint(BODY[f], cloth(NAVY_DEEP, seed=91), rows=[7])
        l1.wave(BODY[f], 8, PARKA_LIGHT, tone(NORTH, 0.25))
        l1.paint(BODY[f], fur(seed=92), rows=[11])
    # Sleeves: dark with light-blue bracers and white fur cuffs.
    for f in SIDES + ("top",):
        l1.paint(ARM[f], coat)
    for f in SIDES:
        l1.paint(ARM[f], leather(PARKA_DARK, seed=93), rows=range(6, 10))
        l1.stitches(ARM[f], 7, tone(PARKA_LIGHT, -0.1))
    l1.fur_ring(ARM, [10, 11], seed=94)
    l1.paint(ARM["bottom"], fur(seed=95))
    # Boots: dark seal-fur boots with a white fur rim.
    for f in SIDES:
        l1.paint(LEG[f], leather((58, 52, 60), seed=96), rows=range(7, 12))
    l1.fur_ring(LEG, [6], seed=97)
    l1.paint(LEG["bottom"], leather(LEATHER_DARK, seed=98))
    # Leggings: dark trousers with a light sash.
    for f in SIDES:
        l2.paint(BODY[f], cloth(NAVY_DEEP, seed=99), rows=range(7, 12))
        l2.paint(BODY[f], cloth(PARKA_DARK, seed=100), rows=[7])
        l2.paint(LEG[f], cloth(NAVY_DEEP, seed=101), rows=range(0, 10))
    return l1, l2


def leaf(seed=111):
    """A giant leaf seen from above: lighter toward the middle rib, darker at the edges."""
    def f(x, y, w, h):
        d = abs(x - y) / 7.0                                  # distance from the diagonal midrib
        k = 0.22 - 0.5 * d + (noise(x, y, seed) - 0.5) * 0.15
        return tone(LEAF, k)
    return f


def foggy_swamp():
    l1, l2 = Sheet(), Sheet()
    # Single giant leaf hat: the whole hat-shell top is leaf with a midrib and side veins; the
    # leaf droops over the brim on every side with a ragged, pointed edge.
    l1.paint(HAT["top"], leaf(), light=False)
    for i in range(8):
        l1.dot(HAT["top"], i, 7 - i, tone(LEAF_LIGHT, 0.1))  # midrib corner to corner
    for (x, y) in ((2, 3), (1, 2), (4, 1), (5, 0), (5, 4), (6, 5), (3, 6), (2, 7)):
        l1.dot(HAT["top"], 7 - x if (x + y) % 2 else x, y, LEAF_DARK)  # side veins
    # The brim hangs low: one row at the front (the eyes stay clear), a deep scalloped skirt at
    # the sides and a long drooping tip down the back, so the hat reads wider than the head.
    for f in SIDES:
        _, _, w, _ = HAT[f]
        l1.paint(HAT[f], leaf(seed=112 + len(f)), rows=[0, 1] if f != "front" else [0])
        for x in range(w):
            if f == "front":
                drop = 1 if x in (0, 7) else 0
            elif f == "back":
                drop = 3 + int(noise(x, 1, 121) * 2) + (2 if 2 <= x <= 5 else 0)
            else:  # sides: deeper toward the back
                back = x if f == "left" else 7 - x
                drop = 1 + back // 3 + int(noise(x, 1, 120 + len(f)) * 2)
            for y in range(1 if f == "front" else 2, 1 + drop + (0 if f == "front" else 1)):
                l1.dot(HAT[f], x, y, tone(LEAF, 0.05 - 0.12 * y + (noise(x, y, 122) - 0.5) * 0.2))
            last = (1 + drop) if f != "front" else drop
            if 0 < last < 8:
                l1.dot(HAT[f], x, last, tone(LEAF_DARK, -0.25))
    l1.paint(HEAD["top"], solid(LEAF_DARK), light=False)       # shade under the leaf
    l1.dot(HAT["top"], 0, 7, tone(WOOD, -0.1))                # the leaf's stem
    # Bare chest: only a simple wooden chest guard on vine straps.
    for y in range(1, 8):
        for x in range(2, 6):
            l1.dot(BODY["front"], x, y, wood(seed=121)(x, y, 8, 12))
    l1.darken(BODY["front"], [1, 7], range(2, 6), -0.3)
    l1.darken(BODY["front"], range(1, 8), [2, 5], -0.12)
    for (x, y) in ((3, 4), (4, 4)):
        l1.dot(BODY["front"], x, y, tone(WOOD_DARK, -0.2))   # the guard's lashing
    for x in (2, 5):                          # vine straps over the shoulders and across the back
        l1.dot(BODY["front"], x, 0, VINE)
        l1.dot(BODY["top"], x, 0, VINE)
        l1.dot(BODY["top"], x, 3, VINE)
        for y in range(1, 4):
            l1.dot(BODY["top"], x, y, tone(VINE, -0.1))
    for y in range(0, 8):
        l1.dot(BODY["back"], 2 + (y * 3) // 7, y, tone(VINE, 0.05 * (y % 2)))
        l1.dot(BODY["back"], 5 - (y * 3) // 7, y, tone(VINE, -0.05 * (y % 2)))
    # Arms: green armbands high on the arm, wooden forearm guards tied with vine.
    for f in SIDES:
        l1.paint(ARM[f], leather(VINE, seed=122), rows=[2, 3])
        l1.paint(ARM[f], wood(seed=123, vertical=True), rows=range(6, 11))
        l1.paint(ARM[f], solid(VINE), rows=[8])
        l1.darken(ARM[f], [6, 10], range(4), -0.25)
    # Shin wrappings (boots slot): spiral bands of tan cloth and green reed; bare feet below.
    for f in SIDES:
        for y in range(3, 10):
            for x in range(4):
                band = (y + x // 2) % 3
                c = (WRAP, tone(WRAP, -0.2), VINE)[band]
                l1.dot(LEG[f], x, y, tone(c, 0.12 - 0.04 * (y - 3) + (noise(x, y, 124) - 0.5) * 0.12))
    # Loincloth (leggings, layer 2): vine belt, a brown cloth flap front and back, bare thighs.
    for f in SIDES:
        l2.paint(BODY[f], solid(VINE), rows=[8])
    l2.paint(BODY["front"], cloth(CLOTH, seed=125), rows=range(9, 12), cols=range(1, 7))
    l2.paint(BODY["back"], cloth(CLOTH, seed=126), rows=range(9, 12), cols=range(1, 7))
    for f in ("front", "back"):
        l2.paint(LEG[f], cloth(CLOTH, seed=127), rows=range(0, 4), cols=[2, 3])
        l2.dot(LEG[f], 3, 4, tone(CLOTH, -0.2))           # ragged flap tip
        l2.darken(LEG[f], [3], [2, 3], -0.2)
    return l1, l2


PAINTERS = {
    "water_tribe_parka": water_tribe_parka,
    "southern_warrior": southern_warrior,
    "wolf_armor": wolf_armor,
    "northern_water_warrior": northern_water_warrior,
    "foggy_swamp": foggy_swamp,
}


def write_model(name):
    os.makedirs(MODELS, exist_ok=True)
    with open(os.path.join(MODELS, name + ".json"), "w", encoding="utf-8", newline="\n") as fh:
        json.dump({"parent": "minecraft:item/generated",
                   "textures": {"layer0": "avatarbending:item/" + name}}, fh, indent=2)
        fh.write("\n")


def generate():
    os.makedirs(TEX_ARMOR, exist_ok=True)
    for set_name in SETS:
        l1, l2 = PAINTERS[set_name]()
        l1.img.save(os.path.join(TEX_ARMOR, set_name + "_layer_1.png"))
        l2.img.save(os.path.join(TEX_ARMOR, set_name + "_layer_2.png"))
        for piece in PIECES:
            write_model(set_name + "_" + piece)
    print("wrote %d armor sheets and %d item models (icons: icons/armor.py)" % (len(SETS) * 2, len(SETS) * 4))


# --- canon detail checks -----------------------------------------------------------------------
def load(set_name, layer):
    return Image.open(os.path.join(TEX_ARMOR, "%s_layer_%d.png" % (set_name, layer))).convert("RGBA")


def at(img, face, x, y):
    x0, y0, _, _ = face
    return img.getpixel((x0 + x, y0 + y))


def clear(c):
    return c[3] == 0


def is_red(c):
    return c[3] > 0 and c[0] > 170 and c[1] < 70 and c[2] < 70


def is_white(c):
    return c[3] > 0 and min(c[:3]) > 175 and max(c[:3]) - min(c[:3]) < 50


def is_fur(c):
    """Pale fur, shadowed strands included."""
    return c[3] > 0 and min(c[:3]) > 130 and max(c[:3]) - min(c[:3]) < 60


def is_black(c):
    return c[3] > 0 and max(c[:3]) < 60


def is_blue(c):
    return c[3] > 0 and c[2] > c[0] + 30 and c[2] > c[1] + 10


def is_gray(c):
    return c[3] > 0 and max(c[:3]) - min(c[:3]) < 30 and 70 < c[0] < 175


def is_green(c):
    return c[3] > 0 and c[1] > c[0] + 20 and c[1] > c[2] + 20


def is_amber(c):
    return c[3] > 0 and c[0] > 190 and 130 < c[1] < 220 and c[2] < 100


def is_wood(c):
    return c[3] > 0 and c[0] > c[1] > c[2] and c[0] - c[2] > 40 and c[0] < 190


# UV regions a slot really samples (vanilla HumanoidArmorLayer): layer 1 head/hat/body/arms/legs,
# layer 2 body and legs only. Boots must leave the upper leg clear or they render full length.
def regions(box_):
    return [box_[f] for f in box_]


def inside(x, y, rects):
    return any(rx <= x < rx + rw and ry <= y < ry + rh for (rx, ry, rw, rh) in rects)


def check():
    failures = []

    def expect(ok, what):
        if not ok:
            failures.append(what)

    l1_ok = regions(HEAD) + regions(HAT) + regions(BODY) + regions(ARM) + regions(LEG)
    l2_ok = regions(BODY) + regions(LEG)
    for set_name in SETS:
        for layer, allowed in ((1, l1_ok), (2, l2_ok)):
            img = load(set_name, layer)
            expect(img.size == (64, 32), "%s layer %d is not 64x32" % (set_name, layer))
            stray = [(x, y) for y in range(32) for x in range(64)
                     if img.getpixel((x, y))[3] and not inside(x, y, allowed)]
            expect(not stray, "%s layer %d paints UV its slot never samples: %s" % (set_name, layer, stray[:6]))
        l1 = load(set_name, 1)
        upper = [(x, y) for f in SIDES for y in range(3) for x in range(4) if not clear(at(l1, LEG[f], x, y))]
        expect(not upper, "%s boots paint the upper leg (would render full length): %s" % (set_name, upper))
        for piece in PIECES:
            expect(os.path.isfile(os.path.join(MODELS, "%s_%s.json" % (set_name, piece))),
                   "missing model for %s_%s" % (set_name, piece))

    # Northern Water Warrior: hood, three red forehead lines, black eye band, mask over the mouth.
    n = load("northern_water_warrior", 1)
    reds = sorted((x, y) for y in range(8) for x in range(8) if is_red(at(n, HEAD["front"], x, y)))
    expect(reds == [(x, y) for x in (2, 4, 6) for y in (1, 2)],
           "northern warrior: expected THREE red forehead lines at cols 2/4/6, rows 1-2, got %s" % reds)
    expect(all(is_black(at(n, HEAD["front"], x, y)) for x in (1, 3, 5) for y in (1, 2)),
           "northern warrior: the red lines must sit on black paint (red on white reads as a flag)")
    expect(all(is_white(at(n, HEAD["front"], x, 3)) for x in range(8)), "northern warrior: white paint band missing")
    expect(all(clear(at(n, HEAD["front"], x, 4)) for x in (1, 2, 5, 6)), "northern warrior: the eyes must show")
    expect(not any(is_red(at(n, HEAD["front"], x, y)) and is_white(at(n, HEAD["front"], x + 1, y))
                   for x in range(7) for y in range(8)), "northern warrior: no red stripe next to white")
    expect(all(not clear(at(n, HEAD["front"], x, y)) for x in range(8) for y in (5, 6, 7)),
           "northern warrior: the face mask (silver rim + navy) must cover the mouth (rows 5-7)")
    expect(all(is_blue(at(n, HEAD["front"], x, 7)) for x in range(8)), "northern warrior: navy mask")
    expect(all(is_blue(at(n, HEAD[f], 3, 3)) for f in ("back", "right", "left", "top")),
           "northern warrior: the hood must cover the head")

    # Wolf armor: wolf-head helmet with ears, eyes, white muzzle, black nose; the face stays open.
    w = load("wolf_armor", 1)
    hat = HAT["front"]
    expect(is_amber(at(w, hat, 2, 1)) and is_amber(at(w, hat, 5, 1)), "wolf armor: two amber eyes on the hat front")
    expect(is_black(at(w, hat, 3, 2)) and is_black(at(w, hat, 4, 2)), "wolf armor: black nose missing")
    expect(sum(is_white(at(w, hat, x, y)) for x in range(8) for y in (2, 3, 4)) >= 6, "wolf armor: white muzzle missing")
    expect(not clear(at(w, HAT["top"], 0, 6)) and not clear(at(w, HAT["top"], 7, 6)), "wolf armor: ears missing")
    expect(all(clear(at(w, hat, x, y)) for x in range(1, 7) for y in (5, 6, 7) if True)
           and all(clear(at(w, HEAD["front"], x, y)) for x in range(1, 7) for y in (4, 5, 6, 7)),
           "wolf armor: the wearer's face must stay visible under the snout")
    expect(sum(is_white(at(w, BODY["front"], x, y)) for x in range(8) for y in range(12)) >= 20,
           "wolf armor: the cuirass needs its bone-white rim")

    # Water Tribe parka: open face in a fur ring, wave across the chest, fur hangings, cuffs.
    p = load("water_tribe_parka", 1)
    expect(all(clear(at(p, HEAD["front"], x, y)) for x in range(1, 7) for y in range(1, 8)),
           "parka: the hood must leave the face open")
    ring = [at(p, hat, x, 0) for x in range(8)] + [at(p, hat, x, y) for x in (0, 7) for y in range(8)]
    expect(sum(is_fur(c) for c in ring) >= 18, "parka: the hood's fur ring must frame the face")
    expect(all(is_blue(at(p, HEAD[f], 3, 3)) for f in ("back", "right", "left", "top")), "parka: blue hood")
    for f in ("front", "back"):
        crest_cols = {x for x in range(8) for y in range(6, 10) if is_white(at(p, BODY[f], x, y))}
        expect(crest_cols == set(range(8)), "parka: the wave must cross the whole %s of the coat" % f)
    expect(all(is_white(at(p, BODY["front"], x, y)) for x in (2, 5) for y in (2, 3)),
           "parka: string-like fur hangings from the collar are missing")
    expect(all(is_fur(at(p, ARM[f], 1, 10)) for f in SIDES), "parka: fur cuffs missing")
    expect(all(is_fur(at(p, LEG[f], 1, 5)) for f in SIDES), "parka: the mukluks' fur rim is missing")
    p2 = load("water_tribe_parka", 2)
    expect(sum(is_fur(at(p2, LEG["front"], x, y)) for x in range(4) for y in (8, 9)) >= 6,
           "parka: the leggings need their fur trim")

    # Southern warrior: wolf-pattern face paint framing clear eyes; white circles on gray.
    s = load("southern_warrior", 1)
    face = HEAD["front"]
    expect(all(clear(at(s, face, x, 4)) for x in (1, 2, 5, 6)), "southern warrior: the eyes must stay clear")
    expect(all(is_black(at(s, face, x, 3)) for x in range(8)) and is_black(at(s, face, 0, 4)),
           "southern warrior: black band around the eyes missing")
    expect(sum(is_white(at(s, face, x, y)) for x in range(8) for y in range(8)) >= 14,
           "southern warrior: white paint missing")
    expect(all(clear(at(s, HEAD[f], 3, 3)) for f in ("top", "back")), "southern warrior: paint only, no helmet")
    for face_name in ("right", "front"):
        expect(is_white(at(s, ARM[face_name], 1, 8)) and is_gray(at(s, ARM[face_name], 3, 8)),
               "southern warrior: white circle on the gray bracer (%s) missing" % face_name)
        expect(is_white(at(s, LEG[face_name], 1, 6)) and is_gray(at(s, LEG[face_name], 3, 6)),
               "southern warrior: white circle on the gray greave (%s) missing" % face_name)

    # Foggy Swamp: giant leaf hat, bare chest beside a wooden guard, armbands, bare feet.
    f1 = load("foggy_swamp", 1)
    expect(all(is_green(at(f1, HAT["top"], x, y)) or (x, y) == (0, 7) for x in range(8) for y in range(8)),
           "foggy swamp: the giant leaf must cover the whole hat top")
    expect(all(is_green(at(f1, HAT[side], x, 0)) for side in SIDES for x in range(8)),
           "foggy swamp: the leaf must droop over the brim")
    expect(all(clear(at(f1, HEAD["front"], x, y)) for x in range(8) for y in range(8)), "foggy swamp: face bare")
    expect(all(clear(at(f1, BODY["front"], x, y)) for x in (0, 7) for y in range(1, 12)),
           "foggy swamp: the chest must be bare beside the guard")
    expect(all(is_wood(at(f1, BODY["front"], x, 3)) for x in range(2, 6)), "foggy swamp: wooden chest guard missing")
    expect(all(is_green(at(f1, ARM[side], 1, 2)) for side in SIDES), "foggy swamp: green armbands missing")
    expect(sum(is_wood(at(f1, ARM["front"], x, y)) for x in range(4) for y in range(6, 11)) >= 10,
           "foggy swamp: wooden arm guards missing")
    expect(all(clear(at(f1, LEG[side], x, y)) for side in SIDES for x in range(4) for y in (10, 11))
           and all(clear(at(f1, LEG["bottom"], x, y)) for x in range(4) for y in range(4)),
           "foggy swamp: the feet must be bare")
    expect(all(not clear(at(f1, LEG[side], x, 6)) for side in SIDES for x in range(4)), "foggy swamp: shin wrappings")
    f2 = load("foggy_swamp", 2)
    expect(all(clear(at(f2, LEG[side], x, 6)) for side in SIDES for x in range(4)),
           "foggy swamp: a loincloth, not trousers (thighs bare below the flap)")

    if failures:
        for f in failures:
            print("FAIL:", f)
        sys.exit(1)
    print("armor canon checks passed (%d sets)" % len(SETS))


if __name__ == "__main__":
    if "--check" in sys.argv:
        check()
    else:
        generate()
