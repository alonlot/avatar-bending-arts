# NOTE (provenance only): each line is generated once; do not regenerate a line that succeeded.
# This script reads the Fish Audio key from the FISH_API_KEY environment variable and never prints
# or stores it (see read_key for the cloud proxy case).
"""Generate the Avatar: Bending Arts NPC voice barks (battle shouts, short dialogue) with Fish Audio TTS.

Pipeline (same discipline as build_scripts/generate_fire_sounds.py):
  1. POST https://api.fish.audio/v1/tts once per line -> raw WAV cached in build_scripts/npc/raw_barks/
     (git-ignored). A raw file that already exists is reused and NEVER re-requested. Only a request
     that FAILED is retried (429 / 5xx / network). Auth or payment refusals (401/402/403) stop the
     whole run immediately: nothing is worked around.
  2. ffmpeg: trim silence at both ends, peak-normalise to about -1 dBFS, mono 44.1 kHz OGG Vorbis ->
     src/main/resources/assets/avatarbending/sounds/npc/<id>.ogg
  3. ffprobe every OGG; write build_scripts/npc/npc_barks_manifest.json (the test oracle),
     build_scripts/npc/npc_sounds_json_block.json (sounds.json entries) and
     build_scripts/npc/npc_bark_lang.json (subtitle + per-line lang keys). The two JSON data files
     only list lines whose OGG exists, so they never reference a missing sound.

Key: env FISH_API_KEY. In a cloud session whose network proxy injects the Authorization header for
api.fish.audio, set FISH_KEY_VIA_PROXY=1 instead: a placeholder bearer value is sent and the proxy
replaces it. The key is never printed, logged or written anywhere.

TTS model: header `model`, default s2.1-pro; override with env FISH_TTS_MODEL (e.g. s2.1-pro-free).

Usage:
  python generate_npc_barks.py --list            # print the line ids, no network, no key needed
  python generate_npc_barks.py fire_soldier_spot_1   # prove the pipeline on ONE line first
  python generate_npc_barks.py                   # the batch (already-generated lines are reused)
"""

import hashlib
import json
import os
import re
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor

KEY_ENV = "FISH_API_KEY"
PROXY_ENV = "FISH_KEY_VIA_PROXY"
MODEL_ENV = "FISH_TTS_MODEL"
DEFAULT_TTS_MODEL = "s2.1-pro"
API = "https://api.fish.audio/v1/tts"

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HERE, "..", ".."))
RAW_DIR = os.path.join(HERE, "raw_barks")
OUT_DIR = os.path.join(REPO, "src", "main", "resources", "assets", "avatarbending", "sounds", "npc")
MANIFEST = os.path.join(HERE, "npc_barks_manifest.json")
SOUNDS_BLOCK = os.path.join(HERE, "npc_sounds_json_block.json")
LANG_FILE = os.path.join(HERE, "npc_bark_lang.json")
MOD_ID = "avatarbending"
WORKERS = 3
MAX_ATTEMPTS = 5
TARGET_PEAK_DB = -1.0
SILENCE_DB = -45  # threshold for trimming leading/trailing silence

# Public "Fish Official" voices (author id d8b0991f96b44e489422ca2ddf0bd31d): generic designed
# voices, chosen by title/description/tags only. None clones a real actor, celebrity or character.
VOICES = {
    "gruff_soldier": {
        "model_id": "b1b4f30bc0f04d1ea366f0c209a0ed5f", "title": "Horror Narrator",
        "why": "deep, raspy, gravelly male voice (tags: deep, raspy, authoritative)"},
    "commanding": {
        "model_id": "bf322df2096a46f18c579d0baa36f41d", "title": "Adrian",
        "why": "deep, slow, measured, serious, dramatic middle-aged male narrator"},
    "elder_calm": {
        "model_id": "be3a29e6405b413292fe257325ef3f8e", "title": "George",
        "why": "male in his late seventies; calm, measured"},
    "female_warrior": {
        "model_id": "e3cd384158934cc9a01029cd7d278634", "title": "Laura",
        "why": "confident middle-aged female; deep, warm, calm, clear"},
    "young_monk": {
        "model_id": "264f4b16b61a4d63b00c5959ed55dbb9", "title": "Callum",
        "why": "calm, clear young British male"},
}

