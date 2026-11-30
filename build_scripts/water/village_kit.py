"""Shared shapes and audits for the water-world villages (Southern village, Foggy Swamp, banyan).

Shapes write into a water_nbt build dict {(x, y, z): (name, props, be)}. Everything is
deterministic (water_nbt.noise only). Audits raise AssertionError with a few example cells.

    import village_kit as K
"""
import collections
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

AIR = 'minecraft:air'


# --- shapes ----------------------------------------------------------------------------------

def cone_shell(b, cx, cz, y0, radius, height, material, interior=AIR, squash=1.0):
    """A conical hide tent: a closed shell from y0 (base ring, radius `radius`) to an apex
    `height` blocks up. `material(x, y, z)` gives the skin block. Cells inside are set to
    `interior` (explicit air clears snow). squash < 1 makes it oval along z."""
    cells = []
    for y in range(y0, y0 + height + 1):
        t = (y - y0) / float(height)
        r = radius * (1.0 - t)
        rn = radius * (1.0 - min(1.0, (y + 1 - y0) / float(height)))
        R = int(radius) + 2
        for x in range(int(cx) - R, int(cx) + R + 2):
            for z in range(int(cz) - R, int(cz) + R + 2):
                d = math.hypot(x - cx, (z - cz) / squash)
                if d > r + 0.35:
                    continue
                if d > r - 1.05 or d > rn + 0.35:
                    b[(x, y, z)] = (material(x, y, z), None, None)
                    cells.append((x, y, z))
                elif interior:
                    b[(x, y, z)] = (interior, None, None)
    return cells


def dome(b, cx, cy, cz, rx, ry, rz, material, interior=AIR, thickness=1.0, floor=True):
    """Upper half-ellipsoid shell (an igloo / ice dome). Base ring at cy."""
    for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
        for z in range(int(cz - rz) - 1, int(cz + rz) + 2):
            for y in range(cy, int(cy + ry) + 2):
                e = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2
                if e > 1.0:
                    continue
                inner = ((x - cx) / max(0.5, rx - thickness)) ** 2 + \
                        ((y - cy) / max(0.5, ry - thickness)) ** 2 + \
                        ((z - cz) / max(0.5, rz - thickness)) ** 2
                if inner > 1.0:
                    b[(x, y, z)] = (material(x, y, z), None, None)
                elif interior:
                    b[(x, y, z)] = (interior, None, None)


def disc(cx, cz, r, squash=1.0):
    R = int(r) + 1
    for x in range(int(cx) - R, int(cx) + R + 1):
        for z in range(int(cz) - R, int(cz) + R + 1):
            if math.hypot(x - cx, (z - cz) / squash) <= r + 0.3:
                yield x, z


def line(x0, z0, x1, z1):
    """Integer cells along a segment (Bresenham-ish, 4-connected so walkways have no diagonal
    gaps)."""
    out = []
    x, z = x0, z0
    out.append((x, z))
    while (x, z) != (x1, z1):
        dx, dz = x1 - x, z1 - z
        if abs(dx) >= abs(dz) and dx:
            x += 1 if dx > 0 else -1
        elif dz:
            z += 1 if dz > 0 else -1
        else:
            x += 1 if dx > 0 else -1
        out.append((x, z))
    return out


def bezier(p0, p1, p2, steps=None):
    """4-connected cells along a quadratic Bezier (curving walkways)."""
    n = steps or int(2 * (math.hypot(p1[0] - p0[0], p1[1] - p0[1]) +
                          math.hypot(p2[0] - p1[0], p2[1] - p1[1]))) + 2
    pts = []
    for i in range(n + 1):
        t = i / float(n)
        x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0]
        z = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1]
        pts.append((int(round(x)), int(round(z))))
    out = [pts[0]]
    for p in pts[1:]:
        for q in line(out[-1][0], out[-1][1], p[0], p[1])[1:]:
            out.append(q)
    dedup = []
    for p in out:
        if not dedup or dedup[-1] != p:
            dedup.append(p)
    return dedup


# --- audits ----------------------------------------------------------------------------------

