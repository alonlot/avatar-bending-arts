"""Air Nomad structure authoring library (Plan 4C).

Structure templates are gzipped NBT; every air structure is described in Python and compiled to
.nbt. A build is a dict (x, y, z) -> (block_id, props_or_None, block_entity_dict_or_None).
Only listed cells are written, coordinates are template-local and must be >= 0.

Templates are written to src/main/resources/data/avatarbending/structures/air/ -- 1.20.1's
StructureTemplateManager reads the "structures" (plural) directory (ruling R-STRUCTDIR).
"""
import gzip
import io
import json
import math
import os
import struct

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
STRUCT_DIR = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending',
                          'structures', 'air')
PREVIEW_DIR = os.path.join(ROOT, 'build', 'air_preview')
MANIFEST = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending',
                        'air_worldgen_manifest.json')

# --- minimal NBT writer (1E's, unchanged) -------------------------------------------------
TAG_END, TAG_BYTE, TAG_SHORT, TAG_INT = 0, 1, 2, 3
TAG_FLOAT, TAG_DOUBLE, TAG_STRING, TAG_LIST, TAG_COMPOUND = 5, 6, 8, 9, 10
TYPE_IDS = {'byte': TAG_BYTE, 'short': TAG_SHORT, 'int': TAG_INT, 'float': TAG_FLOAT,
            'double': TAG_DOUBLE, 'string': TAG_STRING, 'list': TAG_LIST,
            'compound': TAG_COMPOUND}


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
    buf = io.BytesIO()
    buf.write(struct.pack('>b', TAG_COMPOUND))
    buf.write(struct.pack('>H', 0))
    _write_payload(buf, root)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as raw:
        with gzip.GzipFile(filename='', mode='wb', fileobj=raw, mtime=0) as fh:
            fh.write(buf.getvalue())


DATA_VERSION = 3465  # 1.20.1


def build_template(blocks, entities=None):
    if not blocks:
        raise ValueError('empty build')
    lo = [min(p[i] for p in blocks) for i in range(3)]
    if min(lo) < 0:
        raise ValueError('negative template coordinate %s -- shift the build first' % (lo,))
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


# --- palettes (each kept inside ~40 luma and one hue family -- skill "palette contrast") ----
PALE = [('minecraft:calcite', 4), ('minecraft:polished_diorite', 2), ('minecraft:diorite', 1)]
ROCK = [('minecraft:stone', 4), ('minecraft:andesite', 3), ('minecraft:tuff', 1),
        ('minecraft:cobblestone', 1)]
PATH = [('minecraft:deepslate_tiles', 3), ('minecraft:polished_deepslate', 1),
        ('minecraft:cracked_deepslate_tiles', 1)]
BEAM = 'minecraft:stripped_dark_oak_log'
FLOOR_WOOD = [('minecraft:dark_oak_planks', 5), ('minecraft:spruce_planks', 1)]
COLUMN = 'minecraft:orange_terracotta'
COLUMN_CAP = 'minecraft:yellow_terracotta'
# Southern temple: blue, elaborately decorated (spec 5 "Spire colour, corrected")
BLUE_SPIRE = [('minecraft:light_blue_terracotta', 3), ('minecraft:cyan_terracotta', 1)]
BLUE_BAND = 'minecraft:light_blue_glazed_terracotta'
BLUE_TRIM = 'minecraft:gold_block'
# the other three temples: green, plain
GREEN_SPIRE = [('minecraft:green_terracotta', 4), ('minecraft:green_glazed_terracotta', 1)]
BASALT = [('minecraft:smooth_basalt', 3), ('minecraft:basalt', 2), ('minecraft:tuff', 1)]


# --- geometry ------------------------------------------------------------------------------
def noise(x, y, z, salt=0):
    """Deterministic 0..1 hash; no RNG anywhere so every run writes identical templates."""
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    h &= 0x7FFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def tex(palette, x, y, z, salt=0):
    if isinstance(palette, str):
        return palette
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


def stair(b, pos, name, facing, half='bottom', shape='straight'):
    b[tuple(pos)] = (name, {'facing': facing, 'half': half, 'shape': shape,
                            'waterlogged': 'false'}, None)


def slab(b, pos, name, kind='bottom'):
    b[tuple(pos)] = (name, {'type': kind, 'waterlogged': 'false'}, None)


def chest(b, pos, facing, loot):
    b[tuple(pos)] = ('minecraft:chest', {'facing': facing, 'type': 'single',
                                         'waterlogged': 'false'},
                     {'id': 'minecraft:chest', 'LootTable': loot})


