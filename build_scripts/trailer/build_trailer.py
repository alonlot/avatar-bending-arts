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
  v3 (all optional; absent = v2 behaviour):
  shot : "ramp": [[t_rel, speed], ...] speed ramp (smoothstep between points, held outside; replaces "speed");
         "grade": fire|water|earth|air|story|avatar; "flash_out": s (white flash fading out over the NEXT item)
  card : "dip": false (no dip to black next to this card)
  top  : "letterbox": 2.39, "music": [{"file","at","gain_db","fade_in","fade_out","loop_to"}],
         "mute": [[start, end], ...] (absolute trailer seconds), "mute_fade": 0.2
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
MUSIC_DIR = os.path.join(HERE, "music")
W, H, FPS, SR = 1920, 1080, 30, 48000
TICKS_PER_SEC = 20.0
CARD_FADE = 8       # frames: card fades from/to black
CARD_FLOOR = 6      # cards fade from/to about 40 %, never to black
SHOT_FADE = 6       # frames: shot next to a card dips to/from black
MAIN_FADE = 0.5     # seconds: from black at the start, to black at the end
TARGET_LUFS = -16.0
GRADE = "eq=contrast=1.06:saturation=1.12"
# per-section grades (light-handed); selected by a shot's "grade"
GRADES = {
    "fire": "colorbalance=rs=-0.03:bs=0.05:rm=0.06:bm=-0.05:rh=0.05:bh=-0.04,eq=contrast=1.06:saturation=1.15",
    "water": "colorbalance=rs=-0.04:bs=0.04:rm=-0.05:gm=0.015:bm=0.06:rh=-0.02:bh=0.03,"
             "curves=m='0/0 0.75/0.79 1/1',eq=saturation=1.08",
    "earth": "colorbalance=rm=0.025:gm=0.03:bm=-0.04:rs=0.02:bs=-0.02,eq=contrast=1.14:saturation=1.08",
    "air": "colorbalance=rm=-0.04:gm=0.01:bm=0.05:bh=0.02,curves=m='0/0.05 0.5/0.55 1/1',"
           "eq=contrast=0.96:saturation=0.92:brightness=0.01",
    "story": "eq=saturation=0.68:contrast=1.22",
    "avatar": "eq=contrast=1.04:saturation=1.06,split[g0][g1];[g1]scale=480:-2,gblur=sigma=14,scale=%d:%d[g2];"
              "[g0][g2]blend=all_mode=screen:all_opacity=0.22" % (1920, 1080),
}
LETTERBOX_DEFAULT = 2.39
SERIF = ["/usr/share/fonts/truetype/liberation/LiberationSerif-Bold.ttf",
         "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"]
SANS = ["/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"]
SANS_BOLD = ["/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
             "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"]
ACCENTS = {"FIRE": "#ff5a1f", "WATER": "#3aa0ff", "EARTH": "#5fbf3a", "AIR": "#f2c14e",
           "THE WORLD": "#c8962a"}
DEFAULT_ACCENT = "#f2c14e"


def image_area(letterbox):
    """(top, height) of the picture area inside the frame for an aspect ratio (None = full frame)."""
    if not letterbox:
        return 0, H
    h = min(H, int(round(W / float(letterbox))))
    h -= h % 2
    return (H - h) // 2, h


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


def render_card(entry, still, path, letterbox=None):
    kind = entry["card"]
    text = entry.get("text") or {"title": "Avatar: Bending Arts", "end": "Avatar: Bending Arts"}.get(kind, "")
    sub = entry.get("sub") or ("Forge 1.20.1" if kind == "end" else "")
    accent = hex_rgb(entry.get("accent") or ACCENTS.get(text.upper(), DEFAULT_ACCENT))
    img = card_background(still).convert("RGBA")
    top, ah = image_area(letterbox)
    cy = lambda f: top + ah * f          # vertical anchors are fractions of the picture area
    k_sz = ah / H if ah < H else 1.0     # shrink type a little in a letterboxed frame
    white, grey = (244, 241, 234, 255), (190, 190, 196, 255)
    if kind == "section":
        fnt = font(SANS_BOLD, int(168 * max(k_sz, 0.85)))
        bottom = draw_tracked(img, text.upper(), fnt, cy(0.47), 34, white)
        line_y, line_w = bottom + 36, 300
    else:
        size = int((132 if len(text) < 26 else 100) * max(k_sz, 0.85))
        fnt = font(SERIF, size)
        bottom = draw_tracked(img, text, fnt, cy(0.44 if sub else 0.48), 5, white)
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


