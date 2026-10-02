"""Hand-written Python mirror of the Java Fire Fists pose data and the 5B fist anchor.

Mirrors, constant for constant:
  - com.avatarbending.ability.fire.FireFistsAnimation  (keyframe tables, stance numbers, STRIKE_SECONDS)
  - com.avatarbending.primitive.FistAnchor             (arm pivot, arm length, model scale, transform chain)
  - com.avatarbending.primitive.BoneTrack / Ease        (sampling: the LEAVING keyframe's ease shapes a segment)

Master spec section 11: "the constants live at the top of both files." This module is NOT trusted:
drift_check.py compares it against the committed JSON clips over a dense time grid and against the
Java source text, and the preview refuses to render if either disagrees.

Units are the Java ones: degrees, pixels (1/16 block), +Y down in model space.
"""
import math
from typing import NamedTuple

# --- mirrors FireFistsAnimation.java (public + private static final float) ---
WINDUP_SECONDS = 0.5
RELEASE_SECONDS = 0.7
CHARGE_LOOP_SECONDS = 1.0
STRIKE_SECONDS = 0.2
SHOULDER_RADIUS_PX = 5.0

CHAMBER_PITCH = 20.0
CHAMBER_ROLL = 5.0
RECOVER_PITCH = 10.0
STANCE_LEG_DEG = 24.0
STANCE_DROP_PX = -1.0
HORSE_BREATH_LEG_DEG = 26.0
HORSE_BREATH_DROP_PX = -1.2

# --- mirrors FistAnchor.java ---
RIGHT_ARM_PIVOT_X_PX = -5.0
RIGHT_ARM_PIVOT_Y_PX = 2.0
RIGHT_ARM_PIVOT_Z_PX = 0.0
FIST_DOWN_ARM_PX = 10.0
MODEL_SCALE = 0.9375
MODEL_ROOT_HEIGHT_BLOCKS = 1.501
PX_PER_BLOCK = 16.0

LINEAR = "linear"
EASE_IN_QUAD = "easeInQuad"
EASE_OUT_QUAD = "easeOutQuad"
EASE_IN_OUT_QUAD = "easeInOutQuad"


def ease(name, t):
    """Mirrors primitive/Ease.java (and playerAnimator's Easing for the names the clips use)."""
    if name == LINEAR:
        return t
    if name == EASE_IN_QUAD:
        return t * t
    if name == EASE_OUT_QUAD:
        return 1.0 - (1.0 - t) * (1.0 - t)
    if name == EASE_IN_OUT_QUAD:
        return 2.0 * t * t if t < 0.5 else 1.0 - ((-2.0 * t + 2.0) ** 2) / 2.0
    raise ValueError("unknown ease: %r" % (name,))


def sample(keys, t):
    """Mirrors BoneTrack.sample: keys = [(time_s, value, ease_leaving_this_key)]."""
    keys = sorted(keys, key=lambda k: k[0])
    if t <= keys[0][0]:
        return keys[0][1]
    if t >= keys[-1][0]:
        return keys[-1][1]
    for i in range(1, len(keys)):
        bt, bv, be = keys[i - 1]
        at, av, _ = keys[i]
        if t > at:
            continue
        span = at - bt
        progress = 1.0 if span <= 0 else (t - bt) / span
        return bv + (av - bv) * ease(be, max(0.0, min(1.0, progress)))
    return keys[-1][1]


def shoulder_offset(torso_yaw_deg):
    """Mirrors FireFistsAnimation.shoulderOffset: (dx, dz) px added to the RIGHT arm pivot."""
    theta = math.radians(-torso_yaw_deg)
    return (SHOULDER_RADIUS_PX - SHOULDER_RADIUS_PX * math.cos(theta),
            SHOULDER_RADIUS_PX * math.sin(theta))


def _mapped(template, f):
    return [(t, f(v), e) for (t, v, e) in template]


def _flat(template, v):
    return _mapped(template, lambda _x: v)


class Pose(NamedTuple):
    """Mirrors FireFistsAnimation.Pose (same 14 components, same order)."""
    right_arm_pitch: float
    right_arm_roll: float
    left_arm_pitch: float
    torso_yaw: float
    right_leg_pitch: float
    right_leg_roll: float
    left_leg_pitch: float
    left_leg_roll: float
    body_height: float
    left_arm_roll: float
    right_shoulder_x: float
    right_shoulder_z: float
    left_shoulder_x: float
    left_shoulder_z: float


