"""NBT authoring library for the Earth Kingdom structure scripts (Plan 3C).

Minecraft structure templates have no text format -- they are gzipped NBT -- so every Earth
Kingdom structure is described as Python and compiled to .nbt. This is earth's own copy of the
pattern proven in the Hogwarts Magic mod's build_scripts/generate_biome_structures.py (Phase
ruling P-17: build_scripts/nbt_writer.py belongs to Plan 1E and is never imported from here).

A build is a dict  (x, y, z) -> (block_id, props_dict_or_None, block_entity_dict_or_None).
Only listed positions are written; anything unlisted keeps whatever the terrain already had, so
"air" must be placed explicitly wherever a build needs a hollow. Coordinates are
structure-local, all >= 0.

Jigsaw-placed templates are placed with StructurePlaceSettings.setKnownShape(true)
(SinglePoolElement.getSettings, verified with javap against 1.20.1), which means Minecraft does
NOT recompute wall / fence / pane connections after placement. resolve_connections() below
authors them, and write_structure() always runs it.
"""

import gzip
import io
import os
import struct

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
STRUCTURES = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending',
                          'structures', 'earth')
REVIEW = os.path.join(ROOT, 'build', 'earth_review')

# --- minimal NBT writer -------------------------------------------------------------------
# Values are tagged tuples: ('int', v) ('string', s) ('list', elem_type, [values]) ('compound', {})

TAG_END, TAG_BYTE, TAG_SHORT, TAG_INT = 0, 1, 2, 3
TAG_FLOAT, TAG_DOUBLE, TAG_STRING, TAG_LIST, TAG_COMPOUND = 5, 6, 8, 9, 10

TYPE_IDS = {'byte': TAG_BYTE, 'short': TAG_SHORT, 'int': TAG_INT,
            'float': TAG_FLOAT, 'double': TAG_DOUBLE,
            'string': TAG_STRING, 'list': TAG_LIST, 'compound': TAG_COMPOUND}


def _write_payload(out, value):
    kind = value[0]
    if kind == 'byte':
        out.write(struct.pack('>b', value[1]))
    elif kind == 'short':
        out.write(struct.pack('>h', value[1]))
    elif kind == 'int':
        out.write(struct.pack('>i', value[1]))
    elif kind == 'float':
        out.write(struct.pack('>f', value[1]))
    elif kind == 'double':
        out.write(struct.pack('>d', value[1]))
    elif kind == 'string':
        data = value[1].encode('utf-8')
        out.write(struct.pack('>H', len(data)))
        out.write(data)
    elif kind == 'list':
        elem_kind, items = value[1], value[2]
        out.write(struct.pack('>b', TYPE_IDS[elem_kind] if items else TAG_END))
        out.write(struct.pack('>i', len(items)))
        for item in items:
            _write_payload(out, item)
    elif kind == 'compound':
        for name, child in value[1].items():
            out.write(struct.pack('>b', TYPE_IDS[child[0]]))
            raw = name.encode('utf-8')
            out.write(struct.pack('>H', len(raw)))
            out.write(raw)
            _write_payload(out, child)
        out.write(struct.pack('>b', TAG_END))
    else:
        raise ValueError('unknown tag kind ' + kind)


