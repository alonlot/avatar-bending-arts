#!/usr/bin/env python3
"""Builds the creature spawn markers of each structure template.

Reads the world lanes' marker sources (template-local feet positions):
  docs/superpowers/sdd/earth-world/creature_spawns/<template>.json  [{species, pos, count, tame, note}]
  docs/superpowers/sdd/water-world/npc_points.json                  {template: [{role: "creature:...", x, y, z}]}
  src/main/resources/data/avatarbending/air_npc_spawns/*.json       {template, creatures: {species: [[x, y, z]]}}
and writes ONE file per template to
  src/main/resources/data/avatarbending/creature_markers/<nation>_<name>.json
  {"template": "avatarbending:...", "markers": [{"id", "x", "y", "z", "count", + CreatureSpawns options}]}
which com.avatarbending.entity.creatures.CreatureMarkers loads and spawns with each structure piece.

Deterministic (sorted keys, markers sorted) and idempotent. `--check` exits 1 if a file would change.
"""
import glob
import json
import os
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'creature_markers')
EARTH = os.path.join(ROOT, 'docs', 'superpowers', 'sdd', 'earth-world', 'creature_spawns')
WATER = os.path.join(ROOT, 'docs', 'superpowers', 'sdd', 'water-world', 'npc_points.json')
AIR = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'air_npc_spawns')

KOI_COUNT = 3  # a school per koi anchor / air pond marker


def marker(species, x, y, z, count=1, **options):
    m = {'id': 'avatarbending:' + species, 'x': int(x), 'y': int(y), 'z': int(z), 'count': int(count)}
    m.update(options)
    return m


def water_role(role, x, y, z):
    """'creature:eel_hound' / 'creature:koi_anchor r=3' -> marker, or None for a non-creature role."""
    if not role.startswith('creature:'):
        return None
    parts = role[len('creature:'):].split()
    species = parts[0]
    opts = {}
    for p in parts[1:]:
        if p.startswith('r=') and p[2:].isdigit():
            opts['circle_radius'] = int(p[2:])
    if species == 'koi_anchor':
        species = 'koi'
        opts['circle'] = True
        opts.setdefault('circle_radius', 3)
        return marker(species, x, y, z, KOI_COUNT, **opts)
    return marker(species, x, y, z, 1, **opts)


def earth_marker(e):
    # wild creatures only: "tame" in the export is a gameplay hint, nothing here tames or saddles
    return marker(e['species'], *e['pos'], count=e.get('count', 1))


def air_markers(creatures):
    out = []
    for species, points in creatures.items():
        for x, y, z in points:
            if species == 'flying_bison_adult':
                out.append(marker('flying_bison', x, y, z, 1))
            elif species == 'flying_bison_calf':
                out.append(marker('flying_bison', x, y, z, 1, babies=1))
            elif species == 'koi':
                out.append(marker('koi', x, y, z, KOI_COUNT))
            else:
                out.append(marker(species, x, y, z, 1))
    return out


def collect():
    """{output file name: (template id, [markers])}"""
    files = {}
    for f in sorted(glob.glob(os.path.join(EARTH, '*.json'))):
        name = os.path.basename(f)[:-5]
        ms = [earth_marker(e) for e in json.load(open(f))]
        if ms:
            files['earth_' + name] = ('avatarbending:earth/' + name, ms)
    if os.path.exists(WATER):
        for t, pts in sorted(json.load(open(WATER)).items()):
            ms = [m for m in (water_role(p['role'], p['x'], p['y'], p['z']) for p in pts) if m]
            if ms:
                files['water_' + t] = ('avatarbending:water/' + t, ms)
    for f in sorted(glob.glob(os.path.join(AIR, '*.json'))):
        d = json.load(open(f))
        ms = air_markers(d.get('creatures', {}))
        if ms:
            tid = d['template']
            files[tid.split(':', 1)[1].replace('/', '_')] = (tid, ms)
    return files


def render(template, ms):
    ms = sorted(ms, key=lambda m: (m['id'], m['y'], m['x'], m['z']))
    return json.dumps({'template': template, 'markers': ms}, indent=1, sort_keys=True) + '\n'


def main():
    check = '--check' in sys.argv
    os.makedirs(OUT, exist_ok=True)
    bad = 0
    for name, (template, ms) in sorted(collect().items()):
        path = os.path.join(OUT, name + '.json')
        text = render(template, ms)
        if check:
            if not os.path.exists(path) or open(path).read() != text:
                print('STALE', name)
                bad = 1
            continue
        with open(path, 'w') as fh:
            fh.write(text)
        print(name, len(ms))
    sys.exit(bad)


if __name__ == '__main__':
    main()