_PASSABLE_SUFFIX = ('carpet', 'ladder', 'lantern', 'torch', 'vine', 'vines', 'vines_plant',
                    'button', 'pressure_plate', 'banner', 'sign', 'flower', 'fern', 'lily_pad',
                    'hanging_roots', 'rail', 'campfire', 'glow_lichen', 'chain', 'sapling',
                    'propagule', 'fence_gate', 'tulip', 'orchid', 'dandelion', 'poppy')
_PASSABLE_EXACT = ('air', 'cave_air', 'void_air', 'light', 'snow', 'grass', 'tall_grass',
                   'moss_carpet', 'dead_bush', 'water')


def passable(name):
    """Can a player's body occupy this cell? (water counts: you can wade/swim)"""
    if name is None:
        return True
    short = name.split(':')[-1]
    return short in _PASSABLE_EXACT or short.endswith(_PASSABLE_SUFFIX)


_STANDABLE_EXCLUDE = ('fence', '_wall', 'leaves', 'water', 'lava', 'carpet', 'lantern',
                      'chain', 'banner', 'bars', 'ladder', 'vine', 'hanging_roots',
                      'campfire', 'trapdoor', 'button', 'pressure_plate', 'sign', 'torch')


def standable(name):
    if not name:
        return False
    short = name.split(':')[-1]
    if short in ('snow', 'light', 'moss_carpet', 'air', 'cave_air', 'void_air', 'wall_banner'):
        return False
    return not any(t in short for t in _STANDABLE_EXCLUDE)


def walk_graph_reach(b, starts, max_drop=1):
    """BFS over walkable cells: a cell (x, y, z) is a FOOT position -- the block below is
    standable and the foot and head cells are passable. Moves: 4 horizontal neighbours, rising
    at most 1 (a jump) or dropping at most `max_drop`. Ladders let you move straight up/down."""
    def cell(p):
        v = b.get(p)
        return v[0] if v else None

    def is_foot(p):
        x, y, z = p
        return standable(cell((x, y - 1, z))) and passable(cell(p)) and passable(cell((x, y + 1, z)))

    seen = set(s for s in starts if is_foot(s))
    queue = collections.deque(seen)
    while queue:
        x, y, z = queue.popleft()
        nbrs = []
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in range(1, -max_drop - 1, -1):
                nbrs.append((x + dx, y + dy, z + dz))
        if cell((x, y, z)) and 'ladder' in cell((x, y, z)):
            nbrs += [(x, y + 1, z), (x, y - 1, z)]
        if cell((x, y + 1, z)) and 'ladder' in cell((x, y + 1, z)):
            nbrs.append((x, y + 1, z))
        for q in nbrs:
            if q in seen:
                continue
            ladder_here = cell(q) and 'ladder' in cell(q)
            if not (is_foot(q) or (ladder_here and passable(cell((q[0], q[1] + 1, q[2]))))):
                continue
            below = cell((q[0], q[1] - 1, q[2])) or ''
            if q[1] > y and not passable(cell((x, y + 2, z))) and not below.endswith('_stairs'):
                continue        # no head room to jump (a stair is a step, not a jump)
            seen.add(q)
            queue.append(q)
    return seen


def assert_ladders_backed(b, label):
    """AM-19: a ladder facing F hangs on the block on the opposite side, which must be solid."""
    back = {'north': (0, 0, 1), 'south': (0, 0, -1), 'east': (-1, 0, 0), 'west': (1, 0, 0)}
    bad = []
    for p, (name, props, _) in b.items():
        if name != 'minecraft:ladder':
            continue
        d = back[props['facing']]
        q = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
        n = b.get(q)
        if not n or not standable(n[0]) or 'slab' in n[0] or 'stairs' in n[0] or 'trapdoor' in n[0]:
            bad.append((p, props['facing'], n[0] if n else None))
    if bad:
        raise AssertionError('%s: %d ladders without a solid backing, e.g. %s' % (label, len(bad), bad[:5]))


