#!/usr/bin/env python3
"""Generate the three trailer music clips once with the ElevenLabs sound-generation API.

    python3 gen_music.py [name ...]        # default: all three, one at a time

Files go to music/<name>.mp3 and music/manifest.json (name, prompt, duration). An existing file is NEVER
regenerated (credits are limited). Each clip gets ONE attempt per run; the first failure stops the run.
The key comes from ELEVENLABS_API_KEY (never printed) or, where a network proxy injects it,
ELEVENLABS_KEY_VIA_PROXY=1 (a placeholder header is sent), exactly like gen_stingers.py.
duration_seconds is capped at 22 s by the API.
"""
import json
import os
import subprocess
import sys
import urllib.request

API = "https://api.elevenlabs.io/v1/sound-generation"
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "music")
CLIPS = {
    "bed_tension": ("slow tense cinematic drone with low taiko drum pulses, dark, ominous, no melody, no voices", 22),
    "drum_build": ("rising cinematic war drum build, taiko and frame drums accelerating, tension building to a "
                   "climax, no voices", 22),
    "final_hit": ("huge cinematic impact hit with deep boom and long reverb tail, no voices", 10),
}


def read_key():
    key = os.environ.get("ELEVENLABS_API_KEY", "").strip()
    if key:
        return key
    if os.environ.get("ELEVENLABS_KEY_VIA_PROXY") == "1":
        return "proxy"
    sys.exit("set ELEVENLABS_API_KEY, or ELEVENLABS_KEY_VIA_PROXY=1 behind an injecting proxy")


def probe(path):
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", path],
                       capture_output=True, text=True)
    try:
        return float(r.stdout.strip())
    except ValueError:
        return None


def write_manifest():
    items = []
    for name, (prompt, secs) in CLIPS.items():
        p = os.path.join(OUT, name + ".mp3")
        if os.path.exists(p):
            items.append({"name": name, "file": name + ".mp3", "prompt": prompt, "requested_seconds": secs,
                          "duration": probe(p), "bytes": os.path.getsize(p)})
    with open(os.path.join(OUT, "manifest.json"), "w", encoding="utf-8") as f:
        json.dump(items, f, indent=1)


def main():
    names = sys.argv[1:] or list(CLIPS)
    key = read_key()
    os.makedirs(OUT, exist_ok=True)
    for name in names:
        path = os.path.join(OUT, name + ".mp3")
        if os.path.exists(path):
            print(name, "exists, skipped")
            continue
        text, secs = CLIPS[name]
        body = json.dumps({"text": text, "duration_seconds": secs, "prompt_influence": 0.5}).encode()
        try:
            req = urllib.request.Request(API, data=body, method="POST",
                                         headers={"xi-api-key": key, "Content-Type": "application/json"})
            with urllib.request.urlopen(req, timeout=240) as r:
                data = r.read()
            with open(path, "wb") as f:
                f.write(data)
        except Exception as e:
            print(name, "FAILED:", type(e).__name__, getattr(e, "code", ""))
            write_manifest()
            sys.exit(1)
        d = probe(path)
        print(name, "ok", len(data), "bytes", "duration", d)
        if not d or d < 1:
            os.remove(path)
            print(name, "not a valid audio file, removed; stopping")
            sys.exit(1)
    write_manifest()


if __name__ == "__main__":
    main()
