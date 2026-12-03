#!/usr/bin/env python3
"""Cut recorder takes into a game trailer: 1920x1080 30 fps H.264 + AAC MP4, plus a 720p copy.

    python3 build_scripts/trailer/build_trailer.py [--shotlist shotlist.json] [--root run/showcase]
                                                   [--out-dir run/trailer] [--no-grade] [--no-720]
    python3 build_scripts/trailer/build_trailer.py --selftest      # synthetic takes, ~15 s trailer

shotlist.json (see README.md):
  {"fps": 30, "grade": true, "ambience_db": -30, "stingers": [...], "shots": [...]}
  shot : {"take": "fire_fists/primary_tap", "in": -0.4, "out": 1.6, "speed": 0.5, "zoom": "in"|"out",
          "crop": {"cx": 0.4, "cy": 0.55, "w": 0.6}, "crop_end": {...}, "freeze_end": 1.0,
          "sounds": [{"file": "fire/fire_fists_release.ogg", "at": 0.0, "gain_db": -3}], "section": "FIRE"}
         in/out are seconds relative to the take's release tick (20 ticks = 1 s of game time).
  card : {"card": "title"|"section"|"end", "text": "FIRE", "sub": "...", "dur": 1.2, "accent": "#ff5a1f"}
  stinger: {"file": "whoosh", "at_shot": 3, "offset": -0.2, "gain_db": -6}   (or "at_time": seconds)
Needs Pillow and ffmpeg/ffprobe on PATH. Stingers come from stingers/*.mp3 (see gen_stingers.py).
"""
import argparse
import glob
import json
import math
import os
import re
import shutil
import subprocess
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(os.path.dirname(HERE))
SOUNDS_DIR = os.path.join(REPO, "src", "main", "resources", "assets", "avatarbending", "sounds")
STINGER_DIR = os.path.join(HERE, "stingers")
W, H, FPS, SR = 1920, 1080, 30, 48000
TICKS_PER_SEC = 20.0
CARD_FADE = 8       # frames: card fades from/to black
CARD_FLOOR = 6      # cards fade from/to about 40 %, never to black
SHOT_FADE = 6       # frames: shot next to a card dips to/from black
MAIN_FADE = 0.5     # seconds: from black at the start, to black at the end
TARGET_LUFS = -16.0
GRADE = "eq=contrast=1.06:saturation=1.12"
SERIF = ["/usr/share/fonts/truetype/liberation/LiberationSerif-Bold.ttf",
         "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"]
SANS = ["/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"]
SANS_BOLD = ["/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
             "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"]
ACCENTS = {"FIRE": "#ff5a1f", "WATER": "#3aa0ff", "EARTH": "#5fbf3a", "AIR": "#f2c14e",
           "THE WORLD": "#c8962a"}
DEFAULT_ACCENT = "#f2c14e"


def run(cmd, capture=False):
    r = subprocess.run(cmd, capture_output=True, text=True)
    if r.returncode != 0:
        sys.exit("command failed: %s\n%s" % (" ".join(cmd[:6]) + " ...", r.stderr[-1500:]))
    return r.stderr if capture else None


def ffmpeg(*args, capture=False):
    return run(["ffmpeg", "-y", "-hide_banner", "-loglevel", "error" if not capture else "info", *args], capture)


def font(paths, size):
    for p in paths:
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default(size=size)


