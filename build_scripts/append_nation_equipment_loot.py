"""Append one equipment pool per nation to the Fire, Water, Air chest tables (final-review world.md (c)).

    python build_scripts/append_nation_equipment_loot.py

Idempotent: each pool carries a marker entry (its first listed item); a table that already holds an
entry with that name is left alone. Follows build_scripts/earth/append_equipment_loot.py.
"""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CHESTS = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'loot_tables', 'chests')


def item(name, weight, lo=None, hi=None):
    e = {'type': 'minecraft:item', 'name': 'avatarbending:' + name, 'weight': weight}
    if lo is not None:
        e['functions'] = [{'function': 'minecraft:set_count',
                           'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e


def empty(weight):
    return {'type': 'minecraft:empty', 'weight': weight}


def pool(entries):
    return {'rolls': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}, 'bonus_rolls': 0, 'entries': entries}


def pieces(prefix, weight, kinds=('helmet', 'chestplate', 'leggings', 'boots')):
    return [item('%s_%s' % (prefix, k), weight) for k in kinds]


# (table path under chests/, marker item name, entries). Gear is roughly 30-50% of a roll.
POOLS = [
    ('caldera_town_novice.json', 'fire_army_light_helmet',
     pieces('fire_army_light', 2) + pieces('fire_army_heavy', 1) + pieces('yuyan_archer', 1) +
     [item('fire_dao', 2), item('dadao', 2), item('spear', 2), item('jii', 1), item('kanabo', 1),
      item('composite_bow', 2), item('flaming_arrow', 3, 4, 12), item('stiletto', 2),
      item('fire_flakes', 3, 2, 5), item('chili', 3, 1, 4), item('kabuki_mask', 1), item('paper_dragon', 1),
      item('poison_knife', 1), item('pearl_handled_dagger', 1), empty(30)]),
    ('sun_warrior_adept.json', 'imperial_firebender_helmet',
     pieces('imperial_firebender', 1) + pieces('fire_sage', 1) +
     [item('fire_lord_headpiece', 1), item('crown_prince_headpiece', 1), item('fire_dao', 1),
      item('kanabo', 1), item('jii', 1), empty(14)]),
    ('water/fire_nation_prison.json', 'poison_knife', [item('poison_knife', 2), item('chili', 3, 1, 3), empty(8)]),
    ('water/southern_village.json', 'water_tribe_parka_helmet',
     pieces('water_tribe_parka', 2) + pieces('southern_warrior', 1) + pieces('wolf_armor', 1, ('helmet', 'chestplate')) +
     [item('boomerang', 2), item('battle_club', 2), item('sea_prunes', 3, 1, 4), item('betrothal_necklace', 1),
      item('betrothal_armband', 1), empty(26)]),
    ('water/agna_qela_armory.json', 'northern_water_warrior_helmet',
     pieces('northern_water_warrior', 2) + pieces('wolf_armor', 1, ('leggings', 'boots')) +
     [item('water_tribe_axe', 2), item('whale_tooth_scimitar', 1), item('whale_tooth_machete', 1),
      item('boomerang', 1), item('flower_star', 2), item('portable_water_pump', 1), item('tangle_mine', 2, 1, 2),
      empty(16)]),
    ('water/foggy_swamp.json', 'foggy_swamp_helmet',
     pieces('foggy_swamp', 2) +
     [item('seaweed_bread', 3, 1, 3), item('seaweed_cookies', 3, 1, 4), item('seaweed_noodles', 3, 1, 3),
      item('jaw_blade', 1), item('tangle_mine', 1), empty(16)]),
    ('summit_temple_novice.json', 'young_airbender_shawl',
     [item('young_airbender_shawl', 2), item('young_airbender_trousers', 2), item('young_airbender_boots', 2),
      item('pilgrim_wrap', 1), item('pilgrim_leggings', 1), item('prayer_beads', 2), item('pai_sho_tile_set', 1),
      empty(14)]),
    ('hanging_temple_adept.json', 'monk_robe',
     [item('monk_robe', 1), item('monk_trousers', 1), item('nun_robe', 1), item('nun_trousers', 1),
      item('anointing_hood', 1), item('anointing_robe', 1), item('air_nomad_necklace', 1), item('airbender_staff', 1),
      item('metal_fans', 1), item('mechanist_glider', 1), item('avatar_relic', 1), empty(16)]),
    ('eternal_flame_chamber.json', 'avatar_relic', [item('avatar_relic', 1), empty(5)]),
]


def has_marker(table, name):
    marker = 'avatarbending:' + name
    return any(e.get('name') == marker for p in table.get('pools', []) for e in p.get('entries', []))


def main():
    for rel, marker, entries in POOLS:
        path = os.path.join(CHESTS, *rel.split('/'))
        if not os.path.isfile(path):
            sys.exit('missing table ' + rel)
        with open(path, encoding='utf-8') as fh:
            raw = fh.read()
        table = json.loads(raw)
        if has_marker(table, marker):
            print('already has the pool:', rel)
            continue
        raw = raw.rstrip()
        body = raw[:-1].rstrip()
        assert body.endswith(']'), path
        body = body[:-1].rstrip()
        text = json.dumps(pool(entries), indent=2).replace('\n', '\n    ')
        out = body + ',\n    ' + text + '\n  ]\n}\n'
        merged = json.loads(out)
        assert merged['pools'][:-1] == table['pools'], path
        with open(path, 'w', encoding='utf-8', newline='\n') as fh:
            fh.write(out)
        print('appended pool to', rel)


if __name__ == '__main__':
    main()
