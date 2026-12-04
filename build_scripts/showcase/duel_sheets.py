#!/usr/bin/env python3
"""10 fps contact sheets of a recorded duel (run/showcase/scene_<name>/primary_tap).

  python3 build_scripts/showcase/duel_sheets.py scene_duel_agni_kai OUT_PREFIX [--from K] [--to K] [--per 30]
         [--cols 5] [--tile 320] [--crop x0,y0,x1,y1] [--off N]

Frames are rendered 3 per game tick (60 per second); a 10 fps sheet takes every 6th frame (every 2nd tick).
Each tile is labelled with the script tick k of the duel (capture tick minus 16, minus --off). The sheets are JPEG
(quality 80), at most 1600 px wide.
"""
import argparse
import json
import os
import sys

from PIL import Image, ImageDraw


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("scene")
    ap.add_argument("out_prefix")
    ap.add_argument("--root", default="run/showcase")
    ap.add_argument("--from", dest="k0", type=int, default=0)
    ap.add_argument("--to", dest="k1", type=int, default=10 ** 6)
    ap.add_argument("--per", type=int, default=30, help="tiles per sheet")
    ap.add_argument("--cols", type=int, default=5)
    ap.add_argument("--tile", type=int, default=320, help="tile width in px")
    ap.add_argument("--crop", default="0,0.18,1,0.82", help="fractions x0,y0,x1,y1 of the frame")
    ap.add_argument("--off", type=int, default=0, help="capture ticks between frame tick 16 and the script's k = 0")
    ap.add_argument("--step", type=int, default=2, help="ticks between tiles (2 = 10 fps)")
    a = ap.parse_args()

    take = os.path.join(a.root, a.scene, "primary_tap")
    meta = json.load(open(os.path.join(take, "meta.json")))
    frames = meta["frames"]
    by_tick = {}
    for f in frames:
        by_tick.setdefault(f["tick"], f["i"])  # first frame of each tick (partial 0)
    cx0, cy0, cx1, cy1 = [float(v) for v in a.crop.split(",")]
    w, h = meta["width"], meta["height"]
    box = (int(cx0 * w), int(cy0 * h), int(cx1 * w), int(cy1 * h))
    tw = a.tile
    th = int(tw * (box[3] - box[1]) / (box[2] - box[0]))
    ticks = sorted(by_tick)
    first_k = max(a.k0, ticks[0] - 16 - a.off)
    last_k = min(a.k1, ticks[-1] - 16 - a.off)
    ks = list(range(first_k, last_k + 1, a.step))
    sheets = [ks[i:i + a.per] for i in range(0, len(ks), a.per)]
    for n, chunk in enumerate(sheets, 1):
        rows = (len(chunk) + a.cols - 1) // a.cols
        sheet = Image.new("RGB", (a.cols * tw, rows * th), (20, 20, 20))
        for j, k in enumerate(chunk):
            tick = k + 16 + a.off
            idx = by_tick.get(tick)
            if idx is None:
                continue
            img = Image.open(os.path.join(take, "frame_%05d.png" % idx)).convert("RGB").crop(box).resize((tw, th), Image.LANCZOS)
            d = ImageDraw.Draw(img)
            d.rectangle((0, 0, 52, 14), fill=(0, 0, 0))
            d.text((3, 2), "k=%d" % k, fill=(255, 255, 255))
            sheet.paste(img, ((j % a.cols) * tw, (j // a.cols) * th))
        out = "%s_%d.jpg" % (a.out_prefix, n)
        sheet.save(out, "JPEG", quality=80)
        print(out, "k %d..%d" % (chunk[0], chunk[-1]), sheet.size)


if __name__ == "__main__":
    sys.exit(main())
