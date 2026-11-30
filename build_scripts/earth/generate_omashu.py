"""Omashu -- the rare Earth Kingdom mountain city (earth spec 4, "Mountain City, Omashu variant").

    python build_scripts/earth/generate_omashu.py

Writes src/main/resources/data/avatarbending/structures/earth/omashu.nbt (one rigid jigsaw start
piece) and review sections under build/earth_review/ (palace, chute, gates).

Canon carried into blocks (wiki *Omashu*, *Omashu Royal Palace*, *Omashu delivery system*):
  * a stone spire ringed by a gorge, reachable only by one long narrow stone bridge;
  * built on a number of hills with the palace on the tallest, centred BEHIND the others --
    here three terraces, T1 (entry district), T2, and T3 (the palace hill) set back to the south;
  * stone buildings (stone bricks and andesite) with green tiled roofs (oxidized cut copper),
    pottery workshops and shopfronts in a dense representative district;
  * THREE GATES, massive stone slabs 2 thick and 9 tall (5 ft / 30 ft), no door block, opened
    by bending or not at all: gate 1 at the bridgehead, gate 2 on the T2 wall, gate 3 the
    palace's own front door;
  * the delivery chute: open troughs (stone brick slab floor, stone brick wall sides) with rails,
    spiralling down from the palace hill to the gate plaza; downhill by gravity; uphill only by
    bending a ChuteLiftPad at each loading point (P-19);
  * the palace consists entirely of earthbending-operated doors: a plain, tall, all-rock throne
    room with a simply carved stone throne, and a dueling arena made entirely of earth with
    overlooking balconies. SEALED: review only with the cut sections this script writes.

Deviation (declared in the plan): "thousands of homes" is not buildable -- a dense
representative district ships instead (spec's own wording). The gorge is GRADE (24) blocks deep
and the bridge ~25 long, a scale compromise like the town wall.

Local y=GRADE is the rim and T1 surface; the structure JSON sets start_height -GRADE so that
layer lands on the sampled surface (JigsawPlacement adds start_height to getFirstFreeHeight --
verified with javap). Coordinates: x east, z south; the bridge enters from the NORTH.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import (REVIEW, air, chain, chest, emblem, entity, fill, fill_tex, lantern,
                       noise, put, rail, section, slab, stair, tex, write_structure)
from ek_parts import RANKS, gable_roof, house, lantern_post, street

C = 52                     # centre of the footprint (x and z)
GRADE = 24                 # rim / T1 surface block y
T1, T2, T3 = GRADE, GRADE + 6, GRADE + 12   # terrace surface block y
TOP = T3 + 22              # highest y the template writes (roof cap)
RIM_IN, RIM_OUT = 44.0, 49.5
SPIRE = (28, 26, 76, 78)   # x0, z0, x1, z1 of the spire (T1)
T2BOX = (34, 38, 70, 76)
T3BOX = (38, 50, 66, 74)
PALACE = (40, 52, 64, 72)
AV_X0, AV_X1 = 50, 54      # the avenue / every gate is 5 wide on x 50..54
GATE = 'avatarbending:earthbent_gate'
PAD = 'avatarbending:chute_lift_pad'
LOOT = 'avatarbending:chests/earth_omashu_adept'

ROCK = [('minecraft:stone', 5), ('minecraft:andesite', 3), ('minecraft:tuff', 1),
        ('minecraft:cobblestone', 1)]
CITY_WALL = [('minecraft:stone_bricks', 5), ('minecraft:cracked_stone_bricks', 1),
             ('minecraft:andesite', 1)]
EARTH = [('minecraft:coarse_dirt', 3), ('minecraft:rooted_dirt', 2), ('minecraft:packed_mud', 2),
         ('minecraft:dirt', 2)]
PAVING = RANKS['omashu']['street']


def in_box(x, z, box):
    return box[0] <= x <= box[2] and box[1] <= z <= box[3]


def terrain(b):
    """Rim, gorge (explicit air down to the floor, a stream in a groove), and the solid spire."""
    for x in range(C - 50, C + 50):
        for z in range(C - 50, C + 50):
            r = math.hypot(x - C, z - C)
            if in_box(x, z, SPIRE):
                fill_tex(b, x, 0, z, x, T1, z, ROCK, salt=1)
            elif r < RIM_IN:
                fill_tex(b, x, 0, z, x, 1, z, ROCK, salt=2)
                if 36.0 <= r < 38.0:
                    put(b, (x, 1, z), 'minecraft:water')
                air(b, x, 2, z, x, T3 + 2, z)
            elif r < RIM_OUT:
                fill_tex(b, x, 0, z, x, GRADE, z, ROCK, salt=3)
                put(b, (x, GRADE, z), tex([('minecraft:coarse_dirt', 2), ('minecraft:stone', 3),
                                           ('minecraft:gravel', 1)], x, GRADE, z, 4))


def terraces(b):
    x0, z0, x1, z1 = SPIRE
    fill_tex(b, x0, T1, z0, x1, T1, z1, PAVING, salt=5)
    air(b, x0, T1 + 1, z0, x1, T1 + 6, z1)
    for box, top, salt in ((T2BOX, T2, 6), (T3BOX, T3, 7)):
        bx0, bz0, bx1, bz1 = box
        fill_tex(b, bx0, T1 + 1, bz0, bx1, top - 1, bz1, CITY_WALL, salt=salt)
        fill_tex(b, bx0, top, bz0, bx1, top, bz1, PAVING, salt=salt + 10)
        air(b, bx0, top + 1, bz0, bx1, top + 6, bz1)
    # parapet round the spire edge (the drop into the gorge)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x in (x0, x1) or z in (z0, z1)) and not (z == z0):
                put(b, (x, T1 + 1, z), 'minecraft:stone_brick_wall')


def bridge(b):
    """One long, narrow stone bridge from the rim to gate 1, with a pier in the gorge."""
    z_end = SPIRE[1] - 1
    for z in range(C - 51, z_end + 1):
        fill(b, 51, GRADE - 1, z, 53, GRADE, z, 'minecraft:stone_bricks')
        air(b, 51, GRADE + 1, z, 53, GRADE + 4, z)
        put(b, (50, GRADE + 1, z), 'minecraft:stone_brick_wall')
        put(b, (54, GRADE + 1, z), 'minecraft:stone_brick_wall')
        put(b, (50, GRADE, z), 'minecraft:stone_bricks')
        put(b, (54, GRADE, z), 'minecraft:stone_bricks')
    fill(b, 51, 2, 12, 53, GRADE - 2, 14, 'minecraft:stone_bricks')     # pier in the gorge
    for z in (8, 20):
        lantern_post(b, 50, GRADE, z, post='minecraft:stone_brick_wall')
        lantern_post(b, 54, GRADE, z, post='minecraft:stone_brick_wall')


def gate_wall(b, z0, y_floor, x_from, x_to, salt):
    """A 2-thick city wall across x_from..x_to at z0..z0+1 standing on y_floor, 11 tall, with a
    5 x 9 x 2 earthbent gate slab (90 blocks, under the flood cap 96) on the avenue."""
    fill_tex(b, x_from, y_floor + 1, z0, x_to, y_floor + 11, z0 + 1, CITY_WALL, salt=salt)
    for x in range(x_from, x_to + 1, 2):
        put(b, (x, y_floor + 12, z0), tex(CITY_WALL, x, y_floor + 12, z0, salt + 1))
    fill(b, AV_X0, y_floor + 1, z0, AV_X1, y_floor + 9, z0 + 1, GATE, {'open': 'false'})


def gates(b):
    # Gate 1 at the bridgehead, in the spire's north wall, with a gatehouse and the emblem
    z0 = SPIRE[1]
    gate_wall(b, z0, T1, SPIRE[0], SPIRE[2], salt=20)
    fill_tex(b, AV_X0 - 3, T1 + 12, z0, AV_X1 + 3, T1 + 20, z0 + 1, CITY_WALL, salt=22)
    emblem(b, (AV_X0 + AV_X1) // 2, T1 + 15, z0, 'x', 4,
           'minecraft:chiseled_stone_bricks', 'minecraft:polished_deepslate')
    # Gate 2 on the T2 wall, reached by a grand stair from T1
    z2 = T2BOX[1]
    gate_wall(b, z2, T2, T2BOX[0], T2BOX[2], salt=24)
    for k in range(T2 - T1):
        for x in range(AV_X0, AV_X1 + 1):
            stair(b, (x, T1 + 1 + k, z2 - 6 + k), 'minecraft:stone_brick_stairs', 'south')
            fill(b, x, T1 + 1, z2 - 6 + k, x, T1 + k, z2 - 6 + k, 'minecraft:stone_bricks')
    # ... the gate-2 slab stands on the T2 surface; the stair's top step (T2) meets its foot


def districts(b):
    """Dense representative district on T1 (north strip, west strip) and T2 (north band)."""
    t1 = T1
    # T1 north strip, between the gate-1 wall and the T2 wall
    house(b, 30, 30, 7, 6, 'omashu', 'north', salt=30, y0=t1)
    pottery_workshop(b, 38, 30, t1, salt=31)
    # east of the avenue the chute (leg E) runs along z=28, so these open to the south
    pottery_workshop(b, 59, 30, t1, salt=32, door_side='south')
    house(b, 66, 30, 6, 6, 'omashu', 'south', salt=33, y0=t1)
    # T1 west strip: four narrow stone houses facing the lane at x=33
    for i, z0 in enumerate((40, 48, 56, 64)):
        house(b, 28, z0, 5, 6, 'omashu', 'east', salt=34 + i, y0=t1)
    # T2 north band, between the gate-2 wall and the palace hill
    t2 = T2
    shopfront(b, 36, 41, t2, salt=40)
    house(b, 42, 41, 7, 7, 'omashu', 'east', salt=41, y0=t2)
    pottery_workshop(b, 57, 41, t2, salt=42)
    house(b, 64, 41, 6, 7, 'omashu', 'west', salt=43, y0=t2)
    # stair from T2 up to the palace hill
    for k in range(T3 - T2):
        for x in range(AV_X0, AV_X1 + 1):
            stair(b, (x, T2 + 1 + k, T3BOX[1] - 6 + k), 'minecraft:stone_brick_stairs', 'south')
            fill(b, x, T2 + 1, T3BOX[1] - 6 + k, x, T2 + k, T3BOX[1] - 6 + k, 'minecraft:stone_bricks')
    for (x, y, z) in ((48, T1, 30), (56, T1, 30), (49, T2, 42), (55, T2, 42)):
        lantern_post(b, x, y, z, post='minecraft:stone_brick_wall')


def pottery_workshop(b, x0, z0, y0, salt, door_side='north'):
    """Omashu's pottery workshops: a kiln (furnace), clay, terracotta stock and finished pots."""
    house(b, x0, z0, 7, 6, 'omashu', door_side, salt=salt, y0=y0, furnish=True)
    y = y0 + 1
    put(b, (x0 + 1, y, z0 + 4), 'minecraft:furnace', {'facing': 'east', 'lit': 'false'})
    put(b, (x0 + 1, y + 1, z0 + 4), 'minecraft:furnace', {'facing': 'east', 'lit': 'false'})
    put(b, (x0 + 5, y, z0 + 4), 'minecraft:clay')
    put(b, (x0 + 5, y, z0 + 3), 'minecraft:terracotta')
    put(b, (x0 + 5, y, z0 + 2), 'minecraft:orange_terracotta')
    put(b, (x0 + 4, y, z0 + 4), 'minecraft:decorated_pot', {'facing': 'north', 'waterlogged': 'false'})
    put(b, (x0 + 2, y, z0 + 2), 'minecraft:flower_pot')
    put(b, (x0 + 4, y, z0 + 2), 'minecraft:flower_pot')


