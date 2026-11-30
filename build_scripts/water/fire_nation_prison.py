"""The Fire Nation waterbender prison ruin (water spec section 2.3; ruling P-7; AM-25, AM-19).

Canon: bloodbending was invented by Hama in a Fire Nation prison built to hold waterbenders --
the captives were kept in cages lifted off the ground, away from any water they could bend.
The only source of Hama's scroll in the game is the chest in her cell here, and only while the
server config bloodbending.enabled is true (the loot table's avatarbending:bloodbending_enabled
condition, Task 7).

Block translation: a small, half-collapsed red-and-black stone keep in a hot biome; iron-bar
cages raised on stone pillars and chained to dark timber beams that still span the hall (AM-19:
every chain hangs from a real beam, and each beam rests on wall that still stands); a guard room
with Fire Nation red banners and a cold brazier; Hama's cell at the far end. Rubble lies under
the broken wall tops. NOT ONE WATER BLOCK -- the script asserts it -- because the prison's whole
design was to keep water away from its inmates.

Size stays as planned (27 x 14 x 21, P-7: a small ruin). Placement row (worldgen_rows_villages.py)
adds the AM-19 exclusion zone from avatarbending:caldera_town.

    python build_scripts/water/fire_nation_prison.py     # writes fire_nation_prison.nbt
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W
import village_kit as K

SIZE = (27, 14, 21)
LOOT = 'avatarbending:chests/water/fire_nation_prison'
# One hue family per surface (skill rule: mixing blocks ~60 luma apart reads as a chessboard);
# the Fire Nation red comes as horizontal bands, not as speckle.
WALL = [('minecraft:polished_blackstone_bricks', 4), ('minecraft:cracked_polished_blackstone_bricks', 2),
        ('minecraft:blackstone', 1)]
RED_BAND_Y = (3, 7)
FLOOR = [('minecraft:polished_blackstone', 3), ('minecraft:blackstone', 2), ('minecraft:basalt', 1)]
HAMA_CHEST = (23, 5, 10)
DRY = ('water', 'ice', 'kelp', 'seagrass', 'snow', 'cauldron')
CAGES = ((11, 2), (15, 2), (11, 15), (15, 15))
BEAM_Y = 10
BEAM_X = (12, 16)                    # one beam over each row pair of cages, wall to wall in z


def keep(b):
    """The keep's shell, x 0..26, z 0..20: walls to y 9, broken away by noise near the top --
    except the four columns that carry the beams, which still stand to the beam."""
    W.fill_tex(b, 0, 0, 0, 26, 0, 20, FLOOR, 111)
    for x in range(27):
        for z in range(21):
            if not (x in (0, 26) or z in (0, 20)):
                W.hollow(b, x, 1, z, x, 9, z)
                continue
            bearing = x in BEAM_X and z in (0, 20)
            for y in range(1, 10):
                ruined = y >= 6 and W.noise(x, y, z, 112) < 0.35 + 0.1 * (y - 6) and not bearing
                block = 'minecraft:red_nether_bricks' if y in RED_BAND_Y else W.tex(WALL, x, y, z, 113)
                W.put(b, (x, y, z), 'minecraft:air' if ruined else block)
            if bearing:
                W.put(b, (x, BEAM_Y, z), 'minecraft:polished_blackstone_bricks')
                W.put(b, (x, BEAM_Y + 1, z), 'minecraft:chiseled_polished_blackstone')
    # a partial roof: only the guard-room end survived
    W.fill_tex(b, 1, 10, 1, 8, 10, 19, WALL, 114)
    W.hollow(b, 4, 1, 20, 6, 4, 20)               # the broken gate, into the guard room
    # an interior wall splits the guard room (x 1..8) from the cell hall
    for z in range(1, 20):
        for y in range(1, 7):
            if not (9 <= z <= 11 and y <= 3):
                W.put(b, (9, y, z), W.tex(WALL, 9, y, z, 115))


def beams(b):
    """Dark timber beams spanning the cell hall from wall to wall, the cages' chains hung from
    them (AM-19). Each beam end sits in a standing wall column at z 0 and z 20."""
    for x in BEAM_X:
        for z in range(0, 21):
            if z in (0, 20):
                continue
            W.log(b, (x, BEAM_Y, z), 'minecraft:dark_oak_log', 'z')


def rubble(b):
    """Fallen stone under the broken wall tops: slabs and loose blackstone along the foot of the
    walls, inside and out, thinning away from the wall."""
    for x in range(27):
        for z in range(21):
            if x in (0, 26) or z in (0, 20):
                continue
            near = min(x, 26 - x, z, 20 - z)
            if near > 2 or (x, 1, z) in b and b[(x, 1, z)][0] != 'minecraft:air':
                continue
            if W.noise(x, 0, z, 116) < 0.22 / near:
                W.put(b, (x, 1, z), W.tex([('minecraft:polished_blackstone_brick_slab', 2),
                                           ('minecraft:blackstone_slab', 1)], x, 1, z, 117),
                      {'type': 'bottom', 'waterlogged': 'false'})


def guard_room(b):
    for z in (4, 16):
        W.put(b, (1, 5, z), 'minecraft:red_wall_banner', {'facing': 'east'}, {'id': 'minecraft:banner'})
    W.put(b, (8, 5, 10), 'minecraft:red_wall_banner', {'facing': 'west'}, {'id': 'minecraft:banner'})
    W.put(b, (4, 1, 10), 'minecraft:campfire', {'lit': 'false', 'signal_fire': 'false',
                                                'facing': 'north', 'waterlogged': 'false'})
    for x, z in ((3, 9), (5, 9), (3, 11), (5, 11)):
        W.put(b, (x, 1, z), 'minecraft:polished_blackstone_brick_wall', {
            'up': 'true', 'north': 'none', 'south': 'none', 'east': 'none', 'west': 'none',
            'waterlogged': 'false'})
    W.put(b, (2, 1, 2), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    W.put(b, (2, 1, 3), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})


def cage(b, x0, z0):
    """A 3x3 iron-bar cage lifted three blocks off the floor on a stone pillar, chained to the
    beam overhead: the waterbender cages, kept dry and off the ground."""
    W.fill(b, x0 + 1, 1, z0 + 1, x0 + 1, 3, z0 + 1, 'minecraft:polished_blackstone_bricks')
    W.fill(b, x0, 4, z0, x0 + 2, 4, z0 + 2, 'minecraft:polished_blackstone')
    for x in range(x0, x0 + 3):
        for z in range(z0, z0 + 3):
            for y in (5, 6):
                if x in (x0, x0 + 2) or z in (z0, z0 + 2):
                    W.put(b, (x, y, z), 'minecraft:iron_bars')
            W.put(b, (x, 7, z), 'minecraft:polished_blackstone_slab', {'type': 'bottom',
                                                                     'waterlogged': 'false'})
    for y in range(8, BEAM_Y):
        W.put(b, (x0 + 1, y, z0 + 1), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})


def hama_cell(b):
    """The last cage, larger, where Hama waited out the dry years: her scroll's only chest."""
    x0, z0 = 21, 8
    W.fill(b, x0, 1, z0, x0 + 4, 3, z0 + 4, 'minecraft:polished_blackstone_bricks')
    W.fill(b, x0, 4, z0, x0 + 4, 4, z0 + 4, 'minecraft:polished_blackstone')
    for x in range(x0, x0 + 5):
        for z in range(z0, z0 + 5):
            for y in (5, 6, 7):
                edge = x in (x0, x0 + 4) or z in (z0, z0 + 4)
                W.put(b, (x, y, z), 'minecraft:iron_bars' if edge else 'minecraft:air')
    W.hollow(b, x0, 5, z0 + 2, x0, 6, z0 + 2)     # its door, bent open
    W.chest(b, HAMA_CHEST, 'west', LOOT)
    for k in range(3):                            # steps up to the cell floor
        W.stair(b, (x0 - 1 - k, 4 - k, z0 + 2), 'minecraft:polished_blackstone_brick_stairs', 'east')
        W.fill(b, x0 - 1 - k, 1, z0 + 2, x0 - 1 - k, 3 - k, z0 + 2, 'minecraft:polished_blackstone_bricks')


