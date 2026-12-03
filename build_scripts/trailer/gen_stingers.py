#!/usr/bin/env python3
"""Generate the four trailer stingers once with the ElevenLabs sound-generation API.

    python3 gen_stingers.py [name ...]

Files go to stingers/<name>.mp3. An existing file is NEVER regenerated (credits are limited).
Each stinger gets at most 2 attempts. The key comes from ELEVENLABS_API_KEY (never printed) or,
where a network proxy injects it, ELEVENLABS_KEY_VIA_PROXY=1 (a placeholder header is sent).
"""
import json
import os
import sys
import urllib.request

API = "https://api.elevenlabs.io/v1/sound-generation"
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "stingers")
STINGERS = {
    "whoosh": ("fast cinematic whoosh transition, airy, clean, no music", 1.5),
    "drum_hit": ("deep cinematic taiko drum hit with long low boom tail, trailer impact, no music melody", 3),
    "riser": ("rising cinematic tension tone that builds and stops abruptly, airy shimmer, no melody", 4),
    "boom_end": ("huge deep cinematic impact boom with sub bass and long reverb tail, trailer ending hit", 4),
}


def read_key():
    key = os.environ.get("ELEVENLABS_API_KEY", "").strip()
    if key:
        return key
    if os.environ.get("ELEVENLABS_KEY_VIA_PROXY") == "1":
        return "proxy"
    sys.exit("set ELEVENLABS_API_KEY, or ELEVENLABS_KEY_VIA_PROXY=1 behind an injecting proxy")


def main():
    names = sys.argv[1:] or list(STINGERS)
    key = read_key()
    os.makedirs(OUT, exist_ok=True)
    for name in names:
        path = os.path.join(OUT, name + ".mp3")
        if os.path.exists(path):
            print(name, "exists, skipped")
            continue
        text, secs = STINGERS[name]
        body = json.dumps({"text": text, "duration_seconds": secs, "prompt_influence": 0.5}).encode()
        for attempt in (1, 2):
            try:
                req = urllib.request.Request(API, data=body, method="POST",
                                             headers={"xi-api-key": key, "Content-Type": "application/json"})
                with urllib.request.urlopen(req, timeout=180) as r:
                    data = r.read()
                with open(path, "wb") as f:
                    f.write(data)
                print(name, "ok", len(data), "bytes")
                break
            except Exception as e:  # report, no loop beyond 2 tries
                print(name, "attempt", attempt, "failed:", type(e).__name__, getattr(e, "code", ""))
        else:
            print(name, "FAILED")


if __name__ == "__main__":
    main()