NATION_NAMES = {"fire": "Fire Nation", "water": "Water Tribe", "earth": "Earth Kingdom",
                "air": "Air Nomad", "avatar": "Avatar"}
ROLE_NAMES = {"soldier": "soldier", "master": "master", "sage": "sage", "warrior": "warrior",
              "monk": "monk", "elder": "elder", "state": "in the Avatar State"}
SITUATION_VERBS = {"spot": "shouts a warning", "attack": "battle cry", "hurt": "grunts in pain",
                   "flee": "calls a retreat", "victory": "gloats", "greet": "greets you",
                   "teach": "instructs", "refuse": "refuses", "shout": "roars"}

# Delivery direction sent to the model as an S2 bracket cue in front of the text. The manifest keeps
# the plain text separately; the cue is recorded as "delivery".
DELIVERY = {
    "spot": "[shouting]", "attack": "[shouting]", "hurt": "[groaning]", "flee": "[shouting]",
    "victory": "[confident]", "greet": "[calm]", "teach": "[calm]", "refuse": "[calm]",
}

# (nation, role, voice, {situation: [lines]}); ids are <nation>_<role>_<situation>_<n>.
GROUPS = [
    ("fire", "soldier", "gruff_soldier", {
        "spot": ["Halt! In the name of the Fire Lord!", "Intruder! Over there!"],
        "attack": ["Burn!", "Hyah!", "Take this!"],
        "hurt": ["Agh!", "You'll pay for that!"],
        "flee": ["Fall back! Fall back!"],
        "victory": ["Hah. Too easy."],
        "greet": ["Move along, citizen."],
    }),
    ("fire", "master", "commanding", {
        "spot": ["You dare challenge me?"],
        "attack": ["Feel the fire of the sun!", "Breathe... and strike!"],
        "hurt": ["Impressive. But not enough."],
        "victory": ["Fire is life, not only destruction."],
        "greet": ["Discipline first. Fire second."],
        "teach": ["Watch closely. The fire comes from the breath, not the muscles.",
                  "Again. Sharper. Feel the heat in your stance."],
        "refuse": ["You are not ready for this technique."],
    }),
    ("fire", "sage", "elder_calm", {
        "greet": ["The sacred flame welcomes you, traveller."],
        "teach": ["So it is true. The Avatar has returned to us."],
        "refuse": ["This relic is not yours to carry. Not yet."],
    }),
    ("water", "warrior", "female_warrior", {
        "spot": ["Stay back!"],
        "attack": ["Hah!", "Water, with me!"],
        "hurt": ["Ngh!"],
        "greet": ["Welcome to the tribe."],
    }),
    ("water", "master", "elder_calm", {
        "teach": ["Push and pull. Water flows with the moon."],
        "refuse": ["Patience. The ocean was not shaped in a day."],
    }),
    ("earth", "soldier", "gruff_soldier", {
        "spot": ["Who goes there?"],
        "attack": ["Rock solid!", "Hup!"],
        "hurt": ["Oof!"],
        "greet": ["Keep your nose clean inside the walls."],
    }),
    ("earth", "master", "commanding", {
        "teach": ["Stand your ground. Feel the earth beneath your feet."],
        "refuse": ["Earth is patient. So must you be."],
    }),
    ("air", "monk", "young_monk", {
        "spot": ["Please, let us not fight."],
        "attack": ["Hyah!", "Whoa, watch out!"],
        "greet": ["Peace be with you, friend."],
    }),
    ("air", "elder", "elder_calm", {
        "teach": ["Be like the leaf. Let the wind carry you."],
        "refuse": ["The path of air cannot be rushed."],
    }),
    ("avatar", "state", "commanding", {
        "shout": ["Enough!"],
    }),
]

