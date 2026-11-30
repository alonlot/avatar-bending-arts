"""The Spirit Oasis, inside Agna Qel'a (water spec sections 3 and 6; Task 11; AM-18, AM-21).

Canon: a secluded cove at the base of a waterfall behind the chief's temple, perpetually warm,
verdant and tropical despite the surrounding ice; a Chinese garden -- enclosed walls, pond, rock
works, trees and flowers, a moon gate and a moon bridge; Tui (white, black forehead mark) and La
(black, white mark) circle the pond. Offerings are placed beneath the gate on a full moon; the
vial of Spirit Oasis water comes from here once (Plan B's spirit_oasis_spring).

Here: a cove carved into the ice cliff. The cliff wraps round the garden on three sides -- its
arms reach forward to the garden wall, its back is concave and leans out over the garden as it
rises (an overhang hung with ice drips and vines), its face fluted in relief, its crest jagged. A
three-wide waterfall drops from a notch near the crest into a plunge pool that runs into the round
koi pond. The pond has a stepping-stone rim and an arched white moon bridge; round it, a dense
garden: moss and grass, ferns, bamboo clumps, azalea bushes, flowers in clusters, a cherry tree, a
jungle tree and flowering azaleas, mossy boulders. The south side is a white garden wall with the
round moon gate (a quartz ring, its four diagonal steps rounded by moon_gate_arc blocks), opening
onto the palace's rear terrace in the city (AM-18); the offering threshold stands just inside it.

"Never freezes" (ruling C-5): vanilla freezes water and settles snow only where block light < 10,
so invisible light blocks (level 15) sit above every canopy, along the bridge and wherever the
script's light estimate finds a surface below 11. The GameTest proves it with the real
snowy-plains biome logic. No ice and no snow (layer or block) anywhere in this piece; every cliff
and wall top is packed ice or quartz block (the GameTest skips those as roofs).

Contract (Task 11 GameTests, found by search): exactly one moon_gate_threshold, exactly four
moon_gate_arc, no minecraft:ice / minecraft:snow, two spirit_koi entities (Variant 0 and 1).

Piece y=0 is the foundation; the grass is y 2 (city y 33 = the palace terrace); walk level y 3.

    python build_scripts/water/spirit_oasis.py     # writes pieces/spirit_oasis.nbt
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

SIZE = (49, 40, 17)
MID = 24                                     # the cove's axis (city x 56, the palace axis)
POND_CENTER = (MID, 9)
POND_R = 4.6
KOI_RADIUS = 3.0
GATE_X, GATE_CY, GATE_R = MID, 6, 3          # the moon gate: centre x, centre y, radius
GATE_Z = SIZE[2] - 1
THRESHOLD = (GATE_X, 3, GATE_Z - 1)
FALL_X = (MID - 1, MID, MID + 1)             # the three-wide waterfall
FALL_TOP = 31
WALL_TOP = 4
PACKED, BLUE = 'minecraft:packed_ice', 'minecraft:blue_ice'
QUARTZ = 'minecraft:quartz_block'
FLOWERS = ['minecraft:blue_orchid', 'minecraft:allium', 'minecraft:azure_bluet',
           'minecraft:lily_of_the_valley', 'minecraft:oxeye_daisy', 'minecraft:cornflower',
           'minecraft:pink_tulip', 'minecraft:white_tulip']
SPRING = 'avatarbending:spirit_oasis_spring'
AIR = 'minecraft:air'


# --- the cove ---------------------------------------------------------------------------------

def smooth(t, salt):
    """Deterministic 1D value noise in [-1, 1], interpolated between integer knots."""
    i = math.floor(t)
    f = t - i
    a = W.noise(int(i), 0, 0, salt) * 2 - 1
    b = W.noise(int(i) + 1, 0, 0, salt) * 2 - 1
    f = f * f * (3 - 2 * f)
    return a + (b - a) * f


def face_z(x, y):
    """The cliff fills every z <= face_z(x, y): arms forward at the sides, a concave back that
    leans out as it rises (the overhang), fluted relief."""
    u = abs(x - MID) / float(MID)
    base = 1.0 + 15.0 * u ** 3
    overhang = 0.0
    if y > 21 and u < 0.75:
        overhang = min(3.0, (y - 21) / 3.0) * (1 - u / 0.75)
    relief = 0.9 * smooth(x / 2.3, 71) + 0.5 * smooth(y / 4.0 + x / 7.0, 72)
    terraces = (1.2 if y > 9 else 0.0) + (1.2 if y > 17 else 0.0)   # two planted ledges
    return max(1.0, base + overhang + relief - terraces)


def crest(x, z):
    """Cliff height: tall behind the garden, lower on the arms near the gate, jagged."""
    u = abs(x - MID) / float(MID)
    h = SIZE[1] - 3 - 10 * u * u + 2.5 * smooth(x / 3.1, 73)
    if z > 9:
        h -= (z - 9) * 2.2
    return int(min(SIZE[1] - 1, max(WALL_TOP + 2, h)))


def is_cliff(x, y, z):
    return z <= face_z(x, y) and y <= crest(x, z)


def cove(b):
    sx, sy, sz = SIZE
    for x in range(sx):
        for z in range(sz):
            top = crest(x, z)
            for y in range(0, top + 1):
                if is_cliff(x, y, z) or x in (0, sx - 1):
                    blue = (smooth(x / 4.0 + y / 9.0, 74) > 0.55 and
                            not is_cliff(x, y, z + 1) and y < top)
                    W.put(b, (x, y, z), BLUE if blue else PACKED)
    # ice drips and vines under the overhang
    for x in range(2, sx - 2):
        for z in range(2, sz - 1):
            for y in range(12, sy - 1):
                if (x, y, z) in b or (x, y + 1, z) not in b:
                    continue
                if b[(x, y + 1, z)][0] not in (PACKED, BLUE):
                    continue
                roll = W.noise(x, y, z, 75)
                if roll < 0.18:
                    n = 1 + int(W.noise(x, y, z, 76) * 3)
                    for k in range(n):
                        if (x, y - k, z) not in b:
                            W.put(b, (x, y - k, z), BLUE if k < n - 1 else 'minecraft:light_blue_stained_glass_pane',
                                  None if k < n - 1 else {'north': 'false', 'south': 'false',
                                                          'east': 'false', 'west': 'false',
                                                          'waterlogged': 'false'})
                elif roll < 0.30:
                    for k in range(1 + int(W.noise(x, y, z, 77) * 4)):
                        if (x, y - k, z) not in b and y - k > 3:
                            W.put(b, (x, y - k, z), 'minecraft:vine',
                                  {'up': 'true', 'north': 'false', 'south': 'false',
                                   'east': 'false', 'west': 'false'})
                break


def ledges(b):
    """Moss, azaleas and hanging vines on the cliff's terraces: the warmth climbing the ice."""
    sx, sy, sz = SIZE
    for x in range(1, sx - 1):
        for z in range(1, sz - 1):
            for y in range(6, 24):
                here, above = b.get((x, y, z)), b.get((x, y + 1, z))
                if not here or here[0] not in (PACKED, BLUE) or above is not None:
                    continue
                if not is_cliff(x, y, z) or is_cliff(x, y + 1, z):
                    continue
                roll = W.noise(x, y, z, 90)
                W.put(b, (x, y, z), 'minecraft:moss_block')
                if roll < 0.25:
                    W.put(b, (x, y + 1, z), 'minecraft:flowering_azalea')
                elif roll < 0.45:
                    W.put(b, (x, y + 1, z), 'minecraft:azalea')
                elif roll < 0.8:
                    W.put(b, (x, y + 1, z), 'minecraft:moss_carpet')
                # vines down the face in front of the ledge
                if (x, y - 1, z + 1) not in b and W.noise(x, y, z, 91) < 0.55:
                    for k in range(1, 2 + int(W.noise(x, y, z, 92) * 4)):
                        q = (x, y - k, z + 1)
                        if q in b or y - k < 4:
                            break
                        W.put(b, q, 'minecraft:vine', {'up': 'false', 'north': 'true', 'south': 'false',
                                                       'east': 'false', 'west': 'false'})