def disc(b, cx, y, cz, r, palette, salt=0):
    ri = int(math.ceil(r))
    for x in range(cx - ri, cx + ri + 1):
        for z in range(cz - ri, cz + ri + 1):
            if (x - cx) ** 2 + (z - cz) ** 2 <= r * r:
                b[(x, y, z)] = (tex(palette, x, y, z, salt), None, None)


def cylinder_shell(b, cx, cz, y0, y1, r, palette, salt=0):
    """A one-block-thick round wall of radius r (cells whose centre lies within 0.5 of r)."""
    ri = int(math.ceil(r)) + 1
    for x in range(cx - ri, cx + ri + 1):
        for z in range(cz - ri, cz + ri + 1):
            d = math.hypot(x - cx, z - cz)
            if r - 0.5 <= d < r + 0.5:
                for y in range(y0, y1 + 1):
                    b[(x, y, z)] = (tex(palette, x, y, z, salt), None, None)


def clear_cylinder(b, cx, cz, y0, y1, r):
    ri = int(math.ceil(r))
    for x in range(cx - ri, cx + ri + 1):
        for z in range(cz - ri, cz + ri + 1):
            if math.hypot(x - cx, z - cz) < r - 0.5:
                for y in range(y0, y1 + 1):
                    b[(x, y, z)] = ('minecraft:air', None, None)


def cone(b, cx, cz, y0, height, r0, palette, salt=0, down=False, tip=None, band=None,
         band_every=0):
    """A solid tapering spire. down=False grows upward from y0; down=True hangs downward from
    y0 (the Hanging Temple's inverted spires, spec 5). `band` replaces every band_every-th layer
    (the Southern temple's decorated bands). `tip` is a single block past the last layer."""
    for i in range(height):
        r = r0 * (1.0 - i / float(height))
        y = y0 - i if down else y0 + i
        layer_palette = band if (band and band_every and i % band_every == band_every - 1) \
            else palette
        disc(b, cx, y, cz, max(r, 0.45), layer_palette, salt)
    if tip:
        y = y0 - height if down else y0 + height
        props = {'facing': 'down' if down else 'up', 'powered': 'false',
                 'waterlogged': 'false'} if tip == 'minecraft:lightning_rod' else None
        b[(cx, y, cz)] = (tip, props, None)


def helix(cx, cz, r, y0, y1, count, turns, phase=0.0):
    """count points spiralling up a cylinder of radius r: [(x, y, z, angle), ...].
    The sanctuary's statues follow this curve (spec 5: 'spirals around the room in a large
    swirl, corresponding to the Air Nomad insignia')."""
    out = []
    for i in range(count):
        t = i / float(max(1, count - 1))
        a = phase + 2.0 * math.pi * turns * t
        out.append((cx + int(round(r * math.cos(a))), int(round(y0 + (y1 - y0) * t)),
                    cz + int(round(r * math.sin(a))), a))
    return out


def jigsaw(b, pos, orientation, name, target, pool, final_state='minecraft:air',
           joint='rigid'):
    """A jigsaw connector. NBT keys verified against 1.20.1 JigsawBlockEntity constants:
    name, target, pool, final_state, joint. orientation is a FrontAndTop serialized name,
    e.g. 'east_up'."""
    b[tuple(pos)] = ('minecraft:jigsaw', {'orientation': orientation},
                     {'id': 'minecraft:jigsaw', 'name': name, 'target': target, 'pool': pool,
                      'final_state': final_state, 'joint': joint})


FACING_2D = {'south': 0, 'west': 1, 'north': 2, 'east': 3}


def painting(x, y, z, facing, variant):
    """A painting entity for a template. 1.20.1 Painting saves 'variant' (string) and 'facing'
    (2D data value byte); HangingEntity saves TileX/Y/Z (verified javap constants)."""
    return {
        'pos': ('list', 'double', [('double', x + 0.5), ('double', y + 0.5),
                                    ('double', z + 0.5)]),
        'blockPos': ('list', 'int', [('int', x), ('int', y), ('int', z)]),
        'nbt': ('compound', {
            'id': ('string', 'minecraft:painting'),
            'variant': ('string', variant),
            'facing': ('byte', FACING_2D[facing]),
            'TileX': ('int', x), 'TileY': ('int', y), 'TileZ': ('int', z),
        }),
    }


def crop(b, x0, y0, z0, x1, y1, z1):
    """Cells inside the box, re-based to 0,0,0 -- for previews of one room."""
    out = {}
    for (x, y, z), v in b.items():
        if x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1:
            out[(x - x0, y - y0, z - z0)] = v
    return out


