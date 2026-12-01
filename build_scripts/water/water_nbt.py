"""NBT authoring library for the Water Tribes structures (Phase 2, Plan C).

Ruling P-12: water structure tooling lives under build_scripts/water/ with its own writer so it
cannot collide with Plan 1E's build_scripts/nbt_writer.py.

A build is a dict {(x, y, z): (block_id, props_or_None, block_entity_or_None)}. Only listed
cells are written; unlisted cells keep whatever the world had (terrain, or the swamp's own
water). Coordinates are template-local and must lie inside the declared size.

    python build_scripts/water/test_water_nbt.py     # self-test of this module
"""

import collections
import gzip
import io
import os
import struct

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
STRUCTURES = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending',
                          'structures', 'water')
PIECES = os.path.join(STRUCTURES, 'pieces')

DATA_VERSION = 3465  # Minecraft 1.20.1

TAG_END, TAG_BYTE, TAG_SHORT, TAG_INT, TAG_LONG = 0, 1, 2, 3, 4
TAG_FLOAT, TAG_DOUBLE, TAG_STRING, TAG_LIST, TAG_COMPOUND = 5, 6, 8, 9, 10
TYPE_IDS = {'byte': TAG_BYTE, 'short': TAG_SHORT, 'int': TAG_INT, 'long': TAG_LONG,
            'float': TAG_FLOAT, 'double': TAG_DOUBLE, 'string': TAG_STRING,
            'list': TAG_LIST, 'compound': TAG_COMPOUND}


# --- writer ---------------------------------------------------------------------------------

def _payload(out, value):
    kind = value[0]
    if kind == 'byte':
        out.write(struct.pack('>b', value[1]))
    elif kind == 'short':
        out.write(struct.pack('>h', value[1]))
    elif kind == 'int':
        out.write(struct.pack('>i', value[1]))
    elif kind == 'long':
        out.write(struct.pack('>q', value[1]))
    elif kind == 'float':
        out.write(struct.pack('>f', value[1]))
    elif kind == 'double':
        out.write(struct.pack('>d', value[1]))
    elif kind == 'string':
        data = value[1].encode('utf-8')
        out.write(struct.pack('>H', len(data)))
        out.write(data)
    elif kind == 'list':
        elem, items = value[1], value[2]
        out.write(struct.pack('>b', TYPE_IDS[elem] if items else TAG_END))
        out.write(struct.pack('>i', len(items)))
        for item in items:
            _payload(out, item)
    elif kind == 'compound':
        for name, child in value[1].items():
            out.write(struct.pack('>b', TYPE_IDS[child[0]]))
            raw = name.encode('utf-8')
            out.write(struct.pack('>H', len(raw)))
            out.write(raw)
            _payload(out, child)
        out.write(struct.pack('>b', TAG_END))
    else:
        raise ValueError('unknown tag kind ' + kind)