def garden_cell(x, z):
    """Open garden ground (inside the cove, behind the gate wall)."""
    return 1 <= x <= SIZE[0] - 2 and 2 <= z <= GATE_Z - 1 and not is_cliff(x, 2, z) \
        and not is_cliff(x, 3, z)


def in_pond(x, z):
    if math.hypot(x - POND_CENTER[0], z - POND_CENTER[1]) <= POND_R:
        return True
    # the plunge pool under the fall and the run into the pond
    return FALL_X[0] - 1 <= x <= FALL_X[-1] + 1 and 2 <= z <= 5 and not is_cliff(x, 2, z)


# --- the garden -------------------------------------------------------------------------------

def ground(b):
    sx, _, sz = SIZE
    for x in range(1, sx - 1):
        for z in range(1, sz - 1):
            if not garden_cell(x, z):
                continue
            W.put(b, (x, 0, z), 'minecraft:dirt')
            if in_pond(x, z):
                W.put(b, (x, 0, z), 'minecraft:clay')
                W.water(b, (x, 1, z))
                W.water(b, (x, 2, z))
                continue
            W.put(b, (x, 1, z), 'minecraft:dirt')
            d = math.hypot(x - POND_CENTER[0], z - POND_CENTER[1])
            if d <= POND_R + 1.1:
                # stepping-stone rim round the pond
                flag = 'minecraft:mossy_stone_bricks' if W.noise(x, 1, z, 80) < 0.5 else 'minecraft:andesite'
                W.put(b, (x, 2, z), flag if (x + z) % 2 == 0 else 'minecraft:moss_block')
            else:
                W.put(b, (x, 2, z), 'minecraft:moss_block' if W.noise(x, 2, z, 81) < 0.6
                      else 'minecraft:grass_block')


