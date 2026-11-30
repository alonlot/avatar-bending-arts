"""The Spirit Oasis, inside Agna Qel'a (water spec sections 3 and 6; Task 11; AM-18, AM-21).

Canon: a secluded cove at the base of a waterfall behind the chief's temple, perpetually warm,
verdant and tropical despite the surrounding ice; a Chinese garden -- enclosed walls, pond, rock
works, trees and flowers, a moon gate and a moon bridge; Tui (white, black forehead mark) and La
(black, white mark) circle the pond. Offerings are placed beneath the gate on a full moon; the
vial of Spirit Oasis water comes from here once (Plan B's spirit_oasis_spring).

Here: a walled pocket at the foot of a tall ice cliff (the piece's own north wall, 2 thick),
the cliff's waterfall pouring into a plunge pool that feeds the pond; an arched white moon bridge
over the pond's waist; jungle and azalea trees, flowers, moss, rock works, lily pads; the moon
gate -- a round aperture in a white quartz ring, its four diagonal steps rounded by the
moon_gate_arc blocks -- in the south wall, opening onto the palace's rear terrace in the city
(AM-18), with the offering threshold just inside it.

"Never freezes" (ruling C-5): vanilla freezes water and settles snow only where block light < 10,
so invisible light blocks (level 15) sit above every canopy, along the bridge and on a grid in
the open garden. The script's light estimate proves it before writing, and the GameTest proves it
with the real snowy-plains biome logic. No ice and no snow layer anywhere in this piece; every
wall top is packed ice or quartz (the GameTest skips those as roofs).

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

SIZE = (41, 34, 17)
POND_CENTER = (21, 8)
POND_RX, POND_RZ = 9.5, 4.6
KOI_RADIUS = 3.0
GATE_X, GATE_CY, GATE_R = 20, 6, 3          # the moon gate: centre x, centre y, radius
THRESHOLD = (GATE_X, 3, SIZE[2] - 2)
CLIFF_TOP = 33
WALL_TOP = 7
FALL_X = 29                                  # the waterfall column
GROUND = [('minecraft:moss_block', 5), ('minecraft:grass_block', 2)]
FLOWERS = ['minecraft:blue_orchid', 'minecraft:allium', 'minecraft:azure_bluet',
           'minecraft:lily_of_the_valley', 'minecraft:oxeye_daisy', 'minecraft:fern',
           'minecraft:grass', 'minecraft:cornflower']
SPRING = 'avatarbending:spirit_oasis_spring'


def in_pond(x, z):
    if ((x - POND_CENTER[0]) / POND_RX) ** 2 + ((z - POND_CENTER[1]) / POND_RZ) ** 2 <= 1.0:
        return True
    # the plunge pool under the waterfall and the stream into the pond
    return (FALL_X - 1 <= x <= FALL_X + 1 and 2 <= z <= 4)


def in_gate(x, y):
    dx, dy = x - GATE_X, y - GATE_CY
    return dx * dx + dy * dy <= GATE_R * GATE_R + GATE_R * 0.8


def cliff_top(x):
    """A jagged ice-cliff crest: two incommensurate waves, never a regular crenellation."""
    return CLIFF_TOP - int(round(4 + 2.5 * math.sin(x * 0.29) + 1.5 * math.sin(x * 0.83 + 1)))


def walls(b):
    """Packed-ice walls 7 high (low enough that the green shows over them from the terraces);
    the north wall is the cove's ice cliff, two thick, its crest jagged and banded with wavy
    strata of blue ice."""
    sx, _, sz = SIZE
    for x in range(sx):
        for z in range(sz):
            if z <= 1:
                top = cliff_top(x) - (3 if z == 1 else 0)
                for y in range(0, top + 1):
                    stratum = (y + int(round(2 * math.sin(x / 5.0)))) % 8 == 0 and 4 < y < top
                    W.put(b, (x, y, z), 'minecraft:blue_ice' if stratum else 'minecraft:packed_ice')
            elif x in (0, sx - 1) or z == sz - 1:
                for y in range(0, WALL_TOP):
                    W.put(b, (x, y, z), 'minecraft:light_blue_concrete' if y == WALL_TOP - 2
                          else 'minecraft:packed_ice')
                W.put(b, (x, WALL_TOP, z), 'minecraft:packed_ice')


def garden(b):
    sx, _, sz = SIZE
    for x in range(1, sx - 1):
        for z in range(2, sz - 1):
            W.put(b, (x, 0, z), 'minecraft:dirt')
            if in_pond(x, z):
                W.put(b, (x, 0, z), 'minecraft:clay')
                W.water(b, (x, 1, z))
                W.water(b, (x, 2, z))
            else:
                W.put(b, (x, 1, z), 'minecraft:dirt')
                W.put(b, (x, 2, z), W.tex(GROUND, x, 2, z, 51))
                if W.noise(x, 3, z, 52) < 0.38 and z < sz - 3:
                    W.put(b, (x, 3, z), FLOWERS[int(W.noise(x, 4, z, 53) * len(FLOWERS))])
    for x, z in ((15, 6), (25, 10), (18, 11), (27, 6)):      # lily pads
        if in_pond(x, z):
            W.put(b, (x, 3, z), 'minecraft:lily_pad')
    # rock works: mossy boulders with a dripleaf beside the water
    for x, z, h in ((5, 10, 3), (6, 11, 2), (36, 5, 3), (35, 6, 2), (33, 12, 2), (9, 4, 2)):
        for y in range(3, 3 + h):
            W.put(b, (x, y, z), 'minecraft:mossy_cobblestone' if y < 2 + h else 'minecraft:moss_block')
    # a stone-flag path from the gate to the bridge
    for z in range(11, sz - 1):
        for x in (GATE_X - 1, GATE_X, GATE_X + 1):
            if not in_pond(x, z):
                W.put(b, (x, 2, z), 'minecraft:smooth_stone' if (x + z) % 2 else 'minecraft:calcite')
                W.put(b, (x, 3, z), 'minecraft:air')


def tree(b, x, z, kind, height):
    """Tropical trees: jungle (log + jungle leaves, a broad two-layer crown) or azalea."""
    log = 'minecraft:jungle_log' if kind == 'jungle' else 'minecraft:oak_log'
    for y in range(3, 3 + height):
        W.log(b, (x, y, z), log)
    top = 3 + height
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            for dy, reach in ((-2, 3), (-1, 3), (0, 2)):
                if abs(dx) + abs(dz) > reach or (dy < 0 and dx == 0 and dz == 0):
                    continue
                if dy == -2 and abs(dx) + abs(dz) < 2:
                    continue
                if kind == 'jungle':
                    leaf = 'minecraft:jungle_leaves'
                elif W.noise(x + dx, top + dy, z + dz, 54) < 0.4:
                    leaf = 'minecraft:flowering_azalea_leaves'
                else:
                    leaf = 'minecraft:azalea_leaves'
                p = (x + dx, top + dy, z + dz)
                if 1 <= p[0] <= SIZE[0] - 2 and 2 <= p[2] <= SIZE[2] - 2:
                    W.leaves(b, p, leaf)
    if kind == 'jungle':                    # vines hanging from the crown
        for dx, dz in ((3, 0), (-3, 0), (0, 3), (0, -3)):
            for k in range(1, 3):
                p = (x + dx, top - 2 - k, z + dz)
                side = {(3, 0): 'west', (-3, 0): 'east', (0, 3): 'north', (0, -3): 'south'}[(dx, dz)]
                if 1 <= p[0] <= SIZE[0] - 2 and 2 <= p[2] <= SIZE[2] - 2 and p not in b:
                    props = {'up': 'false', 'north': 'false', 'south': 'false', 'east': 'false',
                             'west': 'false'}
                    # a vine hangs from the leaf above it
                    props['up'] = 'true'
                    W.put(b, p, 'minecraft:vine', props)
    for dx, dz in ((0, 0), (2, 0), (-2, 0), (0, 2), (0, -2)):
        p = (x + dx, top + 1, z + dz)
        if 1 <= p[0] <= SIZE[0] - 2 and 2 <= p[2] <= SIZE[2] - 2:
            W.light(b, p)


def moon_gate(b):
    """A round aperture in a white quartz ring; the four diagonal steps of the circle are
    rounded by moon_gate_arc blocks (each rounds the corner of the opening it names, as seen
    from the front it faces -- south, onto the palace terrace)."""
    z = SIZE[2] - 1
    for x in range(GATE_X - 6, GATE_X + 7):
        for y in range(2, 12):
            dx, dy = x - GATE_X, y - GATE_CY
            d = math.sqrt(dx * dx + dy * dy)
            if in_gate(x, y):
                W.put(b, (x, y, z), 'minecraft:air')
            elif d <= GATE_R + 1.9:
                W.put(b, (x, y, z), 'minecraft:quartz_block')
                if d > GATE_R + 0.9:
                    W.put(b, (x, y, z + 0), 'minecraft:quartz_block')
    for x in range(GATE_X - 1, GATE_X + 2):
        W.put(b, (x, 2, z), 'minecraft:smooth_quartz')
    arcs = {(-2, 2): 'upper_left', (2, 2): 'upper_right', (-2, -2): 'lower_left', (2, -2): 'lower_right'}
    for (dx, dy), corner in arcs.items():
        W.facing(b, (GATE_X + dx, GATE_CY + dy, z), 'avatarbending:moon_gate_arc', 'south',
                 {'corner': corner})
    W.put(b, THRESHOLD, 'avatarbending:moon_gate_threshold')


def moon_bridge(b):
    """An arched white bridge across the pond's waist (north-south), high enough for the koi."""
    x0 = 15
    zs = list(range(1, SIZE[2] - 1))
    span = [z for z in zs if in_pond(x0, z) or in_pond(x0 + 1, z)]
    z0, z1 = min(span) - 1, max(span) + 1
    for z in range(z0, z1 + 1):
        rise = round(2.2 * math.sin(math.pi * (z - z0) / (z1 - z0)))
        y = 3 + rise
        for x in (x0, x0 + 1):
            if y > 3:
                W.put(b, (x, y - 1, z), 'minecraft:smooth_quartz')
            W.slab(b, (x, y, z), 'minecraft:smooth_quartz_slab')
        for x in (x0 - 1, x0 + 2):           # low white rails
            W.put(b, (x, y, z), 'minecraft:quartz_slab', {'type': 'bottom', 'waterlogged': 'false'})
        W.light(b, (x0 - 1, y + 2, z))
        W.light(b, (x0 + 2, y + 2, z))


