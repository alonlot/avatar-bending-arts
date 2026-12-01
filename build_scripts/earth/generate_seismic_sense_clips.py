"""Writes the Seismic Sense player-animation clips (stillness) the game loads.

    python3 build_scripts/earth/generate_seismic_sense_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/seismic_sense_*.json

Style (earth spec #12 row): the sense itself is still - arms hanging, feet flat, only the breathing
moves (windup and still loop). But the CAST is Hung Gar: a rooted stomp the viewer can read. The
release is a 1.4 s stomp (knee lifts, weight drops into a horse stance at TAP_SECONDS = 0.5 s,
follow-through, settle); truth_seeing plants the bare foot forward at 0.4 s and holds 4 s with the palm
toward the ground (the heartbeat is read while the stance is held); cavity_probe is the heavy
stomp: a high knee lift, the horse-stance landing at 0.6 s, the head tipped down to listen. The
overlay is revealed on each landing (SeismicOverlayStyle.REVEAL_*_TICKS). Head and legs are keyed in
every clip.

Cast clips: windup (settle into the stance), release, truth_seeing, cavity_probe. Sustained loop
the client holds while the sense is on and the bender stands still (ClientEarthStatuses): still
(3.0 s, one slow breath: chest lifts, shoulders open a hair).

Rig conventions: see generate_earth_fists_clips.py (arm/leg pitch negative = forward/up; head
pitch positive = chin down; body position (-x, y, z) px, +y up).
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_earth_fists_clips as ef  # noqa: E402

OUT = ef.OUT

KNEE = -4.0      # legs angled a hair forward: soft knees on a knee-less rig
SOFT = 0.7       # px the body settles for the soft knees


def still(right_leg=(KNEE, 1.5), left_leg=(KNEE, -1.5), torso=(0, 0), right_arm=(2, 3), left_arm=(2, -3),
          right_arm_px=(0, 0, 0), left_arm_px=(0, 0, 0), head=(0, 0), sink=SOFT, sway=0.0, right_arm_yaw=0.0):
    """The stance: feet flat and parallel under the hips, knees soft, arms hanging, head level.
    sway shifts the whole body sideways in px (+ = toward the bender's left)."""
    p = ef.pose(right_leg=right_leg, left_leg=left_leg, torso=torso, right_arm=right_arm, left_arm=left_arm,
                right_arm_px=right_arm_px, left_arm_px=left_arm_px, head=head, sink=sink, back=0.2,
                right_arm_yaw=right_arm_yaw)
    if sway:
        base = p["body"]["position"]
        p["body"]["position"] = ef.r6([base[0] - sway, base[1], base[2]])
    return p


NEUTRAL = ef.NEUTRAL
STILL = still()
# One breath in: the chest lifts (torso back a hair), the shoulders open, the body rises a fraction.
INHALE = still(torso=(-1.5, 0), right_arm=(1, 4.5), left_arm=(1, -4.5), sink=SOFT - 0.35,
               right_arm_px=(0, -0.15, 0), left_arm_px=(0, -0.15, 0))


def windup():
    """0.5 s: the bender stops: arms fall to hang, feet square under the hips, knees soften."""
    half = still(right_leg=(-2, 1), left_leg=(-2, -1), right_arm=(4, 5), left_arm=(4, -5), sink=0.35)
    return ef.clip("seismic_sense_windup", 0.5, [
        (0.0, NEUTRAL, "easeOutSine"),
        (0.25, half, "easeInOutQuad"),
        (0.5, STILL, None),
    ])


def release():
    """1.4 s: weight onto the left foot (0.15) -> the right knee lifts high, arms out for balance, chin
    up (0.35, anticipation) -> the foot drops into a wide horse stance, the body sinks, arms sweep down,
    head dips (0.5 = the stomp) -> the weight keeps sinking (0.65, follow-through) -> rises (1.0) -> still."""
    shift = still(sway=0.6, left_leg=(KNEE + 1, -1.5), right_arm=(-4, 8), left_arm=(-4, -8))
    lift = ef.pose(right_leg=(-62, 4), left_leg=(-6, -3), torso=(-4, 0), head=(-8, 0), sink=0.4, back=0.4,
                   right_arm=(-18, 16), left_arm=(-10, -16))
    stomp = ef.horse(roll=36, knee=-16, spread=0.7, sink=3.0, torso=(5, 0), head=(14, 0),
                     right_arm=(18, 22), left_arm=(18, -22))
    follow = ef.horse(roll=38, knee=-18, spread=0.8, sink=3.5, torso=(6, 0), head=(16, 0),
                      right_arm=(24, 26), left_arm=(24, -26))
    rise = ef.horse(roll=24, knee=-9, spread=0.4, sink=1.4, torso=(2, 0), head=(6, 0),
                    right_arm=(8, 12), left_arm=(8, -12))
    return ef.clip("seismic_sense_release", 1.4, [
        (0.0, STILL, "easeInOutSine"),
        (0.15, shift, "easeOutCubic"),
        (0.35, lift, "easeInQuart"),
        (0.5, stomp, "easeOutQuad"),
        (0.65, follow, "easeInOutSine"),
        (1.0, rise, "easeInOutCubic"),
        (1.4, STILL, None),
    ])


def still_loop():
    """3.0 s loop: one slow breath; nothing else moves (head and legs keyed, held)."""
    return ef.clip("seismic_sense_still", 3.0, [
        (0.0, STILL, "easeInOutSine"),
        (1.3, INHALE, "easeInOutSine"),
        (3.0, STILL, None),
    ], loop=True)


def truth_seeing():
    """4.0 s: the weight shifts and the right foot lifts (0.2) -> the bare foot plants forward and the
    weight drops (0.4 = the foot lands), the palm turned toward the ground; held with the slow breath
    through the whole read (to 3.5) -> recover to stillness."""
    shift = still(sway=0.5, right_leg=(-30, 3), left_leg=(KNEE, -2), sink=SOFT - 0.2)
    plant = ef.pose(right_leg=(-16, 4), left_leg=(-6, -4), spread=0.3, torso=(10, 0), head=(16, 0),
                    right_arm=(-48, -4), left_arm=(6, -10), right_arm_px=(0, 0, -0.6), sink=1.6, back=0.8)
    drop = ef.pose(right_leg=(-16, 4), left_leg=(-6, -4), spread=0.3, torso=(11, 0), head=(18, 0),
                   right_arm=(-52, -4), left_arm=(6, -10), right_arm_px=(0, 0, -0.6), sink=2.1, back=0.8)
    breathe = ef.pose(right_leg=(-16, 4), left_leg=(-6, -4), spread=0.3, torso=(8, 0), head=(16, 0),
                      right_arm=(-50, -4), left_arm=(6, -10), right_arm_px=(0, 0, -0.6), sink=1.8, back=0.8)
    return ef.clip("seismic_sense_truth_seeing", 4.0, [
        (0.0, STILL, "easeInOutCubic"),
        (0.2, shift, "easeInQuad"),
        (0.4, plant, "easeOutQuad"),
        (0.6, drop, "easeInOutSine"),
        (1.5, breathe, "easeInOutSine"),
        (2.5, drop, "easeInOutSine"),
        (3.5, breathe, "easeInOutCubic"),
        (4.0, STILL, None),
    ])


def cavity_probe():
    """1.8 s: horse-stance gather, arms opening (0.2) -> the knee lifts high (0.45) -> the foot lands HARD,
    the body sinks, arms slam down (0.6 = the stomp) -> head tips down to listen (1.0, 1.4) -> still."""
    gather = ef.horse(roll=24, knee=-8, spread=0.3, sink=0.8, torso=(0, 0), head=(0, 0),
                      right_arm=(-6, 20), left_arm=(-6, -20))
    lift = ef.pose(right_leg=(-75, 6), left_leg=(-8, -4), torso=(-6, 0), head=(-4, 0), sink=0.6, back=0.4,
                   right_arm=(-30, 28), left_arm=(-30, -28))
    stomp = ef.horse(roll=40, knee=-20, spread=0.9, sink=4.0, torso=(8, 0), head=(18, 0),
                     right_arm=(22, 26), left_arm=(22, -26))
    listen = ef.horse(roll=38, knee=-18, spread=0.8, sink=3.6, torso=(9, 0), head=(24, 0),
                      right_arm=(14, 22), left_arm=(14, -22))
    listen2 = ef.horse(roll=36, knee=-16, spread=0.7, sink=3.2, torso=(7, 0), head=(20, 0),
                       right_arm=(10, 18), left_arm=(10, -18))
    return ef.clip("seismic_sense_cavity_probe", 1.8, [
        (0.0, STILL, "easeInOutQuad"),
        (0.2, gather, "easeOutSine"),
        (0.45, lift, "easeInExpo"),
        (0.6, stomp, "easeOutQuad"),
        (1.0, listen, "easeInOutSine"),
        (1.4, listen2, "easeInOutSine"),
        (1.8, STILL, None),
    ])


def main():
    for data in (windup(), release(), still_loop(), truth_seeing(), cavity_probe()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ef.ROOT))


if __name__ == "__main__":
    main()
