"""The Hanging Temple (air spec section 5; the Western Air Temple, rare variant).

"Built on the underside of a cliff, so every building hangs upside down and the spires point
down. It is invisible to anyone passing above." The template carries its own cliff (ruling
R-HANGING): a rock wall with a great overhanging shelf, a meadow on top (the Meditation Circle
with its five finger columns), and three tiers of halls slung beneath the shelf, their green,
plain spires pointing at the canyon floor far below.

Layout (x = east, z = south / out from the cliff, y = up; GROUND = 6 is the canyon floor):

    shelf top   y96   meadow, Meditation Circle (five rock fingers, insignia at each tip)
    tier A      y80   Great Library, anointing hall (master seat, presiding master), Pai Sho hall
    tier B      y64   Zephyr Yard (+ racetrack loop), echo chamber, airball court
    tier C      y50   the landing gallery; the Mushroom Bridge to the basalt mushroom rock
    in the rock       Hall of Statues (15-tall Air Nun statues on 5-block daises), the sanctuary
                      (Avatar helix, master-only door), air ducts out to the east face
    cliff face        steps cut into the face connect the tiers

Ruling R-AW-ONEPIECE also applies here: one template, not the plan's two in a list_pool_element.
Deviation (labelled): the drop from the lowest hall to the canyon floor is ~45 blocks, not three
thousand feet; the flying-bison obstacle course is omitted (R-BISON).

    python build_scripts/air/generate_hanging_temple.py [--previews]
"""
import argparse
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from air_nbt import (ROCK, PATH, BEAM, FLOOR_WOOD, COLUMN, COLUMN_CAP, GREEN_SPIRE, BASALT, ROOT,
                     noise, tex, put, fill, fill_tex, stair, slab, chest, disc, cylinder_shell,
                     clear_cylinder, helix, painting, crop, cut_near_half, write, write_preview,
                     hull, write_tiles, assert_reachable, reachable)


# Local copies (from the summit script at 807051d5) so this build does not depend on it.
AIR = ('minecraft:air', None, None)
MASONRY = [('minecraft:calcite', 3), ('minecraft:polished_diorite', 2), ('minecraft:diorite', 1)]
ROBES = ['minecraft:orange_terracotta', 'minecraft:blue_terracotta',
         'minecraft:green_terracotta', 'minecraft:red_terracotta']


def avatar_statue(b, x, y, z, a, sash):
    """An Avatar statue for the sanctuary helix (spec 5): grey stone like the show's statues, 6
    tall and 3 wide, a nation-colour sash for the Avatar Cycle order, hands together in front,
    facing the room centre. Stands on the spiral ledge (y - 1)."""
    ox, oz = round(math.cos(a)), round(math.sin(a))      # outward (towards the wall)
    tx, tz = -oz, ox                                     # tangent
    stone = [('minecraft:polished_andesite', 3), ('minecraft:andesite', 1)]
    for s_ in (-1, 0, 1):                                # robe hem, 3 wide, two courses
        for dy in (0, 1):
            px, pz = x + s_ * tx, z + s_ * tz
            put(b, (px, y + dy, pz), tex(stone, px, y + dy, pz, 57))
    put(b, (x, y + 2, z), sash)                          # the sash: Avatar Cycle colour
    for s_ in (-1, 1):
        put(b, (x + s_ * tx, y + 2, z + s_ * tz), tex(stone, x, y + 2, z, 58))
        put(b, (x + s_ * tx, y + 3, z + s_ * tz), 'minecraft:polished_andesite_slab',
            {'type': 'top', 'waterlogged': 'false'})      # shoulders
    put(b, (x, y + 3, z), 'minecraft:polished_andesite')
    put(b, (x - ox, y + 2, z - oz), 'minecraft:andesite_wall',   # hands joined in front
        {'up': 'true', 'north': 'none', 'south': 'none', 'east': 'none', 'west': 'none',
         'waterlogged': 'false'})
    put(b, (x, y + 4, z), 'minecraft:smooth_stone')      # head
    put(b, (x, y + 5, z), 'minecraft:smooth_stone_slab', {'type': 'bottom', 'waterlogged': 'false'})
    put(b, (x + ox, y + 4, z + oz), 'minecraft:polished_andesite')   # hood / hair behind


def insignia_mosaic(b, cx, y, cz, r, ink='minecraft:light_blue_concrete', ground=None):
    """The Air Nomad insignia laid in the floor: three spiralling arms around a centre whorl."""
    ri = int(math.ceil(r))
    for x in range(cx - ri, cx + ri + 1):
        for z in range(cz - ri, cz + ri + 1):
            d = math.hypot(x - cx, z - cz)
            if d > r:
                continue
            a = math.atan2(z - cz, x - cx)
            phase = (a - d * 0.55) % (2 * math.pi / 3)
            arm = phase < 0.75 and d > 1.2
            if d < 1.0 or arm:
                put(b, (x, y, z), ink)
            elif ground is not None:
                put(b, (x, y, z), tex(ground, x, y, z, 99) if not isinstance(ground, str) else ground)
            if r - 0.9 < d <= r:
                put(b, (x, y, z), 'minecraft:orange_terracotta')


W, D, H = 100, 80, 104
GROUND = 6
TOP = 96                      # the meadow on the shelf
LOOT = 'avatarbending:chests/hanging_temple_adept'
TA, TB, TC = 80, 64, 50       # tier floors
FACE = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}
GREEN_TRIM = 'minecraft:warped_planks'
SPIRE_G = 'minecraft:weathered_cut_copper'       # spec 5: green and plain (teal-green roof tiles)
ROOF_FULL = 'minecraft:dark_prismarine'
ROOF_STAIR = 'minecraft:dark_prismarine_stairs'
ROOF_SLAB = 'minecraft:weathered_cut_copper_slab'
ROOF_LIP = 'minecraft:warped_stairs'
SPIRE_TIP = 'minecraft:gold_block'
HALL_WALL = [('minecraft:calcite', 4), ('minecraft:smooth_quartz', 3), ('minecraft:white_terracotta', 1)]
PILLAR = 'minecraft:orange_terracotta'
CLIFF = [('minecraft:stone', 5), ('minecraft:andesite', 4), ('minecraft:tuff', 2),
         ('minecraft:cobblestone', 1), ('minecraft:mossy_cobblestone', 1), ('minecraft:moss_block', 1)]
NUN_ROBE = [('minecraft:calcite', 6), ('minecraft:smooth_quartz', 2), ('minecraft:diorite', 1)]


