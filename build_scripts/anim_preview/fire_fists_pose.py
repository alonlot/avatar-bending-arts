"""Hand-written Python mirror of the Java Fire Fists pose data and the 5B fist anchor.

Mirrors, constant for constant:
  - com.avatarbending.ability.fire.FireFistsAnimation  (keyframe tables, stance numbers, STRIKE_SECONDS)
  - com.avatarbending.primitive.FistAnchor             (arm pivot, arm length, model scale, transform chain)
  - com.avatarbending.primitive.BoneTrack / Ease        (sampling: the LEAVING keyframe's ease shapes a segment)

The clips themselves are generated from build_scripts/fire_anim/families/fire_fists.py (Northern
Shaolin pass). Like the Java mirror, this models the 14 channels that place the fist and the stance;
the head (an offset on the look) and the torso's lean are cosmetic and are not mirrored.

Master spec section 11: "the constants live at the top of both files." This module is NOT trusted:
drift_check.py compares it against the committed JSON clips over a dense time grid and against the
Java source text, and the preview refuses to render if either disagrees.

Units are the Java ones: degrees, pixels (1/16 block), +Y down in model space.
"""
import math
from typing import NamedTuple

# --- mirrors FireFistsAnimation.java (public + private static final float) ---
WINDUP_SECONDS = 0.8
RELEASE_SECONDS = 1.2
CHARGE_LOOP_SECONDS = 1.5
STRIKE_SECONDS = 0.3
CHARGED_RELEASE_SECONDS = 1.5
CHARGED_STRIKE_SECONDS = 0.4
SHOULDER_RADIUS_PX = 5.0
LEG_PX = 12.0

CHAMBER_PITCH = 30.0
CHAMBER_ROLL = 5.0
OFF_HAND_PULL_PITCH = 36.0
HORSE_ROLL_DEG = 32.0
HORSE_BREATH_ROLL_DEG = 35.0
BOW_REAR_PITCH_DEG = 35.0
BOW_LEAD_PITCH_DEG = -40.0
BOW_ROLL_DEG = 15.0
WOUND_YAW = -20.0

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
EASE_IN_OUT_SINE = "easeInOutSine"
EASE_IN_CUBIC = "easeInCubic"
EASE_OUT_CUBIC = "easeOutCubic"
EASE_OUT_CIRC = "easeOutCirc"
EASE_OUT_EXPO = "easeOutExpo"
EASE_OUT_BACK = "easeOutBack"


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
    if name == EASE_IN_OUT_SINE:
        return -(math.cos(math.pi * t) - 1.0) / 2.0
    if name == EASE_IN_CUBIC:
        return t * t * t
    if name == EASE_OUT_CUBIC:
        return 1.0 - (1.0 - t) ** 3
    if name == EASE_OUT_CIRC:
        return math.sqrt(max(0.0, 1.0 - (t - 1.0) ** 2))
    if name == EASE_OUT_EXPO:
        return 1.0 if t == 1.0 else 1.0 - 2.0 ** (-10.0 * t)
    if name == EASE_OUT_BACK:
        return 1.0 + 2.701580047607422 * (t - 1.0) ** 3 + 1.7015800476074219 * (t - 1.0) ** 2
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


def sole_lift(leg_pitch, leg_roll):
    """Mirrors FireFistsAnimation.soleLift: px a rigid 12 px leg lifts its sole."""
    return LEG_PX * (1.0 - math.cos(math.radians(leg_pitch)) * math.cos(math.radians(leg_roll)))


def ground_drop(rp, rr, lp, lr):
    """Mirrors FireFistsAnimation.groundDrop: body drop (negative px), the planted sole on the ground."""
    return -min(sole_lift(rp, rr), sole_lift(lp, lr))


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


def _build(keys):
    """Mirrors FireFistsAnimation.build: one row per keyframe, upper ease (arms, torso, shoulders)
    and lower ease (legs, body); legs = (right pitch, right roll, left pitch, left roll)."""
    c = {f: [] for f in Pose._fields}
    for (t, ra_p, ra_r, la_p, la_r, yaw, legs, up, lo) in keys:
        rp, rr, lp, lr = legs
        sx, sz = shoulder_offset(yaw)
        for f, v, e in (("right_arm_pitch", ra_p, up), ("right_arm_roll", ra_r, up),
                        ("left_arm_pitch", la_p, up), ("left_arm_roll", la_r, up), ("torso_yaw", yaw, up),
                        ("right_shoulder_x", sx, up), ("right_shoulder_z", sz, up),
                        ("left_shoulder_x", -sx, up), ("left_shoulder_z", -sz, up),
                        ("right_leg_pitch", rp, lo), ("right_leg_roll", rr, lo),
                        ("left_leg_pitch", lp, lo), ("left_leg_roll", lr, lo),
                        ("body_height", ground_drop(rp, rr, lp, lr), lo)):
            c[f].append((t, v, e))
    return c


