"""Appends/updates Plan 3D's earth gear lang keys in en_us.json as one contiguous block at the end,
without reordering or reformatting any other key (LANE_RULES shared-file rule).

    python build_scripts/earth/earth_gear_lang.py

The block is delimited by the first key in GEAR (kept in order). Existing gear keys are rewritten
in place; new ones are appended after the last gear key, or at the end of the file.
"""
import json
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANG = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending', 'lang', 'en_us.json')

GEAR = {
    # --- Plan 3D: earth gear (lane-earth-gear) ---
    'item.avatarbending.si_wong_sandbender_helmet': 'Si Wong Sandbender Head Wrap',
    'item.avatarbending.si_wong_sandbender_chestplate': 'Si Wong Sandbender Robe',
    'item.avatarbending.si_wong_sandbender_leggings': 'Si Wong Sandbender Trousers',
    'item.avatarbending.si_wong_sandbender_boots': 'Si Wong Sandbender Foot Wraps',
    'item.avatarbending.war_hammer': 'War Hammer',
    'item.avatarbending.hammer_and_chain': 'Hammer and Chain',
    'item.avatarbending.meteor_hammer': 'Meteor Hammer',
    'item.avatarbending.kama': 'Kama',
    'item.avatarbending.earth_army_axe': 'Earth Army Axe',
    'item.avatarbending.earth_army_spear': 'Earth Army Spear',
    'item.avatarbending.earth_army_polearm': 'Earth Army Polearm',
    'item.avatarbending.earth_kingdom_dadao': 'Dadao',
    'item.avatarbending.hook_sword': 'Hook Sword',
    'item.avatarbending.kyoshi_katana': 'Kyoshi Warrior Katana',
    'item.avatarbending.earth_kingdom_coin': 'Earth Kingdom Coin',
    'item.avatarbending.metal_cable_spool': 'Spool of Metal Cable',
    'item.avatarbending.meteorite_ingot': 'Meteorite Ingot',
    'tooltip.avatarbending.earth_kingdom_coin': 'Copper coin with a square hole. Currency, and a metalbender\'s first lesson.',
    'tooltip.avatarbending.metal_cable_spool': 'Held by a metalbender: grapple to a block and skate along the line.',
    'tooltip.avatarbending.meteorite_ingot': 'Space metal. Easy to bend: a metalbender reforms it into a lockpick for iron doors.',
    'message.avatarbending.lockpick_needs_metalbending': 'Only a metalbender can reform the meteorite into a lockpick.',
}


def main():
    with open(LANG, encoding='utf-8') as fh:
        raw = fh.read()
    data = json.loads(raw)
    lines = raw.rstrip().split('\n')
    assert lines[-1] == '}', 'unexpected en_us.json shape'
    body = lines[1:-1]
    key_re = re.compile(r'^  "([^"]+)": ')
    index = {}
    for i, line in enumerate(body):
        m = key_re.match(line)
        if m:
            index[m.group(1)] = i
    insert_at = None
    for key, value in GEAR.items():
        text = '  %s: %s' % (json.dumps(key, ensure_ascii=False), json.dumps(value, ensure_ascii=False))
        if key in index:
            body[index[key]] = text + (',' if body[index[key]].rstrip().endswith(',') else '')
            insert_at = index[key] + 1
        else:
            if insert_at is None:
                insert_at = len(body)
            body.insert(insert_at, text)
            insert_at += 1
            index = {key_re.match(l).group(1): i for i, l in enumerate(body) if key_re.match(l)}
    # normalise commas: every entry but the last ends with ','
    body = [l.rstrip().rstrip(',') for l in body]
    body = [l + ',' for l in body[:-1]] + body[-1:]
    out = '{\n' + '\n'.join(body) + '\n}\n'
    parsed = json.loads(out)
    for k, v in data.items():
        assert k in parsed, k
    with open(LANG, 'w', encoding='utf-8', newline='\n') as fh:
        fh.write(out)


if __name__ == '__main__':
    main()