def ramp_speed(points, t):
    """Playback speed at take time t for ramp points [[t, speed], ...]: smoothstep between points, held outside."""
    pts = sorted((float(a), float(b)) for a, b in points)
    if t <= pts[0][0]:
        return pts[0][1]
    for (t0, v0), (t1, v1) in zip(pts, pts[1:]):
        if t <= t1:
            u = (t - t0) / (t1 - t0) if t1 > t0 else 1.0
            return v0 + (v1 - v0) * u * u * (3 - 2 * u)
    return pts[-1][1]


def ramp_timeline(points, t_in, t_out, sub=10, cap=3600):
    """Integrate dt_take/dt_out = speed(t_take). Returns (taus, table): taus[j] = take time shown by output frame j
    (until the take reaches t_out); table = dense [(out_seconds, take_seconds)] for time mapping."""
    dt = 1.0 / (FPS * sub)
    tau, u, taus, table = t_in, 0.0, [], [(0.0, t_in)]
    k = 0
    while tau < t_out - 1e-9 and len(taus) < cap:
        if k % sub == 0:
            taus.append(tau)
        tau += ramp_speed(points, tau) * dt
        u += dt
        k += 1
        table.append((u, tau))
    return (taus or [t_in]), table


def ramp_out_time(points, table, t_in, t):
    """Seconds from the shot's start at which take time t appears under the ramp (outside the table: extrapolate)."""
    if t <= table[0][1]:
        return (t - t_in) / max(ramp_speed(points, t_in), 1e-3)
    if t >= table[-1][1]:
        return table[-1][0] + (t - table[-1][1]) / max(ramp_speed(points, t), 1e-3)
    lo, hi = 0, len(table) - 1
    while hi - lo > 1:
        mid = (lo + hi) // 2
        if table[mid][1] <= t:
            lo = mid
        else:
            hi = mid
    (u0, a0), (u1, a1) = table[lo], table[hi]
    return u0 + (u1 - u0) * ((t - a0) / (a1 - a0) if a1 > a0 else 0.0)


def grade_filter(entry, grade):
    if not grade:
        return None
    g = entry.get("grade")
    if g is None:
        return GRADE
    if g not in GRADES:
        sys.exit("unknown grade %r (use %s)" % (g, "|".join(GRADES)))
    return GRADES[g]


def render_shot(take, entry, grade, out_path, fade_in, fade_out, flash_in=0.0):
    """Encode one shot to a 30 fps 1080p intermediate. Returns (frames, mapper): mapper(take_t) -> seconds from
    the shot's start at which take time take_t is shown."""
    ramp = entry.get("ramp")
    speed = float(entry.get("speed", 1.0))
    if ramp:
        t_in, t_out = float(entry["in"]), float(entry["out"])
        taus, table = ramp_timeline(ramp, t_in, t_out)
        rels = [take.rel(fr) for fr in take.frames]
        import bisect
        sel = []
        for tau in taus:
            k = bisect.bisect_left(rels, tau)
            if k > 0 and (k == len(rels) or tau - rels[k - 1] <= rels[k] - tau):
                k -= 1
            sel.append(take.frames[min(k, len(rels) - 1)])
        sel += [sel[-1]] * round(float(entry.get("freeze_end", 0)) * FPS)
        mapper = lambda t: ramp_out_time(ramp, table, t_in, t)
        src_rate = float(FPS)
    else:
        sel, first_rel = take.select(float(entry["in"]), float(entry["out"]), float(entry.get("freeze_end", 0)))
        mapper = lambda t: (t - first_rel) / speed
        src_rate = take.fps * speed
    paths = [take.frame_file(fr) for fr in sel]
    if entry.get("crop") or entry.get("crop_end"):
        paths = render_crops(paths, entry, out_path + "_crops")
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
    gf = grade_filter(entry, grade)
    if gf:
        vf.append(gf)
    if flash_in:
        vf.append("fade=t=in:st=0:d=%.5f:color=white" % flash_in)
    elif fade_in:
        vf.append(fade_in_f(fade_in))
    if fade_out:
        vf.append(fade_out_f(n_out, fade_out))
    vf += ["tpad=stop_mode=clone:stop=%d" % FPS, "setsar=1", "format=yuv420p"]
    ffmpeg("-f", "concat", "-safe", "0", "-i", listing, "-vf", ",".join(vf), "-frames:v", str(n_out),
           "-r", str(FPS), "-c:v", "libx264", "-preset", "veryfast", "-crf", "14", "-an", out_path)
    os.remove(listing)
    shutil.rmtree(out_path + "_crops", ignore_errors=True)
    return n_out, mapper


