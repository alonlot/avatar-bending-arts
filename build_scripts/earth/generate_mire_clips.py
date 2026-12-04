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

# The low palms-down hold: both hands reaching FORWARD and down over the ground in front, elbows
# out (arms rolled outward), well clear of the hips.
LOW_PITCH = -62
LOW_ROLL = 22
LEAN = 18
HEAD_DOWN = 30
CIRCLE = 20  # degrees: the size of the forearm circle (exaggerated to read at recorder distance)
KNEE = -20
SINK = 1.6


def churn(phase, leg=40, spread=0.8, lean=LEAN, head=HEAD_DOWN, low=LOW_PITCH, circle=CIRCLE, sink=0.0,
          bob=0.0, knee=KNEE):
    """The churn at `phase` (0..1 of one circle): each arm traces a circle of pitch, roll and a
    forward/back shoulder shift (the whole forearm turning over the ground), the left arm half a turn
    behind the right, so one hand always rises and reaches while the other sinks and draws back.
    The weight is sunk deep in the horse stance and bobs with the circle (`bob` px)."""
    a = 2 * math.pi * phase
    rp, rr, rz = low + circle * math.sin(a), LOW_ROLL + 0.8 * circle * math.cos(a), -1.2 + 1.0 * math.cos(a)
    lp, lr, lz = low - circle * math.sin(a), LOW_ROLL - 0.8 * circle * math.cos(a), -1.2 - 1.0 * math.cos(a)
    return horse(roll=leg, knee=knee, spread=spread, torso=(lean + 2 * math.sin(2 * a), 4 * math.sin(a)),
                 head=(head, -5 * math.sin(a)), sink=SINK + sink + bob * (0.5 + 0.5 * math.cos(2 * a)),
                 right_arm=(rp, rr), left_arm=(lp, -lr),
                 right_arm_px=(0, 0, rz), left_arm_px=(0, 0, lz))


def windup():
    """0.6 s: sink into the deep horse, bow over the ground, both hands reach forward and down to the
    low palms-down hold, eyes on the ground."""
    half = horse(roll=24, knee=-10, spread=0.4, torso=(8, 0), head=(16, 0), sink=0.6,
                 right_arm=(-30, 12), left_arm=(-30, -12))
    return clip("mire_windup", 0.6, [
        (0.0, NEUTRAL, "easeInSine"),
        (0.25, half, "easeOutCubic"),
        (0.6, churn(0.0), None),
    ])


def churn_loop():
    """1.0 s loop: two full alternating forearm circles; the weight bobs with them."""
    keys = []
    steps = 10
    for i in range(steps + 1):
        t = i / steps
        keys.append((t, churn((2 * t) % 1.0, bob=0.6), "easeInOutSine" if i < steps else None))
    return clip("mire_churn_loop", 1.0, keys, loop=True)


def pressed(extra=0.0, spread_arms=34):
    """Both palms pushed flat down onto the softening ground and spread, the body at its lowest."""
    return horse(roll=44, knee=-22, spread=0.9, torso=(26 + extra, 0), head=(34 + extra, 0), sink=3.0 + extra * 0.1,
                 right_arm=(-40 + extra, spread_arms), left_arm=(-40 + extra, -spread_arms),
                 right_arm_px=(0, 0.5, -1.4), left_arm_px=(0, 0.5, -1.4))


def release():
    """1.5 s: a last churn with the palms lifting (0.1, anticipation) -> both palms slam down flat and
    spread as the ground gives way (0.25, the beat) -> held down, pressing deeper (0.25-0.85: the
    follow-through the patch needs to read) -> one slow last circle and a slow rise out of the stance (1.5)."""
    lift = churn(0.25, lean=12, head=20, low=-80, circle=6, sink=-0.6)
    return clip("mire_release", 1.5, [
        (0.0, churn(0.0), "easeOutQuad"),
        (0.1, lift, "easeInExpo"),
        (0.25, pressed(), "easeOutBack"),
        (0.55, pressed(2.0, 36), "easeInOutSine"),
        (0.85, pressed(1.0, 34), "easeInOutSine"),
        (1.1, churn(0.5, circle=8, sink=0.2, low=-55), "easeInOutCubic"),
        (1.5, NEUTRAL, None),
    ])


def thick_mud():
    """1.5 s: one slow, heavy churn (0.0-0.3) -> both palms pressed flat and held down (0.45, the
    beat; the deepest sink of the family) -> the press held, trembling (0.6-0.9) -> slow recover."""
    return clip("mire_thick_mud", 1.5, [
        (0.0, churn(0.0, circle=24), "easeInOutSine"),
        (0.15, churn(0.5, circle=24, sink=0.4), "easeInOutQuad"),
        (0.3, churn(0.0, circle=10, low=-75, sink=-0.3), "easeInCubic"),
        (0.45, pressed(0.0, 18), "easeOutQuart"),
        (0.6, pressed(2.0, 20), "easeInOutSine"),
        (0.75, pressed(0.5, 18), "easeInOutSine"),
        (0.9, pressed(2.0, 20), "easeInOutSine"),
        (1.1, pressed(0.5, 18), "easeInOutCubic"),
        (1.5, NEUTRAL, None),
    ])


