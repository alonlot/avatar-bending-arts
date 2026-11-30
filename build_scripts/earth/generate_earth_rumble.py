"""Earth Rumble arena -- the rare underground tournament cavern (earth spec 4, "Earth Rumble
Arena"), with its Gaoling marketplace and a walled noble estate on the surface above.

    python build_scripts/earth/generate_earth_rumble.py            # ship the template
    python build_scripts/earth/generate_earth_rumble.py --review   # + review sections

Writes src/main/resources/data/avatarbending/structures/earth/earth_rumble.nbt (one rigid
jigsaw start piece, 96 x H x 96) and docs/superpowers/sdd/earth-world/npc_spawns/earth_rumble.json.
With --review it also writes cut-away review sections under build/earth_review/.

Canon carried into blocks (wiki *Earth Rumble*, *Gaoling*, *Beifong estate*):
  * an enormous cavern hollowed out of deepslate and tuff -- a rounded-square bowl under a high
    rock dome, rough walls, dripstone hanging from the roof -- reached by a stair shaft that
    winds down from a pavilion in a Gaoling marketplace above (ornately decorated shopfronts:
    upturned-eave roofs, awnings, banners, stalls) with an expansive walled estate on the
    outskirts (walls, gatehouse, courtyard garden with a pond, several halls under green roofs
    with gold ridges);
  * a raised square ring of polished andesite and smooth stone, one block proud of the cavern
    floor, encircled by a recessed pit two blocks down, rubble and thrown boulders in the pit;
  * concentric tiers of stone brick stairs and slabs cut back into the cavern wall, the
    innermost rows deliberately built cracked and broken (the front rows are regularly
    destroyed by rocks flying out of the ring);
  * verdant froglights hung from the dome on chains (the closest vanilla read for glowing green
    crystals) with glow lichen and amethyst clusters massed around their anchors, plus crystal
    outcrops in the walls;
  * the host's booth at the top of the north tiers, under a green roof, with the Earth Kingdom
    emblem and the Adept scroll chests;
  * a back passage large enough for a badgermole, under the south tiers, out to the template
    edge -- how the ring gets cleared between bouts.

Vertical layout: local y = GROUND is the marketplace ground layer; the structure JSON sets
start_height -GROUND so that layer sits on the surface. Everything below is the cavern. Cells the
script does not list keep the terrain (natural rock between the dome shell and the plaza).
Coordinates: x east, z south.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from earth_nbt import (REVIEW, ROOT, air, chain, chest, emblem, fill, fill_tex, lantern, noise,
                       put, section, slab, stair, tex, write_structure)

N = 96                 # footprint 96 x 96
C = 48                 # cavern centre (x and z)
FLOOR = 6              # cavern floor block y (walk level FLOOR+1)
RC = 44                # cavern wall radius (superellipse norm) up to SPRING
SPRING = FLOOR + 12    # where the walls start to curve into the dome
PEAK = FLOOR + 37      # highest air y of the dome
SHELL = 3              # rock shell thickness written round the void
GROUND = 49            # marketplace ground block y
TOP = GROUND + 12      # air cleared over the whole plaza up to here
RING = 10              # ring half-width: x/z C-10..C+10 (21 x 21)
PIT = 14               # pit outer half-width (a 4-wide pit band round the ring)
TIER0 = 18             # norm of the front row
TIERS = 10             # seat rows, each 2 deep and 1 high
CONC = FLOOR + TIERS   # concourse floor block y (walk level CONC+1) behind the top row
LOOT = 'avatarbending:chests/earth_rumble_adept'

CAVE = [('minecraft:deepslate', 5), ('minecraft:tuff', 4), ('minecraft:cobbled_deepslate', 1)]
FLOOR_MIX = [('minecraft:tuff', 4), ('minecraft:deepslate', 2), ('minecraft:gravel', 1)]
PIT_MIX = [('minecraft:gravel', 3), ('minecraft:tuff', 2), ('minecraft:cobbled_deepslate', 1)]
SEAT = 'minecraft:stone_brick_stairs'
SEAT_SLAB = 'minecraft:stone_brick_slab'
BRICKS = [('minecraft:stone_bricks', 6), ('minecraft:cracked_stone_bricks', 1)]
BROKEN = [('minecraft:cracked_stone_bricks', 4), ('minecraft:cobblestone', 2),
          ('minecraft:tuff', 1), ('minecraft:andesite', 1)]
BOULDER = [('minecraft:tuff', 3), ('minecraft:andesite', 2), ('minecraft:cobblestone', 1),
           ('minecraft:cobbled_deepslate', 1)]
PAVING = [('minecraft:stone_bricks', 5), ('minecraft:polished_andesite', 3),
          ('minecraft:andesite', 2), ('minecraft:cracked_stone_bricks', 1)]
GRASS = [('minecraft:grass_block', 8), ('minecraft:coarse_dirt', 1)]

NPC_SPAWNS = []


def npc(role, x, y, z, note):
    NPC_SPAWNS.append({'role': role, 'pos': [x, y, z], 'note': note})


# --- small helpers -----------------------------------------------------------------------------

def norm(dx, dz, p=4):
    """Superellipse norm: p=4 is a rounded square that follows the square ring."""
    return (abs(dx) ** p + abs(dz) ** p) ** (1.0 / p)


def smooth(x, y, z, scale, salt):
    """Trilinear value noise 0..1 at the given lattice scale -- for blobby, not speckled, texture."""
    fx, fy, fz = x / scale, y / scale, z / scale
    ix, iy, iz = math.floor(fx), math.floor(fy), math.floor(fz)
    tx, ty, tz = fx - ix, fy - iy, fz - iz
    tx, ty, tz = (t * t * (3 - 2 * t) for t in (tx, ty, tz))
    acc = 0.0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (tx if dx else 1 - tx) * (ty if dy else 1 - ty) * (tz if dz else 1 - tz)
                acc += w * noise(ix + dx, iy + dy, iz + dz, salt)
    return acc


FACE = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}
CW = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}
CCW = {v: k for k, v in CW.items()}
OPP = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def is_air(b, p):
    v = b.get(p)
    return v is None or v[0] == 'minecraft:air'


def leaves(b, pos, name='minecraft:oak_leaves'):
    put(b, pos, name, {'distance': '1', 'persistent': 'true', 'waterlogged': 'false'})


def log(b, pos, name='minecraft:spruce_log', axis='y'):
    put(b, pos, name, {'axis': axis})


def trapdoor(b, pos, name, facing, half='top', open_='false'):
    put(b, pos, name, {'facing': facing, 'half': half, 'open': open_, 'powered': 'false',
                       'waterlogged': 'false'})


def wall_banner(b, pos, color, facing):
    """facing = the direction the banner's face looks (away from the block it hangs on)."""
    put(b, pos, 'minecraft:%s_wall_banner' % color, {'facing': facing},
        {'id': 'minecraft:banner'})


