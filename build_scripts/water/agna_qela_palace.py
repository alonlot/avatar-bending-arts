"""The Northern Water Tribe Royal Palace and the warriors' armory (water spec section 3; Task 9;
AM-16, AM-21).

Palace, canon: the highest tier; a multi-tiered pyramid of packed ice; a grand staircase flanked by
totem poles of animal spirits; ringed by a pool with artificial waterfalls fed from pipes; inside,
an arch on four pillars, two cauldron-shaped ice sculptures, Water Tribe insignia carvings and an
artificial waterfall behind the arch. Adept scrolls are found here.

Here (piece-local, x east, z south, y up; y 2 is the plaza's top layer, walk level y 3):
    rear terrace z 0..2 (the Spirit Oasis' moon gate opens onto it in the city, AM-18);
    a moat ring z/x 3..4 and 33..34 / 52..53 round the pyramid, lit from its bed, fed by
    whale-bone pipes that pour from the podium walls;
    the pyramid: five stepped tiers, 45 x 26 at the base (x 6..50, z 6..31), white faces with
    packed-ice base courses, light-blue trim bands, blue-ice corner pilasters and arched windows;
    slender spired towers at the podium and third-tier corners; a domed crown with a spire;
    the grand staircase climbing the podium front over the moat, totem poles on both cheeks;
    the throne hall inside tier two with a whale-bone arch on four pillars, the waterfall pouring
    into a rimmed basin behind it, the insignia carvings on either side of the falling water
    (AM-16: never in its column), two cauldron-shaped ice sculptures, two palace chests.

Waterfalls use one rule: a lone water source with air beneath only falls (FlowingFluid spreads a
source sideways only beside several other sources), so every pipe pours into the moat or a rimmed
basin and never floods a floor.

Armory, canon: on the warrior training grounds; doubles as the war-planning room; weapon racks and
a few captured Fire Nation uniforms on stands (C-17: red-dyed leather). A barrel-vaulted hall with
whale-bone ribs, the war table, weapon frames and uniform stands, and the training yard in front.

    python build_scripts/water/agna_qela_palace.py     # writes pieces/agna_qela_palace.nbt
                                                        #    and pieces/agna_qela_armory.nbt
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W
import agna_qela_style as A

PALACE_SIZE = (57, 60, 44)
ARMORY_SIZE = (20, 16, 30)
ADEPT_PALACE = 'avatarbending:chests/water/agna_qela_palace'
ADEPT_ARMORY = 'avatarbending:chests/water/agna_qela_armory'
FIRE_NATION_RED = 0x9E2A1E

GROUND_Y = 2                 # the plaza's top layer; walk level 3
# the pyramid's tiers: (x0, x1, z0, z1, y0, y1)
TIERS = [(6, 50, 6, 31, 3, 10), (10, 46, 8, 29, 11, 19), (14, 42, 10, 27, 20, 25),
         (18, 38, 12, 25, 26, 30), (22, 34, 14, 23, 31, 34)]
MOAT = (3, 53, 3, 34)        # outer ring of the moat (two wide)
STAIR_X = (21, 35)           # the grand staircase
STAIR_FOOT_Z = 39
CX = 28                      # the palace's axis
HALL = (12, 44, 10, 27)      # throne hall interior (x0, x1, z0, z1), floor y 10, walk 11
FALL = (CX, 11)              # the hall waterfall column (x, z)


def totem(b, x, y, z, direction, height=4):
    sections = ['base'] + ['middle'] * (height - 2) + ['top']
    for k, section in enumerate(sections):
        W.facing(b, (x, y + k, z), 'avatarbending:totem_pole', direction, {'section': section})


def in_moat(x, z):
    x0, x1, z0, z1 = MOAT
    inside_outer = x0 <= x <= x1 and z0 <= z <= z1
    inside_inner = x0 + 2 <= x <= x1 - 2 and z0 + 2 <= z <= z1 - 2
    return inside_outer and not inside_inner


def plaza(b):
    sx, _, sz = PALACE_SIZE
    for x in range(sx):
        for z in range(sz):
            W.put(b, (x, 0, z), A.PACKED)
            W.put(b, (x, 1, z), A.PACKED)
            if in_moat(x, z):
                lit = (x + 2 * z) % 5 == 0
                W.put(b, (x, 0, z), 'minecraft:sea_lantern' if lit else A.PACKED)
                W.water(b, (x, 1, z))
                W.water(b, (x, 2, z))
            else:
                # paving: snow with packed-ice lines on a 4-grid, white bands along the axis
                line = x % 4 == 0 or z % 4 == 0
                blk = A.PACKED if line else A.SNOW
                if abs(x - CX) <= 7 and z >= 32:
                    blk = A.WHITE if abs(x - CX) % 7 else A.TRIM
                W.put(b, (x, GROUND_Y, z), blk)
    # moat kerb: white slab rim on the outer edge
    x0, x1, z0, z1 = MOAT
    for x in range(x0 - 1, x1 + 2):
        for z in (z0 - 1, z1 + 1):
            if (x, 3, z) not in b and 0 <= z < sz:
                W.slab(b, (x, 3, z), A.SLAB)
    for z in range(z0 - 1, z1 + 2):
        for x in (x0 - 1, x1 + 1):
            if (x, 3, z) not in b:
                W.slab(b, (x, 3, z), A.SLAB)
    # bridges over the moat: rear (to the oasis) and both sides
    for x in range(CX - 2, CX + 3):
        for z in (z0, z0 + 1):
            W.put(b, (x, 3, z), A.PACKED)
            if abs(x - CX) == 2:      # packed-ice abutments hold the moat water at the bridge sides
                W.put(b, (x, 2, z), A.PACKED)
            else:
                W.stair(b, (x, 2, z), A.STEP, 'south' if z == z0 else 'north', half='top')
        for z in (z0 - 1,):
            W.put(b, (x, 3, z), 'minecraft:air')
    for z in range(17, 21):
        for x in (x0, x0 + 1, x1 - 1, x1):
            W.put(b, (x, 3, z), A.PACKED)
        for x in (x0 - 1, x1 + 1):
            W.put(b, (x, 3, z), 'minecraft:air')


def tier_block(x, y, z, x0, x1, z0, z1, y0, y1):
    """Material of a tier's outer shell cell."""
    corner = x in (x0, x1) and z in (z0, z1)
    if corner:
        return A.BLUE
    if y == y0:
        return A.PACKED
    if y == y1 - 1:
        return A.TRIM
    if y == y1:
        return A.PACKED
    return A.SNOW


