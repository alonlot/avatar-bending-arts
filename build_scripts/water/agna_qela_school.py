"""Pakku's waterbending school and the healing huts (water spec sections 2.2 and 3; AM-21).

School, canon: an open ice courtyard with training targets and a water channel, where the
master drills the scroll form. Here: a sunken courtyard ringed by ice walls with pointed-arch
openings, spectator steps climbing the east side, a lit water channel along the west side, the
master's lectern on a dais under a whale-bone arch at the north, and the eight posture targets on
plinths in a ring (one per posture, 45 degrees apart clockwise from north, so the lit target
visibly travels round the courtyard). Mechanism contract (Task 3/10): exactly 8
`training_target[posture=0..7,lit=false]` within 20 blocks horizontally and 4 vertically of the
one `masters_lectern[facing]`.

Healing huts, canon: "small classroom-like structures, housing mannequins with human chi paths
carved into them". Here: a small domed ice hut with a flat north wall carrying the mannequin board
(head block, six route nodes, four branch stubs). AM-17: the dome starts two layers above the
mannequin head, so the head is never inside the roof. Mechanism contract (Task 4/10): one
`chi_path_mannequin[facing]`, ten `chi_path_node[step,branch,lit]` (route steps 0..5 contiguous,
4 branches) within 6 blocks of it.

Piece y=0 is the ground layer; walk level is y 1.

    python build_scripts/water/agna_qela_school.py     # writes pieces/pakku_school.nbt
                                                        #    and pieces/healing_hut.nbt
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W
import agna_qela_style as A

SCHOOL_SIZE = (19, 13, 28)
HUT_SIZE = (9, 15, 10)
NOVICE_LOOT = A.NOVICE_LOOT
CENTER = (8, 15)            # the target ring's centre (x, z)
TARGET_RADIUS = 5
LECTERN = (8, 1, 4)

# The carved chi path on the mannequin board (x, y on the wall plane z = 1); hut-local.
MANNEQUIN_HEAD = (4, 5)
ROUTE = [(4, 4), (4, 3), (4, 2), (5, 2), (6, 2), (6, 1)]
BRANCHES = [(3, 4), (5, 4), (3, 2), (5, 1)]
HUT_DOME_BASE = MANNEQUIN_HEAD[1] + 2      # AM-17: first dome layer two above the head


def target_positions():
    """Eight targets on a ring, posture i at 45*i degrees clockwise from north."""
    out = []
    for i in range(8):
        a = math.radians(45 * i)
        out.append((CENTER[0] + round(TARGET_RADIUS * math.sin(a)),
                    CENTER[1] - round(TARGET_RADIUS * math.cos(a))))
    return out


def school_piece():
    b, entities = {}, []
    sx, _, sz = SCHOOL_SIZE
    # courtyard floor: packed ice with a white ring path round the targets
    for x in range(sx):
        for z in range(sz):
            d = math.hypot(x - CENTER[0], z - CENTER[1])
            blk = A.WHITE if abs(d - TARGET_RADIUS) < 0.7 else A.PACKED
            if abs(d - 2.2) < 0.6:
                blk = A.TRIM
            W.put(b, (x, 0, z), blk)
    # outer walls: west and north 5 high with pointed-arch openings, a trim band, snow coping
    for z in range(sz):
        for y in range(1, 6):
            W.put(b, (0, y, z), A.TRIM if y == 4 else A.SNOW)
        W.put(b, (0, 6, z), A.PACKED)
    for x in range(sx):
        for y in range(1, 7):
            W.put(b, (x, y, 0), A.TRIM if y == 5 else A.SNOW)
        W.put(b, (x, 7, 0), A.PACKED)
    for z in range(3, sz - 2, 4):
        A.cut_arch(b, (0, 1, z), 'west', 1, 3, fill=A.PANE)
    # the water channel along the west side, lit from its bed (C-5)
    for z in range(2, sz - 1):
        for x in (1, 2):
            W.put(b, (x, 0, z), 'minecraft:sea_lantern' if (x == 1 and z % 3 == 1) else A.PACKED)
            W.water(b, (x, 1, z))
        W.put(b, (3, 1, z), 'minecraft:smooth_quartz')   # a full kerb block: water cannot seep into a slab
    for x in (1, 2):                             # packed-ice end walls close the channel
        W.put(b, (x, 1, 1), A.PACKED)
        W.put(b, (x, 1, sz - 1), A.PACKED)
    for z in range(2, sz - 1):                   # a full glass block where the arch meets the water
        if b.get((0, 1, z), ('',))[0] == A.PANE:
            W.put(b, (0, 1, z), 'minecraft:light_blue_stained_glass')
    # spectator steps on the east side: four rising rows of benches against the east wall
    for z in range(3, sz - 2):
        for k in range(4):
            x = 14 + k
            for y in range(1, 1 + k + 1):
                W.put(b, (x, y, z), A.PACKED if y < k + 1 else A.SNOW)
            W.slab(b, (x, k + 2, z), 'minecraft:smooth_quartz_slab')
        for y in range(1, 8):
            W.put(b, (18, y, z), A.TRIM if y == 6 else A.SNOW)
        W.put(b, (18, 8, z), A.PACKED)
    for k in range(4):                           # stairs onto the steps at both ends
        for z in (3, sz - 3):
            W.stair(b, (14 + k, k + 1, z), A.STEP, 'east')
    # the master's dais and lectern under a whale-bone arch, a carved ancestor behind
    W.fill(b, 5, 0, 1, 11, 0, 5, A.WHITE)
    W.fill(b, 6, 1, 1, 10, 1, 2, A.PACKED)
    for x in (5, 11):
        for y in range(1, 8):
            W.bone(b, (x, y, 2))
    for x in range(5, 12):
        W.bone(b, (x, 8, 2), 'x')
    for x, y in ((6, 7), (10, 7)):
        W.bone(b, (x, y, 2), 'x')
    W.facing(b, (8, 2, 1), 'avatarbending:carved_ice_ancestor', 'south')
    for x in range(6, 11):
        for y in range(3, 7):
            W.put(b, (x, y, 1), A.SNOW if (x, y) != (8, 4) else A.TRIM)
    W.facing(b, LECTERN, 'avatarbending:masters_lectern', 'south')
    for i, (x, z) in enumerate(target_positions()):
        W.put(b, (x, 1, z), A.PACKED)
        W.put(b, (x, 2, z), 'avatarbending:training_target', {'posture': str(i), 'lit': 'false'})
    # whale-bone entrance arch on the south side, its keystone carved
    for y in range(1, 7):
        W.bone(b, (5, y, sz - 1))
        W.bone(b, (11, y, sz - 1))
    for x in range(5, 12):
        W.bone(b, (x, 7, sz - 1), 'x')
    for x in (6, 10):
        W.bone(b, (x, 6, sz - 1), 'x')
    W.facing(b, (8, 8, sz - 1), 'avatarbending:carved_ice_wave', 'south')
    for x in list(range(3, 5)) + list(range(12, 14)):
        for y in range(1, 3):
            W.put(b, (x, y, sz - 1), A.SNOW)
        W.put(b, (x, 3, sz - 1), A.TRIM)
    for x, z in ((4, 3), (12, 3), (4, sz - 3), (12, sz - 3)):
        W.lantern(b, (x, 1, z), soul=True)
    W.chest(b, (13, 1, 2), 'west', NOVICE_LOOT)
    return b, entities


def healing_hut_piece():
    """A domed ice classroom: a flat north wall with the mannequin board, the dome above it."""
    b, entities = {}, []
    sx, sy, sz = HUT_SIZE
    cx, cz, r = 4, 5, 4
    wall_top = HUT_DOME_BASE - 1
    for dx, dz in A.disc(r):
        x, z = cx + dx, cz + dz
        if not (0 <= z < sz):
            continue
        W.put(b, (x, 0, z), A.PACKED if (dx + dz) % 2 else A.WHITE)
        ringcell = (dx, dz) in set(A.ring(r))
        for y in range(1, wall_top + 1):
            if ringcell:
                W.put(b, (x, y, z), A.PACKED if y == 1 else (A.TRIM if y == wall_top else A.SNOW))
            else:
                W.put(b, (x, y, z), A.AIR)
    # the flat north wall: z = 0 backing, the board on the z = 1 plane
    for x in range(0, sx):
        W.put(b, (x, 0, 0), A.PACKED)
        W.put(b, (x, 0, 1), A.PACKED)
        for y in range(1, wall_top + 1):
            W.put(b, (x, y, 0), A.TRIM if y == wall_top else A.SNOW)
        for y in range(1, wall_top + 1):
            if 1 <= x <= sx - 2:
                W.put(b, (x, y, 1), A.WHITE if 2 <= x <= 6 and y <= 5 else A.SNOW)
    A.dome(b, cx, HUT_DOME_BASE, cz, r, 4, ribs=True)
    # the mannequin board: head block, carved route, dead-end branches
    hx, hy = MANNEQUIN_HEAD
    W.facing(b, (hx, hy, 1), 'avatarbending:chi_path_mannequin', 'south')
    for step, (x, y) in enumerate(ROUTE):
        W.put(b, (x, y, 1), 'avatarbending:chi_path_node',
              {'step': str(step), 'branch': 'false', 'lit': 'false'})
    for x, y in BRANCHES:
        W.put(b, (x, y, 1), 'avatarbending:chi_path_node',
              {'step': '0', 'branch': 'true', 'lit': 'false'})
    # door south with a carving over it, windows east and west
    A.cut_arch(b, (cx, 1, cz + r), 'south', 1, 3)
    W.facing(b, (cx, 4, cz + r), 'avatarbending:carved_ice_ancestor', 'south')
    for x in (cx - r, cx + r):
        W.put(b, (x, 2, cz + 1), A.PANE)
        W.put(b, (x, 3, cz + 1), A.PANE)
    # bed mats and a soul lantern (light 10)
    W.put(b, (2, 1, 7), 'minecraft:white_carpet')
    W.put(b, (6, 1, 7), 'minecraft:white_carpet')
    W.lantern(b, (cx + 2, 1, cz + 2), soul=True)
    W.chest(b, (cx - 2, 1, cz + 3), 'east', NOVICE_LOOT)
    W.auto_connect(b)
    return b, entities


def check_school(b):
    targets = [p for p, v in b.items() if v[0] == 'avatarbending:training_target']
    assert len(targets) == 8, targets
    postures = sorted(int(b[p][1]['posture']) for p in targets)
    assert postures == list(range(8)), postures
    lecterns = [p for p, v in b.items() if v[0] == 'avatarbending:masters_lectern']
    assert len(lecterns) == 1, lecterns
    lx, ly, lz = lecterns[0]
    for (x, y, z) in targets:
        assert abs(x - lx) <= 20 and abs(z - lz) <= 20 and abs(y - ly) <= 4, (x, y, z)
    chests = [v[2]['LootTable'] for v in b.values() if v[0] == 'minecraft:chest']
    assert chests and all(c == NOVICE_LOOT for c in chests), chests


def check_hut(b):
    heads = [p for p, v in b.items() if v[0] == 'avatarbending:chi_path_mannequin']
    assert len(heads) == 1, heads
    hx, hy, hz = heads[0]
    nodes = [(p, v[1]) for p, v in b.items() if v[0] == 'avatarbending:chi_path_node']
    assert len(nodes) == 10, len(nodes)
    for (x, y, z), _ in nodes:
        assert max(abs(x - hx), abs(y - hy), abs(z - hz)) <= 6
    route = sorted((int(p['step']), pos) for pos, p in nodes if p['branch'] == 'false')
    assert [s for s, _ in route] == list(range(6)), route
    for (_, a), (_, c) in zip(route, route[1:]):
        assert sum(abs(i - j) for i, j in zip(a, c)) == 1, 'route not contiguous at %s' % (a,)
    assert sum(1 for _, p in nodes if p['branch'] == 'true') == 4
    # AM-17: nothing of the roof at or below the head's layer above the board, and air in front
    assert b[(hx, hy, hz + 1)][0] == 'minecraft:air', 'the head must face open air'
    dome_cells = [p for p, v in b.items() if p[1] <= hy and v[0] in ('minecraft:snow_block',)
                  and p[2] > 1 and abs(p[0] - hx) <= 1 and p[2] <= 3]
    assert not dome_cells, dome_cells


def main():
    school, s_ent = school_piece()
    W.auto_connect(school)
    W.assert_no_melting(school, 'pakku_school')
    W.assert_water_contained(school, SCHOOL_SIZE, 'pakku_school')
    check_school(school)
    W.assert_surfaces_lit(school, SCHOOL_SIZE, 1, 2, 2, SCHOOL_SIZE[2] - 2, 'school channel',
                          minimum=11, water_only=True)
    W.print_census(school, 'pakku_school', top=12)
    W.save(os.path.join(W.PIECES, 'pakku_school.nbt'), school, SCHOOL_SIZE, s_ent)
    hut, h_ent = healing_hut_piece()
    W.assert_no_melting(hut, 'healing_hut')
    check_hut(hut)
    W.print_census(hut, 'healing_hut', top=12)
    W.save(os.path.join(W.PIECES, 'healing_hut.nbt'), hut, HUT_SIZE, h_ent)


if __name__ == '__main__':
    main()
