"""Creature spawn markers for the earth structures (for lane-creatures' CreatureSpawns).

    python3 build_scripts/earth/export_creature_spawns.py

Reads the committed templates and writes
docs/superpowers/sdd/earth-world/creature_spawns/<template>.json: a list of
{species, pos: [x, y, z], count, tame, note} in structure-local coordinates (feet position,
standing on the block below). Positions are DERIVED from the blocks, so they follow the build:

- turtle_duck: one marker per pond (a connected body of >= 6 water cells), placed on the water
  surface cell nearest the pond's centre.
- badgermole (tame): Earth Rumble ring centre, on the ring's top surface.
- ostrich_horse: one per stall in generate_walled_town.STABLE_STALLS (the lower-ring stable).
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, os.path.join(ROOT, '.claude', 'skills', 'rendering-minecraft-structures'))
from render_structure import read_template  # noqa: E402

STRUCTURES = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending', 'structures', 'earth')
OUT = os.path.join(ROOT, 'docs', 'superpowers', 'sdd', 'earth-world', 'creature_spawns')


def ponds(blocks, min_cells=6):
    water = {p for p, (n, _) in blocks.items() if n == 'minecraft:water'}
    surface = {p for p in water if (p[0], p[1] + 1, p[2]) not in water}
    seen, found = set(), []
    for start in surface:
        if start in seen:
            continue
        comp, stack = [], [start]
        seen.add(start)
        while stack:
            p = stack.pop()
            comp.append(p)
            for d in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1)):
                q = (p[0] + d[0], p[1], p[2] + d[2])
                if q in surface and q not in seen:
                    seen.add(q)
                    stack.append(q)
        if len(comp) >= min_cells:
            cx = sum(p[0] for p in comp) / len(comp)
            cz = sum(p[2] for p in comp) / len(comp)
            best = min(comp, key=lambda p: (p[0] - cx) ** 2 + (p[2] - cz) ** 2)
            found.append((best, len(comp)))
    return sorted(found)


def town(blocks):
    sys.path.insert(0, HERE)
    from generate_walled_town import STABLE_STALLS
    out = [{'species': 'ostrich_horse', 'pos': list(p), 'count': 1, 'tame': True,
            'note': 'stable stall (lower ring, north lane by the gate plaza)'} for p in STABLE_STALLS]
    for (x, y, z), n in ponds(blocks):
        out.append({'species': 'turtle_duck', 'pos': [x, y, z], 'count': 2 if n >= 12 else 1,
                    'tame': False, 'note': 'garden pond, %d water cells (swims on the surface)' % n})
    return out


def rumble(blocks):
    out = [{'species': 'badgermole', 'pos': [50, 8, 50], 'count': 1, 'tame': True,
            'note': 'the ring sweeper: centre of the 25x25 ring (top surface y 7); it clears '
                    'debris through the 7x7 passage x47..53 to the south edge'}]
    for (x, y, z), n in ponds(blocks):
        out.append({'species': 'turtle_duck', 'pos': [x, y, z], 'count': 2 if n >= 12 else 1,
                    'tame': False, 'note': 'estate pond, %d water cells' % n})
    return out


def omashu(blocks):
    out = []
    for (x, y, z), n in ponds(blocks):
        if y < 24:                 # the gorge-floor stream (GRADE = 24), not a pond
            continue
        out.append({'species': 'turtle_duck', 'pos': [x, y, z], 'count': 2 if n >= 12 else 1,
                    'tame': False, 'note': 'palace/garden pond, %d water cells' % n})
    return out


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, fn in (('walled_town', town), ('earth_rumble', rumble), ('omashu', omashu)):
        path = os.path.join(STRUCTURES, name + '.nbt')
        if not os.path.isfile(path):
            continue
        blocks, _, _ = read_template(path)
        markers = fn(blocks)
        with open(os.path.join(OUT, name + '.json'), 'w') as fh:
            json.dump(markers, fh, indent=2)
            fh.write('\n')
        print('%-14s %d markers' % (name, len(markers)))


if __name__ == '__main__':
    main()