def _put_torso(clip, torso_yaw):
    clip["torso_yaw"] = torso_yaw
    clip["right_shoulder_x"] = _mapped(torso_yaw, lambda y: shoulder_offset(y)[0])
    clip["right_shoulder_z"] = _mapped(torso_yaw, lambda y: shoulder_offset(y)[1])
    clip["left_shoulder_x"] = _mapped(torso_yaw, lambda y: -shoulder_offset(y)[0])
    clip["left_shoulder_z"] = _mapped(torso_yaw, lambda y: -shoulder_offset(y)[1])


def _build_tracks():
    tracks = {}

    # --- windup ---
    w = {}
    w["right_arm_pitch"] = [(0.0, 0.0, EASE_OUT_QUAD), (0.3, CHAMBER_PITCH + 5.0, EASE_IN_OUT_QUAD),
                            (0.5, CHAMBER_PITCH, LINEAR)]
    w["right_arm_roll"] = [(0.0, 0.0, EASE_OUT_QUAD), (0.3, CHAMBER_ROLL, EASE_IN_OUT_QUAD),
                           (0.5, CHAMBER_ROLL, LINEAR)]
    w["left_arm_pitch"] = [(0.0, 0.0, EASE_OUT_QUAD), (0.3, CHAMBER_PITCH, LINEAR), (0.5, CHAMBER_PITCH, LINEAR)]
    w["left_arm_roll"] = _mapped(w["left_arm_pitch"], lambda v: 0.0 if v == 0 else -CHAMBER_ROLL)
    _put_torso(w, [(0.0, 0.0, EASE_IN_OUT_QUAD), (0.5, -15.0, LINEAR)])
    w["right_leg_pitch"] = [(0.0, 0.0, EASE_OUT_QUAD), (0.3, STANCE_LEG_DEG, LINEAR), (0.5, STANCE_LEG_DEG, LINEAR)]
    w["right_leg_roll"] = _flat(w["right_leg_pitch"], 0.0)
    w["left_leg_pitch"] = _mapped(w["right_leg_pitch"], lambda v: -v)
    w["left_leg_roll"] = _flat(w["left_leg_pitch"], 0.0)
    w["body_height"] = [(0.0, 0.0, EASE_OUT_QUAD), (0.3, STANCE_DROP_PX, LINEAR), (0.5, STANCE_DROP_PX, LINEAR)]
    tracks["fire_fists_windup"] = w

    # --- release ---
    r = {}
    r["right_arm_pitch"] = [(0.0, CHAMBER_PITCH, EASE_OUT_QUAD), (0.1, -75.0, EASE_OUT_QUAD),
                            (STRIKE_SECONDS, -90.0, EASE_IN_QUAD), (0.35, -85.0, LINEAR),
                            (0.45, -82.0, EASE_IN_OUT_QUAD), (0.7, RECOVER_PITCH, LINEAR)]
    r["right_arm_roll"] = [(0.0, CHAMBER_ROLL, EASE_OUT_QUAD), (0.1, 0.0, EASE_OUT_QUAD),
                           (STRIKE_SECONDS, 90.0, EASE_IN_QUAD), (0.35, 90.0, LINEAR),
                           (0.45, 0.0, EASE_IN_OUT_QUAD), (0.7, 0.0, LINEAR)]
    r["left_arm_pitch"] = [(0.0, CHAMBER_PITCH, LINEAR), (0.7, CHAMBER_PITCH, LINEAR)]
    r["left_arm_roll"] = _flat(r["left_arm_pitch"], -CHAMBER_ROLL)
    _put_torso(r, [(0.0, -15.0, EASE_OUT_QUAD), (0.15, 20.0, EASE_IN_OUT_QUAD), (0.7, 0.0, LINEAR)])
    r["right_leg_pitch"] = [(0.0, STANCE_LEG_DEG, LINEAR), (0.35, STANCE_LEG_DEG, EASE_IN_OUT_QUAD),
                            (0.7, 0.0, LINEAR)]
    r["right_leg_roll"] = _flat(r["right_leg_pitch"], 0.0)
    r["left_leg_pitch"] = _mapped(r["right_leg_pitch"], lambda v: -v)
    r["left_leg_roll"] = _flat(r["left_leg_pitch"], 0.0)
    r["body_height"] = [(0.0, STANCE_DROP_PX, LINEAR), (0.35, STANCE_DROP_PX, EASE_IN_OUT_QUAD), (0.7, 0.0, LINEAR)]
    tracks["fire_fists_release"] = r

    # --- charge loop ---
    c = {}
    arm = [(0.0, CHAMBER_PITCH - 2.0, EASE_IN_OUT_QUAD), (0.5, CHAMBER_PITCH + 4.0, EASE_IN_OUT_QUAD),
           (1.0, CHAMBER_PITCH - 2.0, LINEAR)]
    c["right_arm_pitch"] = arm
    c["right_arm_roll"] = _flat(arm, CHAMBER_ROLL)
    c["left_arm_pitch"] = arm
    c["left_arm_roll"] = _flat(arm, -CHAMBER_ROLL)
    _put_torso(c, [(0.0, 0.0, LINEAR), (1.0, 0.0, LINEAR)])
    horse = [(0.0, STANCE_LEG_DEG, EASE_IN_OUT_QUAD), (0.5, HORSE_BREATH_LEG_DEG, EASE_IN_OUT_QUAD),
             (1.0, STANCE_LEG_DEG, LINEAR)]
    c["right_leg_roll"] = horse
    c["right_leg_pitch"] = _flat(horse, 0.0)
    c["left_leg_roll"] = _mapped(horse, lambda v: -v)
    c["left_leg_pitch"] = _flat(horse, 0.0)
    c["body_height"] = [(0.0, STANCE_DROP_PX, EASE_IN_OUT_QUAD), (0.5, HORSE_BREATH_DROP_PX, EASE_IN_OUT_QUAD),
                        (1.0, STANCE_DROP_PX, LINEAR)]
    tracks["fire_fists_charge_loop"] = c
    return tracks