def write_nbt(path, root):
    """Gzipped unnamed root compound; mtime=0 so unchanged builds do not dirty git."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    buf = io.BytesIO()
    buf.write(struct.pack('>b', TAG_COMPOUND))
    buf.write(struct.pack('>H', 0))
    _payload(buf, root)
    with open(path, 'wb') as raw:
        with gzip.GzipFile(filename='', mode='wb', fileobj=raw, mtime=0) as fh:
            fh.write(buf.getvalue())


def _wrap(v):
    """Block-entity / entity NBT convenience: plain str -> string tag, int -> int tag."""
    if isinstance(v, tuple):
        return v
    if isinstance(v, bool):
        return ('byte', 1 if v else 0)
    if isinstance(v, int):
        return ('int', v)
    if isinstance(v, float):
        return ('float', v)
    if isinstance(v, str):
        return ('string', v)
    raise TypeError(repr(v))


def build_template(blocks, size, entities=None):
    """blocks: {(x,y,z): (name, props, be)}; size: (sx, sy, sz), declared explicitly so the
    Java GameTests can assert it. Every coordinate must lie inside [0, size)."""
    sx, sy, sz = size
    for (x, y, z) in blocks:
        if not (0 <= x < sx and 0 <= y < sy and 0 <= z < sz):
            raise ValueError('block %s outside declared size %s' % ((x, y, z), size))
    palette, index, tags = [], {}, []
    for pos in sorted(blocks, key=lambda p: (p[1], p[2], p[0])):
        name, props, be = blocks[pos]
        key = (name, tuple(sorted((props or {}).items())))
        if key not in index:
            index[key] = len(palette)
            entry = {'Name': ('string', name)}
            if props:
                entry['Properties'] = ('compound', {k: ('string', str(v)) for k, v in props.items()})
            palette.append(('compound', entry))
        tag = {'pos': ('list', 'int', [('int', c) for c in pos]), 'state': ('int', index[key])}
        if be:
            tag['nbt'] = ('compound', {k: _wrap(v) for k, v in be.items()})
        tags.append(('compound', tag))
    return ('compound', {
        'DataVersion': ('int', DATA_VERSION),
        'size': ('list', 'int', [('int', c) for c in size]),
        'palette': ('list', 'compound', palette),
        'blocks': ('list', 'compound', tags),
        'entities': ('list', 'compound', [('compound', e) for e in (entities or [])]),
    })


def save(path, blocks, size, entities=None):
    write_nbt(path, build_template(blocks, size, entities))
    print('wrote %s  size=%s  cells=%d  entities=%d' % (os.path.relpath(path, ROOT), size,
                                                        len(blocks), len(entities or [])))


# --- reader (for self-tests and census) -----------------------------------------------------

class _R:
    def __init__(self, b):
        self.b, self.i = b, 0

    def take(self, fmt):
        v = struct.unpack_from(fmt, self.b, self.i)[0]
        self.i += struct.calcsize(fmt)
        return v

    def s(self):
        n = self.take('>H')
        v = self.b[self.i:self.i + n].decode('utf-8')
        self.i += n
        return v

    def payload(self, t):
        if t == TAG_BYTE: return self.take('>b')
        if t == TAG_SHORT: return self.take('>h')
        if t == TAG_INT: return self.take('>i')
        if t == TAG_LONG: return self.take('>q')
        if t == TAG_FLOAT: return self.take('>f')
        if t == TAG_DOUBLE: return self.take('>d')
        if t == TAG_STRING: return self.s()
        if t == TAG_LIST:
            et = self.take('>b')
            n = self.take('>i')
            return [self.payload(et) for _ in range(n)]
        if t == TAG_COMPOUND:
            out = {}
            while True:
                ct = self.take('>b')
                if ct == TAG_END:
                    return out
                name = self.s()
                out[name] = self.payload(ct)
        raise ValueError('tag %d' % t)


def read_template(path):
    raw = gzip.open(path, 'rb').read()
    r = _R(raw)
    assert r.take('>b') == TAG_COMPOUND
    r.s()
    return r.payload(TAG_COMPOUND)


def census(blocks):
    return collections.Counter(v[0] for v in blocks.values())


# --- geometry helpers -----------------------------------------------------------------------

def noise(x, y, z, salt=0):
    """Deterministic 0..1 hash. No RNG anywhere: a re-run must write identical bytes."""
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def tex(palette, x, y, z, salt=0):
    total = sum(w for _, w in palette)
    roll = noise(x, y, z, salt) * total
    for block, weight in palette:
        roll -= weight
        if roll < 0:
            return block
    return palette[-1][0]


def put(b, pos, name, props=None, be=None):
    b[tuple(pos)] = (name, props, be)


def fill(b, x0, y0, z0, x1, y1, z1, name, props=None):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                b[(x, y, z)] = (name, props, None)


def fill_tex(b, x0, y0, z0, x1, y1, z1, palette, salt=0):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                b[(x, y, z)] = (tex(palette, x, y, z, salt), None, None)


def hollow(b, x0, y0, z0, x1, y1, z1):
    """Explicit air inside a room, so terrain the beard left behind is cleared."""
    fill(b, x0, y0, z0, x1, y1, z1, 'minecraft:air')


def stair(b, pos, name, facing, half='bottom', shape='straight'):
    b[tuple(pos)] = (name, {'facing': facing, 'half': half, 'shape': shape,
                            'waterlogged': 'false'}, None)


def slab(b, pos, name, kind='bottom'):
    b[tuple(pos)] = (name, {'type': kind, 'waterlogged': 'false'}, None)


def facing(b, pos, name, direction, extra=None):
    props = {'facing': direction}
    props.update(extra or {})
    b[tuple(pos)] = (name, props, None)


def bone(b, pos, axis='y'):
    b[tuple(pos)] = ('minecraft:bone_block', {'axis': axis}, None)


def leaves(b, pos, name):
    """Structure leaves must be persistent or they decay with no log within six blocks."""
    b[tuple(pos)] = (name, {'persistent': 'true', 'distance': '7', 'waterlogged': 'false'}, None)


def log(b, pos, name, axis='y'):
    b[tuple(pos)] = (name, {'axis': axis}, None)


def light(b, pos, level=15):
    b[tuple(pos)] = ('minecraft:light', {'level': str(level), 'waterlogged': 'false'}, None)


def water(b, pos):
    b[tuple(pos)] = ('minecraft:water', {'level': '0'}, None)


def chest(b, pos, direction, loot):
    b[tuple(pos)] = ('minecraft:chest', {'facing': direction, 'type': 'single',
                                         'waterlogged': 'false'},
                     {'id': 'minecraft:chest', 'LootTable': loot})


def lantern(b, pos, hanging=False, soul=False):
    name = 'minecraft:soul_lantern' if soul else 'minecraft:lantern'
    b[tuple(pos)] = (name, {'hanging': 'true' if hanging else 'false', 'waterlogged': 'false'}, None)


def blit(dst, src, dx, dy, dz):
    """Copy a sub-build into a larger one at an offset (used to compose the city from pieces)."""
    for (x, y, z), v in src.items():
        dst[(x + dx, y + dy, z + dz)] = v


def shift_entities(entities, dx, dy, dz):
    """Entities of a blitted piece, moved by the same offset (pos, blockPos and Tile*)."""
    out = []
    for e in entities:
        pos = [('double', v[1] + d) for v, d in zip(e['pos'][2], (dx, dy, dz))]
        bpos = [('int', v[1] + d) for v, d in zip(e['blockPos'][2], (dx, dy, dz))]
        nbt = dict(e['nbt'][1])
        for key, d in (('TileX', dx), ('TileY', dy), ('TileZ', dz)):
            if key in nbt:
                nbt[key] = ('int', nbt[key][1] + d)
        out.append({'pos': ('list', 'double', pos), 'blockPos': ('list', 'int', bpos),
                    'nbt': ('compound', nbt)})
    return out


# --- connection-state pass -------------------------------------------------------------------
# Structure placement writes states exactly as stored: a fence with no north/south/east/west
# set renders as a lone post. This pass computes the connections from the neighbours.

_CONNECTORS = ('_fence', 'iron_bars', '_pane')
_SOLID_HINTS = ('planks', '_log', '_wood', 'stone', 'bricks', 'packed_ice', 'blue_ice',
                'concrete', 'wool', 'terracotta', 'mud', 'snow_block', 'bone_block', 'blackstone',
                'quartz', 'deepslate', 'sandstone', 'obsidian', 'basalt')


def _connectable(name):
    return any(t in name for t in _CONNECTORS) and 'gate' not in name


def _solid(name):
    return any(t in name for t in _SOLID_HINTS) and not any(
        t in name for t in ('_slab', '_stairs', '_wall', '_fence', 'button', 'carpet'))


def auto_connect(b):
    sides = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0)}
    for pos, (name, props, be) in list(b.items()):
        if not _connectable(name):
            continue
        new = dict(props or {})
        family = 'fence' if '_fence' in name else name
        for side, (dx, dy, dz) in sides.items():
            n = b.get((pos[0] + dx, pos[1] + dy, pos[2] + dz))
            ok = False
            if n:
                nn = n[0]
                ok = (family == 'fence' and ('_fence' in nn)) or nn == name or _solid(nn)
            new[side] = 'true' if ok else 'false'
        new.setdefault('waterlogged', 'false')
        b[pos] = (name, new, be)


# --- water containment -----------------------------------------------------------------------
# A structure generates on land, not in the ocean: every water cell must be held by the template
# itself. An UNLISTED neighbour is whatever terrain is there (possibly air), so it never counts.

_NOT_TIGHT_EXACT = ('minecraft:air', 'minecraft:cave_air', 'minecraft:void_air', 'minecraft:light',
                    'minecraft:snow')
_NOT_TIGHT = ('_slab', '_stairs', '_wall', '_fence', 'iron_bars', '_pane',
              'carpet', 'button', 'torch', 'lantern', 'door', 'gate', 'sign', 'banner', 'chain',
              'ladder', 'candle', 'grass', 'fern', 'flower', 'bush', 'lily', 'vine', 'rail', 'pressure_plate',
              'cobweb', 'frame', 'head', 'skull', 'bed', 'campfire', 'cauldron', 'bars', 'lever',
              'sapling', 'roots', 'azalea', 'dripleaf', 'moss_carpet', 'kelp', 'seagrass',
              'pickle', 'mushroom', 'tripwire', 'pot', 'rod', 'lectern', 'chest', 'barrel',
              )


_FULL_EXCEPTIONS = ('minecraft:grass_block', 'minecraft:bedrock', 'minecraft:snow_block',
                    'minecraft:podzol', 'minecraft:mycelium')


def is_water_cell(entry):
    name, props, _ = entry
    if name == 'minecraft:water':
        return True
    return bool(props) and props.get('waterlogged') == 'true'


def _tight(entry):
    """A listed block that stops water crossing the face between it and a water cell."""
    name = entry[0]
    if name == 'minecraft:water':
        return True
    if is_water_cell(entry):
        return True
    if name in _NOT_TIGHT_EXACT:
        return False
    if name in _FULL_EXCEPTIONS or name.endswith('sea_lantern') or name == 'avatarbending:canal_lock_gate' or name.endswith('_block') and 'avatarbending:' not in name:
        return True
    if name.startswith('avatarbending:') and any(t in name for t in ('block', 'stone', 'bone')):
        return True
    return not any(t in name for t in _NOT_TIGHT)


def seal_cell(b, pos, block, props=None, below=True):
    """Close the open horizontal neighbours (and the floor) of one water cell with `block`:
    an unlisted or non-tight neighbour becomes `block`; water and tight blocks stay."""
    x, y, z = pos
    nbrs = [(1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1)] + ([(0, -1, 0)] if below else [])
    for dx, dy, dz in nbrs:
        q = (x + dx, y + dy, z + dz)
        n = b.get(q)
        if n is None or not _tight(n):
            b[q] = (block, props, None)


def water_violations(b, size):
    """List of (pos, reason) for every water cell the template does not hold itself."""
    sx, sy, sz = size
    bad = []
    for pos, entry in b.items():
        if not is_water_cell(entry):
            continue
        x, y, z = pos
        if x in (0, sx - 1) or z in (0, sz - 1) or y == 0:
            bad.append((pos, 'on the template boundary'))
            continue
        below = b.get((x, y - 1, z))
        if (entry[1] or {}).get('level', '0') != '0' and below is not None and is_water_cell(below):
            continue     # flowing water over water only falls on: a fall column needs no walls
        for d, (dx, dy, dz) in zip(('west', 'east', 'north', 'south', 'below'),
                                   ((-1, 0, 0), (1, 0, 0), (0, 0, -1), (0, 0, 1), (0, -1, 0))):
            n = b.get((x + dx, y + dy, z + dz))
            if n is None:
                bad.append((pos, 'unlisted cell %s' % d))
            elif not _tight(n):
                bad.append((pos, 'leaky %s neighbour %s' % (d, n[0])))
    return bad


def assert_water_contained(b, size, label):
    bad = water_violations(b, size)
    if bad:
        cells = {p for p, _ in bad}
        raise AssertionError('%s: %d water cells leak (%d findings), e.g. %s'
                             % (label, len(cells), len(bad), bad[:4]))


# --- safety checks ---------------------------------------------------------------------------
# Vanilla ice and snow layers melt when the block light at them exceeds 11 (IceBlock /
# SnowLayerBlock randomTick). Every emitter at Manhattan distance d contributes at most L - d,
# so the check demands L - d <= 10 (one level of margin) for every ice/snow-layer cell.

EMITTERS = {'minecraft:lantern': 15, 'minecraft:sea_lantern': 15, 'minecraft:glowstone': 15,
            'minecraft:shroomlight': 15, 'minecraft:campfire': 15, 'minecraft:torch': 14,
            'minecraft:wall_torch': 14, 'minecraft:jack_o_lantern': 15,
            'minecraft:soul_lantern': 10, 'minecraft:soul_campfire': 10,
            'avatarbending:chi_path_node': 10, 'avatarbending:training_target': 7}
MELTABLE = ('minecraft:ice', 'minecraft:snow')


def _emission(name, props):
    if name == 'minecraft:light':
        return int((props or {}).get('level', '15'))
    if name == 'minecraft:campfire' and (props or {}).get('lit') == 'false':
        return 0
    return EMITTERS.get(name, 0)


def assert_no_melting(b, label):
    emitters = [(p, _emission(v[0], v[1])) for p, v in b.items() if _emission(v[0], v[1]) > 0]
    bad = []
    for p, v in b.items():
        if v[0] not in MELTABLE:
            continue
        for e, level in emitters:
            d = abs(p[0] - e[0]) + abs(p[1] - e[1]) + abs(p[2] - e[2])
            if level - d > 10:
                bad.append((p, v[0], e, level))
                break
    if bad:
        raise AssertionError('%s: %d ice/snow cells would melt, e.g. %s' % (label, len(bad), bad[:5]))


def assert_absent(b, label, substrings):
    found = sorted({v[0] for v in b.values() if any(s in v[0] for s in substrings)})
    if found:
        raise AssertionError('%s must contain none of %s, found %s' % (label, substrings, found))


def assert_at_least(b, label, block, n):
    count = sum(1 for v in b.values() if v[0] == block)
    if count < n:
        raise AssertionError('%s: expected >= %d %s, found %d' % (label, n, block, count))


def print_census(b, label, top=25):
    c = census(b)
    total = sum(c.values())
    print('census %s: %d cells, %d distinct' % (label, total, len(c)))
    for name, n in c.most_common(top):
        print('  %7d %6.2f%%  %s' % (n, 100.0 * n / total, name))


# --- entities --------------------------------------------------------------------------------

def entity(x, y, z, nbt, block_pos=None):
    """A template entity at block-centre (x+0.5, y, z+0.5); nbt values go through _wrap."""
    bx, by, bz = block_pos or (int(x), int(y), int(z))
    return {
        'pos': ('list', 'double', [('double', float(x)), ('double', float(y)), ('double', float(z))]),
        'blockPos': ('list', 'int', [('int', bx), ('int', by), ('int', bz)]),
        'nbt': ('compound', {k: _wrap(v) for k, v in nbt.items()}),
    }


FRAME_FACING = {'down': 0, 'up': 1, 'north': 2, 'south': 3, 'west': 4, 'east': 5}


def item_frame(x, y, z, direction, item_id, tag=None):
    """An item frame hanging in cell (x,y,z), its back against the neighbour opposite `direction`."""
    item = {'id': ('string', item_id), 'Count': ('byte', 1)}
    if tag:
        item['tag'] = tag
    return entity(x + 0.5, y + 0.5, z + 0.5, {
        'id': 'minecraft:item_frame', 'Facing': ('byte', FRAME_FACING[direction]),
        'TileX': x, 'TileY': y, 'TileZ': z, 'Item': ('compound', item), 'Fixed': True,
    }, (x, y, z))


def armor_stand(x, y, z, yaw, armor):
    """armor: [feet, legs, chest, head] item compounds or None."""
    items = []
    for it in armor:
        items.append(('compound', it if it else {}))
    return entity(x + 0.5, y, z + 0.5, {
        'id': 'minecraft:armor_stand', 'ArmorItems': ('list', 'compound', items),
        'Rotation': ('list', 'float', [('float', float(yaw)), ('float', 0.0)]),
        'ShowArms': True, 'Invulnerable': False,
    }, (x, y, z))


def dyed(item_id, color):
    return {'id': ('string', item_id), 'Count': ('byte', 1),
            'tag': ('compound', {'display': ('compound', {'color': ('int', color)})})}


# --- block-light estimate --------------------------------------------------------------------
# Vanilla water freezes and snow settles only where block light < 10 (Biome.shouldFreeze /
# shouldSnow, verified in the 1.20.1 jar). The Spirit Oasis and the canals must never freeze,
# so their scripts light them and this estimate proves it before the GameTest does it for real.

def _opaque(name):
    return _solid(name) or name.endswith(('grass_block', 'dirt', 'podzol', 'moss_block', 'clay',
                                          '_log', '_wood', 'sand', 'gravel', '_slab', '_stairs'))


def light_map(b, size):
    import heapq
    sx, sy, sz = size
    best = {}
    heap = []
    for p, v in b.items():
        level = _emission(v[0], v[1])
        if level > 0:
            best[p] = level
            heapq.heappush(heap, (-level, p))
    while heap:
        neg, p = heapq.heappop(heap)
        level = -neg
        if best.get(p, 0) > level:
            continue
        for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            q = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
            if not (0 <= q[0] < sx and 0 <= q[1] < sy and 0 <= q[2] < sz):
                continue
            v = b.get(q)
            name = v[0] if v else 'minecraft:air'
            if _opaque(name):
                continue
            nl = level - 1   # water and leaves have light opacity 1: still one level per step

            if nl > best.get(q, 0):
                best[q] = nl
                heapq.heappush(heap, (-nl, q))
    return best


def assert_surfaces_lit(b, size, x0, z0, x1, z1, label, minimum=11, water_only=False):
    """Every column's top cell (water) or the air above it (anything else) must be lit to
    `minimum` -- one above vanilla's threshold of 10, as margin for the estimate."""
    lit = light_map(b, size)
    tops = {}
    for (px, y, pz), v in b.items():
        if x0 <= px <= x1 and z0 <= pz <= z1 and v[0] not in ('minecraft:air', 'minecraft:light'):
            if y > tops.get((px, pz), -1):
                tops[(px, pz)] = y
    dark = []
    for (x, z), top in sorted(tops.items()):
        name = b[(x, top, z)][0]
        if water_only and name != 'minecraft:water':
            continue
        probe = (x, top, z) if name == 'minecraft:water' else (x, top + 1, z)
        if lit.get(probe, 0) < minimum:
            dark.append((probe, name, lit.get(probe, 0)))
    if dark:
        raise AssertionError('%s: %d surfaces below block light %d, e.g. %s'
                             % (label, len(dark), minimum, dark[:6]))


