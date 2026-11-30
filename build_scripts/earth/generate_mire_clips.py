"""Writes Mire's (earth spec #7) player-animation clips the game loads.

    python build_scripts/earth/generate_mire_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/mire_{windup,churn_loop,release,thick_mud,mudbending}.json

Uses the rig maths of generate_earth_fists_clips.py (legs hang from the hip line, the body drops by
what the spread legs lose, so the soles stay planted). See that file for the rig conventions.

Style (earth spec #7): "Palms down and low, fingers spread, wrists rolling in small alternating
circles - the one earth form with a wet, churning quality." The vanilla arm is rigid (no wrist), so
the wrist circle is drawn by the whole forearm-hand line: each arm traces a small circle of pitch
and roll around a low palms-down hold, the two arms half a circle apart, so one hand always rises
while the other sinks. Underneath it the stance stays Hung Gar: a wide, rooted horse, weight sunk,
torso bowed over the ground, head down watching it soften. Thick mud is the same churn, slower and
heavier, ending pressed flat; mudbending gathers the churn into both palms, scoops the bolus up and
drives it out with a two-handed push off a bow stance.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_earth_fists_clips import NEUTRAL, OUT, ROOT, clip, horse, pose  # noqa: E402

# The low palms-down hold: hands in front of the thighs, a little out from the body.
LOW_PITCH = -42
LOW_ROLL = 14
LEAN = 14
HEAD_DOWN = 24
CIRCLE = 9  # degrees: the size of the wrist circle


def churn(phase, leg=36, spread=0.7, lean=LEAN, head=HEAD_DOWN, low=LOW_PITCH, circle=CIRCLE, sink=0.0, bob=0.0):
    """The churn at `phase` (0..1 of one circle): right arm on the circle, left arm half a turn behind.
    The body bobs with the circle (`bob` px): heaviest when both hands pass the bottom."""
    a = 2 * math.pi * phase
    rp, rr = low + circle * math.sin(a), LOW_ROLL + 0.7 * circle * math.cos(a)
    lp, lr = low - circle * math.sin(a), LOW_ROLL - 0.7 * circle * math.cos(a)
    return horse(roll=leg, spread=spread, torso=(lean + 2 * math.sin(2 * a), 3 * math.sin(a)),
                 head=(head, -4 * math.sin(a)), sink=sink + bob * (0.5 + 0.5 * math.cos(2 * a)),
                 right_arm=(rp, rr), left_arm=(lp, -lr),
                 right_arm_px=(0, 0, -0.6), left_arm_px=(0, 0, -0.6))


def windup():
    """0.5 s: drop into the wide horse, bow over the ground, palms sink to the low hold, eyes down."""
    half = horse(roll=20, spread=0.35, torso=(6, 0), head=(12, 0),
                 right_arm=(-20, 8), left_arm=(-20, -8))
    return clip("mire_windup", 0.5, [
        (0.0, NEUTRAL, "easeInSine"),
        (0.2, half, "easeOutCubic"),
        (0.5, churn(0.0), None),
    ])


def churn_loop():
    """1.0 s loop: two full alternating wrist circles; the weight bobs with them."""
    keys = []
    steps = 10
    for i in range(steps + 1):
        t = i / steps
        keys.append((t, churn((2 * t) % 1.0, bob=0.5), "easeInOutSine" if i < steps else None))
    return clip("mire_churn_loop", 1.0, keys, loop=True)


def release():
    """1.0 s: a last churn (0.1, the palms lift - anticipation) -> both palms slam down flat and spread
    as the ground gives way (0.25, the beat; the body sinks) -> the hands keep rolling low while it
    softens (0.4-0.6) -> rise out of the stance (1.0)."""
    lift = churn(0.25, lean=10, head=18, low=-58, circle=4)
    press = horse(roll=40, spread=0.8, torso=(22, 0), head=(30, 0), sink=1.2,
                  right_arm=(-24, 30), left_arm=(-24, -30),
                  right_arm_px=(0, 0.4, -0.8), left_arm_px=(0, 0.4, -0.8))
    return clip("mire_release", 1.0, [
        (0.0, churn(0.0), "easeOutQuad"),
        (0.1, lift, "easeInExpo"),
        (0.25, press, "easeOutBack"),
        (0.4, churn(0.5, leg=39, lean=19, head=28, low=-30, sink=0.8), "easeInOutSine"),
        (0.6, churn(0.0, leg=38, lean=17, head=26, low=-34, sink=0.5), "easeInOutCubic"),
        (1.0, NEUTRAL, None),
    ])


def thick_mud():
    """1.0 s: one slow, heavy churn (0.0-0.3) -> both palms pressed flat and held down (0.45, the
    beat; the deepest sink of the family) -> the press is held, trembling once (0.6) -> recover."""
    flat = horse(roll=42, spread=0.85, torso=(24, 0), head=(32, 0), sink=1.6,
                 right_arm=(-18, 12), left_arm=(-18, -12),
                 right_arm_px=(0, 0.6, -0.6), left_arm_px=(0, 0.6, -0.6))
    flat2 = horse(roll=42, spread=0.85, torso=(25, 0), head=(33, 0), sink=1.8,
                  right_arm=(-16, 13), left_arm=(-16, -13),
                  right_arm_px=(0, 0.7, -0.6), left_arm_px=(0, 0.7, -0.6))
    return clip("mire_thick_mud", 1.0, [
        (0.0, churn(0.0, circle=12), "easeInOutSine"),
        (0.15, churn(0.5, circle=12, sink=0.4), "easeInOutQuad"),
        (0.3, churn(0.0, circle=6, low=-52, sink=0.2), "easeInCubic"),
        (0.45, flat, "easeOutQuart"),
        (0.6, flat2, "easeInOutSine"),
        (0.75, flat, "easeInOutCubic"),
        (1.0, NEUTRAL, None),
    ])


def mudbending():
    """1.1 s: churn low (0.0-0.15) -> both palms scoop the bolus up to the chest, weight rising off
    the back leg (0.35) -> step into a bow stance and drive both palms forward (0.5, the beat the bolus
    leaves on) -> follow-through hold (0.7) -> recover."""
    gather = churn(0.5, circle=11, sink=0.6)
    scoop = pose(right_leg=(-12, 20), left_leg=(14, -24), spread=0.6, torso=(-6, -10), head=(-6, -6),
                 right_arm=(-88, 16), left_arm=(-88, -16),
                 right_arm_px=(0.8, 0, -0.4), left_arm_px=(-0.8, 0, -0.4), sink=0.3)
    push = pose(right_leg=(-34, 14), left_leg=(26, -16), spread=0.6, torso=(12, 6), head=(2, 0), sink=0.8,
                right_arm=(-96, 4), left_arm=(-96, -4),
                right_arm_px=(0.4, 0, -2.2), left_arm_px=(-0.4, 0, -2.2))
    follow = pose(right_leg=(-32, 14), left_leg=(24, -16), spread=0.6, torso=(10, 4), head=(3, 0), sink=0.7,
                  right_arm=(-90, 6), left_arm=(-90, -6),
                  right_arm_px=(0.4, 0, -1.7), left_arm_px=(-0.4, 0, -1.7))
    return clip("mire_mudbending", 1.1, [
        (0.0, churn(0.0), "easeInOutSine"),
        (0.15, gather, "easeInQuad"),
        (0.35, scoop, "easeInExpo"),
        (0.5, push, "easeOutCirc"),
        (0.7, follow, "easeInOutCubic"),
        (1.1, NEUTRAL, None),
    ])


def main():
    for data in (windup(), churn_loop(), release(), thick_mud(), mudbending()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