def lichen(b, pos, faces):
    p = {s: 'false' for s in ('up', 'down', 'north', 'south', 'east', 'west')}
    for f in faces:
        p[f] = 'true'
    p['waterlogged'] = 'false'
    put(b, pos, 'minecraft:glow_lichen', p)


def amethyst(b, pos, facing, size='amethyst_cluster'):
    put(b, pos, 'minecraft:' + size, {'facing': facing, 'waterlogged': 'false'})


def dripstone(b, x, ytop, z, length):
    """A stalactite hanging from (x, ytop+1, z) down `length` blocks."""
    for i in range(length):
        y = ytop - i
        k = length - 1 - i        # 0 at the tip
        thick = 'tip' if k == 0 else 'frustum' if k == 1 else ('base' if i == 0 else 'middle')
        if length == 1:
            thick = 'tip'
        put(b, (x, y, z), 'minecraft:pointed_dripstone',
            {'thickness': thick, 'vertical_direction': 'down', 'waterlogged': 'false'})


# --- Earth Kingdom architecture: hip roofs with upturned eaves ---------------------------------

ROOFS = {
    # roof stairs, eave stairs, slab, ridge block, corner-tip ornament
    'green': ('minecraft:oxidized_cut_copper_stairs', 'minecraft:oxidized_cut_copper_stairs',
              'minecraft:oxidized_cut_copper_slab', 'minecraft:oxidized_cut_copper',
              'minecraft:oxidized_cut_copper_stairs'),
    'green_gold': ('minecraft:oxidized_cut_copper_stairs', 'minecraft:bamboo_mosaic_stairs',
                   'minecraft:bamboo_mosaic_slab', 'minecraft:bamboo_mosaic',
                   'minecraft:bamboo_mosaic_stairs'),
    'dark': ('minecraft:deepslate_tile_stairs', 'minecraft:deepslate_tile_stairs',
             'minecraft:deepslate_tile_slab', 'minecraft:deepslate_tiles',
             'minecraft:deepslate_tile_stairs'),
    'brown': ('minecraft:spruce_stairs', 'minecraft:dark_oak_stairs', 'minecraft:spruce_slab',
              'minecraft:dark_oak_planks', 'minecraft:dark_oak_stairs'),
    'gold': ('minecraft:bamboo_mosaic_stairs', 'minecraft:bamboo_mosaic_stairs',
             'minecraft:bamboo_mosaic_slab', 'minecraft:bamboo_mosaic',
             'minecraft:bamboo_mosaic_stairs'),
}