# Per-line delivery overrides.
DELIVERY_OVERRIDE = {
    "avatar_state_shout_1": "[slow, powerful, deep and resonant, commanding, shouting]",
    "air_monk_spot_1": "[calm]",
    "air_monk_attack_2": "[surprised]",
    "fire_master_attack_2": "[determined]",
    "fire_master_hurt_1": "[confident]",
    "fire_master_spot_1": "[contemptuous]",
    "fire_sage_teach_1": "[moved]",
}


def build_lines():
    lines = {}
    for nation, role, voice, situations in GROUPS:
        for situation, texts in situations.items():
            for n, text in enumerate(texts, start=1):
                line_id = "%s_%s_%s_%d" % (nation, role, situation, n)
                assert re.fullmatch(r"[a-z]+_[a-z]+_[a-z]+_\d+", line_id), line_id
                lines[line_id] = {
                    "id": line_id, "text": text, "nation": nation, "role": role,
                    "situation": situation, "voice": voice,
                    "delivery": DELIVERY_OVERRIDE.get(line_id, DELIVERY.get(situation, "")),
                }
    return lines


LINES = build_lines()


class FatalApiError(RuntimeError):
    """Auth / payment refusal: stop the run, do not work around it."""


def read_key():
    key = os.environ.get(KEY_ENV, "").strip()
    if key:
        return key
    if os.environ.get(PROXY_ENV) == "1":
        return "proxy-injected"
    sys.exit("%s is not set (or set %s=1 where a network proxy injects the Authorization header). "
             "Nothing was requested." % (KEY_ENV, PROXY_ENV))


def request_wav(key, line, tts_model):
    text = (line["delivery"] + " " + line["text"]).strip()
    payload = {"text": text, "reference_id": VOICES[line["voice"]]["model_id"], "format": "wav",
               "sample_rate": 44100, "normalize": True, "latency": "normal"}
    req = urllib.request.Request(
        API, data=json.dumps(payload).encode("utf-8"),
        headers={"Authorization": "Bearer " + key, "Content-Type": "application/json",
                 "model": tts_model}, method="POST")
    with urllib.request.urlopen(req, timeout=180) as resp:
        return resp.read()


stats_lock = threading.Lock()
stats = {"requests": 0, "retries_of_failures": 0, "reused_raw": 0}
abort = threading.Event()


def generate(key, line, tts_model):
    """Returns (raw_path, info). Each line is requested at most once: an existing raw WAV is reused."""
    raw = os.path.join(RAW_DIR, line["id"] + ".wav")
    if os.path.exists(raw) and os.path.getsize(raw) > 0:
        with stats_lock:
            stats["reused_raw"] += 1
        return raw, {"reused_existing_raw": True}
    last_err = None
    for attempt in range(1, MAX_ATTEMPTS + 1):
        if abort.is_set():
            raise RuntimeError("run aborted after an auth/payment refusal")
        with stats_lock:
            stats["requests"] += 1
            if attempt > 1:
                stats["retries_of_failures"] += 1
        try:
            data = request_wav(key, line, tts_model)
            if len(data) < 1000:
                raise RuntimeError("suspiciously small response (%d bytes)" % len(data))
            tmp = raw + ".part"
            with open(tmp, "wb") as fh:
                fh.write(data)
            os.replace(tmp, raw)
            return raw, {"attempts": attempt, "tts_model": tts_model}
        except urllib.error.HTTPError as e:
            body = e.read().decode("utf-8", "replace")[:300]
            last_err = "HTTP %d %s" % (e.code, body)
            if e.code in (401, 402, 403):
                abort.set()
                raise FatalApiError(last_err)
            if e.code == 429 or e.code >= 500:
                time.sleep(5 * attempt)
                continue
            break
        except FatalApiError:
            raise
        except Exception as e:  # network error: nothing was generated
            last_err = repr(e)[:300]
            time.sleep(3 * attempt)
    raise RuntimeError(last_err)