def write_nbt(path, root):
    """Gzipped, unnamed root compound. mtime=0 so an unchanged build does not dirty git."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    buf = io.BytesIO()
    buf.write(struct.pack('>b', TAG_COMPOUND))
    buf.write(struct.pack('>H', 0))
    _write_payload(buf, root)
    with open(path, 'wb') as raw:
        with gzip.GzipFile(filename='', mode='wb', fileobj=raw, mtime=0) as fh:
            fh.write(buf.getvalue())


DATA_VERSION = 3465  # Minecraft 1.20.1


def build_template(blocks, entities=None):
    """blocks -> structure NBT root. Refuses negative coordinates instead of writing garbage."""
    if not blocks:
        raise ValueError('empty build')
    for pos in blocks:
        if min(pos) < 0:
            raise ValueError('negative coordinate %s -- shift the build' % (pos,))
    size = [max(p[i] for p in blocks) + 1 for i in range(3)]

    palette, palette_index, block_tags = [], {}, []
    for pos in sorted(blocks):
        name, props, be = blocks[pos]
        key = (name, tuple(sorted((props or {}).items())))
        if key not in palette_index:
            palette_index[key] = len(palette)
            entry = {'Name': ('string', name)}
            if props:
                entry['Properties'] = ('compound', {k: ('string', v) for k, v in props.items()})
            palette.append(('compound', entry))
        tag = {'pos': ('list', 'int', [('int', c) for c in pos]),
               'state': ('int', palette_index[key])}
        if be:
            tag['nbt'] = ('compound', {k: (v if isinstance(v, tuple) else ('string', v))
                                       for k, v in be.items()})
        block_tags.append(('compound', tag))

    return ('compound', {
        'DataVersion': ('int', DATA_VERSION),
        'size': ('list', 'int', [('int', c) for c in size]),
        'palette': ('list', 'compound', palette),
        'blocks': ('list', 'compound', block_tags),
        'entities': ('list', 'compound', [('compound', e) for e in (entities or [])]),
    })


def entity(x, y, z, entity_id, tags=None):
    """One baked-in entity; x/y/z structure-local and may be fractional."""
    nbt = {'id': ('string', entity_id),
           'Pos': ('list', 'double', [('double', x), ('double', y), ('double', z)])}
    nbt.update(tags or {})
    return {'pos': ('list', 'double', [('double', x), ('double', y), ('double', z)]),
            'blockPos': ('list', 'int', [('int', int(x)), ('int', int(y)), ('int', int(z))]),
            'nbt': ('compound', nbt)}


# --- geometry helpers ------------------------------------------------------------------------

def noise(x, y, z, salt=0):
    """Deterministic 0..1 hash. Structures must be identical every run, so no RNG anywhere."""
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def tex(palette, x, y, z, salt=0):
    """Pick from [(block, weight), ...] by position hash, so a wall reads as textured."""
    total = sum(w for _, w in palette)
    roll = noise(x, y, z, salt) * total
    for block, weight in palette:
        roll -= weight
        if roll < 0:
            return block
    return palette[-1][0]


def put(b, pos, name, props=None, be=None):
    b[pos] = (name, props, be)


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


def air(b, x0, y0, z0, x1, y1, z1):
    fill(b, x0, y0, z0, x1, y1, z1, 'minecraft:air')


def stair(b, pos, name, facing, half='bottom', shape='straight'):
    """facing = the side the tall back of the step is on (the direction you walk UP toward)."""
    b[pos] = (name, {'facing': facing, 'half': half, 'shape': shape, 'waterlogged': 'false'}, None)


def slab(b, pos, name, kind='bottom'):
    b[pos] = (name, {'type': kind, 'waterlogged': 'false'}, None)


def chest(b, pos, facing, loot):
    b[pos] = ('minecraft:chest', {'facing': facing, 'type': 'single', 'waterlogged': 'false'},
              {'id': 'minecraft:chest', 'LootTable': loot})


def lantern(b, pos, hanging=False):
    b[pos] = ('minecraft:lantern', {'hanging': 'true' if hanging else 'false',
                                    'waterlogged': 'false'}, None)


def chain(b, x, y0, y1, z):
    for y in range(min(y0, y1), max(y0, y1) + 1):
        b[(x, y, z)] = ('minecraft:chain', {'axis': 'y', 'waterlogged': 'false'}, None)


def rail(b, pos, shape):
    b[pos] = ('minecraft:rail', {'shape': shape, 'waterlogged': 'false'}, None)


def door(b, x, y, z, facing, name='minecraft:spruce_door', hinge='left'):
    """A closed two-high door; facing = the direction a player walking IN looks."""
    base = {'facing': facing, 'hinge': hinge, 'open': 'false', 'powered': 'false'}
    b[(x, y, z)] = (name, dict(base, half='lower'), None)
    b[(x, y + 1, z)] = (name, dict(base, half='upper'), None)


STEP = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}
OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def bed(b, x, y, z, facing, color='green'):
    """Foot at (x,y,z), head one step toward `facing`."""
    dx, dz = STEP[facing]
    name = 'minecraft:%s_bed' % color
    b[(x, y, z)] = (name, {'facing': facing, 'part': 'foot', 'occupied': 'false'}, None)
    b[(x + dx, y, z + dz)] = (name, {'facing': facing, 'part': 'head', 'occupied': 'false'}, None)


def jigsaw(b, pos, orientation, name, target, pool, final_state):
    """A jigsaw connector. Keys verified against JigsawBlockEntity's 1.20.1 constants."""
    b[pos] = ('minecraft:jigsaw', {'orientation': orientation},
              {'id': 'minecraft:jigsaw', 'name': name, 'target': target, 'pool': pool,
               'joint': 'aligned', 'final_state': final_state})


