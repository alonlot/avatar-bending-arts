"""Writes the five Earth Gauntlet player-animation clips (Hung Gar, earth spec #4) the game loads.

    python build_scripts/earth/generate_earth_gauntlet_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/earth_gauntlet_{windup,charge_loop,release,etching,writing}.json

Same rig, conventions and connected-figure maths as generate_earth_fists_clips.py (pose/horse/clip imported
from it): splayed, forward-angled legs on the knee-less rig, the body dropped by what the legs lose, head keyed.

Style (earth spec #4 animation reference; pose reference 3.2 "tiger claw"):
  * windup      - the gauntlet forms as a tiger-claw grab pulled in to the ribs while the stance sinks into
                  a deep, wide horse stance (feet wide, knees out, hips low), torso square.
  * charge_loop - both gauntlets: both fists chambered at the ribs, forearms tense, the stance sinking and
                  tightening (hold).
  * release     - a short, hard, close-range straight with the elbow dropped (full extension at 0.25 s, the
                  server's strike beat), the other fist snapped back to the hip, follow-through, recover.
  * etching (R) - "a still, upright pose, wrist loose, two fingers tracing in the air over the ground":
                  head down, the right arm points at the ground and sweeps across in three strokes, a small
                  flick as the mark bites in.
  * writing (shift) - the same tracing pose, two longer back-and-forth lines (the letters), then both palms
                  lift to raise the pebbles.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_earth_fists_clips import NEUTRAL, OUT, ROOT, clip, horse  # noqa: E402


def deep(depth=1.0, **kw):
    """Sei ping ma, deep: feet wide, knees pushed well out, hips low (depth scales the sink into it)."""
    return horse(roll=54 + 4 * (depth - 1), knee=-25, spread=1.6, back=1.6, **kw)


def upright(**kw):
    """The etching stance: nearly upright, knees soft, feet a little apart."""
    return horse(roll=12, knee=-8, spread=0.2, back=0.3, **kw)


def windup():
    """0.5 s: the right hand reaches forward as a tiger claw (0.2), then rips back to the ribs while the stance
    sinks into the deep horse, the torso square."""
    reach = deep(torso=(6, 0), head=(8, 0), sink=1.4,
                 right_arm=(-72, 6), left_arm=(-40, -10), right_arm_px=(0, 0, -1.0), left_arm_px=(0, 0, -0.4))
    ribs = deep(torso=(5, 0), head=(8, 0), sink=2.0,
                right_arm=(16, 14), left_arm=(16, -14), right_arm_px=(0, 0, 1.4), left_arm_px=(0, 0, 1.4))
    return clip("earth_gauntlet_windup", 0.5, [
        (0.0, NEUTRAL, "easeOutQuad"),
        (0.2, reach, "easeInExpo"),
        (0.5, ribs, None),
    ])


def charge_loop():
    """1.0 s loop: both fists chambered at the ribs, forearms tense, head up; the deep horse squeezes lower,
    trembles, eases."""
    def chamber(pitch, sink, roll=56, knee=-26):
        return horse(roll=roll, knee=knee, spread=1.7, back=1.7, torso=(4, 0), head=(6, 0), sink=sink,
                     right_arm=(pitch, 16), left_arm=(pitch, -16), right_arm_px=(0, 0, 1.3), left_arm_px=(0, 0, 1.3))
    easy = chamber(14, 2.0)
    tense = chamber(18, 2.8, roll=58, knee=-27)
    tremor = chamber(19, 2.9, roll=58.5, knee=-27.5)
    return clip("earth_gauntlet_charge_loop", 1.0, [
        (0.0, easy, "easeInQuart"),
        (0.45, tense, None),
        (0.5, tremor, None),
        (0.55, tense, "easeInOutSine"),
        (1.0, easy, None),
    ], loop=True)


def release():
    """0.8 s: chambered in the deep horse -> a short straight driven from the hips, the elbow dropped, shoulders
    square, the other fist to the hip (0.25) -> impact hold -> follow-through -> recover. The legs never move."""
    cocked = deep(torso=(5, 0), head=(6, 0), sink=2.0,
                  right_arm=(16, 14), left_arm=(16, -14), right_arm_px=(0, 0, 1.4), left_arm_px=(0, 0, 1.4))
    strike = deep(depth=1.1, torso=(8, 10), head=(2, 0), sink=2.6,
                  right_arm=(-84, 0), left_arm=(30, -14), right_arm_px=(0.4, 0.8, -2.0), left_arm_px=(0, 0, 1.2))
    impact = deep(depth=1.1, torso=(9, 11), head=(3, 0), sink=2.8,
                  right_arm=(-82, 0), left_arm=(30, -14), right_arm_px=(0.4, 0.9, -1.8), left_arm_px=(0, 0, 1.2))
    follow = deep(torso=(7, 5), head=(5, 0), sink=2.2,
                  right_arm=(-70, 4), left_arm=(24, -12), right_arm_px=(0.2, 0.6, -1.0), left_arm_px=(0, 0, 1.0))
    return clip("earth_gauntlet_release", 0.8, [
        (0.0, cocked, "easeInExpo"),
        (0.25, strike, "easeOutBounce"),
        (0.35, impact, None),
        (0.5, follow, "easeInOutCubic"),
        (0.8, NEUTRAL, None),
    ])


def tracing(yaw, pitch=-42, head=(28, 0), lift=False, straight=False):
    if lift:
        return upright(torso=(2, 0), head=(12, 0), sink=1.3,
                       right_arm=(-72, 12), left_arm=(-64, -12), right_arm_px=(0, -0.4, -0.6), left_arm_px=(0, -0.4, -0.6))
    if not straight:
        return upright(torso=(6, 0), head=(head[0], head[1]), sink=1.3,
                       right_arm=(pitch, 4), left_arm=(8, -6), right_arm_yaw=yaw)
    # upright: torso straight, head only slightly down; the right arm hangs nearly straight down with two
    # fingers pointing at the ground, the wrist sweeping side to side (yaw); never a bow forward
    return upright(torso=(0, 0), head=(head[0], head[1]), sink=1.7,
                   right_arm=(pitch, 5), left_arm=(4, -6), right_arm_yaw=yaw)


def etching():
    """1.2 s: upright (torso straight), two fingers point at the ground and trace three strokes across it (0.25 - 0.75),
    a small flick as the mark bites in (0.9), recover."""
    return clip("earth_gauntlet_etching", 1.2, [
        (0.0, NEUTRAL, "easeInOutSine"),
        (0.25, tracing(-26, pitch=-16, head=(7, -6), straight=True), "easeInOutSine"),
        (0.5, tracing(0, pitch=-20, head=(8, 0), straight=True), "easeInOutSine"),
        (0.75, tracing(26, pitch=-16, head=(7, 6), straight=True), "easeOutQuad"),
        (0.9, tracing(20, pitch=-24, head=(8, 4), straight=True), "easeInOutCubic"),
        (1.2, NEUTRAL, None),
    ])


def writing():
    """1.4 s: two long tracing lines across the body (the letters, 0.2 - 0.85), then both palms lift (1.05) to
    raise the pebbles, recover."""
    return clip("earth_gauntlet_writing", 1.4, [
        (0.0, NEUTRAL, "easeInOutSine"),
        (0.2, tracing(-32, pitch=-54, head=(22, -12)), "easeInOutSine"),
        (0.45, tracing(28, pitch=-54, head=(22, 10)), "easeInOutQuad"),
        (0.65, tracing(-26, pitch=-46, head=(24, -10)), "easeInOutSine"),
        (0.85, tracing(28, pitch=-46, head=(24, 10)), "easeOutCubic"),
        (1.05, tracing(0, lift=True), "easeInOutCubic"),
        (1.4, NEUTRAL, None),
    ])


def main():
    for data in (windup(), charge_loop(), release(), etching(), writing()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
