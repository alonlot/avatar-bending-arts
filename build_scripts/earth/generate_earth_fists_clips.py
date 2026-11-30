"""Writes the four Earth Fists player-animation clips (Hung Gar) the game loads.

    python build_scripts/earth/generate_earth_fists_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/earth_fists_{windup,charge_loop,release,smash}.json
(GeckoLib-style JSON read by playerAnimator's GeckoLibSerializer; same format as the fire clips).

Poses are written as joint angles; this script derives the dependent numbers so the figure stays
connected and planted:
  * the legs hang from the torso's hip line, so a torso pitch/yaw moves the leg pivots with it
    (leg "position" keys) and the shoulders with it (arm "position" keys) - arms, legs and head are
    root parts in the rig, not children of the torso;
  * the whole body ("body" position) is dropped by exactly what the wider, rolled-out legs lose in
    height, so the lowest sole stays on the floor: a deep horse stance without knee bend.

Rig conventions (playerAnimator 1.0.2-rc1, javap-verified in build_scripts/anim_preview/json_clips.py):
model px, +Y down, -Z forward, the player's right = -X; rotations in degrees, applied Rz*Ry*Rx; arm
and leg roll: right side positive = outward, left side negative = outward; arm/leg pitch negative =
forward/up; head pitch positive = chin down; a non-body "position" key is (x, -y, z) added to the
part's pivot; the "body" position is (-x, y, z) px of whole-player translation (+y up).
A keyframe's "easing" shapes the segment LEAVING it.

Style (earth spec #1, LANE_RULES quality bar, pose reference EA-1/EA-2): deep rooted horse stance,
weight dropped through both heels, a scooping bridge-hand lift, a straight hip punch with square
shoulders and the other fist pulled back to the hip; long anticipation and follow-through.
"""
import json
import math
import os

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "player_animation")

LEG_PIVOT = {"right_leg": np.array([-1.9, 12.0, 0.0]), "left_leg": np.array([1.9, 12.0, 0.0])}
SHOULDER = {"right_arm": np.array([-5.0, 2.0, 0.0]), "left_arm": np.array([5.0, 2.0, 0.0])}
LEG_LENGTH = 12.0
NEUTRAL_SOLE_Y = 24.0


def rot(pitch, yaw, roll):
    x, y, z = (math.radians(a) for a in (pitch, yaw, roll))
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


def r6(v):
    return [round(float(c), 4) + 0.0 for c in v]


def pose(right_leg=(0, 0), left_leg=(0, 0), spread=0.0, torso=(0, 0), right_arm=(0, 0), left_arm=(0, 0),
         right_arm_px=(0, 0, 0), left_arm_px=(0, 0, 0), head=(0, 0), sink=0.0):
    """Joint angles -> {bone: {"rotation": [..], "position": [..]}} with derived offsets.

    right_leg/left_leg: (pitch, roll); spread: px each hip moves outward; torso: (pitch, yaw);
    arms: (pitch, roll); *_arm_px: extra shoulder offset in model px (+y down, -z forward);
    head: (pitch, yaw); sink: extra px the body sinks below planted (an impact dip)."""
    torso_r = rot(torso[0], torso[1], 0)
    bones = {}
    soles = []
    for leg, (pitch, roll), side in (("right_leg", right_leg, -1.0), ("left_leg", left_leg, 1.0)):
        pivot = torso_r @ LEG_PIVOT[leg] + np.array([side * spread, 0.0, 0.0])
        sole = pivot + rot(pitch, 0, roll) @ np.array([0.0, LEG_LENGTH, 0.0])
        soles.append(sole[1])
        off = pivot - LEG_PIVOT[leg]
        bones[leg] = {"rotation": r6([pitch, 0, roll]), "position": r6([off[0], -off[1], off[2]])}
    drop = NEUTRAL_SOLE_Y - max(soles)
    for arm, (pitch, roll), extra in (("right_arm", right_arm, right_arm_px), ("left_arm", left_arm, left_arm_px)):
        off = torso_r @ SHOULDER[arm] - SHOULDER[arm] + np.array(extra, dtype=float)
        bones[arm] = {"rotation": r6([pitch, 0, roll]), "position": r6([off[0], -off[1], off[2]])}
    bones["torso"] = {"rotation": r6([torso[0], torso[1], 0])}
    bones["head"] = {"rotation": r6([head[0], head[1], 0])}
    bones["body"] = {"position": r6([0, -(drop + sink), 0])}
    return bones


NEUTRAL = pose()


def horse(roll=34, spread=0.6, **kw):
    return pose(right_leg=(0, roll), left_leg=(0, -roll), spread=spread, **kw)


def clip(name, length, keys, loop=False):
    """keys: list of (time, pose, easing-or-None)."""
    bones = {}
    for bone in ("head", "torso", "right_arm", "left_arm", "right_leg", "left_leg", "body"):
        for channel in ("rotation", "position"):
            frames = {}
            for t, p, ease in keys:
                if channel not in p[bone]:
                    continue
                kf = {"vector": p[bone][channel]}
                if ease:
                    kf["easing"] = ease
                frames["%g" % t if t != int(t) else "%.1f" % t] = kf
            if frames:
                bones.setdefault(bone, {})[channel] = frames
    for t, _, _ in keys:
        if abs(t * 20 - round(t * 20)) > 1e-9:
            raise SystemExit("%s: keyframe %s is not a whole tick" % (name, t))
    return {"format_version": "1.8.0",
            "animations": {name: {"animation_length": length, "loop": loop, "bones": bones}},
            "geckolib_format_version": 2}