def assert_hangers_supported(b, label):
    """Hanging lanterns, chains, hanging roots and cave vines must hang from something."""
    bad = []
    for p, (name, props, _) in b.items():
        hang = (name.endswith('lantern') and (props or {}).get('hanging') == 'true') or \
            name in ('minecraft:hanging_roots', 'minecraft:cave_vines', 'minecraft:cave_vines_plant')
        if not hang:
            continue
        above = b.get((p[0], p[1] + 1, p[2]))
        if not above or above[0] in ('minecraft:air', 'minecraft:water'):
            bad.append((p, name))
    if bad:
        raise AssertionError('%s: %d hanging blocks with nothing above, e.g. %s' % (label, len(bad), bad[:5]))


def assert_frames_backed(b, entities, label):
    """Item frames: the cell behind (opposite the facing) must be a solid block."""
    back = {2: (0, 0, 1), 3: (0, 0, -1), 4: (1, 0, 0), 5: (-1, 0, 0), 1: (0, -1, 0), 0: (0, 1, 0)}
    bad = []
    for e in entities:
        nbt = e['nbt'][1]
        if nbt['id'][1] != 'minecraft:item_frame':
            continue
        x, y, z = nbt['TileX'][1], nbt['TileY'][1], nbt['TileZ'][1]
        d = back[nbt['Facing'][1]]
        n = b.get((x + d[0], y + d[1], z + d[2]))
        own = b.get((x, y, z))
        if not n or not standable(n[0]) or (own and not passable(own[0])):
            bad.append(((x, y, z), n[0] if n else None, own[0] if own else None))
    if bad:
        raise AssertionError('%s: %d item frames without a wall behind them, e.g. %s' % (label, len(bad), bad[:5]))


def chest_ids(b):
    return sorted((p, v[2]['LootTable']) for p, v in b.items() if v[0] == 'minecraft:chest')


def light_dark_water(b, size, x0, z0, x1, z1, bed_y=0, minimum=10):
    """Top-up pass: any water surface in the box still below `minimum` gets a sea lantern in its
    bed (where the bed is not a post). Repeats until the estimate is clean; returns how many."""
    added = 0
    for _ in range(6):
        lit = W.light_map(b, size)
        dark = []
        for (x, y, z), v in b.items():
            if v[0] != 'minecraft:water' or not (x0 <= x <= x1 and z0 <= z <= z1):
                continue
            above = b.get((x, y + 1, z))
            if above and above[0] == 'minecraft:water':
                continue
            if lit.get((x, y, z), 0) < minimum:
                dark.append((x, z))
        if not dark:
            return added
        done = set()
        for x, z in dark:
            if (x, z) in done:
                continue
            bed = b.get((x, bed_y, z))
            if bed and ('log' in bed[0] or 'planks' in bed[0]):
                continue
            b[(x, bed_y, z)] = ('minecraft:sea_lantern', None, None)
            added += 1
            for dx in range(-2, 3):
                for dz in range(-2, 3):
                    done.add((x + dx, z + dz))
    return added


def clip_foliage(b, size):
    """Drop foliage that a crown threw past the template edge; anything else out there is a bug."""
    sx, sy, sz = size
    out = [p for p in b if not (0 <= p[0] < sx and 0 <= p[1] < sy and 0 <= p[2] < sz)]
    bad = [(p, b[p][0]) for p in out if not any(t in b[p][0] for t in ('leaves', 'vines', 'roots', 'propagule', 'log', 'wood'))]
    if bad:
        raise AssertionError('non-foliage outside the template: %s' % bad[:5])
    for p in out:
        del b[p]
    return len(out)


def assert_npc_points(b, npcs, label):
    """Every NPC / creature point is a real foot cell: standable below, room for a body."""
    bad = []
    for p in npcs:
        x, y, z = p['x'], p['y'], p['z']
        below = b.get((x, y - 1, z))
        here = b.get((x, y, z))
        head = b.get((x, y + 1, z))
        if not (below and standable(below[0]) and passable(here[0] if here else None)
                and passable(head[0] if head else None)):
            bad.append((p['role'], (x, y, z), below and below[0], here and here[0]))
    if bad:
        raise AssertionError('%s: %d NPC points not standable, e.g. %s' % (label, len(bad), bad[:4]))
