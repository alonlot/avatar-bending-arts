"""Shared architectural vocabulary of Agna Qel'a (structure brief, AM-21).

The show's language, as reusable builders: rounded domes and half-domes, slender towers that end
in pointed spires, pointed arches for doors and windows, light-blue painted trim bands, whale-bone
ribs inside every large span and one carved-ice block per facade. Every builder writes into a build
dict b {(x, y, z): (name, props, be)} (water_nbt's format) and is deterministic.

Conventions: y0 is the WALK level (the first air cell above the ground); the ground layer is y0-1.
Directions are the four horizontal names used by block states.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

AIR = 'minecraft:air'
SNOW = 'minecraft:snow_block'
PACKED = 'minecraft:packed_ice'
BLUE = 'minecraft:blue_ice'
TRIM = 'minecraft:light_blue_concrete'
WHITE = 'minecraft:white_concrete'
CAP = 'minecraft:smooth_quartz'
STEP = 'minecraft:quartz_stairs'
SLAB = 'minecraft:smooth_quartz_slab'
GLASS = 'minecraft:light_blue_stained_glass'
PANE = 'minecraft:light_blue_stained_glass_pane'
CARVINGS = ('avatarbending:carved_ice_wave', 'avatarbending:carved_ice_moon',
            'avatarbending:carved_ice_ancestor')
NOVICE_LOOT = 'avatarbending:chests/water/agna_qela_novice'

DIRS = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}
# walls of white snow with packed-ice courses: one hue family, ~40 luma apart (skill rule 5)
WALL_MIX = [(SNOW, 1)]


def in_disc(dx, dz, r):
    return dx * dx + dz * dz <= r * r + r * 0.8


def disc(r):
    n = int(math.ceil(r)) + 1
    return [(dx, dz) for dx in range(-n, n + 1) for dz in range(-n, n + 1) if in_disc(dx, dz, r)]


def ring(r):
    return [(dx, dz) for dx, dz in disc(r) if not in_disc(dx, dz, r - 1)]


def is_solid_name(name):
    return name not in (AIR, 'minecraft:water', 'minecraft:light') and name is not None


def carving(salt):
    return CARVINGS[salt % 3]


def put_carving(b, pos, direction, salt):
    W.facing(b, pos, carving(salt), direction)


# --- openings ---------------------------------------------------------------------------------

def arch_cells(width, height):
    """(u, v) cells of a pointed arch opening, u centred on 0, v from 0 (sill) up. Odd widths
    give a pointed apex; the two top rows narrow so it reads as an arch, not a slot."""
    half = width // 2
    cells = []
    for v in range(height):
        rows_from_top = height - 1 - v
        if half == 0:
            reach = 0
        elif rows_from_top == 0:
            reach = 0
        elif rows_from_top == 1 and half >= 1:
            reach = max(0, half - 1)
        else:
            reach = half
        for u in range(-reach, reach + 1):
            cells.append((u, v))
    return cells


def cut_arch(b, base, direction, width, height, fill=AIR, depth=1, frame=None):
    """Cut a pointed arch into a wall whose outer face looks `direction`, starting at `base`
    (the centre of the sill cell on the face) and going `depth` cells inward. Optional frame
    block traced around the opening on the face."""
    fx, fz = DIRS[direction]
    ux, uz = (-fz, fx)      # along the wall
    cells = arch_cells(width, height)
    cellset = set(cells)
    for d in range(depth):
        for u, v in cells:
            pos = (base[0] + ux * u - fx * d, base[1] + v, base[2] + uz * u - fz * d)
            W.put(b, pos, fill) if isinstance(fill, str) else W.put(b, pos, *fill)
    if frame:
        for u, v in cells:
            for du, dv in ((1, 0), (-1, 0), (0, 1), (1, 1), (-1, 1)):
                if (u + du, v + dv) not in cellset and v + dv >= 0:
                    pos = (base[0] + ux * (u + du), base[1] + v + dv, base[2] + uz * (u + du))
                    if pos in b and is_solid_name(b[pos][0]):
                        W.put(b, pos, frame)
    return cells


# --- domes and houses -------------------------------------------------------------------------

def dome_layers(r, h):
    """Radius of each layer of a dome of base radius r and height h (an ellipsoid cap)."""
    out = []
    for dy in range(h + 1):
        t = dy / (h + 0.6)
        out.append(r * math.sqrt(max(0.0, 1 - t * t)))
    return out


def dome(b, cx, y, cz, r, h, shell=SNOW, salt=0, ribs=False, finial=True, inside=AIR,
         trim_course=True):
    """A dome shell on a ring of radius r whose first layer is y. Returns the top y."""
    radii = dome_layers(r, h)
    for dy, rr in enumerate(radii):
        nxt = radii[dy + 1] if dy + 1 < len(radii) else -1
        n = int(math.ceil(rr)) + 1
        for dx in range(-n, n + 1):
            for dz in range(-n, n + 1):
                d = math.sqrt(dx * dx + dz * dz)
                if d > rr + 0.45:
                    continue
                pos = (cx + dx, y + dy, cz + dz)
                if nxt > 0 and d <= nxt - 0.55:
                    if inside:
                        W.put(b, pos, inside)
                    continue
                block = shell
                if trim_course and dy == 0:
                    block = PACKED
                W.put(b, pos, block)
    top = y + len(radii) - 1
    if ribs and r >= 3.5:
        # whale-bone ribs: two arcs crossing under the shell
        for dy, rr in enumerate(radii[:-1]):
            reach = int(rr - 1.2)
            if reach < 1:
                continue
            for s in (-1, 1):
                W.bone(b, (cx + s * reach, y + dy, cz), 'y')
                W.bone(b, (cx, y + dy, cz + s * reach), 'y')
        k = int(radii[-2] - 1) if len(radii) > 1 else 0
        for d in range(-k, k + 1):
            W.bone(b, (cx + d, top - 1, cz), 'x')
            W.bone(b, (cx, top - 1, cz + d), 'z')
    if finial:
        W.put(b, (cx, top + 1, cz), TRIM)
        W.put(b, (cx, top + 2, cz), 'minecraft:end_rod', {'facing': 'up'})
    return top


def dome_house(b, cx, y0, cz, r, wall_h, door, salt, dome_h=None, chest=False, windows=True,
               lantern=True, inner_floor=True):
    """A round ice house: a white wall ring with a packed-ice base course, a light-blue trim band,
    a snow dome (whale-bone ribs when r >= 4), an arched door with a carving over it, arched
    windows of pale-blue glass."""
    dome_h = dome_h or max(2, int(r * 0.9))
    cells = disc(r)
    rg = set(ring(r))
    for dx, dz in cells:
        x, z = cx + dx, cz + dz
        if inner_floor:
            W.put(b, (x, y0 - 1, z), PACKED if (dx, dz) in rg or (dx + dz) % 2 else WHITE)
        for y in range(y0, y0 + wall_h):
            if (dx, dz) in rg:
                if y == y0:
                    W.put(b, (x, y, z), PACKED)
                elif y == y0 + wall_h - 1:
                    W.put(b, (x, y, z), TRIM)
                else:
                    W.put(b, (x, y, z), W.tex(WALL_MIX, x, y, z, salt))
            else:
                W.put(b, (x, y, z), AIR)
    top = dome(b, cx, y0 + wall_h, cz, r, dome_h, salt=salt, ribs=r >= 4)
    # door
    fx, fz = DIRS[door]
    dpos = (cx + fx * r, y0, cz + fz * r)
    # find the actual ring cell on the door axis
    for k in range(r + 1, -1, -1):
        p = (cx + fx * k, y0, cz + fz * k)
        if (fx * k, fz * k) in rg:
            dpos = p
            break
    width = 3 if r >= 4 else 1
    dh = min(wall_h, 3 if width == 1 else 4)
    cut_arch(b, dpos, door, width, dh, depth=2)
    W.put(b, (dpos[0], dpos[1] + dh, dpos[2]), carving(salt), {'facing': door})
    out = (dpos[0] + fx, y0 - 1, dpos[2] + fz)     # the cell in front of the door
    # windows on the other three sides
    if windows and wall_h >= 3:
        for wd in DIRS:
            if wd == door:
                continue
            wx, wz = DIRS[wd]
            for k in range(r + 1, -1, -1):
                if (wx * k, wz * k) in rg:
                    wp = (cx + wx * k, y0 + 1, cz + wz * k)
                    W.put(b, wp, PANE)
                    if wall_h >= 4:
                        W.put(b, (wp[0], wp[1] + 1, wp[2]), PANE)
                    break
    inner = [(dx, dz) for dx, dz in cells if (dx, dz) not in rg]
    if lantern and inner:
        W.lantern(b, (cx, y0 + wall_h + dome_h - 2, cz), hanging=True, soul=True)
        # chain from the crown so the hanging lantern has something to hang from
        for y in range(y0 + wall_h + dome_h - 1, top):
            W.put(b, (cx, y, cz), 'minecraft:chain', {'axis': 'y', 'waterlogged': 'false'})
    if chest and inner:
        bx, bz = -fx * (r - 1), -fz * (r - 1)
        if (bx, bz) in inner:
            W.chest(b, (cx + bx, y0, cz + bz), door, NOVICE_LOOT)
    return top, out


def tower(b, cx, y0, cz, r, h, salt, door=None, spire_h=None, base_course=PACKED,
          balcony=True, tip='minecraft:end_rod'):
    """A slender round tower with trim bands, slit windows and a pointed spire. Returns the tip y."""
    rg = set(ring(r))
    for dx, dz in disc(r):
        x, z = cx + dx, cz + dz
        for y in range(y0, y0 + h):
            if (dx, dz) in rg:
                band = (y - y0) % 6 == 5
                if y == y0:
                    blk = base_course
                elif band:
                    blk = TRIM
                else:
                    blk = W.tex(WALL_MIX, x, y, z, salt)
                W.put(b, (x, y, z), blk)
            else:
                W.put(b, (x, y, z), AIR if y < y0 + h - 1 else PACKED)
    # slit windows, staggered
    for i, wd in enumerate(('north', 'east', 'south', 'west')):
        wx, wz = DIRS[wd]
        for y in range(y0 + 3 + (i % 2) * 2, y0 + h - 2, 5):
            W.put(b, (cx + wx * r, y, cz + wz * r), PANE)
            W.put(b, (cx + wx * r, y + 1, cz + wz * r), PANE)
    if door:
        fx, fz = DIRS[door]
        cut_arch(b, (cx + fx * r, y0, cz + fz * r), door, 1, 3)
        W.put(b, (cx + fx * r, y0 + 3, cz + fz * r), carving(salt), {'facing': door})
    top = y0 + h
    if balcony:
        for dx, dz in ring(r + 1):
            if (dx, dz) not in rg:
                W.put(b, (cx + dx, top - 1, cz + dz), WHITE)
        for dx, dz in ring(r + 1):
            if (dx, dz) not in rg and (dx + dz) % 2 == 0:
                W.put(b, (cx + dx, top, cz + dz), SNOW)
    spire_h = spire_h or (r * 3 + 2)
    rr0 = r + 0.3
    for k in range(spire_h):
        rr = rr0 * (1 - k / float(spire_h)) ** 1.15
        if rr < 0.3:
            rr = 0
        for dx, dz in disc(max(rr, 0.01)) if rr > 0 else [(0, 0)]:
            if math.sqrt(dx * dx + dz * dz) <= rr + 0.2 or (dx, dz) == (0, 0):
                blk = PACKED
                if k >= spire_h - 2:
                    blk = TRIM
                W.put(b, (cx + dx, top + k, cz + dz), blk)
    tip_y = top + spire_h
    W.put(b, (cx, tip_y, cz), tip, {'facing': 'up'} if tip == 'minecraft:end_rod' else None)
    return tip_y


def hall(b, x0, y0, z0, x1, z1, wall_h, salt, door='south', vault_h=None, ribs=True):
    """A rectangular hall with a barrel-vault roof (along x if wider in x), bone ribs across
    the span every 3 cells, an arched door and a carving over it. Returns the roof top y."""
    along_x = (x1 - x0) >= (z1 - z0)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            W.put(b, (x, y0 - 1, z), PACKED)
            for y in range(y0, y0 + wall_h):
                if edge:
                    if y == y0:
                        blk = PACKED
                    elif y == y0 + wall_h - 1:
                        blk = TRIM
                    else:
                        blk = W.tex(WALL_MIX, x, y, z, salt)
                    W.put(b, (x, y, z), blk)
                else:
                    W.put(b, (x, y, z), AIR)
    # barrel vault across the short span
    span = (z1 - z0) if along_x else (x1 - x0)
    half = span / 2.0
    vh = vault_h or max(2, int(half * 0.8))
    c = (z0 + z1) / 2.0 if along_x else (x0 + x1) / 2.0
    top = y0 + wall_h
    for t in range(int(math.floor(c - half)), int(math.ceil(c + half)) + 1):
        u = (t - c) / (half + 0.5)
        hgt = int(round(vh * math.sqrt(max(0.0, 1 - u * u))))
        rng = range(x0, x1 + 1) if along_x else range(z0, z1 + 1)
        for s in rng:
            x, z = (s, t) if along_x else (t, s)
            if not (x0 <= x <= x1 and z0 <= z <= z1):
                continue
            for y in range(y0 + wall_h, y0 + wall_h + hgt):
                W.put(b, (x, y, z), AIR)
            W.put(b, (x, y0 + wall_h + hgt, z), SNOW if W.noise(x, 0, z, salt) > 0.1 else PACKED)
            top = max(top, y0 + wall_h + hgt)
    # gable ends: fill the vault's end walls
    ends = (x0, x1) if along_x else (z0, z1)
    for e in ends:
        for t in range(int(math.floor(c - half)), int(math.ceil(c + half)) + 1):
            u = (t - c) / (half + 0.5)
            hgt = int(round(vh * math.sqrt(max(0.0, 1 - u * u))))
            for y in range(y0 + wall_h, y0 + wall_h + hgt):
                x, z = (e, t) if along_x else (t, e)
                if x0 <= x <= x1 and z0 <= z <= z1:
                    W.put(b, (x, y, z), W.tex(WALL_MIX, x, y, z, salt))
    if ribs:
        rng = range(x0 + 2, x1 - 1, 3) if along_x else range(z0 + 2, z1 - 1, 3)
        for s in rng:
            for t in range(int(math.floor(c - half)) + 1, int(math.ceil(c + half))):
                u = (t - c) / (half + 0.5)
                hgt = int(round(vh * math.sqrt(max(0.0, 1 - u * u))))
                x, z = (s, t) if along_x else (t, s)
                W.bone(b, (x, y0 + wall_h + hgt - 1, z), 'z' if along_x else 'x')
    return top
