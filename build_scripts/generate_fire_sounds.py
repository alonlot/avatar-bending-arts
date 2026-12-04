# NOTE (provenance only): run once per cue; do not re-run a cue that succeeded; credits are limited.
# Fire generations, run 1 (phase 1E): 44 cues / 373 credits, 0 retries.
# Run 2 (lane-fire): the 4 WORLD cues below (ran_shaw_roar, ran_shaw_rainbow_fire, awakening,
# dancing_dragon_complete), merged into the same manifest;
# Run 3 (lane-combustion): the 3 COMBUSTION cues (combustion_charge, combustion_release,
# combustion_explosion), merged into the same manifest; the manifest's "runs" list records each run. The audio it produced lives in
# src/main/resources/assets/avatarbending/sounds/fire/ and the manifest it wrote is
# build_scripts/fire_sounds_manifest.json (also the test oracle for FireSoundAssetsTest).
# This script reads the ElevenLabs key from the ELEVENLABS_API_KEY environment variable and never
# prints or stores it (see read_key for the cloud proxy case).
"""Generate the Avatar: Bending Arts fire-ability sound effects through the ElevenLabs SFX API.

Staging only: nothing here touches a git worktree. Reads the API key from the environment variable
ELEVENLABS_API_KEY (never printed, never written anywhere), writes MP3s to a scratch
directory, converts each to mono 44.1 kHz OGG Vorbis with ffmpeg, then verifies every file with
ffprobe and writes manifest.json.

Credit discipline: every cue is generated EXACTLY ONCE. A raw MP3 that already exists in the scratch
directory is reused, never re-requested. Only a request that FAILED is retried (rate limits wait and
retry that one request). Usage: python generate_fire_sounds.py [cue ...]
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
# In a cloud session whose network proxy injects the key header for api.elevenlabs.io, set
# ELEVENLABS_KEY_VIA_PROXY=1 instead: a placeholder is sent and the proxy replaces it.
PROXY_ENV = "ELEVENLABS_KEY_VIA_PROXY"
API = "https://api.elevenlabs.io/v1/sound-generation"
HERE = os.path.dirname(os.path.abspath(__file__))
# Written straight into the mod's assets (run 1 staged them in build_scripts/sounds and copied them).
OUT_DIR = os.path.join(os.path.dirname(HERE), "src", "main", "resources", "assets", "avatarbending", "sounds", "fire")
TMP_DIR = os.path.join(os.environ.get("TEMP", "."), "avatar_fire_sfx")
MANIFEST = os.path.join(HERE, "fire_sounds_manifest.json")
WORKERS = 4
MAX_ATTEMPTS = 6

STYLE = (" Avatar: The Last Airbender firebending sound effect: punchy, roaring, controlled blast of "
         "flame, not a campfire, no explosion debris, no voice, no music.")


WORLD_STYLE = (" Original sound effect for a fantasy martial-arts world inspired by ancient sun-worshipping "
               "fire temples: warm, ceremonial, awe-inspiring, no voice, no words, no music melody.")


def cue(abilities, beat, prompt, seconds, loop=False, influence=0.6):
    return dict(abilities=abilities, beat=beat, prompt=prompt, seconds=seconds, loop=loop,
                influence=influence)


CUES = {
    # --- 1 Fire Fists
    "fire_fists_release": cue(["fire_fists"], "cast: jab release",
        "A sharp punchy whoomph of a small fireball thrown from a martial arts jab, a quick snap of "
        "air then a tight fiery burst with a short hissing tail." + STYLE, 0.8),
    "fire_fists_charge_hold": cue(["fire_fists"], "charge hold loop",
        "A steady low rising rumble of fire gathering between two fists, tense deep flame roar "
        "pulsing slowly with a faint bright hiss on top, building tension, seamless loop." + STYLE,
        3.0, loop=True),
    "fire_fists_charged_release": cue(["fire_fists"], "cast: fully charged double-palm blast",
        "A heavy deep whoomph of a big charged fire blast thrust from a double palm strike, a low "
        "thump then a roaring fiery whoosh trailing away." + STYLE, 1.4),
    "fireball_impact": cue(["fire_fists", "fireball_barrage"], "projectile impact: fireball hit",
        "A fireball slamming into its target, a dense fiery thud and a rush of flame bursting "
        "outward, quickly fading with a soft sizzle, no debris, no rubble." + STYLE, 1.0),

    # --- 2 Fire Stream
    "fire_stream_release": cue(["fire_stream"], "cast: pressurised jet release",
        "A powerful pressurised jet of fire blasting from an open palm, a hard rush of roaring flame "
        "that starts abruptly and surges forward with a long fiery tail." + STYLE, 1.2),
    "fire_stream_roar": cue(["fire_stream", "fire_stream_track"], "sustained stream loop",
        "A continuous steady roar of a jet of flame, like a huge blowtorch with a deep rushing "
        "body, constant and powerful, no pops, seamless loop." + STYLE, 3.0, loop=True),
    "fire_stream_track_release": cue(["fire_stream_track"], "cast: tracking stream",
        "A snaking whoosh of fire streams curving through the air toward a target, a rising swirl "
        "of flame with a bending doppler sweep and a crisp fiery hiss." + STYLE, 1.2),

    # --- 3 Fireball Barrage
    "fireball_barrage_jab": cue(["fireball_barrage"], "per-jab dart pop",
        "One quick snappy pop of a small fire dart flicked from a fast jab, a tight crack of flame "
        "and a very short fiery whiz." + STYLE, 0.5),
    "fireball_barrage_volley": cue(["fireball_barrage"], "cast: five-jab volley",
        "A rapid volley of five quick fiery pops from fast alternating jabs, snapping flame bursts "
        "in tight succession, each with a short whooshing tail." + STYLE, 1.5),
    "fire_dart_impact": cue(["fireball_barrage", "fireball_barrage_scatter"], "projectile impact: dart hit",
        "A tiny sharp fiery tick and sizzle of a small flame dart hitting something, short and "
        "crisp with a faint hiss." + STYLE, 0.5),
    "fireball_barrage_scatter_release": cue(["fireball_barrage_scatter"], "cast: scattering darts",
        "A spray of many small flame darts scattering outward, a fan of crackling fiery whizzes "
        "and sputtering ignition pops spreading wide." + STYLE, 1.2),

    # --- 4 Flame Knives
    "flame_knives_slash": cue(["flame_knives"], "cast: knife-hand slash",
        "A quick sharp slicing whoosh of a burning knife hand cutting through air, a bright hissing "
        "flame edge with a tiny ignition pop." + STYLE, 0.6),
    "flame_knives_blowtorch_loop": cue(["flame_knives_blowtorch"], "beam loop: blowtorch hiss",
        "A focused hot blowtorch hiss, a thin steady roaring jet of intensely hot flame, high and "
        "sharp with a narrow focused hiss, constant, seamless loop." + STYLE, 3.0, loop=True),
    "flame_knives_metal_melt": cue(["flame_knives_blowtorch"], "beat: beam cuts through metal",
        "A blowtorch cutting through thick metal, a searing sizzle and hiss with a metallic "
        "creaking groan and a soft clink as it gives way." + STYLE, 1.5),
    "flame_knives_heat_touch": cue(["flame_knives_heat_touch"], "cast: heat by touch",
        "A glowing palm heating metal by touch, a soft rising heated shimmer with gentle ticking "
        "and a low warm hiss that swells and fades." + STYLE, 2.0),

    # --- 5 Blazing Ring
    "blazing_ring_sweep": cue(["blazing_ring"], "cast: 360 spin-kick sweep",
        "A big circular whirling whoosh of a low spinning kick trailing a ring of fire, a roaring "
        "sweeping rush of flame around the listener that blooms outward." + STYLE, 1.5),
    "blazing_ring_sun_warrior_release": cue(["blazing_ring_sun_warrior"], "cast: suspended circle",
        "A ring of fire igniting and hanging in the air, a deep ceremonial whoomph and rising "
        "circular roar of flame that settles into a steady hum." + STYLE, 2.0),

    # --- 6 Fire Whip
    "fire_whip_crack": cue(["fire_whip"], "cast: lash crack",
        "A big arcing lash of a whip made of fire, a swishing whoosh ending in a sharp snapping "
        "crack and a burst of flame." + STYLE, 1.0),
    "fire_whip_barrage_release": cue(["fire_whip_barrage"], "cast: multiple lashes",
        "Several fire whip lashes cracking in rapid succession, swishing whooshes each ending in "
        "a snapping fiery crack, blanketing the air." + STYLE, 1.8),

    # --- 7 Fire Blade
    "fire_blade_slash": cue(["fire_blade"], "cast: condensed crescent arc",
        "A thin condensed crescent of flame slicing through air, a sharp ringing slash with a "
        "bright searing hiss, tight and precise." + STYLE, 0.8),
    "fire_blade_disc_throw": cue(["fire_blade_disc"], "cast: disc thrown",
        "A spinning disc of fire launched forward, a spinning whirr rising into a fiery whooshing "
        "flight that streaks away." + STYLE, 1.0),
    "fire_blade_disc_hum": cue(["fire_blade_disc"], "in-flight loop: whirling disc",
        "A whirling pinwheel of fire spinning through the air, a steady fast fluttering whirr with "
        "a sizzling flame hum, constant, seamless loop." + STYLE, 3.0, loop=True),

    # --- 8 Flame Shield
    "flame_shield_raise": cue(["flame_shield"], "cast: crossed-forearm circular parry",
        "Flames swirling up into a circular shield in one smooth motion, a sweeping fiery whoosh "
        "with a thick ignition thump." + STYLE, 1.0),
    "flame_shield_crackle": cue(["flame_shield", "flame_shield_sphere"], "shield hold loop",
        "A steady protective wall of flame humming and crackling, a dense low roar with soft "
        "flickering rustle, constant and calm, seamless loop." + STYLE, 3.0, loop=True),
    "flame_shield_deflect": cue(["flame_shield", "flame_shield_wall", "flame_shield_sphere"],
        "beat: shield absorbs or deflects a hit",
        "A hard fiery deflection, a sharp flaring burst of flame as an attack is knocked aside, a "
        "thump and quick sizzle." + STYLE, 0.6),
    "flame_shield_wall_place": cue(["flame_shield_wall"], "cast: placed wall of fire",
        "A tall wall of flame erupting from the ground, a deep rumbling whoomph rising into a wide "
        "steady roar of fire." + STYLE, 1.5),
    "flame_shield_sphere_whoosh": cue(["flame_shield_sphere"], "cast: sphere of fire, escape",
        "A ball of fire engulfing the caster, a heavy blooming whoomph and a closing swirl of "
        "flame that muffles into a smoky roar." + STYLE, 1.8),

    # --- 9 Leg Forms
    "leg_forms_somersault": cue(["leg_forms"], "cast: somersault kick",
        "A rising backflip kick trailing fire, a quick upward whoosh with a fiery crack at the "
        "peak of the kick." + STYLE, 1.2),
    "leg_forms_dropkick": cue(["leg_forms_dropkick"], "cast: airborne dropkick",
        "A downward diving double-leg kick wrapped in fire, a falling whistle of rushing air into a "
        "heavy fiery thud on impact." + STYLE, 1.2),
    "leg_forms_fire_bomb": cue(["leg_forms_fire_bomb"], "cast: downward explosive thrust",
        "A downward thrust bursting flame on the ground, a deep punchy fiery boom with a wide "
        "outward whoomph, short and dense, no debris." + STYLE, 1.5),

    # --- 10 Flame Charge
    "flame_charge_launch": cue(["flame_charge"], "cast: rocket dash",
        "A body launching forward like a rocket on a jet of fire, an explosive ignition then a "
        "fast roaring blast streaking away with a fiery trail." + STYLE, 1.2),
    "flame_charge_impact": cue(["flame_charge"], "impact: charge hits target",
        "A fiery body slam, a heavy flaring thump with a crackling burst of flame, quick sizzle "
        "afterward." + STYLE, 1.0),
    "flame_charge_recoil": cue(["flame_charge_recoil"], "cast: recoiling jet backward",
        "A sudden backward blast of flame from the hands, a short sharp roaring whoosh as the body "
        "is thrown clear." + STYLE, 0.9),

    # --- 11 Jet Propulsion (master)
    "jet_propulsion_launch": cue(["jet_propulsion"], "cast: jet launch",
        "A powerful flight launch on jets of fire from the hands and feet, a blast of roaring flame "
        "building into a high speed rushing whoosh." + STYLE, 1.5),
    "jet_propulsion_thrust": cue(["jet_propulsion", "jet_propulsion_wall_run"], "sustained thrust loop",
        "A steady high powered jet engine roar of fire thrusting continuously, a deep roaring "
        "rush with a hissing flame edge, constant, seamless loop." + STYLE, 3.0, loop=True),
    "jet_air_walk_step": cue(["jet_propulsion_air_walk"], "per-step flame burst (jet-stepping)",
        "One short sharp burst of flame under a footstep, a quick punchy fiery puff and hiss, as "
        "if stepping on air." + STYLE, 0.5),
    "jet_wall_run": cue(["jet_propulsion_wall_run"], "cast: run up a wall on jets",
        "Rapid footfall bursts of flame racing up a vertical surface, fast rhythmic fiery puffs "
        "with a steady rushing jet roar underneath." + STYLE, 2.0),

    # --- 12 Fire Breathing (master)
    "fire_breathing_inhale": cue(["fire_breathing"], "windup: deep inhale",
        "A deep chest-expanding inhale of air, a long rushing intake building to a held tense "
        "beat, hollow and powerful, no voice." + STYLE, 1.5),
    "fire_breathing_exhale": cue(["fire_breathing"], "cast: exhaled cone of flame",
        "An explosive exhale of fire, a loud rush of roaring flame blasting out in a wide cone "
        "that thins into a hiss." + STYLE, 1.5),
    "fire_breathing_wall": cue(["fire_breathing_wall"], "cast: wall of fiery breath",
        "A huge sustained exhale of fire, a thick wide roaring wall of flame breath, sustained "
        "and heavy, tapering off into a soft burning rumble." + STYLE, 2.0),
    "fire_breathing_smoke": cue(["fire_breathing_smoke"], "cast: smokescreen",
        "A dense billowing cloud of smoke blown out, a soft rolling heavy whoosh with a muffled "
        "smoldering hiss and faint embers." + STYLE, 2.0),

    # --- 13 Lightning (master)
    "lightning_charge": cue(["lightning"], "charge hold loop: crackle builds",
        "Electric energy gathering in the hands, a rising whine of building voltage with sharp "
        "buzzing crackles and snapping sparks, tense and growing, seamless loop. No thunder yet.",
        3.0, loop=True, influence=0.65),
    "lightning_strike": cue(["lightning"], "release: bolt strike",
        "A sharp electric crackle building instantly to a violent snapping thunder-crack of a "
        "lightning bolt discharging, then a fast rolling electrical sizzle fading out. No voice, "
        "no music.", 2.0, influence=0.65),
    "lightning_redirect": cue(["lightning_redirect"], "cast: absorb and redirect bolt",
        "Lightning caught and bent through the body, a rising electric whine swirling around, "
        "then a sharp snapping crack as the bolt shoots back out. No voice, no music.", 1.5,
        influence=0.65),

    # --- WORLD (run 2, lane-fire): the Ran and Shaw rite, the awakening brazier, the Dancing Dragon.
    # "abilities" is empty: these are world moments, played by world cues of the same name.
    "ran_shaw_roar": cue([], "world: the two dragons roar",
        "Two enormous ancient dragons roaring together from a mountain cave, a deep resonant "
        "bellowing roar with a rumbling fiery breath underneath, majestic and awe-inspiring rather "
        "than monstrous, echoing off stone cliffs." + WORLD_STYLE, 3.0, influence=0.55),
    "ran_shaw_rainbow_fire": cue([], "world: the dragons' fire envelops the offerer",
        "Two dragons breathing a vast swirling vortex of fire around a person, a huge warm roaring "
        "rush of flame circling and rising, wondrous and gentle rather than destructive, with "
        "shimmering bright overtones that swell and slowly fade." + WORLD_STYLE, 4.0, influence=0.55),
    "awakening": cue([], "world: the awakening brazier ignites",
        "A sacred brazier igniting: a soft deep whoomph of flame catching, then a warm rising "
        "shimmering swell like a held breath of fire turning into light, ending in a gentle bright "
        "resonant ring." + WORLD_STYLE, 3.0),
    "dancing_dragon_complete": cue([], "world: the form is complete, the pedestal rises",
        "An ancient stone pedestal grinding slowly upward in a temple chamber while a deep "
        "ceremonial swell of fire rises around it, a low gong-like resonance and a rush of flame "
        "blooming, triumphant and solemn." + WORLD_STYLE, 3.0),
    # --- COMBUSTION (run 3, lane-combustion): focused energy charge, supersonic crack, fireball boom.
    "combustion_charge": cue(["combustion"], "charge: rising focused energy whine",
        "A thin, high-pitched focused energy whine rising steadily in pitch and building over "
        "about a second, with faint electric crackle, a tight concentrated energy charge, no "
        "voice, no music." + STYLE, 0.8),
    "combustion_release": cue(["combustion"], "release: sharp crack",
        "A very sharp, short crack and snap like a supersonic whip, a bright dry sonic crack with "
        "a tiny fiery hiss, over almost instantly." + STYLE, 0.5),
    "combustion_explosion": cue(["combustion"], "impact: huge fireball explosion",
        "A huge deep fireball explosion, a massive low boom with a heavy shockwave thump and a long "
        "rolling roar of flame that slowly fades away, no voice, no music." + STYLE, 2.0),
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
    entry = {"name": name, "abilities": spec["abilities"], "beat": spec["beat"],
             "prompt": spec["prompt"], "duration": spec["seconds"], "loop": spec["loop"],
             "file": "sounds/%s.ogg" % name}
    try:
        mp3, info = generate(key, name, spec)
        entry.update(info)
        ogg = to_ogg(mp3, name)
        entry["bytes"] = os.path.getsize(ogg)
        entry["probe"] = probe(ogg)
        ok = (entry["bytes"] > 0 and abs(entry["probe"]["actual_seconds"] - spec["seconds"])
              <= max(0.6, spec["seconds"] * 0.35)
              and entry["probe"]["codec"] == "vorbis" and entry["probe"]["channels"] == 1)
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
    key = read_key()
    os.makedirs(TMP_DIR, exist_ok=True)
    os.makedirs(OUT_DIR, exist_ok=True)
    only = sys.argv[1:]
    # Merge into the existing manifest: a cue that already succeeded is NEVER requested again.
    previous = {"cues": [], "runs": []}
    if os.path.exists(MANIFEST):
        with open(MANIFEST, encoding="utf-8") as fh:
            previous = json.load(fh)
    done = {e["name"] for e in previous["cues"] if e.get("success")}
    names = [n for n in CUES if (not only or n in only) and n not in done]
    skipped = [n for n in CUES if (not only or n in only) and n in done]
    if skipped:
        print("already generated, not requested again:", ", ".join(skipped), flush=True)
    print("cues:", len(names), "requested seconds:", sum(CUES[n]["seconds"] for n in names), flush=True)
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        entries = list(pool.map(lambda n: run_one(key, n, CUES[n]), names))
    by_name = {e["name"]: e for e in previous["cues"]}
    for e in entries:
        by_name[e["name"]] = e
    runs = previous.get("runs") or [{"stats": previous.get("stats"), "note": previous.get("note")}]
    runs.append({"stats": dict(stats), "cues": names,
                 "note": "credits = sum of character-cost response headers for this run"})
    manifest = {"cues": list(by_name.values()), "runs": runs,
                "stats": {k: sum((r.get("stats") or {}).get(k, 0) for r in runs) for k in stats},
                "note": "stats = totals over all runs; see runs for each run"}
    with open(MANIFEST, "w", encoding="utf-8") as fh:
        json.dump(manifest, fh, indent=2)
    print(json.dumps(stats), "ok:", sum(e["success"] for e in entries), "/", len(entries))


if __name__ == "__main__":
    main()