def plant(b, pos, name, props=None):
    if pos not in b or b[pos][0] == AIR:
        W.put(b, pos, name, props)


def planting(b):
    """Clustered flowers, ferns and grass, azalea bushes, bamboo clumps."""
    sx, _, sz = SIZE
    for x in range(1, sx - 1):
        for z in range(2, GATE_Z):
            if not garden_cell(x, z) or in_pond(x, z):
                continue
            if b[(x, 2, z)][0] not in ('minecraft:moss_block', 'minecraft:grass_block'):
                continue
            if abs(x - GATE_X) <= 1 and z >= 11:
                continue                                   # the path from the gate
            p = (x, 3, z)
            cluster = smooth(x / 3.0 + 40, 82) + smooth(z / 3.0 + 7, 83)
            roll = W.noise(x, 3, z, 84)
            if cluster > 0.6 and roll < 0.75:
                plant(b, p, FLOWERS[int((smooth(x / 5.0, 85) + 1) * 3.99) % len(FLOWERS)])
            elif cluster < -0.7 and roll < 0.5:
                plant(b, p, 'minecraft:large_fern', {'half': 'lower'})
                plant(b, (x, 4, z), 'minecraft:large_fern', {'half': 'upper'})
            elif roll < 0.22:
                plant(b, p, 'minecraft:fern')
            elif roll < 0.38:
                plant(b, p, 'minecraft:grass')
            elif roll < 0.44:
                plant(b, p, 'minecraft:flowering_azalea' if roll < 0.41 else 'minecraft:azalea')
            elif roll < 0.48:
                plant(b, p, 'minecraft:moss_carpet')
    for cx, cz, n in ((4, 12, 5), (44, 12, 5), (9, 7, 3), (40, 6, 3)):     # bamboo clumps
        for i in range(n):
            x = cx + int(W.noise(cx, i, cz, 86) * 3) - 1
            z = cz + int(W.noise(cx, i, cz, 87) * 3) - 1
            if not garden_cell(x, z) or in_pond(x, z):
                continue
            h = 5 + int(W.noise(x, 0, z, 88) * 5)
            for k in range(h):
                leaves = 'large' if k >= h - 2 else ('small' if k == h - 3 else 'none')
                W.put(b, (x, 3 + k, z), 'minecraft:bamboo',
                      {'age': '1', 'leaves': leaves, 'stage': '0'})