# --- the stance, shared ---
CHAMBER = dict(right_arm=(28, 10), left_arm=(28, -10), right_arm_px=(0, 0, 0.8), left_arm_px=(0, 0, 0.8))


def windup():
    """0.6 s: settle into the horse stance, fists chambered at the hips, eyes down - listening."""
    half = horse(roll=18, spread=0.3, torso=(2, 0), right_arm=(12, 6), left_arm=(12, -6), head=(8, 0))
    full = horse(roll=34, spread=0.6, torso=(5, 0), head=(14, 0), **CHAMBER)
    return clip("earth_fists_windup", 0.6, [
        (0.0, NEUTRAL, "easeInSine"),
        (0.25, half, "easeOutCubic"),
        (0.6, full, None),
    ])


def charge_loop():
    """1.0 s loop: palms press in on the rock at chest height, elbows wide; the squeeze drives the
    weight lower, trembles at its peak, then eases off."""
    def press(roll_in, pitch, leg, head, torso, inward, sink=0.0):
        return horse(roll=leg, spread=0.6, torso=(torso, 0), head=(head, 0), sink=sink,
                     right_arm=(pitch, -roll_in), left_arm=(pitch, roll_in),
                     right_arm_px=(inward, 0, -1.0), left_arm_px=(-inward, 0, -1.0))
    open_ = press(6, -68, 33, 16, 5, 0.2)
    squeeze = press(32, -78, 38, 23, 9, 1.5)
    tremor = press(36, -80, 38.5, 24, 10, 1.7, sink=0.2)
    return clip("earth_fists_charge_loop", 1.0, [
        (0.0, open_, "easeInQuart"),
        (0.4, squeeze, None),
        (0.45, tremor, None),
        (0.5, squeeze, None),
        (0.55, tremor, "easeInOutSine"),
        (1.0, open_, None),
    ], loop=True)


def release():
    """1.0 s: chambered stance -> scooping bridge-hand lift (0.2) -> weight drops, right fist to the
    hip (0.3) -> straight punch from the hip, shoulders square, left fist pulled back (0.4, the
    strike beat the server lifts the rock for) -> follow-through hold -> recover."""
    start = horse(roll=34, spread=0.6, torso=(5, 0), head=(14, 0), **CHAMBER)
    scoop = horse(roll=30, spread=0.6, torso=(-4, 0), head=(-10, 0),
                  right_arm=(-110, 12), left_arm=(-110, -12),
                  right_arm_px=(0, 0, -0.8), left_arm_px=(0, 0, -0.8))
    chamber = horse(roll=38, spread=0.7, torso=(6, 0), head=(4, 0),
                    right_arm=(32, 8), left_arm=(-80, -6),
                    right_arm_px=(0, 0, 1.0), left_arm_px=(0, 0, -0.6))
    strike = horse(roll=38, spread=0.7, torso=(8, 0), head=(0, 0),
                   right_arm=(-90, 0), left_arm=(30, -8),
                   right_arm_px=(0.4, 0, -1.6), left_arm_px=(0, 0, 1.0))
    follow = horse(roll=37, spread=0.7, torso=(7, 0), head=(2, 0),
                   right_arm=(-84, 2), left_arm=(28, -8),
                   right_arm_px=(0.3, 0, -1.2), left_arm_px=(0, 0, 1.0))
    return clip("earth_fists_release", 1.0, [
        (0.0, start, "easeOutCubic"),
        (0.2, scoop, "easeInQuad"),
        (0.3, chamber, "easeOutExpo"),
        (0.4, strike, "easeOutSine"),
        (0.55, follow, None),
        (0.7, follow, "easeInOutCubic"),
        (1.0, NEUTRAL, None),
    ])


def smash():
    """1.0 s: knee lifts, fist coils back (0.25) -> the foot stamps down into the horse stance and
    the straight fist drives through the rock (0.35) with an impact dip -> settle, hold -> recover."""
    coil = pose(right_leg=(-45, 0), left_leg=(0, -8), spread=0.2, torso=(-3, 8), head=(6, -8),
                right_arm=(40, 12), left_arm=(-70, -10),
                right_arm_px=(0, 0, 1.4), left_arm_px=(0, 0, -0.6))
    stamp = horse(roll=36, spread=0.7, torso=(9, -6), head=(2, 0), sink=0.5,
                  right_arm=(-95, 0), left_arm=(32, -8),
                  right_arm_px=(0.3, 0, -1.8), left_arm_px=(0, 0, 1.0))
    settle = horse(roll=35, spread=0.7, torso=(7, -4), head=(3, 0),
                   right_arm=(-90, 0), left_arm=(30, -8),
                   right_arm_px=(0.3, 0, -1.4), left_arm_px=(0, 0, 1.0))
    return clip("earth_fists_smash", 1.0, [
        (0.0, NEUTRAL, "easeInOutSine"),
        (0.25, coil, "easeInExpo"),
        (0.35, stamp, "easeOutBounce"),
        (0.5, settle, None),
        (0.7, settle, "easeInOutQuad"),
        (1.0, NEUTRAL, None),
    ])


def main():
    for data in (windup(), charge_loop(), release(), smash()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
