# Credit discipline (LANE_RULES "Sound"): every cue is generated EXACTLY ONCE. A cue whose OGG is
# already committed and whose manifest entry says success is never requested again; a raw MP3 that
# exists in the cache is reused; only a FAILED request is retried. Run one cue first, then a batch.
"""Generate the creature sound effects through the ElevenLabs sound-generation API.

The key comes only from env ELEVENLABS_API_KEY; in cloud sessions whose proxy injects the key for
api.elevenlabs.io, run with ELEVENLABS_KEY_VIA_PROXY=1 (a placeholder is sent, the proxy replaces it).
The key is never printed or written.

Writes mono 44.1 kHz OGG Vorbis to assets/avatarbending/sounds/creatures/<species>/<beat>.ogg,
merges the entries into assets/avatarbending/sounds.json, and merges the manifest
build_scripts/creatures/creature_sounds_manifest.json (the test oracle).

Usage: python3 build_scripts/creatures/generate_creature_sounds.py [cue ...]
       (no cue: every cue in CUES that has no successful manifest entry yet)
"""

import json
import os
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor

KEY_ENV = "ELEVENLABS_API_KEY"
PROXY_ENV = "ELEVENLABS_KEY_VIA_PROXY"
API = "https://api.elevenlabs.io/v1/sound-generation"
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending")
SOUNDS_JSON = os.path.join(ASSETS, "sounds.json")
MANIFEST = os.path.join(HERE, "creature_sounds_manifest.json")
CACHE = os.environ.get("CREATURE_SFX_CACHE", os.path.join(os.environ.get("TMPDIR", "/tmp"), "avatar_creature_sfx"))
WORKERS = 3
MAX_ATTEMPTS = 6

STYLE = (" Natural animal sound for a hand-drawn fantasy adventure cartoon: warm, characterful, "
         "clean, close-miked, no music, no human voice, no speech.")


def cue(prompt, seconds, loop=False, influence=0.55, volume=1.0):
    return dict(prompt=prompt + STYLE, seconds=seconds, loop=loop, influence=influence, volume=volume)


CUES = {
    # ---------------------------------------------------------------- flying bison (spec 3.1)
    "creature.flying_bison.ambient": cue(
        "A huge gentle flying bison's long low warm groan: a deep friendly rumbling moan, like a giant "
        "manatee crossed with a yak, slightly nasal, calm and content.", 2.5),
    "creature.flying_bison.calf_ambient": cue(
        "A baby flying bison's soft short grumbling bleat: a small fluffy young beast making a cute "
        "curious rumbling moo.", 1.2),
    "creature.flying_bison.hurt": cue(
        "A giant gentle beast's short pained bellow: a deep startled groan that cracks upward.", 1.0),
    "creature.flying_bison.death": cue(
        "A huge gentle creature's long sorrowful dying moan, deep and slowly fading into a last breath.", 2.5),
    "creature.flying_bison.takeoff": cue(
        "A massive furry animal launching into the air: a heavy whoomph as a broad flat tail slaps down "
        "on the air, a strong gust of wind and a rustle of thick fur.", 1.5),
    "creature.flying_bison.tail_beat": cue(
        "One slow powerful downstroke of a huge flat furry tail through the air while flying: a deep soft "
        "whoosh of wind, no feathers, no flapping wings.", 1.6),
    "creature.flying_bison.tail_slam": cue(
        "A giant flat tail slamming down on the ground: a deep heavy thud and a burst of rushing wind "
        "spreading outward like a shockwave.", 1.3),
    "creature.flying_bison.answer": cue(
        "A distant giant flying bison answering a call: a long low groan from far away across mountain "
        "valleys, soft and echoing.", 3.0),
    "creature.flying_bison.bond": cue(
        "A giant fluffy creature's happy contented rumble: a warm deep purring groan that rises at the "
        "end, affectionate.", 2.0),
    # ---------------------------------------------------------------- badgermole (spec 3.3)
    "creature.badgermole.sniff": cue(
        "A huge blind burrowing badger-like beast sniffing the air: three or four quick loud snuffling "
        "sniffs through a big wet nose, curious, close.", 1.5),
    "creature.badgermole.growl": cue(
        "An enormous badger-mole creature rearing up with a deep threatening warning growl: a low "
        "rumbling snarl that swells, heavy and territorial, felt in the chest.", 2.0),
    "creature.badgermole.dig": cue(
        "A giant creature digging through rock with huge claws: heavy scraping of claws on stone, "
        "crumbling earth and a deep rumble of rock shifting underground.", 2.0),
    "creature.badgermole.hum": cue(
        "A huge gentle badger-like beast making a slow contented hum: a deep soft rumbling croon, "
        "peaceful and drowsy, as if swaying to music.", 2.5),
    "creature.badgermole.hurt": cue(
        "A giant badger-like beast's short pained grunt and snort, deep and startled.", 1.0),
    "creature.badgermole.death": cue(
        "An enormous burrowing beast's long low dying groan that sinks into a final heavy breath.", 2.5),
}


def sound_path(name):
    _, species, beat = name.split(".")
    return f"creatures/{species}/{beat}"


def read_key():
    key = os.environ.get(KEY_ENV, "").strip()
    if key:
        return key
    if os.environ.get(PROXY_ENV) == "1":
        return "proxy-injected"
    sys.exit(f"{KEY_ENV} is not set (or set {PROXY_ENV}=1 where a proxy injects the key). Nothing was requested.")