def shopfront(b, x0, z0, y0, salt):
    """An open shopfront: stone shell, the street side open under a green awning, barrels."""
    house(b, x0, z0, 5, 6, 'omashu', 'north', salt=salt, y0=y0, furnish=True)
    air(b, x0 + 1, y0 + 1, z0, x0 + 3, y0 + 2, z0)
    for x in range(x0, x0 + 5):
        slab(b, (x, y0 + 4, z0 - 1), 'minecraft:oxidized_cut_copper_slab', 'top')
    put(b, (x0 + 1, y0 + 1, z0 + 4), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    put(b, (x0 + 3, y0 + 1, z0 + 4), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})


# --- the delivery chute --------------------------------------------------------------------------

def trough_cell(b, x, y, z, shape, walls):
    """One trough cell: rail at y on a top-half stone brick slab floor at y-1, stone brick wall
    sides at y on the two cells in `walls`, headroom cleared above."""
    slab(b, (x, y - 1, z), 'minecraft:stone_brick_slab', 'top')
    rail(b, (x, y, z), shape)
    air(b, x, y + 1, z, x, y + 3, z)
    for (wx, wz) in walls:
        if (wx, y, wz) not in b or b[(wx, y, wz)][0] in ('minecraft:air',):
            put(b, (wx, y, wz), 'minecraft:stone_brick_wall')


