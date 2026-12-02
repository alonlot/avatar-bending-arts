"""Travel kit icons (Plan 2B Task 8): the water skin, the Water Tribe foods (sea prunes, seaweed
bread, seaweed noodles, seaweed cookies) and the Foggy Swamp skiff."""
from pixelart import *  # noqa: F401,F403


# --- the water skin ----------------------------------------------------------------------------
def water_skin(full):
    """Seal-leather water skin as the tribe carries it: a soft, rounded brown pouch (wider at the
    bottom) with a darker stitched seam down one side, a short neck cinched by a blue cord, a small
    cork stopper and a strap that loops away from the neck. Full = plump, dark, wet sheen; empty =
    slack and pale, with a fold across the belly."""
    ic = Icon()
    strap = [(10, 6), (11, 5), (12, 4), (13, 3), (14, 2), (15, 1), (10, 7), (11, 6), (12, 5), (13, 4), (14, 3), (15, 2)]
    ic.line(strap, CORD, "strap")
    body = LEATHER_DARK if full else LEATHER
    if full:
        ic.ellipse(7.5, 7.6, 3.0, 2.6, body, "body")               # soft shoulder of the pouch
        ic.ellipse(7.5, 10.6, 5.7, 4.7, body, "body", rot=-0.08)   # round, heavy belly
    else:
        ic.ellipse(7.5, 8.2, 2.6, 2.2, body, "body", shade_strength=0.4)
        ic.ellipse(7.5, 11.3, 4.8, 3.7, body, "body", rot=-0.08, shade_strength=0.4)
    ic.rect(5, 4, 9, 5, shade(LEATHER, 0.1), "neck", vertical_shade=True)   # gathered leather flaring above the cord
    ic.put(5, 4, LEATHER_DARK, "neck")
    ic.put(9, 4, LEATHER_DARK, "neck")
    for x in range(6, 9):                                            # cord cinched round the narrow neck
        ic.put(x, 6, SEA, "tie")
    ic.put(5, 6, NAVY, "tie")
    ic.put(9, 6, NAVY, "tie")
    ic.put(9, 7, SEA, "tie")                                         # hanging cord end
    ic.put(9, 8, NAVY, "tie")
    ic.rect(6, 2, 8, 3, CORK, "cork", vertical_shade=True)           # stopper
    ic.put(6, 2, shade(CORK, 0.5), "cork")
    # the seam: a darker stitched line round the right edge of the belly
    body_px = [q for q in ic.px if ic.layer[q] == "body"]
    seam_dark = shade(LEATHER_DARK, -0.35)
    n = 0
    for y in range(8, 15):
        xs = [x for (x, yy) in body_px if yy == y]
        if not xs:
            continue
        x = max(xs) - 1
        ic.put(x, y, seam_dark if n % 2 == 0 else shade(body, 0.25), "body")
        n += 1
    if full:
        for p, k in (((4, 9), 0.75), ((4, 10), 0.5), ((5, 9), 0.45)):   # wet sheen
            ic.put(p[0], p[1], shade(LEATHER, k), "body")
    else:
        for p in [(4, 11), (5, 11), (6, 12), (9, 11), (10, 12)]:         # slack fold
            ic.put(p[0], p[1], shade(LEATHER, -0.45), "body")
    ic.outline()
    return ic.image()


# 32x32 atlas for the 3D pouch (models/item/water_skin*.json, written by generate_water_skin_models.py)
SKIN_REGIONS = {
    "side": (0, 0, 8, 8),     # leather panel
    "seam": (8, 0, 6, 6),     # the stitched side seam
    "top": (16, 0, 6, 6),     # darker leather for the top and underside
    "cork": (0, 8, 4, 4),
    "cord": (8, 8, 4, 1),     # blue cord
    "strap": (8, 10, 4, 1),   # brown strap
}
SKIN_ATLAS = 32


