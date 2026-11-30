# Air sound catalog: the ONE place where every air sound cue is defined and generated.
# Ownership (coordinator ruling, 2026-11-30): lane-air owns this catalog and every ability cue.
# lane-air-world adds only world/ambient cues (temple chimes, bison, wind) into the WORLD section
# below, after checking air_sounds_manifest.json so nothing is paid for twice.
#
# Credit discipline (LANE_RULES "Sound"):
# - every cue is generated EXACTLY ONCE. A cue that the manifest already records as a success is
#   never requested again, even if it is named on the command line (pass --force-NAME is NOT
#   offered on purpose). An existing raw MP3 in the raw cache is reused, never re-requested.
# - only a request that FAILED is retried (429/5xx wait and retry that one request).
# - run ONE cue first to prove the pipeline before a batch.
# The ElevenLabs key comes only from env ELEVENLABS_API_KEY; in cloud sessions where the proxy
# injects it, set ELEVENLABS_KEY_VIA_PROXY=1. The key is never printed or stored.
"""Generate the air sound cues through the ElevenLabs sound-generation API.

Output: mono 44.1 kHz OGG Vorbis in src/main/resources/assets/avatarbending/sounds/air/<name>.ogg.
Manifest: build_scripts/air/air_sounds_manifest.json (merged per run, never truncated; it is the
test oracle for the air sound-asset JUnit test).
Usage: python3 build_scripts/air/generate_air_sounds.py [--list] [cue ...]
With no cue names it generates every catalog cue that is not yet a success in the manifest.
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
OUT_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "sounds", "air")
RAW_DIR = os.environ.get("AIR_SFX_RAW_DIR", os.path.join(ROOT, "build", "air_sfx_raw"))
MANIFEST = os.path.join(HERE, "air_sounds_manifest.json")
WORKERS = 3
MAX_ATTEMPTS = 6

STYLE = (" Avatar: The Last Airbender airbending sound effect: clean rushing wind shaped by a "
         "martial arts movement, airy and light, no fire, no water splash, no voice, no music.")
WORLD_STYLE = " Calm Himalayan mountain monastery ambience, no voice, no music."


def cue(abilities, beat, prompt, seconds, loop=False, influence=0.6, style=STYLE):
    return dict(abilities=abilities, beat=beat, prompt=prompt + style, seconds=seconds,
                loop=loop, influence=influence)


# --- ABILITY CUES (lane-air) -------------------------------------------------------------------
# One entry per ability beat (windup / release / loop / impact), added family by family in
# Plan 4B. Names: <family>_<beat>. Shared cues list every ability id that uses them.
ABILITY_CUES = {
}

# --- WORLD / AMBIENT CUES (lane-air-world appends here) -----------------------------------------
# Temple chimes, bison, wind, gates, airball. Names: world_<thing>_<beat>. Use style=WORLD_STYLE
# or STYLE as fits.
WORLD_CUES = {
    # lane-air-world (Plan 4C): generated once before this catalog existed; marked success in the
    # manifest, so they are never requested again. Prompts are recorded exactly as sent.
    "world_zephyr_yard_hum": cue(["ZEPHYR_HUM"], "ambient loop (spec 5 Zephyr Yard)",
        "A constant droning low-pitched hum of mountain wind passing over wooden vanes and carved panels in an open courtyard, steady and meditative, soft breathy air on top, seamless loop. Avatar: The Last Airbender Air Nomad temple atmosphere: organic, breathy, natural wind made by mouth and air, peaceful, no voice, no music.",
        6.0, loop=True, style=""),
    "world_wind_hallway_loop": cue(["WIND_HALLWAY"], "ambient loop (spec 5 wind hallways)",
        "Wind channelled through a long tall open stone corridor, a gentle continuous rush with a hollow resonant tone, distant gusts rising and falling, seamless loop. Avatar: The Last Airbender Air Nomad temple atmosphere: organic, breathy, natural wind made by mouth and air, peaceful, no voice, no music.",
        6.0, loop=True, style=""),
    "world_chimes_ring": cue(["CHIMES"], "chimes rung by a breeze",
        "A breeze rings a small set of hollow bamboo and thin brass wind chimes, delicate airy clinks and soft tones that fade into the wind. Avatar: The Last Airbender Air Nomad temple atmosphere: organic, breathy, natural wind made by mouth and air, peaceful, no voice, no music.",
        3.0, loop=False, style=""),
    "world_anointing_chimes": cue(["ANOINTING"], "end of the master gate (spec 4 stage 3)",
        "A rolling gust of incense smoke sweeps through a temple hall and rings many wind chimes one after another, building into a bright shimmering cascade of chimes, then settling into a soft sacred stillness. Avatar: The Last Airbender Air Nomad temple atmosphere: organic, breathy, natural wind made by mouth and air, peaceful, no voice, no music.",
        5.0, loop=False, style=""),
    "world_gates_awakening": cue(["AWAKENING"], "awakening at the airbending gates",
        "A soft rush of wind spirals upward around a person, a rising airy whoosh that swirls and lifts, ending in one clear bright exhaled breath of release, a moment of awakening. Avatar: The Last Airbender Air Nomad temple atmosphere: organic, breathy, natural wind made by mouth and air, peaceful, no voice, no music.",
        3.5, loop=False, style=""),
    "world_gate_panels_spin_loop": cue(["GATE_SPIN"], "the airbending gates spinning",
        "Heavy flat wooden panels spinning fast on creaking wooden hubs, rhythmic overlapping swish swish of air cut by the turning boards, a soft wooden knock now and then. Avatar: The Last Airbender Air Nomad temple atmosphere: organic, breathy, natural wind made by mouth and air, peaceful, no voice, no music.",
        3.0, loop=True, style=""),
    "world_air_door_open": cue(["DOOR_OPEN"], "airbending door: pipes then the door",
        "Air blown hard through a ring of horn-like wooden pipes set in a thick temple door, a low hollow organ-like moan rising in pitch, then heavy gears clunk and the great wooden door rumbles slowly open. Avatar: The Last Airbender Air Nomad temple atmosphere: organic, breathy, natural wind made by mouth and air, peaceful, no voice, no music.",
        4.0, loop=False, style=""),
    "world_airball_goal": cue(["AIRBALL_GOAL"], "airball scores",
        "A light hollow wooden ball thunks into a wooden goal ring that spins with a fast rattling whirr and slows down. Avatar: The Last Airbender Air Nomad temple atmosphere: organic, breathy, natural wind made by mouth and air, peaceful, no voice, no music.",
        2.0, loop=False, style=""),
}

CUES = {**ABILITY_CUES, **WORLD_CUES}
assert len(CUES) == len(ABILITY_CUES) + len(WORLD_CUES), "duplicate cue name across sections"


def load_manifest():
    if not os.path.exists(MANIFEST):
        return {"cues": []}
    with open(MANIFEST, encoding="utf-8") as fh:
        return json.load(fh)


def read_key():
    key = os.environ.get(KEY_ENV, "").strip()
    if key:
        return key
    if os.environ.get(PROXY_ENV) == "1":
        return "proxy-injected"
    sys.exit(f"{KEY_ENV} is not set (or set {PROXY_ENV}=1 where a proxy injects the key). "
             "Nothing was requested.")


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
    """Returns (mp3_path, info). Generated at most once: an existing raw MP3 is reused."""
    mp3 = os.path.join(RAW_DIR, name + ".mp3")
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
                with_loop = False  # the failed request cost nothing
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
    entry = {"name": name, "abilities": spec["abilities"], "beat": spec["beat"],
             "prompt": spec["prompt"], "duration": spec["seconds"], "loop": spec["loop"],
             "file": "sounds/air/%s.ogg" % name,
             "section": "world" if name in WORLD_CUES else "ability"}
    try:
        mp3, info = generate(key, name, spec)
        entry.update(info)
        ogg = to_ogg(mp3, name)
        entry["bytes"] = os.path.getsize(ogg)
        entry["probe"] = probe(ogg)
        ok = (entry["bytes"] > 0 and abs(entry["probe"]["actual_seconds"] - spec["seconds"])
              <= max(0.6, spec["seconds"] * 0.35)
              and entry["probe"]["codec"] == "vorbis" and entry["probe"]["channels"] == 1)
        # A paid result that is out of tolerance is KEPT (success), only flagged: never redone.
        entry["success"] = entry["bytes"] > 0
        entry["check"] = "ok" if ok else "length/format outside tolerance (kept, not redone)"
    except Exception as e:
        entry["success"] = False
        entry["error"] = str(e)[:300]
        print("FAILED", name, entry["error"], flush=True)
        return entry
    print("done", name, entry["probe"]["actual_seconds"], "s", flush=True)
    return entry


def main():
    args = sys.argv[1:]
    manifest = load_manifest()
    done = {e["name"] for e in manifest["cues"] if e.get("success")}
    if args[:1] == ["--list"]:
        for n in CUES:
            print(("DONE " if n in done else "todo ") + n)
        return
    unknown = [a for a in args if a not in CUES]
    if unknown:
        sys.exit("unknown cue(s): %s" % unknown)
    names = [n for n in (args or list(CUES)) if n not in done]
    skipped = [n for n in args if n in done]
    if skipped:
        print("already generated, not requested again:", skipped)
    if not names:
        print("nothing to generate")
        return
    key = read_key()
    os.makedirs(RAW_DIR, exist_ok=True)
    os.makedirs(OUT_DIR, exist_ok=True)
    print("cues:", len(names), "requested seconds:", sum(CUES[n]["seconds"] for n in names), flush=True)
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        entries = list(pool.map(lambda n: run_one(key, n, CUES[n]), names))
    by_name = {e["name"]: e for e in manifest["cues"]}
    for e in entries:
        if e["success"] or e["name"] not in by_name or not by_name[e["name"]].get("success"):
            by_name[e["name"]] = e
    manifest["cues"] = [by_name[n] for n in sorted(by_name)]
    runs = manifest.setdefault("runs", [])
    runs.append(dict(stats))
    with open(MANIFEST, "w", encoding="utf-8") as fh:
        json.dump(manifest, fh, indent=2)
    print(json.dumps(stats), "ok:", sum(e["success"] for e in entries), "/", len(entries))


if __name__ == "__main__":
    main()