def boulder(b, x, z, h, w):
    for dx in range(-w, w + 1):
        for dz in range(-w, w + 1):
            if abs(dx) + abs(dz) > w + 0:
                continue
            hh = h - abs(dx) - abs(dz)
            for y in range(3, 3 + max(1, hh)):
                blk = 'minecraft:mossy_cobblestone' if W.noise(x + dx, y, z + dz, 89) < 0.5 \
                    else 'minecraft:andesite'
                W.put(b, (x + dx, y, z + dz), blk)
            W.put(b, (x + dx, 3 + max(1, hh), z + dz), 'minecraft:moss_carpet')


def tree(b, x, z, kind, height):
    logs = {'jungle': 'minecraft:jungle_log', 'cherry': 'minecraft:cherry_log',
            'azalea': 'minecraft:oak_log'}
    for y in range(3, 3 + height):
        W.log(b, (x, y, z), logs[kind])
    top = 3 + height
    reach_by_dy = ((-2, 3), (-1, 3), (0, 2), (1, 1)) if kind != 'azalea' else ((-1, 2), (0, 2), (1, 1))
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            for dy, reach in reach_by_dy:
                if abs(dx) + abs(dz) > reach or (dy < 0 and dx == 0 and dz == 0):
                    continue
                if dy == -2 and abs(dx) + abs(dz) < 2:
                    continue
                if kind == 'jungle':
                    leaf = 'minecraft:jungle_leaves'
                elif kind == 'cherry':
                    leaf = 'minecraft:cherry_leaves'
                else:
                    leaf = 'minecraft:flowering_azalea_leaves' if W.noise(x + dx, top + dy, z + dz, 54) < 0.55 \
                        else 'minecraft:azalea_leaves'
                p = (x + dx, top + dy, z + dz)
                if garden_cell(p[0], p[2]) and p not in b:
                    W.leaves(b, p, leaf)
    for dx, dz in ((0, 0), (2, 0), (-2, 0), (0, 2), (0, -2)):
        p = (x + dx, top + 2, z + dz)
        if garden_cell(p[0], p[2]) and p not in b:
            W.light(b, p)


def moon_bridge(b):
    """An arched white bridge east-west over the pond: a one-thick calcite deck on a quartz-stair
    soffit, slabs on the half steps, slab rails; the arch opens four high above the water."""
    z0 = POND_CENTER[1]
    xs = list(range(POND_CENTER[0] - 7, POND_CENTER[0] + 8))
    n = len(xs)
    for i, x in enumerate(xs):
        t = i / float(n - 1)
        rise = 4.6 * math.sin(math.pi * t)
        h = int(math.floor(rise + 0.001))
        half = rise - h > 0.5
        for z in (z0, z0 + 1):
            if h == 0:
                W.stair(b, (x, 3, z), 'minecraft:quartz_stairs', 'east' if t < 0.5 else 'west')
                continue
            W.put(b, (x, 2 + h, z), 'minecraft:calcite')
            if h >= 2:
                W.stair(b, (x, 1 + h, z), 'minecraft:quartz_stairs', 'east' if t < 0.5 else 'west',
                        half='top')
            if half:
                W.slab(b, (x, 3 + h, z), 'minecraft:smooth_quartz_slab')
        if h >= 1:
            for z in (z0 - 1, z0 + 2):                  # slab rails
                W.put(b, (x, 3 + h, z), 'minecraft:quartz_slab', {'type': 'bottom', 'waterlogged': 'false'})
                W.put(b, (x, 2 + h, z), 'minecraft:calcite')
        W.light(b, (x, 5 + h, z0 - 1))
        W.light(b, (x, 5 + h, z0 + 2))


