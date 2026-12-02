"""Earth Rumble arena -- the rare underground tournament cavern (earth spec 4, "Earth Rumble
Arena"), with its Gaoling marketplace and a walled noble estate on the surface above.

    python build_scripts/earth/generate_earth_rumble.py            # ship the template
    python build_scripts/earth/generate_earth_rumble.py --review   # + review sections

Writes src/main/resources/data/avatarbending/structures/earth/earth_rumble.nbt (one rigid
jigsaw start piece, 100 x 75 x 100) and docs/superpowers/sdd/earth-world/npc_spawns/earth_rumble.json.
With --review [dir] it also writes cut-away review sections (default build/earth_review/).

Canon carried into blocks (wiki *Earth Rumble*, *Gaoling*, *Beifong estate*):
  * an enormous cavern hollowed out of stone, andesite and tuff -- a rounded-square bowl under a high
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

Vertical layout: local y = GROUND (55) is the marketplace ground layer; the structure JSON sets
start_height -GROUND (-55) so that layer sits on the surface. The cavern floor is y 6, the dome
peaks at y 50, the tallest roofs reach y 74. Everything below is the cavern. Cells the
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

N = 100                # footprint 100 x 100
C = 50                 # cavern centre (x and z)
FLOOR = 6              # cavern floor block y (walk level FLOOR+1)
RC = 46                # cavern wall radius (superellipse norm) up to SPRING
SPRING = FLOOR + 16    # where the walls start to curve into the dome
PEAK = FLOOR + 44      # highest air y of the dome
SHELL = 3              # rock shell thickness written round the void
GROUND = 55            # marketplace ground block y
TOP = GROUND + 12      # air cleared over the whole plaza up to here
RING = 12              # ring half-width: x/z C-12..C+12 (25 x 25)
PIT = 16               # pit outer half-width (a 4-wide pit band round the ring)
TIER0 = 19             # norm of the front row
TIERS = 10             # seat rows, each 2 deep and 1 high
CONC = FLOOR + TIERS   # concourse floor block y (walk level CONC+1) behind the top row
LOOT = 'avatarbending:chests/earth_rumble_adept'

# One rock mass: stone and andesite with a little tuff, all within ~40 luma (no deepslate,
# no brown dripstone seams).
CAVE = [('minecraft:stone', 5), ('minecraft:andesite', 4), ('minecraft:tuff', 1)]
FLOOR_MIX = [('minecraft:stone', 4), ('minecraft:andesite', 3), ('minecraft:tuff', 1)]
PIT_MIX = [('minecraft:gravel', 3), ('minecraft:andesite', 2), ('minecraft:stone', 1)]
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
    # the show's crystals glow green: keep only about half of the purple points
    if noise(pos[0], pos[1], pos[2], 97) < 0.8:
        return
    put(b, pos, 'minecraft:' + size, {'facing': facing, 'waterlogged': 'false'})


def crystal_block(b, pos, salt=98):
    """A solid crystal block: about half the old amethyst, the rest green / lime stained glass
    (the froglights stay the light source), so the clusters read green rather than purple."""
    r = noise(pos[0], pos[1], pos[2], salt)
    if r < 0.1:
        put(b, pos, 'minecraft:amethyst_block')
    elif r < 0.55:
        put(b, pos, 'minecraft:green_stained_glass')
    else:
        put(b, pos, 'minecraft:lime_stained_glass')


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
    # roof stairs, eave stairs, field slab, ridge slab, ridge block, corner-tip ornament
    'green': ('minecraft:oxidized_cut_copper_stairs', 'minecraft:oxidized_cut_copper_stairs',
              'minecraft:oxidized_cut_copper_slab', 'minecraft:oxidized_cut_copper_slab',
              'minecraft:oxidized_cut_copper', 'minecraft:oxidized_cut_copper_stairs'),
    'green_gold': ('minecraft:oxidized_cut_copper_stairs', 'minecraft:bamboo_mosaic_stairs',
                   'minecraft:oxidized_cut_copper_slab', 'minecraft:bamboo_mosaic_slab',
                   'minecraft:bamboo_mosaic', 'minecraft:bamboo_mosaic_stairs'),
    'dark': ('minecraft:deepslate_tile_stairs', 'minecraft:deepslate_tile_stairs',
             'minecraft:deepslate_tile_slab', 'minecraft:deepslate_tile_slab',
             'minecraft:deepslate_tiles', 'minecraft:deepslate_tile_stairs'),
    'brown': ('minecraft:spruce_stairs', 'minecraft:dark_oak_stairs', 'minecraft:spruce_slab',
              'minecraft:dark_oak_slab', 'minecraft:dark_oak_planks', 'minecraft:dark_oak_stairs'),
    'gold': ('minecraft:bamboo_mosaic_stairs', 'minecraft:bamboo_mosaic_stairs',
             'minecraft:bamboo_mosaic_slab', 'minecraft:bamboo_mosaic_slab',
             'minecraft:bamboo_mosaic', 'minecraft:bamboo_mosaic_stairs'),
}


def hip_roof(b, x0, z0, x1, z1, y, kind='green', over=2, layers=None, flick=True, cap=True,
             shallow=1):
    """A hip roof over the wall footprint x0..x1 / z0..z1 whose lowest course sits at y,
    overhanging `over` blocks. Stairs face uphill (their tall back toward the ridge); the four
    corners lift (an extra stair one block up, tall side out, plus a raised slab beside it on
    each edge) -- the upturned eave. `layers` limits the courses (a skirt roof for a pagoda
    storey). The first 2*shallow courses rise half a block each (a stair, then a slab one up):
    the shallow eave of a concave East Asian roof, steepening toward the ridge. Returns the y of
    the top course."""
    roof, eave, slab_n, ridge_slab, ridge, tip = ROOFS[kind]
    X0, Z0, X1, Z1 = x0 - over, z0 - over, x1 + over, z1 + over
    k = 0
    top = y
    while True:
        a0, c0, a1, c1 = X0 + k, Z0 + k, X1 - k, Z1 - k
        if a1 < a0 or c1 < c0 or (layers is not None and k >= layers):
            break
        if k < 2 * shallow:
            yy, half = y + (k + 1) // 2, k % 2 == 1
        else:
            yy, half = y + shallow + (k - 2 * shallow), False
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
                        slab(b, (a, yy + 1, c), ridge_slab, 'bottom')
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
                            slab(b, (a, yy + 1, c), ridge_slab, 'bottom')
            break
        for a in range(a0, a1 + 1):
            for c in range(c0, c1 + 1):
                if a not in (a0, a1) and c not in (c0, c1):
                    continue
                corner = a in (a0, a1) and c in (c0, c1)
                if half:
                    slab(b, (a, yy, c), slab_n, 'bottom')
                elif corner:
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
                slab(b, (a - da, yy + 1, c), ridge_slab, 'bottom')
                slab(b, (a, yy + 1, c - dc), ridge_slab, 'bottom')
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
    """Stone, andesite and a little tuff: one grey rock mass."""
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
        # a darker border (stone bricks, then polished andesite), a polished andesite inner
        # square, and a smooth stone field worn with cracked bricks and loose cobblestone
        if cheb == RING:
            top = 'minecraft:stone_bricks'
        elif cheb == RING - 1 or cheb == 5:
            top = 'minecraft:polished_andesite'
        else:
            top = 'minecraft:smooth_stone'
            wear = smooth(x, 0, z, 3, 99)
            if wear > 0.8:
                top = 'minecraft:cobblestone'
            elif wear > 0.68:
                top = 'minecraft:cracked_stone_bricks'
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
        stairs = 'minecraft:polished_deepslate_stairs' if aisle else seat_block(dx, dz, t)
        slabs = 'minecraft:polished_deepslate_slab' if aisle else 'minecraft:smooth_stone_slab'
        if frac < 0.5:
            stair(b, (x, g, z), stairs, outward)          # the seat's back is outward
        else:
            slab(b, (x, g, z), slabs, 'top')
    else:  # concourse
        put(b, (x, g, z), tex(PAVING, x, g, z, 49))


AISLES = 12                  # radial aisles, every 30 degrees, from the east axis


def aisle_offset(dx, dz):
    """Distance in blocks, along the row, from the nearest radial aisle's centre line."""
    a = math.atan2(dz, dx)
    step = 2 * math.pi / AISLES
    da = abs(a - round(a / step) * step)
    return norm(dx, dz) * da