def pad_cell(b, x, y, z, facing, walls):
    """A loading point: flat rail on a ChuteLiftPad (P-19). facing = the uphill direction."""
    put(b, (x, y - 1, z), PAD, {'facing': facing})
    rail(b, (x, y, z), 'north_south' if facing in ('north', 'south') else 'east_west')
    air(b, x, y + 1, z, x, y + 3, z)
    for (wx, wz) in walls:
        put(b, (wx, y, wz), 'minecraft:stone_brick_wall')


def chute(b):
    """S3 (palace hill) -> leg A down x=36 to S2 (T2) -> leg B down to S1 (T1 south) -> legs C, D,
    E flat round the T1 edge -> S0 at the gate plaza. Legs A/B descend 1 block per 2 (ascending
    rail, flat rail, ...); the cart is pulled downhill by gravity. Returns the pad positions."""
    x = 36
    side = [(35, 0), (37, 0)]

    def w(z):
        return [(35, z), (37, z)]

    # support the upper legs where they run above T2 (a viaduct of stone bricks)
    y = T3 + 1                                    # S3 rail level
    pads = []
    z = T3BOX[1] + 1                              # 51
    fill(b, x - 1, T2 + 1, z - 1, x + 1, y - 2, z + 12, 'minecraft:stone_bricks')
    put(b, (x, y, z - 1), 'minecraft:stone_bricks')             # buffer at the top end
    pad_cell(b, x, y, z, 'north', w(z))
    pads.append((x, y - 1, z))
    put(b, (37, y, z), 'minecraft:air')           # step in from the palace hill margin
    # leg A: 6 drops over 12 cells, T3+1 -> T2+1
    for k in range(T3 - T2):
        z += 1
        trough_cell(b, x, y - 1, z, 'ascending_north', w(z))
        y -= 1
        z += 1
        trough_cell(b, x, y, z, 'north_south', w(z))
    # S2 on T2
    z += 1
    pad_cell(b, x, y, z, 'north', w(z))
    pads.append((x, y - 1, z))
    # leg B: T2+1 -> T1+1, cut down through the T2 terrace (a cutting)
    for k in range(T2 - T1):
        z += 1
        air(b, x - 1, y - 1, z, x + 1, T2 + 2, z)
        trough_cell(b, x, y - 1, z, 'ascending_north', w(z))
        y -= 1
        z += 1
        air(b, x - 1, y, z, x + 1, T2 + 2, z)
        trough_cell(b, x, y, z, 'north_south', w(z))
    # the corner onto the T1 south margin, then S1 facing back (west) toward the corner
    z += 1
    trough_cell(b, x, y, z, 'north_east', [(35, z), (x, z + 1)])
    s1x = x + 1
    pad_cell(b, s1x, y, z, 'west', [(s1x, z - 1), (s1x, z + 1)])
    pads.append((s1x, y - 1, z))
    # leg C: flat east along the south margin
    east_end = SPIRE[2] - 2
    for xx in range(s1x + 1, east_end):
        trough_cell(b, xx, y, z, 'east_west', [(xx, z - 1), (xx, z + 1)])
    trough_cell(b, east_end, y, z, 'north_west', [(east_end + 1, z), (east_end, z + 1)])
    # leg D: flat north along the east strip
    north_end = SPIRE[1] + 2
    for zz in range(z - 1, north_end, -1):
        trough_cell(b, east_end, y, zz, 'north_south', [(east_end - 1, zz), (east_end + 1, zz)])
    trough_cell(b, east_end, y, north_end, 'south_west', [(east_end + 1, north_end), (east_end, north_end - 1)])
    # leg E: flat west along the inside of the gate-1 wall to S0 at the plaza
    s0x = AV_X1 + 4
    for xx in range(east_end - 1, s0x, -1):
        trough_cell(b, xx, y, north_end, 'east_west', [(xx, north_end - 1), (xx, north_end + 1)])
    pad_cell(b, s0x, y, north_end, 'east', [(s0x, north_end - 1), (s0x, north_end + 1)])
    pads.append((s0x, y - 1, north_end))
    put(b, (s0x - 1, y, north_end), 'minecraft:stone_bricks')   # buffer at the bottom end
    return pads