def waterfall(b):
    """Three sources in a notch near the crest, falling into the plunge pool."""
    for x in FALL_X:
        zf = 1
        while is_cliff(x, FALL_TOP, zf + 1):
            zf += 1
        W.water(b, (x, FALL_TOP, zf))
        W.put(b, (x, FALL_TOP + 1, zf), PACKED)
        for y in range(FALL_TOP - 1, FALL_TOP + 3):
            for s in (-1, 1):
                q = (x + s, y, zf)
                if q in b and x + s not in FALL_X:
                    W.put(b, q, BLUE)
        # the curtain of falling water in front of the face, down to the pool
        z = zf + 1
        W.put(b, (x, FALL_TOP, z), 'minecraft:water', {'level': '1'})
        for y in range(3, FALL_TOP):
            zz = z
            while is_cliff(x, y, zz):
                zz += 1
            W.put(b, (x, y, zz), 'minecraft:water', {'level': '8'})


def garden_wall(b):
    """The white garden wall between the cliff's arms, with the round moon gate."""
    z = GATE_Z
    for x in range(1, SIZE[0] - 1):
        if is_cliff(x, 3, z):
            continue
        W.put(b, (x, 0, z), QUARTZ)
        for y in range(1, WALL_TOP + 1):
            W.put(b, (x, y, z), 'minecraft:light_blue_concrete' if y == WALL_TOP - 1 else QUARTZ)
    for x in range(GATE_X - 6, GATE_X + 7):
        for y in range(2, 12):
            dx, dy = x - GATE_X, y - GATE_CY
            d = math.sqrt(dx * dx + dy * dy)
            if dx * dx + dy * dy <= GATE_R * GATE_R + GATE_R * 0.8:
                W.put(b, (x, y, z), AIR)
            elif d <= GATE_R + 1.9:
                W.put(b, (x, y, z), QUARTZ)
    for x in range(GATE_X - 1, GATE_X + 2):
        W.put(b, (x, 2, z), 'minecraft:smooth_quartz')
    arcs = {(-2, 2): 'upper_left', (2, 2): 'upper_right', (-2, -2): 'lower_left', (2, -2): 'lower_right'}
    for (dx, dy), corner in arcs.items():
        W.facing(b, (GATE_X + dx, GATE_CY + dy, z), 'avatarbending:moon_gate_arc', 'south',
                 {'corner': corner})
    W.put(b, THRESHOLD, 'avatarbending:moon_gate_threshold')
    for zz in range(POND_CENTER[1] + int(POND_R) + 2, GATE_Z):   # the flagged path from the gate
        for x in (GATE_X - 1, GATE_X, GATE_X + 1):
            if (x, 3, zz) != THRESHOLD:
                W.put(b, (x, 2, zz), 'minecraft:smooth_stone' if (x + zz) % 2 else 'minecraft:calcite')


def patch_lights(b, minimum=11):
    """Add a light block over any garden surface below `minimum`, until none."""
    sx, _, sz = SIZE
    for _ in range(8):
        lit = W.light_map(b, SIZE)
        tops = {}
        for (x, y, z), v in b.items():
            if v[0] not in (AIR, 'minecraft:light'):
                tops[(x, z)] = max(tops.get((x, z), -1), y)
        added = 0
        for (x, z), top in sorted(tops.items()):
            name = b[(x, top, z)][0]
            if name in (PACKED, QUARTZ, 'avatarbending:moon_gate_arc'):
                continue
            probe = (x, top, z) if name == 'minecraft:water' else (x, top + 1, z)
            if lit.get(probe, 0) >= minimum:
                continue
            for y in range(top + 1, min(top + 4, SIZE[1])):
                if (x, y, z) not in b or b[(x, y, z)][0] == AIR:
                    W.light(b, (x, y, z))
                    added += 1
                    break
        if not added:
            return


def lit_check(b, minimum=11):
    """The GameTest's own rule: every column top that is not packed ice / quartz / arc must be
    lit to >= 10 (we demand 11): water at the surface, anything else in the cell above."""
    lit = W.light_map(b, SIZE)
    tops = {}
    for (x, y, z), v in b.items():
        if v[0] not in (AIR, 'minecraft:light'):
            tops[(x, z)] = max(tops.get((x, z), -1), y)
    dark = []
    for (x, z), top in sorted(tops.items()):
        name = b[(x, top, z)][0]
        if name in (PACKED, QUARTZ, 'avatarbending:moon_gate_arc'):
            continue
        probe = (x, top, z) if name == 'minecraft:water' else (x, top + 1, z)
        if lit.get(probe, 0) < minimum:
            dark.append((probe, name, lit.get(probe, 0)))
    return dark