def emblem(b, cx, cy, cz, plane, radius, ring, hole):
    """The Earth Kingdom emblem (earth spec 4): a square inscribed with a circle around a much
    smaller square -- like a Chinese coin or the Pai Sho 'Rock' tile. Drawn on a vertical
    plane: plane='x' spans x and y at fixed z=cz; plane='z' spans z and y at fixed x=cx.
    radius 3 -> 7x7, radius 4 -> 9x9. `ring` draws the outer square and the circle, `hole`
    the small centre square."""
    for u in range(-radius, radius + 1):
        for v in range(-radius, radius + 1):
            d = (u * u + v * v) ** 0.5
            cheb = max(abs(u), abs(v))
            if cheb == radius or abs(d - (radius - 1)) < 0.5:
                block = ring
            elif cheb <= (1 if radius >= 4 else 0):
                block = hole
            else:
                continue
            pos = (cx + u, cy + v, cz) if plane == 'x' else (cx, cy + v, cz + u)
            b[pos] = (block, None, None)


# --- connections (knownShape=true means Minecraft will not do this for us) --------------------

CONNECTABLE_SUFFIX = ('_wall', '_fence', '_pane')
NOT_SOLID = ('air', 'lantern', 'chain', 'rail', 'door', 'torch', 'carpet', 'slab', 'stairs',
             'trapdoor', 'ladder', 'lichen', 'cluster', 'bud', 'flower_pot', 'potted_', 'bed',
             'button', 'water', 'wheat', 'carrots', 'potatoes', 'banner', 'sign', 'jigsaw',
             'pressure_plate', 'minecraft:grass', 'fern', 'dandelion', 'poppy', 'azalea',
             )


def _connectable(name):
    return name.endswith(CONNECTABLE_SUFFIX) or name == 'minecraft:iron_bars'


def _solid(name):
    if name in ('minecraft:grass_block', 'minecraft:dirt_path'):
        return True
    return not any(k in name for k in NOT_SOLID)


def resolve_connections(b):
    for pos, (name, props, be) in list(b.items()):
        if not _connectable(name):
            continue
        x, y, z = pos
        links = {}
        for side, (dx, dz) in STEP.items():
            n = b.get((x + dx, y, z + dz))
            links[side] = n is not None and (_connectable(n[0]) or _solid(n[0]))
        if name.endswith('_wall'):
            straight = (links['north'] and links['south'] and not links['east'] and not links['west']) \
                or (links['east'] and links['west'] and not links['north'] and not links['south'])
            above = b.get((x, y + 1, z))
            p = {s: ('low' if links[s] else 'none') for s in STEP}
            p['up'] = 'false' if straight and not (above and _connectable(above[0])) else 'true'
            p['waterlogged'] = 'false'
        else:
            p = {s: ('true' if links[s] else 'false') for s in STEP}
            p['waterlogged'] = 'false'
        b[pos] = (name, p, be)


# --- audits (what a render cannot tell you) ---------------------------------------------------

def audit(blocks):
    """Placement legality a picture will not show. Returns a list of problem strings."""
    problems = []

    def at(p):
        v = blocks.get(p)
        return v[0] if v else None

    for pos, (name, props, _) in sorted(blocks.items()):
        x, y, z = pos
        props = props or {}
        below, above = at((x, y - 1, z)), at((x, y + 1, z))
        if name == 'minecraft:lantern':
            anchor = above if props.get('hanging') == 'true' else below
            if anchor is None or not (_solid(anchor) or anchor == 'minecraft:chain'
                                      or anchor.endswith(CONNECTABLE_SUFFIX)):
                problems.append('%s at %s has nothing to %s' % (name, pos,
                                'hang from' if props.get('hanging') == 'true' else 'stand on'))
        if name == 'minecraft:chain':
            if above is None or not (_solid(above) or above == 'minecraft:chain'):
                problems.append('chain at %s hangs from %s' % (pos, above or 'nothing'))
        if name == 'minecraft:rail':
            under = blocks.get((x, y - 1, z))
            top_slab = (under is not None and under[0].endswith('_slab')
                        and (under[1] or {}).get('type') in ('top', 'double'))
            if below is None or not (_solid(below) or top_slab):
                problems.append('rail at %s sits on %s' % (pos, below or 'nothing'))
        if name == 'minecraft:chest':
            dx, dz = STEP[props['facing']]
            front = at((x + dx, y, z + dz))
            if front is not None and _solid(front):
                problems.append('chest at %s faces %s into %s' % (pos, props['facing'], front))
        if name.endswith('_door') and props.get('half') == 'lower':
            if at((x, y + 1, z)) != name:
                problems.append('door at %s has no upper half' % (pos,))
        if name.endswith('_bed') and props.get('part') == 'foot':
            dx, dz = STEP[props['facing']]
            if at((x + dx, y, z + dz)) != name:
                problems.append('bed at %s has no head' % (pos,))
        if name in ('minecraft:wheat', 'minecraft:carrots', 'minecraft:potatoes') \
                and below != 'minecraft:farmland':
            problems.append('%s at %s is not on farmland' % (name, pos))
        if name in ('minecraft:lantern', 'minecraft:chest', 'minecraft:verdant_froglight'):
            if not any(at(n) is None or not _solid(at(n)) for n in
                       ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z),
                        (x, y, z + 1), (x, y, z - 1))):
                problems.append('%s at %s is sealed inside solid blocks' % (name, pos))
    return problems


