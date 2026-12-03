#!/usr/bin/env python3
"""Turn ability-recorder takes into media an agent (or a person) can watch.

    python3 build_scripts/showcase/make_media.py run/showcase [--status run/showcase/_status.json]
                                                              [--take fire_fists/primary_tap ...]

For every take directory (one holding meta.json and frame_NNNNN.png, written by /bending showcase):
  <take>/<family>_<variant>.mp4   H.264 at the take's own fps (true game speed under lockstep)
  <take>/contact.png              4 x 5 grid of evenly spaced frames from just before the windup to
                                  the end, each labelled with its game tick and time; the windup,
                                  release and first-impact frames are always included and marked
  <take>/contact_caster.png       the same frames cut to a steady close-up of the caster (from the
                                  caster box the client projects per frame), for reading the pose
For every family with at least one take processed:
  <family>/index.png              one row per take: windup, release, and three moments after it

Which takes: those listed in --status (a run's _status.json), or the --take paths, or else every
take under the root. Needs Pillow and ffmpeg on PATH. Exit code 1 if any take could not be built.
"""
import argparse
import json
import os
import shutil
import subprocess
import sys

from PIL import Image, ImageDraw, ImageFont

SHEET_WIDTH = 1600
COLS, ROWS = 4, 5
# Close-up crop height as a multiple of the caster box (hitbox + arm margin) height.
CLOSE_UP_SCALE = 1.4
# Per-family close-up framing {family short id: (scale, centre shift down as a fraction of the caster box height)}:
# the air scooter's ball (about a block) and its ground shadow sit under the rider's feet, below the caster box.
CLOSE_UP_FRAMING = {"air_scooter": (2.0, 0.35)}
FONT_PATHS = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
    "C:/Windows/Fonts/arial.ttf",
]
BOLD_PATHS = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    "C:/Windows/Fonts/arialbd.ttf",
]
EVENT_COLOURS = {"windup": (255, 196, 0), "release": (255, 64, 64), "impact": (80, 200, 255)}


def font(size, bold=False):
    for p in (BOLD_PATHS if bold else FONT_PATHS):
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default(size=size)


def load_meta(take_dir):
    with open(os.path.join(take_dir, "meta.json"), encoding="utf-8") as f:
        return json.load(f)


def frame_path(take_dir, i):
    return os.path.join(take_dir, "frame_%05d.png" % i)


def frame_time(fr):
    return fr["tick"] + fr["partial"]


def event_frames(meta):
    """Map event name -> index of the first frame at or after that event's tick (partial 0)."""
    frames = meta["frames"]
    out = {}
    for name in ("windup", "release", "impact"):
        tick = meta.get("events", {}).get(name + "_tick")
        if tick is None or tick < 0:
            continue
        for fr in frames:
            if frame_time(fr) >= tick:
                out[name] = fr["i"]
                break
    return out


def pick_frames(meta, count):
    """Evenly spaced frame indices from just before the windup to the end; key moments forced in."""
    frames = meta["frames"]
    n = len(frames)
    if n == 0:
        return []
    events = event_frames(meta)
    fpt = max(1, meta.get("frames_per_tick") or 1)
    start = max(0, events.get("windup", 0) - 4 * fpt)
    span = n - 1 - start
    picks = sorted({start + round(span * k / (count - 1)) for k in range(count)}) if span > 0 else [0]
    for name in ("windup", "release", "impact"):
        if name not in events:
            continue
        idx = events[name]
        if idx in picks:
            continue
        # replace the nearest pick that is not itself a key moment
        keys = set(events.values())
        candidates = [p for p in picks if p not in keys]
        if not candidates:
            picks.append(idx)
        else:
            nearest = min(candidates, key=lambda p: abs(p - idx))
            picks[picks.index(nearest)] = idx
        picks = sorted(set(picks))
    return picks