def aisle_at(dx, dz):
    """Twelve radial aisles of dark polished deepslate, 3 wide, cut the tiers into sections."""
    return aisle_offset(dx, dz) <= 1.5


def seat_block(dx, dz, t):
    """Seat stairs by row: stone brick, with a warm mud-brick row every third row, and dark oak
    for the best seats in the rows round the host's booth."""
    if dz < 0 and abs(dx) <= 14 and t >= 6:
        return 'minecraft:dark_oak_stairs'
    if t % 3 == 0 and t > 0:
        return 'minecraft:mud_brick_stairs'
    return SEAT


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
    froglight = ('minecraft:verdant_froglight', {'axis': 'y'})
    arms = ((1, 0, 'east'), (-1, 0, 'west'), (0, 1, 'south'), (0, -1, 'north'))
    glass = ('minecraft:lime_stained_glass', None)
    gdark = ('minecraft:green_stained_glass', None)
    if big:
        # a hanging crystal: a verdant froglight core, wrapped in a green / lime glass mass (a
        # cross of arms, diagonal fill and points below); amethyst only as one or two accents
        chain(b, x, fy + 2, top, z)      # the chain runs down into the core, so it is never sealed
        put(b, (x, fy + 1, z), *froglight)
        put(b, (x, fy, z), *gdark)
        for (ox, oz, face) in arms:
            put(b, (x + ox, fy + 1, z + oz), *froglight)
            put(b, (x + ox, fy, z + oz), *glass)
            put(b, (x + ox, fy + 2, z + oz), *glass)
            put(b, (x + ox, fy - 1, z + oz), *gdark)
            put(b, (x + 2 * ox, fy + 1, z + 2 * oz), *glass)
        for (ox, oz) in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
            put(b, (x + ox, fy + 1, z + oz), *gdark)
            put(b, (x + ox, fy, z + oz), *glass)
        put(b, (x, fy - 1, z), *glass)
        put(b, (x, fy - 2, z), *gdark)
        amethyst(b, (x, fy - 3, z), 'down')
    else:
        # a smaller crystal: a froglight core in a green glass sheath with glass points
        put(b, (x, fy, z), *froglight)
        chain(b, x, fy + 1, top, z)      # chain into the core keeps it open
        for (ox, oz, face) in arms:
            put(b, (x + ox, fy, z + oz), *glass)
            put(b, (x + ox, fy + 1, z + oz), *gdark)
        put(b, (x, fy - 1, z), *glass)
        put(b, (x, fy - 2, z), *gdark)
        amethyst(b, (x, fy - 3, z), 'down')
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
            if d <= 1.0:
                crystal_block(b, (cx, t + 1, cz))
                if (ox, oz) != (0, 0) and r < 0.6:
                    amethyst(b, (cx, t, cz), 'down')
            elif r < 0.4:
                lichen(b, (cx, t, cz), ['up'])
            elif r < 0.5:
                amethyst(b, (cx, t, cz), 'down', 'medium_amethyst_bud')
    return (x, fy, z)


def hang(void, x, z, clearance):
    """Chain length that leaves the crystal `clearance` blocks above the ground below it."""
    top = top_void(void, x, z)
    g, _ = column_ground(x, z)
    return max(3, top - (g + clearance))


def lights(b, void):
    """Crystals on chains: a great knot low over the ring (the focal point, seen from every
    seat), four more round it, a ring of eight over the front rows and twelve over the upper
    seats, at irregular angles, radii and heights."""
    chandelier(b, void, C, C, hang(void, C, C, 15), 60, big=True)
    for i, (ox, oz) in enumerate(((-8, -6), (7, -8), (6, 8), (-8, 7))):
        chandelier(b, void, C + ox, C + oz, hang(void, C + ox, C + oz, 18 + (i * 3) % 5),
                   61 + i, big=True)
    k = 0
    for ring_r, count, clr in ((22.0, 8, 13), (33.0, 12, 10)):
        for i in range(count):
            a = 2 * math.pi * (i + 0.5 * noise(i, 0, count, 62)) / count + 0.3
            r = ring_r + (noise(i, 1, count, 63) - 0.5) * 4
            # follow the rounded square, not a circle
            ca, sa = math.cos(a), math.sin(a)
            s = r / norm(ca, sa)
            x, z = int(round(C + ca * s)), int(round(C + sa * s))
            chandelier(b, void, x, z, hang(void, x, z, clr + int(noise(i, 2, count, 64) * 6)),
                       65 + k)
            k += 1