def request_mp3(key, spec):
    payload = {"text": spec["prompt"], "duration_seconds": spec["seconds"],
               "prompt_influence": spec["influence"]}
    if spec["loop"]:
        payload["loop"] = True
        payload["model_id"] = "eleven_text_to_sound_v2"
    req = urllib.request.Request(API, data=json.dumps(payload).encode("utf-8"),
                                 headers={"xi-api-key": key, "Content-Type": "application/json"}, method="POST")
    with urllib.request.urlopen(req, timeout=180) as resp:
        return resp.read(), resp.headers.get("character-cost")


stats_lock = threading.Lock()
stats = {"requests": 0, "retries_of_failures": 0, "credits": 0}


def generate(key, name, spec):
    mp3 = os.path.join(CACHE, name + ".mp3")
    if os.path.exists(mp3) and os.path.getsize(mp3) > 0:
        return mp3, {"reused_existing_mp3": True}
    last = None
    for attempt in range(1, MAX_ATTEMPTS + 1):
        with stats_lock:
            stats["requests"] += 1
            if attempt > 1:
                stats["retries_of_failures"] += 1
        try:
            data, cost = request_mp3(key, spec)
            with open(mp3, "wb") as fh:
                fh.write(data)
            if cost and cost.isdigit():
                with stats_lock:
                    stats["credits"] += int(cost)
            return mp3, {"attempts": attempt, "character_cost": cost}
        except urllib.error.HTTPError as e:
            body = e.read().decode("utf-8", "replace")[:300]
            last = "HTTP %d %s" % (e.code, body)
            if e.code == 429 or e.code >= 500:
                time.sleep(5 * attempt)
                continue
            break
        except Exception as e:  # network error: nothing was generated
            last = repr(e)[:300]
            time.sleep(3 * attempt)
    raise RuntimeError(last)


def to_ogg(mp3, name):
    ogg = os.path.join(ASSETS, "sounds", sound_path(name) + ".ogg")
    os.makedirs(os.path.dirname(ogg), exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-i", mp3, "-ac", "1", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "5", ogg],
                   check=True, capture_output=True)
    return ogg


def probe(ogg):
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries",
                        "stream=codec_name,channels,sample_rate:format=duration", "-of", "json", ogg],
                       capture_output=True, text=True)
    j = json.loads(r.stdout)
    s = j["streams"][0]
    return {"codec": s["codec_name"], "channels": s["channels"], "sample_rate": s["sample_rate"],
            "actual_seconds": round(float(j["format"]["duration"]), 2)}


def run_one(key, name, spec):
    entry = {"name": name, "prompt": spec["prompt"], "duration": spec["seconds"], "loop": spec["loop"],
             "file": "sounds/%s.ogg" % sound_path(name)}
    try:
        mp3, info = generate(key, name, spec)
        entry.update(info)
        ogg = to_ogg(mp3, name)
        entry["bytes"] = os.path.getsize(ogg)
        entry["probe"] = probe(ogg)
        ok = (entry["bytes"] > 0 and entry["probe"]["codec"] == "vorbis" and entry["probe"]["channels"] == 1
              and entry["probe"]["sample_rate"] == "44100")
        entry["success"] = bool(ok)
    except Exception as e:
        entry["success"] = False
        entry["error"] = str(e)[:300]
        print("FAILED", name, entry["error"], flush=True)
        return entry
    print("done", name, entry["probe"]["actual_seconds"], "s", flush=True)
    return entry


def load_manifest():
    if os.path.exists(MANIFEST):
        with open(MANIFEST, encoding="utf-8") as fh:
            return json.load(fh)
    return {"cues": [], "runs": []}


def merge_sounds_json(names):
    """Adds (or refreshes) a sounds.json entry for every successful cue, appended at the end."""
    with open(SOUNDS_JSON, encoding="utf-8") as fh:
        data = json.load(fh)
    for name in names:
        data[name] = {"subtitle": "subtitles.avatarbending." + name,
                      "sounds": [{"name": "avatarbending:" + sound_path(name),
                                  "volume": CUES[name]["volume"]}]}
    with open(SOUNDS_JSON, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(data, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def main():
    manifest = load_manifest()
    done = {e["name"] for e in manifest["cues"] if e.get("success")}
    only = sys.argv[1:]
    unknown = [n for n in only if n not in CUES]
    if unknown:
        sys.exit("unknown cues: " + ", ".join(unknown))
    names = [n for n in CUES if (not only or n in only)]
    skipped = [n for n in names if n in done]
    names = [n for n in names if n not in done]
    if skipped:
        print("already generated (never regenerated):", ", ".join(skipped))
    if not names:
        print("nothing to generate")
        merge_sounds_json(sorted(done))
        return
    key = read_key()
    os.makedirs(CACHE, exist_ok=True)
    print("cues:", len(names), "requested seconds:", sum(CUES[n]["seconds"] for n in names), flush=True)
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        entries = list(pool.map(lambda n: run_one(key, n, CUES[n]), names))
    by_name = {e["name"]: e for e in manifest["cues"]}
    for e in entries:
        if e.get("success") or e["name"] not in by_name or not by_name[e["name"]].get("success"):
            by_name[e["name"]] = e
    manifest["cues"] = sorted(by_name.values(), key=lambda e: list(CUES).index(e["name"]) if e["name"] in CUES else 999)
    manifest.setdefault("runs", []).append({"cues": [e["name"] for e in entries], "stats": dict(stats)})
    with open(MANIFEST, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(manifest, fh, indent=2)
        fh.write("\n")
    merge_sounds_json([e["name"] for e in manifest["cues"] if e.get("success")])
    print(json.dumps(stats), "ok:", sum(e["success"] for e in entries), "/", len(entries))


if __name__ == "__main__":
    main()
