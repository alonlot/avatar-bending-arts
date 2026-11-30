"""Writes a small preview scene of Plan C's decorative blocks for the textured renderer.

Not a game template: it goes to build/shots/water/decor_preview.nbt (ignored by git). It shows
the three carved-ice motifs set into a packed-ice facade, two totem poles flanking a quartz step, and a
moon gate (the four arc corners round a 3x3 aperture in a white wall).

    python build_scripts/water/decor_preview.py
    python .claude/skills/rendering-minecraft-structures/textured/export_assets.py \\
        --mod-namespace avatarbending build/shots/water/decor_preview.nbt \\
        --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \\
        --mod src/main/resources/assets/avatarbending
    python build_scripts/render_textured.py decor_preview.nbt --out build/shots/water
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import water_nbt as W

SIZE = (21, 9, 9)
OUT = os.path.join(W.ROOT, 'build', 'shots', 'water', 'decor_preview.nbt')
NS = 'avatarbending:'


def build():
    b = {}
    W.fill(b, 0, 0, 0, 20, 0, 8, 'minecraft:snow_block')
    # packed-ice facade, one carving of each motif at eye height, facing the viewer (south)
    W.fill(b, 0, 1, 1, 6, 5, 1, 'minecraft:packed_ice')
    W.fill(b, 0, 6, 1, 6, 6, 1, 'minecraft:blue_ice')
    for x, motif in ((1, 'wave'), (3, 'moon'), (5, 'ancestor')):
        W.facing(b, (x, 3, 1), NS + 'carved_ice_' + motif, 'south')
    W.facing(b, (3, 5, 1), NS + 'carved_ice_moon', 'south')
    # two totem poles (wolf, whale, whale, owl) flanking a quartz step
    for x in (8, 12):
        for y, section in ((1, 'base'), (2, 'middle'), (3, 'middle'), (4, 'top')):
            W.facing(b, (x, y, 4), NS + 'totem_pole', 'south', {'section': section})
    for x in range(9, 12):
        W.slab(b, (x, 1, 4), 'minecraft:smooth_quartz_slab')
    # moon gate: 7 wide x 5 tall white wall, 3x3 aperture from x=16..18, y=1..3
    W.fill(b, 14, 1, 3, 20, 5, 3, 'minecraft:smooth_quartz')
    W.fill(b, 16, 1, 3, 18, 3, 3, 'minecraft:air')
    corners = {(16, 3): 'upper_left', (18, 3): 'upper_right',
               (16, 1): 'lower_left', (18, 1): 'lower_right'}
    for (x, y), corner in corners.items():
        # facing south: the viewer stands south looking north, so their left is west (-x)
        W.facing(b, (x, y, 3), NS + 'moon_gate_arc', 'south', {'corner': corner})
    return b


def main():
    b = build()
    W.save(OUT, b, SIZE)
    W.print_census(b, 'decor_preview', top=12)


if __name__ == '__main__':
    main()
