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
    # --- shared beats
    "air_windup_gather": cue(["air_blast", "air_ball", "air_swipe", "air_pull", "air_bomb", "air_blades"],
        "windup: circular palm gathers air",
        "A soft rising swirl of air drawn in by a circling palm, a breathy inhale of wind that "
        "tightens and lifts in pitch, light and quick.", 1.0),
    "air_impact_gust": cue(["air_blast", "air_ball", "air_pull", "air_swipe", "breath_of_wind"],
        "impact: gust hits a body",
        "A blunt soft thump of compressed air hitting a person and bursting outward into a short "
        "whooshing gust, cloth flapping once.", 0.8),
    "air_channel_loop": cue(["air_blast_push", "breath_of_wind", "air_shield", "yangchen_suffocation"],
        "sustained wind loop",
        "A steady strong rushing wind pushed from open palms, smooth constant airflow with a soft "
        "whistle on top, seamless loop.", 3.0, loop=True),
    # --- 1 Air Blast
    "air_blast_release": cue(["air_blast", "air_blast_kick"], "release: palm strike gust",
        "A sharp punchy whump of a compressed packet of air thrust from a palm strike, a crisp "
        "snap then a fast rushing whoosh.", 0.9),
    "air_blast_kick_release": cue(["air_blast_kick"], "release: snap kick gust",
        "A fast swishing snap kick that launches a tight gust of air, a quick whip of cloth then a "
        "short rushing whoosh.", 0.8),
    "air_blast_push_start": cue(["air_blast_push"], "start: sustained push",
        "A gust of air swelling from two pushing palms into a heavy continuous rushing wind, "
        "building quickly.", 1.2),
    # --- 2 Air Ball
    "air_ball_form": cue(["air_ball", "air_ball_levitate"], "windup: ball of air spun between hands",
        "A small tight vortex of air spun between two hands, a whirring rotating whoosh rising "
        "in speed, hollow and round.", 1.2),
    "air_ball_flight_loop": cue(["air_ball", "air_ball_levitate"], "ball flight loop",
        "A spinning ball of wind flying through the air, a fast whirring rotating hum with a soft "
        "doppler whistle, seamless loop.", 2.0, loop=True),
    "air_ball_impact": cue(["air_ball"], "impact: ball bursts",
        "A spinning ball of air bursting on impact, a round soft pop and a spiralling burst of "
        "wind scattering outward.", 1.0),
    # --- 3 Air Shield
    "air_shield_raise": cue(["air_shield"], "release: forearm sweep raises the shell",
        "A swirling dome of wind raised by a sweeping arm, a rising circular whoosh that settles "
        "into a humming wall of moving air.", 1.2),
    "air_shield_deflect": cue(["air_shield", "air_shield_cocoon"], "impact: projectile deflected",
        "An object caught and flung aside by a spinning wall of wind, a soft thud swallowed by a "
        "quick swirling whoosh.", 0.8),
    "air_shield_stance_release": cue(["air_shield_stance"], "release: stunning stance double palm",
        "A deep low concussive pulse of air pushed from a rooted double palm strike, a dull heavy "
        "thump with a short rolling wind tail.", 1.0),
    "air_shield_cocoon_release": cue(["air_shield_cocoon"], "release: cocoon wraps and flings",
        "A body spinning inside a tightening sphere of wind, a rising whirling roar that snaps "
        "into a sudden outward blast of air.", 2.0),
    # --- 4 Air Swipe
    "air_swipe_release": cue(["air_swipe"], "release: crescent slice of air",
        "A long sweeping crescent of cutting wind thrown by a turning arm, a sharp slicing swish "
        "that whistles past, leaves rustling.", 1.0),
    "air_swipe_redirect_release": cue(["air_swipe_redirect"], "release: catch and redirect",
        "Something caught in a swirl of wind and whipped back the other way, a curving whoosh "
        "that turns around and accelerates.", 1.0),
    # --- 5 Air Pull
    "air_pull_release": cue(["air_pull", "air_pull_augment", "air_pull_gather"], "release: suction",
        "A reverse whoosh of air sucked inward toward an open palm, a hollow inhaling rush ending "
        "in a soft pop.", 0.9),
    "air_pull_gather_release": cue(["air_pull_gather"], "release: both arms gather many objects",
        "A wide inward swirl of wind dragging many small things together, a broad sucking rush "
        "with light clattering.", 1.3),
    # --- 6 Wind Run
    "wind_run_start": cue(["wind_run", "wind_run_wall", "wind_run_water"], "start: burst of speed",
        "A sudden whoosh of a person bursting into a superhuman sprint on a cushion of air, a "
        "fast rising rush.", 0.8),
    "wind_run_loop": cue(["wind_run", "wind_run_wall", "wind_run_water"], "running wind loop",
        "Rushing wind around a very fast runner, steady streaming air with light rhythmic foot "
        "patters, seamless loop.", 2.5, loop=True),
    # --- 7 Air Bomb
    "air_bomb_windup": cue(["air_bomb", "air_bomb_shockwave", "air_bomb_explosion"], "windup",
        "Air drawn in from all sides toward a crouching body, a deep rising inhale of wind "
        "tightening into silence.", 1.2),
    "air_bomb_impact": cue(["air_bomb", "air_bomb_shockwave"], "impact: ring of air slams out",
        "A heavy boom of air slammed into the ground and bursting out in a ring, a deep thump and "
        "a wide rushing blast of wind with dust.", 1.5),
    "air_bomb_explosion_release": cue(["air_bomb_explosion"], "release: explosion of air",
        "A huge spherical explosion of pure wind, a massive deep whump and a roaring outward "
        "blast of air that rolls away, no fire, no debris.", 2.5),
    # --- 8 Breath of Wind
    "breath_of_wind_release": cue(["breath_of_wind"], "release: powerful exhaled gale",
        "A powerful gale blown from a person's lungs, a huge long exhale turning into a howling "
        "rushing wind that blasts forward.", 1.8),
    "breath_of_wind_amplify_release": cue(["breath_of_wind_amplify"], "release: amplified whistle",
        "A breath of air amplifying a high clear whistle tone so it carries far over mountains, "
        "airy and resonant.", 1.5),
    "breath_of_wind_twisting_release": cue(["breath_of_wind_twisting"], "release: twisting rings",
        "A spiralling twisting wind breathed out in rings, a whirling corkscrew of air whooshing "
        "forward in pulses.", 1.6),
    # --- 9 Directed Funnel
    "directed_funnel_loop": cue(["directed_funnel", "directed_funnel_aim"], "funnel loop",
        "A narrow horizontal funnel of spinning wind, a tight steady whirling roar like a small "
        "sideways tornado, seamless loop.", 3.0, loop=True),
    "directed_funnel_returning_release": cue(["directed_funnel_returning"], "release: returning wind",
        "A ring of wind racing around in a circle and slamming back inward, a circling whoosh "
        "rising to a sudden collapsing gust.", 2.0),
    # --- 10 Aircupressure
    "aircupressure_release": cue(["aircupressure"], "release: flicked bullet of air",
        "A tiny dense bullet of air flicked from two fingers, a thin high whistling zip and a "
        "small sharp tap.", 0.7),
    "aircupressure_impact": cue(["aircupressure", "aircupressure_catch"], "impact: pressure point",
        "A precise tiny puff of air striking a pressure point, a muffled soft knock and a short "
        "breathy hiss.", 0.6),
    # --- 11 Air Scooter
    "air_scooter_start": cue(["air_scooter", "air_scooter_passenger", "air_scooter_wheel"], "start",
        "A ball of air spun up under a jumping rider, a quick rising whirr that settles into a "
        "smooth spinning hum.", 1.0),
    "air_scooter_loop": cue(["air_scooter", "air_scooter_passenger", "air_scooter_wheel"], "ride loop",
        "A smooth fast spinning ball of air carrying a rider, a steady whirring hum with gentle "
        "wind rush, seamless loop.", 2.5, loop=True),
    # --- 12 Air Spout
    "air_spout_start": cue(["air_spout", "air_spout_levitation"], "start: column lifts",
        "A spiralling column of wind erupting upward under a person, a rising whooshing roar "
        "lifting into the sky.", 1.5),
    "air_spout_loop": cue(["air_spout", "air_spout_levitation"], "hover loop",
        "A tall spinning column of air holding a person aloft, a steady deep swirling rush with a "
        "soft whistle, seamless loop.", 3.0, loop=True),
    "air_spout_cloud_release": cue(["air_spout_cloud"], "release: cloud gathered",
        "Soft misty air gathered and packed into a cloud, a gentle billowing hush with a low "
        "airy swell.", 1.5),
    # --- 13 Tornado
    "tornado_windup": cue(["tornado", "tornado_ride", "tornado_merge"], "windup: spinning kick",
        "A fast spinning roundhouse kick whipping the air into a vortex, a rising whirling swoosh "
        "spiralling up.", 1.2),
    "tornado_loop": cue(["tornado", "tornado_ride", "tornado_merge"], "vortex loop",
        "A roaring tornado of pure wind, a deep powerful spiralling howl with swirling gusts, no "
        "debris, seamless loop.", 3.0, loop=True),
    "tornado_merge_release": cue(["tornado_merge"], "release: hurricane",
        "Two tornadoes merging into a huge hurricane of wind, an enormous rising spiralling roar "
        "that swells and booms.", 2.5),
    # --- 14 Air Blades
    "air_blades_release": cue(["air_blades", "air_blades_staff"], "release: blade of air",
        "A razor-thin blade of air sliced down from a knife hand, a very sharp high slicing "
        "swish like a sword cutting the wind.", 0.8),
    "air_blades_impact": cue(["air_blades", "air_blades_staff"], "impact: blade cuts",
        "A blade of wind cutting cleanly through wood and leaves, a crisp slicing crack with a "
        "rustle.", 0.7),
    # --- 15 Concussive Wake
    "concussive_wake_pulse": cue(["concussive_wake", "concussive_wake_wide"], "lap pulse",
        "A soft whoosh of wind gathering with each step of a fast circle walk, a building "
        "swirling pulse.", 0.8),
    "concussive_wake_release": cue(["concussive_wake", "concussive_wake_wide"], "release: wake",
        "A wall of churning wind driven forward from a double palm thrust, a deep heavy rushing "
        "boom that rolls away along the ground.", 2.0),
    # --- 16 Spiritual Projection
    "spiritual_projection_release": cue(["spiritual_projection", "spiritual_projection_seek"],
        "release: spirit leaves the body",
        "An ethereal soft chime-like shimmer and a gentle breathy whoosh of a spirit rising out of "
        "a meditating body, calm and mystical.", 2.0, influence=0.5),
    "spiritual_projection_loop": cue(["spiritual_projection", "spiritual_projection_seek"],
        "projection loop",
        "A calm airy ethereal hum with faint shimmering tones and soft wind, otherworldly and "
        "peaceful, seamless loop.", 3.0, loop=True, influence=0.5),
    # --- 17 Yangchen's Suffocation
    "yangchen_suffocation_release": cue(["yangchen_suffocation"], "release: air drawn from a head",
        "Air being drawn away from around someone's head, a hollow muffled vacuum hush and a "
        "fading wheeze of wind, eerie and quiet.", 2.0),
    # --- 4A passives / gear
    "glider_snap_open": cue(["glider"], "glider wings snap open",
        "Wooden glider wings snapping open with a crisp fabric flap and a wooden click.", 0.7),
    "glider_snap_close": cue(["glider"], "glider wings fold",
        "Wooden glider wings folding shut, a fabric rustle and a soft wooden clack.", 0.7),
    "glider_flight_loop": cue(["glider"], "gliding loop",
        "Steady wind rushing past a person gliding through the sky on fabric wings, cloth "
        "fluttering lightly, seamless loop.", 3.0, loop=True),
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
