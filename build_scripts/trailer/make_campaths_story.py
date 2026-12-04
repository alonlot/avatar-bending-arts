#!/usr/bin/env python3
"""Writes campaths_story.json: cameras of the story scenes (StoryScenes.java) from town-template coordinates.

Keyframes are (t seconds after release, eye xyz, look xyz, fov) in the walled-town template's own coordinates
(x east, y up, z south; the street is y 0, standing height y 1). Each scene's player stands at ANCHOR facing north
(yaw 180), so the recorder's frame is right = x - ax, up = y - 1, forward = az - z.
"""
import json, pathlib

# the player stands where no NPC walks (a civilian pushing the player moves the camera frame of the next take)
ANCHOR = {name: (45.5, 31.5) for name in (
    "story_dawn", "story_raid", "story_defend_earth", "story_defend_water", "story_defend_air")}
ANCHOR["story_avatar"] = (54.5, 28.5)

SHOTS = {
    "story_dawn": [
        (-1.0, (45.5, 12.5, 28.5), (53, 1.5, 24), 56),
        (6.0, (48.0, 11.5, 29.0), (54, 1.5, 24), 54),
    ],
    "story_raid": [
        (-1.0, (54.5, 1.5, 32.5), (52.5, 3.2, 20), 66),
        (1.5, (54.5, 1.5, 32.5), (52.5, 3.5, 24), 62),
        (3.0, (54.5, 1.6, 32.5), (53, 3.5, 26), 60),
        (3.6, (54.5, 1.7, 32.5), (53, 3.5, 26), 60),
        (5.4, (46.0, 9.5, 25.5), (61, 7.0, 36), 60),
        (6.6, (46.5, 10.0, 26.0), (61, 6.0, 37), 58),
    ],
    "story_defend_earth": [
        (-1.0, (55.5, 1.3, 32.8), (53.5, 2.4, 22), 58),
        (3.0, (54.8, 1.4, 31.5), (53.5, 2.8, 23), 54),
    ],
    "story_defend_water": [
        (-1.0, (58.0, 1.9, 29.2), (53.2, 2.0, 26.3), 56),
        (3.0, (57.5, 1.9, 28.8), (53.2, 2.0, 26.3), 52),
    ],
    "story_defend_air": [
        (-1.0, (58.0, 1.9, 29.2), (53.2, 2.0, 26.3), 56),
        (3.0, (57.5, 1.9, 28.8), (53.2, 2.0, 26.3), 52),
    ],
    "story_avatar": [
        (-1.0, (55.3, 1.8, 25.3), (54.5, 1.7, 28.5), 42),
        (1.0, (55.0, 1.4, 26.3), (54.5, 2.1, 28.5), 38),
        (2.1, (61.0, 2.2, 27.0), (54.0, 2.2, 26.5), 58),
        (6.0, (61.5, 3.0, 27.5), (54.0, 2.6, 26.0), 56),
    ],
}


def conv(scene, p):
    ax, az = ANCHOR[scene]
    return [round(p[0] - ax, 3), round(p[1] - 1, 3), round(az - p[2], 3)]


out = {}
for scene, keys in SHOTS.items():
    out["scene_%s/primary_tap" % scene] = [
        {"t": t, "eye": conv(scene, e), "look": conv(scene, l), "fov": f} for t, e, l, f in keys]
path = pathlib.Path(__file__).with_name("campaths_story.json")
path.write_text(json.dumps(out, indent=1) + "\n")
print("wrote", path)