def render_card_video(png, n, fade_in, fade_out, out_path, flash_in=0.0):
    vf = []
    if flash_in:
        vf.append("fade=t=in:st=0:d=%.5f:color=white" % flash_in)
    elif fade_in:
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


def probe_duration(path):
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", path],
                       capture_output=True, text=True)
    return float(r.stdout.strip())


def prepare_music(music, total, work):
    """Music items -> events (path, start, gain_db, fade_in, fade_out). Clips shorter than loop_to - at are
    looped with crossfades into a wav first."""
    out = []
    for k, m in enumerate(music or []):
        p = resolve_audio(m["file"], MUSIC_DIR)
        if not p:
            print("warning: music not found: %s" % m["file"], file=sys.stderr)
            continue
        at = float(m.get("at", 0))
        d = probe_duration(p)
        end = float(m["loop_to"]) if m.get("loop_to") is not None else at + d
        want = max(0.1, end - at)
        if want > d + 0.01:
            cf = min(1.0, d / 4)
            n = int(math.ceil((want - d) / (d - cf))) + 1
            looped = os.path.join(work, "music_loop%d.wav" % k)
            chain, prev = [], "0:a"
            for i in range(1, n):
                chain.append("[%s][%d:a]acrossfade=d=%.3f:c1=tri:c2=tri[x%d]" % (prev, i, cf, i))
                prev = "x%d" % i
            ffmpeg(*sum((["-i", p] for _ in range(n)), []), "-filter_complex", ";".join(chain),
                   "-map", "[%s]" % prev, "-t", "%.3f" % want, "-ar", str(SR), "-ac", "2", looped)
            p = looped
        out.append((p, at, float(m.get("gain_db", 0)), float(m.get("fade_in", 0)), float(m.get("fade_out", 0)),
                    want))
    return out


def mute_expr(mute, fade):
    """volume expression (time t) that is 0 inside each [s, e] and ramps over `fade` s on both sides."""
    terms = []
    for s_, e_ in mute or []:
        terms.append("(1-clip(min((t-(%.3f))/%.3f,((%.3f)-t)/%.3f),0,1))" % (float(s_) - fade, fade, float(e_) + fade, fade))
    return "*".join(terms)