# ---------------------------------------------------------------- takes
class Take:
    def __init__(self, path):
        self.path = path
        with open(os.path.join(path, "meta.json"), encoding="utf-8") as f:
            self.meta = json.load(f)
        self.fps = float(self.meta["fps"])
        ev = self.meta.get("events", {})
        self.release = ev.get("release_tick")
        if self.release is None or self.release < 0:
            sys.exit("take %s has no release tick" % path)
        self.frames = self.meta["frames"]

    def rel(self, fr):
        """Seconds of game time relative to release."""
        return (fr["tick"] + fr.get("partial", 0.0) - self.release) / TICKS_PER_SEC

    def select(self, t_in, t_out, freeze_end=0.0):
        """Frame list for [t_in, t_out] (s rel. release). Times outside the recording clamp to the first/last
        frame (repeated to fill the span); freeze_end holds the last frame. Returns (frames, first_rel)."""
        sel = [fr for fr in self.frames if t_in - 1e-6 <= self.rel(fr) <= t_out + 1e-6]
        if not sel:
            sel = [self.frames[0] if t_out < self.rel(self.frames[0]) else self.frames[-1]]
        pad_head = max(0, round((self.rel(sel[0]) - t_in) * self.fps)) if sel[0] is self.frames[0] else 0
        pad_tail = max(0, round((t_out - self.rel(sel[-1])) * self.fps)) if sel[-1] is self.frames[-1] else 0
        pad_tail += round(freeze_end * self.fps)
        first_rel = self.rel(sel[0]) - pad_head / self.fps
        return [sel[0]] * pad_head + sel + [sel[-1]] * pad_tail, first_rel

    def frame_file(self, fr):
        return os.path.join(self.path, "frame_%05d.png" % fr["i"])


# ---------------------------------------------------------------- cards
def hex_rgb(s):
    s = s.lstrip("#")
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def tracked_width(draw, text, fnt, tracking):
    return sum(draw.textlength(c, font=fnt) for c in text) + tracking * (len(text) - 1)


def draw_tracked(img, text, fnt, cy, tracking, fill, shadow=True):
    """Centre `text` horizontally at vertical centre cy, letter-spaced; returns the text's bottom y."""
    d = ImageDraw.Draw(img)
    w = tracked_width(d, text, fnt, tracking)
    asc, desc = fnt.getmetrics()
    x, y = (W - w) / 2, cy - (asc + desc) / 2
    if shadow:
        layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
        sd = ImageDraw.Draw(layer)
        cx = x
        for c in text:
            sd.text((cx + 3, y + 5), c, font=fnt, fill=(0, 0, 0, 200))
            cx += sd.textlength(c, font=fnt) + tracking
        layer = layer.filter(ImageFilter.GaussianBlur(8))
        img.paste(layer, (0, 0), layer)
        d = ImageDraw.Draw(img)
    for c in text:
        d.text((x, y), c, font=fnt, fill=fill)
        x += d.textlength(c, font=fnt) + tracking
    return y + asc + desc


def card_background(still):
    """Darkened, blurred still (or a deep gradient) with a soft vignette, 1920x1080 RGB."""
    if still is not None:
        with Image.open(still) as im:
            im = im.convert("RGB")
            scale = max(W / im.width, H / im.height)
            im = im.resize((round(im.width * scale), round(im.height * scale)), Image.LANCZOS)
            left, top = (im.width - W) // 2, (im.height - H) // 2
            bg = im.crop((left, top, left + W, top + H)).filter(ImageFilter.GaussianBlur(28))
        bg = Image.eval(bg, lambda v: int(v * 0.30))
    else:
        bg = Image.new("RGB", (W, H))
        px = bg.load()
        for y in range(H):
            v = int(16 - 8 * y / H)
            for x in range(0, W, 1):
                px[x, y] = (v, v + 1, v + 4)
    # vignette: radial mask built small and scaled up
    small = Image.new("L", (96, 54))
    sp = small.load()
    for y in range(54):
        for x in range(96):
            r = math.hypot((x - 47.5) / 48, (y - 26.5) / 27)
            sp[x, y] = int(255 * min(1.0, max(0.0, 1.15 - 0.62 * r * r)))
    mask = small.resize((W, H), Image.BICUBIC)
    return Image.composite(bg, Image.new("RGB", (W, H), (0, 0, 0)), mask)


