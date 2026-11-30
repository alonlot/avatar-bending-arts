#!/usr/bin/env python3
"""
Writes src/main/resources/data/avatarbending/structures/earth/gametest_arena.nbt: an empty
16 x 14 x 16 structure template reserving the volume every Plan 3B earth GameTest builds its
ground, walls, mobs and caster into (template id avatarbending:earth/gametest_arena). Taller
than the shared "empty" template because earth tests need a thick bendable floor plus room for
columns, walls and domes above it. Same minimal format as build_scripts/generate_empty_gametest_structure.py.

Run: python build_scripts/earth/generate_earth_gametest_arena.py
"""
import gzip
import os
import struct

WIDTH, HEIGHT, DEPTH = 16, 14, 16
DATA_VERSION = 3465  # Minecraft 1.20.1

TAG_END, TAG_INT, TAG_LIST, TAG_COMPOUND = 0, 3, 9, 10


def _string(buf, s):
    data = s.encode("utf-8")
    buf.append(struct.pack(">H", len(data)))
    buf.append(data)


def _header(buf, tag_id, name):
    buf.append(struct.pack(">b", tag_id))
    _string(buf, name)


def build():
    buf = []
    _header(buf, TAG_COMPOUND, "")
    _header(buf, TAG_LIST, "size")
    buf.append(struct.pack(">b", TAG_INT))
    buf.append(struct.pack(">i", 3))
    for v in (WIDTH, HEIGHT, DEPTH):
        buf.append(struct.pack(">i", v))
    for name in ("palette", "blocks", "entities"):
        _header(buf, TAG_LIST, name)
        buf.append(struct.pack(">b", TAG_COMPOUND))
        buf.append(struct.pack(">i", 0))
    _header(buf, TAG_INT, "DataVersion")
    buf.append(struct.pack(">i", DATA_VERSION))
    buf.append(struct.pack(">b", TAG_END))
    return b"".join(buf)


def main():
    root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    out = os.path.join(root, "src", "main", "resources", "data", "avatarbending",
                       "structures", "earth", "gametest_arena.nbt")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    payload = build()
    with gzip.GzipFile(out, "wb", mtime=0) as f:
        f.write(payload)
    print(f"Wrote {out} ({len(payload)} raw bytes, size={WIDTH}x{HEIGHT}x{DEPTH})")


if __name__ == "__main__":
    main()
