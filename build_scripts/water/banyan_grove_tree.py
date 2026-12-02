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


TRUNK_H = 43
WOODS = [('minecraft:mangrove_wood', 4), ('minecraft:dark_oak_wood', 3), ('minecraft:mangrove_log', 1),
         ('minecraft:dark_oak_log', 1)]
LOGS = ('minecraft:mangrove_log', 'minecraft:dark_oak_log')


def smooth(a, b_, x):
    t = max(0.0, min(1.0, (x - a) / float(b_ - a)))
    return t * t * (3 - 2 * t)


def trunk_axis(y):
    """The trunk's centre wanders as it climbs: a slow corkscrew, nothing at the foot."""
    k = smooth(10, 30, y)
    return (C[0] + 1.7 * k * math.cos(y * 0.13), C[1] + 1.7 * k * math.sin(y * 0.13))


def trunk_r(y):
    return 3.2 + 5.2 * math.exp(-y / 12.0) + 1.3 * math.exp(-y / 2.0)


def bark(x, y, z):
    # patches of mangrove and dark oak in streaks that follow the twist, a few logs among the wood
    a = math.atan2(z - C[1], x - C[0])
    return W.tex(WOODS, int((a + y * 0.05) * 5), y // 5, 0, 501)


def wood(b, p, mat=None):
    cur = b.get(p)
    if cur and cur[0] != AIR and 'leaves' not in cur[0] and 'roots' not in cur[0]:
        return
    name = (mat or bark)(*p)
    props = None
    if name in LOGS:
        # logs show their rings where the axis points out: burls and bent knuckles, not one grain
        n = W.noise(p[0] // 2, p[1] // 2, p[2] // 2, 505)
        props = {'axis': 'y' if n < 0.55 else ('x' if n < 0.78 else 'z')}
    elif name.endswith('_wood'):
        props = {'axis': 'y'}
    b[p] = (name, props, None)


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
        blob(b, p[0], p[1], p[2], r0 + (r1 - r0) * t, mat)


def bez(p0, p1, p2, n):
    out = []
    for i in range(n + 1):
        t = i / float(n)
        out.append(tuple((1 - t) ** 2 * p0[k] + 2 * (1 - t) * t * p1[k] + t * t * p2[k] for k in range(3)))
    return out


def core(b):
    """ONE enormous gnarled trunk: ~19 blocks across at the foot, fluted and lobed, tapering as it
    twists up to the crown, with burls on its flank."""
    for y in range(0, TRUNK_H + 1):
        ox, oz = trunk_axis(y)
        r0 = trunk_r(y) if y < TRUNK_H - 2 else trunk_r(y) + 1.8 - 0.6 * (y - TRUNK_H + 2)
        R = int(r0 * 1.4) + 2
        for x in range(int(ox) - R, int(ox) + R + 1):
            for z in range(int(oz) - R, int(oz) + R + 1):
                a = math.atan2(z - oz, x - ox)
                rr = r0 * (1 + 0.13 * math.sin(3 * a + y * 0.12) + 0.07 * math.sin(7 * a - y * 0.2)
                           + 0.12 * (W.noise(int((a + math.pi) * 4), y // 4, 0, 506) - 0.5))
                if math.hypot(x - ox, z - oz) <= rr:
                    wood(b, (x, y, z))
    for k in range(11):                                   # burls and knuckles on the flank
        a = 2 * math.pi * (k + 0.7 * W.noise(k, 0, 0, 507)) / 11
        y = 3 + 30 * W.noise(k, 1, 0, 507)
        ox, oz = trunk_axis(y)
        rr = trunk_r(y) + 0.3
        blob(b, ox + rr * math.cos(a), y, oz + rr * math.sin(a), 1.5 + 1.6 * W.noise(k, 2, 0, 507),
             ry=1.6 + 1.2 * W.noise(k, 3, 0, 507))


def foot(b, x, z, r, salt):
    """A root's foot in the mud: a fan of mangrove roots, muddy at the water."""
    x, z = int(round(x)), int(round(z))
    for k in range(5):
        a = 2 * math.pi * k / 5 + W.noise(x, k, z, salt)
        for i in range(1, 4):
            px, pz = x + int(round((r + i) * math.cos(a))), z + int(round((r + i) * math.sin(a)))
            if i == 3 and W.noise(px, k, pz, salt + 1) < 0.5:
                continue
            b.setdefault((px, 0, pz), ('minecraft:muddy_mangrove_roots', {'axis': 'y'}, None))
            if i < 3:
                b.setdefault((px, 1, pz), ('minecraft:mangrove_roots', {'waterlogged': 'false'}, None))


def buttresses(b):
    """Fewer, thinner buttress roots: each LEAVES the trunk high up, leans out and arches down,
    its tip planted in the shallows. Returns the foot points."""
    cx, cz = C
    feet = []
    specs = []
    for k in range(7):                          # the big arches
        a = 2 * math.pi * (k + 0.35 * W.noise(k, 0, 0, 570)) / 7 + 0.4
        specs.append((a, 19 + 9 * W.noise(k, 1, 0, 570), 24 + 11 * W.noise(k, 2, 0, 570), 3.0, 1.15))
    for k in range(5):                          # low flying buttresses between them
        a = 2 * math.pi * (k + 0.5 + 0.3 * W.noise(k, 0, 1, 570)) / 5 + 0.9
        specs.append((a, 8 + 5 * W.noise(k, 1, 1, 570), 15 + 5 * W.noise(k, 2, 1, 570), 2.3, 1.0))
    for i, (a, y0, D, ra, rb) in enumerate(specs):
        if abs(math.sin(a - math.pi / 2)) < 0.28 and math.cos(a - math.pi / 2) > 0:
            a += 0.55                          # keep the south (entrance) between two roots
        ox, oz = trunk_axis(y0)
        rr = trunk_r(y0) - 1.5
        p0 = (ox + rr * math.cos(a), y0, oz + rr * math.sin(a))
        bend = 0.18 * math.sin(i * 1.7)
        pe = (cx + D * math.cos(a + bend), 0, cz + D * math.sin(a + bend))
        pc = (cx + D * 0.82 * math.cos(a + bend * 0.5), y0 + 5 + 4 * W.noise(i, 3, 0, 570),
              cz + D * 0.82 * math.sin(a + bend * 0.5))
        pts = bez(p0, pc, pe, int(D * 1.6))
        pri = ('minecraft:mangrove_wood', 'minecraft:dark_oak_wood')[i % 2]
        sec = ('minecraft:dark_oak_wood', 'minecraft:mangrove_wood')[i % 2]
        mat = (lambda pr, se, ii: (lambda px, py, pz: se if W.noise(px, py // 3, pz, 571 + ii) < 0.3 else pr))(pri, sec, i)
        n = len(pts) - 1
        for j, p in enumerate(pts):
            t = j / float(n)
            blob(b, p[0], p[1], p[2], max(rb, ra * (1 - t * 1.2)) + 1.0 * math.exp(-(1 - t) * 14), mat)
        feet.append(pe)
        foot(b, pe[0], pe[2], rb, 580 + i)
    return feet


def vault(b):
    """The upper half of the chamber, hollowed into a tall root vault inside the trunk, with
    root bridges across it and glowing knots in its walls."""
    cx, fy, cz, rx, ry, rz = CHAMBER
    top = 28
    for y in range(fy + int(ry) - 3, top + 1):
        ox, oz = trunk_axis(y)
        k = (y - 10) / float(top - 10)
        rv = 3.4 - 1.7 * max(0.0, k) ** 1.4
        if y > top - 2:
            rv *= 0.6
        for x in range(int(ox - rv) - 1, int(ox + rv) + 2):
            for z in range(int(oz - rv) - 1, int(oz + rv) + 2):
                if math.hypot(x - ox, z - oz) <= rv:
                    b[(x, y, z)] = (AIR, None, None)
    # root bridges across the vault, and light knots in its flanks
    for y, axis in ((16, 'x'), (22, 'z')):
        ox, oz = trunk_axis(y)
        for d in range(-5, 6):
            p = (int(round(ox)) + (d if axis == 'x' else 0), y, int(round(oz)) + (d if axis == 'z' else 0))
            cur = b.get(p)
            if cur is None or cur[0] == AIR:
                b[p] = ('minecraft:mangrove_wood', {'axis': axis}, None)
    for i, y in enumerate((14, 18, 20, 24, 26)):
        ox, oz = trunk_axis(y)
        a = 2.1 * i + 0.5
        px, pz = ox, oz
        for _ in range(8):
            px += math.cos(a)
            pz += math.sin(a)
            cur = b.get((int(round(px)), y, int(round(pz))))
            if cur is not None and cur[0] != AIR:
                b[(int(round(px)), y, int(round(pz)))] = ('minecraft:shroomlight', None, None)
                break
    bx, bz = int(round(trunk_axis(16)[0])), int(round(trunk_axis(16)[1]))
    for y in (15, 14):
        b[(bx, y, bz)] = ('minecraft:chain', {'axis': 'y', 'waterlogged': 'false'}, None)
    W.lantern(b, (bx, 13, bz), hanging=True)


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
                if not cur or not cur[0].endswith(('_wood', '_log')):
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
    for (x, z) in ((cx - 3, cz - 1), (cx + 3, cz - 1), (cx - 2, cz + 2), (cx + 2, cz + 2)):
        b[(x, 1, z)] = ('minecraft:green_carpet', None, None)


DOME_R = 42.0


def dome_top(px, pz):
    """The crown's upper surface: high over the trunk, rolling down to a drooping rim."""
    cx, cz = C
    d = math.hypot(px - cx, pz - cz) / DOME_R
    d += 0.07 * (W.noise(px // 5, 4, pz // 5, 539) - 0.5)
    return 47.0 - 31.0 * max(d, 0.0) ** 2.1 + 3.5 * W.noise(px // 4, 2, pz // 4, 539) - 1.5, d


def limbs(b, salt=510):
    """Great limbs leave the top of the trunk and arch out under the dome, drooping with it; a few
    thin roots drop from their far ends. Returns the pad points and the drop points."""
    cx, cz = C
    pads, drops = [], []
    n = 7
    for k in range(n):
        a = 2 * math.pi * (k + 0.4 * W.noise(k, 0, 0, salt)) / n
        length = 30 + 11 * W.noise(k, 1, 0, salt)
        pts = []
        for i in range(0, 9):
            t = i / 8.0
            r = 3 + length * t
            bend = 0.3 * math.sin(t * 3.2 + k)
            x, z = cx + r * math.cos(a + bend), cz + r * math.sin(a + bend)
            y = dome_top(int(x), int(z))[0] - 4.5 - 1.5 * t
            pts.append((x, min(y, TRUNK_H - 1 - 2 * t), z))
        for i in range(len(pts) - 1):
            r0 = 2.3 - 1.3 * i / 8.0
            tube(b, pts[i], pts[i + 1], r0, r0 - 0.16)
        for i in range(2, len(pts)):
            pads.append((pts[i][0], pts[i][1] + 2.5, pts[i][2], 3.5 + 2.5 * W.noise(k, i, 1, salt + 1)))
        for i in (5, 7):                       # thin roots dropped from the far reaches
            if W.noise(k, i, 5, salt) < 0.35:
                continue
            p = pts[i]
            drops.append((p[0], p[1], p[2], 0.5 + 0.4 * W.noise(k, i, 6, salt)))
    return pads, drops


def prop_roots(b, drops):
    """A thin root from a limb down into the water, leaning outward, with a mud foot."""
    for (x, y, z, r) in drops:
        x, z = int(round(x)), int(round(z))
        if abs(x - C[0]) < 8 and z > C[1]:
            continue
        top = int(y)
        out = math.atan2(z - C[1], x - C[0])
        lean = 0.1 + 0.1 * W.noise(x, 0, z, 521)
        ex, ez = x + math.cos(out) * lean * top, z + math.sin(out) * lean * top
        mat = (lambda px, py, pz: 'minecraft:dark_oak_wood' if W.noise(px, py // 5, pz, 523) < 0.4
               else 'minecraft:mangrove_wood')
        for yy in range(0, top + 1):
            t = yy / float(max(top, 1))
            px0, pz0 = ex + (x - ex) * t, ez + (z - ez) * t
            rr = r * (1.2 - 0.3 * t) + 0.9 * math.exp(-yy / 2.0)
            for px, pz in K.disc(px0, pz0, rr):
                wood(b, (px, yy, pz), mat)
        foot(b, ex, ez, r, 520)


def canopy(b, pads):
    """The crown: a thin dome of leaves, high over the trunk and drooping at the rim, riddled with
    gaps; hanging curtains of leaf at the rim; leaf clumps riding on the limbs below."""
    sx, sy, sz = BANYAN_SIZE
    cx, cz = C
    for px in range(sx):
        for pz in range(sz):
            top, d = dome_top(px, pz)
            if d > 1.0:
                continue
            top = int(round(min(top, sy - 1)))
            thick = 3 if d < 0.75 else 2
            hole = d > 0.12 and W.noise(px // 3, 5, pz // 3, 560) < 0.30 + 0.25 * d
            big = W.noise(px // 7, 6, pz // 7, 561) < 0.34 and d > 0.25
            for py in range(top - thick + 1, top + 1):
                if (px, py, pz) in b:
                    continue
                if hole or big:
                    if W.noise(px, py, pz, 562) > 0.12:
                        continue
                W.leaves(b, (px, py, pz), W.tex(LEAVES, px // 2, py, pz // 2, 532))
            if d > 0.5 and not hole and W.noise(px, 7, pz, 563) < 0.13 + 0.12 * d:
                ln = 2 + int(4 * W.noise(px, 8, pz, 563) * (0.6 + d))
                for py in range(top - thick - ln + 1, top - thick + 1):
                    if (px, py, pz) not in b and py > 2:
                        W.leaves(b, (px, py, pz), W.tex(LEAVES, px, py, pz, 534))
    for i, (x, y, z, r) in enumerate(pads):                # clumps on the limbs, skipping the middle
        if math.hypot(x - cx, z - cz) < 12 or W.noise(i, 0, 0, 564) < 0.6:
            continue
        for px in range(int(x - r) - 1, int(x + r) + 2):
            for pz in range(int(z - r) - 1, int(z + r) + 2):
                dd = math.hypot(px - x, pz - z) / (r + 0.8 * (W.noise(px, i, pz, 531) - 0.5))
                if dd > 1.0:
                    continue
                hgt = 2.0 * math.sqrt(1 - dd * dd)
                for py in range(int(round(y - hgt * 0.5)), int(round(y + hgt)) + 1):
                    if 0 <= py < sy and (px, py, pz) not in b and W.noise(px, py, pz, 565) > 0.2:
                        W.leaves(b, (px, py, pz), W.tex(LEAVES, px // 2, py, pz // 2, 532 + i % 3))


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
    """The swamp floor under the tree: mud and mossy root mats, with shallow pools between the
    roots (a water pocket is ringed by mud and never within 6 blocks of the template edge)."""
    cx, cz = C
    for x in range(BANYAN_SIZE[0]):
        for z in range(BANYAN_SIZE[2]):
            d = math.hypot(x - cx, z - cz)
            if d > 40 or (x, 0, z) in b:
                continue
            n = W.noise(x // 2, 0, z // 2, 550)
            lane = abs(x - cx) <= 4 and z > cz
            pool = 13 < d < 33 and not lane and W.noise(x // 3, 3, z // 3, 553) < 0.40
            if pool:
                W.water(b, (x, 0, z))
                if W.noise(x, 4, z, 554) < 0.06:
                    b[(x, 1, z)] = ('minecraft:lily_pad', None, None)
                elif W.noise(x, 5, z, 554) < 0.07:
                    b[(x, 1, z)] = ('minecraft:mangrove_roots', {'waterlogged': 'true'}, None)
            elif d < 18 or n < 0.62 - d / 80.0:
                p = W.tex([('minecraft:mud', 5), ('minecraft:moss_block', 3), ('minecraft:rooted_dirt', 1),
                           ('minecraft:muddy_mangrove_roots', 2)], x // 2, 0, z // 2, 551)
                b[(x, 0, z)] = (p, {'axis': 'y'} if p.endswith('roots') else None, None)
                if W.noise(x, 1, z, 552) < 0.10 and (x, 1, z) not in b and p != 'minecraft:muddy_mangrove_roots':
                    b[(x, 1, z)] = ('minecraft:moss_carpet', None, None)


def banyan():
    b, entities, npcs = {}, [], []
    core(b)
    feet = buttresses(b)
    pads, drops = limbs(b)
    prop_roots(b, drops)
    chamber(b)
    vault(b)
    canopy(b, pads)
    strands = aerial_roots(b)
    ground(b)
    sx, sy, sz = BANYAN_SIZE
    for p in [p for p in b if not (0 <= p[0] < sx and 0 <= p[1] < sy and 0 <= p[2] < sz)]:
        del b[p]
    W.npc_point(npcs, ELDER_SEAT[0] + 1, 1, ELDER_SEAT[2] + 1, 'swamp_elder', 'south')
    W.npc_point(npcs, CHAMBER[0], 1, CHAMBER[2] + 12, 'swamp_villager', 'north')
    return b, entities, npcs, strands, len(drops) + len(feet), len(pads)


def check(b, strands, drops, npcs=()):
    K.assert_npc_points(b, list(npcs), 'banyan_grove_tree')
    W.assert_absent(b, 'banyan_grove_tree', NO_ICE)
    seats = [p for p, v in b.items() if v[0] == 'avatarbending:swamp_elder_seat']
    assert seats == [ELDER_SEAT], seats
    K.assert_hangers_supported(b, 'banyan_grove_tree')
    assert strands >= 200, 'aerial roots: %d' % strands
    assert 10 <= drops <= 30, 'buttress and prop roots: %d' % drops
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
