"""Self-test for water_nbt.py: round trip, size guard, connection pass, melt and absence checks.

    python build_scripts/water/test_water_nbt.py
"""
import os
import sys
import tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W


def expect_raises(fn, label):
    try:
        fn()
    except (AssertionError, ValueError):
        return
    raise SystemExit('FAIL: %s did not raise' % label)


def main():
    b = {}
    W.fill(b, 0, 0, 0, 3, 0, 3, 'minecraft:packed_ice')
    W.put(b, (1, 1, 1), 'minecraft:oak_fence')
    W.put(b, (2, 1, 1), 'minecraft:oak_fence')
    W.chest(b, (0, 1, 0), 'south', 'avatarbending:chests/water/agna_qela_novice')
    W.auto_connect(b)
    assert b[(1, 1, 1)][1]['east'] == 'true', b[(1, 1, 1)]
    assert b[(1, 1, 1)][1]['west'] == 'false', b[(1, 1, 1)]

    path = os.path.join(tempfile.mkdtemp(), 't.nbt')
    W.write_nbt(path, W.build_template(b, (4, 3, 4), [W.item_frame(3, 1, 3, 'north', 'minecraft:bone')]))
    root = W.read_template(path)
    assert root['size'] == [4, 3, 4], root['size']
    assert root['DataVersion'] == 3465
    names = {p['Name'] for p in root['palette']}
    assert 'minecraft:chest' in names and 'minecraft:oak_fence' in names, names
    chests = [x for x in root['blocks'] if 'nbt' in x]
    assert chests[0]['nbt']['LootTable'] == 'avatarbending:chests/water/agna_qela_novice'
    assert root['entities'][0]['nbt']['id'] == 'minecraft:item_frame'

    expect_raises(lambda: W.build_template({(4, 0, 0): ('minecraft:stone', None, None)}, (4, 1, 1)),
                  'out-of-size block')

    melt = {}
    W.put(melt, (0, 0, 0), 'minecraft:ice')
    W.lantern(melt, (2, 0, 0))
    expect_raises(lambda: W.assert_no_melting(melt, 'melt'), 'lantern two blocks from ice')
    safe = {}
    W.put(safe, (0, 0, 0), 'minecraft:ice')
    W.lantern(safe, (2, 0, 0), soul=True)
    W.assert_no_melting(safe, 'soul lantern next to ice')
    expect_raises(lambda: W.assert_absent(melt, 'swamp', ('ice',)), 'ice in a no-ice build')
    assert W.noise(1, 2, 3, 4) == W.noise(1, 2, 3, 4)

    assert 'avatarbending:ice_dodging_start' in W.PLAN_B_PENDING
    assert W.pending_plan_b({(0, 0, 0): ('avatarbending:spirit_oasis_spring', None, None),
                             (1, 0, 0): ('minecraft:stone', None, None)}) == ['avatarbending:spirit_oasis_spring']

    npc_json = os.path.join(tempfile.mkdtemp(), 'npc_points.json')
    pts = W.npc_point([], 3, 4, 5, 'pakku', 'south')
    W.write_npc_points('agna_qela', pts, npc_json)
    W.write_npc_points('southern_village', W.npc_point([], 1, 2, 3, 'elder', 'east'), npc_json)
    W.write_npc_points('agna_qela', W.npc_point(W.npc_point([], 9, 9, 9, 'guard', 'north'),
                                                3, 4, 5, 'pakku', 'south'), npc_json)
    import json
    merged = json.load(open(npc_json, encoding='utf-8'))
    assert set(merged) == {'agna_qela', 'southern_village'}, merged
    assert [p['role'] for p in merged['agna_qela']] == ['guard', 'pakku'], merged
    assert merged['southern_village'][0] == {'x': 1, 'y': 2, 'z': 3, 'role': 'elder', 'facing': 'east'}
    expect_raises(lambda: W.npc_point([], 0, 0, 0, 'chief', 'up'), 'npc facing up')
    pool = {}
    W.fill(pool, 0, 0, 0, 4, 0, 4, 'minecraft:packed_ice')
    W.fill(pool, 0, 1, 0, 4, 2, 4, 'minecraft:packed_ice')
    for x in range(1, 4):
        for z in range(1, 4):
            W.water(pool, (x, 1, z))
    W.assert_water_contained(pool, (5, 3, 5), 'closed pool')
    edge = dict(pool)
    W.fill(edge, 0, 1, 0, 0, 1, 4, 'minecraft:water')
    expect_raises(lambda: W.assert_water_contained(edge, (5, 3, 5), 'edge'), 'water on the boundary')
    hole = dict(pool)
    del hole[(4, 1, 2)]
    expect_raises(lambda: W.assert_water_contained(hole, (5, 3, 5), 'hole'), 'unlisted neighbour')
    airy = dict(pool)
    W.put(airy, (4, 1, 2), 'minecraft:air')
    expect_raises(lambda: W.assert_water_contained(airy, (5, 3, 5), 'air'), 'air neighbour')
    floorless = dict(pool)
    del floorless[(2, 0, 2)]
    expect_raises(lambda: W.assert_water_contained(floorless, (5, 3, 5), 'floor'), 'unlisted floor')
    waterlogged = dict(pool)
    W.put(waterlogged, (2, 2, 2), 'minecraft:stone_brick_slab', {'type': 'bottom', 'waterlogged': 'true'})
    del waterlogged[(3, 2, 2)]
    expect_raises(lambda: W.assert_water_contained(waterlogged, (5, 3, 5), 'waterlogged'),
                  'waterlogged slab with open sides')
    kerb = dict(pool)
    W.put(kerb, (4, 1, 2), 'minecraft:smooth_quartz_slab', {'type': 'bottom'})
    expect_raises(lambda: W.assert_water_contained(kerb, (5, 3, 5), 'kerb'), 'slab neighbour leaks')
    W.put(kerb, (4, 1, 2), 'minecraft:quartz_block')
    W.assert_water_contained(kerb, (5, 3, 5), 'full block kerb')
    print('water_nbt self-test OK')


if __name__ == '__main__':
    main()
