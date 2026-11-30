"""Generate the Air Nomad WORLD sound cues (Plan 4C, lane air-world) through the ElevenLabs SFX API.

Ruling R-AW-SOUNDSPLIT: this lane generates only temple / world cues. The plan's ability "hero"
cues (air blast, breath of wind, scooter, tornado, blades) belong to the air abilities lane (4B and
its sound pass) so no cue is paid for twice.

Credit discipline (LANE_RULES "Sound"): every cue is generated EXACTLY ONCE. A raw MP3 already in the
cache (build/air_world_sfx_raw/) is reused; an OGG already committed is never regenerated (the script
skips it). Only a FAILED request is retried. The key comes only from ELEVENLABS_API_KEY, or set
ELEVENLABS_KEY_VIA_PROXY=1 where the network proxy injects it. Never printed or stored.

Output: mono 44.1 kHz OGG Vorbis in assets/avatarbending/sounds/air/, and
build_scripts/air/air_world_sounds_manifest.json (also the test oracle).

    ELEVENLABS_KEY_VIA_PROXY=1 python build_scripts/air/generate_air_world_sounds.py zephyr_yard_hum
    ELEVENLABS_KEY_VIA_PROXY=1 python build_scripts/air/generate_air_world_sounds.py      # all missing
"""

import json
import os
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request

KEY_ENV = "ELEVENLABS_API_KEY"
PROXY_ENV = "ELEVENLABS_KEY_VIA_PROXY"
API = "https://api.elevenlabs.io/v1/sound-generation"
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
OUT_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "sounds", "air")
TMP_DIR = os.path.join(ROOT, "build", "air_world_sfx_raw")
MANIFEST = os.path.join(HERE, "air_world_sounds_manifest.json")
MAX_ATTEMPTS = 6

STYLE = (" Avatar: The Last Airbender Air Nomad temple atmosphere: organic, breathy, natural wind "
         "made by mouth and air, peaceful, no voice, no music.")


def cue(moment, beat, prompt, seconds, loop=False, influence=0.6):
    return dict(abilities=[moment], beat=beat, prompt=prompt, seconds=seconds, loop=loop,
                influence=influence)


CUES = {
    "zephyr_yard_hum": cue("ZEPHYR_HUM", "ambient loop (spec 5 Zephyr Yard)",
        "A constant droning low-pitched hum of mountain wind passing over wooden vanes and carved "
        "panels in an open courtyard, steady and meditative, soft breathy air on top, seamless loop."
        + STYLE, 6.0, loop=True),
    "wind_hallway_loop": cue("WIND_HALLWAY", "ambient loop (spec 5 wind hallways)",
        "Wind channelled through a long tall open stone corridor, a gentle continuous rush with a "
        "hollow resonant tone, distant gusts rising and falling, seamless loop." + STYLE, 6.0, loop=True),
    "temple_wind_chimes": cue("CHIMES", "chimes rung by a breeze",
        "A breeze rings a small set of hollow bamboo and thin brass wind chimes, delicate airy "
        "clinks and soft tones that fade into the wind." + STYLE, 3.0),
    "anointing_chimes": cue("ANOINTING", "end of the master gate (spec 4 stage 3)",
        "A rolling gust of incense smoke sweeps through a temple hall and rings many wind chimes one "
        "after another, building into a bright shimmering cascade of chimes, then settling into a "
        "soft sacred stillness." + STYLE, 5.0),
    "gates_awakening": cue("AWAKENING", "awakening at the airbending gates",
        "A soft rush of wind spirals upward around a person, a rising airy whoosh that swirls and "
        "lifts, ending in one clear bright exhaled breath of release, a moment of awakening." + STYLE, 3.5),
    "gate_panels_spin": cue("GATE_SPIN", "the airbending gates spinning",
        "Heavy flat wooden panels spinning fast on creaking wooden hubs, rhythmic overlapping swish "
        "swish of air cut by the turning boards, a soft wooden knock now and then." + STYLE, 3.0, loop=True),
    "air_door_pipes": cue("DOOR_OPEN", "airbending door: pipes then the door",
        "Air blown hard through a ring of horn-like wooden pipes set in a thick temple door, a low "
        "hollow organ-like moan rising in pitch, then heavy gears clunk and the great wooden door "
        "rumbles slowly open." + STYLE, 4.0),
    "airball_goal_spin": cue("AIRBALL_GOAL", "airball scores",
        "A light hollow wooden ball thunks into a wooden goal ring that spins with a fast rattling "
        "whirr and slows down." + STYLE, 2.0),
}


def read_key():
    key = os.environ.get(KEY_ENV, "").strip()
    if key:
        return key
    if os.environ.get(PROXY_ENV) == "1":
        return "proxy-injected"
    sys.exit(f"{KEY_ENV} is not set (or set {PROXY_ENV}=1 where a proxy injects the key). Nothing was requested.")


