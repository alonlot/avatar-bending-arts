"""The Foggy Swamp stilt village (water spec section 3; AM-23, AM-19).

Canon: "people live in small huts supported a few feet above ground to protect them from
flooding"; tribespeople navigate by skiff and wear greens and browns. Block translation: huts of
different sizes and heights built around and between living mangrove trunks, on stripped-log and
fence stilts standing in shallow water; curving plank walkways without railings joining every
door to a raised central platform with the communal fire pit; roofs of moss, hanging leaves and
mangrove roots; skiffs moored at low landings; catgator pens (empty, ruling C-18). Greens and
browns throughout -- NO ICE ANYWHERE; the script asserts it.

y = 0 is the swamp floor: the structure JSON projects to OCEAN_FLOOR_WG with no terrain
adaptation, so the swamp's own water stands round the stilts. The template writes no water.

AM-19: every walkway starts at a hut's door and is routed (A* over a wobbling cost field) around
the other huts and the trunks; the script proves with a walk BFS that every door reaches the
central platform. Ladders hang on a solid post.

    python build_scripts/water/foggy_swamp_village.py     # writes foggy_swamp_village.nbt
"""
import heapq
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W
import village_kit as K

VILLAGE_SIZE = (72, 30, 72)
LOOT = 'avatarbending:chests/water/foggy_swamp'
NO_ICE = ('ice', 'snow')
NET_Y = 7                       # the walkway network and the central platform deck
PLATFORM = (36, 36, 7.5)        # centre x, z, radius
PLANKS = [('minecraft:spruce_planks', 5), ('minecraft:dark_oak_planks', 1)]
WALL = [('minecraft:spruce_planks', 3), ('minecraft:dark_oak_planks', 1)]
ROOF = [('minecraft:moss_block', 6), ('minecraft:mangrove_roots', 1)]
# woven root-and-reed thatch for the tall cone roofs: browns with a little olive moss, in diagonal
# bands (the weave) rather than speckle
WEAVE = [('minecraft:muddy_mangrove_roots', 3), ('minecraft:mangrove_roots', 2), ('minecraft:moss_block', 1)]
WEAVE_HUTS = ('h1', 'h3', 'h7', 'h10', 'h13')
AIR = K.AIR
FOLIAGE = ('leaves', 'hanging_roots', 'cave_vines', 'propagule', 'moss_carpet')
DIRS = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}


class Swamp:
    def __init__(self):
        self.b, self.entities, self.npcs = {}, [], []
        self.blocked = {}          # (x, z) -> label: hut footprints, trunks, pens
        self.doors = []            # (foot cell, hut label)
        self.walk = {}             # (x, z) -> y of walkway deck
        self.paths = {}


# --- living trees ----------------------------------------------------------------------------

