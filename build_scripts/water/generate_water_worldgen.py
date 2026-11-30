"""Data-driven jigsaw placement for every water structure (ruling C-1: one piece per structure;
Task 8). Each structure is ONE row of the STRUCTURES table: another task adds its structure by
adding a row (and nothing else), then re-runs this script.

Writes, per structure <name>:
    data/avatarbending/worldgen/structure/water/<name>.json        id avatarbending:water/<name>
    data/avatarbending/worldgen/structure_set/water/<name>.json
    data/avatarbending/worldgen/template_pool/water/<name>.json
    data/avatarbending/tags/worldgen/biome/has_structure/<name>.json

1.20.1 schema limits, verified against the jar (JigsawStructure / StructurePlacement codecs):
    size (max jigsaw depth) 0..7; max_distance_from_center 1..128, and
    max_distance_from_center + (terrain_adaptation != none ? 12 : 0) <= 128;
    terrain_adaptation in none | bury | beard_thin | beard_box;
    random_spread spacing 0..4096, separation < spacing; exclusion_zone chunk_count 1..16;
    pool element weight 1..150. Biome membership is the structure's own "biomes" tag -- Forge
    47.4.23 has no add_structures biome modifier.
WW-S1: a single-piece jigsaw places the template from the start chunk's corner and only chunks
within 8 of the start get a reference, so every template listed must be <= 112 x 112 horizontally;
the script reads each template's size and refuses a larger one.

    python build_scripts/water/generate_water_worldgen.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

DATA = os.path.join(W.ROOT, 'src', 'main', 'resources', 'data', 'avatarbending')
NS = 'avatarbending:'
MAX_DISTANCE = 80
MAX_HORIZONTAL = 112


def row(templates, biomes, start, spacing, separation, salt, heightmap='WORLD_SURFACE_WG',
        terrain='beard_thin', exclusion=None):
    """One structure: templates [(template id under avatarbending:, weight)], biomes, the start
    height (template y that lands on the surface is -start), the random_spread placement, and an
    optional exclusion zone (other structure_set id under avatarbending:, chunk count)."""
    return dict(templates=templates, biomes=biomes, start=start, spacing=spacing,
                separation=separation, salt=salt, heightmap=heightmap, terrain=terrain,
                exclusion=exclusion)


# name -> row. Tasks 12-15 add their rows through worldgen_rows_villages.ROWS (below).
STRUCTURES = {
    # Agna Qel'a: template y 5 (the bay's surface) sits at the surface; snowy coasts and plains.
    'agna_qela': row([('water/agna_qela', 1)],
                     ['minecraft:snowy_plains', 'minecraft:snowy_beach', 'minecraft:ice_spikes'],
                     start=-5, spacing=64, separation=24, salt=820250901),
}

# The Southern village (raided 3 : rebuilt 1 in one start pool), the Foggy Swamp village, the
# banyan-grove tree and the Fire Nation prison (Tasks 12-15): rows kept in their own module.
from worldgen_rows_villages import ROWS  # noqa: E402

for _row in ROWS:
    STRUCTURES[_row['name']] = row(**{k: v for k, v in _row.items() if k != 'name'})


def write(rel, data):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def template_size(template):
    path = os.path.join(DATA, 'structures', template + '.nbt')
    if not os.path.exists(path):
        return None
    return W.read_template(path)['size']


def check(name, s):
    assert s['terrain'] in ('none', 'bury', 'beard_thin', 'beard_box'), name
    assert MAX_DISTANCE + (0 if s['terrain'] == 'none' else 12) <= 128, name
    assert 0 <= s['separation'] < s['spacing'] <= 4096, name
    assert s['templates'] and all(1 <= w <= 150 for _, w in s['templates']), name
    for template, _ in s['templates']:
        size = template_size(template)
        assert size is not None, '%s: template %s.nbt is missing' % (name, template)
        assert size[0] <= MAX_HORIZONTAL and size[2] <= MAX_HORIZONTAL, \
            '%s: %s is %s, over WW-S1' % (name, template, size)
    if s['exclusion']:
        assert 1 <= s['exclusion'][1] <= 16, name


def generate(name, s):
    check(name, s)
    write('worldgen/structure/water/%s.json' % name, {
        'type': 'minecraft:jigsaw',
        'biomes': '#' + NS + 'has_structure/' + name,
        'step': 'surface_structures',
        'spawn_overrides': {},
        'terrain_adaptation': s['terrain'],
        'start_pool': NS + 'water/' + name,
        'size': 1,
        'start_height': {'absolute': s['start']},
        'project_start_to_heightmap': s['heightmap'],
        'max_distance_from_center': MAX_DISTANCE,
        'use_expansion_hack': False,
    })
    placement = {'type': 'minecraft:random_spread', 'spacing': s['spacing'],
                 'separation': s['separation'], 'salt': s['salt']}
    if s['exclusion']:
        other, chunks = s['exclusion']
        placement['exclusion_zone'] = {'other_set': NS + other, 'chunk_count': chunks}
    write('worldgen/structure_set/water/%s.json' % name, {
        'structures': [{'structure': NS + 'water/' + name, 'weight': 1}],
        'placement': placement,
    })
    write('worldgen/template_pool/water/%s.json' % name, {
        'fallback': 'minecraft:empty',
        'elements': [{'weight': weight, 'element': {
            'element_type': 'minecraft:single_pool_element',
            'location': NS + template,
            'processors': 'minecraft:empty',
            'projection': 'rigid'}} for template, weight in s['templates']],
    })
    write('tags/worldgen/biome/has_structure/%s.json' % name, {'values': s['biomes']})


def main():
    for name, s in STRUCTURES.items():
        generate(name, s)
    print('wrote worldgen JSON for', ', '.join(STRUCTURES))


if __name__ == '__main__':
    main()
