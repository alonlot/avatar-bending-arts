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
from earth_nbt import (REVIEW, rotate_cw, ROOT, air, chain, chest, emblem, entity, fill, fill_tex, lantern,
                       noise, put, rail, section, slab, stair, tex, write_structure)

N = 124                    # footprint side (x and z)
RCX, RCZ = 62, 62         # rim / gorge centre (the spire shares it: one symmetric cone)
GRADE = 20                 # rim / T0 surface block y: the exposed rock shaft below the city
STEP = 10                  # terrace rise
TOP = 124                  # highest y the template writes (sky air ceiling): GRADE + 7 * STEP + 34
RIM_IN, RIM_OUT = 61.0, 62.4
SX, SZ, SAX, SAZ, SP = 62, 62, 41, 41, 3.0   # spire outline: a squircle of half-width 41 (x 21..103), so terrace sides run straight
RW = [5, 4, 4, 5, 4, 3, 3]               # ring widths, equal all round: T0..T6 (T0 plaza, T3 gate 2); T7 is the summit
NR = len(RW)                             # number of rings below the summit plateau
G = 3                                    # gate 2 stands at the head of this ring's first rows
RING = [2.5]                             # edge-distance thresholds: wall | T0 | ... | T6 | summit
for _w in RW:
    RING.append(RING[-1] + _w)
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
CLIFF_BANDS = [   # strata: each band mixes two or three stones of near luma, in patches
    ('minecraft:stone', 'minecraft:andesite', 'minecraft:stone'),
    ('minecraft:andesite', 'minecraft:stone', 'minecraft:tuff'),
    ('minecraft:stone', 'minecraft:cobblestone', 'minecraft:andesite'),
    ('minecraft:tuff', 'minecraft:andesite', 'minecraft:stone'),
]