def gate_groups(blocks, gate='avatarbending:earthbent_gate'):
    """Connected groups of gate blocks (6-neighbour), as EarthbentGateBlock's flood fill sees them."""
    todo = {p for p, v in blocks.items() if v[0] == gate}
    groups = []
    while todo:
        seed = todo.pop()
        group, queue = {seed}, [seed]
        while queue:
            x, y, z = queue.pop()
            for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                n = (x + d[0], y + d[1], z + d[2])
                if n in todo:
                    todo.discard(n)
                    group.add(n)
                    queue.append(n)
        groups.append(group)
    return groups


def audit_gates(blocks, cap=96):
    """Every gate must open as ONE piece: a group larger than EarthbentGateBlock.FLOOD_CAP would
    open only partially in game. Returns problems."""
    return ['gate group of %d blocks near %s exceeds the flood cap %d' % (len(g), min(g), cap)
            for g in gate_groups(blocks) if len(g) > cap]


def section(blocks, entities, x0, y0, z0, x1, y1, z1):
    """A sub-box of a build, shifted to the origin -- for review renders of sealed interiors
    (the viewer's cut=z only ever cuts at the whole template's midpoint)."""
    sub = {(x - x0, y - y0, z - z0): v for (x, y, z), v in blocks.items()
           if x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1}
    return sub


def write_structure(name, blocks, entities=None, out_dir=None, check_gates=True):
    """Resolve connections, audit, write <out_dir>/<name>.nbt, print one stats line. Returns
    the problem list (the caller decides whether problems are fatal)."""
    resolve_connections(blocks)
    problems = audit(blocks) + (audit_gates(blocks) if check_gates else [])
    path = os.path.join(out_dir or STRUCTURES, name + '.nbt')
    write_nbt(path, build_template(blocks, entities))
    size = [max(p[i] for p in blocks) + 1 for i in range(3)]
    kinds = len({v[0] for v in blocks.values()})
    solid = sum(1 for v in blocks.values() if v[0] != 'minecraft:air')
    print('%-24s %3dx%3dx%3d  %7d cells  %6d non-air  %3d block types  %2d entities  %8d bytes  %s'
          % (name, size[0], size[1], size[2], len(blocks), solid, kinds, len(entities or []),
             os.path.getsize(path), 'ok' if not problems else '%d PROBLEMS' % len(problems)))
    for p in problems[:40]:
        print('    ' + p)
    return problems


# --- transforms (added for the walled town rebuild; nothing above depends on them) ------------

_CW = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}
_SWAP_LR = {'outer_left': 'outer_right', 'outer_right': 'outer_left',
            'inner_left': 'inner_right', 'inner_right': 'inner_left', 'straight': 'straight'}


def _rot_props(props, turns):
    if not props:
        return props
    p = dict(props)
    for _ in range(turns % 4):
        if p.get('facing') in _CW:
            p['facing'] = _CW[p['facing']]
        if p.get('axis') in ('x', 'z'):
            p['axis'] = 'z' if p['axis'] == 'x' else 'x'
        if 'orientation' in p:
            a, _, c = p['orientation'].partition('_')
            p['orientation'] = (_CW.get(a, a)) + '_' + (_CW.get(c, c))
    return p


def rotate_cw(sub, size, turns=1):
    """Rotate a build `turns` quarter turns clockwise (seen from above, north up) inside a square
    footprint of side `size`: (x, z) -> (size-1-z, x). Facings, log axes and jigsaw orientations
    turn with it; stair shapes are unchanged by rotation."""
    s = size - 1
    out = dict(sub)
    for _ in range(turns % 4):
        nxt = {}
        for (x, y, z), (name, props, be) in out.items():
            nxt[(s - z, y, x)] = (name, _rot_props(props, 1), be)
        out = nxt
    return out


def mirror_x(sub, size):
    """Mirror a build east-west inside a footprint of width `size`."""
    s = size - 1
    out = {}
    for (x, y, z), (name, props, be) in sub.items():
        p = dict(props) if props else props
        if p:
            if p.get('facing') in ('east', 'west'):
                p['facing'] = 'west' if p['facing'] == 'east' else 'east'
            if 'shape' in p:
                p['shape'] = _SWAP_LR.get(p['shape'], p['shape'])
            if 'hinge' in p:
                p['hinge'] = 'right' if p['hinge'] == 'left' else 'left'
        out[(s - x, y, z)] = (name, p, be)
    return out


def is_solid(name):
    """Public alias of the audit's solidity test (for NPC spawn checks)."""
    return _solid(name)