def cut_near_half(b, axis='z'):
    """The viewer's cut=z done in Python, so headless stills can show interiors (R-CUTPREVIEW):
    drop every cell in the near (high) half along the axis."""
    i = 0 if axis == 'x' else 2
    mid = (min(p[i] for p in b) + max(p[i] for p in b)) / 2.0
    return {p: v for p, v in b.items() if p[i] <= mid}


def shift(b, dx, dy, dz):
    return {(x + dx, y + dy, z + dz): v for (x, y, z), v in b.items()}


def merge(dst, src, dx=0, dy=0, dz=0):
    for (x, y, z), v in src.items():
        dst[(x + dx, y + dy, z + dz)] = v


def _modded_ids(b):
    return sorted({v[0] for v in b.values() if v[0].startswith('avatarbending:')})


def _update_manifest(template_id, b):
    data = {'templates': [], 'blocks': []}
    if os.path.exists(MANIFEST):
        with open(MANIFEST, encoding='utf-8') as fh:
            data = json.load(fh)
    data['templates'] = sorted(set(data['templates']) | {template_id})
    data['blocks'] = sorted(set(data['blocks']) | set(_modded_ids(b)))
    with open(MANIFEST, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def write(name, b, entities=None):
    """Write data/avatarbending/structures/air/<name>.nbt and record it in the manifest."""
    path = os.path.join(STRUCT_DIR, name + '.nbt')
    write_nbt(path, build_template(b, entities))
    _update_manifest('avatarbending:air/' + name, b)
    print('wrote', os.path.relpath(path, ROOT), '-', len(b), 'cells,',
          len(entities or []), 'entities')
    return path


# --- walkability: reviewers cannot walk a template, so the generators walk it --------------
_THROUGH = {'minecraft:air', 'minecraft:ladder', 'minecraft:vine', 'minecraft:lantern', 'minecraft:chain',
            'minecraft:lily_pad', 'minecraft:jigsaw',
            'avatarbending:air_ambience', 'avatarbending:wind_chimes', 'avatarbending:trial_mat',
            'avatarbending:meditation_mat'}
_NO_SUPPORT = {'minecraft:air', 'minecraft:water', 'minecraft:lava', 'minecraft:vine', 'minecraft:ladder',
               'minecraft:jigsaw', 'avatarbending:air_ambience', 'avatarbending:wind_chimes'}


def _through(v, doors_open, head=False):
    if v is None:
        return True
    name, props = v[0], (v[1] or {})
    if name in _THROUGH or name.endswith('_carpet') or name.endswith('candle'):
        return True
    if name == 'avatarbending:air_door':
        return doors_open or props.get('open') == 'true'
    if name == 'avatarbending:trial_checkpoint':
        return props.get('marker') != 'pole_cap'
    if name == 'avatarbending:trial_hazard':
        return props.get('hazard') == 'sandbag'
    if head and name.endswith('_slab') and props.get('type') == 'top':
        return True                                   # 1.5 clearance: a sneaking crawl space
    return False


def _supports(v, doors_open):
    if v is None:
        return False
    name, props = v[0], (v[1] or {})
    if name in _NO_SUPPORT:
        return False
    if name == 'avatarbending:air_door':
        return not (doors_open or props.get('open') == 'true')
    if name == 'avatarbending:trial_checkpoint':
        return props.get('marker') == 'pole_cap'
    if name == 'avatarbending:trial_hazard':
        return props.get('hazard') != 'sandbag'
    return True


def reachable(b, start, doors_open=False, limit=800000):
    """Feet positions a player can reach from `start`: 4-way walking, one-block step-ups, drops
    of up to three, ladder climbing, sneaking under top slabs. Closed airbending doors are walls
    unless doors_open (the airbender's route). Cells missing from `b` are open air."""
    from collections import deque

    def name_at(p):
        v = b.get(p)
        return v[0] if v else None

    def standable(p):
        x, y, z = p
        if not (_through(b.get(p), doors_open) and _through(b.get((x, y + 1, z)), doors_open, head=True)):
            return False
        return _supports(b.get((x, y - 1, z)), doors_open) or name_at(p) == 'minecraft:ladder'

    seen = {tuple(start)}
    queue = deque([tuple(start)])
    while queue and len(seen) < limit:
        x, y, z = queue.popleft()
        steps = [((x + dx, y + dy, z + dz), dy) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                 for dy in (1, 0, -1, -2, -3)]
        if 'minecraft:ladder' in (name_at((x, y, z)), name_at((x, y + 1, z)), name_at((x, y - 1, z))):
            steps += [((x, y + 1, z), 0), ((x, y - 1, z), 0)]
        for p, dy in steps:
            if p in seen:
                continue
            if dy < 0 and any(not _through(b.get((p[0], y - k, p[2])), doors_open) for k in range(0, -dy)):
                continue
            if dy == 1 and not _through(b.get((x, y + 2, z)), doors_open, head=True):
                continue
            if standable(p):
                seen.add(p)
                queue.append(p)
    return seen


def assert_reachable(b, start, targets, doors_open=False, label=''):
    """Fail the generator (loudly, naming each place) if any target cannot be walked to."""
    seen = reachable(b, start, doors_open)
    missing = [name for name, pos in targets if tuple(pos) not in seen]
    if missing:
        raise AssertionError('%s: cannot walk from %s to %s (doors_open=%s, %d cells reached)'
                             % (label, start, missing, doors_open, len(seen)))
    print('  walk check %s: %d targets reachable (%d cells, doors_open=%s)'
          % (label, len(targets), len(seen), doors_open))


def write_preview(name, b, entities=None):
    """A render-only template under build/ (never shipped, never in the manifest)."""
    path = os.path.join(PREVIEW_DIR, name + '.nbt')
    lo = [min(p[i] for p in b) for i in range(3)]
    b = shift(b, -min(lo[0], 0), -min(lo[1], 0), -min(lo[2], 0))
    write_nbt(path, build_template(b, entities))
    print('preview', os.path.relpath(path, ROOT), '-', len(b), 'cells')
    return path


_SEE_THROUGH_HINTS = ('air', 'glass', 'pane', 'leaves', 'slab', 'stairs', 'fence', 'wall', 'door',
                      'lantern', 'chain', 'carpet', 'candle', 'water', 'snow', 'vine', 'ladder',
                      'campfire', 'cauldron', 'rod', 'pad', 'fern', 'azalea', 'crop', 'farmland',
                      'bars', 'torch', 'sign', 'banner', 'avatarbending:')


def _opaque(v):
    return v is not None and not any(hint in v[0] for hint in _SEE_THROUGH_HINTS)


def hull(b):
    """Render-only: drop cells whose six neighbours are all opaque full blocks (they can never be
    seen). Cuts the rock massif to its skin so the browser renderer can mesh the whole temple."""
    out = {}
    for (x, y, z), v in b.items():
        if v[0] == 'minecraft:air':
            continue
        if all(_opaque(b.get(n)) for n in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z),
                                           (x, y - 1, z), (x, y, z + 1), (x, y, z - 1))):
            continue
        out[(x, y, z)] = v
    return out