def cliff_tex(x, y, z, salt=0):
    """The spire's rock: horizontal strata a few blocks thick (wavy by position) and, inside each
    stratum, patches of 3-6 cells of one stone -- no single-cell specks."""
    band = int(y / 4.0 + noise(x // 8, 1, z // 8, 77) * 1.5)
    n = noise(x // 4, y // 2, z // 5, 79 + salt)
    pal = CLIFF_BANDS[band % len(CLIFF_BANDS)]
    return pal[0] if n < 0.4 else pal[1] if n < 0.75 else pal[2]


FACES = {   # retaining-wall stone by terrace: rough below, dressed above
    0: [('minecraft:cobblestone', 3), ('minecraft:andesite', 3), ('minecraft:stone', 2),
        ('minecraft:mossy_cobblestone', 1)],
    1: [('minecraft:cobblestone', 3), ('minecraft:andesite', 3), ('minecraft:stone', 2),
        ('minecraft:mossy_cobblestone', 1)],
    2: [('minecraft:stone_bricks', 5), ('minecraft:cracked_stone_bricks', 1),
        ('minecraft:mossy_stone_bricks', 1), ('minecraft:andesite', 1)],
    3: [('minecraft:stone_bricks', 4), ('minecraft:polished_andesite', 2)],
    4: [('minecraft:polished_andesite', 4), ('minecraft:smooth_stone', 1),
        ('minecraft:chiseled_stone_bricks', 1)],
}
PLAZA = [('minecraft:polished_andesite', 4), ('minecraft:stone_bricks', 2),
         ('minecraft:smooth_stone', 1)]
# roofs: green, not teal. Weathered copper is the muted green of the show's tiles; dark prismarine
# and mossy stone bricks add depth; a little oxidized copper survives as accents only.
CU = {'stairs': 'minecraft:weathered_cut_copper_stairs',
      'slab': 'minecraft:weathered_cut_copper_slab', 'full': 'minecraft:weathered_cut_copper'}
CU_W = CU
CU_X = {'stairs': 'minecraft:oxidized_cut_copper_stairs', 'slab': 'minecraft:oxidized_cut_copper_slab',
        'full': 'minecraft:oxidized_cut_copper'}
CU_D = {'stairs': 'minecraft:dark_prismarine_stairs', 'slab': 'minecraft:dark_prismarine_slab',
        'full': 'minecraft:dark_prismarine'}
CU_M = {'stairs': 'minecraft:mossy_stone_brick_stairs', 'slab': 'minecraft:mossy_stone_brick_slab',
        'full': 'minecraft:mossy_stone_bricks'}
ROOFS = [CU, CU, CU, CU_D, CU_M, CU, CU, CU_X, CU_D, CU, CU, CU_M, CU]


def roof_mat(x, z, salt=0):
    return ROOFS[int(noise(x, 5, z, 700 + salt) * 97) % len(ROOFS)]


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
    return (abs(x - SX) / SAX) ** SP + (abs(z - SZ) / SAZ) ** SP <= 1.0


def build_levels():
    """LV[(x,z)] = terrace index 0..4, WALL_LV for the city wall band; ED = edge distance (blocks) of every spire cell; OUTD = distance of a gorge cell to the
    spire (negative-side distance, plain Euclid)."""
    ins = {(x, z) for x in range(N) for z in range(N) if spire_inside(x, z)}
    ins.discard((SX, SZ - SAZ))                # the lone tip cells of the superellipse
    ins.discard((SX, SZ + SAZ))
    border = [(x, z) for x in range(N) for z in range(N) if (x, z) not in ins and any(
        (x + dx, z + dz) in ins for dx in (-1, 0, 1) for dz in (-1, 0, 1))]
    inner = [(x, z) for (x, z) in ins if any((x + dx, z + dz) not in ins
                                             for dx in (-1, 0, 1) for dz in (-1, 0, 1))]
    lv, ed = {}, {}
    for (x, z) in ins:
        best = min((x - ox) ** 2 + (z - oz) ** 2 for (ox, oz) in border)
        e = math.sqrt(best)
        ed[(x, z)] = e
        if e < RING[0]:
            lv[(x, z)] = WALL_LV
        else:
            k = NR
            for i in range(1, NR + 1):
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
# where each terrace begins on the avenue axis, and the face of gate 1
ZB = {k: min(z for (x, z), kk in LV.items() if x == 62 and kk == k) for k in range(0, NR + 1)}
PALACE = (53, SZ - 8, 71, SZ + 8)         # centred exactly on the apex (62, 62): 19 wide, 17 deep          # x0, z0, x1, z1: the summit, forced to T(NR) below
for _x in range(PALACE[0] - 1, PALACE[2] + 2):
    for _z in range(PALACE[1] - 3, PALACE[3] + 2):
        if LV.get((_x, _z), -9) >= 0:
            LV[(_x, _z)] = NR
GATE1_Z = min(z for (x, z) in LV if x == 62)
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
                        put(b, (x, y, z), cliff_tex(x, y, z, 2))
                put(b, (x, GRADE, z), tex([('minecraft:stone', 4), ('minecraft:gravel', 2),
                                           ('minecraft:coarse_dirt', 2), ('minecraft:andesite', 2)],
                                          x, GRADE, z, 4))
            elif r < RIM_OUT:
                d = OUTD.get((x, z), 99)
                [put(b, (x, yy, z), cliff_tex(x, yy, z, 5)) for yy in (0, 1)]
                if 0.1 < noise(x // 2, 0, z // 2, 9) and abs(r - 54.0) < 1.4 and d > 3:
                    put(b, (x, 1, z), 'minecraft:water', {'level': '0'})
                ang = int((math.atan2(z - SZ, x - SX) + math.pi) * 5.0)
                for y in range(2, TOP + 1):
                    if y > GRADE:
                        put(b, (x, y, z), 'minecraft:air')
                        continue
                    # the spire's rock shaft: a ragged, flared pillar -- big lobes by angle and
                    # height, outcrops (3-block noise), and ledges every nine layers
                    bay = 1.0 - (0.9 * math.exp(-((x - SX) / 11.0) ** 2) if z < SZ else 0.0)   # keep the gorge open under the bridge
                    flare = bay * ((GRADE - y) * 0.3 + (noise(x // 3, y // 4, z // 3, 6) - 0.5) * 5.0
                             + (noise(ang, y // 7, 0, 14) - 0.5) * 5.0
                             + (2.2 if y % 9 in (0, 1) and noise(x // 4, y // 9, z // 4, 8) > 0.35 else 0.0)
                             + (noise(x, y, z, 10) - 0.5) * 0.8)
                    flare = max(flare, 0.0)
                    if d <= flare:
                        put(b, (x, y, z), cliff_tex(x, y, z, 7))
                    else:
                        put(b, (x, y, z), 'minecraft:air')
                # scree and boulders on the gorge floor
                if noise(x // 2, 2, z // 2, 11) < 0.08:
                    put(b, (x, 2, z), cliff_tex(x, 2, z, 12))
    for (x, z), k in LV.items():
        e = ED[(x, z)]
        # cliff shell below GRADE (4 thick), core left to the ground
        ang = int((math.atan2(z - SZ, x - SX) + math.pi) * 5.0)
        notch = 3.4 * noise(x // 3, 0, z // 3, 31) * noise(ang, 0, 1, 32) * 2.0
        for y in range(2, GRADE):
            nd = notch * noise(x // 3, y // 4, z // 3, 33) if y < GRADE - 4 else 0.0
            if e < 1.0 + nd and e < RING[0] + 1:
                put(b, (x, y, z), 'minecraft:air')          # a notch in the face: the shaft is ragged
            elif e < 4.5 or y >= GRADE - 2:
                put(b, (x, y, z), cliff_tex(x, y, z, 8))
        kk = max(k, 0)
        top = surf(kk)
        lower = min([max(lv(x + dx, z + dz), 0) if lv(x + dx, z + dz) != -9 else -1
                     for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))])
        edge = lower < kk and lower >= 0
        crag = z > PALACE[3] + 1 and k >= 0   # the back of the hill behind the palace: rock gardens
        along = x + z
        for y in range(GRADE, top):
            if not (edge and y > surf(lower)):
                blk = tex(ROCK, x, y, z, 13)
            elif crag:
                blk = cliff_tex(x, y, z, 15)
            elif y == top - 1:
                blk = 'minecraft:polished_andesite'            # cornice course
            elif y == top - 2 and top - surf(lower) >= 6:
                blk = 'minecraft:deepslate_bricks'             # dark string course
            elif y == surf(lower) + 1:
                blk = 'minecraft:andesite'                     # plinth
            elif along % 5 == 0 and surf(lower) + 4 <= y <= surf(lower) + 5 and top - surf(lower) >= 7:
                blk = 'minecraft:polished_blackstone'          # a window into rooms in the rock
            elif along % 10 == 7:
                blk = 'minecraft:chiseled_stone_bricks' if y % 4 == 0 else 'minecraft:stone_bricks'
            else:
                blk = tex(FACES[min(4, kk * 5 // (NR + 1))], x, y, z, 13)
            put(b, (x, y, z), blk)
        if crag:
            top_blk = tex([('minecraft:stone', 3), ('minecraft:moss_block', 2),
                           ('minecraft:coarse_dirt', 2), ('minecraft:andesite', 2)], x, top, z, 16)
            put(b, (x, top, z), top_blk)
            # terraced gardens: grass beds with flowers and azaleas on the crag steps
            if noise(x // 2, top, z // 2, 19) < 0.55:
                put(b, (x, top, z), 'minecraft:grass_block', {'snowy': 'false'})
                r = noise(x, top + 1, z, 20)
                plant = ('minecraft:flowering_azalea' if r < 0.12 else 'minecraft:azalea' if r < 0.2
                         else 'minecraft:poppy' if r < 0.3 else 'minecraft:dandelion' if r < 0.38
                         else 'minecraft:allium' if r < 0.44 else 'minecraft:grass' if r < 0.7 else None)
                if plant:
                    put(b, (x, top + 1, z), plant)
            elif top_blk == 'minecraft:moss_block' and noise(x, top, z, 17) < 0.3:
                put(b, (x, top + 1, z), 'minecraft:moss_carpet')
        else:
            put(b, (x, top, z), tex(PLAZA if kk >= 3 else PAVING, x, top, z, 14 + kk))


def city_wall(b):
    """The outer wall on the band round the cliff top: 9 tall, crenellated, with square towers."""
    band = [p for p, k in LV.items() if k == WALL_LV]
    for (x, z) in band:
        fill_tex(b, x, GRADE + 1, z, x, GRADE + 2, z, CITY_WALL, salt=20)
        outer = any((x + dx, z + dz) not in LV for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if outer:
            if (x + z) % 2 == 0:
                put(b, (x, GRADE + 3, z), tex(CITY_WALL, x, GRADE + 3, z, 21))
            else:
                slab(b, (x, GRADE + 3, z), 'minecraft:stone_brick_slab')
        else:
            put(b, (x, GRADE + 2, z), tex(PAVING, x, GRADE + 2, z, 22))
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
    fill_tex(b, x0, base + 1, z0, x1, base + 8, z1, CITY_WALL, salt=23)
    for y in (base + 3, base + 6):
        for (x, z) in ((cx, z0), (cx, z1), (x0, cz), (x1, cz)):
            put(b, (x, y, z), 'minecraft:spruce_fence')
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            RES.add((x, z))
            if (x, z) not in LV:          # a buttress down the cliff where the tower overhangs
                for y in range(4, base + 1):
                    put(b, (x, y, z), tex(CITY_WALL, x, y, z, 24))
    mat = roof_mat(cx, cz, 3)
    skirt(b, x0, z0, x1, z1, base + 5, mat)
    hip_roof(b, x0, z0, x1, z1, base + 8, mat, oh=1)


# --- roofs --------------------------------------------------------------------------------------

PROTECT = set()     # cells nothing decorative may fill (the chute's rail and head room)


def _free(b, pos):
    if pos in PROTECT:
        return False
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
    moss = 'minecraft:moss_block' if noise(x0, fy, z0, 77) < 0.35 else None   # moss along some ridges
    if kind == 'hall':
        skirt(b, x0, z0, x1, z1, top, mat, oh=1)
        fill_tex(b, x0 + 1, top + 1, z0 + 1, x1 - 1, top + 2, z1 - 1, walls, salt + 3)
        ridge = hip_roof(b, x0 + 1, z0 + 1, x1 - 1, z1 - 1, top + 2, mat, oh=1, ridge_cap=moss)
    else:
        ridge = hip_roof(b, x0, z0, x1, z1, top, mat, oh=1, ridge_cap=moss)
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


def _fits(k, x0, z0, x1, z1, outward, mode):
    """Can a house stand on terrace k over x0..x1/z0..z1? `outward` is the side away from its
    door. mode 'back': that side is against the next terrace's retaining wall; 'perch': that side
    stands on the terrace's outer edge; 'free': anywhere with a street before the door."""
    for (x, z) in _rect(x0, z0, x1, z1):
        if lv(x, z) != k or (x, z) in RES:
            return False
    for (x, z) in _rect(x0 - 1, z0 - 1, x1 + 1, z1 + 1):
        if (x, z) in OCC:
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
    # keep the foot of the next retaining wall open: a two-cell street, the wall face shows
    clr = 2 if RW[k] >= 5 else 1
    for (x, z) in _rect(x0 - clr, z0 - clr, x1 + clr, z1 + clr):
        if lv(x, z) > k:
            return False
    if mode == 'perch':
        if sum(1 for c in out_cells if lv(*c) < k) < 0.5 * len(out_cells):
            return False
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
    """Fill terrace k. First a row of houses with their backs to the next terrace's retaining
    wall (their facades and roofs then hide that wall, so the city reads as buildings stacked on
    buildings), doors on the street in front; then a row perched on the outer edge where the
    terrace is wide enough; then whatever still fits."""
    if RW[k] <= 3:
        return 0                         # the narrowest terraces: pavilions only (fill_gaps)
    sizes_long = [7, 5, 8, 6, 6, 5, 7, 9, 6, 4, 8, 5]
    placed = 0
    cells = sorted((p for p, kk in LV.items() if kk == k),
                   key=lambda p: math.atan2(p[1] - SZ, p[0] - SX))
    for mode in ('perch', 'free'):
        for (x, z) in cells:
            for outward in ('north', 'south', 'west', 'east'):
                dx, dz = DIRS[outward]
                nb = lv(x + dx, z + dz)
                if mode == 'perch' and nb >= k:
                    continue
                if mode == 'free' and nb != k:
                    continue
                n = noise(x, k, z, salt + len(mode))
                if noise(x, k, z, salt + 9) < (0.3 if mode == 'perch' else 0.55):
                    continue                    # leave gaps: open street, bare wall
                depths = (4, 3) if mode == 'perch' else (3,)
                if RW[k] < 7:
                    depths = (3,)
                ln = sizes_long[int(n * 97) % len(sizes_long)]
                done = False
                for dd in depths:
                    for ll in (ln, 6, 5, 4, 3):
                        if dd == 3 and ll > 6:
                            continue
                        for r in _rects(x, z, outward, dd, ll):
                            if _fits(k, *r, outward, mode):
                                _place(b, k, r, outward, n, salt, mode)
                                placed += 1
                                done = True
                                break
                        if done:
                            break
                    if done:
                        break
    return placed


def _place(b, k, r, outward, n, salt, mode='perch'):
    x0, z0, x1, z1 = r
    fy = surf(k)
    w, d = x1 - x0 + 1, z1 - z0 + 1
    style = ['grey', 'pale', 'grey', 'smooth', 'tan', 'grey', 'pale'][int(n * 1000) % 7]
    storeys = 1
    m = noise(x0, k, z0, salt + 1)
    if m > 0.55 - 0.05 * k:
        storeys = 2
    if m > 0.82 - 0.08 * k and min(w, d) >= 5:
        storeys = 3
    if min(w, d) <= 3:
        storeys = 1
    mat = roof_mat(x1, z1, salt)
    s = salt + x0 * 7 + z0
    if k == 0 and mode == 'perch' and z1 < SZ - 8 and min(w, d) >= 3:
        # the north street behind the wall: workshops and shopfronts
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



def flight_rows(k):
    """The rows (z) of ring k on the avenue axis that carry its flight. Ring 0 gives its first
    rows to gate 1's passage and the plaza; the gate ring gives three rows to gate 2."""
    za, zb = ZB[k], ZB[k + 1] - 1
    if k == 0:
        za = GATE1_Z + 5
    if k == G:
        za += 3
    return za, zb


def avenue(b):
    """The avenue is a switchback: one flight per ring, climbing a full terrace (STEP) along the
    ring -- east-west, across the avenue strip x 59..64 -- on an embankment over the ring, then
    a step south onto the next ring where the next flight climbs back the other way. Ring widths
    need not match the step height. Even rings climb westward (from x=64), odd ones eastward."""
    for k in range(NR):
        za, zb = flight_rows(k)
        west = (k % 2 == 0)
        for j in range(STEP):
            x = 64 - j if west else 59 + j
            y = surf(k) + 1 + j
            for z in range(za, zb + 1):
                stair(b, (x, y, z), 'minecraft:stone_brick_stairs', 'west' if west else 'east')
                # a ribbed flight, not a solid wedge: full piers every third step and at both ends, a
                # two-block course under the stairs between them, daylight below that
                solid = j % 3 == 0 or j == STEP - 1
                for yy in range(surf(k), y):
                    if solid or yy >= y - 2:
                        put(b, (x, yy, z), tex(RETAIN, x, yy, z, 25))
                air(b, x, y + 1, z, x, y + 4, z)
            # parapets on the north edge (not the arrival column) and the south edge (not the top)
            if j >= 1:
                put(b, (x, y + 1, za - 1), 'minecraft:stone_brick_wall')
            if j <= STEP - 2:
                put(b, (x, y + 1, zb + 1), 'minecraft:stone_brick_wall')
        xe = 64 - STEP if west else 59 + STEP         # beyond the top step: a drop, so a rail
        for z in range(za, zb + 1):
            put(b, (xe, surf(k + 1) + 1, z), 'minecraft:stone_brick_wall')
    for z in range(GATE1_Z, PALACE[1]):
        for x in range(AV_X0 - 6, AV_X1 + 7):
            RES.add((x, z))


def carved_emblem(b, cx, cy, cz, radius):
    """The Earth Kingdom emblem carved on a vertical face at z=cz: a pale smooth panel, the
    square-circle-square in dark deepslate tiles, a polished deepslate centre."""
    for u in range(-radius, radius + 1):
        for v in range(-radius, radius + 1):
            put(b, (cx + u, cy + v, cz), 'minecraft:smooth_stone')
    emblem(b, cx, cy, cz, 'x', radius, 'minecraft:deepslate_tiles', 'minecraft:polished_deepslate')


def gate_slab(b, z0, y_floor):
    """5 wide x 9 tall x 2 thick earthbent gate (90 blocks, under the flood cap 96)."""
    fill(b, AV_X0, y_floor + 1, z0, AV_X1, y_floor + 9, z0 + 1, GATE, {'open': 'false'})
    return (AV_X0, y_floor + 1, z0), (AV_X1, y_floor + 9, z0 + 1)


GATES = []
PALACE_TOP = []
DOORS = []
ARENA = {}


def gatehouse1(b):
    """Gate 1 at the bridgehead: a sheer gatehouse in the wall, the emblem over the gate, a
    two-tier pagoda roof. The passage behind the gate opens onto the plaza."""
    x0, x1, z0, z1 = 54, 70, GATE1_Z, GATE1_Z + 3
    H = 19                                   # gatehouse body height over GRADE
    fill_tex(b, x0, GRADE + 1, z0, x1, GRADE + H, z1, CITY_WALL, salt=30)
    air(b, AV_X0, GRADE + 1, z0 + 2, AV_X1, GRADE + 9, z1)
    GATES.append(gate_slab(b, z0, GRADE))
    # a recessed frame round the gate and the emblem above it on the sheer face
    for y in range(GRADE + 1, GRADE + 11):
        for x in (AV_X0 - 1, AV_X1 + 1):
            put(b, (x, y, z0), 'minecraft:chiseled_stone_bricks' if y % 3 == 0
                else 'minecraft:polished_andesite')
    for x in range(AV_X0 - 1, AV_X1 + 2):
        put(b, (x, GRADE + 10, z0), 'minecraft:polished_andesite')
    carved_emblem(b, 62, GRADE + 14, z0, 4)
    # pilasters and arrow slits
    for x in (x0 + 1, x0 + 4, x1 - 4, x1 - 1):
        for y in range(GRADE + 11, GRADE + H):
            put(b, (x, y, z0), 'minecraft:polished_andesite')
        put(b, (x, GRADE + 15, z0), 'minecraft:iron_bars')
    for x in range(x0, x1 + 1):
        put(b, (x, GRADE + H, z0), 'minecraft:spruce_planks')
    # two-tier pagoda roof
    skirt(b, x0, z0, x1, z1, GRADE + H, CU, oh=2)
    fill_tex(b, x0 + 3, GRADE + H + 1, z0 + 1, x1 - 3, GRADE + H + 3, z1 - 1, CITY_WALL, salt=31)
    for x in range(x0 + 4, x1 - 3, 2):
        put(b, (x, GRADE + H + 2, z0 + 1), 'minecraft:spruce_fence')
    for x in range(x0 + 3, x1 - 2):
        put(b, (x, GRADE + H + 3, z0 + 1), 'minecraft:spruce_planks')
    hip_roof(b, x0 + 3, z0 + 1, x1 - 3, z1 - 1, GRADE + H + 3, CU, oh=2, ridge_cap='minecraft:gold_block')
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            RES.add((x, z))
    # inner plaza face: green and gold hangings either side of the passage
    for x in (AV_X0 - 2, AV_X1 + 2):
        for y in range(GRADE + 5, GRADE + 9):
            put(b, (x, y, z1), 'minecraft:green_wool' if y < GRADE + 8 else 'minecraft:yellow_wool')


def gatehouse2(b):
    """Gate 2 at the head of the gate ring (T3): a stone gatehouse two rows thick across the
    avenue, the passage straight through, the flight above it climbing beyond."""
    z0 = ZB[G]
    x0, x1 = 54, 70
    fy = surf(G)
    top = fy + 16
    for x in range(x0, x1 + 1):
        for z in (z0, z0 + 1):
            fill_tex(b, x, fy + 1, z, x, top, z, CITY_WALL, salt=32)
            RES.add((x, z))
    air(b, AV_X0, fy + 1, z0, AV_X1, fy + 9, z0 + 1)
    GATES.append(gate_slab(b, z0, fy))
    carved_emblem(b, 62, fy + 13, z0, 2)
    for y in range(fy + 1, fy + 11):
        for x in (AV_X0 - 1, AV_X1 + 1):
            put(b, (x, y, z0), 'minecraft:polished_andesite' if y % 3 else
                'minecraft:chiseled_stone_bricks')
    for x in range(x0, x1 + 1):
        put(b, (x, top, z0), 'minecraft:spruce_planks')
    skirt(b, x0, z0, x1, z0 + 1, top, CU, oh=2)
    hip_roof(b, x0 + 2, z0, x1 - 2, z0 + 1, top + 1, CU, oh=2, ridge_cap='minecraft:gold_block')


def bridge(b):
    """One long, narrow stone bridge from the rim across the gorge to gate 1: a 3-wide deck,
    parapets, two piers with arches, lantern posts."""
    z_rim = int(RCZ - RIM_OUT) + 1
    z_end = GATE1_Z - 1
    g0 = int(RCZ - RIM_IN) + 1               # first gorge cell on the axis
    for z in range(z_rim, z_end + 1):
        fill(b, 60, GRADE - 2, z, 64, GRADE, z, 'minecraft:stone_bricks')
        for x in range(61, 64):
            put(b, (x, GRADE, z), 'minecraft:polished_andesite' if x != 62 else 'minecraft:smooth_stone')
        put(b, (60, GRADE + 1, z), 'minecraft:stone_brick_wall')
        put(b, (64, GRADE + 1, z), 'minecraft:stone_brick_wall')
        air(b, 61, GRADE + 1, z, 63, GRADE + 5, z)
        for x in (60, 64):
            stair(b, (x, GRADE - 3, z), 'minecraft:stone_brick_stairs',
                  'east' if x == 60 else 'west', half='top')
    span = z_end - g0
    piers = (g0 + span // 3, g0 + (2 * span) // 3)
    for pz in piers:
        for z in (pz, pz + 1):                    # a slim shaft, 3 x 2, tapering to a small foot
            fill_tex(b, 61, 2, z, 63, GRADE - 3, z, CITY_WALL, salt=40)
        for z in range(pz - 1, pz + 3):
            fill_tex(b, 60, 2, z, 64, 5, z, CITY_WALL, salt=41)
    edges = [g0 - 1] + [q for pz in piers for q in (pz - 2, pz + 2)] + [z_end]
    spans = [(edges[i], edges[i + 1]) for i in range(0, len(edges), 2)]
    for (za, zb) in spans:
        mid, half = (za + zb) / 2.0, (zb - za) / 2.0 + 1
        for z in range(za, zb + 1):
            t = abs(z - mid) / half
            depth = int(round(1 + 3 * (t ** 2.2)))
            for x in range(60, 65):
                fill(b, x, GRADE - 2 - depth, z, x, GRADE - 3, z, 'minecraft:stone_bricks')
    for z in (g0,) + piers:
        for x in (60, 64):
            put(b, (x, GRADE + 2, z), 'minecraft:stone_brick_wall')
            lantern(b, (x, GRADE + 3, z))
    # the bridgehead on the rim: two stone posts with lanterns
    for x in (59, 65):
        fill(b, x, GRADE + 1, z_rim + 1, x, GRADE + 4, z_rim + 1, 'minecraft:stone_bricks')
        put(b, (x, GRADE + 5, z_rim + 1), 'minecraft:chiseled_stone_bricks')
        lantern(b, (x, GRADE + 6, z_rim + 1))
    for z in range(z_rim, z_end + 1):
        for x in range(58, 67):
            RES.add((x, z))


CHUTES = []         # one list per chute of (x, y_rail, z, shape) in ride order, top first
CHUTE = []          # the same cells of every chute, concatenated (the first cell of each chute is its top)


def _ascend_toward(dx, dz):
    return {(0, -1): 'ascending_north', (0, 1): 'ascending_south',
            (1, 0): 'ascending_east', (-1, 0): 'ascending_west'}[(dx, dz)]


def ground_top(x, z):
    """Block y of the highest thing under a cell before any chute is built."""
    k = lv(x, z)
    if k == -9:
        return 2                        # gorge floor: a viaduct standing out over the gap
    if k == WALL_LV:
        return GRADE + 3                # the crenellated city wall
    return surf(k)


def walk_chute(start, d, cw, y0, w_cap, floor_y, max_cells=400):
    """Walk one chute round the outer faces of the cone, a square spiral that hugs the terraces.
    Cells are 4-connected. The rail drops one block every second cell (one rise per two cells),
    only entering a straight cell (a curve or a corner cannot slope); when the next terrace is
    in the way the line steps one cell outward and carries on, so each leg runs down along a
    tread as a viaduct that is nine blocks over its floor at the top and rests on it at the
    bottom. cw / ccw is the sense seen from above. Returns the xz cells and their y."""
    x, z = start
    cells = [(x, z)]
    ys = [y0]
    y = y0
    dropped = False

    def rot(dd):
        return (-dd[1], dd[0]) if cw else (dd[1], -dd[0])

    def outward(dd):
        return (1 if x >= SX else -1, 0) if dd[0] == 0 else (0, 1 if z >= SZ else -1)

    def width(px, pz, dd):
        return abs(pz - SZ) if dd[0] != 0 else abs(px - SX)

    def along(px, pz, dd):
        return abs(px - SX) if dd[0] != 0 else abs(pz - SZ)

    def clear(px, pz, yy):
        """Is the trough floor at yy at least one block over the ground under its centre?"""
        return yy - 1 >= ground_top(px, pz) + 1

    turns = 0
    while len(cells) < max_cells:
        o = outward(d)
        w = width(x, z, d)
        if along(x, z, d) >= w:               # a corner of the spiral: turn
            if d == (0, -1):
                break                          # never round onto the north face (the avenue)
            d = rot(d)
            turns += 1
            o = outward(d)
            w = width(x, z, d)
        if d[0] != 0 and abs(x - SX) <= 5:
            break                              # the south face: stop short of its middle
        n = (x + d[0], z + d[1])
        n2 = (n[0] + d[0], n[1] + d[1])
        want_drop = y > floor_y
        n_corner = along(n[0], n[1], d) >= width(n[0], n[1], d)
        ok_drop = (want_drop and not dropped and not n_corner and clear(n[0], n[1], y - 1)
                   and clear(n2[0], n2[1], y - 1))
        if ok_drop:
            x, z = n
            y -= 1
            dropped = True
        elif dropped or not want_drop or n_corner:
            if not clear(n[0], n[1], y):
                raise RuntimeError('chute blocked at %s y%d' % (n, y))
            x, z = n
            dropped = False
        else:
            x, z = x + o[0], z + o[1]          # step outward over the next tread
            dropped = False
        if not (2 <= x < N - 2 and 2 <= z < N - 2) or math.hypot(x - SX, z - SZ) >= w_cap:
            break
        cells.append((x, z))
        ys.append(y)
        if y <= floor_y and not dropped and len(cells) > 8:
            break
    return cells, ys


def chute_specs():
    """Four chutes: the east and west faces each carry an upper and a lower run, meeting the south
    face in the middle of its length; the north face (the avenue) carries none."""
    f1 = surf(NR) + 1
    return [
        # name, start xz, first direction, cw?, start y, end y
        ('A_east_upper', (SX + 12, SZ - 9), (0, 1), True, f1, surf(3) + 2),
        ('B_west_upper', (SX - 12, SZ - 9), (0, 1), False, f1, surf(3) + 2),
        ('C_east_lower', (SX + 24, SZ - 14), (0, 1), True, surf(4) + 1, surf(0) + 2),
        ('D_west_lower', (SX - 24, SZ - 14), (0, 1), False, surf(4) + 1, surf(0) + 2),
    ]


TROUGH_SIDE = 'minecraft:polished_deepslate'
TROUGH_CAP = 'minecraft:dark_oak_slab'
TROUGH_FLOOR = 'minecraft:polished_andesite'
POST = 'minecraft:dark_oak_log'
BEAM = 'minecraft:dark_oak_planks'


def _shapes(cells, buffers):
    n = len(cells)
    shapes = []
    names = {(0, -1): 'north', (0, 1): 'south', (1, 0): 'east', (-1, 0): 'west'}
    order = {'north': 0, 'south': 1, 'east': 2, 'west': 3}
    for i, (x, y, z) in enumerate(cells):
        prv = cells[i - 1] if i > 0 else (buffers[0][0], y, buffers[0][2])
        nxt = cells[i + 1] if i + 1 < n else (buffers[1][0], y, buffers[1][2])
        d1 = (prv[0] - x, prv[2] - z)
        d2 = (nxt[0] - x, nxt[2] - z)
        if prv[1] > y:
            shape = _ascend_toward(*d1)
        elif nxt[1] > y:
            shape = _ascend_toward(*d2)
        elif d1[0] == -d2[0] and d1[1] == -d2[1]:
            shape = 'north_south' if d1[0] == 0 else 'east_west'
        else:
            a, c = sorted((names[d1], names[d2]), key=lambda s: order[s])
            shape = a + '_' + c
        shapes.append(shape)
    return shapes


def chute(b):
    """Build every chute. Returns the lift pads [(pos, facing, name)]."""
    pad_list = []
    all_occ = set()
    plans = []
    for (name, start, d, cw, y0, ye) in chute_specs():
        xz, ys = walk_chute(start, d, cw, y0, 70, ye)
        cells = [(x, y, z) for (x, z), y in zip(xz, ys)]
        # cart stops: a block before the first cell and one after the last, on the line of travel
        d0 = (cells[0][0] - cells[1][0], cells[0][2] - cells[1][2])
        d1 = (cells[-1][0] - cells[-2][0], cells[-1][2] - cells[-2][2])
        buffers = [(cells[0][0] + d0[0], cells[0][1], cells[0][2] + d0[1]),
                   (cells[-1][0] + d1[0], cells[-1][1], cells[-1][2] + d1[1])]
        shapes = _shapes(cells, buffers)
        plans.append((name, cells, buffers, shapes))
        all_occ.update((x, z) for (x, y, z) in cells)
        all_occ.update((q[0], q[2]) for q in buffers)
    for (name, cells, buffers, shapes) in plans:
        n = len(cells)
        occupied = {(x, z) for (x, y, z) in cells}
        CHUTES.append([(x, y, z, sh) for (x, y, z), sh in zip(cells, shapes)])
        CHUTE.extend(CHUTES[-1])
        for i, (x, y, z) in enumerate(cells):
            shape = shapes[i]
            along_x = shape in ('east_west', 'ascending_east', 'ascending_west')
            straight = shape in ('north_south', 'east_west') or shape.startswith('ascending')
            # floor: a pale slab-thick course under the rail, dressed deepslate edges above it
            put(b, (x, y - 1, z), TROUGH_FLOOR)
            for q in ((x, z),) + tuple((x + a, z + c) for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1))
                                       if (x + a, z + c) not in occupied):
                if ground_top(*q) < y - 2:
                    put(b, (q[0], y - 2, q[1]), BEAM)      # a dark keel course: the ribbon has body
            rail(b, (x, y, z), shape)
            air(b, x, y + 1, z, x, y + 4, z)
            for yy in range(y, y + 4):
                PROTECT.add((x, yy, z))
            for rx in range(x - 2, x + 3):
                for rz in range(z - 2, z + 3):
                    RES.add((rx, rz))
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (1, -1), (-1, 1), (-1, -1)):
                wx, wz = x + dx, z + dz
                if (wx, wz) in occupied:
                    continue
                gw = ground_top(wx, wz)
                put(b, (wx, y - 1, wz), 'minecraft:smooth_stone')
                put(b, (wx, y, wz), TROUGH_SIDE)
                put(b, (wx, y + 1, wz), TROUGH_SIDE)
                put(b, (wx, y + 2, wz), TROUGH_SIDE)
                slab(b, (wx, y + 3, wz), TROUGH_CAP, 'bottom')
                if gw <= y + 2:
                    air(b, wx, y + 4, wz, wx, y + 5, wz)
                RES.add((wx, wz))
            # support posts every fifth cell where the trough stands clear of the ground: two dark
            # oak posts under the edges with a beam across; the cells between are an open arch
            if i % 5 == 2 and straight:
                for s in (-1, 1):
                    px, pz = (x, z + s) if along_x else (x + s, z)
                    if (px, pz) in all_occ and (px, pz) not in occupied:
                        continue
                    g = ground_top(px, pz)
                    for yy in range(g + 1, y - 1):
                        put(b, (px, yy, pz), POST, {'axis': 'y'})
                for s in (-1, 0, 1):
                    px, pz = (x, z + s) if along_x else (x + s, z)
                    if ground_top(px, pz) < y - 2:
                        put(b, (px, y - 2, pz), BEAM)
        for (x, y, z) in buffers:
            put(b, (x, y, z), 'minecraft:polished_deepslate')
            put(b, (x, y - 1, z), 'minecraft:polished_deepslate')
            put(b, (x, y + 1, z), 'minecraft:chiseled_stone_bricks')
            lantern(b, (x, y + 2, z))
            RES.add((x, z))
            g = ground_top(x, z)
            for yy in range(g + 1, y - 1):
                put(b, (x, yy, z), POST, {'axis': 'y'})
        # lift pads: on straight flat cells (entered level), about every tenth cell, the first at the top
        cand = [i for i in range(n) if shapes[i] in ('north_south', 'east_west')
                and (i == 0 or cells[i - 1][1] == cells[i][1])]
        picks, last = [], -99
        for i in cand:
            if (i == 0 and not picks) or (i - last >= 9 and i + 1 < n - 1):
                picks.append(i)
                last = i
        if cand and cand[-1] not in picks and cand[-1] - last >= 5:
            picks.append(cand[-1])
        for i in picks:
            x, y, z = cells[i]
            if i == 0:
                prev = buffers[0]
                facing = {(0, -1): 'north', (0, 1): 'south', (1, 0): 'east', (-1, 0): 'west'}[
                    (prev[0] - x, prev[2] - z)]
            else:
                px, _, pz = cells[i - 1]
                facing = {(0, -1): 'north', (0, 1): 'south', (1, 0): 'east', (-1, 0): 'west'}[(px - x, pz - z)]
            put(b, (x, y - 1, z), PAD, {'facing': facing})
            pad_list.append(((x, y - 1, z), facing, '%s_%d' % (name, i)))
        # the loading niche beside the first cell: an opening in the inner wall and a landing
        x, y, z = cells[0]
        inx = -1 if x > SX else 1
        iz = 0
        landing = [(x + inx * k, z + dz) for k in (2, 3, 4) for dz in (-1, 0, 1)] if shapes[0] in (
            'north_south', 'ascending_north', 'ascending_south') else \
            [(x + dx, z + (-1 if z > SZ else 1) * k) for k in (2, 3, 4) for dx in (-1, 0, 1)]
        for (lx, lz) in landing:
            put(b, (lx, y - 1, lz), 'minecraft:polished_andesite')
            air(b, lx, y, lz, lx, y + 3, lz)
            g = ground_top(lx, lz)
            for yy in range(g + 1, y - 1):
                put(b, (lx, yy, lz), tex(RETAIN, lx, yy, lz, 52))
            RES.add((lx, lz))
        if shapes[0] in ('north_south', 'ascending_north', 'ascending_south'):
            air(b, x + inx, y, z, x + inx, y + 1, z)
            put(b, (x + inx * 2, y, z - 1), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
            lantern(b, (x + inx * 2, y, z + 1))
        CHUTE_STATIONS.append((name, (x + inx * 3, y, z)))
    return pad_list


CHUTE_STATIONS = []


# --- the palace ----------------------------------------------------------------------------------



def wide_roof(b, x0, z0, x1, z1, y, mat, oh=3, ridge_cap=None):
    """A broad, low hip roof (one rise per two cells) over walls x0..x1 / z0..z1: the eave course at
    y overhangs oh blocks with its four corner tips lifted; every second ring is a run of full
    tiles, so the pitch is shallow and the roof is wide rather than tall. Ridge along the long
    side, upturned at both ends. Never overwrites solid blocks. Returns the y of the ridge."""
    ax0, az0, ax1, az1 = x0 - oh, z0 - oh, x1 + oh, z1 + oh
    j = 0
    while True:
        w, d = ax1 - ax0 + 1, az1 - az0 + 1
        yy = y + j // 2
        if w <= 2 or d <= 2:
            break
        if j % 2 == 0:
            _ring(b, ax0, az0, ax1, az1, yy, mat, j == 0)
        else:
            for x in range(ax0, ax1 + 1):
                for z in (az0, az1):
                    rput(b, (x, yy, z), mat['full'])
            for z in range(az0 + 1, az1):
                for x in (ax0, ax1):
                    rput(b, (x, yy, z), mat['full'])
        ax0, az0, ax1, az1 = ax0 + 1, az0 + 1, ax1 - 1, az1 - 1
        j += 1
    for x in range(ax0, ax1 + 1):
        for z in range(az0, az1 + 1):
            rput(b, (x, yy, z), mat['full'])
    along_x = w >= d
    for x in range(ax0, ax1 + 1):
        for z in range(az0, az1 + 1):
            end = (x in (ax0, ax1)) if along_x else (z in (az0, az1))
            if end:
                rstair(b, (x, yy + 1, z), mat['stairs'],
                       ('west' if x == ax0 else 'east') if along_x else ('north' if z == az0 else 'south'))
            else:
                rput(b, (x, yy + 1, z), ridge_cap or mat['slab'],
                     None if ridge_cap else {'type': 'bottom', 'waterlogged': 'false'})
    return yy + 1


def palace(b):
    """The palace on the summit: a wide stone hall (21 x 18, twelve high) under a broad two-tier
    green roof with upturned eaves. Gate 3 in its front wall, an entrance hall, two 2x3x2
    earthbent doors into the throne room; the earthen arena is dug into the hill beneath it,
    reached by a ladder down from the hall. No vanilla door anywhere."""
    x0, z0, x1, z1 = PALACE
    f = surf(NR)
    wall_top = f + 11
    for x in range(x0 - 4, x1 + 5):
        for z in range(z0 - 3, z1 + 5):
            RES.add((x, z))
    fill_tex(b, x0, f + 1, z0, x1, wall_top, z1, PALACE_WALL, salt=60)
    air(b, x0 + 2, f + 1, z0 + 2, x1 - 2, wall_top - 2, z1 - 2)
    fill(b, x0, f, z0, x1, f, z1, 'minecraft:stone_bricks')
    # a stone terrace under the hall: two broad steps all round
    for x in range(x0 - 2, x1 + 3):
        for z in range(z0 - 2, z1 + 3):
            if (x, z) in LV and x0 - 1 <= x <= x1 + 1 and z0 - 1 <= z <= z1 + 1:
                put(b, (x, f, z), 'minecraft:stone_bricks')
    # facade: plinth, pilasters every four, lattice windows between them, a clerestory of bars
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
            fill(b, x, f + 2, z, x, wall_top - 1, z, 'minecraft:chiseled_stone_bricks'
                 if x in (x0, x1) else 'minecraft:stone_bricks')
    for z in range(z0, z1 + 1, 4):
        for x in (x0, x1):
            fill(b, x, f + 2, z, x, wall_top - 1, z, 'minecraft:stone_bricks')
    for x in range(x0 + 1, x1, 3):
        for z in (z0, z1):
            if not (AV_X0 - 2 <= x <= AV_X1 + 2 and z == z0):
                fill(b, x, f + 9, z, x, f + 10, z, 'minecraft:iron_bars')
    for z in range(z0 + 2, z1 - 1, 4):
        for x in (x0, x1):
            fill(b, x, f + 9, z, x, f + 10, z, 'minecraft:iron_bars')
    for x in range(x0 + 1, x1):
        for z in (z0, z1):
            if (x - x0) % 3 and not (AV_X0 - 2 <= x <= AV_X1 + 2 and z == z0):
                fill(b, x, f + 3, z, x, f + 6, z, 'minecraft:spruce_fence')
    for z in range(z0 + 1, z1):
        for x in (x0, x1):
            if (z - z0) % 4:
                fill(b, x, f + 3, z, x, f + 6, z, 'minecraft:spruce_fence')
    # tier one: the pent skirt round the hall at mid height, its corners lifted
    for x in range(x0, x1 + 1):
        for z in (z0, z1):
            put(b, (x, f + 8, z), 'minecraft:spruce_planks')
    for z in range(z0, z1 + 1):
        for x in (x0, x1):
            put(b, (x, f + 8, z), 'minecraft:spruce_planks')
    _ring(b, x0 - 2, z0 - 2, x1 + 2, z1 + 2, f + 8, CU, True)
    _ring(b, x0 - 1, z0 - 1, x1 + 1, z1 + 1, f + 9, CU, False)
    GATES.append(gate_slab(b, z0, f))
    for y in range(f + 1, f + 11):
        for x in (AV_X0 - 1, AV_X1 + 1):
            put(b, (x, y, z0), 'minecraft:chiseled_stone_bricks' if y % 3 == 0
                else 'minecraft:polished_andesite')
    carved_emblem(b, 62, f + 11, z0, 1)
    # entrance hall (z0+2..z0+5) | dividing wall (2 thick) with two earthbent doors | throne room
    dz = z0 + 5
    fill_tex(b, x0 + 2, f + 1, dz, x1 - 2, wall_top - 2, dz + 1, PALACE_WALL, salt=61)
    DOORS.clear()
    for dx0 in (x0 + 4, x1 - 5):
        fill(b, dx0, f + 1, dz, dx0 + 1, f + 3, dz + 1, GATE, {'open': 'false'})
        DOORS.append(((dx0, f + 1, dz), (dx0 + 1, f + 3, dz + 1)))
    fill(b, x0 + 2, f, z0 + 2, x1 - 2, f, dz - 1, 'minecraft:polished_andesite')
    for x in (x0 + 5, x1 - 5, 62):
        chain(b, x, f + 9, wall_top - 2, z0 + 3)
        lantern(b, (x, f + 8, z0 + 3), hanging=True)
    chest(b, (x1 - 2, f + 1, z0 + 3), 'west', LOOT)
    CHESTS.append(((x1 - 2, f + 1, z0 + 3), 'entrance hall, against the east wall'))
    throne_room(b, f, dz + 2, wall_top)
    arena(b, f)
    palace_roof(b, f, wall_top)
    # the forecourt: lantern posts, potted bamboo
    for x in (x0 - 1, x1 + 1):
        fill(b, x, f + 1, z0 - 1, x, f + 2, z0 - 1, 'minecraft:stone_brick_wall')
        lantern(b, (x, f + 3, z0 - 1))
    for x in (AV_X0 - 3, AV_X1 + 3):
        put(b, (x, f + 1, z0 - 1), 'minecraft:potted_bamboo')


def palace_roof(b, f, wall_top):
    """Tier two: one big green hip roof, broad and low, deep eaves with lifted corners, a gold
    ridge and a finial. The hall stays the tallest thing in the city by standing on the summit."""
    x0, z0, x1, z1 = PALACE
    fill(b, x0 + 1, wall_top + 1, z0 + 1, x1 - 1, wall_top + 1, z1 - 1, 'minecraft:stone_bricks')
    ridge = wide_roof(b, x0, z0, x1, z1, wall_top, CU, oh=4, ridge_cap='minecraft:gold_block')
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    put(b, (cx, ridge + 1, cz), 'minecraft:gold_block')
    put(b, (cx, ridge + 2, cz), 'minecraft:lightning_rod', {'facing': 'up', 'powered': 'false',
                                                          'waterlogged': 'false'})
    PALACE_TOP.append(ridge + 2)


def throne_room(b, f, tz0, wall_top):
    """A tall, all-rock hall; a carved stone throne on a two-step dais against the back wall, a
    stepped stone crest, the Earth Kingdom emblem and green banners behind it, a green runner."""
    x0, z0, x1, z1 = PALACE
    tz1 = z1 - 2
    cx = 62
    top = wall_top - 2                                       # highest air block
    fill(b, x0 + 2, f, tz0, x1 - 2, f, tz1, 'minecraft:polished_andesite')
    for z in range(tz0, tz1 - 3):
        for x in (61, 62, 63):
            put(b, (x, f, z), 'minecraft:smooth_stone')
            put(b, (x, f + 1, z), 'minecraft:green_carpet')
    # the hall's pilasters, with capitals
    for z in (tz0 + 1, tz0 + 4):
        for x in (x0 + 2, x1 - 2):
            fill(b, x, f + 1, z, x, top - 1, z, 'minecraft:stone_bricks')
            put(b, (x, top, z), 'minecraft:chiseled_stone_bricks')
    # the carved back wall: a stepped crest of stone bricks climbing to the emblem
    for x in range(cx - 8, cx + 9):
        for y in range(f + 1, top + 1):
            n = abs(x - cx)
            if n in (3, 8) or (n == 6 and y >= f + 6):
                put(b, (x, y, tz1 + 1), 'minecraft:chiseled_stone_bricks' if y % 3 == 0
                    else 'minecraft:polished_andesite')
            else:
                put(b, (x, y, tz1 + 1), 'minecraft:smooth_stone' if n < 3 else 'minecraft:stone_bricks')
    for n, h in ((2, 9), (1, 10)):                          # the crest: a stepped gable of stairs
        for sgn in (-1, 1):
            stair(b, (cx + sgn * (n + 1), f + h, tz1), 'minecraft:stone_brick_stairs',
                  'east' if sgn < 0 else 'west')
    fill(b, cx - 1, f + 10, tz1, cx + 1, f + 10, tz1, 'minecraft:chiseled_stone_bricks')
    carved_emblem(b, cx, f + 8, tz1 + 1, 2)
    # dais: two broad steps, then the seat, backrest and arms
    fill(b, cx - 4, f + 1, tz1 - 4, cx + 4, f + 1, tz1, 'minecraft:polished_andesite')
    for x in range(cx - 4, cx + 5):
        stair(b, (x, f + 1, tz1 - 5), 'minecraft:polished_andesite_stairs', 'south')
    fill(b, cx - 2, f + 2, tz1 - 2, cx + 2, f + 2, tz1, 'minecraft:smooth_stone')
    for x in range(cx - 2, cx + 3):
        stair(b, (x, f + 2, tz1 - 3), 'minecraft:stone_brick_stairs', 'south')
    for x in (cx - 1, cx, cx + 1):
        stair(b, (x, f + 3, tz1 - 1), 'minecraft:polished_andesite_stairs', 'south')       # seat
        fill(b, x, f + 3, tz1, x, f + 7, tz1, 'minecraft:chiseled_stone_bricks')            # back
    put(b, (cx, f + 8, tz1), 'minecraft:chiseled_stone_bricks')
    stair(b, (cx - 1, f + 8, tz1), 'minecraft:stone_brick_stairs', 'east')
    stair(b, (cx + 1, f + 8, tz1), 'minecraft:stone_brick_stairs', 'west')
    for x in (cx - 2, cx + 2):                                                      # arms
        put(b, (x, f + 3, tz1 - 1), 'minecraft:polished_andesite')
        put(b, (x, f + 3, tz1), 'minecraft:polished_andesite')
        slab(b, (x, f + 4, tz1 - 1), 'minecraft:polished_andesite_slab')
        put(b, (x, f + 4, tz1), 'minecraft:chiseled_stone_bricks')
        put(b, (x, f + 5, tz1), 'minecraft:chiseled_stone_bricks')
    for sgn in (-1, 1):
        for n in (4, 7):
            put(b, (cx + sgn * n, f + 7, tz1), 'minecraft:green_wall_banner', {'facing': 'north'})
        fill(b, cx + sgn * 6, f + 1, tz1, cx + sgn * 6, top, tz1, 'minecraft:stone_bricks')
        put(b, (cx + sgn * 6, top, tz1), 'minecraft:chiseled_stone_bricks')
        for z in (tz0 + 1, tz0 + 4):
            lantern(b, (cx + sgn * 6, f + 5, z))
            fill(b, cx + sgn * 6, f + 1, z, cx + sgn * 6, f + 4, z, 'minecraft:polished_andesite')
    for x in (x0 + 5, x1 - 5):
        chain(b, x, f + 9, top, (tz0 + tz1) // 2)
        lantern(b, (x, f + 8, (tz0 + tz1) // 2), hanging=True)
    chest(b, (x1 - 2, f + 1, tz0 + 2), 'west', LOOT)
    CHESTS.append(((x1 - 2, f + 1, tz0 + 2), 'throne room, against the east wall'))
    chest(b, (x0 + 2, f + 1, tz0 + 2), 'east', LOOT)
    CHESTS.append(((x0 + 2, f + 1, tz0 + 2), 'throne room, against the west wall'))


EARTHEN = [('minecraft:mud_bricks', 5), ('minecraft:packed_mud', 3), ('minecraft:brown_terracotta', 1),
           ('minecraft:coarse_dirt', 1)]


def arena(b, f):
    """A dueling arena made entirely of earth, dug into the hill under the palace: a sunken pit
    of packed mud and coarse dirt, a mud-brick ledge of balconies round all four sides behind a
    timber railing, benches against the walls, ladders down from the entrance hall to the
    balconies and from the balconies to the floor."""
    x0, z0, x1, z1 = PALACE
    ax0, az0, ax1, az1 = x0 + 2, z0 + 2, x1 - 2, z1 - 2      # the hall under the palace
    floor = f - 14                                          # pit floor block
    by = f - 7                                              # balcony floor block
    # the hall's lining and ceiling, then the open hall over the balconies
    fill_tex(b, ax0 - 1, floor - 1, az0 - 1, ax1 + 1, f - 1, az1 + 1, EARTHEN, salt=70)
    air(b, ax0, by + 1, az0, ax1, f - 2, az1)
    air(b, ax0 + 3, floor + 1, az0 + 3, ax1 - 3, by, az1 - 3)   # the pit
    for x in range(ax0, ax1 + 1):                           # the ledge: mud brick inlay, packed mud
        for z in range(az0, az1 + 1):
            if not (ax0 + 3 <= x <= ax1 - 3 and az0 + 3 <= z <= az1 - 3):
                put(b, (x, by, z), 'minecraft:mud_bricks' if (x + z) % 4 else 'minecraft:packed_mud')
    for x in range(ax0 + 3, ax1 - 2):                       # the pit floor
        for z in range(az0 + 3, az1 - 2):
            put(b, (x, floor, z), tex([('minecraft:coarse_dirt', 4), ('minecraft:packed_mud', 2),
                                       ('minecraft:rooted_dirt', 1), ('minecraft:dirt', 1)],
                                      x, floor, z, 71))
    # the pit wall: mud brick below the railing, a terracotta band
    for x in range(ax0 + 2, ax1 - 1):
        for z in range(az0 + 2, az1 - 1):
            if x in (ax0 + 2, ax1 - 2) or z in (az0 + 2, az1 - 2):
                for y in range(floor, by):
                    put(b, (x, y, z), 'minecraft:brown_terracotta' if y == by - 1
                        else tex(EARTHEN, x, y, z, 72))
    # balcony railings round the whole pit: timber, with a lantern post at every fourth cell
    rail_cells = [(x, z) for x in range(ax0 + 2, ax1 - 1) for z in range(az0 + 2, az1 - 1)
                  if x in (ax0 + 2, ax1 - 2) or z in (az0 + 2, az1 - 2)]
    for i, (x, z) in enumerate(rail_cells):
        put(b, (x, by + 1, z), 'minecraft:dark_oak_fence')
        if (x - (ax0 + 2) + z - (az0 + 2)) % 4 == 0 or (x in (ax0 + 2, ax1 - 2) and z in (az0 + 2, az1 - 2)):
            put(b, (x, by + 2, z), 'minecraft:dark_oak_fence')
            lantern(b, (x, by + 3, z))
    # benches for the spectators along the outer walls of the hall
    for x in range(ax0 + 1, ax1):
        for z, face in ((az0, 'south'), (az1, 'north')):
            if (x + z) % 3:
                stair(b, (x, by + 1, z), 'minecraft:mud_brick_stairs', face)
    for z in range(az0 + 1, az1):
        for x, face in ((ax0, 'east'), (ax1, 'west')):
            if (x + z) % 3 and z != (az0 + az1) // 2 + 2 and z != az1 - 1:
                stair(b, (x, by + 1, z), 'minecraft:mud_brick_stairs', face)
    # ladders: hall floor -> west balcony; west balcony -> pit floor
    lx, lz = x0 + 2, z0 + 3
    for y in range(by + 1, f + 2):
        put(b, (lx, y, lz), 'minecraft:ladder', {'facing': 'east', 'waterlogged': 'false'})
    px, pz = ax0 + 3, (az0 + az1) // 2
    air(b, ax0 + 2, by + 1, pz, ax0 + 2, by + 3, pz)        # gap in the railing
    for y in range(floor + 1, by + 1):
        put(b, (px, y, pz), 'minecraft:ladder', {'facing': 'east', 'waterlogged': 'false'})
    # sparring rocks and a packed-mud ring on the pit floor
    for (rx, rz) in ((ax0 + 6, az0 + 6), (ax1 - 6, az1 - 6), (ax1 - 7, az0 + 5)):
        fill_tex(b, rx, floor + 1, rz, rx, floor + 2, rz, EARTH, salt=73)
    for x in range(ax0 + 4, ax1 - 3):
        for z in range(az0 + 4, az1 - 3):
            if x in (ax0 + 4, ax1 - 4) or z in (az0 + 4, az1 - 4):
                put(b, (x, floor, z), 'minecraft:packed_mud')
    for (cx, cz) in ((62, az0 + 3), (62, az1 - 3)):
        chain(b, cx, by + 4, f - 2, cz)
        lantern(b, (cx, by + 3, cz), hanging=True)
    for (cx, cz) in ((ax0 + 6, (az0 + az1) // 2), (ax1 - 6, (az0 + az1) // 2)):
        chain(b, cx, by + 4, f - 2, cz)
        lantern(b, (cx, by + 3, cz), hanging=True)
    chest(b, (ax1, by + 1, az1), 'west', LOOT)
    CHESTS.append(((ax1, by + 1, az1), 'arena, south-east balcony corner'))
    chest(b, (ax0, by + 1, az1), 'east', LOOT)
    CHESTS.append(((ax0, by + 1, az1), 'arena, south-west balcony corner'))
    ARENA.update(floor=floor, balcony=by, box=(ax0, az0, ax1, az1))


def side_stairs(b):
    """Flights between rings, each climbing along the foot of a retaining wall (tangentially) so
    the rings stay walkable all the way up: a set on the east flank, two more on the west."""
    flights = []
    for k in range(NR - 1):
        for side, z in (('east', 56 + (k % 3) * 9), ('west', 52 + (k % 2) * 8)):
            row = [x for x in range(N) if lv(x, z) == k + 1 and (x > SX if side == 'east' else x < SX)]
            if row:
                flights.append((max(row) if side == 'east' else min(row), z, k, side))
    made = 0
    for (xb, z, k, side) in flights:
        xs = (xb + 1, xb + 2) if side == 'east' else (xb - 2, xb - 1)
        cells = [(xx, z + i) for xx in xs for i in range(STEP + 1)]
        if any(lv(*c) != k or c in RES for c in cells) or \
                any(lv(xb, zz) != k + 1 for zz in range(z + STEP - 1, z + STEP + 2)):
            print('    side stair skipped', side, k, z)
            continue
        for i in range(STEP):
            for xx in xs:
                y = surf(k) + 1 + i
                stair(b, (xx, y, z + i), 'minecraft:stone_brick_stairs', 'south')
                for yy in range(surf(k) + 1, y):
                    put(b, (xx, yy, z + i), 'minecraft:stone_bricks')
                air(b, xx, y + 1, z + i, xx, y + 3, z + i)
        for xx in xs:
            put(b, (xx, surf(k + 1), z + STEP), 'minecraft:stone_bricks')
            for yy in range(surf(k) + 1, surf(k + 1)):
                put(b, (xx, yy, z + STEP), 'minecraft:stone_bricks')
            air(b, xx, surf(k + 1) + 1, z + STEP, xx, surf(k + 1) + 3, z + STEP)
        for zz in range(z + STEP - 1, z + STEP + 2):
            air(b, xb, surf(k + 1) + 1, zz, xb, surf(k + 1) + 3, zz)
            RES.add((xb, zz))
        outer = max(xs) + 1 if side == 'east' else min(xs) - 1
        for i in range(STEP + 1):
            if lv(outer, z + i) == k:
                put(b, (outer, surf(k) + 1 + min(i, STEP - 1) + 1, z + i), 'minecraft:stone_brick_wall')
        # keep houses clear of the flight so the ring street can pass round it
        for zz in range(z - 1, z + STEP + 2):
            for xx in range(min(xs) - 1, max(xs) + 2):
                RES.add((xx, zz))
        made += 1
    return made


def plaza(b):
    """The gate plaza inside gate 1: market stalls either side of the avenue, a cabbage cart,
    lanterns."""
    y = GRADE
    za = GATE1_Z + 4
    for (sx, sz, col) in ((54, za, 'minecraft:green_wool'), (68, za, 'minecraft:yellow_wool')):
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
    # cabbage cart
    cz = za
    put(b, (57, y + 1, cz), 'minecraft:composter', {'level': '0'})
    put(b, (58, y + 1, cz), 'minecraft:moss_block')
    put(b, (58, y + 2, cz), 'minecraft:moss_carpet')
    put(b, (57, y + 2, cz), 'minecraft:azalea_leaves', {'persistent': 'true', 'distance': '1',
                                                         'waterlogged': 'false'})
    put(b, (56, y + 1, cz), 'minecraft:spruce_trapdoor', {'facing': 'west', 'half': 'bottom',
                                                           'open': 'true', 'powered': 'false',
                                                           'waterlogged': 'false'})
    for x in (57, 67):
        fill(b, x, y + 1, GATE1_Z + 3, x, y + 2, GATE1_Z + 3, 'minecraft:stone_brick_wall')
        lantern(b, (x, y + 3, GATE1_Z + 3))
    for x in range(52, 73):
        for z in range(GATE1_Z + 3, GATE1_Z + 7):
            RES.add((x, z))


def pavilion(b, x0, z0, x1, z1, fy, kind, salt):
    """A small open pavilion: four timber posts, a beam course, a green hip roof with lifted
    corners over a workshop bench, a wayside shrine or a garden seat."""
    top = fy + 3
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            OCC.add((x, z))
            RES.add((x, z))
            put(b, (x, fy, z), 'minecraft:polished_andesite' if kind != 'garden' else 'minecraft:stone_bricks')
            corner = x in (x0, x1) and z in (z0, z1)
            for y in range(fy + 1, top):
                put(b, (x, y, z), 'minecraft:stripped_spruce_log' if corner else 'minecraft:air',
                    {'axis': 'y'} if corner else None)
            put(b, (x, top, z), 'minecraft:stripped_spruce_log' if corner else 'minecraft:spruce_planks',
                {'axis': 'y'} if corner else None)
    hip_roof(b, x0, z0, x1, z1, top, CU if noise(x0, fy, z0, salt) > 0.15 else CU_W, oh=1)
    cells = [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)
             if not (x in (x0, x1) and z in (z0, z1))]
    if kind == 'workshop':
        stock = [('minecraft:barrel', {'facing': 'up', 'open': 'false'}),
                 ('minecraft:smithing_table', None), ('minecraft:cauldron', None),
                 ('minecraft:fletching_table', None), ('minecraft:composter', {'level': '0'}),
                 ('minecraft:decorated_pot', {'facing': 'north', 'waterlogged': 'false'}),
                 ('minecraft:clay', None), ('minecraft:terracotta', None)]
        for i, (x, z) in enumerate(cells[:2]):
            name, props = stock[int(noise(x, fy, z, salt + i) * 97) % len(stock)]
            put(b, (x, fy + 1, z), name, props)
    elif kind == 'shrine':
        x, z = cells[len(cells) // 2]
        put(b, (x, fy + 1, z), 'minecraft:chiseled_stone_bricks')
        lantern(b, (x, fy + 2, z))
        for (x2, z2) in cells:
            if (x2, z2) != (x, z) and noise(x2, fy, z2, salt) < 0.5:
                put(b, (x2, fy + 1, z2), 'minecraft:potted_azalea_bush')
                break
    else:
        x, z = cells[0]
        stair(b, (x, fy + 1, z), 'minecraft:spruce_stairs', 'north')


def fill_gaps(b, region, kinds, limit, salt):
    """Pavilions in the strips the houses could not use (between the chute legs, on the crag)."""
    made = 0
    sizes = [(2, 4), (4, 2), (3, 3), (2, 3), (3, 2), (3, 4), (4, 3), (2, 5), (5, 2)]
    for (x, z), k in sorted(LV.items(), key=lambda p: noise(p[0][0], 7, p[0][1], salt)):
        if made >= limit or k < 0 or k >= NR or not region(x, z):
            continue
        for (w, d) in sizes:
            cells = _rect(x, z, x + w - 1, z + d - 1)
            if any(lv(*c) != k or c in RES or c in OCC for c in cells):
                continue
            if any(c in OCC for c in _rect(x - 1, z - 1, x + w, z + d)):
                continue
            fy = surf(k)
            if any(not _free(b, (cx, fy + 1, cz)) and b.get((cx, fy + 1, cz), ('',))[0] not in (
                    'minecraft:stone_brick_wall', 'minecraft:lantern') for (cx, cz) in cells):
                continue
            pavilion(b, x, z, x + w - 1, z + d - 1, fy, kinds[made % len(kinds)], salt + made)
            made += 1
            break
    return made


def wall_dressing(b):
    """Life on the terrace walls, wherever the foot of a wall is still open: buttresses,
    little timber balconies under the rock windows, vines hanging from the cornice."""
    vines = balconies = buttresses = 0
    for (x, z), k in LV.items():
        if k < 1:
            continue
        for side, (dx, dz) in DIRS.items():
            fx, fz = x + dx, z + dz
            j = lv(fx, fz)
            if j < 0 or j >= k or (fx, fz) in RES or (fx, fz) in OCC:
                continue
            top, low = surf(k), surf(j)
            if top - low < 4 or z > PALACE[3] + 1:
                continue
            face = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}[side]
            along = x + z
            if along % 9 == 4 and all(_free(b, (fx, y, fz)) for y in range(low + 1, top)):
                for y in range(low + 1, top - 1):
                    put(b, (fx, y, fz), tex(FACES[min(4, k * 5 // (NR + 1))], fx, y, fz, 55))
                stair(b, (fx, top - 1, fz), 'minecraft:stone_brick_stairs', face)
                RES.add((fx, fz))
                buttresses += 1
            elif along % 5 == 0 and b.get((x, low + 4, z), ('',))[0] == 'minecraft:polished_blackstone' \
                    and all(_free(b, (fx, y, fz)) for y in range(low + 3, low + 6)):
                slab(b, (fx, low + 3, fz), 'minecraft:spruce_slab', 'top')
                put(b, (fx, low + 4, fz), 'minecraft:spruce_fence')
                if noise(fx, low, fz, 56) < 0.5:
                    put(b, (fx, low + 5, fz), 'minecraft:flower_pot') if False else None
                balconies += 1
            elif noise(x, k, z, 57) < 0.3:
                n = 2 + int(noise(x, k, z, 58) * 3)
                for y in range(top - 1, top - 1 - n, -1):
                    if y <= low + 2 or not _free(b, (fx, y, fz)):
                        break
                    props = {s: 'false' for s in ('north', 'south', 'east', 'west', 'up')}
                    props[face] = 'true'
                    put(b, (fx, y, fz), 'minecraft:vine', props)
                    vines += 1
    return vines, balconies, buttresses


def palace_garden(b):
    """The palace forecourt gardens on the plateau either side of the last flight: a turtle-duck
    pond with lily pads, a little bridge and stone lanterns (east); a flowering tree and flower
    beds (west)."""
    f = surf(NR)
    F = PALACE[1] - 3                      # first forecourt row
    px0, pz0, px1, pz1 = 66, F + 1, 69, F + 2
    for x in range(px0 - 1, px1 + 2):
        for z in range(pz0 - 1, pz1 + 2):
            RES.add((x, z))
            inside = px0 <= x <= px1 and pz0 <= z <= pz1
            put(b, (x, f - 1, z), 'minecraft:clay' if inside else 'minecraft:stone_bricks')
            put(b, (x, f, z), 'minecraft:water' if inside else 'minecraft:polished_andesite',
                {'level': '0'} if inside else None)
    # a spruce plank footbridge across the middle, lily pads, stone lanterns at the corners
    for z in range(pz0 - 1, pz1 + 2):
        slab(b, (67, f + 1, z), 'minecraft:spruce_slab', 'bottom')
    for (x, z) in ((66, pz0), (69, pz1), (68, pz0)):
        put(b, (x, f + 1, z), 'minecraft:lily_pad')
    for (x, z) in ((px0 - 1, pz0 - 1), (px1 + 1, pz0 - 1), (px1 + 1, pz1 + 1)):
        put(b, (x, f + 1, z), 'minecraft:stone_brick_wall')
        lantern(b, (x, f + 2, z))
    # west garden: a flowering azalea tree, beds, a bench
    for x in range(53, 58):
        for z in range(F, F + 3):
            RES.add((x, z))
            put(b, (x, f, z), 'minecraft:grass_block', {'snowy': 'false'})
            r = noise(x, f, z, 61)
            if r < 0.4:
                put(b, (x, f + 1, z), ('minecraft:poppy', 'minecraft:allium', 'minecraft:dandelion',
                                       'minecraft:azure_bluet')[int(r * 10) % 4])
    put(b, (55, f, F + 1), 'minecraft:rooted_dirt')
    fill(b, 55, f + 1, F + 1, 55, f + 3, F + 1, 'minecraft:oak_log', {'axis': 'y'})
    for dx in range(-2, 3):
        for dz in range(-1, 2):
            for dy in (3, 4):
                if abs(dx) + abs(dz) + (dy - 3) <= 2 and (dx, dz, dy) != (0, 0, 3):
                    put(b, (55 + dx, f + dy, F + 1 + dz), 'minecraft:flowering_azalea_leaves',
                        {'persistent': 'true', 'distance': '1', 'waterlogged': 'false'})
    put(b, (55, f + 5, F + 1), 'minecraft:flowering_azalea_leaves',
        {'persistent': 'true', 'distance': '1', 'waterlogged': 'false'})
    return (px1 - px0 + 1) * (pz1 - pz0 + 1)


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
        if k < 0 or k >= NR:
            continue
        free = all(lv(x + dx, z + dz) == k and (x + dx, z + dz) not in RES
                   for dx in range(-1, 2) for dz in range(-1, 2))
        if free:
            spots.append((noise(x, k, z, 90), x, z, k))
    spots.sort()
    taken = []
    for (_, x, z, k) in spots:
        if any(abs(x - tx) + abs(z - tz) < 11 for tx, tz in taken):
            continue
        tree(b, x, surf(k), z, 91 + placed, kind=('oak', 'spruce', 'oak', 'jungle')[placed % 4])
        taken.append((x, z))
        placed += 1
        if placed >= 14:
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
        for z in range(int(RCZ - RIM_OUT) + 1, GATE1_Z):
            for y in range(GRADE + 1, TOP + 1):
                if (x, y, z) not in b:
                    b[(x, y, z)] = ('minecraft:air', None, None)


def npc_spawns(b):
    def ok(p):
        x, y, z = p
        below = b.get((x, y - 1, z))
        a1, a2 = b.get((x, y, z)), b.get((x, y + 1, z))
        from earth_nbt import is_solid
        return (below is not None and (is_solid(below[0]) or below[0].endswith('_stairs')) and
                (a1 is None or a1[0] == 'minecraft:air') and (a2 is None or a2[0] == 'minecraft:air'))

    f = surf(NR)
    x0, z0, x1, z1 = PALACE
    want = [
        ('guard', (61, GRADE + 1, GATE1_Z - 3), 'bridge end, before gate 1'),
        ('guard', (63, GRADE + 1, GATE1_Z - 3), 'bridge end, before gate 1'),
        ('gate_earthbender', (62, GRADE + 1, GATE1_Z + 3), 'gate plaza, opens gate 1'),
        ('guard', (60, GRADE + 1, GATE1_Z + 4), 'gate plaza'),
        ('merchant', (54, GRADE + 1, GATE1_Z + 5), 'plaza stall'),
        ('merchant', (69, GRADE + 1, GATE1_Z + 5), 'plaza stall'),
        ('townsfolk', (59, GRADE + 1, GATE1_Z + 4), 'cabbage cart'),
        ('gate_earthbender', (61, surf(G) + 1, ZB[G] + 2), 'behind gate 2'),
        ('guard', (63, surf(G) + 1, ZB[G] + 2), 'behind gate 2'),
        ('guard', (60, f + 1, z0 - 2), 'palace forecourt, gate 3'),
        ('guard', (64, f + 1, z0 - 2), 'palace forecourt, gate 3'),
        ('king', (62, f + 2, z1 - 6), 'throne room, on the dais before the throne'),
        ('noble', (58, f + 1, z1 - 9), 'throne room'),
        ('noble', (66, f + 1, z1 - 9), 'throne room'),
        ('guard', (60, f + 1, z0 + 3), 'entrance hall'),
        ('rumble_fighter', (63, ARENA['floor'] + 1, (ARENA['box'][1] + ARENA['box'][3]) // 2 + 2),
         'arena pit floor'),
        ('rumble_spectator', (ARENA['box'][0] + 1, ARENA['balcony'] + 1, (z0 + z1) // 2 + 2), 'arena west balcony'),
        ('rumble_spectator', (ARENA['box'][2] - 1, ARENA['balcony'] + 1, (z0 + z1) // 2 + 2), 'arena east balcony'),
        ('chute_operator', CHUTE_STATIONS[0][1], 'loading landing at the top of the east upper chute'),
        ('chute_operator', CHUTE_STATIONS[2][1], 'loading landing at the head of the east lower chute'),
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


def _chest_spot(b, x0, z0, x1, z1, fy):
    """An interior cell of a house with air in front of the chest and above it, chest facing in."""
    for (x, z, face) in ((x1 - 1, (z0 + z1) // 2, 'west'), (x0 + 1, (z0 + z1) // 2, 'east'),
                         ((x0 + x1) // 2, z0 + 1, 'south'), ((x0 + x1) // 2, z1 - 1, 'north')):
        dx, dz = {'west': (-1, 0), 'east': (1, 0), 'south': (0, 1), 'north': (0, -1)}[face]
        cells = [(x, fy + 1, z), (x, fy + 2, z), (x + dx, fy + 1, z + dz), (x + dx, fy + 2, z + dz)]
        if all(b.get(c, ('minecraft:air',))[0] == 'minecraft:air' for c in cells):
            return (x, fy + 1, z), face
    return None


def extra_chests(b):
    # in a pottery workshop and a house on T2
    for (x0, z0, x1, z1, fy, kind, o) in HOUSES:
        if kind == 'pottery':
            spot = _chest_spot(b, x0, z0, x1, z1, fy)
            if spot:
                chest(b, spot[0], spot[1], LOOT)
                CHESTS.append((spot[0], 'pottery workshop on the gate plaza'))
                break
    for ring in (2, 0, 3, 1):
        for (x0, z0, x1, z1, fy, kind, o) in HOUSES:
            if fy == surf(ring) and kind in ('house', 'hall') and x1 - x0 >= 4 and z1 - z0 >= 2:
                spot = _chest_spot(b, x0, z0, x1, z1, fy)
                if spot:
                    chest(b, spot[0], spot[1], LOOT)
                    CHESTS.append((spot[0], 'house on T%d' % ring))
                    if len(CHESTS) >= 7:
                        return      # seven adept chests in all: five in the palace, two in the city
                    break


RAIL_LINKS = {'north_south': ('north', 'south'), 'east_west': ('east', 'west'),
              'north_east': ('north', 'east'), 'north_west': ('north', 'west'),
              'south_east': ('south', 'east'), 'south_west': ('south', 'west'),
              'ascending_north': ('north', 'south'), 'ascending_south': ('south', 'north'),
              'ascending_east': ('east', 'west'), 'ascending_west': ('west', 'east')}
STEP_DIR_INV = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
STEP_DIR = {(0, -1): 'north', (0, 1): 'south', (1, 0): 'east', (-1, 0): 'west'}


def verify(b):
    """What a render cannot show: the chute is one continuous rideable line, the gates and doors
    are the right connected groups, and the palace holds no vanilla door."""
    from earth_nbt import gate_groups
    problems = []
    for chute_cells in CHUTES:
        for i in range(len(chute_cells) - 1):
            (x, y, z, sh), (x2, y2, z2, sh2) = chute_cells[i], chute_cells[i + 1]
            d = STEP_DIR[(x2 - x, z2 - z)]
            back = STEP_DIR[(x - x2, z - z2)]
            # leaving cell i toward d, entering cell i+1 from `back`
            if d not in RAIL_LINKS[sh] or back not in RAIL_LINKS[sh2]:
                problems.append('rail break between %s and %s' % (chute_cells[i][:3], chute_cells[i + 1][:3]))
            up = sh.startswith('ascending') and RAIL_LINKS[sh][0] == d
            up2 = sh2.startswith('ascending') and RAIL_LINKS[sh2][0] == back
            want = y + (1 if up else 0) - (1 if up2 else 0)
            if y2 != want:
                problems.append('rail height break at %s -> %s' % (chute_cells[i][:3], chute_cells[i + 1][:3]))
            if abs(y2 - y) > 1:
                problems.append('chute steeper than one per cell at %s' % (chute_cells[i][:3],))
            if b.get((x, y, z), ('',))[0] != 'minecraft:rail':
                problems.append('no rail at %s' % ((x, y, z),))
    sizes = sorted(len(g) for g in gate_groups(b))
    if sizes != [12, 12, 90, 90, 90]:
        problems.append('gate groups %s, want two 12-block doors and three 90-block gates' % sizes)
    x0, z0, x1, z1 = PALACE
    for (x, y, z), v in b.items():
        if x0 <= x <= x1 and z0 <= z <= z1 and v[0].endswith('_door'):
            problems.append('vanilla door in the palace at %s' % ((x, y, z),))
    # every lift pad sits under a straight rail and faces uphill (toward the previous ride cell)
    ride = {(x, z): i for cc in CHUTES for i, (x, y, z, sh) in enumerate(cc)}
    pads = 0
    for (x, y, z), v in b.items():
        if v[0] != PAD:
            continue
        pads += 1
        rl = b.get((x, y + 1, z))
        if rl is None or rl[0] != 'minecraft:rail' or rl[1]['shape'] not in ('north_south', 'east_west'):
            problems.append('pad at %s is not under a straight rail' % ((x, y, z),))
            continue
        dx, dz = STEP_DIR_INV[v[1]['facing']]
        i = ride.get((x, z))
        up = (x + dx, z + dz)
        if i is None or (i > 0 and ride.get(up) != i - 1) or (i == 0 and up in ride):
            problems.append('pad at %s does not face uphill' % ((x, y, z),))
    chests = sum(1 for v in b.values() if v[0] == 'minecraft:chest' and (v[2] or {}).get('LootTable') == LOOT)
    gates = [sorted(g) for g in gate_groups(b)]
    print('    VERIFY summary: %d rail cells in %d chutes, %d lift pads, %d loot chests, gate groups %s'
          % (len(CHUTE), len(CHUTES), pads, chests, sorted(len(g) for g in gates)))
    for g in gates:
        lo, hi = g[0], g[-1]
        dims = tuple(max(p[i] for p in g) - min(p[i] for p in g) + 1 for i in range(3))
        print('    VERIFY gate group at x%d..%d y%d..%d z%d..%d size %s' % (
            min(p[0] for p in g), max(p[0] for p in g), min(p[1] for p in g), max(p[1] for p in g),
            min(p[2] for p in g), max(p[2] for p in g), dims))
    for p in problems:
        print('    VERIFY', p)
    return problems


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
    pond = palace_garden(b)
    counts = [pack_ring(b, k, 100 + 10 * k) for k in range(NR)]
    west = fill_gaps(b, lambda x, z: x < SX, ('workshop', 'shrine', 'garden'), 60, 300)
    east = fill_gaps(b, lambda x, z: x >= SX, ('shrine', 'workshop', 'garden'), 60, 500)
    south = upper = 0
    dressing = wall_dressing(b)
    trees = greenery(b)
    lamps = parapets_and_lanterns(b)
    extra_chests(b)
    sky(b)
    npc_spawns(b)
    ents = [entity(p[0] + 0.5, p[1] + 1.0, p[2] + 0.5, 'minecraft:minecart')
            for (p, _, name) in (pads[0], pads[-1])]
    problems = write_structure('omashu', b, ents) + verify(b)
    x0, z0, x1, z1 = PALACE
    f = surf(NR)
    # the renderer cannot hold the full template's ~1M explicit air cells: a review copy without them
    write_structure('omashu_view', review_copy(b), out_dir=REVIEW, check_gates=False)
    # the sealed palace, sectioned down its axis (x <= 62: the throne in profile), seen from the east
    write_structure('omashu_palace_cut', section(b, None, x0 - 3, f - 17, z0 - 3, 62, f + 22, z1 + 3),
                    out_dir=REVIEW, check_gates=False)
    # the throne room and the arena under it, turned half round so the throne faces the viewer
    # and the viewer's cut=z (which drops the near half) opens the hall from the front
    tcut = section(b, None, x0 - 1, f - 16, z0, x1 + 1, f + 14, z1 + 1)
    write_structure('omashu_throne_cut', rotate_cw(tcut, x1 - x0 + 3, 2), out_dir=REVIEW, check_gates=False)
    # a west chute leg and its viaduct, everything east of it dropped
    write_structure('omashu_chute_east', section(b, None, SX + 1, GRADE - 2, 40, 104, surf(NR) + 4, 100),
                    out_dir=REVIEW, check_gates=False)
    # a silhouette copy: the surrounding ground (the rim ring) left out, as a player sees the peak
    # from afar -- spire, gorge floor and city only. Review only; never shipped.
    sil = {p: v for p, v in review_copy(b).items()
           if math.hypot(p[0] - RCX, p[2] - RCZ) < RIM_IN - 1.5 or p[1] > GRADE + 1}
    write_structure('omashu_silhouette', sil, out_dir=REVIEW, check_gates=False)
    print('pond water cells', pond, 'pavilions west', west, 'south', south, 'east', east, 'upper', upper,
          'vines/balconies/buttresses', dressing)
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
