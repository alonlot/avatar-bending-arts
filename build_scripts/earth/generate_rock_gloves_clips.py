"""Writes the Rock Gloves player-animation clips (Dai Li posture) the game loads.

    python3 build_scripts/earth/generate_rock_gloves_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/rock_gloves_*.json

Style (earth spec #9 row, the spec's declared exception to Hung Gar): "Dai Li posture throughout:
upright, robed, minimal, the opposite of Hung Gar's heaviness. A single flat forward push of both
palms launches the hands. Wall work is performed hanging with the spine straight and the head
level - the stillness is the intimidation." So: no horse stance, no stomp; small exact weight
shifts, a one-foot glide, arms that move once and stop. Head and both legs are keyed in every clip.

Cast clips: windup (hands drawn to the hips), release (the two-palm push; the push beat is
RockGloves.STRIKE_SECONDS = 0.45 s), rock_shoes (stone closes over the feet, then the glide),
magnetization (palms pressed flat toward the ground, the gaze lifts to the wall).
Sustained loops the client plays while earth holds the bender (ClientEarthStatuses):
wall_hang / ceiling_hang (rock shoes: hanging still from the hands, spine straight, head level),
wall_walk (magnetization: the body level out from the wall, feet on it, walking up it) and
ceiling_walk (magnetization: upside down, feet on the ceiling).

Rig conventions: see generate_earth_fists_clips.py and build_scripts/anim_preview/water_rig.py
(body rotation is the whole player about a point 0.7 block above the feet, x positive = lean
forward; body position px, y up, z positive = back).
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_earth_fists_clips as ef  # noqa: E402

OUT = ef.OUT


def dai(right_leg=(0, 0), left_leg=(0, 0), torso=(0, 0), right_arm=(0, 0), left_arm=(0, 0),
        right_arm_px=(0, 0, 0), left_arm_px=(0, 0, 0), head=(0, 0), sink=0.0,
        body_rot=None, body_pos=(0.0, 0.0, 0.0)):
    """An upright pose; body_rot (pitch, yaw, roll) turns the whole player, body_pos adds px (x left, y up, z back)."""
    p = ef.pose(right_leg=right_leg, left_leg=left_leg, torso=torso, right_arm=right_arm, left_arm=left_arm,
                right_arm_px=right_arm_px, left_arm_px=left_arm_px, head=head, sink=sink)
    base = p["body"]["position"]
    p["body"]["position"] = ef.r6([base[0] + body_pos[0], base[1] + body_pos[1], base[2] + body_pos[2]])
    p["body"]["rotation"] = ef.r6(body_rot if body_rot is not None else (0, 0, 0))
    return p


NEUTRAL = dai()
# Hands drawn back to the hips, palms up; feet together, head level, a breath of weight settled.
CHAMBER = dai(right_leg=(2, 2), left_leg=(-2, -2), torso=(-2, 0), head=(2, 0), sink=0.6,
              right_arm=(24, 9), left_arm=(24, -9), right_arm_px=(0, 0, 1.0), left_arm_px=(0, 0, 1.0))


def windup():
    """0.5 s: the hands are drawn back to the hips, palms up; nothing else moves much."""
    half = dai(right_leg=(1, 1), left_leg=(-1, -1), torso=(-1, 0), head=(1, 0), sink=0.3,
               right_arm=(12, 6), left_arm=(12, -6), right_arm_px=(0, 0, 0.5), left_arm_px=(0, 0, 0.5))
    return ef.clip("rock_gloves_windup", 0.5, [
        (0.0, NEUTRAL, "easeInOutSine"),
        (0.2, half, "easeOutCubic"),
        (0.5, CHAMBER, None),
    ])


def release():
    """1.2 s: palms rise with the stone (0.2) -> drawn in to the chest, the left foot slides a half
    step (0.35) -> ONE flat push of both palms, arms level and straight, head level (0.45 = the
    strike beat) -> the arms stay out, the fingers close (0.65-0.85) -> fold back to stillness."""
    rise = dai(right_leg=(2, 2), left_leg=(-4, -2), torso=(-2, 0), head=(0, 0), sink=0.6,
               right_arm=(-38, 6), left_arm=(-38, -6), right_arm_px=(0, 0, 0.6), left_arm_px=(0, 0, 0.6))
    draw = dai(right_leg=(6, 2), left_leg=(-12, -2), torso=(-3, 0), head=(-2, 0), sink=1.0,
               right_arm=(-70, -4), left_arm=(-70, 4), right_arm_px=(0.6, 0, 1.6), left_arm_px=(-0.6, 0, 1.6))
    push = dai(right_leg=(9, 2), left_leg=(-15, -2), torso=(4, 0), head=(0, 0), sink=1.2,
               right_arm=(-90, -7), left_arm=(-90, 7), right_arm_px=(0.8, 0, -1.8), left_arm_px=(-0.8, 0, -1.8))
    hold = dai(right_leg=(8, 2), left_leg=(-14, -2), torso=(3, 0), head=(1, 0), sink=1.1,
               right_arm=(-87, -6), left_arm=(-87, 6), right_arm_px=(0.7, 0, -1.5), left_arm_px=(-0.7, 0, -1.5))
    return ef.clip("rock_gloves_release", 1.2, [
        (0.0, CHAMBER, "easeOutQuad"),
        (0.2, rise, "easeInOutSine"),
        (0.35, draw, "easeOutExpo"),
        (0.45, push, "easeOutSine"),
        (0.65, hold, None),
        (0.85, hold, "easeInOutCubic"),
        (1.2, NEUTRAL, None),
    ])


def rock_shoes():
    """1.2 s: the stone closes over the feet - a small settle, eyes down (0.15) -> the glide: feet
    together, one trailing, weight forward, arms down and back, head level (0.35-0.9) -> upright."""
    settle = dai(right_leg=(0, 3), left_leg=(0, -3), torso=(2, 0), head=(14, 0), sink=1.2,
                 right_arm=(6, 14), left_arm=(6, -14))
    glide = dai(right_leg=(14, 2), left_leg=(-6, -2), torso=(9, 0), head=(-8, 0), sink=0.8,
                right_arm=(28, 10), left_arm=(28, -10), right_arm_px=(0, 0, 0.8), left_arm_px=(0, 0, 0.8))
    glide2 = dai(right_leg=(12, 2), left_leg=(-5, -2), torso=(8, 0), head=(-7, 0), sink=0.8,
                 right_arm=(30, 11), left_arm=(30, -11), right_arm_px=(0, 0, 0.8), left_arm_px=(0, 0, 0.8))
    return ef.clip("rock_gloves_rock_shoes", 1.2, [
        (0.0, NEUTRAL, "easeInBack"),
        (0.15, settle, "easeOutQuart"),
        (0.35, glide, "easeInOutSine"),
        (0.9, glide2, "easeInOutQuad"),
        (1.2, NEUTRAL, None),
    ])


def magnetization():
    """1.0 s: palms press flat toward the ground at the sides, head bowed (0.3) -> the gaze lifts to
    the wall, the palms open outward (0.55) -> hold -> upright."""
    press = dai(right_leg=(0, 2), left_leg=(0, -2), torso=(1, 0), head=(12, 0), sink=1.0,
                right_arm=(-14, 22), left_arm=(-14, -22))
    lift = dai(right_leg=(3, 2), left_leg=(-3, -2), torso=(-3, 0), head=(-28, 0), sink=0.4,
               right_arm=(-10, 30), left_arm=(-10, -30))
    return ef.clip("rock_gloves_magnetization", 1.0, [
        (0.0, NEUTRAL, "easeInOutCirc"),
        (0.3, press, "easeOutBack"),
        (0.55, lift, None),
        (0.8, lift, "easeInOutSine"),
        (1.0, NEUTRAL, None),
    ])


def wall_hang():
    """2.0 s loop: rock shoes on a wall - both hands up on the stone above the head, spine straight,
    legs straight together, head level; only a slow breath moves."""
    a = dai(right_leg=(2, 1), left_leg=(-2, -1), head=(0, 0),
            right_arm=(-150, 10), left_arm=(-150, -10), right_arm_px=(0, 0, -0.6), left_arm_px=(0, 0, -0.6))
    b = dai(right_leg=(3, 1), left_leg=(-3, -1), head=(1, 0), torso=(1, 0),
            right_arm=(-146, 10), left_arm=(-146, -10), right_arm_px=(0, 0, -0.6), left_arm_px=(0, 0, -0.6))
    return ef.clip("rock_gloves_wall_hang", 2.0, [
        (0.0, a, "easeInOutSine"),
        (1.0, b, "easeInOutSine"),
        (2.0, a, None),
    ], loop=True)


def ceiling_hang():
    """2.0 s loop: rock shoes under a ceiling - hanging straight down from both raised hands, the
    body let down 7 px so the hands meet the stone; the faintest pendulum in the legs, head level."""
    a = dai(right_leg=(2, 1), left_leg=(2, -1), head=(0, 0), body_pos=(0, -7.0, 0),
            right_arm=(-176, 6), left_arm=(-176, -6))
    b = dai(right_leg=(-3, 1), left_leg=(-3, -1), head=(-1, 0), torso=(-1, 0), body_pos=(0, -7.0, 0),
            right_arm=(-178, 6), left_arm=(-178, -6))
    return ef.clip("rock_gloves_ceiling_hang", 2.0, [
        (0.0, a, "easeInOutSine"),
        (1.0, b, "easeInOutSine"),
        (2.0, a, None),
    ], loop=True)


def wall_walk():
    """1.0 s loop: magnetization on a wall - the whole body turned level out from the wall (feet on
    it, head away from it), walking up it; arms swing at the sides, spine straight."""
    rot = (-90, 0, 0)
    pos = (0, 0.0, 5.0)
    a = dai(right_leg=(-22, 1), left_leg=(22, -1), right_arm=(16, 4), left_arm=(-16, -4), head=(-6, 0),
            body_rot=rot, body_pos=pos)
    b = dai(right_leg=(22, 1), left_leg=(-22, -1), right_arm=(-16, 4), left_arm=(16, -4), head=(-6, 0),
            body_rot=rot, body_pos=pos)
    return ef.clip("rock_gloves_wall_walk", 1.0, [
        (0.0, a, "easeInOutSine"),
        (0.5, b, "easeInOutSine"),
        (1.0, a, None),
    ], loop=True)


def ceiling_walk():
    """1.2 s loop: magnetization on a ceiling - upside down, feet on the stone (the body raised 6.4 px
    so the soles meet it), spine straight, a slow measured walk."""
    rot = (180, 0, 0)
    pos = (0, 6.4, 0)
    a = dai(right_leg=(-16, 1), left_leg=(16, -1), right_arm=(10, 6), left_arm=(-10, -6), head=(0, 0),
            body_rot=rot, body_pos=pos)
    b = dai(right_leg=(16, 1), left_leg=(-16, -1), right_arm=(-10, 6), left_arm=(10, -6), head=(0, 0),
            body_rot=rot, body_pos=pos)
    return ef.clip("rock_gloves_ceiling_walk", 1.2, [
        (0.0, a, "easeInOutSine"),
        (0.6, b, "easeInOutSine"),
        (1.2, a, None),
    ], loop=True)


def main():
    for data in (windup(), release(), rock_shoes(), magnetization(),
                 wall_hang(), ceiling_hang(), wall_walk(), ceiling_walk()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ef.ROOT))


if __name__ == "__main__":
    main()