def assert_chains_hang_from_beams(b):
    """AM-19: every chain column ends under a beam, and every beam end rests on a wall."""
    bad = []
    for (x, y, z), v in b.items():
        if v[0] != 'minecraft:chain':
            continue
        top = y
        while b.get((x, top + 1, z), ('',))[0] == 'minecraft:chain':
            top += 1
        above = b.get((x, top + 1, z))
        if not above or 'log' not in above[0] and 'bricks' not in above[0]:
            bad.append(((x, y, z), above and above[0]))
    for x in BEAM_X:
        for z in (0, 20):
            col = [b.get((x, y, z), ('minecraft:air',))[0] for y in range(1, BEAM_Y + 1)]
            if 'minecraft:air' in col:
                bad.append(('beam end unsupported', (x, z)))
    if bad:
        raise AssertionError('chains / beams not supported: %s' % bad[:5])


def main():
    b = {}
    keep(b)
    beams(b)
    guard_room(b)
    for x0, z0 in CAGES:
        cage(b, x0, z0)
    hama_cell(b)
    rubble(b)
    W.auto_connect(b)
    W.assert_absent(b, 'fire_nation_prison', DRY)
    assert_chains_hang_from_beams(b)
    K.assert_ladders_backed(b, 'fire_nation_prison')
    chests = [p for p, v in b.items() if v[0] == 'minecraft:chest']
    assert chests == [HAMA_CHEST], chests
    assert b[HAMA_CHEST][2]['LootTable'] == LOOT
    W.print_census(b, 'fire_nation_prison')
    W.save(os.path.join(W.STRUCTURES, 'fire_nation_prison.nbt'), b, SIZE)
    # AM-26: no living NPCs in the ruin; the key is written (empty) so the NPC lane sees it was
    # considered -- Hama is a memory here, not a spawn.
    W.write_npc_points('fire_nation_prison', [])


if __name__ == '__main__':
    main()