# --- Plan B ids named before Plan B is on dev (AM-11) ----------------------------------------
# Templates may already place these: an unknown block id reads as air in game. The render export
# and the census treat them as known-pending, never as failures. When Plan B merges into dev and
# registers them, nothing here needs to change (the set only documents what is still pending).

PLAN_B_PENDING = frozenset({
    'avatarbending:spirit_oasis_spring',
    'avatarbending:ice_dodging_start',
    'avatarbending:ice_dodging_finish',
})


def pending_plan_b(b):
    """The Plan B ids a build places, sorted (for the census print and the render notes)."""
    return sorted({v[0] for v in b.values() if v[0] in PLAN_B_PENDING})


# --- NPC spawn points (AM-26) ----------------------------------------------------------------
# Nothing is placed in the world for NPCs (P-3). Each settlement script records named spawn
# points in template-local coordinates; the NPC lane reads them from npc_points.json.

NPC_POINTS_JSON = os.path.join(ROOT, 'docs', 'superpowers', 'sdd', 'water-world', 'npc_points.json')
NPC_FACINGS = ('north', 'south', 'east', 'west')


def npc_point(points, x, y, z, role, facing):
    """Append one spawn point (template-local block position, the NPC's role, the way it faces)."""
    if facing not in NPC_FACINGS:
        raise ValueError('facing must be one of %s, got %r' % (NPC_FACINGS, facing))
    if not role or not isinstance(role, str):
        raise ValueError('role must be a non-empty string')
    points.append({'x': int(x), 'y': int(y), 'z': int(z), 'role': role, 'facing': facing})
    return points


def write_npc_points(structure_name, points, path=None):
    """Merge `points` into npc_points.json under `structure_name`, replacing that structure's old
    entry and keeping every other structure's. Keys are sorted so re-runs write identical bytes."""
    import json
    path = path or NPC_POINTS_JSON
    data = {}
    if os.path.exists(path):
        with open(path, encoding='utf-8') as fh:
            data = json.load(fh)
    data[structure_name] = sorted(points, key=lambda p: (p['role'], p['x'], p['y'], p['z']))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(data, fh, indent=2, sort_keys=True)
        fh.write('\n')
    print('npc points: %s -> %d entries in %s' % (structure_name, len(points),
                                                   os.path.relpath(path, ROOT)))