def mangrove_tree(s, x, z, height, salt, canopy_r=5.0, lean=(0.0, 0.0), wobble=0.35):
    """A living mangrove: arching prop roots into the water, a leaning trunk that kinks, short
    boughs and a layered leaf crown hung with propagules, cave-vine moss and hanging roots."""
    b = s.b
    tx, tz = float(x), float(z)
    trunk = []
    for y in range(0, height):
        tx += lean[0] + (W.noise(x, y // 4, z, salt) - 0.5) * wobble
        tz += lean[1] + (W.noise(z, y // 4, x, salt + 1) - 0.5) * wobble
        p = (int(round(tx)), y, int(round(tz)))
        W.log(b, p, 'minecraft:mangrove_log')
        trunk.append(p)
        if y < 3:
            for dx, dz in ((1, 0), (0, 1)):
                W.log(b, (p[0] + dx, y, p[2] + dz), 'minecraft:mangrove_log')
    for k in range(6):                                  # arching prop roots
        a = 2 * math.pi * (k + W.noise(x, k, z, salt + 2)) / 6
        top = 3 + int(W.noise(x, k, z, salt + 3) * 4)
        reach = 2.5 + W.noise(z, k, x, salt + 4) * 2.5
        for i in range(top + 1):
            t = i / float(top)
            r = 0.8 + reach * math.sin(t * math.pi / 2)
            y = top - int(round(top * t * t))
            p = (x + int(round(r * math.cos(a))), max(0, y), z + int(round(r * math.sin(a))))
            if p not in b or b[p][0] == AIR:
                W.put(b, p, 'minecraft:mangrove_roots', {'waterlogged': 'false'})
        W.put(b, (x + int(round((reach + 0.8) * math.cos(a))), 0, z + int(round((reach + 0.8) * math.sin(a)))),
              'minecraft:muddy_mangrove_roots', {'axis': 'y'})
    crown = trunk[-1]
    cx, cy, cz = crown
    tips = [(cx, cy + 1, cz, canopy_r * 0.5)]
    nb = 4 + int(W.noise(x, 9, z, salt) * 2)
    for k in range(nb):                                 # boughs, each ending in its own leaf pad
        a = 2 * math.pi * (k + W.noise(x, k, z, salt + 5) * 0.6) / nb
        by = height - 5 + int(W.noise(x, k, z, salt + 12) * 4)
        reach = int(canopy_r * (0.6 + 0.5 * W.noise(z, k, x, salt + 13)))
        p = crown
        for r in range(1, reach + 1):
            p = (crown[0] + int(round(r * math.cos(a))), by + (r * 2) // 5, crown[2] + int(round(r * math.sin(a))))
            W.log(b, p, 'minecraft:mangrove_log', 'x' if abs(math.cos(a)) > abs(math.sin(a)) else 'z')
        tips.append((p[0], p[1] + 1, p[2], canopy_r * (0.45 + 0.2 * W.noise(k, 1, x, salt + 14))))
    for i, (px0, py0, pz0, rr) in enumerate(tips):      # flattened leaf pads, layered
        for px, pz in K.disc(px0, pz0, rr + 1.0):
            d = math.hypot(px - px0, pz - pz0) / (rr + 0.6 * W.noise(px, i, pz, salt + 6))
            if d > 1.0:
                continue
            th = 2 if d < 0.55 else 1
            for y in range(py0 - (1 if d < 0.8 else 0), py0 + th):
                if (px, y, pz) not in b or b[(px, y, pz)][0] == AIR:
                    W.leaves(b, (px, y, pz), 'minecraft:mangrove_leaves' if W.noise(px, y, pz, salt + 8) < 0.8
                             else 'minecraft:azalea_leaves')
    hang(s, cx, cz, canopy_r + 1.5, cy - 4, salt)
    s.blocked[(x, z)] = 'trunk'
    for dx in range(-1, 3):
        for dz in range(-1, 3):
            s.blocked.setdefault((x + dx, z + dz), 'trunk')
    return crown


def hang(s, cx, cz, r, ybottom, salt, density=0.33):
    """Under every leaf ceiling within r: cave-vine 'moss', hanging roots and propagules."""
    b = s.b
    for px, pz in K.disc(cx, cz, r):
        if W.noise(px, 0, pz, salt + 9) > density:
            continue
        # lowest leaf in this column above ybottom
        ys = [y for y in range(ybottom, ybottom + 8)
              if b.get((px, y, pz), (AIR,))[0].endswith('leaves')]
        if not ys:
            continue
        y = ys[0] - 1
        if b.get((px, y, pz), (AIR,))[0] != AIR and (px, y, pz) in b:
            continue
        roll = W.noise(px, 1, pz, salt + 10)
        if roll < 0.55:
            n = 1 + int(W.noise(px, 2, pz, salt + 11) * 5)
            for i in range(n):
                if (px, y - i, pz) in b and b[(px, y - i, pz)][0] != AIR:
                    break
                last = i == n - 1 or ((px, y - i - 1, pz) in b and b[(px, y - i - 1, pz)][0] != AIR)
                W.put(b, (px, y - i, pz), 'minecraft:cave_vines' if last else 'minecraft:cave_vines_plant',
                      {'age': '0', 'berries': 'false'} if last else {'berries': 'false'})
                if last:
                    break
        elif roll < 0.8:
            W.put(b, (px, y, pz), 'minecraft:hanging_roots', {'waterlogged': 'false'})
        else:
            W.put(b, (px, y, pz), 'minecraft:mangrove_propagule',
                  {'hanging': 'true', 'age': '4', 'stage': '0', 'waterlogged': 'false'})


# --- huts --------------------------------------------------------------------------------------

def hut(s, label, cx, cz, r, deck_y, wall_h, salt, door, trunk=False, loot=False, loft=False):
    """An irregular round stilt hut: a plank deck on log and fence stilts, a wall of planks with
    log posts and window gaps, a domed roof of moss with root and leaf fringes."""
    b = s.b
    squash = 0.8 + 0.4 * W.noise(cx, 0, cz, salt)

    def inside(px, pz, rr):
        a = math.atan2(pz - cz, px - cx)
        wob = 1.0 + 0.12 * math.sin(3 * a + salt) + 0.08 * math.sin(5 * a + salt * 0.7)
        return math.hypot(px - cx, (pz - cz) / squash) <= rr * wob + 0.3

    cells = [(px, pz) for px in range(int(cx - r) - 2, int(cx + r) + 3)
             for pz in range(int(cz - r * 1.3) - 2, int(cz + r * 1.3) + 3) if inside(px, pz, r)]
    rim = [(px, pz) for px, pz in cells if not all(inside(px + dx, pz + dz, r) for dx, dz in DIRS.values())]
    for px, pz in cells:
        W.put(b, (px, deck_y, pz), W.tex(PLANKS, px // 2, 0, pz // 3, salt))
        for y in range(deck_y + 1, deck_y + wall_h + 1):
            W.put(b, (px, y, pz), AIR)
    # stilts: logs at every third rim cell, fences between; braces
    for i, (px, pz) in enumerate(sorted(rim, key=lambda c: math.atan2(c[1] - cz, c[0] - cx))):
        if i % 3 == 0:
            for y in range(0, deck_y):
                W.log(b, (px, y, pz), 'minecraft:mangrove_log')
        elif i % 3 == 1 and W.noise(px, 0, pz, salt + 1) < 0.5:
            for y in range(0, deck_y):
                W.put(b, (px, y, pz), 'minecraft:spruce_fence')
    for y in range(0, deck_y):
        W.log(b, (cx, y, cz), 'minecraft:mangrove_log' if not trunk else 'minecraft:mangrove_log')
    # walls: posts and boards, a band of window gaps
    for i, (px, pz) in enumerate(rim):
        for y in range(deck_y + 1, deck_y + wall_h + 1):
            post = (px + 2 * pz) % 4 == 0
            window = y == deck_y + 2 and not post and W.noise(px, y, pz, salt + 2) < 0.35
            if window:
                W.put(b, (px, y, pz), AIR)
            elif post:
                W.log(b, (px, y, pz), 'minecraft:mangrove_log')
            else:
                W.put(b, (px, y, pz), W.tex(WALL, px, y // 2, pz, salt + 3))
    # roof: a moss dome overhanging the wall by one, its rim draped with roots and leaves
    top = deck_y + wall_h + 1
    rr = r + 1.2
    weave = label in WEAVE_HUTS
    cone = weave or (W.noise(cx, 2, cz, salt) < 0.5 and not trunk)
    roof_pal = WEAVE if weave else ROOF
    height = max(3, int(r * (1.9 if weave else 1.5 if cone else 0.9)) + (1 if W.noise(cx, 1, cz, salt) < 0.5 else 0))
    prof = (lambda d: max(0.0, 1 - d)) if cone else (lambda d: math.sqrt(max(0.0, 1 - d * d)))
    for px in range(int(cx - rr) - 2, int(cx + rr) + 3):
        for pz in range(int(cz - rr * 1.3) - 2, int(cz + rr * 1.3) + 3):
            if not inside(px, pz, rr):
                continue
            d = math.hypot(px - cx, (pz - cz) / squash) / rr
            ytop = top + int(round(height * prof(d)))
            yb = top + int(round(height * prof(min(1.0, d + 0.35))))
            for y in range(top, ytop + 1):
                if y >= yb - 1 or not inside(px, pz, r - 0.5):
                    W.put(b, (px, y, pz), W.tex(roof_pal, (px + y) // 2, y // 2, (pz - y) // 2, salt + 4),
                          {'waterlogged': 'false'} if True else None)
            if not inside(px, pz, r + 0.3):         # eave fringe
                roll = W.noise(px, 2, pz, salt + 5)
                if roll < 0.35:
                    W.leaves(b, (px, top - 1, pz), 'minecraft:mangrove_leaves')
                    if W.noise(px, 3, pz, salt + 5) < 0.5:
                        W.put(b, (px, top - 2, pz), 'minecraft:hanging_roots', {'waterlogged': 'false'})
                elif roll < 0.55:
                    W.put(b, (px, top - 1, pz), 'minecraft:hanging_roots', {'waterlogged': 'false'})
            elif W.noise(px, 4, pz, salt + 5) < 0.2:
                W.put(b, (px, ytop + 1, pz), 'minecraft:moss_carpet')
    if cone and not trunk:
        apex = top + height
        W.put(b, (cx, apex + 1, cz), 'minecraft:spruce_fence')
        W.put(b, (cx, apex + 2, cz), 'minecraft:spruce_fence')
        W.leaves(b, (cx, apex + 3, cz), 'minecraft:mangrove_leaves')
    # fix props: only moss/roots take waterlogged
    for p, (name, props, be) in list(b.items()):
        if name == 'minecraft:moss_block' and props:
            b[p] = (name, None, be)
        elif name == 'minecraft:muddy_mangrove_roots' and props and 'axis' not in props:
            b[p] = (name, {'axis': 'y'}, be)
    if trunk:
        for y in range(deck_y, top + height + 4):
            W.log(b, (cx, y, cz), 'minecraft:mangrove_log')
        W.log(b, (cx + 1, deck_y, cz), 'minecraft:mangrove_log')
        W.log(b, (cx, deck_y, cz + 1), 'minecraft:mangrove_log')
    # door
    dx, dz = DIRS[door]
    k = 0
    while inside(cx + dx * (k + 1), cz + dz * (k + 1), r):
        k += 1
    ex, ez = cx + dx * k, cz + dz * k
    for y in (deck_y + 1, deck_y + 2):
        W.put(b, (ex, y, ez), AIR)
    W.log(b, (ex + dz, deck_y + 1, ez + dx), 'minecraft:mangrove_log')
    W.log(b, (ex + dz, deck_y + 2, ez + dx), 'minecraft:mangrove_log')
    W.log(b, (ex - dz, deck_y + 1, ez - dx), 'minecraft:mangrove_log')
    W.log(b, (ex - dz, deck_y + 2, ez - dx), 'minecraft:mangrove_log')
    # threshold step outside the door
    tx, tz = ex + dx, ez + dz
    W.put(b, (tx, deck_y, tz), 'minecraft:spruce_planks')
    for y in range(0, deck_y):
        W.put(b, (tx, y, tz), 'minecraft:spruce_fence') if (tx + tz) % 2 else None
    # inside: a lantern hung from the roof, mats, a bed of moss, a chest
    W.lantern(b, (cx + (1 if not trunk else 2), top - 1, cz), hanging=True)
    W.put(b, (cx + (1 if not trunk else 2), top, cz), W.tex(ROOF, 0, 0, 0, salt))
    for px, pz in cells:
        if inside(px, pz, r - 1.2) and (px, pz) != (cx, cz) and W.noise(px, 5, pz, salt) < 0.35:
            W.put(b, (px, deck_y + 1, pz), 'minecraft:moss_carpet' if (px + pz) % 3 else 'minecraft:green_carpet')
    if loot:
        W.chest(b, (cx - dx * (k - 1) + dz, deck_y + 1, cz - dz * (k - 1) + dx), door, LOOT)
    if loft:
        # a sleeping loft on a ladder hung against the centre post
        ly = deck_y + wall_h
        for px, pz in cells:
            if inside(px, pz, r - 1.5) and px <= cx:
                W.put(b, (px, ly, pz), W.tex(PLANKS, px, ly, pz, salt + 6))
        for y in range(deck_y + 1, ly + 1):
            W.log(b, (cx + 1, y, cz), 'minecraft:mangrove_log')
            W.put(b, (cx + 2, y, cz), 'minecraft:ladder', {'facing': 'east', 'waterlogged': 'false'})
        W.put(b, (cx + 1, ly, cz), 'minecraft:mangrove_log', {'axis': 'y'})
    for px, pz in cells:
        s.blocked[(px, pz)] = label
    for px in range(int(cx - rr) - 1, int(cx + rr) + 2):
        for pz in range(int(cz - rr * 1.3) - 1, int(cz + rr * 1.3) + 2):
            if inside(px, pz, rr) and (px, pz) not in s.blocked:
                s.blocked[(px, pz)] = label + '_eave'
    s.doors.append(((tx, deck_y + 1, tz), label))
    s.hut_info = getattr(s, 'hut_info', {})
    s.hut_info[label] = (tx, tz, deck_y)
    return (tx, deck_y + 1, tz)


# --- the central platform --------------------------------------------------------------------

def central_platform(s):
    """The raised communal platform: an irregular disc of planks on log stilts, a mud-brick fire
    pit with a kerb, log benches, lantern posts."""
    b = s.b
    cx, cz, r = PLATFORM
    cells = list(K.disc(cx, cz, r))
    for px, pz in cells:
        W.put(b, (px, NET_Y, pz), W.tex(PLANKS, px // 2, 1, pz // 2, 81))
        for y in range(NET_Y + 1, NET_Y + 4):
            W.put(b, (px, y, pz), AIR)
        d = math.hypot(px - cx, pz - cz)
        if (d > r - 1 and (px + pz) % 3 == 0) or (px - cx) % 4 == 0 and (pz - cz) % 4 == 0:
            for y in range(0, NET_Y):
                W.log(b, (px, y, pz), 'minecraft:mangrove_log')
    # the fire pit: raised kerb of mud bricks round a sunken hearth
    for px in range(cx - 2, cx + 3):
        for pz in range(cz - 2, cz + 3):
            edge = abs(px - cx) == 2 or abs(pz - cz) == 2
            if edge and not (abs(px - cx) == 2 and abs(pz - cz) == 2):
                W.put(b, (px, NET_Y + 1, pz), 'minecraft:mud_brick_slab', {'type': 'bottom', 'waterlogged': 'false'})
            elif edge:
                W.put(b, (px, NET_Y + 1, pz), 'minecraft:mud_bricks')
            else:
                W.put(b, (px, NET_Y, pz), 'minecraft:packed_mud')
    W.put(b, (cx, NET_Y + 1, cz), 'minecraft:campfire', {'lit': 'true', 'signal_fire': 'false',
                                                         'facing': 'north', 'waterlogged': 'false'})
    for (px, pz, axis) in ((cx - 4, cz, 'z'), (cx + 4, cz, 'z'), (cx, cz - 4, 'x'), (cx, cz + 4, 'x')):
        for k in (-1, 0, 1):
            q = (px + (k if axis == 'x' else 0), NET_Y + 1, pz + (k if axis == 'z' else 0))
            W.log(b, q, 'minecraft:stripped_jungle_log', axis)
    for a in range(0, 360, 72):
        px = cx + int(round((r - 1) * math.cos(math.radians(a + 20))))
        pz = cz + int(round((r - 1) * math.sin(math.radians(a + 20))))
        W.put(b, (px, NET_Y + 1, pz), 'minecraft:spruce_fence')
        W.put(b, (px, NET_Y + 2, pz), 'minecraft:spruce_fence')
        W.lantern(b, (px, NET_Y + 3, pz))
    for px, pz in cells:
        s.blocked[(px, pz)] = 'platform'
        s.walk[(px, pz)] = NET_Y
    W.npc_point(s.npcs, cx - 3, NET_Y + 1, cz + 2, 'swamp_villager', 'east')
    W.npc_point(s.npcs, cx + 3, NET_Y + 1, cz - 2, 'swamp_villager', 'west')
    W.npc_point(s.npcs, cx + 2, NET_Y + 1, cz + 3, 'swamp_child', 'north')
    W.npc_point(s.npcs, cx - 2, NET_Y + 1, cz - 3, 'swamp_villager', 'south')


# --- walkways ----------------------------------------------------------------------------------

def route(s, start, goal_cells, own, salt):
    """A* on the 2-D grid, 4-connected, around everything blocked except the hut it starts at;
    the cost field wobbles so the walkways curve; existing walkway is cheap to reuse."""
    sx, _, sz = s_size = VILLAGE_SIZE
    goal = set(goal_cells)
    gx = sum(c[0] for c in goal) / len(goal)
    gz = sum(c[1] for c in goal) / len(goal)
    open_ = [(0, 0, start)]
    came = {start: None}
    cost = {start: 0}
    while open_:
        _, g, cur = heapq.heappop(open_)
        if cur in goal:
            path = []
            while cur:
                path.append(cur)
                cur = came[cur]
            return path[::-1]
        if g > cost.get(cur, 1e9):
            continue
        for dx, dz in DIRS.values():
            n = (cur[0] + dx, cur[1] + dz)
            if not (2 <= n[0] < sx - 2 and 2 <= n[1] < sz - 2):
                continue
            lab = s.blocked.get(n)
            if lab and n not in goal and not lab.startswith(own) and lab != 'walk':
                continue
            if lab and lab.startswith(own) and not lab.endswith('_eave') and n != start:
                continue
            step = 0.35 if s.walk.get(n) == NET_Y else 1.0 + 3.0 * W.noise(n[0] // 5, 0, n[1] // 5, salt)
            ng = g + step
            if ng < cost.get(n, 1e9):
                cost[n] = ng
                came[n] = cur
                h = abs(n[0] - gx) + abs(n[1] - gz)
                heapq.heappush(open_, (ng + h * 0.9, ng, n))
    raise AssertionError('no walkway route from %s' % (start,))


def lay_walkway(s, path, start_y):
    """Two-wide railing-less boardwalk: ramps from the hut deck to the network height within the
    first cells (one block per step, a stair on each rise), fence posts down to the floor."""
    b = s.b
    ys = []
    y = start_y
    for i, c in enumerate(path):
        if c in s.walk:
            y = s.walk[c]
        elif i > 0:
            if y < NET_Y:
                y += 1
            elif y > NET_Y:
                y -= 1
        ys.append(y)
    for i, (c, y) in enumerate(zip(path, ys)):
        if c in s.walk and s.walk[c] == y:
            continue
        if c in s.walk and s.walk[c] != y:
            raise AssertionError('walkway height clash at %s' % (c,))
        nxt = path[i + 1] if i + 1 < len(path) else None
        prev = path[i - 1] if i > 0 else None
        rising = prev is not None and ys[i] > ys[i - 1]
        falling = nxt is not None and ys[i + 1] < y
        if rising:
            d = (c[0] - prev[0], c[1] - prev[1])
            face = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}[d]
            W.stair(b, (c[0], y, c[1]), 'minecraft:spruce_stairs', face)
        elif falling and nxt is not None:
            d = (c[0] - nxt[0], c[1] - nxt[1])
            face = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}[d]
            W.put(b, (c[0], y, c[1]), W.tex(PLANKS, c[0], y, c[1], 83))
        else:
            W.put(b, (c[0], y, c[1]), W.tex(PLANKS, c[0] // 2, y, c[1] // 3, 82))
        for yy in range(y + 1, y + 4):
            cur = b.get((c[0], yy, c[1]), (AIR,))[0]
            if cur == AIR or any(t in cur for t in FOLIAGE):
                W.put(b, (c[0], yy, c[1]), AIR)
        if (c[0] * 3 + c[1]) % 4 == 0:
            for yy in range(0, y):
                if (c[0], yy, c[1]) not in b:
                    W.put(b, (c[0], yy, c[1]), 'minecraft:spruce_fence')
        s.walk[c] = y
        if not s.blocked.get(c) or s.blocked.get(c) == 'walk':
            s.blocked[c] = 'walk' if y == NET_Y else 'ramp'
    # widen to two boards where the neighbour is free water (same height)
    for i, (c, y) in enumerate(zip(path, ys)):
        if i == 0 or i + 1 >= len(path):
            continue
        d = (path[i + 1][0] - path[i - 1][0], path[i + 1][1] - path[i - 1][1])
        side = (d[1] and 1 or 0, d[0] and 1 or 0)
        q = (c[0] + side[0], c[1] + side[1])
        if q in s.blocked or q in s.walk or ys[i - 1] != y or ys[i + 1] != y:
            continue
        if W.noise(q[0], 0, q[1], 84) < 0.75:
            W.put(b, (q[0], y, q[1]), W.tex(PLANKS, q[0] // 2, y, q[1] // 3, 82))
            for yy in range(y + 1, y + 3):
                if (q[0], yy, q[1]) not in b:
                    W.put(b, (q[0], yy, q[1]), AIR)
            s.walk[q] = y
            s.blocked[q] = 'walk'


# --- pens, landings, skiffs ----------------------------------------------------------------

def catgator_pen(s, x0, z0, w, d, gate_side='north'):
    """A fenced pen in the water: mud and root floor, posts lashed with fence rails (ruling
    C-18: the pen is built, the catgator is not)."""
    b = s.b
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + d):
            edge = x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1)
            W.put(b, (x, 0, z), 'minecraft:mud' if W.noise(x, 0, z, 85) < 0.7 else 'minecraft:muddy_mangrove_roots',
                  None if W.noise(x, 0, z, 85) < 0.7 else {'axis': 'y'})
            if edge:
                post = (x + z) % 3 == 0
                for y in range(1, 4):
                    if post:
                        W.log(b, (x, y, z), 'minecraft:mangrove_log')
                    elif y < 3:
                        W.put(b, (x, y, z), 'minecraft:spruce_fence')
            s.blocked[(x, z)] = 'pen'
    gx = x0 + w // 2
    gz = z0 if gate_side == 'north' else z0 + d - 1
    for y in (1, 2):
        W.put(b, (gx, y, gz), 'minecraft:spruce_fence_gate',
              {'facing': gate_side, 'open': 'false', 'powered': 'false', 'in_wall': 'false'})


def landing(s, wx, wz, out, salt):
    """A low landing at the water off a walkway cell: a post with a ladder down, boards at y 2,
    a mooring post and a moored skiff (Plan B's avatarbending:swamp_skiff, by id)."""
    b = s.b
    y = s.walk[(wx, wz)]
    dx, dz = DIRS[out]
    px, pz = wx + dx, wz + dz                    # ladder column, backed by the post beyond it
    bx, bz = wx + 2 * dx, wz + 2 * dz
    for yy in range(0, y + 2):
        W.log(b, (bx, yy, bz), 'minecraft:mangrove_log')
    back = {'east': 'west', 'west': 'east', 'south': 'north', 'north': 'south'}[out]
    for yy in range(2, y + 1):
        W.put(b, (px, yy, pz), 'minecraft:ladder', {'facing': back, 'waterlogged': 'false'})
    side = (dz, dx)
    for k in (1, 2):
        for w in (0, 1):
            q = (px + side[0] * k + dx * w, pz + side[1] * k + dz * w)
            W.put(b, (q[0], 1, q[1]), 'minecraft:spruce_planks')
            W.put(b, (q[0], 0, q[1]), 'minecraft:spruce_fence')
            for yy in (2, 3):
                if (q[0], yy, q[1]) not in b:
                    W.put(b, (q[0], yy, q[1]), AIR)
    W.put(b, (px, 1, pz), 'minecraft:spruce_planks')
    W.put(b, (px, 0, pz), 'minecraft:spruce_fence')
    mx, mz = px + side[0] * 3, pz + side[1] * 3
    W.put(b, (mx, 1, mz), 'minecraft:spruce_fence')
    W.put(b, (mx, 2, mz), 'minecraft:spruce_fence')
    W.put(b, (mx, 0, mz), 'minecraft:spruce_fence')
    sx, sz = px + dx * 2 + side[0] * 2, pz + dz * 2 + side[1] * 2
    yaw = {'east': 270.0, 'west': 90.0, 'south': 0.0, 'north': 180.0}[out] + 90.0
    s.entities.append(W.entity(sx + 0.5, 1.0, sz + 0.5, {
        'id': 'avatarbending:swamp_skiff', 'Type': 'mangrove',
        'Rotation': ('list', 'float', [('float', float(yaw % 360)), ('float', 0.0)])}))
    W.npc_point(s.npcs, px + side[0], 2, pz + side[1], 'skiff_poler', out)
    return (px, 2, pz)


def scatter_lily(s):
    b = s.b
    for x in range(2, 70):
        for z in range(2, 70):
            if (x, z) in s.blocked or (x, z) in s.walk:
                continue
            if W.noise(x, 9, z, 86) < 0.06:
                W.put(b, (x, 0, z), 'minecraft:muddy_mangrove_roots', {'axis': 'y'})
            elif W.noise(x, 10, z, 86) < 0.03:
                W.put(b, (x, 0, z), 'minecraft:mangrove_roots', {'waterlogged': 'false'})
                W.put(b, (x, 1, z), 'minecraft:mangrove_roots', {'waterlogged': 'false'})


# --- the village -------------------------------------------------------------------------------

HUTS = [  # label, cx, cz, r, deck_y, wall_h, trunk, loot, loft
    ('h0', 12, 11, 4.5, 6, 3, False, True, False),
    ('h1', 27, 8, 3.2, 8, 3, False, False, False),
    ('h2', 45, 10, 5.2, 5, 4, True, False, True),
    ('h3', 61, 13, 3.6, 7, 3, False, False, False),
    ('h4', 62, 29, 4.0, 9, 3, False, False, False),
    ('h5', 59, 47, 4.6, 6, 3, True, True, False),
    ('h6', 61, 62, 3.2, 8, 3, False, False, False),
    ('h7', 44, 61, 4.0, 7, 3, False, False, False),
    ('h8', 28, 63, 3.4, 9, 3, False, False, False),
    ('h9', 12, 58, 5.4, 5, 4, True, False, True),
    ('h10', 9, 42, 3.4, 8, 3, False, False, False),
    ('h11', 10, 26, 4.0, 6, 3, False, False, False),
    ('h12', 24, 21, 2.8, 10, 3, False, False, False),
    ('h13', 49, 24, 3.0, 9, 3, False, False, False),
    ('h14', 23, 49, 3.0, 7, 3, False, False, False),
]
TREES = [  # x, z, height, canopy, lean
    (3, 3, 22, 4.5, (0.05, 0.05)), (36, 3, 24, 5.0, (0.0, 0.05)), (68, 3, 21, 4.5, (-0.06, 0.04)),
    (68, 38, 23, 5.0, (-0.06, 0.0)), (36, 68, 22, 4.5, (0.0, -0.05)), (3, 34, 21, 4.5, (0.06, 0.0)),
    (21, 34, 25, 5.0, (0.0, 0.0)), (52, 36, 24, 5.0, (0.0, 0.0)), (37, 50, 23, 4.0, (0.0, 0.0)),
    (36, 21, 22, 4.0, (0.0, 0.0)), (68, 69, 20, 4.0, (-0.05, -0.05)), (3, 69, 20, 4.0, (0.05, -0.05)),
]


def door_toward(cx, cz):
    dx, dz = PLATFORM[0] - cx, PLATFORM[1] - cz
    if abs(dx) >= abs(dz):
        return 'east' if dx > 0 else 'west'
    return 'south' if dz > 0 else 'north'


def village():
    s = Swamp()
    central_platform(s)
    for i, (x, z, h, cr, lean) in enumerate(TREES):
        mangrove_tree(s, x, z, h, 200 + i * 7, cr, lean)
    for (label, cx, cz, r, dy, wh, trunk, loot, loft) in HUTS:
        hut(s, label, cx, cz, r, dy, wh, 300 + int(cx * 7 + cz), door_toward(cx, cz), trunk=trunk,
            loot=loot, loft=loft)
        if trunk:
            mangrove_tree(s, cx, cz, dy + wh + int(r) + 11, 400 + cx, r + 0.5, wobble=0.0)
    catgator_pen(s, 43, 41, 8, 6, 'north')
    catgator_pen(s, 26, 29, 6, 5, 'north')
    rim = [(x, z) for x, z in K.disc(PLATFORM[0], PLATFORM[1], PLATFORM[2])]
    order = sorted(s.doors, key=lambda d: math.hypot(d[0][0] - PLATFORM[0], d[0][2] - PLATFORM[1]))
    for (foot, label) in order:
        start = (foot[0], foot[2])
        path = route(s, start, rim, label, 87)
        lay_walkway(s, path, foot[1] - 1)
        s.paths[label] = path
    # landings with moored skiffs on the walkway network
    lands = []
    rimset = set(rim)
    cand = sorted((c for c in s.walk if s.walk[c] == NET_Y and c not in rimset),
                  key=lambda c: W.noise(c[0], 11, c[1], 88))
    for c in cand:
        if len(lands) >= 4:
            break
        if any(abs(c[0] - l[0]) + abs(c[1] - l[2]) < 14 for l in lands):
            continue
        for out, (dx, dz) in DIRS.items():
            clear = all((c[0] + dx * k + dz * j, c[1] + dz * k + dx * j) not in s.blocked and
                        (c[0] + dx * k + dz * j, c[1] + dz * k + dx * j) not in s.walk
                        for k in (1, 2, 3, 4) for j in (-1, 0, 1, 2, 3))
            inside = 3 <= c[0] + dx * 5 < 69 and 3 <= c[1] + dz * 5 < 69
            if clear and inside:
                lands.append(landing(s, c[0], c[1], out, 88))
                break
    scatter_lily(s)
    for (foot, label) in s.doors:
        if label in ('h0', 'h2', 'h5', 'h7', 'h9', 'h11', 'h13'):
            W.npc_point(s.npcs, foot[0], foot[1], foot[2], 'swamp_villager', 'north')
    W.npc_point(s.npcs, 47, 1, 40, 'swamp_villager', 'south')     # the pen keeper, wading
    return s, lands


def check(s, lands):
    b = s.b
    W.assert_absent(b, 'foggy_swamp_village', NO_ICE)
    assert not any(v[0] == 'minecraft:water' for v in b.values()), 'the swamp brings its own water'
    K.assert_ladders_backed(b, 'foggy_swamp_village')
    K.assert_hangers_supported(b, 'foggy_swamp_village')
    K.assert_npc_points(b, [p for p in s.npcs if p['role'] != 'skiff_poler' and p['y'] > 1], 'foggy_swamp_village')
    chests = K.chest_ids(b)
    assert len(chests) >= 2 and all(t == LOOT for _, t in chests), chests
    # every door reaches the central platform on foot (AM-19)
    cx, cz, r = PLATFORM
    goal = {(x, NET_Y + 1, z) for x, z in K.disc(cx, cz, r)}
    for (foot, label) in s.doors:
        reach = K.walk_graph_reach(b, [foot])
        assert reach & goal, 'hut %s: no walk from its door %s to the platform' % (label, foot)
    for l in lands:
        reach = K.walk_graph_reach(b, [l])
        assert reach & goal, 'landing %s does not reach the platform' % (l,)
    skiffs = sum(1 for e in s.entities if e['nbt'][1]['id'][1] == 'avatarbending:swamp_skiff')
    assert skiffs >= 2, skiffs
    assert VILLAGE_SIZE[0] <= 112 and VILLAGE_SIZE[2] <= 112
    print('foggy_swamp_village: %d huts, %d doors reach the platform, %d landings, %d skiffs, %d chests'
          % (len(HUTS), len(s.doors), len(lands), skiffs, len(chests)))


def main():
    s, lands = village()
    print('clipped %d foliage cells at the edge' % K.clip_foliage(s.b, VILLAGE_SIZE))
    W.auto_connect(s.b)
    check(s, lands)
    W.print_census(s.b, 'foggy_swamp_village', top=30)
    W.save(os.path.join(W.STRUCTURES, 'foggy_swamp_village.nbt'), s.b, VILLAGE_SIZE, s.entities)
    W.write_npc_points('foggy_swamp_village', s.npcs)
    return s


if __name__ == '__main__':
    main()
