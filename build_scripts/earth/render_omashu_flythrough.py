"""MP4 flythrough of Omashu (earth spec 4 rendering note: "Run render_flythrough.py on the mountain
city as a whole; a terraced hillside city is exactly the kind of build that audits clean building
by building and reads as chaos in motion").

    python build_scripts/earth/render_omashu_flythrough.py --probe      # 4 stills, check first
    python build_scripts/earth/render_omashu_flythrough.py --out .superpowers/sdd/phase-3/renders/omashu_flythrough.mp4

build_scripts/render_flythrough.py is the shared copy (identical to Plan 1E's, never edited here).
Its camera path is Diagon Alley's street dolly, which means nothing on a spire, so this script
supplies earth's own path and hands it to that file's page driver, render_flythrough._run(),
unchanged. The template must already be exported into the textured viewer's build dir
(export_assets.py) -- and checked for missing textures with build_scripts/render_textured.py,
because _run's own __missing check never fires (Sets serialise as {}; Plan 1E deferred finding).

Frames land in build/video/frames/f%05d.png; the MP4 goes to --out.
"""
import argparse
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(HERE))          # build_scripts/
import render_flythrough as rf                     # noqa: E402

# Keep in step with generate_omashu.py
C, GRADE, T3 = 52, 24, 36
GATE1_Z = 26


def smoothstep(a, b, t):
    t = max(0.0, min(1.0, t))
    return a + (b - a) * t * t * (3.0 - 2.0 * t)


def build_path(frames):
    """A: one full descending orbit of the whole city (establishing, gorge and rim included).
    B: drop in over the rim on the north side and come down the bridge to gate 1.
    C: rise over the gate and the terraces toward the palace on the tallest hill."""
    path = []
    a_end, b_end = int(frames * 0.5), int(frames * 0.78)
    for i in range(frames):
        if i < a_end:
            t = i / float(max(1, a_end - 1))
            ang = -math.pi / 2 + 2 * math.pi * t
            radius = smoothstep(95.0, 70.0, t)
            eye = (C + radius * math.cos(ang), smoothstep(80.0, 55.0, t), C + radius * math.sin(ang))
            pivot = (C, T3, C + 4)
        elif i < b_end:
            t = (i - a_end) / float(max(1, b_end - a_end - 1))
            eye = (C, smoothstep(55.0, GRADE + 4.0, t), smoothstep(-25.0, GATE1_Z - 14.0, t))
            pivot = (C, GRADE + 6.0, GATE1_Z)
        else:
            t = (i - b_end) / float(max(1, frames - b_end - 1))
            eye = (C, smoothstep(GRADE + 4.0, T3 + 26.0, t), smoothstep(GATE1_Z - 14.0, GATE1_Z + 2.0, t))
            pivot = (C, smoothstep(GRADE + 6.0, T3 + 8.0, t), smoothstep(GATE1_Z, 62.0, t))
        path.append((eye, pivot))
    return path


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--nbt', default='omashu.nbt')
    ap.add_argument('--out')
    ap.add_argument('--width', type=int, default=1280)
    ap.add_argument('--height', type=int, default=720)
    ap.add_argument('--fps', type=int, default=24)
    ap.add_argument('--seconds', type=float, default=16.0)
    ap.add_argument('--port', type=int, default=8749)
    ap.add_argument('--probe', action='store_true', help='render 4 stills only')
    args = ap.parse_args()
    if not os.path.exists(os.path.join(rf.VIEWER, args.nbt)):
        sys.exit('export %s into %s first (export_assets.py)' % (args.nbt, rf.VIEWER))
    frames = int(args.seconds * args.fps)
    path = build_path(frames)
    if args.probe:
        path = [path[int(frames * f)] for f in (0.10, 0.40, 0.65, 0.95)]
    return rf._run(args, path, None)


if __name__ == '__main__':
    raise SystemExit(main())