def pyramid(b):
    for i, (x0, x1, z0, z1, y0, y1) in enumerate(TIERS):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                shell = x in (x0, x1) or z in (z0, z1)
                for y in range(y0, y1 + 1):
                    if shell:
                        W.put(b, (x, y, z), tier_block(x, y, z, x0, x1, z0, z1, y0, y1))
                    elif y == y1:
                        W.put(b, (x, y, z), A.SNOW)
                    else:
                        W.put(b, (x, y, z), A.PACKED)
        # arched openings round each tier's faces: blind arches (blue-ice backs) on the podium,
        # glazed pointed windows above
        h = y1 - y0 - 2
        if h < 2:
            continue
        step = 5 if i == 0 else 4
        for x in range(x0 + 3, x1 - 2, step):
            for z, d in ((z1, 'south'), (z0, 'north')):
                if i == 0 and d == 'south' and STAIR_X[0] - 1 <= x <= STAIR_X[1] + 1:
                    continue
                if i == 1 and d == 'south' and abs(x - CX) <= 5:
                    continue
                _window(b, (x, y0 + 1, z), d, min(h, 4), podium=(i == 0))
        for z in range(z0 + 3, z1 - 2, step):
            for x, d in ((x0, 'west'), (x1, 'east')):
                _window(b, (x, y0 + 1, z), d, min(h, 4), podium=(i == 0))
        _face_detail(b, i, x0, x1, z0, z1, y0, y1)


QUARTZ_PILLAR = 'minecraft:quartz_pillar'
CHISELED = 'minecraft:chiseled_quartz_block'