# --- the palace ------------------------------------------------------------------------------------

def palace(b):
    x0, z0, x1, z1 = PALACE
    f = T3                                   # floor block y; interior starts at f+1
    wall_top = f + 17
    fill_tex(b, x0, f + 1, z0, x1, wall_top, z1, CITY_WALL, salt=60)
    air(b, x0 + 2, f + 1, z0 + 2, x1 - 2, wall_top - 2, z1 - 2)
    # Gate 3: the palace's own front door, 5 x 9 x 2 on the avenue
    fill(b, AV_X0, f + 1, z0, AV_X1, f + 9, z0 + 1, GATE, {'open': 'false'})
    emblem(b, (AV_X0 + AV_X1) // 2, f + 13, z0, 'x', 3,
           'minecraft:chiseled_stone_bricks', 'minecraft:polished_deepslate')
    # dividing wall between throne room (north) and arena hall (south), two earthbent doors
    dz = z0 + 9
    fill_tex(b, x0 + 2, f + 1, dz, x1 - 2, wall_top - 2, dz + 1, CITY_WALL, salt=61)
    for dx0 in (x0 + 4, x1 - 5):
        fill(b, dx0, f + 1, dz, dx0 + 1, f + 3, dz + 1, GATE, {'open': 'false'})
    throne_room(b, f, dz, wall_top)
    arena(b, f, dz, wall_top)
    # roof: flat stone deck, then a green copper hip roof
    fill(b, x0, wall_top + 1, z0, x1, wall_top + 1, z1, 'minecraft:stone_bricks')
    for layer in range(4):
        y = wall_top + 2 + layer
        lx0, lz0, lx1, lz1 = x0 - 1 + layer, z0 - 1 + layer, x1 + 1 - layer, z1 + 1 - layer
        for x in range(lx0, lx1 + 1):
            stair(b, (x, y, lz0), 'minecraft:oxidized_cut_copper_stairs', 'south')
            stair(b, (x, y, lz1), 'minecraft:oxidized_cut_copper_stairs', 'north')
        for z in range(lz0 + 1, lz1):
            stair(b, (lx0, y, z), 'minecraft:oxidized_cut_copper_stairs', 'east')
            stair(b, (lx1, y, z), 'minecraft:oxidized_cut_copper_stairs', 'west')
        if layer == 3:
            fill(b, lx0 + 1, y, lz0 + 1, lx1 - 1, y, lz1 - 1, 'minecraft:oxidized_cut_copper')


