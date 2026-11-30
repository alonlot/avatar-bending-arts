"""Writes the four Earth Fists player-animation clips (Hung Gar) the game loads.

    python build_scripts/earth/generate_earth_fists_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/earth_fists_{windup,charge_loop,release,smash}.json
(GeckoLib-style JSON read by playerAnimator's GeckoLibSerializer; same format as the fire clips).

Poses are written as joint angles; this script derives the dependent numbers so the figure stays
connected and planted:
  * the legs hang from the torso's hip line, so a torso pitch/yaw moves the leg pivots with it
    (leg "position" keys) and the shoulders with it (arm "position" keys) - arms, legs and head are
    root parts in the rig, not children of the torso;
  * the whole body ("body" position) is dropped by exactly what the wider, rolled-out and
    forward-angled legs lose in height, so the lowest sole stays on the floor: a deep horse stance
    on a rig without knees (see horse()).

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
         right_arm_px=(0, 0, 0), left_arm_px=(0, 0, 0), head=(0, 0), sink=0.0, back=0.0,
         right_arm_yaw=0.0, left_arm_yaw=0.0):
    """Joint angles -> {bone: {"rotation": [..], "position": [..]}} with derived offsets.

    right_leg/left_leg: (pitch, roll); spread: px each hip moves outward; torso: (pitch, yaw);
    arms: (pitch, roll); *_arm_px: extra shoulder offset in model px (+y down, -z forward);
    *_arm_yaw: arm yRot (positive turns a forward arm toward the player's right);
    head: (pitch, yaw); sink: extra px the body sinks below planted (an impact dip);
    back: px the whole player is shifted back (+z), so a forward-angled horse-stance leg keeps the
    hips over the feet."""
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
    for arm, (pitch, roll), extra, yaw in (("right_arm", right_arm, right_arm_px, right_arm_yaw),
                                           ("left_arm", left_arm, left_arm_px, left_arm_yaw)):
        off = torso_r @ SHOULDER[arm] - SHOULDER[arm] + np.array(extra, dtype=float)
        bones[arm] = {"rotation": r6([pitch, yaw, roll]), "position": r6([off[0], -off[1], off[2]])}
    bones["torso"] = {"rotation": r6([torso[0], torso[1], 0])}
    bones["head"] = {"rotation": r6([head[0], head[1], 0])}
    bones["body"] = {"position": r6([0, -(drop + sink), back])}
    return bones


NEUTRAL = pose()


def horse(roll=36, spread=0.6, knee=-16, back=1.0, right_leg=None, left_leg=None, **kw):
    """Sei ping ma, the Hung Gar horse stance, on a knee-less rig: both legs splay outward (roll)
    AND angle forward (knee: the straight leg runs hip -> ankle, and in a deep horse stance the
    ankle sits under the knee, well forward of the hip), the body drops by what the legs lose in
    height, and the whole figure shifts back so the hips sit over the feet. From the side (the
    recorder's camera) the forward-angled legs and the dropped hips read as bent knees."""
    return pose(right_leg=right_leg or (knee, roll), left_leg=left_leg or (knee, -roll), spread=spread,
                back=back, **kw)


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


# --- shared poses ---
# The rock is held at chest height in front of the bender (EarthFistsHold): palms on its sides,
# elbows wide (arms rolled slightly OUT so the hands sit on a rock wider than the shoulders).
def press(squeeze=0.0, sink=0.0, head=10.0):
    """Both palms on the held rock. squeeze 0 = open (inhale), 1 = pressed in hard (exhale)."""
    roll = 9.0 - 13.0 * squeeze          # outward -> inward as the palms press
    pitch = -58.0 - 4.0 * squeeze
    return horse(roll=38 + 3 * squeeze, knee=-16 - 3 * squeeze, spread=0.7, sink=1.2 + sink + 0.8 * squeeze,
                 torso=(4 + 4 * squeeze, 0), head=(head + 6 * squeeze, 0),
                 right_arm=(pitch, roll), left_arm=(pitch, -roll),
                 right_arm_px=(-0.6 + 1.2 * squeeze, 0, -0.6), left_arm_px=(0.6 - 1.2 * squeeze, 0, -0.6))


HIP_CHAMBER_R = (18, 12)
HIP_CHAMBER_L = (18, -12)


def windup():
    """0.75 s: drop into the horse stance and reach low (palms down over the ground in front, eyes
    on it, a slight crouch), then the upward scooping bridge-hand lift brings both palms to chest
    height as the earth comes up - ending on the charge loop's open pose."""
    settle = horse(roll=18, knee=-8, spread=0.3, back=0.4, torso=(6, 0), head=(16, 0),
                   right_arm=(-12, 8), left_arm=(-12, -8))
    reach = horse(roll=36, knee=-18, spread=0.6, back=1.0, sink=1.2, torso=(16, 0), head=(30, 0),
                  right_arm=(-30, 4), left_arm=(-30, -4), right_arm_px=(0, 0, -1.2), left_arm_px=(0, 0, -1.2))
    scoop = horse(roll=38, knee=-16, spread=0.7, torso=(2, 0), head=(4, 0),
                  right_arm=(-74, 6), left_arm=(-74, -6), right_arm_px=(0, 0.6, -0.8), left_arm_px=(0, 0.6, -0.8))
    return clip("earth_fists_windup", 0.75, [
        (0.0, NEUTRAL, "easeInOutSine"),
        (0.15, settle, "easeOutQuad"),
        (0.35, reach, "easeInCubic"),
        (0.6, scoop, "easeOutBack"),
        (0.75, press(0.0), None),
    ])


def charge_loop():
    """1.0 s loop, a breathing squeeze: inhale open (0), exhale and press in, the stance sinking
    with it (0.45), a trembling peak (0.5-0.6), then the palms ease off as the weight rises again."""
    open_ = press(0.0)
    hard = press(1.0, sink=0.4)
    shake = press(1.15, sink=0.6, head=12)
    return clip("earth_fists_charge_loop", 1.0, [
        (0.0, open_, "easeInOutCubic"),
        (0.45, hard, None),
        (0.5, shake, None),
        (0.55, hard, None),
        (0.6, shake, "easeInOutSine"),
        (1.0, open_, None),
    ], loop=True)


def release():
    """1.0 s, strike at 0.4 s (EarthFists.LIFT_TICKS): from the palms-on-the-rock pose the left
    bridge hand keeps lifting the rock while the right fist is drawn to the hip and the right knee
    comes up (0.2, coil, torso wound back, eyes on the target) -> the foot STAMPS down into the
    horse stance and the straight fist drives out from the hip, shoulders square, the left fist
    snapped back to its hip, the head dropping a little with the blow (0.4) -> the weight keeps
    sinking through the follow-through (0.55) -> hold -> recover."""
    start = press(0.3)
    coil = pose(right_leg=(-42, 10), left_leg=(-12, -34), spread=0.5, back=0.8, torso=(-4, 10), head=(-2, -6),
                right_arm=HIP_CHAMBER_R, left_arm=(-84, -4),
                right_arm_px=(0, 0, 1.4), left_arm_px=(0, 0.8, -1.0))
    strike = horse(roll=40, knee=-18, spread=0.8, sink=2.4, torso=(9, -4), head=(8, 0),
                   right_arm=(-90, 0), left_arm=HIP_CHAMBER_L,
                   right_arm_px=(0.6, 0, -2.0), left_arm_px=(0, 0, 1.2))
    follow = horse(roll=41, knee=-19, spread=0.8, sink=3.0, torso=(8, -2), head=(6, 0),
                   right_arm=(-86, 2), left_arm=HIP_CHAMBER_L,
                   right_arm_px=(0.5, 0, -1.5), left_arm_px=(0, 0, 1.2))
    hold = horse(roll=38, knee=-16, spread=0.7, sink=1.4, torso=(6, 0), head=(4, 0),
                 right_arm=(-80, 4), left_arm=(26, -8),
                 right_arm_px=(0.4, 0, -1.0), left_arm_px=(0, 0, 1.0))
    return clip("earth_fists_release", 1.0, [
        (0.0, start, "easeOutCubic"),
        (0.2, coil, "easeInExpo"),
        (0.4, strike, "easeOutQuart"),
        (0.55, follow, "easeInOutSine"),
        (0.75, hold, "easeInOutCubic"),
        (1.0, NEUTRAL, None),
    ])


def smash():
    """1.0 s, strike at 0.35 s: earth smash is a short chop. The right knee lifts and the right
    hand rises high over the shoulder, body leaning back (0.2) -> the foot stamps and the hand
    chops down and forward into the ground in front, the torso folding over it, eyes following
    the blow down, left fist pulled to the hip (0.35) -> the weight sinks through it (0.5) ->
    hold -> recover."""
    coil = pose(right_leg=(-40, 10), left_leg=(-10, -32), spread=0.5, back=0.8, torso=(-8, 8), head=(-8, -4),
                right_arm=(-174, 4), left_arm=(-60, -10),
                right_arm_px=(0, 0.8, 0.8), left_arm_px=(0, 0, -0.8))
    chop = horse(roll=40, knee=-18, spread=0.8, sink=2.0, torso=(18, -4), head=(28, 0),
                 right_arm=(-40, -4), left_arm=HIP_CHAMBER_L,
                 right_arm_px=(0.4, -0.6, -1.6), left_arm_px=(0, 0, 1.2))
    sunk = horse(roll=41, knee=-19, spread=0.8, sink=2.6, torso=(16, -2), head=(24, 0),
                 right_arm=(-36, -2), left_arm=HIP_CHAMBER_L,
                 right_arm_px=(0.4, -0.6, -1.4), left_arm_px=(0, 0, 1.2))
    hold = horse(roll=38, knee=-16, spread=0.7, sink=1.2, torso=(8, 0), head=(10, 0),
                 right_arm=(-50, 2), left_arm=(26, -8),
                 right_arm_px=(0.3, 0, -0.8), left_arm_px=(0, 0, 1.0))
    return clip("earth_fists_smash", 1.0, [
        (0.0, NEUTRAL, "easeOutCirc"),
        (0.2, coil, "easeInBack"),
        (0.35, chop, "easeOutQuad"),
        (0.5, sunk, "easeInOutSine"),
        (0.7, hold, "easeInOutQuart"),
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