def hip_roof(b, x0, z0, x1, z1, y, kind='green', over=2, layers=None, flick=True, cap=True):
    """A hip roof over the wall footprint x0..x1 / z0..z1 whose lowest course sits at y,
    overhanging `over` blocks. Stairs face uphill (their tall back toward the ridge); the four
    corners lift (an extra stair one block up, tall side out, plus a raised slab beside it on
    each edge) -- the upturned eave. `layers` limits the courses (a skirt roof for a pagoda
    storey). Returns the y of the top course."""
    roof, eave, slab_n, ridge, tip = ROOFS[kind]
    X0, Z0, X1, Z1 = x0 - over, z0 - over, x1 + over, z1 + over
    k = 0
    top = y
    while True:
        a0, c0, a1, c1 = X0 + k, Z0 + k, X1 - k, Z1 - k
        if a1 < a0 or c1 < c0 or (layers is not None and k >= layers):
            break
        yy = y + k
        top = yy
        mat = eave if k == 0 else roof
        if a1 - a0 <= 1 or c1 - c0 <= 1:
            # ridge line (1 or 2 wide)
            for a in range(a0, a1 + 1):
                for c in range(c0, c1 + 1):
                    if a1 - a0 <= 0 or c1 - c0 <= 0:
                        put(b, (a, yy, c), ridge)
                    elif a1 - a0 == 1 and c1 - c0 >= 1 and c1 - c0 > a1 - a0:
                        stair(b, (a, yy, c), roof, 'east' if a == a0 else 'west')
                    else:
                        stair(b, (a, yy, c), roof, 'south' if c == c0 else 'north')
            if cap:
                along_x = (a1 - a0) >= (c1 - c0)
                if a1 - a0 <= 0 or c1 - c0 <= 0:
                    cells = [(a, c) for a in range(a0, a1 + 1) for c in range(c0, c1 + 1)]
                    for (a, c) in cells:
                        slab(b, (a, yy + 1, c), slab_n, 'bottom')
                    ends = [cells[0], cells[-1]]
                    if len(cells) > 2:
                        for (a, c) in ends:
                            o = ('west' if a == a0 else 'east') if along_x else \
                                ('north' if c == c0 else 'south')
                            stair(b, (a, yy + 1, c), tip, OPP[o])
                    else:
                        put(b, (cells[0][0], yy + 1, cells[0][1]), ridge)
                else:
                    for a in range(a0, a1 + 1):
                        for c in range(c0, c1 + 1):
                            slab(b, (a, yy + 1, c), slab_n, 'bottom')
            break
        for a in range(a0, a1 + 1):
            for c in range(c0, c1 + 1):
                if a not in (a0, a1) and c not in (c0, c1):
                    continue
                corner = a in (a0, a1) and c in (c0, c1)
                if corner:
                    ns = 'south' if c == c0 else 'north'   # uphill
                    shape = _outer_shape(ns, 'east' if a == a0 else 'west')
                    stair(b, (a, yy, c), mat, ns, shape=shape)
                elif c == c0:
                    stair(b, (a, yy, c), mat, 'south')
                elif c == c1:
                    stair(b, (a, yy, c), mat, 'north')
                elif a == a0:
                    stair(b, (a, yy, c), mat, 'east')
                else:
                    stair(b, (a, yy, c), mat, 'west')
        if k == 0 and flick:
            for (a, c) in ((a0, c0), (a1, c0), (a0, c1), (a1, c1)):
                out_ns = 'north' if c == c0 else 'south'
                out_ew = 'west' if a == a0 else 'east'
                da, dc = (-1 if a == a0 else 1), (-1 if c == c0 else 1)
                # the corner curls up and out: a horn one block beyond the corner, one up
                stair(b, (a, yy + 1, c), tip, OPP[out_ns],
                      shape=_outer_shape(OPP[out_ns], OPP[out_ew]))
                stair(b, (a + da, yy + 1, c + dc), tip, OPP[out_ns], half='top',
                      shape=_outer_shape(OPP[out_ns], OPP[out_ew]))
                # the tip's neighbours rise half a block: the curve of the eave
                slab(b, (a - da, yy + 1, c), slab_n, 'bottom')
                slab(b, (a, yy + 1, c - dc), slab_n, 'bottom')
        k += 1
    return top


def _outer_shape(facing, side):
    """outer_left/outer_right for a stair facing `facing` whose tall quarter is toward `side`
    (one of the two directions perpendicular to facing). Vanilla: left = counter-clockwise."""
    return 'outer_left' if side == CCW[facing] else 'outer_right'


