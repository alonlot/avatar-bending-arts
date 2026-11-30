"""Generate the Water Tribe GEAR and CULTURE sound cues (Plan 2B) through the ElevenLabs SFX API.

    ELEVENLABS_KEY_VIA_PROXY=1 python3 build_scripts/water/generate_water_gear_sounds.py [cue ...]

Follows build_scripts/generate_fire_sounds.py (LANE_RULES "Sound"):
- every cue is generated EXACTLY ONCE: a cue whose OGG already exists under
  assets/avatarbending/sounds/water/ is never requested again, and a raw MP3 already in the raw
  cache is reused, never re-requested. Only a request that FAILED is retried.
- the key comes only from env ELEVENLABS_API_KEY; with ELEVENLABS_KEY_VIA_PROXY=1 a placeholder is
  sent and the cloud proxy injects the real key. The key is never printed, logged or stored.
- output is mono 44.1 kHz OGG Vorbis; build_scripts/water/water_gear_sounds_manifest.json records
  every cue (merged, never overwritten) and is the test oracle (WaterGearSoundAssetsTest).

File layout rule shared with generate_water_sounds_json.py: cue `water.a.b` lives at
sounds/water/a/b.ogg; after a run, re-run generate_water_sounds_json.py to point the cue at its file.
Ability cues (families, palette, the eight hero cues) belong to the water ABILITY lane, not here.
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
ROOT = os.path.dirname(os.path.dirname(HERE))
SOUNDS = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "sounds")
RAW_DIR = os.path.join(ROOT, "build", "water_gear_sfx_raw")  # raw MP3 cache (reused on re-runs)
MANIFEST = os.path.join(HERE, "water_gear_sounds_manifest.json")
WORKERS = 3
MAX_ATTEMPTS = 6

STYLE = (" Sound effect for an Avatar: The Last Airbender style Water Tribe game, polar coast, natural"
         " materials (bone, whale tooth, seal leather, ice, wood), clean and close, no voice, no music.")


def cue(prompt, seconds, influence=0.55, loop=False):
    return dict(prompt=prompt + STYLE, seconds=seconds, influence=influence, loop=loop)


CUES = {
    "water.item.water_skin_fill": cue(
        "Filling a soft leather water skin from a cold pool: a gulping glug of water pouring into a "
        "pouch, the leather swelling and creaking, a final small slosh as a cork stopper is pushed in.", 1.6),
    "water.item.spring_draw": cue(
        "Drawing glowing spirit water from a sacred pond into a small glass vial: a delicate trickle, "
        "a soft bright shimmer like tiny bells under water, calm and reverent.", 2.0),
    "water.item.vial_revive": cue(
        "Mystical spirit water bringing a fallen warrior back to life: a deep soft inhale of light, a "
        "rising watery shimmer with chime overtones swelling into a warm glowing bloom, then calm.", 2.5),
    "water.item.battle_club_disarm": cue(
        "A heavy bone war club hooks an enemy weapon and wrenches it away: a hard wooden-bone clack, a "
        "scraping twist, and a weapon clattering away.", 1.0),
    "water.item.jaw_blade_sense": cue(
        "A blade carved from a shark jaw quietly hums as it senses footsteps through the ice: a low "
        "dry resonant buzz with faint ticking vibrations, eerie and subtle.", 1.2),
    "water.item.boomerang_throw": cue(
        "A wooden boomerang thrown hard: a sharp release snap then a fast spinning whirr whooshing "
        "away into the distance with doppler.", 1.0),
    "water.item.boomerang_catch": cue(
        "A spinning wooden boomerang whirring back and caught in a gloved hand: rising whirr, then a "
        "solid leather slap of the catch.", 1.0),
    "water.item.flower_star_throw": cue(
        "A small frozen flower-shaped throwing star flicked from the fingers: a crisp tiny whip of air "
        "with a faint icy crystalline tinkle.", 0.6),
    "water.item.flower_star_shatter": cue(
        "A small ice throwing star striking stone and shattering: a bright crisp crack and a sprinkle "
        "of tiny ice shards tinkling on the ground.", 0.8),
    "water.item.tangle_mine_arm": cue(
        "Setting a floating bamboo and seaweed contact mine on water: a wooden knock, a rope cinched "
        "tight, a small splash as it settles and bobs.", 1.0),
    "water.item.tangle_mine_burst": cue(
        "A tangle mine bursting on contact: a muffled underwater thump, a big splash, and wet seaweed "
        "ropes whipping out and snaring, no fire, no metal debris.", 1.4),
    "water.item.pump_spray": cue(
        "A hand-cranked wooden water pump dousing a fire: rhythmic wooden creak, a pressurised water "
        "spray hissing on flames and steam rising.", 1.8),
    "water.item.wolf_shield_thrust": cue(
        "A bone-tipped spear thrust through the notch of a round wooden wolf-head shield after a "
        "block: a dull wooden shield thud immediately followed by a fast stabbing whoosh and a hit.", 0.9),
    "water.item.betrothal_carve": cue(
        "Carving a small stone betrothal pendant with a knife: careful scraping and light chipping of "
        "a soft stone, a gentle brush of dust blown off.", 1.6),
    "water.item.betrothal_bond": cue(
        "A betrothal necklace fastened and a promise sealed: a soft ribbon tie, a warm gentle chime "
        "that blooms and fades, tender and hopeful.", 1.8),
    "water.item.betrothal_partner_fell": cue(
        "A sorrowful distant omen that a loved one has fallen: a low cold wind gust and a single long "
        "mournful bone-flute tone fading out.", 2.2),
    "water.item.skiff_paddle": cue(
        "A flat-bottomed swamp skiff propelled through murky water by a bender's rigid stroke: a "
        "rhythmic deep water push and gurgle against a wooden hull.", 1.4),
    "water.ice_dodging.start": cue(
        "The start of a rite of passage boat run between icebergs: a low Water Tribe horn call over "
        "open polar sea, a canoe paddle dipping in.", 2.2),
    "water.ice_dodging.collision": cue(
        "A small wooden sailboat grazing an iceberg: a hollow wooden knock and a long grinding scrape "
        "of hull against ice.", 1.0),
    "water.ice_dodging.finish": cue(
        "A boat run through the ice field completed: water rushing out into calm open sea and a short "
        "proud rising horn flourish.", 2.0),
    "water.ice_dodging.mark": cue(
        "A ceremonial mark painted on a forehead with a brush dipped in blue pigment: a soft wet brush "
        "stroke, then a deep warm resonant drum hit of honor.", 1.8),
}


def file_for(name):
    """water.item.boomerang_throw -> sounds/water/item/boomerang_throw.ogg (shared layout rule)."""
    return os.path.join(SOUNDS, *name.split(".")) + ".ogg"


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
    req = urllib.request.Request(
        API, data=json.dumps(payload).encode("utf-8"),
        headers={"xi-api-key": key, "Content-Type": "application/json"}, method="POST")
    with urllib.request.urlopen(req, timeout=180) as resp:
        return resp.read(), resp.headers.get("character-cost")


stats_lock = threading.Lock()
stats = {"requests": 0, "retries_of_failures": 0, "credits": 0, "skipped_existing_ogg": 0}


def generate(key, name, spec):
    mp3 = os.path.join(RAW_DIR, name + ".mp3")
    if os.path.exists(mp3) and os.path.getsize(mp3) > 0:
        return mp3, {"reused_existing_mp3": True}
    last_err = None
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
            last_err = "HTTP %d %s" % (e.code, body)
            if e.code == 429 or e.code >= 500:
                time.sleep(5 * attempt)
                continue
            break
        except Exception as e:  # network error: nothing was generated
            last_err = repr(e)[:300]
            time.sleep(3 * attempt)
    raise RuntimeError(last_err)


def to_ogg(mp3, ogg):
    os.makedirs(os.path.dirname(ogg), exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-i", mp3, "-ac", "1", "-ar", "44100", "-c:a", "libvorbis",
                    "-q:a", "5", ogg], check=True, capture_output=True)


def probe(ogg):
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries",
                        "stream=codec_name,channels,sample_rate:format=duration", "-of", "json", ogg],
                       capture_output=True, text=True)
    j = json.loads(r.stdout)
    s = j["streams"][0]
    return {"codec": s["codec_name"], "channels": s["channels"], "sample_rate": s["sample_rate"],
            "actual_seconds": round(float(j["format"]["duration"]), 2)}


def run_one(key, name, spec):
    ogg = file_for(name)
    rel = os.path.relpath(ogg, os.path.join(SOUNDS, "..")).replace(os.sep, "/")
    entry = {"name": name, "prompt": spec["prompt"], "duration": spec["seconds"], "loop": spec["loop"],
             "file": rel}
    try:
        mp3, info = generate(key, name, spec)
        entry.update(info)
        to_ogg(mp3, ogg)
        entry["bytes"] = os.path.getsize(ogg)
        entry["probe"] = probe(ogg)
        ok = (entry["bytes"] > 0 and entry["probe"]["codec"] == "vorbis" and entry["probe"]["channels"] == 1
              and entry["probe"]["sample_rate"] == "44100"
              and abs(entry["probe"]["actual_seconds"] - spec["seconds"]) <= max(0.6, spec["seconds"] * 0.35))
        entry["success"] = bool(ok)
        entry["check"] = "ok" if ok else "length/format outside tolerance (kept, not redone)"
    except Exception as e:
        entry["success"] = False
        entry["error"] = str(e)[:300]
        print("FAILED", name, entry["error"], flush=True)
        return entry
    print("done", name, entry["probe"]["actual_seconds"], "s", flush=True)
    return entry


def main():
    only = sys.argv[1:]
    unknown = [n for n in only if n not in CUES]
    if unknown:
        sys.exit("unknown cue(s): %s" % unknown)
    names = [n for n in CUES if not only or n in only]
    todo = [n for n in names if not os.path.isfile(file_for(n))]
    stats["skipped_existing_ogg"] = len(names) - len(todo)
    print("cues requested:", len(names), "already generated (skipped):", stats["skipped_existing_ogg"],
          "to generate:", len(todo), flush=True)
    if not todo:
        return
    key = read_key()
    os.makedirs(RAW_DIR, exist_ok=True)
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        entries = list(pool.map(lambda n: run_one(key, n, CUES[n]), todo))
    manifest = {"cues": {}, "runs": []}
    if os.path.isfile(MANIFEST):
        with open(MANIFEST, encoding="utf-8") as fh:
            manifest = json.load(fh)
    for e in entries:
        if e["success"] or e["name"] not in manifest["cues"]:
            manifest["cues"][e["name"]] = e
    manifest["runs"].append({"cues": todo, "stats": dict(stats)})
    with open(MANIFEST, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(manifest, fh, indent=2)
        fh.write("\n")
    print(json.dumps(stats), "ok:", sum(e["success"] for e in entries), "/", len(entries))


if __name__ == "__main__":
    main()
