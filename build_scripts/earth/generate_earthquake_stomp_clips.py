"""Writes the Earthquake Stomp player-animation clips (Hung Gar) the game loads, and their preview strips.

    python3 build_scripts/earth/generate_earthquake_stomp_clips.py            # JSON clips + preview strips
    python3 build_scripts/earth/generate_earthquake_stomp_clips.py --check    # solve and validate only

Output: src/main/resources/assets/avatarbending/player_animation/earthquake_stomp_{windup,charge_loop,release,fissure,
hammer,earth_bomb}.json and docs/superpowers/evidence/earth/anim/earthquake_stomp_*.jpg (box-figure projections of the
JSON, NOT game renders).

Poses are described in build_scripts/anim_preview/water_rig.Pose terms and solved into playerAnimator channels with
planted feet (the rig's faked knee: the legs are rigid, a bent knee is the body sunk and the straight legs splayed).

Style (earth spec #5, pose reference EA-5/EA-8): everything comes off the lower body. Rise onto one leg, the knee
high, both fists lifted; slam the heel down into a wide (about two shoulder widths) deep horse stance, both fists
dropping to the hips at the same instant. The fissure is that stomp followed by a long forward point, body low.
The war hammer is a two-handed overhead swing into the ground. The earth bomb lifts the rock with both palms
rising out of the sunk stance, throws it, and drives both fists down in a deep stomp as it lands.

Server beats (copied by hand into the Java constants, checked by EarthquakeStompDefinitionTest):
  earthquake_stomp_release / _fissure  heel lands 0.5 s   = EarthquakeStomp.STRIKE_SECONDS (10 ticks)
  earthquake_stomp_hammer              head lands 0.6 s   = EarthquakeStomp.HAMMER_STRIKE_SECONDS (12 ticks)
  earthquake_stomp_earth_bomb          palms throw 1.2 s  = EarthquakeStompEarthBomb.LAUNCH_SECONDS (24 ticks)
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

# Feet: ('g', right px, forward px). Shoulder width is ~6.8 px, so +-7.4 is about two shoulder widths apart.
HORSE_R, HORSE_L = ("g", 7.4, 0.2), ("g", -7.4, 0.2)      # horse stance (si ping ma)
BOW_R_BACK, BOW_L_FRONT = ("g", 6.2, -4.4), ("g", -5.8, 5.6)
BOW_R_FRONT, BOW_L_BACK = ("g", 5.8, 5.6), ("g", -6.2, -4.4)

CLIPS = {}
STRIKES = {}


def clip(name, length, keys, loop=False, strike=None):
    CLIPS[name] = dict(length=length, loop=loop, keys=keys)
    if strike is not None:
        STRIKES[name] = strike


HIPS = dict(ra=(24, 4, 16), la=(24, 4, 16))        # both fists at the hips (arms hang back, a little out)
READY = NEUTRAL.but(rf=HORSE_R, lf=HORSE_L, sink=2.2, lean=6, head=(14, 0, 0), **HIPS)
SLAM = READY.but(sink=3.0, lean=10, head=(22, 0, 0), shrug=-0.3)
ONE_LEG = NEUTRAL.but(rf=("g", 2.2, 0.0), lf=("d", -72, 6), hip=(1.7, 0.0), lean=-4, tpitch=-2, head=(-8, 0, 0),
                      ra=(-98, -10, 10), la=(-98, -10, 10), shrug=0.4)

# ------------------------------------------------------------------ windup: the knee rises, the heel stamps
clip("earthquake_stomp_windup", 0.6, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # rise onto the right leg, the left knee high, both fists lifted
    (0.3, ONE_LEG, "easeInQuart"),
    # the stamp: the heel comes down, the body drops into the wide stance, fists to the hips
    (0.6, READY, None)])

# ------------------------------------------------------------------ charge loop: pressing down, trembling
PRESS = READY.but(sink=2.7, lean=8, head=(17, 0, 0))
clip("earthquake_stomp_charge_loop", 1.2, [
    (0.0, READY, "easeInOutSine"),
    (0.4, PRESS, "easeInOutQuad"),
    (0.45, PRESS.but(sink=2.9, lean=9, head=(18, 1.5, 0), ra=(26, 4, 17), la=(26, 4, 17)), "easeOutSine"),
    (0.5, PRESS, "easeInOutQuad"),
    (0.55, PRESS.but(sink=2.9, lean=9, head=(18, -1.5, 0), ra=(26, 4, 17), la=(26, 4, 17)), "easeOutSine"),
    (0.6, PRESS, "easeInOutSine"),
    (1.2, READY, None)], loop=True)

# ------------------------------------------------------------------ L tap: rise onto one leg, slam the heel
clip("earthquake_stomp_release", 1.2, [
    (0.0, READY, "easeInOutQuad"),
    # the gather: the weight settles onto the right leg, the left knee comes up, fists rise to the chest
    (0.3, ONE_LEG.but(lf=("d", -60, 6), ra=(-70, -8, 12), la=(-70, -8, 12), hip=(1.2, 0.0), head=(-2, 0, 0)),
     "easeOutCubic"),
    # the top: knee high, fists high, the chest opens - the last instant of anticipation
    (0.45, ONE_LEG.but(lf=("d", -82, 5), ra=(-112, -12, 12), la=(-112, -12, 12), lean=-6, head=(-12, 0, 0)),
     "easeInExpo"),
    # the beat: the heel slams down, the body drops, both fists hit the hips at once
    (0.5, SLAM, "easeOutBack"),
    (0.6, SLAM.but(sink=2.9, lean=8, head=(20, 0, 0)), "easeInOutQuad"),
    # rooted: the wide stance holds before it lets go
    (0.95, READY.but(sink=2.6), "easeInOutCubic"),
    (1.2, NEUTRAL, None)], strike=0.5)

# ------------------------------------------------------------------ hold release: the stomp, then the long point
POINT = NEUTRAL.but(rf=BOW_R_BACK, lf=BOW_L_FRONT, hip=(0.2, 0.9), lean=15, sink=2.8, tyaw=-6,
                    ra=(-90, -4, 2), la=(24, 4, 16), head=(14, 0, 0))
clip("earthquake_stomp_fissure", 1.8, [
    (0.0, READY, "easeInOutQuad"),
    (0.3, ONE_LEG.but(lf=("d", -60, 6), ra=(-70, -8, 12), la=(-70, -8, 12), hip=(1.2, 0.0), head=(-2, 0, 0)),
     "easeOutCubic"),
    (0.45, ONE_LEG.but(lf=("d", -82, 5), ra=(-112, -12, 12), la=(-112, -12, 12), lean=-6, head=(-12, 0, 0)),
     "easeInExpo"),
    (0.5, SLAM, "easeOutBack"),
    # the point: the stance slides into a low bow, the right arm drives out along the line, left fist at the hip
    (0.7, POINT.but(ra=(-88, -4, 2), lean=17, sink=2.9, head=(16, 0, 0)), "easeOutQuart"),
    (1.1, POINT.but(ra=(-90, -4, 2), lean=16, sink=2.8, head=(14, 0, 0)), "easeInOutSine"),
    (1.4, POINT.but(ra=(-86, -4, 2), lean=14, sink=2.6, head=(10, 0, 0)), "easeInOutCubic"),
    (1.8, NEUTRAL, None)], strike=0.5)

# ------------------------------------------------------------------ war hammer: a two-handed overhead swing
OVERHEAD = NEUTRAL.but(rf=("g", 5.0, 0.0), lf=("g", -5.0, 0.0), hip=(0.0, -0.4), lean=-12,
                       tpitch=-6, sink=0.0, rise=0.6, head=(-14, 0, 0), ra=(-172, -7, 8), la=(-172, -7, 8), shrug=0.6)
BLOW = NEUTRAL.but(rf=BOW_R_BACK, lf=BOW_L_FRONT, hip=(0.0, 1.4), lean=30, sink=2.0, tpitch=4, head=(24, 0, 0),
                   ra=(-52, -8, 4), la=(-54, -8, 4), shrug=-0.3)
clip("earthquake_stomp_hammer", 1.6, [
    (0.0, READY, "easeInOutQuad"),
    # gather: the hammer comes up in both hands, the body rises out of the stance
    (0.3, OVERHEAD.but(ra=(-120, -8, 8), la=(-120, -8, 8), lean=-4, rise=0.0, sink=1.0, head=(0, 0, 0)), "easeOutCubic"),
    # the top: up on the toes, the chest arched back, the hammer straight overhead
    (0.5, OVERHEAD, "easeInExpo"),
    # the beat: both hands drive the head into the dirt in front, the body dropping into a low bow stance
    (0.6, BLOW, "easeOutBack"),
    (0.85, BLOW.but(sink=1.9, lean=27, head=(22, 0, 0)), "easeInOutQuad"),
    (1.1, BLOW.but(sink=1.7, lean=20, ra=(-40, -8, 4), la=(-42, -8, 4), head=(14, 0, 0)), "easeInOutCubic"),
    (1.6, NEUTRAL, None)], strike=0.6)

# ------------------------------------------------------------------ R: earth bomb, lift with both palms, drive down
SCOOP = READY.but(sink=3.1, lean=22, head=(26, 0, 0), ra=(-32, 8, 10), la=(-32, 8, 10))
LIFT = NEUTRAL.but(rf=("g", 4.6, 0.0), lf=("g", -4.6, 0.0), lean=-8, tpitch=-4, sink=0.0, rise=0.5, head=(-22, 0, 0),
                   ra=(-158, 10, 8), la=(-158, 10, 8), shrug=0.5)
THROW = LIFT.but(ra=(-124, 6, 6), la=(-124, 6, 6), lean=0, tpitch=0, head=(-12, 0, 0), rise=0.2)
clip("earthquake_stomp_earth_bomb", 2.4, [
    (0.0, READY, "easeInOutQuad"),
    # sink: the knee-and-stomp windup, weight into the legs, palms low under the rock; the stomp at 0.5 s tears it out
    (0.5, SCOOP, "easeInQuad"),
    # the lift: the rock is out of the ground in 4 ticks, legs straighten, onto the toes, both palms rise over the head
    (0.7, LIFT, "easeOutBack"),
    # the hover (0.7-1.15 s): the rock hangs over the head while the palms hold it
    (1.15, LIFT.but(ra=(-150, 8, 7), la=(-150, 8, 7), rise=0.6, head=(-20, 0, 0)), "easeInOutSine"),
    # the throw (beat, 1.2 s): palms push the rock over the target
    (1.2, THROW, "easeInOutSine"),
    # holding it out: arms follow the rock as it flies
    (1.6, THROW.but(ra=(-118, 6, 6), la=(-118, 6, 6), rise=0.0, sink=0.6, head=(-8, 0, 0)), "easeInQuart"),
    # the drive down: both fists to the hips in a deep stomp as the rock lands
    (1.8, SLAM.but(sink=3.1, lean=12), "easeOutBack"),
    (2.0, SLAM.but(sink=2.9, lean=9), "easeInOutCubic"),
    (2.4, NEUTRAL, None)], strike=1.2)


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
        preview.render(c, STRIKES.get(name), "Earthquake Stomp (#5, Hung Gar)  -  " + name, out)
        print("preview", os.path.relpath(out, ROOT))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
