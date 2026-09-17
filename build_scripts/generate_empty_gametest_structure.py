#!/usr/bin/env python3
"""
Generates data/avatarbending/structures/empty.nbt: a minimal, block-free Minecraft
structure template used as the shared bounding box for every GameTest in
com.avatarbending.gametest. GameTest instances are placed far enough apart in the
test world based on their template's declared "size", and the framework clears
that whole box to air before each test runs -- so an "empty" template with no
palette/blocks entries just reserves a WIDTH x HEIGHT x DEPTH volume of air for
the test method to build its own floor/mobs/player into via GameTestHelper calls.

Writing this by hand (rather than checking in a binary .nbt) keeps the structure's
size and format auditable in source control. Run with:

    python build_scripts/generate_empty_gametest_structure.py

Output: src/main/resources/data/avatarbending/structures/empty.nbt (gzip-compressed
big-endian NBT, matching Minecraft's structure template format for 1.20.1).
"""
import gzip
import os
import struct

# Must be >= the largest footprint any GameTest method uses (see
# com.avatarbending.gametest.FireFistsGameTests): two parallel 4-block-deep lanes
# side by side for the charge-scaling test, plus margin.
WIDTH = 16   # X
HEIGHT = 6   # Y
DEPTH = 12   # Z

# Data version for Minecraft 1.20.1.
DATA_VERSION = 3465

TAG_END = 0
TAG_INT = 3
TAG_LIST = 9
TAG_COMPOUND = 10


def write_string(buf, s):
    data = s.encode("utf-8")
    buf.append(struct.pack(">H", len(data)))
    buf.append(data)


def write_named_tag_header(buf, tag_id, name):
    buf.append(struct.pack(">b", tag_id))
    write_string(buf, name)


def write_int_tag(buf, name, value):
    write_named_tag_header(buf, TAG_INT, name)
    buf.append(struct.pack(">i", value))


def write_empty_list_tag(buf, name, element_tag_id=TAG_END):
    write_named_tag_header(buf, TAG_LIST, name)
    buf.append(struct.pack(">b", element_tag_id))
    buf.append(struct.pack(">i", 0))


def write_int_list_tag(buf, name, values):
    write_named_tag_header(buf, TAG_LIST, name)
    buf.append(struct.pack(">b", TAG_INT))
    buf.append(struct.pack(">i", len(values)))
    for v in values:
        buf.append(struct.pack(">i", v))


def build_structure_nbt():
    buf = []
    # Root compound tag, unnamed.
    write_named_tag_header(buf, TAG_COMPOUND, "")

    # "size": [x, y, z]
    write_int_list_tag(buf, "size", [WIDTH, HEIGHT, DEPTH])

    # No block palette and no blocks: StructureTemplate#load treats this as a
    # single empty palette. The GameTest framework clears the bounding box to
    # air itself before placing the (empty) structure, so this just reserves
    # the volume.
    write_empty_list_tag(buf, "palette", TAG_COMPOUND)
    write_empty_list_tag(buf, "blocks", TAG_COMPOUND)
    write_empty_list_tag(buf, "entities", TAG_COMPOUND)

    write_int_tag(buf, "DataVersion", DATA_VERSION)

    # End root compound.
    buf.append(struct.pack(">b", TAG_END))
    return b"".join(buf)


def main():
    script_dir = os.path.dirname(os.path.abspath(__file__))
    repo_root = os.path.dirname(script_dir)
    out_path = os.path.join(
        repo_root, "src", "main", "resources", "data", "avatarbending",
        "structures", "empty.nbt",
    )
    os.makedirs(os.path.dirname(out_path), exist_ok=True)

    payload = build_structure_nbt()
    with gzip.GzipFile(out_path, "wb", mtime=0) as f:
        f.write(payload)

    print(f"Wrote {out_path} ({len(payload)} raw bytes, size={WIDTH}x{HEIGHT}x{DEPTH})")


if __name__ == "__main__":
    main()
