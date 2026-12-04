#!/usr/bin/env python3
"""Writes the four hit-reaction player clips (same Blockbench-style JSON as the other clips).

Times are in seconds (20 ticks = 1 s); rotations in degrees; bones: head, torso, right_arm,
left_arm, right_leg, left_leg. Right arm outward = +z, left arm outward = -z. The whole-body tilt
(lean back, lie flat) is drawn by the client pose transform, so the clips only pose the limbs.
"""
import json
import sys

OUT = sys.argv[1]
BONES = ["head", "torso", "right_arm", "left_arm", "right_leg", "left_leg"]


def clip(name, length, tracks):
    bones = {}
    for bone in BONES:
        rot = tracks.get(bone, {})
        # every bone gets a rotation track so a clip always overrides the previous pose cleanly
        frames = rot if rot else {0.0: [0, 0, 0]}
        track = {}
        for t in sorted(frames):
            key = ("%g" % t)
            track[key] = {"vector": list(frames[t]), "easing": "easeInOutSine"}
        bones[bone] = {"rotation": track}
    return {"format_version": "1.8.0",
            "animations": {name: {"animation_length": length, "loop": False, "bones": bones}}}


def write(name, length, tracks):
    with open("%s/%s.json" % (OUT, name), "w") as f:
        json.dump(clip(name, length, tracks), f, indent=1)
        f.write("\n")


# 0.9 s (18 ticks): the head snaps back, the arms fly out, then it settles.
write("react_flinch", 0.9, {
    "head": {0.0: [0, 0, 0], 0.1: [-24, 0, 6], 0.9: [0, 0, 0]},
    "torso": {0.0: [0, 0, 0], 0.1: [-12, 0, 0], 0.9: [0, 0, 0]},
    "right_arm": {0.0: [0, 0, 0], 0.1: [-30, 0, 38], 0.9: [0, 0, 0]},
    "left_arm": {0.0: [0, 0, 0], 0.1: [-30, 0, -38], 0.9: [0, 0, 0]},
    "right_leg": {0.0: [0, 0, 0], 0.1: [12, 0, 3], 0.9: [0, 0, 0]},
    "left_leg": {0.0: [0, 0, 0], 0.1: [-8, 0, -3], 0.9: [0, 0, 0]},
})

# 1.2 s: thrown through the air, arms wide and flailing, legs apart.
write("react_knockdown_fall", 1.2, {
    "head": {0.0: [0, 0, 0], 0.15: [-22, 0, 0], 1.2: [-22, 0, 0]},
    "torso": {0.0: [0, 0, 0], 0.15: [-8, 0, 0], 1.2: [-8, 0, 0]},
    "right_arm": {0.0: [0, 0, 0], 0.15: [-20, 0, 75], 0.45: [-35, 0, 58], 0.8: [-20, 0, 75], 1.2: [-30, 0, 62]},
    "left_arm": {0.0: [0, 0, 0], 0.15: [-20, 0, -75], 0.45: [-10, 0, -60], 0.8: [-30, 0, -72], 1.2: [-15, 0, -62]},
    "right_leg": {0.0: [0, 0, 0], 0.15: [-18, 0, 10], 1.2: [-18, 0, 10]},
    "left_leg": {0.0: [0, 0, 0], 0.15: [14, 0, -10], 1.2: [14, 0, -10]},
})

# 4.0 s: the slide (first 0.55 s: a curl and a twist), then lying still (the hold lasts the longest down time).
write("react_ground_roll", 4.0, {
    "head": {0.0: [-22, 0, 0], 0.3: [-10, 18, 0], 0.55: [12, 0, 0], 4.0: [12, 0, 0]},
    "torso": {0.0: [-8, 0, 0], 0.3: [0, 28, 0], 0.55: [4, 0, 0], 2.0: [6, 0, 0], 4.0: [3, 0, 0]},
    "right_arm": {0.0: [-30, 0, 62], 0.3: [-100, 0, 20], 0.55: [-150, 0, 10], 4.0: [-150, 0, 10]},
    "left_arm": {0.0: [-15, 0, -62], 0.3: [-90, 0, -25], 0.55: [-140, 0, -12], 4.0: [-140, 0, -12]},
    "right_leg": {0.0: [-18, 0, 10], 0.55: [-25, 0, 6], 4.0: [-25, 0, 6]},
    "left_leg": {0.0: [14, 0, -10], 0.55: [-38, 0, -4], 4.0: [-38, 0, -4]},
})

# 0.6 s (12 ticks, 10 used by the server get-up phase): push up off the ground and stand.
write("react_get_up", 0.6, {
    "head": {0.0: [12, 0, 0], 0.2: [24, 0, 0], 0.6: [0, 0, 0]},
    "torso": {0.0: [3, 0, 0], 0.2: [26, 0, 0], 0.6: [0, 0, 0]},
    "right_arm": {0.0: [-150, 0, 10], 0.2: [35, 0, 12], 0.6: [0, 0, 0]},
    "left_arm": {0.0: [-140, 0, -12], 0.2: [30, 0, -12], 0.6: [0, 0, 0]},
    "right_leg": {0.0: [-25, 0, 6], 0.2: [-55, 0, 4], 0.6: [0, 0, 0]},
    "left_leg": {0.0: [-38, 0, -4], 0.2: [-70, 0, -4], 0.6: [0, 0, 0]},
})
