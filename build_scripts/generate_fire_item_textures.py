"""Pillow textures for Fire Nation items. Extended in later tasks as more items are added.

    python build_scripts/generate_fire_item_textures.py
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'textures', 'item')

GOLD = (232, 185, 35, 255)
GOLD_DARK = (168, 128, 18, 255)
EMBER = (216, 68, 30, 255)
EMBER_DARK = (150, 40, 14, 255)
RED = (168, 32, 28, 255)
BLACK = (26, 22, 20, 255)
PARCHMENT = (216, 201, 163, 255)


def sunstone():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(8, 1), (14, 6), (11, 15), (5, 15), (2, 6)], fill=EMBER, outline=GOLD)
    d.polygon([(8, 4), (11, 7), (9, 12), (7, 12), (5, 7)], fill=GOLD)
    img.save(os.path.join(OUT, 'sunstone.png'))


def eternal_flame():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([4, 9, 12, 14], fill=GOLD_DARK)
    d.polygon([(8, 1), (12, 8), (10, 11), (6, 11), (4, 8)], fill=EMBER)
    d.polygon([(8, 4), (10, 8), (9, 10), (7, 10), (6, 8)], fill=(255, 210, 120, 255))
    img.save(os.path.join(OUT, 'eternal_flame.png'))


def fire_lord_portrait():
    img = Image.new('RGBA', (16, 16), PARCHMENT)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=GOLD, width=1)
    # Fix round 1: bust moved down and the crown drawn inside the 1-px frame so it is visible.
    bust = (60, 30, 26, 255)
    d.ellipse([5, 5, 9, 9], fill=bust)                      # head
    d.rectangle([3, 10, 11, 14], fill=bust)                 # shoulders
    d.line([(3, 4), (11, 4)], fill=GOLD)                    # crown band
    for x in (3, 5, 9, 11):                                 # five prongs, centre one taller
        d.point((x, 3), fill=GOLD)
    d.line([(7, 2), (7, 3)], fill=GOLD)
    img.save(os.path.join(OUT, 'fire_lord_portrait.png'))


# Plan 1E Task 8: scroll textures. Tier is encoded as a colour band so a Master scroll is visibly
# different from a Novice one before reading its tooltip. Canon gives no scroll appearance, so this
# is this mod's own convention, applied consistently. (scroll_fire_fists.png is the 1A placeholder,
# written by generate_scroll_fire_fists_texture.py, and is not touched here.)
TIER_BAND = {
    'novice': (168, 32, 28, 255),   # RED, reused from the 1A placeholder
    'adept': (60, 24, 90, 255),     # deep violet
    'master': GOLD,
}

SCROLLS = {
    'fire_stream': 'novice', 'fireball_barrage': 'novice', 'flame_knives': 'novice',
    'blazing_ring': 'novice',
    'fire_whip': 'adept', 'fire_blade': 'adept', 'flame_shield': 'adept',
    'leg_forms': 'adept', 'flame_charge': 'adept',
    'fire_breathing': 'master', 'jet_propulsion': 'master', 'lightning': 'master',
}


def scroll(name, tier):
    img = Image.new('RGBA', (16, 16), PARCHMENT)
    d = ImageDraw.Draw(img)
    band = TIER_BAND[tier]
    d.rectangle([0, 6, 15, 9], fill=band)
    d.rectangle([1, 0, 14, 2], fill=GOLD_DARK)
    d.rectangle([1, 13, 14, 15], fill=GOLD_DARK)
    img.save(os.path.join(OUT, 'scroll_' + name + '.png'))


def main():
    os.makedirs(OUT, exist_ok=True)
    sunstone()
    eternal_flame()
    fire_lord_portrait()
    for name, tier in SCROLLS.items():
        scroll(name, tier)
    print('wrote', 3 + len(SCROLLS), 'item textures to', OUT)


if __name__ == '__main__':
    main()
