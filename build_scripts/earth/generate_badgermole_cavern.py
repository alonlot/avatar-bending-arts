"""The badgermole cavern (earth spec 3 master gate): a lightless Cave-of-Two-Lovers labyrinth
under a mountain, the domed earthen den of two adult badgermoles at its heart (trial controller
and eight tremor pads in its floor), a carved threshold gallery of Oma-and-Shu murals, a 5x5
spiral-stair shaft up to the surface, and a weathered Earth Kingdom shrine and arch over the
shaft mouth. Plus three maze layouts the trial controller swaps (ruling P-8).

    python3 build_scripts/earth/generate_badgermole_cavern.py

Writes data/avatarbending/structures/earth/badgermole_cavern.nbt (layout A baked in) and
badgermole_maze_{a,b,c}.nbt (33x4x33, maze positions only: never the chamber), plus the creature
and NPC spawn markers under docs/superpowers/sdd/earth-world/.

Material language (the show): rough grey rock caves (stone, andesite, tuff, deepslate, calcite),
the badgermoles' smooth round-bored tunnels (polished-andesite lining, stairs and slabs rounding the
corners), and the glowing green crystals of the Cave of Two Lovers (green and lime glass, emerald).

Lightless by design inside the dark trial zone: no light emitter in the three maze templates nor in
the sweep box the trial controller clears (x 1..34, i.e. everything up to the threshold, the den and
its dome; the trial is by feel, so the den crystals are non-emitting glass and emerald). Past the
threshold (the gallery and the crystal grotto above it, x >= 35) the grotto crystals DO glow
(verdant froglight / sea lantern cores in green glass, glow lichen).
The controller is the real block avatarbending:badgermole_trial_controller (its block entity runs
the trial and swaps the maze layouts); the tremor pads are smooth basalt (the trial finds them by
position, BadgermoleCavernGeometry.PADS). Positions are printed and asserted below.
"""
import json
import math
import os
import random
import sys
from collections import deque

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from earth_nbt import (ROOT, emblem, fill, noise, put, stair, tex,  # noqa: E402
                       write_structure, section, is_solid)
from ek_parts import hip_roof  # noqa: E402

# --- MIRRORED in com.avatarbending.core.earth.BadgermoleCavernGeometry: change both together ---
# (also FLARE / den_hollow below = BadgermoleCavernGeometry.inChamber; its JUnit pins the cell counts)
MAZE_CELLS = 8
CELL_PITCH = 4
MAZE_SIZE = MAZE_CELLS * CELL_PITCH + 1           # 33
MAZE_HEIGHT = 4
MAZE_ORIGIN_REL = (-16, 1, -16)                   # template origin relative to the controller
CHAMBER_HALF = 7
CHAMBER_TOP = 17                                  # was 7: the den rises into a tall cavern
CAVERN_MAX_X = 17                                 # dark zone ends on the smooth basalt line
PADS = [(5, 0), (4, 4), (0, 5), (-4, 4), (-5, 0), (-4, -4), (0, -5), (4, -4)]
MOLE_SPAWNS = [(-3, 1, 3), (3, 1, -3)]
LAYOUTS = {'badgermole_maze_a': 11, 'badgermole_maze_b': 23, 'badgermole_maze_c': 37}
# --------------------------------------------------------------------------------------------

SKIN = 1                                          # one rock layer round the whole cavern
CTRL = (SKIN + 16, SKIN, SKIN + 16)               # (17, 1, 17): the chamber's centre floor block
MO = tuple(CTRL[i] + MAZE_ORIGIN_REL[i] for i in range(3))   # (1, 2, 1): maze template origin
FLOOR_Y = CTRL[1]                                 # 1
CENTER_CELLS = {(i, j) for i in range(2, 6) for j in range(2, 6)}
ENTRY_CELL = (7, 3)                               # its east border wall is always open
CH_LO, CH_HI = 16 - CHAMBER_HALF, 16 + CHAMBER_HALF   # template-local chamber interior 9..23

# Threshold (dark line), carved gallery, shaft -- world coordinates.
ENTRY_Z = (MO[2] + 13, MO[2] + 15)                # z 14..16
THRESH_X = CTRL[0] + CAVERN_MAX_X                 # 34: smooth basalt, where the dark begins
GAL_X0, GAL_X1 = THRESH_X + 1, THRESH_X + 15      # 35..49
GAL_Z0, GAL_Z1 = 13, 17
SH_X0, SH_Z0 = GAL_X1 + 1, 13                     # shaft walls 50..54 x 13..17
SH_X1, SH_Z1 = SH_X0 + 4, SH_Z0 + 4
SH_CX, SH_CZ = SH_X0 + 2, SH_Z0 + 2               # centre pillar (52, 15)
RING = [(-1, 0), (-1, 1), (0, 1), (1, 1), (1, 0), (1, -1), (0, -1), (-1, -1)]
SURFACE_Y = 29                                    # the surface block layer (shrine platform)
TOP_STEP = SURFACE_Y - FLOOR_Y                    # step k sits at y = FLOOR_Y + k
assert RING[TOP_STEP % 8] == (1, 0), 'the top step must land on the east side of the ring'

AIR = 'minecraft:air'
CONTROLLER = 'avatarbending:badgermole_trial_controller'

# --- palettes (each within ~40 luma, one hue family) ----------------------------------------
ZONES = [
    [('minecraft:stone', 5), ('minecraft:andesite', 3), ('minecraft:cobbled_deepslate', 2), ('minecraft:calcite', 1)],
    [('minecraft:tuff', 5), ('minecraft:stone', 2), ('minecraft:andesite', 2), ('minecraft:deepslate', 1)],
    [('minecraft:deepslate', 5), ('minecraft:cobbled_deepslate', 4), ('minecraft:tuff', 1)],
    [('minecraft:andesite', 4), ('minecraft:tuff', 3), ('minecraft:dripstone_block', 2), ('minecraft:calcite', 1)],
]
CLAW = ['minecraft:cobbled_deepslate', 'minecraft:deepslate', 'minecraft:stone',
        'minecraft:packed_mud']
FLOOR = [  # earthy tunnel floor (the dug-earth maze): darker and greyer than the walls
    [('minecraft:coarse_dirt', 6), ('minecraft:gravel', 2), ('minecraft:rooted_dirt', 1)],
    [('minecraft:coarse_dirt', 6), ('minecraft:gravel', 3)],
    [('minecraft:coarse_dirt', 6), ('minecraft:gravel', 2), ('minecraft:rooted_dirt', 1)],
    [('minecraft:coarse_dirt', 5), ('minecraft:rooted_dirt', 3), ('minecraft:gravel', 1)],
]
# den walls: one grey rock family, one block per horizontal band (thickness = weight)
STRATA = [('minecraft:stone', 3), ('minecraft:andesite', 2), ('minecraft:cobbled_deepslate', 2),
          ('minecraft:tuff', 2), ('minecraft:deepslate', 3), ('minecraft:calcite', 1),
          ('minecraft:stone', 2), ('minecraft:tuff', 2), ('minecraft:dripstone_block', 1),
          ('minecraft:deepslate', 2)]
CRYSTAL = [('minecraft:green_stained_glass', 4), ('minecraft:lime_stained_glass', 3),
           ('minecraft:emerald_block', 3)]
CRYSTAL_NAMES = {n for n, _ in CRYSTAL}
LINING = 'minecraft:polished_andesite'            # the bored tunnels' smooth uniform lining
# blocks that emit light: none may appear in the dark trial zone (the dark strips night vision)
LIGHT_EMITTERS = ('amethyst_cluster', 'amethyst_bud', 'glow_lichen', 'shroomlight', 'crying_obsidian',
                  'sea_lantern', 'glowstone', 'magma', 'lava', 'lantern', 'torch', 'candle', 'froglight',
                  'campfire', 'fire', 'end_rod', 'redstone_lamp', 'beacon', 'conduit', 'sculk_catalyst',
                  'respawn_anchor', 'jack_o', 'ochre', 'verdant', 'pearlescent')
SHAFT = [('minecraft:stone', 4), ('minecraft:andesite', 3), ('minecraft:tuff', 2),
         ('minecraft:cobblestone', 1)]
WEATHERED = [('minecraft:stone_bricks', 4), ('minecraft:cracked_stone_bricks', 3),
             ('minecraft:mossy_stone_bricks', 3), ('minecraft:cobblestone', 1),
             ('minecraft:mossy_cobblestone', 2)]
BOULDER = [('minecraft:andesite', 4), ('minecraft:stone', 3), ('minecraft:cobblestone', 2),
           ('minecraft:tuff', 1)]


def _spire(b, x, y, z, d, h, core=None):
    """One spire of h blocks growing up (d=1) or hanging down (d=-1) from (x, y); stops at solid."""
    for k in range(h):
        p = (x, y + d * k, z)
        if b.get(p, (AIR,))[0] != AIR:
            break
        if core and k == h - 1 and b.get((x, y + d * (k + 1), z), (AIR,))[0] == AIR \
                and b.get((x + 1, p[1], z), (AIR,))[0] == AIR:
            b[p] = (core, {'axis': 'y'} if 'froglight' in core else None, None)
        else:
            b[p] = (tex(CRYSTAL, p[0], p[1], p[2], 206), None, None)


