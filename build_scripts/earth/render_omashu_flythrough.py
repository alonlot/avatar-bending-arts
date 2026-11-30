"""MP4 flythrough and named stills of Omashu (earth spec 4 rendering note: "Run render_flythrough.py on
the mountain city as a whole; a terraced hillside city is exactly the kind of build that audits clean
building by building and reads as chaos in motion").

    python build_scripts/earth/render_omashu_flythrough.py --probe            # 4 stills, check first
    python build_scripts/earth/render_omashu_flythrough.py --stills           # the named review stills
    python build_scripts/earth/render_omashu_flythrough.py --out build/video/omashu_flythrough.mp4

build_scripts/render_flythrough.py is the shared copy (never edited here). Its camera path is Diagon
Alley's street dolly, which means nothing on a spire, so this script supplies Omashu's own path and
hands it to that file's page driver, render_flythrough._run(), unchanged -- pointed at this
script's own viewer directory (--build), frame directory and port so that parallel renders of other
structures are not clobbered.

The template must already be exported into --build (export_assets.py) and checked for missing
textures with build_scripts/render_textured.py. Omashu carries ~1M explicit air cells: the viewer
page copy in --build must construct its StructureRenderer with {useInvisibleBlockBuffer: false},
or deepslate builds a debug line cube per empty cell and the page runs out of heap (this script
patches the copy in --build if it has not been).
"""
import argparse
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(HERE))          # build_scripts/
import render_flythrough as rf                     # noqa: E402

# Keep in step with generate_omashu.py
C, CZ, GRADE, T4 = 62, 69, 24, 48
GATE1_Z = 31
PALACE_C = (62, 85)

# Named review stills: (name, eye, pivot)
STILLS = [
    ('bridge_approach', (62.5, GRADE + 18, -22.0), (62.5, GRADE + 28, 70.0)),
    ('gate1_close', (62.5, GRADE + 4.5, 12.0), (62.5, GRADE + 11, 31.0)),
    ('city_bridge_high', (62.0, 100.0, -30.0), (62.0, 48.0, 66.0)),
    ('city_northeast', (135.0, 85.0, 0.0), (62.0, 46.0, 68.0)),
    ('city_west', (-20.0, 80.0, 95.0), (60.0, 44.0, 70.0)),
    ('silhouette_far', (112.0, GRADE + 4, 16.0), (62.0, 60.0, 72.0)),
    ('chute_leg', (4.0, 66.0, 112.0), (38.0, 42.0, 84.0)),
    ('plaza', (62.5, GRADE + 5, 34.5), (62.5, GRADE + 22, 62.0)),
    ('city_south_east', (130.0, 70.0, 140.0), (62.0, 48.0, 72.0)),
    ('roofs_close', (92.0, 52.0, 30.0), (76.0, 40.0, 46.0)),
    ('plaza_shops', (49.5, 30.5, 36.5), (40.0, 27.0, 31.0)),
    ('city_east', (150.0, 72.0, 64.0), (62.0, 44.0, 72.0)),
    ('palace_garden', (78.0, 64.0, 64.0), (66.0, 56.0, 74.0)),
    ('throne_inside', (65.5, 63.0, 85.5), (62.0, 59.5, 94.0)),
    ('arena_inside', (69.5, 52.0, 80.5), (60.0, 43.0, 89.0)),
    ('chute_close', (33.0, 58.0, 66.0), (42.0, 46.0, 82.0)),
    ('chute_close2', (24.0, 50.0, 96.0), (36.0, 40.0, 84.0)),
    # build/earth_review/omashu_palace_cut.nbt: x 49..62, y 39..78, z 74..98 of the template
    ('palace_cut', (36.0, 21.0, 12.5), (6.0, 19.0, 12.5), 'omashu_palace_cut.nbt'),
    ('palace_cut_throne', (24.0, 22.0, 13.0), (12.0, 19.0, 19.5), 'omashu_palace_cut.nbt'),
    # build/earth_review/omashu_chute_west.nbt: x 22..51, y 22..60, z 70..97
    ('chute_cut', (-12.0, 40.0, -6.0), (14.0, 18.0, 14.0), 'omashu_chute_west.nbt'),
]


def smoothstep(a, b, t):
    t = max(0.0, min(1.0, t))
    return a + (b - a) * t * t * (3.0 - 2.0 * t)


