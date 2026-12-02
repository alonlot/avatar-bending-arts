"""Append Plan 3D's equipment pools to Plan 3C's earth chest loot tables (rulings P-4, P-5).

    python build_scripts/earth/append_equipment_loot.py

Idempotent. Stops with an error listing any chests/earth_*.json it cannot classify.
"""
import glob
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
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


POOLS = {
    'town': ('avatarbending:pai_sho_rock_tile', pool([
        item('earth_kingdom_coin', 10, 2, 8), item('pai_sho_rock_tile', 3), item('conical_straw_hat', 4),
        item('earth_farmer_chestplate', 2), item('earth_farmer_leggings', 2), item('earth_farmer_boots', 2),
        item('kama', 3), item('earth_army_spear', 2), item('earth_army_axe', 2), item('war_hammer', 1),
        item('earth_army_bender_helmet', 1), item('earth_army_bender_chestplate', 1), item('earth_army_bender_leggings', 1),
        item('earth_army_nonbender_helmet', 1), item('earth_army_nonbender_chestplate', 1),
        item('earth_army_nonbender_leggings', 1), item('earth_army_nonbender_boots', 1),
        item('kyoshi_warrior_helmet', 1), item('kyoshi_warrior_chestplate', 1),
        item('kyoshi_warrior_leggings', 1), item('kyoshi_warrior_boots', 1), item('metal_war_fan', 1),
        item('wrist_shield', 1), item('kyoshi_katana', 1), empty(25)])),
    'omashu': ('avatarbending:rock_gloves', pool([
        item('rock_gloves', 2), item('rock_shoes', 2), item('surveyors_chains', 3, 1, 2),
        item('dai_li_helmet', 1), item('dai_li_chestplate', 1), item('dai_li_leggings', 1),
        item('royal_earthbender_guard_helmet', 1), item('royal_earthbender_guard_chestplate', 1),
        item('royal_earthbender_guard_leggings', 1), item('large_earth_coin', 2),
        item('omashu_leaf_green_helmet', 2), item('omashu_leaf_green_chestplate', 2), item('omashu_leaf_green_leggings', 2),
        item('earth_officer_helmet', 1), item('earth_officer_chestplate', 1), item('earth_officer_leggings', 1),
        item('earth_officer_boots', 1), item('earth_kingdom_dadao', 2), item('earth_army_polearm', 2),
        item('hook_sword', 1), item('meteorite_ingot', 1), item('metal_cable_spool', 1),
        item('jennamite_crystal', 2, 2, 6), item('earth_kingdom_coin', 6, 3, 10), empty(20)])),
    'rumble': ('avatarbending:earth_rumble_belt', pool([
        item('earth_rumble_belt', 1), item('meteorite_bracelet', 1), item('coin_purse', 2),
        item('rock_gloves', 1), item('rock_shoes', 1), item('surveyors_chains', 1),
        item('war_hammer', 3), item('hammer_and_chain', 2), item('meteor_hammer', 2), item('meteorite_ingot', 2),
        item('ba_sing_se_mixed_helmet', 1), item('ba_sing_se_mixed_chestplate', 1), item('ba_sing_se_mixed_leggings', 1),
        item('si_wong_sandbender_helmet', 1), item('si_wong_sandbender_chestplate', 1),
        item('si_wong_sandbender_leggings', 1), item('si_wong_sandbender_boots', 1),
        item('metal_clan_helmet', 1), item('metal_clan_chestplate', 1), item('metal_clan_leggings', 1),
        item('metal_clan_boots', 1), item('metal_cable_spool', 1), item('pai_sho_rock_tile', 2),
        item('earth_kingdom_coin', 8, 4, 12), empty(20)])),
}

CATEGORY_WORDS = {'town': ('town', 'academy', 'walled'), 'omashu': ('omashu', 'palace'),
                  'rumble': ('rumble', 'gaoling', 'marketplace')}


# Ruling G-14: the element scroll tables (earth_scrolls_*) belong to lane-npc-avatar's scroll
# catalog and carry scrolls only; they get no equipment pool.
SKIP_WORDS = ('scrolls',)


def category(filename):
    name = filename.lower()
    if any(w in name for w in SKIP_WORDS):
        return 'skip'
    for cat, words in CATEGORY_WORDS.items():
        if any(w in name for w in words):
            return cat
    return None


def has_marker(table, marker):
    return any(e.get('name') == marker for p in table.get('pools', []) for e in p.get('entries', []))


def main():
    files = sorted(glob.glob(os.path.join(CHESTS, 'earth_*.json')))
    if not files:
        sys.exit('no chests/earth_*.json found: Plan 3C creates them; run this after 3C')
    unmatched = [os.path.basename(f) for f in files if category(os.path.basename(f)) is None]
    if unmatched:
        sys.exit('cannot classify %s: add each to CATEGORY_WORDS and ledger the ruling' % ', '.join(unmatched))
    seen = set()
    for path in files:
        cat = category(os.path.basename(path))
        if cat == 'skip':
            print('scroll table, left alone:', os.path.basename(path))
            continue
        seen.add(cat)
        marker, new_pool = POOLS[cat]
        with open(path, encoding='utf-8') as fh:
            table = json.load(fh)
        if has_marker(table, marker):
            print('already has the 3D pool:', os.path.basename(path))
            continue
        # Append the pool as text before the closing "]" of "pools", so the owning lane's
        # hand-written formatting is untouched (merge-friendly); then prove the result parses.
        with open(path, encoding='utf-8') as fh:
            raw = fh.read().rstrip()
        assert raw.endswith('}'), path
        body = raw[:-1].rstrip()
        assert body.endswith(']'), path
        body = body[:-1].rstrip()
        text = json.dumps(new_pool, indent=2).replace('\n', '\n    ')
        out = body + ',\n    ' + text + '\n  ]\n}\n'
        merged = json.loads(out)
        assert merged['pools'][:-1] == table['pools'], path
        with open(path, 'w', encoding='utf-8', newline='\n') as fh:
            fh.write(out)
        print('appended the %s pool to %s' % (cat, os.path.basename(path)))
    missing = set(POOLS) - seen
    if missing:
        sys.exit('no earth chest table for: %s' % ', '.join(sorted(missing)))


if __name__ == '__main__':
    main()
