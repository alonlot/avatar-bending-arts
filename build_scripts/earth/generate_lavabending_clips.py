"""Writes the Lavabending player-animation clips (earth spec #14) the game loads.

    python3 build_scripts/earth/generate_lavabending_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/lavabending_*.json

Style (LANE_RULES quality bar, ruling L-4): lavabending is earthbending that MOVES like waterbending - the
Hung Gar root (wide horse stance, weight dropped) stays, but the arms draw fluid circles and the weight
shifts side to side, never stiff. The disc is skipped like a stone: a flat upturned right palm, the left hand
spinning above it, the torso coiling to the left, then a sidearm flick across the body.

Clips (the seconds of each strike are the Java constants of the lavabending abilities):
  lavabending_windup 0.5 s        sink into the horse, right palm turns flat upward, left hand starts circling
  lavabending_charge_loop 1.2 s   loop: both hands draw slow circles low over the ground, body swaying
  lavabending_release 1.5 s       palm + two spins (0 - 0.7), coil, sidearm flick at 0.9 (STRIKE), follow-through
  lavabending_column 1.2 s        palms rise from low to above the head, body rising out of the stance, STRIKE 0.5
  lavabending_moat 1.8 s          right knee down, lean, both palms flat in the earth by 1.0 (STRIKE), hold, rise
  lavabending_cool 1.2 s          wide sweep, both palms pressed down hard at 0.6 (STRIKE), head dips, rooted

Rig conventions: see generate_earth_fists_clips.py.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_earth_fists_clips import NEUTRAL, OUT, ROOT, clip, horse, pose  # noqa: E402


def hs(roll=36, knee=-16, sink=1.6, spread=0.6, back=1.0, **kw):
    """The rooted horse with the given arms (right_arm=(pitch, roll), left_arm=(pitch, roll), *_px, torso, head...)."""
    return horse(roll=roll, knee=knee, sink=sink, spread=spread, back=back, **kw)


def circle(phase, pitch=-62, rroll=20, rad=16, px=1.0):
    """One hand's circle: (pitch, roll, z-px) around a forward-low hold, `phase` in 0..1 of the turn."""
    a = 2 * math.pi * phase
    return pitch + rad * math.sin(a), rroll + 0.8 * rad * math.cos(a), -1.0 + px * math.cos(a)


def windup():
    """0.5 s: weight sinks into the horse (0.15), the right palm turns flat upward at chest height (0.3), the
    left hand lifts above it and starts to circle (0.5)."""
    sink = hs(roll=26, knee=-11, sink=0.9, torso=(4, 0), head=(8, 0),
              right_arm=(-30, 14), left_arm=(-34, -16))
    palm = hs(roll=34, knee=-15, sink=1.5, torso=(6, -4), head=(10, 4),
              right_arm=(-66, 8), right_arm_px=(0, 0, -1.2), left_arm=(-80, -22), left_arm_px=(0, 0, -0.6))
    circ = hs(roll=36, knee=-16, sink=1.7, torso=(7, -6), head=(12, 6),
              right_arm=(-70, 6), right_arm_px=(0, 0, -1.4), left_arm=(-92, -12), left_arm_px=(0.6, 0, -1.2))
    return clip("lavabending_windup", 0.5, [
        (0.0, NEUTRAL, "easeOutCubic"),
        (0.15, sink, "easeInOutSine"),
        (0.3, palm, "easeInOutQuad"),
        (0.5, circ, None),
    ])


def charge_pose(phase, sway):
    """Both hands draw slow circles low over the ground in front (half a turn apart), the body swaying: `sway` -1..1."""
    rp, rr, rz = circle(phase, pitch=-58, rroll=22, rad=17)
    lp, lr, lz = circle(phase + 0.5, pitch=-58, rroll=22, rad=17)
    return hs(roll=38 + 1.5 * abs(sway), knee=-18, sink=2.0 + 0.5 * abs(sway), spread=0.8,
              torso=(14, 6 * sway), head=(22, -5 * sway),
              right_leg=(-18 + 3 * sway, 38 + 2 * sway), left_leg=(-18 - 3 * sway, -(38 - 2 * sway)),
              right_arm=(rp, rr), left_arm=(lp, -lr), right_arm_px=(0, 0.6, rz), left_arm_px=(0, 0.6, lz))


def charge_loop():
    """1.2 s loop: a full circle for each hand (a quarter-turn per key), the weight rocking right - left."""
    keys = [(0.0, charge_pose(0.0, 0.0), "easeInOutSine"),
            (0.3, charge_pose(0.25, 1.0), "easeInOutQuad"),
            (0.6, charge_pose(0.5, 0.0), "easeInOutSine"),
            (0.9, charge_pose(0.75, -1.0), "easeInOutQuad"),
            (1.2, charge_pose(1.0, 0.0), None)]
    return clip("lavabending_charge_loop", 1.2, keys, loop=True)