def koi():
    cx, cz = POND_CENTER
    return [W.entity(cx + 0.5, 1.2, cz + 0.5, {
                'id': 'avatarbending:spirit_koi', 'Variant': variant, 'Radius': KOI_RADIUS,
                'Phase': phase, 'PersistenceRequired': True})
            for variant, phase in ((0, 0.0), (1, math.pi))]


def piece():
    b = {}
    cove(b)
    ledges(b)
    ground(b)
    garden_wall(b)
    waterfall(b)
    moon_bridge(b)
    for x, z, h, w in ((14, 13, 3, 1), (16, 4, 2, 1), (33, 13, 3, 1), (35, 4, 2, 1), (30, 3, 2, 0)):
        if garden_cell(x, z) and not in_pond(x, z):
            boulder(b, x, z, h, w)
    for x, z, kind, h in ((9, 11, 'cherry', 5), (40, 11, 'jungle', 7), (12, 5, 'azalea', 3),
                          (37, 5, 'azalea', 3), (18, 13, 'azalea', 2), (31, 13, 'cherry', 4)):
        if garden_cell(x, z) and not in_pond(x, z):
            tree(b, x, z, kind, h)
    planting(b)
    for x, z in ((POND_CENTER[0] - 3, POND_CENTER[1] - 2), (POND_CENTER[0] + 2, POND_CENTER[1] + 3),
                 (POND_CENTER[0] + 3, POND_CENTER[1] - 1)):
        if in_pond(x, z) and (x, 3, z) not in b:
            W.put(b, (x, 3, z), 'minecraft:lily_pad')
    W.put(b, (POND_CENTER[0] - 3, 2, POND_CENTER[1] + int(POND_R) + 1), SPRING)
    patch_lights(b)
    return b, koi()


def check(b):
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:moon_gate_threshold') == 1
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:moon_gate_arc') == 4
    assert sum(1 for v in b.values() if v[0] == SPRING) == 1
    W.assert_absent(b, 'spirit oasis', ('minecraft:ice', 'minecraft:snow'))
    # AM-18: the gate opens onto open ground: the threshold and the gate have air above / through
    open_ = (AIR, 'minecraft:light')            # invisible light blocks do not collide
    assert b.get((THRESHOLD[0], THRESHOLD[1] + 1, THRESHOLD[2]), (AIR,))[0] in open_
    assert b[(GATE_X, 3, GATE_Z)][0] in open_ and b[(GATE_X, 4, GATE_Z)][0] in open_
    # koi swim in the pond
    for dx, dz in ((3, 0), (-3, 0), (0, 3), (0, -3)):
        assert b[(POND_CENTER[0] + dx, 1, POND_CENTER[1] + dz)][0] == 'minecraft:water'
    # the GameTest examines > 400 interior column tops that are not packed ice / quartz / arc
    tops = {}
    for (x, y, z), v in b.items():
        if v[0] not in (AIR, 'minecraft:light'):
            tops[(x, z)] = max(tops.get((x, z), -1), y)
    checked = sum(1 for (x, z), y in tops.items()
                  if b[(x, y, z)][0] not in (PACKED, QUARTZ, 'avatarbending:moon_gate_arc'))
    assert checked > 400, 'only %d checkable tops' % checked
    return checked


def main():
    b, entities = piece()
    W.auto_connect(b)
    checked = check(b)
    dark = lit_check(b)
    assert not dark, 'oasis surfaces below block light 11: %s' % dark[:6]
    print('checkable tops:', checked)
    W.print_census(b, 'spirit_oasis', top=16)
    W.save(os.path.join(W.PIECES, 'spirit_oasis.nbt'), b, SIZE, entities)


if __name__ == '__main__':
    main()
