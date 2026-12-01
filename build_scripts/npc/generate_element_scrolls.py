"""Original procedural scroll textures, models, lang and loot for the water, earth and air scrolls
(NPC/Avatar spec 4). One parchment-and-cord scroll per element palette, with a per-family glyph
derived deterministically from the family id, so every scroll is distinct but clearly of its nation.
Run from the repo root: python3 build_scripts/npc/generate_element_scrolls.py"""
import hashlib, json, os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
A = os.path.join(ROOT, 'src/main/resources/assets/avatarbending')
D = os.path.join(ROOT, 'src/main/resources/data/avatarbending')

FAMILIES = {
    'water': {'novice': ['stream_the_water', 'water_bullet', 'water_whip', 'water_shield', 'ice_claws'],
              'adept': ['water_cloak', 'ice_spear', 'ice_prison', 'ice_sled', 'ice_breath', 'water_spout', 'water_rings'],
              'master': ['phase_change', 'healing', 'plantbending']},  # bloodbending: only Hama's scroll (water-world C-3/P-7)
    'earth': {'novice': ['earth_fists', 'rock_column', 'earth_wall', 'earth_gauntlet', 'earthquake_stomp'],
              'adept': ['slab_shackles', 'mire', 'earth_wave', 'rock_gloves', 'dust_cloud', 'sand_spout'],
              'master': ['seismic_sense', 'metalbending', 'lavabending', 'earth_armor']},
    'air': {'novice': ['air_blast', 'air_ball', 'air_shield', 'air_swipe', 'air_pull'],
            'adept': ['wind_run', 'air_bomb', 'breath_of_wind', 'directed_funnel', 'aircupressure',
                      'air_scooter', 'air_spout', 'tornado', 'air_blades', 'concussive_wake', 'spiritual_projection'],  # R-BRACKET-TIER
            'master': ['yangchen_suffocation']},
}
# parchment, parchment shade, rod, rod shade, cord, glyph
PALETTE = {
    'water': ((228, 236, 242), (190, 205, 220), (40, 70, 140), (24, 44, 96), (230, 240, 255), (36, 88, 170)),
    'earth': ((226, 214, 176), (190, 172, 128), (70, 110, 50), (44, 72, 30), (196, 160, 70), (70, 96, 40)),
    'air':   ((240, 226, 186), (206, 186, 140), (214, 120, 30), (160, 80, 20), (250, 210, 90), (60, 130, 200)),
}
TIER_TRIM = {'novice': None, 'adept': (200, 200, 210), 'master': (230, 190, 60)}


def texture(element, tier, family):
    pa, pb, rod, rods, cord, glyph = PALETTE[element]
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    seed = hashlib.sha256(family.encode()).digest()
    # diagonal unrolled sheet from (3,12) to (12,3), 4 px wide
    for x in range(16):
        for y in range(16):
            d = x + y
            if 13 <= d <= 18 and 2 <= x <= 13 and 2 <= y <= 13:
                n = seed[(x * 16 + y) % 32] % 9 - 4
                base = pa if (d - 13) % 5 not in (0, 5) else pb
                px[x, y] = tuple(max(0, min(255, c + n)) for c in base) + (255,)
    # rods at both ends
    for i in range(4):
        for (cx, cy) in ((2 + i, 13 - i - 1 + 1), (11 + i - 1, 4 - i)):
            pass
    for t in range(5):
        for (x, y) in ((1 + t, 14 - t), (10 + t, 5 - t)):
            if 0 <= x < 16 and 0 <= y < 16:
                px[x, y] = rod + (255,)
            if 0 <= x + 1 < 16 and 0 <= y < 16:
                px[x + 1, y] = rods + (255,)
    # cord tie in the middle
    for (x, y) in ((7, 9), (8, 8), (9, 7), (8, 10)):
        px[x, y] = cord + (255,)
    # glyph: 3 marks chosen from the family hash along the sheet
    marks = [(5, 9), (6, 8), (7, 7), (8, 6), (9, 5), (6, 10), (10, 6), (5, 10), (10, 5)]
    for k in range(4):
        x, y = marks[seed[k] % len(marks)]
        px[x, y] = glyph + (255,)
    trim = TIER_TRIM[tier]
    if trim:
        for (x, y) in ((1, 14), (14, 1)):
            px[x, y] = trim + (255,)
    return img


def title(f):
    return ' '.join(w.capitalize() for w in f.split('_'))


def main():
    os.makedirs(os.path.join(A, 'textures/item'), exist_ok=True)
    os.makedirs(os.path.join(A, 'models/item'), exist_ok=True)
    lang = {}
    for element, tiers in FAMILIES.items():
        for tier, fams in tiers.items():
            for f in fams:
                texture(element, tier, f).save(os.path.join(A, 'textures/item', f'scroll_{f}.png'))
                with open(os.path.join(A, 'models/item', f'scroll_{f}.json'), 'w') as fh:
                    json.dump({'parent': 'minecraft:item/generated',
                               'textures': {'layer0': f'avatarbending:item/scroll_{f}'}}, fh, indent=2)
                    fh.write('\n')
                lang[f'item.avatarbending.scroll_{f}'] = f'Scroll: {title(f)}'
        # loot: novice in common settlement chests, adept in rare ones; master never loot;
        # bloodbending only from Hama's prison (water spec), never here.
        for tier in ('novice', 'adept'):
            entries = [{'type': 'minecraft:item', 'name': f'avatarbending:scroll_{f}', 'weight': 1}
                       for f in tiers[tier] if f != 'bloodbending']
            table = {'type': 'minecraft:chest', 'pools': [{'rolls': {'min': 1, 'max': 2}, 'entries': entries}]}
            path = os.path.join(D, 'loot_tables/chests', f'{element}_scrolls_{tier}.json')
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, 'w') as fh:
                json.dump(table, fh, indent=2)
                fh.write('\n')
    with open(os.path.join(ROOT, 'build_scripts/npc/element_scrolls_lang.json'), 'w') as fh:
        json.dump(lang, fh, indent=2)
        fh.write('\n')
    print(len(lang), 'scrolls')


if __name__ == '__main__':
    main()
