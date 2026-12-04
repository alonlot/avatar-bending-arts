"""Writes the Earth Fists player-animation clips (Hung Gar) the game loads.

    python build_scripts/earth/generate_earth_fists_clips.py

Output: src/main/resources/assets/avatarbending/player_animation/earth_fists_{windup,charge_loop,release,release_charged,smash,kick}.json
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
# Earth Fists stands in a DEEP Hung Gar horse stance for the whole charge and punch: feet wide, knees
# pushed out and bent, hips low; the striking (right) fist is chambered at the hip, the left bridge
# hand reaches toward the rock held in front of the chest (EarthFistsHold). The legs never move between
# the charge and the punch: only the torso and the arms do.
def deep(roll=54, knee=-25, spread=1.6, back=1.6, **kw):
    """Sei ping ma, deep (same numbers as the Earth Gauntlet's stance)."""
    return horse(roll=roll, knee=knee, spread=spread, back=back, **kw)


HIP_CHAMBER_R = (16, 14)
HIP_CHAMBER_L = (16, -14)
CHAMBER_PX = (0, 0, 1.4)


def press(squeeze=0.0, sink=0.0, head=8.0):
    """Deep horse, right fist chambered at the hip, left bridge hand held out toward the rock (open
    palm). squeeze 0 = open (inhale), 1 = pressed in hard (exhale): the stance sinks and the hand draws in."""
    return deep(roll=54 + 3 * squeeze, knee=-25 - 1.5 * squeeze, spread=1.6 + 0.1 * squeeze,
                back=1.6 + 0.1 * squeeze, sink=2.0 + sink + 0.8 * squeeze,
                torso=(4 + 3 * squeeze, 0), head=(head + 4 * squeeze, 0),
                right_arm=HIP_CHAMBER_R, left_arm=(-70 - 6 * squeeze, -8 + 6 * squeeze),
                right_arm_px=CHAMBER_PX, left_arm_px=(0.6 - 0.6 * squeeze, 0.4, -0.8))


def windup():
    """0.75 s: sink from standing into the deep horse stance with the bridge hand reaching low over the
    ground in front (eyes on it), the right fist drawn to the hip, then the left hand scoops up to the rock
    at chest height - ending on the charge loop's open pose."""
    settle = deep(roll=30, knee=-14, spread=0.8, back=0.8, sink=0.6, torso=(6, 0), head=(16, 0),
                  right_arm=(6, 10), left_arm=(-24, -8), right_arm_px=(0, 0, 0.8))
    reach = deep(sink=2.6, torso=(14, 0), head=(26, 0),
                 right_arm=HIP_CHAMBER_R, left_arm=(-34, -6), right_arm_px=CHAMBER_PX, left_arm_px=(0, 0, -1.2))
    scoop = deep(sink=2.0, torso=(3, 0), head=(6, 0),
                 right_arm=HIP_CHAMBER_R, left_arm=(-74, -6), right_arm_px=CHAMBER_PX, left_arm_px=(0, 0.6, -0.8))
    return clip("earth_fists_windup", 0.75, [
        (0.0, NEUTRAL, "easeInOutSine"),
        (0.2, settle, "easeOutQuad"),
        (0.4, reach, "easeInCubic"),
        (0.6, scoop, "easeOutBack"),
        (0.75, press(0.0), None),
    ])


def charge_loop():
    """1.0 s loop, a breathing squeeze: inhale open (0), exhale and press in, the deep stance sinking
    with it (0.45), a trembling peak (0.5-0.6), then the hand eases off as the weight rises again."""
    open_ = press(0.0)
    hard = press(1.0, sink=0.4)
    shake = press(1.15, sink=0.6, head=10)
    return clip("earth_fists_charge_loop", 1.0, [
        (0.0, open_, "easeInOutCubic"),
        (0.45, hard, None),
        (0.5, shake, None),
        (0.55, hard, None),
        (0.6, shake, "easeInOutSine"),
        (1.0, open_, None),
    ], loop=True)


def release():
    """1.0 s, the TAP. Hung Gar lift-and-stamp, then the punch (show: wide stance, lead knee up, stamp, the
    rock shoots out beside him, he punches it). 0.0 standing -> 0.2 the right knee lifted to hip height, the
    weight on the left leg, both hands drawn up -> 0.3 the STAMP (EarthFists.STAMP_TICKS: the rock leaves the
    ground on this beat): the foot comes down into the deep horse stance, the body dipping -> 0.45 the left
    hand scoops the rising rock, the torso coiling -> 0.6 the straight right fist (EarthFists.STRIKE_SECONDS)
    -> follow-through -> recover. Total anticipation 0.3 s."""
    lift = pose(right_leg=(-72, 8), left_leg=(-6, -8), spread=0.5, back=0.6, torso=(-6, 0), head=(-6, 0),
                right_arm=(-30, 14), left_arm=(-60, -10), right_arm_px=(0, 0, 0.6), left_arm_px=(0, 0, -0.6))
    stamp = deep(sink=3.4, torso=(8, 0), head=(14, 0),
                 right_arm=HIP_CHAMBER_R, left_arm=(-30, -8), right_arm_px=CHAMBER_PX, left_arm_px=(0, 0, -1.0))
    scoop = deep(sink=2.2, torso=(0, 12), head=(2, -8),
                 right_arm=HIP_CHAMBER_R, left_arm=(-84, -4), right_arm_px=CHAMBER_PX, left_arm_px=(0, 0.8, -1.0))
    strike = deep(sink=2.6, torso=(8, -8), head=(6, 0),
                  right_arm=(-90, 0), left_arm=HIP_CHAMBER_L, right_arm_px=(0.6, 0, -2.0), left_arm_px=CHAMBER_PX)
    follow = deep(sink=2.8, torso=(8, -5), head=(6, 0),
                  right_arm=(-86, 2), left_arm=HIP_CHAMBER_L, right_arm_px=(0.5, 0, -1.5), left_arm_px=CHAMBER_PX)
    hold = deep(sink=2.0, torso=(6, 0), head=(4, 0),
                right_arm=(-80, 4), left_arm=HIP_CHAMBER_L, right_arm_px=(0.4, 0, -1.0), left_arm_px=CHAMBER_PX)
    return clip("earth_fists_release", 1.1, [
        (0.0, NEUTRAL, "easeOutCubic"),
        (0.2, lift, "easeInExpo"),
        (0.3, stamp, "easeOutQuad"),
        (0.45, scoop, "easeInExpo"),
        (0.6, strike, "easeOutQuart"),
        (0.7, follow, "easeInOutSine"),
        (0.85, hold, "easeInOutCubic"),
        (1.1, NEUTRAL, None),
    ])


def kick():
    """1.05 s, the foot meets the rock at 0.4 s (EarthFists.KICK_STRIKE_SECONDS, 8 ticks): a low kick-launch. The
    right knee lifts and the leg winds back (0.2, the rock tears out of the ground at 0.25 and hangs), then
    sweeps forward (0.4, foot at about knee height, the torso thrown back for balance, arms out), follows through
    (0.55) and plants (0.75). Feet stay on the floor: the standing leg does not step."""
    wind = pose(right_leg=(26, 4), left_leg=(-8, -10), spread=0.4, back=0.4, torso=(10, 0), head=(18, 0),
                right_arm=(24, 14), left_arm=(-30, -14), right_arm_px=(0, 0, 0.6), left_arm_px=(0, 0, -0.6))
    swing = pose(right_leg=(-62, 4), left_leg=(-14, -10), spread=0.4, back=0.8, torso=(-8, -6), head=(8, 0),
                 right_arm=(30, 16), left_arm=(-52, -16), right_arm_px=(0, 0, 0.6), left_arm_px=(0, 0, -0.6))
    follow = pose(right_leg=(-78, 6), left_leg=(-16, -10), spread=0.4, back=0.9, torso=(-10, -10), head=(6, 0),
                  right_arm=(34, 18), left_arm=(-56, -18), right_arm_px=(0, 0, 0.6), left_arm_px=(0, 0, -0.6))
    plant = deep(sink=2.4, torso=(6, 0), head=(8, 0),
                 right_arm=HIP_CHAMBER_R, left_arm=HIP_CHAMBER_L, right_arm_px=CHAMBER_PX, left_arm_px=CHAMBER_PX)
    return clip("earth_fists_kick", 1.05, [
        (0.0, NEUTRAL, "easeInOutSine"),
        (0.2, wind, "easeInExpo"),
        (0.4, swing, "easeOutQuad"),
        (0.55, follow, "easeInOutSine"),
        (0.75, plant, "easeInOutCubic"),
        (1.05, NEUTRAL, None),
    ])


def release_charged():
    """1.0 s, strike at 0.4 s (EarthFists.CHARGED_LIFT_TICKS); the HOLD's release: the rock is already held: from the deep horse (right fist at the hip, the
    left bridge hand lifting the rock) the torso winds back and the left hand lifts high (0.2, coil) -> the
    straight right fist drives out from the hip, the torso turning into it, the left fist snapped back to its
    hip (0.4) -> follow-through (0.55) -> hold -> recover. The legs never move: the stance is the same
    deep horse in every key, only the body's dip changes."""
    start = press(0.3)
    coil = deep(sink=2.2, torso=(0, 12), head=(2, -8),
                right_arm=HIP_CHAMBER_R, left_arm=(-84, -4), right_arm_px=CHAMBER_PX, left_arm_px=(0, 0.8, -1.0))
    strike = deep(sink=2.6, torso=(8, -8), head=(6, 0),
                  right_arm=(-90, 0), left_arm=HIP_CHAMBER_L, right_arm_px=(0.6, 0, -2.0), left_arm_px=CHAMBER_PX)
    follow = deep(sink=2.8, torso=(8, -5), head=(6, 0),
                  right_arm=(-86, 2), left_arm=HIP_CHAMBER_L, right_arm_px=(0.5, 0, -1.5), left_arm_px=CHAMBER_PX)
    hold = deep(sink=2.0, torso=(6, 0), head=(4, 0),
                right_arm=(-80, 4), left_arm=HIP_CHAMBER_L, right_arm_px=(0.4, 0, -1.0), left_arm_px=CHAMBER_PX)
    return clip("earth_fists_release_charged", 1.0, [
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
                 right_arm=(-40, -4), left_arm=(18, -12),
                 right_arm_px=(0.4, -0.6, -1.6), left_arm_px=(0, 0, 1.2))
    sunk = horse(roll=41, knee=-19, spread=0.8, sink=2.6, torso=(16, -2), head=(24, 0),
                 right_arm=(-36, -2), left_arm=(18, -12),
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
    for data in (windup(), charge_loop(), release(), release_charged(), smash(), kick()):
        name = next(iter(data["animations"]))
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
