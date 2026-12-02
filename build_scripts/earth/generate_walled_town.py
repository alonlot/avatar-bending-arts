"""Walled Town -- the common Earth Kingdom settlement (earth spec 4, "Walled Town"), built as a
Ba Sing Se in miniature.

    python build_scripts/earth/generate_walled_town.py

Writes src/main/resources/data/avatarbending/structures/earth/walled_town.nbt (the jigsaw start
piece, 112 x 49 x 112) and earth/town_farm.nbt (one agrarian-belt strip, a terrain_matching
jigsaw child), the NPC spawn list docs/superpowers/sdd/earth-world/npc_spawns/walled_town.json,
and review sections under build/earth_review/ for the sealed parts (sentry quarters, gatehouse,
academy, upper ring).

Canon carried into blocks:
  * a battered stone curtain wall, 16 blocks high (spec deviation "wall height": Ba Sing Se's
    600 ft is unbuildable; the town wall ships at 16), a wide walkway, rectangular
    crenellations, square towers at the corners (with green-roofed watch pavilions) and along
    every side (with signal braziers);
  * a gatehouse over the main gate with a three-tier green pagoda pavilion and the Earth Kingdom
    emblem, and an EARTHBENT main gate -- one solid slab of avatarbending:earthbent_gate (5 wide,
    7 tall, 2 thick = 70 blocks), no door block, no hinges (Ba Sing Se's gates are opened by
    earthbending) -- plus a side postern with a real door for non-benders (east wall);
  * sentry quarters built INTO the wall (the Outer Wall's guard-tower complexes): hollow rooms
    under the walkway with bunks, benches and lanterns, reached by a stair down from the walkway;
    and a barracks inside the gatehouse;
  * rings like Ba Sing Se's: a crowded LOWER ring just inside the wall (mud brick, black / brown
    roofs, dirt lanes, the market), a tidy MIDDLE ring behind its own crenellated inner wall
    (stone and plaster, green copper roofs, stone-brick streets: the academy, militia hall and
    granary), and the UPPER ring raised on a terrace behind a low white wall with a gate arch
    (bamboo-gold roofs with gold ridges, walled compounds, ponds, trees, bamboo);
  * the Earth Kingdom emblem on the gatehouse (both faces), the militia hall, the granary and
    the academy's master platform;
  * a Master Yu-style academy: a ROOFLESS stone courtyard with a roofed entrance in front, rock
    pillars and boulders of many sizes set out for practice, target posts, a raised master's
    platform, and the awakening stone (P-20) at the courtyard's centre;
  * an agrarian belt of tilled farmland, no houses (Ba Sing Se's Agrarian Zone), attached as
    optional jigsaw children so it only appears where the jigsaw finds room.

Local y=0 is the ground layer (streets); the structure JSON projects it onto WORLD_SURFACE_WG.
Coordinates: x east, z south; the main gate is in the NORTH wall (z=0).
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import (REVIEW, ROOT, air, bed, chest, door, emblem, fill, fill_tex, is_solid,
                       jigsaw, lantern, mirror_x, noise, put, rotate_cw, section, slab, stair,
                       tex, write_structure)
import ek_parts
from ek_parts import ek_building, hip_roof, stone_lantern

SIZE = 112
S = SIZE - 1
WALL_H = 16           # earth spec 4 deviation: 16 blocks
GATE_X0, GATE_X1 = 53, 57   # 5 wide
GATE_Y1 = 7                 # 7 tall (y 1..7)
GATE_Z0, GATE_Z1 = 0, 1     # 2 thick, flush with the outer face -> 70 gate blocks (<= FLOOD_CAP 96)
GH_TOP = 24                 # gatehouse body top (the pavilion platform)
LOOT = 'avatarbending:chests/earth_town_novice'
GATE = 'avatarbending:earthbent_gate'

WALL = [('minecraft:stone_bricks', 7), ('minecraft:cracked_stone_bricks', 2),
        ('minecraft:mossy_stone_bricks', 1)]
WALL_LOW = [('minecraft:stone_bricks', 5), ('minecraft:cracked_stone_bricks', 2),
            ('minecraft:mossy_stone_bricks', 2)]
LOWER_ST = [('minecraft:coarse_dirt', 3), ('minecraft:packed_mud', 3),
            ('minecraft:dirt_path', 2), ('minecraft:rooted_dirt', 1)]
MIDDLE_ST = [('minecraft:stone_bricks', 3), ('minecraft:polished_andesite', 2),
             ('minecraft:andesite', 1)]
UPPER_ST = [('minecraft:polished_andesite', 4), ('minecraft:smooth_stone', 1)]
COURT = [('minecraft:smooth_stone', 3), ('minecraft:stone', 2)]
ROCK = [('minecraft:tuff', 3), ('minecraft:cobblestone', 2), ('minecraft:andesite', 2),
        ('minecraft:cobbled_deepslate', 1)]

# Conical straw hats on pegs (earth spec 4). The hat item is Plan 3D's (EarthItems); this plan
# ships no placeholder. 3D places an armor stand wearing its hat at each of these positions
# (structure-local feet positions on open ground) -- see "Cross-plan requests". Set by academy().
HAT_PEGS = []
CHESTS = []
NPC_SPAWNS = []
AWAKENING = None
FACING_IN = 'south'   # inward, in the north-side local frame used for the walls


def npc(role, pos, note):
    NPC_SPAWNS.append({'role': role, 'pos': list(pos), 'note': note})


def loot_chest(b, pos, facing, note):
    chest(b, pos, facing, LOOT)
    CHESTS.append((pos, note))


def leaves(b, pos, kind='minecraft:azalea_leaves'):
    put(b, pos, kind, {'persistent': 'true', 'distance': '1', 'waterlogged': 'false'})


def tree(b, x, y, z, salt, kind='minecraft:oak_log', leaf='minecraft:azalea_leaves', h=None):
    """A small round garden tree standing on the block at y."""
    h = h or 3 + int(noise(x, y, z, salt) * 2)
    fill(b, x, y + 1, z, x, y + h, z, kind, {'axis': 'y'})
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            for dy in range(-1, 2):
                r = abs(dx) + abs(dz) + abs(dy)
                if r <= 2 or (r == 3 and noise(x + dx, y + dy, z + dz, salt + 1) < 0.4):
                    p = (x + dx, y + h + dy, z + dz)
                    if p not in b or b[p][0] == 'minecraft:air':
                        leaves(b, p, leaf)
    leaves(b, (x, y + h + 2, z), leaf)


def bamboo(b, x, y, z, h):
    for k in range(1, h + 1):
        put(b, (x, y + k, z), 'minecraft:bamboo',
            {'age': '0', 'leaves': 'large' if k >= h - 1 else ('small' if k == h - 2 else 'none'),
             'stage': '0'})


def ek_emblem(b, cx, cy, cz, plane, radius, ring='minecraft:oxidized_copper',
              hole='minecraft:gold_block', back='minecraft:polished_deepslate'):
    """The Earth Kingdom emblem on a dark panel: the panel square first, then the outer square,
    circle and small centre square drawn over it."""
    for u in range(-radius, radius + 1):
        for v in range(-radius, radius + 1):
            pos = (cx + u, cy + v, cz) if plane == 'x' else (cx, cy + v, cz + u)
            put(b, pos, back)
    emblem(b, cx, cy, cz, plane, radius, ring, hole)


def hanging(b, cells, top, bottom, plane_fixed, plane):
    """A green cloth hanging with a gold hem, flush in a wall face."""
    for c in cells:
        for y in range(bottom, top + 1):
            pos = (c, y, plane_fixed) if plane == 'x' else (plane_fixed, y, c)
            put(b, pos, 'minecraft:yellow_wool' if y == bottom else 'minecraft:green_wool')


def lantern_post(b, x, y, z, h=3, post='minecraft:dark_oak_fence'):
    fill(b, x, y + 1, z, x, y + h, z, post)
    lantern(b, (x, y + h + 1, z))


def crenel_ring(b, x0, z0, x1, z1, y, mat=WALL):
    """A smooth-topped parapet ring (Earth Kingdom walls have no merlons): the ring course at y
    and one continuous low stone-brick wall course on it."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                put(b, (x, y, z), tex(mat, x, y, z, 3))
                put(b, (x, y + 1, z), 'minecraft:stone_brick_wall')


def guard_pavilion(b, x0, z0, y):
    """A small open guard pavilion on a corner tower: four dark-oak posts, a beam course and a
    little green hipped roof with upturned corners. x0, z0 is the NW post; 5 x 5 between posts
    is too wide for a tower top, so the posts stand 4 apart (x0..x0+4). y is the floor level."""
    x1, z1 = x0 + 4, z0 + 4
    top = y + 4
    for x in (x0, x1):
        for z in (z0, z1):
            fill(b, x, y + 1, z, x, top - 1, z, 'minecraft:dark_oak_log', {'axis': 'y'})
    fill(b, x0, top, z0, x1, top, z0, 'minecraft:stripped_dark_oak_log', {'axis': 'x'})
    fill(b, x0, top, z1, x1, top, z1, 'minecraft:stripped_dark_oak_log', {'axis': 'x'})
    fill(b, x0, top, z0, x0, top, z1, 'minecraft:stripped_dark_oak_log', {'axis': 'z'})
    fill(b, x1, top, z0, x1, top, z1, 'minecraft:stripped_dark_oak_log', {'axis': 'z'})
    for x in (x0, x1):
        for z in (z0, z1):
            put(b, (x, top, z), 'minecraft:dark_oak_log', {'axis': 'y'})
    hip_roof(b, x0, z0, x1, z1, top + 1, 'green', overhang=1)


# ============================================================================ the outer wall ==

def batter(y):
    """Outer face offset of the curtain wall at height y: the face steps in as it rises."""
    return 2 if y <= 5 else 3 if y <= 10 else 4


