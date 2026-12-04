#!/usr/bin/env python3
"""The pose clips of the Wind Run leap and the seated air scooter (playerAnimator JSON):

    air_leap_tuck    the body tucked and pitched forward through the leap (looping, 1.0 s)
    air_leap_land    the landing: a wide crouch, arms spread, then up to neutral (one-shot, 1.0 s)
    air_wall_kick    the wall-to-wall kick: legs thrust at the wall left behind, then tucked while crossing (looping, 0.8 s)
    air_scooter_sit  cross-legged on the ball: legs crossed forward, hands on the knees, upright back,
                     a slow breath (looping, 2.4 s)

    python3 build_scripts/air/gen_air_leap_clips.py          # writes the JSON clips

Written by hand from the pose reference, not by gen_air_clips.py (its solver plants the feet; these
poses leave the ground or sit). Units are build_scripts/anim_preview/water_rig.py's: rotations in
degrees [x, y, z]; arms and legs: x negative swings FORWARD (-90 horizontal), y positive turns toward the
player's right, z positive = right limbs outward; head x positive looks down; body x positive leans
FORWARD, about the hips; positions in px (body y positive = up). Lengths and loop flags equal
AirClips.SECONDS / AirClips.LOOPING (AirClipJsonTest checks it). Every bone is keyed at t = 0 and at
the end; the loops end where they start and the landing ends on neutral.

Rig limits (rigid limbs, no knee): a crouch is a lowered body and splayed straight legs. Wide stance:
the body drops d = 11.265 - 11.25 * cos(splay) px so the soles stay on the floor (splay 42 deg: 3.4 px).
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
CLIP_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "player_animation")

BONES = ["head", "torso", "right_arm", "left_arm", "right_leg", "left_leg", "body"]
Z3 = [0.0, 0.0, 0.0]


def pose(head=Z3, torso=Z3, ra=Z3, la=Z3, rl=Z3, ll=Z3, body=Z3, body_pos=Z3, head_pos=Z3, ra_pos=Z3, la_pos=Z3):
    return {
        ("head", "rotation"): head, ("head", "position"): head_pos,
        ("torso", "rotation"): torso,
        ("right_arm", "rotation"): ra, ("right_arm", "position"): ra_pos,
        ("left_arm", "rotation"): la, ("left_arm", "position"): la_pos,
        ("right_leg", "rotation"): rl, ("left_leg", "rotation"): ll,
        ("body", "rotation"): body, ("body", "position"): body_pos,
    }


NEUTRAL = pose()

# ---- the leap: tucked, pitched forward ------------------------------------------------------------
TUCK_A = pose(head=[-38.0, 0.0, 0.0], torso=[8.0, 0.0, 0.0],
              ra=[-62.0, 6.0, 12.0], la=[-62.0, -6.0, -12.0],
              rl=[-52.0, 0.0, 3.0], ll=[-40.0, 0.0, -3.0],
              body=[50.0, 0.0, 0.0])
TUCK_B = pose(head=[-44.0, 0.0, 0.0], torso=[10.0, 0.0, 0.0],
              ra=[-70.0, 4.0, 16.0], la=[-70.0, -4.0, -16.0],
              rl=[-60.0, 0.0, 4.0], ll=[-48.0, 0.0, -4.0],
              body=[60.0, 0.0, 0.0])

# ---- the landing: wide crouch, arms spread ---------------------------------------------------------
CROUCH = pose(head=[-12.0, 0.0, 0.0], torso=[4.0, 0.0, 0.0],
              ra=[-18.0, 0.0, 62.0], la=[-18.0, 0.0, -62.0],
              rl=[-8.0, 0.0, 40.0], ll=[-8.0, 0.0, -40.0],
              body=[16.0, 0.0, 0.0], body_pos=[0.0, -3.2, 0.0])
CROUCH_LOW = pose(head=[-14.0, 0.0, 0.0], torso=[5.0, 0.0, 0.0],
                  ra=[-8.0, 0.0, 82.0], la=[-8.0, 0.0, -82.0],
                  rl=[-8.0, 0.0, 46.0], ll=[-8.0, 0.0, -46.0],
                  body=[18.0, 0.0, 0.0], body_pos=[0.0, -4.2, 0.0])
CROUCH_HOLD = pose(head=[-8.0, 0.0, 0.0], torso=[3.0, 0.0, 0.0],
                   ra=[-6.0, 0.0, 78.0], la=[-6.0, 0.0, -78.0],
                   rl=[-6.0, 0.0, 42.0], ll=[-6.0, 0.0, -42.0],
                   body=[12.0, 0.0, 0.0], body_pos=[0.0, -3.4, 0.0])
RISE = pose(head=[-2.0, 0.0, 0.0], ra=[-4.0, 0.0, 34.0], la=[-4.0, 0.0, -34.0],
            rl=[-2.0, 0.0, 12.0], ll=[-2.0, 0.0, -12.0], body=[4.0, 0.0, 0.0], body_pos=[0.0, -1.0, 0.0])

# ---- the seat: cross-legged on the ball ----------------------------------------------------------
# Legs forward and level (pitch -86/-90), crossed at the shins (yaw toward the middle), the right one
# resting on top; hands on the knees (arms forward and down, a little outward); back upright, head level.
SIT_A = pose(head=[3.0, 0.0, 0.0], torso=[-1.0, 0.0, 0.0],
             ra=[-40.0, 3.0, 8.0], la=[-40.0, -3.0, -8.0],
             rl=[-84.0, -15.0, 0.0], ll=[-90.0, 15.0, 0.0],
             body=[-2.0, 0.0, 0.0])
SIT_B = pose(head=[5.0, 0.0, 0.0], torso=[-2.0, 0.0, 0.0],
             ra=[-41.0, 3.0, 9.0], la=[-41.0, -3.0, -9.0],
             rl=[-84.0, -15.0, 0.0], ll=[-90.0, 15.0, 0.0],
             body=[-3.0, 0.0, 0.0], body_pos=[0.0, 0.4, 0.0])

# ---- the wall kick: push off the wall behind the heels, tuck while crossing, feet first at the next wall ----
# The runner faces the wall it just left and sails away backwards: legs thrust forward (toward the wall) in the
# push-off, drawn up in the tuck, arms flung back and out, the body leaning back.
KICK_PUSH = pose(head=[-6.0, 0.0, 0.0], torso=[-6.0, 0.0, 0.0],
                 ra=[34.0, 0.0, 34.0], la=[34.0, 0.0, -34.0],
                 rl=[-72.0, 0.0, 4.0], ll=[-84.0, 0.0, -4.0],
                 body=[-26.0, 0.0, 0.0])
KICK_TUCK = pose(head=[-14.0, 0.0, 0.0], torso=[-3.0, 0.0, 0.0],
                 ra=[-18.0, 8.0, 46.0], la=[-18.0, -8.0, -46.0],
                 rl=[-96.0, 0.0, 6.0], ll=[-80.0, 0.0, -6.0],
                 body=[-12.0, 0.0, 0.0])

CLIPS = {
    "air_wall_kick": (0.8, True, [
        (0.0, KICK_PUSH, "easeOutCubic"), (0.4, KICK_TUCK, "easeInOutSine"), (0.8, KICK_PUSH, None)]),
    "air_leap_tuck": (1.0, True, [
        (0.0, TUCK_A, "easeInOutSine"), (0.5, TUCK_B, "easeInOutSine"), (1.0, TUCK_A, None)]),
    "air_leap_land": (1.0, False, [
        (0.0, CROUCH, "easeOutQuad"), (0.1, CROUCH_LOW, "easeInOutSine"), (0.4, CROUCH_HOLD, "easeInOutSine"),
        (0.7, RISE, "easeInOutSine"), (1.0, NEUTRAL, None)]),
    "air_scooter_sit": (2.4, True, [
        (0.0, SIT_A, "easeInOutSine"), (1.2, SIT_B, "easeInOutSine"), (2.4, SIT_A, None)]),
}


def key(t):
    return "%.2f" % t if abs(t * 10 - round(t * 10)) > 1e-9 else "%.1f" % t


def build(name, length, loop, keys):
    bones = {b: {} for b in BONES}
    for (bone, channel) in keys[0][1]:
        frames = {}
        for t, p, ease in keys:
            entry = {"vector": [round(v, 3) + 0.0 for v in p[(bone, channel)]]}
            if ease is not None:
                entry["easing"] = ease
            frames[key(t)] = entry
        bones[bone][channel] = frames
    return {"format_version": "1.8.0",
            "animations": {name: {"animation_length": length, "loop": loop, "bones": bones}},
            "geckolib_format_version": 2}


def main():
    for name, (length, loop, keys) in CLIPS.items():
        if loop and keys[0][1] != keys[-1][1]:
            raise SystemExit(name + ": a loop must end where it starts")
        if not loop and keys[-1][1] != NEUTRAL:
            raise SystemExit(name + ": a one-shot ends on neutral")
        with open(os.path.join(CLIP_DIR, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(build(name, length, loop, keys), f, indent=1)
            f.write("\n")
        print("wrote", name)


if __name__ == "__main__":
    main()