def throne_room(b, f, dz, wall_top):
    """Plain, tall, all rock; a simply carved stone throne on a dais against the dividing wall."""
    x0, z0, x1, z1 = PALACE
    cx = (AV_X0 + AV_X1) // 2
    fill(b, x0 + 2, f, z0 + 2, x1 - 2, f, dz - 1, 'minecraft:polished_andesite')
    fill(b, cx - 3, f + 1, dz - 2, cx + 3, f + 1, dz - 1, 'minecraft:polished_andesite')   # dais
    for x in range(cx - 3, cx + 4):
        stair(b, (x, f + 1, dz - 3), 'minecraft:polished_andesite_stairs', 'south')
    stair(b, (cx, f + 2, dz - 1), 'minecraft:stone_brick_stairs', 'south')                 # seat
    fill(b, cx, f + 2, dz, cx, f + 5, dz, 'minecraft:chiseled_stone_bricks')             # back
    put(b, (cx - 1, f + 2, dz - 1), 'minecraft:andesite_wall')                           # arms
    put(b, (cx + 1, f + 2, dz - 1), 'minecraft:andesite_wall')
    for x in (x0 + 7, x1 - 7):
        chain(b, x, f + 10, wall_top - 2, (z0 + dz) // 2)
        lantern(b, (x, f + 9, (z0 + dz) // 2), hanging=True)
    chest(b, (x0 + 2, f + 1, z0 + 3), 'east', LOOT)


def arena(b, f, dz, wall_top):
    """A dueling arena made entirely of earth: a gallery at floor level behind the doors, a pit
    three blocks down lined with earth, balconies overlooking it on three sides."""
    x0, z0, x1, z1 = PALACE
    ix0, ix1, iz1 = x0 + 2, x1 - 2, z1 - 2
    gz0, gz1 = dz + 2, dz + 3                         # gallery
    pz0 = gz1 + 1                                     # pit starts
    fill_tex(b, ix0 - 1, f - 4, gz1, ix1 + 1, f, iz1 + 1, EARTH, salt=70)
    fill(b, ix0, f, gz0, ix1, f, gz1, 'minecraft:polished_andesite')
    air(b, ix0, f - 2, pz0, ix1, f, iz1)
    # earth lining up the arena walls to balcony height
    for x in range(ix0 - 1, ix1 + 2):
        for z in range(pz0 - 1, iz1 + 2):
            if x in (ix0 - 1, ix1 + 1) or z == iz1 + 1:
                fill_tex(b, x, f + 1, z, x, f + 4, z, EARTH, salt=71)
    # steps down from the gallery into the pit
    cx = (AV_X0 + AV_X1) // 2
    for x in range(cx - 1, cx + 2):
        stair(b, (x, f - 1, pz0), 'minecraft:mud_brick_stairs', 'north')
        stair(b, (x, f - 2, pz0 + 1), 'minecraft:mud_brick_stairs', 'north')
        put(b, (x, f - 2, pz0), 'minecraft:packed_mud')
    # balconies at f+4 along west, east and above the gallery, railed with stone brick walls
    by = f + 4
    for z in range(gz0, iz1 + 1):
        fill(b, ix0, by, z, ix0 + 1, by, z, 'minecraft:polished_andesite')
        fill(b, ix1 - 1, by, z, ix1, by, z, 'minecraft:polished_andesite')
        if z >= pz0:
            put(b, (ix0 + 2, by + 1, z), 'minecraft:stone_brick_wall')
            put(b, (ix1 - 2, by + 1, z), 'minecraft:stone_brick_wall')
    fill(b, ix0, by, gz0, ix1, by, gz1, 'minecraft:polished_andesite')
    for x in range(ix0 + 2, ix1 - 1):
        put(b, (x, by + 1, gz1), 'minecraft:stone_brick_wall')
    # a ladder from the gallery floor up the dividing wall, through a hole in the balcony
    lx = cx + 4
    for y in range(f + 1, by + 1):
        put(b, (lx, y, gz0), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
    for x in (ix0 + 6, ix1 - 6):
        chain(b, x, f + 10, wall_top - 2, (pz0 + iz1) // 2)
        lantern(b, (x, f + 9, (pz0 + iz1) // 2), hanging=True)
    chest(b, (ix1, f + 1, gz0), 'west', LOOT)


def sky(b):
    """Explicit air over the whole spire up to TOP wherever nothing is built, so a mountain
    slope rising above the sampled surface cannot bury the terraces."""
    x0, z0, x1, z1 = SPIRE
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(T1 + 1, TOP + 1):
                if (x, y, z) not in b:
                    b[(x, y, z)] = ('minecraft:air', None, None)


def main():
    b = {}
    terrain(b)
    terraces(b)
    bridge(b)
    gates(b)
    districts(b)
    pads = chute(b)
    palace(b)
    sky(b)
    ents = [entity(p[0] + 0.5, p[1] + 1.0, p[2] + 0.5, 'minecraft:minecart') for p in (pads[0], pads[-1])]
    problems = write_structure('omashu', b, ents)
    x0, z0, x1, z1 = PALACE
    # Sealed interiors, sectioned so the open side faces the default camera (+z, -x):
    # the throne room without the dividing wall, the arena hall without the back wall, and the
    # west chute without the T2 terrace edge in front of it. Render with --maxy 20 to drop the roof.
    write_structure('omashu_palace_throne', section(b, None, x0, T3 - 5, z0, x1, TOP, z0 + 8),
                    out_dir=REVIEW, check_gates=False)
    write_structure('omashu_palace_arena', section(b, None, x0, T3 - 5, z0 + 11, x1, TOP, z1 - 2),
                    out_dir=REVIEW, check_gates=False)
    write_structure('omashu_chute_west', section(b, None, 35, T1 - 2, 48, 40, T3 + 5, 80),
                    out_dir=REVIEW, check_gates=False)
    print('chute pads at', pads)
    raise SystemExit(1 if problems else 0)


if __name__ == '__main__':
    main()