def build_path(frames):
    """A: a descending orbit of the whole city from high over the gorge.
    B: come in low over the rim on the bridge axis and down the bridge to gate 1.
    C: rise over the gate and the stepped terraces toward the palace on the tallest hill."""
    path = []
    a_end, b_end = int(frames * 0.45), int(frames * 0.75)
    for i in range(frames):
        if i < a_end:
            t = i / float(max(1, a_end - 1))
            ang = math.pi / 2 + 2 * math.pi * t          # start south, sweep round to north
            ang = -math.pi / 2 + 2 * math.pi * t
            radius = smoothstep(120.0, 95.0, t)
            eye = (C + radius * math.cos(ang), smoothstep(95.0, 70.0, t), CZ + radius * math.sin(ang))
            pivot = (C, 45.0, CZ + 6)
        elif i < b_end:
            t = (i - a_end) / float(max(1, b_end - a_end - 1))
            eye = (C + 0.5, smoothstep(70.0, GRADE + 5.0, t), smoothstep(-26.0, GATE1_Z - 16.0, t))
            pivot = (C + 0.5, smoothstep(45.0, GRADE + 12.0, t), smoothstep(CZ + 6, GATE1_Z, t))
        else:
            t = (i - b_end) / float(max(1, frames - b_end - 1))
            eye = (C + 0.5, smoothstep(GRADE + 5.0, T4 + 34.0, t),
                   smoothstep(GATE1_Z - 16.0, GATE1_Z + 6.0, t))
            pivot = (C + 0.5, smoothstep(GRADE + 12.0, T4 + 14.0, t),
                     smoothstep(GATE1_Z, PALACE_C[1], t))
        path.append((eye, pivot))
    return path


def _patch_viewer(build):
    page = os.path.join(build, 'index.html')
    with open(page, encoding='utf-8') as fh:
        html = fh.read()
    old = 'new StructureRenderer(gl, structure, resources)'
    if old in html:
        html = html.replace(old, old[:-1] + ', {useInvisibleBlockBuffer: false})')
        with open(page, 'w', encoding='utf-8') as fh:
            fh.write(html)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--nbt', default='omashu.nbt')
    ap.add_argument('--build', default='/tmp/viewer_omashu', help='viewer build dir (export_assets --out)')
    ap.add_argument('--frames', default=os.path.join(rf.OUT_DIR, 'omashu_frames'))
    ap.add_argument('--out')
    ap.add_argument('--width', type=int, default=1280)
    ap.add_argument('--height', type=int, default=720)
    ap.add_argument('--fps', type=int, default=24)
    ap.add_argument('--seconds', type=float, default=18.0)
    ap.add_argument('--port', type=int, default=8752)
    ap.add_argument('--probe', action='store_true', help='render 4 path stills only')
    ap.add_argument('--stills', action='store_true', help='render the named review stills only')
    args = ap.parse_args()
    if not os.path.exists(os.path.join(args.build, args.nbt)):
        sys.exit('export %s into %s first (export_assets.py)' % (args.nbt, args.build))
    _patch_viewer(args.build)
    # The shared camera script never clears between shots: with preserveDrawingBuffer the previous
    # frame's depth buffer survives and occludes the next one. Clear first (runtime patch only).
    draw = 'window.__renderer.drawStructure(m);'
    if draw in rf.CAMERA_JS and 'DEPTH_BUFFER_BIT' not in rf.CAMERA_JS:
        rf.CAMERA_JS = rf.CAMERA_JS.replace(
            draw, 'window.__gl.clearColor(0.055, 0.055, 0.07, 1); '
                  'window.__gl.clear(window.__gl.COLOR_BUFFER_BIT | window.__gl.DEPTH_BUFFER_BIT); ' + draw)
    rf.VIEWER = args.build
    rf.FRAME_DIR = args.frames
    rf.Handler.frame_dir = args.frames
    if args.stills:
        groups = {}
        for row in STILLS:
            groups.setdefault(row[3] if len(row) > 3 else args.nbt, []).append(row)
        base_port = args.port
        for gi, (nbt, rows) in enumerate(groups.items()):
            args.port = base_port + gi          # _run shuts its server down but keeps the socket
            if not os.path.exists(os.path.join(args.build, nbt)):
                print('skipping stills of %s: not exported into %s' % (nbt, args.build))
                continue
            args.nbt = nbt
            # _run empties its frame directory first: one directory per template
            rf.FRAME_DIR = rf.Handler.frame_dir = os.path.join(args.frames, os.path.splitext(nbt)[0])
            rf._run(args, [(r[1], r[2]) for r in rows], [r[0] for r in rows])
        return 0
    frames = int(args.seconds * args.fps)
    path = build_path(frames)
    if args.probe:
        path = [path[int(frames * f)] for f in (0.10, 0.40, 0.65, 0.95)]
    return rf._run(args, path, None)


if __name__ == '__main__':
    raise SystemExit(main())
