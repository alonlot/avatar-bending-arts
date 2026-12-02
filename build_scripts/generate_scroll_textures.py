#!/usr/bin/env python3
"""Generate every scroll_*.png item icon (16x16 RGBA) from one shared rolled-scroll base.

Shared base: parchment sheet between two rods with knob ends, a few ink marks, and an element
emblem. Rods are dark wood, or gold for master-tier scrolls. Deterministic; run from anywhere:
    python3 build_scripts/generate_scroll_textures.py

Table source: ElementScrolls.java (earth/air, Element + MasteryTier), FireItems.java and
FireScrollGameTests.SCROLLS (fire tiers; fire_fists is registered in ModItems), and
WaterAbilityIds.FAMILIES (water tiers). MASTER is the top MasteryTier.
"""
import os
import zlib
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                   "src/main/resources/assets/avatarbending/textures/item")

N, A, M = "novice", "adept", "master"
SCROLLS = {
    # water (WaterAbilityIds.FAMILIES)
    "stream_the_water": ("water", N), "water_bullet": ("water", N), "water_whip": ("water", N),
    "water_shield": ("water", N), "ice_claws": ("water", N),
    "water_cloak": ("water", A), "ice_spear": ("water", A), "ice_prison": ("water", A),
    "ice_sled": ("water", A), "ice_breath": ("water", A), "water_spout": ("water", A),
    "water_rings": ("water", A),
    "phase_change": ("water", M), "healing": ("water", M), "plantbending": ("water", M),
    # earth (ElementScrolls)
    "earth_fists": ("earth", N), "rock_column": ("earth", N), "earth_wall": ("earth", N),
    "earth_gauntlet": ("earth", N), "earthquake_stomp": ("earth", N),
    "slab_shackles": ("earth", A), "mire": ("earth", A), "earth_wave": ("earth", A),
    "rock_gloves": ("earth", A), "dust_cloud": ("earth", A), "sand_spout": ("earth", A),
    "seismic_sense": ("earth", M), "metalbending": ("earth", M), "lavabending": ("earth", M),
    "earth_armor": ("earth", M),
    # air (ElementScrolls)
    "air_blast": ("air", N), "air_ball": ("air", N), "air_shield": ("air", N),
    "air_swipe": ("air", N), "air_pull": ("air", N),
    "wind_run": ("air", A), "air_bomb": ("air", A), "breath_of_wind": ("air", A),
    "directed_funnel": ("air", A), "aircupressure": ("air", A), "air_scooter": ("air", A),
    "air_spout": ("air", A), "tornado": ("air", A), "air_blades": ("air", A),
    "concussive_wake": ("air", A), "spiritual_projection": ("air", A),
    "yangchen_suffocation": ("air", M),
    # fire (FireItems / FireScrollGameTests.SCROLLS; fire_fists lives in ModItems)
    "fire_fists": ("fire", N), "fire_stream": ("fire", N), "fireball_barrage": ("fire", N),
    "flame_knives": ("fire", N), "blazing_ring": ("fire", N),
    "fire_whip": ("fire", A), "fire_blade": ("fire", A), "flame_shield": ("fire", A),
    "leg_forms": ("fire", A), "flame_charge": ("fire", A),
    "fire_breathing": ("fire", M), "jet_propulsion": ("fire", M), "lightning": ("fire", M),
}

OUTLINE = (38, 24, 16, 255)
PARCH = (240, 224, 178, 255)
PARCH_SHADE = (208, 182, 132, 255)
INK = (96, 64, 40, 255)
WOOD = [(150, 98, 52, 255), (108, 68, 34, 255), (74, 44, 22, 255)]    # hi, mid, shade
GOLD = [(255, 244, 150, 255), (252, 200, 40, 255), (186, 124, 10, 255)]
EMBLEM_COL = {
    "water": ((36, 112, 232, 255), (20, 60, 150, 255)),
    "earth": ((52, 150, 44, 255), (28, 88, 28, 255)),
    "fire": ((236, 44, 24, 255), (150, 20, 14, 255)),
    "air": ((250, 150, 10, 255), (176, 84, 4, 255)),
}
# 5x5 glyphs: '#' main colour, '+' darker accent
GLYPH = {
    "water": ["..#..",
              ".###.",
              "##+##",
              "#####",
              ".###."],
    "earth": ["#####",
              "#...#",
              "#.+.#",
              "#...#",
              "#####"],
    "fire":  ["..#..",
              "#.#.#",
              "#####",
              "#####",
              ".###."],
    "air":   ["#####",
              "....#",
              ".##.#",
              ".#+.#",
              ".####"],
}


def build(name, element, tier):
    rod = GOLD if tier == M else WOOD
    img = [[None] * 16 for _ in range(16)]

    def put(x, y, c):
        img[y][x] = c

    def rect(x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                put(x, y, c)

    # sheet
    rect(3, 4, 12, 11, PARCH)
    rect(3, 11, 12, 11, PARCH_SHADE)       # curl shadow above bottom rod
    rect(3, 4, 3, 10, PARCH_SHADE)         # left fold
    # rods (top y=2..3, bottom y=12..13) with taller knob ends
    for y0 in (2, 12):
        rect(2, y0, 13, y0, rod[0])
        rect(2, y0 + 1, 13, y0 + 1, rod[1])
        for x in (1, 14):
            rect(x, y0 - 1, x, y0 + 2, rod[1])
            put(x, y0 - 1, rod[0])
            put(x, y0 + 2, rod[2])
    # ribbon tie in element colour across the middle of the bottom rod
    main, dark = EMBLEM_COL[element]
    rect(7, 12, 8, 13, main)
    put(7, 13, dark); put(8, 13, dark)
    # ink marks (vary a little per ability, deterministic)
    h = zlib.crc32(name.encode())
    for i, y in enumerate((5, 7, 9)):
        if (h >> i) & 1:
            put(4, y, INK); put(5, y, INK)
        else:
            put(4, y, INK)
        if (h >> (i + 3)) & 1:
            put(11, y + 1, INK)
        else:
            put(10, y + 1, INK); put(11, y + 1, INK)
    # emblem (5x5, centred) over the ink area; wipe parchment behind it first
    ex, ey = 6, 5
    rect(ex - 1, ey - 1, ex + 5, ey + 5, PARCH)
    for gy, row in enumerate(GLYPH[element]):
        for gx, ch in enumerate(row):
            if ch == "#":
                put(ex + gx, ey + gy, main)
            elif ch == "+":
                put(ex + gx, ey + gy, dark)
    # outline
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = out.load()
    for y in range(16):
        for x in range(16):
            if img[y][x] is not None:
                px[x, y] = img[y][x]
    for y in range(16):
        for x in range(16):
            if img[y][x] is None:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and img[ny][nx] is not None:
                        px[x, y] = OUTLINE
                        break
    return out


def main():
    for name, (element, tier) in SCROLLS.items():
        build(name, element, tier).save(os.path.join(OUT, f"scroll_{name}.png"))
    print(f"wrote {len(SCROLLS)} scroll textures")


if __name__ == "__main__":
    main()
