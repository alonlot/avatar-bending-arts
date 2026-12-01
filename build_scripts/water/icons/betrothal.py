"""Betrothal necklaces and armbands (Plan 2B Task 10, water spec 5 and 6).

Canon: a blue ribbon choker with a hand-carved, round pale blue-gray stone pendant (Kanna's necklace,
carved by Pakku). The armband (Akuudan and Tayagum's) is a blue cord band with a small carved stone.
Three fixed carved motifs (ruling B-11), each its own texture so they read apart at 16 px:

    tribe_insignia  a square-cut swirl (the Water Tribe spiral)        betrothal_necklace / _armband
    full_moon       a pale round moon disc in a carved ring, 2 craters  ..._full_moon
    ocean_wave      two stacked rolling waves                           ..._ocean_wave

The models (flat, with an avatarbending:motif override) are written by generate_betrothal_models.py.
"""
from pixelart import *  # noqa: F401,F403

STONE = (168, 188, 206)        # pale blue-gray carved stone
STONE_DARK = (96, 116, 142)
CARVE = (58, 78, 108)          # the cut of the carving
CARVE_LIP = (222, 234, 244)    # light catching the lower lip of a cut
MOON = (240, 246, 252)
MOON_CRATER = (170, 186, 206)
RIBBON = (44, 86, 160)
RIBBON_LIGHT = (96, 150, 222)
RIBBON_DARK = (22, 40, 90)
WAVE = (40, 96, 190)           # wave cut inlaid with sea blue (small armband stone)
WAVE_LIGHT = (120, 176, 236)
THREAD = (226, 236, 246)       # white stitching / bone bead

MOTIFS = ("tribe_insignia", "full_moon", "ocean_wave")

# 5x5 carving templates: '#' cut, 'o' bright inlay, 'c' crater, '.' bare stone
CARVINGS = {
    "tribe_insignia": ("#####",
                       "....#",
                       "###.#",
                       "#...#",
                       "#####"),
    "full_moon": (".###.",
                  "#ooo#",
                  "#oco#",
                  "#ooo#",
                  ".###."),
    "ocean_wave": (".##..",
                   "#..##",
                   ".....",
                   ".##..",
                   "#..##"),
}

DISC = (".xxxxx.",
        "xxxxxxx",
        "xxxxxxx",
        "xxxxxxx",
        "xxxxxxx",
        "xxxxxxx",
        ".xxxxx.")


def _stone(ic, x0, y0, rows, carving=None, cx=3.0, cy=3.0, strong=0.5):
    """Draw a stone from a template, shaded top-left, then carve a (5x5 or smaller) motif into it."""
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch != "x":
                continue
            # light from the top left: brighten the upper-left, darken the lower-right
            k = ((cx - i) * 0.5 + (cy - j) * 0.5) / max(cx, cy) * strong
            ic.put(x0 + i, y0 + j, shade(STONE, k), "stone")
    if carving:
        ox = x0 + (len(rows[0]) - len(carving[0])) // 2
        oy = y0 + (len(rows) - len(carving)) // 2
        for j, row in enumerate(carving):
            for i, ch in enumerate(row):
                if ch == "#":
                    ic.put(ox + i, oy + j, CARVE, "carve")
                elif ch == "o":
                    ic.put(ox + i, oy + j, MOON, "carve")
                elif ch == "c":
                    ic.put(ox + i, oy + j, MOON_CRATER, "carve")


def necklace(motif):
    """A navy-blue ribbon choker hanging in a U from two upper corners, a bone bead where it
    gathers, and a round carved stone pendant swinging below."""
    ic = Icon()
    left = [(1, 0), (1, 1), (2, 2), (2, 3), (3, 4), (4, 5), (5, 6)]
    right = [(14, 0), (14, 1), (13, 2), (13, 3), (12, 4), (11, 5), (10, 6)]
    for (x, y) in left:
        ic.put(x, y, RIBBON_LIGHT, "ribbon")
        ic.put(x + 1, y, RIBBON, "ribbon")
    for (x, y) in right:
        ic.put(x, y, RIBBON_DARK, "ribbon")
        ic.put(x - 1, y, RIBBON, "ribbon")
    ic.put(6, 6, RIBBON, "ribbon")
    ic.put(9, 6, RIBBON_DARK, "ribbon")
    ic.put(7, 7, THREAD, "bead")        # bone bead where the ribbon is gathered
    ic.put(8, 7, shade(THREAD, -0.25), "bead")
    _stone(ic, 4, 8, DISC, CARVINGS[motif])
    ic.outline()
    return ic.image()