def render_card(entry, still, path):
    kind = entry["card"]
    text = entry.get("text") or {"title": "Avatar: Bending Arts", "end": "Avatar: Bending Arts"}.get(kind, "")
    sub = entry.get("sub") or ("Forge 1.20.1" if kind == "end" else "")
    accent = hex_rgb(entry.get("accent") or ACCENTS.get(text.upper(), DEFAULT_ACCENT))
    img = card_background(still).convert("RGBA")
    white, grey = (244, 241, 234, 255), (190, 190, 196, 255)
    if kind == "section":
        fnt = font(SANS_BOLD, 168)
        bottom = draw_tracked(img, text.upper(), fnt, H * 0.47, 34, white)
        line_y, line_w = bottom + 36, 300
    else:
        size = 132 if len(text) < 26 else 100
        fnt = font(SERIF, size)
        bottom = draw_tracked(img, text, fnt, H * (0.44 if sub else 0.48), 5, white)
        line_y, line_w = bottom + 34, 460
    # thin accent line with a soft glow
    glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.rectangle([(W - line_w) // 2, line_y - 2, (W + line_w) // 2, line_y + 2], fill=accent + (210,))
    glow = glow.filter(ImageFilter.GaussianBlur(10))
    img.alpha_composite(glow)
    d = ImageDraw.Draw(img)
    d.rectangle([(W - line_w) // 2, line_y - 1, (W + line_w) // 2, line_y + 1], fill=accent + (255,))
    if sub:
        draw_tracked(img, sub.upper(), font(SANS, 38), line_y + 78, 12, grey, shadow=False)
    img.convert("RGB").save(path)


# ---------------------------------------------------------------- shots

def crop_box(spec, fw, fh):
    """16:9 window (fractions of the frame) -> clamped pixel box (x0, y0, x1, y1)."""
    ww = min(fw, max(16.0, float(spec.get("w", 1.0)) * fw))
    wh = ww * 9 / 16
    if wh > fh:
        wh, ww = fh, fh * 16 / 9
    x0 = min(max(float(spec.get("cx", 0.5)) * fw - ww / 2, 0), fw - ww)
    y0 = min(max(float(spec.get("cy", 0.5)) * fh - wh / 2, 0), fh - wh)
    return (x0, y0, x0 + ww, y0 + wh)


def lerp_box(a, b, t):
    return tuple(x + (y - x) * t for x, y in zip(a, b))


def render_crops(paths, entry, out_dir):
    """Per-frame lanczos crop to 1920x1080, moving from crop to crop_end (ease-in-out) if given."""
    c0 = entry.get("crop") or {}
    c1 = entry.get("crop_end") or c0
    os.makedirs(out_dir, exist_ok=True)
    out, cache = [], {}
    for k, src in enumerate(paths):
        if src not in cache:
            cache[src] = Image.open(src).convert("RGB")
        im = cache[src]
        u = k / max(1, len(paths) - 1)
        e = u * u * (3 - 2 * u)
        box = lerp_box(crop_box(c0, im.width, im.height), crop_box(c1, im.width, im.height), e)
        dst = os.path.join(out_dir, "c%05d.png" % k)
        im.resize((W, H), Image.LANCZOS, box=box).save(dst)
        out.append(dst)
    return out

def fade_in_f(n, k=1):
    """Fade in over n frames that never shows a fully black frame (first frame at k/(n+k))."""
    return "setpts=PTS+%d/(%d*TB),fade=t=in:st=0:d=%.5f,setpts=PTS-%d/(%d*TB)" % (k, FPS, (n + k) / FPS, k, FPS)


def fade_out_f(total_frames, n, k=1):
    """Fade out over the last n frames that never reaches fully black (last frame at (k+1)/(n+k))."""
    return "fade=t=out:st=%.5f:d=%.5f" % ((total_frames - n) / FPS, (n + k) / FPS)


def render_shot(take, entry, grade, out_path, fade_in, fade_out):
    """Encode one shot to a 30 fps 1080p intermediate. Returns (frames, first rel time, frame list)."""
    speed = float(entry.get("speed", 1.0))
    sel, first_rel = take.select(float(entry["in"]), float(entry["out"]), float(entry.get("freeze_end", 0)))
    paths = [take.frame_file(fr) for fr in sel]
    if entry.get("crop") or entry.get("crop_end"):
        paths = render_crops(paths, entry, out_path + "_crops")
    src_rate = take.fps * speed
    n_out = max(1, round(len(sel) / src_rate * FPS))
    listing = out_path + ".txt"
    with open(listing, "w", encoding="utf-8") as f:
        for pth in paths:
            f.write("file '%s'\nduration %.6f\n" % (pth.replace("'", "'\\''"), 1.0 / src_rate))
        f.write("file '%s'\n" % paths[-1].replace("'", "'\\''"))
    fit = "scale=%d:%d:force_original_aspect_ratio=decrease,pad=%d:%d:(ow-iw)/2:(oh-ih)/2:black"
    vf = ["fps=%d" % FPS]
    zoom = entry.get("zoom")
    if zoom in ("in", "out"):
        z = "1+0.07*on/%d" % n_out if zoom == "in" else "1.07-0.07*on/%d" % n_out
        vf += [fit % (W * 2, H * 2, W * 2, H * 2),
               "zoompan=z='%s':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':d=1:s=%dx%d:fps=%d" % (z, W, H, FPS)]
    else:
        vf.append(fit % (W, H, W, H))
    if grade:
        vf.append(GRADE)
    if fade_in:
        vf.append(fade_in_f(fade_in))
    if fade_out:
        vf.append(fade_out_f(n_out, fade_out))
    vf += ["tpad=stop_mode=clone:stop=%d" % FPS, "setsar=1", "format=yuv420p"]
    ffmpeg("-f", "concat", "-safe", "0", "-i", listing, "-vf", ",".join(vf), "-frames:v", str(n_out),
           "-r", str(FPS), "-c:v", "libx264", "-preset", "veryfast", "-crf", "14", "-an", out_path)
    os.remove(listing)
    shutil.rmtree(out_path + "_crops", ignore_errors=True)
    return n_out, first_rel, sel


def render_card_video(png, n, fade_in, fade_out, out_path):
    vf = []
    if fade_in:
        vf.append(fade_in_f(fade_in, CARD_FLOOR))  # cards are dark: keep the dip well above black
    if fade_out:
        vf.append(fade_out_f(n, fade_out, CARD_FLOOR))
    vf += ["setsar=1", "format=yuv420p"]
    ffmpeg("-loop", "1", "-framerate", str(FPS), "-i", png, "-vf", ",".join(vf), "-frames:v", str(n),
           "-c:v", "libx264", "-preset", "veryfast", "-crf", "14", "-an", out_path)


# ---------------------------------------------------------------- audio
def resolve_audio(name, base_dir):
    cands = [name, os.path.join(base_dir, name)]
    if not os.path.splitext(name)[1]:
        cands += [c + ext for c in list(cands) for ext in (".ogg", ".mp3")]
    for c in cands:
        if os.path.isfile(c):
            return c
    hits = glob.glob(os.path.join(base_dir, "**", os.path.basename(name) + "*"), recursive=True) \
        if base_dir == SOUNDS_DIR else []
    return hits[0] if hits else None


def build_audio(events, total, ambience_db, work, out_wav):
    """events: [(path, start_seconds, gain_db)] -> mixed, loudness-normalised 48 kHz stereo wav."""
    inputs, chains, labels = [], [], []
    # ambience: two decorrelated brown-noise layers, low-passed, slow volume swell
    for k, (lp, period, seed) in enumerate(((520, 11.0, 7), (1400, 7.0, 13))):
        inputs += ["-f", "lavfi", "-t", "%.3f" % total,
                   "-i", "anoisesrc=color=brown:sample_rate=%d:amplitude=0.6:seed=%d" % (SR, seed)]
        lab = "amb%d" % k
        chains.append("[%d:a]highpass=f=45,lowpass=f=%d,volume='0.55+0.45*sin(2*PI*t/%.1f+%d)':eval=frame,"
                      "volume=%.1fdB,aformat=sample_fmts=fltp:channel_layouts=mono[%s]"
                      % (k, lp, period, k * 2, ambience_db - (6 if k else 0), lab))
    chains.append("[amb0][amb1]amix=inputs=2:normalize=0,aformat=channel_layouts=stereo[ambience]")
    labels.append("[ambience]")
    for path, start, gain in events:
        inputs += ["-i", path]
    n_amb = 2
    for j, (path, start, gain) in enumerate(events):
        i = n_amb + j
        trim = "atrim=start=%.3f,asetpts=PTS-STARTPTS," % -start if start < 0 else ""
        delay = int(round(max(start, 0) * 1000))
        chains.append("[%d:a]aformat=sample_rates=%d:channel_layouts=stereo,%svolume=%.1fdB,adelay=%d|%d[c%d]"
                      % (i, SR, trim, gain, delay, delay, j))
        labels.append("[c%d]" % j)
    chains.append("%samix=inputs=%d:normalize=0:duration=longest,atrim=0:%.3f,apad=whole_dur=%.3f[mix]"
                  % ("".join(labels), len(labels), total, total))
    raw = os.path.join(work, "mix_raw.wav")
    ffmpeg(*inputs, "-filter_complex", ";".join(chains), "-map", "[mix]", "-ar", str(SR), "-ac", "2", "-c:a", "pcm_f32le", raw)
    # normalise to -16 LUFS: measure integrated loudness (EBU R128, same gating as ebur128), apply the exact
    # gain, then a look-ahead limiter at -1 dBFS (loudnorm's own estimate drifts ~2 LU on short mixes)
    log = ffmpeg("-i", raw, "-af", "ebur128=peak=true", "-f", "null", "-", capture=True)
    lufs = float(re.findall(r"^\s+I:\s+(-?[\d.]+) LUFS", log[log.rindex("Summary"):], re.M)[0])
    gain = TARGET_LUFS - lufs
    ffmpeg("-i", raw, "-af", "volume=%.2fdB,alimiter=limit=0.89:attack=3:release=80:level=disabled,"
           "afade=t=in:d=%.2f,afade=t=out:st=%.3f:d=%.2f" % (gain, MAIN_FADE, total - MAIN_FADE, MAIN_FADE),
           "-ar", str(SR), "-c:a", "pcm_f32le", out_wav)
    m = {"input_i": "%.1f" % lufs, "input_tp": "gain %+.1f dB" % gain}
    return m


# ---------------------------------------------------------------- main build
def build(shotlist_path, root, out_dir, grade_override):
    with open(shotlist_path, encoding="utf-8") as f:
        plan = json.load(f)
    shots = plan["shots"]
    grade = plan.get("grade", True) and grade_override
    work = os.path.join(out_dir, "_work")
    shutil.rmtree(work, ignore_errors=True)
    os.makedirs(work)

    # first stills, for card backgrounds: need the first frame of the next (else previous) shot
    takes, firsts, lasts = {}, {}, {}
    for k, e in enumerate(shots):
        if "card" in e:
            continue
        t = takes.setdefault(e["take"], Take(os.path.join(root, e["take"])))
        sel, _ = t.select(float(e["in"]), float(e["out"]), float(e.get("freeze_end", 0)))
        firsts[k], lasts[k] = t.frame_file(sel[0]), t.frame_file(sel[-1])

    def still_for(k):
        for j in range(k + 1, len(shots)):
            if j in firsts:
                return firsts[j]
        for j in range(k - 1, -1, -1):
            if j in lasts:
                return lasts[j]
        return None

    segments, starts, events, durations = [], [], [], []
    t_now = 0.0
    for k, e in enumerate(shots):
        is_card = "card" in e
        prev_card = k > 0 and "card" in shots[k - 1]
        next_card = k + 1 < len(shots) and "card" in shots[k + 1]
        seg = os.path.join(work, "seg%03d.mp4" % k)
        if is_card:
            png = os.path.join(work, "card%03d.png" % k)
            render_card(e, still_for(k), png)
            n = max(2 * CARD_FADE, round(float(e.get("dur", 1.2)) * FPS))
            render_card_video(png, n, 0 if k == 0 else CARD_FADE, 0 if k == len(shots) - 1 else CARD_FADE, seg)
            first_rel, speed = 0.0, 1.0
        else:
            take = takes[e["take"]]
            n, first_rel, _ = render_shot(take, e, grade, seg, SHOT_FADE if prev_card else 0,
                                          SHOT_FADE if next_card else 0)
            speed = float(e.get("speed", 1.0))
        segments.append(seg)
        starts.append(t_now)
        durations.append(n / FPS)
        if not is_card:
            for s in e.get("sounds", []):
                p = resolve_audio(s["file"], SOUNDS_DIR)
                if not p:
                    print("warning: sound not found: %s" % s["file"], file=sys.stderr)
                    continue
                events.append((p, t_now + (float(s["at"]) - first_rel) / speed, float(s.get("gain_db", 0))))
        t_now += n / FPS
    total = t_now
    for s in plan.get("stingers", []):
        p = resolve_audio(s["file"], STINGER_DIR)
        if not p:
            print("warning: stinger not found: %s" % s["file"], file=sys.stderr)
            continue
        base = starts[int(s["at_shot"])] if "at_shot" in s else float(s.get("at_time", 0))
        events.append((p, base + float(s.get("offset", 0)), float(s.get("gain_db", 0))))
    events = [ev for ev in events if ev[1] < total]

    wav = os.path.join(work, "mix.wav")
    meas = build_audio(events, total, float(plan.get("ambience_db", -30)), work, wav)

    concat = os.path.join(work, "all.txt")
    with open(concat, "w", encoding="utf-8") as f:
        for seg in segments:
            f.write("file '%s'\n" % os.path.abspath(seg))
    os.makedirs(out_dir, exist_ok=True)
    out = os.path.join(out_dir, "trailer.mp4")
    vf = "%s,%s,format=yuv420p" % (fade_in_f(round(MAIN_FADE * FPS)),
                                   fade_out_f(round(total * FPS), round(MAIN_FADE * FPS)))
    ffmpeg("-f", "concat", "-safe", "0", "-i", concat, "-i", wav, "-vf", vf, "-map", "0:v", "-map", "1:a",
           "-c:v", "libx264", "-preset", "slow", "-crf", "19", "-maxrate", "5500k", "-bufsize", "11000k",
           "-r", str(FPS), "-c:a", "aac", "-b:a", "192k", "-t", "%.3f" % total, "-movflags", "+faststart", out)
    return out, total, meas, work


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--shotlist", default=os.path.join(HERE, "shotlist.json"))
    ap.add_argument("--root", default="run/showcase", help="directory holding the take dirs")
    ap.add_argument("--out-dir", default="run/trailer")
    ap.add_argument("--no-grade", action="store_true")
    ap.add_argument("--no-720", action="store_true")
    ap.add_argument("--keep-work", action="store_true")
    ap.add_argument("--selftest", action="store_true", help="build a 15 s trailer from synthetic takes")
    a = ap.parse_args()
    if a.selftest:
        a.out_dir = os.path.join(a.out_dir if a.out_dir != "run/trailer" else "/tmp/trailer_selftest", "")
        a.shotlist, a.root = make_selftest(a.out_dir)
    out, total, meas, work = build(a.shotlist, a.root, a.out_dir, not a.no_grade)
    if not a.no_720:
        ffmpeg("-i", out, "-vf", "scale=1280:720:flags=lanczos", "-c:v", "libx264", "-preset", "slow", "-crf", "21",
               "-c:a", "copy", "-movflags", "+faststart", os.path.join(os.path.dirname(out), "trailer_720p.mp4"))
    if not a.keep_work:
        shutil.rmtree(work, ignore_errors=True)
    mb = os.path.getsize(out) / 1e6
    print("%s  %.1f s  %.1f MB%s  (mix %s LUFS before normalising, %s)"
          % (out, total, mb, "  WARNING: over 60 MB" if mb > 60 else "", meas["input_i"], meas["input_tp"]))


# ---------------------------------------------------------------- synthetic test material
def make_selftest(base):
    """Fake takes (1280x720, 60 fps, 3 frames per tick, release at tick 20) and a ~15 s shotlist."""
    root = os.path.join(base, "takes")
    shutil.rmtree(root, ignore_errors=True)
    specs = {"fire/tap": ((255, 90, 31), (40, 12, 8)), "water/stream": ((58, 160, 255), (6, 20, 40)),
             "earth/wall": ((95, 191, 58), (14, 30, 10))}
    fpt, ticks = 3, 61
    for name, (hi, lo) in specs.items():
        d = os.path.join(root, name)
        os.makedirs(d)
        frames = []
        for i in range(ticks * fpt):
            tick, part = divmod(i, fpt)
            frames.append({"i": i, "tick": tick, "partial": part / fpt})
            img = Image.new("RGB", (1280, 720), lo)
            dr = ImageDraw.Draw(img)
            for y in range(720):
                f = y / 720
                dr.line([(0, y), (1280, y)], fill=tuple(int(l + (h - l) * f * 0.35) for l, h in zip(lo, hi)))
            x = 160 + i * 6
            r = 60 + (i * 2 if i / fpt > 20 else 0)
            dr.ellipse([x - r, 400 - r, x + r, 400 + r], fill=hi)
            dr.rectangle([60, 600, 1220, 640], fill=(20, 20, 20))
            dr.text((70, 40), "%s tick %.2f" % (name, tick + part / fpt), fill=(255, 255, 255),
                    font=font(SANS, 36))
            img.save(os.path.join(d, "frame_%05d.png" % i))
        with open(os.path.join(d, "meta.json"), "w") as f:
            json.dump({"fps": 60, "width": 1280, "height": 720, "frames_per_tick": fpt, "frames": frames,
                       "events": {"windup_tick": 8, "release_tick": 20, "impact_tick": 30}}, f)
    plan = {"ambience_db": -30, "stingers": [
        {"file": "whoosh", "at_shot": 2, "offset": -0.3, "gain_db": -6},
        {"file": "drum_hit", "at_shot": 5, "offset": 0.0, "gain_db": -3}],
        "shots": [
            {"card": "title", "text": "Avatar: Bending Arts", "dur": 2.6, "accent": "#f2c14e"},
            {"card": "section", "text": "FIRE", "dur": 1.2, "accent": "#ff5a1f"},
            {"take": "fire/tap", "in": -0.4, "out": 1.6, "speed": 0.5, "section": "FIRE",
             "sounds": [{"file": "fire/fire_fists_release.ogg", "at": 0.0, "gain_db": -3},
                        {"file": "fire/fireball_impact.ogg", "at": 0.5, "gain_db": -4}]},
            {"take": "water/stream", "in": -0.5, "out": 2.0, "zoom": "in",
             "sounds": [{"file": "fire/fire_stream_release.ogg", "at": 0.0}]},
            {"take": "earth/wall", "in": -0.3, "out": 1.2, "zoom": "out"},
            {"card": "end", "text": "Avatar: Bending Arts", "sub": "Forge 1.20.1", "dur": 3.0}]}
    path = os.path.join(base, "shotlist_selftest.json")
    with open(path, "w") as f:
        json.dump(plan, f, indent=2)
    return path, root


if __name__ == "__main__":
    main()