def crystal_cluster(b, x, y, z, d, tall, salt, glow=False):
    """A tall central spire ringed by shorter ones (2..6 tall). glow: the root of the centre
    spire ends in a froglight / sea-lantern core (exposed, so it is not sealed in glass) (grotto only)."""
    core = None
    if glow:
        core = 'minecraft:verdant_froglight' if noise(x, y, z, salt) < 0.7 else 'minecraft:sea_lantern'
    _spire(b, x, y, z, d, tall, core)
    ring = [(1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)]
    for i, (ox, oz) in enumerate(ring):
        if noise(x + ox, y, z + oz, salt + 1) < 0.5:
            continue
        h = max(2, tall - 1 - int(noise(x + ox, y + 1, z + oz, salt + 2) * 3) - (1 if ox and oz else 0))
        _spire(b, x + ox, y, z + oz, d, h)


def zone(x, z):
    """Large rock patches: one of ZONES per ~6x6 area, so walls read as strata, not confetti."""
    v = noise(x // 6, 0, z // 6, 7)
    return 0 if v < 0.35 else 1 if v < 0.62 else 2 if v < 0.86 else 3


def rock(x, y, z, salt=1):
    return (tex(ZONES[zone(x, z)], x, y, z, salt), None, None)


def drip(direction, thickness='tip'):
    return ('minecraft:pointed_dripstone',
            {'thickness': thickness, 'vertical_direction': direction, 'waterlogged': 'false'}, None)


def roots():
    return ('minecraft:hanging_roots', {'waterlogged': 'false'}, None)


# --- the maze ------------------------------------------------------------------------------

def in_grid(c):
    return 0 <= c[0] < MAZE_CELLS and 0 <= c[1] < MAZE_CELLS


def neighbours(c):
    for di, dj in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        n = (c[0] + di, c[1] + dj)
        if in_grid(n) and n not in CENTER_CELLS:
            yield n


def carve(seed):
    """A perfect maze: seeded depth-first carve from the entry cell (a spanning tree of the 48
    ring cells), then two chamber doorways chosen from the cells that touch the chamber."""
    rng = random.Random(seed)
    cells = [(i, j) for i in range(MAZE_CELLS) for j in range(MAZE_CELLS) if (i, j) not in CENTER_CELLS]
    open_walls, seen, stack = set(), {ENTRY_CELL}, [ENTRY_CELL]
    while stack:
        c = stack[-1]
        options = [n for n in neighbours(c) if n not in seen]
        if not options:
            stack.pop()
            continue
        n = rng.choice(options)
        open_walls.add(frozenset((c, n)))
        seen.add(n)
        stack.append(n)
    assert len(seen) == len(cells) and len(open_walls) == len(cells) - 1, 'not a perfect maze'
    ring = sorted(c for c in cells if any((c[0] + di, c[1] + dj) in CENTER_CELLS
                                          for di, dj in ((1, 0), (-1, 0), (0, 1), (0, -1))))
    # the two doorways sit on different sides of the chamber, so the den is never a dead end pocket
    while True:
        doors = rng.sample(ring, 2)
        side = [('w' if c[0] < 2 else 'e' if c[0] > 5 else 'n' if c[1] < 2 else 's') for c in doors]
        if side[0] != side[1]:
            return open_walls, set(doors)


def in_chamber_xz(x, z):
    return CH_LO <= x <= CH_HI and CH_LO <= z <= CH_HI


# Tunnels dug by the badgermoles. The 8x8 cell graph (perfect maze + doorways) stays the topology, but
# every corridor is drawn as a smooth curve of varying radius between the cell edges (rounded
# bends, 2-4 wide, a round-vaulted ceiling) instead of 3x3 cells with straight walls. Earthy blocks only,
# and no light emitter: the trial is lightless and sweepLight() breaks any glow block in this volume.
MAZE_ZONES = [
    [('minecraft:packed_mud', 6), ('minecraft:dirt', 2), ('minecraft:coarse_dirt', 1)],
    [('minecraft:tuff', 5), ('minecraft:packed_mud', 2), ('minecraft:dripstone_block', 1)],
    [('minecraft:coarse_dirt', 5), ('minecraft:dirt', 3), ('minecraft:rooted_dirt', 1)],
    [('minecraft:dripstone_block', 4), ('minecraft:tuff', 3), ('minecraft:packed_mud', 2)],
]
MAZE_CLAW = ['minecraft:coarse_dirt', 'minecraft:tuff', 'minecraft:packed_mud', 'minecraft:dirt']
DIRS = ((1, 0), (-1, 0), (0, 1), (0, -1))


# the burrow walls in three distinct bands so the vault reads in section: a dark earthen footing,
# warm packed-mud walls, and a pale tuff / dripstone crown
MAZE_BAND = [   # rough grey rock outside the smooth lining
    [('minecraft:deepslate', 4), ('minecraft:cobbled_deepslate', 4), ('minecraft:tuff', 1)],
    [('minecraft:stone', 5), ('minecraft:andesite', 3), ('minecraft:cobbled_deepslate', 2)],
    [('minecraft:stone', 4), ('minecraft:tuff', 3), ('minecraft:andesite', 2)],
    [('minecraft:tuff', 4), ('minecraft:andesite', 3), ('minecraft:stone', 2), ('minecraft:calcite', 1)],
]


def maze_rock(x, y, z, salt=1):
    return (tex(MAZE_BAND[max(0, min(3, y - MO[1]))], x, y, z, salt), None, None)


def _cell_centre(c, rng):
    """Cell centre on the block-edge lattice (4i+2), nudged so no two corridors run dead straight."""
    return (4 * c[0] + 2 + rng.uniform(-0.6, 0.6), 4 * c[1] + 2 + rng.uniform(-0.6, 0.6))


def _tunnel_points(open_walls, doors, seed, radius):
    """[(x, z, r)] samples along every corridor (block-edge coordinates), plus pinned openings."""
    rng = random.Random(seed * 7 + 3)
    cells = [(i, j) for i in range(MAZE_CELLS) for j in range(MAZE_CELLS) if (i, j) not in CENTER_CELLS]
    centre = {c: _cell_centre(c, rng) for c in cells}
    conns = {c: [] for c in cells}           # direction -> neighbour (None = outside / chamber)
    for w in open_walls:
        a, b = tuple(w)
        conns[a].append(((b[0] - a[0], b[1] - a[1]), b))
        conns[b].append(((a[0] - b[0], a[1] - b[1]), a))
    for d in doors:
        for dx, dz in DIRS:
            if (d[0] + dx, d[1] + dz) in CENTER_CELLS:
                conns[d].append(((dx, dz), None))
    conns[ENTRY_CELL].append(((1, 0), None))
    pts = []

    def seg_r(c, nb):
        return (radius[c] + radius[nb]) / 2 if nb is not None else max(radius[c], 1.5)

    for c in cells:
        cx, cz = centre[c]
        rc = radius[c]
        mids = []
        for (dx, dz), nb in conns[c]:
            mids.append(((4 * c[0] + 2 + 2 * dx, 4 * c[1] + 2 + 2 * dz), seg_r(c, nb), (dx, dz)))
        if len(mids) == 1:
            rc = min(2.2, rc + 0.5)                      # a dead end opens into a small burrow
        pairs = []
        if len(mids) == 2:
            pairs = [(mids[0], mids[1])]
        else:
            pairs = [(m, None) for m in mids]
        for m0, m1 in pairs:
            n = 14
            for k in range(n + 1):
                t = k / n
                if m1 is None:                           # edge midpoint -> centre
                    x = m0[0][0] + (cx - m0[0][0]) * t
                    z = m0[0][1] + (cz - m0[0][1]) * t
                    r = m0[1] + (rc - m0[1]) * t
                else:                                    # bend: quadratic curve edge -> edge through the centre
                    x = (1 - t) ** 2 * m0[0][0] + 2 * t * (1 - t) * cx + t * t * m1[0][0]
                    z = (1 - t) ** 2 * m0[0][1] + 2 * t * (1 - t) * cz + t * t * m1[0][1]
                    r = m0[1] + (m1[1] - m0[1]) * t + (rc - (m0[1] + m1[1]) / 2) * 4 * t * (1 - t)
                pts.append((x, z, r))
        if not mids:
            pts.append((cx, cz, rc))
    return pts


def _air_columns(pts):
    """{(x, z): ceiling height 0..4} from the sampled tunnel curves."""
    best = {}
    for px, pz, r in pts:
        reach = int(r) + 2
        for x in range(int(px) - reach, int(px) + reach + 1):
            for z in range(int(pz) - reach, int(pz) + reach + 1):
                d = math.hypot(x + 0.5 - px, z + 0.5 - pz)
                if d <= r:
                    s = d / (r + 0.1)
                    h = int(0.65 + 3.4 * math.sqrt(max(0.0, 1 - s * s)))
                    if h > best.get((x, z), 0):
                        best[(x, z)] = min(4, max(2, h))
    return best


def _cell_of(x, z):
    return (min(x // 4, MAZE_CELLS - 1), min(z // 4, MAZE_CELLS - 1))


def _door_pins(doors):
    """Doorway openings into the den: 3 wide, full height, through the wall line next to the chamber."""
    pins = {}
    for d in doors:
        for dx, dz in DIRS:
            if (d[0] + dx, d[1] + dz) in CENTER_CELLS:
                for k in (1, 2, 3):
                    for depth in (0, 1):
                        if dx:
                            x = (4 * d[0] + 3 + depth) if dx > 0 else (4 * d[0] + 1 - depth)
                            pins[(x, 4 * d[1] + k)] = 4
                        else:
                            z = (4 * d[1] + 3 + depth) if dz > 0 else (4 * d[1] + 1 - depth)
                            pins[(4 * d[0] + k, z)] = 4
    return pins


def tunnel_columns(seed, open_walls, doors):
    """Air columns for one layout; shrinks corridor radii until no wall between two cells that the
    maze keeps apart is breached (so the maze graph, not the curves, decides the routes)."""
    allowed = {frozenset((a, b)) for a, b in (tuple(w) for w in open_walls)}
    for d in doors:
        for dx, dz in DIRS:
            if (d[0] + dx, d[1] + dz) in CENTER_CELLS:
                allowed.add(frozenset((d, (d[0] + dx, d[1] + dz))))
    cells = [(i, j) for i in range(MAZE_CELLS) for j in range(MAZE_CELLS) if (i, j) not in CENTER_CELLS]
    rng = random.Random(seed * 13 + 5)
    radius = {c: rng.choice((1.0, 1.0, 1.0, 1.3, 1.7, 1.95)) for c in cells}
    pins = _door_pins(doors)
    for x in range(MAZE_SIZE - 4, MAZE_SIZE):                       # the east entrance: 3 wide, 4 high
        for z in range(13, 16):
            pins[(x, z)] = 4
    for _ in range(40):
        cols = _air_columns(_tunnel_points(open_walls, doors, seed, radius))
        cols = {k: v for k, v in cols.items()
                if 1 <= k[0] <= MAZE_SIZE - 2 and 1 <= k[1] <= MAZE_SIZE - 2
                and not (k[0] in (CH_LO - 1, CH_HI + 1) and CH_LO - 1 <= k[1] <= CH_HI + 1)
                and not (k[1] in (CH_LO - 1, CH_HI + 1) and CH_LO - 1 <= k[0] <= CH_HI + 1)
                and not in_chamber_xz(*k)}
        cols.update(pins)
        breach = set()
        for (x, z) in cols:
            for dx, dz in ((1, 0), (0, 1)):
                n = (x + dx, z + dz)
                if n in cols:
                    ca, cb = _cell_of(x, z), _cell_of(*n)
                    if ca != cb and frozenset((ca, cb)) not in allowed:
                        breach.update((ca, cb))
        if not breach:
            return cols
        for c in breach:
            if c in radius:
                radius[c] = max(0.9, radius[c] - 0.2)
    raise AssertionError('seed %d: tunnel curves still breach a wall' % seed)


def _stair_block(name, facing, half):
    return (name, {'facing': facing, 'half': half, 'shape': 'straight', 'waterlogged': 'false'}, None)


FACING = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}


def bore(b, cols):
    """The badgermoles' bored tube: every rock block touching the tunnel becomes one smooth lining
    (LINING), the upper corners are chamfered with upside-down stairs, the 4-high crown is a top
    slab, and where a tunnel is 3+ wide the lower corners get bottom stairs, so a cut shows a round
    tube. Rough rock stays outside the lining. Everything stays inside the 4-high template."""
    soft = (AIR, 'minecraft:pointed_dripstone', 'minecraft:hanging_roots')
    lined = set()
    for (x, y, z), v in list(b.items()):
        if v[0] in soft:
            continue
        for ox, oy, oz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            n = b.get((x + ox, y + oy, z + oz))
            if n is not None and n[0] in soft and not in_chamber_xz(x, z):
                lined.add((x, y, z))
                break
    for p in lined:
        b[p] = (LINING, None, None)
    for (x, z), h in sorted(cols.items()):
        walls = [(dx, dz) for dx, dz in DIRS if (x + dx, z + dz) not in cols
                 and 0 <= x + dx < MAZE_SIZE and 0 <= z + dz < MAZE_SIZE and not in_chamber_xz(x + dx, z + dz)]
        top = h - 1
        if h >= 3 and walls and b.get((x, top, z), (None,))[0] in soft:
            dx, dz = walls[0]
            b[(x, top, z)] = _stair_block('minecraft:polished_andesite_stairs', FACING[(dx, dz)], 'top')
        elif h == 4 and b.get((x, 3, z), (None,))[0] in soft:
            b[(x, 3, z)] = ('minecraft:polished_andesite_slab',
                            {'type': 'top', 'waterlogged': 'false'}, None)
        if h == 3 and len(walls) == 1:
            dx, dz = walls[0]
            if (x - dx, z - dz) in cols and (x - 2 * dx, z - 2 * dz) in cols and \
                    b.get((x, 0, z), (None,))[0] == AIR and b.get((x, 1, z), (None,))[0] == AIR:
                b[(x, 0, z)] = _stair_block('minecraft:polished_andesite_stairs', FACING[(dx, dz)], 'bottom')


def maze_blocks(seed):
    """Template-local: x/z 0..32, y 0..3 (= 1..4 above the controller's floor). Dug earth tunnels:
    curved, 2-4 wide, a round bore lined in smooth stone, with hanging roots and dripstone, the odd
    stalagmite in a corner. Nothing here ever touches the chamber interior."""
    open_walls, doors = carve(seed)
    cols = tunnel_columns(seed, open_walls, doors)
    b = {}
    for x in range(MAZE_SIZE):
        for z in range(MAZE_SIZE):
            if in_chamber_xz(x, z):
                continue
            h = cols.get((x, z), 0)
            for y in range(MAZE_HEIGHT):
                # the world position is used for texture, so a layout is continuous with the shell
                b[(x, y, z)] = (AIR, None, None) if y < h else maze_rock(x + MO[0], y + MO[1], z + MO[2], 1)
    # ceiling and floor dressing
    for (x, z), h in sorted(cols.items()):
        walls = sum(((x + dx, z + dz) not in cols) for dx, dz in DIRS)
        r = noise(x, 0, z, 53 + seed)
        top = h - 1
        if h >= 3 and top >= 2:
            if r < 0.07:
                b[(x, top, z)] = roots()
            elif r < 0.18:
                b[(x, top, z)] = drip('down')
            elif r < 0.14 and top >= 3:
                b[(x, top, z)] = drip('down', 'frustum')
                b[(x, top - 1, z)] = drip('down')
        if r > 0.95 and walls >= 2 and h >= 4:
            b[(x, 0, z)] = drip('up')                    # a stalagmite tucked into a corner
    bore(b, cols)
    return b, doors


def maze_cells_reachable(blocks):
    """Flood the template's floor layer from the east entrance; return the chamber-edge cells hit."""
    start = (MAZE_SIZE - 1, 0, 14)
    seen, q = {start}, deque([start])
    hits = set()
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (x + dx, 0, z + dz)
            if in_chamber_xz(n[0], n[2]):
                hits.add(n)
                continue
            v = blocks.get(n)
            if v is None or n in seen:
                continue
            if (v[0] in (AIR, 'minecraft:pointed_dripstone') or (v[0].endswith('_stairs') and v[1]['half'] == 'bottom')) \
                    and blocks[(n[0], 1, n[2])][0] == AIR:
                seen.add(n)
                q.append(n)
    return seen, hits


# --- the full piece ------------------------------------------------------------------------

def solid_box(b, x0, y0, z0, x1, y1, z1, salt=1):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                b[(x, y, z)] = rock(x, y, z, salt)


# MIRRORED in BadgermoleCavernGeometry.inChamber (FLARE table, jitter 1.4 * (noise - 0.5), salt 91):
# change both together; BadgermoleCavernGeometryTest holds the per-dy hollow counts.
# Den profile: half-width (dy 1..6 square, the 15x15 footprint where the maze meets it) and
# radius above, flaring outward over the rock above the maze ring (never below dy 7, so at least
# two blocks of rock stay over every corridor) and closing to a dome at CHAMBER_TOP.
FLARE = {7: 9.6, 8: 11.0, 9: 12.2, 10: 12.9, 11: 13.2, 12: 13.0, 13: 12.4, 14: 11.4, 15: 9.8,
         16: 7.4, 17: 4.4}
DEN_MAX_R = 14


def den_hollow(dx, dy, dz):
    if 1 <= dy <= 4:
        return max(abs(dx), abs(dz)) <= CHAMBER_HALF
    if 5 <= dy <= 6:     # above the corridor ceiling: corners just rounded
        return max(abs(dx), abs(dz)) <= CHAMBER_HALF and dx * dx + dz * dz <= 92
    if dy in FLARE:
        r = FLARE[dy] + 1.4 * (noise(dx, dy // 2, dz, 91) - 0.5)
        inside = max(abs(dx), abs(dz)) <= CHAMBER_HALF and dy <= 9
        return inside or dx * dx + dz * dz <= r * r
    return False


def drip_column(b, x, y_top, z, length):
    """A downward dripstone of `length` hanging below the ceiling block at y_top + 1."""
    order = {1: ['tip'], 2: ['frustum', 'tip'], 3: ['base', 'frustum', 'tip'],
             4: ['base', 'middle', 'frustum', 'tip'], 5: ['base', 'middle', 'middle', 'frustum', 'tip']}
    for i, t in enumerate(order[length]):
        b[(x, y_top - i, z)] = drip('down', t)


def smooth_noise(x, z, scale, salt):
    """Bilinear value noise on a coarse lattice: smooth, low frequency, deterministic (0..1)."""
    gx, gz = x / scale, z / scale
    x0, z0 = int(gx // 1), int(gz // 1)
    fx, fz = gx - x0, gz - z0
    fx, fz = fx * fx * (3 - 2 * fx), fz * fz * (3 - 2 * fz)
    n = lambda i, j: noise(x0 + i, 0, z0 + j, salt)
    top = n(0, 0) * (1 - fx) + n(1, 0) * fx
    bot = n(0, 1) * (1 - fx) + n(1, 1) * fx
    return top * (1 - fz) + bot * fz


STRATA_CYCLE = [b for b, n in STRATA for _ in range(n)]


def strata(x, y, z):
    """One block per band: horizontal strata that undulate by a block or two across the cave."""
    wave = (smooth_noise(x, z, 5, 201) - 0.5) * 3.0 + (smooth_noise(x, z, 11, 202) - 0.5) * 2.0
    return STRATA_CYCLE[int(y + round(wave)) % len(STRATA_CYCLE)]


def skin_block(x, y, z):
    return (strata(x, y, z), None, None)


def den(b):
    """The chamber: the 15x15 footprint where the maze meets it, rising into a tall rough rock
    cavern (dome top dy CHAMBER_TOP) that flares outward above the corridor height into the rock
    over the maze ring, leaving ledges round the walls. Smooth carved walls in flowing horizontal
    strata of one warm earth family (one block per band), a calm smooth-stone floor, green
    crystal veins and clusters (non-emitting glass and emerald: the den stays lightless), buttress boulders in
    front of the edge pillars (never in a possible doorway), half-buried bones, sparse dripstone
    and hanging roots. Controller and pads in the floor. No light."""
    cx, cy, cz = CTRL
    nbrs = ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))
    skin = {}
    for dx in range(-DEN_MAX_R - 1, DEN_MAX_R + 2):
        for dz in range(-DEN_MAX_R - 1, DEN_MAX_R + 2):
            x, z = cx + dx, cz + dz
            if max(abs(dx), abs(dz)) <= CHAMBER_HALF:
                d = (dx * dx + dz * dz) ** 0.5
                ring = 4.8 <= d < 5.85               # one closed ring running through the pad ring
                b[(x, cy, z)] = ('minecraft:polished_deepslate' if ring else 'minecraft:polished_andesite', None, None)
            for dy in range(1, CHAMBER_TOP + 3):
                y = cy + dy
                if den_hollow(dx, dy, dz):
                    b[(x, y, z)] = (AIR, None, None)
                elif dy >= 5 or max(abs(dx), abs(dz)) <= CHAMBER_HALF:
                    if dy <= 4:
                        continue
                    if any(den_hollow(dx + ox, dy + oy, dz + oz) for ox, oy, oz in nbrs):
                        b[(x, y, z)] = skin_block(x, y, z)                  # carved earthen skin
                        skin[(x, y, z)] = (dx, dy, dz)
    # the chamber's edge pillars (dy 1..4, only the solid blocks facing the hollow) get the same strata
    for dx in range(-CHAMBER_HALF - 1, CHAMBER_HALF + 2):
        for dz in range(-CHAMBER_HALF - 1, CHAMBER_HALF + 2):
            if max(abs(dx), abs(dz)) != CHAMBER_HALF + 1:
                continue
            for dy in range(1, 5):
                p = (cx + dx, cy + dy, cz + dz)
                v = b.get(p)
                if v is not None and v[0] not in (AIR, 'minecraft:pointed_dripstone') and is_solid(v[0]):
                    b[p] = skin_block(*p)
    # ledges: the flare's floor (dy 6 rock over the maze ring), smooth strata tops, a few steps up
    for dx in range(-DEN_MAX_R, DEN_MAX_R + 1):
        for dz in range(-DEN_MAX_R, DEN_MAX_R + 1):
            if max(abs(dx), abs(dz)) <= CHAMBER_HALF + 1:
                continue
            x, z = cx + dx, cz + dz
            if b.get((x, cy + 7, z), (None,))[0] != AIR:
                continue
            b[(x, cy + 6, z)] = skin_block(x, cy + 6, z)
            r = noise(dx // 2, 0, dz // 2, 93)
            if r < 0.3 and b.get((x, cy + 8, z), (None,))[0] == AIR:
                b[(x, cy + 7, z)] = skin_block(x, cy + 7, z)                # a step up
            elif r > 0.97:
                b[(x, cy + 7, z)] = drip('up')                              # ledge stalagmite
    # ceiling dressing, sparse: hanging roots, dripstone where the vault is high
    for dx in range(-DEN_MAX_R, DEN_MAX_R + 1):
        for dz in range(-DEN_MAX_R, DEN_MAX_R + 1):
            x, z = cx + dx, cz + dz
            tops = [dy for dy in range(1, CHAMBER_TOP + 1) if b.get((x, cy + dy, z), (None,))[0] == AIR]
            if not tops:
                continue
            top = max(tops)
            if b.get((x, cy + top + 1, z), (AIR,))[0] in (AIR, 'minecraft:pointed_dripstone'):
                continue
            r = noise(x, 2, z, 67)
            if r < 0.04:
                b[(x, cy + top, z)] = roots()
            elif r < 0.075 and top >= 11:
                drip_column(b, x, cy + top, z, 2 + int(noise(x, 3, z, 68) * 3))   # 2..4 long
            elif r < 0.10 and top >= 8:
                drip_column(b, x, cy + top, z, 1)
    # green crystal veins set into the walls: irregular emerald / green-glass pockets with a thin
    # partial calcite rim (never emitting: the cavern is lightless)
    wall = {p: d for p, d in skin.items() if d[1] >= 5 and b[p][0] != AIR}
    centres = []
    for p in sorted(wall, key=lambda q: noise(q[0], q[1], q[2], 203)):
        if len(centres) >= 22:
            break
        if all(max(abs(p[i] - c[i]) for i in range(3)) > 5 for c in centres) and noise(p[0], p[1], p[2], 204) < 0.6:
            centres.append(p)
    pockets = 0
    for c in centres:
        want = 3 + int(noise(c[0], c[1], c[2], 205) * 6)
        pocket = [c]
        step = 0
        while len(pocket) < want and step < 40:
            step += 1
            q = pocket[int(noise(c[0], step, c[2], 213) * len(pocket)) % len(pocket)]
            o = nbrs[int(noise(q[0], q[1] + step, q[2], 214) * 6) % 6]
            n = (q[0] + o[0], q[1] + o[1], q[2] + o[2])
            if n in wall and n not in pocket:
                pocket.append(n)
        for p in pocket:
            b[p] = (tex(CRYSTAL, p[0], p[1], p[2], 206), None, None)
        rim = []
        for p in pocket:
            for o in nbrs:
                n = (p[0] + o[0], p[1] + o[1], p[2] + o[2])
                if n in wall and n not in pocket and b[n][0] not in CRYSTAL_NAMES and \
                        noise(n[0], n[1], n[2], 215) < 0.35 and n not in rim:
                    rim.append(n)
        for n in rim[:3]:
            b[n] = ('minecraft:calcite', None, None)
        jut = 0
        for p in pocket:
            d = wall[p]
            if jut >= 2 or d[1] < 7 or max(abs(d[0]), abs(d[2])) <= CHAMBER_HALF:
                continue
            outs = [(p[0] + o[0], p[1] + o[1], p[2] + o[2]) for o in nbrs
                    if o[1] >= 0 and b.get((p[0] + o[0], p[1] + o[1], p[2] + o[2]), (None,))[0] == AIR]
            if outs and noise(p[0], p[1], p[2], 216) < 0.6:
                q = outs[int(noise(p[0], p[1], p[2], 217) * len(outs)) % len(outs)]
                b[q] = (tex(CRYSTAL, q[0], q[1], q[2], 206), None, None)
                jut += 1
        pockets += 1

    def clear_above(x, y, z, n):
        return all(b.get((x, y + k, z), (None,))[0] == AIR for k in range(n))

    def ledge_ok(x, z):
        return clear_above(x, cy + 7, z, 7) and is_solid(b.get((x, cy + 6, z), (AIR,))[0])
    # large crystal clusters on the high ledges (outside the 15x15 footprint): a tall central
    # spire with shorter ones round it, 2-6 high, green and lime glass and emerald
    cands = [(dx, dz) for dx in range(-DEN_MAX_R, DEN_MAX_R + 1) for dz in range(-DEN_MAX_R, DEN_MAX_R + 1)
             if max(abs(dx), abs(dz)) > CHAMBER_HALF and ledge_ok(cx + dx, cz + dz)]
    spires = []
    for dx, dz in sorted(cands, key=lambda q: noise(q[0], 0, q[1], 207)):
        if len(spires) >= 12:
            break
        if all((dx - s[0]) ** 2 + (dz - s[1]) ** 2 > 20 for s in spires):
            spires.append((dx, dz))
    for i, (dx, dz) in enumerate(spires):
        crystal_cluster(b, cx + dx, cy + 7, cz + dz, 1, 6 if i % 3 == 0 else 5 if i % 3 == 1 else 4, 300 + i)
    # a few low clusters (2-3 tall) on the near ledges, visible from the chamber floor
    low = []
    for dx, dz in sorted([q for q in cands if max(abs(q[0]), abs(q[1])) <= CHAMBER_HALF + 3],
                         key=lambda q: noise(q[0], 5, q[1], 219)):
        if len(low) >= 4:
            break
        if all((dx - s[0]) ** 2 + (dz - s[1]) ** 2 > 12 for s in spires + low) and \
                b.get((cx + dx, cy + 7, cz + dz), (None,))[0] == AIR:
            low.append((dx, dz))
    for i, (dx, dz) in enumerate(low):
        crystal_cluster(b, cx + dx, cy + 7, cz + dz, 1, 3, 330 + i)
    # crystal groups hanging from the dome
    hang = []
    for dx in range(-DEN_MAX_R, DEN_MAX_R + 1):
        for dz in range(-DEN_MAX_R, DEN_MAX_R + 1):
            x, z = cx + dx, cz + dz
            for top in range(CHAMBER_TOP, 8, -1):
                if b.get((x, cy + top, z), (None,))[0] == AIR:
                    if top >= 10 and is_solid(b.get((x, cy + top + 1, z), (AIR,))[0]) and clear_above(x, cy + top - 3, z, 4):
                        hang.append((dx, top, dz))
                    break
    chosen = []
    for q in sorted(hang, key=lambda q: noise(q[0], q[1], q[2], 211)):
        if len(chosen) >= 9:
            break
        if all((q[0] - s[0]) ** 2 + (q[2] - s[2]) ** 2 > 14 for s in chosen):
            chosen.append(q)
    for i, (dx, top, dz) in enumerate(chosen):
        crystal_cluster(b, cx + dx, cy + top, cz + dz, -1, 5 if i % 2 == 0 else 3, 360 + i)
    print('den crystals: %d wall pockets, %d ledge clusters, %d low clusters, %d hanging'
          % (pockets, len(spires), len(low), len(chosen)))
    # buttress boulders in front of edge pillars (pillar lines are never doorways): strata blocks
    butt = [((0, -7), 4, 1), ((4, -7), 2, 0), ((-7, 0), 3, 1), ((7, 4), 2, 0), ((0, 7), 3, 0),
            ((-4, 7), 2, 1), ((7, -4), 3, 1), ((-7, -4), 1, 0)]
    for (dx, dz), h, wide in butt:
        x, z = cx + dx, cz + dz
        for dy in range(1, h + 1):
            b[(x, cy + dy, z)] = skin_block(x, cy + dy, z)
        if wide:
            out = (0, 1 if dz < 0 else -1) if abs(dz) == 7 else (1 if dx < 0 else -1, 0)
            b[(x + out[0], cy + 1, z + out[1])] = skin_block(x + out[0], cy + 1, z + out[1])
    # half-buried bones: at the foot of a buttress, under packed mud, one face showing
    for dx, dz in ((4, -6), (-4, 6)):
        put(b, (cx + dx, cy + 1, cz + dz), 'minecraft:bone_block', {'axis': 'x'})
        put(b, (cx + dx, cy + 2, cz + dz), 'minecraft:tuff')
    # and two ribs set into ledge walls high up
    for dx, dz in ((-10, 3), (9, -7)):
        for dy in range(7, 12):
            p = (cx + dx, cy + dy, cz + dz)
            if b.get(p, (AIR,))[0] != AIR and any(
                    b.get((p[0] + ox, p[1], p[2] + oz), (None,))[0] == AIR
                    for ox, oz in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                put(b, p, 'minecraft:bone_block', {'axis': 'y'})
                break
    # the trial controller and the tremor-pad ring
    put(b, CTRL, CONTROLLER)
    for dx, dz in PADS:
        put(b, (cx + dx, cy, cz + dz), 'minecraft:smooth_basalt')
        assert b.get((cx + dx, cy + 1, cz + dz))[0] == AIR



# Carved panels, 13 wide (x 36..48; the two end columns are the frame, so 11 art columns), 7 rows
# (y 2..8, top first). A = polished andesite, C = calcite, . = the packed-mud field.
# North: Oma (left, long hair and a flared robe) and Shu (right, short hair, a wide stance) face each
# other, one arm out toward a small emblem between them (cols 4..6, drawn separately).
# South: a badgermole in silhouette, snout to the east, a calcite eye and claws.
def _figure(rows, mirror, ink):
    """Rows of column sets -> an 11-char art row each (mirrored about the middle column 5)."""
    out = []
    for cols in rows:
        cs = {10 - c for c in cols} if mirror else set(cols)
        out.append(''.join(ink if c in cs else '.' for c in range(11)))
    return out


# North wall: two separate panels, one lover each, on a dark polished-deepslate field with a stone
# pillar between them (col 6). Each figure is the full 7 rows tall; the near arm reaches toward the
# pillar. H = hair, S = skin, R = robe. Oma (cols 0..5) has a bun and a warm red-sandstone robe;
# Shu (cols 7..12, mirrored) has short hair and a white calcite robe.
_LOVER = [
    ".HHHH.",    # hair (a bun at the back)
    ".HSSE.",    # head: hair behind, a 3x2 face to the east with one dark eye
    ".HSSS.",
    ".RRRSS",    # shoulders and the reaching arm
    ".RRRR.",    # robe
    "RRRRRR",    # robe flares
    "RRRRRR",    # robe to the floor
]
_LOVER_SHU = [".HHH..", ".HSSE.", ".HSSS.", ".RRRSS", ".RRRR.", "RRRRRR", "RRRRRR"]
MURAL_NORTH = [o + 'P' + h[::-1] for o, h in zip(_LOVER, _LOVER_SHU)]
MURAL_NORTH_INK = {
    'H': 'minecraft:brown_terracotta', 'S': 'minecraft:smooth_sandstone', 'E': 'minecraft:black_terracotta',
    'R': 'minecraft:smooth_red_sandstone', 'P': 'minecraft:chiseled_stone_bricks',
}
MURAL_NORTH_SHU_INK = {'H': 'minecraft:light_blue_terracotta', 'S': 'minecraft:smooth_sandstone',
                       'E': 'minecraft:black_terracotta',
                       'R': 'minecraft:calcite', 'P': 'minecraft:chiseled_stone_bricks'}
MURAL_SOUTH = [
    "...AAAAA...",
    "..AAAAAAA..",
    ".AAAAAAACAA",
    "AAAAAAAAAAA",
    "AA..AA..AAA",
    "AA..AA..AAA",
    "CC..CC..CC.",
]
MURAL_FIELD = [('minecraft:packed_mud', 1)]
MURAL_NORTH_FIELD = [('minecraft:polished_deepslate', 6), ('minecraft:cobbled_deepslate', 1)]
MURAL_INK = {'A': 'minecraft:polished_andesite', 'C': 'minecraft:calcite',
             'S': 'minecraft:smooth_sandstone'}


def coin(b, cx, cy, wz, plane='x', frame='minecraft:weathered_cut_copper', ground='minecraft:smooth_stone'):
    """The Earth Kingdom emblem as a 7x7 carving: weathered-copper square, green circle, dark hole.
    plane 'x': spans x/y at z = wz; plane 'z': spans z/y at x = cx (wz is then the centre z)."""
    for u in range(-3, 4):
        for v in range(-3, 4):
            c = max(abs(u), abs(v))
            if c == 3:
                blk = frame
            elif c == 2 and not (abs(u) == 2 and abs(v) == 2):
                blk = 'minecraft:oxidized_cut_copper'
            elif c == 0:
                blk = 'minecraft:polished_deepslate'
            else:
                blk = ground
            if blk is None:
                continue
            put(b, (cx + u, cy + v, wz) if plane == 'x' else (cx, cy + v, wz + u), blk)


GROTTO_CX, GROTTO_CZ = 42, 15
GROTTO_RX, GROTTO_RZ, GROTTO_RY = 6.6, 6.4, 7.0
GROTTO_Y0 = FLOOR_Y + 9                            # y 10: the ledges on top of the mural walls


def _in_grotto(x, y, z, grow=0.0):
    u = (x - GROTTO_CX) / (GROTTO_RX + grow)
    v = (z - GROTTO_CZ) / (GROTTO_RZ + grow)
    w = (y - GROTTO_Y0) / (GROTTO_RY + grow)
    return u * u + v * v + w * w <= 1.0 + 0.15 * (noise(x, y, z, 401) - 0.5)


def grotto(b):
    """The Cave of Two Lovers: past the threshold (x >= 35, outside the dark trial zone) the
    gallery opens upward through its roof into a rough rock dome (ledges on the mural walls,
    stalactites, hanging and standing clusters of green glass round glowing verdant-froglight and
    sea-lantern cores, glow lichen). The murals, shaft and stairs are untouched (x <= 49, y >= 10)."""
    y0 = GROTTO_Y0
    shell = [(x, y, z) for x in range(GAL_X0, GAL_X1 + 1) for y in range(y0, y0 + 10)
             for z in range(GAL_Z0 - 5, GAL_Z1 + 6)]
    for p in shell:                                      # rock shell first, then hollow it
        if _in_grotto(*p, grow=1.8):
            b[p] = rock(p[0], p[1], p[2], 15)
    for x in range(GAL_X0, GAL_X1 + 1):                  # the hall's roof opens into the dome
        for z in range(GAL_Z0, GAL_Z1 + 1):
            if _in_grotto(x, y0, z):
                b[(x, y0 - 1, z)] = (AIR, None, None)
    for p in shell:
        if _in_grotto(*p):
            b[p] = (AIR, None, None)
    # smooth the ledge floor at y0 - 1 beside the open hall (rock), stalactites from the dome
    def air(p):
        return b.get(p, (None,))[0] == AIR
    for x in range(GAL_X0, GAL_X1 + 1):
        for z in range(GAL_Z0 - 5, GAL_Z1 + 6):
            top = max((y for y in range(y0, y0 + 10) if air((x, y, z))), default=None)
            if top is None or air((x, top + 1, z)) or noise(x, top, z, 402) > 0.16:
                continue
            for k in range(1 + int(noise(x, 3, z, 403) * 3)):
                if air((x, top - k, z)):
                    b[(x, top - k, z)] = drip('down', 'tip' if k == 0 else 'frustum')
    # standing clusters on the ledges (z outside the hall) and hanging clusters from the dome
    stand, hang = [], []
    for x in range(GAL_X0 + 1, GAL_X1):
        for z in range(GAL_Z0 - 5, GAL_Z1 + 6):
            if GAL_Z0 - 1 <= z <= GAL_Z1 + 1:
                continue
            if air((x, y0, z)) and air((x, y0 + 2, z)) and not air((x, y0 - 1, z)):
                stand.append((x, z))
        for z in range(GAL_Z0 - 3, GAL_Z1 + 4):
            ys = [y for y in range(y0, y0 + 10) if air((x, y, z))]
            if ys and not air((x, max(ys) + 1, z)) and all(air((x, max(ys) - k, z)) for k in range(4)) \
                    and max(ys) >= y0 + 3:
                hang.append((x, max(ys), z))
    chosen = []
    for q in sorted(stand, key=lambda q: noise(q[0], 1, q[1], 404)):
        if len(chosen) >= 14:
            break
        if all((q[0] - c[0]) ** 2 + (q[1] - c[1]) ** 2 > 12 for c in chosen):
            chosen.append(q)
    for i, (x, z) in enumerate(chosen):
        crystal_cluster(b, x, y0, z, 1, 6 if i % 2 == 0 else 4, 410 + i, glow=True)
    chosen_h = []
    for q in sorted(hang, key=lambda q: noise(q[0], q[1], q[2], 405)):
        if len(chosen_h) >= 9:
            break
        if all((q[0] - c[0]) ** 2 + (q[2] - c[2]) ** 2 > 12 for c in chosen_h):
            chosen_h.append(q)
    for i, (x, top, z) in enumerate(chosen_h):
        crystal_cluster(b, x, top, z, -1, 5 if i % 2 == 0 else 3, 440 + i, glow=True)
    # single glowing spires in the hall's floor corners (they stay clear of the mural figures)
    for x, z in ((GAL_X0 + 1, GAL_Z0), (GAL_X0 + 1, GAL_Z1), (GAL_X1 - 1, GAL_Z0), (GAL_X1 - 1, GAL_Z1)):
        _spire(b, x, FLOOR_Y + 1, z, 1, 3, 'minecraft:verdant_froglight')
    # glow lichen on the ledge floors
    lichen = {'up': 'false', 'down': 'true', 'north': 'false', 'south': 'false', 'east': 'false',
              'west': 'false', 'waterlogged': 'false'}
    n = 0
    for x, z in sorted(stand, key=lambda q: noise(q[0], 2, q[1], 406)):
        if n >= 26:
            break
        if air((x, y0, z)) and not air((x, y0 - 1, z)):
            put(b, (x, y0, z), 'minecraft:glow_lichen', dict(lichen))
            n += 1
    print('grotto: %d standing + %d hanging glowing clusters, %d glow lichen' % (len(chosen), len(chosen_h), n))


def gallery(b):
    """Threshold and the carved gallery: the dark line (smooth basalt) at x = 34, then a 5-wide,
    7-tall hall with Oma-and-Shu murals on both walls and the emblem between the lovers."""
    # rock mass round it
    for x in range(THRESH_X, SH_X0 + 1):
        for y in range(0, 11):
            for z in range(GAL_Z0 - 4, GAL_Z1 + 5):
                b[(x, y, z)] = rock(x, y, z, 2)
    # threshold: 3 wide, corridor height, smooth basalt underfoot, chiselled door posts
    for z in range(ENTRY_Z[0], ENTRY_Z[1] + 1):
        put(b, (THRESH_X, FLOOR_Y, z), 'minecraft:smooth_basalt')
        for y in range(FLOOR_Y + 1, FLOOR_Y + 1 + MAZE_HEIGHT):
            put(b, (THRESH_X, y, z), AIR)
    for z in (ENTRY_Z[0] - 1, ENTRY_Z[1] + 1):
        for y in range(FLOOR_Y + 1, FLOOR_Y + 1 + MAZE_HEIGHT):
            put(b, (THRESH_X, y, z), 'minecraft:chiseled_deepslate' if y in (2, 5)
                else 'minecraft:polished_deepslate')
    for z in range(ENTRY_Z[0] - 1, ENTRY_Z[1] + 2):
        put(b, (THRESH_X, FLOOR_Y + 5, z), 'minecraft:polished_basalt', {'axis': 'z'})
        put(b, (THRESH_X, FLOOR_Y + 6, z), 'minecraft:deepslate_tiles')
        put(b, (THRESH_X, FLOOR_Y + 7, z), 'minecraft:cracked_deepslate_tiles')
    put(b, (THRESH_X, FLOOR_Y + 6, 15), 'minecraft:chiseled_deepslate')
    # hall volume
    for x in range(GAL_X0, GAL_X1 + 1):
        for z in range(GAL_Z0, GAL_Z1 + 1):
            fl = 'minecraft:polished_andesite' if z == 15 else tex(
                [('minecraft:stone_bricks', 4), ('minecraft:cracked_stone_bricks', 2),
                 ('minecraft:andesite', 2), ('minecraft:polished_andesite', 1)], x, 1, z, 11)
            put(b, (x, FLOOR_Y, z), fl)
            for y in range(FLOOR_Y + 1, FLOOR_Y + 8):
                put(b, (x, y, z), AIR)
            b[(x, FLOOR_Y + 8, z)] = rock(x, FLOOR_Y + 8, z, 12)      # rough rock vault
    # murals: framed panels on the north (z 12) and south (z 18) walls
    for wz, art in ((GAL_Z0 - 1, MURAL_NORTH), (GAL_Z1 + 1, MURAL_SOUTH)):
        for x in range(GAL_X0, GAL_X1 + 1):
            for y in range(FLOOR_Y + 1, FLOOR_Y + 8):
                frame = x in (GAL_X0, GAL_X1)
                if frame:
                    corner = y in (FLOOR_Y + 1, FLOOR_Y + 7)
                    blk = 'minecraft:chiseled_stone_bricks' if corner else tex(
                        [('minecraft:stone_bricks', 4), ('minecraft:cracked_stone_bricks', 2),
                         ('minecraft:mossy_stone_bricks', 1)], x, y, wz, 13)
                else:
                    row = art[(FLOOR_Y + 7) - y]
                    i = x - (GAL_X0 + 1)
                    ink = row[i] if i < len(row) else '.'
                    if art is MURAL_NORTH:
                        inks = MURAL_NORTH_SHU_INK if i > 6 else MURAL_NORTH_INK
                        blk = inks.get(ink) or tex(MURAL_NORTH_FIELD, x, y, wz, 14)
                    else:
                        blk = MURAL_INK.get(ink) or tex(MURAL_FIELD, x, y, wz, 14)
                put(b, (x, y, wz), blk)
    # worn broken spots in the frame
    for x, y, z in ((GAL_X0, FLOOR_Y + 3, GAL_Z1 + 1), (GAL_X1, FLOOR_Y + 5, GAL_Z0 - 1)):
        put(b, (x, y, z), 'minecraft:cobblestone')
    # a few rubble slabs on the hall floor, against the walls
    for x, z in ((GAL_X0 + 2, GAL_Z1), (GAL_X1 - 4, GAL_Z0), (GAL_X1 - 1, GAL_Z1)):
        put(b, (x, FLOOR_Y + 1, z), 'minecraft:cobblestone_slab', {'type': 'bottom', 'waterlogged': 'false'})
    grotto(b)


def shaft(b):
    """5x5 spiral-stair shaft: 1-thick walls, a centre pillar, one step up per ring cell, from the
    gallery floor to the surface. The top step lands on the east side, level with the platform."""
    for x in range(SH_X0, SH_X1 + 1):
        for z in range(SH_Z0, SH_Z1 + 1):
            wall = x in (SH_X0, SH_X1) or z in (SH_Z0, SH_Z1)
            for y in range(0, SURFACE_Y):
                if y == 0 or (x, z) == (SH_CX, SH_CZ):
                    b[(x, y, z)] = (tex(SHAFT, x, y, z, 3), None, None)
                elif wall:
                    blk = tex(SHAFT + ([('minecraft:mossy_cobblestone', 3)] if y > SURFACE_Y - 6 else []),
                              x, y, z, 4)
                    b[(x, y, z)] = (blk, None, None)
                else:
                    b[(x, y, z)] = (AIR, None, None)
            if y == 0:
                pass
    for z in range(ENTRY_Z[0], ENTRY_Z[1] + 1):
        for y in range(FLOOR_Y + 1, FLOOR_Y + 4):
            b[(SH_X0, y, z)] = (AIR, None, None)
    for x in range(SH_X0 + 1, SH_X1):
        for z in range(SH_Z0 + 1, SH_Z1):
            b[(x, FLOOR_Y, z)] = ('minecraft:polished_andesite', None, None)
    dirs = {(0, 1): 'south', (0, -1): 'north', (1, 0): 'east', (-1, 0): 'west'}
    for k in range(1, TOP_STEP + 1):
        px, pz = RING[(k - 1) % 8]
        cx_, cz_ = RING[k % 8]
        facing = dirs[(cx_ - px, cz_ - pz)]       # the low half on the side you arrive from
        x, z, y = SH_CX + cx_, SH_CZ + cz_, FLOOR_Y + k
        stair(b, (x, y, z), 'minecraft:stone_brick_stairs' if k % 3 else 'minecraft:cobblestone_stairs',
              facing)
        if k >= 2:
            b[(x, y - 1, z)] = (tex(SHAFT, x, y - 1, z, 5), None, None)   # thick spiral slab
    return (SH_CX + RING[TOP_STEP % 8][0], FLOOR_Y + TOP_STEP, SH_CZ + RING[TOP_STEP % 8][1])


def boulder(b, cx, cy, cz, r, salt):
    rr = r + 0.35
    for dx in range(-r, r + 1):
        for dy in range(0, r + 1):
            for dz in range(-r, r + 1):
                d = (dx * dx + (dy * 1.3) ** 2 + dz * dz) ** 0.5
                if d <= rr + 0.4 * (noise(cx + dx, dy, cz + dz, salt) - 0.5):
                    pos = (cx + dx, cy + dy, cz + dz)
                    blk = tex(BOULDER + [('minecraft:mossy_cobblestone', 2 if dy == r else 0)],
                              *pos, salt)
                    put(b, pos, blk)
    put(b, (cx, cy + r + 1, cz), 'minecraft:moss_carpet')


def surface(b):
    """The surface marker: a weathered stone platform round the shaft mouth, a small pavilion
    with an upturned dark-tile hip roof over it, an emblem arch to the east, boulders."""
    S = SURFACE_Y
    px0, px1, pz0, pz1 = SH_CX - 7, SH_CX + 9, SH_CZ - 7, SH_CZ + 7   # 45..61 x 8..22
    for x in range(px0 - 1, px1 + 2):
        for z in range(pz0 - 1, pz1 + 2):
            for y in range(S + 1, S + 16):
                b[(x, y, z)] = (AIR, None, None)
    for x in range(px0, px1 + 1):
        for z in range(pz0, pz1 + 1):
            dist = max(abs(x - (SH_CX + 1)) / 8.0, abs(z - SH_CZ) / 7.0)
            if dist > 0.8 and noise(x, S, z, 71) < (dist - 0.8) * 3:
                continue                                   # ragged weathered edge
            if SH_X0 < x < SH_X1 and SH_Z0 < z < SH_Z1:
                continue                                   # the shaft mouth
            for y in range(S - 3, S):
                if (x, y, z) not in b:
                    b[(x, y, z)] = rock(x, y, z, 7)
            b[(x, S, z)] = (tex(WEATHERED, x, S, z, 72), None, None)
            if dist > 0.55 and noise(x, S + 1, z, 73) < 0.18:
                put(b, (x, S + 1, z), 'minecraft:moss_carpet')
    # the shaft mouth: hole, top step, centre pillar, rim
    for x in range(SH_X0 + 1, SH_X1):
        for z in range(SH_Z0 + 1, SH_Z1):
            if (x, z) != (SH_CX, SH_CZ) and not b.get((x, S, z), (AIR,))[0].endswith('_stairs'):
                b[(x, S, z)] = (AIR, None, None)
    put(b, (SH_CX, S, SH_CZ), 'minecraft:chiseled_stone_bricks')
    put(b, (SH_CX, S + 1, SH_CZ), 'minecraft:mossy_stone_brick_wall')
    put(b, (SH_CX, S + 2, SH_CZ), 'minecraft:mossy_stone_brick_wall')
    put(b, (SH_CX, S + 3, SH_CZ), 'minecraft:stone_brick_slab', {'type': 'bottom', 'waterlogged': 'false'})
    for x in range(SH_X0, SH_X1 + 1):
        for z in range(SH_Z0, SH_Z1 + 1):
            if x in (SH_X0, SH_X1) or z in (SH_Z0, SH_Z1):
                put(b, (x, S, z), 'minecraft:polished_andesite' if (x + z) % 2 else 'minecraft:andesite')
                if not (x == SH_X1 and SH_CZ - 1 <= z <= SH_CZ + 1):
                    put(b, (x, S + 1, z), 'minecraft:mossy_cobblestone_wall'
                        if noise(x, S, z, 74) < 0.5 else 'minecraft:cobblestone_wall')
    # pavilion: four posts, beams, upturned hip roof (dark tile, the lower rank: a humble shrine)
    for x, z in ((SH_X0 - 1, SH_Z0 - 1), (SH_X1 + 1, SH_Z0 - 1), (SH_X0 - 1, SH_Z1 + 1), (SH_X1 + 1, SH_Z1 + 1)):
        put(b, (x, S + 1, z), 'minecraft:chiseled_stone_bricks')
        for y in range(S + 2, S + 5):
            put(b, (x, y, z), 'minecraft:stone_bricks' if y != S + 3 else 'minecraft:mossy_stone_bricks')
        put(b, (x, S + 5, z), 'minecraft:chiseled_stone_bricks')
    for x in range(SH_X0 - 1, SH_X1 + 2):
        for z in range(SH_Z0 - 1, SH_Z1 + 2):
            if x in (SH_X0 - 1, SH_X1 + 1) or z in (SH_Z0 - 1, SH_Z1 + 1):
                if (x, S + 5, z) not in b or b[(x, S + 5, z)][0] == AIR:
                    put(b, (x, S + 5, z), 'minecraft:stone_bricks')
    hip_roof(b, SH_X0 - 1, SH_Z0 - 1, SH_X1 + 1, SH_Z1 + 1, S + 7, 'black', overhang=1,
             finial='minecraft:mossy_stone_brick_wall')
    # moss creeping on the roof
    for (x, y, z), v in list(b.items()):
        if y >= S + 6 and v[0] == 'minecraft:deepslate_tile_stairs' and noise(x, y, z, 75) < 0.08:
            b[(x, y, z)] = ('minecraft:mossy_stone_brick_stairs', v[1], None)
    # the emblem arch, east of the pavilion: the way in
    ax = SH_X1 + 4
    for z in (SH_CZ - 4, SH_CZ + 4):
        put(b, (ax, S + 1, z), 'minecraft:chiseled_stone_bricks')
        for y in range(S + 2, S + 11):
            put(b, (ax, y, z), tex(WEATHERED[:3], ax, y, z, 76))
        stair(b, (ax - 1, S + 1, z), 'minecraft:stone_brick_stairs', 'east')
        stair(b, (ax + 1, S + 1, z), 'minecraft:stone_brick_stairs', 'west')
    for z in range(SH_CZ - 5, SH_CZ + 6):
        put(b, (ax, S + 11, z), 'minecraft:polished_andesite' if abs(z - SH_CZ) < 4 else 'minecraft:chiseled_stone_bricks')
    coin(b, ax, S + 7, SH_CZ, 'z', ground=None)
    hip_roof(b, ax, SH_CZ - 5, ax, SH_CZ + 5, S + 13, 'black', overhang=1)
    # boulders scattered round the platform (some half on, some off it)
    for (x, z, r, s) in ((SH_X0 - 5, SH_CZ - 5, 2, 81), (SH_X1 + 6, SH_CZ + 6, 1, 82),
                         (SH_X0 - 4, SH_CZ + 6, 1, 83), (SH_X1 + 3, SH_CZ - 8, 2, 84),
                         (SH_X0 - 6, SH_CZ + 1, 1, 85), (SH_X1 + 1, SH_CZ - 7, 1, 86)):
        boulder(b, x, S + 1, z, r, s)


def build():
    b = {}
    layouts = {}
    doors = {}
    for name, seed in LAYOUTS.items():
        layouts[name], doors[name] = maze_blocks(seed)
    # rock mass round the maze: skin, floor, ceiling, cover
    for x in range(0, MAZE_SIZE + 2):
        for z in range(0, MAZE_SIZE + 2):
            for y in range(0, FLOOR_Y + CHAMBER_TOP + 4):
                b[(x, y, z)] = rock(x, y, z, 1)
    # corridor floor and ceiling textures
    for x in range(MO[0], MO[0] + MAZE_SIZE):
        for z in range(MO[2], MO[2] + MAZE_SIZE):
            b[(x, FLOOR_Y, z)] = (LINING, None, None)     # the bored tunnels' smooth floor
    for (x, y, z), v in layouts['badgermole_maze_a'].items():
        b[(x + MO[0], y + MO[1], z + MO[2])] = v
    den(b)
    gallery(b)
    top_step = shaft(b)
    surface(b)
    return b, layouts, doors, top_step


def check(b, layouts, doors):
    cx, cy, cz = CTRL
    for name, blocks in layouts.items():
        size = [max(p[i] for p in blocks) + 1 for i in range(3)]
        assert size == [MAZE_SIZE, MAZE_HEIGHT, MAZE_SIZE], (name, size)
        assert not any(in_chamber_xz(p[0], p[2]) for p in blocks), name
        assert not any(any(k in v[0] for k in LIGHT_EMITTERS) for v in blocks.values()), name
        seen, hits = maze_cells_reachable(blocks)
        assert hits, '%s: the chamber is not reachable from the east entrance' % name
        free = sum(1 for p, v in blocks.items() if p[1] == 0 and v[0] == AIR)
        assert len(seen) >= free - 2, '%s: %d of %d corridor cells reachable' % (name, len(seen), free)
    # no light in the dark trial zone: the maze templates (above) and the sweep box the trial controller
    # clears (BadgermoleCavern.sweepLight: x ctrl-16..ctrl+17, z +-16, y ctrl+1..ctrl+17). The grotto past
    # the threshold (x >= THRESH_X + 1) is allowed to glow.
    dark = [(p, v[0]) for p, v in b.items()
            if cx - 16 <= p[0] <= cx + 17 and cz - 16 <= p[2] <= cz + 16 and cy + 1 <= p[1] <= cy + 17
            and any(k in v[0] for k in LIGHT_EMITTERS)]
    assert not dark, ('light emitter in the dark zone', dark[:5])
    below = [(p, v[0]) for p, v in b.items() if p[0] <= THRESH_X and p[1] < SURFACE_Y
             and any(k in v[0] for k in LIGHT_EMITTERS)]
    assert not below, ('light emitter west of the threshold', below[:5])
    glow = sum(1 for p, v in b.items() if p[0] > THRESH_X and p[1] < SURFACE_Y
               and any(k in v[0] for k in ('froglight', 'sea_lantern', 'glow_lichen')))
    assert glow > 20, 'the grotto should glow'
    # the flare never opens into the maze: two solid layers (dy 5, 6) over every corridor cell
    for x in range(MO[0], MO[0] + MAZE_SIZE):
        for z in range(MO[2], MO[2] + MAZE_SIZE):
            if max(abs(x - cx), abs(z - cz)) > CHAMBER_HALF:
                for dy in (5, 6):
                    assert is_solid(b[(x, cy + dy, z)][0]), ('flare breaks into the maze', x, cy + dy, z)
    # no bright bone on the open floor
    for dx in range(-7, 8):
        for dz in range(-7, 8):
            assert b[(cx + dx, cy, cz + dz)][0] != 'minecraft:bone_block'
    hollow_top = max(y for (x, y, z), v in b.items() if v[0] == AIR and x <= MO[0] + MAZE_SIZE and y < SURFACE_Y)
    assert hollow_top <= cy + CHAMBER_TOP and hollow_top < SURFACE_Y - 6, hollow_top
    for dx, dy, dz in MOLE_SPAWNS:
        x, y, z = cx + dx, cy + dy, cz + dz
        assert is_solid(b[(x, y - 1, z)][0])
        for ox in (-1, 0, 1):
            for oz in (-1, 0, 1):
                for oy in range(4):
                    assert b[(x + ox, y + oy, z + oz)][0] == AIR, ('mole headroom', (x + ox, y + oy, z + oz))


def check_walk(b, npcs):
    # every spiral step: a stair at y = FLOOR_Y + k with two clear blocks above it
    for k in range(1, TOP_STEP + 1):
        x, z = SH_CX + RING[k % 8][0], SH_CZ + RING[k % 8][1]
        assert b[(x, FLOOR_Y + k, z)][0].endswith('_stairs'), k
        for oy in (1, 2):
            assert b[(x, FLOOR_Y + k + oy, z)][0] == AIR, ('step headroom', k)
    for n in npcs:
        x, y, z = n['pos']
        assert is_solid(b[(x, y - 1, z)][0]) and b[(x, y, z)][0] == AIR and b[(x, y + 1, z)][0] == AIR, n


def write_spawns():
    cx, cy, cz = CTRL
    docs = os.path.join(ROOT, 'docs', 'superpowers', 'sdd', 'earth-world')
    creatures = [{'species': 'badgermole', 'pos': [cx + dx, cy + dy, cz + dz], 'count': 1, 'tame': False,
                  'note': 'resident adult in the lightless den (BadgermoleCavernGeometry.MOLE_SPAWNS[%d] = '
                          'controller + (%d, %d, %d)); packed-earth floor, 7 high, clear 3x3 and more'
                          % (i, dx, dy, dz)}
                 for i, (dx, dy, dz) in enumerate(MOLE_SPAWNS)]
    with open(os.path.join(docs, 'creature_spawns', 'badgermole_cavern.json'), 'w') as fh:
        json.dump(creatures, fh, indent=2)
        fh.write('\n')
    npcs = [{'role': 'monk', 'pos': [SH_X1 + 2, SURFACE_Y + 1, SH_CZ + 2],
             'note': 'hermit keeper of the shrine at the shaft mouth: warns that light dies below '
                     'and the badgermoles listen through the ground'}]
    with open(os.path.join(docs, 'npc_spawns', 'badgermole_cavern.json'), 'w') as fh:
        json.dump(npcs, fh, indent=2)
        fh.write('\n')
    return creatures, npcs


def main():
    b, layouts, doors, top_step = build()
    check(b, layouts, doors)
    problems = []
    for name, blocks in layouts.items():
        problems += write_structure(name, blocks)
    problems += write_structure('badgermole_cavern', b)
    creatures, npcs = write_spawns()
    check_walk(b, npcs)
    cx, cy, cz = CTRL
    print('controller (%s) at' % CONTROLLER, CTRL)
    print('tremor pads (smooth_basalt):', [(i, (cx + dx, cy, cz + dz)) for i, (dx, dz) in enumerate(PADS)])
    print('maze template origin in the piece:', MO, ' surface block layer y =', SURFACE_Y,
          ' top step', top_step)
    for name in LAYOUTS:
        print('  %s chamber doorways (cells): %s' % (name, sorted(doors[name])))
    print('badgermoles:', [c['pos'] for c in creatures], ' npcs:', [n['pos'] for n in npcs])
    if os.environ.get('REVIEW'):
        out = os.environ['REVIEW']
        os.makedirs(out, exist_ok=True)
        from earth_nbt import write_nbt, build_template
        write_nbt(os.path.join(out, 'bmc_gallery.nbt'),
                  build_template(section(b, None, THRESH_X - 1, 0, GAL_Z0 - 2, SH_X0, 11, 15)))
        write_nbt(os.path.join(out, 'bmc_gallery_s.nbt'),
                  build_template(section(b, None, THRESH_X - 1, 0, 15, SH_X0, 11, GAL_Z1 + 2)))
        write_nbt(os.path.join(out, 'bmc_den.nbt'),
                  build_template(section(b, None, 0, 0, 0, 34, FLOOR_Y + CHAMBER_TOP + 3, cz)))
        write_nbt(os.path.join(out, 'bmc_surface.nbt'),
                  build_template(section(b, None, SH_X0 - 9, SURFACE_Y - 4, 0, SH_X1 + 10, SURFACE_Y + 14, 34)))
        write_nbt(os.path.join(out, 'bmc_shaft.nbt'),
                  build_template(section(b, None, SH_X0, 0, SH_Z0, SH_X1, SURFACE_Y + 2, SH_CZ - 1)))
    if problems:
        sys.exit(1)


if __name__ == '__main__':
    main()