def build_audio(events, total, ambience_db, work, out_wav, music=(), mute=None, mute_fade=0.2):
    """events: [(path, start_seconds, gain_db)] (+ music [(path, start, gain, fade_in, fade_out, length)]) ->
    mixed, loudness-normalised 48 kHz stereo wav."""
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
    n_ev = len(events)
    for path, *_ in music:
        inputs += ["-i", path]
    for j, (path, start, gain) in enumerate(events):
        i = n_amb + j
        trim = "atrim=start=%.3f,asetpts=PTS-STARTPTS," % -start if start < 0 else ""
        delay = int(round(max(start, 0) * 1000))
        chains.append("[%d:a]aformat=sample_rates=%d:channel_layouts=stereo,%svolume=%.1fdB,adelay=%d|%d[c%d]"
                      % (i, SR, trim, gain, delay, delay, j))
        labels.append("[c%d]" % j)
    for j, (path, start, gain, fi, fo, length) in enumerate(music):
        i = n_amb + n_ev + j
        fx = "atrim=0:%.3f,asetpts=PTS-STARTPTS," % length
        if fi > 0:
            fx += "afade=t=in:st=0:d=%.3f," % fi
        if fo > 0:
            fx += "afade=t=out:st=%.3f:d=%.3f," % (max(0.0, length - fo), fo)
        delay = int(round(max(start, 0) * 1000))
        chains.append("[%d:a]aformat=sample_rates=%d:channel_layouts=stereo,%svolume=%.1fdB,adelay=%d|%d[m%d]"
                      % (i, SR, fx, gain, delay, delay, j))
        labels.append("[m%d]" % j)
    me = mute_expr(mute, mute_fade)
    post = ",volume='%s':eval=frame" % me if me else ""
    chains.append("%samix=inputs=%d:normalize=0:duration=longest,atrim=0:%.3f,apad=whole_dur=%.3f%s[mix]"
                  % ("".join(labels), len(labels), total, total, post))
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
    letterbox = plan.get("letterbox")
    if letterbox is True:
        letterbox = LETTERBOX_DEFAULT
    letterbox = float(letterbox) if letterbox else None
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
        prev_card = k > 0 and "card" in shots[k - 1] and shots[k - 1].get("dip", True) is not False
        next_card = k + 1 < len(shots) and "card" in shots[k + 1] and shots[k + 1].get("dip", True) is not False
        flash = float(shots[k - 1].get("flash_out") or 0) if k > 0 else 0.0
        no_dip = is_card and e.get("dip", True) is False
        seg = os.path.join(work, "seg%03d.mp4" % k)
        if is_card:
            png = os.path.join(work, "card%03d.png" % k)
            render_card(e, still_for(k), png, letterbox)
            n = max(2 * CARD_FADE, round(float(e.get("dur", 1.2)) * FPS))
            render_card_video(png, n, 0 if k == 0 or no_dip else CARD_FADE,
                              0 if k == len(shots) - 1 or no_dip else CARD_FADE, seg, flash)
        else:
            take = takes[e["take"]]
            n, mapper = render_shot(take, e, grade, seg, SHOT_FADE if prev_card else 0,
                                    SHOT_FADE if next_card else 0, flash)
        segments.append(seg)
        starts.append(t_now)
        durations.append(n / FPS)
        if not is_card:
            for s in e.get("sounds", []):
                p = resolve_audio(s["file"], SOUNDS_DIR)
                if not p:
                    print("warning: sound not found: %s" % s["file"], file=sys.stderr)
                    continue
                events.append((p, t_now + mapper(float(s["at"])), float(s.get("gain_db", 0))))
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
    music = prepare_music(plan.get("music"), total, work)
    meas = build_audio(events, total, float(plan.get("ambience_db", -30)), work, wav, music,
                       plan.get("mute"), float(plan.get("mute_fade", 0.2)))

    concat = os.path.join(work, "all.txt")
    with open(concat, "w", encoding="utf-8") as f:
        for seg in segments:
            f.write("file '%s'\n" % os.path.abspath(seg))
    os.makedirs(out_dir, exist_ok=True)
    out = os.path.join(out_dir, "trailer.mp4")
    vf = "%s,%s" % (fade_in_f(round(MAIN_FADE * FPS)), fade_out_f(round(total * FPS), round(MAIN_FADE * FPS)))
    if letterbox:  # black bars over the final frame (after all fades, so the bars stay pure black)
        top, ah = image_area(letterbox)
        vf += ",drawbox=x=0:y=0:w=iw:h=%d:color=black:t=fill,drawbox=x=0:y=%d:w=iw:h=%d:color=black:t=fill" \
              % (top, top + ah, H - top - ah)
    vf += ",format=yuv420p"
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
    if a.selftest:
        print("selftest checks:")
        if not selftest_checks(out, total):
            sys.exit("SELFTEST FAILED")
        print("selftest ok")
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
    """Fake takes (1280x720, 60 fps, 3 frames per tick, release at tick 20) and a ~15 s shotlist (v2 fields)
    plus a v3 shotlist (ramp, grade, letterbox, flash, dip, music, mute). Returns the v3 plan and takes root."""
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
    with open(os.path.join(base, "shotlist_selftest_v2.json"), "w") as f:
        json.dump(plan, f, indent=2)
    # v3: same material with the new fields
    v3 = json.loads(json.dumps(plan))
    sh = v3["shots"]
    sh[2].update({"ramp": [[-0.4, 1.0], [0.0, 1.0], [0.15, 0.35], [0.9, 0.35], [1.2, 1.0]], "grade": "fire",
                  "flash_out": 0.3})
    sh[2].pop("speed")
    sh[3].update({"grade": "water"})
    sh[4].update({"grade": "earth"})
    sh[1]["dip"] = False
    v3["letterbox"] = 2.39
    # music: a 3 s synthetic clip looped to 12 s; 1.5 s of silence at 5.0-6.5 s
    mdir = os.path.join(base, "music")
    os.makedirs(mdir, exist_ok=True)
    ffmpeg("-f", "lavfi", "-i", "sine=f=110:d=3,volume=0.5", "-ar", str(SR), os.path.join(mdir, "tone.wav"))
    v3["music"] = [{"file": os.path.join(mdir, "tone.wav"), "at": 1.0, "gain_db": -10, "fade_in": 1.0,
                    "fade_out": 1.5, "loop_to": 12.0}]
    v3["mute"] = [[5.0, 6.5]]
    path = os.path.join(base, "shotlist_selftest.json")
    with open(path, "w") as f:
        json.dump(v3, f, indent=2)
    return path, root


