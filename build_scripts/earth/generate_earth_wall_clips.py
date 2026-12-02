"""Writes the six Earth Wall player-animation clips (Hung Gar) the game loads.

    python3 build_scripts/earth/generate_earth_wall_clips.py            # write the JSON clips
    python3 build_scripts/earth/generate_earth_wall_clips.py --check    # solve and validate only
    python3 build_scripts/earth/generate_earth_wall_clips.py --preview  # also pose strips (water_preview renderer)

Output: src/main/resources/assets/avatarbending/player_animation/earth_wall_{windup,charge_loop,release,
rock_shield,rock_shield_hurl,earth_shelter}.json; with --preview, docs/superpowers/evidence/earth/anim/<clip>.jpg.

Poses are written in build_scripts/anim_preview/water_rig.Pose terms (see that module for every sign) and solved
into playerAnimator channels with planted feet: the rig has no knees, so a bent, weighted leg is shown by
sinking the body and splaying the straight legs (a planted foot drawn up to ~2.6 px under the floor reads as the
bent knee in game). Every bone (head, torso, both arms, both legs, body) is keyed from t = 0.

Style (earth spec #3, LANE_RULES quality bar, pose reference EA-3, section 3.2 real-posture notes): Hung Gar.
Si ping ma - feet about two shoulder widths apart, hips low, the body sunk 2-3 px and kept down; a knee lift and
stamp as the anticipation; the iron-bridge block (both forearms rising from crossed-low to chest height); hard
landings (expo/back/bounce-free eases on the blows, sine on the settles). The base keys lead the arms by one tick
and the head by one tick (the stance and the gaze go first).

Server beats (copied by hand into the Java constants, checked by EarthWallDefinitionTest/GameTests):
  earth_wall_release      bridge at chest height 0.4 s   = EarthWall.STRIKE_TICKS 8 (the wall rises)
  earth_wall_rock_shield  slab caught at 0.45 s          = EarthWallRockShield.LIFT_TICKS 9
  earth_wall_earth_shelter gather sweeps up at 0.4 s     = EarthWallEarthShelter.FIRST_RING_TICKS 8
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, os.path.join(ROOT, "build_scripts", "anim_preview"))

import water_rig as rig  # noqa: E402
from water_rig import NEUTRAL  # noqa: E402

CLIP_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "player_animation")
PREVIEW_DIR = os.path.join(ROOT, "docs", "superpowers", "evidence", "earth", "anim")

SINK_LIMIT_PX = 2.6
HUNG_GAR = {"base": -1, "torso": 0, "arms": 0, "head": -1}

# --- stances ---------------------------------------------------------------------------------------------
HORSE_R, HORSE_L = ("g", 6.4, 0.0), ("g", -6.4, 0.0)          # si ping ma, ~2 shoulder widths
BOW_L_FRONT, BOW_R_BACK = ("g", -2.8, 5.6), ("g", 3.8, -4.8)   # left-lead bow stance (gung bo)

HORSE = NEUTRAL.but(rf=HORSE_R, lf=HORSE_L)
# Ready: sunk horse stance, forearms crossed low in front of the hips, eyes down on the ground (listening).
CROSSED_LOW = dict(ra=(-38, -8, -30), la=(-38, -8, -30))
READY = HORSE.but(sink=1.8, lean=6, tpitch=3, head=(16, 0, 0), **CROSSED_LOW)

CLIPS = {}
BEATS = {}


def clip(name, length, keys, loop=False, beat=None):
    CLIPS[name] = dict(length=length, loop=loop, keys=keys)
    if beat is not None:
        BEATS[name] = beat


# --- 1. windup: knee lift, stamp into the horse stance, arms cross low --------------------------------------
clip("earth_wall_windup", 0.9, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.3, NEUTRAL.but(rf=("g", 2.6, 0.0), lf=("d", -58, 8), hip=(1.4, 0.0), ra=(-74, -30, 0), la=(-74, -30, 0),
                      head=(4, 0, 0), shrug=0.3), "easeInCubic"),
    (0.5, HORSE.but(sink=2.5, lean=9, tpitch=4, head=(20, 0, 0), ra=(-30, -8, -34), la=(-30, -8, -34),
                    shrug=-0.2), "easeOutSine"),
    (0.9, READY, None)])

# --- 2. charge loop: the weight pressed down through both heels, the crossed arms straining - trembling ----
PRESS = READY.but(sink=2.3, lean=8, head=(19, 0, 0), ra=(-32, -8, -33), la=(-32, -8, -33), shrug=-0.3)
TREMOR = PRESS.but(sink=2.5, lean=9, head=(20, 1.5, 0), ra=(-30, -9, -35), la=(-30, -9, -35))
clip("earth_wall_charge_loop", 1.2, [
    (0.0, READY, "easeInQuart"),
    (0.4, PRESS, "easeOutQuad"),
    (0.45, TREMOR, "easeInOutQuad"),
    (0.5, PRESS, "easeOutQuad"),
    (0.55, TREMOR, "easeInOutQuad"),
    (0.6, PRESS, "easeInOutSine"),
    (1.2, READY, None)], loop=True)

# --- 3. release: sink and press lower (anticipation), then the hard double bridge to chest height ---------
# The bridge: both rigid arms rise level to chest height and CROSS (each swings ~24 deg across the centre line, so the
# forearms form an X in front of the chest) - readable from the front and from the camera's side.
BRIDGE = HORSE.but(sink=1.5, hip=(0.0, 0.9), lean=2, tpitch=0, head=(-2, 0, 0),
                   ra=(-84, -24, 6), la=(-84, -24, 6), shrug=0.4)
clip("earth_wall_release", 1.1, [
    (0.0, READY, "easeInCubic"),
    (0.3, READY.but(sink=2.6, lean=12, head=(22, 0, 0), ra=(-24, -10, -40), la=(-24, -10, -40), shrug=-0.5), "easeOutExpo"),
    (0.4, BRIDGE, "easeOutSine"),
    (0.7, BRIDGE.but(sink=1.8, hip=(0.0, 1.1), ra=(-82, -22, 6), la=(-82, -22, 6), head=(0, 0, 0)), "easeInOutCubic"),
    (1.1, NEUTRAL, None)], beat=0.4)

# --- 4. rock shield: a low scoop, then the slab caught on one palm up and forward, the other cocked to throw --
SHIELD = NEUTRAL.but(rf=BOW_R_BACK, lf=BOW_L_FRONT, hip=(0.4, 0.8), sink=1.7, lean=4, tyaw=-16,
                     la=(-118, 4, 2), ra=(32, 6, 16), head=(-8, -10, 0), shrug=0.2)
clip("earth_wall_rock_shield", 1.3, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.2, HORSE.but(sink=2.4, lean=16, head=(26, 0, 0), ra=(-22, 2, 8), la=(-22, 2, 8)), "easeInQuad"),
    (0.45, SHIELD, "easeOutBack"),
    (0.85, SHIELD.but(la=(-114, 4, 2), sink=1.9, head=(-6, -10, 0)), "easeInOutQuad"),
    (1.3, NEUTRAL, None)], beat=0.45)

# --- 5. hurl: coil back on the rear leg, then the cocked palm drives the slab away -------------------------
clip("earth_wall_rock_shield_hurl", 1.0, [
    (0.0, SHIELD, "easeInExpo"),
    (0.15, SHIELD.but(hip=(0.8, -0.6), sink=1.2, tyaw=-30, lean=-3, ra=(44, 10, 18), la=(-100, 10, 4), head=(-6, -14, 0)), "easeOutCubic"),
    (0.3, SHIELD.but(hip=(0.0, 1.3), tyaw=18, lean=10, sink=1.0, ra=(-94, -6, 0), la=(30, 0, 12),
                     head=(0, 6, 0), shrug=0.4), "easeOutSine"),
    (0.55, SHIELD.but(hip=(0.0, 1.1), tyaw=14, lean=8, sink=1.0, ra=(-86, -4, 0), la=(26, 0, 12), head=(2, 4, 0)),
     "easeInOutCubic"),
    (1.0, NEUTRAL, None)], beat=0.3)

# --- 6. earth shelter: reach down, gather up and over the head, end in a crouch as the roof closes -------
clip("earth_wall_earth_shelter", 1.6, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.25, HORSE.but(sink=2.5, lean=24, head=(32, 0, 0), ra=(-34, 20, 12), la=(-34, 20, 12)), "easeInOutCubic"),
    (0.45, HORSE.but(sink=1.3, lean=2, head=(-12, 0, 0), ra=(-122, 22, 14), la=(-122, 22, 14), shrug=0.4), "easeOutQuad"),
    (0.65, HORSE.but(sink=1.1, lean=-4, head=(-22, 0, 0), ra=(-172, 8, 10), la=(-172, 8, 10), shrug=0.5), "easeInQuart"),
    (0.9, HORSE.but(sink=2.6, lean=26, head=(22, 0, 0), ra=(-138, -6, 6), la=(-138, -6, 6), shrug=-0.2), "easeOutQuart"),
    (1.3, HORSE.but(sink=2.5, lean=24, head=(20, 0, 0), ra=(-132, -6, 6), la=(-132, -6, 6)), "easeInOutSine"),
    (1.6, NEUTRAL, None)], beat=0.4)


# --- writer (water_clips.build with the Hung Gar lead offsets) --------------------------------------------
def shifted_ticks(ticks, offset, end):
    pairs = [(0, ticks[0])]
    prev = ticks[0]
    for i in range(1, len(ticks) - 1):
        s = min(max(ticks[i] + offset, prev + 1), end - 1)
        if s <= prev:
            continue
        pairs.append((i, s))
        prev = s
    pairs.append((len(ticks) - 1, ticks[-1]))
    return pairs


def build(name, spec):
    end = int(round(spec["length"] * 20))
    keys = spec["keys"]
    ticks = [int(round(t * 20)) for t, _, _ in keys]
    if ticks[0] != 0 or ticks[-1] != end:
        raise SystemExit("%s: keys must run from 0 to the clip length" % name)
    for t, (ts, _, _) in zip(ticks, keys):
        if abs(t / 20.0 - ts) > 1e-9:
            raise SystemExit("%s: key %.4f is not on a whole tick" % (name, ts))
    solved, worst = [], 0.0
    for _, pose, e in keys:
        if e is not None and (e not in rig.EASES):
            raise SystemExit("%s: unknown ease %s" % (name, e))
        if e is not None and not e.startswith("ease"):
            raise SystemExit("%s: earth clips use named eases only, not %s" % (name, e))
        ch, info = rig.solve(pose)
        worst = max([worst] + list(info["sink"].values()))
        solved.append(ch)
    bones = {}
    for bone in rig.BONE_ORDER:
        pairs = shifted_ticks(ticks, HUNG_GAR[rig.GROUP_OF[bone]], end)
        bones[bone] = {}
        for channel in rig.CHANNELS[bone]:
            kf = {}
            for idx, tick in pairs:
                entry = {"vector": [round(float(v), 3) + 0.0 for v in solved[idx][(bone, channel)]]}
                if idx != len(keys) - 1 and keys[idx][2] is not None:
                    entry["easing"] = keys[idx][2]
                kf[rig.tick_key(tick)] = entry
            bones[bone][channel] = kf
    data = {"format_version": "1.8.0",
            "animations": {name: {"animation_length": spec["length"], "loop": bool(spec["loop"]), "bones": bones}},
            "geckolib_format_version": 2}
    return data, worst


def main(argv):
    check = "--check" in argv
    for name, spec in CLIPS.items():
        data, sink = build(name, spec)
        body = data["animations"][name]["bones"]["body"]["position"]
        lowest = min(v["vector"][1] for v in body.values())
        if sink > SINK_LIMIT_PX:
            raise SystemExit("%s: a planted foot sinks %.2f px (limit %.1f)" % (name, sink, SINK_LIMIT_PX))
        if lowest > -1.5:
            raise SystemExit("%s: the stance never drops 1.5 px (lowest %.2f)" % (name, lowest))
        print("%-30s %.2f s  loop=%-5s sink %.2f px  body low %.2f px  beat %s"
              % (name, spec["length"], spec["loop"], sink, lowest, BEATS.get(name, "-")))
        if not check:
            with open(os.path.join(CLIP_DIR, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump(data, f, indent=1)
                f.write("\n")
    if "--preview" in argv:
        import water_preview as wp
        os.makedirs(PREVIEW_DIR, exist_ok=True)
        for name in CLIPS:
            c = wp.Clip(name, os.path.join(CLIP_DIR, name + ".json"))
            wp.render(c, BEATS.get(name), name, os.path.join(PREVIEW_DIR, name + ".jpg"))
            print("preview", os.path.relpath(os.path.join(PREVIEW_DIR, name + ".jpg"), ROOT))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
