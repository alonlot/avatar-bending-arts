"""The Fire Nation waterbender prison ruin (water spec section 2.3; ruling P-7; AM-25, AM-19).

Canon: bloodbending was invented by Hama in a Fire Nation prison built to hold waterbenders --
the captives were kept in cages lifted off the ground, away from any water they could bend.
The only source of Hama's scroll in the game is the chest in her cell here, and only while the
server config bloodbending.enabled is true (the loot table's avatarbending:bloodbending_enabled
condition, Task 7).

Block translation (reads as Fire Nation, not as a Nether fortress): a dark-grey deepslate keep
with a stone-brick plinth and thin red bands; the south face is a gatehouse tower with a dark
red hip roof, upswept corner horns, a gold ridge cap and a big red-and-gold three-tongued flame
over the gate; a guard room on the west wing with a second red hip roof; a tall watchtower at the
south-east corner; the outer wall steps down in stages. The courtyard is open to the sky: eight
iron-bar cages hang on chains from dark-oak beams, high above a dry stone floor (AM-19: every
chain hangs from a real beam, each beam rests on a wall pylon that still stands), and Hama's
larger cell sits on a plinth at the east. NOT ONE WATER BLOCK -- the script asserts it --
because the prison's whole design was to keep water away from its inmates.

Size stays as planned (27 x 14 x 21, P-7: a small ruin; declared explicitly in the template).
Placement row (worldgen_rows_villages.py) adds the AM-19 exclusion zone from caldera_town.

    python build_scripts/water/fire_nation_prison.py     # writes fire_nation_prison.nbt
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W
import village_kit as K

SIZE = (27, 14, 21)
LOOT = 'avatarbending:chests/water/fire_nation_prison'
# One hue family per surface (mixes stay inside ~40 luma); Fire Nation red comes as bands, roofs
# and the insignia, never as speckle.
WALL = [('minecraft:deepslate_bricks', 6), ('minecraft:cracked_deepslate_bricks', 2),
        ('minecraft:polished_deepslate', 2)]
PLINTH = [('minecraft:deepslate_bricks', 4), ('minecraft:polished_deepslate', 2)]
FLOOR = [('minecraft:deepslate_tiles', 4), ('minecraft:cracked_deepslate_tiles', 3),
         ('minecraft:cobbled_deepslate', 1)]
COPING = 'minecraft:polished_blackstone_bricks'
RED = 'minecraft:red_nether_bricks'
RED_BAND_Y = 4
HAMA_CELL = (20, 6)                      # x0, z0 of the 5x5 cell
HAMA_CHEST = (22, 5, 8)
DRY = ('water', 'ice', 'kelp', 'seagrass', 'snow', 'cauldron')
BEAM_Y = 12
BEAM_Z = (3, 8, 13)
PYLON_W, PYLON_E = 10, 25            # beams run along x from the west pylon to the east wall
BEAM_X = (11, 24)
CAGES = ((12, 3), (16, 3), (20, 3), (12, 8), (16, 8), (12, 13), (16, 13), (20, 13))  # centre x, z
GATE_TOWER = (11, 15, 17, 19)            # x0 z0 x1 z1
WATCHTOWER = (21, 15, 25, 19)
GUARD = (1, 11, 8, 19)


def in_rect(x, z, r):
    return r[0] <= x <= r[2] and r[1] <= z <= r[3]


def wall_height(x, z):
    """Stepped outer wall: it drops in stages away from the towers."""
    if z == 1:
        return 9 - (x - 1) // 6
    if x == 25:
        return min(9, 5 + (z - 1) // 3)
    if x == 1:
        return 7 if z >= 11 else 8 - (z - 1) // 5
    if z == 19:
        return 7 if x <= 8 else 6
    return None


def wall_block(x, y, z, h, ruin):
    if ruin and y >= max(6, h - 2) and W.noise(x, y, z, 112) < 0.3 + 0.1 * (y - (h - 2)):
        return 'minecraft:air'
    if y == RED_BAND_Y:
        return RED
    if y <= 2:
        return W.tex(PLINTH, x, y, z, 118)
    if y == h:
        return COPING
    return W.tex(WALL, x, y, z, 113)


def column(b, x, z, h, ruin=False):
    for y in range(1, h + 1):
        W.put(b, (x, y, z), wall_block(x, y, z, h, ruin))


def box_walls(b, r, h, ruin=False):
    for x in range(r[0], r[2] + 1):
        for z in range(r[1], r[3] + 1):
            if x in (r[0], r[2]) or z in (r[1], r[3]):
                column(b, x, z, h, ruin)


def keep(b):
    """The compound: floor platform, open courtyard, stepped ring wall, beam pylons."""
    W.fill_tex(b, 0, 0, 0, 26, 0, 20, FLOOR, 111)
    W.hollow(b, 2, 1, 2, 24, 13, 18)
    for x in range(1, 26):
        for z in range(1, 20):
            h = wall_height(x, z)
            if h is None or in_rect(x, z, GATE_TOWER) or in_rect(x, z, WATCHTOWER):
                continue
            column(b, x, z, h, ruin=True)
    # beam pylons: west free-standing buttresses, east in the standing east wall (AM-19)
    for z in BEAM_Z:
        for x in (PYLON_W, PYLON_E):
            for y in range(1, BEAM_Y + 1):
                blk = COPING if y == BEAM_Y else W.tex(WALL, x, y, z, 119)
                W.put(b, (x, y, z), RED if y == RED_BAND_Y else blk)
            W.put(b, (x, BEAM_Y + 1, z), 'minecraft:chiseled_polished_blackstone')
        for dz in (-1, 1):
            column(b, PYLON_W, z + dz, 5 - (1 if dz > 0 else 0), ruin=False)


def hip_roof(b, r, y):
    """Dark-red hip roof from the eave rectangle r=(x0,z0,x1,z1) at height y. The corners throw up
    a two-block horn (sharp upswept eaves); the topmost small rectangle is a gold ridge cap."""
    x0, z0, x1, z1 = r
    first = True
    while True:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                W.put(b, (x, y, z), RED)
        for x in range(x0, x1 + 1):
            W.stair(b, (x, y, z0), 'minecraft:red_nether_brick_stairs', 'north')
            W.stair(b, (x, y, z1), 'minecraft:red_nether_brick_stairs', 'south')
        for z in range(z0, z1 + 1):
            W.stair(b, (x0, y, z), 'minecraft:red_nether_brick_stairs', 'west')
            W.stair(b, (x1, y, z), 'minecraft:red_nether_brick_stairs', 'east')
        for (cx, cz, f, s) in ((x0, z0, 'north', 'outer_left'), (x1, z0, 'north', 'outer_right'),
                               (x1, z1, 'south', 'outer_left'), (x0, z1, 'south', 'outer_right')):
            W.stair(b, (cx, y, cz), 'minecraft:red_nether_brick_stairs', f, shape=s)
            if first:
                W.put(b, (cx, y + 1, cz), RED)
                W.stair(b, (cx, y + 2, cz), 'minecraft:red_nether_brick_stairs', f, shape=s)
        first = False
        iw, idp = x1 - x0 - 1, z1 - z0 - 1
        if iw <= 0 or idp <= 0:
            break
        if min(iw, idp) <= 2:
            W.fill(b, x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, 'minecraft:gold_block')
            break
        x0, z0, x1, z1, y = x0 + 1, z0 + 1, x1 - 1, z1 - 1, y + 1


def gate_tower(b):
    x0, z0, x1, z1 = GATE_TOWER
    W.hollow(b, x0 + 1, 1, z0 + 1, x1 - 1, 9, z1 - 1)
    box_walls(b, GATE_TOWER, 9)
    W.fill_tex(b, x0, 10, z0, x1, 10, z1, WALL, 120)         # roof deck
    W.hollow(b, 13, 1, z1, 15, 3, z1)                         # the broken gate
    W.hollow(b, 13, 1, z0, 15, 3, z0)                         # and its courtyard side
    W.fill(b, 12, 4, z1, 16, 4, z1, RED)                      # lintel
    for x in range(13, 16):                                   # approach steps
        W.stair(b, (x, 1, 20), 'minecraft:stone_brick_stairs', 'south')
    flame(b, 12, z1)
    for x in (11, 17):
        W.put(b, (x, 6, z1 + 1), 'minecraft:red_wall_banner', {'facing': 'south'}, {'id': 'minecraft:banner'})
    hip_roof(b, (x0 - 1, z0 - 1, x1 + 1, z1 + 1), 11)


def flame(b, x0, z):
    """Original stylised three-tongued flame, 5 wide x 6 tall, red with a gold core, gold tips and
    a gold base, set flush in the gate-tower face (y 5..10)."""
    rows = ['..G..',      # y10
            'G.R.G',      # y9
            'R.R.R',      # y8
            'RRGRR',      # y7
            '.RRR.',      # y6
            'GGGGG']      # y5
    for i, row in enumerate(rows):
        y = 10 - i
        for j, c in enumerate(row):
            blk = {'G': 'minecraft:gold_block', 'R': 'minecraft:red_concrete',
                   '.': 'minecraft:deepslate_tiles'}[c]
            W.put(b, (x0 + j, y, z), blk)


def guard_room(b):
    x0, z0, x1, z1 = GUARD
    W.hollow(b, x0 + 1, 1, z0 + 1, x1 - 1, 7, z1 - 1)
    box_walls(b, GUARD, 7)
    W.hollow(b, x1, 1, 15, x1, 3, 15)                         # door to the yard
    hip_roof(b, (x0 - 1, z0 - 1, x1 + 1, z1 + 1), 8)
    for z in (13, 17):
        W.put(b, (2, 5, z), 'minecraft:red_wall_banner', {'facing': 'east'}, {'id': 'minecraft:banner'})
    W.put(b, (5, 5, 12), 'minecraft:red_wall_banner', {'facing': 'south'}, {'id': 'minecraft:banner'})
    W.put(b, (4, 1, 15), 'minecraft:campfire', {'lit': 'false', 'signal_fire': 'false',
                                                'facing': 'north', 'waterlogged': 'false'})
    for x, z in ((3, 14), (5, 14), (3, 16), (5, 16)):
        W.put(b, (x, 1, z), 'minecraft:polished_deepslate_wall', {
            'up': 'true', 'north': 'none', 'south': 'none', 'east': 'none', 'west': 'none',
            'waterlogged': 'false'})
    W.put(b, (2, 1, 18), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    W.put(b, (3, 1, 18), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})


def watchtower(b):
    x0, z0, x1, z1 = WATCHTOWER
    W.hollow(b, x0 + 1, 1, z0 + 1, x1 - 1, 12, z1 - 1)
    box_walls(b, WATCHTOWER, 12)
    for x in range(x0, x1 + 1):                               # red bands and the broken crown
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                W.put(b, (x, 9, z), RED)
                if (x + z) % 2 == 0 and W.noise(x, 13, z, 121) > 0.25:
                    W.put(b, (x, 13, z), COPING)
    W.hollow(b, x0, 1, 17, x0, 3, 17)                         # door to the yard
    for (x, y, z) in ((23, 7, z1), (23, 11, z1), (x0, 7, 17), (x0, 11, 17), (x1, 7, 17), (x1, 11, 17),
                      (23, 7, z0), (23, 11, z0)):
        W.put(b, (x, y, z), 'minecraft:iron_bars')


def beams(b):
    """Dark timber beams spanning the yard from the west pylon to the east wall (AM-19)."""
    for z in BEAM_Z:
        for x in range(BEAM_X[0], BEAM_X[1] + 1):
            W.log(b, (x, BEAM_Y, z), 'minecraft:dark_oak_log', 'x')


def rubble(b):
    pal = [('minecraft:deepslate_brick_slab', 2), ('minecraft:cobbled_deepslate_slab', 1)]
    for x in range(2, 25):
        for z in range(2, 19):
            near = min(x - 1, 25 - x, z - 1, 19 - z)
            if near > 2 or b.get((x, 1, z), ('minecraft:air',))[0] != 'minecraft:air':
                continue
            if W.noise(x, 0, z, 116) < 0.22 / near:
                W.put(b, (x, 1, z), W.tex(pal, x, 1, z, 117), {'type': 'bottom', 'waterlogged': 'false'})


def cage(b, xc, zc):
    """A 3x3 iron-bar cage hanging on a double chain from the beam overhead, floor four blocks
    above the dry stone yard: the waterbender cages, kept off the ground."""
    for x in range(xc - 1, xc + 2):
        for z in range(zc - 1, zc + 2):
            W.put(b, (x, 5, z), 'minecraft:polished_blackstone')
            W.put(b, (x, 9, z), 'minecraft:polished_blackstone_slab', {'type': 'top', 'waterlogged': 'false'})
            if x in (xc - 1, xc + 1) or z in (zc - 1, zc + 1):
                for y in (6, 7, 8):
                    W.put(b, (x, y, z), 'minecraft:iron_bars')
    for y in range(10, BEAM_Y):
        W.put(b, (xc, y, zc), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})


def hama_cell(b):
    """The last cage, larger, on a plinth, where Hama waited out the dry years: the only chest."""
    x0, z0 = HAMA_CELL
    W.fill(b, x0, 1, z0, x0 + 4, 3, z0 + 4, 'minecraft:polished_deepslate')
    W.fill(b, x0, 4, z0, x0 + 4, 4, z0 + 4, 'minecraft:polished_blackstone')
    for x in range(x0, x0 + 5):
        for z in range(z0, z0 + 5):
            for y in (5, 6, 7):
                edge = x in (x0, x0 + 4) or z in (z0, z0 + 4)
                W.put(b, (x, y, z), 'minecraft:iron_bars' if edge else 'minecraft:air')
    W.hollow(b, x0, 5, z0 + 2, x0, 6, z0 + 2)     # its door, bent open
    W.chest(b, HAMA_CHEST, 'west', LOOT)
    for k in range(3):                            # steps up to the cell floor
        W.stair(b, (x0 - 1 - k, 4 - k, z0 + 2), 'minecraft:stone_brick_stairs', 'east')
        W.fill(b, x0 - 1 - k, 1, z0 + 2, x0 - 1 - k, 3 - k, z0 + 2, 'minecraft:stone_bricks')


def assert_chains_hang_from_beams(b):
    """AM-19: every chain column ends under a dark-oak beam log, and each beam is unbroken to a
    pylon / wall column that stands from the floor to the beam."""
    bad = []
    solid = lambda p: b.get(p, ('minecraft:air',))[0] not in ('minecraft:air',)
    for (x, y, z), v in b.items():
        if v[0] != 'minecraft:chain':
            continue
        top = y
        while b.get((x, top + 1, z), ('',))[0] == 'minecraft:chain':
            top += 1
        above = b.get((x, top + 1, z))
        if not above or 'dark_oak_log' not in above[0]:
            bad.append(((x, y, z), above and above[0]))
            continue
        for step in (-1, 1):
            xx = x
            while b.get((xx, top + 1, z), ('',))[0] == 'minecraft:dark_oak_log':
                xx += step
            if not all(solid((xx, yy, z)) for yy in range(1, top + 2)):
                bad.append(('beam end unsupported', (xx, z)))
    for z in BEAM_Z:
        for x in (PYLON_W, PYLON_E):
            if not all(solid((x, y, z)) for y in range(1, BEAM_Y + 1)):
                bad.append(('pylon broken', (x, z)))
    if bad:
        raise AssertionError('chains / beams not supported: %s' % bad[:5])


def main():
    b = {}
    keep(b)
    guard_room(b)
    gate_tower(b)
    watchtower(b)
    beams(b)
    for xc, zc in CAGES:
        cage(b, xc, zc)
    hama_cell(b)
    rubble(b)
    W.auto_connect(b)
    W.assert_absent(b, 'fire_nation_prison', DRY)
    assert_chains_hang_from_beams(b)
    K.assert_ladders_backed(b, 'fire_nation_prison')
    chests = [p for p, v in b.items() if v[0] == 'minecraft:chest']
    assert chests == [HAMA_CHEST], chests
    assert b[HAMA_CHEST][2]['LootTable'] == LOOT
    assert max(p[1] for p in b) <= 13 and all(0 <= p[0] < 27 and 0 <= p[2] < 21 for p in b)
    assert sum(1 for v in b.values() if v[0] == 'minecraft:chain') == 2 * len(CAGES)
    W.print_census(b, 'fire_nation_prison')
    W.save(os.path.join(W.STRUCTURES, 'fire_nation_prison.nbt'), b, SIZE)
    # AM-26: no living NPCs in the ruin; the key is written (empty) so the NPC lane sees it was
    # considered -- Hama is a memory here, not a spawn.
    W.write_npc_points('fire_nation_prison', [])


if __name__ == '__main__':
    main()