def _face_detail(b, i, x0, x1, z0, z1, y0, y1):
    """Carved detail on a tier's four faces: a light-blue band two courses above the base, and
    pilasters (a chiseled-quartz plinth, a quartz shaft, a chiseled capital) standing proud of
    the wall between the windows, with a packed-ice crest on the coping above each."""
    if y1 - y0 >= 6:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if (x in (x0, x1) or z in (z0, z1)) and b.get((x, y0 + 2, z), (None,))[0] == A.SNOW:
                    W.put(b, (x, y0 + 2, z), A.TRIM)
    top = y1 - 2
    spots = []
    step = 5 if i == 0 else 4
    for x in range(x0 + 5, x1 - 4, step):
        spots += [(x, z0 - 1, 'north'), (x, z1 + 1, 'south')]
    for z in range(z0 + 5, z1 - 4, step):
        spots += [(x0 - 1, z, 'west'), (x1 + 1, z, 'east')]
    for x, z, d in spots:
        if d == 'south' and ((i == 0 and STAIR_X[0] - 3 <= x <= STAIR_X[1] + 3)
                             or (i == 1 and abs(x - CX) <= 7)):
            continue
        if b.get((x, y0 + 1, z)) is not None or b.get((x, top, z)) is not None:
            continue                               # a tower, totem or other piece already there
        W.put(b, (x, y0 + 1, z), CHISELED)
        for y in range(y0 + 2, top):
            W.put(b, (x, y, z), QUARTZ_PILLAR, {'axis': 'y'})
        W.put(b, (x, top, z), CHISELED)
        W.stair(b, (x, top + 1, z), A.STEP, d, half='bottom') if b.get((x, top + 1, z)) is None else None


def _window(b, base, direction, height, podium):
    if podium:
        A.cut_arch(b, base, direction, 3, height + 1, fill=A.BLUE, depth=1)
    else:
        A.cut_arch(b, base, direction, 1, height, fill=A.PANE, depth=1)


def grand_staircase(b):
    """From the plaza (walk 3) over the front moat up to the podium (walk 11), totems on both
    cheeks; the steps over the moat stand on an arch that clears the water."""
    x0, x1 = STAIR_X
    for i in range(8):
        z = STAIR_FOOT_Z - i
        y = 3 + i
        for x in range(x0 - 1, x1 + 2):
            cheek = x in (x0 - 1, x1 + 1)
            lo = 5 if in_moat(x, z) else 3
            for yy in range(lo, y + (1 if cheek else 0)):
                W.put(b, (x, yy, z), A.WHITE if cheek else A.PACKED)
            if in_moat(x, z):
                W.stair(b, (x, lo - 1, z), A.STEP, 'south', half='top')
            if not cheek:
                W.stair(b, (x, y, z), A.STEP, 'north')
            else:
                W.slab(b, (x, y + 1, z), A.SLAB)
    # totem poles: on the plaza at the stair foot, on the cheeks, on the podium at the top
    for x in (x0 - 3, x1 + 3):
        totem(b, x, 3, STAIR_FOOT_Z + 2, 'south', 4)
        totem(b, x, 3, STAIR_FOOT_Z - 1, 'south', 4)
    for x in (x0 - 1, x1 + 1):
        totem(b, x, 3 + 4 + 1 + 1, STAIR_FOOT_Z - 4, 'south', 3)
    for x in (x0 - 1, x1 + 1):
        totem(b, x, 11, 30, 'south', 4)
    for x in (x0 - 4, x1 + 4):
        totem(b, x, 11, 31, 'south', 3)