def peak_db(path):
    r = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", path, "-af", "volumedetect",
                        "-f", "null", "-"], capture_output=True, text=True)
    m = re.search(r"max_volume:\s*(-?[\d.]+) dB", r.stderr)
    if not m:
        raise RuntimeError("volumedetect failed for " + path)
    return float(m.group(1))


def to_ogg(raw, out_ogg, work_dir):
    """Trim silence at both ends, mono 44.1 kHz, peak-normalise to TARGET_PEAK_DB, encode Vorbis."""
    trimmed = os.path.join(work_dir, os.path.basename(out_ogg) + ".trim.wav")
    trim = ("silenceremove=start_periods=1:start_threshold={t}dB:start_silence=0.02,"
            "areverse,silenceremove=start_periods=1:start_threshold={t}dB:start_silence=0.05,"
            "areverse").format(t=SILENCE_DB)
    subprocess.run(["ffmpeg", "-y", "-hide_banner", "-i", raw, "-af", trim, "-ac", "1", "-ar",
                    "44100", "-c:a", "pcm_s16le", trimmed], check=True, capture_output=True)
    gain = TARGET_PEAK_DB - peak_db(trimmed)
    os.makedirs(os.path.dirname(out_ogg), exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-hide_banner", "-i", trimmed, "-af", "volume=%.2fdB" % gain,
                    "-ac", "1", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "5",
                    "-map_metadata", "-1", out_ogg], check=True, capture_output=True)
    os.remove(trimmed)
    return round(gain, 2)


def probe(ogg):
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries",
                        "stream=codec_name,channels,sample_rate:format=duration", "-of", "json", ogg],
                       capture_output=True, text=True)
    j = json.loads(r.stdout)
    s = j["streams"][0]
    return {"codec": s["codec_name"], "channels": s["channels"], "sample_rate": s["sample_rate"],
            "duration_seconds": round(float(j["format"]["duration"]), 3)}


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        h.update(fh.read())
    return h.hexdigest()


def run_one(key, line, tts_model):
    voice = VOICES[line["voice"]]
    ogg = os.path.join(OUT_DIR, line["id"] + ".ogg")
    entry = {"id": line["id"], "text": line["text"], "delivery": line["delivery"],
             "nation": line["nation"], "role": line["role"], "situation": line["situation"],
             "voice": line["voice"], "voice_model_id": voice["model_id"],
             "voice_title": voice["title"],
             "file": os.path.relpath(ogg, REPO).replace(os.sep, "/"),
             "sound": "%s:npc/%s" % (MOD_ID, line["id"])}
    try:
        raw, info = generate(key, line, tts_model)
        entry.update(info)
        entry["normalise_gain_db"] = to_ogg(raw, ogg, RAW_DIR)
        p = probe(ogg)
        entry["duration_seconds"] = p["duration_seconds"]
        entry["bytes"] = os.path.getsize(ogg)
        entry["sha256"] = sha256(ogg)
        entry["probe"] = {"codec": p["codec"], "channels": p["channels"],
                          "sample_rate": p["sample_rate"]}
        ok = (p["codec"] == "vorbis" and p["channels"] == 1 and p["sample_rate"] == "44100"
              and 0.15 <= p["duration_seconds"] <= 8.0)
        entry["success"] = bool(ok)
        entry["check"] = "ok" if ok else "format/length outside tolerance (kept, not redone)"
    except Exception as e:
        entry["success"] = False
        entry["error"] = str(e)[:300]
        print("FAILED", line["id"], entry["error"], flush=True)
        return entry
    print("done", line["id"], entry["duration_seconds"], "s", flush=True)
    return entry


