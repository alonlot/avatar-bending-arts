"""Writes the five Rock Column player-animation clips (Hung Gar) the game loads, and their preview strips.

    python3 build_scripts/earth/generate_rock_column_clips.py            # JSON clips + preview strips
    python3 build_scripts/earth/generate_rock_column_clips.py --check    # solve and validate only

Output: src/main/resources/assets/avatarbending/player_animation/rock_column_{windup,charge_loop,release,stream,
ground_shift}.json and docs/superpowers/evidence/earth/anim/rock_column_*.jpg (box-figure projections of the JSON,
NOT game renders).

Poses are described in build_scripts/anim_preview/water_rig.Pose terms (every sign is documented there) and solved
into playerAnimator channels with planted feet: the legs are rigid, so a bent knee is shown by sinking the body
and splaying the straight legs, the planted sole drawn up to ~2.6 px below the floor (the rig's faked knee).

Style (earth spec #2, LANE_RULES quality bar, pose reference EA-6): Hung Gar - a wide, deep bow stance with the
body sunk, power from the floor. The column is a rising uppercut: the weight drops, the right fist sinks to the
floor in front of the lead knee, then drives straight up overhead, chest opening, the left fist pulled to the
hip (EA-6: deep stance, one fist straight up overhead, the other low at the hip). The stream is a sustained
forward press on a stepping advance, palm down, skimming. Ground shift is a flat palm sweeping across the body
at hip height, left to right (the ground slides to the bender's right). Every key of the base (legs + body)
leads the arms by a tick and so does the gaze: the movement starts in the root.
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, os.path.join(ROOT, "build_scripts", "anim_preview"))

import water_rig as rig  # noqa: E402
from water_rig import Pose, NEUTRAL  # noqa: E402

CLIP_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "player_animation")
ANIM_DIR = os.path.join(ROOT, "docs", "superpowers", "evidence", "earth", "anim")

SINK_LIMIT_PX = 2.6
HUNG_GAR = {"base": -1, "torso": 0, "arms": 0, "head": -1}

# Feet: ('g', right px, forward px). EA-6: wide deep stance; the feet stand about two shoulder widths apart
# sideways (shoulder width ~6.8 px), so the stance reads wide from the front, not only sunk.
L_FRONT, R_BACK = ("g", -5.8, 5.6), ("g", 6.2, -4.4)      # left-lead bow stance (the column, the press)
R_FRONT, L_BACK = ("g", 5.8, 5.6), ("g", -6.2, -4.4)      # right-lead bow after the advancing step
HORSE_R, HORSE_L = ("g", 7.0, 0.4), ("g", -7.0, 0.4)      # horse stance (ground shift)

CLIPS = {}
STRIKES = {}


def clip(name, length, keys, loop=False, strike=None):
    CLIPS[name] = dict(length=length, loop=loop, keys=keys)
    if strike is not None:
        STRIKES[name] = strike


# ------------------------------------------------------------------ the stance the hold settles into
# Deep left-lead bow stance, body sunk; the left palm presses down and forward over the ground (the earth is
# "listened to" and held), the right fist chambered at the hip; eyes down the line to the target.
READY = NEUTRAL.but(lf=L_FRONT, rf=R_BACK, hip=(0.2, 0.6), lean=8, sink=1.4, tyaw=-8,
                    la=(-52, -10, 6), ra=(22, 4, 10), head=(18, 4, 0))

clip("rock_column_windup", 0.6, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # the gather: the lead knee lifts, both hands rise to the chest, the gaze drops to the ground
    (0.25, NEUTRAL.but(lf=("d", -46, 4), rf=("g", 2.6, -0.6), hip=(1.2, -0.4), lean=-3, tyaw=-10,
                       la=(-62, -18, 4), ra=(-58, -16, 4), head=(12, 0, 0)), "easeInCubic"),
    # the stamp: the foot comes down far forward and the body drops into the bow stance
    (0.6, READY, None)])

clip("rock_column_charge_loop", 1.2, [
    (0.0, READY, "easeInOutSine"),
    # the palm skims forward and down, the body sinks further: the crack line creeps out
    (0.5, READY.but(la=(-46, -6, 4), hip=(0.2, 1.2), lean=11, sink=2.0, head=(22, 4, 0), ra=(26, 4, 12)),
     "easeInOutQuad"),
    # a tremor at the bottom of the press
    (0.6, READY.but(la=(-44, -6, 4), hip=(0.3, 1.2), lean=11, sink=2.1, head=(23, 3, 0), ra=(26, 4, 12)),
     "easeOutSine"),
    (1.2, READY, None)], loop=True)

# ------------------------------------------------------------------ L tap: the rising uppercut
CROUCH = READY.but(hip=(0.0, 0.5), lean=24, sink=1.6, tyaw=-4,
                   ra=(-28, -6, 2), la=(30, 6, 14), head=(30, 0, 0))
UPPERCUT = READY.but(hip=(0.2, 0.2), lean=-8, sink=1.6, tyaw=6, shrug=0.6,
                     ra=(-166, 4, 28), la=(24, 8, 16), head=(-26, 0, 0))
clip("rock_column_release", 1.1, [
    (0.0, READY.but(la=(10, 4, 10)), "easeOutQuad"),
    # the sink: weight drops onto the lead knee, the right fist sinks to the floor in front of it
    (0.25, CROUCH, "easeInExpo"),
    # still lower: the fist all but touches the ground (the last instant of anticipation)
    (0.35, CROUCH.but(sink=1.8, lean=26, ra=(-20, -6, 2), head=(32, 0, 0)), "easeOutBack"),
    # the beat: the fist is driven straight up overhead, chest opening, eyes following the rock up
    (0.45, UPPERCUT, "easeOutSine"),
    (0.65, UPPERCUT.but(sink=1.9, lean=-6, ra=(-162, 4, 30), head=(-22, 0, 0)), None),
    (0.8, UPPERCUT.but(sink=1.9, lean=-5, ra=(-160, 4, 30), head=(-18, 0, 0)), "easeInOutCubic"),
    (1.1, NEUTRAL, None)], strike=0.45)

# ------------------------------------------------------------------ hold release: the rut stream
PRESS_R = NEUTRAL.but(rf=R_FRONT, lf=L_BACK, hip=(-0.2, 0.4), lean=14, sink=1.2, tyaw=8,
                      ra=(-66, -8, 6), la=(24, 4, 12), head=(20, -4, 0))
clip("rock_column_stream", 1.5, [
    (0.0, READY, "easeInQuad"),
    # the advancing step: the rear foot swings through, the palm stays low over the ground
    (0.2, READY.but(rf=("d", -34, 4), hip=(0.4, 2.4), lean=10, sink=0.8, tyaw=0,
                    la=(-44, -6, 4), ra=(-20, -4, 6), head=(16, 0, 0)), "easeOutCubic"),
    # planted: right-lead bow stance, the right palm presses down and forward, skimming
    (0.4, PRESS_R, "easeInOutSine"),
    # sustained press: the palm keeps pushing along the ground while the stream races out
    (0.8, PRESS_R.but(ra=(-70, -6, 4), hip=(-0.2, 0.7), lean=16, sink=1.4, head=(18, -4, 0)), "easeInOutSine"),
    (1.1, PRESS_R.but(ra=(-72, -6, 4), hip=(-0.2, 0.8), lean=16, sink=1.4, head=(14, -2, 0)), "easeInOutCubic"),
    (1.5, NEUTRAL, None)], strike=0.4)

# ------------------------------------------------------------------ R: ground shift, a flat palm sweep
COCK = NEUTRAL.but(rf=HORSE_R, lf=HORSE_L, hip=(-0.6, 0.0), lean=6, sink=1.6, tyaw=-30,
                   ra=(-46, -58, 4), la=(18, 2, 14), head=(10, -26, 0))
SWEEP = NEUTRAL.but(rf=HORSE_R, lf=HORSE_L, hip=(0.4, 0.2), lean=8, sink=1.4, tyaw=22,
                    ra=(-58, 30, 6), la=(22, 4, 14), head=(12, 20, 0))
clip("rock_column_ground_shift", 1.1, [
    (0.0, NEUTRAL, "easeInOutQuad"),
    # anticipation (0.3 s): the palm cocks across the body at the left hip, the waist winds left, the weight on the
    # left leg, the gaze already down the strip of ground
    (0.3, COCK, "easeInQuart"),
    # the flat sweep crosses the centre line at hip height (the beat, 0.4 s): the ground is dragged sideways
    (0.4, SWEEP, "easeOutCirc"),
    # follow-through: the palm flat out to the right side, the ground slides away with it
    (0.55, SWEEP.but(ra=(-52, 74, 10), tyaw=30, hip=(0.6, 0.2), head=(14, 30, 0)), None),
    (0.8, SWEEP.but(ra=(-48, 76, 10), tyaw=28, hip=(0.6, 0.2), head=(12, 26, 0)), "easeInOutCubic"),
    (1.1, NEUTRAL, None)], strike=0.4)


# ------------------------------------------------------------------ R at full Jing: the flying island
# One arm raised overhead to lift the heap (the weight sunk in a horse stance), then the same arm sweeps down and
# forward along the aim in a deep bow: the island is pushed away. Animation-only binding (see RockColumnIsland).
HEAVE = NEUTRAL.but(rf=HORSE_R, lf=HORSE_L, hip=(0.0, 0.0), lean=-4, sink=1.8, tyaw=0,
                    ra=(-30, 4, 16), la=(24, 6, 14), head=(-8, 0, 0))
RAISED = HEAVE.but(sink=1.2, lean=-8, ra=(-168, 6, 24), head=(-24, 0, 0))
PUSH = NEUTRAL.but(rf=R_FRONT, lf=L_BACK, hip=(-0.2, 0.6), lean=18, sink=1.5, tyaw=6,
                   ra=(-94, 2, 8), la=(26, 4, 12), head=(10, 0, 0))
clip("rock_column_island", 1.6, [
    (0.0, NEUTRAL, "easeInOutQuad"),
    # the gather (0.3 s): weight sinks into a horse stance, the right hand drops low beside the thigh
    (0.2, HEAVE, "easeOutBack"),
    # the lift (0.4 s, the beat): the arm is thrown straight up overhead, chest open, gaze following the heap up
    (0.4, RAISED, "easeOutSine"),
    (0.6, RAISED.but(ra=(-164, 6, 26), head=(-20, 0, 0)), "easeInOutCubic"),
    # the push: the raised arm sweeps down and forward in a deep bow, the island sent along the aim
    (0.9, PUSH, "easeOutCubic"),
    (1.2, PUSH.but(ra=(-86, 2, 8), lean=20, hip=(-0.2, 0.8)), "easeInOutCubic"),
    (1.6, NEUTRAL, None)], strike=0.4)


# ------------------------------------------------------------------ writer (water_clips' solver contract)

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
    length = spec["length"]
    end = int(round(length * 20))
    keys = spec["keys"]
    ticks = [int(round(t * 20)) for t, _, _ in keys]
    if ticks[0] != 0 or ticks[-1] != end:
        raise SystemExit("%s: keys must run from 0 to the clip length" % name)
    solved, worst = [], 0.0
    for t, pose, e in keys:
        if abs(round(t * 20) - t * 20) > 1e-9:
            raise SystemExit("%s: key %s is not a whole tick" % (name, t))
        if e is not None and e not in rig.EASES:
            raise SystemExit("%s: unknown ease %s" % (name, e))
        ch, info = rig.solve(pose)
        worst = max([worst] + list(info["sink"].values()))
        solved.append(ch)
    offsets = {g: (0 if spec["loop"] else o) for g, o in HUNG_GAR.items()}
    bones = {}
    for bone in rig.BONE_ORDER:
        pairs = shifted_ticks(ticks, offsets[rig.GROUP_OF[bone]], end)
        bones[bone] = {}
        for channel in rig.CHANNELS[bone]:
            kf = {}
            for idx, tick in pairs:
                entry = {"vector": [round(float(v), 3) + 0.0 for v in solved[idx][(bone, channel)]]}
                e = keys[idx][2]
                if idx != len(keys) - 1 and e is not None:
                    entry["easing"] = e
                kf[rig.tick_key(tick)] = entry
            bones[bone][channel] = kf
    return {"format_version": "1.8.0",
            "animations": {name: {"animation_length": length, "loop": bool(spec["loop"]), "bones": bones}},
            "geckolib_format_version": 2}, worst


def main(argv):
    check = "--check" in argv
    for name, spec in CLIPS.items():
        data, sink = build(name, spec)
        if sink > SINK_LIMIT_PX:
            raise SystemExit("%s: a planted foot sinks %.2f px (limit %.1f)" % (name, sink, SINK_LIMIT_PX))
        body = data["animations"][name]["bones"]["body"]["position"]
        lowest = min(kf["vector"][1] for kf in body.values())
        print("%-28s %.2f s  sink %.2f px  body drop %.2f px%s" % (name, spec["length"], sink, lowest,
              ("  strike %.2f s" % STRIKES[name]) if name in STRIKES else ""))
        if check:
            continue
        with open(os.path.join(CLIP_DIR, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=1)
            f.write("\n")
    if check:
        return 0
    import water_preview as preview
    os.makedirs(ANIM_DIR, exist_ok=True)
    for name in CLIPS:
        c = preview.Clip(name, os.path.join(CLIP_DIR, name + ".json"))
        out = os.path.join(ANIM_DIR, name + ".jpg")
        preview.render(c, STRIKES.get(name), "Rock Column (#2, Hung Gar)  -  " + name, out)
        print("preview", os.path.relpath(out, ROOT))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