def release():
    """1.6 s: up from the charge to a flat upturned right palm at the waist (0.15), the left hand circles above it
    twice (0.15 - 0.7) as the torso winds to the left, a held coil (0.8), the sidearm flick of the right arm across
    the body at 0.9 (STRIKE), follow-through with the arm extended and the weight on the front leg (1.1), recover (1.5 s in all: the
    earth clip rule is a release of 0.8 - 1.5 s)."""
    base = dict(spread=0.8)
    palm = hs(roll=36, knee=-17, sink=2.0, torso=(6, 0), head=(14, 0), right_arm=(-48, 10),
              right_arm_px=(-0.4, 1.0, -1.0), left_arm=(-84, -14), left_arm_px=(0, 0, -1.4), **base)

    def spin(ph, lean, tw):
        a = 2 * math.pi * ph
        return hs(roll=37, knee=-17, sink=2.2, torso=(8, tw), head=(14, -tw * 0.5),
                  right_arm=(-48, 10 + 2 * math.sin(a)), right_arm_px=(-0.4, 1.0, -1.0),
                  left_arm=(-86 + 10 * math.sin(a), -(14 + 12 * math.cos(a))),
                  left_arm_px=(0.8 * math.cos(a), -0.4, -1.4 + 0.8 * math.sin(a)), **base)
    spin1 = spin(0.5, 0, -8)
    spin2 = spin(1.0, 0, -18)
    spin3 = spin(1.5, 0, -26)
    coil = hs(roll=38, knee=-18, sink=2.6, spread=0.9, torso=(8, -34), head=(10, -26),
              right_leg=(-12, 38), left_leg=(-22, -38),
              right_arm=(-42, 6), right_arm_yaw=-6, right_arm_px=(1.6, 2.0, -0.4),
              left_arm=(-78, -30), left_arm_px=(0, 0, -0.4), back=1.4)
    flick = hs(roll=34, knee=-12, sink=2.0, spread=0.9, torso=(6, 30), head=(8, 18),
               right_leg=(-26, 32), left_leg=(8, -36),
               right_arm=(-86, -4), right_arm_yaw=-62, right_arm_px=(-0.4, 0.6, -2.4),
               left_arm=(-18, -34), left_arm_px=(0, 0, 0), back=1.8)
    follow = hs(roll=34, knee=-12, sink=2.2, spread=0.9, torso=(8, 34), head=(8, 22),
                right_leg=(-26, 32), left_leg=(8, -36),
                right_arm=(-84, -2), right_arm_yaw=-70, right_arm_px=(-0.4, 0.6, -2.6),
                left_arm=(-12, -38), left_arm_px=(0, 0, 0), back=1.8)
    settle = hs(roll=34, knee=-14, sink=1.6, spread=0.7, torso=(4, 14), head=(6, 8),
                right_arm=(-40, -2), right_arm_yaw=-30, left_arm=(-16, -30))
    return clip("lavabending_release", 1.5, [
        (0.0, charge_pose(0.0, 0.0), "easeOutCubic"),
        (0.15, palm, "easeInOutSine"),
        (0.35, spin1, "easeInOutSine"),
        (0.55, spin2, "easeInOutSine"),
        (0.7, spin3, "easeInOutCubic"),
        (0.8, coil, "easeInExpo"),
        (0.9, flick, "easeOutCubic"),
        (1.1, follow, "easeInOutQuad"),
        (1.5, NEUTRAL, None),
    ])


def column():
    """1.2 s: low palms-down gather (0.1), a slow draw down and back (0.25), then both palms rise up past the
    body to above the head, the body rising out of the stance; at 0.5 (STRIKE) the head is thrown back."""
    low = hs(roll=38, knee=-18, sink=2.4, spread=0.8, torso=(14, 0), head=(20, 0),
             right_arm=(-48, 22), left_arm=(-48, -22), right_arm_px=(0, 0.8, -0.6), left_arm_px=(0, 0.8, -0.6))
    gather = hs(roll=40, knee=-19, sink=2.8, spread=0.8, torso=(18, 0), head=(24, 0),
                right_arm=(-40, 24), left_arm=(-40, -24), right_arm_px=(0, 1.0, -0.2), left_arm_px=(0, 1.0, -0.2))
    mid = hs(roll=32, knee=-12, sink=1.4, torso=(2, 0), head=(0, 0),
             right_arm=(-110, 18), left_arm=(-110, -18))
    peak = hs(roll=22, knee=-6, sink=0.4, spread=0.3, torso=(-8, 0), head=(-22, 0),
              right_arm=(-172, 12), left_arm=(-172, -12), right_arm_px=(0, -1.0, 0), left_arm_px=(0, -1.0, 0))
    hold = hs(roll=22, knee=-6, sink=0.5, spread=0.3, torso=(-9, 0), head=(-24, 0),
              right_arm=(-168, 14), left_arm=(-168, -14), right_arm_px=(0, -1.0, 0), left_arm_px=(0, -1.0, 0))
    return clip("lavabending_column", 1.2, [
        (0.0, low, "easeInOutSine"),
        (0.2, gather, "easeInExpo"),
        (0.35, mid, "easeOutCubic"),
        (0.5, peak, "easeOutSine"),
        (0.75, hold, "easeInOutCubic"),
        (1.2, NEUTRAL, None),
    ])


