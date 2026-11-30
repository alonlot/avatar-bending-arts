"""Chest loot tables for every water structure (water spec section 3 "Loot"; ruling P-7).

Novice scrolls in the city and the villages, Adept scrolls only in the palace and the armory,
Hama's scroll only in the Fire Nation prison and only while bloodbending.enabled (the
avatarbending:bloodbending_enabled loot condition, evaluated when the chest is first opened).
Scrolls are rare -- canon prices one at two hundred gold pieces -- so every scroll pool carries
an empty entry. Plan B's items are referenced by the ids Plan B registers; an unknown id makes
Minecraft drop the WHOLE table, which WaterScrollLootGameTests.everyWaterLootTableParses catches.

Ruling WW-4 / AM-11 (extended by coordinator ruling N-5): an id in LANE_ITEMS -- Plan B's gear
and food, and the scroll_<root> items that lane-npc-avatar registers in ElementScrolls -- is
written only if a register*("<id>" literal for it exists in
src/main/java/com/avatarbending/registry/*.java; otherwise its entry is left out (and a pool left
with no item entry is dropped) and the id is printed. Re-run after those lanes merge and the
entries come back with no edit here. scroll_bloodbending is never written (ruling C-3: Hama's
scroll is the only bloodbending source).

    python build_scripts/water/generate_water_loot.py
"""
import glob
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from water_nbt import ROOT

NS = 'avatarbending:'
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'loot_tables', 'chests', 'water')
NOVICE = ['stream_the_water', 'water_bullet', 'water_whip', 'water_shield', 'ice_claws']
ADEPT = ['water_cloak', 'ice_spear', 'ice_prison', 'ice_sled', 'ice_breath', 'water_spout', 'water_rings']
# Plan B's item ids (water spec section 4 gear and food). Written only once Plan B registers them.
PLAN_B_ITEMS = frozenset({
    'water_skin', 'sea_prunes', 'seaweed_bread', 'seaweed_noodles', 'seaweed_cookies', 'swamp_skiff',
    'bone_spear', 'wolf_shield', 'battle_club', 'jaw_blade', 'whale_tooth_scimitar',
    'whale_tooth_machete', 'water_tribe_axe', 'boomerang', 'betrothal_necklace',
})
# lane-npc-avatar's scroll_<family> items (coordinator ruling N-5), named here, registered there.
SCROLL_ITEMS = frozenset('scroll_' + r for r in NOVICE + ADEPT)
LANE_ITEMS = PLAN_B_ITEMS | SCROLL_ITEMS
FORBIDDEN = frozenset({NS + 'scroll_bloodbending'})
REGISTRY_DIR = os.path.join(ROOT, 'src', 'main', 'java', 'com', 'avatarbending', 'registry')
# Plan B's inherited-pendant NBT (its Task 10: BetrothalItem CARVER / MOTIF / HEIRLOOM keys)
HEIRLOOM_NBT = '{Carver:"Pakku",Motif:"tribe_insignia",Heirloom:1b}'


def item(name, weight=1, count=None, extra=None):
    entry = {'type': 'minecraft:item', 'name': name if ':' in name else NS + name, 'weight': weight}
    functions = []
    if count:
        functions.append({'function': 'minecraft:set_count', 'count': {'min': count[0], 'max': count[1]}})
    if extra:
        functions.append(extra)
    if functions:
        entry['functions'] = functions
    return entry


def empty(weight):
    return {'type': 'minecraft:empty', 'weight': weight}


def scrolls(roots, weight, empty_weight):
    return {'rolls': 1, 'bonus_rolls': 0,
            'entries': [item('scroll_' + r, weight) for r in roots] + [empty(empty_weight)]}


def pool(rmin, rmax, entries):
    return {'rolls': {'min': rmin, 'max': rmax}, 'bonus_rolls': 0, 'entries': entries}