def waterfall(b):
    """The cove's waterfall: a source in a notch near the cliff top, falling into the plunge pool."""
    top = CLIFF_TOP - 4
    W.water(b, (FALL_X, top, 1))
    W.put(b, (FALL_X, top + 1, 1), 'minecraft:packed_ice')
    for y in range(top - 1, 2, -1):
        W.put(b, (FALL_X, y, 2), 'minecraft:water', {'level': '8'})
    W.put(b, (FALL_X, top, 2), 'minecraft:water', {'level': '1'})
    for x in (FALL_X - 1, FALL_X + 1):       # the notch is cut into the cliff face
        for y in range(top - 1, top + 2):
            W.put(b, (x, y, 1), 'minecraft:blue_ice')


def light_grid(b):
    sx, _, sz = SIZE
    for x in range(2, sx - 1, 4):
        for z in range(3, sz - 1, 4):
            p = (x, 3, z)
            if p not in b or b[p][0] in FLOWERS or b[p][0] == 'minecraft:air':
                W.light(b, p)


def patch_lights(b, minimum=11):
    """Add a light block over any interior surface the grid leaves below `minimum`, until none."""
    sx, _, sz = SIZE
    for _ in range(6):
        lit = W.light_map(b, SIZE)
        tops = {}
        for (x, y, z), v in b.items():
            if 1 <= x <= sx - 2 and 2 <= z <= sz - 2 and v[0] not in ('minecraft:air', 'minecraft:light'):
                tops[(x, z)] = max(tops.get((x, z), -1), y)
        added = 0
        for (x, z), top in sorted(tops.items()):
            name = b[(x, top, z)][0]
            probe = (x, top, z) if name == 'minecraft:water' else (x, top + 1, z)
            if lit.get(probe, 0) >= minimum:
                continue
            for y in range(top + 1, top + 4):
                if (x, y, z) not in b or b[(x, y, z)][0] == 'minecraft:air':
                    W.light(b, (x, y, z))
                    added += 1
                    break
        if not added:
            return