def request_mp3(key, spec, with_loop):
    payload = {"text": spec["prompt"], "duration_seconds": spec["seconds"],
               "prompt_influence": spec["influence"]}
    if with_loop:
        payload["loop"] = True
        payload["model_id"] = "eleven_text_to_sound_v2"
    req = urllib.request.Request(
        API, data=json.dumps(payload).encode("utf-8"),
        headers={"xi-api-key": key, "Content-Type": "application/json"}, method="POST")
    with urllib.request.urlopen(req, timeout=180) as resp:
        cost = resp.headers.get("character-cost")
        return resp.read(), cost


stats_lock = threading.Lock()
stats = {"requests": 0, "retries_of_failures": 0, "credits": 0}


def generate(key, name, spec):
    """Returns (mp3_path, info). Generated at most once: an existing MP3 is reused."""
    mp3 = os.path.join(TMP_DIR, name + ".mp3")
    if os.path.exists(mp3) and os.path.getsize(mp3) > 0:
        return mp3, {"reused_existing_mp3": True}
    with_loop = spec["loop"]
    last_err = None
    for attempt in range(1, MAX_ATTEMPTS + 1):
        with stats_lock:
            stats["requests"] += 1
            if attempt > 1:
                stats["retries_of_failures"] += 1
        try:
            data, cost = request_mp3(key, spec, with_loop)
            with open(mp3, "wb") as fh:
                fh.write(data)
            if cost and cost.isdigit():
                with stats_lock:
                    stats["credits"] += int(cost)
            return mp3, {"attempts": attempt, "character_cost": cost, "loop_flag_sent": with_loop}
        except urllib.error.HTTPError as e:
            body = e.read().decode("utf-8", "replace")[:300]
            last_err = "HTTP %d %s" % (e.code, body)
            if e.code == 429 or e.code >= 500:
                time.sleep(5 * attempt)
                continue
            if e.code in (400, 422) and with_loop and "loop" in body.lower():
                with_loop = False  # model rejected the loop flag; the failed request cost nothing
                continue
            break
        except Exception as e:  # network error: nothing was generated
            last_err = repr(e)[:300]
            time.sleep(3 * attempt)
    raise RuntimeError(last_err)


def to_ogg(mp3, name):
    ogg = os.path.join(OUT_DIR, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-i", mp3, "-ac", "1", "-ar", "44100", "-c:a", "libvorbis",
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



def run_one(key, name, spec):
    ogg_rel = "assets/avatarbending/sounds/air/%s.ogg" % name
    entry = {"name": name, "moment": spec["abilities"][0], "beat": spec["beat"],
             "prompt": spec["prompt"], "duration": spec["seconds"], "loop": spec["loop"],
             "file": ogg_rel}
    if os.path.exists(os.path.join(OUT_DIR, name + ".ogg")):
        entry["skipped"] = "ogg already exists: never regenerated"
        entry["probe"] = probe(os.path.join(OUT_DIR, name + ".ogg"))
        entry["success"] = True
        return entry
    try:
        mp3, info = generate(key, name, spec)
        entry.update(info)
        ogg = to_ogg(mp3, name)
        entry["bytes"] = os.path.getsize(ogg)
        entry["probe"] = probe(ogg)
        ok = (entry["bytes"] > 0 and entry["probe"]["codec"] == "vorbis"
              and entry["probe"]["channels"] == 1 and entry["probe"]["sample_rate"] == "44100")
        entry["success"] = bool(ok)
    except Exception as e:
        entry["success"] = False
        entry["error"] = str(e)[:300]
    return entry


def main():
    names = sys.argv[1:] or list(CUES)
    unknown = [n for n in names if n not in CUES]
    if unknown:
        sys.exit("unknown cue(s): %s" % unknown)
    os.makedirs(OUT_DIR, exist_ok=True)
    os.makedirs(TMP_DIR, exist_ok=True)
    key = read_key()
    manifest = {}
    if os.path.exists(MANIFEST):
        manifest = {e["name"]: e for e in json.load(open(MANIFEST, encoding="utf-8"))["cues"]}
    for name in names:
        entry = run_one(key, name, CUES[name])
        if not entry.get("skipped") or name not in manifest:
            manifest[name] = entry
        print("%-22s %s %s" % (name, "ok" if entry["success"] else "FAILED",
                               entry.get("probe", entry.get("error", ""))))
    out = {"cues": [manifest[n] for n in CUES if n in manifest], "stats": stats}
    with open(MANIFEST, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(out, fh, indent=2)
        fh.write("\n")


if __name__ == "__main__":
    main()