def water_skin_model():
    im = Image.new("RGBA", (SKIN_ATLAS, SKIN_ATLAS), (0, 0, 0, 0))

    def fill(region, fn):
        x, y, w, h = SKIN_REGIONS[region]
        for j in range(h):
            for i in range(w):
                im.putpixel((x + i, y + j), tuple(fn(i, j, w, h)) + (255,))

    def panel(i, j, w, h):
        k = 0.22 - 0.45 * (i / max(1, w - 1)) - 0.25 * (j / max(1, h - 1))
        c = shade(LEATHER, k)
        if (i * 5 + j * 3) % 9 == 0:
            c = shade(c, -0.12)                                    # grain
        if i == 1 and j in (1, 2):
            c = shade(LEATHER, 0.55)                               # sheen
        return c

    def seam(i, j, w, h):
        c = shade(LEATHER, -0.1 - 0.25 * (j / max(1, h - 1)))
        if i in (w // 2 - 1, w // 2):
            c = shade(LEATHER_DARK, -0.35) if j % 2 == 0 else shade(LEATHER, 0.3)   # stitches
        return c

    fill("side", panel)
    fill("seam", seam)
    fill("top", lambda i, j, w, h: shade(LEATHER_DARK, 0.05 - 0.2 * (i / max(1, w - 1))))
    fill("cork", lambda i, j, w, h: shade(CORK, 0.3 - 0.6 * (i / max(1, w - 1)) + (-0.18 if (i + j) % 3 == 0 else 0)))
    fill("cord", lambda i, j, w, h: NAVY if i % 2 else SEA)
    fill("strap", lambda i, j, w, h: shade(CORD, 0.1 if i % 2 else -0.1))
    return im


# --- Water Tribe foods (water spec 5) ---------------------------------------------------------
PRUNE = (98, 44, 108)          # sea prunes: deep purple, wrinkled, glossy
PRUNE_DARK = (54, 22, 64)
PRUNE_WRINKLE = (36, 12, 44)
PRUNE_GLOSS = (196, 150, 210)
BONE = (230, 218, 186)          # carved bone / whale-tooth ivory
BONE_SHADE = (178, 160, 120)
CRUST = (178, 116, 56)          # seaweed bread: baked crust
CRUST_TOP = (214, 160, 88)
CRUST_SCORE = (120, 70, 30)
DOUGH = (236, 214, 160)         # cookies: pale shortbread
DOUGH_RIM = (178, 126, 64)
KELP = (46, 112, 58)            # seaweed flecks and noodles
KELP_DARK = (26, 70, 38)
NOODLE = (122, 130, 66)         # green-brown seaweed noodles
NOODLE_LIGHT = (176, 180, 104)
WOOD = (132, 86, 48)            # carved driftwood bowl
WOOD_DARK = (86, 52, 28)
SWAMP_WOOD = (98, 74, 46)       # Foggy Swamp skiff: dark wet bark-brown planks
SWAMP_WOOD_LIGHT = (140, 110, 70)
SWAMP_WOOD_DARK = (50, 36, 24)
MOSS = (96, 140, 52)
VINE = (58, 104, 40)
POLE = (176, 166, 96)


def sea_prunes():
    """A small carved-bone dish heaped with wrinkled purple sea prunes (the tribe's favorite):
    six separate prunes in a pyramid, each with a dark crease and a glossy highlight."""
    ic = Icon()
    ic.ellipse(8.0, 12.4, 7.2, 2.5, BONE, "dish", shade_strength=0.45)       # dish rim, seen from above
    ic.ellipse(8.0, 12.0, 5.6, 1.5, BONE_SHADE, "dish", shade_strength=0.3)  # the hollow
    ic.rect(6, 14, 9, 14, BONE_SHADE, "dish")                                 # foot
    prunes = [(4.2, 10.4), (8.0, 10.8), (11.8, 10.4), (6.1, 7.2), (9.9, 7.2), (8.0, 4.4)]
    for i, (cx, cy) in enumerate(prunes):
        ic.ellipse(cx, cy, 2.4, 2.0, PRUNE, "prune%d" % i, shade_strength=0.8)
    # where one prune meets another: a dark crease, so each reads on its own
    for (x, y), sid in list(ic.layer.items()):
        if not sid.startswith("prune"):
            continue
        for q in ((x + 1, y), (x, y + 1)):
            other = ic.layer.get(q)
            if other and other.startswith("prune") and other != sid:
                ic.put(q[0], q[1], PRUNE_WRINKLE, "crease")
    for (cx, cy) in prunes:                                                   # wrinkle + gloss
        x, y = int(cx), int(cy)
        ic.put(x, y, PRUNE_DARK, "crease")
        ic.put(x + 1, y - 1, PRUNE_DARK, "crease")
        ic.put(x - 1, y - 1, PRUNE_GLOSS, "gloss")
    ic.outline()
    return ic.image()


def seaweed_bread():
    """A round flat loaf: dark baked side, golden domed top scored with a Water Tribe wave, green
    seaweed flecks baked through."""
    ic = Icon()
    ic.ellipse(8.0, 10.0, 7.2, 4.6, CRUST, "loaf", shade_strength=0.5)        # side of the loaf
    ic.ellipse(7.8, 8.4, 6.6, 4.0, CRUST_TOP, "loaf", shade_strength=0.55)    # domed top
    for (x, y) in [(3, 8), (4, 7), (5, 7), (6, 8), (7, 8), (8, 7), (9, 7), (10, 8), (11, 8), (12, 7)]:
        ic.put(x, y, CRUST_SCORE, "score")                                    # the wave score
    for (x, y) in [(4, 10), (6, 5), (9, 10), (11, 5), (12, 10), (7, 11), (2, 9), (10, 12), (5, 12), (13, 9)]:
        ic.put(x, y, KELP_DARK if (x + y) % 2 else KELP, "fleck")
    for (x, y) in [(4, 5), (5, 5), (3, 6)]:
        ic.put(x, y, shade(CRUST_TOP, 0.6), "shine")
    ic.outline()
    return ic.image()


def seaweed_noodles():
    """A carved driftwood bowl with a Water Tribe blue band, heaped with green-brown seaweed
    noodles, a pair of bone chopsticks standing in them."""
    ic = Icon()
    # bone chopsticks (drawn first, the noodles cover their feet)
    for (x, y) in [(10, 1), (10, 2), (9, 3), (9, 4), (9, 5), (8, 6), (13, 2), (12, 3), (12, 4), (11, 5), (11, 6)]:
        ic.put(x, y, BONE if y < 4 else BONE_SHADE, "sticks")
    # bowl body: the lower half of an ellipse below the rim
    for y in range(8, 15):
        for x in range(16):
            dx, dy = (x + 0.5 - 8.0) / 7.2, (y + 0.5 - 8.2) / 6.4
            if dx * dx + dy * dy <= 1.0:
                k = 0.3 - 0.5 * (x / 15.0) - 0.2 * ((y - 8) / 6.0)
                ic.put(x, y, shade(WOOD, k), "bowl")
    for x in range(2, 14):                                                    # blue painted band
        ic.put(x, 11, shade(SEA, 0.2 - 0.5 * x / 15.0), "bowl")
    for x in (4, 8, 12):
        ic.put(x, 11, WHITE, "bowl")                                          # white wave dots
    ic.rect(6, 15, 9, 15, WOOD_DARK, "bowl")                                  # foot ring
    # rim and the noodle heap
    for x in range(1, 15):
        ic.put(x, 8, shade(WOOD, 0.35), "rim")
    ic.ellipse(8.0, 7.2, 6.0, 2.6, NOODLE, "noodles", shade_strength=0.5)
    for (x, y) in [(3, 7), (4, 6), (5, 7), (6, 6), (7, 7), (8, 6), (10, 7), (11, 6), (12, 7),
                   (4, 8), (6, 8), (9, 8), (11, 8), (5, 5), (7, 5), (10, 5)]:
        ic.put(x, y, NOODLE_LIGHT if (x + y) % 2 else KELP, "strand")
    for (x, y) in [(9, 6), (8, 5)]:
        ic.put(x, y, BONE_SHADE, "sticks")                                     # sticks rising out
    ic.outline()
    return ic.image()


def seaweed_cookies():
    """Three small pale round cookies, two side by side and one leaning on them, each with a
    baked golden rim and dark green seaweed bits."""
    ic = Icon()
    cookies = [(4.6, 11.0), (11.4, 11.0), (8.0, 6.0)]
    bits = [[(3, 10), (5, 12), (5, 9)], [(10, 10), (12, 12), (12, 9)], [(7, 5), (9, 7), (9, 4), (6, 7)]]
    for i, (cx, cy) in enumerate(cookies):
        ic.ellipse(cx, cy, 3.9, 3.6, DOUGH_RIM, "c%d" % i, shade_strength=0.5)
        ic.ellipse(cx - 0.2, cy - 0.2, 2.8, 2.5, DOUGH, "c%d" % i, shade_strength=0.45)
        for (x, y) in bits[i]:
            ic.put(x, y, KELP_DARK if (x + y) % 2 else KELP, "c%d" % i)
    for (x, y), sid in list(ic.layer.items()):          # dark seam where the top cookie lies on the others
        if sid != "c2":
            continue
        for q in ((x + 1, y), (x, y + 1), (x - 1, y)):
            if ic.layer.get(q) in ("c0", "c1"):
                ic.put(q[0], q[1], (30, 22, 18), "seam")
    ic.outline()
    return ic.image()


# --- the Foggy Swamp skiff ---------------------------------------------------------------------
def swamp_skiff():
    """Side view of a flat-bottomed swamp skiff: a long low hull of dark wet planks with pointed,
    upswept ends, vine lashings and moss along the gunwale, and a bamboo punting pole laid across it."""
    ic = Icon()
    tops = {0: 6, 1: 7, 2: 7, 13: 7, 14: 6, 15: 5}
    bottoms = {0: 7, 1: 9, 2: 11, 13: 11, 14: 9, 15: 6}
    for x in range(16):
        top, bottom = tops.get(x, 8), bottoms.get(x, 12)
        for y in range(top, bottom + 1):
            if y == top:
                rgb = SWAMP_WOOD_LIGHT                    # gunwale edge, lit
            elif y == bottom:
                rgb = SWAMP_WOOD_DARK                     # wet flat bottom
            elif y == 10:
                rgb = shade(SWAMP_WOOD, -0.35)            # plank seam
            else:
                rgb = SWAMP_WOOD
            ic.put(x, y, shade(rgb, 0.12 - 0.24 * x / 15.0), "hull")
    for x in (5, 10):                                  # vine lashings round the hull
        for y in range(8, 13):
            ic.put(x, y, VINE if y % 2 else shade(VINE, 0.3), "vine")
    ic.put(6, 11, MOSS, "vine")                         # leaves on the lashings
    ic.put(11, 9, MOSS, "vine")
    for (x, y) in [(2, 7), (3, 8), (7, 8), (8, 8), (12, 8), (13, 7)]:   # moss on the gunwale
        ic.put(x, y, MOSS, "moss")
    ic.put(8, 9, shade(MOSS, -0.2), "moss")            # moss trailing down the planks
    ic.put(3, 9, shade(MOSS, -0.2), "moss")
    ic.put(13, 8, shade(MOSS, -0.2), "moss")
    for i, x in enumerate(range(1, 16)):                # punting pole across the deck
        y = 4 + i * 3 // 7
        if y < 7:
            ic.put(x, y, shade(POLE, 0.3 - 0.04 * i), "pole")
    ic.put(5, 5, shade(POLE, -0.4), "pole")             # bamboo nodes
    ic.put(10, 6, shade(POLE, -0.4), "pole")
    ic.outline()
    return ic.image()


ICONS = {
    "water_skin": lambda: water_skin(False),
    "water_skin_full": lambda: water_skin(True),
    "water_skin_model": water_skin_model,
    "sea_prunes": sea_prunes,
    "seaweed_bread": seaweed_bread,
    "seaweed_noodles": seaweed_noodles,
    "seaweed_cookies": seaweed_cookies,
    "swamp_skiff": swamp_skiff,
}


def check(images):
    def has(im, rgb):
        return any(im.getpixel((x, y))[:3] == rgb for x in range(16) for y in range(16))

    def opaque(im):
        return sum(1 for x in range(16) for y in range(16) if im.getpixel((x, y))[3] > 0)

    for name in ("water_skin", "water_skin_full"):
        assert has(images[name], SEA), name + " must carry the Water Tribe blue cord"
        assert any(images[name].getpixel((x, y))[:3] == shade(CORK, 0.5) for x in range(16) for y in range(16)), \
            name + " must show its cork stopper"
    assert opaque(images["water_skin_full"]) > opaque(images["water_skin"]) + 8, "full skin must be plumper"

    def count(im, rgb):
        return sum(1 for x in range(16) for y in range(16) if im.getpixel((x, y))[:3] == rgb)

    def purples(im):
        return sum(1 for x in range(16) for y in range(16)
                   if im.getpixel((x, y))[3] and im.getpixel((x, y))[2] > im.getpixel((x, y))[1] + 30
                   and im.getpixel((x, y))[0] > im.getpixel((x, y))[1] + 20)

    assert purples(images["sea_prunes"]) >= 30, "sea prunes must read as a heap of purple prunes"
    assert count(images["sea_prunes"], PRUNE_WRINKLE) >= 8, "sea prunes are wrinkled"
    assert count(images["seaweed_bread"], CRUST_SCORE) >= 8, "the loaf carries its wave score"
    for food in ("seaweed_bread", "seaweed_cookies"):
        greens = count(images[food], KELP) + count(images[food], KELP_DARK)
        assert greens >= 6, food + " must show green seaweed bits"
    band = [images["seaweed_noodles"].getpixel((x, 11)) for x in range(16)]
    assert sum(1 for c in band if c[3] and c[2] > c[0] + 60) >= 6, "the bowl carries a Water Tribe blue band"
    assert has(images["seaweed_noodles"], BONE), "bone chopsticks"
    assert count(images["swamp_skiff"], MOSS) >= 5, "the skiff carries moss"
    assert count(images["swamp_skiff"], VINE) >= 4, "the skiff is lashed with vines"