def _horse(roll):
    return (0, roll, 0, -roll)


def _build_tracks():
    sine, expo, circ, back = EASE_IN_OUT_SINE, EASE_OUT_EXPO, EASE_OUT_CIRC, EASE_OUT_BACK
    cp, cr = CHAMBER_PITCH, CHAMBER_ROLL
    bow = (BOW_REAR_PITCH_DEG, BOW_ROLL_DEG, BOW_LEAD_PITCH_DEG, -BOW_ROLL_DEG)
    return {
        "fire_fists_windup": _build([
            (0.0, 0, 0, 0, 0, 0, _horse(0), sine, sine),
            (0.3, -45, -18, -45, 18, 0, _horse(18), back, EASE_OUT_CUBIC),
            (0.55, 34, 6, 34, -6, WOUND_YAW - 2, _horse(34), sine, sine),
            (0.8, cp, cr, cp, -cr, WOUND_YAW, _horse(HORSE_ROLL_DEG), LINEAR, LINEAR)]),
        "fire_fists_charge_loop": _build([
            (0.0, cp, cr, cp, -cr, WOUND_YAW, _horse(HORSE_ROLL_DEG), sine, sine),
            (0.75, 35, cr, 35, -cr, WOUND_YAW - 4, _horse(HORSE_BREATH_ROLL_DEG), sine, sine),
            (1.5, cp, cr, cp, -cr, WOUND_YAW, _horse(HORSE_ROLL_DEG), LINEAR, LINEAR)]),
        "fire_fists_release": _build([
            (0.0, cp, cr, cp, -cr, WOUND_YAW, _horse(HORSE_ROLL_DEG), EASE_OUT_CUBIC, sine),
            (0.2, 70, 8, -55, -8, WOUND_YAW - 18, _horse(40), expo, expo),
            (0.25, -78, 0, OFF_HAND_PULL_PITCH, -cr, 45, (30, 12, -34, -12), circ, circ),
            (STRIKE_SECONDS, -90, 90, 38, -cr, 42, bow, sine, sine),
            (0.45, -88, 90, OFF_HAND_PULL_PITCH, -cr, 40, bow, EASE_IN_CUBIC, sine),
            (0.55, -84, 0, 32, -cr, 32, bow, back, sine),
            (0.7, cp, cr, cp, -cr, 8, bow, sine, sine),
            (RELEASE_SECONDS, 0, 0, 0, 0, 0, _horse(0), LINEAR, LINEAR)]),
        "fire_fists_charged_release": _build([
            (0.0, cp, cr, cp, -cr, WOUND_YAW, _horse(HORSE_ROLL_DEG), circ, circ),
            (0.3, 44, 8, 44, -8, WOUND_YAW - 18, _horse(40), expo, expo),
            (0.35, -72, 0, -72, 0, -6, _horse(34), circ, circ),
            (CHARGED_STRIKE_SECONDS, -92, 0, -92, 0, 0, _horse(36), back, sine),
            (0.5, -106, 0, -106, 0, 0, _horse(36), sine, sine),
            (0.75, -94, 0, -94, 0, 0, _horse(35), back, sine),
            (0.95, cp, cr, cp, -cr, -8, _horse(30), sine, sine),
            (CHARGED_RELEASE_SECONDS, 0, 0, 0, 0, 0, _horse(0), LINEAR, LINEAR)]),
    }

TRACKS = _build_tracks()
CLIP_NAMES = ("fire_fists_windup", "fire_fists_release", "fire_fists_charge_loop", "fire_fists_charged_release")
CLIP_SECONDS = {"fire_fists_windup": WINDUP_SECONDS, "fire_fists_release": RELEASE_SECONDS,
                "fire_fists_charge_loop": CHARGE_LOOP_SECONDS,
                "fire_fists_charged_release": CHARGED_RELEASE_SECONDS}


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