TRACKS = _build_tracks()
CLIP_NAMES = ("fire_fists_windup", "fire_fists_release", "fire_fists_charge_loop")
CLIP_SECONDS = {"fire_fists_windup": WINDUP_SECONDS, "fire_fists_release": RELEASE_SECONDS,
                "fire_fists_charge_loop": CHARGE_LOOP_SECONDS}


def pose_at(clip, t):
    m = TRACKS[clip]
    return Pose(*[sample(m[f], t) for f in Pose._fields])


def windup_pose_at(t):
    return pose_at("fire_fists_windup", t)


def release_pose_at(t):
    return pose_at("fire_fists_release", t)


def charge_loop_pose_at(t):
    return pose_at("fire_fists_charge_loop", math.fmod(t, CHARGE_LOOP_SECONDS))


# --- mirrors FistAnchor.rightFistLocalOffset ---
class ArmPose(NamedTuple):
    pitch_deg: float
    yaw_deg: float
    roll_deg: float
    shoulder_dx_px: float
    shoulder_dz_px: float
    body_height_px: float


def right_fist_local_offset(body_yaw_deg, arm):
    """World-axes offset of the right fist from the feet, (x, y, z) blocks.
    yBodyRot 0 faces +Z (south) and puts the right hand at -X (west), as in FistAnchor."""
    pitch, yaw, roll = (math.radians(a) for a in (arm.pitch_deg, arm.yaw_deg, arm.roll_deg))
    sp, cp = math.sin(pitch), math.cos(pitch)
    sy, cy = math.sin(yaw), math.cos(yaw)
    sr, cr = math.sin(roll), math.cos(roll)
    ln = FIST_DOWN_ARM_PX
    ex = ln * (sp * sy * cr - cp * sr)
    ey = ln * (sp * sy * sr + cp * cr)
    ez = ln * (sp * cy)
    model_x = RIGHT_ARM_PIVOT_X_PX + arm.shoulder_dx_px + ex
    model_y = RIGHT_ARM_PIVOT_Y_PX + ey
    model_z = RIGHT_ARM_PIVOT_Z_PX + arm.shoulder_dz_px + ez
    local_x = -MODEL_SCALE * model_x / PX_PER_BLOCK
    local_y = MODEL_SCALE * (MODEL_ROOT_HEIGHT_BLOCKS - model_y / PX_PER_BLOCK) + arm.body_height_px / PX_PER_BLOCK
    local_z = MODEL_SCALE * model_z / PX_PER_BLOCK
    theta = math.radians(180.0 - body_yaw_deg)
    ct, st = math.cos(theta), math.sin(theta)
    return (local_x * ct + local_z * st, local_y, -local_x * st + local_z * ct)


def arm_pose_of(p):
    """The ArmPose CastAnimations feeds FistAnchor from a Pose (arm yaw is 0 in every 1C clip)."""
    return ArmPose(p.right_arm_pitch, 0.0, p.right_arm_roll, p.right_shoulder_x, p.right_shoulder_z, p.body_height)