def throne_hall(b):
    hx0, hx1, hz0, hz1 = HALL
    # hollow tier two's interior and a barrel vault up into tier three
    for x in range(hx0, hx1 + 1):
        for z in range(hz0, hz1 + 1):
            border = x in (hx0, hx1) or z in (hz0, hz1)
            runner = abs(x - CX) <= 1
            W.put(b, (x, 10, z), A.WHITE if border else (A.TRIM if runner else A.PACKED))
            for y in range(11, 19):
                W.put(b, (x, y, z), A.AIR)
    vx0, vx1, vz0, vz1 = 16, 40, 12, 25
    half = (vz1 - vz0) / 2.0
    cz = (vz0 + vz1) / 2.0
    for x in range(vx0, vx1 + 1):
        for z in range(vz0, vz1 + 1):
            u = (z - cz) / (half + 0.5)
            hgt = int(round(5 * math.sqrt(max(0.0, 1 - u * u))))
            for y in range(19, 19 + hgt):
                W.put(b, (x, y, z), A.AIR)
            if (x - vx0) % 3 == 0 and hgt > 0:
                W.bone(b, (x, 19 + hgt - 1, z), 'z')
    # the entrance: a tall pointed arch through tier two's front, a carving over it
    A.cut_arch(b, (CX, 11, 29), 'south', 7, 7, depth=3)
    W.facing(b, (CX, 18, 29), 'avatarbending:carved_ice_wave', 'south')
    # the arch on four whale-bone pillars, a pointed bone arch between each pair
    px0, px1, pz0, pz1 = CX - 6, CX + 6, 15, 22
    for x, z in ((px0, pz0), (px1, pz0), (px0, pz1), (px1, pz1)):
        for y in range(11, 17):
            W.bone(b, (x, y, z))
        W.put(b, (x, 11, z), A.BLUE)
    # pointed whale-bone arches rising into the vault: front and back between the pillar pairs,
    # and along both sides; only the rib itself, so the curve reads against the vault
    def soffit(u, half):
        return 16 + int(round(6 * (1 - (abs(u) / float(half)) ** 1.5)))
    for z in (pz0, pz1):
        prev = None
        for x in range(px0, px1 + 1):
            y = soffit(x - CX, 6)
            lo = y if prev is None else min(y, prev + 1) if x <= CX else y
            for yy in range(min(y, prev) if prev is not None else y, max(y, prev if prev is not None else y) + 1):
                W.bone(b, (x, yy, z), 'x')
            prev = y
    cz = (pz0 + pz1) / 2.0
    for x in (px0, px1):
        prev = None
        for z in range(pz0, pz1 + 1):
            y = 16 + int(round(3 * (1 - (abs(z - cz) / 3.5) ** 1.5)))
            for yy in range(min(y, prev) if prev is not None else y, max(y, prev if prev is not None else y) + 1):
                W.bone(b, (x, yy, z), 'z')
            prev = y
    # the chief's dais under the arch
    for x in range(CX - 3, CX + 4):
        for z in range(pz0 + 1, pz0 + 4):
            W.put(b, (x, 11, z), A.WHITE)
    W.stair(b, (CX, 12, pz0 + 1), A.STEP, 'north')
    W.stair(b, (CX - 1, 12, pz0 + 1), A.STEP, 'east')
    W.stair(b, (CX + 1, 12, pz0 + 1), A.STEP, 'west')
    # the waterfall behind the arch: a source in a niche of the back wall falls into a rimmed
    # basin sunk into the floor
    fx, fz = FALL
    W.water(b, (fx, 21, hz0 - 1))
    W.put(b, (fx, 22, hz0 - 1), A.BLUE)
    W.seal_cell(b, (fx, 21, hz0 - 1), A.BLUE)
    for y in range(11, 21):
        W.put(b, (fx, y, fz - 1), 'minecraft:water', {'level': '8'})
    W.put(b, (fx, 21, fz - 1), 'minecraft:water', {'level': '1'})
    for x in range(fx - 1, fx + 2):
        for z in (fz - 1, fz):
            W.water(b, (x, 10, z))
            W.put(b, (x, 9, z), 'minecraft:sea_lantern' if (x, z) == (fx, fz) else A.PACKED)
        W.slab(b, (x, 11, fz + 1), A.SLAB)
    for z in (fz - 1, fz):
        W.slab(b, (fx - 2, 11, z), A.SLAB)
        W.slab(b, (fx + 2, 11, z), A.SLAB)
    for y in range(11, 21):                   # blue-ice niche lining behind the fall
        for x in (fx - 1, fx + 1):
            W.put(b, (x, y, hz0 - 1), A.BLUE)
    # insignia carvings: either side of the falling water, never in its column (AM-16)
    for x in (fx - 4, fx + 4):
        W.facing(b, (x, 15, hz0 - 1), 'avatarbending:carved_ice_moon', 'south')
        W.facing(b, (x, 13, hz0 - 1), 'avatarbending:carved_ice_wave', 'south')
    for z in (14, 23):
        W.facing(b, (hx0 - 1, 14, z), 'avatarbending:carved_ice_ancestor', 'east')
        W.facing(b, (hx1 + 1, 14, z), 'avatarbending:carved_ice_ancestor', 'west')
    # two cauldron-shaped ice sculptures: a round bowl of stairs and slabs on a stem and foot
    for cx in (hx0 + 4, hx1 - 4):
        _cauldron(b, cx, 19)
    # light: lanterns on the floor by the pillars and along the walls
    for x, z in ((px0 + 1, pz1 + 1), (px1 - 1, pz1 + 1), (hx0 + 1, hz1 - 1), (hx1 - 1, hz1 - 1),
                 (hx0 + 1, hz0 + 1), (hx1 - 1, hz0 + 1), (CX - 3, hz1 - 1), (CX + 3, hz1 - 1)):
        W.lantern(b, (x, 11, z))
    W.chest(b, (hx0 + 1, 11, 23), 'east', ADEPT_PALACE)
    W.chest(b, (hx1 - 1, 11, 23), 'west', ADEPT_PALACE)


