"""Omashu -- the rare Earth Kingdom mountain city (earth spec 4, "Mountain City, Omashu variant").

    python build_scripts/earth/generate_omashu.py

Writes src/main/resources/data/avatarbending/structures/earth/omashu.nbt (one rigid jigsaw start
piece), review sections under build/earth_review/ (palace throne room, arena, chute), and the NPC
spawn list docs/superpowers/sdd/earth-world/npc_spawns/omashu.json.

Canon carried into blocks (wiki *Omashu*, *Omashu Royal Palace*, *Omashu delivery system*):
  * a stone spire ringed by a deep gorge, reachable only by one long narrow stone bridge that
    ends at a massive gate in a sheer wall, the Earth Kingdom emblem above it;
  * the city piled up the spire in terraces -- four rings (T0..T3) stepping up six blocks each
    behind retaining walls, and the palace plateau (T4) on top, set back south so that the
    palace stands on the tallest hill, centred behind the others;
  * stone buildings (stone bricks, andesite, pale stone) under green tiled roofs (oxidized cut
    copper) with upturned eaves; dozens of them, varied in size, height and roof form, packed
    along each terrace edge; pottery workshops, shopfronts and market stalls round the gate
    plaza; a few trees;
  * THREE GATES, massive stone slabs 2 thick and 9 tall (5 ft / 30 ft), no door block, opened
    by bending or not at all: gate 1 at the bridgehead, gate 2 in the gatehouse on the T1/T2
    terrace wall, gate 3 the palace's own front door. Each is one connected 5x9x2 group (90);
  * the delivery chute: open troughs (stone brick slab floor, stone brick wall sides) with
    rails, zig-zagging down the west flank from the palace plateau to the lowest ring on stone
    viaducts; downhill by gravity (every slope one rise per two cells); uphill only by bending a
    ChuteLiftPad at each loading point (P-19), each pad under a straight rail, facing uphill;
  * the palace consists entirely of earthbending-operated doors: a plain, tall, all-rock throne
    room with a simply carved stone throne, two 2x3x2 earthbent doors into a dueling arena made
    entirely of earth with overlooking balconies (ladder up from the gallery). SEALED: review
    with the cut sections this script writes.

Deviation (declared in the plan): "thousands of homes" is not buildable -- a dense
representative district ships instead (spec's own wording). The gorge is GRADE (24) blocks deep
and the bridge ~30 long, a scale compromise like the town wall.

Local y=GRADE is the rim and T0 surface; the structure JSON sets start_height -GRADE so that
layer lands on the sampled surface. Below GRADE only the visible shells (cliff faces, gorge
floor, rim face) are written: the spire's core keeps the ground it is placed in. Coordinates:
x east, z south; the bridge enters from the NORTH.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import (REVIEW, ROOT, air, chain, chest, emblem, entity, fill, fill_tex, lantern,
                       noise, put, rail, section, slab, stair, tex, write_structure)

N = 124                    # footprint side (x and z)
RCX, RCZ = 62, 64         # rim / gorge centre
GRADE = 24                 # rim / T0 surface block y
STEP = 6                   # terrace rise
TOP = 104                  # highest y the template writes (sky air ceiling)
RIM_IN, RIM_OUT = 56.0, 59.6
SX, SZ, SAX, SAZ = 62, 69, 38, 39      # spire outline: superellipse (p=4), x 24..100, z 30..108
FN, FS = 1 / 1.35, 1 / 0.377            # terrace widths stretched north, squeezed south
RING = [2.5, 8.5, 14.5, 20.5, 26.5]     # edge-distance thresholds: wall | T0 | T1 | T2 | T3 | T4
AV_X0, AV_X1 = 60, 64      # the avenue; every gate is 5 wide on x 60..64
GATE = 'avatarbending:earthbent_gate'
PAD = 'avatarbending:chute_lift_pad'
LOOT = 'avatarbending:chests/earth_omashu_adept'
WALL_LV = -2               # LV value of the city wall band

ROCK = [('minecraft:stone', 6), ('minecraft:andesite', 3), ('minecraft:tuff', 1),
        ('minecraft:cobblestone', 1)]
CLIFF = [('minecraft:stone', 5), ('minecraft:andesite', 3), ('minecraft:tuff', 2),
         ('minecraft:cobblestone', 1), ('minecraft:gravel', 1)]
CITY_WALL = [('minecraft:stone_bricks', 6), ('minecraft:cracked_stone_bricks', 1),
             ('minecraft:mossy_stone_bricks', 1), ('minecraft:andesite', 1)]
RETAIN = [('minecraft:stone_bricks', 6), ('minecraft:cracked_stone_bricks', 1),
          ('minecraft:mossy_stone_bricks', 1), ('minecraft:polished_andesite', 1)]
PALACE_WALL = [('minecraft:polished_andesite', 4), ('minecraft:stone_bricks', 2),
               ('minecraft:smooth_stone', 1)]
EARTH = [('minecraft:coarse_dirt', 3), ('minecraft:rooted_dirt', 2), ('minecraft:packed_mud', 2),
         ('minecraft:dirt', 2)]
PAVING = [('minecraft:stone_bricks', 4), ('minecraft:polished_andesite', 3),
          ('minecraft:andesite', 1), ('minecraft:cracked_stone_bricks', 1)]
PLAZA = [('minecraft:polished_andesite', 4), ('minecraft:stone_bricks', 2),
         ('minecraft:smooth_stone', 1)]
CU = {'stairs': 'minecraft:oxidized_cut_copper_stairs', 'slab': 'minecraft:oxidized_cut_copper_slab',
      'full': 'minecraft:oxidized_cut_copper'}
CU_W = {'stairs': 'minecraft:weathered_cut_copper_stairs',
        'slab': 'minecraft:weathered_cut_copper_slab', 'full': 'minecraft:weathered_cut_copper'}

# house wall styles: (walls palette, base course, corner post, eave band)
STYLES = {
    'grey': ([('minecraft:stone_bricks', 5), ('minecraft:andesite', 1),
              ('minecraft:polished_andesite', 2)],
             'minecraft:polished_andesite', 'minecraft:chiseled_stone_bricks',
             'minecraft:spruce_planks'),
    'pale': ([('minecraft:calcite', 3), ('minecraft:polished_diorite', 2)],
             'minecraft:stone_bricks', 'minecraft:stripped_spruce_log', 'minecraft:spruce_planks'),
    'smooth': ([('minecraft:smooth_stone', 3), ('minecraft:polished_andesite', 2)],
               'minecraft:stone_bricks', 'minecraft:stone_bricks', 'minecraft:dark_oak_planks'),
    'tan': ([('minecraft:white_terracotta', 3), ('minecraft:smooth_sandstone', 1)],
            'minecraft:stone_bricks', 'minecraft:stripped_spruce_log', 'minecraft:spruce_planks'),
}

HOUSES = []        # (x0, z0, x1, z1, floor_y, kind) -- for the report and NPC spawns
CHESTS = []
NPC_SPAWNS = []


def surf(k):
    return GRADE + STEP * k


# --- the terrain map --------------------------------------------------------------------------

def spire_inside(x, z):
    return (abs(x - SX) / SAX) ** 4 + (abs(z - SZ) / SAZ) ** 4 <= 1.0


def build_levels():
    """LV[(x,z)] = terrace index 0..4, WALL_LV for the city wall band; ED = edge distance (blocks,
    stretched north / squeezed south) of every spire cell; OUTD = distance of a gorge cell to the
    spire (negative-side distance, plain Euclid)."""
    ins = {(x, z) for x in range(N) for z in range(N) if spire_inside(x, z)}
    ins.discard((62, 30))                      # the lone tip cell; the bridge lands there
    border = [(x, z) for x in range(N) for z in range(N) if (x, z) not in ins and any(
        (x + dx, z + dz) in ins for dx in (-1, 0, 1) for dz in (-1, 0, 1))]
    inner = [(x, z) for (x, z) in ins if any((x + dx, z + dz) not in ins
                                             for dx in (-1, 0, 1) for dz in (-1, 0, 1))]
    lv, ed = {}, {}
    for (x, z) in ins:
        best, plain = 1e9, 1e9
        for (ox, oz) in border:
            f = FN if oz < SZ else FS
            d = (x - ox) ** 2 + ((z - oz) * f) ** 2
            if d < best:
                best = d
            d = (x - ox) ** 2 + (z - oz) ** 2
            if d < plain:
                plain = d
        e = max(math.sqrt(best), RING[0] if plain >= RING[0] ** 2 else 0)
        ed[(x, z)] = e
        if plain < RING[0] ** 2:
            lv[(x, z)] = WALL_LV
        else:
            k = 4
            for i in range(1, 5):
                if e < RING[i]:
                    k = i - 1
                    break
            lv[(x, z)] = k
    outd = {}
    for x in range(N):
        for z in range(N):
            if (x, z) in ins or math.hypot(x - RCX, z - RCZ) >= RIM_IN + 1:
                continue
            outd[(x, z)] = min(math.hypot(x - ox, z - oz) for (ox, oz) in inner)
    return lv, ed, outd


LV, ED, OUTD = build_levels()
RES = set()        # cells no house may use
OCC = set()        # cells used by a house (plus nothing else)


def lv(x, z):
    return LV.get((x, z), -9)


def ground_y(x, z):
    k = lv(x, z)
    return surf(max(k, 0)) if k != -9 else None


def terrain(b):
    """Rim, gorge (stream in a groove), the spire's cliff shell and the terraces above GRADE."""
    for x in range(N):
        for z in range(N):
            r = math.hypot(x - RCX, z - RCZ)
            if (x, z) in LV:
                continue
            if RIM_IN + (noise(x, 0, z, 3) - 0.5) * 2.0 <= r < RIM_OUT:
                # rim: inner cliff face (3 thick) and the top three layers; the core is ground
                face = r < RIM_IN + 4
                for y in range(0, GRADE + 1):
                    if face or y >= GRADE - 2:
                        put(b, (x, y, z), tex(CLIFF, x, y, z, 2))
                put(b, (x, GRADE, z), tex([('minecraft:stone', 4), ('minecraft:gravel', 2),
                                           ('minecraft:coarse_dirt', 2), ('minecraft:andesite', 2)],
                                          x, GRADE, z, 4))
            elif r < RIM_OUT:
                d = OUTD.get((x, z), 99)
                fill_tex(b, x, 0, z, x, 1, z, CLIFF, salt=5)
                if 0.3 < noise(x // 2, 0, z // 2, 9) and abs(r - 52.5) < 1.2 and d > 3:
                    put(b, (x, 1, z), 'minecraft:water', {'level': '0'})
                for y in range(2, TOP + 1):
                    # the spire flares toward the gorge floor, jagged
                    flare = (GRADE - y) * 0.11 + (noise(x // 2, y // 3, z // 2, 6) - 0.5) * 1.6
                    if y <= GRADE and d <= flare:
                        put(b, (x, y, z), tex(CLIFF, x, y, z, 7))
                    else:
                        put(b, (x, y, z), 'minecraft:air')
                # scree and boulders on the gorge floor
                if noise(x, 2, z, 11) < 0.05:
                    put(b, (x, 2, z), tex(CLIFF, x, 2, z, 12))
    for (x, z), k in LV.items():
        e = ED[(x, z)]
        # cliff shell below GRADE (4 thick), core left to the ground
        for y in range(2, GRADE):
            if e < 4.5 or y >= GRADE - 2:
                put(b, (x, y, z), tex(CLIFF, x, y, z, 8))
        kk = max(k, 0)
        top = surf(kk)
        lower = min([max(lv(x + dx, z + dz), 0) if lv(x + dx, z + dz) != -9 else -1
                     for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))])
        edge = lower < kk and lower >= 0
        for y in range(GRADE, top):
            put(b, (x, y, z), tex(RETAIN if edge and y > surf(lower) else ROCK, x, y, z, 13))
        put(b, (x, top, z), tex(PLAZA if kk >= 3 else PAVING, x, top, z, 14 + kk))


def city_wall(b):
    """The outer wall on the band round the cliff top: 9 tall, crenellated, with square towers."""
    band = [p for p, k in LV.items() if k == WALL_LV]
    for (x, z) in band:
        fill_tex(b, x, GRADE + 1, z, x, GRADE + 8, z, CITY_WALL, salt=20)
        outer = any((x + dx, z + dz) not in LV for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if outer:
            if (x + z) % 2 == 0:
                put(b, (x, GRADE + 9, z), tex(CITY_WALL, x, GRADE + 9, z, 21))
            else:
                slab(b, (x, GRADE + 9, z), 'minecraft:stone_brick_slab')
        else:
            put(b, (x, GRADE + 8, z), tex(PAVING, x, GRADE + 8, z, 22))
        RES.add((x, z))
    for deg in (-135, -45, 180, 0, 145, 35, 110, 70):
        a = math.radians(deg)
        x, z, last = float(SX), float(SZ), None
        while (int(round(x)), int(round(z))) in LV:
            if LV[(int(round(x)), int(round(z)))] == WALL_LV:
                last = (int(round(x)), int(round(z)))
            x += math.cos(a) * 0.5
            z += math.sin(a) * 0.5
        # centre two cells in from the outer face
        tower(b, int(round(last[0] - math.cos(a) * 1.5)), int(round(last[1] - math.sin(a) * 1.5)))


def tower(b, cx, cz):
    """A square wall tower 5x5 standing on the wall band, 14 tall, two-skirt green roof."""
    x0, z0, x1, z1 = cx - 2, cz - 2, cx + 2, cz + 2
    base = GRADE
    fill_tex(b, x0, base + 1, z0, x1, base + 13, z1, CITY_WALL, salt=23)
    for y in (base + 6, base + 10):
        for (x, z) in ((cx, z0), (cx, z1), (x0, cz), (x1, cz)):
            put(b, (x, y, z), 'minecraft:spruce_fence')
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            RES.add((x, z))
            if (x, z) not in LV:          # a buttress down the cliff where the tower overhangs
                for y in range(4, base + 1):
                    put(b, (x, y, z), tex(CITY_WALL, x, y, z, 24))
    skirt(b, x0, z0, x1, z1, base + 10, CU)
    hip_roof(b, x0, z0, x1, z1, base + 14, CU, oh=1)


# --- roofs --------------------------------------------------------------------------------------

def _free(b, pos):
    v = b.get(pos)
    return v is None or v[0] == 'minecraft:air'


def rstair(b, pos, name, facing, half='bottom', shape='straight', force=False):
    if force or _free(b, pos):
        stair(b, pos, name, facing, half, shape)


def rput(b, pos, name, props=None, force=False):
    if force or _free(b, pos):
        put(b, pos, name, props)


CORNERS = (  # (dx sign, dz sign) of the corner -> (facing, shape) that raises the inner quarter
    ((-1, -1), ('south', 'outer_left')), ((1, -1), ('south', 'outer_right')),
    ((-1, 1), ('north', 'outer_right')), ((1, 1), ('north', 'outer_left')))


def _ring(b, ax0, az0, ax1, az1, yy, mat, lift):
    st = mat['stairs']
    for x in range(ax0 + 1, ax1):
        rstair(b, (x, yy, az0), st, 'south')
        rstair(b, (x, yy, az1), st, 'north')
    for z in range(az0 + 1, az1):
        rstair(b, (ax0, yy, z), st, 'east')
        rstair(b, (ax1, yy, z), st, 'west')
    for (sx, sz), (facing, shape) in CORNERS:
        cx = ax0 if sx < 0 else ax1
        cz = az0 if sz < 0 else az1
        if lift:
            # the upturned eave: the corner tip rises one block over a top slab
            rput(b, (cx, yy, cz), mat['slab'], {'type': 'top', 'waterlogged': 'false'})
            rstair(b, (cx, yy + 1, cz), st, facing, shape=shape)
        else:
            rstair(b, (cx, yy, cz), st, facing, shape=shape)


def skirt(b, x0, z0, x1, z1, y, mat, oh=1):
    """A pagoda skirt: one course of eave round the walls x0..x1/z0..z1 at y, corners lifted."""
    _ring(b, x0 - oh, z0 - oh, x1 + oh, z1 + oh, y, mat, True)
    if oh == 2:
        _ring(b, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y + 1, mat, False)


def hip_roof(b, x0, z0, x1, z1, y, mat, oh=1, ridge_cap=None, max_layers=99):
    """Hip roof over walls x0..x1 / z0..z1; the eave course sits at y (beside the top wall course)
    and overhangs oh blocks, its four corner tips lifted. Stairs face inward (tall side uphill).
    The ridge is a line of full tiles with upturned end stairs. Never overwrites solid blocks.
    Returns the y of the ridge."""
    ax0, az0, ax1, az1 = x0 - oh, z0 - oh, x1 + oh, z1 + oh
    layer = 0
    while layer < max_layers:
        yy = y + layer
        w, d = ax1 - ax0 + 1, az1 - az0 + 1
        if w <= 0 or d <= 0:
            return yy - 1
        if w <= 2 or d <= 2:
            along_x = w >= d
            for x in range(ax0, ax1 + 1):
                for z in range(az0, az1 + 1):
                    rput(b, (x, yy, z), mat['full'])
            # ridge cap with horns
            if along_x:
                for x in range(ax0, ax1 + 1):
                    for z in range(az0, az1 + 1):
                        if x == ax0:
                            rstair(b, (x, yy + 1, z), mat['stairs'], 'west')
                        elif x == ax1:
                            rstair(b, (x, yy + 1, z), mat['stairs'], 'east')
                        else:
                            rput(b, (x, yy + 1, z), ridge_cap or mat['slab'],
                                 None if ridge_cap else {'type': 'bottom', 'waterlogged': 'false'})
            else:
                for z in range(az0, az1 + 1):
                    for x in range(ax0, ax1 + 1):
                        if z == az0:
                            rstair(b, (x, yy + 1, z), mat['stairs'], 'north')
                        elif z == az1:
                            rstair(b, (x, yy + 1, z), mat['stairs'], 'south')
                        else:
                            rput(b, (x, yy + 1, z), ridge_cap or mat['slab'],
                                 None if ridge_cap else {'type': 'bottom', 'waterlogged': 'false'})
            return yy + 1
        _ring(b, ax0, az0, ax1, az1, yy, mat, layer == 0)
        # underside fill so the roof never shows sky through from below the eave line
        ax0, az0, ax1, az1 = ax0 + 1, az0 + 1, ax1 - 1, az1 - 1
        layer += 1
    for x in range(ax0, ax1 + 1):
        for z in range(az0, az1 + 1):
            rput(b, (x, y + layer, z), mat['full'])
    return y + layer


# --- houses -----------------------------------------------------------------------------------

def _window(b, pos):
    put(b, pos, 'minecraft:spruce_fence')


def house(b, x0, z0, x1, z1, fy, outward, storeys, style, salt, mat=CU, kind='house',
          furnish=True, pagoda=False):
    """A stone Omashu house on floor fy (the floor block replaces the paving at fy). Walls with a
    base course, corner posts and a dark eave band; fenced lattice windows on every storey;
    a spruce door on the side opposite `outward` (the street side). Green hip roof with
    upturned eaves; pagoda=True adds a skirt at each storey (towers)."""
    walls, base, post, band = STYLES[style]
    top = fy + 4 * storeys
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(b, (x, fy, z), 'minecraft:polished_andesite')
            OCC.add((x, z))
            RES.add((x, z))
            edge_x, edge_z = x in (x0, x1), z in (z0, z1)
            for y in range(fy + 1, top + 1):
                if edge_x or edge_z:
                    if edge_x and edge_z:
                        blk = post
                        put(b, (x, y, z), blk, {'axis': 'y'} if blk.endswith('_log') else None)
                        continue
                    if y == fy + 1:
                        blk = base
                    elif y == top:
                        blk = band
                    else:
                        blk = tex(walls, x, y, z, salt)
                    put(b, (x, y, z), blk)
                else:
                    put(b, (x, y, z), 'minecraft:air')
    fill(b, x0 + 1, top, z0 + 1, x1 - 1, top, z1 - 1, 'minecraft:spruce_planks')   # ceiling
    for s in range(1, storeys):
        fy2 = fy + 4 * s
        fill(b, x0 + 1, fy2, z0 + 1, x1 - 1, fy2, z1 - 1, 'minecraft:spruce_planks')
        lx, lz, lf = _ladder_spot(x0, z0, x1, z1, outward)
        for y in range(fy + 4 * (s - 1) + 1, fy2 + 1):
            put(b, (lx, y, lz), 'minecraft:ladder', {'facing': lf, 'waterlogged': 'false'})
        if pagoda:
            skirt(b, x0, z0, x1, z1, fy2, mat)
        else:
            # a string course between storeys
            for x in range(x0 + 1, x1):
                for z in (z0, z1):
                    put(b, (x, fy2, z), base)
            for z in range(z0 + 1, z1):
                for x in (x0, x1):
                    put(b, (x, fy2, z), base)
    # windows: every storey, every facade, spaced 2
    for s in range(storeys):
        wy = fy + 2 + 4 * s
        for x in range(x0 + 2, x1 - 1, 2):
            for z in (z0, z1):
                _window(b, (x, wy, z))
        for z in range(z0 + 2, z1 - 1, 2):
            for x in (x0, x1):
                _window(b, (x, wy, z))
    # the door on the street side (opposite outward)
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    if outward == 'north':
        dpos, front = (cx, z1), (cx, z1 + 1)
    elif outward == 'south':
        dpos, front = (cx, z0), (cx, z0 - 1)
    elif outward == 'west':
        dpos, front = (x1, cz), (x1 + 1, cz)
    else:
        dpos, front = (x0, cz), (x0 - 1, cz)
    put(b, (dpos[0], fy + 1, dpos[1]), 'minecraft:spruce_door',
        {'facing': outward, 'half': 'lower', 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    put(b, (dpos[0], fy + 2, dpos[1]), 'minecraft:spruce_door',
        {'facing': outward, 'half': 'upper', 'hinge': 'left', 'open': 'false', 'powered': 'false'})
    put(b, (dpos[0], fy + 3, dpos[1]), band)
    # clear the door's step (a street cell) and its head room
    if _free(b, (front[0], fy + 1, front[1])) or b[(front[0], fy + 1, front[1])][0].endswith('_wall'):
        air(b, front[0], fy + 1, front[1], front[0], fy + 2, front[1])
    if furnish:
        lantern(b, (cx, top - 1, cz), hanging=True)
    # the roof: plain hip, or a two-tier roof on the biggest
    if kind == 'hall':
        skirt(b, x0, z0, x1, z1, top, mat, oh=1)
        fill_tex(b, x0 + 1, top + 1, z0 + 1, x1 - 1, top + 2, z1 - 1, walls, salt + 3)
        ridge = hip_roof(b, x0 + 1, z0 + 1, x1 - 1, z1 - 1, top + 2, mat, oh=1)
    else:
        ridge = hip_roof(b, x0, z0, x1, z1, top, mat, oh=1)
    HOUSES.append((x0, z0, x1, z1, fy, kind, outward))
    return dpos, front, ridge


def _ladder_spot(x0, z0, x1, z1, outward):
    """A ladder in an inside corner away from the door wall."""
    if outward in ('north', 'south'):
        z = z0 + 1 if outward == 'north' else z1 - 1
        return x0 + 1, z, 'east'
    x = x0 + 1 if outward == 'west' else x1 - 1
    return x, z0 + 1, 'south'


def pottery(b, x0, z0, x1, z1, fy, outward, salt):
    """Omashu's pottery workshops: a kiln (furnaces), clay and terracotta stock, finished pots,
    a decorated pot on the step."""
    house(b, x0, z0, x1, z1, fy, outward, 1, 'tan', salt, kind='pottery')
    y = fy + 1
    put(b, (x0 + 1, y, z0 + 1), 'minecraft:blast_furnace', {'facing': 'east', 'lit': 'false'})
    put(b, (x0 + 1, y + 1, z0 + 1), 'minecraft:furnace', {'facing': 'east', 'lit': 'false'})
    put(b, (x1 - 1, y, z0 + 1), 'minecraft:clay')
    put(b, (x1 - 1, y, z1 - 1), 'minecraft:orange_terracotta')
    put(b, (x1 - 1, y + 1, z1 - 1), 'minecraft:flower_pot')
    put(b, (x0 + 1, y, z1 - 1), 'minecraft:decorated_pot', {'facing': 'north', 'waterlogged': 'false'})
    put(b, (x0 + 2, y, z0 + 1), 'minecraft:terracotta')
    put(b, (x0 + 2, y + 1, z0 + 1), 'minecraft:flower_pot')


def shopfront(b, x0, z0, x1, z1, fy, outward, salt, awning='minecraft:green_wool'):
    """An open shopfront: the street side open under an awning, a counter, barrels and crates."""
    dpos, front, _ = house(b, x0, z0, x1, z1, fy, outward, 1, 'grey', salt, kind='shop')
    # open the street wall (the door wall) between the corner posts, two high, with a counter
    if outward in ('north', 'south'):
        z = z1 if outward == 'north' else z0
        zo = z + (1 if outward == 'north' else -1)
        for x in range(x0 + 1, x1):
            air(b, x, fy + 1, z, x, fy + 2, z)
            put(b, (x, fy + 1, z), 'minecraft:spruce_slab', {'type': 'top', 'waterlogged': 'false'}) \
                if (x - x0) % 3 == 1 else None
            put(b, (x, fy + 3, zo), awning if x % 2 else 'minecraft:yellow_wool')
        inner = [(x, z0 + 1 if outward == 'south' else z1 - 1) for x in (x0 + 1, x1 - 1)]
        back = [(x, z1 - 1 if outward == 'south' else z0 + 1) for x in range(x0 + 1, x1)]
    else:
        x = x1 if outward == 'west' else x0
        xo = x + (1 if outward == 'west' else -1)
        for z in range(z0 + 1, z1):
            air(b, x, fy + 1, z, x, fy + 2, z)
            put(b, (x, fy + 1, z), 'minecraft:spruce_slab', {'type': 'top', 'waterlogged': 'false'}) \
                if (z - z0) % 3 == 1 else None
            put(b, (xo, fy + 3, z), awning if z % 2 else 'minecraft:yellow_wool')
        inner = [(x1 - 1 if outward == 'east' else x0 + 1, z) for z in (z0 + 1, z1 - 1)]
        back = [(x0 + 1 if outward == 'east' else x1 - 1, z) for z in range(z0 + 1, z1)]
    for i, (x, z) in enumerate(back):
        put(b, (x, fy + 1, z), 'minecraft:barrel' if i % 2 == 0 else 'minecraft:composter',
            {'facing': 'up', 'open': 'false'} if i % 2 == 0 else {'level': '0'})
    for (x, z) in inner:
        put(b, (x, fy + 1, z), 'minecraft:flower_pot')


# --- packing the terraces -----------------------------------------------------------------------

DIRS = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}


def _rect(x0, z0, x1, z1):
    return [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)]


def _fits(k, x0, z0, x1, z1, outward, perch=0.5):
    for (x, z) in _rect(x0, z0, x1, z1):
        if lv(x, z) != k or (x, z) in RES:
            return False
    for (x, z) in _rect(x0 - 1, z0 - 1, x1 + 1, z1 + 1):
        if (x, z) in OCC:
            return False
    # never directly against a higher terrace: a street of one at least
    for (x, z) in _rect(x0 - 1, z0 - 1, x1 + 1, z1 + 1):
        if lv(x, z) > k:
            return False
    if outward in ('north', 'south'):
        zo = z0 - 1 if outward == 'north' else z1 + 1
        zi = z1 + 1 if outward == 'north' else z0 - 1
        out_cells = [(x, zo) for x in range(x0, x1 + 1)]
        in_cells = [(x, zi) for x in range(x0, x1 + 1)]
    else:
        xo = x0 - 1 if outward == 'west' else x1 + 1
        xi = x1 + 1 if outward == 'west' else x0 - 1
        out_cells = [(xo, z) for z in range(z0, z1 + 1)]
        in_cells = [(xi, z) for z in range(z0, z1 + 1)]
    perched = sum(1 for c in out_cells if lv(*c) < k) / float(len(out_cells))
    if perched < perch:
        return False
    # the street side: the door cell (middle) must open on a free street cell of this terrace
    mid = in_cells[len(in_cells) // 2]
    if lv(*mid) != k or mid in OCC:
        return False
    return True


def _rects(x, z, outward, dd, ll):
    """Candidate rectangles with an outer-edge cell (x, z) at either end of the outer side."""
    if outward == 'north':
        return [(x, z, x + ll - 1, z + dd - 1), (x - ll + 1, z, x, z + dd - 1)]
    if outward == 'south':
        return [(x, z - dd + 1, x + ll - 1, z), (x - ll + 1, z - dd + 1, x, z)]
    if outward == 'west':
        return [(x, z, x + dd - 1, z + ll - 1), (x, z - ll + 1, x + dd - 1, z)]
    return [(x - dd + 1, z, x, z + ll - 1), (x - dd + 1, z - ll + 1, x, z)]


def pack_ring(b, k, salt):
    """Fill terrace k: rows of houses perched on its outer edge (doors on the street behind),
    then a second pass for the wider corners where a house need not stand on the edge."""
    sizes_long = [7, 5, 9, 6, 8, 5, 7, 11, 6, 4, 8]
    placed = 0
    cells = sorted((p for p, kk in LV.items() if kk == k),
                   key=lambda p: math.atan2(p[1] - SZ, p[0] - SX))
    for perch, inset in ((0.5, 0), (0.0, 1), (0.0, 2)):
        for (x, z) in cells:
            for outward in ('north', 'south', 'west', 'east'):
                dx, dz = DIRS[outward]
                if lv(x - dx * inset + dx, z - dz * inset + dz) >= k and inset == 0:
                    continue                  # not an outer-edge cell for this direction
                n = noise(x, k, z, salt + inset)
                depth = 7 if (k == 0 and n > 0.75 and outward != 'north') else 5
                ln = sizes_long[int(n * 97) % len(sizes_long)]
                done = False
                for dd in (depth, 5, 3):
                    for ll in (ln, 7, 5, 4):
                        if dd == 3 and ll > 5:
                            continue
                        for r in _rects(x, z, outward, dd, ll):
                            if _fits(k, *r, outward, perch):
                                _place(b, k, r, outward, n, salt)
                                placed += 1
                                done = True
                                break
                        if done:
                            break
                    if done:
                        break
    return placed


def _place(b, k, r, outward, n, salt):
    x0, z0, x1, z1 = r
    fy = surf(k)
    w, d = x1 - x0 + 1, z1 - z0 + 1
    style = ['grey', 'pale', 'grey', 'smooth', 'tan', 'grey', 'pale'][int(n * 1000) % 7]
    storeys = 1
    m = noise(x0, k, z0, salt + 1)
    if m > 0.55 - 0.1 * k:
        storeys = 2
    if m > 0.9 - 0.05 * k and min(w, d) >= 5:
        storeys = 3
    if min(w, d) <= 3:
        storeys = 1
    mat = CU_W if noise(x1, k, z1, salt + 2) < 0.12 else CU
    s = salt + x0 * 7 + z0
    if k == 0 and outward == 'north' and 36 <= x0 <= 88:
        # the gate plaza: workshops and shopfronts face the street behind the wall
        if (x0 // 6) % 2 == 0:
            pottery(b, x0, z0, x1, z1, fy, outward, s)
        else:
            shopfront(b, x0, z0, x1, z1, fy, outward, s)
        return
    if w == d and w <= 7 and storeys >= 2:
        house(b, x0, z0, x1, z1, fy, outward, 3, style, s, mat=mat, kind='tower', pagoda=True)
    elif max(w, d) >= 9 and min(w, d) >= 5:
        house(b, x0, z0, x1, z1, fy, outward, storeys, style, s, mat=mat, kind='hall')
    else:
        house(b, x0, z0, x1, z1, fy, outward, storeys, style, s, mat=mat)


# --- avenue, stairs, gates ---------------------------------------------------------------------

AVENUE_STAIRS = {0: 42, 1: 50, 2: 58, 3: 66}     # stair from T(k) to T(k+1) starts at this z


def avenue(b):
    """The straight avenue from gate 1 up to the palace: stone steps cut into each terrace."""
    for k, zs in AVENUE_STAIRS.items():
        for i in range(STEP):
            z = zs + i
            for x in range(AV_X0, AV_X1 + 1):
                y = surf(k) + 1 + i
                stair(b, (x, y, z), 'minecraft:stone_brick_stairs', 'south')
                put(b, (x, y - 1, z), 'minecraft:stone_bricks')
                air(b, x, y + 1, z, x, surf(k + 1) + 4, z)
            for x in (AV_X0 - 1, AV_X1 + 1):
                put(b, (x, surf(k + 1) + 1, z), 'minecraft:stone_brick_wall')
    for z in range(31, 76):
        for x in range(AV_X0 - 2, AV_X1 + 3):
            RES.add((x, z))
    # the avenue's paving runs straight up the middle
    for z in range(34, 74):
        for x in range(AV_X0, AV_X1 + 1):
            k = lv(x, z)
            if k >= 0 and (x, surf(k), z) in b and b[(x, surf(k), z)][0] not in (
                    'minecraft:stone_brick_stairs',):
                if not any(zs <= z < zs + STEP for zs in AVENUE_STAIRS.values()):
                    put(b, (x, surf(k), z), 'minecraft:polished_andesite' if x in (AV_X0, AV_X1)
                        else 'minecraft:smooth_stone')


def gate_slab(b, z0, y_floor):
    """5 wide x 9 tall x 2 thick earthbent gate (90 blocks, under the flood cap 96)."""
    fill(b, AV_X0, y_floor + 1, z0, AV_X1, y_floor + 9, z0 + 1, GATE, {'open': 'false'})
    return (AV_X0, y_floor + 1, z0), (AV_X1, y_floor + 9, z0 + 1)


GATES = []


def gatehouse1(b):
    """Gate 1 at the bridgehead: a sheer gatehouse in the wall, the emblem over the gate, a
    two-tier pagoda roof. The passage behind the gate opens onto the plaza."""
    x0, x1, z0, z1 = 52, 72, 31, 35
    fill_tex(b, x0, GRADE + 1, z0, x1, GRADE + 20, z1, CITY_WALL, salt=30)
    air(b, AV_X0, GRADE + 1, z0 + 2, AV_X1, GRADE + 9, z1)
    GATES.append(gate_slab(b, z0, GRADE))
    # a recessed frame round the gate and the emblem above it on the sheer face
    for y in range(GRADE + 1, GRADE + 11):
        for x in (AV_X0 - 1, AV_X1 + 1):
            put(b, (x, y, z0), 'minecraft:chiseled_stone_bricks' if y % 3 == 0
                else 'minecraft:polished_andesite')
    for x in range(AV_X0 - 1, AV_X1 + 2):
        put(b, (x, GRADE + 10, z0), 'minecraft:polished_andesite')
    emblem(b, 62, GRADE + 15, z0, 'x', 4, 'minecraft:chiseled_stone_bricks',
           'minecraft:polished_deepslate')
    # arrow slits and pilasters
    for x in (x0 + 2, x0 + 5, x1 - 5, x1 - 2):
        for y in range(GRADE + 12, GRADE + 19):
            put(b, (x, y, z0), 'minecraft:polished_andesite')
        put(b, (x, GRADE + 16, z0 - 0), 'minecraft:iron_bars')
    # two-tier pagoda roof
    skirt(b, x0, z0, x1, z1, GRADE + 20, CU, oh=2)
    fill_tex(b, x0 + 3, GRADE + 21, z0 + 1, x1 - 3, GRADE + 24, z1 - 1, CITY_WALL, salt=31)
    for x in range(x0 + 4, x1 - 3, 2):
        put(b, (x, GRADE + 23, z0 + 1), 'minecraft:spruce_fence')
    hip_roof(b, x0 + 3, z0 + 1, x1 - 3, z1 - 1, GRADE + 24, CU, oh=2, ridge_cap='minecraft:gold_block')
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            RES.add((x, z))
    # inner plaza face: banners of green either side of the passage
    for x in (AV_X0 - 2, AV_X1 + 2):
        for y in range(GRADE + 5, GRADE + 9):
            put(b, (x, y, z1), 'minecraft:green_wool' if y < GRADE + 8 else 'minecraft:yellow_wool')


def gatehouse2(b):
    """Gate 2 at the foot of the T1->T2 stair, in a gatehouse built into the terrace wall; the
    stair climbs through its tunnel behind the gate."""
    x0, x1, z0, z1 = 56, 68, 48, 55
    fy = surf(1)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            RES.add((x, z))
            if AV_X0 <= x <= AV_X1:
                continue
            fill_tex(b, x, fy + 1, z, x, fy + 17, z, CITY_WALL, salt=32)
    for z in range(z0, z1 + 1):
        for x in range(AV_X0, AV_X1 + 1):
            fill_tex(b, x, fy + 11, z, x, fy + 17, z, CITY_WALL, salt=33)
            put(b, (x, fy + 10, z), 'minecraft:stone_bricks')
    GATES.append(gate_slab(b, z0, fy))
    emblem(b, 62, fy + 14, z0, 'x', 3, 'minecraft:chiseled_stone_bricks',
           'minecraft:polished_deepslate')
    for y in range(fy + 1, fy + 11):
        for x in (AV_X0 - 1, AV_X1 + 1):
            put(b, (x, y, z0), 'minecraft:polished_andesite' if y % 3 else
                'minecraft:chiseled_stone_bricks')
    skirt(b, x0, z0, x1, z1, fy + 17, CU, oh=2)
    fill_tex(b, x0 + 2, fy + 18, z0 + 1, x1 - 2, fy + 20, z1 - 1, CITY_WALL, salt=34)
    hip_roof(b, x0 + 2, z0 + 1, x1 - 2, z1 - 1, fy + 21, CU, oh=2, ridge_cap='minecraft:gold_block')


def bridge(b):
    """One long, narrow stone bridge from the rim across the gorge to gate 1: a 3-wide deck,
    parapets, two piers with arches, lantern posts."""
    z_end = 30
    for z in range(3, z_end + 1):
        fill(b, 60, GRADE - 2, z, 64, GRADE, z, 'minecraft:stone_bricks')
        for x in range(61, 64):
            put(b, (x, GRADE, z), 'minecraft:polished_andesite' if x != 62 else 'minecraft:smooth_stone')
        put(b, (60, GRADE + 1, z), 'minecraft:stone_brick_wall')
        put(b, (64, GRADE + 1, z), 'minecraft:stone_brick_wall')
        air(b, 61, GRADE + 1, z, 63, GRADE + 5, z)
        for x in (60, 64):
            stair(b, (x, GRADE - 3, z), 'minecraft:stone_brick_stairs',
                  'east' if x == 60 else 'west', half='top')
    # piers and arches: span the gorge in three arches
    piers = (12, 22)
    for pz in piers:
        for z in range(pz - 1, pz + 2):
            fill_tex(b, 59, 2, z, 65, GRADE - 3, z, CITY_WALL, salt=40)
        fill_tex(b, 58, 2, pz - 2, 66, 5, pz + 2, CLIFF, salt=41)
    spans = [(8, 10), (14, 20), (24, 29)]
    for (za, zb) in spans:
        mid, half = (za + zb) / 2.0, (zb - za) / 2.0 + 1
        for z in range(za, zb + 1):
            t = abs(z - mid) / half
            depth = int(round(2 + 7 * (t ** 2.2)))
            for x in range(60, 65):
                fill(b, x, GRADE - 2 - depth, z, x, GRADE - 3, z, 'minecraft:stone_bricks')
    for z in (7, 12, 22):
        for x in (60, 64):
            put(b, (x, GRADE + 2, z), 'minecraft:stone_brick_wall')
            lantern(b, (x, GRADE + 3, z))
    # the bridgehead on the rim: two stone posts with lanterns
    for x in (59, 65):
        fill(b, x, GRADE + 1, 4, x, GRADE + 4, 4, 'minecraft:stone_bricks')
        put(b, (x, GRADE + 5, 4), 'minecraft:chiseled_stone_bricks')
        lantern(b, (x, GRADE + 6, 4))
    for z in range(3, 31):
        for x in range(58, 67):
            RES.add((x, z))


# --- the delivery chute --------------------------------------------------------------------------

CHUTE = []          # (x, y_rail, z, shape) in ride order, top first
PADS = []           # (pos_of_pad, facing, name)


def _ascend_toward(dx, dz):
    return {(0, -1): 'ascending_north', (0, 1): 'ascending_south',
            (1, 0): 'ascending_east', (-1, 0): 'ascending_west'}[(dx, dz)]


def chute_path():
    """Cells top -> bottom. Each leg descends one terrace (6) over 12 cells, one rise per two
    cells; legs are joined by flat crossings with a loading pad on each."""
    cells = []      # (x, y, z)
    pads = {}       # index -> (facing, name)
    buffers = []

    def run(x, y, z, dx, dz, n, drops, start_flat=False):
        """n cells after (x,y,z) heading (dx,dz); `drops` 1-block drops, one every 2 cells."""
        out = []
        d = 0
        for i in range(n):
            x, z = x + dx, z + dz
            if d < drops and (i % 2 == 0) != start_flat:
                y -= 1
                d += 1
            out.append((x, y, z))
        return out, x, y, z

    # S4 on the T3 ring at plateau height, buffer to the north
    x, y, z = 48, surf(4) + 1, 73
    buffers.append((48, y, 72))
    cells.append((x, y, z))
    pads[0] = ('north', 'S4')
    seg, x, y, z = run(x, y, z, 0, 1, 12, 6)        # leg 3 south: z 74..85, y 49 -> 43
    cells += seg
    seg, x, y, z = run(x, y, z, -1, 0, 6, 0)        # crossing west: x 47..42 (corner at 48)
    cells += seg
    pads[len(cells) - 4] = ('east', 'S3')           # x 45
    seg, x, y, z = run(x, y, z, 0, -1, 12, 6)       # leg 2 north: z 84..73, y 43 -> 37
    cells += seg
    seg, x, y, z = run(x, y, z, -1, 0, 6, 0)        # crossing west at z 72? (corner at 42,73)
    cells += seg
    pads[len(cells) - 4] = ('east', 'S2')
    seg, x, y, z = run(x, y, z, 0, 1, 12, 6)        # leg 1 south
    cells += seg
    seg, x, y, z = run(x, y, z, -1, 0, 6, 0)        # crossing west
    cells += seg
    pads[len(cells) - 4] = ('east', 'S1')
    seg, x, y, z = run(x, y, z, 0, -1, 12, 6)       # leg 0 north to T0
    cells += seg
    seg, x, y, z = run(x, y, z, 0, -1, 1, 0)
    cells += seg
    pads[len(cells) - 1] = ('south', 'S0b')
    seg, x, y, z = run(x, y, z, 0, -1, 22, 0)       # the long flat run along the T0 ring
    cells += seg
    pads[len(cells) - 1] = ('south', 'S0')
    buffers.append((x, y, z - 1))
    return cells, pads, buffers


def chute(b):
    cells, pads, buffers = chute_path()
    n = len(cells)
    shapes = []
    for i, (x, y, z) in enumerate(cells):
        prv = cells[i - 1] if i > 0 else None
        nxt = cells[i + 1] if i + 1 < n else None
        if prv is None:
            prv = (buffers[0][0], y, buffers[0][2])
        if nxt is None:
            nxt = (buffers[1][0], y, buffers[1][2])
        d1 = (prv[0] - x, prv[2] - z)
        d2 = (nxt[0] - x, nxt[2] - z)
        if prv[1] > y:
            shape = _ascend_toward(*d1)
        elif nxt[1] > y:
            shape = _ascend_toward(*d2)
        elif d1[0] == -d2[0] and d1[1] == -d2[1]:
            shape = 'north_south' if d1[0] == 0 else 'east_west'
        else:
            names = {(0, -1): 'north', (0, 1): 'south', (1, 0): 'east', (-1, 0): 'west'}
            a, c = names[d1], names[d2]
            order = {'north': 0, 'south': 1, 'east': 2, 'west': 3}
            a, c = sorted((a, c), key=lambda s: order[s])
            shape = a + '_' + c
        shapes.append(shape)
        CHUTE.append((x, y, z, shape))
    occupied = {(x, z) for (x, y, z) in cells}
    for i, (x, y, z) in enumerate(cells):
        shape = shapes[i]
        g = ground_y(x, z)
        # support: solid under the trough down to the ground, arches where it is tall
        for yy in range(g + 1, y - 1):
            put(b, (x, yy, z), tex(RETAIN, x, yy, z, 50))
        slab(b, (x, y - 1, z), 'minecraft:stone_brick_slab', 'top')
        rail(b, (x, y, z), shape)
        air(b, x, y + 1, z, x, y + 3, z)
        RES.add((x, z))
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            wx, wz = x + dx, z + dz
            if (wx, wz) in occupied:
                continue
            gw = ground_y(wx, wz)
            if gw is None:
                continue
            for yy in range(gw + 1, y):
                put(b, (wx, yy, wz), tex(RETAIN, wx, yy, wz, 51))
            put(b, (wx, y - 1, wz), 'minecraft:stone_bricks')
            put(b, (wx, y, wz), 'minecraft:stone_brick_wall')
            air(b, wx, y + 1, wz, wx, y + 2, wz)
            RES.add((wx, wz))
    # arches through the tall viaducts (3 cells of 4 open under a two-block lintel)
    for i, (x, y, z) in enumerate(cells):
        g = ground_y(x, z)
        if y - 1 - g >= 6 and i % 4 != 0:
            prv, nxt = cells[max(0, i - 1)], cells[min(n - 1, i + 1)]
            along_x = prv[2] == nxt[2]
            for yy in range(g + 1, y - 3):
                put(b, (x, yy, z), 'minecraft:air')
                if along_x:
                    for wz in (z - 1, z + 1):
                        if (x, wz) not in occupied:
                            put(b, (x, yy, wz), 'minecraft:air')
                else:
                    for wx in (x - 1, x + 1):
                        if (wx, z) not in occupied:
                            put(b, (wx, yy, z), 'minecraft:air')
    for (x, y, z) in buffers:
        put(b, (x, y, z), 'minecraft:stone_bricks')
        put(b, (x, y - 1, z), 'minecraft:stone_bricks')
        put(b, (x, y + 1, z), 'minecraft:chiseled_stone_bricks')
        lantern(b, (x, y + 2, z))
        RES.add((x, z))
    pad_list = []
    for i in sorted(pads):
        x, y, z = cells[i]
        facing, name = pads[i]
        assert shapes[i] in ('north_south', 'east_west'), (name, shapes[i])
        assert (shapes[i] == 'north_south') == (facing in ('north', 'south')), name
        put(b, (x, y - 1, z), PAD, {'facing': facing})
        pad_list.append(((x, y - 1, z), facing, name))
    # loading platforms: S4 reached from the plateau, S0 from the T0 street
    sx, sy, sz = cells[0]
    for z in range(sz - 1, sz + 2):
        for x in (sx + 1, sx + 2, sx + 3):
            put(b, (x, sy - 1, z), 'minecraft:polished_andesite')
            air(b, x, sy, z, x, sy + 3, z)
            g = ground_y(x, z)
            for yy in range(g + 1, sy - 1):
                put(b, (x, yy, z), tex(RETAIN, x, yy, z, 52))
            RES.add((x, z))
    put(b, (sx + 1, sy, sz), 'minecraft:air')
    put(b, (sx + 1, sy, sz - 1), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    lantern(b, (sx + 1, sy, sz + 1))
    ex, ey, ez = cells[-1]
    put(b, (ex + 1, ey, ez), 'minecraft:air')
    return pad_list


# --- the palace ----------------------------------------------------------------------------------

PALACE = (53, 74, 71, 96)        # x0, z0, x1, z1


def palace(b):
    x0, z0, x1, z1 = PALACE
    f = surf(4)
    wall_top = f + 18
    for x in range(x0 - 2, x1 + 3):
        for z in range(z0 - 2, z1 + 3):
            RES.add((x, z))
    fill_tex(b, x0, f + 1, z0, x1, wall_top, z1, PALACE_WALL, salt=60)
    air(b, x0 + 2, f + 1, z0 + 2, x1 - 2, wall_top - 2, z1 - 2)
    # facade: plinth, pilasters, high window slits, the emblem over gate 3
    for x in range(x0, x1 + 1):
        for z in (z0, z1):
            put(b, (x, f + 1, z), 'minecraft:stone_bricks')
            put(b, (x, wall_top, z), 'minecraft:spruce_planks')
    for z in range(z0, z1 + 1):
        for x in (x0, x1):
            put(b, (x, f + 1, z), 'minecraft:stone_bricks')
            put(b, (x, wall_top, z), 'minecraft:spruce_planks')
    for x in range(x0, x1 + 1, 3):
        for z in (z0, z1):
            if AV_X0 - 1 <= x <= AV_X1 + 1 and z == z0:
                continue
            fill(b, x, f + 2, z, x, wall_top - 1, z, 'minecraft:chiseled_stone_bricks' if x in (x0, x1)
                 else 'minecraft:stone_bricks')
    for z in range(z0, z1 + 1, 3):
        for x in (x0, x1):
            fill(b, x, f + 2, z, x, wall_top - 1, z, 'minecraft:stone_bricks')
    for x in range(x0 + 2, x1 - 1, 3):
        for z in (z0, z1):
            if not (AV_X0 - 1 <= x <= AV_X1 + 1):
                fill(b, x, f + 12, z, x, f + 14, z, 'minecraft:iron_bars')
    for z in range(z0 + 2, z1 - 1, 3):
        for x in (x0, x1):
            fill(b, x, f + 12, z, x, f + 14, z, 'minecraft:iron_bars')
    GATES.append(gate_slab(b, z0, f))
    for y in range(f + 1, f + 11):
        for x in (AV_X0 - 1, AV_X1 + 1):
            put(b, (x, y, z0), 'minecraft:chiseled_stone_bricks' if y % 3 == 0
                else 'minecraft:polished_andesite')
    emblem(b, 62, f + 14, z0, 'x', 3, 'minecraft:chiseled_stone_bricks',
           'minecraft:polished_deepslate')
    # Dividing wall: throne room (north) | arena hall (south), two 2x3x2 earthbent doors
    dz = 85
    fill_tex(b, x0 + 2, f + 1, dz, x1 - 2, wall_top - 2, dz + 1, PALACE_WALL, salt=61)
    for dx0 in (x0 + 3, x1 - 4):
        fill(b, dx0, f + 1, dz, dx0 + 1, f + 3, dz + 1, GATE, {'open': 'false'})
    throne_room(b, f, dz, wall_top)
    arena(b, f, dz, wall_top)
    palace_roof(b, f, wall_top)
    # the forecourt: lantern posts, banners, potted bamboo
    for x in (x0 - 1, x1 + 1):
        for z in (z0 - 1,):
            fill(b, x, f + 1, z, x, f + 2, z, 'minecraft:stone_brick_wall')
            lantern(b, (x, f + 3, z))
    for x in (AV_X0 - 3, AV_X1 + 3):
        put(b, (x, f + 1, z0 - 1), 'minecraft:potted_bamboo')


def palace_roof(b, f, wall_top):
    x0, z0, x1, z1 = PALACE
    fill(b, x0, wall_top + 1, z0, x1, wall_top + 1, z1, 'minecraft:stone_bricks')
    # tier 1: a broad skirt with lifted corners, then a clerestory
    _ring(b, x0 - 2, z0 - 2, x1 + 2, z1 + 2, wall_top, CU, True)
    _ring(b, x0 - 1, z0 - 1, x1 + 1, z1 + 1, wall_top + 1, CU, False)
    for layer in range(2, 4):
        _ring(b, x0 - 2 + layer, z0 - 2 + layer, x1 + 2 - layer, z1 + 2 - layer,
              wall_top + layer, CU, False)
    cx0, cz0, cx1, cz1 = x0 + 2, z0 + 2, x1 - 2, z1 - 2
    cy0, cy1 = wall_top + 2, wall_top + 7
    for x in range(cx0, cx1 + 1):
        for z in range(cz0, cz1 + 1):
            if x in (cx0, cx1) or z in (cz0, cz1):
                for y in range(cy0, cy1 + 1):
                    put(b, (x, y, z), tex(PALACE_WALL, x, y, z, 62))
                if (x + z) % 3 == 0 and not (x in (cx0, cx1) and z in (cz0, cz1)):
                    put(b, (x, cy0 + 2, z), 'minecraft:spruce_fence')
                    put(b, (x, cy0 + 3, z), 'minecraft:spruce_fence')
                put(b, (x, cy1, z), 'minecraft:spruce_planks')
    fill(b, cx0 + 1, cy1, cz0 + 1, cx1 - 1, cy1, cz1 - 1, 'minecraft:stone_bricks')
    # tier 2: the great hip roof over the clerestory, gold ridge
    hip_roof(b, cx0, cz0, cx1, cz1, cy1, CU, oh=2, ridge_cap='minecraft:gold_block', max_layers=5)
    # the crowning tower: three storeys of pagoda over the centre of the hall
    tx0, tz0, tx1, tz1 = 58, 81, 66, 89
    ty0 = wall_top + 2
    tyt = ty0 + 22
    for x in range(tx0, tx1 + 1):
        for z in range(tz0, tz1 + 1):
            for y in range(ty0, tyt + 1):
                if x in (tx0, tx1) or z in (tz0, tz1):
                    if x in (tx0, tx1) and z in (tz0, tz1):
                        put(b, (x, y, z), 'minecraft:chiseled_stone_bricks')
                    else:
                        put(b, (x, y, z), tex(PALACE_WALL, x, y, z, 63))
                else:
                    put(b, (x, y, z), 'minecraft:air')
    for storey_y in (ty0 + 9, ty0 + 16):
        skirt(b, tx0, tz0, tx1, tz1, storey_y, CU, oh=2)
        for x in range(tx0, tx1 + 1):
            for z in (tz0, tz1):
                put(b, (x, storey_y - 1, z), 'minecraft:spruce_planks')
        for z in range(tz0, tz1 + 1):
            for x in (tx0, tx1):
                put(b, (x, storey_y - 1, z), 'minecraft:spruce_planks')
    for sy in (ty0 + 12, ty0 + 19):
        for (x, z) in ((62, tz0), (62, tz1), (tx0, 85), (tx1, 85)):
            put(b, (x, sy, z), 'minecraft:iron_bars')
            put(b, (x, sy + 1, z), 'minecraft:iron_bars')
    for x in range(tx0, tx1 + 1):
        for z in (tz0, tz1):
            put(b, (x, tyt, z), 'minecraft:spruce_planks')
    for z in range(tz0, tz1 + 1):
        for x in (tx0, tx1):
            put(b, (x, tyt, z), 'minecraft:spruce_planks')
    fill(b, tx0 + 1, tyt, tz0 + 1, tx1 - 1, tyt, tz1 - 1, 'minecraft:stone_bricks')
    ridge = hip_roof(b, tx0, tz0, tx1, tz1, tyt, CU, oh=2, ridge_cap='minecraft:gold_block')
    put(b, (62, ridge + 1, 85), 'minecraft:gold_block')
    put(b, (62, ridge + 2, 85), 'minecraft:lightning_rod', {'facing': 'up', 'powered': 'false',
                                                          'waterlogged': 'false'})


def throne_room(b, f, dz, wall_top):
    """Plain, tall, all rock; a simply carved stone throne on a dais before the dividing wall."""
    x0, z0, x1, z1 = PALACE
    fill(b, x0 + 2, f, z0 + 2, x1 - 2, f, dz - 1, 'minecraft:polished_andesite')
    for z in range(z0 + 2, dz - 2):
        for x in (61, 62, 63):
            put(b, (x, f, z), 'minecraft:smooth_stone')
    # plain pilasters on the side walls
    for z in (z0 + 4, z0 + 8):
        for x in (x0 + 2, x1 - 2):
            fill(b, x, f + 1, z, x, wall_top - 3, z, 'minecraft:stone_bricks')
    cx = 62
    fill(b, cx - 3, f + 1, dz - 2, cx + 3, f + 1, dz - 1, 'minecraft:polished_andesite')   # dais
    for x in range(cx - 3, cx + 4):
        stair(b, (x, f + 1, dz - 3), 'minecraft:polished_andesite_stairs', 'south')
    stair(b, (cx, f + 2, dz - 1), 'minecraft:stone_brick_stairs', 'south')                 # seat
    fill(b, cx, f + 2, dz - 0, cx, f + 5, dz - 0, 'minecraft:chiseled_stone_bricks')     # back
    put(b, (cx, f + 6, dz), 'minecraft:chiseled_stone_bricks')
    put(b, (cx - 1, f + 2, dz - 1), 'minecraft:andesite_wall')                           # arms
    put(b, (cx + 1, f + 2, dz - 1), 'minecraft:andesite_wall')
    stair(b, (cx - 1, f + 3, dz - 1), 'minecraft:stone_brick_stairs', 'east')
    stair(b, (cx + 1, f + 3, dz - 1), 'minecraft:stone_brick_stairs', 'west')
    # the emblem carved in the wall above the throne
    emblem(b, cx, f + 10, dz, 'x', 3, 'minecraft:chiseled_stone_bricks',
           'minecraft:polished_andesite')
    for x in (x0 + 5, x1 - 5):
        chain(b, x, f + 11, wall_top - 2, 79)
        lantern(b, (x, f + 10, 79), hanging=True)
    chest(b, (x1 - 2, f + 1, 80), 'west', LOOT)
    CHESTS.append(((x1 - 2, f + 1, 80), 'throne room, against the east wall'))


def arena(b, f, dz, wall_top):
    """A dueling arena made entirely of earth: a gallery behind the doors, a pit four blocks
    down, earth-lined walls, balconies on three sides overlooking it, a ladder up."""
    x0, z0, x1, z1 = PALACE
    ix0, ix1, iz1 = x0 + 2, x1 - 2, z1 - 2
    gz0, gz1 = dz + 2, dz + 3
    pz0 = gz1 + 1
    fill_tex(b, ix0 - 1, f - 5, gz1, ix1 + 1, f, iz1 + 1, EARTH, salt=70)
    fill(b, ix0, f, gz0, ix1, f, gz1, 'minecraft:polished_andesite')
    air(b, ix0 + 1, f - 3, pz0, ix1 - 1, f, iz1)
    for x in range(ix0, ix1 + 1):
        for z in range(gz0 - 0, iz1 + 1):
            if x in (ix0, ix1) or z == iz1:
                fill_tex(b, x, f + 1, z, x, f + 5, z, EARTH, salt=71)
    for x in range(ix0 - 0, ix1 + 1):
        fill_tex(b, x, f + 1, iz1, x, f + 5, iz1, EARTH, salt=72)
    cx = 62
    for x in range(cx - 1, cx + 2):
        stair(b, (x, f, pz0), 'minecraft:mud_brick_stairs', 'north')
        stair(b, (x, f - 1, pz0 + 1), 'minecraft:mud_brick_stairs', 'north')
        stair(b, (x, f - 2, pz0 + 2), 'minecraft:mud_brick_stairs', 'north')
        put(b, (x, f - 1, pz0), 'minecraft:packed_mud')
        put(b, (x, f - 2, pz0 + 1), 'minecraft:packed_mud')
        put(b, (x, f - 3, pz0 + 2), 'minecraft:packed_mud')
        stair(b, (x, f - 3, pz0 + 3), 'minecraft:mud_brick_stairs', 'north')
    for x in (ix0 + 3, ix1 - 3):
        for z in (pz0 + 2,):
            fill_tex(b, x, f - 3, z + 1, x, f - 2, z + 1, EARTH, salt=73)   # sparring rocks
    # balconies at f+6 along west, east, and over the gallery, earth-railed
    by = f + 6
    for z in range(gz0, iz1 + 1):
        fill(b, ix0, by, z, ix0 + 1, by, z, 'minecraft:packed_mud')
        fill(b, ix1 - 1, by, z, ix1, by, z, 'minecraft:packed_mud')
        if z > gz1:
            put(b, (ix0 + 1, by + 1, z), 'minecraft:mud_brick_wall')
            put(b, (ix1 - 1, by + 1, z), 'minecraft:mud_brick_wall')
    fill(b, ix0, by, gz0, ix1, by, gz1, 'minecraft:packed_mud')
    for x in range(ix0 + 2, ix1 - 1):
        put(b, (x, by + 1, gz1), 'minecraft:mud_brick_wall')
    lx = cx + 3
    for y in range(f + 1, by + 1):
        put(b, (lx, y, gz0), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
    for x in (ix0 + 4, ix1 - 4):
        chain(b, x, f + 12, wall_top - 2, (pz0 + iz1) // 2)
        lantern(b, (x, f + 11, (pz0 + iz1) // 2), hanging=True)
    chest(b, (ix0, by + 1, gz0), 'east', LOOT)
    CHESTS.append(((ix0, by + 1, gz0), 'arena, west balcony corner'))


# --- side stairs, plaza, trees, lanterns, parapets -----------------------------------------------

def side_stairs(b):
    """Flights between rings on the east flank and the north-west, each climbing along the foot
    of a retaining wall (tangential), so the rings stay walkable all the way up."""
    flights = []
    # east flank: find, for k in 0..3, the x of the T(k)/T(k+1) boundary at a chosen z
    for k, z in ((0, 58), (1, 62), (2, 66), (3, 70)):
        xb = max(x for x in range(62, N) if lv(x, z) == k + 1)      # last cell of T(k+1)
        flights.append((xb + 1, z, k, 'east'))
    for k, z in ((0, 80), (1, 84), (2, 88), (3, 76)):
        xb = max(x for x in range(62, N) if lv(x, z) == k + 1)
        flights.append((xb + 1, z, k, 'east'))
    for (x, z, k, side) in flights:
        # a 2-wide flight on T(k) running south against the wall, arriving at T(k+1) height
        xs = (x, x + 1) if side == 'east' else (x - 1, x)
        for i in range(STEP):
            for xx in xs:
                y = surf(k) + 1 + i
                stair(b, (xx, y, z + i), 'minecraft:stone_brick_stairs', 'south')
                for yy in range(surf(k) + 1, y):
                    put(b, (xx, yy, z + i), 'minecraft:stone_bricks')
                air(b, xx, y + 1, z + i, xx, y + 3, z + i)
                RES.add((xx, z + i))
        # landing: onto the higher ring sideways
        for xx in xs:
            put(b, (xx, surf(k + 1), z + STEP), 'minecraft:stone_bricks')
            air(b, xx, surf(k + 1) + 1, z + STEP, xx, surf(k + 1) + 3, z + STEP)
            for yy in range(surf(k) + 1, surf(k + 1)):
                put(b, (xx, yy, z + STEP), 'minecraft:stone_bricks')
            RES.add((xx, z + STEP))
        wall_x = x - 1 if side == 'east' else x
        for zz in range(z + STEP - 1, z + STEP + 2):
            air(b, wall_x, surf(k + 1) + 1, zz, wall_x, surf(k + 1) + 3, zz)
            RES.add((wall_x, zz))
        outer = max(xs) + 1 if side == 'east' else min(xs) - 1
        for i in range(STEP):
            if lv(outer, z + i) == k:
                put(b, (outer, surf(k) + 2 + i, z + i), 'minecraft:stone_brick_wall')
        # keep houses clear of the flight so the ring street can pass round it
        for zz in range(z - 1, z + STEP + 2):
            for xx in range(min(xs) - 3, max(xs) + 4):
                RES.add((xx, zz))


def plaza(b):
    """The gate plaza inside gate 1: market stalls, a cabbage cart, a well, lanterns."""
    y = GRADE
    for (sx, sz, col) in ((54, 37, 'minecraft:green_wool'), (68, 37, 'minecraft:yellow_wool'),
                          (54, 40, 'minecraft:yellow_wool'), (68, 40, 'minecraft:green_wool')):
        for x in range(sx, sx + 3):
            put(b, (x, y + 1, sz), 'minecraft:spruce_slab', {'type': 'top', 'waterlogged': 'false'})
            put(b, (x, y + 3, sz), col)
            put(b, (x, y + 3, sz - 1), col)
        for x in (sx, sx + 2):
            put(b, (x, y + 2, sz), 'minecraft:spruce_fence')
            put(b, (x, y + 2, sz - 1), 'minecraft:spruce_fence')
            put(b, (x, y + 1, sz - 1), 'minecraft:spruce_fence')
        put(b, (sx + 1, y + 2, sz), 'minecraft:flower_pot')
        put(b, (sx + 1, y + 1, sz - 1), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
        for x in range(sx, sx + 3):
            for z in (sz - 1, sz):
                RES.add((x, z))
    # cabbage cart
    put(b, (57, y + 1, 40), 'minecraft:composter', {'level': '0'})
    put(b, (58, y + 1, 40), 'minecraft:moss_block')
    put(b, (58, y + 2, 40), 'minecraft:moss_carpet')
    put(b, (57, y + 2, 40), 'minecraft:azalea_leaves', {'persistent': 'true', 'distance': '1',
                                                         'waterlogged': 'false'})
    put(b, (59, y + 1, 40), 'minecraft:spruce_trapdoor', {'facing': 'east', 'half': 'bottom',
                                                           'open': 'true', 'powered': 'false',
                                                           'waterlogged': 'false'})
    # lanterns either side of the passage
    for x in (57, 67):
        fill(b, x, y + 1, 36, x, y + 2, 36, 'minecraft:stone_brick_wall')
        lantern(b, (x, y + 3, 36))
    for x in range(53, 72):
        for z in range(36, 42):
            RES.add((x, z))


def tree(b, x, y, z, salt, kind='oak'):
    """A small round-crowned tree on the paving at (x, y, z): a dirt pit, a trunk, a leaf crown."""
    put(b, (x, y, z), 'minecraft:rooted_dirt')
    logn = 'minecraft:%s_log' % kind
    leaves = 'minecraft:%s_leaves' % kind
    h = 3 + int(noise(x, y, z, salt) * 2)
    for yy in range(y + 1, y + h + 1):
        put(b, (x, yy, z), logn, {'axis': 'y'})
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            for dy in range(-1, 2):
                r = abs(dx) + abs(dz) + abs(dy) * 1.5
                if r > 3.2 or (dx == 0 and dz == 0 and dy < 1):
                    continue
                if noise(x + dx, y + dy, z + dz, salt + 1) < 0.15 and r > 2:
                    continue
                p = (x + dx, y + h + dy, z + dz)
                if _free(b, p):
                    put(b, p, leaves, {'persistent': 'true', 'distance': '1', 'waterlogged': 'false'})
    put(b, (x, y + h + 2, z), leaves, {'persistent': 'true', 'distance': '1', 'waterlogged': 'false'})
    RES.add((x, z))


def greenery(b):
    """A few trees in the gaps the houses left, the biggest ones first."""
    placed = 0
    spots = []
    for (x, z), k in LV.items():
        if k < 0 or k > 3:
            continue
        free = all(lv(x + dx, z + dz) == k and (x + dx, z + dz) not in RES
                   for dx in range(-2, 3) for dz in range(-2, 3))
        if free:
            spots.append((noise(x, k, z, 90), x, z, k))
    spots.sort()
    taken = []
    for (_, x, z, k) in spots:
        if any(abs(x - tx) + abs(z - tz) < 14 for tx, tz in taken):
            continue
        tree(b, x, surf(k), z, 91 + placed, kind=('oak', 'spruce', 'oak', 'jungle')[placed % 4])
        taken.append((x, z))
        placed += 1
        if placed >= 9:
            break
    return placed


def parapets_and_lanterns(b):
    """A stone parapet along every terrace edge not built on, a lantern post every so often."""
    n = 0
    for (x, z), k in LV.items():
        if k < 0 or (x, z) in RES:
            continue
        y = surf(k)
        lower = [lv(x + dx, z + dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        if min(lower) < k and min(lower) != WALL_LV:
            p = (x, y + 1, z)
            if _free(b, p):
                put(b, p, 'minecraft:stone_brick_wall')
                if noise(x, k, z, 95) < 0.06:
                    put(b, (x, y + 2, z), 'minecraft:stone_brick_wall')
                    lantern(b, (x, y + 3, z))
                    n += 1
    return n


def sky(b):
    """Explicit air over every spire cell up to TOP wherever nothing is built, so a mountain
    slope rising above the sampled surface cannot bury the terraces."""
    for (x, z) in LV:
        g = surf(max(LV[(x, z)], 0))
        for y in range(g + 1, TOP + 1):
            if (x, y, z) not in b:
                b[(x, y, z)] = ('minecraft:air', None, None)
    for x in range(58, 67):
        for z in range(3, 31):
            for y in range(GRADE + 1, TOP + 1):
                if (x, y, z) not in b:
                    b[(x, y, z)] = ('minecraft:air', None, None)


def npc_spawns(b):
    def ok(p):
        x, y, z = p
        below = b.get((x, y - 1, z))
        a1, a2 = b.get((x, y, z)), b.get((x, y + 1, z))
        from earth_nbt import is_solid
        return (below is not None and is_solid(below[0]) and
                (a1 is None or a1[0] == 'minecraft:air') and (a2 is None or a2[0] == 'minecraft:air'))

    want = [
        ('guard', (61, GRADE + 1, 28), 'bridge end, before gate 1'),
        ('guard', (63, GRADE + 1, 28), 'bridge end, before gate 1'),
        ('gate_earthbender', (62, GRADE + 1, 38), 'gate plaza, opens gate 1'),
        ('guard', (60, GRADE + 1, 39), 'gate plaza'),
        ('merchant', (55, GRADE + 1, 38), 'plaza stall'),
        ('merchant', (69, GRADE + 1, 38), 'plaza stall'),
        ('townsfolk', (58, GRADE + 1, 41), 'cabbage cart'),
        ('guard', (62, surf(1) + 1, 47), 'top of the first stair, before gate 2'),
        ('gate_earthbender', (61, surf(2) + 1, 57), 'behind gate 2, T2 landing'),
        ('guard', (61, surf(4) + 1, 72), 'palace forecourt, gate 3'),
        ('guard', (63, surf(4) + 1, 72), 'palace forecourt, gate 3'),
        ('king', (62, surf(4) + 1, 81), 'throne room, before the dais'),
        ('noble', (58, surf(4) + 1, 78), 'throne room'),
        ('noble', (66, surf(4) + 1, 78), 'throne room'),
        ('guard', (57, surf(4) + 1, 83), 'throne room, by the west door'),
        ('rumble_spectator', (56, surf(4) + 7, 90), 'arena west balcony'),
        ('chute_operator', (CHUTE[0][0] + 2, CHUTE[0][1], CHUTE[0][2]), 'S4 loading platform'),
        ('chute_operator', (CHUTE[-1][0] + 1, CHUTE[-1][1], CHUTE[-1][2]), 'S0 loading point'),
    ]
    for role, p, note in want:
        if ok(p):
            NPC_SPAWNS.append({'role': role, 'pos': list(p), 'note': note})
        else:
            print('    npc spawn rejected:', role, p, note)
    # townsfolk / merchants in front of house doors, spread over the rings
    used = 0
    for i, (x0, z0, x1, z1, fy, kind, _o) in enumerate(HOUSES):
        if i % 4 != 1:
            continue
        for (x, z) in ((x0 - 1, (z0 + z1) // 2), (x1 + 1, (z0 + z1) // 2),
                       ((x0 + x1) // 2, z0 - 1), ((x0 + x1) // 2, z1 + 1)):
            p = (x, fy + 1, z)
            if lv(x, z) == (fy - GRADE) // STEP and ok(p):
                role = 'merchant' if kind in ('shop', 'pottery') else 'townsfolk'
                NPC_SPAWNS.append({'role': role, 'pos': list(p),
                                   'note': 'street before a %s on T%d' % (kind, (fy - GRADE) // STEP)})
                used += 1
                break
        if used >= 14:
            break


def extra_chests(b):
    # in a pottery workshop and a T2 house
    for (x0, z0, x1, z1, fy, kind, o) in HOUSES:
        if kind == 'pottery':
            p = (x1 - 1, fy + 1, (z0 + z1) // 2)
            chest(b, p, 'west', LOOT)
            CHESTS.append((p, 'pottery workshop on the gate plaza'))
            break
    for (x0, z0, x1, z1, fy, kind, o) in HOUSES:
        if fy == surf(2) and kind == 'house' and o in ('north', 'south') and x1 - x0 >= 4:
            p = (x0 + 1, fy + 1, (z0 + z1) // 2)
            if b.get((x0 + 2, fy + 1, (z0 + z1) // 2), ('minecraft:air',))[0] == 'minecraft:air' \
                    and b.get(p, ('minecraft:air',))[0] == 'minecraft:air':
                chest(b, p, 'east', LOOT)
                CHESTS.append((p, 'house on T2'))
                break


def review_copy(b):
    """The build without explicit air and without blocks buried on all six sides by full opaque
    blocks -- what the textured renderer can hold in memory. Review only; never shipped."""
    def opaque(v):
        if v is None or v[0] == 'minecraft:air':
            return False
        n = v[0]
        return not any(k in n for k in ('stairs', 'slab', 'wall', 'fence', 'pane', 'bars', 'leaves',
                                        'glass', 'door', 'rail', 'lantern', 'chain', 'ladder', 'pot',
                                        'water', 'carpet', 'trapdoor', 'rod', 'chest', 'gate'))
    out = {}
    for (x, y, z), v in b.items():
        if v[0] == 'minecraft:air':
            continue
        if all(opaque(b.get(q)) for q in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z),
                                          (x, y - 1, z), (x, y, z + 1), (x, y, z - 1))):
            continue
        out[(x, y, z)] = v
    return out


def main():
    b = {}
    terrain(b)
    city_wall(b)
    bridge(b)
    avenue(b)
    gatehouse1(b)
    gatehouse2(b)
    pads = chute(b)
    palace(b)
    plaza(b)
    side_stairs(b)
    counts = [pack_ring(b, k, 100 + 10 * k) for k in range(4)]
    trees = greenery(b)
    lamps = parapets_and_lanterns(b)
    extra_chests(b)
    sky(b)
    npc_spawns(b)
    ents = [entity(p[0] + 0.5, p[1] + 1.0, p[2] + 0.5, 'minecraft:minecart')
            for (p, _, name) in (pads[0], pads[-1])]
    problems = write_structure('omashu', b, ents)
    x0, z0, x1, z1 = PALACE
    f = surf(4)
    # the renderer cannot hold the full template's ~1M explicit air cells: a review copy without them
    write_structure('omashu_view', review_copy(b), out_dir=REVIEW, check_gates=False)
    write_structure('omashu_palace_throne', section(b, None, x0, f - 6, z0, x1, TOP, 84),
                    out_dir=REVIEW, check_gates=False)
    write_structure('omashu_palace_arena', section(b, None, x0, f - 6, 87, x1, TOP, z1),
                    out_dir=REVIEW, check_gates=False)
    print('houses per ring', counts, 'total', len(HOUSES), 'trees', trees, 'lantern posts', lamps)
    print('gates (min corner, max corner):')
    for g in GATES:
        print('   ', g)
    print('chute pads (pad block pos, facing, name):')
    for p in pads:
        print('   ', p)
    print('minecarts at', [(e['pos'][2][0][1], e['pos'][2][1][1], e['pos'][2][2][1]) for e in ents])
    print('chests:', CHESTS)
    out = os.path.join(ROOT, 'docs', 'superpowers', 'sdd', 'earth-world', 'npc_spawns', 'omashu.json')
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, 'w', encoding='utf-8') as fh:
        json.dump(NPC_SPAWNS, fh, indent=2)
        fh.write('\n')
    print('npc spawns', len(NPC_SPAWNS), '->', out)
    raise SystemExit(1 if problems else 0)


if __name__ == '__main__':
    main()
