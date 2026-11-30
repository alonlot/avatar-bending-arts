# NOTE (provenance only): every (line, voice) is generated EXACTLY ONCE; do not re-run a shout that
# succeeded. The manifest build_scripts/fire_shouts_manifest.json is the record and the test oracle
# (FireShoutAssetsTest).
"""Kiai / battle shouts for the fire signature moves, through Fish Audio text-to-speech.

Reads the key from env FISH_API_KEY (never printed or stored). In a cloud session whose proxy injects
the key for api.fish.audio, set FISH_KEY_VIA_PROXY=1 instead: a placeholder is sent and replaced.

One generic voice (a public Fish Audio voice model with a generic name, NOT a character, announcer
or celebrity clone) and one short line per signature move: the Fish Audio balance is small and shared
with the NPC lane. Players mute shouts with the vanilla Voice/Speech volume slider. Raw MP3s are cached in $TEMP/avatar_fire_shouts and
reused; outputs are mono 44.1 kHz OGG Vorbis under assets/avatarbending/sounds/fire_shouts/.

Usage: python generate_fire_shouts.py [shout_name ...]
"""
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request

KEY_ENV = "FISH_API_KEY"
PROXY_ENV = "FISH_KEY_VIA_PROXY"
API = "https://api.fish.audio/v1/tts"
MODEL = "s1"
HERE = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.join(os.path.dirname(HERE), "src", "main", "resources", "assets", "avatarbending",
                       "sounds", "fire_shouts")
TMP_DIR = os.path.join(os.environ.get("TEMP", "."), "avatar_fire_shouts")
MANIFEST = os.path.join(HERE, "fire_shouts_manifest.json")
MAX_ATTEMPTS = 4

VOICES = {
    "low": {"reference_id": "bf322df2096a46f18c579d0baa36f41d", "title": "Adrian (generic deep male narrator)"},
}

# shout name -> (ability it belongs to, the line, what it marks)
LINES = {
    "lightning": ("lightning", "(shouting) Hah!", "the bolt leaves the fingertips"),
    "blazing_ring": ("blazing_ring", "(shouting) Hyaaah!", "the low spin kick sweeps the ring out"),
    "jet_propulsion": ("jet_propulsion", "(shouting) Hup!", "the launch off the ground"),
    "fire_breathing": ("fire_breathing", "(shouting) Hmph!", "the braced beat before the exhale"),
}


def shouts():
    for name, (ability, text, beat) in LINES.items():
        for voice in VOICES:
            yield "%s_%s" % (name, voice), ability, text, beat, voice


def read_key():
    key = os.environ.get(KEY_ENV, "").strip()
    if key:
        return key
    if os.environ.get(PROXY_ENV) == "1":
        return "proxy-injected"
    sys.exit(f"{KEY_ENV} is not set (or set {PROXY_ENV}=1 where a proxy injects the key). Nothing was requested.")


def request_mp3(key, text, voice):
    payload = {"text": text, "reference_id": VOICES[voice]["reference_id"], "format": "mp3",
               "mp3_bitrate": 128, "normalize": True, "latency": "normal"}
    req = urllib.request.Request(API, data=json.dumps(payload).encode("utf-8"), method="POST",
                                 headers={"Authorization": "Bearer " + key, "Content-Type": "application/json",
                                          "model": MODEL})
    with urllib.request.urlopen(req, timeout=120) as resp:
        return resp.read()


def generate(key, name, text, voice, stats):
    mp3 = os.path.join(TMP_DIR, name + ".mp3")
    if os.path.exists(mp3) and os.path.getsize(mp3) > 0:
        return mp3, {"reused_existing_mp3": True}
    last = None
    for attempt in range(1, MAX_ATTEMPTS + 1):
        stats["requests"] += 1
        if attempt > 1:
            stats["retries_of_failures"] += 1
        try:
            data = request_mp3(key, text, voice)
            if len(data) < 500:
                raise RuntimeError("suspiciously small response (%d bytes)" % len(data))
            with open(mp3, "wb") as fh:
                fh.write(data)
            return mp3, {"attempts": attempt}
        except urllib.error.HTTPError as e:
            last = "HTTP %d %s" % (e.code, e.read().decode("utf-8", "replace")[:300])
            if e.code == 429 or e.code >= 500:
                time.sleep(5 * attempt)
                continue
            break
        except Exception as e:
            last = repr(e)[:300]
            time.sleep(3 * attempt)
    raise RuntimeError(last)


def to_ogg(mp3, name):
    """Mono 44.1 kHz; leading/trailing silence trimmed so the shout lands on the beat."""
    ogg = os.path.join(OUT_DIR, name + ".ogg")
    trim = ("silenceremove=start_periods=1:start_threshold=-45dB:start_silence=0.02,"
            "areverse,silenceremove=start_periods=1:start_threshold=-45dB:start_silence=0.05,areverse")
    subprocess.run(["ffmpeg", "-y", "-i", mp3, "-af", trim, "-ac", "1", "-ar", "44100", "-c:a", "libvorbis",
                    "-q:a", "5", ogg], check=True, capture_output=True)
    return ogg


def probe(ogg):
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries",
                        "stream=codec_name,channels,sample_rate:format=duration", "-of", "json", ogg],
                       capture_output=True, text=True)
    j = json.loads(r.stdout)
    s = j["streams"][0]
    return {"codec": s["codec_name"], "channels": s["channels"], "sample_rate": s["sample_rate"],
            "actual_seconds": round(float(j["format"]["duration"]), 2)}


def main():
    key = read_key()
    os.makedirs(TMP_DIR, exist_ok=True)
    os.makedirs(OUT_DIR, exist_ok=True)
    only = sys.argv[1:]
    previous = {"shouts": [], "runs": []}
    if os.path.exists(MANIFEST):
        with open(MANIFEST, encoding="utf-8") as fh:
            previous = json.load(fh)
    done = {e["name"] for e in previous["shouts"] if e.get("success")}
    by_name = {e["name"]: e for e in previous["shouts"]}
    stats = {"requests": 0, "retries_of_failures": 0}
    ran = []
    for name, ability, text, beat, voice in shouts():
        if (only and name not in only) or name in done:
            continue
        entry = {"name": name, "ability": ability, "voice": voice, "voice_model": VOICES[voice]["title"],
                 "text": text, "beat": beat, "file": "sounds/fire_shouts/%s.ogg" % name}
        try:
            mp3, info = generate(key, name, text, voice, stats)
            entry.update(info)
            ogg = to_ogg(mp3, name)
            entry["bytes"] = os.path.getsize(ogg)
            entry["probe"] = probe(ogg)
            p = entry["probe"]
            entry["success"] = p["codec"] == "vorbis" and p["channels"] == 1 and 0.15 <= p["actual_seconds"] <= 2.5
            print("done" if entry["success"] else "CHECK", name, p["actual_seconds"], "s", flush=True)
        except Exception as e:
            entry["success"] = False
            entry["error"] = str(e)[:300]
            print("FAILED", name, entry["error"], flush=True)
        by_name[name] = entry
        ran.append(name)
    runs = previous.get("runs", []) + ([{"stats": stats, "shouts": ran}] if ran else [])
    with open(MANIFEST, "w", encoding="utf-8") as fh:
        json.dump({"shouts": list(by_name.values()), "runs": runs,
                   "voices": VOICES, "model": MODEL}, fh, indent=2)
    print(json.dumps(stats))


if __name__ == "__main__":
    main()