def _out(dx, dz):
    if abs(dx) >= abs(dz):
        return 'east' if dx > 0 else 'west'
    return 'south' if dz > 0 else 'north'


def _cauldron(b, cx, cz, y=11):
    """A round ice bowl on a stem: a stepped foot, a stem, a flared neck of upside-down stairs,
    an octagonal bowl whose underside curves in (stairs) and whose rim is slab-thin."""
    # foot: plus of packed ice, quartz-slab corners
    for dx, dz in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        W.put(b, (cx + dx, y, cz + dz), A.PACKED)
    for dx, dz in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        W.slab(b, (cx + dx, y, cz + dz), A.SLAB)
    W.put(b, (cx, y + 1, cz), A.BLUE)                          # stem
    W.put(b, (cx, y + 2, cz), A.BLUE)                          # neck: flares out on stairs
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        W.stair(b, (cx + dx, y + 2, cz + dz), A.STEP, _out(dx, dz), half='top')
    # the bowl, an octagon of radius 2.5
    cells = [(dx, dz) for dx in range(-2, 3) for dz in range(-2, 3) if dx * dx + dz * dz <= 6.25]
    for dx, dz in cells:
        p = (cx + dx, y + 3, cz + dz)
        inner = abs(dx) <= 1 and abs(dz) <= 1
        if inner:
            W.put(b, p, A.BLUE)
        elif abs(dx) == 2 and abs(dz) == 1 or abs(dx) == 1 and abs(dz) == 2:
            W.slab(b, p, A.SLAB, 'top')                        # the rounded diagonal shoulders
        else:
            W.stair(b, p, A.STEP, _out(dx, dz), half='top')
        if not inner:                                          # the wall, one block high
            if abs(dx) == 2 and abs(dz) == 1 or abs(dx) == 1 and abs(dz) == 2:
                W.stair(b, (p[0], y + 4, p[2]), A.STEP, _out(dx, dz), half='bottom')
            else:
                W.put(b, (p[0], y + 4, p[2]), A.PACKED)
    W.slab(b, (cx, y + 4, cz), A.SLAB)                         # the offering in the bowl
    for dx, dz in ((0, 1), (0, -1), (1, 0), (-1, 0)):          # a crest on each rim point
        W.slab(b, (cx + 2 * dx, y + 5, cz + 2 * dz), A.SLAB)


