"""Blockstates, block/item models and block loot tables for every Plan C block and item.

One table drives everything, so a block's JSON can never drift from its neighbours'. Re-run
after editing; every file is overwritten. Resource ids are always namespaced (CONTROLLER_RULES:
an un-namespaced id silently resolves to minecraft:).

    python build_scripts/water/generate_water_world_assets.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from water_nbt import ROOT

RES = os.path.join(ROOT, 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'avatarbending')
LOOT = os.path.join(RES, 'data', 'avatarbending', 'loot_tables', 'blocks')
NS = 'avatarbending:'
FACING_Y = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def model(name, data):
    write(os.path.join(ASSETS, 'models', 'block', name + '.json'), data)


def item_model(name, data):
    write(os.path.join(ASSETS, 'models', 'item', name + '.json'), data)


def blockstate(name, data):
    write(os.path.join(ASSETS, 'blockstates', name + '.json'), data)


def orientable(name, front, side, top):
    model(name, {'parent': 'minecraft:block/orientable',
                 'textures': {'front': NS + 'block/' + front, 'side': NS + 'block/' + side,
                              'top': NS + 'block/' + top}})


def cube_all(name, texture):
    model(name, {'parent': 'minecraft:block/cube_all',
                 'textures': {'all': NS + 'block/' + texture}})


def facing_states(block, model_name, extra=''):
    """extra: a property prefix such as 'section=base,' -- variants keys may name a subset of
    the block's properties; unnamed properties match any value (vanilla lectern.json does this)."""
    return {extra + 'facing=' + f: {'model': NS + 'block/' + model_name, 'y': y}
            if y else {'model': NS + 'block/' + model_name}
            for f, y in FACING_Y.items()}


