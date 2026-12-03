#!/usr/bin/env python3
"""Generates campaths.json (keyframed cameras, caster frame = right, up, forward; t in seconds from release)
for every ability take of shotlist.json. Grammar per take: slow push-in on the caster until release, then an
orbit (eye swings sideways round a pivot between caster and target) or a crane (eye rises) through the effect.
Tune the TABLE below; kinds: std | big (low angle, look up at the action) | mob (follows a moving caster).
Usage: python3 make_campaths.py   (needs shotlist.json from make_shotlist.py)"""
import json, math, os
HERE = os.path.dirname(os.path.abspath(__file__))

# take -> (kind, move, deg, side, pivot_forward)
#   move: orbit | crane ; deg: orbit angle (20-45) ; side: +1 swings toward the target, -1 away (behind the caster) ;
#   pivot_forward: where the camera pivots / looks (blocks ahead of the caster)
TABLE = {
 "lightning/primary_full":        ("std", "orbit", 30, +1, 3.5),
 "fire_stream/primary_full":      ("std", "orbit", 30, +1, 3.5),
 "fireball_barrage/primary_tap":  ("std", "crane", 0,  +1, 4.0),
 "blazing_ring/primary_tap":      ("std", "orbit", 32, +1, 1.5),
 "fire_breathing/modifier_tap":   ("std", "orbit", 25, +1, 3.0),
 "fire_whip/primary_full":        ("std", "orbit", 30, +1, 3.5),
 "jet_propulsion/primary_tap":    ("mob", "orbit", 20, +1, 4.0),
 "water_whip/primary_full":       ("std", "orbit", 30, +1, 3.5),
 "water_cloak/modifier_tap":      ("std", "orbit", 32, +1, 0.5),
 "ice_prison/shift_tap":          ("std", "crane", 0,  +1, 4.0),
 "water_spout/shift_tap":         ("big", "orbit", 25, +1, 3.5),
 "water_spout/primary_full":      ("big", "orbit", 30, +1, 4.0),
 "water_shield/modifier_tap":     ("std", "orbit", 30, +1, 2.5),
 "earth_wall/primary_full":       ("std", "crane", 0,  +1, 4.0),
 "rock_column/primary_tap":       ("big", "orbit", 25, +1, 4.5),
 "earthquake_stomp/primary_full": ("big", "orbit", 32, +1, 3.5),
 "metalbending/primary_full":     ("std", "orbit", 30, +1, 3.5),
 "earth_wave/modifier_tap":       ("big", "orbit", 32, +1, 4.5),
 "lavabending/primary_full":      ("big", "orbit", 30, +1, 4.5),
 "sand_spout/primary_full":       ("big", "orbit", 25, +1, 3.5),
 "air_blast/primary_full":        ("std", "orbit", 30, +1, 3.5),
 "air_scooter/primary_tap":       ("mob", "orbit", 25, +1, 4.0),
 "air_spout/primary_full":        ("big", "orbit", 25, +1, 3.0),
 "air_ball/primary_full":         ("std", "orbit", 30, +1, 3.5),
 "directed_funnel/primary_full":  ("std", "crane", 0,  +1, 4.0),
 "tornado/primary_tap":           ("big", "orbit", 32, +1, 5.0),
 "gear_air/primary_glider":       ("mob", "orbit", 20, +1, 4.0),
}
# kind -> (start eye uy, release eye uy, end eye uy, look uy at release, look uy end, fov start/release/end, radius)
KINDS = {
 "std": (2.6, 1.9, 2.0, 1.3, 1.4, (60, 56, 58), 6.2),
 "big": (1.2, 1.0, 1.1, 1.9, 2.4, (62, 58, 60), 6.4),
 "mob": (2.2, 1.8, 1.9, 1.4, 1.4, (60, 56, 58), 6.0),
}

def build(take, spec, t_in, t_out):
    kind, move, deg, side, pf = spec
    ey0, ey1, ey2, ly1, ly2, (f0, f1, f2), R = KINDS[kind]
    start = min(t_in - 0.3, -1.2)
    end = max(t_out + 0.3, 1.5)
    rel = 0.0
    if t_out < 0:  # a take whose shot ends before the release (glider flight): spread the move over the shot
        start, rel, end = t_in - 0.3, t_in + (t_out - t_in) * 0.4, t_out + 0.3
    pivot = (-0.3, pf)                       # (right, forward) of the pivot / look point
    a1 = math.radians(-50)                   # release: eye angle round the pivot, measured (right, forward); -55 deg = beside and behind the caster
    a0 = math.radians(-70)                   # windup start: wider and further back
    r0 = R + 1.8
    a2 = a1 + side * math.radians(deg)
    def eye(r, a, y): return [round(pivot[0] + r * math.cos(a), 2), round(y, 2), round(pivot[1] + r * math.sin(a), 2)]
    def look(y, k=1.0): return [-0.15, round(y, 2), round(pivot[1] * k, 2)]  # k: how far toward the target the camera looks
    # push-in: start wide and far, end closer to the caster at release
    k = [{"t": round(start, 2), "eye": eye(r0, a0, ey0), "look": look(1.3, 0.25), "fov": f0},
         {"t": round(rel, 2), "eye": eye(R, a1, ey1), "look": look(ly1, 0.45), "fov": f1}]
    if move == "orbit" and deg:
        k.append({"t": round(end, 2), "eye": eye(R, a2, ey2), "look": look(ly2, 0.8), "fov": f2})
    else:  # crane: eye rises and drifts sideways a little, keeps looking at the effect
        k.append({"t": round(end, 2), "eye": eye(R - 0.6, a1 + side * math.radians(12), ey1 + 1.4 if kind != "big" else ey1 + 0.6), "look": look(ly2, 0.8), "fov": f2})
    if t_in < start:  # a shot that starts before the push-in would hold the first key: fine
        pass
    return k

def main():
    shots = json.load(open(os.path.join(HERE, "shotlist.json")))["shots"]
    out, missing = {}, []
    for s in shots:
        t = s.get("take")
        if not t or t.startswith(("scene_", "creature_")): continue
        if t not in TABLE: missing.append(t); continue
        out[t] = build(t, TABLE[t], s["in"], s["out"])
    if missing: raise SystemExit("takes without a TABLE row: %s" % missing)
    json.dump(out, open(os.path.join(HERE, "campaths.json"), "w"), indent=1)
    print("campaths.json:", len(out), "takes")
main()
