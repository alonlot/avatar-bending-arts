"""Report registered items that have no survival source.

    python build_scripts/check_item_sources.py

An item has a source when its id is a recipe result, a loot table entry or appears in a structure
NBT. Registered ids are parsed from src/main/java/com/avatarbending/registry/*.java (ITEMS.register("id"
and register*("id" helper calls; gametest excluded). Excluded by design: spawn eggs, master scrolls
(scroll_*), raised_fruit_pie_*, airball (court-only entity ball). Exit status 1 when any item has no source.
"""
import glob
import gzip
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(ROOT, 'src', 'main', 'java', 'com', 'avatarbending')
DATA = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'avatarbending')
NS = 'avatarbending:'

REGISTER = re.compile(r'(?:\bITEMS\.register|(?<![.\w])register(?!Npc)[A-Za-z]*)\(\s*"([a-z0-9_]+)"')
EXCLUDED = (re.compile(r"^airball$"), re.compile(r'.*_spawn_egg$'), re.compile(r'^scroll_'), re.compile(r'^raised_fruit_pie_'))


def registered():
    ids = set()
    for path in glob.glob(os.path.join(JAVA, 'registry', '*.java')):
        with open(path, encoding='utf-8') as fh:
            ids.update(REGISTER.findall(fh.read()))
    return ids


def walk_strings(node, out):
    if isinstance(node, dict):
        for v in node.values():
            walk_strings(v, out)
    elif isinstance(node, list):
        for v in node:
            walk_strings(v, out)
    elif isinstance(node, str):
        out.add(node)


def json_ids(pattern):
    found = set()
    for path in glob.glob(os.path.join(DATA, pattern), recursive=True):
        with open(path, encoding='utf-8') as fh:
            data = json.load(fh)
        strings = set()
        walk_strings(data, strings)
        found.update(s[len(NS):] for s in strings if s.startswith(NS))
    return found


def nbt_ids():
    found = set()
    token = re.compile(rb'avatarbending:([a-z0-9_]+)')
    for path in glob.glob(os.path.join(DATA, 'structures', '**', '*.nbt'), recursive=True):
        with open(path, 'rb') as fh:
            raw = fh.read()
        try:
            raw = gzip.decompress(raw)
        except OSError:
            pass
        found.update(m.decode() for m in token.findall(raw))
    return found


def main():
    ids = registered()
    recipes = set()
    for path in glob.glob(os.path.join(DATA, 'recipes', '**', '*.json'), recursive=True):
        with open(path, encoding='utf-8') as fh:
            data = json.load(fh)
        result = data.get('result')
        name = result.get('item') if isinstance(result, dict) else result
        if isinstance(name, str) and name.startswith(NS):
            recipes.add(name[len(NS):])
    loot = json_ids('loot_tables/**/*.json')
    nbt = nbt_ids()
    covered = recipes | loot | nbt
    missing = sorted(i for i in ids if i not in covered and not any(p.match(i) for p in EXCLUDED))
    print('%d registered ids; %d recipe results, %d loot ids, %d structure ids' %
          (len(ids), len(recipes), len(loot), len(nbt)))
    print('%d with no survival source' % len(missing))
    for i in missing:
        print('  ' + i)
    sys.exit(1 if missing else 0)


if __name__ == '__main__':
    main()