def selftest_checks(out, total):
    """Sanity checks on the v3 selftest output: bars, picture not black, flash, mute, loudness, duration."""
    import tempfile
    d = tempfile.mkdtemp(prefix="stchk")
    top, ah = image_area(2.39)

    def px(t, x, y):
        f = os.path.join(d, "f.png")
        ffmpeg("-ss", "%.3f" % t, "-i", out, "-frames:v", "1", "-update", "1", f)
        im = Image.open(f).convert("RGB")
        return im.getpixel((x, y)), im
    ok = True
    for t in (4.0, 8.5):
        (_, im) = px(t, 10, 10)
        bar = max(max(im.getpixel((x, y))) for x in range(0, W, 97) for y in list(range(0, top - 2, 17)) +
                  list(range(top + ah + 2, H, 17)))
        mx = max(max(im.getpixel((x, y))) for x in range(0, W, 41) for y in range(top + 20, top + ah - 20, 23))
        print("  t=%.1f: bars max %d (want 0), picture max %d (want >40)" % (t, bar, mx))
        ok &= bar <= 4 and mx > 40
    log = ffmpeg("-ss", "5.2", "-t", "1.0", "-i", out, "-af", "volumedetect", "-f", "null", "-", capture=True)
    mv = re.findall(r"max_volume: (-?[\d.]+|-inf)", log)
    print("  mute window 5.2-6.2 s max_volume:", mv[-1] if mv else "?")
    ok &= bool(mv) and (mv[-1] == "-inf" or float(mv[-1]) < -60)
    log = ffmpeg("-i", out, "-af", "ebur128", "-f", "null", "-", capture=True)
    lufs = float(re.findall(r"^\s+I:\s+(-?[\d.]+) LUFS", log[log.rindex("Summary"):], re.M)[0])
    print("  integrated loudness %.1f LUFS (want -16 +-1.5)" % lufs)
    ok &= abs(lufs + 16) < 1.5
    dur = probe_duration(out)
    print("  duration %.2f s (planned %.2f)" % (dur, total))
    ok &= abs(dur - total) < 0.2
    shutil.rmtree(d, ignore_errors=True)
    return ok


if __name__ == "__main__":
    main()
