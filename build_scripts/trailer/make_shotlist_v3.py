"""Trailer v3 (cinematic) shot list -> shotlist.json. v2 stays reproducible with make_shotlist.py.
Takes: record_takes.sh with TRAILER_V3=1 (element sets + camera paths) plus the story scenes
(scene:story_*, see StoryScenes.java, cameras in campaths_story.json). Times are seconds from the take's release."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_shotlist import C, ramp, shot

def slow(imp, s=0.4, hold=0.5, ease=0.25):
    """Real speed into the impact, s x slow motion for `hold` s of take time, back to real speed."""
    return ramp((imp - ease, 1.0), (imp, s), (imp + hold, s), (imp + hold + ease, 1.0))

PUSH = ((.5, .5, 1.0), (.5, .5, .92))      # gentle post push on top of the moving camera
EARTH_PUSH = ((.44, .5, .88), (.44, .5, .82))  # earth: low cameras put the caster at the left edge
def A(take, i, o, imp, snd, sec, row, grade, s=0.4, hold=0.5, **kw):
    p = EARTH_PUSH if grade == "earth" else PUSH
    return shot(take, i, o, p[0], p[1], snd, None, sec, row, slow(imp, s, hold) if imp is not None else None, grade, **kw)
def V(take, i, o, crop, end, snd, sec, row, grade, **kw):
    return shot(take, i, o, crop, end, snd, None, sec, row, None, grade, **kw)

F, W, E, Ai = "#ff5a1f", "#3aa0ff", "#c8962a", "#f2c14e"
shots = [
 # cold open
 shot("lightning/primary_full", -0.7, 0.9, (.33, .56, .62), (.38, .56, .5), [("fire/lightning_charge", -0.7, -6), ("fire/lightning_strike", 0, -1)], 0.55, "COLD OPEN", "fire.md lightning", None, "fire"),
 {"card": "title", "text": "Avatar: Bending Arts", "sub": "Master the four elements", "dur": 3.0},
 {"card": "section", "text": "FIRE", "dur": 1.1, "accent": F},
 A("fire_stream/primary_full", -0.6, 1.5, 0.45, [("fire/fire_stream_release", 0, -2), ("fire/fire_stream_roar", 0.2, -6)], "FIRE", "fire.md fire_stream", "fire"),
 A("fireball_barrage/primary_tap", 0.1, 1.3, 0.3, [("fire/fireball_barrage_volley", 0.1, -2)], "FIRE", "fire.md fireball_barrage", "fire"),
 A("fire_breathing/modifier_tap", 0.15, 1.3, 0.35, [("fire/fire_breathing_wall", 0.15, -2)], "FIRE", "fire.md fire_breathing_wall", "fire"),
 A("fire_whip/primary_full", 0.35, 1.0, 0.55, [("fire/fire_stream_release", 0.4, -4)], "FIRE", "fire.md fire_whip", "fire", hold=0.35),
 A("jet_propulsion/primary_tap", 0.05, 1.1, None, [("fire/jet_propulsion_launch", 0.05, -2), ("fire/jet_propulsion_thrust", 0.3, -8)], "FIRE", "fire.md jet_propulsion", "fire"),
 A("blazing_ring/primary_tap", 0.3, 1.4, 0.5, [("fire/blazing_ring_sweep", 0.3, -2)], "FIRE", "fire.md blazing_ring", "fire", s=0.35),
 {"card": "section", "text": "WATER", "dur": 1.1, "accent": W},
 A("water_spout/shift_tap", 1.7, 2.6, None, [("water/water_spout_release", 1.7, -3)], "WATER", "water.md water_spout_maelstrom", "water"),
 A("water_whip/primary_full", -0.3, 1.0, 0.7, [("water/water_whip_windup", -0.3, -6), ("water/whip", 0, -2), ("water/water_whip_impact", 0.7, -4)], "WATER", "water.md water_whip", "water"),
 A("water_cloak/modifier_tap", 0.0, 1.4, 0.3, [("water/water_cloak_release", 0, -2)], "WATER", "water.md water_cloak_octopus", "water"),
 A("ice_prison/shift_tap", 0.2, 1.5, 0.45, [("water/ice_prison_release", 0.2, -2), ("water/ice_freeze", 0.4, -5)], "WATER", "water.md ice_prison_line", "water"),
 A("water_spout/primary_full", 1.0, 2.7, None, [("water/water_spout_impact", 1.0, -6)], "WATER", "water.md water_spout", "water"),
 A("water_shield/modifier_tap", 0.7, 1.8, 0.9, [("water/ice_freeze", 0.8, -3)], "WATER", "water.md water_shield_ice_wall", "water", hold=0.35),
 {"card": "section", "text": "EARTH", "dur": 1.1, "accent": E},
 A("earth_wall/primary_full", 0.0, 1.4, 0.3, [("earth/earth.earth_wall.release", 0, -1)], "EARTH", "earth.md earth_wall", "earth"),
 A("rock_column/primary_tap", 0.3, 1.3, 0.5, [("earth/earth.rock_column.release", 0.3, -1), ("earth/earth.rock_column.impact", 0.5, -4)], "EARTH", "earth.md rock_column", "earth"),
 A("earthquake_stomp/primary_full", 0.45, 1.6, 0.8, [("earth/earth.earthquake_stomp.release", 0.45, -2), ("earth/earth.earthquake_stomp.impact", 0.8, -1)], "EARTH", "earth.md earthquake_stomp", "earth"),
 A("metalbending/primary_full", -0.3, 0.9, 0.5, [("earth/earth.metalbending.release", 0, -2), ("earth/earth.metalbending.impact", 0.5, -4)], "EARTH", "earth.md metalbending", "earth"),
 A("earth_wave/modifier_tap", 0.25, 1.5, 0.8, [("earth/earth.earth_wave.release", 0.25, -2), ("earth/earth.earth_wave.impact", 0.8, -2)], "EARTH", "earth.md earth_wave_outward_surge", "earth", s=0.35),
 A("lavabending/primary_full", 0.4, 2.4, 0.6, [("earth/earth.lavabending.impact", 0.55, -1), ("earth/earth.lavabending.loop", 0.9, -8)], "EARTH", "earth.md lavabending (lava column)", "earth", s=0.35, hold=0.6),
 A("sand_spout/primary_full", 0.4, 2.0, None, [("earth/earth.sand_spout.release", 0.4, -3), ("earth/earth.sand_spout.loop", 0.6, -9)], "EARTH", "earth.md sand_spout", "earth"),
 {"card": "section", "text": "AIR", "dur": 1.1, "accent": Ai},
 A("air_blast/primary_full", 0.2, 1.1, 0.6, [("air/air_blast_release", 0.25, -1)], "AIR", "air.md air_blast", "air"),
 A("air_scooter/primary_tap", 0.2, 1.5, None, [("air/air_scooter_start", 0.2, -2), ("air/air_scooter_loop", 0.6, -8)], "AIR", "air.md air_scooter", "air"),
 A("air_ball/primary_full", 0.4, 1.3, 0.8, [("air/air_blast_release", 0.4, -3)], "AIR", "air.md air_ball", "air", hold=0.35),
 A("air_spout/primary_full", 0.8, 2.4, None, [("air/air_spout_start", 0.8, -2), ("air/air_spout_loop", 1.0, -9)], "AIR", "air.md air_spout", "air"),
 A("directed_funnel/primary_full", 0.45, 1.6, 0.6, [("air/tornado_windup", 0.45, -5)], "AIR", "air.md directed_funnel", "air"),
 A("tornado/primary_tap", 0.6, 2.4, 1.2, [("air/tornado_loop", 0.6, -3)], "AIR", "air.md tornado", "air", s=0.5, hold=0.6),
 V("gear_air/primary_glider", -5.5, -4.0, (.55, .38, .85), (.55, .38, .78), [("air/glider_snap_open", -5.5, -3), ("air/glider_flight_loop", -5.4, -9)], "AIR", "world.md Airbender staff / glider", "air"),
 {"card": "section", "text": "THE WORLD", "dur": 1.2, "accent": "#d8d2c0"},
 V("scene_trailer_view_omashu/primary_tap", -0.6, 1.2, (.5, .52, .82), (.5, .5, .74), [], "WORLD", "world.md Omashu", "earth"),
 V("scene_trailer_view_summit_temple_close/primary_tap", -0.6, 1.2, (.5, .5, .82), (.5, .46, .74), [], "WORLD", "world.md Summit Air Temple", "air"),
 V("scene_trailer_view_caldera_town/primary_tap", -0.6, 1.2, (.5, .5, 0.9), (.5, .52, 1.0), [], "WORLD", "world.md Caldera Town", "fire"),
 V("scene_trailer_view_earth_rumble/primary_tap", -0.6, 1.0, (.48, .52, .82), (.48, .5, .74), [], "WORLD", "world.md Earth Rumble arena", "earth"),
 V("scene_water_view_agna_qela/primary_tap", -0.6, 1.2, (.5, .5, 1.0), (.5, .45, .88), [], "WORLD", "world.md Agna Qel'a", "water"),
 V("creature_flying_bison/primary_ride", -15.4, -13.2, (.4, .5, .6), (.48, .47, .5), [("creatures/flying_bison/ambient", -15.3, -4)], "WORLD", "world.md Flying bison: look and ridden flight", "air"),
 # story: town at dawn -> raid -> defence -> the Avatar
 {"card": "section", "text": "WHEN FIRE COMES", "dur": 1.6, "accent": "#b33a1e"},
 V("scene_story_dawn/primary_tap", 2.4, 6.0, (.5, .5, 1.0), (.5, .5, .86), [], "STORY", "story: town (walled_town)", "story"),
 V("scene_story_raid/primary_tap", 0.3, 3.7, (.5, .5, 1.0), (.5, .55, .85), [], "STORY", "story: Fire Nation line marches in", "story"),
 shot("scene_story_raid/primary_tap", 3.6, 4.9, (.5, .5, .95), (.5, .5, .85), [("fire/fire_stream_release", 3.7, -2), ("fire/fire_stream_roar", 3.9, -6)], None, "STORY", "story: the raid sets the town alight", slow(4.0, 0.5, 0.4), "story"),
 V("scene_story_raid/primary_tap", 5.0, 7.0, (.5, .5, 1.0), (.5, .5, .9), [], "STORY", "story: roofs burn", "story"),
 shot("scene_story_defend_earth/primary_tap", 1.0, 2.9, (.5, .5, 1.0), (.5, .5, .9), [("earth/earth.earth_wall.release", 1.05, -1), ("fire/fire_stream_release", 1.4, -4)], None, "STORY", "story: an earthbender's wall stops the fire", slow(1.6, 0.45, 0.5), "story"),
 V("scene_story_defend_water/primary_tap", 1.0, 2.1, (.5, .5, 1.0), (.5, .5, .9), [("water/whip", 1.25, -2), ("water/water_whip_impact", 1.45, -4)], "STORY", "story: a waterbender strikes back", "story"),
 V("scene_story_defend_air/primary_tap", 0.6, 2.3, (.5, .5, 1.0), (.5, .5, .9), [("air/air_blast_release", 0.7, -1)], "STORY", "story: an airbender blasts the line", "story"),
 shot("scene_story_avatar/primary_tap", -0.2, 1.1, (.5, .45, .95), (.5, .42, .8), [], 0.7, "STORY", "world.md Avatar State (story climax)", None, "story"),
 shot("scene_story_avatar/primary_tap", 1.3, 3.8, (.5, .5, 1.0), (.5, .5, .9), [("air/tornado_loop", 1.4, -2)], None, "STORY", "story: the Avatar throws the line back", slow(1.8, 0.4, 0.6), "story", flash_out=0.6),
 V("scene_story_avatar/primary_tap", 3.9, 5.4, (.5, .5, 1.0), (.5, .5, .85), [], "STORY", "story: aftermath, the Avatar in the wind sphere", "story"),
 {"card": "end", "text": "Avatar: Bending Arts", "sub": "Forge 1.20.1", "dur": 4.5, "dip": False},
]

def at(key):
    for i, s in enumerate(shots):
        if s.get('text') == key or s.get('take') == key: return i
    raise KeyError(key)
def ws(k): return {"file": "whoosh", "at_shot": at(k), "offset": -0.3, "gain_db": -8}
stingers = [{"file": "drum_hit", "at_shot": 0, "offset": 1.2, "gain_db": -4},
            {"file": "riser", "at_shot": 1, "offset": -2.6, "gain_db": -10},
            ws("FIRE"), ws("WATER"), ws("EARTH"), ws("AIR"), ws("THE WORLD"),
            {"file": "drum_hit", "at_shot": len(shots) - 1, "offset": 0.3, "gain_db": -4}]

# Output durations (same smoothstep ramp integral as build_trailer.py, numerically) for the music cues.
def speed_at(rp, t):
    if t <= rp[0][0]: return rp[0][1]
    for (a, va), (b, vb) in zip(rp, rp[1:]):
        if t <= b:
            u = (t - a) / (b - a) if b > a else 1.0; u = u * u * (3 - 2 * u); return va + (vb - va) * u
    return rp[-1][1]
def dur(s):
    if 'card' in s: return s['dur']
    if s.get('ramp'):
        n = 2000; dt = (s['out'] - s['in']) / n
        return sum(dt / speed_at(s['ramp'], s['in'] + (k + .5) * dt) for k in range(n))
    return (s['out'] - s['in']) / (s.get('speed') or 1)
starts = []; t = 0.0
for s in shots: starts.append(t); t += dur(s)
total = t
story0 = starts[at("WHEN FIRE COMES")]
defend0 = starts[at("scene_story_defend_earth/primary_tap")]
throw = [i for i, s in enumerate(shots) if s.get('take') == "scene_story_avatar/primary_tap"][1]
hit = starts[throw] + 0.25          # the throw lands just after the cut in (slow motion follows)
end0 = starts[-1]
music = [{"file": "bed_tension", "at": round(story0, 2), "gain_db": -6, "fade_in": 1.0, "fade_out": 1.5, "loop_to": round(defend0 + 1.0, 2)},
         {"file": "drum_build", "at": round(defend0 - 0.5, 2), "gain_db": -5, "fade_in": 0.5, "fade_out": 0.3, "loop_to": round(hit, 2)},
         {"file": "final_hit", "at": round(hit, 2), "gain_db": -2, "fade_in": 0.0, "fade_out": 1.0}]
EXTRA = {"letterbox": 2.39, "music": music, "mute": [[round(end0 - 0.9, 2), round(end0 - 0.05, 2)]]}
json.dump({"fps": 30, "grade": True, "ambience_db": -30, "stingers": stingers, **EXTRA, "shots": shots},
          open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'shotlist.json'), 'w'), indent=1)
print('total', round(total, 1), 'story', round(story0, 1), '-', round(end0, 1))