def pipes(b):
    """Whale-bone pipes from the podium walls, each pouring a waterfall into the moat."""
    x0, x1, z0, z1, _, _ = TIERS[0]
    spouts = []
    for x in (10, 15, 41, 46):
        spouts.append(((x, z1 + 1), (x, z1 + 2), 'z'))
        spouts.append(((x, z0 - 1), (x, z0 - 2), 'z'))
    for z in (11, 25):
        spouts.append(((x0 - 1, z), (x0 - 2, z), 'x'))
        spouts.append(((x1 + 1, z), (x1 + 2, z), 'x'))
    for (ax, az), (bx, bz), axis in spouts:
        W.bone(b, (ax, 8, az), axis)
        W.bone(b, (bx, 8, bz), axis)
        W.water(b, (bx, 7, bz))
        W.seal_cell(b, (bx, 7, bz), A.BLUE, below=False)    # a blue-ice spout cradle holds the source
        for y in range(3, 7):
            W.put(b, (bx, y, bz), 'minecraft:water', {'level': '8'})
        assert in_moat(bx, bz), (bx, bz)


def towers(b):
    x0, x1, z0, z1, _, _ = TIERS[0]
    for x, z in ((8, 8), (48, 8), (8, 29), (48, 29)):
        A.tower(b, x, 11, z, 1, 14, 31 + x + z, spire_h=8)
    for x, z in ((16, 12), (40, 12), (16, 25), (40, 25)):
        A.tower(b, x, 26, z, 1, 9, 47 + x + z, spire_h=7)
    # the crown: a drum with arched windows, a dome, a slender spire
    cx, cz = CX, 18
    for dx, dz in A.disc(4):
        for y in range(35, 40):
            ringc = (dx, dz) in set(A.ring(4))
            if ringc:
                W.put(b, (cx + dx, y, cz + dz), A.TRIM if y == 39 else (A.PACKED if y == 35 else A.SNOW))
            else:
                W.put(b, (cx + dx, y, cz + dz), A.AIR)
    for d in A.DIRS:
        fx, fz = A.DIRS[d]
        A.cut_arch(b, (cx + fx * 4, 36, cz + fz * 4), d, 1, 3, fill=A.PANE)
    top = A.dome(b, cx, 40, cz, 4, 4, ribs=True, finial=False)
    A.tower(b, cx, top + 1, cz, 1, 4, 99, spire_h=9, balcony=False)


def palace_piece():
    b, entities = {}, []
    plaza(b)
    pyramid(b)
    throne_hall(b)
    grand_staircase(b)
    pipes(b)
    towers(b)
    return b, entities


