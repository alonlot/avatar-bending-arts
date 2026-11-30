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
    'item.avatarbending.earth_army_bender_helmet': 'Earth Army Bender Helmet',
    'item.avatarbending.earth_army_bender_chestplate': 'Earth Army Bender Lamellar',
    'item.avatarbending.earth_army_bender_leggings': 'Earth Army Bender Trousers',
    'item.avatarbending.earth_army_nonbender_helmet': 'Earth Army Helmet and Headdress',
    'item.avatarbending.earth_army_nonbender_chestplate': 'Earth Army Heavy Lamellar',
    'item.avatarbending.earth_army_nonbender_leggings': 'Earth Army Tassets',
    'item.avatarbending.earth_army_nonbender_boots': 'Earth Army Boots',
    'item.avatarbending.earth_officer_helmet': 'Earth Kingdom Officer Helmet',
    'item.avatarbending.earth_officer_chestplate': 'Earth Kingdom Officer Lamellar',
    'item.avatarbending.earth_officer_leggings': 'Earth Kingdom Officer Tassets',
    'item.avatarbending.earth_officer_boots': 'Earth Kingdom Officer Boots',
    'item.avatarbending.omashu_leaf_green_helmet': 'Omashu Guard Helmet',
    'item.avatarbending.omashu_leaf_green_chestplate': 'Omashu Leaf-Green Lamellar',
    'item.avatarbending.omashu_leaf_green_leggings': 'Omashu Guard Trousers',
    'item.avatarbending.ba_sing_se_mixed_helmet': 'Ba Sing Se Guard Helmet',
    'item.avatarbending.ba_sing_se_mixed_chestplate': 'Ba Sing Se Guard Lamellar',
    'item.avatarbending.ba_sing_se_mixed_leggings': 'Ba Sing Se Guard Trousers',
    'item.avatarbending.royal_earthbender_guard_helmet': 'Royal Earthbender Guard Helmet',
    'item.avatarbending.royal_earthbender_guard_chestplate': 'Royal Earthbender Guard Lamellar',
    'item.avatarbending.royal_earthbender_guard_leggings': 'Royal Earthbender Guard Tassets',
    'item.avatarbending.dai_li_helmet': 'Dai Li Summer Hat',
    'item.avatarbending.dai_li_chestplate': 'Dai Li Court Robe',
    'item.avatarbending.dai_li_leggings': 'Dai Li Robe Skirt',
    'item.avatarbending.kyoshi_warrior_helmet': 'Kyoshi Warrior Headdress',
    'item.avatarbending.kyoshi_warrior_chestplate': 'Kyoshi Warrior Armored Kimono',
    'item.avatarbending.kyoshi_warrior_leggings': 'Kyoshi Warrior Hakama',
    'item.avatarbending.kyoshi_warrior_boots': 'Kyoshi Warrior Boots',
    'item.avatarbending.conical_straw_hat': 'Conical Straw Hat',
    'item.avatarbending.earth_farmer_chestplate': "Farmer's Tunic",
    'item.avatarbending.earth_farmer_leggings': "Farmer's Rolled Trousers",
    'item.avatarbending.earth_farmer_boots': 'Straw Sandals',
    'item.avatarbending.metal_clan_helmet': 'Metal Clan Helmet',
    'item.avatarbending.metal_clan_chestplate': 'Metal Clan Plate',
    'item.avatarbending.metal_clan_leggings': 'Metal Clan Greaves',
    'item.avatarbending.metal_clan_boots': 'Metal Clan Boots',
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
    'item.avatarbending.meteorite_bracelet': 'Meteorite Bracelet',
    'item.avatarbending.rock_gloves': 'Dai Li Rock Gloves',
    'item.avatarbending.rock_shoes': 'Dai Li Rock Shoes',
    'item.avatarbending.pai_sho_rock_tile': 'Pai Sho Rock Tile',
    'item.avatarbending.earth_rumble_belt': 'Earth Rumble Championship Belt',
    'block.avatarbending.jennamite_crystal': 'Jennamite',
    'item.avatarbending.large_earth_coin': 'Large Earth Coin',
    'entity.avatarbending.large_earth_coin': 'Large Earth Coin',
    'tooltip.avatarbending.large_earth_coin': 'Place to raise a wall section (sneak: lay it flat). Stack coins into a tower. Right-click to stand in the hole. An earthbender hurls it.',
    'message.avatarbending.large_coin_needs_bender': 'Only an earthbender can hurl a ten-foot coin.',
    'tooltip.avatarbending.rock_gloves': 'Dai Li kit: detachable stone hands.',
    'tooltip.avatarbending.rock_shoes': 'Dai Li kit: slide along the ground, cling to walls, hang from ceilings.',
    'tooltip.avatarbending.pai_sho_rock_tile': 'The Earth Kingdom emblem in miniature. The academy\'s teaching token.',
    'tooltip.avatarbending.earth_rumble_belt': 'Champion of Earth Rumble.',
    'tooltip.avatarbending.meteorite_bracelet.trembling': 'The bracelet trembles. A latent metalbender is near.',
    'tooltip.avatarbending.meteorite_bracelet.still': 'The space metal lies still.',
    'item.avatarbending.coin_purse': 'Purse of Earth Kingdom Coins',
    'entity.avatarbending.lesson_coin': 'Earth Kingdom Coin',
    'tooltip.avatarbending.coin_purse': 'Sneak-use on the ground to lay out the lesson; hold use while looking at a coin to bend it',
    'tooltip.avatarbending.coin_purse.progress': 'Coins that answered: %s of %s',
    'message.avatarbending.coin_lesson_not_ready': 'The coins do not answer you. Only a master earthbender who cannot yet bend metal may take this lesson.',
    'message.avatarbending.coin_lesson_coins_out': 'Your coins are already laid out',
    'message.avatarbending.coin_lesson_begin': 'Move the coins without touching them. Feel the earth still inside the metal.',
    'message.avatarbending.coin_lesson_touched': 'Never touch the metal. Bend it from a distance.',
    'message.avatarbending.coin_lesson_progress': 'Coin %s of %s answers you',
    'message.avatarbending.coin_lesson_complete': 'Metal is only earth, purified. You are a metalbender.',
    'subtitles.avatarbending.earth.item.large_coin_place': 'Earth coin set down',
    'subtitles.avatarbending.earth.item.large_coin_hurl': 'Earth coin hurled',
    'subtitles.avatarbending.earth.item.large_coin_impact': 'Earth coin crashes',
    'subtitles.avatarbending.earth.item.war_fan_throw': 'War fan thrown',
    'subtitles.avatarbending.earth.item.war_fan_catch': 'War fan caught',
    'subtitles.avatarbending.earth.item.chains_throw': 'Chains flung',
    'subtitles.avatarbending.earth.item.chains_bind': 'Chains bind',
    'subtitles.avatarbending.earth.item.wrist_shield_lock': 'Wrist shield locks',
    'subtitles.avatarbending.earth.item.bracelet_tremble': 'Meteorite trembles',
    'subtitles.avatarbending.earth.item.lockpick': 'Lock bent open',
    'subtitles.avatarbending.earth.item.jennamite_creep': 'Jennamite creeps',
    'subtitles.avatarbending.earth.lesson.coin_lift': 'Coin lifts',
    'subtitles.avatarbending.earth.lesson.coin_drop': 'Coin drops',
    'subtitles.avatarbending.earth.lesson.coin_mastered': 'The metal answers',
    'subtitles.avatarbending.earth.badgermole.ambient': 'Badgermole snuffles',
    'subtitles.avatarbending.earth.badgermole.hurt': 'Badgermole hurts',
    'subtitles.avatarbending.earth.badgermole.death': 'Badgermole dies',
    'subtitles.avatarbending.earth.badgermole.sniff': 'Badgermole sniffs',
    'subtitles.avatarbending.earth.badgermole.pacified': 'Badgermole calms',
    'subtitles.avatarbending.earth.badgermole.stamp': 'Badgermole stamps',
    'message.avatarbending.lockpick_needs_metalbending': 'Only a metalbender can reform the meteorite into a lockpick.',
    'entity.avatarbending.badgermole': 'Badgermole',
    'item.avatarbending.badgermole_spawn_egg': 'Badgermole Spawn Egg',
    'item.avatarbending.metal_war_fan': 'Metal War Fan',
    'item.avatarbending.surveyors_chains': "Surveyors' Chains",
    'item.avatarbending.wrist_shield': 'Retractable Wrist Shield',
    'entity.avatarbending.metal_war_fan': 'Metal War Fan',
    'entity.avatarbending.surveyors_chains': "Surveyors' Chains",
    'tooltip.avatarbending.metal_war_fan': 'Kyoshi\'s steel-edged fan. Right-click to throw it: it cuts and comes back to your hand.',
    'tooltip.avatarbending.surveyors_chains': 'Dai Li weighted chains. Thrown, they bind and slow; a bound bender cannot earthbend for 5 seconds.',
    'tooltip.avatarbending.wrist_shield': 'Raise to extend the plates. Two raised shields side by side form a wall that halves arrows for everyone behind it.',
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
