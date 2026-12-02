"""Writes Sand Spout's (earth spec #11) player-animation clips the game loads.

    python build_scripts/earth/generate_sand_spout_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/sand_spout_{windup,spiral_loop,release,compaction}.json

Uses the rig maths of generate_earth_fists_clips.py (see there for the rig conventions).

Style (earth spec #11): "Deliberately not Hung Gar. Canon: because sand is sediment that travels in
flows, the sandbending style resembles air- and waterbending more than earthbending - so this clip
set is authored circular and continuous, weight high, feet light, both arms describing long
spirals." So, unlike every other earth clip: the legs stay nearly straight and close (no horse), the
body RISES onto the toes instead of sinking (a positive body offset), the feet take small, light,
alternating lifts, and both arms trace big circles (shoulder pitch and roll swinging together) a
quarter-turn apart, so the two hands chase each other round like the sand round the column; the
torso and head turn with them. Every key flows into the next (sine easings, no hard holds).
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_earth_fists_clips import NEUTRAL, OUT, ROOT, clip, pose  # noqa: E402

RISE = 0.9  # px the body is lifted onto the toes (pose(sink=-RISE))


def spiral(phase, reach=1.0, rise=RISE, height=-95.0, lean=-3.0, step=7.0, lag=math.pi / 2, nod=4.0):
    """Both arms on their big circles at `phase` (0..1), the left `lag` behind the right.
    `height`: the circles' centre pitch; `reach`: their size; `step`: the light alternating foot lift;
    `nod`: how far the head dips and lifts with the circle."""
    a = 2 * math.pi * phase
    b = a - lag
    rp = height + 55 * reach * math.sin(a)
    rr = 55 + 35 * reach * math.cos(a)
    lp = height + 55 * reach * math.sin(b)
    lr = 55 + 35 * reach * math.cos(b)
    yaw = 18 * math.sin(a)
    return pose(right_leg=(-step * max(0.0, math.sin(a)), 5), left_leg=(-step * max(0.0, -math.sin(a)), -5),
                spread=0.1, torso=(lean, yaw), head=(-6 + nod * math.cos(a), 0.8 * yaw),
                right_arm=(rp, rr), left_arm=(lp, -lr),
                right_arm_px=(0, 0, -0.4), left_arm_px=(0, 0, -0.4), sink=-rise)


def windup():
    """0.6 s: rise onto the toes as both arms sweep out and begin to circle."""
    open_ = pose(right_leg=(0, 3), left_leg=(0, -3), torso=(-2, -8), head=(-4, -6),
                 right_arm=(-30, 50), left_arm=(-20, -40), sink=-0.4)
    return clip("sand_spout_windup", 0.6, [
        (0.0, NEUTRAL, "easeInSine"),
        (0.3, open_, "easeInOutSine"),
        (0.6, spiral(0.0), None),
    ])


def ride_arm(a, side):
    """One arm on its great circle at angle `a`: pitch sweeps from behind the hip (+35) through low
    in front, forward, to straight overhead (-175) and round again; the roll opens it out wide to the
    side at the bottom of the circle and tucks it in overhead, so the hand draws a big tilted ring."""
    pitch = -70.0 + 105.0 * math.sin(a)
    roll = 38.0 + 32.0 * math.cos(a - 0.6)
    return pitch, side * roll


def ride_spiral(phase):
    """The ride's pose: feet together on the top of the column, both arms on very large circles
    half a turn apart (one sweeps overhead while the other sweeps low in front and out to the side),
    the torso and head turning and nodding with them, the body bobbing on the toes."""
    a = 2 * math.pi * phase
    rp, rr = ride_arm(a, 1.0)
    lp, lr = ride_arm(a + math.pi, -1.0)
    yaw = 20 * math.sin(a)
    bob = 0.2 * math.sin(2 * a)
    return pose(right_leg=(-2.0 * max(0.0, math.sin(a)), 4), left_leg=(-2.0 * max(0.0, -math.sin(a)), -4),
                spread=0.1, torso=(-4 + 4 * math.cos(2 * a), yaw), head=(-6 + 9 * math.cos(a), 0.8 * yaw),
                right_arm=(rp, rr), left_arm=(lp, lr),
                right_arm_px=(0, 0, -0.4), left_arm_px=(0, 0, -0.4), sink=-(RISE + bob))


def spiral_loop():
    """1.2 s loop (the ride): both arms sweep big circles half a turn apart, feet together, the torso
    turning under them; keys every other tick, the easing alternating so the sweep breathes."""
    keys = []
    steps = 12
    for i in range(steps + 1):
        t = i / steps * 1.2
        ease = None if i == steps else ("easeInOutSine" if i % 2 == 0 else "easeInOutQuad")
        keys.append((round(t, 4), ride_spiral(i / steps), ease))
    return clip("sand_spout_spiral_loop", 1.2, keys, loop=True)


def release():
    """1.0 s: the arms spiral down and in (0.2, a small dip: anticipation) then sweep up round the
    body and fling overhead as the column rises (0.4, the beat, highest on the toes) -> they open out
    to the sides and circle down (0.65) -> settle (1.0)."""
    dip = spiral(0.5, reach=0.6, rise=0.2, height=-50, lean=4, step=0)
    fling = pose(right_leg=(0, 4), left_leg=(0, -4), spread=0.1, torso=(-8, 0), head=(-18, 0), sink=-1.6,
                 right_arm=(-168, 22), left_arm=(-168, -22),
                 right_arm_px=(0, 0, 0), left_arm_px=(0, 0, 0))
    open_ = pose(right_leg=(-6, 5), left_leg=(0, -5), spread=0.1, torso=(-4, 12), head=(-8, 8), sink=-1.0,
                 right_arm=(-100, 95), left_arm=(-100, -95))
    return clip("sand_spout_release", 1.0, [
        (0.0, spiral(0.0), "easeInOutSine"),
        (0.2, dip, "easeInQuad"),
        (0.4, fling, "easeOutCirc"),
        (0.65, open_, "easeInOutSine"),
        (1.0, NEUTRAL, None),
    ])


def compaction():
    """1.0 s: both hands spiral twice round the lifted sand while the circles shrink and sink to the
    chest (0.0-0.35: the sand is wrung smaller in step) -> both hands clap together and squeeze
    (0.4-0.45) -> a straight two-handed push (0.55, the beat the stone ball leaves on) -> the arms
    flow back out into a circle (0.75) -> settle (1.0)."""
    squeeze = pose(right_leg=(0, 4), left_leg=(0, -4), spread=0.1, torso=(2, 0), head=(4, 0), sink=-0.6,
                   right_arm=(-78, -18), left_arm=(-78, 18),
                   right_arm_px=(1.0, 0, -0.6), left_arm_px=(-1.0, 0, -0.6))
    push = pose(right_leg=(-14, 4), left_leg=(10, -4), spread=0.1, torso=(6, 0), head=(0, 0), sink=-0.3,
                right_arm=(-94, -4), left_arm=(-94, 4),
                right_arm_px=(0.6, 0, -2.0), left_arm_px=(-0.6, 0, -2.0))
    keys = []
    steps = 7  # keys every 0.05 s over 0.0-0.35: two turns, the circle tightening and dropping
    for i in range(steps + 1):
        f = i / steps
        keys.append((round(0.35 * f, 4), spiral(2.0 * f, reach=1.0 - 0.6 * f, height=-95.0 + 15.0 * f, step=4.0),
                     "easeInOutSine"))
    return clip("sand_spout_compaction", 1.0, keys + [
        (0.4, squeeze, "easeInExpo"),
        (0.45, squeeze, "easeInOutSine"),
        (0.55, push, "easeOutQuart"),
        (0.75, spiral(0.75, reach=0.7), "easeInOutSine"),
        (1.0, NEUTRAL, None),
    ])


def main():
    for data in (windup(), spiral_loop(), release(), compaction()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