def timber_walls(b, x0, z0, x1, z1, y0, y1, plaster='minecraft:calcite',
                 timber='minecraft:stripped_dark_oak_log', base=BRICKS, bay=3, salt=0):
    """Stone plinth course, plaster panels framed by dark timber posts every `bay` blocks and a
    timber beam on top -- the EK shop/house wall."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x not in (x0, x1) and z not in (z0, z1):
                continue
            along = x - x0 if z in (z0, z1) else z - z0
            post = (x in (x0, x1) and z in (z0, z1)) or along % bay == 0
            for y in range(y0, y1 + 1):
                if y == y0:
                    put(b, (x, y, z), tex(base, x, y, z, salt))
                elif post:
                    log(b, (x, y, z), timber)
                elif y == y1:
                    log(b, (x, y, z), timber, 'x' if z in (z0, z1) else 'z')
                else:
                    put(b, (x, y, z), plaster)


def lattice_window(b, x, y, z, facing, tall=2):
    """A lattice window in a wall cell, flush, seen from `facing` (outward)."""
    for i in range(tall):
        trapdoor(b, (x, y + i, z), 'minecraft:spruce_trapdoor', OPP[facing], 'bottom', 'true')


# --- the cavern ----------------------------------------------------------------------------------

def dome_radius(y):
    """Horizontal (superellipse) radius of the cavern at height y: upright walls to SPRING, then
    an elliptical dome to PEAK."""
    if y <= SPRING:
        return RC
    t = (y - SPRING) / float(PEAK + 1 - SPRING)
    return RC * math.sqrt(max(0.0, 1 - t * t))


def wall_wobble(x, y, z):
    return (smooth(x, y, z, 6, 41) - 0.5) * 4.0 + (smooth(x, y, z, 2.5, 42) - 0.5) * 1.2


def column_ground(x, z):
    """Top solid block y of the cavern floor in this column (ring, pit, floor, tiers, concourse),
    and what kind of ground it is."""
    dx, dz = x - C, z - C
    cheb = max(abs(dx), abs(dz))
    n = norm(dx, dz)
    if cheb <= RING:
        return FLOOR + 1, 'ring'
    if cheb <= PIT:
        return FLOOR - 2, 'pit'
    if n < TIER0:
        return FLOOR, 'floor'
    t = int((n - TIER0) // 2)
    if t < TIERS:
        return FLOOR + 1 + t, 'tier'
    return CONC, 'concourse'


def is_void(x, y, z):
    if y <= FLOOR - 2 or y > PEAK or not (SHELL < x < N - 1 - SHELL and SHELL < z < N - 1 - SHELL):
        return False
    g, _ = column_ground(x, z)
    if y <= g:
        return False
    n = norm(x - C, z - C) + wall_wobble(x, y, z)
    return n < dome_radius(y)


def cave_block(x, y, z):
    """Deepslate and tuff, with brown dripstone-block seams so the rock reads as earth."""
    if smooth(x, y, z, 5, 43) > 0.68:
        return 'minecraft:dripstone_block'
    return tex(CAVE, x, y, z, 44)


def cavern(b):
    """Carve the void, back it with a SHELL-thick rock skin, and build the floor surfaces."""
    import numpy as np
    H = PEAK + SHELL + 2
    void = np.zeros((N, H, N), dtype=bool)
    for x in range(N):
        for z in range(N):
            for y in range(FLOOR - 1, PEAK + 1):
                if is_void(x, y, z):
                    void[x, y, z] = True
    shell = void.copy()
    for axis in range(3):
        acc = shell.copy()
        for s in range(1, SHELL + 1):
            for sign in (1, -1):
                acc |= np.roll(shell, sign * s, axis=axis)
        shell = acc
    shell &= ~void
    xs, ys, zs = np.nonzero(shell)
    for x, y, z in zip(xs.tolist(), ys.tolist(), zs.tolist()):
        put(b, (x, y, z), cave_block(x, y, z))
    # solid ground under every column that has void above it, down to the shell floor
    cols = void.any(axis=1)
    for x in range(N):
        for z in range(N):
            if not cols[x, z]:
                continue
            g, kind = column_ground(x, z)
            for y in range(FLOOR - 2 - SHELL, g + 1):
                put(b, (x, y, z), cave_block(x, y, z))
            ground_surface(b, x, z, g, kind)
    xs, ys, zs = np.nonzero(void)
    for x, y, z in zip(xs.tolist(), ys.tolist(), zs.tolist()):
        put(b, (x, y, z), 'minecraft:air')
    return void


def ground_surface(b, x, z, g, kind):
    dx, dz = x - C, z - C
    cheb = max(abs(dx), abs(dz))
    if kind == 'ring':
        # polished andesite border and inner square, smooth stone field; brick sides
        if cheb >= RING - 1 or cheb == 5:
            top = 'minecraft:polished_andesite'
        else:
            top = 'minecraft:smooth_stone'
        put(b, (x, g, z), top)
        for y in range(FLOOR - 1, g):
            put(b, (x, y, z), 'minecraft:polished_andesite' if cheb == RING else 'minecraft:stone')
        if cheb == RING:
            put(b, (x, FLOOR - 1, z), 'minecraft:stone_bricks')
    elif kind == 'pit':
        put(b, (x, g, z), tex(PIT_MIX, x, g, z, 45))
    elif kind == 'floor':
        put(b, (x, g, z), tex(FLOOR_MIX, x, g, z, 46))
        if cheb == PIT + 1:                     # the pit's retaining edge
            for y in range(FLOOR - 1, g + 1):
                put(b, (x, y, z), tex(BRICKS, x, y, z, 47))
    elif kind == 'tier':
        n = norm(dx, dz)
        t = int((n - TIER0) // 2)
        frac = (n - TIER0) / 2.0 - t
        for y in range(FLOOR + 1, g):
            put(b, (x, y, z), tex(BRICKS, x, y, z, 48))
        aisle = aisle_at(dx, dz)
        if abs(dx) >= abs(dz):
            outward = 'east' if dx > 0 else 'west'
        else:
            outward = 'south' if dz > 0 else 'north'
        stairs = 'minecraft:polished_andesite_stairs' if aisle else SEAT
        slabs = 'minecraft:polished_andesite_slab' if aisle else SEAT_SLAB
        if frac < 0.5:
            stair(b, (x, g, z), stairs, outward)          # the seat's back is outward
        else:
            slab(b, (x, g, z), slabs, 'top')
    else:  # concourse
        put(b, (x, g, z), tex(PAVING, x, g, z, 49))


def aisle_at(dx, dz):
    """Radial aisles on the four diagonals and the east/west axes, 3 wide."""
    if abs(abs(dx) - abs(dz)) <= 1:
        return True
    if abs(dz) <= 1 and abs(dx) > abs(dz):
        return True
    return False


def broken_front_rows(b):
    """Front rows smashed by rocks flying out of the ring: big bites (smooth noise, not speckle),
    cracked bricks and cobble, craters, and boulders lodged in the seats and lying in the pit."""
    for x in range(N):
        for z in range(N):
            g, kind = column_ground(x, z)
            if kind != 'tier':
                continue
            n = norm(x - C, z - C)
            t = int((n - TIER0) // 2)
            if t > 2:
                continue
            dmg = smooth(x, 0, z, 3.2, 50) + (0.25 if t == 0 else 0.08 if t == 1 else -0.08)
            if dmg < 0.55:
                continue
            if dmg > 0.8:                                   # crater: knocked out a block deeper
                put(b, (x, g, z), 'minecraft:air')
                if g - 1 > FLOOR:
                    put(b, (x, g - 1, z), tex(BROKEN, x, g - 1, z, 51))
            elif dmg > 0.68:
                put(b, (x, g, z), tex(BROKEN, x, g, z, 52))
            else:
                slab(b, (x, g, z), SEAT_SLAB, 'bottom')
                if noise(x, g, z, 53) < 0.3:
                    put(b, (x, g, z), 'minecraft:cracked_stone_bricks')
    # thrown boulders: lumpy 2-3 block rocks
    rocks = [(C - 17, C - 6, 2), (C + 12, C - 19, 3), (C + 19, C + 8, 2), (C - 8, C + 18, 2),
             (C - 20, C + 14, 3), (C + 5, C - 18, 2), (C + 21, C - 15, 2), (C - 12, C - 20, 2),
             (C + 12, C + 12, 2), (C - 13, C + 11, 1), (C + 13, C - 3, 1), (C - 3, C + 13, 1),
             (C - 12, C - 12, 1), (C + 6, C + 20, 2)]
    for i, (rx, rz, r) in enumerate(rocks):
        g, _ = column_ground(rx, rz)
        for x in range(rx - r, rx + r + 1):
            for z in range(rz - r, rz + r + 1):
                for y in range(g + 1, g + 2 * r + 1):
                    d = ((x - rx) ** 2 + (z - rz) ** 2 + ((y - g - r) * 1.2) ** 2) ** 0.5
                    if d <= r + 0.3 - noise(x, y, z, 54 + i) * 0.7:
                        put(b, (x, y, z), tex(BOULDER, x, y, z, 55))
    # loose rubble in the pit
    for x in range(C - PIT, C + PIT + 1):
        for z in range(C - PIT, C + PIT + 1):
            if max(abs(x - C), abs(z - C)) <= RING:
                continue
            if smooth(x, 1, z, 2.5, 56) > 0.66:
                put(b, (x, FLOOR - 1, z), tex(BOULDER, x, FLOOR - 1, z, 57))
            elif noise(x, 2, z, 58) < 0.06:
                slab(b, (x, FLOOR - 1, z), 'minecraft:cobblestone_slab', 'bottom')


def top_void(void, x, z):
    import numpy as np
    col = np.nonzero(void[x, :, z])[0]
    return int(col[-1]) if len(col) else None


def chandelier(b, void, x, z, drop, salt, big=False):
    """A verdant froglight hung on a chain from the dome, with glow lichen and amethyst massed
    on the rock round its anchor. Returns the froglight position."""
    top = top_void(void, x, z)
    if top is None:
        return None
    fy = top - drop
    chain(b, x, fy + 1, top, z)
    put(b, (x, fy, z), 'minecraft:verdant_froglight', {'axis': 'y'})
    if big:                       # a crystal knot: froglights round the hanging one
        for (ox, oz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            put(b, (x + ox, fy, z + oz), 'minecraft:amethyst_cluster' if (ox + oz) % 2 else
                'minecraft:verdant_froglight',
                {'facing': 'down', 'waterlogged': 'false'} if (ox + oz) % 2 else {'axis': 'y'})
        amethyst(b, (x, fy - 1, z), 'down')
    # the anchor: amethyst set into the dome, lichen and clusters round it
    for ox in range(-3, 4):
        for oz in range(-3, 4):
            d = (ox * ox + oz * oz) ** 0.5
            if d > 3.2:
                continue
            cx, cz = x + ox, z + oz
            t = top_void(void, cx, cz)
            if t is None or not is_air(b, (cx, t, cz)):
                continue
            r = noise(cx, t, cz, salt)
            if d <= 1.5:
                put(b, (cx, t + 1, cz), 'minecraft:amethyst_block' if r < 0.6 else
                    'minecraft:budding_amethyst')
                if (ox, oz) != (0, 0) and r < 0.75:
                    amethyst(b, (cx, t, cz), 'down')
            elif r < 0.45:
                lichen(b, (cx, t, cz), ['up'])
            elif r < 0.6:
                amethyst(b, (cx, t, cz), 'down', 'large_amethyst_bud')
    return (x, fy, z)


def lights(b, void):
    # one great crystal knot over the ring, four lesser ones round it
    chandelier(b, void, C, C, 11, 60, big=True)
    for i, (ox, oz) in enumerate(((-6, -5), (6, -6), (5, 6), (-6, 5))):
        chandelier(b, void, C + ox, C + oz, 6 + (i * 3) % 5, 61 + i)
    # over the front rows and over the upper seats: irregular angles, radii and drops
    k = 0
    for ring_r, count, d0 in ((21.0, 8, 5), (31.5, 12, 3)):
        for i in range(count):
            a = 2 * math.pi * (i + 0.5 * noise(i, 0, count, 62)) / count + 0.3
            r = ring_r + (noise(i, 1, count, 63) - 0.5) * 4
            # follow the rounded square, not a circle
            ca, sa = math.cos(a), math.sin(a)
            s = r / norm(ca, sa)
            x, z = int(round(C + ca * s)), int(round(C + sa * s))
            drop = d0 + int(noise(i, 2, count, 64) * 6)
            chandelier(b, void, x, z, drop, 65 + k)
            k += 1


def wall_crystals(b, void):
    """Crystal outcrops in the cavern wall above the concourse: amethyst set into the rock with
    a froglight heart and clusters growing out of it."""
    outcrops = []
    for i in range(10):
        a = 2 * math.pi * (i + 0.35 * noise(i, 0, 0, 70)) / 10 + 0.15
        y = SPRING + 3 + int(noise(i, 1, 0, 71) * 8)
        outcrops.append((a, y))
    for (a, y) in outcrops:
        ca, sa = math.cos(a), math.sin(a)
        # walk out from the centre to the last void cell along this direction at height y
        last = None
        for step in range(10, 60):
            s = step / norm(ca, sa)
            x, z = int(round(C + ca * s)), int(round(C + sa * s))
            if not (0 <= x < N and 0 <= z < N):
                break
            if void[x, y, z]:
                last = (x, z)
            elif last is not None:
                break
        if last is None:
            continue
        hx, hz = last
        put(b, (hx, y, hz), 'minecraft:verdant_froglight', {'axis': 'y'})
        for ox in range(-2, 3):
            for oy in range(-2, 3):
                for oz in range(-2, 3):
                    p = (hx + ox, y + oy, hz + oz)
                    if not (0 <= p[0] < N and 0 <= p[2] < N and 0 <= p[1] < void.shape[1]):
                        continue
                    if abs(ox) + abs(oy) + abs(oz) > 3 or void[p]:
                        continue
                    if b.get(p, ('',))[0] == 'minecraft:verdant_froglight':
                        continue
                    if noise(*p, salt=72) < 0.7:
                        put(b, p, 'minecraft:amethyst_block')
                        # a cluster on any open face
                        for (fx, fy, fz, face) in ((1, 0, 0, 'east'), (-1, 0, 0, 'west'),
                                                   (0, 0, 1, 'south'), (0, 0, -1, 'north'),
                                                   (0, -1, 0, 'down'), (0, 1, 0, 'up')):
                            q = (p[0] + fx, p[1] + fy, p[2] + fz)
                            if void[q] and is_air(b, q) and noise(*q, salt=73) < 0.4:
                                amethyst(b, q, face)
                                break


def stalactites(b, void):
    """Dripstone hanging from the dome away from the lights, in loose groups."""
    for x in range(2, N - 2):
        for z in range(2, N - 2):
            n = norm(x - C, z - C)
            if n < 14 or n > 40:
                continue
            if smooth(x, 3, z, 4, 74) < 0.62 or noise(x, 4, z, 75) > 0.22:
                continue
            t = top_void(void, x, z)
            if t is None or not is_air(b, (x, t, z)) or not is_air(b, (x, t - 1, z)):
                continue
            if any(b.get((x + ox, t + oy, z + oz), ('',))[0] in
                   ('minecraft:chain', 'minecraft:amethyst_block', 'minecraft:budding_amethyst')
                   for ox in (-2, 0, 2) for oz in (-2, 0, 2) for oy in (0, 1)):
                continue
            put(b, (x, t + 1, z), 'minecraft:dripstone_block')
            dripstone(b, x, t, z, 1 + int(noise(x, 5, z, 76) * 4.5))


# --- the passage, the booth, the shaft --------------------------------------------------------

PASS_W = 3             # passage half-width: x C-3..C+3 (7 wide)
PASS_H = 7             # 7 tall: y FLOOR+1..FLOOR+7
DECK = FLOOR + PASS_H + 1


def badgermole_passage(b):
    """A 7 x 7 tunnel from the arena floor under the south tiers and out through the cavern wall
    to the template edge. Over the tunnel mouth the seating becomes a deck level with row 7;
    beyond the wall the tunnel is rough, as a badgermole leaves it."""
    z_start = C + PIT + 2
    for z in range(z_start, N):
        n_axis = z - C
        rough = n_axis > RC - 4
        for x in range(C - PASS_W - 2, C + PASS_W + 3):
            dx = abs(x - C)
            for y in range(FLOOR - 1, DECK + 2):
                inside = dx <= PASS_W and FLOOR + 1 <= y <= FLOOR + PASS_H
                if rough and inside:
                    # round off the corners of the bore
                    cy = y - (FLOOR + 1 + PASS_H / 2.0 - 0.5)
                    if (dx / 3.6) ** 2 + (cy / 3.9) ** 2 > 1.0 + noise(x, y, z, 80) * 0.15:
                        inside = False
                if inside:
                    put(b, (x, y, z), 'minecraft:air')
                elif y == FLOOR and dx <= PASS_W:
                    put(b, (x, y, z), tex(PIT_MIX if rough else FLOOR_MIX, x, y, z, 81))
                elif rough:
                    if is_air(b, (x, y, z)) and y > DECK:
                        continue
                    if y <= FLOOR + PASS_H + 1 or not is_air(b, (x, y, z)):
                        put(b, (x, y, z), cave_block(x, y, z))
                elif dx == PASS_W + 1 and y <= DECK:
                    put(b, (x, y, z), tex(BRICKS, x, y, z, 82))           # retaining wall
                elif dx <= PASS_W + 1 and y == DECK:
                    g, kind = column_ground(x, z)
                    if g <= DECK:
                        put(b, (x, y, z), 'minecraft:chiseled_stone_bricks' if dx == PASS_W + 1
                            else 'minecraft:polished_andesite')
        # the deck sits over tiers 0-6: clear anything of those tiers that pokes above it
        for x in range(C - PASS_W - 1, C + PASS_W + 2):
            g, kind = column_ground(x, z)
            if kind == 'tier' and g < DECK and not rough:
                for y in range(DECK + 1, DECK + 3):
                    put(b, (x, y, z), 'minecraft:air')
    # an arch over the mouth, facing the ring
    zm = z_start + (TIER0 - PIT - 2)
    for x in range(C - PASS_W - 1, C + PASS_W + 2):
        put(b, (x, DECK, zm), 'minecraft:chiseled_stone_bricks')
    for x in (C - PASS_W - 1, C + PASS_W + 1):
        for y in range(FLOOR + 1, DECK):
            put(b, (x, y, zm), 'minecraft:polished_andesite' if y < DECK - 1 else
                'minecraft:chiseled_stone_bricks')
    for x in range(C - PASS_W - 1, C + PASS_W + 2):
        put(b, (x, DECK + 1, zm), 'minecraft:stone_brick_wall')
    # the fighters' alcove on the east side of the tunnel, under the seats
    ax, az = C + PASS_W + 1, C + 31
    air(b, ax, FLOOR + 1, az, ax + 3, FLOOR + 3, az + 3)
    fill(b, ax, FLOOR, az, ax + 3, FLOOR, az + 3, 'minecraft:polished_andesite')
    fill(b, ax + 4, FLOOR + 1, az - 1, ax + 4, FLOOR + 4, az + 4, 'minecraft:stone_bricks')
    for zz in (az - 1, az + 4):
        fill(b, ax, FLOOR + 1, zz, ax + 3, FLOOR + 4, zz, 'minecraft:stone_bricks')
    fill(b, ax, FLOOR + 4, az, ax + 3, FLOOR + 4, az + 3, 'minecraft:stone_bricks')
    chest(b, (ax + 3, FLOOR + 1, az + 1), 'west', LOOT)
    put(b, (ax + 3, FLOOR + 1, az + 2), 'minecraft:barrel', {'facing': 'west', 'open': 'false'})
    put(b, (ax + 3, FLOOR + 1, az), 'minecraft:grindstone', {'face': 'floor', 'facing': 'west'})
    lantern(b, (ax + 1, FLOOR + 3, az + 2), hanging=True)
    CHESTS.append((ax + 3, FLOOR + 1, az + 1))
    # lanterns on the tunnel walls
    for z in range(z_start + 4, RC + C - 2, 6):
        for x in (C - PASS_W, C + PASS_W):
            lantern(b, (x, FLOOR + 1, z))


CHESTS = []
BOOTH = (C - 7, 7, C + 7, 15)       # x0, z0, x1, z1 of the booth hall
BOOTH_F = CONC + 4                   # booth floor block y


def announcer_booth(b):
    """The host's booth: a hall on a brick podium at the top of the north tiers, open to the
    ring between two columns, under a green upturned-eave roof; the Earth Kingdom emblem on the
    podium face below it, green banners, and the Adept scroll chests at the back."""
    x0, z0, x1, z1 = BOOTH
    F = BOOTH_F
    # podium: solid from the seats up to the floor, a step back from the tiers
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 3, z1 + 3):
            g, kind = column_ground(x, z)
            for y in range(min(g, CONC) - 1, F + 1):
                put(b, (x, y, z), tex(BRICKS, x, y, z, 90))
            put(b, (x, F, z), 'minecraft:polished_andesite')
            air(b, x, F + 1, z, x, F + 9, z)
    # the podium face toward the ring: chiseled trim and the emblem (facing south)
    zf = z1 + 2
    for x in range(x0 - 1, x1 + 2):
        put(b, (x, F, zf), 'minecraft:chiseled_stone_bricks')
    emblem(b, C, F - 4, zf, 'x', 3, 'minecraft:gold_block', 'minecraft:chiseled_stone_bricks')
    # parapet at the front edge of the podium
    for x in range(x0 - 1, x1 + 2):
        put(b, (x, F + 1, zf), 'minecraft:stone_brick_wall')
    # hall: timber walls on three sides, the front open between columns
    timber_walls(b, x0, z0, x1, z1, F + 1, F + 5, plaster='minecraft:smooth_sandstone',
                 base=[('minecraft:polished_andesite', 1)], bay=4, salt=91)
    air(b, x0 + 1, F + 1, z1, x1 - 1, F + 4, z1)
    for x in (x0, x0 + 4, x1 - 4, x1):
        fill(b, x, F + 1, z1 + 1, x, F + 5, z1 + 1, 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    for x in range(x0, x1 + 1):
        log(b, (x, F + 5, z1 + 1), 'minecraft:stripped_dark_oak_log', 'x')
    fill(b, x0 + 1, F, z0 + 1, x1 - 1, F, z1 + 1, 'minecraft:dark_oak_planks')
    fill(b, x0, F + 6, z0, x1, F + 6, z1 + 1, 'minecraft:dark_oak_planks')
    hip_roof(b, x0, z0, x1, z1 + 1, F + 7, 'green_gold', over=2)
    for x in (x0 + 2, x1 - 2):
        wall_banner(b, (x, F + 4, z1 + 2), 'green', 'south')
    for x in (x0 + 6, x1 - 6):
        wall_banner(b, (x, F + 4, z1 + 2), 'yellow', 'south')
    # inside: the host's lectern at the front, chests at the back, a lantern
    put(b, (C, F + 1, z1 - 1), 'minecraft:lectern', {'facing': 'north', 'has_book': 'false',
                                                       'powered': 'false'})
    for x in (x0 + 2, x1 - 2):
        chest(b, (x, F + 1, z0 + 1), 'south', LOOT)
        CHESTS.append((x, F + 1, z0 + 1))
    lantern(b, (C - 3, F + 5, (z0 + z1) // 2), hanging=True)
    lantern(b, (C + 3, F + 5, (z0 + z1) // 2), hanging=True)
    # stairs down from the podium's sides onto the top row of seats
    for side in (-1, 1):
        for k in range(F - CONC):
            x = (x0 - 2 - k) if side < 0 else (x1 + 2 + k)
            for z in (z1 - 3, z1 - 2):
                y = F - k
                for yy in range(CONC, y):
                    put(b, (x, yy, z), tex(BRICKS, x, yy, z, 92))
                stair(b, (x, y, z), 'minecraft:stone_brick_stairs', 'east' if side < 0 else 'west')
                air(b, x, y + 1, z, x, y + 3, z)
    npc('rumble_announcer', C, F + 1, z1, "the host's booth, at the parapet over the ring")


SHAFT0 = 3                 # shaft outer box x/z 3..13 (11 x 11), interior 4..12, core 7..9
CORNERS = {'SE': (10, 10), 'SW': (4, 10), 'NW': (4, 4), 'NE': (10, 4)}


def stair_shaft(b):
    """An 11 x 11 stone shaft from the cavern concourse to the marketplace pavilion: a 3-wide
    square spiral of stair runs and corner landings round a solid core lit with froglights.
    The foot opens onto the concourse in the cavern's north-west corner."""
    lo, hi = SHAFT0, SHAFT0 + 10
    for x in range(lo, hi + 1):
        for z in range(lo, hi + 1):
            for y in range(CONC - 1, GROUND + 1):
                if x in (lo, hi) or z in (lo, hi):
                    put(b, (x, y, z), tex(BRICKS, x, y, z, 100))
                elif 7 <= x <= 9 and 7 <= z <= 9:
                    put(b, (x, y, z), 'minecraft:stone_bricks' if y % 6 else
                        'minecraft:chiseled_stone_bricks')
                else:
                    put(b, (x, y, z), 'minecraft:air')
            put(b, (x, CONC - 1, z), 'minecraft:stone_bricks')
    # froglights in the core faces
    for y in range(CONC + 3, GROUND - 1, 5):
        put(b, (8, y, 7), 'minecraft:verdant_froglight', {'axis': 'y'})
        put(b, (8, y, 9), 'minecraft:verdant_froglight', {'axis': 'y'})
        put(b, (7, y + 2, 8), 'minecraft:verdant_froglight', {'axis': 'y'})
        put(b, (9, y + 2, 8), 'minecraft:verdant_froglight', {'axis': 'y'})
    order = ['SE', 'SW', 'NW', 'NE']
    runs = {   # from corner -> (cells of the run in climbing order, heading)
        'SE': ([(9, z) for z in (10, 11, 12)], [(8, z) for z in (10, 11, 12)],
               [(7, z) for z in (10, 11, 12)], 'west'),
        'SW': ([(x, 9) for x in (4, 5, 6)], [(x, 8) for x in (4, 5, 6)],
               [(x, 7) for x in (4, 5, 6)], 'north'),
        'NW': ([(7, z) for z in (4, 5, 6)], [(8, z) for z in (4, 5, 6)],
               [(9, z) for z in (4, 5, 6)], 'east'),
        'NE': ([(x, 7) for x in (10, 11, 12)], [(x, 8) for x in (10, 11, 12)],
               [(x, 9) for x in (10, 11, 12)], 'south'),
    }
    y = CONC
    k = 0
    while y <= GROUND:
        corner = order[k % 4]
        cx, cz = CORNERS[corner]
        fill(b, cx, y, cz, cx + 2, y, cz + 2, 'minecraft:polished_andesite')
        if y == GROUND:
            break
        rows = runs[corner]
        heading = rows[3]
        for i in range(3):
            for (x, z) in rows[i]:
                stair(b, (x, y + 1 + i, z), 'minecraft:stone_brick_stairs', heading)
                stair(b, (x, y + i, z), 'minecraft:stone_brick_stairs', OPP[heading], half='top')
        y += 3
        k += 1
    top_corner = order[k % 4]
    # the foot: doorways onto the concourse on the shaft's east and south faces
    air(b, hi, CONC + 1, 10, hi, CONC + 3, 12)
    air(b, 10, CONC + 1, hi, 12, CONC + 3, hi)
    put(b, (hi, CONC + 4, 11), 'minecraft:chiseled_stone_bricks')
    put(b, (11, CONC + 4, hi), 'minecraft:chiseled_stone_bricks')
    return top_corner