def armory_piece():
    b, entities = {}, []
    sx, sy, sz = ARMORY_SIZE
    # ground: the hall's floor and the yard
    for x in range(sx):
        for z in range(sz):
            W.put(b, (x, 0, z), A.SNOW if z > 12 else A.PACKED)
    A.hall(b, 0, 1, 0, sx - 1, 12, 6, 21, vault_h=5)
    # the doors, onto the yard
    A.cut_arch(b, (sx // 2, 1, 12), 'south', 3, 4, depth=1)
    W.facing(b, (sx // 2, 5, 12), 'avatarbending:carved_ice_wave', 'south')
    for x in (3, 16):
        A.cut_arch(b, (x, 2, 12), 'south', 1, 3, fill=A.PANE)
    # the war-planning table
    W.fill(b, 7, 1, 4, 12, 1, 6, 'minecraft:spruce_planks')
    W.put(b, (9, 2, 5), 'minecraft:cartography_table')
    W.put(b, (10, 2, 5), 'minecraft:cartography_table')
    for x in (6, 13):
        W.stair(b, (x, 1, 5), 'minecraft:spruce_stairs', 'east' if x == 6 else 'west')
    W.lantern(b, (9, 1, 8))
    W.lantern(b, (2, 1, 2))
    W.lantern(b, (17, 1, 2))
    # weapon racks: item frames on the north wall (Plan B weapons) over a spruce shelf
    weapons = ['avatarbending:bone_spear', 'avatarbending:water_tribe_axe',
               'avatarbending:whale_tooth_scimitar', 'avatarbending:whale_tooth_machete',
               'avatarbending:boomerang', 'avatarbending:bone_spear']
    for i, item in enumerate(weapons):
        entities.append(W.item_frame(2 + i * 3, 3, 1, 'south', item))
        W.slab(b, (2 + i * 3, 1, 1), 'minecraft:spruce_slab')
    # captured Fire Nation uniforms on stands (C-17)
    for x in (2, 4, 15, 17):
        entities.append(W.armor_stand(x, 1, 9, 180.0, [
            W.dyed('minecraft:leather_boots', FIRE_NATION_RED),
            W.dyed('minecraft:leather_leggings', FIRE_NATION_RED),
            W.dyed('minecraft:leather_chestplate', FIRE_NATION_RED),
            W.dyed('minecraft:leather_helmet', 0x2B2B2B)]))
    W.chest(b, (18, 1, 6), 'west', ADEPT_ARMORY)
    # the training yard: a sparring ring, hay-bale targets, a low wall with a gate
    cx, cz = sx // 2, 21
    for dx, dz in A.ring(4):
        W.put(b, (cx + dx, 0, cz + dz), A.TRIM)
    for dx, dz in A.disc(3):
        W.put(b, (cx + dx, 0, cz + dz), A.PACKED)
    for x in range(sx):
        for z in range(13, sz):
            if x in (0, sx - 1) or z == sz - 1:
                W.put(b, (x, 1, z), A.SNOW)
                W.put(b, (x, 2, z), A.PACKED if (x + z) % 2 else A.AIR)
    for x in range(sx // 2 - 1, sx // 2 + 2):
        W.put(b, (x, 1, sz - 1), A.AIR)
        W.put(b, (x, 2, sz - 1), A.AIR)
    for x, z in ((3, 16), (3, 25), (16, 16), (16, 25)):
        W.put(b, (x, 1, z), 'minecraft:hay_block', {'axis': 'y'})
        W.put(b, (x, 2, z), 'minecraft:target')
    for z in (18, 21, 24):                   # spear racks: fence rails with a lantern
        for x in (1,):
            W.put(b, (x + 0, 1, z), 'minecraft:spruce_fence')
    return b, entities


def check_palace(b):
    totems = sum(1 for v in b.values() if v[0] == 'avatarbending:totem_pole')
    assert totems >= 12, totems
    W.assert_at_least(b, 'palace', 'minecraft:bone_block', 30)
    chests = [v[2]['LootTable'] for v in b.values() if v[0] == 'minecraft:chest']
    assert chests and all(c == ADEPT_PALACE for c in chests), chests
    # AM-16: no carving in the waterfall's column
    for (x, y, z), v in b.items():
        if v[0].startswith('avatarbending:carved_ice_') and (x, z) in ((FALL[0], FALL[1] - 1),
                                                                         (FALL[0], HALL[2] - 1)):
            raise AssertionError('carving %s sits in the waterfall column' % ((x, y, z),))
    base = TIERS[0]
    assert 45 <= base[1] - base[0] + 1 <= 55, 'palace base must be 45-55 wide'
    assert len(TIERS) >= 4


def main():
    palace, pal_entities = palace_piece()
    W.auto_connect(palace)
    W.assert_no_melting(palace, 'palace')
    W.assert_water_contained(palace, PALACE_SIZE, 'palace')
    check_palace(palace)
    W.assert_surfaces_lit(palace, PALACE_SIZE, 3, 3, 53, 34, 'palace moat', minimum=11,
                          water_only=True)
    W.print_census(palace, 'agna_qela_palace', top=16)
    W.save(os.path.join(W.PIECES, 'agna_qela_palace.nbt'), palace, PALACE_SIZE, pal_entities)
    armory, arm_entities = armory_piece()
    W.auto_connect(armory)
    W.assert_no_melting(armory, 'armory')
    W.assert_at_least(armory, 'armory', 'minecraft:bone_block', 40)
    chests = [v[2]['LootTable'] for v in armory.values() if v[0] == 'minecraft:chest']
    assert chests == [ADEPT_ARMORY], chests
    W.print_census(armory, 'agna_qela_armory', top=12)
    W.save(os.path.join(W.PIECES, 'agna_qela_armory.nbt'), armory, ARMORY_SIZE, arm_entities)


if __name__ == '__main__':
    main()