def event_name(nation, role, situation):
    return "npc.%s.%s.%s" % (nation, role, situation)


def write_data_files(entries):
    """sounds.json block + lang, only for lines whose OGG exists (successful entries)."""
    ok = [e for e in entries if e.get("success")]
    groups = {}
    for e in ok:
        groups.setdefault((e["nation"], e["role"], e["situation"]), []).append(e)
    block, lang = {}, {}
    for (nation, role, situation), es in sorted(groups.items()):
        es.sort(key=lambda e: int(e["id"].rsplit("_", 1)[1]))
        name = event_name(nation, role, situation)
        subtitle_key = "subtitles.%s.%s" % (MOD_ID, name)
        block[name] = {"sounds": [{"name": e["sound"]} for e in es], "subtitle": subtitle_key}
        if len(es) == 1:
            lang[subtitle_key] = es[0]["text"]
        else:
            lang[subtitle_key] = "%s %s %s" % (NATION_NAMES[nation], ROLE_NAMES[role],
                                               SITUATION_VERBS[situation])
    for e in sorted(ok, key=lambda e: e["id"]):
        lang["npc.%s.line.%s" % (MOD_ID, e["id"])] = e["text"]
    with open(SOUNDS_BLOCK, "w", encoding="utf-8") as fh:
        json.dump(block, fh, indent=2, ensure_ascii=False)
        fh.write("\n")
    with open(LANG_FILE, "w", encoding="utf-8") as fh:
        json.dump(lang, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def load_previous_entries():
    if not os.path.exists(MANIFEST):
        return {}
    with open(MANIFEST, encoding="utf-8") as fh:
        return {e["id"]: e for e in json.load(fh).get("lines", [])}


def main():
    args = sys.argv[1:]
    if args == ["--list"]:
        for line_id, line in LINES.items():
            print(line_id, line["voice"], repr(line["text"]))
        print(len(LINES), "lines")
        return
    unknown = [a for a in args if a not in LINES]
    if unknown:
        sys.exit("unknown line id(s): %s" % ", ".join(unknown))
    key = read_key()
    tts_model = os.environ.get(MODEL_ENV, "").strip() or DEFAULT_TTS_MODEL
    os.makedirs(RAW_DIR, exist_ok=True)
    os.makedirs(OUT_DIR, exist_ok=True)
    ids = [i for i in LINES if not args or i in args]
    print("lines:", len(ids), "tts model:", tts_model, flush=True)
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        new_entries = list(pool.map(lambda i: run_one(key, LINES[i], tts_model), ids))

    # Merge with the previous manifest so a partial run keeps earlier successes.
    merged = load_previous_entries()
    for e in new_entries:
        if e.get("success") or e["id"] not in merged or not merged[e["id"]].get("success"):
            merged[e["id"]] = e
    entries = [merged[i] for i in LINES if i in merged]
    manifest = {
        "tts_api": API, "tts_model": tts_model,
        "voices": {k: {"model_id": v["model_id"], "title": v["title"], "why": v["why"]}
                   for k, v in VOICES.items()},
        "format": {"codec": "vorbis", "channels": 1, "sample_rate": 44100,
                   "peak_dbfs": TARGET_PEAK_DB, "silence_trim_db": SILENCE_DB},
        "lines": entries,
        "last_run_stats": dict(stats),
    }
    with open(MANIFEST, "w", encoding="utf-8") as fh:
        json.dump(manifest, fh, indent=2, ensure_ascii=False)
        fh.write("\n")
    write_data_files(entries)
    ok = sum(1 for e in entries if e.get("success"))
    total_bytes = sum(e.get("bytes", 0) for e in entries if e.get("success"))
    print(json.dumps(stats), "ok:", ok, "/", len(LINES), "ogg bytes:", total_bytes)
    if abort.is_set():
        sys.exit("STOPPED: the API refused the request (auth or payment). See the errors above.")


if __name__ == "__main__":
    main()