def shaft_lanterns(b):
    """Lanterns hung under each landing's ceiling is impractical in a spiral; instead stand a
    lantern on every landing's outer corner block."""
    lo, hi = SHAFT0, SHAFT0 + 10
    for (x, y, z), v in list(b.items()):
        if lo < x < hi and lo < z < hi and v[0] == 'minecraft:polished_andesite' \
                and CONC <= y < GROUND and (x in (lo + 1, hi - 1) and z in (lo + 1, hi - 1)):
            if is_air(b, (x, y + 1, z)) and is_air(b, (x, y + 2, z)):
                lantern(b, (x, y + 1, z))


# --- main ------------------------------------------------------------------------------------

SCRATCH = None


def build():
    b = {}
    void = cavern(b)
    broken_front_rows(b)
    badgermole_passage(b)
    announcer_booth(b)
    lights(b, void)
    wall_crystals(b, void)
    stalactites(b, void)
    concourse_details(b, void)
    stair_shaft(b)
    shaft_lanterns(b)
    if 'marketplace' in globals():
        marketplace(b)
    return b


def concourse_details(b, void):
    """Lantern posts round the concourse behind the top row, and spectators."""
    for i in range(28):
        a = 2 * math.pi * i / 28 + 0.05
        ca, sa = math.cos(a), math.sin(a)
        s = 39.5 / norm(ca, sa)
        x, z = int(round(C + ca * s)), int(round(C + sa * s))
        if not void[x, CONC + 1, z] or not is_air(b, (x, CONC + 1, z)):
            continue
        if abs(x - C) <= PASS_W + 2 and z > C:
            continue
        put(b, (x, CONC + 1, z), 'minecraft:stone_brick_wall')
        put(b, (x, CONC + 2, z), 'minecraft:stone_brick_wall')
        lantern(b, (x, CONC + 3, z))


def write_npcs():
    path = os.path.join(ROOT, 'docs', 'superpowers', 'sdd', 'earth-world', 'npc_spawns',
                        'earth_rumble.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(NPC_SPAWNS, f, indent=2)
        f.write('\n')


def main():
    b = build()
    problems = write_structure('earth_rumble', b)
    write_npcs()
    if '--review' in sys.argv:
        out = sys.argv[sys.argv.index('--review') + 1] if len(sys.argv) > sys.argv.index('--review') + 1 \
            else REVIEW
        os.makedirs(out, exist_ok=True)
        sub = section(b, None, 0, 0, 0, N - 1, PEAK + SHELL + 1, N - 1)
        write_structure('rumble_cavern', sub, out_dir=out, check_gates=False)
        write_structure('rumble_shaft', section(b, None, 0, CONC - 2, 0, 17, TOP, 17),
                        out_dir=out, check_gates=False)
        write_structure('rumble_market', section(b, None, 0, GROUND - 1, 0, N - 1, TOP + 30, N - 1),
                        out_dir=out, check_gates=False)
    print('chests', CHESTS)
    raise SystemExit(1 if problems else 0)


if __name__ == '__main__':
    main()
