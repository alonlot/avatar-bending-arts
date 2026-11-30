"""16x16 item textures for the 14 earthbending scrolls (Plan 3C).

    python build_scripts/earth/generate_earth_scroll_textures.py

Writes src/main/resources/assets/avatarbending/textures/item/scroll_<family>.png.

Same rolled-parchment silhouette as build_scripts/generate_scroll_fire_fists_texture.py (Plan 1A),
so every element's scrolls read as one family. The band colour encodes tier, and the colours are
the earth spec's own rank code for roof tiles (spec 4): dark green at the bottom (Novice),
vibrant green in the middle (Adept), yellow at the top (Master).
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'item')

TRANSPARENT = (0, 0, 0, 0)
PARCHMENT = (0xD8, 0xC9, 0xA3, 255)
PARCHMENT_SHADE = (0xC4, 0xB3, 0x88, 255)
OUTLINE = (0x5A, 0x4A, 0x2E, 255)
BAND = {
    'novice': (0x3B, 0x55, 0x2A, 255),   # dark green
    'adept': (0x4E, 0xA0, 0x3C, 255),    # vibrant green
    'master': (0xE0, 0xB8, 0x3A, 255),   # yellow
}

# Family ids are FIXED by .superpowers/sdd/phase-3/interfaces.md (Plan 3B produces the abilities).
FAMILIES = {
    'earth_fists': 'novice', 'rock_column': 'novice', 'earth_wall': 'novice',
    'earth_gauntlet': 'novice', 'earthquake_stomp': 'novice',
    'slab_shackles': 'adept', 'mire': 'adept', 'earth_wave': 'adept', 'rock_gloves': 'adept',
    'dust_cloud': 'adept', 'sand_spout': 'adept',
    'seismic_sense': 'master', 'metalbending': 'master', 'earth_armor': 'master',
}


def scroll(band):
    img = Image.new('RGBA', (16, 16), TRANSPARENT)
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = x - y
            if d < -2 or d > 2:
                continue
            if (x < 2 and y < 2) or (x > 13 and y > 13):
                continue
            if d in (-2, 2):
                color = OUTLINE
            else:
                color = PARCHMENT_SHADE if d == -1 else PARCHMENT
            if 13 <= x + y <= 16 and d not in (-2, 2):
                color = band
            px[x, y] = color
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    for family, tier in FAMILIES.items():
        scroll(BAND[tier]).save(os.path.join(OUT, 'scroll_%s.png' % family))
    print('wrote %d scroll textures to %s' % (len(FAMILIES), OUT))


if __name__ == '__main__':
    main()