def label_for(meta, i, events):
    fr = meta["frames"][i]
    t = frame_time(fr)
    tags = [name.upper() for name, idx in events.items() if idx == i]
    rel = meta.get("events", {}).get("release_tick")
    rel_txt = ""
    if rel is not None and rel >= 0:
        rel_txt = "  (%+.2fs)" % ((t - rel) / 20.0)
    return "tick %.2f%s" % (t, rel_txt), tags


def cell_image(take_dir, i, w, h, crop=None):
    with Image.open(frame_path(take_dir, i)) as im:
        im = im.convert("RGB")
        if crop is not None:
            im = im.crop(crop)
        return im.resize((w, h), Image.LANCZOS)


def caster_crops(meta):
    """Per frame, a fixed-size box (same scale for the whole take) centred on the caster, or None.

    The client writes each frame's projected caster box (hitbox plus an arm margin); the crop is
    CLOSE_UP_SCALE times the take's median box height, at the frame's aspect ratio, clamped inside the frame.
    """
    fw, fh = meta["width"], meta["height"]
    heights = sorted(f["caster_box"][3] - f["caster_box"][1] for f in meta["frames"] if "caster_box" in f)
    if not heights:
        return None
    scale, drop = CLOSE_UP_FRAMING.get(str(meta.get("family", "")).split(":")[-1], (CLOSE_UP_SCALE, 0.0))
    ch = min(fh, max(48, int(heights[len(heights) // 2] * scale)))
    cw = min(fw, int(ch * fw / fh))
    ch = int(cw * fh / fw)
    crops = []
    last = None
    for f in meta["frames"]:
        box = f.get("caster_box") or last
        last = box
        if box is None:
            crops.append(None)
            continue
        cx = (box[0] + box[2]) / 2
        cy = (box[1] + box[3]) / 2 + drop * (box[3] - box[1])
        x0 = int(min(max(0, cx - cw / 2), fw - cw))
        y0 = int(min(max(0, cy - ch / 2), fh - ch))
        crops.append((x0, y0, x0 + cw, y0 + ch))
    return crops


def draw_cell(sheet, draw, take_dir, meta, i, events, x, y, w, h, variant_txt, crop=None):
    sheet.paste(cell_image(take_dir, i, w, h, crop), (x, y))
    text, tags = label_for(meta, i, events)
    f = font(17, bold=True)
    small = font(15)
    bar_h = 26
    draw.rectangle([x, y + h - bar_h, x + w, y + h], fill=(0, 0, 0))
    draw.text((x + 6, y + h - bar_h + 4), text, font=f, fill=(255, 255, 255))
    vw = draw.textlength(variant_txt, font=small)
    draw.text((x + w - vw - 6, y + h - bar_h + 5), variant_txt, font=small, fill=(200, 200, 200))
    if tags:
        colour = EVENT_COLOURS[tags[0].lower()]
        for k in range(4):
            draw.rectangle([x + k, y + k, x + w - 1 - k, y + h - 1 - k], outline=colour)
        tag = " + ".join(tags)
        tw = draw.textlength(tag, font=f)
        draw.rectangle([x + 4, y + 4, x + 14 + tw, y + 30], fill=colour)
        draw.text((x + 9, y + 7), tag, font=f, fill=(0, 0, 0))


def header_lines(meta):
    ev = meta.get("events", {})
    profile = meta.get("stage_profile") or ""
    if profile.startswith("scene:"):  # an NPC scene is not an ability take: name the scene, not its carrier ability
        l1 = "scene %s   (%d ticks)" % (profile[len("scene:"):], meta["game_ticks"])
    else:
        l1 = "%s   %s   hold %s (%d ticks)" % (meta["ability"], meta["variant"].upper(), meta["hold"],
                                              meta["hold_ticks"])
    l2 = ("%d frames, %d game ticks, %.0f fps playback (%s)   windup t%s  release t%s  impact %s"
          % (meta["frame_count"], meta["game_ticks"], meta["fps"],
             "lockstep %d frames/tick" % meta["frames_per_tick"] if meta["lockstep"] else "wall clock",
             ev.get("windup_tick", "-"), ev.get("release_tick", "-"),
             ("t%s" % ev["impact_tick"]) if "impact_tick" in ev else "none seen"))
    bar = meta.get("action_bar") or []
    if profile.startswith("scene:"):  # the carrier ability's "not learned" line is the recorder's, not the scene's
        bar = [b for b in bar if "not learned" not in b]
    l3 = ("action bar: " + " | ".join(bar)) if bar else ""
    return [l1, l2, l3] if l3 else [l1, l2]


def contact_sheet(take_dir, meta, out_path, close_up=False):
    crops = caster_crops(meta) if close_up else None
    if close_up and crops is None:
        return False
    picks = pick_frames(meta, COLS * ROWS)
    if not picks:
        raise RuntimeError("no frames")
    events = event_frames(meta)
    w = SHEET_WIDTH // COLS
    h = round(w * meta["height"] / meta["width"])
    lines = header_lines(meta)
    if close_up:
        lines[0] += "   [caster close-up]"
    head_h = 16 + 30 * len(lines)
    rows = (len(picks) + COLS - 1) // COLS
    sheet = Image.new("RGB", (SHEET_WIDTH, head_h + rows * h), (24, 24, 24))
    draw = ImageDraw.Draw(sheet)
    for k, line in enumerate(lines):
        draw.text((10, 8 + 30 * k), line, font=font(22 if k == 0 else 17, bold=(k == 0)),
                  fill=(255, 255, 255) if k == 0 else (210, 210, 210))
    variant_txt = "%s %s" % (meta["variant"], meta["hold"])
    for n, i in enumerate(picks):
        x = (n % COLS) * w
        y = head_h + (n // COLS) * h
        draw_cell(sheet, draw, take_dir, meta, i, events, x, y, w, h, variant_txt,
                  crops[i] if crops else None)
    sheet.save(out_path, optimize=True)
    return True


def make_video(take_dir, meta, out_path):
    fps = meta["fps"] if meta["fps"] > 0 else 20
    cmd = ["ffmpeg", "-y", "-loglevel", "error", "-framerate", "%.4f" % fps,
           "-i", os.path.join(take_dir, "frame_%05d.png"),
           "-vf", "scale=trunc(iw/2)*2:trunc(ih/2)*2", "-c:v", "libx264", "-preset", "veryfast",
           "-crf", "20", "-pix_fmt", "yuv420p", "-movflags", "+faststart", out_path]
    subprocess.run(cmd, check=True)


def index_moments(meta):
    """Frame indices for the family index: windup, release, then 4, 12 and 30 ticks after it."""
    events = event_frames(meta)
    frames = meta["frames"]
    n = len(frames)
    rel_tick = meta.get("events", {}).get("release_tick", 0)
    out = [("windup", events.get("windup", 0)), ("release", events.get("release", 0))]
    for dt in (4, 12, 30):
        target = rel_tick + dt
        idx = next((fr["i"] for fr in frames if frame_time(fr) >= target), n - 1)
        out.append(("+%dt" % dt, idx))
    return out


def family_index(family_dir, takes, out_path):
    cols = 5
    w = SHEET_WIDTH // cols
    first = takes[0][1]
    h = round(w * first["height"] / first["width"])
    label_h = 30
    head_h = 50
    sheet = Image.new("RGB", (SHEET_WIDTH, head_h + len(takes) * (h + label_h)), (24, 24, 24))
    draw = ImageDraw.Draw(sheet)
    draw.text((10, 12), "%s - %d takes (columns: windup, release, +4, +12, +30 ticks)"
              % (first["family"], len(takes)), font=font(22, bold=True), fill=(255, 255, 255))
    for r, (take_dir, meta) in enumerate(takes):
        y = head_h + r * (h + label_h)
        bar = meta.get("action_bar") or []
        info = "%s  %s %s  impact: %s%s" % (meta["ability"], meta["variant"], meta["hold"],
                                             "yes" if "impact_tick" in meta.get("events", {}) else "no",
                                             ("   action bar: " + " | ".join(bar)) if bar else "")
        draw.text((8, y + 5), info, font=font(17, bold=True), fill=(255, 220, 120))
        for c, (name, i) in enumerate(index_moments(meta)):
            x = c * w
            sheet.paste(cell_image(take_dir, i, w, h), (x, y + label_h))
            fr = meta["frames"][i]
            txt = "%s  t%.2f" % (name, frame_time(fr))
            draw.rectangle([x, y + label_h, x + 8 + draw.textlength(txt, font=font(15)), y + label_h + 22],
                           fill=(0, 0, 0))
            draw.text((x + 4, y + label_h + 3), txt, font=font(15), fill=(255, 255, 255))
    sheet.save(out_path, optimize=True)


def find_takes(root):
    out = []
    for dirpath, _dirs, files in os.walk(root):
        if "meta.json" in files:
            out.append(os.path.relpath(dirpath, root))
    return sorted(out)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("root", help="the showcase output directory (run/showcase)")
    ap.add_argument("--status", help="a run's _status.json: process only its takes")
    ap.add_argument("--take", action="append", default=[], help="a take directory relative to root")
    ap.add_argument("--no-video", action="store_true", help="contact sheets only")
    args = ap.parse_args()

    if not args.no_video and shutil.which("ffmpeg") is None:
        print("make_media: ffmpeg is not on PATH", file=sys.stderr)
        return 2

    if args.take:
        takes = args.take
    elif args.status:
        with open(args.status, encoding="utf-8") as f:
            status = json.load(f)
        takes = [t["dir"] for t in status.get("takes", []) if t.get("ok") and t.get("dir")]
    else:
        takes = find_takes(args.root)

    failures = 0
    by_family = {}
    for rel in takes:
        take_dir = os.path.join(args.root, rel)
        try:
            meta = load_meta(take_dir)
            if not meta["frames"]:
                raise RuntimeError("take has no frames")
            name = "%s_%s" % (os.path.basename(os.path.dirname(take_dir.rstrip("/"))),
                              os.path.basename(take_dir.rstrip("/")))
            sheet = os.path.join(take_dir, "contact.png")
            contact_sheet(take_dir, meta, sheet)
            contact_sheet(take_dir, meta, os.path.join(take_dir, "contact_caster.png"), close_up=True)
            if not args.no_video:
                make_video(take_dir, meta, os.path.join(take_dir, name + ".mp4"))
            by_family.setdefault(os.path.dirname(take_dir.rstrip("/")), []).append((take_dir, meta))
            print("make_media: %s -> %s" % (rel, sheet))
        except Exception as e:  # keep going: one broken take must not hide the others
            failures += 1
            print("make_media: FAILED %s: %s" % (rel, e), file=sys.stderr)

    for family_dir, fam_takes in sorted(by_family.items()):
        # include the family's other takes already on disk, so the index covers every variant
        known = {os.path.normpath(d) for d, _ in fam_takes}
        for sub in sorted(os.listdir(family_dir)):
            d = os.path.join(family_dir, sub)
            if os.path.normpath(d) not in known and os.path.isfile(os.path.join(d, "meta.json")):
                try:
                    m = load_meta(d)
                    if m["frames"]:
                        fam_takes.append((d, m))
                except Exception:
                    pass
        order = {"primary": 0, "modifier": 1, "shift": 2}
        fam_takes.sort(key=lambda t: (order.get(t[1]["variant"], 9), t[1]["hold"] != "tap"))
        out = os.path.join(family_dir, "index.png")
        try:
            family_index(family_dir, fam_takes, out)
            print("make_media: index %s" % out)
        except Exception as e:
            failures += 1
            print("make_media: FAILED index %s: %s" % (family_dir, e), file=sys.stderr)

    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