def face_z(x, y):
    """z of the cliff face at (x, y): ~21, weathered in and out. Above the tiers it is recessed
    in broken bands (moss ledges, never further out than before, so every opening keeps its
    clearance); below tier C it slopes out into a rubble talus."""
    z = 20 + int(noise(x // 2, y // 3, 7, 201) * 3.5)
    if y >= 40:
        band = (y + 5 * ((x // 9) % 3)) % 13
        if band < 3 and noise(x // 5, y // 13, 4, 205) < 0.75:
            z -= 2 + (band == 1)                              # a recessed ledge
    else:
        z += int((40 - y) * 0.34)                             # talus
    return z


def shelf_edge(x):
    """How far south the overhang reaches at x: a prow, rounded at the ends."""
    t = (x - 50) / 42.0
    return int(round(72 - 14 * t * t + 2 * noise(x // 3, 1, 1, 203)))


def shelf_under(x, z):
    """The underside of the shelf: ~86, rough, thinning towards the lip."""
    lip = max(0, z - (shelf_edge(x) - 8))
    return 85 + int(noise(x, 0, z, 202) * 3) + lip


def x_cap(x):
    """The cliff slopes down at the template's east and west ends (no box walls)."""
    edge = min(x, W - 1 - x)
    return GROUND + 4 + 12.0 * edge


# ---- rock ------------------------------------------------------------------------------------

def rock_cliff(b):
    """The cliff mass behind the face, the shelf, and a narrow rubble-and-river floor (the rest
    of the canyon is a drop: the temple hangs over a gorge)."""
    gorge_floor(b)
    for x in range(W):
        cap = x_cap(x)
        for y in range(GROUND, TOP + 1):
            if y > cap:
                break
            fz = face_z(x, y)
            for z in range(0, fz + 1):
                ridge = ridge_y(z)
                if y > ridge:
                    continue
                if z <= 1 and y > 34 and (y // 7 + x // 10) % 3 == 0 and noise(x // 4, y // 7, 0, 233) < 0.8:
                    continue                                  # the back is terraced, not a flat wall
                skin = z >= fz - 4 or z <= 2 or y >= ridge - 3 or x <= 2 or x >= W - 3 \
                    or y <= GROUND + 2
                if skin:
                    put(b, (x, y, z), tex(CLIFF, x // 2, y // 2, z // 2, 214) if noise(x, y, z, 234) < 0.5
                        else tex(CLIFF, x, y, z, 214))
    # the meadow on the ridge and the shelf
    for x in range(W):
        cap = x_cap(x)
        for z in range(0, D):
            se = shelf_edge(x)
            if z > face_z(x, TOP) and z > se:
                continue
            if z <= face_z(x, TOP):
                top = min(int(ridge_y(z)), int(cap))
            else:
                top = min(TOP - max(0, z - (se - 3)), int(cap))
                if top < shelf_under(x, z) + 2:
                    continue
                for y in range(shelf_under(x, z), top):
                    put(b, (x, y, z), tex(CLIFF, x // 2, y // 2, z // 2, 215))
                    if y == shelf_under(x, z) and noise(x, y, z, 216) < 0.05:
                        for k in range(1, 2 + int(noise(x, 2, z, 217) * 3)):   # a few drips
                            put(b, (x, y - k, z), tex(ROCK, x, y - k, z, 218))
            if top < GROUND + 2:
                continue
            for y in range(top - 3, top):
                b.setdefault((x, y, z), (tex(ROCK, x, y, z, 219), None, None))
            put(b, (x, top, z), 'minecraft:grass_block', {'snowy': 'false'})
            n = noise(x, top, z, 220)
            if n < 0.10:
                put(b, (x, top + 1, z), 'minecraft:short_grass' if False else 'minecraft:grass')
            elif n < 0.13:
                put(b, (x, top + 1, z), 'minecraft:cornflower')
            elif n < 0.15:
                put(b, (x, top + 1, z), 'minecraft:oxeye_daisy')


def gorge_floor(b):
    """A rubble talus at the cliff foot, a river across it and a rock island round the Mushroom
    Rock; everywhere else the template simply stops (a gorge)."""
    def column(x, z, top, water_to=0):
        for y in range(max(0, top - 3), top + 1):
            put(b, (x, y, z), 'minecraft:gravel' if noise(x, y, z, 212) < 0.2 else tex(CLIFF, x, y, z, 210))
        for y in range(top + 1, water_to + 1):
            put(b, (x, y, z), 'minecraft:water', {'level': '0'})
    for x in range(W):
        for z in range(0, 46):
            fzb = face_z(x, 8)
            s = 8 - max(0, z - fzb) * 0.30 + (noise(x // 2, 0, z // 2, 211) - 0.5) * 2.4
            if z < fzb + 1:
                s = GROUND + 2
            river = 34 <= z <= 41 and 5 <= x <= W - 6
            if river:
                s = 3 + noise(x // 3, 0, z // 3, 236)
            s = int(s)
            if s < 1:
                continue
            column(x, z, s, 4 if river else 0)
            if not river and noise(x, 1, z, 212) > 0.97:
                put(b, (x, s + 1, z), 'minecraft:fern')
    for x in range(90, W):                                # a rubble spur running off the island
        for z in range(66, D):                            # to the template edge (keeps D = 80)
            top = int(GROUND - 1 - (z - 66) * 0.28 + noise(x, 0, z, 237))
            if top >= 1:
                column(x, z, top)
    cx, cz = 92, 52
    for x in range(cx - 16, W):
        for z in range(cz - 16, cz + 17):
            d = math.hypot(x - cx, z - cz)
            if d > 15.5:
                continue
            top = GROUND if d <= 12 else int(GROUND - (d - 12) * 1.2)
            put(b, (x, top - 1, z), tex(ROCK, x, 0, z, 210))
            column(x, z, top)
            if d <= 12 and noise(x, 1, z, 212) > 0.97:
                put(b, (x, top + 1, z), 'minecraft:fern')


def ridge_y(z):
    """The meadow behind the face: level to z = 3, then a short fall to the template's back edge
    (the rooms carved into the rock reach z = 2; they must stay under the ridge)."""
    return TOP - 4.0 * max(0, 3 - z)


def ridge_top(x):
    return TOP


def carve(b, x0, y0, z0, x1, y1, z1):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                b[(x, y, z)] = AIR


def solid_rock(b, x0, y0, z0, x1, y1, z1, salt=230):
    """Make a block of rock solid (around rooms carved into the cliff)."""
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                if (x, y, z) not in b and y < min(ridge_y(z), x_cap(x)):   # never above the ridge
                    b[(x, y, z)] = (tex(ROCK, x, y, z, salt), None, None)


# ---- inverted architecture ----------------------------------------------------------------

def down_spire(b, cx, cz, top, length, tip=True):
    """A thin one-wide green spire pointing down from y = top: a 3x3 collar, a plus, then a
    single column with a knob or two and a small gold tip (spec 5: green and plain)."""
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            put(b, (cx + dx, top, cz + dz), GREEN_TRIM if (dx and dz) else ROOF_FULL)
    for dx, dz in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        put(b, (cx + dx, top - 1, cz + dz), ROOF_FULL)
    for i in range(length):
        y = top - 2 - i
        put(b, (cx, y, cz), GREEN_TRIM if i in (length // 3, 2 * length // 3) else ROOF_FULL)
    if tip:
        put(b, (cx, top - 2 - length, cz), SPIRE_TIP)


def _eave_stair(b, pos, outward, lip=False):
    stair(b, pos, ROOF_LIP if lip else ROOF_STAIR, outward, half='top')


def inverted_roof(b, x0, z0, x1, z1, y, tiers=3, over=2, spire=10, spire_xs=None, flick=True):
    """An upside-down pagoda roof under a hall's floor (y = the first layer, right under the
    floor): the widest eave comes first (upside-down stairs, curved eaves with downturned corner
    flicks), slopes in going down, a trim band, then the next tier flares OUT again below it
    and steps in; the last tier tapers to a thin spire pointing down. Returns the lowest y."""
    layers = []
    inset = 0
    for _ in range(tiers):
        layers += [(inset, 'eave'), (inset + 1, 'slope'), (inset + 2, 'slope'), (inset + 3, 'band')]
        inset += 2 + (1 if (x1 - x0) >= 12 and (z1 - z0) >= 10 else 0)
    last = layers[-1][0] + 1
    while True:                                           # taper to the spire
        layers.append((last, 'slope'))
        last += 1
        if min(x1 - x0, z1 - z0) + 2 * (over - last) <= 3:
            break
    yy = y
    for idx, (ins, kind) in enumerate(layers):
        ax0, az0, ax1, az1 = x0 - over + ins, z0 - over + ins, x1 + over - ins, z1 + over - ins
        if ax1 - ax0 < 2 or az1 - az0 < 2:
            break
        for x in range(ax0, ax1 + 1):
            for z in range(az0, az1 + 1):
                ex, ez = x in (ax0, ax1), z in (az0, az1)
                if not (ex or ez):
                    put(b, (x, yy, z), ROOF_FULL)
                elif kind == 'band':
                    put(b, (x, yy, z), GREEN_TRIM)
                elif ex and ez:
                    put(b, (x, yy, z), GREEN_TRIM)
                elif z == az0:
                    _eave_stair(b, (x, yy, z), 'north', kind == 'eave')
                elif z == az1:
                    _eave_stair(b, (x, yy, z), 'south', kind == 'eave')
                elif x == ax0:
                    _eave_stair(b, (x, yy, z), 'west', kind == 'eave')
                else:
                    _eave_stair(b, (x, yy, z), 'east', kind == 'eave')
        if kind == 'eave' and flick:                      # corner flick: one further, one lower
            for (cx, cz, sx, sz) in ((ax0, az0, -1, -1), (ax1, az0, 1, -1), (ax0, az1, -1, 1),
                                     (ax1, az1, 1, 1)):
                _eave_stair(b, (cx + sx, yy, cz), 'west' if sx < 0 else 'east', True)
                _eave_stair(b, (cx, yy, cz + sz), 'north' if sz < 0 else 'south', True)
                put(b, (cx + sx, yy - 1, cz + sz), GREEN_TRIM)
        yy -= 1
    xs = spire_xs if spire_xs else [(x0 + x1) // 2]
    for sx in xs:
        down_spire(b, sx, (z0 + z1) // 2, yy, spire)
    return yy


ROOF_JOBS = []                # upright roofs, placed last (after the cliff shelf is known)
DARK_OAK = 'minecraft:dark_oak_planks'


def hanging_hall(b, x0, z0, x1, z1, floor, height=6, spire=14, windows=True, anchor=True,
                 tiers=3, over=2, spire_xs=None, skirt=3, roof=True, up=2, pil=4, ridge_gold=True):
    """An upside-down pagoda: walkable floor at `floor`, cream walls with orange pillars at the
    corners and every `pil` blocks, white walls, a thin teal band under the eaves,
    single windows with orange lintels; under the floor an inverted tiered green roof and
    a spire pointing down; on top a short upright hip roof (`up` levels; 0 = none); above, timber
    hangers to the shelf."""
    def is_pier(x, z):
        return (x in (x0, x1) and z in (z0, z1)) or (x in (x0, x1) and (z - z0) % pil == 0) or \
            (z in (z0, z1) and (x - x0) % pil == 0)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(b, (x, floor, z), tex(FLOOR_WOOD, x, floor, z, 240))
            edge = x in (x0, x1) or z in (z0, z1)
            for y in range(floor + 1, floor + height + 1):
                if not edge:
                    b[(x, y, z)] = AIR
                elif is_pier(x, z):
                    b[(x, y, z)] = (PILLAR if y < floor + height else COLUMN_CAP, None, None)
                elif y == floor + height:
                    b[(x, y, z)] = (GREEN_TRIM, None, None)                    # thin teal band under the eaves
                else:
                    b[(x, y, z)] = (tex(HALL_WALL, x, y, z, 241), None, None)
            b[(x, floor + height + 1, z)] = (BEAM, {'axis': 'x'}, None) if edge else \
                (DARK_OAK, None, None)
    if windows:
        side = [(x, z, 'north' if z == z0 else 'south') for z in (z0, z1)
                for x in range(x0 + 1, x1) if (x - x0) % pil == pil // 2 and x < x1 - 1]
        side += [(x, z, 'west' if x == x0 else 'east') for x in (x0, x1)
                 for z in range(z0 + 1, z1) if (z - z0) % pil == pil // 2 and z < z1 - 1]
        for i, (x, z, face) in enumerate(side):
            if (x // pil + z // pil) % 2:                    # only every other bay gets a window
                continue
            for y in (floor + 3, floor + 4):
                b[(x, y, z)] = AIR
            b[(x, floor + 5, z)] = (PILLAR, None, None)                   # thin orange lintel
    for x in range(x0, x1 + 1):                            # white skirt under the floor, orange piers
        for z in range(z0, z1 + 1):
            if not (x in (x0, x1) or z in (z0, z1)):
                continue
            corner = x in (x0, x1) and z in (z0, z1)
            pier = is_pier(x, z)
            for k in range(1, skirt + 1):
                b[(x, floor - k, z)] = (PILLAR, None, None) if pier else \
                    ('minecraft:dark_oak_planks', None, None) if k == 1 else \
                    (tex(HALL_WALL, x, floor - k, z, 243), None, None)
    for x in range(x0 - 1, x1 + 2):                        # thin dark cap eave round the top
        for z in range(z0 - 1, z1 + 2):
            if x in (x0 - 1, x1 + 1) or z in (z0 - 1, z1 + 1):
                if (x, floor + height + 1, z) not in b:
                    slab(b, (x, floor + height + 1, z), 'minecraft:dark_oak_slab', 'top')
    if up:
        ROOF_JOBS.append((x0, z0, x1, z1, floor + height + 2, up, floor, ridge_gold))
    if roof:
        inverted_roof(b, x0, z0, x1, z1, floor - 1 - skirt, tiers=tiers, over=over, spire=spire,
                      spire_xs=spire_xs)
    if anchor:                                            # timber hangers up into the shelf
        for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
            y = floor + height + 2
            while y < H and (x, y, z) not in b:
                put(b, (x, y, z), BEAM, {'axis': 'y'})
                y += 1


def _stair_up(b, put_, pos, facing, lip=False):
    put_(pos, (ROOF_LIP if lip else ROOF_STAIR,
               {'facing': facing, 'half': 'bottom', 'shape': 'straight', 'waterlogged': 'false'}, None))


def upright_roof(b, x0, z0, x1, z1, y0, levels, over=2, override=False, gold=True, step=1):
    """A short upright hip roof (the Western Air Temple's teal pagoda roof) over a hall: y0 is the
    first layer (just above the cap beam). Each level steps in `step` blocks and up one (a stair ring), the lowest ring is a warped lip that overhangs by `over` and flicks up
    at the corners, and a ridge line of weathered copper with gold ends crowns the top. A hall too
    small for the levels ends in a gold finial instead. Returns the highest y used."""
    def put_(pos, v):
        if override or pos not in b:
            b[pos] = v

    top = y0
    k = 0
    while True:
        ax0, az0, ax1, az1 = x0 - over + step * k, z0 - over + step * k, x1 + over - step * k, z1 + over - step * k
        if k >= levels or ax1 - ax0 < 2 or az1 - az0 < 2:
            break
        y = y0 + k
        for x in range(ax0, ax1 + 1):
            for z in range(az0, az1 + 1):
                ex, ez = x in (ax0, ax1), z in (az0, az1)
                if not (ex or ez):
                    put_((x, y, z), (ROOF_FULL, None, None))
                elif ex and ez:
                    put_((x, y, z), (GREEN_TRIM if k == 0 else ROOF_FULL, None, None))
                elif z == az0:
                    _stair_up(b, put_, (x, y, z), 'north', k == 0)
                elif z == az1:
                    _stair_up(b, put_, (x, y, z), 'south', k == 0)
                elif x == ax0:
                    _stair_up(b, put_, (x, y, z), 'west', k == 0)
                else:
                    _stair_up(b, put_, (x, y, z), 'east', k == 0)
        if k == 0:                                        # corner flicks: out one more, up one
            for (cx, cz, sx, sz) in ((ax0, az0, -1, -1), (ax1, az0, 1, -1), (ax0, az1, -1, 1),
                                     (ax1, az1, 1, 1)):
                _stair_up(b, put_, (cx + sx, y, cz), 'west' if sx < 0 else 'east', True)
                _stair_up(b, put_, (cx, y, cz + sz), 'north' if sz < 0 else 'south', True)
                put_((cx + sx, y + 1, cz + sz), (GREEN_TRIM, None, None))
                put_((cx + sx, y, cz + sz), (GREEN_TRIM, None, None))
        top = y
        k += 1
    ax0, az0, ax1, az1 = x0 - over + step * k, z0 - over + step * k, x1 + over - step * k, z1 + over - step * k
    y = y0 + k
    if ax1 - ax0 >= 0 and az1 - az0 >= 0:                 # the crest
        if ax1 - ax0 >= az1 - az0:
            zc = (az0 + az1) // 2
            line = [(x, zc) for x in range(ax0, ax1 + 1)]
        else:
            xc = (ax0 + ax1) // 2
            line = [(xc, z) for z in range(az0, az1 + 1)]
        for i, (x, z) in enumerate(line):
            end = i in (0, len(line) - 1)
            put_((x, y, z), (SPIRE_TIP if (end and gold) else SPIRE_G, None, None))
        if len(line) == 1 and gold:
            put_((line[0][0], y + 1, line[0][1]), (SPIRE_TIP, None, None))
            y += 1
        top = y
    return top


def apply_roofs(b):
    """Place every upright roof. Tier-A halls sit right under the shelf, so the rock above and in
    front of them is cut back into a notch whose ceiling stays two blocks under the meadow: the
    roof never has open sky above it (the checks assert it)."""
    natural = {n for n, _ in CLIFF} | {n for n, _ in ROCK}
    for (x0, z0, x1, z1, y0, levels, floor, gold) in ROOF_JOBS:
        peak = y0 + levels + 1
        for x in range(x0 - 4, x1 + 5):
            for z in range(z0 - 4, D):
                if z <= face_z(x, TOP) - (0 if floor >= TA - 2 else 4):
                    continue
                if floor >= TA - 2:           # under the shelf: open a slot the roof can be seen through
                    top = TOP - max(0, z - (shelf_edge(x) - 3))
                    ceil = min(peak + 1 - (noise(x, 3, z, 260) < 0.35), top - 3)   # a ragged vault
                    lo = TA + 1
                elif z > z1 + 3 or not (x0 - 3 <= x <= x1 + 3):
                    continue
                else:                          # on a ledge: cut the roof's own seat
                    ceil, lo = peak + 1, y0
                for y in range(lo, ceil + 1):
                    v = b.get((x, y, z))
                    if v and v[0] in natural:
                        b[(x, y, z)] = AIR
        upright_roof(b, x0, z0, x1, z1, y0, levels, override=True, gold=gold)


def opening(b, cells, floor, tall=3):
    for (x, z) in cells:
        for y in range(floor + 1, floor + 1 + tall):
            b[(x, y, z)] = AIR


def walkway(b, x0, z0, x1, z1, y, rails=True):
    """Plank walkway with fence rails along its long sides."""
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            put(b, (x, y, z), 'minecraft:spruce_planks')
            for a in (1, 2, 3):
                b[(x, y + a, z)] = AIR
    if rails:
        along_x = abs(x1 - x0) >= abs(z1 - z0)
        if along_x:
            for x in range(min(x0, x1), max(x0, x1) + 1):
                for z in (min(z0, z1) - 1, max(z0, z1) + 1):
                    put(b, (x, y, z), 'minecraft:spruce_planks')
                    put(b, (x, y + 1, z), 'minecraft:spruce_fence',
                        {'east': 'true', 'west': 'true', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
        else:
            for z in range(min(z0, z1), max(z0, z1) + 1):
                for x in (min(x0, x1) - 1, max(x0, x1) + 1):
                    put(b, (x, y, z), 'minecraft:spruce_planks')
                    put(b, (x, y + 1, z), 'minecraft:spruce_fence',
                        {'north': 'true', 'south': 'true', 'east': 'false', 'west': 'false', 'waterlogged': 'false'})


def chains_up(b, x, y0, z):
    y = y0
    while y < H and (x, y, z) not in b:
        put(b, (x, y, z), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
        y += 1


def rim_posts(b, x0, z0, x1, z1, f, every=6):
    """Orange posts and a dark rail round an open court so its edge reads as a pavilion."""
    for x in range(x0, x1 + 1):
        for z in (z0, z1):
            if (x - x0) % every == 0 or x == x1:
                for y in (f + 1, f + 2):
                    if (x, y, z) not in b or b[(x, y, z)][0] == 'minecraft:air':
                        put(b, (x, y, z), PILLAR)
                put(b, (x, f + 3, z), COLUMN_CAP) if (x, f + 3, z) not in b or \
                    b[(x, f + 3, z)][0] == 'minecraft:air' else None
    for z in range(z0, z1 + 1):
        for x in (x0, x1):
            if (z - z0) % every == 0 or z == z1:
                for y in (f + 1, f + 2):
                    if (x, y, z) not in b or b[(x, y, z)][0] == 'minecraft:air':
                        put(b, (x, y, z), PILLAR)
                put(b, (x, f + 3, z), COLUMN_CAP) if (x, f + 3, z) not in b or \
                    b[(x, f + 3, z)][0] == 'minecraft:air' else None


# ---- tier A: library, anointing hall, Pai Sho hall -------------------------------------------

def great_library(b, ents):
    """Spec 5: 'centuries of Air Nomad teachings, some texts predating paper, carved into clay or
    inked on bamboo' -- clay tablets (terracotta), bamboo scrolls, bookshelves; Adept loot. Its
    door answers to any airbender (R-DOORS: the bridge/duct routes reach it from inside)."""
    x0, z0, x1, z1, f = 12, 25, 34, 43, TA
    hanging_hall(b, x0, z0, x1, z1, f, height=7, spire=18, tiers=3, up=4)
    for z in range(z0 + 2, z1 - 1, 3):                    # stacks: shelves, clay, bamboo
        for x in range(x0 + 3, x0 + 9):
            for y in range(f + 1, f + 4):
                kind = (x + z) % 3
                put(b, (x, y, z), 'minecraft:bookshelf' if kind == 0 else
                    ('minecraft:terracotta' if kind == 1 else 'minecraft:bamboo_block'),
                    {'axis': 'x'} if kind == 2 else None)
        for x in range(x1 - 8, x1 - 2):
            for y in range(f + 1, f + 4):
                kind = (x + z + 1) % 3
                put(b, (x, y, z), 'minecraft:bookshelf' if kind == 0 else
                    ('minecraft:terracotta' if kind == 1 else 'minecraft:bamboo_block'),
                    {'axis': 'x'} if kind == 2 else None)
    for z in range(z0 + 1, z1):                           # the central reading aisle
        put(b, ((x0 + x1) // 2, f + 1, z), 'minecraft:orange_carpet')
    for z in (z0 + 5, z1 - 5):
        put(b, ((x0 + x1) // 2 - 1, f + 1, z), 'minecraft:lectern', {'facing': 'east', 'has_book': 'false', 'powered': 'false'})
    chest(b, (x0 + 1, f + 1, z0 + 1), 'south', LOOT)
    chest(b, (x1 - 1, f + 1, z1 - 1), 'north', LOOT)
    chest(b, (x1 - 1, f + 1, z0 + 1), 'south', LOOT)
    for z in range(z0 + 3, z1, 6):
        put(b, ((x0 + x1) // 2, f + 6, z), 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
    ents.append(painting(x1 - 1, f + 4, z0 + 9, 'west', 'avatarbending:flying_bison'))
    ents.append(painting(x0 + 1, f + 4, z0 + 13, 'east', 'avatarbending:flying_bison'))
    # door from the cliff tunnel (north face), an airbending door with bellows
    xd = (x0 + x1) // 2
    for x in (xd - 1, xd, xd + 1):
        for y in range(f + 1, f + 4):
            put(b, (x, y, z0), 'avatarbending:air_door', {'facing': 'north', 'open': 'false'})
    put(b, (xd, f + 4, z0), 'avatarbending:air_door_lock', {'facing': 'north', 'master_only': 'false'})
    for x in (xd - 3, xd + 3):
        for y in (f + 1, f + 2):
            put(b, (x, y, z0), 'avatarbending:air_door_bellows', {'facing': 'north'})
    opening(b, [(x1, (z0 + z1) // 2), (x1, (z0 + z1) // 2 + 1)], f)   # east, to the anointing hall


def anointing_hall(b, ents):
    """Spec 4 stage 3: a hall hung with Air Nomad banners and filled with burning incense, wind
    chimes for the bent smoke to ring; the presiding master's dais and the master seat
    (R-SEATSITE: the Hanging Temple is the master trial site)."""
    x0, z0, x1, z1, f = 40, 25, 60, 43, TA
    hanging_hall(b, x0, z0, x1, z1, f, height=8, spire=22, tiers=3, up=3)
    zc = (z0 + z1) // 2
    for x in range(x0 + 1, x1 - 3):                       # the aisle
        put(b, (x, f + 1, zc), 'minecraft:yellow_carpet')
        put(b, (x, f + 1, zc + 1), 'minecraft:orange_carpet')
    fill(b, x1 - 4, f + 1, zc - 3, x1 - 1, f + 1, zc + 4, 'minecraft:smooth_stone')   # the dais
    put(b, (x1 - 2, f + 2, zc + 1), 'avatarbending:presiding_master', {'facing': 'west'})
    put(b, (x1 - 2, f + 2, zc - 2), 'avatarbending:master_seat', {'facing': 'west'})
    for x in (x0 + 3, x0 + 8, x0 + 13):
        put(b, (x, f + 1, z0 + 1), 'avatarbending:air_nomad_banner', {'facing': 'south'})
        put(b, (x, f + 1, z1 - 1), 'avatarbending:air_nomad_banner', {'facing': 'north'})
    for (x, z) in ((x0 + 3, zc - 4), (x0 + 3, zc + 5), (x0 + 10, zc - 4), (x0 + 10, zc + 5),
                   (x1 - 6, zc - 4), (x1 - 6, zc + 5)):
        put(b, (x, f + 1, z), 'avatarbending:incense_burner', {'lit': 'true'})
    for x in (x0 + 5, x0 + 10, x0 + 15):
        put(b, (x, f + 7, zc), 'avatarbending:wind_chimes')
    opening(b, [(x0, zc), (x0, zc + 1)], f)               # from the library
    opening(b, [(x1, zc), (x1, zc + 1)], f)               # to the Pai Sho hall
    ents.append(painting(x0 + 9, f + 5, z0 + 1, 'south', 'avatarbending:flying_bison'))
    walkway(b, 35, zc, 39, zc + 1, f, rails=True)


def pai_sho_hall(b):
    """Spec 5: 'giant Pai Sho table' -- a round board inlaid in the floor: red and white gardens
    split by the centre lines, a gold centre."""
    x0, z0, x1, z1, f = 66, 25, 86, 43, TA
    hanging_hall(b, x0, z0, x1, z1, f, height=6, spire=16, tiers=2, up=4, pil=3)
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    for x in range(cx - 7, cx + 8):
        for z in range(cz - 7, cz + 8):
            if math.hypot(x - cx, z - cz) > 7.5:
                continue
            dx, dz = x - cx, z - cz
            if dx == 0 and dz == 0:
                name = 'minecraft:gold_block'
            elif dx == 0 or dz == 0:
                name = 'minecraft:black_wool'
            else:
                name = 'minecraft:red_wool' if dx * dz > 0 else 'minecraft:white_wool'
            put(b, (x, f, z), name)
    opening(b, [(x0, cz), (x0, cz + 1)], f)
    walkway(b, 61, cz, 65, cz + 1, f, rails=True)
    opening(b, [(cx, z1), (cx + 1, z1)], f)               # south: the stair down to tier B


# ---- tier B: Zephyr Yard, racetrack, echo chamber, airball court -----------------------------

def zephyr_yard(b):
    """Spec 5: 'a courtyard of airbending training contraptions under the cliffside, exposed to
    the currents ... a constant droning low hum' -- training and Spiritual-awareness recovery."""
    x0, z0, x1, z1, f = 30, 46, 52, 60, TB
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(b, (x, f, z), 'minecraft:spruce_planks')
            for a in range(1, 6):
                b[(x, f + a, z)] = AIR
    inverted_roof(b, x0, z0, x1, z1, f - 1, tiers=2, over=1, spire=11)
    rim_posts(b, x0, z0, x1, z1, f)
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        chains_up(b, x, f + 1, z)
    for x in range(x0 + 3, x1 - 1, 4):                    # vanes on posts: the humming contraptions
        for z in range(z0 + 3, z1 - 1, 5):
            fill(b, x, f + 1, z, x, f + 2, z, 'minecraft:spruce_fence')
            put(b, (x, f + 3, z), 'minecraft:spruce_trapdoor',
                {'facing': 'north', 'half': 'top', 'open': 'true', 'powered': 'false', 'waterlogged': 'false'})
    for (x, z) in ((x0 + 6, z0 + 8), (x0 + 14, z0 + 8), (x0 + 10, z1 - 2)):
        put(b, (x, f + 2, z), 'avatarbending:air_ambience', {'ambience': 'zephyr_hum'})
    for x in (x0 + 4, x0 + 7, x0 + 10, x0 + 13):
        put(b, (x, f + 1, z0 + 1), 'avatarbending:meditation_mat', {'zephyr': 'true'})


def racetrack(b):
    """R-TIER9: the Western temple's racetrack, a two-wide loop one block above the Zephyr Yard.
    Start and finish on the west side; three gates passed in order."""
    y = TB + 2
    x0, z0, x1, z1 = 26, 42, 56, 64
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x <= x0 + 1 or x >= x1 - 1 or z <= z0 + 1 or z >= z1 - 1:
                put(b, (x, y, z), 'minecraft:spruce_planks')
                for a in (1, 2, 3):
                    b[(x, y + a, z)] = AIR
    for (x, z) in [(x0, zz) for zz in range(z0, z1 + 1, 6)] + [(x1, zz) for zz in range(z0, z1 + 1, 6)]:
        chains_up(b, x, y + 1, z)
    put(b, (x0 + 1, y + 1, z0 + 9), 'avatarbending:trial_mat', {'kind': 'racetrack', 'role': 'start'})
    put(b, (x0 + 1, y + 1, z0 + 14), 'avatarbending:trial_mat', {'kind': 'racetrack', 'role': 'finish'})
    for i, (x, z) in enumerate(((x0 + 1, z0 + 1), (x1 - 1, z0 + 1), (x1 - 1, z1 - 1))):
        put(b, (x, y + 1, z), 'avatarbending:trial_checkpoint', {'marker': 'track_gate', 'index': str(i)})
    for k in range(2):                                    # two steps down into the yard
        stair(b, (x0 + 2 + k, y - 1 - k, z0 + 11), 'minecraft:spruce_stairs', 'west')


def echo_chamber(b, cx=40, cz=11, R=5):
    """Spec 5: 'an all-day echo chamber' -- a tall bare round shaft carved into the rock beside
    the Hall of Statues, its pale walls ringed with orange piers."""
    f = TB
    top = f + 20
    solid_rock(b, cx - R - 2, f - 2, cz - R - 2, cx + R + 2, top + 2, cz + R + 2, salt=260)
    disc(b, cx, f, cz, R, PATH, salt=261)
    cylinder_shell(b, cx, cz, f + 1, top, R, MASONRY, salt=262)
    clear_cylinder(b, cx, cz, f + 1, top - 1, R)
    disc(b, cx, top, cz, R, 'minecraft:dark_oak_planks')
    for k in range(6):
        a = k * math.pi / 3
        x, z = cx + round(R * math.cos(a)), cz + round(R * math.sin(a))
        for y in range(f + 1, top):
            put(b, (x, y, z), COLUMN)
    put(b, (cx, top - 1, cz), 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
    carve(b, cx + R, f + 1, cz, 51, f + 3, cz + 1)          # the tunnel into the Hall of Statues
    for x in range(cx + R, 52):
        for z in (cz, cz + 1):
            put(b, (x, f, z), 'minecraft:stone_bricks')


def airball_court(b):
    """Spec 8 at the Hanging Temple (the Eastern-Western airball rivalry). Goal at the east end
    facing west: the ball's home is goal + 10 west + 2 up (AirballGoalBlock.homeOf)."""
    x0, z0, x1, z1, f = 60, 46, 84, 60, TB
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(b, (x, f, z), 'minecraft:dark_oak_planks')
            for a in range(1, 9):
                b[(x, f + a, z)] = AIR
    inverted_roof(b, x0, z0, x1, z1, f - 1, tiers=2, over=1, spire=9, flick=False)
    goal = (x1, f + 5, (z0 + z1) // 2)
    home = (goal[0] - 10, goal[1] + 2, goal[2])
    poles = 0
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            if abs(x - home[0]) <= 1 and abs(z - home[2]) <= 1:
                continue
            if abs(x - goal[0]) <= 2 and abs(z - goal[2]) <= 2:
                continue
            if noise(x, 0, z, 271) < 0.32:
                hgt = 5 + int(noise(x, 1, z, 272) * 3)
                fill(b, x, f + 1, z, x, f + hgt, z, 'minecraft:stripped_spruce_log', {'axis': 'y'})
                poles += 1
    fill(b, goal[0], f + 1, goal[2], goal[0], goal[1] - 1, goal[2], 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    put(b, goal, 'avatarbending:airball_goal', {'facing': 'west'})
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        chains_up(b, x, f + 1, z)
    for x in range(x0, x1 + 1):                            # rails
        for z in (z0 - 1, z1 + 1):
            put(b, (x, f, z), 'minecraft:dark_oak_planks')
            put(b, (x, f + 1, z), 'minecraft:spruce_fence',
                {'east': 'true', 'west': 'true', 'north': 'false', 'south': 'false', 'waterlogged': 'false'})
    walkway(b, 57, 52, 59, 53, f, rails=True)              # from the racetrack side
    return poles, home


# ---- tier C and the cliff ---------------------------------------------------------------------

def landing_gallery(b):
    """Tier C: a long gallery hung on the cliff face, where the Mushroom Bridge arrives and the
    cliff steps begin, split into four pavilions of different width and height, each with its own
    inverted and upright roof, joined by low covered links that sit back from the pavilion fronts.
    Dormitory cells open off it into the rock."""
    x0, x1, z0, z1, f = 30, 88, 22, 28, TC
    bays = ((30, 43, 5, 8), (47, 60, 7, 11), (64, 75, 6, 9), (79, 88, 5, 7))   # x0, x1, height, spire
    for (bx0, bx1, h, sp) in bays:
        hanging_hall(b, bx0, z0, bx1, z1, f, height=h, spire=sp, windows=True, anchor=False, tiers=2,
                     up=4 if bx1 - bx0 >= 12 else 3, pil=3 if h == 6 else 4)
    for (a, c) in zip(bays, bays[1:]):                     # links: floor, rail and a low canopy
        gx0, gx1 = a[1] + 1, c[0] - 1
        for x in range(gx0, gx1 + 1):
            for z in range(z0, z1 + 1):
                put(b, (x, f, z), tex(FLOOR_WOOD, x, f, z, 240))
                for y in range(f + 1, f + 5):
                    b.pop((x, y, z), None)
            put(b, (x, f + 1, z1), 'minecraft:dark_oak_fence',
                {'north': 'false', 'south': 'false', 'east': 'true', 'west': 'true',
                 'waterlogged': 'false'})
            for z in range(z0, z1 + 1):
                slab(b, (x, f + 4, z), 'minecraft:dark_oak_slab', 'bottom')
        opening(b, [(a[1], 24), (a[1], 25)], f)
        opening(b, [(c[0], 24), (c[0], 25)], f)
        for y in range(f + 1, f + 4):                      # the link's two front posts
            for x in (gx0, gx1):
                put(b, (x, y, z1), PILLAR)
    for (rx0, rx1, sp) in ((bays[0][0] + 2, bays[0][1] - 2, 7), (bays[1][0] + 2, bays[1][1] - 2, 9),
                           (bays[2][0] + 2, bays[2][1] - 2, 8), (bays[3][0] + 1, bays[3][1] - 1, 6)):
        inverted_roof(b, rx0, z0, rx1, z1, f - 4, tiers=2, over=2, spire=sp)
    for xp in (49, 50, 68, 69):                            # orange pier pairs step out one block
        for y in range(f - 3, f + 6):
            b.setdefault((xp, y, z1 + 1), (PILLAR, None, None))
        b.setdefault((xp, f + 6, z1 + 1), ('minecraft:dark_oak_planks', None, None))
        b.setdefault((xp, f + 7, z1 + 1), ('minecraft:dark_oak_slab',
                                           {'type': 'bottom', 'waterlogged': 'false'}, None))
        b.setdefault((xp, f + 6, z1), ('minecraft:dark_oak_planks', None, None))
    for x in range(x0 + 4, x1 - 2, 6):                     # cells cut into the rock behind
        carve(b, x - 1, f + 1, z0 - 4, x + 1, f + 3, z0)
        put(b, (x - 1, f + 1, z0 - 3), 'minecraft:white_carpet')
        put(b, (x, f + 1, z0 - 3), 'minecraft:white_carpet')
        put(b, (x + 1, f + 1, z0 - 4), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
        for xx in (x - 1, x, x + 1):
            put(b, (xx, f, z0 - 4), 'minecraft:spruce_planks')
            for zz in range(z0 - 4, z0):
                put(b, (xx, f, zz), 'minecraft:spruce_planks')
    opening(b, [(x1, 25), (x1, 26)], f)                    # east: to the Mushroom Bridge
    opening(b, [(x0, 24), (x0, 25)], f)                    # west: to the walkway and the cliff steps
    for x in range(x0 + 3, x1 - 2, 8):
        put(b, (x, f + 5, z1 - 1), 'avatarbending:wind_chimes')


def mushroom_rock_and_bridge(b):
    """Spec 5: 'Mushroom Bridge -- a later makeshift bridge near a grey basalt rock with a dome on
    top that looks like a mushroom from a distance. One person wide. This is the canon
    non-airbender entrance.' A path spirals up the basalt stalk from the canyon floor; a one-wide
    plank bridge crosses from the cap to the landing gallery."""
    cx, cz = 92, 52
    for y in range(GROUND, TC - 6):                        # the stalk: slender, slightly waisted
        t = (y - GROUND) / float(TC - 6 - GROUND)
        r = 2.6 + 1.4 * (1 - t) ** 2 + 0.5 * noise(0, y // 4, 0, 281)
        disc(b, cx, y, cz, r, BASALT, salt=282)
    for k, r in enumerate((4.5, 7.5, 8.0, 7.5, 6.5, 5.0, 3.0)):   # the dome cap
        disc(b, cx, TC - 6 + k, cz, r, [('minecraft:smooth_basalt', 3), ('minecraft:tuff', 1)], salt=283)
    # the path up the stalk: basalt steps hugging it, one step per cell, a full turn per 16 rise
    ring = []
    for i in range(400):
        a = 2 * math.pi * i / 40.0
        cell = (cx + int(round(4.6 * math.cos(a))), cz + int(round(4.6 * math.sin(a))))
        if not ring or ring[-1] != cell:
            ring.append(cell)
    y = GROUND + 1
    for (x, z) in ring:
        if y > TC:
            break
        put(b, (x, y - 1, z), 'minecraft:polished_basalt', {'axis': 'y'})
        slab(b, (x, y, z), 'minecraft:polished_blackstone_slab', 'bottom')
        for a in (1, 2, 3):
            b[(x, y + a, z)] = AIR
        y += 1
    # landing on the cap's west side, bridge west to the gallery (one wide)
    yb = TC
    for x in range(86, 93):
        put(b, (x, yb, 26), 'minecraft:spruce_planks')
        for a in (1, 2, 3):
            b[(x, yb + a, 26)] = AIR
    for z in range(26, cz - 5):
        put(b, (86, yb, z), 'minecraft:spruce_planks')
        for a in (1, 2, 3):
            b[(86, yb + a, z)] = AIR
    for z in range(cz - 6, cz - 2):
        put(b, (86, yb, z), 'minecraft:spruce_planks')
    for x in range(86, cx - 2):
        put(b, (x, yb, cz - 3), 'minecraft:spruce_planks')
    for (x, z) in ((86, 30), (86, 36), (86, 42)):          # rope posts
        put(b, (x - 1, yb + 1, z), 'minecraft:spruce_fence',
            {'north': 'false', 'south': 'false', 'east': 'false', 'west': 'false', 'waterlogged': 'false'})
    # stair from the canyon floor: where the spiral meets the ground
    return (cx + 5, GROUND + 1, cz)


def cliff_steps(b):
    """Spec 5: 'steps cut into the cliff face connect the tiers' -- flights carved into the face,
    tier C -> tier B -> tier A, each switchback in its own notch."""
    def flight(x_start, z, y_from, y_to, step_x):
        x = x_start
        y = y_from
        while y < y_to:
            x += step_x
            y += 1
            stair(b, (x, y, z), 'minecraft:stone_brick_stairs', 'east' if step_x > 0 else 'west')
            for zz in (z, z + 1):
                if zz != z:
                    stair(b, (x, y, zz), 'minecraft:stone_brick_stairs', 'east' if step_x > 0 else 'west')
                for a in (1, 2, 3):
                    b[(x, y + a, zz)] = AIR
                for fy in range(y - 4, y):
                    b.setdefault((x, fy, zz), (tex(ROCK, x, fy, zz, 290), None, None))
            for fy in range(y + 4, y + 6):
                b.setdefault((x, fy, z - 1), (tex(ROCK, x, fy, z - 1, 291), None, None))
        return x
    # tier C gallery west end (x 30, z 22..28, y TC) -> up to tier B (y TB) going west
    walkway(b, 26, 24, 29, 25, TC, rails=False)
    xe = flight(26, 24, TC, TB, -1)                        # ends at x = 12
    walkway(b, 9, 24, xe, 25, TB, rails=False)
    walkway(b, xe - 2, 26, xe - 1, 44, TB, rails=True)    # out under the shelf
    walkway(b, xe - 2, 44, 27, 45, TB, rails=True)        # east to the racetrack's west side
    # tier B -> tier A: steps cut into the face, east from the statue gallery to the Pai Sho hall
    for x in range(64, 68):
        for z in range(21, 27):
            put(b, (x, TB, z), 'minecraft:stone_bricks')
            for a in (1, 2, 3):
                b[(x, TB + a, z)] = AIR
    x2 = flight(67, 21, TB, TA, 1)                         # ends at x = 83
    for x in range(x2, x2 + 2):
        for z in range(21, 25):
            put(b, (x, TA, z), 'minecraft:stone_bricks')
            for a in (1, 2, 3):
                b[(x, TA + a, z)] = AIR
    opening(b, [(x2, 25), (x2 + 1, 25)], TA)             # into the Pai Sho hall's north wall
    return xe, x2


def hall_of_statues(b, ents):
    """Spec 5: 'stone statues of Air Nuns (and some monks and Air Nomad Avatars), each about 15
    blocks tall on a 5-block dais, near the cliffside tunnels' -- a hall carved into the rock with
    a gallery open to the face at tier B."""
    x0, x1, z0, z1, f = 52, 76, 4, 19, TB
    carve(b, x0, f + 1, z0, x1, f + 26, z1)
    solid_rock(b, x0 - 2, f - 2, z0 - 2, x1 + 2, f + 28, z1 + 1)
    carve(b, x0, f + 1, z0, x1, f + 26, z1)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            put(b, (x, f, z), tex(PATH, x, f, z, 300))
    for i, x in enumerate(range(x0 + 4, x1 - 2, 8)):       # three statues along the back wall
        z = z0 + 3
        fill(b, x - 3, f + 1, z - 3, x + 3, f + 5, z + 3, 'minecraft:stone_bricks')   # dais (5)
        fill(b, x - 3, f + 5, z - 3, x + 3, f + 5, z + 3, 'minecraft:chiseled_stone_bricks')
        nun_statue(b, x, f + 6, z)
    for x in range(x0 + 2, x1 - 1, 6):
        put(b, (x, f + 1, z1 - 1), 'minecraft:lantern', {'hanging': 'false', 'waterlogged': 'false'})
    # gallery opening to the face and a walkway out to tier B
    carve(b, 60, f + 1, z1, 66, f + 4, 26)
    for x in range(60, 67):
        for z in range(z1, 27):
            put(b, (x, f, z), 'minecraft:stone_bricks')
    walkway(b, 62, 27, 64, 41, f, rails=True)
    walkway(b, 57, 42, 64, 43, f, rails=False)              # west to the racetrack's NE corner
    ents.append(painting(x0, f + 8, z0 + 8, 'east', 'avatarbending:flying_bison'))


def nun_statue(b, x, y, z):
    """A 15-tall robed Air Nun facing south, one material (smooth quartz), centred between columns
    x-1 and x: a 6-wide hem flaring out over stairs, narrowing to a 4x3 waist, shoulders one block
    wider than the chest, a rounded hood one block wider than the face on each side with the face
    recessed one block into it, and folded hands on the chest."""
    Q = 'minecraft:smooth_quartz'
    QS = 'minecraft:smooth_quartz_stairs'
    QL = 'minecraft:smooth_quartz_slab'

    def block(dx, dy, dz):
        put(b, (x + dx, y + dy, z + dz), Q)

    def rect(dy, xs, zs, cut=False):
        for dx in xs:
            for dz in zs:
                if cut and dx in (xs[0], xs[-1]) and dz in (zs[0], zs[-1]):
                    continue
                block(dx, dy, dz)
    rect(0, range(-3, 3), range(-3, 3), cut=True)           # hem: wide, rounded
    rect(1, range(-2, 2), range(-2, 2))                     # core, ringed by flaring stairs
    for dx in range(-3, 3):
        for dz in range(-3, 3):
            if (dx in (-3, 2) or dz in (-3, 2)) and not (dx in (-3, 2) and dz in (-3, 2)):
                face = 'west' if dx == -3 else 'east' if dx == 2 else 'north' if dz == -3 else 'south'
                stair(b, (x + dx, y + 1, z + dz), QS, face)
    rect(2, range(-2, 2), range(-2, 2), cut=True)           # skirt narrowing
    rect(3, range(-2, 2), range(-2, 2))
    for dy in range(4, 7):                                  # waist: 4 wide, 3 deep
        rect(dy, range(-2, 2), range(-1, 2))
    for dy in (7, 8):                                       # chest
        rect(dy, range(-2, 2), range(-1, 2))
    for dx in (-1, 0):                                      # folded hands on the chest
        block(dx, 7, 2)
        slab(b, (x + dx, y + 8, z + 2), QL, 'bottom')
    rect(9, range(-2, 2), range(-1, 2))                     # shoulders: one wider each side
    for dx, face in ((-3, 'west'), (2, 'east')):
        for dz in (-1, 0, 1):
            stair(b, (x + dx, y + 9, z + dz), QS, face, half='top')
    rect(10, range(-1, 1), range(-1, 1))                    # neck
    for dy in (11, 12, 13):                                 # hood: 4 wide round a 2-wide face
        for dx in range(-2, 2):
            for dz in range(-2, 2):
                if dy == 13 and dx in (-2, 1) and dz in (-2, 1):
                    continue                                # rounded top corners
                if dy < 13 and dz == 1 and dx in (-1, 0):
                    b[(x + dx, y + dy, z + dz)] = AIR       # the face is recessed one block
                    continue
                block(dx, dy, dz)
    for dx in (-1, 0):                                      # brow overhang over the recess
        block(dx, 13, 1)
    rect(14, range(-1, 1), range(-1, 1))                    # hood peak


def sanctuary(b):
    """Spec 5 'The sanctuary', present in both variants: a tall circular chamber carved into the
    rock, every past Avatar spiralling around the wall; master-only door; group meditation.
    Reached from the Great Library's cliff tunnel; the air ducts are the non-master route."""
    cx, cz, R = 22, 11, 7
    f, top = TA, TA + 14
    solid_rock(b, cx - R - 2, f - 2, cz - R - 2, cx + R + 2, top + 2, cz + R + 2, salt=320)
    disc(b, cx, f, cz, R, PATH, salt=321)
    insignia_mosaic(b, cx, f, cz, R - 1.5, ground='minecraft:polished_deepslate')
    put(b, (cx, f, cz), 'avatarbending:air_insignia')
    cylinder_shell(b, cx, cz, f + 1, top, R, MASONRY, salt=322)
    clear_cylinder(b, cx, cz, f + 1, top - 1, R)
    disc(b, cx, top, cz, R, 'minecraft:dark_oak_planks')
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4
        put(b, (cx + round(3 * math.cos(a)), f + 1, cz + round(3 * math.sin(a))),
            'avatarbending:meditation_mat', {'zephyr': 'false'})
    for i, (x, y, z, a) in enumerate(helix(cx, cz, R - 2, f + 2, top - 7, 12, 1.25, phase=math.pi / 2)):
        avatar_statue(b, x, y, z, a, ROBES[i % 4])
    # tunnel from the library door (x 23, z 25) north to the sanctuary door (z = cz + R)
    zd = cz + R
    carve(b, cx - 1, f + 1, zd + 1, cx + 1, f + 4, 24)
    for z in range(zd + 1, 25):
        for x in (cx - 1, cx, cx + 1):
            put(b, (x, f, z), tex(PATH, x, f, z, 323))
    for x in (cx - 1, cx, cx + 1):
        for y in range(f + 1, f + 4):
            put(b, (x, y, zd), 'avatarbending:air_door', {'facing': 'south', 'open': 'false'})
    put(b, (cx, f + 4, zd), 'avatarbending:air_door_lock', {'facing': 'south', 'master_only': 'true'})
    put(b, (cx, f + 3, zd + 3), 'minecraft:lantern', {'hanging': 'true', 'waterlogged': 'false'})
    return cx, cz, R


def air_ducts(b, sanct):
    """Spec 5: 'the sanctuary tunnels have poor airflow, so ducts were built to keep fresh air
    circulating ... They run to the cliffside and are a way in and out: a crawl-space route, and
    the non-obvious entrance.' A one-wide duct from the sanctuary's west wall to the cliff face,
    reached by rungs up the face from the tier-B walkway: the master-only door's alternative
    (R-DOORS)."""
    cx, cz, R = sanct
    y = TA + 1
    xm = 9

    def duct_cell(x, z):
        for yy in (y, y + 1):
            b[(x, yy, z)] = AIR
        put(b, (x, y - 1, z), 'minecraft:stone_bricks')
        put(b, (x, y + 2, z), 'minecraft:stone_bricks')

    for x in range(xm, cx - R + 1):                        # east-west leg into the sanctuary
        duct_cell(x, cz)
    for z in range(cz, 24):                                # north-south leg out to the face
        duct_cell(xm, z)
    for z in range(cz + 3, 24, 4):                         # vents: iron bars into the leg's side
        put(b, (xm + 1, y + 1, z), 'minecraft:iron_bars',
            {'north': 'true', 'south': 'true', 'east': 'false', 'west': 'false', 'waterlogged': 'false'})
    for yy in range(TB + 1, y + 2):                        # rungs up the face
        put(b, (xm, yy, 22), 'minecraft:stone_bricks')
        put(b, (xm, yy, 23), 'minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'})
        put(b, (xm, yy, 24), 'minecraft:air') if yy > TB + 3 else None
    b[(xm, y, 22)] = AIR
    b[(xm, y + 1, 22)] = AIR
    b[(xm, y, 23)] = ('minecraft:ladder', {'facing': 'south', 'waterlogged': 'false'}, None)


def meditation_circle(b):
    """Spec 5: 'a stone slab floor laid level in a meadow at the cliff edge, with five rock
    columns like fingers and a thumb jutting up around it, unevenly spaced, each bearing the Air
    Nomad symbol at its tip'."""
    cx, cz = 50, 54
    y = TOP
    disc(b, cx, y, cz, 7.5, 'minecraft:smooth_stone')
    for x in range(cx - 8, cx + 9):
        for z in range(cz - 8, cz + 9):
            for a in (1, 2, 3):
                if math.hypot(x - cx, z - cz) <= 7.5:
                    b[(x, y + a, z)] = AIR
    for k, (ang, hgt) in enumerate(((200, 9), (235, 11), (265, 12), (300, 10), (345, 7))):
        a = math.radians(ang)
        x, z = cx + round(8.5 * math.cos(a)), cz + round(8.5 * math.sin(a))
        for dy in range(0, hgt):
            r = 1.4 if dy < hgt - 3 else 0.9
            disc(b, x, y + dy, z, r, ROCK, salt=330 + k)
        put(b, (x, y + hgt, z), 'avatarbending:air_insignia')


# ---- decorative pagodas and cliff dressing -----------------------------------------------------

def deco_pagoda(b, x0, z0, x1, z1, floor, height, tiers, spire, over=2, door=None):
    """A purely decorative hanging pagoda (never overwrites anything already built): built into a
    scratch dict and merged with setdefault, then hung from the shelf by timber and chain."""
    tmp = {}
    hanging_hall(tmp, x0, z0, x1, z1, floor, height=height, spire=spire, anchor=False,
                 tiers=tiers, over=over, up=4 if floor == TA else 3 + (x1 - x0 >= 8))
    if door:
        for (x, z) in door:
            for y in range(floor + 1, floor + 4):
                tmp[(x, y, z)] = AIR
    for pos, v in tmp.items():
        b.setdefault(pos, v)
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        y = floor + height + 2
        while y < H and (x, y, z) not in b:
            put(b, (x, y, z), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
            y += 1
    put(b, ((x0 + x1) // 2, floor + height, (z0 + z1) // 2), 'minecraft:lantern',
        {'hanging': 'true', 'waterlogged': 'false'}) if (((x0 + x1) // 2, floor + height,
                                                         (z0 + z1) // 2) not in b) else None


def outcrop(b, x0, x1, y, zfront):
    """A mossy rock ledge jutting from the cliff face at y..y+2 with a garden on top; a pagoda
    hangs from its underside (the lower tier, where the cliff would otherwise be bare)."""
    for x in range(x0, x1 + 1):
        edge = min(x - x0, x1 - x)
        zf = zfront - 5 + int(min(edge, 5)) + int(noise(x // 2, y, 3, 251) * 3)
        for z in range(face_z(x, y) - 1, zf + 1):
            for yy in range(y, y + 3):
                b.setdefault((x, yy, z), (tex(CLIFF, x, yy, z, 252), None, None))
            if (x, y + 3, z) not in b:
                b[(x, y + 3, z)] = (tex(CLIFF, x, y + 3, z, 254), None, None)


def decorative_pagodas(b):
    outcrop(b, 9, 24, 57, 42)
    for (x0, x1) in ((26, 42), (48, 64), (70, 90)):
        outcrop(b, x0, x1, 38, 42)
    deco_pagoda(b, 17, 48, 27, 58, TA, 5, 3, 11, door=[(22, 48), (23, 48)])   # 11x11 hall, three tiers
    opening(b, [(22, 43), (23, 43)], TA)                          # library south door
    walkway(b, 22, 44, 23, 47, TA, rails=True)
    deco_pagoda(b, 12, 29, 20, 37, 50, 5, 3, 9)                   # west ledge, three tiers
    deco_pagoda(b, 29, 29, 37, 37, 31, 6, 2, 10)                  # lower tier, hung from ledges
    deco_pagoda(b, 52, 29, 60, 35, 31, 5, 3, 8)
    deco_pagoda(b, 75, 29, 81, 35, 31, 7, 2, 11)

def dress_cliff(b):
    """Vines and moss on the cliff face and under the shelf (only where something is behind)."""
    vine = {'north': 'true', 'south': 'false', 'east': 'false', 'west': 'false', 'up': 'false'}
    for x in range(8, W - 8):
        for y in range(GROUND + 6, TOP - 6):
            if noise(x // 2, y // 5, 3, 241) > 0.18:
                continue
            fz = face_z(x, y)
            if (x, y, fz) not in b or (x, y, fz + 1) in b:
                continue
            n = 2 + int(noise(x, y, 5, 242) * 5)
            for k in range(n):
                pos = (x, y - k, fz + 1)
                if pos in b or (x, y - k, fz) not in b or b[(x, y - k, fz)][0] == 'minecraft:air':
                    break
                put(b, pos, 'minecraft:vine', vine)


# ---- assembly --------------------------------------------------------------------------------

def build():
    b, ents = {}, []
    del ROOF_JOBS[:]
    rock_cliff(b)
    sanct = sanctuary(b)
    air_ducts(b, sanct)
    great_library(b, ents)
    anointing_hall(b, ents)
    pai_sho_hall(b)
    zephyr_yard(b)
    racetrack(b)
    echo_chamber(b)
    poles, home = airball_court(b)
    hall_of_statues(b, ents)
    landing_gallery(b)
    entry = mushroom_rock_and_bridge(b)
    cliff_steps(b)
    meditation_circle(b)
    decorative_pagodas(b)
    apply_roofs(b)
    dress_cliff(b)
    assert poles >= 60, 'the court is a forest of poles (%d)' % poles
    b = {p: v for p, v in b.items() if 0 <= p[0] < W and 0 <= p[2] < D and 0 <= p[1] < H}
    return b, ents, entry, home, sanct


def checks(b, entry, sanct):
    """Walkability (doors open: the Java doors decide who passes) and invisibility from above."""
    cx, cz, R = sanct
    targets = [
        ('mushroom cap', (86, TC + 1, 30)),
        ('landing gallery', (60, TC + 1, 25)),
        ('zephyr yard', (33, TB + 1, 50)),
        ('airball court', (60, TB + 1, 50)),
        ('echo chamber', (40, TB + 1, 11)),
        ('hall of statues', (64, TB + 1, 15)),
        ('tier A face landing', (83, TA + 1, 22)),
        ('duct mouth', (9, TA + 1, 22)),
        ('anointing hall', (50, TA + 1, 34)),
        ('pai sho hall', (76, TA + 1, 30)),
        ('great library', (23, TA + 1, 34)),
        ('sanctuary', (cx, TA + 1, cz + 3)),
    ]
    assert_reachable(b, entry, targets, doors_open=True, label='hanging_temple')
    natural = {'minecraft:stone', 'minecraft:andesite', 'minecraft:tuff', 'minecraft:cobblestone',
               'minecraft:gravel', 'minecraft:grass_block', 'minecraft:grass', 'minecraft:fern',
               'minecraft:cornflower', 'minecraft:oxeye_daisy', 'minecraft:smooth_basalt',
               'minecraft:basalt', 'minecraft:polished_basalt', 'minecraft:polished_blackstone_slab',
               'minecraft:mossy_cobblestone', 'minecraft:moss_block', 'minecraft:vine',
               'minecraft:water'}
    hidden = 0                       # built blocks below the meadow with open sky straight above
    for (x, y, z), v in b.items():
        if v[0] == 'minecraft:air' or v[0] in natural or y <= GROUND + 1 or y >= TOP - 1:
            continue
        if not any(b.get((x, yy, z), AIR)[0] != 'minecraft:air' for yy in range(y + 1, H)):
            hidden += 1
    print('  built blocks visible from straight above:', hidden)
    poke = [p for p, v in b.items() if p[2] <= 20 and p[1] > ridge_y(p[2]) + 1
            and v[0] not in natural | {'minecraft:air'}]
    assert not poke, 'rooms carved into the cliff must stay under the ridge: %s' % poke[:5]
    assert hidden == 0, 'spec 5: the Hanging Temple must be invisible from above'


def npc_spawns(home, sanct):
    cx, cz, R = sanct
    return {
        'monk_elder_anointing': [[56, TA + 2, 35]],
        'monk_librarian': [[23, TA + 1, 30], [23, TA + 1, 40]],
        'monk_pai_sho': [[72, TA + 1, 30], [80, TA + 1, 38]],
        'zephyr_yard_meditators': [[34, TB + 1, 48], [44, TB + 1, 56]],
        'airball_players': [[home[0], TB + 1, home[2] - 3], [home[0] - 6, TB + 1, home[2] + 3]],
        'echo_chamber_monk': [[40, TB + 1, 13]],
        'statue_hall_keeper': [[64, TB + 1, 15]],
        'gallery_monks': [[44, TC + 1, 25], [70, TC + 1, 25]],
        'bridge_watch': [[86, TC + 1, 32]],
        'sanctuary_guardian': [[cx, TA + 1, cz + 3]],
        'meditation_circle': [[50, TOP + 1, 54]],
    }


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--previews', action='store_true')
    ap.add_argument('--no-walk', action='store_true')
    args = ap.parse_args()
    b, ents, entry, home, sanct = build()
    if not args.no_walk:
        checks(b, entry, sanct)
    write('hanging_temple', b, ents)
    out = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'air_npc_spawns',
                       'hanging_temple.json')
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump({'template': 'avatarbending:air/hanging_temple', 'grade_y': GROUND,
                   'note': 'template-relative feet positions; see docs/superpowers/sdd/air-world/progress.md',
                   'spawns': npc_spawns(home, sanct)}, fh, indent=2)
        fh.write('\n')
    if args.previews:
        write_tiles('hanging_full', hull(b), 3, 2)
        write_tiles('hanging_cut', hull(cut_near_half(b, 'x')), 2, 2)
        nothing_above = {p: v for p, v in b.items() if p[1] < 90}
        write_tiles('hanging_under', hull(nothing_above), 3, 2)
        cx, cz, R = sanct
        write_preview('hanging_sanctuary_cut', cut_near_half(crop(b, cx - R - 1, TA - 1, cz - R - 1,
                                                                  cx + R + 1, TA + 16, cz + R + 1), 'z'))
        write_preview('hanging_tierA', hull(crop(b, 8, TA - 30, 20, 92, TA + 12, 50)))
        write_preview('hanging_statues', cut_near_half(crop(b, 50, TB - 2, 2, 78, TB + 28, 22), 'z'))


if __name__ == '__main__':
    main()
