"""Vial of Spirit Oasis water (Plan 2B Task 9): a small round glass vial with a cork, filled with
softly glowing silver-blue spirit water, with a bright sparkle."""
from pixelart import *  # noqa: F401,F403

GLASS = (206, 226, 240)
GLASS_DARK = (128, 156, 184)
SPIRIT = (104, 176, 240)
SPIRIT_DEEP = (56, 108, 196)
SPIRIT_GLOW = (226, 246, 255)
OUTLINE = (24, 34, 64)


def spirit_oasis_vial():
    ic = Icon()
    # glass body: a round flask, fuller at the bottom
    ic.ellipse(7.8, 10.6, 4.9, 4.6, GLASS, "glass", shade_strength=0.5)
    ic.rect(6, 4, 9, 7, GLASS, "neck", vertical_shade=True)       # neck
    # spirit water filling the flask (a gentle meniscus at row 8)
    for y in range(8, 15):
        for x in range(16):
            if (x, y) in ic.px and ic.layer[(x, y)] == "glass":
                # inset by one pixel so a glass rim shows around the water
                if all((x + dx, y + dy) in ic.px for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))) and y > 8:
                    t = (x - 4) / 8.0 + (y - 8) / 12.0
                    ic.put(x, y, shade(SPIRIT, 0.4 - 0.7 * t), "water")
    # a glowing core and the light from the top left
    for p in [(6, 10), (7, 10), (6, 11), (7, 9)]:
        if p in ic.px and ic.layer[p] == "water":
            ic.put(p[0], p[1], SPIRIT_GLOW, "water")
    for p in [(10, 13), (9, 14), (11, 12)]:
        if p in ic.px and ic.layer[p] == "water":
            ic.put(p[0], p[1], SPIRIT_DEEP, "water")
    ic.put(5, 9, (255, 255, 255), "glass")                       # glass highlight
    ic.put(5, 10, (255, 255, 255), "glass")
    # cork
    ic.rect(6, 2, 9, 3, CORK, "cork", vertical_shade=True)
    ic.put(7, 2, shade(CORK, -0.4), "cork")
    ic.put(8, 3, shade(CORK, -0.4), "cork")
    ic.rect(5, 4, 5, 4, GLASS_DARK, "lip")                       # flared lip
    ic.rect(10, 4, 10, 4, GLASS_DARK, "lip")
    ic.outline(OUTLINE)
    # sparkle above-right (spirit light), drawn after the outline so it stays bright
    for (x, y, c) in [(12, 3, SPIRIT_GLOW), (11, 3, SPIRIT), (13, 3, SPIRIT), (12, 2, SPIRIT), (12, 4, SPIRIT),
                      (2, 6, SPIRIT_GLOW), (14, 8, SPIRIT)]:
        ic.put(x, y, c, "spark")
    return ic.image()


ICONS = {"spirit_oasis_vial": spirit_oasis_vial}


def check(images):
    im = images["spirit_oasis_vial"]
    assert im.size == (16, 16)
    cols = [im.getpixel((x, y)) for x in range(16) for y in range(16) if im.getpixel((x, y))[3]]
    blue = [c for c in cols if c[2] > c[0] + 25 and c[2] > 190]
    corkish = [c for c in cols if c[0] > c[2] + 40 and c[0] > 150]
    assert len(blue) >= 25, "the vial must read as filled with silver-blue spirit water"
    assert len(corkish) >= 4, "the vial needs a visible cork"
    assert im.getpixel((7, 2))[3] and im.getpixel((8, 3))[3], "cork pixels are opaque"