TABLES = {
    'agna_qela_novice': [
        scrolls(NOVICE, 2, 10),
        pool(2, 4, [item('sea_prunes', 3, (1, 4)), item('seaweed_bread', 3, (1, 3)),
                    item('seaweed_cookies', 2, (1, 4)), item('water_skin', 1),
                    item('minecraft:cod', 3, (1, 4)), item('minecraft:snowball', 2, (2, 8))])],
    'agna_qela_palace': [
        scrolls(ADEPT, 1, 7),
        pool(1, 3, [item('minecraft:emerald', 3, (1, 4)), item('minecraft:blue_ice', 2, (1, 3)),
                    item('seaweed_noodles', 3, (1, 3)), item('betrothal_necklace', 1)])],
    'agna_qela_armory': [
        scrolls(ADEPT, 1, 7),
        pool(1, 2, [item('bone_spear', 3), item('water_tribe_axe', 2), item('whale_tooth_scimitar', 2),
                    item('whale_tooth_machete', 2), item('wolf_shield', 1)])],
    'southern_village': [
        scrolls(NOVICE, 2, 10),
        pool(1, 1, [item('jaw_blade', 2), item('battle_club', 2), item('boomerang', 2)]),
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [
            item('betrothal_necklace', 1, extra={'function': 'minecraft:set_nbt', 'tag': HEIRLOOM_NBT}),
            empty(4)]},
        pool(1, 3, [item('sea_prunes', 3, (1, 4)), item('seaweed_bread', 2, (1, 3)), item('water_skin', 1),
                    item('minecraft:leather', 2, (1, 3))])],
    'foggy_swamp': [
        scrolls(NOVICE, 2, 14),
        pool(2, 4, [item('minecraft:kelp', 3, (2, 6)), item('minecraft:dried_kelp', 3, (2, 6)),
                    item('minecraft:mangrove_propagule', 2, (1, 3)), item('minecraft:slime_ball', 1, (1, 2)),
                    item('water_skin', 1), item('swamp_skiff', 1)])],
    'fire_nation_prison': [
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [
            {'type': 'minecraft:item', 'name': NS + 'hama_scroll',
             'conditions': [{'condition': NS + 'bloodbending_enabled'}]}]},
        pool(2, 4, [item('minecraft:chain', 3, (1, 3)), item('minecraft:iron_nugget', 3, (1, 5)),
                    item('minecraft:bone', 3, (1, 3)), item('minecraft:rotten_flesh', 1, (1, 2))])],
}


def registered_names():
    """Every literal name in a register("<id>" / registerFoo("<id>" call under registry/."""
    call = re.compile(r'\bregister\w*\s*\(\s*"([a-z0-9_]+)"')
    names = set()
    for path in glob.glob(os.path.join(REGISTRY_DIR, '*.java')):
        with open(path, encoding='utf-8') as fh:
            names.update(call.findall(fh.read()))
    return names


def without_missing(pools, missing):
    """The pools minus entries naming a missing Plan B item; a pool left with no item is dropped."""
    gone = {NS + m for m in missing}
    out = []
    for p in pools:
        entries = [e for e in p['entries'] if e.get('name') not in gone]
        if any(e['type'] == 'minecraft:item' for e in entries):
            out.append(dict(p, entries=entries))
    return out


def main():
    os.makedirs(OUT, exist_ok=True)
    missing = LANE_ITEMS - registered_names()
    for name, pools in TABLES.items():
        with open(os.path.join(OUT, name + '.json'), 'w', encoding='utf-8', newline='\n') as fh:
            written = without_missing(pools, missing)
            names = {e.get('name') for p in written for e in p['entries']}
            assert not names & FORBIDDEN, name + ' names scroll_bloodbending (C-3)'
            json.dump({'type': 'minecraft:chest', 'pools': written}, fh, indent=2)
            fh.write('\n')
    print('wrote', len(TABLES), 'water loot tables')
    if missing:
        print('left out (not registered on this branch yet, WW-4/N-5):', ', '.join(sorted(missing)))


if __name__ == '__main__':
    main()
