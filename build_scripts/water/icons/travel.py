"""Travel kit icons: the water skin (Plan 2B Task 8)."""
from pixelart import *  # noqa: F401,F403


# --- the water skin ----------------------------------------------------------------------------
def water_skin(full):
    """Seal-leather water skin as Katara carries it: a soft teardrop pouch, gathered at a short
    neck under a blue Water Tribe tie, a cork stopper, and a shoulder cord. Full = plump, dark,
    wet sheen; empty = slack and pale, with a fold across the belly."""
    ic = Icon()
    cord = [(9, 3), (10, 2), (11, 2), (12, 2), (13, 3), (14, 4), (14, 5), (14, 6), (14, 7), (13, 8)]
    ic.line(cord, CORD, "cord")
    body = LEATHER_DARK if full else LEATHER
    if full:
        ic.ellipse(7.5, 7.6, 2.6, 2.2, body, "body")              # shoulder of the pouch
        ic.ellipse(7.6, 10.6, 5.3, 4.3, body, "body", rot=-0.15)  # round, heavy belly
    else:
        ic.ellipse(7.5, 8.2, 2.2, 1.9, body, "body", shade_strength=0.4)
        ic.ellipse(7.4, 11.4, 4.2, 3.4, body, "body", rot=-0.1, shade_strength=0.4)
    ic.rect(6, 4, 8, 5, LEATHER, "neck", vertical_shade=True)      # short gathered neck
    ic.rect(5, 5, 9, 5, SEA, "tie")                                 # blue tie
    ic.put(5, 5, NAVY, "tie")
    ic.put(9, 5, NAVY, "tie")
    ic.put(10, 6, SEA, "tie")
    ic.put(10, 7, NAVY, "tie")                                      # hanging tie end
    ic.rect(6, 2, 8, 3, CORK, "cork", vertical_shade=True)
    # Water Tribe crest painted on the belly: a white wave curling over a blue swell
    if full:
        wave_white = [(6, 10), (7, 9), (8, 9), (9, 10), (9, 11), (8, 11)]
        wave_blue = [(4, 12), (5, 11), (6, 12), (7, 12), (8, 12), (9, 12), (10, 12), (11, 11)]
    else:
        wave_white = [(6, 11), (7, 10), (8, 10), (9, 11), (8, 12)]
        wave_blue = [(5, 12), (6, 13), (7, 13), (8, 13), (9, 13), (10, 12)]
    for p in wave_white:
        ic.put(p[0], p[1], WHITE, "body")
    for p in wave_blue:
        ic.put(p[0], p[1], SEA, "body")
    if full:
        for p, k in (((4, 8), 0.75), ((4, 9), 0.5), ((5, 8), 0.45)):   # wet sheen
            ic.put(p[0], p[1], shade(LEATHER, k), "body")
    else:
        for p in [(4, 10), (5, 10), (10, 10), (11, 11)]:               # slack fold
            ic.put(p[0], p[1], shade(LEATHER, -0.45), "body")
    ic.outline()
    return ic.image()


ICONS = {
    "water_skin": lambda: water_skin(False),
    "water_skin_full": lambda: water_skin(True),
}


def check(images):
    def has(im, rgb):
        return any(im.getpixel((x, y))[:3] == rgb for x in range(16) for y in range(16))

    def opaque(im):
        return sum(1 for x in range(16) for y in range(16) if im.getpixel((x, y))[3] > 0)

    for name in ("water_skin", "water_skin_full"):
        assert has(images[name], SEA), name + " must carry the Water Tribe blue tie"
        assert has(images[name], WHITE), name + " must carry the white wave crest"
    assert opaque(images["water_skin_full"]) > opaque(images["water_skin"]) + 8, "full skin must be plumper"
