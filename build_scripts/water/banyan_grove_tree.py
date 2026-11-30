"""The banyan-grove tree at the heart of the Foggy Swamp (water spec section 3; AM-24).

Canon: the banyan-grove tree is the source of Huu's enlightenment and the symbol of the swamp as
one organism -- "a very large custom tree with a hollow root chamber and hanging aerial roots.
Meditating at it is the hook for Plantbending, and the Foggy Swamp elder is the NPC who teaches
it" (ruling P-3 / D10: the elder is the swamp_elder_seat block in the root chamber).

Block translation (96 x 60 x 96): not a lollipop but a grove that is one tree -- a core of many
fused trunks flaring into buttresses at the foot; great limbs reaching out 30-40 blocks; prop roots
dropped from the limbs and thickened into secondary trunks all round; a layered canopy of leaf
pads at several heights; hundreds of aerial roots hanging from limbs and pads, some reaching the
water. Inside the fused base, the hollow root chamber: moss floor, glowing shroomlight knots in
the walls, a lantern on a root, and the elder's seat facing the arched entrance. No ice anywhere.

Placement: WORLD_SURFACE_WG with beard_thin, y 0 is the swamp surface under the tree.

    python build_scripts/water/banyan_grove_tree.py     # writes banyan_grove_tree.nbt
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W
import village_kit as K

BANYAN_SIZE = (96, 52, 96)
NO_ICE = ('ice', 'snow')
C = (48, 48)
CHAMBER = (48, 1, 49, 7.5, 12.0, 7.5)        # centre x, floor y, z, rx, ry, rz
ELDER_SEAT = (48, 1, 44)
ENTRANCE = 'south'
AIR = K.AIR
STRAND = 'minecraft:dark_oak_fence'
FENCE_ALONE = {'north': 'false', 'south': 'false', 'east': 'false', 'west': 'false', 'waterlogged': 'false'}
BARK = [('minecraft:spruce_wood', 3), ('minecraft:dark_oak_wood', 1)]
PROP_BARKS = ('minecraft:mangrove_wood', 'minecraft:dark_oak_wood', 'minecraft:spruce_wood',
              'minecraft:stripped_dark_oak_wood', 'minecraft:jungle_wood')
LEAVES = [('minecraft:jungle_leaves', 5), ('minecraft:mangrove_leaves', 3), ('minecraft:azalea_leaves', 1)]


def bark(x, y, z):
    # vertical streaks, not speckle: fused trunks show as ribs of darker bark
    a = math.atan2(z - C[1], x - C[0])
    return W.tex(BARK, int(a * 9), y // 7, 0, 501)


def wood(b, p, mat=None):
    cur = b.get(p)
    if cur and cur[0] != AIR and 'leaves' not in cur[0] and 'roots' not in cur[0]:
        return
    b[p] = ((mat or bark)(*p), {'axis': 'y'}, None)


def blob(b, cx, cy, cz, r, mat=None, ry=None):
    ry = r if ry is None else ry
    for x in range(int(cx - r) - 1, int(cx + r) + 2):
        for z in range(int(cz - r) - 1, int(cz + r) + 2):
            for y in range(int(cy - ry) - 1, int(cy + ry) + 2):
                if ((x - cx) / r) ** 2 + ((z - cz) / r) ** 2 + ((y - cy) / max(ry, 0.5)) ** 2 <= 1.0:
                    if 0 <= y:
                        wood(b, (x, y, z), mat)


def tube(b, p0, p1, r0, r1, mat=None):
    n = int(math.dist(p0, p1) * 2) + 1
    for i in range(n + 1):
        t = i / float(n)
        p = [p0[k] + (p1[k] - p0[k]) * t for k in range(3)]
        blob(b, p[0], p[1], p[2], r0 + (r1 - r0) * t)


def core(b):
    """The fused-trunk core: nine trunks from a ring of flared feet lean in and fuse into one
    column, which opens into the crown at y ~ 34."""
    cx, cz = C
    feet = []
    for k in range(9):
        a = 2 * math.pi * k / 9 + math.pi / 2 + math.pi / 9     # the south (entrance) falls between two feet
        rr = 9.5 + 2.5 * W.noise(k, 0, 0, 502)
        fx, fz = cx + rr * math.cos(a), cz + rr * math.sin(a)
        r = 2.4 + 1.0 * W.noise(k, 1, 0, 502)
        mid = (cx + 4.5 * math.cos(a + 0.25), 13 + 3 * W.noise(k, 2, 0, 502), cz + 4.5 * math.sin(a + 0.25))
        top = (cx + 2.5 * math.cos(a + 0.5), 26, cz + 2.5 * math.sin(a + 0.5))
        tube(b, (fx, 0, fz), mid, r + 1.4, r)
        tube(b, mid, top, r, r * 0.8)
        feet.append((fx, fz, r, a))
        # buttress flare: a fin from the foot outward along the ground
        for i in range(5):
            t = i / 4.0
            blob(b, fx + (3 + 3 * t) * math.cos(a), 1.5 * (1 - t), fz + (3 + 3 * t) * math.sin(a),
                 1.6 * (1 - t) + 0.6, ry=2.5 * (1 - t) + 0.6)
    tube(b, (cx, 10, cz), (cx, 27, cz), 6.5, 5.5)
    blob(b, cx, 28, cz, 6.5, ry=3.5)
    return feet


def chamber(b):
    """Carve the hollow root chamber, its entrance arch to the south and two root windows."""
    cx, fy, cz, rx, ry, rz = CHAMBER
    for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
        for z in range(int(cz - rz) - 1, int(cz + rz) + 2):
            for y in range(fy, fy + int(ry) + 1):
                if ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2 + ((y - fy) / ry) ** 2 <= 1.0:
                    b[(x, y, z)] = (AIR, None, None)
            if ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2 <= 1.0:
                b[(x, 0, z)] = ('minecraft:moss_block', None, None)
                if W.noise(x, 0, z, 503) < 0.45:
                    b[(x, 1, z)] = ('minecraft:moss_carpet', None, None)
    # entrance: an arched passage south through the fused trunks
    for z in range(int(cz + rz) - 1, int(cz + rz) + 12):
        for x in range(cx - 2, cx + 3):
            h = 5 if abs(x - cx) < 2 else 4
            for y in range(1, h + 1):
                if b.get((x, y, z), (AIR,))[0] != AIR or (x, y, z) not in b:
                    b[(x, y, z)] = (AIR, None, None)
            b[(x, 0, z)] = ('minecraft:moss_block', None, None) if (x, 0, z) in b else ('minecraft:rooted_dirt', None, None)
    # root windows east and west, light shafts
    for side in (-1, 1):
        for x in range(int(cx + side * (rx - 1)), int(cx + side * (rx + 8)), side):
            for y in (4, 5):
                for z in (cz - 1, cz, cz + 1):
                    b[(x, y, z)] = (AIR, None, None)
    # root lattice: the chamber wall is opened into diagonal slits of see-through mangrove roots,
    # so light comes in between the fused roots -- a chamber of roots, not a cave
    for x in range(int(cx - rx) - 5, int(cx + rx) + 6):
        for z in range(int(cz - rz) - 5, int(cz + rz) + 6):
            e = math.hypot((x - cx) / rx, (z - cz) / rz)
            if not (0.95 < e < 2.2):
                continue
            a = int((math.atan2(z - cz, x - cx) + math.pi) * 14 / math.pi)
            for y in range(2, fy + int(ry * 0.85)):
                cur = b.get((x, y, z))
                if not cur or not cur[0].endswith('_wood'):
                    continue
                if (a + y // 2) % 4 == 0 or (a - y // 2) % 4 == 0:
                    b[(x, y, z)] = ('minecraft:mangrove_roots', {'waterlogged': 'false'}, None)
    for x in range(int(cx - rx), int(cx + rx) + 1):
        for z in range(int(cz - rz), int(cz + rz) + 1):
            e = math.hypot((x - cx) / rx, (z - cz) / rz)
            if 0.7 < e < 0.95 and W.noise(x, 7, z, 504) < 0.3 and b.get((x, 1, z), (AIR,))[0] in (AIR, 'minecraft:moss_carpet'):
                b[(x, 1, z)] = ('minecraft:glow_lichen', {'down': 'true', 'up': 'false', 'north': 'false',
                                                          'south': 'false', 'east': 'false', 'west': 'false',
                                                          'waterlogged': 'false'}, None)
    # the seat, the light
    W.facing(b, ELDER_SEAT, 'avatarbending:swamp_elder_seat', 'south')
    b[(ELDER_SEAT[0], 0, ELDER_SEAT[2])] = ('minecraft:rooted_dirt', None, None)
    for (x, y, z) in ((cx - 5, 3, cz - 2), (cx + 5, 3, cz - 2), (cx - 3, 5, cz - 5), (cx + 3, 5, cz - 5),
                      (cx - 5, 3, cz + 3), (cx + 5, 3, cz + 3), (cx - 4, 8, cz), (cx + 4, 8, cz),
                      (cx - 2, 10, cz - 3), (cx + 2, 10, cz + 2)):
        # a glowing knot set into the wall: walk outward until the wall
        dx = -1 if x < cx else 1
        px = x
        while b.get((px, y, z), (AIR,))[0] == AIR and abs(px - cx) < 12:
            px += dx
        b[(px, y, z)] = ('minecraft:shroomlight', None, None)
    top = fy + int(ry)
    while b.get((cx, top, cz), (AIR,))[0] == AIR:
        top += 1
    for y in range(top - 2, top):
        b[(cx, y, cz)] = ('minecraft:chain', {'axis': 'y', 'waterlogged': 'false'}, None)
    W.lantern(b, (cx, top - 3, cz), hanging=True)
    for (x, z) in ((cx - 3, cz - 1), (cx + 3, cz - 1), (cx - 2, cz + 2), (cx + 2, cz + 2)):
        b[(x, 1, z)] = ('minecraft:green_carpet', None, None)


def limbs(b, salt=510):
    """Great limbs out of the crown, each with prop roots dropped to the ground along it and a
    leaf pad at its end; returns the pads and the drop points."""
    cx, cz = C
    pads, drops = [], []
    n = 9
    for k in range(n):
        a = 2 * math.pi * (k + 0.4 * W.noise(k, 0, 0, salt)) / n
        length = 30 + 10 * W.noise(k, 1, 0, salt)
        y0 = 23 + 5 * W.noise(k, 2, 0, salt)
        rise = 3 + 5 * W.noise(k, 3, 0, salt)
        pts = []
        for i in range(0, 7):
            t = i / 6.0
            r = 4 + length * t
            y = y0 + rise * math.sin(t * math.pi * 0.8) - 2 * t
            bend = 0.25 * math.sin(t * 3 + k)
            pts.append((cx + r * math.cos(a + bend), y, cz + r * math.sin(a + bend)))
        for i in range(len(pts) - 1):
            r0 = 2.6 - 1.7 * i / 6.0
            tube(b, pts[i], pts[i + 1], r0, r0 - 0.28)
        for i in range(1, len(pts)):
            pads.append((pts[i][0], pts[i][1] + 2.5 + 3 * W.noise(k, i, 0, salt + 1), pts[i][2],
                         4.0 + 3.5 * W.noise(k, i, 1, salt + 1) + (2 if i == len(pts) - 1 else 0)))
        # side branches
        for i in (2, 4):
            sa = a + (0.9 if (k + i) % 2 else -0.9)
            p0 = pts[i]
            sl = 8 + 6 * W.noise(k, i, 2, salt)
            p1 = (p0[0] + sl * math.cos(sa), p0[1] + 3 + 3 * W.noise(k, i, 3, salt), p0[2] + sl * math.sin(sa))
            tube(b, p0, p1, 1.3, 0.7)
            pads.append((p1[0], p1[1] + 2, p1[2], 4.0 + 2.5 * W.noise(k, i, 4, salt)))
        # prop roots: from two or three points along the limb, straight down, thickening
        for i in (3, 5):
            if W.noise(k, i, 5, salt) < 0.3:
                continue
            p = pts[i]
            drops.append((p[0], p[1], p[2], 0.6 + 0.7 * W.noise(k, i, 6, salt)))
    # a second, lower tier of shorter limbs for the layered look
    for k in range(7):
        a = 2 * math.pi * (k + 0.5) / 7 + 0.2
        p0 = (cx + 5 * math.cos(a), 16 + 3 * W.noise(k, 0, 1, salt), cz + 5 * math.sin(a))
        L = 14 + 8 * W.noise(k, 1, 1, salt)
        p1 = (cx + (5 + L) * math.cos(a), p0[1] + 4, cz + (5 + L) * math.sin(a))
        tube(b, p0, p1, 1.8, 0.9)
        pads.append((p1[0], p1[1] + 1.5, p1[2], 4.5 + 2 * W.noise(k, 2, 1, salt)))
        if k % 2 == 0:
            drops.append((p1[0] - 2 * math.cos(a), p1[1], p1[2] - 2 * math.sin(a), 0.7))
    for k in range(6):                         # the high central crown over the core
        a = 2 * math.pi * k / 6 + 0.3
        rr = 6 + 8 * W.noise(k, 0, 2, salt)
        pads.append((cx + rr * math.cos(a), 33 + 5 * W.noise(k, 1, 2, salt), cz + rr * math.sin(a),
                     7 + 2 * W.noise(k, 2, 2, salt)))
    return pads, drops


def prop_roots(b, drops):
    """Each drop point becomes a secondary trunk: a column to the ground with a flared foot of
    mangrove roots in mud."""
    for (x, y, z, r) in drops:
        x, z = int(round(x)), int(round(z))
        if abs(x - C[0]) < 6 and z > C[1]:
            continue                                  # keep the way to the chamber open
        top = int(y)
        # each prop root is its own trunk: tapered, leaning outward as it drops, its own bark
        out = math.atan2(z - C[1], x - C[0])
        lean = 0.06 + 0.1 * W.noise(x, 0, z, 521)
        bx = x + math.cos(out) * lean * top
        bz = z + math.sin(out) * lean * top
        primary = PROP_BARKS[int(W.noise(x, 1, z, 522) * len(PROP_BARKS))]
        streak = PROP_BARKS[int(W.noise(x, 2, z, 522) * len(PROP_BARKS))]
        mat = (lambda pr, st: (lambda px, py, pz: st if W.noise(px, py // 5, pz, 523) < 0.25 else pr))(primary, streak)
        for yy in range(0, top + 1):
            t = yy / float(max(top, 1))
            px0 = bx + (x - bx) * t
            pz0 = bz + (z - bz) * t
            rr = r * (1.25 - 0.55 * t) + 1.4 * math.exp(-yy / 2.0)
            for px, pz in K.disc(px0, pz0, rr):
                wood(b, (px, yy, pz), mat)
        x, z = int(round(bx)), int(round(bz))
        for k in range(5):
            a = 2 * math.pi * k / 5 + W.noise(x, k, z, 520)
            for i in range(1, 4):
                px, pz = x + int(round((r + i) * math.cos(a))), z + int(round((r + i) * math.sin(a)))
                b.setdefault((px, 0, pz), ('minecraft:muddy_mangrove_roots', {'axis': 'y'}, None))
                if i < 3:
                    b.setdefault((px, 1, pz), ('minecraft:mangrove_roots', {'waterlogged': 'false'}, None))


def canopy(b, pads):
    """Leaf pads: flattened, overlapping, at many heights -- the layered crown."""
    puffs = []
    for i, (x, y, z, r) in enumerate(pads):
        puffs.append((x, y + 1, z, r))
        for j in range(3):                     # bumps: smaller puffs riding on each pad
            a = 2 * math.pi * W.noise(i, j, 0, 537)
            d = r * 0.55
            puffs.append((x + d * math.cos(a), y + 2 + 2 * W.noise(i, j, 1, 537), z + d * math.sin(a), r * 0.6))
    for i, (x, y, z, r) in enumerate(puffs):
        th = 2.4 + 1.4 * W.noise(i, 0, 0, 530)
        for px in range(int(x - r) - 1, int(x + r) + 2):
            for pz in range(int(z - r) - 1, int(z + r) + 2):
                d = math.hypot(px - x, pz - z) / (r + 0.8 * (W.noise(px, i, pz, 531) - 0.5))
                if d > 1.0:
                    continue
                hgt = th * math.sqrt(1 - d * d)
                for py in range(int(round(y - hgt * 0.6)), int(round(y + hgt)) + 1):
                    if 0 <= py < BANYAN_SIZE[1] and (px, py, pz) not in b:
                        W.leaves(b, (px, py, pz), W.tex(LEAVES, px // 2, py, pz // 2, 532 + i % 3))
    # the upper crown: a domed, irregular surface over every column that has canopy, rising by
    # several blocks toward the middle, with a few emergent masses standing higher still
    cx, cz = C
    tops = {}
    for (px, py, pz), v in b.items():
        if v[0].endswith('leaves') and py > tops.get((px, pz), -1):
            tops[(px, pz)] = py
    emergent = []
    for k in range(6):
        a = 2 * math.pi * (k + W.noise(k, 0, 0, 538)) / 6
        rr = 8 + 22 * W.noise(k, 1, 0, 538)
        emergent.append((cx + rr * math.cos(a), cz + rr * math.sin(a), 4 + 3 * W.noise(k, 2, 0, 538),
                         4 + 3 * W.noise(k, 3, 0, 538)))
    for (px, pz), top in tops.items():
        d = math.hypot(px - cx, pz - cz) / 46.0
        if d > 1.0:
            continue
        h = 33 + 13 * max(0.0, 1 - d * d) + 3 * W.noise(px // 5, 2, pz // 5, 539) + 1.5 * W.noise(px // 2, 3, pz // 2, 539)
        for ex, ez, er, eh in emergent:
            g = math.hypot(px - ex, pz - ez) / er
            if g < 1.0:
                h += eh * (1 - g * g)
        h = min(int(round(h)), BANYAN_SIZE[1] - 1)
        for py in range(max(top + 1, h - 4), h + 1):
            if (px, py, pz) not in b:
                W.leaves(b, (px, py, pz), W.tex(LEAVES, px // 2, py, pz // 2, 535))


def aerial_roots(b, salt=540):
    """Hundreds of aerial roots: from the underside of limbs and pads, thin strands of mangrove
    roots of every length, ending in hanging roots; one in eight reaches the ground."""
    sx, sy, sz = BANYAN_SIZE
    strands = 0
    undersides = {}
    for (x, y, z), v in b.items():
        if v[0].endswith(('leaves', '_wood')) and y > 8:
            k = (x, z)
            if k not in undersides or y < undersides[k]:
                undersides[k] = y
    for (x, z), y in sorted(undersides.items()):
        roll = W.noise(x, 0, z, salt)
        if roll > 0.15:
            continue
        if (x, y - 1, z) in b:
            continue
        if math.hypot(x - CHAMBER[0], z - CHAMBER[2]) < 9 or abs(x - C[0]) <= 3 and z > C[1]:
            continue
        reach_ground = W.noise(x, 1, z, salt) < 0.025
        kind = W.noise(x, 2, z, salt)
        if kind < 0.8:
            length = 2 + int(kind / 0.8 * 6)
        else:
            length = 8 + int((kind - 0.8) / 0.2 * min(12, y - 10))
        if reach_ground:
            length = y - 1
        top = y - 1
        bottom = max(1, top - length + 1)
        ok = True
        for py in range(bottom, top + 1):
            if (x, py, z) in b:
                ok = False
                break
        if not ok:
            continue
        # thin strands: fence-post "strings" (4 px wide) for the long ones; short ones are a knot
        # of mangrove roots and a tuft of hanging roots
        thin = length >= 5
        for py in range(bottom + (0 if reach_ground else 1), top + 1):
            if thin:
                b[(x, py, z)] = (STRAND, FENCE_ALONE, None)
            else:
                b[(x, py, z)] = ('minecraft:mangrove_roots', {'waterlogged': 'false'}, None)
        if reach_ground:
            b[(x, 0, z)] = ('minecraft:muddy_mangrove_roots', {'axis': 'y'}, None)
        elif thin:
            b[(x, bottom, z)] = (STRAND, FENCE_ALONE, None)
        else:
            b[(x, bottom, z)] = ('minecraft:hanging_roots', {'waterlogged': 'false'}, None)
        strands += 1
    return strands


def ground(b):
    """The swamp floor under the tree: mud, moss and root mats, thinning outward."""
    cx, cz = C
    for x in range(BANYAN_SIZE[0]):
        for z in range(BANYAN_SIZE[2]):
            d = math.hypot(x - cx, z - cz)
            if d > 40 or (x, 0, z) in b:
                continue
            n = W.noise(x // 2, 0, z // 2, 550)
            if d < 18 or n < 0.55 - d / 80.0:
                b[(x, 0, z)] = (W.tex([('minecraft:moss_block', 3), ('minecraft:mud', 2),
                                       ('minecraft:rooted_dirt', 1)], x // 2, 0, z // 2, 551), None, None)
                if W.noise(x, 1, z, 552) < 0.08 and (x, 1, z) not in b:
                    b[(x, 1, z)] = ('minecraft:moss_carpet', None, None)


def banyan():
    b, entities, npcs = {}, [], []
    core(b)
    pads, drops = limbs(b)
    prop_roots(b, drops)
    chamber(b)
    canopy(b, pads)
    strands = aerial_roots(b)
    ground(b)
    sx, sy, sz = BANYAN_SIZE
    for p in [p for p in b if not (0 <= p[0] < sx and 0 <= p[1] < sy and 0 <= p[2] < sz)]:
        del b[p]
    W.npc_point(npcs, ELDER_SEAT[0] + 1, 1, ELDER_SEAT[2] + 1, 'swamp_elder', 'south')
    W.npc_point(npcs, CHAMBER[0], 1, CHAMBER[2] + 12, 'swamp_villager', 'north')
    return b, entities, npcs, strands, len(drops), len(pads)


def check(b, strands, drops, npcs=()):
    K.assert_npc_points(b, list(npcs), 'banyan_grove_tree')
    W.assert_absent(b, 'banyan_grove_tree', NO_ICE)
    seats = [p for p, v in b.items() if v[0] == 'avatarbending:swamp_elder_seat']
    assert seats == [ELDER_SEAT], seats
    K.assert_hangers_supported(b, 'banyan_grove_tree')
    assert strands >= 200, 'aerial roots: %d' % strands
    assert drops >= 12, 'prop-root trunks: %d' % drops
    # the seat is reachable on foot from outside the entrance, and it faces the way in
    outside = (CHAMBER[0], 1, int(CHAMBER[2] + CHAMBER[5]) + 10)      # the mouth of the entrance
    reach = K.walk_graph_reach(b, [outside])
    front = (ELDER_SEAT[0], 1, ELDER_SEAT[2] + 1)
    assert front in reach, 'the elder cannot be reached from the entrance'
    assert BANYAN_SIZE[0] <= 112 and BANYAN_SIZE[2] <= 112


def main():
    b, entities, npcs, strands, drops, pads = banyan()
    check(b, strands, drops, npcs)
    print('banyan_grove_tree: %d aerial roots, %d prop-root trunks, %d leaf pads' % (strands, drops, pads))
    W.print_census(b, 'banyan_grove_tree', top=20)
    W.save(os.path.join(W.STRUCTURES, 'banyan_grove_tree.nbt'), b, BANYAN_SIZE, entities)
    W.write_npc_points('banyan_grove_tree', npcs)


if __name__ == '__main__':
    main()