def mudbending():
    """1.5 s: churn (0.0) -> a deep crouch, torso folded, both hands down at the ground scooping
    under the mud (0.25) -> the two-handed lift brings the bolus up to the chest as the body rises
    (0.45) -> step into a bow stance and drive both palms forward (0.6, the beat the bolus leaves on)
    -> held push (1.05) -> slow recover."""
    crouch = horse(roll=46, knee=-26, spread=0.9, torso=(38, 0), head=(36, 0), sink=4.0,
                   right_arm=(-22, 10), left_arm=(-22, -10),
                   right_arm_px=(0.6, 0.8, -2.0), left_arm_px=(-0.6, 0.8, -2.0))
    lift = horse(roll=34, knee=-14, spread=0.7, torso=(-4, 0), head=(-4, 0), sink=1.0,
                 right_arm=(-96, 14), left_arm=(-96, -14),
                 right_arm_px=(0.8, 0, -0.6), left_arm_px=(-0.8, 0, -0.6))
    push = pose(right_leg=(-38, 14), left_leg=(28, -16), spread=0.6, back=0.6, torso=(14, 6), head=(4, 0), sink=1.2,
                right_arm=(-94, 4), left_arm=(-94, -4),
                right_arm_px=(0.4, 0, -2.4), left_arm_px=(-0.4, 0, -2.4))
    follow = pose(right_leg=(-36, 14), left_leg=(26, -16), spread=0.6, back=0.6, torso=(12, 4), head=(5, 0), sink=1.1,
                  right_arm=(-88, 6), left_arm=(-88, -6),
                  right_arm_px=(0.4, 0, -1.9), left_arm_px=(-0.4, 0, -1.9))
    return clip("mire_mudbending", 1.5, [
        (0.0, churn(0.0), "easeInOutSine"),
        (0.25, crouch, "easeInOutQuad"),
        (0.45, lift, "easeInExpo"),
        (0.6, push, "easeOutCirc"),
        (1.05, follow, "easeInOutCubic"),
        (1.5, NEUTRAL, None),
    ])


def mud_surge():
    """1.6 s (the mud surge, mudbending on a Jing-full release): sunk knee-deep in the pool, both hands
    gather low (0.0-0.25) -> both arms swing up and forward, raised above the shoulders (0.45) -> both palms
    drive forward at head height in a bow stance (0.6 s = MudSurge.PUSH_TICKS 12, the beat the mud leaves on)
    -> the push held, arms still raised, trembling (0.6-1.2) -> slow recover."""
    sunk = horse(roll=44, knee=-24, spread=0.9, torso=(30, 0), head=(26, 0), sink=4.2,
                 right_arm=(-30, 12), left_arm=(-30, -12),
                 right_arm_px=(0.6, 0.6, -1.6), left_arm_px=(-0.6, 0.6, -1.6))
    raised = horse(roll=34, knee=-16, spread=0.7, torso=(-6, 0), head=(-6, 0), sink=1.4,
                   right_arm=(-132, 12), left_arm=(-132, -12),
                   right_arm_px=(0.8, -0.4, -0.8), left_arm_px=(-0.8, -0.4, -0.8))
    push = pose(right_leg=(-38, 14), left_leg=(28, -16), spread=0.6, back=0.6, torso=(12, 6), head=(0, 0), sink=1.3,
                right_arm=(-112, 5), left_arm=(-112, -5),
                right_arm_px=(0.4, -0.4, -2.6), left_arm_px=(-0.4, -0.4, -2.6))
    hold = pose(right_leg=(-38, 14), left_leg=(28, -16), spread=0.6, back=0.6, torso=(14, 5), head=(2, 0), sink=1.5,
                right_arm=(-108, 6), left_arm=(-108, -6),
                right_arm_px=(0.4, -0.4, -2.2), left_arm_px=(-0.4, -0.4, -2.2))
    return clip("mire_mud_surge", 1.6, [
        (0.0, churn(0.0), "easeInOutSine"),
        (0.25, sunk, "easeInOutQuad"),
        (0.45, raised, "easeInExpo"),
        (0.6, push, "easeOutCirc"),
        (0.9, hold, "easeInOutSine"),
        (1.2, push, "easeInOutSine"),
        (1.6, NEUTRAL, None),
    ])


def main():
    for data in (windup(), churn_loop(), release(), thick_mud(), mudbending(), mud_surge()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