def drop_self(name):
    write(os.path.join(LOOT, name + '.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0,
                   'entries': [{'type': 'minecraft:item', 'name': NS + name}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


# The moon gate arc: a quarter of a circle three blocks across, in the x/y plane, extruded
# through z, built from 1-pixel columns. Left/right are as seen by someone standing in front of
# the block's face (the side FACING points to): for facing=north that viewer looks south, so their
# left is +x (east). The gate is a 3x3 aperture in a wall: the four arc blocks fill its corners,
# the middle cross stays open, and the circle (radius 24 px) is centred on the aperture's centre
# cell, i.e. 8 px beyond the corner block's inner corner on both axes.
ARC_CENTRES = {'upper_left': (-8, -8), 'upper_right': (24, -8),
               'lower_left': (-8, 24), 'lower_right': (24, 24)}
ARC_RADIUS = 24


def arc_boxes(corner):
    cx, cy = ARC_CENTRES[corner]
    boxes = []
    for x0 in range(16):
        d = abs(x0 + 0.5 - cx)
        reach = (ARC_RADIUS * ARC_RADIUS - d * d) ** 0.5 if d < ARC_RADIUS else 0.0
        if cy < 0:   # upper corner: solid above the circle
            edge = max(0, min(16, int(round(cy + reach))))
            if edge < 16:
                boxes.append((x0, edge, x0 + 1, 16))
        else:        # lower corner: solid below it
            edge = max(0, min(16, int(round(cy - reach))))
            if edge > 0:
                boxes.append((x0, 0, x0 + 1, edge))
    return boxes


ARC_BOXES = {corner: arc_boxes(corner) for corner in ARC_CENTRES}


def arc_model(corner):
    faces = {f: {'texture': '#stone'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
    elements = [{'from': [x0, y0, 0], 'to': [x1, y1, 16], 'faces': faces}
                for (x0, y0, x1, y1) in ARC_BOXES[corner]]
    model('moon_gate_arc_' + corner, {
        'parent': 'minecraft:block/block',
        'textures': {'stone': NS + 'block/water_moon_gate', 'particle': NS + 'block/water_moon_gate'},
        'elements': elements})


def main():
    # carved ice family (spec section 3: one carving per building facade)
    for motif in ('wave', 'moon', 'ancestor'):
        name = 'carved_ice_' + motif
        orientable(name, 'water_carved_ice_' + motif, 'water_carved_ice_side', 'water_carved_ice_side')
        blockstate(name, {'variants': facing_states(name, name)})
        item_model(name, {'parent': NS + 'block/' + name})
        drop_self(name)

    # totem pole: three carved sections of animal spirits
    variants = {}
    for section in ('base', 'middle', 'top'):
        orientable('totem_pole_' + section, 'water_totem_' + section, 'water_totem_side', 'water_totem_end')
        variants.update(facing_states('totem_pole', 'totem_pole_' + section, 'section=' + section + ','))
    blockstate('totem_pole', {'variants': variants})
    item_model('totem_pole', {'parent': NS + 'block/totem_pole_middle'})
    drop_self('totem_pole')

    # moon gate arc
    variants = {}
    for corner in ARC_BOXES:
        arc_model(corner)
        variants.update(facing_states('moon_gate_arc', 'moon_gate_arc_' + corner, 'corner=' + corner + ','))
    blockstate('moon_gate_arc', {'variants': variants})
    item_model('moon_gate_arc', {'parent': NS + 'block/moon_gate_arc_upper_left'})
    drop_self('moon_gate_arc')

    # offering threshold beneath the moon gate: a half-height plinth
    model('moon_gate_threshold', {'parent': 'minecraft:block/slab', 'textures': {
        'bottom': NS + 'block/water_moon_gate', 'top': NS + 'block/water_moon_gate_threshold_top',
        'side': NS + 'block/water_moon_gate'}})
    blockstate('moon_gate_threshold', {'variants': {'': {'model': NS + 'block/moon_gate_threshold'}}})
    item_model('moon_gate_threshold', {'parent': NS + 'block/moon_gate_threshold'})

    # training target (awakening trial) and chi-path node (healing trial): lit / unlit
    for block, tex in (('training_target', 'water_training_target'), ('chi_path_node', 'water_chi_node')):
        cube_all(block, tex)
        cube_all(block + '_lit', tex + '_lit')
        blockstate(block, {'variants': {'lit=false': {'model': NS + 'block/' + block},
                                        'lit=true': {'model': NS + 'block/' + block + '_lit'}}})
        item_model(block, {'parent': NS + 'block/' + block})

    # facing interaction blocks
    for block, prefix in (('masters_lectern', 'water_masters_lectern'),
                          ('chi_path_mannequin', 'water_chi_mannequin'),
                          ('swamp_elder_seat', 'water_swamp_elder_seat')):
        orientable(block, prefix + '_front', prefix + '_side', prefix + '_top')
        blockstate(block, {'variants': facing_states(block, block)})
        item_model(block, {'parent': NS + 'block/' + block})

    orientable('canal_lock_stone', 'water_canal_lock_stone_front', 'water_canal_lock_stone_side',
               'water_canal_lock_stone_side')
    blockstate('canal_lock_stone', {'variants': facing_states('canal_lock_stone', 'canal_lock_stone')})
    item_model('canal_lock_stone', {'parent': NS + 'block/canal_lock_stone'})
    cube_all('canal_lock_gate', 'water_canal_lock_gate')
    blockstate('canal_lock_gate', {'variants': {'': {'model': NS + 'block/canal_lock_gate'}}})
    item_model('canal_lock_gate', {'parent': NS + 'block/canal_lock_gate'})

    # scrolls: twelve non-master roots plus Hama's scroll (ruling C-3)
    scrolls = ['stream_the_water', 'water_bullet', 'water_whip', 'water_shield', 'ice_claws',
               'water_cloak', 'ice_spear', 'ice_prison', 'ice_sled', 'ice_breath', 'water_spout',
               'water_rings']
    for name in ['scroll_' + s for s in scrolls] + ['hama_scroll']:
        item_model(name, {'parent': 'minecraft:item/generated',
                          'textures': {'layer0': NS + 'item/' + name}})
    print('wrote Plan C blockstates, models and block loot tables')


if __name__ == '__main__':
    main()