def wall_side(kind):
    """One side of the curtain wall in the NORTH-side local frame (t along x, o = depth from the
    outer edge along z, inward = +z). Corners (t 0..12, 99..111) are the corner towers'."""
    w = {}
    skip = range(41, 70) if kind == 'N' else ()
    for t in range(13, 99):
        if t in skip:
            continue
        for o in range(0, 11):
            put(w, (t, 0, o), tex(WALL_LOW, t, 0, o, 1))
            for y in range(1, WALL_H + 1):
                if o >= batter(y):
                    put(w, (t, y, o), tex(WALL_LOW if y <= 3 else WALL, t, y, o, 2))
        stair(w, (t, 6, 2), 'minecraft:stone_brick_stairs', FACING_IN)
        stair(w, (t, 11, 3), 'minecraft:stone_brick_stairs', FACING_IN)
        stair(w, (t, WALL_H, 3), 'minecraft:stone_brick_stairs', FACING_IN, half='top')
        # plinth at the foot of the battered face
        put(w, (t, 1, 1), tex([('minecraft:andesite', 3), ('minecraft:cobblestone', 1)],
                              t, 1, 1, 9))
        stair(w, (t, 2, 1), 'minecraft:stone_brick_stairs', FACING_IN)
        # a dark string course along the middle of the face
        put(w, (t, 10, 3), 'minecraft:deepslate_bricks' if t % 9 else
            'minecraft:chiseled_stone_bricks')
        if t % 9 == 0:                                  # buttresses following the batter
            for y in range(1, 6):
                put(w, (t, y, 1), 'minecraft:polished_andesite')
            for y in range(6, 11):
                put(w, (t, y, 2), 'minecraft:polished_andesite')
            for y in range(11, WALL_H):
                put(w, (t, y, 3), 'minecraft:polished_andesite')
            put(w, (t, 10, 2), 'minecraft:chiseled_stone_bricks')
            stair(w, (t, 6, 1), 'minecraft:stone_brick_stairs', FACING_IN)
            stair(w, (t, 11, 2), 'minecraft:stone_brick_stairs', FACING_IN)
            put(w, (t, 1, 0), 'minecraft:andesite')
            stair(w, (t, 2, 0), 'minecraft:stone_brick_stairs', FACING_IN)
        if t % 9 == 4:                                  # arrow slits in the battered face
            air(w, t, 7, 3, t, 8, 3)
        if t % 9 == 6 and t not in range(14, 25) and t not in range(38, 49) \
                and t not in range(62, 73) and t not in range(87, 98):
            air(w, t, 13, 4, t, 14, 4)
        for o in range(5, 10):
            put(w, (t, WALL_H, o), 'minecraft:polished_andesite' if t % 6 else
                'minecraft:stone_bricks')
        air(w, t, WALL_H + 1, 5, t, WALL_H + 4, 9)
        put(w, (t, WALL_H + 1, 4), 'minecraft:stone_brick_wall')   # smooth low parapet
        put(w, (t, WALL_H + 1, 10), 'minecraft:stone_brick_wall')
        if t % 12 == 0:
            lantern(w, (t, WALL_H + 2, 10))
        if t % 12 == 6:                                 # pilasters on the inner face
            fill(w, t, 1, 10, t, WALL_H - 1, 10, 'minecraft:polished_andesite')
            put(w, (t, WALL_H, 10), 'minecraft:chiseled_stone_bricks')
    for t0 in (26, 77):
        side_tower(w, t0)
    rooms = {'N': (14, 87), 'E': (14, 38, 62, 87), 'S': (14, 38, 62, 87),
             'W': (14, 38, 62, 87)}[kind]
    for ta in rooms:
        sentry_quarters(w, ta)
    if kind in ('E', 'W'):
        wall_stair(w, 40)
    if kind == 'E':
        postern(w, 64)
    return w


