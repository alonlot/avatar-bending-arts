"""Placement rows for the four structures of the ww-villages branch (Tasks 12-15, AM-19..AM-25).

These are rows of generate_water_worldgen.STRUCTURES (Task 8 format), written as a list of dicts
with the structure name under 'name' so the integrator can merge them into the city's generator
(another branch owns generate_water_worldgen.py):

    from worldgen_rows_villages import ROWS
    for row in ROWS:
        STRUCTURES[row['name']] = {k: v for k, v in row.items() if k != 'name'}

Every 'exclusion' is (other structure set path WITHOUT the 'avatarbending:' prefix, chunk count),
exactly as the generator expects (it prefixes NS). Deviations from the plan's rows:
- southern_village: start -3 (was -1). Both variants now share one datum: y 0..2 below grade,
  y 3 the ground block replacing the natural top block, feet at y 4 (sub-level pens and the lane's
  two-deep water need the depth). Vanilla's JigsawPlacement puts template y = -start_height on the
  natural top block (piece minY = first free height + start_height - 1), so y 3 needs -3; -4 sank
  the village one block (WaterWorldgenGameTests.waterStructuresAssembleThroughJigsaw).
- fire_nation_prison: exclusion from avatarbending:caldera_town, 4 chunks (AM-19).
- Template sizes changed (AM-20..25); the Task 16 Expected list must use the sizes in SIZES.

    python build_scripts/water/worldgen_rows_villages.py     # self-check: prints the rows
"""

ROWS = [
    dict(name='southern_village',
         templates=[('water/southern_village_raided', 3), ('water/southern_village_rebuilt', 1)],
         biomes=['minecraft:snowy_plains', 'minecraft:snowy_beach', 'minecraft:snowy_taiga'],
         heightmap='WORLD_SURFACE_WG', start=-3, terrain='beard_thin',
         spacing=34, separation=12, salt=820250902, exclusion=('water/agna_qela', 10)),
    dict(name='foggy_swamp_village',
         templates=[('water/foggy_swamp_village', 1)],
         biomes=['minecraft:swamp', 'minecraft:mangrove_swamp'],
         heightmap='OCEAN_FLOOR_WG', start=0, terrain='none',
         spacing=32, separation=12, salt=820250903, exclusion=None),
    dict(name='banyan_grove_tree',
         templates=[('water/banyan_grove_tree', 1)],
         biomes=['minecraft:swamp', 'minecraft:mangrove_swamp'],
         heightmap='WORLD_SURFACE_WG', start=0, terrain='beard_thin',
         spacing=48, separation=18, salt=820250904, exclusion=('water/foggy_swamp_village', 6)),
    dict(name='fire_nation_prison',
         templates=[('water/fire_nation_prison', 1)],
         biomes=['minecraft:desert', 'minecraft:badlands', 'minecraft:eroded_badlands',
                 'minecraft:wooded_badlands', 'minecraft:savanna', 'minecraft:savanna_plateau'],
         heightmap='WORLD_SURFACE_WG', start=-1, terrain='beard_thin',
         spacing=56, separation=20, salt=820250905, exclusion=('caldera_town', 4)),
]

# Template sizes (x, y, z) as written by the build scripts, for WaterWorldgenGameTests.Expected
# and WaterStructureTemplateGameTests.
SIZES = {
    'southern_village_raided': (64, 24, 64),
    'southern_village_rebuilt': (80, 28, 80),
    'foggy_swamp_village': (72, 30, 72),
    'banyan_grove_tree': (96, 52, 96),
    'fire_nation_prison': (27, 14, 21),
}


def _check():
    import os
    import sys
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import water_nbt as W
    for row in ROWS:
        assert row['terrain'] in ('none', 'bury', 'beard_thin', 'beard_box')
        assert 0 <= row['separation'] < row['spacing'] <= 4096
        if row['exclusion']:
            assert 1 <= row['exclusion'][1] <= 16
        for template, weight in row['templates']:
            assert 1 <= weight <= 150
            name = template.split('/')[-1]
            t = W.read_template(os.path.join(W.STRUCTURES, name + '.nbt'))
            assert tuple(t['size']) == SIZES[name], (name, t['size'])
            assert t['size'][0] <= 112 and t['size'][2] <= 112, name      # WW-S1
        print(row['name'], row['templates'], row['exclusion'])


if __name__ == '__main__':
    _check()