def parapet_and_banners(b):
    """A stone-brick railing along the ring-side edge of the first intact row (on row 2's
    walkway, broken rows below it), gaps at the aisles; and a standing banner at the head of
    every aisle on the concourse, green and gold in turn, facing the ring."""
    for x in range(N):
        for z in range(N):
            dx, dz = x - C, z - C
            g, kind = column_ground(x, z)
            if kind != 'tier' or aisle_at(dx, dz):
                continue
            n = norm(dx, dz)
            t = int((n - TIER0) // 2)
            if t != 2 or (n - TIER0) / 2.0 - t < 0.5:
                continue
            v = b.get((x, g, z))
            if v and v[0].endswith('_slab') and is_air(b, (x, g + 1, z)):
                put(b, (x, g + 1, z), 'minecraft:stone_brick_wall')
    for i in range(AISLES):
        a = 2 * math.pi * i / AISLES
        ca, sa = math.cos(a), math.sin(a)
        s_ = (TIER0 + 2 * TIERS + 0.6) / norm(ca, sa)
        x, z = int(round(C + ca * s_)), int(round(C + sa * s_))
        if not (is_air(b, (x, CONC + 1, z)) and is_air(b, (x, CONC + 2, z))) or \
                b.get((x, CONC, z), ('',))[0] in ('', 'minecraft:air'):
            continue
        theta = math.atan2(ca, -sa)          # facing the centre: 0 = south, 4 = west
        rot = int(round(theta / (2 * math.pi) * 16)) % 16
        put(b, (x, CONC + 1, z), 'minecraft:%s_banner' % ('green' if i % 2 else 'yellow'),
            {'rotation': str(rot)}, {'id': 'minecraft:banner'})


def low_lights(b):
    """Light where people stand: crystals set in the pit's retaining wall (they light the ring
    and the pit), and lanterns on the aisle steps every third row."""
    for x in range(C - PIT - 1, C + PIT + 2):
        for z in range(C - PIT - 1, C + PIT + 2):
            if max(abs(x - C), abs(z - C)) != PIT + 1:
                continue
            u = (x - C) + (z - C)
            if abs(x - C) == abs(z - C) or u % 6 != 0:
                continue
            put(b, (x, FLOOR - 1, z), 'minecraft:verdant_froglight', {'axis': 'y'})
            crystal_block(b, (x, FLOOR, z))
            ix = x - (1 if x - C > 0 else -1) * (abs(x - C) == PIT + 1)
            iz = z - (1 if z - C > 0 else -1) * (abs(z - C) == PIT + 1)
            put(b, (ix, FLOOR - 1, iz), 'minecraft:air')
    for x in range(N):
        for z in range(N):
            dx, dz = x - C, z - C
            g, kind = column_ground(x, z)
            if kind != 'tier' or not aisle_at(dx, dz):
                continue
            n = norm(dx, dz)
            t = int((n - TIER0) // 2)
            frac = (n - TIER0) / 2.0 - t
            if t % 3 != 1 or frac < 0.5:
                continue
            centre = aisle_offset(dx, dz) <= 0.5
            if centre and is_air(b, (x, g + 1, z)) and b.get((x, g, z), ('',))[0].endswith('_slab'):
                put(b, (x, g, z), 'minecraft:chiseled_stone_bricks')   # a top slab's height
                lantern(b, (x, g + 1, z))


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
                    if noise(*p, salt=72) < 0.5:
                        crystal_block(b, p)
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
            if smooth(x, 3, z, 4, 74) < 0.77 or noise(x, 4, z, 75) > 0.22:
                continue
            t = top_void(void, x, z)
            if t is None or not is_air(b, (x, t, z)) or not is_air(b, (x, t - 1, z)):
                continue
            if any(b.get((x + ox, t + oy, z + oz), ('',))[0] in
                   ('minecraft:chain', 'minecraft:amethyst_block', 'minecraft:budding_amethyst')
                   for ox in (-2, 0, 2) for oz in (-2, 0, 2) for oy in (0, 1)):
                continue
            put(b, (x, t + 1, z), 'minecraft:stone')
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
        rough = n_axis > TIER0 + 2 * TIERS + 1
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
    # lanterns along the built stretch; beyond it, a badgermole's leavings: a gravel and
    # coarse-dirt trail down the middle, spoil heaped against the walls, claw grooves
    z_rough = C + TIER0 + 2 * TIERS + 2
    for z in range(z_start + 4, z_rough - 1, 6):
        for x in (C - PASS_W, C + PASS_W):
            lantern(b, (x, FLOOR + 1, z))
    for z in range(z_start, N):
        for x in range(C - PASS_W, C + PASS_W + 1):
            if noise(x, FLOOR, z, 83) < (0.55 if z >= z_rough else 0.2):
                put(b, (x, FLOOR, z), 'minecraft:coarse_dirt' if noise(x, 1, z, 84) < 0.5
                    else 'minecraft:gravel')
        if z >= z_rough:
            for x in (C - PASS_W, C + PASS_W):
                if is_air(b, (x, FLOOR + 1, z)) and smooth(x, 0, z, 2, 85) > 0.5:
                    put(b, (x, FLOOR + 1, z), tex(BOULDER, x, FLOOR + 1, z, 86))
                    if noise(x, 2, z, 87) < 0.5 and is_air(b, (x, FLOOR + 2, z)):
                        slab(b, (x, FLOOR + 2, z), 'minecraft:cobblestone_slab', 'bottom')
    # three claw grooves raking each wall of the bore
    for side in (-1, 1):
        xw = C + side * (PASS_W + 1)
        for g in range(3):
            for k in range(4):
                p = (xw, FLOOR + 3 + k, z_rough + 2 + g * 2 + k)
                if p[2] < N and not is_air(b, p):
                    put(b, p, 'minecraft:air')
    lantern(b, (C, FLOOR + PASS_H, z_rough), hanging=True)


CHESTS = []
BOOTH = (C - 7, C - 42, C + 7, C - 34)       # x0, z0, x1, z1 of the booth hall
BOOTH_F = CONC + 5                   # booth floor block y


def announcer_booth(b):
    """The host's booth: a hall on a brick podium at the top of the north tiers, open to the
    ring between two columns, under a green upturned-eave roof; the Earth Kingdom emblem on the
    podium face below it, green banners, and the Adept scroll chests at the back."""
    x0, z0, x1, z1 = BOOTH
    F = BOOTH_F
    # podium: solid from the seats up to the floor, a step back from the tiers
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 3, z1 + 4):
            g, kind = column_ground(x, z)
            for y in range(min(g, CONC) - 1, F + 1):
                put(b, (x, y, z), tex(BRICKS, x, y, z, 90))
            put(b, (x, F, z), 'minecraft:polished_andesite')
            air(b, x, F + 1, z, x, F + 9, z)
    # the podium face toward the ring: chiseled trim and the emblem (facing south)
    zf = z1 + 3
    for x in range(x0 - 1, x1 + 2):
        put(b, (x, F, zf), 'minecraft:chiseled_stone_bricks')
    emblem(b, C, F - 5, zf, 'x', 4, 'minecraft:gold_block', 'minecraft:chiseled_stone_bricks')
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


SHAFT0 = 3                 # shaft-local outer box x/z 3..13 (11 x 11), interior 4..12, core 7..9
SHAFT_OFF = 2              # the shaft-local frame is shifted +2 in x and z: box 5..15 in the build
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


# --- the surface: Gaoling marketplace ----------------------------------------------------------

G = GROUND


def grass(b, pos):
    put(b, pos, 'minecraft:grass_block', {'snowy': 'false'})


def ground_layer(b):
    """Plaza paving over the west half, grass round the edges; dirt underneath; air above."""
    for x in range(N):
        for z in range(N):
            for y in (G - 2, G - 1):
                if (x, y, z) not in b:
                    put(b, (x, y, z), 'minecraft:dirt')
            edge = min(x, z, N - 1 - z) + (smooth(x, 0, z, 4, 110) - 0.5) * 4
            if x >= 60 or edge < 2.5:
                grass(b, (x, G, z))
                if x < 60 and noise(x, 1, z, 111) < 0.3:
                    put(b, (x, G, z), 'minecraft:coarse_dirt')
            else:
                put(b, (x, G, z), tex(PAVING, x, G, z, 112))
            air(b, x, G + 1, z, x, G + 6, z)
    # the square: polished andesite grid lines over the stone-brick field
    for x in range(SQ[0], SQ[2] + 1):
        for z in range(SQ[1], SQ[3] + 1):
            if (x - SQ[0]) % 8 == 0 or (z - SQ[1]) % 8 == 0:
                put(b, (x, G, z), 'minecraft:polished_andesite')
    # the road east to the estate gate, chiselled centre line
    for x in range(SQ[2] + 1, 64):
        for z in range(GATE_Z - 3, GATE_Z + 4):
            put(b, (x, G, z), 'minecraft:chiseled_stone_bricks' if z == GATE_Z else
                tex(PAVING[:2], x, G, z, 113))


SQ = (20, 22, 56, 60)          # market square x0, z0, x1, z1
GATE_Z = 41                    # estate gate centre z (on the road from the square)


def podium(b, x0, z0, x1, z1, y, h, front):
    """A stone podium h high under a building, a rim of polished andesite, 3-wide front steps."""
    if h <= 0:
        return y
    fill(b, x0, y + 1, z0, x1, y + h, z1, 'minecraft:stone_bricks')
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                put(b, (x, y + h, z), 'minecraft:polished_andesite')
    dx, dz = FACE[front]
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    for k in range(h):
        for o in (-1, 0, 1):
            if front in ('north', 'south'):
                ex, ez = cx + o, (z0 if front == 'north' else z1) + dz * (k + 1)
            else:
                ex, ez = (x0 if front == 'west' else x1) + dx * (k + 1), cz + o
            stair(b, (ex, y + h - k, ez), 'minecraft:stone_brick_stairs', OPP[front])
            for yy in range(y + 1, y + h - k):
                put(b, (ex, yy, ez), 'minecraft:stone_bricks')
    return y + h


def front_cells(x0, z0, x1, z1, front):
    """The front wall's cells, left to right as seen from outside, and the outward step."""
    if front == 'south':
        return [(x, z1) for x in range(x0, x1 + 1)]
    if front == 'north':
        return [(x, z0) for x in range(x1, x0 - 1, -1)]
    if front == 'east':
        return [(x1, z) for z in range(z1, z0 - 1, -1)]
    return [(x0, z) for z in range(z0, z1 + 1)]


def side_windows(b, x0, z0, x1, z1, y, front, bay):
    """Lattice windows in every plaster bay of the three non-front walls."""
    for side in ('north', 'south', 'east', 'west'):
        if side == front:
            continue
        cells = front_cells(x0, z0, x1, z1, side)
        for i, (x, z) in enumerate(cells):
            if i % bay == bay // 2 + (0 if bay % 2 else 0) and 0 < i < len(cells) - 1:
                if i % bay != 0:
                    lattice_window(b, x, y, z, side)


def building(b, x0, z0, x1, z1, front, kind='shop', storeys=1, roof='green', pod=0,
             plaster='minecraft:calcite', awning=None, banners=('green',), salt=0, goods=None,
             loot=None, y=G):
    """An Earth Kingdom building: optional podium, stone plinth, plaster between dark timber,
    lattice windows, a hip roof with upturned eaves (a skirt roof and an inset upper storey
    when storeys == 2), and a shop front (open counter, cloth awning, banners) or a door.
    Returns the floor block y."""
    F = podium(b, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y, pod, front)
    H = 5
    bay = 3 if (x1 - x0) % 3 == 0 else 4 if (x1 - x0) % 4 == 0 else 3
    timber_walls(b, x0, z0, x1, z1, F + 1, F + H, plaster=plaster, bay=bay, salt=salt)
    air(b, x0 + 1, F + 1, z0 + 1, x1 - 1, F + H - 1, z1 - 1)
    fill(b, x0 + 1, F, z0 + 1, x1 - 1, F, z1 - 1, 'minecraft:spruce_planks')
    fill(b, x0 + 1, F + H, z0 + 1, x1 - 1, F + H, z1 - 1, 'minecraft:spruce_planks')
    side_windows(b, x0, z0, x1, z1, F + 2, front, bay)
    cells = front_cells(x0, z0, x1, z1, front)
    dx, dz = FACE[front]
    mid = len(cells) // 2
    if kind == 'shop':
        # open counter between the corner posts, a doorway in the middle
        for i, (x, z) in enumerate(cells[1:-1], start=1):
            for yy in range(F + 1, F + 4):
                put(b, (x, yy, z), 'minecraft:air')
            if i % bay == 0:
                fill(b, x, F + 1, z, x, F + 3, z, 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
            elif i != mid:
                if noise(x, F, z, salt + 1) < 0.5:
                    put(b, (x, F + 1, z), 'minecraft:barrel', {'facing': front, 'open': 'false'})
                else:
                    slab(b, (x, F + 1, z), 'minecraft:spruce_slab', 'top')
                    if goods:
                        g_ = goods[i % len(goods)]
                        put(b, (x, F + 2, z), *g_) if isinstance(g_, tuple) else \
                            put(b, (x, F + 2, z), g_)
        # a cloth awning under the eave, reaching a block beyond it, on two end posts
        color = awning or 'green'
        for i, (x, z) in enumerate(cells):
            for k in (1, 2, 3):
                ax, az = x + dx * k, z + dz * k
                trapdoor(b, (ax, F + 3, az), 'minecraft:spruce_trapdoor', OPP[front])
                if k != 2:
                    put(b, (ax, F + 4, az), 'minecraft:%s_carpet' % color)
            if i in (0, len(cells) - 1):
                ax, az = x + dx * 3, z + dz * 3
                fill(b, ax, F + 1, az, ax, F + 2, az, 'minecraft:spruce_fence')
    else:
        x, z = cells[mid]
        put(b, (x, F + 1, z), 'minecraft:dark_oak_door',
            {'facing': OPP[front], 'hinge': 'left', 'half': 'lower', 'open': 'false',
             'powered': 'false'})
        put(b, (x, F + 2, z), 'minecraft:dark_oak_door',
            {'facing': OPP[front], 'hinge': 'left', 'half': 'upper', 'open': 'false',
             'powered': 'false'})
        put(b, (x, F + 3, z), 'minecraft:chiseled_stone_bricks' if kind == 'hall' else
            'minecraft:stripped_dark_oak_log', None if kind == 'hall' else {'axis': 'y'})
        for o in (-2, 2):
            if 0 < mid + o < len(cells) - 1:
                wx, wz = cells[mid + o]
                if b.get((wx, F + 2, wz), ('',))[0] == plaster:
                    lattice_window(b, wx, F + 2, wz, front)
    # banners on the corner posts: on the front face for halls and houses, on the side face
    # for shops (the awning takes the front)
    for j, (x, z) in enumerate((cells[0], cells[-1])):
        color = banners[j % len(banners)]
        if not color:
            continue
        if kind == 'shop':
            side = CW[front] if j == 0 else CCW[front]
            sx, sz = FACE[side]
            wall_banner(b, (x + sx, F + 3, z + sz), color, side)
        else:
            wall_banner(b, (x + dx, F + 4, z + dz), color, front)
    lantern(b, ((x0 + x1) // 2, F + H - 1, (z0 + z1) // 2), hanging=True)
    if loot:
        lx, lz = cells[1]
        lx, lz = lx - dx * (z1 - z0 - 1 if front in ('north', 'south') else x1 - x0 - 1), \
            lz - dz * (z1 - z0 - 1 if front in ('north', 'south') else x1 - x0 - 1)
        chest(b, (lx, F + 1, lz), front, loot)
        CHESTS.append((lx, F + 1, lz))
    if storeys == 1:
        hip_roof(b, x0, z0, x1, z1, F + H - 1, roof, over=2)
        return F
    # pagoda: a skirt roof, then an inset upper storey under the main roof
    hip_roof(b, x0, z0, x1, z1, F + H - 1, roof, over=2, layers=3)
    ux0, uz0, ux1, uz1 = x0 + 1, z0 + 1, x1 - 1, z1 - 1
    U = F + H + 1
    timber_walls(b, ux0, uz0, ux1, uz1, U, U + 3, plaster=plaster,
                 base=[('minecraft:stripped_dark_oak_log', 1)], bay=bay, salt=salt + 3)
    for yy in (U,):
        for (x, z) in front_cells(ux0, uz0, ux1, uz1, 'north') + front_cells(ux0, uz0, ux1, uz1, 'south') \
                + front_cells(ux0, uz0, ux1, uz1, 'east') + front_cells(ux0, uz0, ux1, uz1, 'west'):
            log(b, (x, yy, z), 'minecraft:stripped_dark_oak_log', 'x' if z in (uz0, uz1) else 'z')
    air(b, ux0 + 1, U, uz0 + 1, ux1 - 1, U + 2, uz1 - 1)
    fill(b, ux0 + 1, U + 3, uz0 + 1, ux1 - 1, U + 3, uz1 - 1, 'minecraft:spruce_planks')
    ucells = front_cells(ux0, uz0, ux1, uz1, front)
    for i, (x, z) in enumerate(ucells):
        if 0 < i < len(ucells) - 1 and i % bay != 0:
            lattice_window(b, x, U + 1, z, front)
    side_windows(b, ux0, uz0, ux1, uz1, U + 1, front, bay)
    lantern(b, ((ux0 + ux1) // 2, U + 2, (uz0 + uz1) // 2), hanging=True)
    hip_roof(b, ux0, uz0, ux1, uz1, U + 3, roof, over=2)
    return F


def stall(b, x0, z0, w, d, front, color, goods, salt):
    """A market stall: four posts, a cloth canopy, a counter on the front with goods on it."""
    x1, z1 = x0 + w - 1, z0 + d - 1
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        fill(b, x, G + 1, z, x, G + 3, z, 'minecraft:spruce_fence')
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            put(b, (x, G + 4, z), 'minecraft:spruce_slab', {'type': 'bottom', 'waterlogged': 'false'})
            put(b, (x, G + 5, z), 'minecraft:%s_carpet' % color)
    cells = front_cells(x0, z0, x1, z1, front)
    for i, (x, z) in enumerate(cells[1:-1] if len(cells) > 2 else cells):
        g_ = goods[(i + salt) % len(goods)]
        if isinstance(g_, tuple):
            put(b, (x, G + 1, z), *g_)
        else:
            put(b, (x, G + 1, z), g_)
    back = front_cells(x0, z0, x1, z1, OPP[front])
    for (x, z) in back[1:-1]:
        put(b, (x, G + 1, z), 'minecraft:barrel', {'facing': 'up', 'open': 'false'})


CABBAGE = ('minecraft:composter', {'level': '7'})
GOODS_FOOD = [CABBAGE, 'minecraft:melon', 'minecraft:pumpkin', 'minecraft:hay_block',
              ('minecraft:barrel', {'facing': 'up', 'open': 'false'})]
GOODS_CLOTH = ['minecraft:white_wool', 'minecraft:lime_wool', 'minecraft:yellow_wool',
               ('minecraft:loom', {'facing': 'north'})]
GOODS_POTS = [('minecraft:decorated_pot', {'facing': 'north', 'waterlogged': 'false'}),
              'minecraft:potted_bamboo', ('minecraft:barrel', {'facing': 'up', 'open': 'false'}),
              'minecraft:flower_pot']
GOODS_SMITH = [('minecraft:anvil', {'facing': 'north'}),
               ('minecraft:grindstone', {'face': 'floor', 'facing': 'north'}),
               ('minecraft:smithing_table', None)]


def cabbage_cart(b, x, z, along):
    """The cabbage merchant's cart: two composters heaped with leaves, wheels, a shaft."""
    dx, dz = FACE[along]
    for k in (0, 1):
        cx, cz = x + dx * k, z + dz * k
        put(b, (cx, G + 1, cz), 'minecraft:composter', {'level': '7'})
        leaves(b, (cx, G + 2, cz), 'minecraft:azalea_leaves')
        for side in (CW[along], CCW[along]):
            sx, sz = FACE[side]
            trapdoor(b, (cx + sx, G + 1, cz + sz), 'minecraft:dark_oak_trapdoor', side,
                     'bottom', 'true')
    hx, hz = x - dx, z - dz
    put(b, (hx, G + 1, hz), 'minecraft:spruce_fence')


def lamp_post(b, x, z, y=G):
    put(b, (x, y + 1, z), 'minecraft:stone_brick_wall')
    fill(b, x, y + 2, z, x, y + 3, z, 'minecraft:spruce_fence')
    lantern(b, (x, y + 4, z))


def tree(b, x, z, kind, h, r, y=G, salt=0):
    """A small tree: trunk h high, a lumpy leaf crown radius r. Leaves are persistent."""
    logs = {'oak': 'minecraft:oak_log', 'cherry': 'minecraft:cherry_log',
            'pine': 'minecraft:spruce_log', 'azalea': 'minecraft:oak_log',
            'birch': 'minecraft:birch_log'}[kind]
    leaf = {'oak': ['minecraft:oak_leaves'], 'cherry': ['minecraft:cherry_leaves'],
            'pine': ['minecraft:spruce_leaves'],
            'azalea': ['minecraft:azalea_leaves', 'minecraft:flowering_azalea_leaves'],
            'birch': ['minecraft:birch_leaves']}[kind]
    if b.get((x, y, z), ('',))[0] not in ('minecraft:grass_block', 'minecraft:dirt'):
        put(b, (x, y, z), 'minecraft:dirt')
    for yy in range(y + 1, y + h + 1):
        log(b, (x, yy, z), logs)
    cy = y + h
    if kind == 'pine':
        for yy in range(y + 3, y + h + 3):
            rr = max(0, int((y + h + 2 - yy) * r / (h - 1) + 0.5))
            for ox in range(-rr, rr + 1):
                for oz in range(-rr, rr + 1):
                    if abs(ox) + abs(oz) <= rr and (ox or oz or yy > y + h):
                        if is_air(b, (x + ox, yy, z + oz)):
                            leaves(b, (x + ox, yy, z + oz), leaf[0])
        return
    for ox in range(-r, r + 1):
        for oy in range(-1, r):
            for oz in range(-r, r + 1):
                d = (ox * ox + (oy * 1.4) ** 2 + oz * oz) ** 0.5
                if d <= r + 0.2 - noise(x + ox, cy + oy, z + oz, salt) * 0.9:
                    p = (x + ox, cy + oy, z + oz)
                    if is_air(b, p):
                        leaves(b, p, leaf[int(noise(*p, salt=salt + 1) * len(leaf))])
    # a couple of branches
    for (ox, oz) in ((1, 0), (0, -1)):
        if h > 3:
            log(b, (x + ox, cy - 1, z + oz), logs, 'x' if ox else 'z')


def well(b, cx, cz):
    """The market well under a little four-post roof."""
    for x in range(cx - 1, cx + 2):
        for z in range(cz - 1, cz + 2):
            if (x, z) == (cx, cz):
                put(b, (x, G, z), 'minecraft:water', {'level': '0'})
                put(b, (x, G - 1, z), 'minecraft:water', {'level': '0'})
            else:
                put(b, (x, G + 1, z), 'minecraft:stone_bricks')
    for (x, z) in ((cx - 2, cz - 2), (cx + 2, cz - 2), (cx - 2, cz + 2), (cx + 2, cz + 2)):
        fill(b, x, G + 1, z, x, G + 3, z, 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    fill(b, cx - 2, G + 4, cz - 2, cx + 2, G + 4, cz + 2, 'minecraft:dark_oak_planks')
    hip_roof(b, cx - 2, cz - 2, cx + 2, cz + 2, G + 4, 'green', over=1)
    chain(b, cx, G + 2, G + 3, cz)


def pailou(b, cx, cz, axis, half):
    """A pailou: a ceremonial gateway of two stone-footed timber posts, a carved beam with a
    hanging name board, and its own little upturned roof. `axis` is the beam's direction."""
    ends = [(cx - half, cz), (cx + half, cz)] if axis == 'x' else [(cx, cz - half), (cx, cz + half)]
    for (x, z) in ends:
        put(b, (x, G + 1, z), 'minecraft:chiseled_stone_bricks')
        fill(b, x, G + 2, z, x, G + 7, z, 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    if axis == 'x':
        for x in range(cx - half - 1, cx + half + 2):
            log(b, (x, G + 7, cz), 'minecraft:stripped_dark_oak_log', 'x')
            if abs(x - cx) < half:
                put(b, (x, G + 6, cz), 'minecraft:dark_oak_planks')
        for x in range(cx - 2, cx + 3):
            put(b, (x, G + 5, cz), 'minecraft:green_concrete' if abs(x - cx) < 2 else 'minecraft:gold_block')
        for x in (cx - half + 1, cx + half - 1):
            lantern(b, (x, G + 5, cz), hanging=True)
        hip_roof(b, cx - half, cz, cx + half, cz, G + 8, 'green', over=1, shallow=0)
    else:
        for z in range(cz - half - 1, cz + half + 2):
            log(b, (cx, G + 7, z), 'minecraft:stripped_dark_oak_log', 'z')
            if abs(z - cz) < half:
                put(b, (cx, G + 6, z), 'minecraft:dark_oak_planks')
        for z in range(cz - 2, cz + 3):
            put(b, (cx, G + 5, z), 'minecraft:green_concrete' if abs(z - cz) < 2 else 'minecraft:gold_block')
        for z in (cz - half + 1, cz + half - 1):
            lantern(b, (cx, G + 5, z), hanging=True)
        hip_roof(b, cx, cz - half, cx, cz + half, G + 8, 'green', over=1, shallow=0)


def marketplace(b):
    ground_layer(b)
    # north row: shops facing south onto the square
    building(b, 20, 4, 28, 12, 'south', 'shop', 2, 'green', awning='green',
             banners=('green', 'yellow'), salt=120, goods=GOODS_FOOD)
    building(b, 31, 5, 38, 12, 'south', 'shop', 1, 'brown', awning='yellow',
             banners=('yellow', 'green'), salt=121, goods=GOODS_POTS)
    building(b, 41, 4, 51, 13, 'south', 'shop', 2, 'green_gold', pod=1, awning='lime',
             banners=('green', 'green'), salt=122, goods=GOODS_CLOTH, loot=LOOT)
    building(b, 54, 5, 59, 12, 'south', 'shop', 1, 'dark', awning='brown',
             banners=(None, 'yellow'), salt=123, goods=GOODS_SMITH)
    # west row: shops facing east
    building(b, 3, 20, 11, 28, 'east', 'shop', 2, 'green', awning='lime',
             banners=('green', 'yellow'), salt=124, goods=GOODS_FOOD)
    building(b, 3, 32, 10, 39, 'east', 'shop', 1, 'brown', awning='white',
             banners=('yellow', None), salt=125, goods=GOODS_POTS)
    building(b, 3, 43, 12, 53, 'east', 'shop', 2, 'green', pod=1, awning='green',
             banners=('green', 'green'), salt=126, goods=GOODS_CLOTH)
    building(b, 3, 57, 10, 64, 'east', 'house', 1, 'dark', banners=(None,), salt=127)
    # south row: the teahouse and shops facing north
    building(b, 19, 66, 29, 76, 'north', 'shop', 2, 'green_gold', pod=1, awning='yellow',
             banners=('yellow', 'yellow'), salt=128, goods=GOODS_POTS)
    building(b, 32, 67, 39, 74, 'north', 'shop', 1, 'green', awning='lime',
             banners=('green', None), salt=129, goods=GOODS_FOOD)
    building(b, 42, 66, 52, 75, 'north', 'shop', 2, 'brown', awning='green',
             banners=('green', 'yellow'), salt=130, goods=GOODS_SMITH)
    building(b, 55, 68, 59, 74, 'north', 'house', 1, 'dark', banners=(None,), salt=131)
    # the poorer edge to the south-west: houses with dark and brown roofs, a cabbage patch
    building(b, 3, 70, 11, 77, 'east', 'house', 1, 'dark', banners=(None,), salt=132)
    building(b, 3, 83, 10, 90, 'east', 'house', 1, 'brown', banners=(None,), salt=133)
    building(b, 44, 84, 52, 91, 'north', 'house', 1, 'dark', banners=(None,), salt=134)
    for x in range(17, 40):
        for z in range(82, 95):
            if (x - 17) % 4 == 3:
                put(b, (x, G, z), 'minecraft:water', {'level': '0'}) if (x - 17) % 8 == 7 \
                    else put(b, (x, G, z), 'minecraft:dirt_path')
            else:
                put(b, (x, G, z), 'minecraft:farmland', {'moisture': '7'})
                if noise(x, 2, z, 135) < 0.85:
                    put(b, (x, G + 1, z), 'minecraft:potatoes', {'age': '7'})
    for x in range(16, 41):
        for z in (81, 95):
            put(b, (x, G + 1, z), 'minecraft:spruce_fence')
    for z in range(81, 96):
        for x in (16, 40):
            put(b, (x, G + 1, z), 'minecraft:spruce_fence')
    put(b, (28, G + 1, 81), 'minecraft:spruce_fence_gate',
        {'facing': 'south', 'in_wall': 'false', 'open': 'false', 'powered': 'false'})
    tree(b, 13, 79, 'oak', 5, 3, salt=136)
    tree(b, 44, 96, 'oak', 4, 2, salt=137)
    tree(b, 55, 85, 'pine', 7, 3, salt=138)
    # the square: the well, stall rows, carts, lamps, a few trees in planters
    well(b, 38, 41)
    stalls = [(23, 26, 'south', 'green', GOODS_FOOD), (29, 26, 'south', 'yellow', GOODS_POTS),
              (45, 26, 'south', 'lime', GOODS_CLOTH), (51, 26, 'south', 'brown', GOODS_FOOD),
              (23, 54, 'north', 'yellow', GOODS_FOOD), (29, 54, 'north', 'green', GOODS_SMITH),
              (45, 54, 'north', 'white', GOODS_POTS), (51, 54, 'north', 'green', GOODS_FOOD),
              (23, 36, 'east', 'lime', GOODS_CLOTH), (23, 44, 'east', 'yellow', GOODS_FOOD)]
    for i, (x, z, f, col, goods) in enumerate(stalls):
        w, d = (4, 3) if f in ('north', 'south') else (3, 4)
        stall(b, x, z, w, d, f, col, goods, i)
    cabbage_cart(b, 33, 33, 'east')
    cabbage_cart(b, 44, 47, 'west')
    cabbage_cart(b, 16, 58, 'north')
    for (x, z) in ((20, 22), (56, 22), (20, 60), (56, 60), (32, 22), (44, 22), (32, 60),
                   (44, 60), (16, 30), (16, 48), (60, 30), (60, 52), (14, 18), (28, 18),
                   (40, 15), (52, 15), (14, 64), (31, 64), (48, 79), (24, 79)):
        lamp_post(b, x, z)
    for (x, z) in ((33, 47), (43, 35)):
        for ox in (-1, 0, 1):
            for oz in (-1, 0, 1):
                put(b, (x + ox, G + 1, z + oz), 'minecraft:stone_bricks' if (ox or oz)
                    else 'minecraft:grass_block', None if (ox or oz) else {'snowy': 'false'})
        tree(b, x, z, 'azalea', 4, 2, y=G + 1, salt=139 + x)
    # pailou gateways where the streets enter the square
    pailou(b, 38, SQ[1] - 2, 'x', 4)
    pailou(b, SQ[2] + 3, GATE_Z, 'z', 4)
    pailou(b, 38, SQ[3] + 2, 'x', 4)
    # townsfolk and merchants
    for (role, x, z, note) in (
            ('merchant', 24, 2 + 13, 'north row grocer, at the counter'),
            ('merchant', 46, 18, "the cloth merchant's front"),
            ('merchant', 14, 24, 'west row grocer'),
            ('merchant', 24, 62, 'teahouse front'),
            ('merchant', 25, 30, 'vegetable stall'),
            ('merchant', 47, 51, 'pottery stall'),
            ('merchant', 32, 35, 'the cabbage cart'),
            ('townsfolk', 38, 38, 'by the well'),
            ('townsfolk', 30, 41, 'market square'),
            ('townsfolk', 50, 44, 'market square, east side'),
            ('townsfolk', 18, 40, 'west street'),
            ('townsfolk', 40, 63, 'south street'),
            ('farmer', 28, 80, 'cabbage patch gate'),
            ('guard', 17, 15, 'by the arena pavilion'),
            ('rumble_spectator', 16, 6, 'queueing at the arena pavilion')):
        npc(role, x, G + 1, z, note)


# --- the walled estate on the outskirts ---------------------------------------------------------

EST = (63, 6, 98, 94)         # estate wall x0, z0, x1, z1


def estate_wall(b, x0, z0, x1, z1, gate_z):
    """White plaster wall on a stone base, dark posts, capped with green tile both ways."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x not in (x0, x1) and z not in (z0, z1):
                continue
            if x == x0 and abs(z - gate_z) <= 2:
                continue
            along = x + z
            put(b, (x, G, z), 'minecraft:stone_bricks')
            put(b, (x, G + 1, z), tex(BRICKS, x, G + 1, z, 140))
            for y in range(G + 2, G + 5):
                if along % 6 == 0 or (x in (x0, x1) and z in (z0, z1)):
                    log(b, (x, y, z), 'minecraft:stripped_dark_oak_log')
                else:
                    put(b, (x, y, z), 'minecraft:calcite')
            put(b, (x, G + 5, z), 'minecraft:oxidized_cut_copper')
            slab(b, (x, G + 6, z), 'minecraft:oxidized_cut_copper_slab', 'bottom')
    # the cap's eaves, stairs on both faces sloping down from the ridge
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x not in (x0, x1) and z not in (z0, z1)) or (x == x0 and abs(z - gate_z) <= 2):
                continue
            for f, (dx, dz) in FACE.items():
                p = (x + dx, G + 5, z + dz)
                if p in b and b[p][0] in ('minecraft:oxidized_cut_copper',):
                    continue
                q = b.get((x + dx, G + 4, z + dz))
                if q and q[0] in ('minecraft:calcite', 'minecraft:stripped_dark_oak_log'):
                    continue
                if (x + dx in (x0, x1) and z0 <= z + dz <= z1) or (z + dz in (z0, z1) and x0 <= x + dx <= x1):
                    continue
                stair(b, p, 'minecraft:oxidized_cut_copper_stairs', OPP[f])


def gatehouse(b, x, gate_z):
    """The estate gate: a deep timber gateway with a two-tier green and gold roof, the emblem
    over the opening, lanterns, guards."""
    x0, x1, z0, z1 = x - 2, x + 2, gate_z - 4, gate_z + 4
    fill(b, x0, G, z0, x1, G, z1, 'minecraft:polished_andesite')
    for (px, pz) in ((x0, z0), (x0, z1), (x1, z0), (x1, z1), (x0, gate_z - 3), (x0, gate_z + 3),
                     (x1, gate_z - 3), (x1, gate_z + 3)):
        fill(b, px, G + 1, pz, px, G + 6, pz, 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    for z in (z0 + 1, z1 - 1):
        for xx in range(x0, x1 + 1):
            fill(b, xx, G + 1, z, xx, G + 6, z, 'minecraft:calcite') \
                if xx not in (x0, x1) else None
    fill(b, x0, G + 7, z0, x1, G + 7, z1, 'minecraft:dark_oak_planks')
    for z in range(gate_z - 2, gate_z + 3):
        log(b, (x0, G + 6, z), 'minecraft:stripped_dark_oak_log', 'z')
        log(b, (x1, G + 6, z), 'minecraft:stripped_dark_oak_log', 'z')
    for zz in (gate_z - 2, gate_z + 2):
        for xx in (x0, x1):
            stair(b, (xx, G + 5, zz), 'minecraft:dark_oak_stairs', 'north' if zz < gate_z else 'south',
                  half='top')
    hip_roof(b, x0, z0, x1, z1, G + 7, 'green_gold', over=2, layers=3)
    fill(b, x0 + 1, G + 9, z0 + 1, x1 - 1, G + 9, z1 - 1, 'minecraft:dark_oak_planks')
    fill(b, x0 + 1, G + 10, z0 + 1, x1 - 1, G + 11, z1 - 1, 'minecraft:calcite')
    for zz in range(z0 + 1, z1, 2):
        for xx in (x0 + 1, x1 - 1):
            log(b, (xx, G + 10, zz), 'minecraft:stripped_dark_oak_log')
            log(b, (xx, G + 11, zz), 'minecraft:stripped_dark_oak_log')
    hip_roof(b, x0 + 1, z0 + 1, x1 - 1, z1 - 1, G + 12, 'green_gold', over=2)
    for zz in (gate_z - 3, gate_z + 3):
        wall_banner(b, (x0 - 1, G + 5, zz), 'green', 'west')
        lantern(b, (x0 - 1, G + 1, zz))
    for (zz, note) in ((gate_z - 3, 'estate gate, north post'), (gate_z + 3, 'estate gate, south post')):
        npc('guard', x0 - 2, G + 1, zz, note)


def pond(b, cx, cz, rx, rz):
    """A garden pond two deep with a stone kerb, lily pads and an arched bridge across it."""
    cells = set()
    for x in range(cx - rx - 1, cx + rx + 2):
        for z in range(cz - rz - 1, cz + rz + 2):
            d = ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2 + (smooth(x, 0, z, 3, 150) - 0.5) * 0.5
            if d <= 1.0:
                cells.add((x, z))
    for (x, z) in cells:
        put(b, (x, G - 3, z), 'minecraft:clay')
        put(b, (x, G - 2, z), 'minecraft:water', {'level': '0'})
        put(b, (x, G - 1, z), 'minecraft:water', {'level': '0'})
        put(b, (x, G, z), 'minecraft:water', {'level': '0'})
        if noise(x, 3, z, 151) < 0.08:
            put(b, (x, G + 1, z), 'minecraft:lily_pad')
    for (x, z) in cells:
        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1), (1, -1), (-1, 1)):
            q = (x + dx, z + dz)
            if q not in cells:
                put(b, (q[0], G, q[1]), 'minecraft:mossy_cobblestone' if noise(*q, 0, 152) < 0.3
                    else 'minecraft:stone_bricks')
                put(b, (q[0], G - 1, q[1]), 'minecraft:stone_bricks')
    # arched bridge north-south over the middle
    zs = sorted(z for (x, z) in cells if x == cx)
    z0, z1 = zs[0] - 1, zs[-1] + 1
    L = z1 - z0
    for i, z in enumerate(range(z0, z1 + 1)):
        rise = int(round(2 * math.sin(math.pi * i / L)))
        for x in (cx - 1, cx, cx + 1):
            if i in (0, L):
                stair(b, (x, G + 1, z), 'minecraft:dark_oak_stairs', 'south' if i == 0 else 'north')
            else:
                slab(b, (x, G + rise, z), 'minecraft:dark_oak_slab', 'top')
        for x in (cx - 2, cx + 2):
            put(b, (x, G + rise + 1, z), 'minecraft:dark_oak_fence') if 0 < i < L else None
    return cells


def garden_pavilion(b, x0, z0, size, roof='gold'):
    x1, z1 = x0 + size - 1, z0 + size - 1
    fill(b, x0, G + 1, z0, x1, G + 1, z1, 'minecraft:polished_andesite')
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        fill(b, x, G + 2, z, x, G + 4, z, 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                log(b, (x, G + 5, z), 'minecraft:stripped_dark_oak_log',
                    'x' if z in (z0, z1) and x not in (x0, x1) else
                    'z' if x in (x0, x1) and z not in (z0, z1) else 'y')
    fill(b, x0 + 1, G + 5, z0 + 1, x1 - 1, G + 5, z1 - 1, 'minecraft:dark_oak_planks')
    hip_roof(b, x0, z0, x1, z1, G + 5, roof, over=1)
    lantern(b, ((x0 + x1) // 2, G + 4, (z0 + z1) // 2), hanging=True)
    stair(b, ((x0 + x1) // 2 - 1, G + 2, z0 + 1), 'minecraft:dark_oak_stairs', 'north')
    stair(b, ((x0 + x1) // 2 + 1, G + 2, z0 + 1), 'minecraft:dark_oak_stairs', 'north')


def bamboo(b, x, z, h):
    if b.get((x, G, z), ('',))[0] != 'minecraft:grass_block':
        grass(b, (x, G, z))
    for i in range(h):
        lv = 'large' if i >= h - 2 else 'small' if i == h - 3 else 'none'
        put(b, (x, G + 1 + i, z), 'minecraft:bamboo', {'age': '1', 'leaves': lv, 'stage': '0'})


def path(b, x0, z0, x1, z1, mix=None):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            put(b, (x, G, z), tex(mix or [('minecraft:polished_andesite', 3),
                                          ('minecraft:stone_bricks', 1)], x, G, z, 155))


def spirit_screen(b, x, cz):
    """A spirit screen inside the gate: a free-standing stone wall the path walks round, the
    Earth Kingdom emblem on its face toward the gate, a little green tiled cap."""
    for z in range(cz - 4, cz + 5):
        put(b, (x, G + 1, z), 'minecraft:stone_bricks')
        for y in range(G + 2, G + 9):
            put(b, (x, y, z), 'minecraft:calcite' if abs(z - cz) < 4 else 'minecraft:stone_bricks')
    emblem(b, x, G + 5, cz, 'z', 3, 'minecraft:gold_block', 'minecraft:chiseled_stone_bricks')
    hip_roof(b, x, cz - 4, x, cz + 4, G + 9, 'green', over=1, shallow=0)
    # the path splits round it
    path(b, x - 1, cz - 6, x + 1, cz - 5)
    path(b, x - 1, cz + 5, x + 1, cz + 6)


def estate(b):
    x0, z0, x1, z1 = EST
    estate_wall(b, x0, z0, x1, z1, GATE_Z)
    # paths first, buildings over them
    path(b, x0 + 1, GATE_Z - 2, 78, GATE_Z + 2)
    path(b, 70, 23, 72, GATE_Z - 3)
    path(b, 70, GATE_Z + 3, 72, 62)
    gatehouse(b, x0, GATE_Z)
    # the main hall: a grand two-storey hall on a high podium facing the gate
    building(b, 80, 31, 94, 51, 'west', 'hall', 2, 'green_gold', pod=2,
             plaster='minecraft:calcite', banners=('green', 'yellow'), salt=160)
    spirit_screen(b, 70, GATE_Z)
    # side halls: north (facing south) and the west guest hall (facing east), single roofs
    building(b, 68, 11, 90, 20, 'south', 'hall', 1, 'green', pod=1, banners=('green', None),
             salt=161)
    building(b, 66, 25, 73, 34, 'east', 'house', 1, 'green', pod=1, banners=(None,), salt=162)
    building(b, 66, 48, 73, 57, 'east', 'house', 1, 'green', pod=1, banners=(None,), salt=163)
    # the garden: pond, bridge, pavilion, trees, bamboo, rocks
    pond(b, 83, 75, 9, 7)
    garden_pavilion(b, 69, 66, 5, 'gold')
    garden_pavilion(b, 89, 61, 5, 'green')
    for (x, z, kind, h, r) in ((68, 80, 'cherry', 5, 3), (75, 88, 'cherry', 5, 3),
                               (94, 70, 'cherry', 4, 2), (95, 88, 'pine', 8, 3),
                               (67, 89, 'pine', 7, 3), (77, 62, 'azalea', 4, 2),
                               (93, 56, 'oak', 5, 3), (95, 24, 'pine', 8, 3),
                               (67, 39, 'cherry', 4, 2), (75, 28, 'azalea', 3, 2),
                               (95, 10, 'oak', 5, 3), (86, 90, 'azalea', 3, 2)):
        tree(b, x, z, kind, h, r, salt=x * 3 + z)
    for z in range(9, 20):
        for x in (65, 66):
            if noise(x, 0, z, 170) < 0.7:
                bamboo(b, x, z, 5 + int(noise(x, 1, z, 171) * 4))
    for x in range(85, 97):
        for z in (91, 92):
            if noise(x, 0, z, 172) < 0.6:
                bamboo(b, x, z, 5 + int(noise(x, 1, z, 173) * 4))
    for (x, z) in ((76, 70), (92, 79), (78, 84), (88, 70)):
        put(b, (x, G + 1, z), 'minecraft:mossy_cobblestone')
        put(b, (x + 1, G + 1, z), 'minecraft:andesite')
        put(b, (x, G + 2, z), 'minecraft:mossy_cobblestone_slab', {'type': 'bottom', 'waterlogged': 'false'})
    for (x, z) in ((75, 37), (75, 45), (69, 23), (69, 60), (79, 64), (87, 64)):
        lamp_post(b, x, z)
    npc('noble', 79, G + 3, 37, 'on the main hall podium')
    npc('noble', 71, G + 2, 68, 'in the garden pavilion')
    npc('townsfolk', 82, G + 1, 64, 'estate garden path')
    npc('guard', 73, G + 1, 41, 'estate forecourt, behind the spirit screen')


# --- the pavilion over the shaft ------------------------------------------------------------------

def shaft_mouth(b):
    """Floor the shaft over at plaza level except the last stair run (railed), and raise a
    two-tier pavilion over it -- the arena's way in."""
    lo, hi = SHAFT0, SHAFT0 + 10
    fill(b, 1, G, 1, 15, G, 15, 'minecraft:polished_andesite')
    fill(b, lo + 1, G, lo + 1, hi - 1, G, hi - 1, 'minecraft:stone_bricks')
    air(b, 1, G + 1, 1, 15, G + 10, 15)
    # the stairs emerge at the south-west: hole over the SE landing and the last run
    top = [(x, z) for x in range(lo + 1, hi) for z in range(lo + 1, hi)]
    k_runs = (G - CONC) // 3
    order = ['SE', 'SW', 'NW', 'NE']
    last_from = order[(k_runs - 1) % 4]
    cx, cz = CORNERS[last_from]
    hole = set()
    for x in range(cx, cx + 3):
        for z in range(cz, cz + 3):
            hole.add((x, z))
    # the run out of that corner (3 rows), less its top row which is at plaza level
    run_cells = {'SE': [(x, z) for x in (8, 9) for z in (10, 11, 12)],
                 'SW': [(x, z) for x in (4, 5, 6) for z in (8, 9)],
                 'NW': [(x, z) for x in (8, 7) for z in (4, 5, 6)],
                 'NE': [(x, z) for x in (10, 11, 12) for z in (5, 4)]}[last_from]
    hole |= set(run_cells)
    if last_from == 'SE':
        run_cells = [(x, z) for x in (9, 8) for z in (10, 11, 12)]
    for (x, z) in hole:
        put(b, (x, G, z), 'minecraft:air')
    # the run's top step is level with the floor: keep it a stair, not a block
    top_row = {'SE': [(7, z) for z in (10, 11, 12)], 'SW': [(x, 7) for x in (4, 5, 6)],
               'NW': [(9, z) for z in (4, 5, 6)], 'NE': [(x, 9) for x in (10, 11, 12)]}[last_from]
    heading = {'SE': 'west', 'SW': 'north', 'NW': 'east', 'NE': 'south'}[last_from]
    for (x, z) in top_row:
        stair(b, (x, G, z), 'minecraft:stone_brick_stairs', heading)
    for (x, z) in hole:
        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, z + dz)
            if q in hole or b.get((q[0], G, q[1]), ('',))[0] == 'minecraft:stone_brick_stairs':
                continue
            put(b, (q[0], G + 1, q[1]), 'minecraft:andesite_wall') \
                if b.get((q[0], G + 1, q[1]), ('minecraft:air',))[0] == 'minecraft:air' else None
    # the pavilion: columns round the 15 x 15 podium, a skirt roof, an upper roof
    for x in (1, 5, 11, 15):
        for z in (1, 5, 11, 15):
            if x in (1, 15) or z in (1, 15):
                fill(b, x, G + 1, z, x, G + 5, z, 'minecraft:stripped_dark_oak_log', {'axis': 'y'})
    for x in range(1, 16):
        for z in range(1, 16):
            if x in (1, 15) or z in (1, 15):
                log(b, (x, G + 6, z), 'minecraft:stripped_dark_oak_log',
                    'x' if z in (1, 15) and x not in (1, 15) else
                    'z' if x in (1, 15) and z not in (1, 15) else 'y')
    fill(b, 2, G + 6, 2, 14, G + 6, 14, 'minecraft:dark_oak_planks')
    hip_roof(b, 1, 1, 15, 15, G + 6, 'green_gold', over=2, layers=3)
    fill(b, 3, G + 8, 3, 13, G + 8, 13, 'minecraft:dark_oak_planks')
    for x in range(3, 14):
        for z in range(3, 14):
            if x in (3, 13) or z in (3, 13):
                for y in (G + 9, G + 10):
                    if (x + z) % 2 == 0 or (x in (3, 13) and z in (3, 13)):
                        log(b, (x, y, z), 'minecraft:stripped_dark_oak_log')
                    else:
                        put(b, (x, y, z), 'minecraft:calcite')
    hip_roof(b, 3, 3, 13, 13, G + 11, 'green_gold', over=2)
    for (x, z) in ((5, 8), (11, 8), (8, 5), (8, 11)):
        lantern(b, (x, G + 5, z), hanging=True)
    for (x, z, f) in ((16, 5, 'east'), (16, 11, 'east'), (5, 16, 'south'), (11, 16, 'south')):
        wall_banner(b, (x, G + 4, z), 'green' if (x + z) % 2 else 'yellow', f)
    # the arena sign: the emblem on a screen wall facing the square
    npc('rumble_spectator', 7 + SHAFT_OFF, G + 1, 14 + SHAFT_OFF, 'pavilion, by the stair down')


# --- main ------------------------------------------------------------------------------------

SCRATCH = None


def build():
    b = {}
    void = cavern(b)
    broken_front_rows(b)
    badgermole_passage(b)
    announcer_booth(b)
    lights(b, void)
    low_lights(b)
    parapet_and_banners(b)
    wall_crystals(b, void)
    stalactites(b, void)
    concourse_details(b, void)
    cavern_npcs(b)
    marketplace(b)
    estate(b)
    shaft = {}
    stair_shaft(shaft)
    shaft_lanterns(shaft)
    shaft_mouth(shaft)
    for (x, y, z), v in shaft.items():
        b[(x + SHAFT_OFF, y, z + SHAFT_OFF)] = v
    outside = [p for p in b if not (0 <= p[0] < N and 0 <= p[2] < N and p[1] >= 0)]
    if outside:
        raise SystemExit('blocks outside the footprint, e.g. %s' % (outside[:5],))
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


def cavern_npcs(b):
    npc('rumble_fighter', C - 6, FLOOR + 2, C, 'in the ring, west mark')
    npc('rumble_fighter', C + 6, FLOOR + 2, C, 'in the ring, east mark')
    npc('rumble_fighter', C + PASS_W + 2, FLOOR + 1, C + 32, "the fighters' alcove off the passage")
    npc('lava_master', C + PASS_W + 3, FLOOR + 1, C + 33, "the lavabending master, in the fighters' alcove")
    npc('guard', 17 + SHAFT_OFF, CONC + 1, 11 + SHAFT_OFF, 'at the foot of the stair shaft')
    # spectators on seats round the bowl (rows 3-9, clear of the broken front rows)
    for i, (a, t) in enumerate(((0.35, 4), (1.0, 6), (1.9, 3), (2.6, 8), (3.4, 5), (4.0, 7),
                                (5.0, 4), (5.6, 9))):
        ca, sa = math.cos(a), math.sin(a)
        s = (TIER0 + 2 * t + 0.25) / norm(ca, sa)
        x, z = int(round(C + ca * s)), int(round(C + sa * s))
        for _ in range(4):
            g, kind = column_ground(x, z)
            if kind == 'tier' and is_air(b, (x, g + 1, z)) and is_air(b, (x, g + 2, z)) \
                    and not is_air(b, (x, g, z)):
                npc('rumble_spectator', x, g + 1, z, 'on the seats, row %d' % (int(
                    (norm(x - C, z - C) - TIER0) // 2)))
                break
            x += 1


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
        views = {
            'rumble_cavern': (0, 0, 0, N - 1, PEAK + 2, N - 1),
            'rumble_market': (0, G - 1, 0, N - 1, TOP + 30, N - 1),
            'rumble_ring': (C - 24, 0, C - 24, C + 24, 34, C + 24),
            'rumble_passage': (C - 14, 0, C + 6, C + 14, DECK + 8, N - 1),
            'rumble_shaft': (0, CONC - 2, 0, 24, TOP + 12, 22),
            'rumble_booth': (C - 22, CONC - 8, 0, C + 22, PEAK + SHELL, 26),
            'rumble_north': (0, 0, 0, N - 1, PEAK + 2, C + 16),
            'rumble_estate': (58, G - 1, 0, N - 1, TOP + 30, N - 1),
            'rumble_square': (0, G - 1, 0, 62, TOP + 30, 80),
        }
        for name, box in views.items():
            write_structure(name, section(b, None, *box), out_dir=out, check_gates=False)
    print('chests', CHESTS)
    raise SystemExit(1 if problems else 0)


if __name__ == '__main__':
    main()