def side_tower(w, t0):
    """A square tower 9 wide straddling the wall, proud of both faces, its walkway-level guard
    room on the wall walk, crenellated top with a signal brazier."""
    t1 = t0 + 8
    for t in range(t0, t1 + 1):
        for o in range(0, 12):
            put(w, (t, 0, o), tex(WALL_LOW, t, 0, o, 1))
            for y in range(1, 21):
                if o >= (0 if y <= 5 else 1):
                    put(w, (t, y, o), tex(WALL_LOW if y <= 3 else WALL, t, y, o, 12))
        stair(w, (t, 6, 0), 'minecraft:stone_brick_stairs', FACING_IN)
    for t in range(t0, t1 + 1):                       # string course and plinth
        put(w, (t, 10, 1), 'minecraft:deepslate_bricks')
        put(w, (t, 1, 0), 'minecraft:andesite')
    for o in range(1, 2):
        for t in (t0, t1):
            put(w, (t, 10, o), 'minecraft:chiseled_stone_bricks')
    for t in (t0 + 2, t0 + 6):                          # arrow slits
        for y in (7, 13):
            air(w, t, y, 1, t, y + 1, 1)
    air(w, t0 + 1, 17, 2, t1 - 1, 19, 10)
    fill(w, t0 + 1, 16, 2, t1 - 1, 16, 10, 'minecraft:spruce_planks')
    for t in (t0, t1):
        air(w, t, 17, 6, t, 19, 8)
    for y in range(17, 21):
        put(w, (t0 + 1, y, 2), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
    lantern(w, (t0 + 4, 19, 6), hanging=True)
    put(w, (t1 - 1, 17, 2), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    stair(w, (t1 - 1, 17, 10), 'minecraft:spruce_stairs', 'south')
    crenel_ring(w, t0, 1, t1, 11, 21)
    put(w, (t0 + 4, 21, 6), 'minecraft:polished_andesite')
    put(w, (t0 + 4, 22, 6), 'minecraft:campfire',
        {'facing': 'north', 'lit': 'true', 'signal_fire': 'false', 'waterlogged': 'false'})


def sentry_quarters(w, ta):
    """A barrack room inside the wall's thickness under the walkway (o 5..9, y 12..14), reached
    by a stair that drops through the walkway floor. Bunks, bench, table, barrel, a hanging
    lantern, arrow slits through the outer face and a barred window on the inner face."""
    tb = ta + 10
    air(w, ta, 12, 5, tb, 14, 9)
    fill(w, ta, 11, 5, tb, 11, 9, 'minecraft:spruce_planks')
    fill(w, ta, 15, 5, tb, 15, 9, 'minecraft:spruce_planks')
    # stair down from the walkway along the inner side (o=9), descending toward +t
    for k in range(5):
        stair(w, (ta + k, WALL_H - k, 9), 'minecraft:stone_brick_stairs', 'west')
    air(w, ta + 1, 16, 9, ta + 2, 16, 9)
    air(w, ta + 2, 15, 9, ta + 3, 15, 9)
    for t in range(ta, ta + 3):
        put(w, (t, WALL_H + 1, 8), 'minecraft:stone_brick_wall')
    put(w, (ta + 3, WALL_H + 1, 9), 'minecraft:stone_brick_wall')
    put(w, (ta + 3, WALL_H + 1, 8), 'minecraft:stone_brick_wall')
    # furniture
    bed(w, ta + 6, 12, 6, 'north', 'green')
    bed(w, ta + 8, 12, 6, 'north', 'green')
    stair(w, (tb, 12, 5), 'minecraft:spruce_stairs', 'east')
    stair(w, (tb, 12, 6), 'minecraft:spruce_stairs', 'east')
    put(w, (tb, 12, 8), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    put(w, (tb - 2, 12, 9), 'minecraft:spruce_fence')
    put(w, (tb - 2, 13, 9), 'minecraft:spruce_pressure_plate', {'powered': 'false'})
    stair(w, (tb - 3, 12, 9), 'minecraft:spruce_stairs', 'east')
    put(w, (tb - 1, 12, 9), 'minecraft:crafting_table')
    lantern(w, (ta + 7, 14, 7), hanging=True)
    lantern(w, (tb - 1, 14, 7), hanging=True)
    for t in (ta + 6, ta + 9):
        air(w, t, 13, 4, t, 14, 4)                     # arrow slits out through the face
    put(w, (ta + 7, 13, 10), 'minecraft:iron_bars')     # window onto the town


def wall_stair(w, t0):
    """A flight of 16 steps up the inner face to the walkway (o=11), with a gap in the inner
    parapet at the top."""
    for k in range(1, WALL_H + 1):
        t = t0 - 1 + k
        stair(w, (t, k, 11), 'minecraft:stone_brick_stairs', 'east')
        if k > 1:
            fill(w, t, 1, 11, t, k - 1, 11, 'minecraft:stone_bricks')
        air(w, t, k + 1, 11, t, k + 3, 11)
    air(w, t0 + WALL_H - 1, WALL_H + 1, 10, t0 + WALL_H, WALL_H + 1, 10)
    air(w, t0 + WALL_H, WALL_H + 1, 11, t0 + WALL_H, WALL_H + 3, 11)


def postern(w, t):
    """A one-wide postern for non-benders: a passage through the wall with a real door."""
    air(w, t, 1, 2, t, 2, 10)
    for o in range(2, 11):
        put(w, (t, 0, o), 'minecraft:stone_bricks')
    door(w, t, 1, 6, FACING_IN)
    for tt in (t - 1, t, t + 1):
        stair(w, (tt, 3, 1), 'minecraft:stone_brick_stairs', FACING_IN, half='top')
    lantern(w, (t - 2, 1, 1))


def corner_tower():
    """The north-west corner tower in absolute coordinates; rotated into the other corners."""
    w = {}
    for x in range(0, 13):
        for z in range(0, 13):
            put(w, (x, 0, z), tex(WALL_LOW, x, 0, z, 1))
            for y in range(1, 22):
                if min(x, z) >= (0 if y <= 5 else 1):
                    put(w, (x, y, z), tex(WALL_LOW if y <= 3 else WALL, x, y, z, 14))
    for k in range(1, 13):
        stair(w, (k, 6, 0), 'minecraft:stone_brick_stairs', 'south')
        stair(w, (0, 6, k), 'minecraft:stone_brick_stairs', 'east')
    stair(w, (0, 6, 0), 'minecraft:stone_brick_stairs', 'south', shape='outer_left')
    for k in range(1, 13):                              # string course
        put(w, (k, 10, 1), 'minecraft:deepslate_bricks')
        put(w, (1, 10, k), 'minecraft:deepslate_bricks')
    for k in (4, 8):
        for y in (8, 13):
            air(w, k, y, 1, k, y + 1, 1)
            air(w, 1, y, k, 1, y + 1, k)
    air(w, 2, 17, 2, 10, 20, 10)
    fill(w, 2, 16, 2, 10, 16, 10, 'minecraft:spruce_planks')
    air(w, 11, 17, 6, 12, 19, 8)      # onto the north walkway
    air(w, 6, 17, 11, 8, 19, 12)      # onto the west walkway
    for y in range(17, 22):
        put(w, (2, y, 2), 'minecraft:ladder', {'facing': 'east', 'waterlogged': 'false'})
    lantern(w, (6, 20, 6), hanging=True)
    put(w, (10, 17, 2), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    put(w, (2, 17, 10), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    stair(w, (10, 17, 10), 'minecraft:spruce_stairs', 'south')
    crenel_ring(w, 1, 1, 12, 12, 22)
    air(w, 2, 22, 2, 11, 26, 11)
    guard_pavilion(w, 4, 4, 21)
    return w


def curtain_wall(b):
    for kind, turns in (('N', 0), ('E', 1), ('S', 2), ('W', 3)):
        b.update(rotate_cw(wall_side(kind), SIZE, turns))
    ct = corner_tower()
    for turns in range(4):
        b.update(rotate_cw(ct, SIZE, turns))
    # guards on the wall walk and in the quarters (feet positions)
    npc('guard', (20, 17, 7), 'north wall walk, west of the gatehouse')
    npc('guard', (92, 17, 7), 'north wall walk, east of the gatehouse')
    npc('guard', (104, 17, 50), 'east wall walk')
    npc('guard', (7, 17, 70), 'west wall walk')
    npc('guard', (60, 17, 104), 'south wall walk')
    npc('guard', (20, 12, 7), 'sentry quarters inside the north wall (west room)')
    npc('guard', (7, 22, 7), 'north-west corner tower pavilion')


# ============================================================================ the gatehouse ==

def gatehouse(b):
    """Over the main gate: a massive battered block straddling the north wall (x 41..69,
    z 0..16), the gate passage through it with the earthbent slab, a barracks and a walkway hall
    inside, the emblem on both faces, and a three-tier green pagoda pavilion on top."""
    x0, x1 = 41, 69
    for x in range(x0, x1 + 1):
        for z in range(0, 17):
            put(b, (x, 0, z), tex(WALL_LOW, x, 0, z, 1))
            for y in range(1, GH_TOP + 1):
                if z >= (0 if y <= 5 else 1):
                    put(b, (x, y, z), tex(WALL_LOW if y <= 3 else WALL, x, y, z, 20))
        stair(b, (x, 6, 0), 'minecraft:stone_brick_stairs', 'south')
    # corner quoins of polished andesite
    for x in (x0, x1):
        for z in (1, 16):
            fill(b, x, 1, z, x, GH_TOP, z, 'minecraft:polished_andesite')
    for x in range(x0, x1 + 1):          # a cornice band under the parapet
        stair(b, (x, GH_TOP, 0), 'minecraft:stone_brick_stairs', 'south', half='top')
        put(b, (x, GH_TOP - 1, 1), 'minecraft:polished_andesite')
    # the passage: the earthbent slab is flush with the OUTER face (no arch, no recess); only the
    # inner face keeps a dressed opening
    air(b, GATE_X0, 1, 0, GATE_X1, GATE_Y1, 16)
    fill(b, GATE_X0, 0, 0, GATE_X1, 0, 16, 'minecraft:polished_andesite')
    for zz in (15, 16):
        air(b, GATE_X0 - 1, 1, zz, GATE_X1 + 1, GATE_Y1 + 1, zz)
        air(b, GATE_X0, GATE_Y1 + 1, zz, GATE_X1, GATE_Y1 + 2, zz)
        stair(b, (GATE_X0 - 1, GATE_Y1 + 1, zz), 'minecraft:stone_brick_stairs', 'west', 'top')
        stair(b, (GATE_X1 + 1, GATE_Y1 + 1, zz), 'minecraft:stone_brick_stairs', 'east', 'top')
        stair(b, (GATE_X0, GATE_Y1 + 2, zz), 'minecraft:stone_brick_stairs', 'west', 'top')
        stair(b, (GATE_X1, GATE_Y1 + 2, zz), 'minecraft:stone_brick_stairs', 'east', 'top')
        fill(b, GATE_X0 - 1, 0, zz, GATE_X1 + 1, 0, zz, 'minecraft:polished_andesite')
        for x in (GATE_X0 - 2, GATE_X1 + 2):
            fill(b, x, 1, zz, x, GATE_Y1 + 3, zz, 'minecraft:chiseled_stone_bricks')
    # THE EARTHBENT GATE: one connected slab, no door block
    fill(b, GATE_X0, 1, GATE_Z0, GATE_X1, GATE_Y1, GATE_Z1, GATE, {'open': 'false'})
    for x in (GATE_X0, GATE_X1):
        lantern(b, (x, GATE_Y1, 3), hanging=True)
        lantern(b, (x, GATE_Y1, 12), hanging=True)
    # emblem on the outer face, cloth hangings either side
    ek_emblem(b, 55, 14, 1, 'x', 4)
    hanging(b, (45, 46), 20, 9, 1, 'x')
    hanging(b, (64, 65), 20, 9, 1, 'x')
    # emblem and hangings on the inner face
    ek_emblem(b, 55, 15, 16, 'x', 3)
    hanging(b, (47, 48), 20, 9, 16, 'x')
    hanging(b, (62, 63), 20, 9, 16, 'x')
    # barracks (y 9..12) and walkway hall (y 17..20)
    for (xa, xb) in ((43, 51), (59, 67)):
        air(b, xa, 9, 3, xb, 12, 13)
        fill(b, xa, 8, 3, xb, 8, 13, 'minecraft:spruce_planks')
        for k, x in enumerate(range(xa + 1, xb, 2)):
            bed(b, x, 9, 4, 'north', 'green' if k % 2 else 'lime')
        for x in range(xa + 1, xb, 3):
            stair(b, (x, 9, 12), 'minecraft:spruce_stairs', 'south')
        put(b, (xb, 9, 12), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
        put(b, (xa, 9, 12), 'minecraft:crafting_table')
        lantern(b, ((xa + xb) // 2, 12, 8), hanging=True)
        for x in (xa, xb - 3) if xa < 55 else (xa + 3, xb):
            air(b, x, 10, 1, x, 11, 2)                 # arrow slits
    air(b, 43, 17, 3, 67, 21, 13)
    fill(b, 43, 16, 3, 67, 16, 13, 'minecraft:spruce_planks')
    air(b, 41, 17, 6, 42, 19, 8)
    air(b, 68, 17, 6, 69, 19, 8)
    for y in range(9, 17):
        put(b, (43, y, 3), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
        put(b, (67, y, 3), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
    for x in (48, 55, 62):
        lantern(b, (x, 21, 8), hanging=True)
    for x in range(45, 66, 4):
        if not 50 <= x <= 60:
            air(b, x, 18, 1, x, 20, 2)
    # the platform: crenellated parapet and the pagoda pavilion
    crenel_ring(b, x0, 1, x1, 16, GH_TOP + 1)
    air(b, x0 + 1, GH_TOP + 1, 2, x1 - 1, GH_TOP + 5, 15)
    ek_building(b, 45, 3, 21, 11, 'civic', 'green', y0=GH_TOP, podium=0, wall_h=5, tiers=3,
                overhang=2, door_side='south', door_kind='open', furnish=False, salt=21,
                upper_h=3, ridge='minecraft:gold_block')
    for x in (x0, x1):
        for z in (1, 16):
            lantern(b, (x, GH_TOP + 3, z))
    npc('gate_earthbender', (55, 1, 19), 'inside the main gate; opens it with Earth Wall')
    npc('guard', (51, 1, 19), 'main gate, inner side')
    npc('guard', (59, 1, 19), 'main gate, inner side')
    npc('guard', (55, GH_TOP + 1, 15), 'gatehouse pavilion terrace')
    npc('guard', (46, 9, 9), 'gatehouse barracks')


# ============================================================================== districts ====

def ground(b):
    for x in range(SIZE):
        for z in range(SIZE):
            o = min(x, z, S - x, S - z)
            if o <= 1:
                put(b, (x, 0, z), tex([('minecraft:stone', 2), ('minecraft:andesite', 1),
                                       ('minecraft:cobblestone', 1)], x, 0, z, 30))
            elif o >= 11:
                put(b, (x, 0, z), tex(LOWER_ST, x, 0, z, 31))


def paint(b, x0, z0, x1, z1, pal, salt, y=0):
    fill_tex(b, x0, y, z0, x1, y, z1, pal, salt)


LOWER_ROOFS = ['black', 'black', 'brown', 'dark', 'black', 'brown']


def lower_house(b, x0, z0, w, d, door_side, salt, y0=0):
    roof = LOWER_ROOFS[int(noise(x0, 3, z0, salt) * len(LOWER_ROOFS))]
    hr = noise(x0, 5, z0, salt)
    wall_h = 4 if hr < 0.55 else 5 if hr < 0.85 else 6
    tiers = 2 if (min(w, d) >= 7 and noise(x0, 7, z0, salt) < 0.35) else 1
    podium = 1 if noise(x0, 9, z0, salt) < 0.5 else 0
    return ek_building(b, x0, z0, w, d, 'lower', roof, y0=y0, wall_h=wall_h, tiers=tiers,
                       overhang=1, podium=podium, door_side=door_side, salt=salt, post_step=3,
                       upper_h=3)


def row(b, a0, a1, c0, depth, axis, door_side, salt, build, widths=(5, 7, 9, 7, 5, 9, 11),
        gap=3):
    """Pack buildings along a row: along x (axis 'x', depth along z starting at c0) or along z.
    Returns the list of (a, w) placed."""
    a = a0
    k = 0
    placed = []
    while True:
        w = widths[int(noise(a, k, c0, salt) * len(widths))]
        while w > 3 and a + w - 1 > a1:
            w -= 2
        if w < 5:
            break
        if axis == 'x':
            r = build(b, a, c0, w, depth, door_side, salt + k)
        else:
            r = build(b, c0, a, depth, w, door_side, salt + k)
        placed.append((a, w, r))
        a += w + gap
        k += 1
    if a1 - a + 2 >= 3:          # what is left of the row becomes a kitchen garden
        lo = a - 1 if placed else a
        if axis == 'x':
            veg_patch(b, lo, c0, a1, c0 + depth - 1, salt)
        else:
            veg_patch(b, c0, lo, c0 + depth - 1, a1, salt)
    return placed


def veg_patch(b, x0, z0, x1, z1, salt):
    """A kitchen garden filling the end of a row: crop beds on farmland with a hay bale and
    a water barrel at the corner."""
    crops = ['minecraft:carrots', 'minecraft:potatoes', 'minecraft:beetroots', 'minecraft:wheat']
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x, 1, z) in b and b[(x, 1, z)][0] != 'minecraft:air':
                continue
            if (x + z) % 4 == 0:
                put(b, (x, 0, z), 'minecraft:dirt_path')
                continue
            kind = crops[int(noise(x // 3, 0, z // 3, salt) * 4)]
            put(b, (x, 0, z), 'minecraft:farmland', {'moisture': '7'})
            put(b, (x, 1, z), kind, {'age': '3' if kind == 'minecraft:beetroots' else
                                     str(4 + int(noise(x, 1, z, salt) * 4))})
    put(b, (x0, 1, z0), 'minecraft:hay_block', {'axis': 'y'})
    put(b, (x1, 1, z1), 'minecraft:cauldron')


def clutter(b, x, z, salt, y=0):
    """One street prop: crates, barrels, hay, a composter of cabbages, a potted bamboo."""
    r = noise(x, y, z, salt)
    if r < 0.25:
        put(b, (x, y + 1, z), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
        if r < 0.1:
            put(b, (x, y + 2, z), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    elif r < 0.45:
        put(b, (x, y + 1, z), 'minecraft:hay_block', {'axis': 'x' if r < 0.35 else 'z'})
    elif r < 0.6:
        put(b, (x, y + 1, z), 'minecraft:composter', {'level': '7'})
        leaves(b, (x, y + 2, z))
    elif r < 0.75:
        put(b, (x, y + 1, z), 'minecraft:potted_bamboo')
    elif r < 0.9:
        put(b, (x, y + 1, z), 'minecraft:spruce_trapdoor',
            {'facing': 'north', 'half': 'bottom', 'open': 'false', 'powered': 'false',
             'waterlogged': 'false'})
    else:
        put(b, (x, y + 1, z), 'minecraft:cauldron')


def lower_ring(b):
    """The crowded outer ring: rows of small mud-brick houses with dark roofs packed along dirt
    lanes, the market square behind the gate, wells and clutter."""
    # north band (z 13..33), west and east of the market square
    for (xa, xb, salt) in ((13, 39, 100), (71, 98, 110)):
        row(b, xa, xb, 13, 5 if salt == 100 else 7, 'x', 'south', salt, lower_house)
    for (xa, xb, salt) in ((13, 24, 120), (67, 98, 130)):
        row(b, xa, xb, 25, 7, 'x', 'north', salt, lower_house, widths=(7, 5, 9, 5, 7))
    stables(b)
    paint(b, 13, 20, 43, 23, LOWER_ST, 33)
    paint(b, 67, 20, 98, 23, LOWER_ST, 34)
    # west and east bands (x 13..26 / 85..98, z 36..87)
    row(b, 36, 87, 13, 5, 'z', 'east', 140, lower_house, widths=(7, 9, 5, 7, 11))
    # the inner-ring bands leave a gap opposite the inner wall's side openings (z 59..61)
    for (za, zb) in ((36, 56), (64, 87)):
        row(b, za, zb, 22, 5, 'z', 'west', 150 + za, lower_house, widths=(5, 7, 9, 7))
        row(b, za, zb, 85, 5, 'z', 'east', 170 + za, lower_house, widths=(7, 5, 9, 11))
    row(b, 36, 87, 94, 5, 'z', 'west', 160, lower_house, widths=(9, 7, 5, 7))
    for (x, z) in ((22, 57), (23, 57), (26, 57), (22, 63), (25, 63), (85, 57), (88, 57),
                   (86, 63), (89, 63)):
        clutter(b, x, z, 195)
    lantern_post(b, 24, 0, 57, post='minecraft:spruce_fence')
    lantern_post(b, 87, 0, 63, post='minecraft:spruce_fence')
    # south band (z 91..97), doors north onto the lane along the inner wall
    south = row(b, 13, 98, 91, 7, 'x', 'north', 180, lower_house, widths=(7, 9, 5, 7, 11, 5))
    # a novice chest in the back corner of one south-band house
    r = south[2][2]
    ix0, iz0, ix1, iz1 = r['inside']
    pos = (ix1, r['floor'] + 1, iz1)
    air(b, ix1 - 1, r['floor'] + 1, iz1, ix1 - 1, r['floor'] + 2, iz1)
    loot_chest(b, pos, 'west', 'lower-ring house, south band, back corner')
    # lanes get their dirt, then props in the alleys between houses
    for x in range(13, 99):
        for z in range(13, 99):
            if (x, 1, z) in b:
                continue
            if 27 <= x <= 84 and 34 <= z <= 88:
                continue
            if 44 <= x <= 66 and z <= 33:
                continue
            r = noise(x, 1, z, 190)
            if r < 0.05 and not _near_door(b, x, z):
                clutter(b, x, z, 191)
    # wells
    well(b, 19, 20, 'lower')
    well(b, 92, 20, 'lower')
    well(b, 18, 89, 'lower')
    # lantern posts along the lanes
    for x in range(16, 99, 12):
        for z in (21, 89):
            if (x, 1, z) not in b:
                lantern_post(b, x, 0, z, post='minecraft:spruce_fence')
    for z in range(40, 88, 12):
        for x in (20, 91):
            if (x, 1, z) not in b:
                lantern_post(b, x, 0, z, post='minecraft:spruce_fence')
    npc('townsfolk', (30, 1, 21), 'north lane, lower ring')
    npc('townsfolk', (80, 1, 22), 'north lane, lower ring')
    npc('townsfolk', (20, 1, 60), 'west lane, lower ring')
    npc('townsfolk', (91, 1, 70), 'east lane, lower ring')
    npc('farmer', (40, 1, 89), 'south lane, lower ring (toward the farms)')
    npc('townsfolk', (75, 1, 90), 'south lane, lower ring')


STABLE_X0, STABLE_Z0 = 27, 25
# Feet position (structure-local) at the centre of each ostrich-horse stall floor; the stall
# floors are x sx..sx+2, z 26..29 at ground level (feet y=1), clear to y 4.
STABLE_STALLS = [(STABLE_X0 + 2 + 4 * k, 1, STABLE_Z0 + 2) for k in range(4)]


def stables(b):
    """Ostrich-horse stables on the lane west of the market square (lower ring, beside the gate
    plaza): a long open-fronted timber shed under a brown upturned-eave hip roof, four stalls
    (3 wide x 4 deep floor) split by fence partitions, each with a fence gate onto the lane, a
    hay bale and a water cauldron at the back. Clear height 4 inside for a tall mount."""
    x0, z0 = STABLE_X0, STABLE_Z0         # open front at z0 faces the lane
    x1, z1 = x0 + 16, z0 + 6
    st = 'minecraft:spruce_fence'
    fill_tex(b, x0, 0, z0, x1, 0, z1, [('minecraft:packed_mud', 2), ('minecraft:coarse_dirt', 1)],
             salt=300)
    air(b, x0 + 1, 1, z0, x1 - 1, 4, z1 - 1)
    for x in range(x0, x1 + 1):            # back wall: mud brick on a cobble course, beam on top
        for y in range(1, 6):
            put(b, (x, y, z1), 'minecraft:cobblestone' if y == 1 else
                'minecraft:stripped_spruce_log' if y == 5 else
                tex([('minecraft:mud_bricks', 3), ('minecraft:packed_mud', 2)], x, y, z1, 301),
                {'axis': 'x'} if y == 5 else None)
    for z in range(z0 + 1, z1):            # end walls
        for x in (x0, x1):
            for y in range(1, 6):
                put(b, (x, y, z), 'minecraft:cobblestone' if y == 1 else
                    'minecraft:stripped_spruce_log' if y == 5 else
                    tex([('minecraft:mud_bricks', 3), ('minecraft:packed_mud', 2)], x, y, z, 302),
                    {'axis': 'z'} if y == 5 else None)
    for x in range(x0, x1 + 1, 4):         # posts on the open front and at the back corners
        for z in (z0, z1):
            fill(b, x, 1, z, x, 5, z, 'minecraft:spruce_log', {'axis': 'y'})
    fill(b, x0, 5, z0, x1, 5, z0, 'minecraft:stripped_spruce_log', {'axis': 'x'})
    for x in range(x0 + 4, x1, 4):         # stall partitions
        fill(b, x, 1, z0 + 1, x, 1, z1 - 1, st)
    for k in range(4):
        sx = x0 + 1 + 4 * k                # stall floor x sx..sx+2, z z0+1..z0+4
        cx = sx + 1
        put(b, (sx, 1, z0), st)
        put(b, (sx + 2, 1, z0), st)
        put(b, (cx, 1, z0), 'minecraft:spruce_fence_gate',
            {'facing': 'north', 'in_wall': 'false', 'open': 'false', 'powered': 'false'})
        put(b, (sx, 1, z1 - 1), 'minecraft:hay_block', {'axis': 'y'})
        put(b, (sx + 2, 1, z1 - 1), 'minecraft:water_cauldron', {'level': '3'})
        assert STABLE_STALLS[k] == (cx, 1, z0 + 2)
    for x in range(x0 + 2, x1, 8):         # lanterns hang from the ridge beam line
        put(b, (x, 5, z0 + 3), 'minecraft:stripped_spruce_log', {'axis': 'z'})
        lantern(b, (x, 4, z0 + 3), hanging=True)
    # a long stone water trough in front, on the lane
    for x in range(x0 + 2, x0 + 7):
        put(b, (x, 1, z0 - 2), 'minecraft:water_cauldron', {'level': '3'})
    hip_roof(b, x0, z0, x1, z1, 6, 'brown', overhang=1)
    npc('townsfolk', (x0 + 9, 1, z0 - 1), 'stable hand, in front of the ostrich-horse stables')


def _near_door(b, x, z):
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            for y in (1, 2):
                v = b.get((x + dx, y, z + dz))
                if v and v[0].endswith('_door'):
                    return True
    return False


def well(b, x, z, rank):
    """A 3x3 stone well with a little roof on posts; (x, z) is its centre."""
    ring = 'minecraft:cobblestone' if rank == 'lower' else 'minecraft:stone_bricks'
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            put(b, (x + dx, 0, z + dz), ring)
            put(b, (x + dx, 1, z + dz), ring)
    put(b, (x, 0, z), 'minecraft:water', {'level': '0'})
    put(b, (x, 1, z), 'minecraft:water', {'level': '0'})
    for dx, dz in ((-1, -1), (1, 1)):
        fill(b, x + dx, 2, z + dz, x + dx, 3, z + dz, 'minecraft:spruce_fence')
    put(b, (x - 1, 1, z + 1), ring)
    hip_roof(b, x - 1, z - 1, x + 1, z + 1, 4, 'brown' if rank == 'lower' else 'green',
             overhang=1)
    put(b, (x, 4, z), 'minecraft:spruce_planks')
    put(b, (x, 3, z), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
    air(b, x, 2, z, x, 2, z)


def stall(b, x0, z0, facing, salt, goods):
    """A 3-long market stall: counter of goods, posts, and a striped green-and-gold awning."""
    along_z = facing in ('east', 'west')
    cells = [(x0, z0 + k) for k in range(3)] if along_z else [(x0 + k, z0) for k in range(3)]
    back = {'east': (-1, 0), 'west': (1, 0), 'north': (0, 1), 'south': (0, -1)}[facing]
    for k, (x, z) in enumerate(cells):
        g = goods[(k + salt) % len(goods)]
        if g == 'cabbage':
            put(b, (x, 1, z), 'minecraft:composter', {'level': '7'})
            leaves(b, (x, 2, z))
        elif g == 'melon':
            put(b, (x, 1, z), 'minecraft:melon')
        elif g == 'pumpkin':
            put(b, (x, 1, z), 'minecraft:pumpkin')
        elif g == 'hay':
            put(b, (x, 1, z), 'minecraft:hay_block', {'axis': 'y'})
        elif g == 'pots':
            put(b, (x, 1, z), 'minecraft:spruce_slab', {'type': 'top', 'waterlogged': 'false'})
            put(b, (x, 2, z), 'minecraft:flower_pot')
        else:
            put(b, (x, 1, z), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
        bx, bz = x + back[0], z + back[1]
        put(b, (bx, 1, bz), 'minecraft:barrel', {'facing': 'up', 'open': 'false'}) \
            if k != 1 else air(b, bx, 1, bz, bx, 2, bz)
        for (cx, cz) in ((x, z), (bx, bz)):
            put(b, (cx, 4, cz), 'minecraft:green_wool' if k % 2 == 0 else 'minecraft:yellow_wool')
    for (x, z) in (cells[0], cells[-1]):
        bx, bz = x + back[0], z + back[1]
        fill(b, bx, 2 if (bx, 1, bz) in b else 1, bz, bx, 3, bz, 'minecraft:spruce_fence')
    # the awning's front edge
    fx, fz = -back[0], -back[1]
    for (x, z) in cells:
        stair(b, (x + fx, 4, z + fz), 'minecraft:spruce_stairs', OPPOSITE[facing])


OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def cabbage_cart(b, x, z, along='x'):
    """The cabbage cart: a two-cell cart of green heads (composter + azalea leaves) on wheels."""
    cells = [(x, z), (x + 1, z)] if along == 'x' else [(x, z), (x, z + 1)]
    for (cx, cz) in cells:
        put(b, (cx, 1, cz), 'minecraft:composter', {'level': '8'})
        leaves(b, (cx, 2, cz))
    for (cx, cz) in cells:
        for side in ((0, -1), (0, 1)) if along == 'x' else ((-1, 0), (1, 0)):
            wx, wz = cx + side[0], cz + side[1]
            f = 'north' if side == (0, -1) else 'south' if side == (0, 1) else \
                'west' if side == (-1, 0) else 'east'
            put(b, (wx, 1, wz), 'minecraft:spruce_trapdoor',
                {'facing': f, 'half': 'bottom', 'open': 'true', 'powered': 'false',
                 'waterlogged': 'false'})
    hx, hz = (x - 1, z) if along == 'x' else (x, z - 1)
    put(b, (hx, 1, hz), 'minecraft:spruce_fence')


def market(b):
    """The market square behind the gate (lower ring): the main road from the gate to the
    middle-ring gate, stalls in two rows either side, a well, the cabbage cart."""
    paint(b, 44, 17, 66, 33, [('minecraft:packed_mud', 2), ('minecraft:coarse_dirt', 1),
                               ('minecraft:cobblestone', 1)], 40)
    paint(b, 52, 17, 58, 33, [('minecraft:stone_bricks', 3), ('minecraft:cobblestone', 1),
                               ('minecraft:andesite', 1)], 41)
    goods = [['cabbage', 'melon', 'barrel'], ['hay', 'pumpkin', 'cabbage'],
             ['pots', 'barrel', 'melon'], ['cabbage', 'cabbage', 'pumpkin']]
    k = 0
    for z0 in (19, 24, 29):
        stall(b, 49, z0, 'east', k, goods[k % 4])
        stall(b, 61, z0, 'west', k + 1, goods[(k + 1) % 4])
        k += 2
    for z0 in (20, 27):
        stall(b, 45, z0, 'east', k, goods[k % 4])
        stall(b, 65, z0, 'west', k + 1, goods[(k + 1) % 4])
        k += 2
    cabbage_cart(b, 59, 18)
    # the corners of the square beside the gatehouse: two more stalls and stacked goods
    paint(b, 40, 17, 43, 23, [('minecraft:packed_mud', 2), ('minecraft:coarse_dirt', 1)], 42)
    paint(b, 67, 17, 70, 23, [('minecraft:packed_mud', 2), ('minecraft:coarse_dirt', 1)], 43)
    stall(b, 42, 18, 'east', 5, ['pots', 'cabbage', 'barrel'])
    stall(b, 68, 18, 'west', 6, ['melon', 'hay', 'cabbage'])
    for (x, z) in ((41, 22), (42, 23), (69, 22), (68, 23)):
        clutter(b, x, z, 44)
    for (x, z) in ((51, 18), (59, 25), (51, 32), (59, 32)):
        lantern_post(b, x, 0, z)
    npc('merchant', (51, 1, 20), 'cabbage stall, market square')
    npc('merchant', (59, 1, 30), 'market square, east stalls')
    npc('merchant', (46, 1, 25), 'market square, west stalls')
    npc('townsfolk', (55, 1, 27), 'main road through the market')


# ------------------------------------------------------------------------ the middle ring ----

def inner_wall(b):
    """The middle ring's wall: 2 thick, 5 high with crenellations, a roofed gate on the main
    road and small openings to the lower ring on the other three sides."""
    for x in range(27, 85):
        for z in range(34, 89):
            edge = x in (27, 28, 83, 84) or z in (34, 35, 87, 88)
            if not edge:
                continue
            put(b, (x, 0, z), 'minecraft:stone_bricks')
            fill_tex(b, x, 1, z, x, 5, z, WALL, salt=50)
            outer = x in (27, 84) or z in (34, 88)
            k = x if z in (34, 35, 87, 88) else z
            if outer and k % 3 != 2:
                put(b, (x, 6, z), tex(WALL, x, 6, z, 51))
    # gate on the main road with piers and a green roof
    air(b, 53, 1, 34, 57, 5, 35)
    fill(b, 53, 0, 34, 57, 0, 35, 'minecraft:polished_andesite')
    for x in (51, 52, 58, 59):
        fill(b, x, 1, 33, x, 8, 36, 'minecraft:stone_bricks')
    for x in (52, 58):
        for z in (33, 36):
            fill(b, x, 1, z, x, 8, z, 'minecraft:polished_andesite')
    fill(b, 53, 6, 33, 57, 8, 36, 'minecraft:stone_bricks')
    stair(b, (53, 5, 34), 'minecraft:stone_brick_stairs', 'west', 'top')
    stair(b, (57, 5, 34), 'minecraft:stone_brick_stairs', 'east', 'top')
    stair(b, (53, 5, 35), 'minecraft:stone_brick_stairs', 'west', 'top')
    stair(b, (57, 5, 35), 'minecraft:stone_brick_stairs', 'east', 'top')
    hip_roof(b, 51, 33, 59, 36, 9, 'green', overhang=1)
    put(b, (55, 7, 33), 'minecraft:chiseled_stone_bricks')
    # small openings into the lower ring
    for (x, z) in ((27, 60), (28, 60), (83, 60), (84, 60)):
        air(b, x, 1, z - 1, x, 3, z + 1)
        fill(b, x, 0, z - 1, x, 0, z + 1, 'minecraft:stone_bricks')
    for z in (87, 88):
        air(b, 54, 1, z, 56, 3, z)
        fill(b, 54, 0, z, 56, 0, z, 'minecraft:stone_bricks')


def middle_house(b, x0, z0, w, d, door_side, salt, y0=0):
    hr = noise(x0, 2, z0, salt)
    tiers = 2 if hr < 0.4 and min(w, d) >= 7 else 1
    return ek_building(b, x0, z0, w, d, 'middle', 'green', y0=y0, wall_h=4 if hr > 0.7 else 5,
                       tiers=tiers, overhang=1, podium=1, door_side=door_side, salt=salt,
                       porch=(hr > 0.75 and min(w, d) >= 5), upper_h=3)


def middle_ring(b):
    paint(b, 29, 36, 82, 86, MIDDLE_ST, 60)
    # side strips beside the terrace
    row(b, 58, 85, 30, 7, 'z', 'east', 200, middle_house, widths=(7, 9, 5, 7))
    row(b, 58, 85, 75, 7, 'z', 'west', 210, middle_house, widths=(9, 7, 5, 7))
    # houses south of the militia hall
    middle_house(b, 64, 51, 7, 5, 'north', 220)
    middle_house(b, 73, 51, 9, 5, 'north', 221)
    well(b, 61, 53, 'middle')
    militia_hall(b)
    granary(b)
    # the avenue: stone lanterns and a pair of tidy stalls
    for z in (40, 47):
        for x in (52, 58):
            stone_lantern(b, x, 0, z)
    stall(b, 52, 50, 'east', 3, ['cabbage', 'pots', 'melon'])
    for z in range(60, 86, 8):
        for x in (37, 73):
            if (x, 1, z) not in b:
                lantern_post(b, x, 0, z)
    npc('townsfolk', (55, 1, 44), 'middle-ring avenue')
    npc('merchant', (54, 1, 52), 'middle-ring stall by the terrace steps')
    npc('townsfolk', (38, 1, 70), 'middle-ring west lane')
    npc('townsfolk', (74, 1, 75), 'middle-ring east lane')


def militia_hall(b):
    """Militia hall: a two-tier green-roofed civic hall facing the avenue, the emblem on its
    street flank."""
    r = ek_building(b, 61, 38, 11, 9, 'civic', 'green', y0=0, wall_h=7, tiers=2, overhang=2,
                    podium=1, porch=True, door_side='west', door_kind='open', salt=230,
                    upper_h=3, furnish=False)
    ek_emblem(b, 66, 5, 46, 'x', 3)
    # inside: weapon racks (fences), benches, a table, the novice chest
    for z in range(39, 46, 2):
        put(b, (70, 2, z), 'minecraft:spruce_fence')
    for x in range(63, 69, 2):
        stair(b, (x, 2, 39), 'minecraft:spruce_stairs', 'north')
    put(b, (66, 2, 42), 'minecraft:spruce_fence')
    put(b, (66, 3, 42), 'minecraft:spruce_pressure_plate', {'powered': 'false'})
    lantern(b, (66, 7, 42), hanging=True)
    loot_chest(b, (70, 2, 44), 'west', 'militia hall, against the east wall')
    npc('guard', (60, 2, 40), 'militia hall porch')
    npc('guard', (64, 2, 43), 'inside the militia hall')


def granary(b):
    """Granary: a tall store, hay inside, the emblem on its west face."""
    ek_building(b, 76, 37, 7, 15, 'civic', 'green', y0=0, wall_h=7, tiers=2, overhang=2,
                podium=1, door_side='north', salt=240, upper_h=2, furnish=False)
    ek_emblem(b, 76, 5, 44, 'z', 3)
    for x in range(77, 82):
        for z in range(39, 51):
            if noise(x, 2, z, 241) < 0.55:
                put(b, (x, 2, z), 'minecraft:hay_block', {'axis': 'y'})
                if noise(x, 3, z, 242) < 0.4:
                    put(b, (x, 3, z), 'minecraft:hay_block', {'axis': 'y'})
    air(b, 79, 2, 38, 79, 3, 42)
    lantern(b, (79, 7, 44), hanging=True)
    loot_chest(b, (78, 2, 38), 'east', 'granary, just inside the north door')
    npc('farmer', (79, 1, 35), 'outside the granary door')


# --------------------------------------------------------------------------- the academy -----

def academy(b):
    """Master Yu's-style earthbending academy: a roofless stone courtyard with a roofed entrance
    in front (east, onto the avenue), practice rocks and pillars of many sizes, a practice wall,
    target posts, the master's raised platform under a small pavilion with the emblem screen
    behind it, and the awakening stone at the centre of the training floor."""
    global AWAKENING
    x0, z0, x1, z1 = 29, 36, 51, 56
    paint(b, x0, z0, x1, z1, COURT, 70)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                fill_tex(b, x, 1, z, x, 3, z, WALL, salt=71)
                slab(b, (x, 4, z), 'minecraft:oxidized_cut_copper_slab')
                if (x - x0) % 4 == 0 and z in (z0, z1) or (z - z0) % 4 == 0 and x in (x0, x1):
                    fill(b, x, 1, z, x, 3, z, 'minecraft:polished_andesite')
                    put(b, (x, 4, z), 'minecraft:oxidized_cut_copper')
    # entrance in front: a roofed gateway on dark columns
    air(b, x1, 1, 44, x1, 5, 48)
    for z in (43, 49):
        for x in (x1, x1 + 1):
            fill(b, x, 1, z, x, 7, z, 'minecraft:dark_oak_log', {'axis': 'y'})
    fill(b, x1, 6, 44, x1 + 1, 7, 48, 'minecraft:stripped_dark_oak_log', {'axis': 'z'})
    put(b, (x1 + 1, 6, 46), 'minecraft:gold_block')
    hip_roof(b, x1, 43, x1 + 1, 49, 8, 'green', overhang=1)
    for z in range(44, 49):
        put(b, (x1 + 1, 0, z), 'minecraft:polished_andesite')
        put(b, (x1, 0, z), 'minecraft:polished_andesite')
    lantern(b, (x1 + 1, 5, 44), hanging=True)
    lantern(b, (x1 + 1, 5, 48), hanging=True)
    # master's platform (west), 3 high, steps down its east face, a small pavilion roof
    px0, px1, pz0, pz1 = 30, 33, 40, 52
    fill_tex(b, px0, 1, pz0, px1, 3, pz1, [('minecraft:stone_bricks', 3),
                                            ('minecraft:polished_andesite', 1)], 72)
    fill(b, px0, 3, pz0, px1, 3, pz1, 'minecraft:polished_andesite')
    for z in range(pz0, pz1 + 1):
        put(b, (px1, 3, z), 'minecraft:chiseled_stone_bricks')
    for k in range(3):
        for z in range(43, 50):
            stair(b, (px1 + 1 + k, 3 - k, z), 'minecraft:stone_brick_stairs', 'west')
            if 2 - k >= 1:
                fill(b, px1 + 1 + k, 1, z, px1 + 1 + k, 2 - k, z, 'minecraft:stone_bricks')
    for (x, z) in ((px0 + 1, pz0 + 1), (px1, pz0 + 1), (px0 + 1, pz1 - 1), (px1, pz1 - 1)):
        fill(b, x, 4, z, x, 8, z, 'minecraft:dark_oak_log', {'axis': 'y'})
    for z in range(pz0 + 1, pz1):
        put(b, (px1, 8, z), 'minecraft:stripped_dark_oak_log', {'axis': 'z'})
        put(b, (px0 + 1, 8, z), 'minecraft:stripped_dark_oak_log', {'axis': 'z'})
    hip_roof(b, px0 + 1, pz0 + 1, px1, pz1 - 1, 9, 'green', overhang=1)
    # emblem screen behind the master, rising above the courtyard wall
    for z in range(pz0 + 1, pz1):
        fill_tex(b, x0, 5, z, x0, 10, z, WALL, salt=73)
    ek_emblem(b, x0 + 1, 7, 46, 'z', 3)
    stair(b, (31, 4, 46), 'minecraft:spruce_stairs', 'west')   # the master's seat
    put(b, (31, 4, 43), 'minecraft:potted_bamboo')
    put(b, (31, 4, 49), 'minecraft:potted_bamboo')
    loot_chest(b, (31, 4, 48), 'east', 'academy, on the master\'s platform')
    # the training floor: concentric rings around the awakening stone
    cx, cz = 44, 46
    for x in range(37, 51):
        for z in range(37, 56):
            d = ((x - cx) ** 2 + (z - cz) ** 2) ** 0.5
            if abs(d - 3.0) < 0.5 or abs(d - 7.5) < 0.5:
                put(b, (x, 0, z), 'minecraft:polished_andesite')
            elif d < 2.2:
                put(b, (x, 0, z), 'minecraft:chiseled_stone_bricks')
    put(b, (cx, 1, cz), 'avatarbending:earth_awakening_stone')
    put(b, (cx, 0, cz), 'minecraft:polished_andesite')
    air(b, cx, 2, cz, cx, 3, cz)
    AWAKENING = (cx, 1, cz)
    # practice rocks: a ring of pillars of many heights around the stone, boulders and lumps
    # toward the walls, a stepped row of pillars, and an earth practice wall
    rocks = [  # (x, z, footprint, height): a ring of pillars, stepping stones, boulders
        (44, 40, 1, 6), (47, 41, 2, 5), (39, 41, 1, 4), (40, 39, 1, 2), (48, 50, 1, 4),
        (43, 51, 2, 6), (39, 50, 1, 5), (41, 52, 1, 3), (46, 52, 1, 2),
        (41, 43, 1, 1), (47, 43, 1, 2), (41, 49, 1, 2), (47, 49, 1, 1),
        (37, 37, 3, 3), (48, 37, 2, 3), (37, 53, 3, 2), (49, 53, 2, 3),
    ]
    for (x, z, f, h) in rocks:
        for dx in range(f):
            for dz in range(f):
                core = (dx, dz) == (f // 2, f // 2) or f == 1
                hh = h if core else max(1, h - 1 - int(noise(x + dx, 0, z + dz, 74) * 1.6))
                fill_tex(b, x + dx, 1, z + dz, x + dx, hh, z + dz, ROCK, salt=75)
        if f >= 2:
            for dx in range(-1, f + 1):
                for dz in range(-1, f + 1):
                    p = (x + dx, 1, z + dz)
                    if p not in b and noise(*p, 76) < 0.25 and 37 <= p[0] <= 50:
                        slab(b, p, 'minecraft:andesite_slab')
    fill_tex(b, 41, 1, 55, 46, 2, 55, ROCK, salt=78)  # an earth wall to raise and drop
    # target posts along the north wall
    for x in (41, 43, 46):
        fill(b, x, 1, 37, x, 2, 37, 'minecraft:spruce_fence')
        put(b, (x, 3, 37), 'minecraft:target', {'power': '0'})
    for (x, z) in ((50, 37), (50, 55)):
        put(b, (x, 1, z), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    put(b, (50, 1, 38), 'minecraft:hay_block', {'axis': 'y'})
    for (x, z) in ((35, 37), (35, 55), (50, 42), (50, 50)):
        lantern_post(b, x, 0, z, h=2)
    HAT_PEGS.extend([(50, 1, 40), (50, 1, 52), (35, 1, 40), (35, 1, 52)])
    npc('academy_master', (32, 4, 46), 'on the master\'s platform, facing the courtyard')
    npc('student', (42, 1, 45), 'training floor')
    npc('student', (46, 1, 47), 'training floor')
    npc('student', (41, 1, 49), 'training floor')
    npc('student', (47, 1, 44), 'training floor')


# ---------------------------------------------------------------------------- the upper ring -

def upper_ring(b):
    """The raised upper ring: a terrace (y 4) behind a low white wall with a gate arch at the top
    of the steps, the governor's two-tier hall with a gold ridge, two walled compounds with
    houses, ponds and trees, a bamboo grove and a garden pavilion."""
    tx0, tz0, tx1, tz1 = 39, 58, 72, 84
    Y = 4
    for x in range(tx0, tx1 + 1):
        for z in range(tz0, tz1 + 1):
            edge = x in (tx0, tx1) or z in (tz0, tz1)
            for y in range(1, Y):
                put(b, (x, y, z), tex([('minecraft:stone_bricks', 3),
                                       ('minecraft:mossy_stone_bricks', 1)], x, y, z, 80)
                    if edge else 'minecraft:stone')
            put(b, (x, Y, z), 'minecraft:chiseled_stone_bricks' if edge else
                tex(UPPER_ST, x, Y, z, 81))
    # low white wall on the terrace edge, gold-tiled coping
    for x in range(tx0, tx1 + 1):
        for z in range(tz0, tz1 + 1):
            if not (x in (tx0, tx1) or z in (tz0, tz1)):
                continue
            k = x if z in (tz0, tz1) else z
            if k % 6 == 0 or (x in (tx0, tx1) and z in (tz0, tz1)):
                fill(b, x, Y + 1, z, x, Y + 3, z, 'minecraft:dark_oak_log', {'axis': 'y'})
            else:
                put(b, (x, Y + 1, z), 'minecraft:polished_andesite')
                fill(b, x, Y + 2, z, x, Y + 3, z, 'minecraft:calcite')
            slab(b, (x, Y + 4, z), 'minecraft:bamboo_mosaic_slab')
    # steps up and the gate arch
    for k in range(1, Y + 1):
        z = tz0 - 1 - (Y - k)
        for x in range(52, 59):
            stair(b, (x, k, z), 'minecraft:polished_andesite_stairs', 'south')
            if k > 1:
                fill(b, x, 1, z, x, k - 1, z, 'minecraft:stone_bricks')
    for z in range(tz0 - Y, tz0):
        for x in (51, 59):
            fill(b, x, 1, z, x, Y - (tz0 - 1 - z), z, 'minecraft:polished_andesite')
    air(b, 53, Y + 1, tz0, 57, Y + 4, tz0)
    for x in (52, 58):
        fill(b, x, Y + 1, tz0, x, Y + 7, tz0, 'minecraft:dark_oak_log', {'axis': 'y'})
        fill(b, x, Y + 1, tz0 + 1, x, Y + 1, tz0 + 1, 'minecraft:polished_andesite')
    fill(b, 53, Y + 6, tz0, 57, Y + 7, tz0, 'minecraft:stripped_dark_oak_log', {'axis': 'x'})
    put(b, (55, Y + 6, tz0), 'minecraft:gold_block')
    hip_roof(b, 52, tz0, 58, tz0, Y + 8, 'gold', overhang=1, ridge='minecraft:gold_block')
    lantern(b, (53, Y + 5, tz0), hanging=True)
    lantern(b, (57, Y + 5, tz0), hanging=True)
    # central axis path with stone lanterns
    for z in range(tz0 + 1, 71):
        for x in range(53, 58):
            put(b, (x, Y, z), 'minecraft:chiseled_stone_bricks' if x in (53, 57)
                else 'minecraft:polished_andesite')
    for z in (62, 67):
        stone_lantern(b, 51, Y, z)
        stone_lantern(b, 59, Y, z)
    # the governor's hall
    ek_building(b, 47, 72, 17, 9, 'upper', 'gold', y0=Y, wall_h=5, tiers=2, overhang=2,
                podium=2, porch=True, door_side='north', door_kind='open', salt=250,
                ridge='minecraft:gold_block', upper_h=3, furnish=False)
    for x in range(49, 62, 3):
        put(b, (x, 7, 79), 'minecraft:potted_bamboo')
    stair(b, (55, 7, 79), 'minecraft:bamboo_stairs', 'south')
    lantern(b, (55, 10, 76), hanging=True)
    npc('noble', (55, 7, 75), 'the governor\'s hall')
    npc('noble', (55, Y + 1, 64), 'upper-ring central walk')
    # two walled compounds either side of the axis
    for (cx0, cx1, gate_x, salt) in ((40, 50, 50, 260), (60, 71, 60, 270)):
        compound(b, cx0, tz0 + 1, cx1, 69, gate_x, Y, salt)
    # gardens behind and beside the hall
    garden(b, 40, 71, 45, 83, Y, 280, pond=True)
    garden(b, 66, 71, 71, 83, Y, 290, pond=False)
    for x in range(46, 66):
        for z in (83,):
            put(b, (x, Y, z), 'minecraft:moss_block')
            if x % 4 == 1:
                leaves(b, (x, Y + 1, z), 'minecraft:flowering_azalea_leaves')
    npc('noble', (43, Y + 1, 66), 'west compound garden')
    npc('monk', (68, Y + 1, 74), 'bamboo garden pavilion')


def compound(b, x0, z0, x1, z1, gate_x, Y, salt):
    """A walled family compound: a low white wall with gold coping, a gate onto the axis, a
    gold-roofed house, and a garden with a pond and a tree."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                put(b, (x, Y + 1, z), 'minecraft:polished_andesite')
                fill(b, x, Y + 2, z, x, Y + 2, z, 'minecraft:calcite')
                slab(b, (x, Y + 3, z), 'minecraft:bamboo_mosaic_slab')
            else:
                put(b, (x, Y, z), 'minecraft:moss_block' if noise(x, Y, z, salt) < 0.3
                    else tex(UPPER_ST, x, Y, z, salt))
    gz = (z0 + z1) // 2
    air(b, gate_x, Y + 1, gz - 1, gate_x, Y + 3, gz)
    w = x1 - x0 - 4
    w -= (w + 1) % 2
    hx0 = x0 + 2
    r = ek_building(b, hx0, z0 + 2, w, 5, 'upper', 'gold', y0=Y, wall_h=4, tiers=1,
                    overhang=1, podium=1, door_side='south', salt=salt, porch=False)
    if salt == 260:
        ix0, iz0, ix1, iz1 = r['inside']
        air(b, ix0 + 1, r['floor'] + 1, iz0, ix0 + 1, r['floor'] + 2, iz0)
        loot_chest(b, (ix0, r['floor'] + 1, iz0), 'east', 'upper-ring west compound house')
    # garden strip with a pond and a tree
    pz = z1 - 2
    for x in range(x0 + 1, x1):
        put(b, (x, Y, pz), 'minecraft:moss_block')
        put(b, (x, Y, pz + 1), 'minecraft:moss_block')
    px = x0 + 2 if gate_x == x1 else x1 - 5
    for x in range(px, px + 4):           # 4 x 2 = 8 water cells (turtle ducks need >= 6)
        for z in (pz, pz + 1):
            put(b, (x, Y, z), 'minecraft:water', {'level': '0'})
            put(b, (x, Y - 1, z), 'minecraft:clay')
    tx = x1 - 2 if gate_x == x1 else x0 + 2
    tree(b, tx, Y, pz + 1, salt, kind='minecraft:cherry_log', leaf='minecraft:cherry_leaves', h=3)


def garden(b, x0, z0, x1, z1, Y, salt, pond):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(b, (x, Y, z), 'minecraft:moss_block')
    if pond:
        for x in range(x0 + 1, x1):
            for z in range(z0 + 4, z0 + 9):
                if ((x - (x0 + x1) / 2) / 2.2) ** 2 + ((z - (z0 + 6.5)) / 2.8) ** 2 < 1:
                    put(b, (x, Y, z), 'minecraft:water', {'level': '0'})
                    put(b, (x, Y - 1, z), 'minecraft:clay')
        tree(b, x0 + 2, Y, z0 + 1, salt, kind='minecraft:cherry_log',
             leaf='minecraft:cherry_leaves', h=4)
        tree(b, x1 - 1, Y, z1 - 2, salt + 1)
        stone_lantern(b, x1, Y, z0 + 6)
        for (x, z) in ((x0, z1), (x0 + 1, z1), (x0, z1 - 1)):
            bamboo(b, x, Y, z, 5 + int(noise(x, 0, z, salt) * 3))
    else:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if (x + 2 * z) % 3 == 0 and not (x0 + 1 <= x <= x0 + 3 and
                                                  z0 + 4 <= z <= z0 + 6):
                    bamboo(b, x, Y, z, 4 + int(noise(x, 0, z, salt) * 5))
        # a little garden pavilion
        px, pz = x0 + 1, z0 + 4
        for (x, z) in ((px, pz), (px + 2, pz), (px, pz + 2), (px + 2, pz + 2)):
            fill(b, x, Y + 1, z, x, Y + 3, z, 'minecraft:dark_oak_log', {'axis': 'y'})
        put(b, (px + 1, Y, pz + 1), 'minecraft:polished_andesite')
        hip_roof(b, px, pz, px + 2, pz + 2, Y + 4, 'gold', overhang=1,
                 finial='minecraft:gold_block')
        air(b, px + 1, Y + 1, pz, px + 1, Y + 3, pz + 2)
        air(b, px, Y + 1, pz + 1, px + 2, Y + 3, pz + 1)
        tree(b, x1, Y, z1, salt + 2, leaf='minecraft:flowering_azalea_leaves', h=3)


# ------------------------------------------------------------------- jigsaws and the farm ----

def farm_jigsaws(b):
    """Agrarian belt connectors on the west, south and east walls (not the gate side), at the
    template boundary in the stone apron at y=0; they become stone bricks once placed."""
    for (pos, orient) in (((0, 0, 56), 'west_up'), ((56, 0, S), 'south_up'),
                          ((S, 0, 56), 'east_up')):
        jigsaw(b, pos, orient, 'avatarbending:town_wall', 'avatarbending:town_farm_back',
               'avatarbending:earth_town_farm', 'minecraft:stone_bricks')


def town_farm():
    """One agrarian-belt strip: 25 wide x 12 deep. A dirt track along the wall side, crop plots
    in three kinds split by an irrigation channel, a raised path between plots, hay stacks and a
    composter. No houses. Its connector faces back toward the town wall at local z=0."""
    b = {}
    crops = ['minecraft:wheat', 'minecraft:carrots', 'minecraft:potatoes', 'minecraft:beetroots']
    for x in range(25):
        put(b, (x, 0, 0), 'minecraft:dirt_path')
        for z in range(1, 12):
            if z == 6:
                put(b, (x, 0, z), 'minecraft:water', {'level': '0'})
            elif x in (8, 16):
                put(b, (x, 0, z), 'minecraft:dirt_path')
            else:
                plot = (x // 8) + (0 if z < 6 else 1)
                kind = crops[plot % 4]
                age_max = 3 if kind == 'minecraft:beetroots' else 7
                put(b, (x, 0, z), 'minecraft:farmland', {'moisture': '7'})
                put(b, (x, 1, z), kind,
                    {'age': str(min(age_max, 3 + int(noise(x, 1, z, 80) * 5)))})
    for x in (8, 16):
        put(b, (x, 0, 6), 'minecraft:spruce_planks')   # plank footbridges over the channel
    put(b, (0, 1, 0), 'minecraft:composter', {'level': '3'})
    put(b, (24, 1, 0), 'minecraft:hay_block', {'axis': 'x'})
    put(b, (23, 1, 0), 'minecraft:hay_block', {'axis': 'x'})
    put(b, (24, 2, 0), 'minecraft:hay_block', {'axis': 'z'})
    put(b, (1, 1, 0), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})
    # a scarecrow in a straw hat: fence post, hay body, a carved pumpkin
    fill(b, 8, 1, 3, 8, 1, 3, 'minecraft:spruce_fence')
    put(b, (8, 2, 3), 'minecraft:hay_block', {'axis': 'y'})
    put(b, (8, 3, 3), 'minecraft:carved_pumpkin', {'facing': 'north'})
    jigsaw(b, (12, 0, 0), 'north_up', 'avatarbending:town_farm_back', 'minecraft:empty',
           'minecraft:empty', 'minecraft:dirt_path')
    return b


# ===================================================================================== main ==

def clear_air(b):
    """Explicit air over every open cell inside the footprint up to y 4, so terrain grass and
    flowers never poke through the streets."""
    for x in range(SIZE):
        for z in range(SIZE):
            for y in range(1, 5):
                if (x, y, z) not in b:
                    b[(x, y, z)] = ('minecraft:air', None, None)


def _spawn_ok(b, x, y, z):
    below = b.get((x, y - 1, z))
    if below is None or not is_solid(below[0]) or below[0] in ('minecraft:water',):
        return False
    for dy in (0, 1):
        v = b.get((x, y + dy, z))
        if v is not None and v[0] != 'minecraft:air':
            return False
    return True


def snap_spawns(b):
    """Move any spawn that landed on furniture or in a wall to the nearest free standing cell
    (same storey, within 4 blocks)."""
    for s in NPC_SPAWNS:
        x, y, z = s['pos']
        if _spawn_ok(b, x, y, z):
            continue
        best = None
        for r in range(1, 5):
            for dx in range(-r, r + 1):
                for dz in range(-r, r + 1):
                    for dy in (0, 1, -1):
                        if max(abs(dx), abs(dz)) == r and _spawn_ok(b, x + dx, y + dy, z + dz):
                            best = best or [x + dx, y + dy, z + dz]
            if best:
                break
        if best:
            s['pos'] = best


def check_spawns(b):
    bad = []
    for s in NPC_SPAWNS:
        x, y, z = s['pos']
        below = b.get((x, y - 1, z))
        ok = below is not None and is_solid(below[0])
        for dy in (0, 1):
            v = b.get((x, y + dy, z))
            if v is not None and v[0] != 'minecraft:air':
                ok = False
        if not ok:
            bad.append('npc spawn %s at %s: feet %s, below %s' % (
                s['role'], s['pos'], b.get((x, y, z), ('-',))[0], below and below[0]))
    return bad


def main():
    ek_parts.FLICK = True      # upturned eave corners with a visible flick
    b = {}
    ground(b)
    market(b)
    lower_ring(b)
    inner_wall(b)
    middle_ring(b)
    academy(b)
    upper_ring(b)
    curtain_wall(b)
    gatehouse(b)
    farm_jigsaws(b)
    clear_air(b)
    snap_spawns(b)
    problems = write_structure('walled_town', b)
    problems += write_structure('town_farm', town_farm())
    bad = check_spawns(b)
    for p in bad:
        print('    ' + p)
    out = os.path.join(ROOT, 'docs', 'superpowers', 'sdd', 'earth-world', 'npc_spawns',
                       'walled_town.json')
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, 'w') as fh:
        json.dump({'structure': 'avatarbending:earth/walled_town', 'spawns': NPC_SPAWNS}, fh,
                  indent=2)
        fh.write('\n')
    gates = [p for p, v in b.items() if v[0] == GATE]
    print('gate: %d blocks, x %d..%d y %d..%d z %d..%d' % (
        len(gates), min(p[0] for p in gates), max(p[0] for p in gates),
        min(p[1] for p in gates), max(p[1] for p in gates),
        min(p[2] for p in gates), max(p[2] for p in gates)))
    stones = [p for p, v in b.items() if v[0] == 'avatarbending:earth_awakening_stone']
    print('awakening stone:', stones)
    print('chests:', CHESTS)
    print('jigsaws:', [(p, v[1]['orientation']) for p, v in b.items() if v[0] == 'minecraft:jigsaw'])
    print('npc spawns: %d' % len(NPC_SPAWNS))
    # review sections
    write_structure('walled_town_north_wall', section(b, None, 8, 0, 0, 30, 24, 18),
                    out_dir=REVIEW, check_gates=False)
    write_structure('walled_town_gatehouse', section(b, None, 38, 0, 0, 72, 45, 24),
                    out_dir=REVIEW, check_gates=False)
    write_structure('walled_town_academy', section(b, None, 28, 0, 35, 53, 12, 56),
                    out_dir=REVIEW, check_gates=False)
    write_structure('walled_town_upper', section(b, None, 37, 0, 52, 74, 25, 86),
                    out_dir=REVIEW, check_gates=False)
    write_structure('walled_town_stable', section(b, None, 25, 0, 21, 45, 14, 34),
                    out_dir=REVIEW, check_gates=False)
    write_structure('walled_town_street', section(b, None, 13, 0, 20, 66, 20, 34),
                    out_dir=REVIEW, check_gates=False)
    raise SystemExit(1 if (problems or bad) else 0)


if __name__ == '__main__':
    main()
