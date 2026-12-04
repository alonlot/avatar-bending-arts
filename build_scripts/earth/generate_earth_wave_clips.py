"""Writes the Earth Wave player-animation clips (Hung Gar) the game loads.

    python3 build_scripts/earth/generate_earth_wave_clips.py            # write the JSON clips
    python3 build_scripts/earth/generate_earth_wave_clips.py --check    # solve and validate only
    python3 build_scripts/earth/generate_earth_wave_clips.py --preview  # also pose strips (water_preview renderer)

Output: src/main/resources/assets/avatarbending/player_animation/earth_wave_{windup,charge_loop,release,ride,
outward_surge,earth_elevator,elevator_ride,stair_fold}.json; with --preview, docs/superpowers/evidence/earth/anim/<clip>.jpg.

Poses are written in build_scripts/anim_preview/water_rig.Pose terms and solved into playerAnimator channels with
planted feet (see generate_earth_wall_clips.py for the rig notes: no knees, a bent weighted leg is a sunk body and a
splayed straight leg). Every bone (head, torso, both arms, both legs, body) is keyed from t = 0.

Style (earth spec #8, pose reference EA-7 "crouched forward lean, lead knee bent, rear leg back"): Hung Gar weight -
feet wide, the body sunk and kept down. The ride is the spec's surfer's stance turned inward: the lead (left) foot
far forward under a deep knee, the rear leg extended straight back, the trunk turned to the travel direction, both
arms trailing back and down as if dragging the ground along. The surge is an outward double push from a coil; the
elevator a rooted horse stance with the palms lifting; the stair fold both palms raised and pressed flat down.

Server beats (copied by hand into the Java constants, checked by EarthWaveDefinitionTest):
  earth_wave_release         rise onto the crest at 0.3 s = EarthWave.STRIKE_TICKS 6
  earth_wave_outward_surge   double push lands at 0.7 s   = EarthWaveOutwardSurge.PUSH_TICKS 14
  earth_wave_earth_elevator  palms start lifting at 0.4 s = EarthWaveEarthElevator.LIFT_TICKS 8
  earth_wave_stair_fold      palms pressed flat at 0.45 s = EarthWaveEarthElevator.FOLD_TICKS 9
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
SURF_LEAD, SURF_REAR = ("g", -3.4, 6.2), ("g", 4.2, -6.4)      # lead (left) foot far forward, rear leg back

HORSE = NEUTRAL.but(rf=HORSE_R, lf=HORSE_L)
# Gathering crouch: sunk horse stance, leaning over the ground, both arms swept low and back (drawing the earth in).
TRAIL_LOW = dict(ra=(34, 10, 20), la=(34, 10, 20))
GATHER = HORSE.but(sink=2.3, lean=16, tpitch=4, head=(14, 0, 0), shrug=-0.2, **TRAIL_LOW)
# The surfer's stance turned inward (the ride): deep lead knee, rear leg straight, trunk turned to the travel,
# both arms trailing back and down dragging the ground along.
SURF = NEUTRAL.but(rf=SURF_REAR, lf=SURF_LEAD, hip=(-0.6, 0.6), sink=1.0, lean=20, tpitch=6, tyaw=14,
                   ra=(26, 12, 22), la=(22, 14, 26), head=(6, -12, 0), shrug=-0.3)
SURF_LOW = SURF.but(sink=1.3, lean=23, hip=(-0.6, 0.7), ra=(32, 14, 24), la=(28, 16, 28), head=(8, -12, 0))
SURF_HIGH = SURF.but(sink=0.7, lean=17, hip=(-0.6, 0.5), ra=(20, 10, 20), la=(16, 12, 24), head=(4, -11, 0))

CLIPS = {}
BEATS = {}


def clip(name, length, keys, loop=False, beat=None):
    CLIPS[name] = dict(length=length, loop=loop, keys=keys)
    if beat is not None:
        BEATS[name] = beat


# --- 1. windup: knee lift with the arms rising, stamp, sink and sweep both arms down and back -----------------
clip("earth_wave_windup", 0.9, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.3, NEUTRAL.but(rf=("g", 2.6, 0.0), lf=("d", -58, 8), hip=(1.4, 0.0), ra=(-62, -10, 14), la=(-62, -10, 14),
                      head=(2, 0, 0), shrug=0.3), "easeInCubic"),
    (0.5, HORSE.but(sink=2.5, lean=12, tpitch=4, head=(16, 0, 0), ra=(-10, 4, 18), la=(-10, 4, 18), shrug=-0.2),
     "easeOutQuart"),
    (0.9, GATHER, None)])

# --- 2. charge loop: crouched over the swelling ground, rocking with it, arms dragging low and back ------------
ROCK_FWD = GATHER.but(sink=2.5, lean=19, hip=(0.0, 0.8), head=(17, 0, 0), ra=(40, 12, 22), la=(40, 12, 22))
ROCK_BACK = GATHER.but(sink=2.1, lean=12, hip=(0.0, -0.6), head=(12, 0, 0), ra=(28, 8, 18), la=(28, 8, 18))
clip("earth_wave_charge_loop", 1.2, [
    (0.0, GATHER, "easeInOutSine"),
    (0.35, ROCK_FWD, "easeInOutQuad"),
    (0.8, ROCK_BACK, "easeInOutSine"),
    (1.2, GATHER, None)], loop=True)

# --- 3. release: sink lower (anticipation), then rise onto the crest into the surfer's stance on the beat -------
clip("earth_wave_release", 1.0, [
    (0.0, GATHER, "easeInCubic"),
    (0.15, GATHER.but(sink=2.6, lean=22, head=(20, 0, 0), ra=(30, 12, 24), la=(30, 12, 24), shrug=-0.4), "easeOutBack"),
    (0.3, SURF_HIGH.but(sink=0.5, lean=14), "easeOutCubic"),
    (0.6, SURF_LOW, "easeInOutSine"),
    (1.0, SURF, None)], beat=0.3)

# --- 4. ride loop: the surfer's stance, bobbing with the crest, arms dragging the ground along ---------------------
clip("earth_wave_ride", 1.6, [
    (0.0, SURF, "easeInOutSine"),
    (0.5, SURF_LOW, "easeInOutQuad"),
    (1.05, SURF_HIGH, "easeInOutSine"),
    (1.6, SURF, None)], loop=True)

# --- 5. outward surge: coil back over the rear leg, then the outward double push, long follow-through ------------
COIL = NEUTRAL.but(rf=SURF_REAR, lf=SURF_LEAD, hip=(0.0, -0.8), sink=1.0, lean=-2, tpitch=-2,
                   ra=(36, 8, 14), la=(36, 8, 14), head=(4, 0, 0), shrug=0.2)
PUSH = NEUTRAL.but(rf=SURF_REAR, lf=SURF_LEAD, hip=(0.0, 1.0), sink=1.0, lean=18, tpitch=4,
                   ra=(-74, -6, 6), la=(-74, -6, 6), head=(6, 0, 0), shrug=0.5)
# Arms-overhead beat (the show's raise before the wave): from upright, both arms straight up and close together,
# body upright, held 0.4 s (no lunge yet); then the sweep down into the push on the server beat (0.7 s) and a long
# follow-through that ends palms to the ground (arms ~-60, body bent forward, knees bent) on the crash.
OVERHEAD = NEUTRAL.but(hip=(0.0, 0.0), sink=0.0, lean=-6, tpitch=-6, ra=(-165, 0, 28), la=(-165, 0, 28), tyaw=-55,
                       head=(-6, 0, 0), shrug=0.9)
SLAM = HORSE.but(sink=2.5, lean=28, tpitch=8, ra=(-60, 8, 8), la=(-60, 8, 8), head=(16, 0, 0), shrug=-0.3)
clip("earth_wave_outward_surge", 1.7, [
    (0.0, NEUTRAL, "easeOutCubic"),
    (0.15, OVERHEAD, None),
    (0.55, OVERHEAD.but(lean=-8, tpitch=-8, ra=(-170, 0, 30), la=(-170, 0, 30), head=(-12, 0, 0)), "easeInExpo"),
    (0.7, PUSH, "easeOutCubic"),
    (1.1, SLAM, "easeInOutCubic"),
    (1.7, NEUTRAL, None)], beat=0.7)

# --- 6. earth elevator: rooted horse stance, palms low, then lifting to the chest as the chunk rises -------------
PALMS_LOW = HORSE.but(sink=2.5, lean=8, head=(14, 0, 0), ra=(-22, 14, 10), la=(-22, 14, 10), shrug=-0.3)
LIFT_HOLD = HORSE.but(sink=1.9, lean=2, head=(-10, 0, 0), ra=(-96, 14, 8), la=(-96, 14, 8), shrug=0.4)
clip("earth_wave_earth_elevator", 1.5, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.2, PALMS_LOW.but(sink=2.6, lean=12), "easeInQuad"),
    (0.4, PALMS_LOW.but(ra=(-36, 14, 10), la=(-36, 14, 10)), "easeInOutCubic"),
    (0.9, LIFT_HOLD.but(ra=(-86, 14, 8), la=(-86, 14, 8)), "easeOutSine"),
    (1.5, LIFT_HOLD, None)], beat=0.4)

# --- 7. elevator ride loop: the palms keep pressing the ground up, a slow pulse through the stance ----------------
clip("earth_wave_elevator_ride", 1.2, [
    (0.0, LIFT_HOLD, "easeInOutSine"),
    (0.6, LIFT_HOLD.but(sink=2.2, ra=(-108, 14, 8), la=(-108, 14, 8), head=(-14, 0, 0), shrug=0.6), "easeInOutQuad"),
    (1.2, LIFT_HOLD, None)], loop=True)

# --- 8. stair fold: palms raised, then pressed flat down - the flight folds under them ----------------------------
clip("earth_wave_stair_fold", 1.2, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.25, HORSE.but(sink=1.5, lean=-4, head=(-8, 0, 0), ra=(-150, 12, 10), la=(-150, 12, 10), shrug=0.6), "easeInExpo"),
    (0.45, HORSE.but(sink=2.6, lean=22, head=(24, 0, 0), ra=(-48, 10, 8), la=(-48, 10, 8), shrug=-0.4), "easeOutQuart"),
    (0.8, HORSE.but(sink=2.5, lean=20, head=(22, 0, 0), ra=(-42, 10, 8), la=(-42, 10, 8)), "easeInOutCubic"),
    (1.2, NEUTRAL, None)], beat=0.45)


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