def moat():
    """1.8 s: drop to the right knee (0.4), lean forward (0.7), both palms pushed flat into the ground in front by
    1.0 (STRIKE), held pushed (1.3), then a slow rise (1.8)."""
    drop = pose(right_leg=(34, 8), left_leg=(-46, -14), spread=0.3, torso=(10, 0), head=(12, 0), sink=4.6, back=1.2,
                right_arm=(-44, 18), left_arm=(-44, -18), right_arm_px=(0, 0.6, -0.4), left_arm_px=(0, 0.6, -0.4))
    lean = pose(right_leg=(40, 8), left_leg=(-52, -14), spread=0.3, torso=(32, 0), head=(26, 0), sink=5.4, back=0.6,
                right_arm=(-62, 16), left_arm=(-62, -16), right_arm_px=(0, 1.0, -1.2), left_arm_px=(0, 1.0, -1.2))
    push = pose(right_leg=(46, 8), left_leg=(-58, -14), spread=0.3, torso=(52, 0), head=(36, 0), sink=6.2, back=-0.4,
                right_arm=(-18, 10), left_arm=(-18, -10), right_arm_px=(0, 2.2, -2.8), left_arm_px=(0, 2.2, -2.8))
    held = pose(right_leg=(46, 8), left_leg=(-58, -14), spread=0.3, torso=(50, 0), head=(34, 0), sink=6.1, back=-0.3,
                right_arm=(-16, 10), left_arm=(-16, -10), right_arm_px=(0, 2.4, -2.8), left_arm_px=(0, 2.4, -2.8))
    rise = hs(roll=34, knee=-14, sink=2.0, torso=(14, 0), head=(14, 0), right_arm=(-40, 14), left_arm=(-40, -14))
    return clip("lavabending_moat", 1.8, [
        (0.0, NEUTRAL, "easeOutCubic"),
        (0.4, drop, "easeInOutSine"),
        (0.7, lean, "easeInQuad"),
        (1.0, push, "easeOutSine"),
        (1.3, held, "easeInOutCubic"),
        (1.55, rise, "easeInOutSine"),
        (1.8, NEUTRAL, None),
    ])


def cool():
    """1.2 s: arms sweep wide and up (0.25), gather in (0.4), both palms press down hard and flat at 0.6 (STRIKE) with
    a sharp exhale (head dips, torso folds), held rooted, then settle."""
    wide = hs(roll=36, knee=-14, sink=1.6, torso=(-2, 0), head=(-8, 0),
              right_arm=(-30, 78), left_arm=(-30, -78), right_arm_px=(0, -0.4, 0), left_arm_px=(0, -0.4, 0))
    top = hs(roll=34, knee=-12, sink=1.2, torso=(-6, 0), head=(-14, 0),
             right_arm=(-124, 50), left_arm=(-124, -50), right_arm_px=(0, -0.8, 0), left_arm_px=(0, -0.8, 0))
    press = hs(roll=40, knee=-20, sink=3.2, spread=0.8, torso=(24, 0), head=(34, 0),
               right_arm=(-14, 14), left_arm=(-14, -14), right_arm_px=(0, 1.6, -2.0), left_arm_px=(0, 1.6, -2.0))
    held = hs(roll=40, knee=-20, sink=3.0, spread=0.8, torso=(22, 0), head=(30, 0),
              right_arm=(-12, 14), left_arm=(-12, -14), right_arm_px=(0, 1.6, -2.0), left_arm_px=(0, 1.6, -2.0))
    return clip("lavabending_cool", 1.2, [
        (0.0, NEUTRAL, "easeOutCubic"),
        (0.2, wide, "easeInOutSine"),
        (0.4, top, "easeInQuart"),
        (0.6, press, "easeOutQuad"),
        (0.85, held, "easeInOutSine"),
        (1.2, NEUTRAL, None),
    ])


def main():
    for data in (windup(), charge_loop(), release(), column(), moat(), cool()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