def armband(motif):
    """A blue cord band seen at a slant (dark back arc, bright front arc, white lashing stitches),
    a small carved stone lashed to the front."""
    ic = Icon()
    cx, cy, rx, ry = 8.0, 7.6, 6.6, 4.4
    for y in range(16):
        for x in range(16):
            dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
            d = dx * dx + dy * dy
            inner = ((x + 0.5 - cx) / (rx - 2.4)) ** 2 + ((y + 0.5 - cy) / (ry - 2.0)) ** 2
            if d <= 1.0 and inner > 1.0:
                back = y + 0.5 < cy - 0.5
                lit = (x + 0.5 - cx) + (y + 0.5 - cy) < -1.5
                ic.put(x, y, RIBBON_DARK if back else (RIBBON_LIGHT if lit else RIBBON), "band")
    for (x, y) in ((3, 8), (13, 8)):
        if (x, y) in ic.px:
            ic.put(x, y, THREAD, "stitch")
    stone = (".xxx.",
             "xxxxx",
             "xxxxx",
             "xxxxx",
             ".xxx.")
    _stone(ic, 6, 9, stone, None, cx=2.0, cy=2.0, strong=0.6)
    small = {
        "tribe_insignia": ((7, 10, CARVE), (8, 10, CARVE), (9, 10, CARVE), (7, 11, CARVE), (9, 11, CARVE),
                           (7, 12, CARVE)),
        "full_moon": ((7, 10, MOON), (8, 10, MOON), (9, 10, MOON), (7, 11, MOON), (8, 11, MOON_CRATER),
                      (9, 11, MOON), (7, 12, MOON), (8, 12, MOON), (9, 12, MOON)),
        "ocean_wave": ((8, 10, WAVE), (7, 11, WAVE), (9, 11, WAVE), (8, 12, WAVE_LIGHT)),
    }
    for (x, y, c) in small[motif]:
        ic.put(x, y, c, "carve")
    ic.put(5, 11, THREAD, "stitch")       # lashing either side of the stone
    ic.put(11, 11, THREAD, "stitch")
    ic.outline()
    return ic.image()


def _name(base, motif):
    return base if motif == "tribe_insignia" else base + "_" + motif


ICONS = {}
for _m in MOTIFS:
    ICONS[_name("betrothal_necklace", _m)] = (lambda m=_m: necklace(m))
    ICONS[_name("betrothal_armband", _m)] = (lambda m=_m: armband(m))


def check(images):
    names = [n for n in images if n.startswith("betrothal_")]
    assert len(names) == 6, names
    for base in ("betrothal_necklace", "betrothal_armband"):
        seen = {}
        for m in MOTIFS:
            im = images[_name(base, m)]
            px = [im.getpixel((x, y)) for y in range(16) for x in range(16)]
            assert any(p[:3] in (RIBBON, RIBBON_LIGHT) for p in px), base + " needs a blue ribbon"
            assert any(p[:3] == THREAD for p in px), base + " needs white stitching or a bead"
            assert m == "full_moon" or any(p[:3] in (CARVE, WAVE) for p in px), base + " " + m + " needs a carved cut"
            if m == "full_moon":
                assert any(p[:3] == MOON for p in px), "the moon motif needs its pale inlay"
            seen[m] = tuple(px)
        assert len(set(seen.values())) == 3, base + ": the three motifs must be visibly different"
    n = images["betrothal_necklace"]
    assert n.getpixel((4, 8))[:3] != STONE and n.getpixel((7, 11))[3] > 0, "pendant must be round and centred under the choker"
