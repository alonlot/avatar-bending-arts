#!/usr/bin/env python3
"""Fight feel 2.5: playerAnimator clips of the Avatar State's big moves (water carry, stone pin, air dome).

    python3 build_scripts/air/gen_avatar_move_clips.py

Writes avatar_move_<element>_windup / _hold for the caster and avatar_move_carried / _pressed for the target into
assets/avatarbending/player_animation. Units are the library's JSON units (rotations in degrees, positions in pixels).
Arm signs: right_arm x negative = raised forward, z positive = out to the side (the left arm mirrors z).
Windup lengths are the move's windup ticks (AvatarBigMoves: water 25 t, earth 30 t, air 40 t) at 20 t/s; holds loop.
Every bone is keyed at every time so a clip never leaves a limb to the previous clip's pose.
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
CLIP_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "player_animation")

BONES = ["head", "torso", "right_arm", "left_arm", "right_leg", "left_leg", "body"]
Z = [0.0, 0.0, 0.0]


def pose(**kw):
    """A pose: rotation per bone, and optionally 'pos_<bone>' offsets in pixels."""
    return kw


def write(name, length, loop, keys):
    """keys: list of (seconds, pose dict). Bones a pose does not name are neutral."""
    bones = {}
    for b in BONES:
        rot, pos = {}, {}
        for t, p in keys:
            k = ("%g" % t)
            rot[k] = {"vector": list(p.get(b, Z)), "easing": "easeInOutSine"}
            pos[k] = {"vector": list(p.get("pos_" + b, Z)), "easing": "easeInOutSine"}
        bones[b] = {"rotation": rot, "position": pos}
    doc = {"format_version": "1.8.0", "animations": {name: {"animation_length": length, "loop": loop, "bones": bones}}}
    with open(os.path.join(CLIP_DIR, name + ".json"), "w") as f:
        json.dump(doc, f, indent=1)
    print("wrote", name, length, "loop" if loop else "")


def mirror_arms(right, left_extra=None):
    return right


NEUTRAL = pose()

# ---- water carry: one arm sweep (windup 25 t = 1.25 s), then the arm held out ahead -------------------------------
write("avatar_move_water_windup", 1.25, False, [
    (0.0, NEUTRAL),
    (0.4, pose(right_arm=[-15, 10, 78], left_arm=[-50, 30, -10], torso=[0, 24, 0], head=[0, 10, 0],
               right_leg=[0, 0, 6], left_leg=[0, 0, -6], pos_body=[0, -1, 0])),
    (0.85, pose(right_arm=[-84, -12, 14], left_arm=[-58, 34, -8], torso=[4, -10, 0], head=[0, -8, 0],
                right_leg=[0, 0, 8], left_leg=[0, 0, -8], pos_body=[0, -1.5, 0])),
    (1.25, pose(right_arm=[-90, -6, 10], left_arm=[-60, 36, -8], torso=[4, -8, 0], head=[0, -6, 0],
                right_leg=[0, 0, 8], left_leg=[0, 0, -8], pos_body=[0, -1.5, 0])),
])
water_a = pose(right_arm=[-90, -6, 10], left_arm=[-60, 36, -8], torso=[4, -8, 0], head=[0, -6, 0],
               right_leg=[0, 0, 8], left_leg=[0, 0, -8], pos_body=[0, -1.5, 0])
water_b = pose(right_arm=[-84, -4, 14], left_arm=[-54, 32, -10], torso=[6, -6, 0], head=[2, -5, 0],
               right_leg=[0, 0, 8], left_leg=[0, 0, -8], pos_body=[0, -1.8, 0])
write("avatar_move_water_hold", 1.2, True, [(0.0, water_a), (0.6, water_b), (1.2, water_a)])

# ---- stone pin: both rocks drawn up from the ground, arms out to the sides (windup 30 t = 1.5 s) ----------------------
write("avatar_move_earth_windup", 1.5, False, [
    (0.0, NEUTRAL),
    (0.5, pose(right_arm=[18, 0, 14], left_arm=[18, 0, -14], torso=[10, 0, 0], head=[8, 0, 0],
               right_leg=[0, 0, 8], left_leg=[0, 0, -8], pos_body=[0, -3, 0])),
    (1.0, pose(right_arm=[-28, 0, 72], left_arm=[-28, 0, -72], torso=[2, 0, 0], head=[0, 0, 0],
               right_leg=[0, 0, 9], left_leg=[0, 0, -9], pos_body=[0, -2, 0])),
    (1.5, pose(right_arm=[-8, 0, 88], left_arm=[-8, 0, -88], torso=[0, 0, 0], head=[-4, 0, 0],
               right_leg=[0, 0, 10], left_leg=[0, 0, -10], pos_body=[0, -2, 0])),
])
earth_a = pose(right_arm=[-8, 0, 88], left_arm=[-8, 0, -88], torso=[0, 0, 0], head=[-4, 0, 0],
               right_leg=[0, 0, 10], left_leg=[0, 0, -10], pos_body=[0, -2, 0])
earth_b = pose(right_arm=[0, 0, 78], left_arm=[0, 0, -78], torso=[6, 0, 0], head=[4, 0, 0],
               right_leg=[0, 0, 10], left_leg=[0, 0, -10], pos_body=[0, -2.8, 0])
write("avatar_move_earth_hold", 1.0, True, [(0.0, earth_a), (0.5, earth_b), (1.0, earth_a)])

# ---- air dome: arms rise overhead (windup 40 t = 2.0 s), then both are pressed down and forward -----------------------
write("avatar_move_air_windup", 2.0, False, [
    (0.0, NEUTRAL),
    (0.8, pose(right_arm=[-30, 0, 44], left_arm=[-30, 0, -44], torso=[-4, 0, 0], head=[-6, 0, 0],
               right_leg=[0, 0, 5], left_leg=[0, 0, -5])),
    (1.6, pose(right_arm=[-165, 0, 16], left_arm=[-165, 0, -16], torso=[-8, 0, 0], head=[-14, 0, 0],
               right_leg=[0, 0, 7], left_leg=[0, 0, -7], pos_body=[0, 0.5, 0])),
    (2.0, pose(right_arm=[-170, 0, 12], left_arm=[-170, 0, -12], torso=[-10, 0, 0], head=[-16, 0, 0],
               right_leg=[0, 0, 7], left_leg=[0, 0, -7], pos_body=[0, 0.5, 0])),
])
air_a = pose(right_arm=[-52, 0, 14], left_arm=[-52, 0, -14], torso=[14, 0, 0], head=[8, 0, 0],
             right_leg=[0, 0, 7], left_leg=[0, 0, -7], pos_body=[0, -1.5, 0])
air_b = pose(right_arm=[-60, 0, 12], left_arm=[-60, 0, -12], torso=[16, 0, 0], head=[8, 0, 0],
             right_leg=[0, 0, 7], left_leg=[0, 0, -7], pos_body=[0, -1.8, 0])
write("avatar_move_air_hold", 1.0, True, [(0.0, air_a), (0.5, air_b), (1.0, air_a)])

# ---- the target ------------------------------------------------------------------------------------------------------
# Carried: lifted by the stream, arms up and flailing, legs hanging, leaning back.
car_a = pose(right_arm=[-138, 0, 34], left_arm=[-120, 0, -30], torso=[-8, 0, 0], head=[-10, 0, 0],
             right_leg=[12, 0, 4], left_leg=[-8, 0, -4], pos_body=[0, 0, 0])
car_b = pose(right_arm=[-120, 0, 30], left_arm=[-140, 0, -36], torso=[-10, 0, 0], head=[-8, 0, 0],
             right_leg=[-8, 0, 4], left_leg=[12, 0, -4], pos_body=[0, 0, 0])
write("avatar_move_carried", 1.0, True, [(0.0, car_a), (0.5, car_b), (1.0, car_a)])
# Pressed: crouched flat to the ground, head down, arms struggling against the weight.
pre_a = pose(right_arm=[-20, 0, 40], left_arm=[10, 0, -30], torso=[26, 0, 0], head=[16, 0, 0],
             right_leg=[0, 0, 10], left_leg=[0, 0, -10], pos_body=[0, -3.5, 0])
pre_b = pose(right_arm=[10, 0, 30], left_arm=[-20, 0, -42], torso=[28, 0, 0], head=[14, 0, 0],
             right_leg=[0, 0, 10], left_leg=[0, 0, -10], pos_body=[0, -3.8, 0])
write("avatar_move_pressed", 0.8, True, [(0.0, pre_a), (0.4, pre_b), (0.8, pre_a)])