def koi():
    """Tui and La, spawned at the pond's centre; each circles it."""
    cx, cz = POND_CENTER
    return [W.entity(cx + 0.5, 1.2, cz + 0.5, {
                'id': 'avatarbending:spirit_koi', 'Variant': variant, 'Radius': KOI_RADIUS,
                'Phase': phase, 'PersistenceRequired': True})
            for variant, phase in ((0, 0.0), (1, math.pi))]


def piece():
    b = {}
    walls(b)
    garden(b)
    for x, z, kind, h in ((4, 5, 'jungle', 8), (37, 11, 'jungle', 6), (9, 12, 'azalea', 4),
                          (33, 4, 'azalea', 4), (27, 13, 'azalea', 3), (12, 3, 'azalea', 3),
                          (3, 13, 'azalea', 3), (36, 3, 'jungle', 7)):
        tree(b, x, z, kind, h)
    moon_gate(b)
    moon_bridge(b)
    waterfall(b)
    W.put(b, (POND_CENTER[0] + 2, 2, POND_CENTER[1] + int(POND_RZ) + 1), SPRING)
    light_grid(b)
    patch_lights(b)
    return b, koi()


def check(b):
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:moon_gate_threshold') == 1
    assert sum(1 for v in b.values() if v[0] == 'avatarbending:moon_gate_arc') == 4
    assert sum(1 for v in b.values() if v[0] == SPRING) == 1
    W.assert_absent(b, 'spirit oasis', ('minecraft:ice', 'minecraft:snow'))
    W.assert_absent({p: v for p, v in b.items() if 1 <= p[0] <= SIZE[0] - 2 and 2 <= p[2] <= SIZE[2] - 2},
                    'spirit oasis interior', ('blue_ice',))
    # AM-18: the gate opens onto open ground: the cells south of it are outside the piece
    # (the palace terrace in the city); inside, the threshold has air above it.
    assert b.get((THRESHOLD[0], THRESHOLD[1] + 1, THRESHOLD[2]), ('minecraft:air',))[0] == 'minecraft:air'


def main():
    b, entities = piece()
    check(b)
    W.assert_surfaces_lit(b, SIZE, 1, 3, SIZE[0] - 2, SIZE[2] - 2, 'spirit oasis', minimum=11)
    W.print_census(b, 'spirit_oasis', top=14)
    W.save(os.path.join(W.PIECES, 'spirit_oasis.nbt'), b, SIZE, entities)


if __name__ == '__main__':
    main()