def write_tiles(name, b, nx=3, nz=3):
    """Render-only: split a (hulled) build into an nx x nz grid of column tiles, each cropped to its
    own bounds, and record where each sits. render_tiles.py renders every tile with one shared
    camera (the viewer's `centre` parameter) and composites them back to front. Needed because the
    browser renderer's memory grows with a template's bounding size: a 120 x 118 x 120 temple
    exhausts the 4 GB JS heap even when hulled (lane air-world)."""
    sx = max(p[0] for p in b) + 1
    sy = max(p[1] for p in b) + 1
    sz = max(p[2] for p in b) + 1
    tiles = []
    for i in range(nx):
        for j in range(nz):
            x0, x1 = sx * i // nx, sx * (i + 1) // nx
            z0, z1 = sz * j // nz, sz * (j + 1) // nz
            t = {(p[0] - x0, p[1], p[2] - z0): v for p, v in b.items()
                 if x0 <= p[0] < x1 and z0 <= p[2] < z1 and v[0] != 'minecraft:air'}
            if not t:
                continue
            tname = '%s__t%d_%d' % (name, i, j)
            write_nbt(os.path.join(PREVIEW_DIR, tname + '.nbt'), build_template(t))
            tiles.append({'name': tname, 'origin': [x0, 0, z0],
                          'centre': [(x0 + x1) / 2.0, sy / 2.0, (z0 + z1) / 2.0], 'cells': len(t)})
    with open(os.path.join(PREVIEW_DIR, name + '__tiles.json'), 'w') as fh:
        json.dump({'size': [sx, sy, sz], 'tiles': tiles}, fh, indent=1)
    print('tiles', name, nx, 'x', nz, 'max cells', max(t['cells'] for t in tiles))
